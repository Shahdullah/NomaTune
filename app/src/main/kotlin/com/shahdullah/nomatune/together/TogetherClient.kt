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
import io.ktor.client.engine.cio.CIO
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.ClosedReceiveChannelException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import timber.log.Timber

sealed interface TogetherClientEvent {
    data class Welcome(
        val welcome: ServerWelcome,
    ) : TogetherClientEvent

    data class RoomState(
        val state: TogetherRoomState,
    ) : TogetherClientEvent

    data class JoinDecision(
        val decision: com.shahdullah.nomatune.together.JoinDecision,
    ) : TogetherClientEvent

    data class ServerIssue(
        val message: String,
        val code: String? = null,
        /** Set when the relay itself dropped this phone because it was kicked or banned. */
        val removed: Boolean = false,
    ) : TogetherClientEvent

    data class Error(
        val message: String,
        val throwable: Throwable? = null,
    ) : TogetherClientEvent

    data class HeartbeatPong(
        val pong: com.shahdullah.nomatune.together.HeartbeatPong,
        val receivedAtElapsedRealtimeMs: Long,
    ) : TogetherClientEvent

    /** The relay reported a join, along with everyone it can name. */
    data class ParticipantsKnown(
        val participants: List<TogetherParticipant>,
    ) : TogetherClientEvent

    /** The party was handed to someone else: possibly this device, possibly another one. */
    data class HostChanged(
        val hostId: String,
        val isSelf: Boolean,
        val hostKey: String? = null,
        val guestKey: String? = null,
    ) : TogetherClientEvent

    /** The host changed the party size or its permissions. */
    data class SettingsChanged(
        val maxMembers: Int,
        val settings: TogetherRoomSettings,
    ) : TogetherClientEvent

    data object Disconnected : TogetherClientEvent
}

@Immutable
sealed class TogetherClientState {
    data object Idle : TogetherClientState()
    data class Connecting(val joinInfo: TogetherJoinInfo) : TogetherClientState()
    data class Connected(val session: TogetherJoinInfo) : TogetherClientState()
    data class ConnectingRemote(
        val wsUrl: String,
        val sessionId: String,
    ) : TogetherClientState()

    data class ConnectedRemote(
        val wsUrl: String,
        val sessionId: String,
    ) : TogetherClientState()
}

