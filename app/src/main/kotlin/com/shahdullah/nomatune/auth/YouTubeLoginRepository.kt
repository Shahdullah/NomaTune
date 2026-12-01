/*
 * NomaTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.shahdullah.nomatune.auth

import android.content.Context
import androidx.datastore.preferences.core.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import com.shahdullah.nomatune.constants.AccountChannelHandleKey
import com.shahdullah.nomatune.constants.AccountEmailKey
import com.shahdullah.nomatune.constants.AccountNameKey
import com.shahdullah.nomatune.constants.DataSyncIdKey
import com.shahdullah.nomatune.constants.InnerTubeCookieKey
import com.shahdullah.nomatune.constants.PoTokenGvsKey
import com.shahdullah.nomatune.constants.PoTokenKey
import com.shahdullah.nomatune.constants.PoTokenPlayerKey
import com.shahdullah.nomatune.constants.SavedAccountsKey
import com.shahdullah.nomatune.constants.SelectedYtmPlaylistsKey
import com.shahdullah.nomatune.constants.VisitorDataKey
import com.shahdullah.nomatune.constants.WebClientPoTokenEnabledKey
import com.shahdullah.nomatune.constants.YtmSyncKey
import com.shahdullah.nomatune.innertube.PlaybackAuthState
import com.shahdullah.nomatune.innertube.YouTube
import com.shahdullah.nomatune.innertube.models.AccountInfo
import com.shahdullah.nomatune.innertube.utils.hasYouTubeLoginCookie
import com.shahdullah.nomatune.innertube.utils.hasCompleteYouTubeLoginCookies
import com.shahdullah.nomatune.playback.stream.ResolveAudioStreamUseCase
import com.shahdullah.nomatune.utils.SavedAccount
import com.shahdullah.nomatune.utils.dataStore
import com.shahdullah.nomatune.utils.decodeSavedAccounts
import com.shahdullah.nomatune.utils.encodeSavedAccounts
import com.shahdullah.nomatune.utils.putAccountSessionIndex
import com.shahdullah.nomatune.utils.toPlaybackAuthState
import javax.inject.Inject
import javax.inject.Singleton

data class YouTubeLoginSession(
    val authState: PlaybackAuthState,
    val accountName: String,
    val accountEmail: String,
    val accountChannelHandle: String,
)

data class AccountIdentity(
    val isLoggedIn: Boolean,
    val name: String,
    val email: String,
)

class MissingYouTubeDataSyncIdException : IllegalStateException("YouTube DataSyncId is missing")

@Singleton
class YouTubeLoginRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val resolveAudioStream: ResolveAudioStreamUseCase,
    ) {
        fun observeAccountIdentity(): Flow<AccountIdentity> =
            context.dataStore.data
                .map { preferences ->
                    AccountIdentity(
                        isLoggedIn = hasYouTubeLoginCookie(preferences[InnerTubeCookieKey]),
                        name = preferences[AccountNameKey].orEmpty(),
                        email = preferences[AccountEmailKey].orEmpty(),
                    )
                }.distinctUntilChanged()

        suspend fun completeLogin(
            cookie: String,
            visitorData: String?,
            dataSyncId: String?,
            accountIndex: Int?,
        ): Result<YouTubeLoginSession> =
            withContext(Dispatchers.IO) {
                runCatchingPreservingCancellation {
                    val normalizedCookie = cookie.trim()
                    check(hasYouTubeLoginCookie(normalizedCookie)) { "YouTube login cookie is missing" }
                    check(hasCompleteYouTubeLoginCookies(normalizedCookie)) { "YouTube login cookies are incomplete" }

                    val initialAuthState =
                        PlaybackAuthState(
                            cookie = normalizedCookie,
                            visitorData = visitorData,
                            dataSyncId = dataSyncId,
                            accountIndex = accountIndex,
                        ).normalized()
                    val verificationAuthState = initialAuthState.copy(dataSyncId = null).withResolvedAccountIndex()
                    YouTube.authState = verificationAuthState

                    val accountInfo = YouTube.accountInfo().getOrThrow()

                    val resolvedDataSyncId = resolveRequiredDataSyncId(initialAuthState.dataSyncId)
                    val resolvedAuthState = verificationAuthState.copy(dataSyncId = resolvedDataSyncId).normalized()
                    YouTube.authState = resolvedAuthState

                    persistLoginSession(
                        authState = resolvedAuthState,
                        accountInfo = accountInfo,
                    )
                    resolveAudioStream.invalidateSession()

                    YouTubeLoginSession(
                        authState = resolvedAuthState,
                        accountName = accountInfo.name,
                        accountEmail = accountInfo.email.orEmpty(),
                        accountChannelHandle = accountInfo.channelHandle.orEmpty(),
                    )
                }
            }

        suspend fun switchSavedAccount(account: SavedAccount): Result<PlaybackAuthState> =
            withContext(Dispatchers.IO) {
                runCatchingPreservingCancellation {
                    check(hasYouTubeLoginCookie(account.innerTubeCookie)) { "Saved account login cookie is missing" }
                    check(hasCompleteYouTubeLoginCookies(account.innerTubeCookie)) {
                        "Saved account login cookies are incomplete"
                    }

                    val initialAuthState =
                        PlaybackAuthState(
                            cookie = account.innerTubeCookie,
                            visitorData = account.visitorData,
                            dataSyncId = account.dataSyncId,
                            accountIndex = account.accountIndex,
                        ).normalized().withResolvedAccountIndex()
                    YouTube.authState = initialAuthState

                    val resolvedDataSyncId = resolveRequiredDataSyncId(initialAuthState.dataSyncId)
                    val resolvedAuthState = initialAuthState.copy(dataSyncId = resolvedDataSyncId).normalized()
                    YouTube.authState = resolvedAuthState

                    context.dataStore.edit { preferences ->
                        preferences[InnerTubeCookieKey] = account.innerTubeCookie
                        preferences.putAccountSessionIndex(resolvedAuthState.accountIndex)
                        account.visitorData
                            .normalizeAuthValue()
                            ?.let { preferences[VisitorDataKey] = it }
                            ?: preferences.remove(VisitorDataKey)
                        preferences[DataSyncIdKey] = resolvedDataSyncId
                        preferences[AccountNameKey] = account.name
                        preferences[AccountEmailKey] = account.email
                        preferences[AccountChannelHandleKey] = account.channelHandle
                        preferences.remove(PoTokenKey)
                        preferences.remove(PoTokenGvsKey)
                        preferences.remove(PoTokenPlayerKey)
                        preferences[WebClientPoTokenEnabledKey] = false
                        preferences[YtmSyncKey] = account.ytmSync
                        preferences[SelectedYtmPlaylistsKey] = account.selectedYtmPlaylists

                        val savedAccounts = decodeSavedAccounts(preferences[SavedAccountsKey].orEmpty())
                        val repairedAccounts =
                            savedAccounts.map { savedAccount ->
                                if (savedAccount.id == account.id &&
                                    (
                                        savedAccount.dataSyncId != resolvedDataSyncId ||
                                            savedAccount.accountIndex != resolvedAuthState.accountIndex
                                    )
                                ) {
                                    savedAccount.copy(
                                        dataSyncId = resolvedDataSyncId,
                                        accountIndex = resolvedAuthState.accountIndex,
                                    )
                                } else {
                                    savedAccount
                                }
                            }
                        if (repairedAccounts != savedAccounts) {
                            preferences[SavedAccountsKey] = encodeSavedAccounts(repairedAccounts)
                        }
                    }

                    resolveAudioStream.invalidateSession()
                    context.dataStore.data
                        .first()
                        .toPlaybackAuthState()
                }
            }

        suspend fun saveLoginContext(
            visitorData: String? = null,
            dataSyncId: String? = null,
        ) {
            withContext(Dispatchers.IO) {
                val normalizedVisitorData = visitorData.normalizeAuthValue()
                val normalizedDataSyncId = dataSyncId.normalizeDataSyncId()
                if (normalizedVisitorData == null && normalizedDataSyncId == null) return@withContext

                context.dataStore.edit { preferences ->
                    normalizedVisitorData?.let { preferences[VisitorDataKey] = it }
                    normalizedDataSyncId?.let { preferences[DataSyncIdKey] = it }
                }

                normalizedVisitorData?.let { YouTube.visitorData = it }
                normalizedDataSyncId?.let { YouTube.dataSyncId = it }
            }
        }

        private suspend fun persistLoginSession(
            authState: PlaybackAuthState,
            accountInfo: AccountInfo,
        ) {
            val dataSyncId = authState.dataSyncId ?: throw MissingYouTubeDataSyncIdException()
            context.dataStore.edit { preferences ->
                preferences[InnerTubeCookieKey] = authState.cookie.orEmpty()
                preferences.putAccountSessionIndex(authState.accountIndex)
                authState.visitorData
                    ?.let { preferences[VisitorDataKey] = it }
                    ?: preferences.remove(VisitorDataKey)
                preferences[DataSyncIdKey] = dataSyncId
                preferences[AccountNameKey] = accountInfo.name
                preferences[AccountEmailKey] = accountInfo.email.orEmpty()
                preferences[AccountChannelHandleKey] = accountInfo.channelHandle.orEmpty()
                preferences.remove(PoTokenKey)
                preferences.remove(PoTokenGvsKey)
                preferences.remove(PoTokenPlayerKey)
                preferences[WebClientPoTokenEnabledKey] = false
            }
        }

        private suspend fun PlaybackAuthState.withResolvedAccountIndex(): PlaybackAuthState {
            if (accountIndex != null) return this
            val resolvedAccountIndex =
                YouTube
                    .accountSessionIndex(this)
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull()
            return copy(accountIndex = resolvedAccountIndex).normalized()
        }

        private suspend fun resolveRequiredDataSyncId(candidate: String?): String {
            val networkDataSyncId =
                YouTube
                    .accountDataSyncId()
                    .onFailure { if (it is CancellationException) throw it }
                    .getOrNull()
                    .normalizeDataSyncId()

            return networkDataSyncId
                ?: candidate.normalizeDataSyncId()
                ?: throw MissingYouTubeDataSyncIdException()
        }
    }

class CompleteYouTubeLoginUseCase
    @Inject
    constructor(
        private val repository: YouTubeLoginRepository,
    ) {
        suspend operator fun invoke(
            cookie: String,
            visitorData: String?,
            dataSyncId: String?,
            accountIndex: Int?,
        ): Result<YouTubeLoginSession> =
            repository.completeLogin(
                cookie = cookie,
                visitorData = visitorData,
                dataSyncId = dataSyncId,
                accountIndex = accountIndex,
            )
    }

class SwitchSavedYouTubeAccountUseCase
    @Inject
    constructor(
        private val repository: YouTubeLoginRepository,
    ) {
        suspend operator fun invoke(account: SavedAccount): Result<PlaybackAuthState> = repository.switchSavedAccount(account)
    }

class UpdateYouTubeLoginContextUseCase
    @Inject
    constructor(
        private val repository: YouTubeLoginRepository,
    ) {
        suspend operator fun invoke(
            visitorData: String? = null,
            dataSyncId: String? = null,
        ) {
            repository.saveLoginContext(
                visitorData = visitorData,
                dataSyncId = dataSyncId,
            )
        }
    }

private suspend inline fun <T> runCatchingPreservingCancellation(crossinline block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (throwable: Throwable) {
        if (throwable is CancellationException) throw throwable
        Result.failure(throwable)
    }

private fun String?.normalizeAuthValue(): String? {
    val trimmed = this?.trim()
    return trimmed?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
}

private fun String?.normalizeDataSyncId(): String? = PlaybackAuthState(dataSyncId = this).normalized().dataSyncId
