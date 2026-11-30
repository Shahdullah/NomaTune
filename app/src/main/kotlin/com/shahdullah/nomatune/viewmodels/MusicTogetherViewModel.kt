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

package com.shahdullah.nomatune.viewmodels

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.playback.MusicService
import com.shahdullah.nomatune.together.AttachMusicTogetherServiceUseCase
import com.shahdullah.nomatune.together.MusicTogetherConnectionMode
import com.shahdullah.nomatune.together.MusicTogetherPreferences
import com.shahdullah.nomatune.together.MusicTogetherSessionActionsUseCase
import com.shahdullah.nomatune.together.MusicTogetherSnapshot
import com.shahdullah.nomatune.together.ObserveMusicTogetherStateUseCase
import com.shahdullah.nomatune.together.TogetherLink
import com.shahdullah.nomatune.together.TogetherRole
import com.shahdullah.nomatune.together.TogetherRoomSettings
import com.shahdullah.nomatune.together.TogetherRoomState
import com.shahdullah.nomatune.together.TogetherSessionState
import com.shahdullah.nomatune.together.UpdateMusicTogetherPreferencesUseCase
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject
import androidx.datastore.preferences.core.edit
import com.shahdullah.nomatune.utils.getAsync
import com.shahdullah.nomatune.utils.dataStore

sealed interface MusicTogetherScreenState {
    data object Loading : MusicTogetherScreenState

    data class Success(
        val model: MusicTogetherUiModel,
    ) : MusicTogetherScreenState

    data object Empty : MusicTogetherScreenState

    data class Error(
        @StringRes val messageResId: Int,
    ) : MusicTogetherScreenState
}

@Immutable
data class MusicTogetherUiModel(
    val showWelcomeDialog: Boolean,
    val welcomeDontShowAgain: Boolean,
    val dialog: MusicTogetherDialogUiState,
    val status: MusicTogetherStatusUiModel,
    val sessionShare: MusicTogetherSessionShareUiModel?,
    val playback: MusicTogetherPlaybackUiModel,
    val host: MusicTogetherHostUiModel,
    val join: MusicTogetherJoinUiModel,
    val participants: MusicTogetherParticipantUiModels,
    val activityLog: MusicTogetherActivityLogUiModels,
    /**
     * Guests waiting for this phone to let them in. Rendered as an Approve / Reject row at
     * the top of the party, because a request that only lived in the participant list could
     * be missed and the host saw the guest playing music with nothing to tap.
     */
    val pendingApprovals: List<MusicTogetherPendingApprovalUiModel> = emptyList(),
)

@Immutable
data class MusicTogetherPendingApprovalUiModel(
    val id: String,
    val name: String,
)

@Immutable
sealed interface MusicTogetherDialogUiState {
    data object None : MusicTogetherDialogUiState

    data class DisplayName(
        val initialValue: String,
    ) : MusicTogetherDialogUiState

    data class Port(
        val initialValue: String,
    ) : MusicTogetherDialogUiState

    /**
     * The relay password.
     *
     * It is stored on the phone and overrides the one compiled into the build, so a build
     * that shipped without the token can still join a party without waiting for a release.
     */
    data class Join(
        val initialValue: String,
        @StringRes val placeholderResId: Int,
        val onlineMode: Boolean,
    ) : MusicTogetherDialogUiState

    data class KickParticipant(
        val participantId: String,
        val participantName: String,
    ) : MusicTogetherDialogUiState

    data class BanParticipant(
        val participantId: String,
        val participantName: String,
    ) : MusicTogetherDialogUiState

    data class TransferHost(
        val participantId: String,
        val participantName: String,
    ) : MusicTogetherDialogUiState
}

enum class MusicTogetherPhase {
    Idle,
    Connecting,
    Live,
    WaitingApproval,
    Error,
}

@Immutable
data class MusicTogetherStatusUiModel(
    @StringRes val titleResId: Int,
    @StringRes val stateLabelResId: Int,
    val errorMessage: String?,
    @DrawableRes val iconResId: Int,
    val phase: MusicTogetherPhase,
    val onlineTransport: Boolean?,
    val connectedCount: Int,
    val active: Boolean,
    val error: Boolean,
    val waitingApproval: Boolean,
    val canLeave: Boolean,
)

@Immutable
data class MusicTogetherSessionShareUiModel(
    @StringRes val labelResId: Int,
    val value: String,
    val maxLines: Int,
    /** True when [value] is a short session code rather than a link. */
    val isCode: Boolean,
    /** "ip:port" for a party on the same Wi-Fi, when it is known. */
    val addressHint: String?,
)

@Immutable
data class MusicTogetherTrackUiModel(
    val key: String,
    val title: String,
    val artists: String?,
    val thumbnailUrl: String?,
    /** The row the party is playing right now. */
    val current: Boolean = false,
)
@Immutable
data class MusicTogetherTrackUiModels(
    private val values: List<MusicTogetherTrackUiModel>,
) {
    val size: Int get() = values.size
    val isEmpty: Boolean get() = values.isEmpty()

    operator fun get(index: Int): MusicTogetherTrackUiModel = values[index]
}

