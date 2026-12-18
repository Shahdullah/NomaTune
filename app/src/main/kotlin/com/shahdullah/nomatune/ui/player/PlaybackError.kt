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

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.shahdullah.nomatune.ui.player

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.PlaybackException
import android.widget.Toast
import com.shahdullah.nomatune.BuildConfig
import com.shahdullah.nomatune.MainActivity
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.playback.PlaybackLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.shahdullah.nomatune.constants.DataSyncIdKey
import com.shahdullah.nomatune.constants.InnerTubeCookieKey
import com.shahdullah.nomatune.innertube.utils.hasYouTubeLoginCookie
import com.shahdullah.nomatune.utils.openYouTubeMusicUrl
import com.shahdullah.nomatune.utils.rememberPreference

@Composable
fun PlaybackError(
    error: PlaybackException,
    retry: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val fallbackUnknown = stringResource(R.string.error_unknown)
    val fallbackNoInternet = stringResource(R.string.error_no_internet)
    val fallbackTimeout = stringResource(R.string.error_timeout)
    val fallbackNoStream = stringResource(R.string.error_no_stream)
    val fallbackMalformedStream = stringResource(R.string.error_malformed_stream)
    val retryText = stringResource(R.string.retry)
    val copyText = stringResource(R.string.copy)
    val copiedText = stringResource(R.string.copied)
    val openYouTubeMusicText = stringResource(R.string.open_youtube_music)
    val loginText = stringResource(R.string.login)
    val signInToYouTubeMusicText = stringResource(R.string.login)
    val couldNotOpenYouTubeMusicText = stringResource(R.string.could_not_open_youtube_music)
    val errorInfo = remember(error) { error.toPlaybackErrorInfo() }
    val httpCode = errorInfo.httpCode
    val innerTubeCookie by rememberPreference(InnerTubeCookieKey, "")
    val dataSyncId by rememberPreference(DataSyncIdKey, "")
    // Anonymous playback is the default and expected path: songs stream without
    // signing in, exactly like upstream ArchiveTune. Only fall back to a login
    // prompt when the track itself cannot be played anonymously (age-gated,
    // private, members-only), so a transient stream failure never bullies the
    // user into signing in. A signed-out failure therefore offers Retry first.
    val isSignedIn = hasYouTubeLoginCookie(innerTubeCookie) && dataSyncId.isNotBlank()
    val requiresSignIn =
        errorInfo.kind == PlaybackErrorKind.ConfirmationRequired && isSignedIn
    val anonymousUnavailable =
        errorInfo.kind == PlaybackErrorKind.ConfirmationRequired && !isSignedIn
    val title =
        when {
            anonymousUnavailable -> stringResource(R.string.sign_in_required_title)
            errorInfo.kind == PlaybackErrorKind.LoginRefreshRequired -> stringResource(R.string.playback_login_refresh_required)
            errorInfo.kind == PlaybackErrorKind.ConfirmationRequired -> stringResource(R.string.playback_confirmation_required)
            else -> fallbackUnknown
        }
    val reason =
        when {
            anonymousUnavailable -> stringResource(R.string.sign_in_required_reason)
            errorInfo.kind == PlaybackErrorKind.LoginRefreshRequired -> stringResource(R.string.playback_requires_youtube_music_login_refresh)
            errorInfo.kind == PlaybackErrorKind.ConfirmationRequired -> stringResource(R.string.playback_requires_youtube_music_confirmation)
            errorInfo.kind == PlaybackErrorKind.NoInternet -> fallbackNoInternet
            errorInfo.kind == PlaybackErrorKind.Timeout -> fallbackTimeout
            errorInfo.kind == PlaybackErrorKind.NoStream -> fallbackNoStream
            errorInfo.kind == PlaybackErrorKind.MalformedStream -> fallbackMalformedStream
            errorInfo.kind == PlaybackErrorKind.Decoder -> "$fallbackUnknown (code ${error.errorCode})"
            errorInfo.kind == PlaybackErrorKind.Http -> "$fallbackUnknown (HTTP $httpCode)"
            else -> error.cause?.message?.takeIf { it.isNotBlank() }
                ?: error.message?.takeIf { it.isNotBlank() }
                ?: fallbackUnknown
        }

    val details =
        remember(error, reason, httpCode) {
            buildString {
                appendLine(reason)
                appendLine("Code: ${error.errorCode}")
                if (httpCode != null) appendLine("HTTP: $httpCode")

                val rootMessage = error.message?.trim().orEmpty()
                if (rootMessage.isNotBlank() && rootMessage != reason) {
                    appendLine()
                    appendLine("Message: $rootMessage")
                }

                var t: Throwable? = error.cause
                var depth = 0
                while (t != null && depth < 6) {
                    val name = t.javaClass.simpleName.ifBlank { t.javaClass.name }
                    val msg = t.message?.trim().orEmpty()
                    appendLine()
                    appendLine("Cause: $name${if (msg.isNotBlank()) ": $msg" else ""}")
                    t = t.cause
                    depth++
                }
            }.trim()
        }

        // Section E: one tap opens a GitHub issue pre-filled with this failure
        // and the recent playback log.
        val reportUrl = remember(error, details) { buildReportUrl(error, details) }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.86f),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.info),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.06f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.92f),
                    modifier = Modifier.padding(12.dp),
                    maxLines = 12,
                    overflow = TextOverflow.Clip,
                )
            }

            // Signed-out users get Retry first; signing in stays optional and is
            // only offered when the track genuinely needs an account.
            val recoveryUrl =
                errorInfo.loginRecoveryUrl ?: if (anonymousUnavailable) YOUTUBE_MUSIC_LOGIN_URL else null
            val recoveryAction =
                when {
                    anonymousUnavailable -> PlaybackRecoveryAction.RefreshLogin
                    requiresSignIn && errorInfo.loginRecoveryUrl != null -> PlaybackRecoveryAction.RefreshLogin
                    else -> errorInfo.recoveryAction
                }
            if (recoveryUrl != null && recoveryAction != null) {
                Button(
                    onClick = {
                        when (recoveryAction) {
                            PlaybackRecoveryAction.RefreshLogin -> {
                                val deepLink = Uri.parse("nomatune://login?url=${Uri.encode(recoveryUrl)}")
                                val loginIntent =
                                    Intent(Intent.ACTION_VIEW, deepLink, context, MainActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                        addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                                    }
                                runCatching { context.startActivity(loginIntent) }
                            }
                            PlaybackRecoveryAction.OpenYouTubeMusic -> {
                                if (!context.openYouTubeMusicUrl(recoveryUrl)) {
                                    Toast.makeText(context, couldNotOpenYouTubeMusicText, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onErrorContainer,
                            contentColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(
                        text = when (recoveryAction) {
                            PlaybackRecoveryAction.RefreshLogin ->
                                if (anonymousUnavailable) signInToYouTubeMusicText else loginText
                            PlaybackRecoveryAction.OpenYouTubeMusic -> openYouTubeMusicText
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = retry,
                    modifier = if (recoveryAction == null) Modifier.weight(1f) else Modifier,
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = retryText)
                }

                Button(
                    onClick = {
                        clipboard.setText(AnnotatedString(details))
                        Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                    },
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.select_all),
                        contentDescription = null,
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                    Text(text = copyText)
                }
            }

            OutlinedButton(
                onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(reportUrl))) }
                },
                modifier = Modifier.fillMaxWidth(),
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.report))
            }
        }
    }
}

/** Section E: pre-filled GitHub issue for a playback failure. */
private fun buildReportUrl(error: PlaybackException, details: String): String =
    Uri.Builder()
        .scheme("https")
        .authority("github.com")
        .appendPath("Shahdullah")
        .appendPath("nomatune-nightly")
        .appendPath("issues")
        .appendPath("new")
        .appendQueryParameter("title", "Playback failed: ${error.errorCodeName}")
        .appendQueryParameter(
            "body",
            buildString {
                appendLine("### Playback failure")
                appendLine("- App: ${BuildConfig.VERSION_NAME}")
                appendLine(
                    "- Time: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()),
                )
                appendLine()
                appendLine(details)
                appendLine()
                appendLine("Playback log (last 30 lines):")
                appendLine(PlaybackLog.tail(30))
            // Keep the pre-filled URL comfortably under GitHub's limits.
            }.take(6_000),
        )
        .build()
        .toString()

private const val YOUTUBE_MUSIC_LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?continue=https%3A%2F%2Fmusic.youtube.com"
