/*
 * NomaTune (2026)
 * © Shahdullah — github.com/shahdullah
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Based on ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

 
package com.shahdullah.nomatune.together

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import java.net.URI
import java.util.concurrent.TimeUnit
import com.shahdullah.nomatune.constants.TogetherOnlineEndpointCacheKey
import com.shahdullah.nomatune.constants.TogetherServerUrlOverrideKey
import com.shahdullah.nomatune.constants.TogetherOnlineEndpointLastCheckedAtKey
import com.shahdullah.nomatune.utils.getAsync

object TogetherOnlineEndpoint {
    /**
     * Pointer file holding the relay base URL.
     *
     * It points at a small PUBLIC repository that holds nothing but this address: the
     * relay's own repo is private, so raw.githubusercontent cannot serve it anonymously.
     * Keeping the address out of the binary is what lets the server be moved for every
     * installed phone by editing one line.
     */
    private const val EndpointSourceUrl =
        "https://raw.githubusercontent.com/Shahdullah/nomatune-relay-config/main/relay-address.txt"

    private const val CacheTtlMs: Long = 6 * 60 * 60 * 1000L

    /**
     * Last-resort relay address, used only when the pointer file cannot be read.
     *
     * The pointer file is the source of truth: it lets the server move without a new build.
     * This constant exists so a first run with no network still has something to try.
     */
    private const val BuiltInRelayBaseUrl = "https://nomatune-together.hussaini240508.workers.dev"

    private val httpClient =
        HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(12, TimeUnit.SECONDS)
                    readTimeout(12, TimeUnit.SECONDS)
                    writeTimeout(12, TimeUnit.SECONDS)
                    retryOnConnectionFailure(true)
                }
            }
        }

    suspend fun baseUrlOrNull(
        dataStore: DataStore<Preferences>,
    ): String? {
        // An explicit choice in Settings wins over everything: no cache, no network, no
        // six-hour wait. This is what makes a server change testable without a rebuild.
        dataStore.getAsync(TogetherServerUrlOverrideKey)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { saved -> normalizeBaseUrl(saved)?.let { return it } }

        val now = System.currentTimeMillis()
        val cached = dataStore.getAsync(TogetherOnlineEndpointCacheKey)?.trim().orEmpty()
        val lastCheckedAt = dataStore.getAsync(TogetherOnlineEndpointLastCheckedAtKey, 0L)

        if (cached.isNotBlank() && now - lastCheckedAt < CacheTtlMs) return cached

        val fetched = fetchEndpointFromSourceOrNull()
        if (fetched != null) {
            dataStore.edit { prefs ->
                prefs[TogetherOnlineEndpointCacheKey] = fetched
                prefs[TogetherOnlineEndpointLastCheckedAtKey] = now
            }
            return fetched
        }

        // The pointer file could not be read (offline, or the file is missing). Fall back to
        // the address compiled into this build rather than reporting that online Together
        // has no server at all: the app should still work on a plane, and on the day the
        // pointer file is wrong.
        if (cached.isNotBlank()) {
            dataStore.edit { prefs ->
                prefs[TogetherOnlineEndpointLastCheckedAtKey] = now
            }
            return cached
        }

        dataStore.edit { prefs ->
            prefs[TogetherOnlineEndpointLastCheckedAtKey] = now
        }
        return normalizeBaseUrl(BuiltInRelayBaseUrl)
    }

    /** Accepts only a well-formed http(s) base URL. */
    private fun normalizeBaseUrl(raw: String): String? {
        val candidate = raw.trim().trimEnd('/')
        if (candidate.isBlank()) return null
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        val scheme = uri.scheme?.trim()?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        if (uri.host?.trim().isNullOrBlank()) return null
        return candidate
    }

    private suspend fun fetchEndpointFromSourceOrNull(): String? {
        val text =
            runCatching { httpClient.get(EndpointSourceUrl).bodyAsText() }
                .getOrNull()
                ?.trim()
                .orEmpty()
        if (text.isBlank()) return null

        val candidate =
            // Comment lines start with '#', so the file can explain itself without the
            // explanation being mistaken for an address.
            text.lineSequence()
                .map { it.trim() }
                .firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                ?: return null

        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        val scheme = uri.scheme?.trim()?.lowercase()
        if (scheme != "http" && scheme != "https") return null
        val host = uri.host?.trim().orEmpty()
        if (host.isBlank()) return null

        return candidate.trimEnd('/')
    }

    /**
     * Puts the session key on the socket URL.
     *
     * The relay decides who a socket belongs to from `key` in the query string, and it
     * refuses an upgrade whose key is neither the room's host key nor its guest key. A URL
     * that was built from the session alone - `/v1/together/ws?sid=...` - therefore arrived
     * with an empty key, was counted as one more device instead of as the phone it already
     * knew, and came back `409 Conflict`: "Expected HTTP 101 response but was '409
     * Conflict'". Every socket this app opens has to carry its key.
     */
    fun withSessionKey(
        url: String,
        sessionKey: String,
    ): String {
        val trimmed = url.trim()
        val key = sessionKey.trim()
        if (key.isBlank()) return trimmed
        // Drop any key the URL already carries so the current one always wins.
        val withoutKey =
            trimmed
                .split("?", limit = 2)
                .let { parts ->
                    if (parts.size < 2) {
                        trimmed
                    } else {
                        val kept =
                            parts[1]
                                .split("&")
                                .filter { it.isNotBlank() && !it.startsWith("key=") }
                        if (kept.isEmpty()) parts[0] else "${parts[0]}?${kept.joinToString("&")}"
                    }
                }
        val joinSeparator =
            when {
                withoutKey.contains("?") -> "&"
                else -> "?"
            }
        return "$withoutKey${joinSeparator}key=${java.net.URLEncoder.encode(key, "UTF-8")}"
    }

    fun onlineWebSocketUrlOrNull(
        rawWsUrl: String,
        baseUrl: String,
    ): String? {
        val derived = deriveWebSocketUrlFromBaseUrl(baseUrl) ?: return null
        val normalized = normalizeWebSocketUrl(rawWsUrl, baseUrl) ?: return derived

        val host =
            runCatching { URI(normalized).host }.getOrNull()?.trim()?.lowercase()
                ?: return derived
        if (host == "localhost" || host == "127.0.0.1" || host == "0.0.0.0") return derived

        val baseHost =
            runCatching { URI(baseUrl.trim()).host }.getOrNull()?.trim()?.lowercase()
        if (baseHost != null && isIpv4Address(baseHost) && !isIpv4Address(host)) return derived

        return normalized
    }

    private fun isIpv4Address(host: String): Boolean {
        val parts = host.split('.')
        if (parts.size != 4) return false
        return parts.all { part ->
            val n = part.toIntOrNull() ?: return@all false
            n in 0..255 && part == n.toString()
        }
    }

    private fun deriveWebSocketUrlFromBaseUrl(
        baseUrl: String,
    ): String? {
        val uri = runCatching { URI(baseUrl.trim()) }.getOrNull() ?: return null
        val host = uri.host?.trim()?.ifBlank { null } ?: return null
        val scheme = uri.scheme?.trim()?.lowercase()
        val wsScheme = if (scheme == "https") "wss" else "ws"

        val portPart = if (uri.port != -1 && uri.port != 80 && uri.port != 443) ":${uri.port}" else ""
        val normalizedPath =
            uri.path
                ?.trim()
                ?.trimEnd('/')
                .orEmpty()
                .let { if (it.endsWith("/v1")) it else "$it/v1" }

        return "$wsScheme://$host$portPart$normalizedPath/together/ws"
    }

    private fun normalizeWebSocketUrl(
        raw: String,
        baseUrl: String,
    ): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        if (trimmed.startsWith("ws://") || trimmed.startsWith("wss://")) return trimmed
        if (trimmed.startsWith("http://")) return "ws://${trimmed.removePrefix("http://")}"
        if (trimmed.startsWith("https://")) return "wss://${trimmed.removePrefix("https://")}"
        if (trimmed.startsWith("/")) {
            val baseUri = runCatching { URI(baseUrl.trim()) }.getOrNull() ?: return null
            val host = baseUri.host?.trim()?.ifBlank { null } ?: return null
            val scheme = baseUri.scheme?.trim()?.lowercase()
            val wsScheme = if (scheme == "https") "wss" else "ws"
            val portPart = if (baseUri.port != -1 && baseUri.port != 80 && baseUri.port != 443) ":${baseUri.port}" else ""
            val basePath = baseUri.path?.trim()?.trimEnd('/').orEmpty()
            return "$wsScheme://$host$portPart$basePath$trimmed"
        }

        val baseScheme = runCatching { URI(baseUrl.trim()).scheme?.trim()?.lowercase() }.getOrNull()
        val wsScheme = if (baseScheme == "https") "wss" else "ws"
        return "$wsScheme://$trimmed"
    }
}
