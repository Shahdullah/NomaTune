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

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import com.shahdullah.nomatune.utils.dataStore
import com.shahdullah.nomatune.utils.getAsync

@Serializable
data class TogetherOnlineCreateSessionRequest(
    val hostDisplayName: String,
    val settings: TogetherRoomSettings,
    /** Total devices allowed, host included: 2..10. */
    val maxMembers: Int = 10,
)

@Serializable
data class TogetherOnlineCreateSessionResponse(
    val sessionId: String,
    val code: String,
    val hostKey: String,
    val guestKey: String,
    val wsUrl: String,
    val settings: TogetherRoomSettings,
    val maxMembers: Int = 10,
)

@Serializable
data class TogetherOnlineResolveRequest(
    val code: String,
)

@Serializable
data class TogetherOnlineResolveResponse(
    val sessionId: String,
    val guestKey: String,
    val wsUrl: String,
    val settings: TogetherRoomSettings,
)

class TogetherOnlineApiException(
    message: String,
    val statusCode: Int? = null,
    cause: Throwable? = null,
    /**
     * The message the relay chose, when it sent one.
     *
     * The relay words its refusals for people ("You have created a lot of rooms in the last
     * hour..."), and showing that verbatim is better than mapping every status code to a
     * generic sentence here.
     */
    val serverMessage: String? = null,
) : Exception(message, cause)

/** Shown when neither the build nor Settings has a relay password. */
private const val MissingTokenMessage =
    "No relay password on this build. Set it in Settings -> Nomatune Together -> Relay password."

/** Reads a password typed into Settings, which overrides the one compiled into the build. */
private suspend fun togetherTokenOverrideOrNull(): String? =
    runCatching {
        com.shahdullah.nomatune.App.instance.dataStore
            .getAsync(com.shahdullah.nomatune.constants.TogetherBearerTokenOverrideKey)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }.getOrNull()

class TogetherOnlineApi(
    private val baseUrl: String,
    private val bearerToken: String? = null,
) {
    private val v1BaseUrl: String =
        baseUrl
            .trimEnd('/')
            .let { if (it.endsWith("/v1")) it else "$it/v1" }

    private val json =
        Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }

    private val client =
        HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(15, TimeUnit.SECONDS)
                    readTimeout(15, TimeUnit.SECONDS)
                    writeTimeout(15, TimeUnit.SECONDS)
                    retryOnConnectionFailure(true)
                }
            }
        }

    private suspend fun <T> withRetry(
        maxAttempts: Int = 2,
        initialDelayMs: Long = 800,
        block: suspend () -> T,
    ): T {
        var lastException: Throwable? = null
        for (attempt in 1..maxAttempts) {
            try {
                return block()
            } catch (t: Throwable) {
                lastException = t
                if (attempt < maxAttempts && isRetryable(t)) {
                    delay(initialDelayMs * attempt)
                } else {
                    throw t
                }
            }
        }
        throw lastException!!
    }

    private fun isRetryable(t: Throwable): Boolean {
        // A refusal from the relay is final. Retrying a 429 would spend the caller's
        // allowance twice on one tap and make the limit feel half as generous.
        if (t is TogetherOnlineApiException && t.statusCode != null) return false
        val root = generateSequence(t) { it.cause }.lastOrNull() ?: t
        return root is java.net.SocketTimeoutException ||
            root is java.net.ConnectException ||
            root is java.io.IOException
    }

    @Serializable
    private data class TogetherOnlineErrorResponse(
        val ok: Boolean? = null,
        val error: String? = null,
        val code: String? = null,
    )

    /** Builds the exception for a failed response, keeping the relay's own wording. */
    private fun responseException(status: Int, rawBody: String): TogetherOnlineApiException {
        val parsed =
            runCatching { json.decodeFromString(TogetherOnlineErrorResponse.serializer(), rawBody) }
                .getOrNull()
                ?.error
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        return TogetherOnlineApiException(
            message = parsed ?: errorMessageFromResponse(status, rawBody),
            statusCode = status,
            serverMessage = parsed,
        )
    }

    private fun errorMessageFromResponse(
        status: Int,
        rawBody: String,
    ): String {
        val parsedError =
            runCatching { json.decodeFromString(TogetherOnlineErrorResponse.serializer(), rawBody) }
                .getOrNull()
        val specific = parsedError?.error?.trim()?.takeIf { it.isNotBlank() }
        if (specific != null) return specific
        return when (status) {
            400 -> "Bad request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Session not found"
            429 -> "Too many requests, please try again later"
            in 500..599 -> "Server error ($status)"
            else -> "Unexpected response ($status)"
        }
    }

    /**
     * The relay password, from the build or from what the user typed in Settings.
     *
     * A build made without the token (or a token added later to a repo whose build had
     * already started) used to fail with "Together token is missing" and nothing else,
     * which reads like a bug in the app. The Settings value now wins if it is set, and the
     * message says what to do.
     */
    private suspend fun normalizedBearerTokenOrNull(): String? =
        togetherTokenOverrideOrNull() ?: bearerToken?.trim()?.takeIf { it.isNotBlank() }

    suspend fun createSession(
        hostDisplayName: String,
        settings: TogetherRoomSettings,
        maxMembers: Int = 10,
    ): TogetherOnlineCreateSessionResponse =
        withRetry {
            val token = normalizedBearerTokenOrNull() ?: throw TogetherOnlineApiException(MissingTokenMessage)
            val payload =
                json.encodeToString(
                    TogetherOnlineCreateSessionRequest.serializer(),
                    TogetherOnlineCreateSessionRequest(
                        hostDisplayName = hostDisplayName,
                        settings = settings,
                        maxMembers = maxMembers.coerceIn(2, 10),
                    ),
                )
            val resp =
                client.post("$v1BaseUrl/together/sessions") {
                    header("Authorization", "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(payload)
                }
            val status = resp.status.value
            val raw = resp.bodyAsText()
            if (status !in 200..299) throw responseException(status, raw)
            json.decodeFromString(TogetherOnlineCreateSessionResponse.serializer(), raw)
        }

    suspend fun resolveCode(
        code: String,
    ): TogetherOnlineResolveResponse =
        withRetry {
            val token = normalizedBearerTokenOrNull() ?: throw TogetherOnlineApiException(MissingTokenMessage)
            val payload =
                json.encodeToString(
                    TogetherOnlineResolveRequest.serializer(),
                    TogetherOnlineResolveRequest(code = code.trim()),
                )
            val resp =
                client.post("$v1BaseUrl/together/sessions/resolve") {
                    header("Authorization", "Bearer $token")
                    contentType(ContentType.Application.Json)
                    setBody(payload)
                }
            val status = resp.status.value
            val raw = resp.bodyAsText()
            if (status !in 200..299) throw responseException(status, raw)
            json.decodeFromString(TogetherOnlineResolveResponse.serializer(), raw)
        }
}