class TogetherClient(
    private val externalScope: CoroutineScope,
    clientId: String = UUID.randomUUID().toString(),
    private val bearerToken: String? = null,
) {
    /**
     * Two engines, because the two kinds of party fail differently.
     *
     * OkHttp refuses plain ws:// to some private addresses and, worse, answers a refused
     * cleartext upgrade by retrying over TLS - which surfaces as "Unable to parse TLS
     * packet header" when the other end is a plain server. The CIO engine has no TLS
     * upgrade path for ws://, so a LAN party either connects or fails honestly.
     */
    private fun buildClient(useCio: Boolean): HttpClient =
        if (useCio) {
            HttpClient(CIO) {
                engine {
                    requestTimeout = 30_000
                }
                install(WebSockets) {
                    pingIntervalMillis = 25_000
                }
            }
        } else {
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
        }

    private val client = buildClient(useCio = false)
    private val lanClient = buildClient(useCio = true)

    private val scope = CoroutineScope(externalScope.coroutineContext + SupervisorJob())

    private val _state = MutableStateFlow<TogetherClientState>(TogetherClientState.Idle)
    val state = _state.asStateFlow()

    /** The session this socket is in, once it has one. */
    @Volatile
    private var activeSessionId: String? = null

    private val _events = MutableSharedFlow<TogetherClientEvent>(extraBufferCapacity = 64)
    val events = _events.asSharedFlow()

    private var session: WebSocketSession? = null
    private var loopJob: Job? = null
    private var selfParticipantId: String? = null

    /**
     * Every attempt to open the socket gets a number. A failure is only reported when it
     * belongs to the newest attempt: a socket that this app replaced a moment ago fails too,
     * and reporting that failure is what put "409 Conflict" on the screen after a host
     * transfer even though the replacement socket had connected fine.
     */
    @Volatile
    private var connectGeneration: Int = 0
    private val clientId = clientId.trim().ifBlank { UUID.randomUUID().toString() }.take(64)
    private val normalizedBearerToken: String? = bearerToken?.trim()?.takeIf { it.isNotBlank() }

    fun connect(joinInfo: TogetherJoinInfo, displayName: String) {
        scope.launch {
            disconnect()
            _state.value = TogetherClientState.Connecting(joinInfo)

            val wsUrl = joinInfo.toWebSocketUrl()
            val urls = listOfNotNull(wsUrl, alternateWebSocketSchemeOrNull(wsUrl)).distinct()

            val token = normalizedBearerToken

            val generation = ++connectGeneration
            var lastError: Throwable? = null
            for (candidate in urls) {
                try {
                    clientFor(candidate).webSocket(
                        urlString = candidate,
                        request = {
                            if (token != null) header("Authorization", "Bearer $token")
                        },
                    ) {
                        session = this
                        val hello =
                            ClientHello(
                                protocolVersion = TogetherProtocolVersion,
                                sessionId = joinInfo.sessionId,
                                sessionKey = joinInfo.sessionKey,
                                clientId = clientId,
                                displayName = displayName.trim(),
                            )
                        send(TogetherJson.json.encodeToString(TogetherMessage.serializer(), hello))
                        _state.value = TogetherClientState.Connected(joinInfo)
                        runLoop(this, joinInfo.sessionId)
                    }
                    return@launch
                } catch (t: Throwable) {
                    lastError = t
                }
            }

            deliverUpgradeFailure(generation, lastError)
            _state.value = TogetherClientState.Idle
        }
    }

    fun connect(
        wsUrl: String,
        sessionId: String,
        sessionKey: String,
        displayName: String,
    ) {
        scope.launch {
            disconnect()
            _state.value = TogetherClientState.ConnectingRemote(wsUrl = wsUrl, sessionId = sessionId)

            val urls = listOfNotNull(wsUrl.trim(), alternateWebSocketSchemeOrNull(wsUrl.trim())).distinct()

            val token = normalizedBearerToken

            val generation = ++connectGeneration
            var lastError: Throwable? = null
            // The relay answers 409 while the socket this phone is replacing is still
            // attached to the room, and 403 for the split second its keys are being swapped
            // by a transfer. Both are races with our own previous socket, not refusals, so
            // the same URL is tried again once before the phone is told anything.
            for (pass in 0..1) {
                for (candidate in urls) {
                    try {
                        clientFor(candidate).webSocket(
                            urlString = candidate,
                            request = {
                                if (token != null) header("Authorization", "Bearer $token")
                            },
                        ) {
                            session = this
                            activeSessionId = sessionId
                            val hello =
                                ClientHello(
                                    protocolVersion = TogetherProtocolVersion,
                                    sessionId = sessionId,
                                    sessionKey = sessionKey,
                                    clientId = clientId,
                                    displayName = displayName.trim().ifBlank { "Guest" },
                                )
                            send(TogetherJson.json.encodeToString(TogetherMessage.serializer(), hello))
                            _state.value = TogetherClientState.ConnectedRemote(wsUrl = candidate, sessionId = sessionId)
                            runLoop(this, sessionId)
                        }
                        return@launch
                    } catch (t: Throwable) {
                        lastError = t
                    }
                }
                if (pass == 0 && isUpgradeRace(lastError) && generation == connectGeneration) {
                    kotlinx.coroutines.delay(700)
                } else {
                    break
                }
            }

            deliverUpgradeFailure(generation, lastError)
            _state.value = TogetherClientState.Idle
        }
    }

    /**
     * A refused upgrade caused by our own previous socket still being counted, not by the
     * party actually being full. 409 and 403 both happen in the beat after a transfer.
     */
    private fun isUpgradeRace(t: Throwable?): Boolean {
        if (t == null) return false
        val raw = generateSequence(t) { it.cause }.lastOrNull()?.message.orEmpty()
        return raw.contains("409") || raw.contains("403")
    }

    /** Reports a failed upgrade, unless a newer socket has already taken over. */
    private fun deliverUpgradeFailure(generation: Int, t: Throwable?) {
        if (generation != connectGeneration) return
        val message = connectionFailureMessage(t)
        // A socket that ended because this app closed it is not a failure worth a card.
        if (message == "Connection closed") return
        _events.tryEmit(TogetherClientEvent.Error(message, t))
    }

    /**
     * The other scheme to try when an upgrade fails.
     *
     * A plain ws:// URL pointing at a private address gets no alternative: that server is
     * plain http, so wss:// can only produce a TLS error. Trying it is what turned a blocked
     * LAN connection into the meaningless message "Unable to parse TLS packet header".
     */
    private fun alternateWebSocketSchemeOrNull(url: String): String? {
        val trimmed = url.trim()
        return when {
            trimmed.startsWith("ws://") -> null
            trimmed.startsWith("wss://") -> "ws://${trimmed.removePrefix("wss://")}"
            else -> null
        }
    }

    private fun webSocketHost(url: String): String =
        url.substringAfter("://").substringBefore('/').substringBefore(':').trim()

    /** True for the addresses a phone can host a wifi party on. */
    private fun isPrivateHost(host: String): Boolean {
        if (host.isBlank()) return false
        if (host == "localhost") return true
        val parts = host.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        return when {
            octets[0] == 10 -> true
            octets[0] == 127 -> true
            octets[0] == 192 && octets[1] == 168 -> true
            octets[0] == 172 && octets[1] in 16..31 -> true
            else -> false
        }
    }

    /** A LAN party is plain ws:// to a private address, so it uses the plain engine. */
    private fun clientFor(url: String): HttpClient =
        if (url.trim().startsWith("ws://") && isPrivateHost(webSocketHost(url))) lanClient else client

    /** True for drops that are normal on a phone (sleep, network switch, idle timeout). */
    /** True when the socket ended because this app closed it, not because it broke. */
    private fun isOwnClose(t: Throwable?): Boolean {
        if (t == null) return false
        if (t is kotlinx.coroutines.CancellationException) return true
        val root = generateSequence(t) { it.cause }.lastOrNull()
        val raw = root?.message?.trim().orEmpty()
        return raw.contains("StandaloneCoroutine", ignoreCase = true) ||
            raw.contains("was cancelled", ignoreCase = true)
    }

    private fun isRecoverableDrop(t: Throwable): Boolean {
        if (t is kotlinx.coroutines.CancellationException) return false
        val root = generateSequence(t) { it.cause }.lastOrNull() ?: return false
        val text = buildString {
            append(root::class.java.simpleName)
            append(' ')
            append(root.message.orEmpty())
            generateSequence(t) { it.cause }.forEach { append(' ').append(it::class.java.simpleName).append(' ').append(it.message.orEmpty()) }
        }.lowercase()
        return listOf("cancel", "closed", "timeout", "timed out", "disconnected", "reset", "broken pipe", "eof")
            .any { text.contains(it) }
    }

    /**
     * Turns a socket failure into something a listener can act on.
     *
     * The raw text ("Unable to parse TLS packet header", "ECONNABORTED") is a symptom of the
     * phone being unable to open a plain connection on the local network, so it is reported
     * as that rather than echoed.
     */
    private fun connectionFailureMessage(t: Throwable?): String {
        val root = generateSequence(t) { it.cause }.lastOrNull()
        val raw = root?.message?.trim().orEmpty()
        // A cancelled coroutine is a socket this app closed - leaving the party, or a listener
        // socket being replaced after a transfer. It is not a connection failure and must not
        // be shown as one: "StandaloneCoroutine was cancelled" is a coroutine's name, not
        // something a person can act on.
        if (isOwnClose(t)) return "Connection closed"
        // The socket layer reports a refused upgrade as "Expected HTTP 101 response but was
        // '409 Conflict'" - words nobody can act on. Say which one it was instead.
        if (raw.contains("409")) return "This party is already full - the host can raise the party size."
        if (raw.contains("403")) return "This phone is no longer allowed in the party - join again with the new code."
        if (raw.contains("404")) return "That party no longer exists."
        if (raw.contains("410")) return "That party has expired."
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

        // A machine-level abort with no useful text is what a cleartext block, a firewall,
        // or a wrong address looks like from here. Say what to try instead of echoing
        // "ECONNABORTED" and leaving the user to guess.
        // A TLS complaint about a LAN party means the phone tried to secure a plain local
        // connection - nothing the listener did, and nothing they can fix by retrying.
        if (raw.contains("TLS", ignoreCase = true)) {
            return "Connection failed: the phone could not open a plain connection to the host. " +
                "Allow NomaTune local network access, check both phones are on the same wifi, or use an Online party."
        }
        val detail =
            reason ?: raw.takeIf {
                it.isNotBlank() &&
                    !it.contains("ECONNABORTED", true) &&
                    !it.contains("isConnected failed", true) &&
                    !it.contains("TLS", true)
            }
        return if (detail == null) {
            "Connection failed: the phone could not open a socket to the host. Allow NomaTune " +
                "local network access, check both phones are on the same wifi, or use an Online party."
        } else {
            "Connection failed: $detail"
        }
    }

    /**
     * Says goodbye before the socket closes.
     *
     * Should be sent before [disconnect]. Closing a socket without it leaves the relay to
     * decide what happened, and it announced a leave that the phone then undid a second later
     * by reconnecting - which is what made the host show "left" and "joined" in the same
     * breath. Stopping for good (a kick, a ban, a closed party) sends nothing on purpose.
     */
    suspend fun sendLeave(sessionId: String?) {
        val id = sessionId?.takeIf { it.isNotBlank() } ?: activeSessionId ?: return
        val connection = session ?: return
        val pid = selfParticipantId ?: return
        // Sent here rather than launched: the caller closes the socket on the next line, and
        // a frame handed to a coroutine that has not run yet never reaches the relay.
        runCatching {
            connection.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    ClientLeave(sessionId = id, participantId = pid),
                ),
            )
        }
    }

    /**
     * Says goodbye, and only if this socket is a listener.
     *
     * A phone that started the party or was handed it is hosting: the relay drops it from the
     * list when its host socket goes, and a party that begins as a party of one is not an
     * event anyone needs in the log.
     */
    suspend fun sendLeaveIfGuest(sessionId: String? = null) {
        if (_state.value !is TogetherClientState.ConnectedRemote) return
        sendLeave(sessionId)
    }

    suspend fun disconnect() {
        loopJob?.cancel()
        loopJob?.cancelAndJoin()
        loopJob = null
        runCatching { session?.close(CloseReason(CloseReason.Codes.NORMAL, "Disconnect")) }
        session = null
        activeSessionId = null
        selfParticipantId = null
        _state.value = TogetherClientState.Idle
    }

    fun requestControl(sessionId: String, action: ControlAction) {
        val pid = selfParticipantId ?: return
        scope.launch {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    ControlRequest(sessionId = sessionId, participantId = pid, action = action),
                ),
            )
        }
    }

    fun requestAddTrack(sessionId: String, track: TogetherTrack, mode: AddTrackMode) {
        val pid = selfParticipantId ?: return
        scope.launch {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    AddTrackRequest(sessionId = sessionId, participantId = pid, track = track, mode = mode),
                ),
            )
        }
    }

    fun sendHeartbeat(sessionId: String, pingId: Long, clientElapsedRealtimeMs: Long) {
        scope.launch {
            session?.send(
                TogetherJson.json.encodeToString(
                    TogetherMessage.serializer(),
                    HeartbeatPing(
                        sessionId = sessionId,
                        pingId = pingId,
                        clientElapsedRealtimeMs = clientElapsedRealtimeMs,
                    ),
                ),
            )
        }
    }

    private suspend fun runLoop(session: WebSocketSession, sessionId: String) {
        loopJob =
            scope.launch {
                try {
                    while (true) {
                        val frame =
                            try {
                                session.incoming.receive()
                            } catch (_: ClosedReceiveChannelException) {
                                break
                            }

                        val text = (frame as? Frame.Text)?.readText() ?: continue
                        val message =
                            runCatching { TogetherJson.json.decodeFromString(TogetherMessage.serializer(), text) }
                                .getOrElse {
                                    _events.tryEmit(TogetherClientEvent.Error("Failed to decode message", it))
                                    continue
                                }

                        when (message) {
                            is ServerWelcome -> {
                                if (message.sessionId == sessionId) {
                                    selfParticipantId = message.participantId
                                    _events.tryEmit(TogetherClientEvent.Welcome(message))
                                }
                            }

                            is RoomStateMessage -> {
                                if (message.state.sessionId == sessionId) {
                                    _events.tryEmit(TogetherClientEvent.RoomState(message.state))
                                }
                            }

                            is com.shahdullah.nomatune.together.JoinDecision -> {
                                if (message.sessionId == sessionId && message.participantId == selfParticipantId) {
                                    _events.tryEmit(TogetherClientEvent.JoinDecision(message))
                                }
                            }

                            is KickParticipant -> {
                                if (message.sessionId == sessionId && message.participantId == selfParticipantId) {
                                    val detail = message.reason?.trim().orEmpty().ifBlank { "Kicked" }
                                    _events.tryEmit(TogetherClientEvent.Error(detail, null))
                                    break
                                }
                            }

                            is BanParticipant -> {
                                if (message.sessionId == sessionId && message.participantId == selfParticipantId) {
                                    val detail = message.reason?.trim().orEmpty().ifBlank { "Banned" }
                                    _events.tryEmit(TogetherClientEvent.Error(detail, null))
                                    break
                                }
                            }

                            is HeartbeatPong -> {
                                if (message.sessionId == sessionId) {
                                    _events.tryEmit(
                                        TogetherClientEvent.HeartbeatPong(
                                            pong = message,
                                            receivedAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                                        ),
                                    )
                                }
                            }

                            is ParticipantJoined -> {
                                if (message.sessionId == sessionId) {
                                    // The roster includes people who have since left, so the
                                    // activity log can still name them.
                                    val known = buildList {
                                        addAll(message.participants)
                                        add(message.participant)
                                    }.distinctBy { it.id }
                                    _events.tryEmit(TogetherClientEvent.ParticipantsKnown(known))
                                }
                            }

                            is HostTransferred -> {
                                if (message.sessionId == sessionId) {
                                    _events.tryEmit(
                                        TogetherClientEvent.HostChanged(
                                            hostId = message.hostId,
                                            isSelf = message.hostId == selfParticipantId,
                                            hostKey = message.hostKey,
                                            guestKey = message.guestKey,
                                        ),
                                    )
                                }
                            }

                            is RoomSettingsUpdated -> {
                                if (message.sessionId == sessionId) {
                                    _events.tryEmit(
                                        TogetherClientEvent.SettingsChanged(
                                            maxMembers = message.maxMembers,
                                            settings = message.settings,
                                        ),
                                    )
                                }
                            }

                            is ServerError -> {
                                _events.tryEmit(
                                    TogetherClientEvent.ServerIssue(
                                        message = message.message,
                                        code = message.code,
                                        // The relay tags the message it sends a socket it is
                                        // about to close, so the phone can stop instead of
                                        // reconnecting into a refusal. "removed" is the tag it
                                        // sends the second time: a phone that was kicked and
                                        // reconnected anyway used to read that as a plain
                                        // error and try again, for ever, which is what put a
                                        // stream of reconnects behind the host's "he joined"
                                        // line a moment after the kick.
                                        removed = message.code == "kick" || message.code == "ban" || message.code == "removed",
                                    ),
                                )
                            }

                            else -> Unit
                        }
                    }
                } catch (t: kotlinx.coroutines.CancellationException) {
                    throw t
                } catch (t: Throwable) {
                    // A link that drops on its own (a heartbeat timeout, a network change, a
                    // half-closed socket on mobile data) used to be reported to the user as a
                    // failure. The party is still fine, so reconnect quietly and keep the
                    // activity log for things the user actually did.
                    if (isRecoverableDrop(t)) {
                        // The socket dropped on its own; that is not something the user did and
                        // it is about to be reconnected, so it must not land in the activity log
                        // as an error the way "Connection failed: ... was cancelled" did.
                        Timber.tag("Together").i(t, "socket dropped, reconnecting")
                    } else {
                        if (isOwnClose(t)) {
                            // Our own close: the caller already reported what it did.
                            Timber.tag("Together").i(t, "socket closed by the app")
                        } else {
                            val detail = t.message?.takeIf { it.isNotBlank() } ?: t::class.java.simpleName
                            _events.tryEmit(TogetherClientEvent.Error("Connection loop failed: $detail", t))
                        }
                    }
                } finally {
                    _events.tryEmit(TogetherClientEvent.Disconnected)
                    _state.value = TogetherClientState.Idle
                }
            }
        // Do not sit on the caller's coroutine while the socket is open: the read loop has
        // its own job, and the caller (the service) only needs this call to hand the socket
        // over. Waiting here kept a service coroutine parked for the whole session.
        runCatching { loopJob?.join() }
    }
}
