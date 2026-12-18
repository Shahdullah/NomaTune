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

package com.shahdullah.nomatune.playback

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Section E: a small ring buffer of playback diagnostics.
 *
 * Every line is stamped with the time, the song id, the error type (or the
 * stream-resolve outcome) and the network the device was on, so a shared log
 * answers "what song, what broke, where was I, when" without logcat. The
 * buffer keeps the last 200 lines — that is exactly what gets shared.
 */
object PlaybackLog {
    private const val MAX_LINES = 200
    private val lock = Any()
    private val lines = ArrayDeque<String>()

    /** Record one playback event. Safe to call from any thread. */
    fun record(context: Context, songId: String?, errorType: String, detail: String? = null) {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
        val line = buildString {
            append(timestamp)
            append(" | song=").append(songId ?: "-")
            append(" | error=").append(errorType)
            append(" | net=").append(networkType(context))
            if (!detail.isNullOrBlank()) {
                append(" | ").append(detail.replace('\n', ' ').take(400))
            }
        }
        synchronized(lock) {
            lines.addLast(line)
            while (lines.size > MAX_LINES) lines.removeFirst()
        }
    }

    /** The last [maxLines] recorded lines, newest last, newline separated. */
    fun tail(maxLines: Int): String = synchronized(lock) {
        lines.takeLast(maxLines.coerceIn(0, MAX_LINES)).joinToString("\n")
    }

    /** Full share payload: header plus every retained line (max 200). */
    fun shareText(): String = synchronized(lock) {
        buildString {
            appendLine("NomaTune playback log — last ${lines.size} of $MAX_LINES lines")
            lines.forEach { appendLine(it) }
        }
    }

    private fun networkType(context: Context): String {
        val manager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return "unknown"
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return "none"
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            else -> "other"
        }
    }
}