@Immutable
data class MusicTogetherPlaybackUiModel(
    val hasRoom: Boolean,
    val trackId: String?,
    val title: String?,
    val artists: String?,
    val thumbnailUrl: String?,
    val durationMs: Long,
    val positionMs: Long,
    val isPlaying: Boolean,
    @StringRes val playbackStateResId: Int,
    val queueSize: Int,
    /**
     * The party queue in the order the host is playing it, current row flagged - the same list
     * the Queue sheet shows in ArchiveTune, so a member can see what is coming and not only
     * the next three tracks.
     */
    val queue: MusicTogetherTrackUiModels = MusicTogetherTrackUiModels(emptyList()),
    val currentIndexLabel: String?,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
    val upNext: MusicTogetherTrackUiModels,
)

@Immutable
data class MusicTogetherHostUiModel(
    val onlineMode: Boolean,
    val displayName: String,
    val port: Int,
    val allowGuestsToAddTracks: Boolean,
    val allowGuestsToControlPlayback: Boolean,
    val requireHostApprovalToJoin: Boolean,
    val visible: Boolean,
    val startEnabled: Boolean,
    val loading: Boolean,
)

@Immutable
data class MusicTogetherJoinUiModel(
    val onlineMode: Boolean,
    val input: String,
    @StringRes val hintResId: Int,
    val canJoin: Boolean,
    val disabled: Boolean,
    val joined: Boolean,
    val waitingApproval: Boolean,
    val joining: Boolean,
)

@Immutable
data class MusicTogetherParticipantUiModels(
    private val values: List<MusicTogetherParticipantUiModel>,
) {
    val size: Int get() = values.size
    val isEmpty: Boolean get() = values.isEmpty()

    operator fun get(index: Int): MusicTogetherParticipantUiModel = values[index]
}

@Immutable
data class MusicTogetherParticipantUiModel(
    val id: String,
    val name: String,
    val host: Boolean,
    val pending: Boolean,
    val connected: Boolean,
    val isSelf: Boolean,
    val showApproveActions: Boolean,
    val showModerationActions: Boolean,
    val showTransferHostAction: Boolean,
)

@Immutable
data class MusicTogetherActivityLogUiModels(
    private val values: List<MusicTogetherActivityLogItemUiModel>,
) {
    val size: Int get() = values.size
    val isEmpty: Boolean get() = values.isEmpty()

    operator fun get(index: Int): MusicTogetherActivityLogItemUiModel = values[index]
}

@Immutable
data class MusicTogetherActivityLogItemUiModel(
    val id: Long,
    @DrawableRes val iconResId: Int,
    @StringRes val messageResId: Int,
    val args: List<String>,
    val timestamp: String,
    /** Who the line is about, for the lines that are about one person. */
    val participantId: String? = null,
    /** When the line was written, so a reconnect can take it back. */
    val atElapsedMs: Long? = null,
)

sealed interface MusicTogetherEffect {
    data class CopyText(
        @StringRes val labelResId: Int,
        val value: String,
    ) : MusicTogetherEffect

    data class ShareText(
        val value: String,
    ) : MusicTogetherEffect

    data class ToastMessage(
        @StringRes val messageResId: Int,
    ) : MusicTogetherEffect
}

