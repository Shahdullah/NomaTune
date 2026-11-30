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

import androidx.compose.runtime.Immutable
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.header
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.close
import io.ktor.websocket.readText
import io.ktor.websocket.send
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.shahdullah.nomatune.utils.getAsync
import com.shahdullah.nomatune.utils.dataStore

@Immutable
sealed class TogetherOnlineHostState {
    data object Idle : TogetherOnlineHostState()
    data object Connecting : TogetherOnlineHostState()
    data class Connected(
        val wsUrl: String,
        val sessionId: String,
        val hostParticipantId: String,
    ) : TogetherOnlineHostState()
}

/** Relay password typed into Settings; it wins over the value compiled into the build. */
internal suspend fun storedTogetherTokenOverride(): String? =
    runCatching {
        com.shahdullah.nomatune.App.instance.dataStore
            .getAsync(com.shahdullah.nomatune.constants.TogetherBearerTokenOverrideKey)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }.getOrNull()

class TogetherOnlineHost(
    externalScope: CoroutineScope,
    val sessionId: String,
    private val sessionKey: String,
    private val hostId: String,
    private val hostDisplayName: String,
    initialSettings: TogetherRoomSettings,
    clientId: String = UUID.randomUUID().toString(),
    private val bearerToken: String? = null,
) {
    private val client =
        HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(15, TimeUnit.SECONDS)
                    readTimeout(30, TimeUnit.SECONDS)
                    writeTimeout(15, TimeUnit.SECONDS)
                    pingInterval(25, TimeUnit.SECONDS)
                    retryOnConnectionFailure(true)
                }
            }
            install(WebSockets) {
                pingIntervalMillis = 25_000
            }
        }

    private val scope = CoroutineScope(externalScope.coroutineContext + SupervisorJob())
    private val mutex = Mutex()
    private var settings: TogetherRoomSettings = initialSettings

    private var session: WebSocketSession? = null

    /** True from the moment a connection is asked for until its socket is up or it fails. */
    @Volatile
    private var isOpening: Boolean = false
    private var loopJob: Job? = null
    private var hostParticipantId: String? = null

    private val clientId = clientId.trim().ifBlank { UUID.randomUUID().toString() }.take(64)
    private val normalizedBearerToken: String? = bearerToken?.trim()?.takeIf { it.isNotBlank() }

    private data class Guest(
        val participantId: String,
        val clientId: String,
        val name: String,
        var pending: Boolean,
    )

    // Concurrent on purpose: the socket thread writes it while the service reads it.
    private val guests = java.util.concurrent.ConcurrentHashMap<String, Guest>()

    @Volatile
    private var lastParticipants: List<TogetherParticipant> = emptyList()

    /**
     * True while [disconnect] is closing this connection on purpose.
     *
     * The read loop reports a closed socket as a dropped connection, and after a transfer that
     * report took the whole party down on the phone that had just lost it - "The connection to
     * the party dropped" right after the party changed hands. A close this class asked for is
     * not news.
     */
    @Volatile
    private var closingOnPurpose: Boolean = false

    /**
     * The relay's clock, as this phone sees it.
     *
     * A guest times its playback against `sentAtElapsedRealtimeMs`, which is the *host
     * phone's* uptime and means nothing on another device. The guest only learns the
     * difference by pinging the relay, so the host has to publish the same offset it
     * measures - otherwise the guest's "how old is this state" was a guess, and the guess
     * was what made a guest start a song a second or two late.
     */
    val clock: TogetherClock = TogetherClock()
    private var heartbeatJob: Job? = null

    /** The relay's uptime minus this phone's, so guests can read our stamps. */
    fun clockOffsetMs(): Long = clock.snapshot().estimatedOffsetMs

    /**
     * Guests the relay is holding for this phone to approve, newest last.
     *
     * Kept as its own state, not read out of [guests] or [lastParticipants]: those are
     * rebuilt on the socket thread, and the screen reads them from another thread. A request
     * written there could be missed entirely or read as an ordinary connected guest, which is
     * exactly what showed the guest playing music on the host phone with no Approve button
     * anywhere. A StateFlow is safe to read from any thread and always delivers the newest
     * value.
     */
    private val pendingApprovals = MutableStateFlow<List<TogetherParticipant>>(emptyList())
    val pendingRequests: StateFlow<List<TogetherParticipant>> = pendingApprovals.asStateFlow()

    /** Recomputes the waiting list from the live guest map. Socket-thread only. */
    private fun publishPendingApprovals() {
        pendingApprovals.value =
            synchronized(pendingLock) {
                guests.values
                    .filter { it.pending }
                    .sortedBy { it.name.lowercase() }
                    .map {
                        TogetherParticipant(
                            id = it.participantId,
                            name = it.name,
                            isHost = false,
                            isPending = true,
                            isConnected = true,
                        )
                    }
            }
    }

    private val pendingLock = Any()

    /** Every name this device has seen, id to name. */
    private val roster = java.util.concurrent.ConcurrentHashMap<String, String>()

    var onEvent: ((TogetherServerEvent) -> Unit)? = null

    suspend fun connect(wsUrl: String) {
        isOpening = true
        try {
            connectInner(wsUrl)
        } finally {
            isOpening = false
        }
    }

    private suspend fun connectInner(wsUrl: String) {
        disconnect()
        closingOnPurpose = false
        hostParticipantId = null
        guests.clear()
        lastParticipants = emptyList()
        pendingApprovals.value = emptyList()

        val trimmed = wsUrl.trim()
        val urls = listOfNotNull(trimmed, alternateWebSocketSchemeOrNull(trimmed)).distinct()

        // Same rule as the HTTP calls: a password typed into Settings wins over the one in
        // the build. Without this the host socket used the build value only, so a phone
        // whose token was fixed in Settings created the room and then failed the socket.
        val token = storedTogetherTokenOverride() ?: normalizedBearerToken
        if (token == null) {
            onEvent?.invoke(
                TogetherServerEvent.Error(
                    "No relay password on this build. Set it in Settings -> Nomatune Together -> Relay password.",
                ),
            )
            return
        }

        var lastError: Throwable? = null
        // Opening as the host can race the socket this phone is replacing (the party was
        // just handed to it), in which case the relay answers 409 or 403 once. Try again
        // before telling the user the party failed.
        for (pass in 0..1) {
            for (candidate in urls) {
                if (!kotlinx.coroutines.currentCoroutineContext().isActive) {
                    // The caller cancelled this connection - a transfer, leaving the party, or a
                    // newer socket replacing it. That is the app's own doing and must not be
                    // reported to the user as "Connection failed: StandaloneCoroutine was
                    // cancelled", which is what put a red Error card and two "left the room" rows
                    // on the phones when the party changed hands.
                    return
                }
                try {
                    client.webSocket(
                        urlString = candidate,
                        request = {
                            header("Authorization", "Bearer $token")
                        },
                    ) {
                        val live = this
                        session = live
                        val hello =
                            ClientHello(
                                protocolVersion = TogetherProtocolVersion,
                                sessionId = sessionId,
                                sessionKey = sessionKey,
                                clientId = clientId,
                                displayName = hostDisplayName.trim(),
                            )
                        send(TogetherJson.json.encodeToString(TogetherMessage.serializer(), hello))
                        runLoop(live, candidate)
                        // Wait for our own reader to finish with this socket before leaving
                        // the block, which closes it. A socket handed to a listener after a
                        // transfer is still being read, and it must not be closed under it.
                        runCatching { loopJob?.join() }
                    }
                    return
                } catch (t: Throwable) {
                    lastError = t
                }
            }
            val raw = generateSequence(lastError) { it.cause }.lastOrNull()?.message.orEmpty()
            val race = raw.contains("409") || raw.contains("403")
            if (pass == 0 && race && kotlinx.coroutines.currentCoroutineContext().isActive) {
                kotlinx.coroutines.delay(700)
            } else {
                break
            }
        }

        // Only a real failure reaches the screen: a close this app asked for is already
        // reported as a departure by whoever asked for it.
        if (lastError != null && !connectionWasAskedToStop(lastError)) {
            onEvent?.invoke(TogetherServerEvent.Error(connectionFailureMessage(lastError), lastError))
        }
    }

    /** True when the socket ended because this app closed it, not because it broke. */
    private fun connectionWasAskedToStop(t: Throwable): Boolean {
        val root = generateSequence(t) { it.cause }.lastOrNull()
        val raw = root?.message?.trim().orEmpty()
        return t is kotlinx.coroutines.CancellationException ||
            raw.contains("StandaloneCoroutine", ignoreCase = true) ||
            raw.contains("was cancelled", ignoreCase = true)
    }

    /**
     * The other scheme to try when an upgrade fails.
     *
     * A plain ws:// server is plain http, so upgrading it to wss:// can only fail - and it
     * failed with a TLS complaint that read like a broken app. Plain stays plain.
     */
    private fun alternateWebSocketSchemeOrNull(url: String): String? {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("wss://") -> "ws://${trimmed.removePrefix("wss://")}"
            else -> null
        }
    }

    private fun connectionFailureMessage(t: Throwable?): String {
        val root = generateSequence(t) { it.cause }.lastOrNull()
        val raw = root?.message?.trim().orEmpty()
        // A cancelled coroutine is a close this app asked for, not a connection problem.
        if (t is kotlinx.coroutines.CancellationException ||
            raw.contains("StandaloneCoroutine", ignoreCase = true) ||
            raw.contains("was cancelled", ignoreCase = true)
        ) {
            return "Connection closed"
        }
        val reason =
            when (root) {
                is java.net.UnknownHostException -> "Server not found"
                is java.net.ConnectException -> "Connection refused"
                is java.net.SocketTimeoutException -> "Connection timed out"
                is javax.net.ssl.SSLHandshakeException -> "Secure connection failed"
                is IllegalArgumentException ->
                    if (raw.contains("ws", ignoreCase = true) && raw.contains("scheme", ignoreCase = true)) "Invalid server websocket URL" else null
                else -> null
            }

        val detail = reason ?: raw.takeIf { it.isNotBlank() }
        return if (detail == null) "Connection failed" else "Connection failed: $detail"
    }

    /**
     * Keeps the host's clock estimate fresh for as long as the socket lives. The guest
     * pings the relay for the same reason; without it the host had no offset to publish.
     */
    private fun startHeartbeat(session: WebSocketSession) {
        heartbeatJob?.cancel()
        heartbeatJob =
            scope.launch {
                while (isActive) {
                    runCatching {
                        session.send(
                            TogetherJson.json.encodeToString(
                                TogetherMessage.serializer(),
                                HeartbeatPing(
                                    sessionId = sessionId,
                                    pingId = android.os.SystemClock.uptimeMillis(),
                                    clientElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                                ),
                            ),
                        )
                    }
                    kotlinx.coroutines.delay(3_000L)
                }
            }
    }

    suspend fun disconnect() {
        closingOnPurpose = true
        heartbeatJob?.cancel()
        heartbeatJob = null
        loopJob?.cancel()
        loopJob = null
        listenerEndedOnPurpose = true
        listenerJob?.cancel()
        listenerJob = null
        // No waiting here: this is called from the very coroutine that owns the loop, and
        // joining a job from its own frame is how a disconnect used to hang.
        runCatching { session?.close(CloseReason(CloseReason.Codes.NORMAL, "Disconnect")) }
        session = null
        hostParticipantId = null
        guests.clear()
        lastParticipants = emptyList()
        pendingApprovals.value = emptyList()
    }

    /**
     * True when the relay closed this socket because another connection for the same device
     * introduced itself - which is what a transfer does to the phone that lost the party.
     */
    private fun wasReplacedByNewerConnection(reason: CloseReason?): Boolean {
        val code = reason?.code?.toInt()
        val text = reason?.message.orEmpty()
        return code == 4004 || text.contains("Replaced", ignoreCase = true)
    }

    private var listenerJob: Job? = null

    @Volatile
    private var listenerEndedOnPurpose = false

    /**
     * Stops being the host but keeps the connection, and follows the party from now on.
     *
     * The socket is handed over rather than closed: the relay swapped the roles on the very
     * socket that is already open, so the same connection now carries what the new host
     * publishes. Without this the demoted phone sat on an idle socket - nothing arrived,
     * playback stopped, and the other phone read that as the party dropping.
     */
    fun detachAsListener(onState: (TogetherRoomState) -> Unit) {
        closingOnPurpose = true
        listenerEndedOnPurpose = false
        // No longer the host: nothing about publishing or approving belongs to this phone.
        hostParticipantId = null
        guests.clear()
        lastParticipants = emptyList()
        pendingApprovals.value = emptyList()
        loopJob?.cancel()
        loopJob = null
        val live = session
        if (live == null) {
            onEvent?.invoke(TogetherServerEvent.Error("Disconnected", null))
            return
        }
        listenerJob?.cancel()
        listenerJob =
            scope.launch {
                try {
                    while (true) {
                        val frame =
                            try {
                                live.incoming.receive()
                            } catch (_: ClosedReceiveChannelException) {
                                break
                            }
                        val text = (frame as? Frame.Text)?.readText() ?: continue
                        val message =
                            runCatching { TogetherJson.json.decodeFromString(TogetherMessage.serializer(), text) }
                                .getOrNull() ?: continue
                        when (message) {
                            is RoomStateMessage -> if (message.state.sessionId == sessionId) onState(message.state)
                            is RoomSummaryMessage,
                            is HostTransferred,
                            -> Unit
                            else -> Unit
                        }
                    }
                } catch (t: kotlinx.coroutines.CancellationException) {
                    throw t
                } catch (_: Throwable) {
                    // Falls through to the notice below: the party is still this phone's to
                    // follow, so the caller is told and it reconnects.
                } finally {
                    // Only a listener that stopped on its own is a drop. One the caller
                    // cancelled is the caller's own business and must not be reported back.
                    if (!listenerEndedOnPurpose) onEvent?.invoke(TogetherServerEvent.Error("Disconnected", null))
                }
            }
    }

    /** Stops the listen-only loop that follows a transfer, on purpose. */
    fun stopListening() {
        listenerEndedOnPurpose = true
        listenerJob?.cancel()
        listenerJob = null
    }

    fun currentParticipants(): List<TogetherParticipant> = lastParticipants

    /**
     * True while this host socket is open, counting the moment it is still being opened.
     *
     * A reconnect decided in the gap between "asked to connect" and "socket is up" would
     * otherwise open a second connection and have the relay replace the first.
     */
    val isLive: Boolean
        get() = isOpening || session?.isActive == true

    suspend fun currentSettings(): TogetherRoomSettings = mutex.withLock { settings }

    suspend fun updateSettings(newSettings: TogetherRoomSettings) {
        mutex.withLock {
            settings = newSettings
        }
    }

    suspend fun approveParticipant(participantId: String, approved: Boolean) {
        val guest = guests[participantId] ?: return
        if (!guest.pending) return

        if (!approved) {
            runCatching {
                session?.send(
                    TogetherJson.json.encodeToString(
                        TogetherMessage.serializer(),
                        JoinDecision(sessionId = sessionId, participantId = participantId, approved = false),
                    ),
                )
            }
            guest.pending = false
            return
        }

        guest.pending = false
        runCatching {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    JoinDecision(sessionId = sessionId, participantId = participantId, approved = true),
                ),
            )
        }
        onEvent?.invoke(
            TogetherServerEvent.ParticipantJoined(
                TogetherParticipant(
                    id = participantId,
                    name = guest.name,
                    isHost = false,
                    isPending = false,
                    isConnected = true,
                ),
            ),
        )
        rebuildParticipantsSnapshot()
    }

    suspend fun kickParticipant(participantId: String, reason: String?) {
        if (!guests.containsKey(participantId)) return
        runCatching {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    KickParticipant(sessionId = sessionId, participantId = participantId, reason = reason),
                ),
            )
        }
    }

    suspend fun banParticipant(participantId: String, reason: String?) {
        if (!guests.containsKey(participantId)) return
        runCatching {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    BanParticipant(sessionId = sessionId, participantId = participantId, reason = reason),
                ),
            )
        }
    }

    /**
     * Asks the relay to hand the party to [participantId]. The relay swaps roles and the
     * room keys, then tells everyone with host_transferred.
     */
    suspend fun transferHost(participantId: String) {
        runCatching {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    HostTransfer(sessionId = sessionId, participantId = participantId),
                ),
            )
        }
    }

    /** Tells the relay the party can now hold [maxMembers] devices. */
    suspend fun updateCapacity(maxMembers: Int) {
        runCatching {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    RoomSettingsChange(
                        sessionId = sessionId,
                        maxMembers = maxMembers,
                        settings = mutex.withLock { settings },
                    ),
                ),
            )
        }
    }

    suspend fun broadcastRoomState(state: TogetherRoomState) {
        val snapshotSettings = mutex.withLock { settings }
        rebuildParticipantsSnapshot()
        val roomState =
            state.copy(
                hostId = hostId,
                settings = snapshotSettings,
                // Live participants first, then anyone the room still remembers, so a
                // device can name the actor behind a change even if that person left.
                participants = (lastParticipants + state.participants).distinctBy { it.id },
            )

        runCatching {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    RoomStateMessage(roomState),
                ),
            )
        }
    }

    private fun rebuildParticipantsSnapshot() {
        // Names of everyone this device has seen. guests only holds the live ones, so a
        // name looked up after someone left used to vanish and the log fell back to the
        // host's name. Keep them for the session.
        guests.values.forEach { roster[it.participantId] = it.name }
        roster[hostId] = hostDisplayName
        val host =
            TogetherParticipant(
                id = hostId,
                name = hostDisplayName,
                isHost = true,
                isPending = false,
                isConnected = true,
            )

        val guestList =
            guests.values
                .sortedBy { it.name.lowercase() }
                .map {
                    TogetherParticipant(
                        id = it.participantId,
                        name = it.name,
                        isHost = false,
                        isPending = it.pending,
                        isConnected = true,
                    )
                }

        lastParticipants = buildList {
            add(host)
            val live = guestList.map { it.id }.toSet()
            addAll(guestList)
            // Everyone else is remembered as not connected.
            addAll(
                roster
                    .filterKeys { it !in live && it != hostId }
                    .map { (id, name) -> TogetherParticipant(id = id, name = name, isHost = false, isConnected = false) },
            )
        }
    }

    /** The close frame the relay sent, or null when the socket ended without one. */
    private suspend fun relayCloseReason(ws: WebSocketSession): CloseReason? =
        runCatching<CloseReason?> { ws.closeReason.await() }.getOrNull()

    private suspend fun runLoop(ws: WebSocketSession, wsUrl: String) {
        loopJob =
            scope.launch {
                var closeReason: CloseReason? = null
                try {
                    while (true) {
                        val frame =
                            try {
                                ws.incoming.receive()
                            } catch (_: ClosedReceiveChannelException) {
                                // The relay's close frame is how a replacement close from a
                                // transfer is told apart from a dropped link.
                                closeReason = relayCloseReason(ws)
                                break
                            }

                        val text = (frame as? Frame.Text)?.readText() ?: continue
                        val message =
                            runCatching { TogetherJson.json.decodeFromString(TogetherMessage.serializer(), text) }
                                .getOrElse {
                                    onEvent?.invoke(TogetherServerEvent.Error("Failed to decode message", it))
                                    continue
                                }

                        when (message) {
                            is ServerWelcome -> {
                                if (message.sessionId == sessionId) {
                                    hostParticipantId = message.participantId
                                    mutex.withLock { settings = message.settings }
                                    startHeartbeat(ws)
                                }
                            }

                            is HeartbeatPong -> {
                                if (message.sessionId == sessionId) {
                                    clock.onPong(
                                        sentAtElapsedMs = message.clientElapsedRealtimeMs,
                                        receivedAtElapsedMs = android.os.SystemClock.elapsedRealtime(),
                                        serverElapsedMs = message.serverElapsedRealtimeMs,
                                    )
                                }
                            }

                            is JoinRequest -> {
                                if (message.sessionId == sessionId) {
                                    val participant = message.participant.copy(isHost = false, isConnected = true, isPending = true)
                                    guests[participant.id] =
                                        Guest(
                                            participantId = participant.id,
                                            clientId = "",
                                            name = participant.name,
                                            pending = true,
                                        )
                                    rebuildParticipantsSnapshot()
                                    publishPendingApprovals()
                                    onEvent?.invoke(TogetherServerEvent.JoinRequested(participant))
                                }
                            }

                            is RoomStateMessage -> {
                                if (message.state.sessionId == sessionId) {
                                    // The party can be handed over: the phone that used to host
                                    // reopens as host and needs to know who is here, or it
                                    // starts from an empty room and its first publish would
                                    // quietly drop everyone else.
                                    message.state.participants.forEach { participant ->
                                        if (participant.isHost) return@forEach
                                        guests[participant.id] =
                                            Guest(
                                                participantId = participant.id,
                                                clientId = "",
                                                name = participant.name,
                                                pending = participant.isPending,
                                            )
                                    }
                                    rebuildParticipantsSnapshot()
                                }
                            }

                            is ParticipantJoined -> {
                                if (message.sessionId == sessionId) {
                                    val participant = message.participant.copy(isHost = false, isConnected = true, isPending = false)
                                    guests[participant.id] =
                                        Guest(
                                            participantId = participant.id,
                                            clientId = "",
                                            name = participant.name,
                                            pending = false,
                                        )
                                    rebuildParticipantsSnapshot()
                                    publishPendingApprovals()
                                    onEvent?.invoke(
                                        TogetherServerEvent.ParticipantJoined(
                                            participant = participant,
                                            participants = message.participants,
                                        ),
                                    )
                                }
                            }

                            is HostTransferred -> {
                                if (message.sessionId == sessionId) {
                                    // Our device is no longer the host; the party is still
                                    // running and whoever was handed it now drives playback.
                                    if (message.hostId != hostId) {
                                        // The notice carries the key this phone holds now, so
                                        // a drop later is reopened as a guest instead of with
                                        // a key the relay has already retired.
                                        onEvent?.invoke(
                                            TogetherServerEvent.HostTransferred(message.hostId, message.guestKey),
                                        )
                                    }
                                }
                            }

                            is RoomSettingsUpdated -> {
                                if (message.sessionId == sessionId) {
                                    mutex.withLock { settings = message.settings }
                                    onEvent?.invoke(
                                        TogetherServerEvent.SettingsUpdated(
                                            maxMembers = message.maxMembers,
                                            settings = message.settings,
                                        ),
                                    )
                                }
                            }

                            is RoomSummaryMessage -> {
                                if (message.sessionId == sessionId) {
                                    // The relay just corrected the roster. Anyone it no
                                    // longer lists is gone, and anyone it lists is here.
                                    val live = message.participants.filter { it.isConnected }
                                    val liveIds = live.map { it.id }.toSet()
                                    // A roster that names nobody is not a party of one: the host
                                    // itself is always connected, so a summary with no live rows
                                    // came from a relay state older than the socket (a guest who
                                    // had just rejoined). Dropping the list on it emptied the
                                    // party and showed "0 connected" beside a connected guest.
                                    if (live.isNotEmpty()) {
                                        guests.keys.toList().forEach { id ->
                                            if (id !in liveIds) guests.remove(id)
                                        }
                                    }
                                    // Only the participants the relay says are connected may be
                                    // added back. The roster also remembers people who left, so
                                    // re-adding every listed row put the guest the relay had just
                                    // marked disconnected straight back in the host's list - the
                                    // host kept showing him while his own phone already said he
                                    // was removed.
                                    live.forEach { participant ->
                                        if (participant.id !in guests.keys && participant.id != hostId) {
                                            guests[participant.id] =
                                                Guest(
                                                    participantId = participant.id,
                                                    clientId = "",
                                                    name = participant.name,
                                                    pending = participant.isPending,
                                                )
                                        }
                                    }
                                    rebuildParticipantsSnapshot()
                                    publishPendingApprovals()
                                    onEvent?.invoke(TogetherServerEvent.RosterUpdated)
                                }
                            }

                            is ParticipantLeft -> {
                                if (message.sessionId == sessionId) {
                                    // Keep the name: the activity log names who left, and the
                                    // guest is gone from the live list by the time it is drawn.
                                    // The published state is what the log is diffed against, so
                                    // a row dropped from here without a publish came back from
                                    // the older state a moment later - "left", then "joined"
                                    // again for a phone that never returned.
                                    val gone = guests.remove(message.participantId)
                                    gone?.name?.let { name -> roster[message.participantId] = name }
                                    rebuildParticipantsSnapshot()
                                    publishPendingApprovals()
                                    onEvent?.invoke(TogetherServerEvent.ParticipantLeft(message.participantId, message.reason))
                                }
                            }

                            is ControlRequest -> {
                                if (message.sessionId == sessionId) onEvent?.invoke(TogetherServerEvent.ControlRequested(message))
                            }

                            is AddTrackRequest -> {
                                if (message.sessionId == sessionId) onEvent?.invoke(TogetherServerEvent.AddTrackRequested(message))
                            }

                            is ServerError -> {
                                onEvent?.invoke(TogetherServerEvent.Error(message.message, null))
                            }

                            else -> Unit
                        }
                    }
                } catch (t: kotlinx.coroutines.CancellationException) {
                    throw t
                } catch (t: Throwable) {
                    // A socket this class closed on purpose - a transfer, a leave, a newer
                    // connection replacing this one - is not a failure to report.
                    if (!closingOnPurpose) {
                        // Name the actual cause. A bare "Connection loop failed" gave no way to
                        // tell a closed socket from a decode error from a network drop.
                        val detail = t.message?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
                        onEvent?.invoke(
                            TogetherServerEvent.Error("Connection loop failed: $detail", t),
                        )
                    }
                } finally {
                    hostParticipantId = null
                    guests.clear()
                    lastParticipants = emptyList()
                    // A socket handed to a listener after a transfer is alive and in use:
                    // it must not be closed here, or the phone that just lost the party goes
                    // silent at the moment it should start listening to the new host.
                    if (!closingOnPurpose) {
                        runCatching { ws.close(CloseReason(CloseReason.Codes.NORMAL, "Disconnected")) }
                        // Only forget the socket if it is still the one this loop read; a
                        // newer connection may already have replaced it.
                        val stored = this@TogetherOnlineHost.session
                        if (stored === ws) this@TogetherOnlineHost.session = null
                        // A close the relay makes because a newer connection replaced this one
                        // is not a failure to report. Every other close is a real drop, which
                        // the caller retries.
                        if (!wasReplacedByNewerConnection(closeReason)) {
                            onEvent?.invoke(
                                TogetherServerEvent.Error(
                                    closeReason?.message?.takeIf { it.isNotBlank() } ?: "Disconnected",
                                    null,
                                ),
                            )
                        }
                    }
                }
            }
        loopJob?.join()
    }
}