@HiltViewModel
class MusicTogetherViewModel
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        observeMusicTogetherState: ObserveMusicTogetherStateUseCase,
        private val attachMusicTogetherService: AttachMusicTogetherServiceUseCase,
        private val updatePreferences: UpdateMusicTogetherPreferencesUseCase,
        private val sessionActions: MusicTogetherSessionActionsUseCase,
    ) : ViewModel() {
        private val hostModeOnline = MutableStateFlow(false)
        private val joinModeOnline = MutableStateFlow(false)
        private val dialog = MutableStateFlow<MusicTogetherDialogUiState>(MusicTogetherDialogUiState.None)

        /** Host + guests, 2..10. Sent to the relay when a room is created. */
        // The smallest party. Opening on 10 with a minus button was the confusing first
        // screen the user saw: the value looked wrong before anything was tapped.
        private val _partySize = MutableStateFlow(MinPartySize)
        val partySize: StateFlow<Int> = _partySize.asStateFlow()
        private val welcomeDismissedThisSession = MutableStateFlow(false)
        private val welcomeDontShowAgain = MutableStateFlow(true)
        private val activityLog = MutableStateFlow(MusicTogetherActivityLogUiModels(emptyList()))
        private val effectsFlow = MutableSharedFlow<MusicTogetherEffect>(extraBufferCapacity = 8)
        val effects = effectsFlow.asSharedFlow()

        private val logItems = ArrayDeque<MusicTogetherActivityLogItemUiModel>()

        /** How long a "left the room" line can still be taken back by the same phone returning. */
        private val RejoinTakeBackWindowMs = 20_000L
        private var nextLogId = 0L
        private var lastSessionId: String? = null
        private var lastRoomState: TogetherRoomState? = null
        private var lastStateWasError = false

        private data class StateInputs(
            val snapshot: MusicTogetherSnapshot,
            val hostOnline: Boolean,
            val joinOnline: Boolean,
            val dialogState: MusicTogetherDialogUiState,
            val welcomeDismissed: Boolean,
        )

        private val snapshots =
            observeMusicTogetherState()
                .catch { throwable ->
                    if (throwable is CancellationException) throw throwable
                    emit(
                        MusicTogetherSnapshot(
                            preferences =
                                MusicTogetherPreferences(
                                    displayName = "",
                                    port = 42117,
                                    allowGuestsToAddTracks = true,
                                    allowGuestsToControlPlayback = false,
                                    requireHostApprovalToJoin = false,
                                    lastJoinLink = "",
                                    welcomeShown = false,
                                ),
                            sessionState = TogetherSessionState.Error(message = throwable.message.orEmpty()),
                        ),
                    )
                }

        val state: StateFlow<MusicTogetherScreenState> =
            combine(
                snapshots,
                hostModeOnline,
                joinModeOnline,
                dialog,
                welcomeDismissedThisSession,
            ) { snapshot, hostOnline, joinOnline, dialogState, welcomeDismissed ->
                StateInputs(
                    snapshot = snapshot,
                    hostOnline = hostOnline,
                    joinOnline = joinOnline,
                    dialogState = dialogState,
                    welcomeDismissed = welcomeDismissed,
                )
            }.let { inputs ->
                combine(inputs, welcomeDontShowAgain, activityLog) { stateInputs, dontShowAgain, log ->
                    val screenState: MusicTogetherScreenState =
                        MusicTogetherScreenState.Success(
                            stateInputs.snapshot.toUiModel(
                                hostOnline = stateInputs.hostOnline,
                                joinOnline = stateInputs.joinOnline,
                                dialogState = stateInputs.dialogState,
                                welcomeDismissed = stateInputs.welcomeDismissed,
                                dontShowAgain = dontShowAgain,
                                log = log,
                            ),
                        )
                    screenState
                }
            }.catch { throwable ->
                if (throwable is CancellationException) throw throwable
                emit(MusicTogetherScreenState.Error(R.string.error_unknown))
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = MusicTogetherScreenState.Loading,
            )

        init {
            viewModelScope.launch {
                snapshots
                    .map { it.sessionState }
                    .distinctUntilChanged()
                    .collect { sessionState ->
                        updateActivityLog(sessionState)
                    }
            }
        }

        fun attachService(service: MusicService?) {
            attachMusicTogetherService(service)
        }

        fun setWelcomeDontShowAgain(value: Boolean) {
            welcomeDontShowAgain.value = value
        }

        fun dismissWelcomeDialog() {
            welcomeDismissedThisSession.value = true
        }

        fun confirmWelcomeDialog() {
            val dontShowAgain = welcomeDontShowAgain.value
            welcomeDismissedThisSession.value = true
            if (dontShowAgain) {
                viewModelScope.launch(Dispatchers.IO) {
                    updatePreferences.setWelcomeShown(true)
                }
            }
        }

        fun openDisplayNameDialog() {
            val model = successModel() ?: return
            dialog.value = MusicTogetherDialogUiState.DisplayName(model.host.displayName)
        }

        fun submitDisplayName(value: String) {
            val trimmed = value.trim()
            if (trimmed.isBlank()) return
            viewModelScope.launch(Dispatchers.IO) {
                updatePreferences.setDisplayName(trimmed)
            }
        }

        fun openPortDialog() {
            val model = successModel() ?: return
            dialog.value = MusicTogetherDialogUiState.Port(model.host.port.toString())
        }

        fun submitPort(value: String) {
            val port = value.trim().toIntOrNull()?.takeIf { it in 1..65535 } ?: return
            viewModelScope.launch(Dispatchers.IO) {
                updatePreferences.setPort(port)
            }
        }

        fun openJoinDialog() {
            val model = successModel() ?: return
            if (model.join.disabled || model.join.joining || model.join.joined || model.join.waitingApproval) return
            dialog.value =
                MusicTogetherDialogUiState.Join(
                    initialValue = model.join.input,
                    placeholderResId = model.join.hintResId,
                    onlineMode = model.join.onlineMode,
                )
        }

        fun submitJoinInput(value: String) {
            val model = successModel() ?: return
            val trimmed = value.trim()
            if (trimmed.isBlank()) return
            viewModelScope.launch(Dispatchers.IO) {
                updatePreferences.setLastJoinLink(trimmed)
            }
            sessionActions.joinSession(
                mode = if (model.join.onlineMode) MusicTogetherConnectionMode.ONLINE else MusicTogetherConnectionMode.LAN,
                rawInput = trimmed,
                displayName = model.host.displayName,
            )
        }

        fun dismissDialog() {
            dialog.value = MusicTogetherDialogUiState.None
        }

        fun setHostModeOnline(value: Boolean) {
            hostModeOnline.value = value
        }

        fun setJoinModeOnline(value: Boolean) {
            val model = successModel()
            if (model?.join?.disabled == true) return
            joinModeOnline.value = value
        }

        fun setAllowGuestsToAddTracks(value: Boolean) {
            viewModelScope.launch(Dispatchers.IO) {
                updatePreferences.setAllowGuestsToAddTracks(value)
            }
            pushSettingsToActiveSession(addTracks = value)
        }

        fun setAllowGuestsToControlPlayback(value: Boolean) {
            viewModelScope.launch(Dispatchers.IO) {
                updatePreferences.setAllowGuestsToControlPlayback(value)
            }
            pushSettingsToActiveSession(controlPlayback = value)
        }

        fun setRequireHostApprovalToJoin(value: Boolean) {
            viewModelScope.launch(Dispatchers.IO) {
                updatePreferences.setRequireHostApprovalToJoin(value)
            }
            pushSettingsToActiveSession(approval = value)
        }

        fun setPartySize(value: Int) {
            val next = value.coerceIn(MinPartySize, MaxPartySize)
            val previous = _partySize.value
            _partySize.value = next
            if (next == previous) return
            // Changing the size during a party has to reach the relay, otherwise the room
            // keeps the size it was created with and the extra guests are still refused.
            val model = successModel() ?: return
            if (!model.status.active || !model.host.visible) return
            sessionActions.updatePartySize(next)
        }

        fun startSession() {
            val model = successModel() ?: return
            if (!model.host.startEnabled) return
            sessionActions.startSession(
                mode = if (model.host.onlineMode) MusicTogetherConnectionMode.ONLINE else MusicTogetherConnectionMode.LAN,
                displayName = model.host.displayName,
                port = model.host.port,
                settings =
                    TogetherRoomSettings(
                        allowGuestsToAddTracks = model.host.allowGuestsToAddTracks,
                        allowGuestsToControlPlayback = model.host.allowGuestsToControlPlayback,
                        requireHostApprovalToJoin = model.host.requireHostApprovalToJoin,
                    ),
                maxMembers = _partySize.value,
            )
        }

        fun joinSession() {
            val model = successModel() ?: return
            if (!model.join.canJoin) return
            submitJoinInput(model.join.input)
        }

        fun leaveSession() {
            sessionActions.leaveSession()
        }

        fun copySessionValue(
            @StringRes labelResId: Int,
            value: String,
        ) {
            effectsFlow.tryEmit(MusicTogetherEffect.CopyText(labelResId = labelResId, value = value))
            effectsFlow.tryEmit(MusicTogetherEffect.ToastMessage(R.string.copied))
        }

        fun shareSessionValue(value: String) {
            effectsFlow.tryEmit(MusicTogetherEffect.ShareText(value))
        }

        fun approveParticipant(participantId: String) {
            sessionActions.approveParticipant(participantId, approved = true)
        }

        fun rejectParticipant(participantId: String) {
            sessionActions.approveParticipant(participantId, approved = false)
        }

        fun requestTransferHost(participantId: String) {
            val participant = successModel()?.participants?.find(participantId) ?: return
            dialog.value = MusicTogetherDialogUiState.TransferHost(participant.id, participant.name)
        }

        fun requestKickParticipant(participantId: String) {
            val participant = successModel()?.participants?.find(participantId) ?: return
            dialog.value = MusicTogetherDialogUiState.KickParticipant(participant.id, participant.name)
        }

        fun requestBanParticipant(participantId: String) {
            val participant = successModel()?.participants?.find(participantId) ?: return
            dialog.value = MusicTogetherDialogUiState.BanParticipant(participant.id, participant.name)
        }

        fun confirmTransferHost(participantId: String) {
            dismissDialog()
            sessionActions.transferHostOwnership(participantId)
        }

        fun confirmKickParticipant(participantId: String) {
            dismissDialog()
            sessionActions.kickParticipant(participantId)
        }

        fun confirmBanParticipant(participantId: String) {
            dismissDialog()
            sessionActions.banParticipant(participantId)
        }

        /**
         * One entry per phone in the party.
         *
         * The room state also carries members who have left, phones waiting to be let in, and
         * the same phone twice when it arrived as a guest and then took over as host. The list
         * on screen, the "N connected" badge and the party-size checks all read the party
         * through here, so they cannot disagree - which is how a party of two came to read
         * "3 connected" while the list showed two rows.
         */
        /**
         * The phones actually in the party.
         *
         * The roster keeps a name after someone leaves so the activity log can still say who
         * did what, so those rows carry isConnected = false. Counting or listing them is what
         * kept "2 connected" and the leaver's row on screen after they were gone.
         */
        private fun livePartyPhones(
            participants: List<com.shahdullah.nomatune.together.TogetherParticipant>,
            selfParticipantId: String,
        ): List<com.shahdullah.nomatune.together.TogetherParticipant> =
            partyPhones(participants, selfParticipantId).filter { it.isConnected || it.isPending }

        private fun partyPhones(
            participants: List<com.shahdullah.nomatune.together.TogetherParticipant>,
            selfParticipantId: String,
        ): List<com.shahdullah.nomatune.together.TogetherParticipant> =
            participants
                .filter { it.isConnected && !it.isPending }
                // Fold by name, and only a real name: unnamed phones ("guest", or nothing at
                // all) must still be one row each, so they fold by id instead.
                .groupBy {
                    val name = it.name.trim().lowercase()
                    if (name.isBlank() || name == "guest") "id:${it.id}" else "name:$name"
                }
                .values
                .map { sameName ->
                    sameName.firstOrNull { it.isHost }
                        ?: sameName.firstOrNull { it.id == selfParticipantId }
                        ?: sameName.first()
                }
                .distinctBy { it.id }

        private fun successModel(): MusicTogetherUiModel? = (state.value as? MusicTogetherScreenState.Success)?.model

        private fun pushSettingsToActiveSession(
            addTracks: Boolean? = null,
            controlPlayback: Boolean? = null,
            approval: Boolean? = null,
        ) {
            val model = successModel() ?: return
            if (!model.status.active || !model.host.visible) return
            sessionActions.updateSettings(
                TogetherRoomSettings(
                    allowGuestsToAddTracks = addTracks ?: model.host.allowGuestsToAddTracks,
                    allowGuestsToControlPlayback = controlPlayback ?: model.host.allowGuestsToControlPlayback,
                    requireHostApprovalToJoin = approval ?: model.host.requireHostApprovalToJoin,
                ),
            )
        }

        private fun MusicTogetherSnapshot.toUiModel(
            hostOnline: Boolean,
            joinOnline: Boolean,
            dialogState: MusicTogetherDialogUiState,
            welcomeDismissed: Boolean,
            dontShowAgain: Boolean,
            log: MusicTogetherActivityLogUiModels,
        ): MusicTogetherUiModel {
            val state = sessionState
            val roomState = state.roomStateOrNull()
            val isHosting = state is TogetherSessionState.Hosting || state is TogetherSessionState.HostingOnline
            val isJoining = state is TogetherSessionState.Joining || state is TogetherSessionState.JoiningOnline
            val isHostRole =
                when (state) {
                    is TogetherSessionState.Hosting,
                    is TogetherSessionState.HostingOnline,
                    -> true

                    is TogetherSessionState.Joined -> state.role is TogetherRole.Host
                    else -> false
                }
            val isCreatingSessionLoading =
                when (state) {
                    is TogetherSessionState.Hosting -> state.roomState == null
                    is TogetherSessionState.HostingOnline -> state.roomState == null
                    else -> false
                }
            val isJoinedAsGuest = state is TogetherSessionState.Joined && state.role is TogetherRole.Guest
            val isWaitingApproval =
                state is TogetherSessionState.Joined &&
                    state.role is TogetherRole.Guest &&
                    state.roomState.participants
                        .firstOrNull { it.id == state.selfParticipantId }
                        ?.isPending == true
            val isJoinedAsAcceptedGuest = isJoinedAsGuest && !isWaitingApproval
            val disableJoinUi = isHostRole || isCreatingSessionLoading || isJoinedAsGuest
            val active = state !is TogetherSessionState.Idle
            val selfParticipantId =
                when (state) {
                    is TogetherSessionState.Joined -> state.selfParticipantId
                    is TogetherSessionState.Hosting,
                    is TogetherSessionState.HostingOnline,
                    -> roomState?.hostId

                    else -> null
                }
            val phase =
                when {
                    state is TogetherSessionState.Error -> MusicTogetherPhase.Error
                    state == TogetherSessionState.Idle -> MusicTogetherPhase.Idle
                    isWaitingApproval -> MusicTogetherPhase.WaitingApproval
                    active -> MusicTogetherPhase.Live
                    else -> MusicTogetherPhase.Connecting
                }
            val onlineTransport =
                when (state) {
                    is TogetherSessionState.Hosting,
                    is TogetherSessionState.Joining,
                    -> false

                    is TogetherSessionState.HostingOnline,
                    is TogetherSessionState.JoiningOnline,
                    -> true

                    else -> null
                }
            val status =
                MusicTogetherStatusUiModel(
                    titleResId = R.string.together_status,
                    stateLabelResId =
                        when (state) {
                            TogetherSessionState.Idle -> R.string.together_idle
                            is TogetherSessionState.Hosting,
                            is TogetherSessionState.HostingOnline,
                            -> R.string.together_hosting

                            is TogetherSessionState.Joining,
                            is TogetherSessionState.JoiningOnline,
                            -> R.string.together_joining

                            is TogetherSessionState.Joined -> {
                                if (isWaitingApproval) R.string.together_waiting_approval else R.string.together_connected
                            }

                            is TogetherSessionState.Error -> R.string.together_error_state
                        },
                    errorMessage = (state as? TogetherSessionState.Error)?.message,
                    iconResId = if (state is TogetherSessionState.Error) R.drawable.error else R.drawable.fire,
                    phase = phase,
                    onlineTransport = onlineTransport,
                    // Phones actually in the party, counted the same way the list is built.
                    // Counting the raw rows showed "3 connected" in a party of two, because
                    // a phone that changed hands during a transfer is carried twice.
                    connectedCount = livePartyPhones(roomState?.participants.orEmpty(), selfParticipantId.orEmpty()).size,
                    active = active,
                    error = state is TogetherSessionState.Error,
                    waitingApproval = isWaitingApproval,
                    canLeave = active,
                )
            val sessionShare =
                when (state) {
                    is TogetherSessionState.Hosting ->
                        MusicTogetherSessionShareUiModel(
                            labelResId = R.string.session_link,
                            value = state.joinLink,
                            maxLines = 3,
                            isCode = false,
                            addressHint = state.localAddressHint?.takeIf { it.isNotBlank() }?.let { "$it:${state.port}" },
                        )

                    is TogetherSessionState.HostingOnline ->
                        MusicTogetherSessionShareUiModel(
                            labelResId = R.string.session_code,
                            value = state.code,
                            maxLines = 2,
                            isCode = true,
                            addressHint = null,
                        )

                    else -> null
                }
            val playback = roomState.toPlaybackUiModel()
            val host =
                MusicTogetherHostUiModel(
                    onlineMode = hostOnline,
                    displayName = preferences.displayName,
                    port = preferences.port,
                    allowGuestsToAddTracks = preferences.allowGuestsToAddTracks,
                    allowGuestsToControlPlayback = preferences.allowGuestsToControlPlayback,
                    requireHostApprovalToJoin = preferences.requireHostApprovalToJoin,
                    visible = !isJoinedAsGuest,
                    startEnabled = !isCreatingSessionLoading && !isJoining && !isHosting && state !is TogetherSessionState.Joined,
                    loading = isCreatingSessionLoading,
                )
            val joinInput = preferences.lastJoinLink
            val canJoin =
                if (joinOnline) {
                    joinInput.trim().isNotBlank()
                } else {
                    TogetherLink.decode(joinInput) != null
                }
            val join =
                MusicTogetherJoinUiModel(
                    onlineMode = joinOnline,
                    input = joinInput,
                    hintResId = if (joinOnline) R.string.together_join_code_hint else R.string.together_join_link_hint,
                    canJoin = canJoin && !disableJoinUi && !isJoining && !isJoinedAsAcceptedGuest && !isWaitingApproval,
                    disabled = disableJoinUi,
                    joined = isJoinedAsAcceptedGuest,
                    waitingApproval = isWaitingApproval,
                    joining = isJoining,
                )
            val showModerationActions = state is TogetherSessionState.HostingOnline
            val participantModels =
                MusicTogetherParticipantUiModels(
                    livePartyPhones(roomState?.participants.orEmpty(), selfParticipantId.orEmpty())
                        .map { participant ->
                            MusicTogetherParticipantUiModel(
                                id = participant.id,
                                name = participant.name,
                                host = participant.isHost,
                                pending = participant.isPending,
                                connected = participant.isConnected,
                                isSelf = participant.id == selfParticipantId,
                                showApproveActions = isHostRole && showModerationActions && participant.isPending && roomState?.settings?.requireHostApprovalToJoin == true,
                                showModerationActions = isHostRole && showModerationActions && !participant.isHost,
                                showTransferHostAction = isHostRole && !participant.isHost && !participant.isPending,
                            )
                        },
                )
            return MusicTogetherUiModel(
                showWelcomeDialog = !preferences.welcomeShown && !welcomeDismissed,
                welcomeDontShowAgain = dontShowAgain,
                dialog = dialogState,
                status = status,
                sessionShare = sessionShare,
                playback = playback,
                host = host,
                join = join,
                participants = participantModels,
                activityLog = log,
                pendingApprovals =
                    pendingApprovals
                        .filter { it.id != selfParticipantId }
                        .map { MusicTogetherPendingApprovalUiModel(id = it.id, name = it.name) },
            )
        }

        private fun TogetherRoomState?.toPlaybackUiModel(): MusicTogetherPlaybackUiModel {
            val track = this?.queue?.getOrNull(currentIndex)
            val upNext =
                if (this != null && track != null) {
                    queue
                        .drop(currentIndex.coerceAtLeast(0) + 1)
                        .take(MaxUpNextTracks)
                        .mapIndexed { offset, upcoming ->
                            MusicTogetherTrackUiModel(
                                key = "${currentIndex + 1 + offset}:${upcoming.id}",
                                title = upcoming.title,
                                artists = upcoming.artists.joinToString().takeIf { it.isNotBlank() },
                                thumbnailUrl = upcoming.thumbnailUrl?.takeIf { it.isNotBlank() },
                            )
                        }
                } else {
                    emptyList()
                }
            return MusicTogetherPlaybackUiModel(
                hasRoom = this != null,
                trackId = track?.id,
                title = track?.title,
                artists = track?.artists?.joinToString()?.takeIf { it.isNotBlank() },
                thumbnailUrl = track?.thumbnailUrl?.takeIf { it.isNotBlank() },
                durationMs = track?.durationSec?.takeIf { it > 0 }?.times(1000L) ?: 0L,
                positionMs = this?.positionMs?.coerceAtLeast(0L) ?: 0L,
                isPlaying = this?.isPlaying == true && track != null,
                playbackStateResId =
                    when {
                        this == null -> R.string.together_playback_empty
                        isPlaying -> R.string.together_playback_playing
                        else -> R.string.together_playback_paused
                    },
                queueSize = this?.queue?.size ?: 0,
                currentIndexLabel =
                    if (this != null && queue.isNotEmpty()) {
                        context.getString(
                            R.string.together_queue_position,
                            currentIndex.coerceAtLeast(0) + 1,
                            queue.size,
                        )
                    } else {
                        null
                    },
                shuffleEnabled = this?.shuffleEnabled ?: false,
                repeatMode = this?.repeatMode ?: 0,
                queue =
                    MusicTogetherTrackUiModels(
                        (this?.queue.orEmpty()).mapIndexed { index, track ->
                            MusicTogetherTrackUiModel(
                                key = "$index:${track.id}",
                                title = track.title,
                                artists = track.artists.joinToString().takeIf { it.isNotBlank() },
                                thumbnailUrl = track.thumbnailUrl?.takeIf { it.isNotBlank() },
                                current = this != null && index == currentIndex,
                            )
                        },
                    ),
                upNext = MusicTogetherTrackUiModels(upNext),
            )
        }

        private suspend fun updateActivityLog(sessionState: TogetherSessionState) {
            withContext(Dispatchers.Default) {
                val sessionId = sessionState.sessionIdOrNull() ?: lastSessionId
                val currentRoomState = sessionState.roomStateOrNull()

                if (sessionState == TogetherSessionState.Idle) {
                    lastSessionId = null
                    lastRoomState = null
                    lastStateWasError = false
                    clearLog()
                    return@withContext
                }

                if (sessionId == null) return@withContext

                if (lastSessionId != sessionId) {
                    lastSessionId = sessionId
                    lastRoomState = null
                    lastStateWasError = false
                    clearLog()
                    addLog(
                        iconResId = R.drawable.fire,
                        messageResId =
                            when (sessionState) {
                                is TogetherSessionState.Joining,
                                is TogetherSessionState.JoiningOnline,
                                -> R.string.together_activity_joining_session

                                else -> R.string.together_activity_session_started
                            },
                        args = emptyList(),
                    )
                }

                // A dropped socket that reconnects is not an event the user caused, so it is
                // no longer written to the log; a real failure still is.
                val reportableError =
                    sessionState is TogetherSessionState.Error &&
                        !sessionState.message.contains("was cancelled", ignoreCase = true) &&
                        !sessionState.message.contains("StandaloneCoroutine", ignoreCase = true)
                if (reportableError && !lastStateWasError) {
                    addLog(
                        iconResId = R.drawable.error,
                        messageResId = R.string.together_activity_error,
                        args = listOf(sessionState.message.ifBlank { "" }),
                    )
                    lastStateWasError = true
                } else if (sessionState !is TogetherSessionState.Error || !reportableError) {
                    lastStateWasError = false
                }

                if (currentRoomState != null) {
                    val previousRoomState = lastRoomState
                    // The same state is re-sent by the host on a timer, and only the actor
                    // pointer differs between two publishes of one change. Diffing those
                    // produced a line for something that had not happened.
                    val sameRoom =
                        previousRoomState != null &&
                            previousRoomState.currentIndex == currentRoomState.currentIndex &&
                            previousRoomState.isPlaying == currentRoomState.isPlaying &&
                            previousRoomState.queueHash == currentRoomState.queueHash &&
                            previousRoomState.repeatMode == currentRoomState.repeatMode &&
                            previousRoomState.shuffleEnabled == currentRoomState.shuffleEnabled &&
                            // Rows are kept after someone leaves so the log can still name
                            // them, so a departure arrives as the same ids with a different
                            // connected flag. Both parts have to be compared, otherwise
                            // leaving is invisible: no log line and no change in the count.
                            previousRoomState.participants.map { it.id } == currentRoomState.participants.map { it.id } &&
                            previousRoomState.participants.map { it.isConnected } ==
                            currentRoomState.participants.map { it.isConnected } &&
                            previousRoomState.lastActorId == currentRoomState.lastActorId
                    val actorAppeared =
                        previousRoomState != null &&
                            currentRoomState.lastActorId != null &&
                            previousRoomState.lastActorId != currentRoomState.lastActorId
                    if (previousRoomState != null && (!sameRoom || actorAppeared)) {
                        appendRoomStateDiff(previousRoomState, currentRoomState)
                    }
                    // Keep the earlier snapshot while only the actor differs, so the change is
                    // diffed once, against the state it actually replaced.
                    if (!sameRoom) lastRoomState = currentRoomState
                }

                activityLog.value = MusicTogetherActivityLogUiModels(logItems.toList())
            }
        }

        private fun appendRoomStateDiff(
            previous: TogetherRoomState,
            current: TogetherRoomState,
        ) {
            val previousParticipants = previous.participants.associateBy { it.id }
            val currentParticipants = current.participants.associateBy { it.id }
            current.participants.forEach { participant ->
                val before = previousParticipants[participant.id]
                // In the party now and not before: a real arrival. A phone that was already
                // listed but marked gone is someone coming back, which is also an arrival.
                val arrived = before == null || (!before.isConnected && participant.isConnected)
                if (arrived && !participant.isHost && !participant.isPending) {
                    // A phone whose connection dropped comes back within seconds. Announcing it
                    // as "joined the room" made the log read "left" then "joined" for someone
                    // who never went anywhere, so a rejoined row takes back the leave instead.
                    val tookBackLeave =
                        takeBackLeaveFor(
                            participantId = participant.id,
                            messageResId = R.string.together_participant_joined_notification,
                        )
                    if (!tookBackLeave) {
                        addLog(
                            iconResId = R.drawable.person,
                            messageResId =
                                if (participant.isPending) {
                                    R.string.together_activity_join_requested
                                } else {
                                    R.string.together_participant_joined_notification
                                },
                            args = listOf(participant.name),
                            participantId = participant.id,
                        )
                    }
                }
            }
            previous.participants.forEach { participant ->
                val now = currentParticipants[participant.id]
                // Gone, or still remembered but no longer connected. The room keeps names so
                // actors can be credited, so "missing row" alone was never a departure and a
                // friend who left produced no line in the log.
                val departed = now == null || (participant.isConnected && !now.isConnected)
                if (departed && !participant.isHost && !participant.isPending && participant.isConnected) {
                    addLog(
                        iconResId = R.drawable.leave,
                        messageResId = R.string.together_participant_left_notification,
                        args = listOf(participant.name),
                        participantId = participant.id,
                    )
                }
            }

            if (previous.hostId != current.hostId) {
                addLog(
                    iconResId = R.drawable.sync,
                    messageResId = R.string.together_activity_host_transferred,
                    args = listOf(current.changeActorName()),
                )
            }

            val actor = current.changeActorName()

            // A guest's change reaches this device as its own new state, so the play/pause and
            // song entries could be written twice for one action. Two entries for the same
            // actor and the same event within a moment of each other are one action.
            fun addOnce(
                iconResId: Int,
                messageResId: Int,
                args: List<String>,
            ) {
                val duplicate =
                    logItems.firstOrNull()?.let { last ->
                        last.messageResId == messageResId &&
                            last.args == args &&
                            last.timestamp == DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())
                    } ?: false
                if (!duplicate) addLog(iconResId = iconResId, messageResId = messageResId, args = args)
            }

            if (previous.isPlaying != current.isPlaying) {
                addOnce(
                    iconResId = if (current.isPlaying) R.drawable.play else R.drawable.pause,
                    messageResId = if (current.isPlaying) R.string.together_activity_playback_resumed else R.string.together_activity_playback_paused,
                    args = listOf(actor),
                )
            }

            val previousTrack = previous.queue.getOrNull(previous.currentIndex)
            val currentTrack = current.queue.getOrNull(current.currentIndex)
            if (previousTrack?.id != currentTrack?.id && currentTrack != null) {
                addOnce(
                    iconResId = R.drawable.music_note,
                    messageResId = R.string.together_activity_song_changed,
                    args = listOf(actor, currentTrack.title),
                )
            } else if (previous.currentIndex != current.currentIndex && currentTrack != null) {
                addLog(
                    iconResId = R.drawable.skip_next,
                    messageResId = R.string.together_activity_song_skipped,
                    args = listOf(actor, currentTrack.title),
                )
            }

            if (previous.queueHash != current.queueHash || previous.queue.size != current.queue.size) {
                addLog(
                    iconResId = R.drawable.queue_music,
                    messageResId = R.string.together_activity_queue_updated,
                    args = listOf(actor),
                )
            }

            if (previous.shuffleEnabled != current.shuffleEnabled || previous.repeatMode != current.repeatMode) {
                addLog(
                    iconResId = R.drawable.settings,
                    messageResId = R.string.together_activity_playback_state_changed,
                    args = listOf(actor),
                )
            }
        }

        /**
         * Name to credit for a change.
         *
         * Previously every playback event was credited to the host, so a guest changing the
         * song appeared in the log as the host. The host now stamps the real actor onto the
         * state it publishes; this falls back to the host only when no actor is known.
         */
        private fun TogetherRoomState.changeActorName(): String {
            lastActorName?.takeIf { it.isNotBlank() && !it.equals("guest", ignoreCase = true) }?.let { return it }
            lastActorId?.takeIf { it.isNotBlank() }?.let { id -> actorName(id) }?.let { return it }
            return actorName(hostId)
        }

        /**
         * A name for a device, never an empty one.
         *
         * The relay calls a phone "Guest" until it has a name, and a name that arrived as an
         * empty string produced rows with no one in them - the empty icon before "resumed
         * playback" in the log. A phone with no name is named by its id instead, so the row
         * still says which device acted.
         */
        private fun TogetherRoomState.actorName(participantId: String): String {
            participants
                .firstOrNull { it.id == participantId }
                ?.name
                ?.trim()
                ?.takeIf { it.isNotBlank() && !it.equals("guest", ignoreCase = true) }
                ?.let { return it }
            return participantId.trim().takeIf { it.isNotBlank() }?.take(6)
                ?: context.getString(R.string.together_role_guest)
        }

        private fun addLog(
            @DrawableRes iconResId: Int,
            @StringRes messageResId: Int,
            args: List<String>,
            participantId: String? = null,
        ) {
            logItems.addFirst(
                MusicTogetherActivityLogItemUiModel(
                    id = nextLogId++,
                    iconResId = iconResId,
                    messageResId = messageResId,
                    args = args,
                    timestamp = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date()),
                    participantId = participantId,
                    atElapsedMs = System.currentTimeMillis(),
                ),
            )
            while (logItems.size > MaxActivityLogSize) {
                logItems.removeLast()
            }
        }

        /**
         * Takes back a "left the room" line when the same phone is back within a few seconds.
         *
         * A dropped socket and a person leaving look identical on the wire, and the relay
         * cannot tell them apart: it reports the close, the app reopens, and the log showed
         * "left" then "joined" a second apart for someone who never left. The reconnect is the
         * proof it was a drop, so the leave is withdrawn rather than corrected.
         */
        private fun takeBackLeaveFor(participantId: String, messageResId: Int): Boolean {
            val leaveIndex =
                logItems.indexOfFirst {
                    it.participantId == participantId &&
                        it.messageResId == R.string.together_participant_left_notification
                }
            if (leaveIndex < 0) return false
            val leave = logItems[leaveIndex]
            // Only the newest line, and only if it is recent: someone who left yesterday and
            // was invited back is a different story from a socket that blinked.
            if (leaveIndex != 0) return false
            val ageMs = System.currentTimeMillis() - (leave.atElapsedMs ?: return false)
            if (ageMs > RejoinTakeBackWindowMs) return false
            logItems.removeAt(leaveIndex)
            // The leave is gone from the log; the device is also back on the roster quietly, so
            // no "joined" line is written either. Losing a line beats inventing two.
            return true
        }

        private fun clearLog() {
            logItems.clear()
            activityLog.value = MusicTogetherActivityLogUiModels(emptyList())
        }

        private fun TogetherSessionState.sessionIdOrNull(): String? =
            when (this) {
                is TogetherSessionState.Hosting -> sessionId
                is TogetherSessionState.HostingOnline -> sessionId
                is TogetherSessionState.Joined -> sessionId
                is TogetherSessionState.Joining -> TogetherLink.decode(joinLink)?.sessionId
                is TogetherSessionState.JoiningOnline -> code
                is TogetherSessionState.Error,
                TogetherSessionState.Idle,
                -> null
            }

        private fun TogetherSessionState.roomStateOrNull(): TogetherRoomState? =
            when (this) {
                is TogetherSessionState.Hosting -> roomState
                is TogetherSessionState.HostingOnline -> roomState
                is TogetherSessionState.Joined -> roomState
                else -> null
            }

        private fun MusicTogetherParticipantUiModels.find(participantId: String): MusicTogetherParticipantUiModel? {
            for (index in 0 until size) {
                val participant = get(index)
                if (participant.id == participantId) return participant
            }
            return null
        }

        private companion object {
            /** Party size is 2..10 devices, host included. */
            const val MinPartySize = 2
            const val MaxPartySize = 10

            const val MaxActivityLogSize = 80

            /** How many upcoming tracks the playback card lists. */
            const val MaxUpNextTracks = 3
        }
    }
