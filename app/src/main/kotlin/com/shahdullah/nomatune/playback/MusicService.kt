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

@file:Suppress("DEPRECATION")

package com.shahdullah.nomatune.playback

import android.app.PendingIntent
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.BroadcastReceiver
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothClass
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.database.SQLException
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.media.AudioFocusRequest
import android.media.AudioAttributes as LegacyAudioAttributes
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.MediaCodecList
import android.media.audiofx.Virtualizer
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Binder
import android.os.PowerManager
import android.widget.Toast
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.ParserException
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Player.EVENT_TIMELINE_CHANGED
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Timeline
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceException
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.ContentMetadataMutations
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaController
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.shahdullah.nomatune.innertube.YouTube
import com.shahdullah.nomatune.innertube.models.YouTubeClient
import com.shahdullah.nomatune.innertube.models.SongItem
import com.shahdullah.nomatune.lyrics.LyricsPreloadManager
import com.shahdullah.nomatune.innertube.models.WatchEndpoint
import com.shahdullah.nomatune.MainActivity
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.constants.AudioNormalizationKey
import com.shahdullah.nomatune.constants.AudioOffload
import com.shahdullah.nomatune.constants.AudioQuality
import com.shahdullah.nomatune.constants.CrossfadeDurationKey
import com.shahdullah.nomatune.constants.CrossfadeEnabledKey
import com.shahdullah.nomatune.constants.CrossfadeGaplessKey
import com.shahdullah.nomatune.constants.AudioQualityKey
import com.shahdullah.nomatune.constants.AutoLoadMoreKey
import com.shahdullah.nomatune.constants.AutoDownloadOnLikeKey
import com.shahdullah.nomatune.constants.AutoSkipNextOnErrorKey
import com.shahdullah.nomatune.constants.AutoStartOnBluetoothKey
import com.shahdullah.nomatune.constants.InnerTubeCookieKey
import com.shahdullah.nomatune.constants.DiscordTokenKey
import com.shahdullah.nomatune.constants.DeviceMutePlaybackRecoveryVolumeKey
import com.shahdullah.nomatune.constants.EqualizerBandLevelsMbKey
import com.shahdullah.nomatune.constants.EqualizerBassBoostEnabledKey
import com.shahdullah.nomatune.constants.EqualizerBassBoostStrengthKey
import com.shahdullah.nomatune.constants.EqualizerEnabledKey
import com.shahdullah.nomatune.constants.EqualizerOutputGainEnabledKey
import com.shahdullah.nomatune.constants.EqualizerOutputGainMbKey
import com.shahdullah.nomatune.constants.EqualizerSelectedProfileIdKey
import com.shahdullah.nomatune.constants.EqualizerVirtualizerEnabledKey
import com.shahdullah.nomatune.constants.EqualizerVirtualizerStrengthKey
import com.shahdullah.nomatune.constants.EnableDiscordRPCKey
import com.shahdullah.nomatune.constants.HideExplicitKey
import com.shahdullah.nomatune.constants.HideVideoKey
import com.shahdullah.nomatune.constants.HistoryDuration
import com.shahdullah.nomatune.constants.HISTORY_DURATION_DEFAULT
import com.shahdullah.nomatune.constants.HISTORY_DURATION_MIN
import com.shahdullah.nomatune.constants.HISTORY_DURATION_MAX
import com.shahdullah.nomatune.constants.MediaSessionConstants.CommandToggleLike
import com.shahdullah.nomatune.constants.MediaSessionConstants.CommandToggleStartRadio
import com.shahdullah.nomatune.constants.MediaSessionConstants.CommandToggleRepeatMode
import com.shahdullah.nomatune.constants.MediaSessionConstants.CommandToggleShuffle
import com.shahdullah.nomatune.constants.PauseListenHistoryKey
import com.shahdullah.nomatune.constants.PauseOnDeviceMuteKey
import com.shahdullah.nomatune.constants.PermanentShuffleKey
import com.shahdullah.nomatune.constants.PersistentQueueKey
import com.shahdullah.nomatune.constants.PlayerStreamClient
import com.shahdullah.nomatune.constants.PlayerStreamClientKey
import com.shahdullah.nomatune.constants.PlayerVolumeKey
import com.shahdullah.nomatune.constants.RepeatModeKey
import com.shahdullah.nomatune.constants.ShowLyricsKey
import com.shahdullah.nomatune.constants.SkipSilenceKey
import com.shahdullah.nomatune.constants.MaxSongCacheSizeKey
import com.shahdullah.nomatune.constants.SmartTrimmerKey
import com.shahdullah.nomatune.constants.StopMusicOnTaskClearKey
import com.shahdullah.nomatune.constants.WakelockKey
import com.shahdullah.nomatune.constants.YtmSyncKey
import com.shahdullah.nomatune.db.MusicDatabase
import com.shahdullah.nomatune.db.entities.Event
import com.shahdullah.nomatune.db.entities.FormatEntity
import com.shahdullah.nomatune.lyrics.LyricsUtils.displayLyricsText
import com.shahdullah.nomatune.db.entities.RelatedSongMap
import com.shahdullah.nomatune.db.entities.Song
import com.shahdullah.nomatune.db.entities.SongEntity
import com.shahdullah.nomatune.db.entities.ArtistEntity
import com.shahdullah.nomatune.db.entities.AlbumEntity
import com.shahdullah.nomatune.di.DownloadCache
import com.shahdullah.nomatune.di.PlayerCache
import com.shahdullah.nomatune.storage.StorageFolderKind
import com.shahdullah.nomatune.storage.StorageLocationRepository
import com.shahdullah.nomatune.innertube.PlaybackAuthState
import com.shahdullah.nomatune.innertube.models.response.PlayerResponse
import com.shahdullah.nomatune.extensions.SilentHandler
import com.shahdullah.nomatune.extensions.collect
import com.shahdullah.nomatune.extensions.collectLatest
import com.shahdullah.nomatune.extensions.currentMetadata
import com.shahdullah.nomatune.extensions.directorySizeBytes
import com.shahdullah.nomatune.extensions.findNextMediaItemById
import com.shahdullah.nomatune.extensions.getCurrentQueueIndex
import com.shahdullah.nomatune.extensions.getQueueWindows
import com.shahdullah.nomatune.extensions.mediaItems
import com.shahdullah.nomatune.extensions.metadata
import com.shahdullah.nomatune.extensions.move
import com.shahdullah.nomatune.extensions.setOffloadEnabled
import com.shahdullah.nomatune.extensions.toMediaItem
import com.shahdullah.nomatune.extensions.toContinuationQueue
import com.shahdullah.nomatune.extensions.toPersistQueue
import com.shahdullah.nomatune.extensions.toQueue
import com.shahdullah.nomatune.innertube.pages.QueueChip
import com.shahdullah.nomatune.lyrics.LyricsHelper
import com.shahdullah.nomatune.models.PersistQueue
import com.shahdullah.nomatune.models.PersistQueueEntry
import com.shahdullah.nomatune.models.PersistPlayerState
import com.shahdullah.nomatune.models.QueueData
import com.shahdullah.nomatune.models.QueueType
import com.shahdullah.nomatune.models.toMediaMetadata
import com.shahdullah.nomatune.playback.queues.EmptyQueue
import com.shahdullah.nomatune.playback.queues.ListQueue
import com.shahdullah.nomatune.playback.queues.Queue
import com.shahdullah.nomatune.playback.queues.YouTubeQueue
import com.shahdullah.nomatune.playback.queues.filterExplicit
import com.shahdullah.nomatune.playback.queues.filterVideo
import com.shahdullah.nomatune.playback.stream.AudioStreamRequest
import com.shahdullah.nomatune.playback.stream.PlaybackHttpClient
import com.shahdullah.nomatune.playback.stream.ResolveAudioStreamUseCase
import com.shahdullah.nomatune.playback.stream.ResolvedAudioStream
import com.shahdullah.nomatune.playback.stream.StreamPurpose
import com.shahdullah.nomatune.playback.stream.StreamSource
import com.shahdullah.nomatune.morideobfuscator.youtubei.YoutubeiException
import com.shahdullah.nomatune.utils.CoilBitmapLoader
import com.shahdullah.nomatune.ui.screens.settings.DiscordPresenceManager
import com.shahdullah.nomatune.utils.AuthScopedCacheValue
import com.shahdullah.nomatune.utils.SyncUtils
import com.shahdullah.nomatune.utils.YTPlayerUtils
import com.shahdullah.nomatune.utils.StreamClientUtils
import com.shahdullah.nomatune.utils.dataStore
import com.shahdullah.nomatune.utils.enumPreference
import com.shahdullah.nomatune.utils.get
import com.shahdullah.nomatune.utils.getAsync
import com.shahdullah.nomatune.utils.isInternetAvailable
import com.shahdullah.nomatune.utils.isLowDataModeActive
import com.shahdullah.nomatune.utils.isLocalMediaId
import com.shahdullah.nomatune.utils.getPresenceIntervalMillis
import com.shahdullah.nomatune.utils.retryWithoutPlaybackLoginContext
import com.shahdullah.nomatune.utils.reportException
import com.shahdullah.nomatune.utils.NetworkConnectivityObserver
import dagger.hilt.android.AndroidEntryPoint
import com.shahdullah.nomatune.ui.screens.settings.ListenBrainzManager
import com.shahdullah.nomatune.constants.ListenBrainzEnabledKey
import com.shahdullah.nomatune.constants.ListenBrainzTokenKey
import com.shahdullah.nomatune.lastfm.LastFM
import com.shahdullah.nomatune.constants.EnableLastFMScrobblingKey
import com.shahdullah.nomatune.constants.LastFMSessionKey
import com.shahdullah.nomatune.constants.LastFMUseNowPlaying
import com.shahdullah.nomatune.constants.ScrobbleDelayPercentKey
import com.shahdullah.nomatune.constants.ScrobbleMinSongDurationKey
import com.shahdullah.nomatune.constants.ScrobbleDelaySecondsKey
import com.shahdullah.nomatune.constants.TogetherClientIdKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.shahdullah.nomatune.constants.CustomThemeColorKey
import com.shahdullah.nomatune.constants.DynamicThemeKey
import com.shahdullah.nomatune.constants.UserXpKey
import com.shahdullah.nomatune.ui.screens.ProfileLevel
import com.shahdullah.nomatune.ui.theme.PlayerColorExtractor
import com.shahdullah.nomatune.ui.theme.ThemeSeedPalette
import com.shahdullah.nomatune.ui.theme.ThemeSeedPaletteCodec
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.EOFException
import java.io.FileOutputStream
import java.io.IOException
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.LocalDateTime
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.time.Duration.Companion.seconds
import timber.log.Timber
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Notification
import android.os.Build
import android.content.pm.ServiceInfo
import androidx.core.app.NotificationCompat

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class, UnstableApi::class)
@AndroidEntryPoint
class MusicService :
    MediaLibraryService(),
    Player.Listener,
    PlaybackStatsListener.Callback {
    @Inject
    lateinit var localPlayer: ExoPlayer
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var lyricsHelper: LyricsHelper

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var mediaLibrarySessionCallback: MediaLibrarySessionCallback

    @Inject
    lateinit var resolveAudioStream: ResolveAudioStreamUseCase

    private data class PlaybackRecoverySnapshot(
        val mediaId: String,
        val positionMs: Long,
        val playWhenReady: Boolean,
    )

    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var lastAudioFocusState = AudioManager.AUDIOFOCUS_NONE
    private var wasPlayingBeforeAudioFocusLoss = false
    private var pauseOnDeviceMuteEnabled = false
    private var deviceMutePlaybackRecoveryVolumePercent = 0
    private var wasAutoPausedByDeviceMute = false
    private var muteRecoveryObserver: ContentObserver? = null
    private var lastDeviceMutePlaybackNoticeAtElapsedMs = 0L
    private var hasAudioFocus = false
    private var autoStartOnBluetoothEnabled = false
    private var bluetoothReceiverRegistered = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var wakelockEnabled = false
    private var audioDeviceCallbackRegistered = false
    private var audioRouteRecoveryJob: Job? = null
    private var audiblePlaybackRecoveryJob: Job? = null
    private var lastAudioOutputDeviceSignature: String? = null
    private var lastAudioRouteRecoveryRealtimeMs = 0L

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) {
            if (addedDevices.any { it.isSink }) onAudioOutputDeviceChanged()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) {
            if (removedDevices.any { it.isSink }) onAudioOutputDeviceChanged()
        }
    }

    private var scopeJob = Job()
    private var scope = CoroutineScope(Dispatchers.Main + scopeJob)

    /**
     * Where a failure in this service's background work goes.
     *
     * The IO scope is a plain thread pool. A failure escaping a coroutine launched on it had
     * nowhere to go but the thread, and a throw on a bare pool thread ends the process - that
     * is the crash that arrived right after a transfer, a socket read failing while the party
     * was changing hands ("Software caused connection abort" from the websocket reader).
     *
     * A socket that breaks is not a reason to close the app: every failure this service can
     * produce is either reported on the Together screen by the code that owns it, or is a drop
     * that is about to be reconnected. It is logged, and the app stays up.
     */
    private val ioFailureHandler =
        kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
            Timber.tag("MusicService").w(throwable, "background failure, app kept running")
        }

    private var ioScope = CoroutineScope(Dispatchers.IO + scopeJob + ioFailureHandler)
    private val binder = MusicBinder()
    private var hasBoundClients = false
    private var idleStopJob: Job? = null

    private lateinit var connectivityManager: ConnectivityManager
    lateinit var connectivityObserver: NetworkConnectivityObserver
    val waitingForNetworkConnection = MutableStateFlow(false)
    private val isNetworkConnected = MutableStateFlow(false)

    private val audioQuality by enumPreference(
        this,
        AudioQualityKey,
        com.shahdullah.nomatune.constants.AudioQuality.HIGHEST
    )
    private val preferredStreamClient by enumPreference(
        this,
        PlayerStreamClientKey,
        PlayerStreamClient.ANDROID_VR
    )
    private val playbackUrlCache = ConcurrentHashMap<String, AuthScopedCacheValue>()
    private val remotePlaybackTrackingUrlCache = ConcurrentHashMap<String, String>()
    private val contentLengthCache = ConcurrentHashMap<String, Long>()
    private val cacheBypassMediaIds = ConcurrentHashMap.newKeySet<String>()
    private var playbackErrorRecoveryJob: Job? = null
    private val mediaOkHttpClient: OkHttpClient by lazy {
        OkHttpClient
            .Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request()
                val host = request.url.host
                val isYouTubeMediaHost =
                    host.endsWith("googlevideo.com") ||
                        host.endsWith("googleusercontent.com") ||
                        host.endsWith("youtube.com") ||
                        host.endsWith("youtube-nocookie.com") ||
                        host.endsWith("ytimg.com")

                if (!isYouTubeMediaHost) return@addInterceptor chain.proceed(request)

                val requestProfile = StreamClientUtils.resolveRequestProfile(request.url)
                val requestBuilder = request.newBuilder()
                if (request.header("User-Agent") == null) {
                    requestBuilder.header("User-Agent", requestProfile.userAgent)
                }
                if (request.header("Origin") == null && requestProfile.origin != null) {
                    requestBuilder.header("Origin", requestProfile.origin)
                }
                if (request.header("Referer") == null && requestProfile.referer != null) {
                    requestBuilder.header("Referer", requestProfile.referer)
                }
                chain.proceed(requestBuilder.build())
            }.addNetworkInterceptor { chain ->
                val request = chain.request()
                val response = chain.proceed(request)
                if (response.code == 403 &&
                    (request.url.host == "googlevideo.com" || request.url.host.endsWith(".googlevideo.com"))
                ) {
                    resolveAudioStream.reportRejectedStream(chain.call().request().url.toString())
                }
                response
            }.build()
    }

    private var currentQueue: Queue = EmptyQueue
        set(value) {
            if (field !== value && value !== recapAudioQueue) {
                recapAudioQueue = null
                recapQueueActive.value = false
                setRecapMuted(false)
            }
            field = value
        }
    private var recommendationQueue: YouTubeQueue? = null
    private var recommendationRequest: Job? = null
    private var recommendationGeneration = 0L
    private var recommendationSeed: String? = null
    private var recommendationBuffer: List<MediaItem> = emptyList()
    private var failedRecommendation: Triple<WatchEndpoint, Boolean, String?>? = null
    private var queuePageJob: Job? = null
    private var initialQueueJob: Job? = null
    private var pendingQueueRemoval: QueueRemoval? = null
    val queueRecommendations = MutableStateFlow(QueueRecommendations())
    var queueTitle: String? = null
    private var infiniteQueueJob: Job? = null
    private var infiniteQueueGeneration = 0L
    private val persistentStateLock = Any()
    private val persistentSaveGeneration = AtomicLong(0L)
    @Volatile
    private var isRestoringPersistentState = false
    @Volatile
    private var isHydratingRestoredQueue = false
    private val restoredQueueHydrationGeneration = AtomicLong(0L)
    @Volatile
    private var suppressAutoPlayback = false
    private var lastPresenceToken: String? = null
    @Volatile
    private var lastPresenceUpdateTime = 0L
    @Volatile
    private var lastLoginRecoveryPrompt: Pair<String, Long>? = null
    private val playbackStreamRecoveryTracker = PlaybackStreamRecoveryTracker()
    private var nextHistorySessionToken = 0L
    private var currentHistorySessionToken = 0L
    private var currentHistoryMediaId: String? = null
    private var currentHistoryAccumulatedPlayMs = 0L
    private var currentHistoryStartedAtElapsedMs: Long? = null
    private var currentHistoryEventId: Long? = null
    private var currentHistoryRemoteRegistered = false
    private var currentHistoryImmediateAttempted = false
    private var currentHistorySessionQueued = false
    private var historyThresholdJob: Job? = null
    private val pendingHistoryFinalizations = mutableMapOf<String, MutableList<PendingHistoryFinalization>>()
    private val historyRecordingJobs = ConcurrentHashMap<Long, kotlinx.coroutines.Deferred<ImmediateHistoryResult>>()

    val currentMediaMetadata = MutableStateFlow<com.shahdullah.nomatune.models.MediaMetadata?>(null)
    val queueRestoreCompleted = MutableStateFlow(false)
    val infiniteQueueLoading = MutableStateFlow(false)
    private val playerInitialized = MutableStateFlow(false)
    private val currentSong =
        currentMediaMetadata
            .flatMapLatest { mediaMetadata ->
                database.song(mediaMetadata?.id)
            }.flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.Lazily, null)
    private val currentFormat =
        currentMediaMetadata.flatMapLatest { mediaMetadata ->
            database.format(mediaMetadata?.id)
        }.flowOn(Dispatchers.IO)

    private val normalizeFactor = MutableStateFlow(1f)
    var playerVolume = MutableStateFlow(1f)

    /*
     * Ported from ArchiveTune for the Year in Music soundtrack. The recap reel plays a
     * generated queue; [recapAudioMuted] silences it without touching the user's own
     * volume, and [recapQueueActive] tells the UI whether the recap queue is the current one.
     */
    val recapAudioMuted = MutableStateFlow(false)
    val recapQueueActive = MutableStateFlow(false)
    private var recapAudioQueue: Queue? = null
    private val audioFocusVolumeFactor = MutableStateFlow(1f)
    private var crossfadeEnabled = false
    private var crossfadeDurationMs = 0L
    private var crossfadeGapless = false
    private var crossfadeTriggerJob: Job? = null
    private var crossfadeJob: Job? = null
    private var secondaryCrossfadePlayer: ExoPlayer? = null
    private var secondaryCrossfadeTarget: CrossfadeTarget? = null
    private var isCrossfading = false
    private var crossfadeHandoffInProgress = false
    private var crossfadeBaseVolume = 1f
    private var crossfadeProgress = 0f
    private var crossfadePlaybackRequested = false
    private var lyricsPreloadManager: LyricsPreloadManager? = null

    private val secondaryCrossfadeListener =
        object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Timber.tag(TAG).w(error, "Secondary crossfade player failed")
                scope.launch {
                    cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                    scheduleCrossfade()
                }
            }
        }

    private data class CrossfadeConfig(
        val enabled: Boolean,
        val durationSeconds: Float,
        val gapless: Boolean,
    )

    private data class CrossfadeTarget(
        val index: Int,
        val mediaId: String,
    )

    private data class PendingHistoryFinalization(
        val sessionToken: Long,
        val eventId: Long?,
        val remoteRegistered: Boolean,
    )

    private data class ImmediateHistoryResult(
        val eventId: Long?,
        val remoteRegistered: Boolean,
    )

    private fun PlayerResponse.PlaybackTracking.remotePlaybackTrackingUrl(): String? =
        videostatsPlaybackUrl?.baseUrl
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private fun isAppInForeground(): Boolean {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val appProcesses = activityManager.runningAppProcesses ?: return false
        return appProcesses.any { processInfo ->
            processInfo.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                processInfo.processName == packageName
        }
    }

    private fun promptLoginRecovery(mediaId: String, targetUrl: String) {
        if (!isAppInForeground()) return

        val now = System.currentTimeMillis()
        val lastPrompt = lastLoginRecoveryPrompt
        if (lastPrompt?.first == mediaId && now - lastPrompt.second < 10000L) return
        lastLoginRecoveryPrompt = mediaId to now

        val deepLink = Uri.parse("nomatune://login?url=${Uri.encode(targetUrl)}")
        val intent = Intent(Intent.ACTION_VIEW, deepLink, this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        runCatching {
            startActivity(intent)
        }.onFailure {
            Timber.e(it, "Failed to open login recovery for %s", mediaId)
        }
    }

    private fun Throwable.isRequestTimeout(): Boolean {
        var current: Throwable? = this
        while (current != null) {
            if (current is SocketTimeoutException) return true
            if (current.message?.contains("Request timeout has expired", ignoreCase = true) == true) return true
            current = current.cause
        }
        return false
    }

    lateinit var sleepTimer: SleepTimer

    @Inject
    @PlayerCache
    lateinit var playerCache: Cache

    @Inject
    @DownloadCache
    lateinit var downloadCache: Cache

    lateinit var player: ExoPlayer
    private lateinit var mediaSession: MediaLibrarySession

    private var isAudioEffectSessionOpened = false
    private var openedAudioSessionId: Int? = null
    val eqCapabilities = MutableStateFlow<EqCapabilities?>(null)
    private val desiredEqSettings =
        MutableStateFlow(
            EqSettings(
                enabled = false,
                bandLevelsMb = emptyList(),
                outputGainEnabled = false,
                outputGainMb = 0,
                bassBoostEnabled = false,
                bassBoostStrength = 0,
                virtualizerEnabled = false,
                virtualizerStrength = 0,
            ),
        )

    private var audioEffectsSessionId: Int? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var lastDiscordUpdateTime = 0L

    private var scrobbleManager: com.shahdullah.nomatune.utils.ScrobbleManager? = null

    private lateinit var widgetUpdater: MusicServiceWidgetUpdater

    private var consecutivePlaybackErr = 0

    val maxSafeGainFactor = 1.414f // +3 dB
    @Volatile
    private var hasCalledStartForeground = false

    val togetherSessionState = MutableStateFlow<com.shahdullah.nomatune.together.TogetherSessionState>(
        com.shahdullah.nomatune.together.TogetherSessionState.Idle,
    )
    private var togetherServer: com.shahdullah.nomatune.together.TogetherServer? = null
    private var togetherOnlineHost: com.shahdullah.nomatune.together.TogetherOnlineHost? = null
    private var togetherClient: com.shahdullah.nomatune.together.TogetherClient? = null
    private var togetherBroadcastJob: Job? = null
    private var togetherOnlineConnectJob: Job? = null
    private var togetherClientEventsJob: Job? = null
    private var togetherHeartbeatJob: Job? = null
    private var togetherClock: com.shahdullah.nomatune.together.TogetherClock? = null
    private var togetherSelfParticipantId: String? = null
    private var togetherLastAppliedQueueHash: String? = null
    /**
     * Which phone's clock [togetherLastAppliedRoomStateSentAtElapsedMs] was measured on.
     *
     * A published state carries the publisher's own "time since this phone booted", and two
     * phones do not share that base. Comparing the numbers across a transfer - or across the
     * very different uptimes of two devices - made a listener decide that every state from the
     * new host was old and drop it, which is why one phone followed the party after a transfer
     * and the other sat there with a stale queue.
     */
    private var togetherLastAppliedRoomStateHostId: String? = null
    private var togetherIsOnlineSession: Boolean = false
    @Volatile
    private var togetherApplyingRemote: Boolean = false
    /** When this phone last nudged its own position to match the host. Socket thread only. */
    private var togetherLastDriftCorrectionAtElapsedMs: Long = 0L
    @Volatile
    private var togetherSuppressEchoUntilElapsedMs: Long = 0L
    @Volatile
    private var togetherLastAppliedRoomStateSentAtElapsedMs: Long = 0L
    @Volatile
    private var togetherLastRemoteAppliedPlayWhenReady: Boolean? = null
    @Volatile
    private var togetherLastRemoteAppliedIndex: Int = -1
    @Volatile
    private var togetherLastSentControlAtElapsedMs: Long = 0L
    @Volatile
    private var togetherLastSentControlAction: com.shahdullah.nomatune.together.ControlAction? = null
    @Volatile
    private var togetherPendingGuestControl: TogetherPendingGuestControl? = null

    private fun isTogetherApplyingRemote(): Boolean = togetherApplyingRemote
    private val togetherHostId: String = "host"

    /** How often the host considers publishing its state. */
    private val togetherPublishIntervalMs = 400L

    /**
     * Even with nothing changing, a state is re-sent this often so a guest that missed a
     * message still catches up. This is the real polling cost of a party.
     */
    private val togetherIdlePublishIntervalMs = 5_000L
    private var lastTogetherNoticeAtElapsedMs: Long = 0L
    private var lastTogetherNoticeKey: String? = null

    /** Guest whose request is being applied, so the published state can credit them. */
    private var togetherPendingActor: Pair<String, String>? = null

    /**
     * The last actor, kept for a few seconds.
     *
     * The actor used to be cleared the moment the request had been applied, but the host
     * publishes again on the next tick - with the actor already gone - and that second state
     * is the one devices actually diff against. So the guest's change arrived with no actor
     * attached and the log fell back to the host. Keeping the actor for a short window means
     * every state published for that change names the person who caused it.
     */
    private var togetherLastActor: Pair<String, String>? = null
    private var togetherLastActorUntilElapsedMs: Long = 0L

    /**
     * Everyone the room has told us about, id to name.
     *
     * The room state's `participants` list is pruned to whoever is connected right now, so
     * resolving an actor against it fell through to the host whenever the guest had
     * reconnected, and the log then credited the host for the guest's actions. This keeps
     * the names the relay reports for as long as the session lasts.
     */
    private val togetherRoster = java.util.concurrent.ConcurrentHashMap<String, String>()

    /**
     * Everyone the party has seen, with the live ones marked.
     *
     * Kept the way the relay keeps its own roster: rows stay after a phone leaves so the
     * activity log can name it, which is also what lets a leave survive the next publish.
     */
    private val togetherGuestBook = java.util.concurrent.CopyOnWriteArrayList<com.shahdullah.nomatune.together.TogetherParticipant>()

    /** True while rendering is catching up after the host applied our request. */
    private val togetherAwaitingActorEcho = java.util.concurrent.atomic.AtomicBoolean(false)

    private data class TogetherPendingGuestControl(
        val desiredIsPlaying: Boolean? = null,
        val desiredIndex: Int? = null,
        val desiredTrackId: String? = null,
        val requestedAtElapsedMs: Long,
        val expiresAtElapsedMs: Long,
        /**
         * Set for a plain in-track seek, which changes neither the playing state nor the
         * index. Without it the ack-freshness check treated the host's own next publish as
         * a mismatch and threw the guest back to the host's old position.
         */
        val desiredPositionMs: Long? = null,
    )

    private fun showTogetherNotice(message: String, key: String? = null) {
        val now = android.os.SystemClock.elapsedRealtime()
        val normalizedKey = key ?: message
        if (normalizedKey == lastTogetherNoticeKey && now - lastTogetherNoticeAtElapsedMs < 1200L) return
        lastTogetherNoticeKey = normalizedKey
        lastTogetherNoticeAtElapsedMs = now
        scope.launch(SilentHandler) {
            Toast.makeText(this@MusicService, message, Toast.LENGTH_SHORT).show()
        }
    }

    private suspend fun getOrCreateTogetherClientId(): String {
        val existing = dataStore.getAsync(TogetherClientIdKey)?.trim().orEmpty()
        if (existing.isNotBlank()) return existing
        val generated = java.util.UUID.randomUUID().toString()
        dataStore.edit { prefs -> prefs[TogetherClientIdKey] = generated }
        return generated
    }

    private fun ensureStartedAsForeground() {
        if (hasCalledStartForeground) return

        val notification =
            try {
                val contentIntent =
                    PendingIntent.getActivity(
                        this,
                        0,
                        Intent(this, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )

                NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.small_icon)
                    .setContentTitle(getString(R.string.music_player))
                    .setContentText(getString(R.string.app_name))
                    .setContentIntent(contentIntent)
                    .setCategory(Notification.CATEGORY_SERVICE)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .build()
            } catch (e: Exception) {
                reportException(e)
                return
            }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            hasCalledStartForeground = true
        } catch (e: Exception) {
            reportException(e)
        }
    }

    private fun promoteToStartedService() {
        runCatching { startService(Intent(this, MusicService::class.java)) }
            .onFailure { reportException(it) }
    }

    private fun cancelIdleStop() {
        idleStopJob?.cancel()
        idleStopJob = null
    }

    private fun hasResumablePlaybackNotification(): Boolean {
        val state = player.playbackState
        return player.mediaItemCount > 0 &&
            player.currentMediaItem != null &&
            state != Player.STATE_IDLE &&
            state != Player.STATE_ENDED
    }

    private fun stopForegroundAndSelf() {
        cancelIdleStop()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                stopForeground(true)
            }
        }
        hasCalledStartForeground = false
        stopSelf()
    }

    private fun scheduleStopIfIdle() {
        if (hasBoundClients) return
        if (hasResumablePlaybackNotification()) {
            cancelIdleStop()
            promoteToStartedService()
            ensureStartedAsForeground()
            return
        }
        val togetherIdle = togetherSessionState.value is com.shahdullah.nomatune.together.TogetherSessionState.Idle
        if (!togetherIdle) {
            cancelIdleStop()
            return
        }

        val state = player.playbackState
        val delayMs =
            when (state) {
                Player.STATE_ENDED, Player.STATE_IDLE -> 30_000L
                else -> 60_000L
            }

        cancelIdleStop()
        idleStopJob =
            scope.launch {
                delay(delayMs)
                if (hasBoundClients) return@launch
                if (hasResumablePlaybackNotification()) return@launch
                if (togetherSessionState.value !is com.shahdullah.nomatune.together.TogetherSessionState.Idle) return@launch
                stopForegroundAndSelf()
            }
    }

    override fun onCreate() {
        super.onCreate()
        ensureScopesActive()

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = getSystemService(NotificationManager::class.java)
                nm?.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        getString(R.string.music_player),
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
            }
        } catch (e: Exception) {
            reportException(e)
        }

        player =
            ExoPlayer
                .Builder(this)
                .setMediaSourceFactory(createMediaSourceFactory())
                .setRenderersFactory(createRenderersFactory())
                .setLoadControl(createPrimaryLoadControl())
                .setTrackSelector(DefaultTrackSelector(this, SafeTrackSelectionFactory()))
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .setAudioAttributes(
                    playbackAudioAttributes(),
                    false,
                ).setSeekBackIncrementMs(5000)
                .setSeekForwardIncrementMs(5000)
                .setDeviceVolumeControlEnabled(true)
                .build()
                .apply {
                    addListener(this@MusicService)
                    sleepTimer = SleepTimer(scope, this)
                    addListener(sleepTimer)
                    addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))
                    setOffloadEnabled(false)
                }
        playerInitialized.value = true
        widgetUpdater = MusicServiceWidgetUpdater(
            service = this,
            player = player,
            scope = scope,
        )

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            audioManager.setAllowedCapturePolicy(android.media.AudioAttributes.ALLOW_CAPTURE_BY_ALL)
        }
        wakeLock = (getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NomaTune:Playback")
            .also { it.setReferenceCounted(false) }
        setupAudioFocusRequest()
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, android.os.Handler(mainLooper))
        audioDeviceCallbackRegistered = true
        lastAudioOutputDeviceSignature = currentAudioOutputDeviceSignature()

        mediaLibrarySessionCallback.apply {
            toggleLike = ::toggleLike
            toggleStartRadio = ::toggleStartRadio
            toggleLibrary = ::toggleLibrary
        }
        mediaSession =
            MediaLibrarySession
                .Builder(this, player, mediaLibrarySessionCallback)
                .setSessionActivity(
                    PendingIntent.getActivity(
                        this,
                        0,
                        Intent(this, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE,
                    ),
                ).setBitmapLoader(CoilBitmapLoader(this, scope))
                .build()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider(
                this,
                { NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.music_player
            ).apply {
                setSmallIcon(R.drawable.small_icon)
            }
        )
        
        updateNotification()
        player.repeatMode = REPEAT_MODE_OFF

        val sessionToken = SessionToken(this, ComponentName(this, MusicService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture.addListener({ controllerFuture.get() }, MoreExecutors.directExecutor())
        scope.launch(Dispatchers.IO) {
            val prefs = dataStore.data.first()
            val repeatMode = prefs[RepeatModeKey] ?: REPEAT_MODE_OFF
            val volume = (prefs[PlayerVolumeKey] ?: 1f).coerceIn(0f, 1f)
            val offload = prefs[AudioOffload] ?: false
            val crossfadePrefEnabled = prefs[CrossfadeEnabledKey] ?: false
            withContext(Dispatchers.Main) {
                player.repeatMode = repeatMode
                playerVolume.value = volume
                updateAudioOffload(offload && !crossfadePrefEnabled)
            }
        }

        connectivityManager = getSystemService()!!
        connectivityObserver = NetworkConnectivityObserver(this)

        scope.launch {
            connectivityObserver.networkStatus.collect { isConnected ->
                isNetworkConnected.value = isConnected
                if (isConnected && waitingForNetworkConnection.value) {
                    waitingForNetworkConnection.value = false
                    if (player.currentMediaItem != null && player.playWhenReady &&
                        player.playbackState == Player.STATE_IDLE
                    ) {
                        player.prepare()
                        player.play()
                    }
                }
            }
        }

        combine(playerVolume, normalizeFactor, audioFocusVolumeFactor) { playerVolume, normalizeFactor, audioFocusVolumeFactor ->
            calculateEffectivePlayerVolume(playerVolume, normalizeFactor, audioFocusVolumeFactor)
        }.collectLatest(scope) { finalVolume ->
            applyEffectiveVolume(finalVolume)
        }

        playerVolume.debounce(1000).collect(ioScope) { volume ->
            dataStore.edit { settings ->
                settings[PlayerVolumeKey] = volume
            }
        }

        currentSong.debounce(300).collect(scope) { song ->
            updateNotification()
            if (song != null && player.playWhenReady && player.playbackState == Player.STATE_READY) {
                ensurePresenceManager()
            } else {
                try { DiscordPresenceManager.stop() } catch (_: Exception) {}
            }
        }

        combine(
            currentMediaMetadata.distinctUntilChangedBy { it?.id },
            dataStore.data.map { it[ShowLyricsKey] ?: false }.distinctUntilChanged(),
        ) { mediaMetadata, showLyrics ->
            mediaMetadata to showLyrics
        }.collectLatest(ioScope) { (mediaMetadata, showLyrics) ->
            if (showLyrics && mediaMetadata != null) {
                // First time lyrics come up counts as the "lyrics viewed"
                // feature badge (section C); the insert is IGNORE so repeat
                // toggles are a no-op once it is earned.
                database.withTransaction {
                    insertBadgeUnlock(
                        com.shahdullah.nomatune.db.entities.BadgeUnlock(
                            "feature_lyrics",
                            System.currentTimeMillis(),
                        ),
                    )
                }
                if (database.lyrics(mediaMetadata.id).first() == null) {
                    val lyrics = lyricsHelper.getLyrics(mediaMetadata)
                    database.query {
                        insertLyricsIfAbsent(
                            id = mediaMetadata.id,
                            lyrics = lyrics,
                        )
                    }
                }
            }
        }

        // Dynamic theme: seed the Material3 palette from the playing song's artwork so the
        // WHOLE app (settings buttons, icons, the Pilot card, the stat tiles) tints with the
        // music — the "colors follow the song" behavior. Only while Dynamic theme is enabled.
        currentMediaMetadata
            .distinctUntilChangedBy { it?.id }
            .collectLatest(ioScope) { metadata ->
                val thumbUrl = metadata?.thumbnailUrl
                if (metadata == null || thumbUrl.isNullOrBlank()) return@collectLatest
                val prefs = dataStore.data.first()
                if (prefs[DynamicThemeKey] != true) return@collectLatest
                val colors =
                    runCatching {
                        // Shared helper + song-id cache (A6): the Pilot card's
                        // accent extraction and this theme seed use one result.
                        PlayerColorExtractor.gradientColorsFor(
                            key = metadata.id,
                            thumbUrl = thumbUrl,
                            context = this@MusicService,
                            imageLoader = imageLoader,
                            fallbackColor = android.graphics.Color.DKGRAY,
                        )
                    }.getOrDefault(emptyList())
                if (colors.isEmpty()) return@collectLatest
                val seed =
                    ThemeSeedPalette(
                        primary = colors[0],
                        secondary = colors.getOrElse(1) { colors[0] },
                        tertiary = colors.getOrElse(2) { colors[0] },
                        neutral = colors.getOrElse(3) { colors[0] },
                    )
                dataStore.edit { settings ->
                    settings[CustomThemeColorKey] = ThemeSeedPaletteCodec.encodeForPreference(seed, "Song")
                }
            }

        dataStore.data
            .map { it[SkipSilenceKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) {
                player.skipSilenceEnabled = it
                secondaryCrossfadePlayer?.skipSilenceEnabled = it
            }

        dataStore.data
            .map { it[PauseOnDeviceMuteKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                pauseOnDeviceMuteEnabled = enabled
                if (!enabled) {
                    wasAutoPausedByDeviceMute = false
                    unregisterMuteRecoveryObserver()
                } else {
                    handleDeviceMuteStateChanged()
                }
            }

        dataStore.data
            .map { (it[DeviceMutePlaybackRecoveryVolumeKey] ?: 0).coerceIn(0, 100) }
            .distinctUntilChanged()
            .collectLatest(scope) { percent ->
                deviceMutePlaybackRecoveryVolumePercent = percent
            }

        dataStore.data
            .map { it[AutoStartOnBluetoothKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                autoStartOnBluetoothEnabled = enabled
                if (enabled) {
                    registerBluetoothReceiver()
                } else {
                    unregisterBluetoothReceiver()
                }
            }

        combine(
            dataStore.data.map { it[AudioOffload] ?: false },
            dataStore.data.map { it[CrossfadeEnabledKey] ?: false },
        ) { offloadEnabled, crossfadeEnabled ->
            offloadEnabled to crossfadeEnabled
        }
            .distinctUntilChanged()
            .collectLatest(scope) { (offloadEnabled, crossfadeEnabled) ->
                val effectiveOffload = offloadEnabled && !crossfadeEnabled
                updateAudioOffload(effectiveOffload)
                if (effectiveOffload) {
                    val skipSilenceEnabled = dataStore.get(SkipSilenceKey, false)
                    if (skipSilenceEnabled) {
                        dataStore.edit { it[SkipSilenceKey] = false }
                        player.skipSilenceEnabled = false
                    }
                }
            }
        
        combine(dataStore.data, togetherSessionState) { prefs, togetherState ->
                val enabled = prefs[CrossfadeEnabledKey] ?: false
                val durationSeconds = prefs[CrossfadeDurationKey] ?: 5f
                val gapless = prefs[CrossfadeGaplessKey] ?: true
                CrossfadeConfig(
                    enabled = enabled && togetherState is com.shahdullah.nomatune.together.TogetherSessionState.Idle,
                    durationSeconds = durationSeconds,
                    gapless = gapless,
                )
            }
            .distinctUntilChanged()
            .collectLatest(scope) { config ->
                crossfadeEnabled = config.enabled
                crossfadeDurationMs = (config.durationSeconds.coerceIn(0f, 10f) * 1000f)
                    .roundToLong()
                    .coerceAtLeast(0L)
                crossfadeGapless = config.gapless
                if (crossfadeEnabled && crossfadeDurationMs > 0L) {
                    scheduleCrossfade()
                } else {
                    cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                }
            }

        dataStore.data
            .map { it[WakelockKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                wakelockEnabled = enabled
                updateWakeLock()
            }

        // Initialize lyrics pre-load manager
        lyricsPreloadManager = LyricsPreloadManager(
            context = this,
            database = database,
            networkConnectivity = connectivityObserver,
            lyricsHelper = lyricsHelper,
        )

        dataStore.data
            .map(::readEqSettingsFromPrefs)
            .distinctUntilChanged()
            .collectLatest(scope) { settings ->
                desiredEqSettings.value = settings
                applyEqSettingsToEffects(settings)
            }

        combine(
            currentFormat,
            dataStore.data
                .map { it[AudioNormalizationKey] ?: true }
                .distinctUntilChanged(),
        ) { format, normalizeAudio ->
            format to normalizeAudio
        }.collectLatest(scope) { (format, normalizeAudio) ->
            normalizeFactor.value = calculateAudioNormalizationFactor(format, normalizeAudio)
        }

        dataStore.data
            .map { it[DiscordTokenKey] to (it[EnableDiscordRPCKey] ?: true) }
            .debounce(300)
            .distinctUntilChanged()
            .collectLatest(scope) { (key, enabled) ->
                if (!key.isNullOrBlank() && enabled) {
                    if (player.playbackState == Player.STATE_READY && player.playWhenReady) {
                        currentSong.value?.let {
                            ensurePresenceManager()
                        }
                    }
                } else {
                    try { DiscordPresenceManager.stop() } catch (_: Exception) {}
                    lastPresenceToken = null
                }
            }

        dataStore.data
            .map { prefs ->
                (prefs[SmartTrimmerKey] ?: false) to (prefs[MaxSongCacheSizeKey] ?: 1024)
            }
            .debounce(300)
            .distinctUntilChanged()
            .collectLatest(ioScope) { (enabled, maxSongCacheSizeMb) ->
                if (!enabled) return@collectLatest
                if (maxSongCacheSizeMb <= 0 || maxSongCacheSizeMb == -1) return@collectLatest
                val bytesPerMb = 1024L * 1024L
                val safeSizeMb = maxSongCacheSizeMb.toLong().coerceAtMost(Long.MAX_VALUE / bytesPerMb)
                val limitBytes = safeSizeMb * bytesPerMb
                trimPlayerCacheToBytes(limitBytes)
            }

        // Last.fm ScrobbleManager setup
        dataStore.data
            .map { it[EnableLastFMScrobblingKey] ?: false }
            .debounce(300)
            .distinctUntilChanged()
            .collect(scope) { enabled ->
                if (enabled && scrobbleManager == null) {
                    val delayPercent = dataStore.get(ScrobbleDelayPercentKey, LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT)
                    val minSongDuration = dataStore.get(ScrobbleMinSongDurationKey, LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION)
                    val delaySeconds = dataStore.get(ScrobbleDelaySecondsKey, LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS)
                    
                    scrobbleManager = com.shahdullah.nomatune.utils.ScrobbleManager(
                        ioScope,
                        minSongDuration = minSongDuration,
                        scrobbleDelayPercent = delayPercent,
                        scrobbleDelaySeconds = delaySeconds
                    )
                    scrobbleManager?.useNowPlaying = dataStore.get(LastFMUseNowPlaying, false)
                } else if (!enabled && scrobbleManager != null) {
                    scrobbleManager?.destroy()
                    scrobbleManager = null
                }
            }

        dataStore.data
            .map { it[LastFMUseNowPlaying] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) {
                scrobbleManager?.useNowPlaying = it
            }

        dataStore.data
            .map { prefs ->
                Triple(
                    prefs[ScrobbleDelayPercentKey] ?: LastFM.DEFAULT_SCROBBLE_DELAY_PERCENT,
                    prefs[ScrobbleMinSongDurationKey] ?: LastFM.DEFAULT_SCROBBLE_MIN_SONG_DURATION,
                    prefs[ScrobbleDelaySecondsKey] ?: LastFM.DEFAULT_SCROBBLE_DELAY_SECONDS
                )
            }
            .distinctUntilChanged()
            .collect(scope) { (delayPercent, minSongDuration, delaySeconds) ->
                scrobbleManager?.let {
                    it.scrobbleDelayPercent = delayPercent
                    it.minSongDuration = minSongDuration
                    it.scrobbleDelaySeconds = delaySeconds
                }
            }

        scope.launch(Dispatchers.IO) {
            runCatching {
                if (dataStore.get(PersistentQueueKey, true)) {
                    playerInitialized.first { it }
                    val persistedQueue = readPersistentObject<PersistQueue>(PERSISTENT_QUEUE_FILE)
                    val persistedPlayerState = readPersistentObject<PersistPlayerState>(PERSISTENT_PLAYER_STATE_FILE)

                    if (persistedQueue != null || persistedPlayerState != null) {
                        isRestoringPersistentState = true
                    }

                    var restoredQueue = false
                    try {
                        persistedQueue?.let { queue ->
                            restorePersistentQueue(queue)
                            restoredQueue = true
                        }
                        persistedPlayerState?.let { playerState ->
                            restorePersistentPlayerState(playerState, restoredQueue)
                        }
                    } finally {
                        isRestoringPersistentState = false
                    }
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                Timber.tag(TAG).w(error, "Failed to restore persisted queue, clearing data")
                isRestoringPersistentState = false
                cancelRestoredQueueHydration()
                clearPersistedQueueFiles()
            }
            withContext(Dispatchers.Main) {
                queueRestoreCompleted.value = true
            }
        }

        scope.launch {
            while (isActive) {
                delay(if (player.isPlaying) 10.seconds else 30.seconds)
                val shouldSave = withContext(Dispatchers.IO) { dataStore.get(PersistentQueueKey, true) }
                if (shouldSave && player.mediaItemCount > 0) {
                    saveQueueToDisk()
                }
            }
        }
    }

    private fun ensureScopesActive() {
        if (!scopeJob.isActive) {
            scopeJob = Job()
        }
        if (!scope.isActive) {
            scope = CoroutineScope(Dispatchers.Main + scopeJob)
        }
        if (!ioScope.isActive) {
            ioScope = CoroutineScope(Dispatchers.IO + scopeJob + ioFailureHandler)
        }
    }

    private fun Queue.Status.filterPlaybackContent(
        hideExplicit: Boolean,
        hideVideo: Boolean,
    ): Queue.Status =
        filterExplicit(hideExplicit)
            .filterVideo(hideVideo)

    private fun List<MediaItem>.filterPlaybackContent(
        hideExplicit: Boolean,
        hideVideo: Boolean,
    ): List<MediaItem> =
        filterExplicit(hideExplicit)
            .filterVideo(hideVideo)

    private fun cancelRestoredQueueHydration() {
        restoredQueueHydrationGeneration.incrementAndGet()
        isHydratingRestoredQueue = false
    }

    private suspend fun restorePersistentQueue(persistedQueue: PersistQueue) {
        val hydrationGeneration = withContext(Dispatchers.Main.immediate) {
            cancelRestoredQueueHydration()
            initialQueueJob?.cancel()
            cancelInfiniteQueueBootstrap()
            queuePageJob?.cancel()
            queuePageJob = null
            resetQueueRecommendations()
            isHydratingRestoredQueue = true
            restoredQueueHydrationGeneration.get()
        }
        try {
            val initialStatus = withContext(Dispatchers.IO) {
                persistedQueue.toQueue().getInitialStatus().filterPlaybackContent(
                    dataStore.get(HideExplicitKey, false),
                    dataStore.get(HideVideoKey, false),
                )
            }
            withContext(Dispatchers.Main.immediate) {
                if (hydrationGeneration != restoredQueueHydrationGeneration.get()) return@withContext
                val source = persistedQueue.toContinuationQueue()
                recommendationQueue = persistedQueue.recommendationData?.let { data ->
                    YouTubeQueue(
                        WatchEndpoint(videoId = data.videoId, playlistId = data.playlistId, params = data.endpointParams),
                        followAutomixPreview = data.followAutomixPreview,
                        initialContinuation = data.continuation,
                    )
                } ?: (source as? YouTubeQueue)?.takeIf { it.isRadio }
                currentQueue = if (source.isRadio) EmptyQueue else source
                queueTitle = initialStatus.title
                if (initialStatus.items.isEmpty()) return@withContext
                player.setMediaItems(
                    initialStatus.items,
                    initialStatus.mediaItemIndex.coerceIn(initialStatus.items.indices),
                    initialStatus.position,
                )
                player.prepare()
                player.playWhenReady = false
                currentMediaMetadata.value = player.currentMetadata
                updateNotification()
            }
        } finally {
            withContext(NonCancellable + Dispatchers.Main.immediate) {
                if (hydrationGeneration == restoredQueueHydrationGeneration.get()) {
                    isHydratingRestoredQueue = false
                }
            }
        }
    }

    private suspend fun restorePersistentPlayerState(
        playerState: PersistPlayerState,
        restoredQueue: Boolean,
    ) {
        withContext(Dispatchers.Main) {
            player.repeatMode = playerState.repeatMode
            player.shuffleModeEnabled = playerState.shuffleModeEnabled
            playerVolume.value = playerState.volume.coerceIn(0f, 1f)

            if (player.mediaItemCount > 0) {
                val index =
                    when {
                        restoredQueue ->
                            player.currentMediaItemIndex.coerceIn(0, player.mediaItemCount - 1)
                        playerState.currentMediaItemIndex in 0 until player.mediaItemCount ->
                            playerState.currentMediaItemIndex
                        else ->
                            player.currentMediaItemIndex.coerceIn(0, player.mediaItemCount - 1)
                    }
                player.seekTo(index, playerState.currentPosition.coerceAtLeast(0L))
            }

            player.playWhenReady = false
            abandonAudioFocus()

            currentMediaMetadata.value = player.currentMetadata.takeIf { player.mediaItemCount > 0 }
            updateNotification()
        }
    }

    private fun ensurePresenceManager() {
        if (DiscordPresenceManager.isRunning() && lastPresenceToken != null) return

        // Launch in scope to avoid blocking
        scope.launch {
            // Don't start if Discord RPC is disabled in settings
            if (!dataStore.get(EnableDiscordRPCKey, true)) {
                if (DiscordPresenceManager.isRunning()) {
                    Timber.tag("MusicService").d("Discord RPC disabled → stopping presence manager")
                    try { DiscordPresenceManager.stop() } catch (_: Exception) {}
                    lastPresenceToken = null
                }
                return@launch
            }

            val key: String = dataStore.get(DiscordTokenKey, "")
            if (key.isNullOrBlank()) {
                if (DiscordPresenceManager.isRunning()) {
                    Timber.tag("MusicService").d("No Discord OAuth session -> stopping presence manager")
                    try { DiscordPresenceManager.stop() } catch (_: Exception) {}
                    lastPresenceToken = null
                }
                return@launch
            }

            if (DiscordPresenceManager.isRunning() && lastPresenceToken == key) {
                // try {
                //     if (DiscordPresenceManager.restart()) {
                //         Timber.tag("MusicService").d("Presence manager restarted with same token")
                //     }
                // } catch (ex: Exception) {
                //     Timber.tag("MusicService").e(ex, "Failed to restart presence manager")
                // }
                return@launch
            }

            try {
                DiscordPresenceManager.stop()
                DiscordPresenceManager.start(
                    context = this@MusicService,
                    token = key,
                    songProvider = { player.currentMetadata?.let { createTransientSongFromMedia(it) } ?: currentSong.value },
                    positionProvider = { player.currentPosition },
                    isPausedProvider = { !player.isPlaying },
                    intervalProvider = { getPresenceIntervalMillis(this@MusicService) }
                )
                Timber.tag("MusicService").d("Presence manager started with token=$key")
                lastPresenceToken = key
            } catch (ex: Exception) {
                Timber.tag("MusicService").e(ex, "Failed to start presence manager")
            }
        }
    }

    private fun canUpdatePresence(): Boolean {
        val now = System.currentTimeMillis()
        synchronized(this) {
            return if (now - lastPresenceUpdateTime > MIN_PRESENCE_UPDATE_INTERVAL) {
                lastPresenceUpdateTime = now
                true
            } else false
        }
    }

    private fun setupAudioFocusRequest() {
        audioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                android.media.AudioAttributes.Builder()
                    .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setOnAudioFocusChangeListener { focusChange ->
                handleAudioFocusChange(focusChange)
            }
            .setAcceptsDelayedFocusGain(true)
            .build()
    }

    private fun onAudioOutputDeviceChanged() {
        if (!::player.isInitialized) return
        val outputSignature = currentAudioOutputDeviceSignature()
        if (outputSignature == lastAudioOutputDeviceSignature) return
        lastAudioOutputDeviceSignature = outputSignature
        cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
        player.setAudioAttributes(playbackAudioAttributes(), false)
        audioRouteRecoveryJob?.cancel()
        audioRouteRecoveryJob =
            scope.launch {
                delay(AUDIO_ROUTE_CHANGE_DEBOUNCE_MS)
                recoverAudioRouteAfterDeviceChange()
            }
    }

    private suspend fun recoverAudioRouteAfterDeviceChange() {
        if (!::player.isInitialized) return

        rebindAudioEffectsAfterRouteChange()

        if (!shouldRebuildPlaybackForAudioRouteChange()) return

        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastAudioRouteRecoveryRealtimeMs < AUDIO_ROUTE_RECOVERY_MIN_INTERVAL_MS) return
        lastAudioRouteRecoveryRealtimeMs = now

        val mediaItemIndex = player.currentMediaItemIndex.takeIf { it != C.INDEX_UNSET } ?: return
        val playbackPosition = player.currentPosition.coerceAtLeast(0L)
        val shouldResumePlayback = player.playWhenReady

        Timber.tag("MusicService").i(
            "Recovering audio route after output change at index=$mediaItemIndex position=$playbackPosition resume=$shouldResumePlayback"
        )

        if (shouldResumePlayback && !requestAudioFocus()) {
            wasPlayingBeforeAudioFocusLoss = true
            player.playWhenReady = false
            return
        }

        player.playWhenReady = false
        player.prepare()
        player.seekTo(mediaItemIndex, playbackPosition)
        delay(AUDIO_ROUTE_RECOVERY_RESUME_DELAY_MS)

        if (
            shouldResumePlayback &&
            player.currentMediaItem != null &&
            player.playbackState != Player.STATE_ENDED &&
            requestAudioFocus()
        ) {
            player.playWhenReady = true
        }
    }

    private suspend fun rebindAudioEffectsAfterRouteChange() {
        if (!isAudioEffectSessionOpened) return
        closeAudioEffectSession()
        if (!player.playWhenReady) return
        delay(AUDIO_EFFECT_ROUTE_REBIND_DELAY_MS)
        openAudioEffectSession()
    }

    private fun shouldRebuildPlaybackForAudioRouteChange(): Boolean {
        if (player.currentMediaItem == null) return false
        if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) return false
        return player.playWhenReady || player.playbackState == Player.STATE_BUFFERING
    }

    private fun currentAudioOutputDeviceSignature(): String =
        runCatching {
            audioManager
                .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .asSequence()
                .filter { it.isSink }
                .sortedWith(
                    compareBy<AudioDeviceInfo>(
                        { it.type },
                        { it.id },
                        { it.productName?.toString().orEmpty() },
                    ),
                ).joinToString(separator = "|") { device ->
                    "${device.type}:${device.id}:${device.productName?.toString().orEmpty()}"
                }
        }.getOrDefault("")

    private fun playbackAudioAttributes(): AudioAttributes =
        AudioAttributes
            .Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setAllowedCapturePolicy(C.ALLOW_CAPTURE_BY_ALL)
            .build()

    private fun calculateEffectivePlayerVolume(
        playerVolume: Float,
        normalizeFactor: Float,
        audioFocusVolumeFactor: Float,
    ): Float {
        val safePlayerVolume = playerVolume.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f
        val safeNormalizeFactor =
            normalizeFactor.takeIf { it.isFinite() }?.coerceIn(MIN_AUDIO_NORMALIZATION_FACTOR, maxSafeGainFactor) ?: 1f
        val safeAudioFocusVolumeFactor =
            audioFocusVolumeFactor.takeIf { it.isFinite() }?.coerceIn(MIN_AUDIO_FOCUS_VOLUME_FACTOR, 1f) ?: 1f
        if (recapAudioMuted.value) return 0f
        return (safePlayerVolume * safeNormalizeFactor * safeAudioFocusVolumeFactor).coerceIn(0f, maxSafeGainFactor)
    }

    private fun currentEffectivePlayerVolume(): Float =
        calculateEffectivePlayerVolume(playerVolume.value, normalizeFactor.value, audioFocusVolumeFactor.value)

    private fun applyEffectiveVolume(finalVolume: Float = currentEffectivePlayerVolume()) {
        crossfadeBaseVolume = finalVolume
        val incomingPlayer = secondaryCrossfadePlayer
        if (isCrossfading && incomingPlayer != null) {
            applyCrossfadeVolumes(crossfadeProgress, finalVolume, player, incomingPlayer)
            return
        }
        if (::player.isInitialized) {
            player.volume = finalVolume
        }
        incomingPlayer?.volume = 0f
    }

    private fun ensureAudiblePlaybackVolume(reason: String) {
        if (!::player.isInitialized) return
        if (isCrossfading || crossfadeHandoffInProgress) return
        if (!shouldKeepPlaybackAudible()) return
        if (playerVolume.value <= 0f) return

        val expectedVolume = currentEffectivePlayerVolume()
        if (expectedVolume <= MIN_AUDIBLE_EFFECTIVE_VOLUME) return
        if (player.volume > STUCK_MUTED_VOLUME_EPSILON) return

        Timber.tag(TAG).w(
            "Restoring muted primary player volume during active playback: reason=%s expected=%s actual=%s",
            reason,
            expectedVolume,
            player.volume,
        )
        applyEffectiveVolume(expectedVolume)
    }

    private fun updateAudiblePlaybackRecovery() {
        if (!::player.isInitialized || !shouldKeepPlaybackAudible()) {
            audiblePlaybackRecoveryJob?.cancel()
            audiblePlaybackRecoveryJob = null
            return
        }

        if (audiblePlaybackRecoveryJob?.isActive == true) return
        audiblePlaybackRecoveryJob =
            scope.launch {
                while (isActive && shouldKeepPlaybackAudible()) {
                    ensureAudiblePlaybackVolume("watchdog")
                    delay(AUDIBLE_PLAYBACK_VOLUME_CHECK_MS)
                }
                audiblePlaybackRecoveryJob = null
            }
    }

    private fun applyCrossfadeVolumes(
        progress: Float,
        baseVolume: Float,
        outgoingPlayer: ExoPlayer,
        incomingPlayer: ExoPlayer,
    ) {
        val clampedProgress = progress.coerceIn(0f, 1f)
        val radians = clampedProgress.toDouble() * (PI / 2.0)
        outgoingPlayer.volume = (baseVolume * cos(radians).toFloat()).coerceIn(0f, maxSafeGainFactor)
        incomingPlayer.volume = (baseVolume * sin(radians).toFloat()).coerceIn(0f, maxSafeGainFactor)
    }

    private fun scheduleCrossfade() {
        if (!::player.isInitialized) return
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null

        if (isCrossfading) return
        if (!player.playWhenReady) {
            player.pauseAtEndOfMediaItems = false
            releaseSecondaryCrossfadePlayer()
            return
        }

        val target = resolveCrossfadeTarget()
        val duration = player.duration
        val effectiveDuration = effectiveCrossfadeDuration(duration)
        if (target == null || effectiveDuration == null) {
            player.pauseAtEndOfMediaItems = false
            releaseSecondaryCrossfadePlayer()
            return
        }

        val currentMediaId = player.currentMediaItem?.mediaId ?: return
        val currentIndex = player.currentMediaItemIndex
        val triggerAt = duration - effectiveDuration - CROSSFADE_END_GUARD_MS

        crossfadeTriggerJob =
            scope.launch {
                var hasPreparedSecondaryPlayer = false
                while (isActive) {
                    if (!crossfadeEnabled || isCrossfading) return@launch
                    if (player.currentMediaItem?.mediaId != currentMediaId || player.currentMediaItemIndex != currentIndex) {
                        return@launch
                    }
                    if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                        return@launch
                    }

                    val remainingToTrigger = triggerAt - player.currentPosition
                    if (!hasPreparedSecondaryPlayer && remainingToTrigger <= CROSSFADE_PREPARE_AHEAD_MS) {
                        prepareSecondaryCrossfadePlayer(target)
                        hasPreparedSecondaryPlayer = true
                    }
                    if (remainingToTrigger <= 0L) {
                        val adjustedDuration =
                            (duration - player.currentPosition - CROSSFADE_END_GUARD_MS)
                                .coerceAtMost(effectiveDuration)
                        if (adjustedDuration >= MIN_CROSSFADE_DURATION_MS) {
                            startCrossfade(target, adjustedDuration)
                        }
                        return@launch
                    }

                    val sleepMs =
                        when {
                            remainingToTrigger > 5_000L -> 1_000L
                            remainingToTrigger > 1_000L -> 250L
                            else -> 50L
                        }.coerceAtMost(remainingToTrigger).coerceAtLeast(1L)
                    delay(sleepMs)
                }
            }
    }

    private fun resolveCrossfadeTarget(): CrossfadeTarget? {
        if (!crossfadeEnabled || crossfadeDurationMs <= 0L) return null
        if (player.mediaItemCount == 0 || player.currentTimeline.isEmpty) return null
        if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) return null

        val currentIndex = player.currentMediaItemIndex
        if (currentIndex !in 0 until player.mediaItemCount) return null

        val repeatCurrent = player.repeatMode == REPEAT_MODE_ONE
        val targetIndex = if (repeatCurrent) currentIndex else player.nextMediaItemIndex
        if (targetIndex == C.INDEX_UNSET || targetIndex !in 0 until player.mediaItemCount) return null
        if (!repeatCurrent && targetIndex == currentIndex) return null

        val currentItem = player.getMediaItemAt(currentIndex)
        val targetItem = player.getMediaItemAt(targetIndex)
        if (!repeatCurrent && crossfadeGapless && isGaplessAlbumTransition(currentItem, targetItem)) return null

        return CrossfadeTarget(
            index = targetIndex,
            mediaId = targetItem.mediaId,
        )
    }

    private fun effectiveCrossfadeDuration(duration: Long): Long? {
        if (duration == C.TIME_UNSET || duration <= 0L) return null
        val maxDuration = duration - CROSSFADE_END_GUARD_MS
        if (maxDuration < MIN_CROSSFADE_DURATION_MS) return null
        return crossfadeDurationMs
            .coerceAtLeast(MIN_CROSSFADE_DURATION_MS)
            .coerceAtMost(maxDuration)
    }

    private fun isGaplessAlbumTransition(
        currentItem: MediaItem,
        targetItem: MediaItem,
    ): Boolean {
        val currentAlbum = currentItem.metadata?.album?.id?.takeIf { it.isNotBlank() }
            ?: currentItem.metadata?.album?.title?.takeIf { it.isNotBlank() }
            ?: currentItem.mediaMetadata.albumTitle?.toString()?.takeIf { it.isNotBlank() }
        val targetAlbum = targetItem.metadata?.album?.id?.takeIf { it.isNotBlank() }
            ?: targetItem.metadata?.album?.title?.takeIf { it.isNotBlank() }
            ?: targetItem.mediaMetadata.albumTitle?.toString()?.takeIf { it.isNotBlank() }
        return currentAlbum != null && currentAlbum == targetAlbum
    }

    private fun prepareSecondaryCrossfadePlayer(target: CrossfadeTarget): ExoPlayer? {
        val existingPlayer = secondaryCrossfadePlayer
        if (existingPlayer != null && secondaryCrossfadeTarget == target) {
            return existingPlayer
        }

        releaseSecondaryCrossfadePlayer()

        val targetItem =
            runCatching { player.getMediaItemAt(target.index) }
                .getOrNull()
                ?.takeIf { it.mediaId == target.mediaId }
                ?: return null

        return runCatching {
            createSecondaryCrossfadePlayer().also { secondaryPlayer ->
                secondaryCrossfadePlayer = secondaryPlayer
                secondaryCrossfadeTarget = target
                secondaryPlayer.setMediaItem(targetItem)
                secondaryPlayer.playbackParameters = player.playbackParameters
                secondaryPlayer.volume = 0f
                secondaryPlayer.prepare()
            }
        }.onFailure { error ->
            Timber.tag(TAG).w(error, "Failed to prepare crossfade player")
            releaseSecondaryCrossfadePlayer()
        }.getOrNull()
    }

    private fun createSecondaryCrossfadePlayer(): ExoPlayer =
        ExoPlayer
            .Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(createRenderersFactory())
            .setLoadControl(createCrossfadeLoadControl())
            .setTrackSelector(DefaultTrackSelector(this, SafeTrackSelectionFactory()))
            .setHandleAudioBecomingNoisy(false)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(playbackAudioAttributes(), false)
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .build()
            .apply {
                addListener(secondaryCrossfadeListener)
                setOffloadEnabled(false)
                skipSilenceEnabled = player.skipSilenceEnabled
            }

    private fun startCrossfade(
        target: CrossfadeTarget,
        durationMs: Long,
    ) {
        if (isCrossfading || !crossfadeEnabled) return

        val incomingPlayer = prepareSecondaryCrossfadePlayer(target) ?: return
        val outgoingMediaId = player.currentMediaItem?.mediaId ?: return

        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadeJob?.cancel()
        crossfadeJob =
            scope.launch {
                isCrossfading = true
                crossfadeProgress = 0f
                crossfadeBaseVolume = currentEffectivePlayerVolume()
                crossfadePlaybackRequested = player.playWhenReady
                player.pauseAtEndOfMediaItems = true

                try {
                    val requiredBufferedMs = requiredCrossfadeStartBufferMs(durationMs)
                    if (!awaitCrossfadePlayerReady(incomingPlayer, CROSSFADE_READY_TIMEOUT_MS, requiredBufferedMs)) {
                        cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                        scheduleCrossfade()
                        return@launch
                    }

                    incomingPlayer.playbackParameters = player.playbackParameters
                    incomingPlayer.playWhenReady = crossfadePlaybackRequested
                    if (crossfadePlaybackRequested) {
                        incomingPlayer.play()
                    }

                    var elapsedMs = 0L
                    var lastTickMs = android.os.SystemClock.elapsedRealtime()
                    while (isActive && elapsedMs < durationMs) {
                        if (player.currentMediaItem?.mediaId != outgoingMediaId) {
                            cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                            return@launch
                        }

                        val nowMs = android.os.SystemClock.elapsedRealtime()
                        if (crossfadePlaybackRequested) {
                            incomingPlayer.playWhenReady = true
                            elapsedMs = (elapsedMs + (nowMs - lastTickMs)).coerceAtMost(durationMs)
                            crossfadeProgress = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            applyCrossfadeVolumes(crossfadeProgress, crossfadeBaseVolume, player, incomingPlayer)
                        } else {
                            incomingPlayer.pause()
                        }
                        lastTickMs = nowMs
                        delay(CROSSFADE_FRAME_MS)
                    }

                    finishCrossfade(target, incomingPlayer)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Timber.tag(TAG).w(error, "Crossfade failed")
                    cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                }
            }
    }

    private suspend fun awaitCrossfadePlayerReady(
        crossfadePlayer: ExoPlayer,
        timeoutMs: Long,
        minimumBufferedMs: Long,
    ): Boolean {
        val deadlineMs = android.os.SystemClock.elapsedRealtime() + timeoutMs
        while (kotlinx.coroutines.currentCoroutineContext().isActive && android.os.SystemClock.elapsedRealtime() < deadlineMs) {
            when (crossfadePlayer.playbackState) {
                Player.STATE_READY -> {
                    if (hasBufferedForSmoothStart(crossfadePlayer, minimumBufferedMs)) {
                        return true
                    }
                }
                Player.STATE_IDLE -> crossfadePlayer.prepare()
                Player.STATE_ENDED -> return false
            }
            delay(50L)
        }
        return crossfadePlayer.playbackState == Player.STATE_READY &&
            hasBufferedForSmoothStart(crossfadePlayer, minimumBufferedMs)
    }

    private suspend fun finishCrossfade(
        target: CrossfadeTarget,
        incomingPlayer: ExoPlayer,
    ) {
        val targetIndex = resolveCrossfadeTargetIndex(target)
        if (targetIndex == C.INDEX_UNSET) {
            cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
            return
        }

        val incomingPosition = incomingPlayer.currentPosition.coerceAtLeast(0L)
        val shouldContinuePlayback = crossfadePlaybackRequested

        var handoffCompleted = false
        try {
            player.pauseAtEndOfMediaItems = false
            player.volume = 0f
            crossfadeHandoffInProgress = true
            player.seekTo(targetIndex, incomingPosition)
            player.playWhenReady = shouldContinuePlayback
            if (shouldContinuePlayback) {
                if (awaitPrimaryCrossfadeHandoffReady(incomingPlayer)) {
                    val syncedIncomingPosition = incomingPlayer.currentPosition.coerceAtLeast(0L)
                    player.seekTo(targetIndex, syncedIncomingPosition)
                }
            }
            currentMediaMetadata.value = player.getMediaItemAt(targetIndex).metadata
            handoffCompleted = true
        } finally {
            if (!handoffCompleted) {
                crossfadeHandoffInProgress = false
                isCrossfading = false
                crossfadeProgress = 0f
                crossfadePlaybackRequested = false
                releaseSecondaryCrossfadePlayer()
                applyEffectiveVolume()
            }
        }

        isCrossfading = false
        crossfadeHandoffInProgress = false
        crossfadeProgress = 0f
        crossfadePlaybackRequested = false
        releaseSecondaryCrossfadePlayer()
        applyEffectiveVolume()
        updateAudiblePlaybackRecovery()
        scheduleCrossfade()
    }

    private suspend fun awaitPrimaryCrossfadeHandoffReady(
        incomingPlayer: ExoPlayer,
    ): Boolean {
        val deadlineMs = android.os.SystemClock.elapsedRealtime() + CROSSFADE_HANDOFF_READY_TIMEOUT_MS
        while (kotlinx.coroutines.currentCoroutineContext().isActive && android.os.SystemClock.elapsedRealtime() < deadlineMs) {
            if (player.playbackState == Player.STATE_READY && canHandoffWithoutRebuffer(incomingPlayer)) {
                return true
            }
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                return false
            }
            delay(25L)
        }
        return player.playbackState == Player.STATE_READY && canHandoffWithoutRebuffer(incomingPlayer)
    }

    private fun canHandoffWithoutRebuffer(incomingPlayer: ExoPlayer): Boolean {
        if (player.currentMediaItem?.localConfiguration?.uri?.shouldBypassPlayerCache() == true) return true
        if (hasBufferedForSmoothStart(player, CROSSFADE_HANDOFF_BUFFER_MS)) {
            val bufferedPosition = player.bufferedPosition
            val incomingPosition = incomingPlayer.currentPosition.coerceAtLeast(0L)
            return bufferedPosition == C.TIME_UNSET ||
                incomingPosition + CROSSFADE_HANDOFF_SEEK_GUARD_MS <= bufferedPosition
        }
        return false
    }

    private fun requiredCrossfadeStartBufferMs(durationMs: Long): Long =
        (durationMs + CROSSFADE_HANDOFF_BUFFER_MS)
            .coerceAtLeast(CROSSFADE_MIN_BUFFER_BEFORE_START_MS)
            .coerceAtMost(CROSSFADE_MAX_BUFFER_BEFORE_START_MS)

    private fun hasBufferedForSmoothStart(
        targetPlayer: ExoPlayer,
        minimumBufferedMs: Long,
    ): Boolean {
        if (minimumBufferedMs <= 0L) return true
        if (targetPlayer.currentMediaItem?.localConfiguration?.uri?.shouldBypassPlayerCache() == true) return true

        val duration = targetPlayer.duration
        val currentPosition = targetPlayer.currentPosition.coerceAtLeast(0L)
        val remainingDuration =
            if (duration != C.TIME_UNSET && duration > currentPosition) {
                duration - currentPosition
            } else {
                Long.MAX_VALUE
            }
        val requiredBufferedMs = minimumBufferedMs.coerceAtMost(remainingDuration)
        if (requiredBufferedMs <= 0L) return true

        val bufferedDuration = targetPlayer.totalBufferedDuration.coerceAtLeast(0L)
        if (bufferedDuration >= requiredBufferedMs) return true

        return duration != C.TIME_UNSET &&
            targetPlayer.bufferedPosition >= duration - CROSSFADE_END_GUARD_MS
    }

    private fun resolveCrossfadeTargetIndex(target: CrossfadeTarget): Int {
        if (target.index in 0 until player.mediaItemCount &&
            player.getMediaItemAt(target.index).mediaId == target.mediaId
        ) {
            return target.index
        }

        for (index in 0 until player.mediaItemCount) {
            if (player.getMediaItemAt(index).mediaId == target.mediaId) {
                return index
            }
        }
        return C.INDEX_UNSET
    }

    private fun cancelCrossfade(
        resetVolume: Boolean,
        resetPauseAtEnd: Boolean,
    ) {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadeJob?.cancel()
        crossfadeJob = null
        isCrossfading = false
        crossfadeHandoffInProgress = false
        crossfadeProgress = 0f
        crossfadePlaybackRequested = false
        if (::player.isInitialized && resetPauseAtEnd) {
            player.pauseAtEndOfMediaItems = false
        }
        releaseSecondaryCrossfadePlayer()
        if (resetVolume && ::player.isInitialized) {
            applyEffectiveVolume()
        }
    }

    private fun releaseSecondaryCrossfadePlayer() {
        val playerToRelease = secondaryCrossfadePlayer ?: return
        secondaryCrossfadePlayer = null
        secondaryCrossfadeTarget = null
        runCatching { playerToRelease.removeListener(secondaryCrossfadeListener) }
        runCatching { playerToRelease.stop() }
        runCatching { playerToRelease.clearMediaItems() }
        runCatching { playerToRelease.release() }
    }

    private fun calculateAudioNormalizationFactor(
        format: FormatEntity?,
        normalizeAudio: Boolean,
    ): Float {
        Timber.tag("AudioNormalization").d("Audio normalization enabled: $normalizeAudio")
        Timber.tag("AudioNormalization").d("Format loudnessDb: ${format?.loudnessDb}, perceptualLoudnessDb: ${format?.perceptualLoudnessDb}")

        if (!normalizeAudio) {
            Timber.tag("AudioNormalization").d("Normalization disabled - using factor 1.0")
            return 1f
        }

        val loudnessDb = (format?.loudnessDb ?: format?.perceptualLoudnessDb)?.toFloat()
        if (loudnessDb == null || !loudnessDb.isFinite()) {
            Timber.tag("AudioNormalization").w("Normalization enabled but no valid loudness data available - no normalization applied")
            return 1f
        }

        val rawFactor = 10f.pow(-loudnessDb / 20)
        val factor =
            if (rawFactor.isFinite()) {
                rawFactor.coerceIn(MIN_AUDIO_NORMALIZATION_FACTOR, maxSafeGainFactor)
            } else {
                1f
            }

        if (factor != rawFactor) {
            Timber.tag("AudioNormalization").d("Normalization factor clamped from $rawFactor to $factor")
        }
        Timber.tag("AudioNormalization").i("Applying normalization factor: $factor")
        return factor
    }

    private fun shouldKeepPlaybackAudible(): Boolean {
        if (!::player.isInitialized) return false
        if (player.currentMediaItem == null || !player.playWhenReady) return false
        return player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED
    }

    private fun restoreAudioFocusVolume() {
        audioFocusVolumeFactor.value = 1f
        hasAudioFocus = true
        lastAudioFocusState = AudioManager.AUDIOFOCUS_GAIN
    }

    private fun pauseForAudioFocusLoss(resumeWhenFocusReturns: Boolean) {
        audioFocusVolumeFactor.value = 1f
        wasPlayingBeforeAudioFocusLoss = resumeWhenFocusReturns && player.playWhenReady
        if (player.playWhenReady) {
            player.pause()
        }
    }

    private fun ensureAudioFocusForActivePlayback(): Boolean {
        if (!player.playWhenReady) return true
        if (requestAudioFocus()) return true
        pauseForAudioFocusLoss(resumeWhenFocusReturns = true)
        return false
    }

    private fun handleAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                audioFocusVolumeFactor.value = 1f

                if (wasPlayingBeforeAudioFocusLoss) {
                    player.play()
                    wasPlayingBeforeAudioFocusLoss = false
                }

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                pauseForAudioFocusLoss(resumeWhenFocusReturns = false)

                abandonAudioFocus()

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                pauseForAudioFocusLoss(resumeWhenFocusReturns = true)

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                hasAudioFocus = false
                pauseForAudioFocusLoss(resumeWhenFocusReturns = true)

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> {

                hasAudioFocus = true
                audioFocusVolumeFactor.value = 1f

                if (wasPlayingBeforeAudioFocusLoss) {
                    player.play()
                    wasPlayingBeforeAudioFocusLoss = false
                }
        
                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK -> {
                hasAudioFocus = true
                audioFocusVolumeFactor.value = 1f

                lastAudioFocusState = focusChange
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (hasAudioFocus) {
            if (audioFocusVolumeFactor.value != 1f || lastAudioFocusState == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                restoreAudioFocusVolume()
            }
            return true
        }
    
        audioFocusRequest?.let { request ->
            val result = audioManager.requestAudioFocus(request)
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            if (hasAudioFocus) {
                restoreAudioFocusVolume()
            }
            return hasAudioFocus
        }
        return false
    }

    private fun abandonAudioFocus() {
        if (hasAudioFocus) {
            audioFocusRequest?.let { request ->
                audioManager.abandonAudioFocusRequest(request)
                hasAudioFocus = false
            }
        }
    }

    fun hasAudioFocusForPlayback(): Boolean {
        return hasAudioFocus
    }

    private fun isDeviceMutedNow(): Boolean {
        return player.isDeviceMuted || player.deviceVolume <= 0
    }

    /**
     * True when this phone must obey the party rather than play whatever it likes: either it
     * is a guest, or it was promoted to host and the room says the new host drives the queue.
     * A promoted host used to fall through every guest check without being a host either, so
     * play/pause and seeking on that phone went nowhere.
     */
    private fun togetherFollowsPartyPlayback(): Boolean {
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
        return joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest
    }

    /** True when this phone is running the party (it started it or was handed it). */
    private fun isTogetherHostingParty(): Boolean =
        togetherSessionState.value is com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline ||
            togetherSessionState.value is com.shahdullah.nomatune.together.TogetherSessionState.Hosting

    private fun isTogetherGuestSession(): Boolean {
        if (isTogetherHostingParty()) return false
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
        return joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest
    }

    private fun registerMuteRecoveryObserver() {
        if (muteRecoveryObserver != null) return
        val observer = object : ContentObserver(Handler(mainLooper)) {
            override fun onChange(selfChange: Boolean) {
                if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0) {
                    handleDeviceMuteStateChanged()
                }
            }
        }
        contentResolver.registerContentObserver(
            android.provider.Settings.System.CONTENT_URI,
            true,
            observer,
        )
        muteRecoveryObserver = observer
    }

    private fun unregisterMuteRecoveryObserver() {
        muteRecoveryObserver?.let { contentResolver.unregisterContentObserver(it) }
        muteRecoveryObserver = null
    }

    private fun handleDeviceMuteStateChanged(playbackRequestedWhileMuted: Boolean = false) {
        if (!pauseOnDeviceMuteEnabled || isTogetherGuestSession()) {
            wasAutoPausedByDeviceMute = false
            unregisterMuteRecoveryObserver()
            return
        }

        if (isDeviceMutedNow()) {
            if (playbackRequestedWhileMuted && restoreDeviceMusicVolumeForPlayback()) {
                wasAutoPausedByDeviceMute = false
                unregisterMuteRecoveryObserver()
                return
            }

            val canPauseNow =
                player.currentMediaItem != null &&
                    player.playWhenReady &&
                    player.playbackState != Player.STATE_IDLE &&
                    player.playbackState != Player.STATE_ENDED

            if (canPauseNow) {
                player.pause()
                wasAutoPausedByDeviceMute = true
                registerMuteRecoveryObserver()
                if (playbackRequestedWhileMuted) {
                    showDeviceMutePlaybackNotice()
                }
            }
            return
        }

        unregisterMuteRecoveryObserver()

        if (!wasAutoPausedByDeviceMute) return

        wasAutoPausedByDeviceMute = false
        val canResumeNow =
            player.currentMediaItem != null &&
                player.playbackState != Player.STATE_IDLE &&
                player.playbackState != Player.STATE_ENDED
        if (canResumeNow) {
            player.play()
        }
    }

    private fun restoreDeviceMusicVolumeForPlayback(): Boolean {
        val recoveryPercent = deviceMutePlaybackRecoveryVolumePercent.coerceIn(0, 100)
        if (recoveryPercent <= 0) return false

        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (maxVolume <= 0) return false

        val targetVolume = ceil(maxVolume * (recoveryPercent / 100.0))
            .toInt()
            .coerceIn(1, maxVolume)

        return runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, 0)
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0
        }.getOrElse {
            reportException(it)
            false
        }
    }

    private fun showDeviceMutePlaybackNotice() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastDeviceMutePlaybackNoticeAtElapsedMs < DEVICE_MUTE_PLAYBACK_NOTICE_INTERVAL_MS) return
        lastDeviceMutePlaybackNoticeAtElapsedMs = now
        scope.launch(SilentHandler) {
            Toast.makeText(
                this@MusicService,
                R.string.device_volume_zero_playback_paused,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private val bluetoothReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
            if (!autoStartOnBluetoothEnabled) return

            val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return

            val isAudioDevice = try {
                val majorClass = device.bluetoothClass?.majorDeviceClass
                majorClass == BluetoothClass.Device.Major.AUDIO_VIDEO ||
                    majorClass == BluetoothClass.Device.Major.WEARABLE
            } catch (_: SecurityException) {
                true
            }

            if (!isAudioDevice) return

            scope.launch {
                delay(1500)
                handleBluetoothAutoStart()
            }
        }
    }

    private fun handleBluetoothAutoStart() {
        if (isTogetherGuestSession()) return

        if (player.currentMediaItem != null &&
            player.playbackState != Player.STATE_IDLE &&
            player.playbackState != Player.STATE_ENDED
        ) {
            if (!player.playWhenReady) {
                player.play()
            }
            return
        }

        if (player.mediaItemCount > 0) {
            player.prepare()
            player.play()
        }
    }

    @Suppress("DEPRECATION")
    private fun registerBluetoothReceiver() {
        if (bluetoothReceiverRegistered) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) return

        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(bluetoothReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(bluetoothReceiver, filter)
        }
        bluetoothReceiverRegistered = true
    }

    private fun unregisterBluetoothReceiver() {
        if (!bluetoothReceiverRegistered) return
        try {
            unregisterReceiver(bluetoothReceiver)
        } catch (_: Exception) {}
        bluetoothReceiverRegistered = false
    }

    private fun waitOnNetworkError() {
        PlaybackLog.record(this, player.currentMediaItem?.mediaId, "WAITING_FOR_NETWORK", null)
        waitingForNetworkConnection.value = true
    }

    private fun skipOnError() {
        /**
         * Auto skip to the next media item on error.
         *
         * To prevent a "runaway diesel engine" scenario, force the user to take action after
         * too many errors come up too quickly. Pause to show player "stopped" state
         */
        consecutivePlaybackErr += 2
        val nextWindowIndex = player.nextMediaItemIndex

        if (consecutivePlaybackErr <= MAX_CONSECUTIVE_ERR && nextWindowIndex != C.INDEX_UNSET) {
            player.seekTo(nextWindowIndex, C.TIME_UNSET)
            player.prepare()
            player.play()
            return
        }

        player.pause()
        consecutivePlaybackErr = 0
    }

    private fun stopOnError() {
        player.pause()
    }

    private fun findRetryableStreamFailure(
        error: PlaybackException,
    ): androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException? {
        var throwable: Throwable? = error.cause
        while (throwable != null) {
            if (throwable is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException &&
                throwable.responseCode in RETRYABLE_STREAM_RESPONSE_CODES
            ) {
                return throwable
            }
            throwable = throwable.cause
        }
        return null
    }

    private fun isRetryableRemoteParserFailure(error: PlaybackException): Boolean {
        if (
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED
        ) {
            return true
        }

        var throwable: Throwable? = error.cause
        while (throwable != null) {
            if (throwable.message?.contains("Skipping atom with length", ignoreCase = true) == true) {
                return true
            }
            throwable = throwable.cause
        }
        return false
    }

    private fun isCacheCorruptionError(
        error: PlaybackException,
        isContentCached: Boolean,
    ): Boolean {
        val isContainerParseError =
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED
        var throwable: Throwable? = error.cause
        while (throwable != null) {
            when {
                throwable is Cache.CacheException -> return true
                throwable is SQLException -> return true
                isContentCached && throwable is EOFException -> return true
                isContentCached &&
                    throwable is ArrayIndexOutOfBoundsException &&
                    throwable.stackTrace.any { it.className.startsWith("androidx.media3.extractor") } -> return true
                isContainerParseError && isContentCached && throwable is ParserException -> return true
                isContainerParseError && isContentCached &&
                    throwable.message?.let {
                        it.contains("Invalid integer size", ignoreCase = true) ||
                            it.contains("Skipping atom with length", ignoreCase = true) ||
                            it.contains("contentIsMalformed=true", ignoreCase = true)
                    } == true -> return true
            }
            throwable = throwable.cause
        }
        return false
    }

    private fun PlaybackException.isTransientNetworkFailure(): Boolean {
        if (
            errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
        ) {
            return true
        }
        var current: Throwable? = cause
        while (current != null) {
            if (
                current is ConnectException ||
                current is SocketTimeoutException ||
                current is UnknownHostException
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    private fun capturePlaybackRecoverySnapshot(): PlaybackRecoverySnapshot? {
        val mediaItem = player.currentMediaItem ?: return null
        val mediaItemIndex = player.currentMediaItemIndex
        if (mediaItemIndex == C.INDEX_UNSET) return null

        val duration = player.duration
        val positionMs =
            player.currentPosition
                .coerceAtLeast(0L)
                .let { position ->
                    if (duration > 0L && duration != C.TIME_UNSET) {
                        position.coerceAtMost(duration)
                    } else {
                        position
                    }
                }

        return PlaybackRecoverySnapshot(
            mediaId = mediaItem.mediaId,
            positionMs = positionMs,
            playWhenReady = player.playWhenReady,
        )
    }

    private fun preparePlaybackFromSnapshot(snapshot: PlaybackRecoverySnapshot?): Boolean {
        if (snapshot == null) {
            player.prepare()
            return true
        }
        if (player.currentMediaItem?.mediaId != snapshot.mediaId) return false

        val currentIndex = player.currentMediaItemIndex
        val targetIndex =
            if (currentIndex in 0 until player.mediaItemCount &&
                player.getMediaItemAt(currentIndex).mediaId == snapshot.mediaId
            ) {
                currentIndex
            } else {
                (0 until player.mediaItemCount)
                    .firstOrNull { index -> player.getMediaItemAt(index).mediaId == snapshot.mediaId }
                    ?: return false
            }
        player.seekTo(targetIndex, snapshot.positionMs)
        player.prepare()
        player.playWhenReady = snapshot.playWhenReady
        return true
    }

    private fun retryPlaybackAfterStreamFailure(
        mediaId: String,
        isFullyDownloadedMedia: Boolean,
        responseException: androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException,
    ): Boolean {
        if (isFullyDownloadedMedia) return false

        val recoverySnapshot = capturePlaybackRecoverySnapshot()
        val failedUrl = responseException.dataSpec.uri.toString()
        val requestProfile = StreamClientUtils.resolveRequestProfile(failedUrl)
        val authFingerprint = YouTube.currentPlaybackAuthState().fingerprint
        val cachedFailedUrl = playbackUrlCache[mediaId]?.takeIf { it.url == failedUrl }
        val failedExpiredUrl =
            YTPlayerUtils.isExpiredOrNearExpiredStreamUrl(failedUrl) ||
                (cachedFailedUrl?.let {
                    !it.isValidFor(
                        authFingerprint = authFingerprint,
                        minimumRemainingMs = YTPlayerUtils.STREAM_URL_EXPIRY_SAFETY_MS,
                    )
                } == true)

        playbackUrlCache.remove(mediaId)
        resolveAudioStream.invalidate(mediaId)
        YTPlayerUtils.invalidateCachedStreamUrls(mediaId)
        if (!failedExpiredUrl && requestProfile.clientKey.isNotEmpty()) {
            YTPlayerUtils.markStreamClientFailed(mediaId, requestProfile.clientKey, responseException.responseCode)
        }

        if (!playbackStreamRecoveryTracker.registerRetryAttempt(mediaId)) {
            return false
        }

        if (responseException.responseCode == 403) {
            resolveAudioStream.invalidateSession()
        }

        Timber.tag("MusicService").i(
            "Retrying playback for %s after stream HTTP %d from %s failed",
            mediaId,
            responseException.responseCode,
            requestProfile.variantLabel,
        )
        return preparePlaybackFromSnapshot(recoverySnapshot)
    }

    private fun retryPlaybackAfterNetworkFailure(
        mediaId: String,
        isFullyDownloadedMedia: Boolean,
    ): Boolean {
        if (isFullyDownloadedMedia) return false
        val recoverySnapshot = capturePlaybackRecoverySnapshot()
        playbackUrlCache.remove(mediaId)
        resolveAudioStream.invalidate(mediaId)
        YTPlayerUtils.invalidateCachedStreamUrls(mediaId)
        if (!playbackStreamRecoveryTracker.registerRetryAttempt(mediaId)) {
            return false
        }
        Timber.tag("MusicService").i("Retrying playback for %s after a transient network failure", mediaId)
        return preparePlaybackFromSnapshot(recoverySnapshot)
    }

    private fun updateNotification() {
        try {
            val customLayout = listOf(
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            if (currentSong.value?.song?.liked == true) {
                                R.string.action_remove_like
                            } else {
                                R.string.action_like
                            },
                        ),
                    )
                    .setIconResId(if (currentSong.value?.song?.liked == true) R.drawable.favorite else R.drawable.favorite_border)
                    .setSessionCommand(CommandToggleLike)
                    .setEnabled(currentSong.value != null)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(
                        getString(
                            when (player.repeatMode) {
                                REPEAT_MODE_OFF -> R.string.repeat_mode_off
                                REPEAT_MODE_ONE -> R.string.repeat_mode_one
                                REPEAT_MODE_ALL -> R.string.repeat_mode_all
                                else -> R.string.repeat_mode_off
                            },
                        ),
                    ).setIconResId(
                        when (player.repeatMode) {
                            REPEAT_MODE_OFF -> R.drawable.repeat
                            REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                            REPEAT_MODE_ALL -> R.drawable.repeat_on
                            else -> R.drawable.repeat
                        },
                    ).setSessionCommand(CommandToggleRepeatMode)
                    .build(),
                CommandButton
                    .Builder()
                    .setDisplayName(getString(if (player.shuffleModeEnabled) R.string.action_shuffle_off else R.string.action_shuffle_on))
                    .setIconResId(if (player.shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle)
                    .setSessionCommand(CommandToggleShuffle)
                    .build(),
                CommandButton.Builder()
                    .setDisplayName(getString(R.string.start_radio))
                    .setIconResId(R.drawable.radio)
                    .setSessionCommand(CommandToggleStartRadio)
                    .setEnabled(currentSong.value != null)
                    .build(),
            )
            mediaSession.setCustomLayout(customLayout)
        } catch (e: Exception) {
            reportException(e)
        }
    }

    fun refreshPlaybackNotification() {
        updateNotification()
        onUpdateNotification(mediaSession, hasResumablePlaybackNotification())
    }

    private suspend fun recoverSong(
        mediaId: String,
        playbackData: YTPlayerUtils.PlaybackData? = null,
        durationSecondsHint: Int? = null,
    ) {
        val song = database.song(mediaId).first()
        val mediaMetadata = withContext(Dispatchers.Main) {
            player.findNextMediaItemById(mediaId)?.metadata
        } ?: return
        val duration = song?.song?.duration?.takeIf { it != -1 }
            ?: mediaMetadata.duration.takeIf { it != -1 }
            ?: durationSecondsHint?.takeIf { it > 0 }
            ?: (playbackData?.videoDetails ?: YTPlayerUtils.playerResponseForMetadata(mediaId)
                .getOrNull()?.videoDetails)?.lengthSeconds?.toInt()
            ?: -1
        database.query {
            if (song == null) insert(mediaMetadata.copy(duration = duration))
            else if (song.song.duration == -1) update(song.song.copy(duration = duration))
        }
        if (!database.hasRelatedSongs(mediaId)) {
            val relatedEndpoint =
                YouTube.next(WatchEndpoint(videoId = mediaId)).getOrNull()?.relatedEndpoint
                    ?: return
            val relatedPage = YouTube.related(relatedEndpoint).getOrNull() ?: return
            database.query {
                relatedPage.songs
                    .map(SongItem::toMediaMetadata)
                    .onEach(::insert)
                    .map {
                        RelatedSongMap(
                            songId = mediaId,
                            relatedSongId = it.id
                        )
                    }
                    .forEach(::insert)
            }
        }
    }

    /** Silences the recap soundtrack without altering the user's own volume. */
    fun setRecapMuted(muted: Boolean) {
        val nextMuted = muted && recapAudioQueue === currentQueue && recapQueueActive.value
        if (recapAudioMuted.value == nextMuted) return
        recapAudioMuted.value = nextMuted
        applyEffectiveVolume()
    }

    /**
     * Plays the recap soundtrack queue. Returns false when [playQueue] rejected it
     * (for example a Together guest without control permission).
     */
    fun playRecapQueue(queue: ListQueue): Boolean {
        setRecapMuted(false)
        recapAudioQueue = queue
        playQueue(queue)
        if (currentQueue !== queue) {
            recapAudioQueue = null
            recapQueueActive.value = false
            return false
        }
        recapQueueActive.value = true
        return true
    }

    fun playQueue(
        queue: Queue,
        playWhenReady: Boolean = true,
    ) {
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
        if (!isTogetherApplyingRemote() &&
            togetherFollowsPartyPlayback() &&
            joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest
        ) {
            if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_PLAYQUEUE_DISABLED")
                return
            }
            ensureScopesActive()
            scope.launch(SilentHandler) {
                val initialStatus =
                    withContext(Dispatchers.IO) {
                        queue.getInitialStatus()
                            .filterExplicit(dataStore.get(HideExplicitKey, false))
                            .filterVideo(dataStore.get(HideVideoKey, false))
                    }

                val targetItem =
                    initialStatus.items.getOrNull(initialStatus.mediaItemIndex)
                        ?: queue.preloadItem?.toMediaItem()

                val meta = targetItem?.metadata
                val trackId =
                    meta?.id?.trim().orEmpty().ifBlank {
                        targetItem?.mediaId?.trim().orEmpty()
                    }
                if (trackId.isBlank()) {
                    showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_PLAYQUEUE_NO_TRACK")
                    return@launch
                }

                val track =
                    com.shahdullah.nomatune.together.TogetherTrack(
                        id = trackId,
                        title = meta?.title ?: trackId,
                        artists = meta?.artists?.map { it.name }.orEmpty(),
                        durationSec = meta?.duration ?: -1,
                        thumbnailUrl = meta?.thumbnailUrl,
                    )

                val ops =
                    com.shahdullah.nomatune.together.TogetherGuestPlaybackPlanner.planPlayTrackNow(
                        roomState = joined.roomState,
                        track = track,
                        positionMs = initialStatus.position,
                        playWhenReady = playWhenReady,
                    )

                if (ops.isEmpty()) {
                    showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_PLAYQUEUE_BLOCKED")
                    return@launch
                }

                showTogetherNotice(getString(R.string.together_requesting_song_change), key = "GUEST_PLAYQUEUE_REQUEST")
                ops.forEach { op ->
                    when (op) {
                        is com.shahdullah.nomatune.together.TogetherGuestOp.Control -> requestTogetherControl(op.action)
                        is com.shahdullah.nomatune.together.TogetherGuestOp.AddTrack -> requestTogetherAddTrack(op.track, op.mode)
                    }
                }
            }
            return
        }
        if (playWhenReady) {
            cancelIdleStop()
            promoteToStartedService()
            ensureStartedAsForeground()
        }
        cancelRestoredQueueHydration()
        ensureScopesActive()
        cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
        cancelInfiniteQueueBootstrap()
        suppressAutoPlayback = false
        initialQueueJob?.cancel()
        queuePageJob?.cancel()
        queuePageJob = null
        currentQueue = queue
        queueTitle = null
        val permanentShuffle = dataStore.get(PermanentShuffleKey, false) && queue !== recapAudioQueue
        if (!permanentShuffle) {
            player.shuffleModeEnabled = false
        }

        clearAutomix()
        initialQueueJob = scope.launch(SilentHandler) {
            val hideExplicit = dataStore.get(HideExplicitKey, false)
            val hideVideo = dataStore.get(HideVideoKey, false)
            val autoLoadMoreEnabled = dataStore.get(AutoLoadMoreKey, true)
            val preloadItem = queue.preloadItem?.toMediaItem()?.withQueueEntry(recommended = false)
            if (preloadItem != null) {
                player.setMediaItem(preloadItem)
                player.prepare()
                player.playWhenReady = playWhenReady
            }
            var initialStatus = try {
                withContext(Dispatchers.IO) {
                    queue
                        .getInitialStatus()
                        .filterPlaybackContent(hideExplicit, hideVideo)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.e(error, "Failed to load playback queue")
                if (currentQueue === queue) {
                    currentQueue = EmptyQueue
                    initialQueueJob = null
                    Toast.makeText(this@MusicService, R.string.queue_action_failed, Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            if (!autoLoadMoreEnabled && queue.shouldExpandToFullQueueWhenAutoLoadMoreDisabled() && queue.hasNextPage()) {
                val expandedItems = initialStatus.items.toMutableList()
                var pagesLoaded = 0
                while (queue.hasNextPage() && pagesLoaded < 200) {
                    pagesLoaded++
                    val nextItems =
                        withContext(Dispatchers.IO) {
                            queue
                                .nextPage()
                                .filterPlaybackContent(hideExplicit, hideVideo)
                        }
                    if (nextItems.isNotEmpty()) {
                        expandedItems += nextItems
                    }
                }
                initialStatus = initialStatus.copy(items = expandedItems)
            }
            if (currentQueue !== queue) return@launch
            if (queue is YouTubeQueue && queue.isRadio) {
                recommendationQueue = queue
                queueRecommendations.value = QueueRecommendations(chips = queue.chips)
                currentQueue = EmptyQueue
            }
            initialStatus = initialStatus.copy(items = initialStatus.items.map {
                it.withQueueEntry(recommended = queue.isRadio, id = java.util.UUID.randomUUID().toString())
            })
            if (initialStatus.title != null) {
                queueTitle = initialStatus.title
            }
            if (initialStatus.items.isEmpty() && preloadItem == null) {
                currentQueue = EmptyQueue
                queueTitle = null
                initialQueueJob = null
                player.clearMediaItems()
                return@launch
            }
            if (preloadItem != null) {
                val preloadMediaId = preloadItem.mediaId.trim()
                val insertionIndex =
                    initialStatus.mediaItemIndex.coerceIn(0, initialStatus.items.size)
                val itemsBeforeCurrent =
                    initialStatus.items
                        .subList(0, insertionIndex)
                        .filterNot { preloadMediaId.isNotEmpty() && it.mediaId.trim() == preloadMediaId }
                val itemsAfterCurrent =
                    initialStatus.items
                        .subList(insertionIndex, initialStatus.items.size)
                        .filterNot { preloadMediaId.isNotEmpty() && it.mediaId.trim() == preloadMediaId }

                player.addMediaItems(0, itemsBeforeCurrent)
                player.addMediaItems(itemsAfterCurrent)
                if (player.shuffleModeEnabled) {
                    applyCurrentFirstShuffleOrder()
                }
            } else {
                val items = initialStatus.items
                val index = initialStatus.mediaItemIndex

                player.setMediaItems(items, index, initialStatus.position)
                player.prepare()
                player.playWhenReady = playWhenReady
                if (player.shuffleModeEnabled) {
                    applyCurrentFirstShuffleOrder()
                }
            }

            initialQueueJob = null
            if (
                autoLoadMoreEnabled &&
                !queue.recommendationOnlyContinuation &&
                queue.hasNextPage() &&
                player.mediaItemCount - player.getCurrentQueueIndex() <= 5
            ) {
                extendExplicitQueue()
            }
            if (
                autoLoadMoreEnabled &&
                !queue.hasNextPage() &&
                player.mediaItemCount - player.currentMediaItemIndex <= 3
            ) {
                onInfiniteQueueEnabled()
            }
        }
    }

    private fun applyCurrentFirstShuffleOrder() {
        val count = player.mediaItemCount
        if (count <= 1) return
        val currentIndex = player.currentMediaItemIndex.coerceIn(0, count - 1)
        val shuffledIndices = IntArray(count) { it }
        shuffledIndices.shuffle()
        val currentPos = shuffledIndices.indexOf(currentIndex)
        if (currentPos >= 0) {
            shuffledIndices[currentPos] = shuffledIndices[0]
        }
        shuffledIndices[0] = currentIndex
        player.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
    }

    private fun buildPlayNextShuffleOrder(
        currentIndex: Int,
        insertionIndex: Int,
        insertionCount: Int,
    ): DefaultShuffleOrder? {
        if (insertionCount <= 0 || player.currentTimeline.isEmpty) return null

        fun adjustedIndex(index: Int): Int =
            if (index >= insertionIndex) {
                index + insertionCount
            } else {
                index
            }

        val timeline = player.currentTimeline
        val previousIndices = ArrayDeque<Int>()
        var traversalIndex = currentIndex
        while (true) {
            traversalIndex = timeline.getPreviousWindowIndex(traversalIndex, REPEAT_MODE_OFF, true)
            if (traversalIndex == C.INDEX_UNSET) {
                break
            }
            previousIndices.addFirst(adjustedIndex(traversalIndex))
        }

        val nextIndices = mutableListOf<Int>()
        traversalIndex = currentIndex
        while (true) {
            traversalIndex = timeline.getNextWindowIndex(traversalIndex, REPEAT_MODE_OFF, true)
            if (traversalIndex == C.INDEX_UNSET) {
                break
            }
            nextIndices += adjustedIndex(traversalIndex)
        }

        val shuffledIndices = buildList(player.mediaItemCount + insertionCount) {
            addAll(previousIndices)
            add(currentIndex)
            repeat(insertionCount) { offset ->
                add(insertionIndex + offset)
            }
            addAll(nextIndices)
        }.toIntArray()

        return DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis())
    }

    fun startRadioSeamlessly() {
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
        if (!isTogetherApplyingRemote() && joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest) {
            if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_RADIO_DISABLED")
                return
            }
            showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_RADIO_UNSUPPORTED")
            return
        }
        val metadata = player.currentMetadata ?: return
        if (isCurrentPlaybackItemLocal(metadata)) return
        initialQueueJob?.cancel()
        cancelInfiniteQueueBootstrap()
        queuePageJob?.cancel()
        queuePageJob = null
        resetQueueRecommendations()
        currentQueue = EmptyQueue
        suppressAutoPlayback = false
        val generation = ++recommendationGeneration
        val seedEntry = player.currentMediaItem?.queueEntryId
        queueRecommendations.value = QueueRecommendations(loading = true)
        recommendationRequest = scope.launch {
            try {
                val queue = YouTubeQueue(
                    endpoint = WatchEndpoint(videoId = metadata.id),
                    followAutomixPreview = true,
                )
                val status = withContext(Dispatchers.IO) {
                    queue.getInitialStatus().filterPlaybackContent(
                        dataStore.get(HideExplicitKey, false),
                        dataStore.get(HideVideoKey, false),
                    )
                }
                if (generation != recommendationGeneration ||
                    player.currentMediaItem?.queueEntryId != seedEntry ||
                    player.currentMetadata?.id != metadata.id ||
                    isTogetherGuestSession()
                ) return@launch
                val queuePlayer = queueEditPlayer()
                val windows = queuePlayer.getQueueWindows()
                val currentUid = queuePlayer.currentTimeline.getWindow(queuePlayer.currentMediaItemIndex, Timeline.Window()).uid
                val current = windows.indexOfFirst { it.uid == currentUid }
                val future = windows.drop(current + 1)
                removeQueueWindows(queuePlayer, future)
                val items = status.items.filterNot { it.mediaId == metadata.id }
                appendRecommendations(items)
                recommendationQueue = queue
                recommendationSeed = metadata.id
                queueTitle = status.title ?: queueTitle
                queueRecommendations.value = QueueRecommendations(chips = queue.chips)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.e(error, "Failed to start radio")
                if (generation == recommendationGeneration) {
                    queueRecommendations.value = QueueRecommendations(failed = true)
                }
            } finally {
                if (generation == recommendationGeneration) {
                    recommendationRequest = null
                    queueRecommendations.value = queueRecommendations.value.copy(loading = false)
                }
            }
        }
    }

    fun clearAutomix() {
        resetQueueRecommendations()
    }

    fun adoptQueueContinuation(
        queue: Queue,
        title: String?,
    ) {
        if (isTogetherGuestSession()) return
        clearQueueContinuation()
        currentQueue = queue
        queueTitle = title
    }

    fun clearQueueContinuation() {
        if (isTogetherGuestSession()) return
        cancelRestoredQueueHydration()
        initialQueueJob?.cancel()
        queuePageJob?.cancel()
        queuePageJob = null
        cancelInfiniteQueueBootstrap()
        resetQueueRecommendations()
        currentQueue = EmptyQueue
    }

    private fun resetQueueRecommendations() {
        recommendationGeneration++
        recommendationRequest?.cancel()
        recommendationRequest = null
        recommendationQueue = null
        recommendationSeed = null
        recommendationBuffer = emptyList()
        failedRecommendation = null
        queueRecommendations.value = QueueRecommendations()
    }

    fun refreshQueueRecommendations(force: Boolean = false) {
        val metadata = player.currentMetadata ?: return
        if (!dataStore.get(AutoLoadMoreKey, true) ||
            isCurrentPlaybackItemLocal(metadata) ||
            isTogetherGuestSession()
        ) return
        val active = recommendationQueue ?: (currentQueue as? YouTubeQueue)?.takeIf { it.isRadio }
        val chips = queueRecommendations.value.chips.ifEmpty {
            active?.chips.orEmpty().ifEmpty { currentQueue.queueChips }
        }
        if (recommendationRequest?.isActive == true || infiniteQueueJob?.isActive == true) return
        if (force) {
            failedRecommendation?.let { (endpoint, replace, id) ->
                requestRecommendations(endpoint, replace, id)
                return
            }
            if (queueRecommendations.value.failed && currentQueue.hasNextPage()) {
                extendExplicitQueue()
                return
            }
        }
        if (!force && queueRecommendations.value.failed) return
        if (!force && chips.isNotEmpty()) {
            queueRecommendations.value = QueueRecommendations(chips = chips)
            return
        }
        if (!force && (recommendationRequest?.isActive == true || recommendationSeed == metadata.id)) return
        requestRecommendations(active?.endpoint ?: WatchEndpoint(videoId = metadata.id), replace = false)
    }

    fun selectQueueChip(id: String) {
        if (isTogetherGuestSession() || !dataStore.get(AutoLoadMoreKey, true)) return
        if (queueRecommendations.value.pendingChipId == id) return
        val chip = queueRecommendations.value.chips.firstOrNull { it.id == id } ?: return
        val endpoint = if (chip.selected) chip.deselectEndpoint ?: return else chip.endpoint
        requestRecommendations(endpoint, replace = true, chipId = id)
    }

    private fun requestRecommendations(endpoint: WatchEndpoint, replace: Boolean, chipId: String? = null) {
        val seed = player.currentMetadata ?: return
        if (isCurrentPlaybackItemLocal(seed)) return
        val queuePlayer = queueEditPlayer()
        recommendationRequest?.cancel()
        if (replace) {
            cancelInfiniteQueueBootstrap()
        }
        val generation = ++recommendationGeneration
        val source = currentQueue
        val seedEntry = queuePlayer.currentMediaItem?.queueEntryId
        recommendationSeed = seed.id
        val previous = queueRecommendations.value
        failedRecommendation = null
        queueRecommendations.value = previous.copy(loading = true, pendingChipId = chipId, failed = false)
        recommendationRequest = scope.launch {
            try {
                val queue = YouTubeQueue(endpoint, followAutomixPreview = chipId == null)
                val status = withContext(Dispatchers.IO) {
                    queue.getInitialStatus().filterPlaybackContent(
                        dataStore.get(HideExplicitKey, false),
                        dataStore.get(HideVideoKey, false),
                    )
                }
                if (generation != recommendationGeneration ||
                    currentQueue !== source ||
                    queueEditPlayer() !== queuePlayer ||
                    queuePlayer.currentMediaItem?.queueEntryId != seedEntry ||
                    queuePlayer.currentMetadata?.id != seed.id ||
                    !dataStore.get(AutoLoadMoreKey, true) ||
                    isTogetherGuestSession()
                ) return@launch
                val updated = previous.acceptResponse(queue.chips, chipId)
                queue.updateChips(updated.chips)
                if (replace) {
                    val incoming = recommendationItems(status.items)
                    replaceUpcomingRecommendations(incoming)
                    recommendationQueue = queue
                    recommendationBuffer = emptyList()
                    if (currentQueue.recommendationOnlyContinuation) {
                        queuePageJob?.cancel()
                        queuePageJob = null
                        currentQueue = EmptyQueue
                    }
                } else {
                    val active = recommendationQueue
                    if (active == null) {
                        recommendationQueue = queue
                        recommendationBuffer = status.items
                    } else {
                        active.updateChips(updated.chips)
                    }
                }
                queueRecommendations.value = updated
                if (replace) saveQueueToDisk()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.e(error, "Failed to update queue recommendations")
                if (generation == recommendationGeneration) {
                    failedRecommendation = Triple(endpoint, replace, chipId)
                    queueRecommendations.value = previous.copy(loading = false, pendingChipId = null, failed = true)
                }
            } finally {
                if (generation == recommendationGeneration) {
                    recommendationRequest = null
                    queueRecommendations.value = queueRecommendations.value.copy(loading = false, pendingChipId = null)
                    if (!queueRecommendations.value.failed &&
                        recommendationBuffer.isNotEmpty() &&
                        player.mediaItemCount - player.currentMediaItemIndex <= 3
                    ) {
                        onInfiniteQueueEnabled()
                    }
                }
            }
        }
    }

    private fun recommendationItems(items: List<MediaItem>): List<MediaItem> {
        val queuePlayer = queueEditPlayer()
        val replaced = upcomingRecommendationWindows(queuePlayer).mapTo(mutableSetOf()) { it.uid }
        val known = queuePlayer.getQueueWindows()
            .filterNot { it.uid in replaced }
            .mapTo(mutableSetOf()) { it.mediaItem.mediaId }
        return items.filter { known.add(it.mediaId) }.map { it.withQueueEntry(recommended = true) }
    }

    private fun upcomingRecommendationWindows(queuePlayer: Player = queueEditPlayer()): List<Timeline.Window> {
        val timeline = queuePlayer.currentTimeline
        if (timeline.isEmpty) return emptyList()
        val windows = queuePlayer.getQueueWindows()
        val currentUid = timeline.getWindow(queuePlayer.currentMediaItemIndex, Timeline.Window()).uid
        val current = windows.indexOfFirst { it.uid == currentUid }
        return if (current < 0) emptyList() else windows.drop(current + 1).filter { it.mediaItem.isQueueRecommendation }
    }

    private fun applyQueueTraversal(queuePlayer: Player, order: List<Any>) {
        if (queuePlayer !is ExoPlayer || !queuePlayer.shuffleModeEnabled) return
        val timeline = queuePlayer.currentTimeline
        val indices = (0 until timeline.windowCount).associate { index ->
            timeline.getWindow(index, Timeline.Window()).uid to index
        }
        val retained = order.mapNotNull(indices::get).distinct()
        val seen = retained.toHashSet()
        val remaining = (0 until timeline.windowCount).filterNot { it in seen }
        queuePlayer.setShuffleOrder(DefaultShuffleOrder((retained + remaining).toIntArray(), System.currentTimeMillis()))
    }

    private fun insertedQueueUids(queuePlayer: Player, items: List<MediaItem>): List<Any> {
        val windows = queuePlayer.getQueueWindows().associateBy { it.mediaItem.queueEntryId }
        return items.mapNotNull { windows[it.queueEntryId]?.uid }
    }

    private fun removeQueueWindows(queuePlayer: Player, windows: List<Timeline.Window>) {
        val removed = windows.mapTo(mutableSetOf()) { it.uid }
        val timeline = queuePlayer.currentTimeline
        val indices = (0 until timeline.windowCount).filter { index ->
            timeline.getWindow(index, Timeline.Window()).uid in removed
        }
        indices.asReversed().forEach(queuePlayer::removeMediaItem)
    }

    private fun appendRecommendations(items: List<MediaItem>) {
        val queuePlayer = queueEditPlayer()
        val order = queuePlayer.getQueueWindows().map { it.uid }
        queuePlayer.addMediaItems(items)
        applyQueueTraversal(queuePlayer, order + insertedQueueUids(queuePlayer, items))
    }

    private fun replaceUpcomingRecommendations(items: List<MediaItem>) {
        val queuePlayer = queueEditPlayer()
        val upcoming = upcomingRecommendationWindows(queuePlayer)
        val removed = upcoming.mapTo(mutableSetOf()) { it.uid }
        val traversal = queuePlayer.getQueueWindows().filterNot { it.uid in removed }.map { it.uid }
        removeQueueWindows(queuePlayer, upcoming)
        queuePlayer.addMediaItems(items)
        applyQueueTraversal(queuePlayer, traversal + insertedQueueUids(queuePlayer, items))
    }

    fun onInfiniteQueueDisabled() {
        cancelInfiniteQueueBootstrap()
        resetQueueRecommendations()
        val queuePlayer = queueEditPlayer()
        removeQueueWindows(queuePlayer, upcomingRecommendationWindows(queuePlayer))
        if (currentQueue.recommendationOnlyContinuation) {
            queuePageJob?.cancel()
            queuePageJob = null
            currentQueue = EmptyQueue
        }
    }

    fun onInfiniteQueueEnabled() {
        val metadata = player.currentMetadata ?: return
        if (isCurrentPlaybackItemLocal(metadata) || isTogetherGuestSession()) return
        if (infiniteQueueJob?.isActive == true ||
            recommendationRequest?.isActive == true ||
            queuePageJob?.isActive == true ||
            initialQueueJob?.isActive == true ||
            currentQueue.hasNextPage()
        ) return
        val active = recommendationQueue
        if (active != null && recommendationBuffer.isEmpty() && !active.hasNextPage()) return
        val generation = ++infiniteQueueGeneration
        val recommendationVersion = recommendationGeneration
        val seedId = metadata.id
        val source = currentQueue
        infiniteQueueLoading.value = true
        infiniteQueueJob = scope.launch {
            try {
                val queue = active
                    ?: YouTubeQueue(WatchEndpoint(videoId = seedId), followAutomixPreview = true)
                val buffered = recommendationBuffer
                val fetchPage = recommendationQueue === queue && buffered.isEmpty() && queue.hasNextPage()
                val (page, items) = withContext(Dispatchers.IO) {
                    val page = if (fetchPage) queue.fetchNextPage() else null
                    val items = when {
                        buffered.isNotEmpty() -> buffered
                        page != null -> page.items.map { it.toMediaItem().withQueueEntry(recommended = true) }
                        else -> queue.getInitialStatus().items
                    }
                    page to items.filterPlaybackContent(dataStore.get(HideExplicitKey, false), dataStore.get(HideVideoKey, false))
                }
                if (generation != infiniteQueueGeneration ||
                    recommendationVersion != recommendationGeneration ||
                    currentQueue !== source ||
                    !dataStore.get(AutoLoadMoreKey, true) ||
                    isTogetherGuestSession()
                ) return@launch
                page?.let(queue::acceptNextPage)
                val known = (0 until player.mediaItemCount).mapTo(mutableSetOf()) { player.getMediaItemAt(it).mediaId }
                val additions = items.filter { known.add(it.mediaId) }.map { it.withQueueEntry(recommended = true) }
                val resumeAfterEnd = player.playbackState == Player.STATE_ENDED && player.playWhenReady
                appendRecommendations(additions)
                if (resumeAfterEnd && player.hasNextMediaItem()) player.seekToNextMediaItem()
                recommendationBuffer = emptyList()
                recommendationQueue = queue
                recommendationSeed = seedId
                val updated = queueRecommendations.value.acceptResponse(queue.chips)
                queue.updateChips(updated.chips)
                queueRecommendations.value = updated
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.e(error, "Failed to load queue recommendations")
                if (generation == infiniteQueueGeneration) {
                    queueRecommendations.value = queueRecommendations.value.copy(failed = true)
                }
            } finally {
                if (generation == infiniteQueueGeneration) {
                    infiniteQueueJob = null
                    infiniteQueueLoading.value = false
                }
            }
        }
    }

    private fun extendExplicitQueue() {
        if (queuePageJob?.isActive == true || initialQueueJob?.isActive == true || !currentQueue.hasNextPage()) return
        val queue = currentQueue
        queueRecommendations.value = queueRecommendations.value.copy(failed = false)
        queuePageJob = scope.launch {
            try {
                val items = withContext(Dispatchers.IO) {
                    queue.nextPage().filterPlaybackContent(
                        dataStore.get(HideExplicitKey, false),
                        dataStore.get(HideVideoKey, false),
                    )
                }
                if (currentQueue !== queue || player.playbackState == STATE_IDLE) return@launch
                val queuePlayer = queueEditPlayer()
                val knownEntries = queuePlayer.getQueueWindows().mapNotNullTo(mutableSetOf()) { it.mediaItem.metadata?.setVideoId }
                val additions = items.filter { item ->
                    item.metadata?.setVideoId?.takeIf { it.isNotBlank() }?.let(knownEntries::add) ?: true
                }.map { it.withQueueEntry() }
                val windows = queuePlayer.getQueueWindows()
                val upcoming = upcomingRecommendationWindows(queuePlayer).mapTo(mutableSetOf()) { it.uid }
                val position = windows.indexOfFirst { it.uid in upcoming }.takeIf { it >= 0 } ?: windows.size
                if (queuePlayer.shuffleModeEnabled) {
                    queuePlayer.addMediaItems(additions)
                    val order = windows.map { it.uid }
                    applyQueueTraversal(queuePlayer, order.take(position) + insertedQueueUids(queuePlayer, additions) + order.drop(position))
                } else {
                    queuePlayer.addMediaItems(position, additions)
                }
                if (queue.recommendationOnlyContinuation) {
                    queueRecommendations.value = queueRecommendations.value.acceptResponse(queue.queueChips)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.e(error, "Failed to extend explicit queue")
                queueRecommendations.value = queueRecommendations.value.copy(failed = true)
            }
        }
    }

    private fun cancelInfiniteQueueBootstrap() {
        infiniteQueueGeneration++
        infiniteQueueJob?.cancel()
        infiniteQueueJob = null
        infiniteQueueLoading.value = false
    }

    fun stopAndClearPlayback(clearPersistentState: Boolean = false) {
        cancelRestoredQueueHydration()
        initialQueueJob?.cancel()
        queuePageJob?.cancel()
        queuePageJob = null
        cancelInfiniteQueueBootstrap()
        resetQueueRecommendations()
        suppressAutoPlayback = true
        cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
        currentQueue = EmptyQueue
        queueTitle = null
        waitingForNetworkConnection.value = false
        currentMediaMetadata.value = null
        player.playWhenReady = false
        player.stop()
        player.clearMediaItems()
        abandonAudioFocus()
        closeAudioEffectSession()
        consecutivePlaybackErr = 0
        if (clearPersistentState) {
            clearPersistedQueueFiles()
        }
    }

    fun playNext(items: List<MediaItem>) {
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
        if (joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest) {
            if (!joined.roomState.settings.allowGuestsToAddTracks) {
                return
            }
            val tracks =
                items.mapNotNull { it.metadata }.map { meta ->
                    com.shahdullah.nomatune.together.TogetherTrack(
                        id = meta.id,
                        title = meta.title,
                        artists = meta.artists.map { it.name },
                        durationSec = meta.duration,
                        thumbnailUrl = meta.thumbnailUrl,
                    )
                }
            tracks.asReversed().forEach { track ->
                requestTogetherAddTrack(track, com.shahdullah.nomatune.together.AddTrackMode.PLAY_NEXT)
            }
            return
        }
        suppressAutoPlayback = false
        val insertionIndex = if (player.mediaItemCount == 0) 0 else player.currentMediaItemIndex + 1
        val playNextShuffleOrder =
            if (player.shuffleModeEnabled && player.mediaItemCount > 0) {
                buildPlayNextShuffleOrder(
                    currentIndex = player.currentMediaItemIndex,
                    insertionIndex = insertionIndex,
                    insertionCount = items.size,
                )
            } else {
                null
            }

        player.addMediaItems(insertionIndex, items.map { it.withQueueEntry(recommended = false, id = java.util.UUID.randomUUID().toString()) })
        playNextShuffleOrder?.let(player::setShuffleOrder)
        player.prepare()
    }

    internal fun removeQueueItems(windows: List<Timeline.Window>): QueueRemoval? {
        if (isTogetherGuestSession()) return null
        return QueueRemoval.remove(queueEditPlayer(), windows).also { pendingQueueRemoval = it }
    }

    internal fun restoreQueueItems(removal: QueueRemoval): Boolean {
        if (pendingQueueRemoval !== removal || isTogetherGuestSession()) return false
        pendingQueueRemoval = null
        return removal.restore(queueEditPlayer())
    }

    internal fun discardQueueRemoval(removal: QueueRemoval) {
        if (pendingQueueRemoval === removal) pendingQueueRemoval = null
    }

    private fun queueEditPlayer(): Player = player

    fun moveQueueItemToNext(mediaItemIndex: Int) {
        val currentIndex = player.currentMediaItemIndex
        if (
            player.mediaItemCount < 2 ||
            currentIndex == C.INDEX_UNSET ||
            mediaItemIndex !in 0 until player.mediaItemCount ||
            mediaItemIndex == currentIndex
        ) {
            return
        }

        if (player.shuffleModeEnabled) {
            val shuffledIndices = player.getQueueWindows().map { it.firstPeriodIndex }.toMutableList()
            val sourcePosition = shuffledIndices.indexOf(mediaItemIndex)
            val currentPosition = shuffledIndices.indexOf(currentIndex)
            if (sourcePosition == -1 || currentPosition == -1) return

            val destinationPosition = (currentPosition + 1).coerceAtMost(shuffledIndices.lastIndex)
            if (sourcePosition == destinationPosition) return

            shuffledIndices.move(sourcePosition, destinationPosition)
            player.setShuffleOrder(
                DefaultShuffleOrder(
                    shuffledIndices.toIntArray(),
                    System.currentTimeMillis(),
                ),
            )
            return
        }

        val destinationIndex = (currentIndex + 1).coerceAtMost(player.mediaItemCount - 1)
        if (mediaItemIndex != destinationIndex) {
            player.moveMediaItem(mediaItemIndex, destinationIndex)
        }
    }

    fun addToQueue(items: List<MediaItem>) {
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
        if (joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest) {
            if (!joined.roomState.settings.allowGuestsToAddTracks) {
                return
            }
            val tracks =
                items.mapNotNull { it.metadata }.map { meta ->
                    com.shahdullah.nomatune.together.TogetherTrack(
                        id = meta.id,
                        title = meta.title,
                        artists = meta.artists.map { it.name },
                        durationSec = meta.duration,
                        thumbnailUrl = meta.thumbnailUrl,
                    )
                }
            tracks.forEach { track ->
                requestTogetherAddTrack(track, com.shahdullah.nomatune.together.AddTrackMode.ADD_TO_QUEUE)
            }
            return
        }
        suppressAutoPlayback = false
        player.addMediaItems(items.map { it.withQueueEntry(recommended = false, id = java.util.UUID.randomUUID().toString()) })
        player.prepare()
    }

    fun playFromVoiceSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        ensureScopesActive()
        scope.launch(SilentHandler) {
            val mediaItems =
                withContext(Dispatchers.IO) {
                    mediaLibrarySessionCallback.resolveVoiceMediaItems(trimmed)
                }
            if (mediaItems.isEmpty()) return@launch
            playQueue(ListQueue(items = mediaItems))
        }
    }

    fun startTogetherHost(
        port: Int,
        displayName: String,
        settings: com.shahdullah.nomatune.together.TogetherRoomSettings,
    ) {
        ensureScopesActive()
        scope.launch(SilentHandler) {
            togetherSessionState.value = com.shahdullah.nomatune.together.TogetherSessionState.Idle
        }

        ioScope.launch(SilentHandler) {
            stopTogetherInternal()
            togetherIsOnlineSession = false

            val localIp = getLocalIpv4Address()
            val sessionId = java.util.UUID.randomUUID().toString()
            val sessionKey = java.util.UUID.randomUUID().toString()
            val joinInfo =
                com.shahdullah.nomatune.together.TogetherJoinInfo(
                    host = localIp ?: "127.0.0.1",
                    port = port,
                    sessionId = sessionId,
                    sessionKey = sessionKey,
                )
            val joinLink = com.shahdullah.nomatune.together.TogetherLink.encode(joinInfo)

            val server =
                com.shahdullah.nomatune.together.TogetherServer(
                    scope = ioScope,
                    sessionId = sessionId,
                    sessionKey = sessionKey,
                    hostDisplayName = displayName.trim().ifBlank { getString(R.string.app_name) },
                    initialSettings = settings,
                )

            server.onEvent = { event ->
                ioScope.launch(SilentHandler) {
                    handleTogetherHostEvent(event) { server.currentSettings() }
                }
            }

            server.start(port)
            togetherServer = server

            scope.launch(SilentHandler) {
                togetherSessionState.value =
                    com.shahdullah.nomatune.together.TogetherSessionState.Hosting(
                        sessionId = sessionId,
                        joinLink = joinLink,
                        localAddressHint = localIp,
                        port = port,
                        settings = settings,
                        roomState = null,
                    )
            }

            togetherBroadcastJob =
                ioScope.launch(SilentHandler) {
                    while (togetherServer === server) {
                        val state = buildTogetherRoomState(sessionId = sessionId, hostId = togetherHostId)
                        server.broadcastRoomState(state)
                        scope.launch(SilentHandler) {
                            val hosting = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Hosting
                            if (hosting?.sessionId == sessionId) {
                                togetherSessionState.value =
                                    hosting.copy(
                                        settings = server.currentSettings(),
                                        roomState = state.copy(
                                            participants = server.currentParticipants(),
                                            settings = server.currentSettings(),
                                        ),
                                    )
                            }
                        }
                        kotlinx.coroutines.delay(750)
                    }
                }
        }
    }

    /**
     * Deletes a relay password left over from an earlier build.
     *
     * The password ships inside the app, so a saved value is always a leftover - and a
     * leftover that is wrong makes every request fail. Old builds let one be typed in; this
     * clears it without asking, so an upgrade can never leave a phone locked out.
     */
    private suspend fun clearStaleTogetherPassword(): Boolean =
        runCatching {
                val removed =
                    dataStore.data.first().contains(
                        com.shahdullah.nomatune.constants.TogetherBearerTokenOverrideKey,
                    )
                if (removed) {
                    dataStore.edit {
                        it.remove(com.shahdullah.nomatune.constants.TogetherBearerTokenOverrideKey)
                    }
                }
                removed
            }
            .getOrDefault(false)

    private fun togetherOnlineErrorMessage(t: Throwable): String {
        if (t is com.shahdullah.nomatune.together.TogetherOnlineApiException) {
            val code = t.statusCode
            return when {
                // Too many rooms from this connection in the last hour. The server's message is
                // already plain language, so it is shown as-is rather than replaced by a
                // generic "connection lost" that would send people hunting for a wifi fault.
                code == 429 -> t.serverMessage?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.together_too_many_rooms)

                // The relay refused the key.
                code == 401 || code == 403 -> getString(R.string.together_connection_lost)

                code == 404 -> getString(R.string.together_session_not_found)
                code != null && code in 500..599 -> getString(R.string.together_server_error)
                else -> getString(R.string.together_connection_lost)
            }
        }
        val root = generateSequence(t) { it.cause }.lastOrNull() ?: t
        return when (root) {
            is UnknownHostException -> getString(R.string.together_server_unreachable)
            is ConnectException -> getString(R.string.together_server_unreachable)
            is SocketTimeoutException -> getString(R.string.together_connection_timed_out)
            is javax.net.ssl.SSLHandshakeException -> getString(R.string.together_server_unreachable)
            else -> getString(R.string.together_connection_lost)
        }
    }

    fun startTogetherOnlineHost(
        displayName: String,
        settings: com.shahdullah.nomatune.together.TogetherRoomSettings,
        maxMembers: Int = 10,
    ) {
        ensureScopesActive()
        // Remember the name this party is hosted under. A host that is later demoted has to
        // rejoin as a guest, and it never went through the join path - so without this it came
        // back into its own party as "Guest", which is the row named "Guest" that appeared on
        // both phones and the bare hex id in the activity log.
        togetherSelfDisplayName = displayName.trim().takeIf { it.isNotBlank() } ?: togetherSelfDisplayName
        // Hosting a new party: nothing that came before it is still being left.
        togetherLeavingOnPurpose = false
        scope.launch(SilentHandler) {
            togetherSessionState.value = com.shahdullah.nomatune.together.TogetherSessionState.Idle
        }

        ioScope.launch(SilentHandler) {
            togetherLeavingOnPurpose = false  // whatever happened before, this is a fresh join
            stopTogetherInternal()
            togetherIsOnlineSession = true

            val baseUrl = com.shahdullah.nomatune.together.TogetherOnlineEndpoint.baseUrlOrNull(dataStore)
            if (baseUrl == null) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                            message = getString(R.string.together_online_not_configured),
                            recoverable = true,
                        )
                }
                return@launch
            }

            val togetherToken = com.shahdullah.nomatune.BuildConfig.TOGETHER_BEARER_TOKEN.trim().takeIf { it.isNotBlank() }
            if (togetherToken == null) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                            message = getString(R.string.together_token_missing),
                            recoverable = true,
                        )
                }
                return@launch
            }

            // A password saved by an older build can make the relay refuse this one. Drop it
            // and try once more before showing an error, so an upgrade heals itself.
            clearStaleTogetherPassword()

            val api = com.shahdullah.nomatune.together.TogetherOnlineApi(baseUrl = baseUrl, bearerToken = togetherToken)
            val hostName = displayName.trim().ifBlank { getString(R.string.app_name) }

            val created =
                runCatching {
                    api.createSession(
                        hostDisplayName = hostName,
                        settings = settings,
                        maxMembers = maxMembers,
                    )
                }.getOrElse { t ->
                    scope.launch(SilentHandler) {
                        togetherSessionState.value =
                            com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                message = togetherOnlineErrorMessage(t),
                                recoverable = true,
                            )
                    }
                    reportException(t)
                    return@launch
                }

            val onlineHost =
                com.shahdullah.nomatune.together.TogetherOnlineHost(
                    externalScope = ioScope,
                    sessionId = created.sessionId,
                    sessionKey = created.hostKey,
                    hostId = togetherHostId,
                    hostDisplayName = hostName,
                    initialSettings = created.settings,
                    clientId = getOrCreateTogetherClientId(),
                    bearerToken = togetherToken,
                )

            onlineHost.onEvent = { event ->
                ioScope.launch(SilentHandler) {
                    handleTogetherHostEvent(event) { onlineHost.currentSettings() }
                }
            }

            togetherOnlineHost = onlineHost
            observePendingApprovals(onlineHost)
            togetherHostReconnectAttempts = 0

            scope.launch(SilentHandler) {
                togetherSessionState.value =
                    com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline(
                        sessionId = created.sessionId,
                        code = created.code,
                        settings = created.settings,
                        roomState = null,
                    )
            }

            val wsUrl =
                com.shahdullah.nomatune.together.TogetherOnlineEndpoint.onlineWebSocketUrlOrNull(
                    rawWsUrl = created.wsUrl,
                    baseUrl = baseUrl,
                )
            if (wsUrl == null) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                            message = "Connection failed: Invalid server websocket URL",
                            recoverable = true,
                        )
                }
                ioScope.launch(SilentHandler) { stopTogetherInternal() }
                return@launch
            }

            togetherOnlineConnectJob?.cancel()
            togetherOnlineConnectJob =
                ioScope.launch(SilentHandler) {
                    onlineHost.connect(wsUrl)
                }

            startTogetherBroadcast(onlineHost)
        }
    }

    fun joinTogether(
        rawLink: String,
        displayName: String,
    ) {
        ensureScopesActive()
        val joinInfo = com.shahdullah.nomatune.together.TogetherLink.decode(rawLink)
        if (joinInfo == null) {
            scope.launch(SilentHandler) {
                togetherSessionState.value =
                    com.shahdullah.nomatune.together.TogetherSessionState.Error(
                        message = getString(R.string.invalid_link),
                        recoverable = true,
                    )
            }
            return
        }

        scope.launch(SilentHandler) {
            togetherSessionState.value = com.shahdullah.nomatune.together.TogetherSessionState.Joining(joinInfo.toDeepLink())
        }

        ioScope.launch(SilentHandler) {
            stopTogetherInternal()
            togetherIsOnlineSession = false
            val client =
                com.shahdullah.nomatune.together.TogetherClient(
                    ioScope,
                    clientId = getOrCreateTogetherClientId(),
                )
            togetherClient = client
            togetherClock = com.shahdullah.nomatune.together.TogetherClock()
            togetherSelfParticipantId = null
            togetherLastAppliedQueueHash = null

            togetherClientEventsJob?.cancel()
            togetherClientEventsJob =
                ioScope.launch(SilentHandler) {
                client.events.collect { event ->
                    when (event) {
                        is com.shahdullah.nomatune.together.TogetherClientEvent.Welcome -> {
                            togetherSelfParticipantId = event.welcome.participantId
                            togetherReconnectAttempts = 0
                            scope.launch(SilentHandler) {
                                val state = togetherSessionState.value
                                if (state is com.shahdullah.nomatune.together.TogetherSessionState.Joining) {
                                    val selfName = displayName.trim().ifBlank { getString(R.string.together_role_guest) }
                                    val initial =
                                        com.shahdullah.nomatune.together.TogetherRoomState(
                                            sessionId = joinInfo.sessionId,
                                            hostId = togetherHostId,
                                            participants =
                                                listOf(
                                                    com.shahdullah.nomatune.together.TogetherParticipant(
                                                        id = event.welcome.participantId,
                                                        name = selfName,
                                                        isHost = false,
                                                        isPending = event.welcome.isPending,
                                                        isConnected = true,
                                                    ),
                                                ),
                                            settings = event.welcome.settings,
                                            queue = emptyList(),
                                            queueHash = "",
                                            currentIndex = 0,
                                            isPlaying = false,
                                            positionMs = 0L,
                                            repeatMode = 0,
                                            shuffleEnabled = false,
                                            sentAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                                        )
                                    togetherSessionState.value =
                                        com.shahdullah.nomatune.together.TogetherSessionState.Joined(
                                            role = com.shahdullah.nomatune.together.TogetherRole.Guest,
                                            sessionId = joinInfo.sessionId,
                                            selfParticipantId = event.welcome.participantId,
                                            roomState = initial,
                                        )
                                }
                            }
                            startTogetherHeartbeat(joinInfo.sessionId, client)
                        }

                        is com.shahdullah.nomatune.together.TogetherClientEvent.ParticipantsKnown -> {
                            rememberTogetherParticipants(event.participants)
                        }

                        is com.shahdullah.nomatune.together.TogetherClientEvent.HostChanged -> {
                            val joined =
                                togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
                            if (joined != null) {
                                togetherSessionState.value =
                                    joined.copy(
                                        role = com.shahdullah.nomatune.together.TogetherRole.Guest,
                                        roomState = joined.roomState.copy(hostId = event.hostId),
                                    )
                            }
                            showTogetherNotice(getString(R.string.together_host_changed), key = "HOST_CHANGED")
                        }

                        is com.shahdullah.nomatune.together.TogetherClientEvent.SettingsChanged -> {
                            val joined =
                                togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
                            if (joined != null) {
                                togetherSessionState.value =
                                    joined.copy(
                                        roomState =
                                            joined.roomState.copy(
                                                settings = event.settings,
                                                maxMembers = event.maxMembers,
                                            ),
                                    )
                            }
                        }

                        is com.shahdullah.nomatune.together.TogetherClientEvent.RoomState -> {
                            applyRemoteRoomState(event.state)
                        }

                        is com.shahdullah.nomatune.together.TogetherClientEvent.JoinDecision -> {
                            if (!event.decision.approved) {
                                scope.launch(SilentHandler) {
                                    togetherSessionState.value =
                                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                            message = getString(R.string.not_allowed),
                                            recoverable = true,
                                        )
                                }
                                ioScope.launch(SilentHandler) { stopTogetherInternal() }
                            }
                        }

                        is com.shahdullah.nomatune.together.TogetherClientEvent.ServerIssue -> {
                            Timber.tag("Together").w("server issue (lan) code=${event.code.orEmpty()} message=${event.message}")
                            when (event.code) {
                                "GUEST_CONTROL_DISABLED" -> {
                                    showTogetherNotice(event.message, key = "GUEST_CONTROL_DISABLED")
                                    val joined =
                                        togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
                                    if (joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest) {
                                        togetherPendingGuestControl = null
                                        togetherLastSentControlAction = null
                                        scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState) }
                                    }
                                }

                                "GUEST_ADD_DISABLED" -> {
                                    showTogetherNotice(event.message, key = "GUEST_ADD_DISABLED")
                                }

                                "HOST_OFFLINE" -> {
                                    showTogetherNotice(event.message, key = "HOST_OFFLINE")
                                }

                                // A refusal of one action is not the end of the party.
                                //
                                // The relay answers a throttled or impossible request with server_error, and every code
                                // that was not listed above used to land here: the socket was closed and the session
                                // torn down, which is why a fast skip burst - or the host's own state heartbeat arriving
                                // early - killed a session that was perfectly fine. Show the relay's sentence, keep the
                                // party, and let the next frame or the next tap carry on.
                                "rate_limited", "throttled", "pending_approval",
                                "host_only", "unknown_participant",
                                -> showTogetherNotice(event.message, key = event.code.orEmpty())

                                else -> {
                                    scope.launch(SilentHandler) {
                                        togetherSessionState.value =
                                            com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                                message = event.message,
                                                recoverable = true,
                                            )
                                    }
                                    ioScope.launch(SilentHandler) { stopTogetherInternal() }
                                }
                            }
                        }

                        is com.shahdullah.nomatune.together.TogetherClientEvent.HeartbeatPong -> {
                            val clock = togetherClock ?: return@collect
                            clock.onPong(
                                sentAtElapsedMs = event.pong.clientElapsedRealtimeMs,
                                receivedAtElapsedMs = event.receivedAtElapsedRealtimeMs,
                                serverElapsedMs = event.pong.serverElapsedRealtimeMs,
                            )
                        }

                        is com.shahdullah.nomatune.together.TogetherClientEvent.Error -> {
                            scope.launch(SilentHandler) {
                                togetherSessionState.value =
                                    com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                        message = event.message,
                                        recoverable = true,
                                    )
                            }
                            ioScope.launch(SilentHandler) { stopTogetherInternal() }
                        }

                        com.shahdullah.nomatune.together.TogetherClientEvent.Disconnected -> {
                            if (togetherIgnoreOwnDisconnect) {
                                // This phone closed this socket itself to come back as the
                                // host; the host socket is already connecting.
                                togetherIgnoreOwnDisconnect = false
                                return@collect
                            }
                            val current = togetherSessionState.value
                            if (current is com.shahdullah.nomatune.together.TogetherSessionState.Idle) return@collect
                            // Stay in the party and reconnect; only report a failure once the
                            // retries are exhausted.
                            if (togetherRejoin != null && togetherReconnectAttempts < 5 && current is com.shahdullah.nomatune.together.TogetherSessionState.Joined) {
                                reconnectTogetherSoon()
                                return@collect
                            }
                            scope.launch(SilentHandler) {
                                // Say what actually happened: the socket to the party dropped.
                                // "Network unavailable" read like the phone had no internet
                                // while it plainly did.
                                togetherSessionState.value =
                                    com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                        message = getString(R.string.together_connection_lost),
                                        recoverable = true,
                                    )
                            }
                            ioScope.launch(SilentHandler) { stopTogetherInternal() }
                        }
                    }
                }
            }

            client.connect(joinInfo, displayName.trim().ifBlank { getString(R.string.together_role_guest) })
        }
    }

    fun joinTogetherOnline(
        code: String,
        displayName: String,
    ) {
        ensureScopesActive()
        val trimmedCode = code.trim()
        togetherOnlineCode = trimmedCode.uppercase()
        togetherSelfDisplayName = displayName.trim().takeIf { it.isNotBlank() }
        if (trimmedCode.isBlank()) {
            scope.launch(SilentHandler) {
                togetherSessionState.value =
                    com.shahdullah.nomatune.together.TogetherSessionState.Error(
                        message = getString(R.string.invalid_code),
                        recoverable = true,
                    )
            }
            return
        }

        scope.launch(SilentHandler) {
            togetherSessionState.value = com.shahdullah.nomatune.together.TogetherSessionState.JoiningOnline(trimmedCode)
        }

        ioScope.launch(SilentHandler) {
            stopTogetherInternal()
            togetherIsOnlineSession = true

            val baseUrl = com.shahdullah.nomatune.together.TogetherOnlineEndpoint.baseUrlOrNull(dataStore)
            if (baseUrl == null) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                            message = getString(R.string.together_online_not_configured),
                            recoverable = true,
                        )
                }
                return@launch
            }

            val togetherToken = com.shahdullah.nomatune.BuildConfig.TOGETHER_BEARER_TOKEN.trim().takeIf { it.isNotBlank() }
            if (togetherToken == null) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                            message = getString(R.string.together_token_missing),
                            recoverable = true,
                        )
                }
                return@launch
            }

            clearStaleTogetherPassword()

            val api = com.shahdullah.nomatune.together.TogetherOnlineApi(baseUrl = baseUrl, bearerToken = togetherToken)
            val resolved =
                runCatching { api.resolveCode(trimmedCode) }
                    .getOrElse { t ->
                        scope.launch(SilentHandler) {
                            togetherSessionState.value =
                                com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                    message = togetherOnlineErrorMessage(t),
                                    recoverable = true,
                                )
                        }
                        reportException(t)
                        return@launch
                    }

            togetherOnlineBaseUrl = baseUrl

            val client =
                com.shahdullah.nomatune.together.TogetherClient(
                    ioScope,
                    clientId = getOrCreateTogetherClientId(),
                    bearerToken = togetherToken,
                )
            togetherClient = client
            togetherClock = com.shahdullah.nomatune.together.TogetherClock()
            togetherSelfParticipantId = null
            togetherLastAppliedQueueHash = null

            togetherClientEventsJob?.cancel()
            togetherClientEventsJob =
                ioScope.launch(SilentHandler) {
                    client.events.collect { event ->
                        // Once this phone has been handed the party it runs a host connection
                        // instead. This old guest socket is closed by the relay as soon as the
                        // host connection introduces itself with the same device id, and its
                        // disconnect used to tear that brand-new host connection down - which
                        // is why the promoted phone went straight back to an error.
                        if (togetherOnlineHost != null) return@collect
                        when (event) {
                            is com.shahdullah.nomatune.together.TogetherClientEvent.Welcome -> {
                                togetherSelfParticipantId = event.welcome.participantId
                                // A welcome means the link is healthy again.
                                togetherReconnectAttempts = 0
                                scope.launch(SilentHandler) {
                                    val state = togetherSessionState.value
                                    if (state is com.shahdullah.nomatune.together.TogetherSessionState.JoiningOnline) {
                                        val selfName = displayName.trim().ifBlank { getString(R.string.together_role_guest) }
                                        val initial =
                                            com.shahdullah.nomatune.together.TogetherRoomState(
                                                sessionId = resolved.sessionId,
                                                hostId = togetherHostId,
                                                participants =
                                                    listOf(
                                                        com.shahdullah.nomatune.together.TogetherParticipant(
                                                            id = event.welcome.participantId,
                                                            name = selfName,
                                                            isHost = false,
                                                            isPending = event.welcome.isPending,
                                                            isConnected = true,
                                                        ),
                                                    ),
                                                settings = event.welcome.settings,
                                                queue = emptyList(),
                                                queueHash = "",
                                                currentIndex = 0,
                                                isPlaying = false,
                                                positionMs = 0L,
                                                repeatMode = 0,
                                                shuffleEnabled = false,
                                                sentAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                                            )
                                        togetherSessionState.value =
                                            com.shahdullah.nomatune.together.TogetherSessionState.Joined(
                                                role = com.shahdullah.nomatune.together.TogetherRole.Guest,
                                                sessionId = resolved.sessionId,
                                                selfParticipantId = event.welcome.participantId,
                                                roomState = initial,
                                            )
                                    }
                                }
                                startTogetherHeartbeat(resolved.sessionId, client)
                            }

                            is com.shahdullah.nomatune.together.TogetherClientEvent.ParticipantsKnown -> {
                                rememberTogetherParticipants(event.participants)
                            }

                            is com.shahdullah.nomatune.together.TogetherClientEvent.HostChanged -> {
                                // The room state travels with a transfer, so the party this phone
                                // already has is enough to keep going with; the promoted phone
                                // may also be told by the host process instead of the guest one.
                                val joined =
                                    togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
                                val hostingNow =
                                    togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
                                if (event.isSelf) {
                                    // This phone was handed the party. Until now it only ever
                                    // demoted itself, so the new host stayed a guest: no
                                    // playback control, no add-song, no transfer options.
                                    val selfId =
                                        (joined?.selfParticipantId ?: togetherSelfParticipantId).orEmpty()
                                    val sessionId = (joined?.sessionId ?: hostingNow?.sessionId).orEmpty()
                                    val carriedState = joined?.roomState ?: hostingNow?.roomState
                                    if (carriedState != null) {
                                        togetherSelfParticipantId = selfId.ifBlank { togetherSelfParticipantId }
                                        // This phone is now a host in an online party, whichever
                                        // path promoted it. The flag decides which latency model
                                        // is used, and leaving it false made this phone place the
                                        // song by a different rule from everyone else.
                                        togetherIsOnlineSession = true
                                        // The relay has already made this phone the host, so
                                        // reopening as the host with the key it just handed
                                        // over is all that is needed: the party keeps running
                                        // and this phone gains playback, add-song and the
                                        // transfer options.
                                        promoteTogetherSelfToOnlineHost(
                                            sessionId = sessionId,
                                            hostKey = event.hostKey,
                                            settings = carriedState.settings,
                                        )
                                        togetherSessionState.value =
                                            com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline(
                                                sessionId = sessionId,
                                                code = togetherOnlineCode.orEmpty(),
                                                settings = carriedState.settings,
                                                roomState =
                                                    carriedState.copy(
                                                        hostId = selfId.ifBlank { event.hostId },
                                                        participants =
                                                            carriedState.participants.map { participant ->
                                                                participant.copy(isHost = participant.id == selfId)
                                                            },
                                                    ),
                                            )
                                    }
                                } else if (joined != null) {
                                    // The party was handed to someone else: keep following the
                                    // room instead of dropping out of it.
                                    //
                                    // This phone keeps its socket - the relay only swapped the
                                    // two roles on the sockets that were already open - so it
                                    // goes on receiving the queue and the playback it follows.
                                    // But the relay swapped the keys too, so the key this phone
                                    // has for coming back after a drop is now the guest one.
                                    // Reconnecting with the old host key was answered with
                                    // "403 Forbidden", which threw it out of the party.
                                    val guestKeyNow = event.guestKey?.trim()?.takeIf { it.isNotBlank() }
                                    if (guestKeyNow != null) {
                                        togetherHostRejoinWanted = null
                                        val urlNow =
                                            togetherGuestRejoinWanted?.first
                                                ?: togetherOnlineBaseUrl?.let { base ->
                                                    runCatching {
                                                        com.shahdullah.nomatune.together.TogetherOnlineEndpoint
                                                            .withSessionKey(
                                                                url =
                                                                    com.shahdullah.nomatune.together.TogetherOnlineEndpoint
                                                                        .onlineWebSocketUrlOrNull(
                                                                            rawWsUrl = "/v1/together/ws?sid=${joined.sessionId}",
                                                                            baseUrl = base,
                                                                        ).orEmpty(),
                                                                sessionKey = guestKeyNow,
                                                            )
                                                    }.getOrNull()?.takeIf { it.isNotBlank() }
                                                }
                                        if (urlNow != null) togetherGuestRejoinWanted = urlNow to guestKeyNow
                                    }
                                    togetherSessionState.value =
                                        joined.copy(
                                            role = com.shahdullah.nomatune.together.TogetherRole.Guest,
                                            roomState =
                                                joined.roomState.copy(
                                                    hostId = event.hostId,
                                                    participants =
                                                        joined.roomState.participants.map { participant ->
                                                            participant.copy(isHost = participant.id == event.hostId)
                                                        },
                                                ),
                                        )
                                }
                                showTogetherNotice(getString(R.string.together_host_changed), key = "HOST_CHANGED")
                            }

                            is com.shahdullah.nomatune.together.TogetherClientEvent.SettingsChanged -> {
                                val joined =
                                    togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
                                if (joined != null) {
                                    togetherSessionState.value =
                                        joined.copy(
                                            roomState =
                                                joined.roomState.copy(
                                                    settings = event.settings,
                                                    maxMembers = event.maxMembers,
                                                ),
                                        )
                                }
                            }

                            is com.shahdullah.nomatune.together.TogetherClientEvent.RoomState -> {
                                applyRemoteRoomState(event.state)
                            }

                            is com.shahdullah.nomatune.together.TogetherClientEvent.JoinDecision -> {
                                if (!event.decision.approved) {
                                    scope.launch(SilentHandler) {
                                        togetherSessionState.value =
                                            com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                                message = getString(R.string.not_allowed),
                                                recoverable = true,
                                            )
                                    }
                                    ioScope.launch(SilentHandler) { stopTogetherInternal() }
                                }
                            }

                            is com.shahdullah.nomatune.together.TogetherClientEvent.ServerIssue -> {
                                Timber.tag("Together").w("server issue (online) code=${event.code.orEmpty()} message=${event.message}")
                                // Decided from the event, not from the code string, so the
                                // removal flag the client sets is the single source of truth.
                                if (event.removed) {
                                    togetherWasRemoved = true
                                    scope.launch(SilentHandler) {
                                        togetherSessionState.value =
                                            com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                                message = event.message,
                                                recoverable = false,
                                            )
                                    }
                                    ioScope.launch(SilentHandler) { stopTogetherInternal() }
                                    return@collect
                                }
                                when (event.code) {
                                    "GUEST_CONTROL_DISABLED" -> {
                                        showTogetherNotice(event.message, key = "GUEST_CONTROL_DISABLED")
                                        val joined =
                                            togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
                                        if (joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest) {
                                            togetherPendingGuestControl = null
                                            togetherLastSentControlAction = null
                                            scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState) }
                                        }
                                    }

                                    "GUEST_ADD_DISABLED" -> {
                                        showTogetherNotice(event.message, key = "GUEST_ADD_DISABLED")
                                    }

                                    "HOST_OFFLINE" -> {
                                        showTogetherNotice(event.message, key = "HOST_OFFLINE")
                                    }

                                    "room_closed" -> {
                                        // The relay closes a party that nobody joined, or that
                                        // stayed empty, for ten minutes. Say so, in the relay's
                                        // own words, and end the session cleanly.
                                        scope.launch(SilentHandler) {
                                            togetherSessionState.value =
                                                com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                                    message = event.message,
                                                    recoverable = true,
                                                )
                                        }
                                        showTogetherNotice(event.message, key = "ROOM_CLOSED")
                                        ioScope.launch(SilentHandler) { stopTogetherInternal() }
                                    }

                                    // A refusal of one action is not the end of the party.
                                    //
                                    // The relay answers a throttled or impossible request with server_error, and every code
                                    // that was not listed above used to land here: the socket was closed and the session
                                    // torn down, which is why a fast skip burst - or the host's own state heartbeat arriving
                                    // early - killed a session that was perfectly fine. Show the relay's sentence, keep the
                                    // party, and let the next frame or the next tap carry on.
                                    "rate_limited", "throttled", "pending_approval",
                                    "host_only", "unknown_participant",
                                    -> showTogetherNotice(event.message, key = event.code.orEmpty())

                                    else -> {
                                        scope.launch(SilentHandler) {
                                            togetherSessionState.value =
                                                com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                                    message = event.message,
                                                    recoverable = true,
                                                )
                                        }
                                        ioScope.launch(SilentHandler) { stopTogetherInternal() }
                                    }
                                }
                            }

                            is com.shahdullah.nomatune.together.TogetherClientEvent.HeartbeatPong -> {
                                val clock = togetherClock ?: return@collect
                                clock.onPong(
                                    sentAtElapsedMs = event.pong.clientElapsedRealtimeMs,
                                    receivedAtElapsedMs = event.receivedAtElapsedRealtimeMs,
                                    serverElapsedMs = event.pong.serverElapsedRealtimeMs,
                                )
                            }

                            is com.shahdullah.nomatune.together.TogetherClientEvent.Error -> {
                                // A reader that aborts on its own (the socket was closed under
                                // it, the phone lost the network) must not tear the party down:
                                // that is what turned a dropped connection into a crash and
                                // threw a guest out of a party that was still running.
                                if (isRecoverableTogetherDrop(event.throwable)) {
                                    Timber.tag("Together").i(event.throwable, "socket dropped (online), keeping the party")
                                    return@collect
                                }
                                // The relay closing this phone's socket because the host removed
                                // it is not a connection problem. Reopening the party was what
                                // put the kicked guest back on the roster as "connected", and
                                // the failure that comes with the close used to replace the
                                // host's own wording with "Connection loop failed". Keep it.
                                if (togetherWasRemoved) return@collect
                                scope.launch(SilentHandler) {
                                    togetherSessionState.value =
                                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                            message = event.message,
                                            recoverable = true,
                                        )
                                }
                                ioScope.launch(SilentHandler) { stopTogetherInternal() }
                            }

                            com.shahdullah.nomatune.together.TogetherClientEvent.Disconnected -> {
                                if (togetherIgnoreOwnDisconnect) {
                                    togetherIgnoreOwnDisconnect = false
                                    return@collect
                                }
                                // The socket ends right after a kick or ban; the host's own
                                // wording is already on screen and must not be replaced with a
                                // connection error, nor reopened.
                                if (togetherWasRemoved) return@collect
                                val current = togetherSessionState.value
                                if (current is com.shahdullah.nomatune.together.TogetherSessionState.Idle) return@collect
                                // A party this phone HOSTS never ends because a guest socket
                                // closed. A host that was handed the party still has its old
                                // guest socket being torn down for a moment, and closing that
                                // one is this app's own doing - it must not end the party.
                                if (current is com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline &&
                                    togetherOnlineHost != null
                                ) {
                                    return@collect
                                }
                                if (togetherRejoin != null && togetherReconnectAttempts < 5 && current is com.shahdullah.nomatune.together.TogetherSessionState.Joined) {
                                    reconnectTogetherSoon()
                                    return@collect
                                }
                                scope.launch(SilentHandler) {
                                    togetherSessionState.value =
                                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                                            message = getString(R.string.together_connection_lost),
                                            recoverable = true,
                                        )
                                }
                                ioScope.launch(SilentHandler) { stopTogetherInternal() }
                            }
                        }
                    }
                }

            val wsUrl =
                com.shahdullah.nomatune.together.TogetherOnlineEndpoint.onlineWebSocketUrlOrNull(
                    rawWsUrl = resolved.wsUrl,
                    baseUrl = baseUrl,
                )
            if (wsUrl == null) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        com.shahdullah.nomatune.together.TogetherSessionState.Error(
                            message = "Connection failed: Invalid server websocket URL",
                            recoverable = true,
                        )
                }
                ioScope.launch(SilentHandler) { stopTogetherInternal() }
                return@launch
            }

            // Same session and guest key, so a reconnect is the same device coming back.
            togetherGuestRejoinWanted = wsUrl to resolved.guestKey
            togetherRejoin = {
                // After a transfer this phone's keys have swapped, so reconnecting with the
                // key it joined with is answered with 403 Forbidden - the party had already
                // moved on. Reconnect with whichever key this phone holds now.
                val (currentUrl, currentKey) =
                    togetherHostRejoinWanted ?: togetherGuestRejoinWanted ?: (wsUrl to resolved.guestKey)
                client.connect(
                    wsUrl = currentUrl,
                    sessionId = resolved.sessionId,
                    sessionKey = currentKey,
                    displayName = displayName.trim().ifBlank { getString(R.string.together_role_guest) },
                )
            }
            togetherReconnectAttempts = 0
            togetherWasRemoved = false
            client.connect(
                wsUrl = wsUrl,
                sessionId = resolved.sessionId,
                sessionKey = resolved.guestKey,
                displayName = displayName.trim().ifBlank { getString(R.string.together_role_guest) },
            )
        }
    }

    fun leaveTogether() {
        ensureScopesActive()
        // Everything that happens while this is set is this phone's own doing: the socket
        // closing, the leave frame, the teardown. None of it is a connection failure to report
        // or a reason to open anything again.
        togetherLeavingOnPurpose = true
        scope.launch(SilentHandler) {
            togetherSessionState.value = com.shahdullah.nomatune.together.TogetherSessionState.Idle
        }
        // Leaving has to drop the host connection this phone may be holding, otherwise the
        // "was this phone handed the party?" check keeps saying yes and the next join is
        // ignored.
        ioScope.launch(SilentHandler) {
            try {
                stopTogetherInternal()
            } finally {
                togetherLeavingOnPurpose = false
            }
        }
    }



    fun updateTogetherSettings(settings: com.shahdullah.nomatune.together.TogetherRoomSettings) {
        val server = togetherServer
        val onlineHost = togetherOnlineHost
        if (server == null && onlineHost == null) return
        ioScope.launch(SilentHandler) {
            server?.updateSettings(settings)
            onlineHost?.updateSettings(settings)
            // The party-size stepper is a setting like any other, and the relay only learns
            // about it from a message.
            val hosting =
                togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
            val size = hosting?.roomState?.maxMembers
            if (size != null) onlineHost?.updateCapacity(size)
            // The relay now knows; the guests do not. They learn permissions from a room-state
            // frame, and waiting for the next tick meant an idle party published nothing at
            // all. Send it now so a guest's toggle takes effect immediately.
            publishTogetherRoomStateNow()
        }
    }

    /** Host moved the party-size stepper during a party: tell the relay to resize the room. */
    fun updateTogetherPartySize(maxMembers: Int) {
        val size = maxMembers.coerceIn(2, 10)
        val onlineHost = togetherOnlineHost
        val hosting = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
        if (hosting != null) {
            togetherSessionState.value =
                hosting.copy(roomState = hosting.roomState?.copy(maxMembers = size) ?: hosting.roomState)
        }
        if (onlineHost == null) return
        ioScope.launch(SilentHandler) { onlineHost.updateCapacity(size) }
    }

    /**
     * Reopens this phone as the host of the party the relay just handed it.
     *
     * A transfer used to demote the old host and stop there: the phone that received the
     * party stayed a guest, so it had no playback control, no add-song and no transfer
     * options. The relay has already swapped roles and sent the new host key, so this
     * reconnects with that key, which is what makes the promotion real.
     */
    private fun promoteTogetherSelfToOnlineHost(
        sessionId: String,
        hostKey: String?,
        settings: com.shahdullah.nomatune.together.TogetherRoomSettings,
    ) {
        val key = hostKey?.trim().orEmpty().ifBlank { return }
        // The socket address needs the session: the relay's socket URL is
        // /v1/together/ws?sid=<session>&key=<key>, and without the sid it answers 400 and
        // the phone that was just made host never connects.
        val baseUrl = togetherOnlineBaseUrl.orEmpty()
        if (baseUrl.isBlank()) return
        val wsUrl =
            runCatching {
                // The socket URL has to carry the key this phone now holds: the relay judges
                // a socket by it, and a URL with only the session id was refused with 409.
                com.shahdullah.nomatune.together.TogetherOnlineEndpoint.withSessionKey(
                    url =
                        com.shahdullah.nomatune.together.TogetherOnlineEndpoint.onlineWebSocketUrlOrNull(
                            rawWsUrl = "/v1/together/ws?sid=$sessionId",
                            baseUrl = baseUrl,
                        ).orEmpty(),
                    sessionKey = key,
                )
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: return

        ioScope.launch(SilentHandler) {
            val onlineHost =
                com.shahdullah.nomatune.together.TogetherOnlineHost(
                    externalScope = ioScope,
                    sessionId = sessionId,
                    sessionKey = key,
                    hostId = togetherSelfParticipantId ?: togetherHostId,
                    hostDisplayName = togetherSelfDisplayName ?: getString(R.string.app_name),
                    initialSettings = settings,
                    clientId = getOrCreateTogetherClientId(),
                    bearerToken = com.shahdullah.nomatune.BuildConfig.TOGETHER_BEARER_TOKEN
                        .trim()
                        .takeIf { it.isNotBlank() },
                )
            onlineHost.onEvent = { event ->
                ioScope.launch(SilentHandler) {
                    handleTogetherHostEvent(event) { onlineHost.currentSettings() }
                }
            }
            togetherOnlineHost = onlineHost
            observePendingApprovals(onlineHost)
            togetherHostReconnectAttempts = 0
            togetherIsOnlineSession = true
            // This phone is the host now: if it drops, it has to come back with the host key.
            // The listener keys it used a moment ago are the ones the relay already replaced,
            // and reconnecting with them is what produced "403 Forbidden".
            togetherHostRejoinWanted = wsUrl to key
            togetherGuestRejoinWanted = null
            // The promoted phone used to be the guest socket this connection replaces, and the
            // relay closes that old socket as soon as the new one introduces itself with the
            // same device id. Drop it here, on purpose, before the replace happens.
            togetherIgnoreOwnDisconnect = true
            try {
                togetherClient?.disconnect()
            } catch (_: Exception) {
            }
            togetherClient = null
            togetherClientEventsJob?.cancel()
            togetherClientEventsJob = null
            togetherHeartbeatJob?.cancel()
            togetherHeartbeatJob = null
            togetherOnlineConnectJob?.cancel()
            togetherOnlineConnectJob =
                ioScope.launch(SilentHandler) {
                    onlineHost.connect(wsUrl)
                }

            // Now that this phone owns the party it publishes it, exactly as a host that
            // started the party does. Without this the promoted phone had the host badge and
            // nothing else: no playback reaching the others, no queue.
            startTogetherBroadcast(onlineHost)

            // The settings this phone inherited were the previous host's last published copy.
            // The relay's welcome message carries the room's real settings, and TogetherOnlineHost
            // replaces `settings` with them the moment the socket introduces itself. Wait for that
            // to land, then adopt it and push it out, so a party that changes hands does not
            // quietly inherit whatever the old host happened to be showing.
            runCatching {
                val deadline = android.os.SystemClock.elapsedRealtime() + 5_000L
                while (android.os.SystemClock.elapsedRealtime() < deadline && !onlineHost.isLive) {
                    kotlinx.coroutines.delay(100)
                }
                val authoritative = onlineHost.currentSettings()
                val hosting =
                    togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
                if (hosting != null && hosting.settings != authoritative) {
                    togetherSessionState.value =
                        hosting.copy(
                            settings = authoritative,
                            roomState = hosting.roomState?.copy(settings = authoritative) ?: hosting.roomState,
                        )
                    publishTogetherRoomStateNow()
                }
            }
        }
    }

    /**
     * Publishes this phone's queue and playback to the party, and keeps the screen's own
     * room state in step with it. Used both by a party this phone started and by a party it
     * was handed.
     */
    private fun startTogetherBroadcast(onlineHost: com.shahdullah.nomatune.together.TogetherOnlineHost) {
        val sessionId = onlineHost.sessionId
        togetherBroadcastJob?.cancel()
        togetherBroadcastJob =
            ioScope.launch(SilentHandler) {
                var lastPublished: com.shahdullah.nomatune.together.TogetherRoomState? = null
                var lastPublishedAt = 0L
                while (togetherOnlineHost === onlineHost) {
                    val state = buildTogetherRoomState(sessionId = sessionId, hostId = currentHostId())
                    val now = android.os.SystemClock.elapsedRealtime()
                    val participants = onlineHost.currentParticipants()
                    val changed =
                        lastPublished == null ||
                            now - lastPublishedAt >= togetherIdlePublishIntervalMs ||
                            lastPublished.queueHash != state.queueHash ||
                            lastPublished.currentIndex != state.currentIndex ||
                            lastPublished.isPlaying != state.isPlaying ||
                            lastPublished.repeatMode != state.repeatMode ||
                            lastPublished.shuffleEnabled != state.shuffleEnabled ||
                            lastPublished.participants.map { it.id } != participants.map { it.id } ||
                            lastPublished.lastActorId != state.lastActorId ||
                            // A settings change is a change. Without this an idle party - nothing
                            // playing, nobody joining - never published the new permissions, so a
                            // guest kept the settings the room was created with.
                            lastPublished.settings != state.settings
                    if (changed) {
                        lastPublished = state
                        lastPublishedAt = now
                        onlineHost.broadcastRoomState(state)
                        scope.launch(SilentHandler) {
                            val hosting =
                                togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
                            if (hosting?.sessionId == sessionId) {
                                val currentSettings = onlineHost.currentSettings()
                                togetherSessionState.value =
                                    hosting.copy(
                                        settings = currentSettings,
                                        roomState =
                                            state.copy(
                                                participants = participants,
                                                settings = currentSettings,
                                            ),
                                    )
                            }
                        }
                    }
                    kotlinx.coroutines.delay(togetherPublishIntervalMs)
                }
            }
    }

    fun transferTogetherHostOwnership(participantId: String) {
        val onlineHost = togetherOnlineHost
        if (onlineHost == null) {
            showTogetherNotice(getString(R.string.together_transfer_needs_online), key = "TRANSFER_ONLINE_ONLY")
            return
        }
        ioScope.launch(SilentHandler) { onlineHost.transferHost(participantId) }
    }

    fun approveTogetherParticipant(participantId: String, approved: Boolean) {
        val server = togetherServer
        val onlineHost = togetherOnlineHost
        if (server == null && onlineHost == null) return
        ioScope.launch(SilentHandler) {
            server?.approveParticipant(participantId, approved)
            onlineHost?.approveParticipant(participantId, approved)
            // The row goes the moment the host answers; the relay's answer refreshes the
            // list again from the source, so a missed frame corrects itself.
            _togetherPendingApprovals.value = _togetherPendingApprovals.value.filterNot { it.id == participantId }
        }
    }

    fun kickTogetherParticipant(participantId: String, reason: String? = null) {
        val onlineHost = togetherOnlineHost ?: return
        ioScope.launch(SilentHandler) {
            onlineHost.kickParticipant(participantId, reason)
        }
    }

    fun banTogetherParticipant(participantId: String, reason: String? = null) {
        val onlineHost = togetherOnlineHost ?: return
        ioScope.launch(SilentHandler) {
            onlineHost.banParticipant(participantId, reason)
        }
    }

    fun requestTogetherControl(action: com.shahdullah.nomatune.together.ControlAction) {
        val client =
            togetherClient ?: run {
                showTogetherNotice(getString(R.string.together_connection_lost), key = "TOGETHER_CLIENT_MISSING")
                return
            }
        val state = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined ?: return
        if (state.role !is com.shahdullah.nomatune.together.TogetherRole.Guest) return
        if (!state.roomState.settings.allowGuestsToControlPlayback) {
            Timber.tag("Together").i("control blocked locally (disabled) action=${action::class.java.simpleName}")
            showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_CONTROL_DISABLED_LOCAL")
            return
        }
        val now = android.os.SystemClock.elapsedRealtime()
        val lastAction = togetherLastSentControlAction
        val lastAt = togetherLastSentControlAtElapsedMs
        // Debounce repeats of the same action, but a seek is debounced on a much shorter
        // window: scrubbing lands on several different positions in a row and every one of
        // them has to reach the host.
        val isSeek = action is com.shahdullah.nomatune.together.ControlAction.SeekTo ||
            action is com.shahdullah.nomatune.together.ControlAction.SeekToTrack ||
            action is com.shahdullah.nomatune.together.ControlAction.SeekToIndex
        val debounceMs = if (isSeek) 120L else 350L
        if (lastAction == action && now - lastAt < debounceMs) return
        togetherLastSentControlAction = action
        togetherLastSentControlAtElapsedMs = now

        val timeout = if (togetherIsOnlineSession) 5000L else 2000L
        togetherPendingGuestControl =
            when (action) {
                com.shahdullah.nomatune.together.ControlAction.Play ->
                    TogetherPendingGuestControl(desiredIsPlaying = true, requestedAtElapsedMs = now, expiresAtElapsedMs = now + timeout)
                com.shahdullah.nomatune.together.ControlAction.Pause ->
                    TogetherPendingGuestControl(desiredIsPlaying = false, requestedAtElapsedMs = now, expiresAtElapsedMs = now + timeout)
                is com.shahdullah.nomatune.together.ControlAction.SeekTo ->
                    TogetherPendingGuestControl(
                        desiredPositionMs = action.positionMs.coerceAtLeast(0L),
                        requestedAtElapsedMs = now,
                        expiresAtElapsedMs = now + timeout,
                    )
                is com.shahdullah.nomatune.together.ControlAction.SeekToIndex ->
                    TogetherPendingGuestControl(
                        desiredIndex = action.index.coerceAtLeast(0),
                        desiredPositionMs = action.positionMs.coerceAtLeast(0L),
                        requestedAtElapsedMs = now,
                        expiresAtElapsedMs = now + timeout,
                    )
                is com.shahdullah.nomatune.together.ControlAction.SeekToTrack -> {
                    val trackId = action.trackId.trim().ifBlank { null }
                    // A seek inside the track already playing is a position request, not a
                    // track change; remembering it as a track change made the ack check
                    // compare two identical track ids and never match.
                    val sameTrack = trackId != null && player.currentMetadata?.id?.trim() == trackId
                    TogetherPendingGuestControl(
                        desiredTrackId = if (sameTrack) null else trackId,
                        desiredPositionMs = action.positionMs.coerceAtLeast(0L),
                        requestedAtElapsedMs = now,
                        expiresAtElapsedMs = now + timeout,
                    )
                }
                else -> togetherPendingGuestControl
            }
        client.requestControl(state.sessionId, action)
    }

    fun requestTogetherAddTrack(
        track: com.shahdullah.nomatune.together.TogetherTrack,
        mode: com.shahdullah.nomatune.together.AddTrackMode,
    ) {
        val client = togetherClient ?: return
        val state = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined ?: return
        if (state.role !is com.shahdullah.nomatune.together.TogetherRole.Guest) return
        if (!state.roomState.settings.allowGuestsToAddTracks) {
            Timber.tag("Together").i("add blocked locally (disabled) mode=$mode trackId=${track.id}")
            showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_ADD_DISABLED_LOCAL")
            return
        }
        client.requestAddTrack(state.sessionId, track, mode)
    }

    private suspend fun handleTogetherHostEvent(
        event: com.shahdullah.nomatune.together.TogetherServerEvent,
        currentSettings: suspend () -> com.shahdullah.nomatune.together.TogetherRoomSettings,
    ) {
        when (event) {
            is com.shahdullah.nomatune.together.TogetherServerEvent.ControlRequested -> {
                val settings = currentSettings()
                if (!settings.allowGuestsToControlPlayback) return
                withGuestActor(event.request.participantId, event.request.participantName) {
                    applyHostControl(event.request.action)
                    // Publish straight away instead of waiting for the next tick, so the
                    // exchange takes milliseconds rather than up to a second.
                    publishTogetherRoomStateNow()
                }
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.AddTrackRequested -> {
                val settings = currentSettings()
                if (!settings.allowGuestsToAddTracks) return
                withGuestActor(event.request.participantId, event.request.participantName) {
                    applyHostAddTrack(event.request.track, event.request.mode)
                    publishTogetherRoomStateNow()
                }
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.ParticipantJoined -> {
                rememberTogetherParticipant(event.participant)
                rememberTogetherParticipants(event.participants)
                publishTogetherRoomStateNow()
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.RosterUpdated -> {
                // The relay corrected the roster after someone left. Republish so the party
                // size, the participant list and every guest's view drop with the leave
                // instead of waiting for playback to be touched.
                publishTogetherRoomStateNow()
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.ParticipantLeft -> {
                // Publish as soon as the leave is announced instead of waiting for the roster
                // summary. The activity log is built by diffing published states, so with this
                // publish missing a guest who left on his own produced no "left the room" line
                // at all, and the host kept showing him as connected.
                publishTogetherRoomStateNow()
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.OwnParticipantId -> {
                // The relay reuses the id this device had before, so remembering it stops the
                // device from being listed twice under an old id.
                togetherSelfParticipantId = event.participantId
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.HostTransferred -> {
                // Only a phone that was hosting hands anything over. Everyone else hears the
                // same notice on their guest connection and must ignore it: acting on it here
                // dropped a guest out of its own party.
                if (togetherSessionState.value !is com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline) {
                    return
                }
                // This device handed the party over and now comes back as an ordinary guest.
                //
                // It cannot keep the socket it has: on this relay a transfer gives the new host
                // a private key and leaves the old host's socket with no guest client behind
                // it, so nothing this phone sends would be accepted - which is exactly the
                // "connection to the party dropped" that appeared when it pressed play.
                val hosting =
                    togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
                val selfId = togetherSelfParticipantId
                val sessionId = hosting?.sessionId
                // Read before anything is torn down: a rejoin with no name is a different
                // device to the relay, which then lets it in as "Guest" instead of recognising
                // the phone that was already here.
                val displayName =
                    togetherSelfDisplayName
                        ?.trim()
                        ?.takeIf { it.isNotBlank() }
                        ?: selfId?.let { id -> togetherRoster[id]?.trim()?.takeIf { it.isNotBlank() } }
                        ?: android.os.Build.MODEL?.trim()?.takeIf { it.isNotBlank() }
                        ?: getString(R.string.together_role_guest)
                val rejoinCode = hosting?.code
                togetherBroadcastJob?.cancel()
                togetherBroadcastJob = null
                if (sessionId != null) {
                    togetherSessionState.value =
                        com.shahdullah.nomatune.together.TogetherSessionState.Joined(
                            role = com.shahdullah.nomatune.together.TogetherRole.Guest,
                            sessionId = sessionId,
                            selfParticipantId = selfId.orEmpty(),
                            roomState =
                                hosting?.roomState?.copy(
                                    hostId = event.hostId,
                                    participants =
                                        hosting.roomState.participants.map { participant ->
                                            participant.copy(isHost = participant.id == event.hostId)
                                        },
                                ) ?: com.shahdullah.nomatune.together.TogetherRoomState(
                                    sessionId = sessionId,
                                    hostId = event.hostId,
                                    settings = hosting?.settings
                                        ?: com.shahdullah.nomatune.together.TogetherRoomSettings(),
                                ),
                        )
                }
                showTogetherNotice(getString(R.string.together_host_changed), key = "HOST_CHANGED")
                if (rejoinCode != null) {
                    ioScope.launch(SilentHandler) {
                        // Let the notice land and the new host publish once first.
                        kotlinx.coroutines.delay(500)
                        joinTogetherOnline(code = rejoinCode, displayName = displayName)
                    }
                }
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.SettingsUpdated -> {
                // The relay applied the new party size; keep the screen in step with it.
                val hosting =
                    togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
                if (hosting != null) {
                    togetherSessionState.value =
                        hosting.copy(
                            settings = event.settings,
                            roomState =
                                hosting.roomState?.copy(
                                    settings = event.settings,
                                    maxMembers = event.maxMembers,
                                ) ?: hosting.roomState,
                        )
                }
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.JoinRequested -> {
                rememberTogetherParticipant(event.participant)
            }

            is com.shahdullah.nomatune.together.TogetherServerEvent.Error -> {
                // A phone that has already left, or was refused, is not having a connection
                // problem. Letting one through here put a red error on the way out of a party
                // the user had just left - and, worse, the teardown below is what closed a
                // brand-new guest connection the moment it was opened.
                if (togetherLeavingOnPurpose || togetherWasRemoved) return
                val current = togetherSessionState.value
                if (current is com.shahdullah.nomatune.together.TogetherSessionState.Idle) return
                // A host whose socket dropped is not a party that ended: the room is still on
                // the relay and this phone still owns it. Tearing the party down here is what
                // threw a phone out the moment its connection blinked - and after a transfer
                // it is what the phone that lost the party did, which the other phone showed
                // as "connection to the party dropped".
                val hosting = current as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
                // A phone that is only a guest in the party must not open a host socket
                // again: after a transfer it is no longer the host, and a guest connection
                // that keeps being "recovered" as a host is how the room filled with
                // connections for devices that had already left.
                if (hosting != null && togetherOnlineHost != null && !togetherWasRemoved) {
                    reconnectOnlineHostSoon()
                    return
                }
                togetherSessionState.value =
                    com.shahdullah.nomatune.together.TogetherSessionState.Error(
                        message = event.message,
                        recoverable = true,
                    )
                ioScope.launch(SilentHandler) { stopTogetherInternal() }
            }

            else -> Unit
        }
    }

    /**
     * Runs [block] with the requesting guest recorded as the actor, so the room state the
     * host publishes names the guest instead of the host. Cleared afterwards so the host's
     * own playback is credited to the host again.
     */
    private suspend fun withGuestActor(
        participantId: String,
        participantName: String? = null,
        block: suspend () -> Unit,
    ) {
        val name =
            participantName?.takeIf { it.isNotBlank() }
                ?: togetherRoster[participantId]
                ?: (togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline)
                    ?.roomState
                    ?.participants
                    ?.firstOrNull { it.id == participantId }
                    ?.name
                ?: participantId
        togetherRoster[participantId] = name
        togetherPendingActor = participantId to name
        togetherLastActor = participantId to name
        togetherLastActorUntilElapsedMs = android.os.SystemClock.elapsedRealtime() + 4_000L
        try {
            block()
        } finally {
            togetherPendingActor = null
        }
    }

    private suspend fun applyHostControl(action: com.shahdullah.nomatune.together.ControlAction) {
        withContext(Dispatchers.Main) {
            when (action) {
                com.shahdullah.nomatune.together.ControlAction.Play -> {
                    if (!player.playWhenReady) {
                        player.prepare()
                        player.playWhenReady = true
                    }
                }

                com.shahdullah.nomatune.together.ControlAction.Pause -> {
                    if (player.playWhenReady) {
                        player.playWhenReady = false
                    }
                }

                is com.shahdullah.nomatune.together.ControlAction.SeekTo -> {
                    player.seekTo(action.positionMs.coerceAtLeast(0L))
                    player.prepare()
                }

                com.shahdullah.nomatune.together.ControlAction.SkipNext -> {
                    if (player.hasNextMediaItem()) {
                        player.seekToNext()
                        player.prepare()
                        player.playWhenReady = true
                    }
                }

                com.shahdullah.nomatune.together.ControlAction.SkipPrevious -> {
                    if (player.hasPreviousMediaItem()) {
                        player.seekToPrevious()
                        player.prepare()
                        player.playWhenReady = true
                    }
                }

                is com.shahdullah.nomatune.together.ControlAction.SeekToTrack -> {
                    val trackId = action.trackId.trim()
                    if (trackId.isNotBlank()) {
                        val idx =
                            player.mediaItems.indexOfFirst {
                                val metaId = it.metadata?.id
                                it.mediaId == trackId || metaId == trackId
                            }
                        if (idx >= 0 && idx < player.mediaItemCount) {
                            // Seek within the current item rather than restarting it: a
                            // full seekTo(index, position) on the same item can leave the
                            // player in a buffering state if the exact token is gone, which
                            // is what made a guest scrub look like a stuck loader.
                            player.seekTo(idx, action.positionMs.coerceAtLeast(0L))
                            if (player.playbackState == Player.STATE_IDLE) player.prepare()
                        }
                    }
                }

                is com.shahdullah.nomatune.together.ControlAction.SeekToIndex -> {
                    val idx = action.index.coerceAtLeast(0)
                    if (idx < player.mediaItemCount) {
                        player.seekTo(idx, action.positionMs.coerceAtLeast(0L))
                        player.prepare()
                    }
                }

                is com.shahdullah.nomatune.together.ControlAction.SetRepeatMode -> {
                    if (player.repeatMode != action.repeatMode) {
                        player.repeatMode = action.repeatMode
                    }
                }

                is com.shahdullah.nomatune.together.ControlAction.SetShuffleEnabled -> {
                    if (player.shuffleModeEnabled != action.shuffleEnabled) {
                        player.shuffleModeEnabled = action.shuffleEnabled
                    }
                }
            }
        }
    }

    private suspend fun applyHostAddTrack(
        track: com.shahdullah.nomatune.together.TogetherTrack,
        mode: com.shahdullah.nomatune.together.AddTrackMode,
    ) {
        val mediaItem = track.toMediaMetadata().toMediaItem()
        withContext(Dispatchers.Main) {
            when (mode) {
                com.shahdullah.nomatune.together.AddTrackMode.PLAY_NEXT -> playNext(listOf(mediaItem))
                com.shahdullah.nomatune.together.AddTrackMode.ADD_TO_QUEUE -> addToQueue(listOf(mediaItem))
            }
        }
    }

    /** The actor of the change being published, if it happened a moment ago. */
    private fun stickyActor(): Pair<String, String>? {
        val actor = togetherLastActor ?: return null
        val now = android.os.SystemClock.elapsedRealtime()
        if (now > togetherLastActorUntilElapsedMs) {
            togetherLastActor = null
            return null
        }
        return actor
    }

    /** Records a participant's name so any device can credit their actions. */
    private fun rememberTogetherParticipant(participant: com.shahdullah.nomatune.together.TogetherParticipant) {
        if (participant.id.isBlank() || participant.name.isBlank()) return
        togetherRoster[participant.id] = participant.name
        val index = togetherGuestBook.indexOfFirst { it.id == participant.id }
        if (index >= 0) {
            // The relay's word is final, in both directions.
            //
            // This used to refuse to ever downgrade a row, which is what brought a departed
            // guest back: the relay said he was gone, this kept him connected, and the host
            // phone published its own stale idea of the room back to everyone - the "left the
            // room" line appearing, the name vanishing for a second, and then the very same
            // guest sitting in the list again with the music still playing for him. A row is
            // only worth keeping because the log has to name people after they leave; that
            // does not require pretending they are still here.
            togetherGuestBook[index] = participant
        } else {
            togetherGuestBook += participant
        }
    }

    /** Records a batch of participants reported by the relay. */
    private fun rememberTogetherParticipants(participants: List<com.shahdullah.nomatune.together.TogetherParticipant>) {
        participants.forEach { rememberTogetherParticipant(it) }
    }

    /**
     * The rows worth putting in a published state.
     *
     * A published state is a snapshot this phone sends to everyone, and the relay hands it on
     * to any phone that joins or takes the party over. Anything in it that is not really a
     * phone in the party becomes a party member on somebody else's screen - which is how a
     * party of two showed "3 connected" on the phone that had just given the party away: the
     * demoted phone's list was still growing from its own memory while it republished.
     *
     * So: never a row for a phone that has left, never the placeholder id this app uses for
     * its own seat in a party it started, and never a row with no name to show.
     */
    private fun togetherLiveParty(
        participants: List<com.shahdullah.nomatune.together.TogetherParticipant>,
    ): List<com.shahdullah.nomatune.together.TogetherParticipant> =
        participants.filter { participant ->
            participant.id.isNotBlank() &&
                (participant.isConnected || participant.isPending) &&
                participant.id != togetherHostId
        }

    /**
     * Publishes the current room state immediately instead of waiting for the next tick.
     * Used right after applying a guest request so the round trip is a few milliseconds.
     */
    private fun publishTogetherRoomStateNow() {
        val onlineHost = togetherOnlineHost ?: return
        val hosting =
            togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline
                ?: return
        ioScope.launch(SilentHandler) {
            if (togetherOnlineHost !== onlineHost) return@launch
            // The seat is this phone's own participant id, not the placeholder a party this
            // phone started uses. A phone that was handed the party used to publish the
            // placeholder as hostId while every roster it received had its real id, so the
            // count and the rows disagreed and the new host showed only itself.
            val state = buildTogetherRoomState(sessionId = hosting.sessionId, hostId = currentHostId())
            onlineHost.broadcastRoomState(state)
            val currentSettings = onlineHost.currentSettings()
            togetherSessionState.value =
                hosting.copy(
                    settings = currentSettings,
                    roomState =
                        state.copy(
                            participants = onlineHost.currentParticipants(),
                            settings = currentSettings,
                            lastActorId = state.lastActorId,
                            lastActorName = state.lastActorName,
                        ),
                )
        }
    }

    /**
     * This phone's own place in the party, as every frame about it should name it.
     *
     * A party this phone started is published under the placeholder id the older host code
     * used, and the relay maps that to the real one. A party this phone was *handed* has no
     * such mapping: the relay seated it under the id it was welcomed with. Publishing the
     * placeholder there named a host that no roster contained, which is why the promoted
     * phone counted one phone - itself - while the phone it took over from counted two.
     */
    private fun currentHostId(): String =
        togetherSelfParticipantId?.trim()?.takeIf { it.isNotBlank() } ?: togetherHostId

    /**
     * Publishes the room state with the roster attached, so every device can resolve the
     * actor id in the last published state to a name.
     */
    private suspend fun buildTogetherRoomState(
        sessionId: String,
        hostId: String,
    ): com.shahdullah.nomatune.together.TogetherRoomState {
        return withContext(Dispatchers.Main) {
            val tracks =
                player.mediaItems.mapNotNull { it.metadata }.map { meta ->
                    com.shahdullah.nomatune.together.TogetherTrack(
                        id = meta.id,
                        title = meta.title,
                        artists = meta.artists.map { it.name },
                        durationSec = meta.duration,
                        thumbnailUrl = meta.thumbnailUrl,
                    )
                }

            val queueHash = com.shahdullah.nomatune.utils.md5(tracks.joinToString(separator = "|") { it.id })

            com.shahdullah.nomatune.together.TogetherRoomState(
                sessionId = sessionId,
                hostId = hostId,
                settings = com.shahdullah.nomatune.together.TogetherRoomSettings(),
                // Everyone in the party, plus the names this phone remembers so the log can
                // still credit somebody who has left - as rows marked gone, never as members.
                //
                // Only real people: a row for a phone that has left, a row with no name, or
                // the placeholder id this app uses for its own seat in a party it started is
                // not a person, and publishing one puts a stranger in everybody's party list.
                participants =
                    (togetherLiveParty(
                        togetherOnlineHost?.currentParticipants().orEmpty() +
                            togetherServer?.currentParticipants().orEmpty() +
                            togetherGuestBook,
                    ) +
                        togetherRoster
                            .filterKeys { id -> id.isNotBlank() && id != togetherHostId }
                            .map { (id, name) ->
                                com.shahdullah.nomatune.together.TogetherParticipant(
                                    id = id,
                                    name = name,
                                    isHost = id == hostId,
                                    isConnected = false,
                                )
                            })
                        .distinctBy { it.id },
                queue = tracks,
                queueHash = queueHash,
                currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
                isPlaying = player.playWhenReady && player.playbackState != Player.STATE_ENDED,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                repeatMode = player.repeatMode,
                shuffleEnabled = player.shuffleModeEnabled,
                sentAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                // The offset between the relay's clock and this phone's, so a guest can
                // read our stamp instead of guessing at it. A guest that guesses starts
                // songs late; this is what fixes the one-to-three second lag.
                clockOffsetMs = togetherOnlineHost?.clockOffsetMs() ?: togetherClock?.snapshot()?.estimatedOffsetMs ?: 0L,
                // Names the guest whose request produced this state, so the log on every
                // device credits the person who acted rather than the host.
                //
                // The name is resolved through this phone's own roster rather than copied from
                // the state: a host that was just handed the party sends the actor's id while
                // its own name table is still rebuilding, and the log then credited the change
                // to a bare id ("c0dd22 changed the song"). The id is enough - every phone has
                // been told every name.
                lastActorId = togetherPendingActor?.first ?: stickyActor()?.first,
                lastActorName =
                    (togetherPendingActor?.first ?: stickyActor()?.first)
                        ?.let { id -> togetherDeviceLabel(id).takeIf { it.isNotBlank() } }
                        ?: (togetherPendingActor?.second ?: stickyActor()?.second),
            )
        }
    }

    private suspend fun applyRemoteRoomState(
        state: com.shahdullah.nomatune.together.TogetherRoomState,
        // Permissions are not a thing to skip: they are applied even when the queue and position
        // part of this frame is rejected as stale, and `force` lets a caller that knows it has
        // diverged (a guest that advanced itself) apply the whole frame regardless.
        force: Boolean = false,
    ) {
        val pid = togetherSelfParticipantId ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        applyRemoteRoomSettings(state.settings)

        // The state carries the room's roster; keep the names so actions can be credited.
        rememberTogetherParticipants(state.participants)
        state.lastActorName?.let { name ->
            state.lastActorId?.takeIf { it.isNotBlank() }?.let { id -> togetherRoster[id] = name }
        }

        val pending = togetherPendingGuestControl
        if (pending != null) {
            val currentTrackId = state.queue.getOrNull(state.currentIndex.coerceAtLeast(0))?.id
            val sameTrackSeek = pending.desiredTrackId != null && pending.desiredTrackId == currentTrackId
            val mismatch =
                (pending.desiredIsPlaying != null && state.isPlaying != pending.desiredIsPlaying) ||
                    (pending.desiredIndex != null && state.currentIndex != pending.desiredIndex) ||
                    (pending.desiredTrackId != null && !sameTrackSeek)

            // Any state the host published after our request counts as its answer. Judging the
            // answer by comparing field values could never succeed for a seek, because a seek
            // changes no field the guest can check, so the guest kept being told "mismatch",
            // threw its own seek away and snapped back to the host's old position.
            val answered = state.sentAtElapsedRealtimeMs > pending.requestedAtElapsedMs
            if (answered) {
                togetherPendingGuestControl = null
                togetherAwaitingActorEcho.set(true)
            } else if (now >= pending.expiresAtElapsedMs) {
                if ((pending.desiredIndex != null || pending.desiredTrackId != null) &&
                    now - pending.requestedAtElapsedMs >= 1200L &&
                    mismatch
                ) {
                    showTogetherNotice(getString(R.string.together_song_change_failed), key = "GUEST_SEEK_TIMEOUT")
                }
                togetherPendingGuestControl = null
            }
            // NOTE: there used to be a `return` here for the mismatch case, which threw the
            // whole frame away while a request was outstanding. That is what made a guest's skip
            // take two or three presses: the first press sent the request, then every frame the
            // host published before answering was discarded, so the guest stopped maintaining
            // its queue and stayed on the old song until the request timed out. The frame is now
            // always applied; the pending request only decides whether the host has answered.
            //
            // A frame that predates the request describes the party BEFORE the guest acted, so
            // applying it drags the guest back to where it just came from - the visible "my seek
            // jumped back, so I pressed again" loop. Those frames are skipped. The only thing
            // that needs waiting for here is a frame the host publishes after the request, and
            // that is a fraction of a second away because the host republishes on control.
            if (!answered) return
        }

        val lastSentAt = togetherLastAppliedRoomStateSentAtElapsedMs
        val sentAt = state.sentAtElapsedRealtimeMs
        // Only the same publisher can be compared with itself: the stamp is that phone's
        // uptime. A state from a different publisher - a phone that has just been handed the
        // party - is never "older", it is simply on another clock, so the whole queue and
        // position are taken from it.
        val publisherChanged =
            togetherLastAppliedRoomStateHostId != null && togetherLastAppliedRoomStateHostId != state.hostId
        if (publisherChanged) {
            // Nothing about the previous publisher carries over: not its queue hash, not its
            // clock. Starting from a clean slate is what makes this phone follow the party
            // again instead of waiting for a stamp it will never see.
            togetherLastAppliedQueueHash = null
            togetherLastAppliedRoomStateSentAtElapsedMs = 0L
        } else if (!force && sentAt > 0L && lastSentAt > 0L && sentAt <= lastSentAt) {
            return
        }
        togetherLastAppliedRoomStateHostId = state.hostId

        // How long ago the host produced this state, measured rather than assumed.
        //
        // The host stamps the state with its own uptime and says how far the relay's clock
        // is from it. Putting our clock on the same timeline gives the real age of the
        // state, so a guest can place the song where the host is *now* instead of where it
        // was a second or two ago. The old code used a flat 300 ms on an online party,
        // which is why a guest stayed behind by however much the round trip really was.
        // Put both phones on the relay's clock. serverNow = my uptime + (relay - me);
        // the host stamped the state with ITS uptime + (relay - host). The old code threw the
        // guest's own offset away whenever the host's was known, so it subtracted an uptime
        // from an epoch time, always got a negative age, clamped it to 0 and never compensated.
        val guestOffset = togetherClock?.snapshot()?.estimatedOffsetMs ?: 0L
        val clocksKnown = state.clockOffsetMs != 0L && guestOffset != 0L && sentAt > 0L
        val measuredAge =
            if (clocksKnown) {
                ((now + guestOffset) - (sentAt + state.clockOffsetMs)).coerceIn(0L, 5_000L)
            } else if (togetherIsOnlineSession) {
                350L // no clock sync yet: the old flat guess, only until the first pongs arrive
            } else {
                0L
            }
        // measuredAge is already the full host-to-here age. It used to be halved.
        val estimatedOnlineLatency = measuredAge
        // While rendering catches up after our own request, the transitions the player emits
        // must not be forwarded back to the host as new guest actions: that loop is what left
        // the guest jittering and the log filling with repeated entries.
        if (togetherAwaitingActorEcho.get()) {
            togetherSuppressEchoUntilElapsedMs =
                maxOf(togetherSuppressEchoUntilElapsedMs, android.os.SystemClock.elapsedRealtime() + 1200L)
        }

        val delta = estimatedOnlineLatency
        val targetPos =
            if (state.isPlaying) (state.positionMs + delta).coerceAtLeast(0L) else state.positionMs.coerceAtLeast(0L)

        withContext(Dispatchers.Main) {
            togetherApplyingRemote = true
            togetherSuppressEchoUntilElapsedMs = android.os.SystemClock.elapsedRealtime() + 450L
            try {
                val desiredItems = state.queue.map { it.toMediaMetadata().toMediaItem() }
                val desiredIds = state.queue.map { it.id }
                val desiredHash = state.queueHash
                // A queue that arrives while this phone is still holding its own is not a
                // reason to throw the player away: rebuilding it is what left one phone with
                // the full queue and the other showing "0 in queue" after a transfer, because
                // the losing rebuild dropped the items and the next state looked "already
                // applied". Compare the set of tracks, not just the hash string, and let a
                // single-track difference be handled as a reorder instead.
                val localIds = player.mediaItems.mapNotNull { it.metadata?.id ?: it.mediaId }.filter { it.isNotBlank() }
                val localHash = if (localIds.isEmpty()) "" else com.shahdullah.nomatune.utils.md5(localIds.joinToString(separator = "|"))
                // Same tracks in the same order is the same queue, whatever hash the host
                // computed for it: the hash is over ids, and a re-publish can carry the same
                // ids with a blank hash while the player is being rebuilt.
                val sameTracks = desiredIds.isNotEmpty() && desiredIds == localIds
                // Only the song that is actually playing decides whether this phone has to
                // rebuild. The old test also fired on a queue that merely differed behind or
                // ahead of the current row - a duplicate id, one extra row, a re-publish with a
                // blank hash - and every rebuild calls prepare(), which is the spinner. A guest
                // holding the right song must never be restarted because the rows around it
                // moved.
                val desiredCurrentId = desiredIds.getOrNull(state.currentIndex.coerceAtLeast(0))
                val localCurrentId =
                    player.currentMediaItem?.metadata?.id ?: player.currentMediaItem?.mediaId
                val wrongSongPlaying =
                    desiredCurrentId != null &&
                        localCurrentId != null &&
                        desiredCurrentId != localCurrentId
                val missingQueue =
                    player.mediaItemCount == 0 && desiredItems.isNotEmpty()
                val needsRebuild =
                    desiredItems.isNotEmpty() &&
                        !sameTracks &&
                        (wrongSongPlaying || missingQueue)

                if (desiredItems.isNotEmpty() && needsRebuild) {
                    togetherLastAppliedQueueHash = desiredHash.ifBlank { localHash }
                    val startIndex = state.currentIndex.coerceIn(0, desiredItems.lastIndex)
                    suppressAutoPlayback = false
                    currentQueue =
                        com.shahdullah.nomatune.playback.queues.ListQueue(
                            title = getString(R.string.music_player),
                            items = desiredItems,
                            startIndex = startIndex,
                            position = targetPos,
                        )
                    queueTitle = null
                    // Rebuilding may land on the song this phone is already playing. Taking the
                    // player down and preparing it again in that case throws away a buffer that
                    // was already full and shows a spinner for as long as the source takes to
                    // come back - which is the "loads ten seconds and never moves" report. The
                    // queue is still replaced, but the playing item is left alone.
                    player.setMediaItems(desiredItems, startIndex, targetPos)
                    player.prepare()
                    player.repeatMode = state.repeatMode
                    player.shuffleModeEnabled = state.shuffleEnabled
                    player.playWhenReady = state.isPlaying
                    togetherLastRemoteAppliedIndex = startIndex
                } else {
                    // The player holds the same list as the host's, so the Queue sheet on this
                    // phone shows the whole party queue and not just the few tracks the party
                    // card previews. This is the case a listener sat in after a transfer: same
                    // current song, but the rows behind it came from its own old queue.
                    val index = state.currentIndex.coerceAtLeast(0)
                    val indexChanged = player.mediaItemCount > 0 && index != player.currentMediaItemIndex
                    // Only play/pause belongs here.
                    //
                    // This test also compared the player's repeat and shuffle modes against the
                    // party's. Once the player was pinned to REPEAT_MODE_ONE that comparison was
                    // true on every frame, so `stateChanged` was permanently true and the branch
                    // below - the only place this phone's position is corrected - never ran
                    // again. Play/pause kept working because it lives in this branch; the clock
                    // simply stopped following the host, which is the 2:10-versus-2:36 report.
                    val stateChanged = player.playWhenReady != state.isPlaying

                    if (indexChanged) {
                        // A seek within the queue this phone already holds needs no prepare:
                        // preparing again makes the player fetch the source from the start of
                        // the window, which is the spinner the guest sat in while the song was
                        // audible underneath.
                        player.seekTo(index.coerceAtMost(player.mediaItemCount - 1), targetPos)
                        player.playWhenReady = state.isPlaying
                        // The seek above already landed targetPos, but a track change is also
                        // the moment to clear the drift cooldown: the next frame should be allowed
                        // to correct at once rather than waiting out the three-second window.
                        togetherLastDriftCorrectionAtElapsedMs = 0L
                    } else if (stateChanged) {
                        if (player.repeatMode != state.repeatMode) player.repeatMode = state.repeatMode
                        if (player.shuffleModeEnabled != state.shuffleEnabled) player.shuffleModeEnabled = state.shuffleEnabled
                        if (player.playWhenReady != state.isPlaying) {
                            player.playWhenReady = state.isPlaying
                        }
                    } else {
                        if (player.repeatMode != state.repeatMode) player.repeatMode = state.repeatMode
                        if (player.shuffleModeEnabled != state.shuffleEnabled) player.shuffleModeEnabled = state.shuffleEnabled
                        val drift = kotlin.math.abs(player.currentPosition - targetPos)
                        // Correct drift this much before seeking, and never more often than the
                        // cooldown below.
                        //
                        // Every correction used to be "seek and prepare". On a guest that is
                        // buffering - which is exactly when drift grows - preparing again throws
                        // away the buffer it had just filled, so the next state arrived with more
                        // drift and asked for another prepare. That is the loading spinner that
                        // never went away while the song could be heard underneath.
                        val nowElapsed = android.os.SystemClock.elapsedRealtime()
                        // A guest that fell far behind - 27 seconds behind in one report - could
                        // never climb back: every correction was rate-limited to one per three
                        // seconds whether it was 2 seconds off or 30, so the gap only ever closed
                        // by however far the host advanced in between.
                        //
                        // A small gap waits for the cooldown so ordinary latency is not chased.
                        // A large one is corrected immediately, every time, until it is closed.
                        // A tiny gap still waits out the cooldown so ordinary latency is not
                        // chased. Anything worth calling a jump is corrected at once, every time:
                        // the old three-second gate applied to a two-second gap and a
                        // thirty-second one alike, so a scrub that landed awkwardly sat wrong for
                        // seconds before anything looked at it again.
                        val badlyBehind = drift > FarBehindThresholdMs
                        val worthCorrectingNow = drift > 2_000L
                        val mayCorrect =
                            badlyBehind ||
                                worthCorrectingNow ||
                                nowElapsed - togetherLastDriftCorrectionAtElapsedMs > 3_000L
                        val threshold = if (state.isPlaying) 1_500L else 400L
                        // Never seek while the player has nothing buffered: repositioning a
                        // buffering player restarts the fetch, which is how a guest that was
                        // merely late turned into a guest that never started. Let it finish
                        // loading first; the next frame will place it.
                        // Only a player that is actively fetching loses something by being
                        // repositioned. A paused player holds its buffer and can be moved for
                        // free, which is the case that matters here: a party sitting paused and
                        // drifting apart.
                        val stillLoading =
                            state.isPlaying &&
                                (
                                    player.playbackState == Player.STATE_BUFFERING ||
                                        player.playbackState == Player.STATE_IDLE
                                )
                        if (drift > threshold && mayCorrect && !needsRebuild && !stillLoading) {
                            togetherLastDriftCorrectionAtElapsedMs = nowElapsed
                            player.seekTo(targetPos)
                        }
                    }
                    // Restarting a player that fell idle is left to the branch that already
                    // handles it. Forcing playWhenReady from here fought the party's own pause:
                    // the phone would be told to play a frame after being told to pause, and the
                    // player ended up spinning with nothing to play.
                    togetherLastRemoteAppliedIndex = index

                    // A queue that arrived only partly the first time - the host had not finished
                    // publishing it - leaves this phone holding fewer rows than the party. Adding
                    // the tail keeps the playing item where it is and does not restart playback.
                    if (player.mediaItemCount < desiredItems.size) {
                        // Queue ids repeat; compare the party queue in order against the rows
                        // the player has, and add the ones after its last row.
                        // Append from the end of what this phone already holds, not from the
                        // last id that was missing. Ids repeat in a party queue, so indexOfLast
                        // pointed at a row near the end and everything between the player's real
                        // length and that row was skipped - the guest ended up with a queue whose
                        // current item sat at an index the party had never given it. Appending in
                        // order keeps the playing item where it is.
                        val have = player.mediaItems.mapNotNull { it.metadata?.id ?: it.mediaId }
                        desiredItems.drop(have.size.coerceAtMost(desiredItems.size)).forEach { item ->
                            player.addMediaItem(item)
                        }
                    }
                }
                togetherLastRemoteAppliedPlayWhenReady = state.isPlaying
                togetherLastAppliedRoomStateSentAtElapsedMs = sentAt

                togetherSessionState.value =
                    com.shahdullah.nomatune.together.TogetherSessionState.Joined(
                        role = com.shahdullah.nomatune.together.TogetherRole.Guest,
                        sessionId = state.sessionId,
                        selfParticipantId = pid,
                        roomState = state,
                    )
            } finally {
                togetherApplyingRemote = false
                if (togetherAwaitingActorEcho.get()) {
                    scope.launch(SilentHandler) {
                        kotlinx.coroutines.delay(1500)
                        togetherAwaitingActorEcho.set(false)
                    }
                }
            }
        }
    }

    /**
     * True for connection failures a phone causes without meaning to: a socket aborted by
     * the system, a network change, a heartbeat that timed out. These reconnect quietly;
     * only real failures end the session.
     */
    /**
     * Applies the room's permissions to whatever guest state this phone is holding.
     *
     * The toggle the host flips is the whole feature, and it used to reach a guest only if the
     * frame carrying it also survived the queue/position staleness check. A guest on the wrong
     * song therefore also held the wrong permissions, which is why the switch looked like it did
     * nothing. Permissions are applied on every frame, before anything else is judged.
     */
    /**
     * How far behind the party a guest has to be before its position is corrected on every
     * frame instead of once every few seconds. Roughly five seconds is the point at which a
     * listener notices they are on the wrong part of the song.
     */
    private val FarBehindThresholdMs = 5_000L

    private fun applyRemoteRoomSettings(settings: com.shahdullah.nomatune.together.TogetherRoomSettings) {
        val joined =
            togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
                ?: return
        if (joined.role !is com.shahdullah.nomatune.together.TogetherRole.Guest) return
        if (joined.roomState.settings == settings) return
        togetherSessionState.value =
            joined.copy(roomState = joined.roomState.copy(settings = settings))
    }

    private fun isRecoverableTogetherDrop(t: Throwable?): Boolean {
        if (t == null) return false
        val text =
            generateSequence(t) { it.cause }
                .joinToString(" ") { "${it::class.java.simpleName} ${it.message.orEmpty()}" }
                .lowercase()
        // A cancellation is the app closing the socket on purpose, not a drop. Anything that
        // merely mentions cancellation - "Software caused connection abort" arrives wrapped
        // in a coroutine that is already cancelling - is still a drop.
        if (t is kotlinx.coroutines.CancellationException) return false
        val root = generateSequence(t) { it.cause }.lastOrNull()
        if (root is kotlinx.coroutines.CancellationException) return false
        return listOf(
            "software caused connection abort",
            "connection reset",
            "socketexception",
            "connection abort",
            "broken pipe",
            "eof",
            "timeout",
            "timed out",
            "closed",
        ).any { text.contains(it) }
    }

    /**
     * The party code this phone joined with. A phone promoted to host needs it to show the
     * code again; the relay does not send it back on transfer.
     */
    private var togetherOnlineCode: String? = null
    /** The name this phone shows to the party, reused if it is promoted to host. */
    private var togetherSelfDisplayName: String? = null
    /**
     * The name to show for a device in the activity log.
     *
     * The relay names a phone from the hello it receives, and a phone that joins without
     * typing a name - or whose hello arrives before the screen's name does - ends up known by
     * the relay as "Guest". The log then credited actions to nobody, which is what the empty
     * icon before "resumed playback" was. Falls back to what this phone knows: the roster, the
     * display name it signed in with, and finally the id itself, so a row always says who.
     */
    private fun togetherDeviceLabel(participantId: String?): String {
        val id = participantId?.trim().orEmpty()
        if (id.isBlank()) return getString(R.string.together_role_guest)
        togetherRoster[id]?.trim()?.takeIf { it.isNotBlank() && !it.equals("guest", ignoreCase = true) }?.let { return it }
        val self = togetherSelfDisplayName?.trim().orEmpty()
        if (id == togetherSelfParticipantId && self.isNotBlank()) return self
        togetherRoster[id]?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
        // A short id still names the phone: two phones with no name are told apart by it.
        return id.take(6)
    }
    /** The relay base URL the online session was resolved from. */
    private var togetherOnlineBaseUrl: String? = null
    /** Socket address and key a listener uses when it has to reconnect. */
    private var togetherGuestRejoinWanted: Pair<String, String>? = null
    /** Socket address and key a host uses when it has to reconnect. */
    private var togetherHostRejoinWanted: Pair<String, String>? = null
    /**
     * True while this phone is closing its old socket on purpose because it just became the
     * host. That close is not a drop, and treating it as one made the phone reconnect with
     * the listener key the relay had already replaced - answered with 403 Forbidden, which
     * took both phones out of the party.
     */
    private var togetherIgnoreOwnDisconnect = false

    /**
     * True from the moment this phone starts leaving until it is out.
     *
     * A close this app asked for is not a failure, and the teardown that follows a reported
     * failure is what used to kill the next connection as it was being made.
     */
    @Volatile
    private var togetherLeavingOnPurpose: Boolean = false

    /** How many times the host socket has been reopened after a drop, reset when it is back. */
    private var togetherHostReconnectAttempts: Int = 0
    private var togetherRejoin: (suspend () -> Unit)? = null
    private var togetherReconnectAttempts: Int = 0

    /**
     * True once the relay has said this phone was kicked or banned.
     *
     * A removed guest has no way back in: the relay refuses the handshake. Reopening anyway
     * made him flicker into the host's party list as "connected" a second after the kick,
     * and the failure that came with the close replaced the host's wording on screen.
     * Cleared when a party is joined and when one is left.
     */
    private var togetherWasRemoved: Boolean = false

    /**
     * Guests waiting for this phone's approval.
     *
     * Fed by the host connection's own StateFlow instead of the participant list, because the
     * participant list is rebuilt on the socket thread and a request written there could be
     * lost before the screen read it - which is why a guest sat on "waiting for approval"
     * while the host saw an ordinary, happily playing guest and no Approve button.
     */
    private val _togetherPendingApprovals = MutableStateFlow<List<com.shahdullah.nomatune.together.TogetherParticipant>>(emptyList())
    val togetherPendingApprovals: StateFlow<List<com.shahdullah.nomatune.together.TogetherParticipant>> =
        _togetherPendingApprovals.asStateFlow()
    private var togetherPendingApprovalsJob: Job? = null

    private fun observePendingApprovals(host: com.shahdullah.nomatune.together.TogetherOnlineHost) {
        togetherPendingApprovalsJob?.cancel()
        togetherPendingApprovalsJob =
            ioScope.launch(SilentHandler) {
                host.pendingRequests.collect { waiting ->
                    if (togetherOnlineHost === host) _togetherPendingApprovals.value = waiting
                }
            }
    }

    /**
     * Reconnects a host socket that dropped, keeping the party alive.
     *
     * The guest side always had this; the host side never did, so a host whose connection
     * blinked lost the party even though the room was still on the relay and still theirs.
     * The key comes from `togetherHostRejoinWanted`, which a transfer updates, so a phone that
     * was just handed the party reconnects with the key it now owns.
     */
    private fun reconnectOnlineHostSoon() {
        val host = togetherOnlineHost ?: return
        val target = togetherHostRejoinWanted ?: return
        if (host.isLive) {
            togetherHostReconnectAttempts = 0
            return
        }
        if (togetherHostReconnectAttempts >= 6) {
            val current = togetherSessionState.value
            if (current is com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline) {
                togetherSessionState.value =
                    com.shahdullah.nomatune.together.TogetherSessionState.Error(
                        message = getString(R.string.together_connection_lost),
                        recoverable = true,
                    )
                ioScope.launch(SilentHandler) { stopTogetherInternal() }
            }
            return
        }
        togetherHostReconnectAttempts++
        val delayMs = 600L * togetherHostReconnectAttempts
        ioScope.launch(SilentHandler) {
            kotlinx.coroutines.delay(delayMs)
            if (togetherOnlineHost !== host) return@launch
            if (host.isLive) {
                togetherHostReconnectAttempts = 0
                return@launch
            }
            runCatching { host.connect(target.first) }
                .onFailure { Timber.tag("Together").w(it, "host rejoin failed") }
        }
    }

    /**
     * Reconnects to the party after an unexpected drop.
     *
     * A phone that slept, switched network or lost signal for a moment used to be thrown out
     * of the party, and the activity log showed a connection error for something the user
     * never did. Rejoining is cheap: the same session and key are reused, so the party sees
     * the same device come back rather than a new participant.
     */
    private fun reconnectTogetherSoon() {
        val rejoin = togetherRejoin ?: return
        // Five tries at 600 ms apart is nine seconds, and a phone that switched network - or
        // whose relay was redeployed - was still reconnecting well after that. Giving up looked
        // exactly like the party server having vanished. Keep trying for as long as the party
        // still exists, backing off so a genuinely dead relay is not hammered.
        if (togetherReconnectAttempts >= 12) {
            togetherRejoin = null
            return
        }
        togetherReconnectAttempts++
        val delayMs =
            when (togetherReconnectAttempts) {
                1 -> 500L
                2 -> 1_000L
                3 -> 2_000L
                4 -> 4_000L
                5 -> 8_000L
                else -> 15_000L
            }
        scope.launch(SilentHandler) {
            kotlinx.coroutines.delay(delayMs)
            val state = togetherSessionState.value
            val stillWanted =
                state is com.shahdullah.nomatune.together.TogetherSessionState.Joined ||
                    state is com.shahdullah.nomatune.together.TogetherSessionState.JoiningOnline
            if (!stillWanted) return@launch
            try {
                rejoin()
            } catch (t: Throwable) {
                Timber.tag("Together").w(t, "rejoin failed")
                reconnectTogetherSoon()
            }
        }
    }

    private fun startTogetherHeartbeat(sessionId: String, client: com.shahdullah.nomatune.together.TogetherClient) {
        togetherHeartbeatJob?.cancel()
        togetherHeartbeatJob =
            ioScope.launch(SilentHandler) {
                var pingId = 0L
                while (togetherClient === client) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    client.sendHeartbeat(sessionId = sessionId, pingId = pingId++, clientElapsedRealtimeMs = now)
                    kotlinx.coroutines.delay(2000)
                }
            }
    }

    /**
     * True while this phone is actually in a party - hosting or joined. Used to keep a task
     * removal from ending a session the relay still considers live.
     */
    private fun hasLiveTogetherSession(): Boolean =
        when (val state = togetherSessionState.value) {
            is com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline,
            is com.shahdullah.nomatune.together.TogetherSessionState.Hosting,
            -> true

            is com.shahdullah.nomatune.together.TogetherSessionState.Joined ->
                state.role is com.shahdullah.nomatune.together.TogetherRole.Host ||
                    state.role is com.shahdullah.nomatune.together.TogetherRole.Guest

            else -> false
        }

    private suspend fun stopTogetherInternal() {
        // The event jobs are cancelled a few lines down, and a cancelled collector never runs
        // its remaining handlers - so a leave announced in that window is simply lost. Tell the
        // relay before the socket goes away, so the party hears about it as a leave rather than
        // as a dropped connection it has to guess about.
        runCatching { togetherClient?.sendLeaveIfGuest() }
        togetherRejoin = null
        togetherReconnectAttempts = 0
        togetherHostReconnectAttempts = 0
        togetherBroadcastJob?.cancel()
        togetherBroadcastJob = null

        togetherOnlineConnectJob?.cancel()
        togetherOnlineConnectJob = null

        togetherClientEventsJob?.cancel()
        togetherClientEventsJob = null

        togetherHeartbeatJob?.cancel()
        togetherHeartbeatJob = null

        togetherClock = null
        togetherSelfParticipantId = null
        togetherLastAppliedQueueHash = null
        togetherIsOnlineSession = false
        togetherApplyingRemote = false
        togetherSuppressEchoUntilElapsedMs = 0L
        togetherLastAppliedRoomStateSentAtElapsedMs = 0L
        togetherLastRemoteAppliedPlayWhenReady = null
        togetherLastRemoteAppliedIndex = -1
        togetherLastSentControlAtElapsedMs = 0L
        togetherLastSentControlAction = null
        togetherPendingGuestControl = null
        togetherRoster.clear()
        togetherGuestBook.clear()
        togetherAwaitingActorEcho.set(false)
        togetherLastActor = null
        togetherLastActorUntilElapsedMs = 0L

        try {
            togetherClient?.disconnect()
        } catch (_: Exception) {}
        togetherClient = null

        try {
            togetherOnlineHost?.disconnect()
        } catch (_: Exception) {}
        togetherOnlineHost = null
        _togetherPendingApprovals.value = emptyList()

        try {
            togetherServer?.stop()
        } catch (_: Exception) {}
        togetherServer = null
    }

    private fun com.shahdullah.nomatune.together.TogetherTrack.toMediaMetadata(): com.shahdullah.nomatune.models.MediaMetadata {
        return com.shahdullah.nomatune.models.MediaMetadata(
            id = id,
            title = title,
            artists = artists.map { name -> com.shahdullah.nomatune.models.MediaMetadata.Artist(id = null, name = name) },
            duration = durationSec,
            thumbnailUrl = thumbnailUrl,
            album = null,
            setVideoId = null,
            explicit = false,
            liked = false,
            likedDate = null,
            inLibrary = null,
        )
    }

    /**
     * The address a guest on the same wifi should use to reach this phone.
     *
     * This used to take the first non-loopback IPv4 on the device, which on a phone with
     * mobile data on - or a VPN, or a hotspot - is often the carrier's address. That address
     * cannot be reached from another phone on the wifi, so the guest was handed a link that
     * could never work. Wifi-like interfaces are preferred, then private ranges, and mobile
     * data interfaces are used only when there is nothing else.
     */
    private fun getLocalIpv4Address(): String? =
        runCatching {
            java.net.NetworkInterface.getNetworkInterfaces().toList()
                .asSequence()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { nic ->
                    nic.inetAddresses.toList().asSequence()
                        .filterIsInstance<java.net.Inet4Address>()
                        .mapNotNull { address -> address.hostAddress?.let { nic.name to it } }
                }
                .filter { (_, address) -> address.isNotBlank() && address != "127.0.0.1" }
                .maxByOrNull { (name, address) -> interfaceScore(name, address) }
                ?.second
        }.getOrNull()

    /** Higher wins. Wifi and hotspot interfaces beat mobile data for a same-wifi party. */
    private fun interfaceScore(name: String, address: String): Int {
        val lower = name.lowercase()
        var score = 0
        score +=
            when {
                lower.startsWith("wlan") -> 60
                lower.startsWith("ap") || lower.contains("softap") -> 50
                lower.startsWith("p2p") || lower.contains("wifi") -> 45
                lower.startsWith("eth") -> 40
                lower.startsWith("rmnet") || lower.contains("ccmni") || lower.contains("cellular") -> -40
                lower.startsWith("tun") || lower.startsWith("ppp") -> -30
                else -> 0
            }
        score +=
            when {
                address.startsWith("192.168.") -> 20
                address.startsWith("10.") -> 10
                address.startsWith("172.") -> 5
                else -> 0
            }
        return score
    }

    private fun toggleLibrary() {
        database.query {
            currentSong.value?.let {
                update(it.song.toggleLibrary())
            }
        }
    }

    fun toggleLike() {
         database.query {
             currentSong.value?.let {
                 val song = it.song.toggleLike()
                 update(song)
                 syncUtils.likeSong(song)

                 // Check if auto-download on like is enabled and the song is now liked
                 if (!song.isLocal && dataStore.get(AutoDownloadOnLikeKey, false) && song.liked) {
                     // Trigger download for the liked song
                     val downloadRequest = androidx.media3.exoplayer.offline.DownloadRequest
                         .Builder(song.id, song.id.toUri())
                         .setCustomCacheKey(song.id)
                         .setData(song.title.toByteArray())
                         .build()
                     androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
                         this@MusicService,
                         ExoDownloadService::class.java,
                         downloadRequest,
                         false
                     )
                 }
             }
         }
     }

    fun toggleStartRadio() {
        startRadioSeamlessly()
    }

    private fun decodeBandLevelsMb(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { EqualizerJson.json.decodeFromString<List<Int>>(raw) }.getOrNull() ?: emptyList()
    }

    private fun encodeBandLevelsMb(levelsMb: List<Int>): String {
        return runCatching { EqualizerJson.json.encodeToString(levelsMb) }.getOrNull().orEmpty()
    }

    private fun readEqSettingsFromPrefs(prefs: Preferences): EqSettings {
        val levels = decodeBandLevelsMb(prefs[EqualizerBandLevelsMbKey])
        return EqSettings(
            enabled = prefs[EqualizerEnabledKey] ?: false,
            bandLevelsMb = levels,
            outputGainEnabled = prefs[EqualizerOutputGainEnabledKey] ?: false,
            outputGainMb = prefs[EqualizerOutputGainMbKey] ?: 0,
            bassBoostEnabled = prefs[EqualizerBassBoostEnabledKey] ?: false,
            bassBoostStrength = (prefs[EqualizerBassBoostStrengthKey] ?: 0).coerceIn(0, 1000),
            virtualizerEnabled = prefs[EqualizerVirtualizerEnabledKey] ?: false,
            virtualizerStrength = (prefs[EqualizerVirtualizerStrengthKey] ?: 0).coerceIn(0, 1000),
        )
    }

    fun applyEqFlatPreset() {
        ioScope.launch {
            val caps = eqCapabilities.value
            val bandCount = caps?.bandCount ?: equalizer?.let { readAudioEffectValue("equalizer band count") { it.numberOfBands.toInt() } } ?: 0
            val encoded = encodeBandLevelsMb(List(bandCount.coerceAtLeast(0)) { 0 })
            dataStore.edit { prefs ->
                prefs[EqualizerEnabledKey] = true
                prefs[EqualizerBandLevelsMbKey] = encoded
                prefs[EqualizerSelectedProfileIdKey] = "flat"
            }
        }
    }

    fun applySystemEqPreset(presetIndex: Int) {
        scope.launch {
            ensureAudioEffects(player.audioSessionId)
            val eq = equalizer ?: return@launch
            val maxPreset = readAudioEffectValue("equalizer preset count") { eq.numberOfPresets.toInt() } ?: 0
            if (presetIndex !in 0 until maxPreset) return@launch

            runCatching { eq.usePreset(presetIndex.toShort()) }.getOrNull() ?: return@launch

            val bandCount = readAudioEffectValue("equalizer band count") { eq.numberOfBands.toInt() } ?: 0
            val levels =
                (0 until bandCount).map { band ->
                    readAudioEffectValue("equalizer band level for band $band") {
                        eq.getBandLevel(band.toShort()).toInt()
                    } ?: 0
                }

            val encoded = encodeBandLevelsMb(levels)
            if (encoded.isBlank()) return@launch

            ioScope.launch {
                dataStore.edit { prefs ->
                    prefs[EqualizerEnabledKey] = true
                    prefs[EqualizerBandLevelsMbKey] = encoded
                    prefs[EqualizerSelectedProfileIdKey] = "system:$presetIndex"
                }
            }
        }
    }

    private fun resampleLevelsByIndex(levelsMb: List<Int>, targetCount: Int): List<Int> {
        if (targetCount <= 0) return emptyList()
        if (levelsMb.isEmpty()) return List(targetCount) { 0 }
        if (levelsMb.size == targetCount) return levelsMb
        if (targetCount == 1) return listOf(levelsMb.sum() / levelsMb.size)

        val lastIndex = levelsMb.lastIndex.toFloat().coerceAtLeast(1f)
        return List(targetCount) { i ->
            val pos = i.toFloat() * lastIndex / (targetCount - 1).toFloat()
            val lo = kotlin.math.floor(pos).toInt().coerceIn(0, levelsMb.lastIndex)
            val hi = kotlin.math.ceil(pos).toInt().coerceIn(0, levelsMb.lastIndex)
            val t = (pos - lo.toFloat()).coerceIn(0f, 1f)
            val a = levelsMb[lo]
            val b = levelsMb[hi]
            (a + ((b - a) * t)).toInt()
        }
    }

    private inline fun <T> readAudioEffectValue(
        operation: String,
        block: () -> T,
    ): T? =
        runCatching(block)
            .onFailure { error ->
                Timber.tag("MusicService").w(error, "Audio effect query failed: %s", operation)
            }.getOrNull()

    private fun updateEqCapabilitiesFromEffect(eq: Equalizer) {
        val bandCount = readAudioEffectValue("equalizer band count") { eq.numberOfBands.toInt().coerceAtLeast(0) } ?: 0
        val range = readAudioEffectValue("equalizer band range") { eq.bandLevelRange }
        val minMb = range?.getOrNull(0)?.toInt() ?: -1500
        val maxMb = range?.getOrNull(1)?.toInt() ?: 1500
        val center =
            (0 until bandCount).map { band ->
                (readAudioEffectValue("equalizer center frequency for band $band") {
                    eq.getCenterFreq(band.toShort())
                } ?: 0) / 1000
            }
        val presetCount = readAudioEffectValue("equalizer preset count") { eq.numberOfPresets.toInt().coerceAtLeast(0) } ?: 0
        val presets =
            (0 until presetCount).map { idx ->
                readAudioEffectValue("equalizer preset name for preset $idx") {
                    eq.getPresetName(idx.toShort()).toString()
                } ?: "Preset ${idx + 1}"
            }
        eqCapabilities.value =
            EqCapabilities(
                bandCount = bandCount,
                minBandLevelMb = minMb,
                maxBandLevelMb = maxMb,
                centerFreqHz = center,
                systemPresets = presets,
            )
    }

    private fun releaseAudioEffects() {
        audioEffectsSessionId = null
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        try {
            virtualizer?.release()
        } catch (_: Exception) {
        }
        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        eqCapabilities.value = null
    }

    private fun ensureAudioEffects(sessionId: Int) {
        if (sessionId <= 0) return
        if (audioEffectsSessionId == sessionId && equalizer != null) return

        releaseAudioEffects()
        audioEffectsSessionId = sessionId

        equalizer = runCatching { Equalizer(0, sessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, sessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, sessionId) }.getOrNull()
        loudnessEnhancer = runCatching { LoudnessEnhancer(sessionId) }.getOrNull()

        equalizer?.let(::updateEqCapabilitiesFromEffect)
        applyEqSettingsToEffects(desiredEqSettings.value)
    }

    private fun applyEqSettingsToEffects(settings: EqSettings) {
        val eq = equalizer ?: return
        val caps = eqCapabilities.value
        val bandCount = caps?.bandCount ?: readAudioEffectValue("equalizer band count") { eq.numberOfBands.toInt() } ?: 0
        val minMb = caps?.minBandLevelMb ?: readAudioEffectValue("equalizer minimum band level") { eq.bandLevelRange.getOrNull(0)?.toInt() } ?: -1500
        val maxMb = caps?.maxBandLevelMb ?: readAudioEffectValue("equalizer maximum band level") { eq.bandLevelRange.getOrNull(1)?.toInt() } ?: 1500

        val levels = resampleLevelsByIndex(settings.bandLevelsMb, bandCount)
        runCatching { eq.enabled = settings.enabled }

        for (band in 0 until bandCount) {
            val levelMb = levels.getOrNull(band)?.coerceIn(minMb, maxMb) ?: 0
            runCatching { eq.setBandLevel(band.toShort(), levelMb.toShort()) }
        }

        bassBoost?.let { bb ->
            runCatching { bb.enabled = settings.bassBoostEnabled }
            runCatching { bb.setStrength(settings.bassBoostStrength.toShort()) }
        }

        virtualizer?.let { v ->
            runCatching { v.enabled = settings.virtualizerEnabled }
            runCatching { v.setStrength(settings.virtualizerStrength.toShort()) }
        }

        loudnessEnhancer?.let { le ->
            val gainMb = if (settings.outputGainEnabled) settings.outputGainMb.coerceIn(-1500, 1500) else 0
            runCatching { le.setTargetGain(gainMb) }
            runCatching { le.enabled = settings.outputGainEnabled }
        }
    }

    private fun openAudioEffectSession() {
        if (isAudioEffectSessionOpened) return
        val sessionId = player.audioSessionId
        if (sessionId <= 0) return
        isAudioEffectSessionOpened = true
        openedAudioSessionId = sessionId
        ensureAudioEffects(sessionId)
        sendBroadcast(
            Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            },
        )
    }

    private fun closeAudioEffectSession() {
        if (!isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = false
        val sessionId = openedAudioSessionId ?: player.audioSessionId
        openedAudioSessionId = null
        releaseAudioEffects()
        if (sessionId <= 0) return
        sendBroadcast(
            Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            },
        )
    }

    private fun historyThresholdMs(): Long {
        return (runCatching { dataStore[HistoryDuration] }.getOrNull() ?: HISTORY_DURATION_DEFAULT)
            .coerceIn(HISTORY_DURATION_MIN, HISTORY_DURATION_MAX)
            .toLong() * 1000L
    }

    private fun currentHistoryPlayedMs(nowElapsedMs: Long = android.os.SystemClock.elapsedRealtime()): Long {
        val runningPlayMs = currentHistoryStartedAtElapsedMs
            ?.let { (nowElapsedMs - it).coerceAtLeast(0L) }
            ?: 0L
        return currentHistoryAccumulatedPlayMs + runningPlayMs
    }

    private fun flushCurrentHistoryPlayedTime(nowElapsedMs: Long = android.os.SystemClock.elapsedRealtime()) {
        currentHistoryAccumulatedPlayMs = currentHistoryPlayedMs(nowElapsedMs)
        currentHistoryStartedAtElapsedMs = null
    }

    private fun updatePendingHistoryFinalization(
        mediaId: String,
        sessionToken: Long,
        result: ImmediateHistoryResult,
    ) {
        val pendingSessions = pendingHistoryFinalizations[mediaId] ?: return
        val index = pendingSessions.indexOfFirst { it.sessionToken == sessionToken }
        if (index == -1) return

        val existing = pendingSessions[index]
        pendingSessions[index] = existing.copy(
            eventId = result.eventId ?: existing.eventId,
            remoteRegistered = existing.remoteRegistered || result.remoteRegistered,
        )
    }

    private fun enqueueCurrentHistorySessionForFinalization() {
        val mediaId = currentHistoryMediaId ?: return
        if (currentHistorySessionQueued) return

        pendingHistoryFinalizations
            .getOrPut(mediaId) { mutableListOf() }
            .add(
                PendingHistoryFinalization(
                    sessionToken = currentHistorySessionToken,
                    eventId = currentHistoryEventId,
                    remoteRegistered = currentHistoryRemoteRegistered,
                ),
            )
        currentHistorySessionQueued = true
    }

    private fun popPendingHistoryFinalization(mediaId: String): PendingHistoryFinalization? {
        val pendingSessions = pendingHistoryFinalizations[mediaId] ?: return null
        val pending = pendingSessions.firstOrNull() ?: return null
        pendingSessions.removeAt(0)
        if (pendingSessions.isEmpty()) {
            pendingHistoryFinalizations.remove(mediaId)
        }
        return pending
    }

    private fun beginHistorySession(mediaId: String?, forceNew: Boolean = false) {
        val normalizedMediaId = mediaId?.trim()?.takeIf { it.isNotEmpty() }
        if (!forceNew && currentHistoryMediaId == normalizedMediaId && currentHistorySessionToken != 0L) {
            updateHistoryTrackingPlaybackState()
            return
        }

        historyThresholdJob?.cancel()
        historyThresholdJob = null
        flushCurrentHistoryPlayedTime()
        enqueueCurrentHistorySessionForFinalization()

        currentHistorySessionToken = ++nextHistorySessionToken
        currentHistoryMediaId = normalizedMediaId
        currentHistoryAccumulatedPlayMs = 0L
        currentHistoryStartedAtElapsedMs = null
        currentHistoryEventId = null
        currentHistoryRemoteRegistered = false
        currentHistoryImmediateAttempted = false
        currentHistorySessionQueued = false

        updateHistoryTrackingPlaybackState()
    }

    private fun updateHistoryTrackingPlaybackState() {
        val mediaId = currentHistoryMediaId
        if (mediaId == null || currentHistorySessionQueued) {
            historyThresholdJob?.cancel()
            historyThresholdJob = null
            currentHistoryStartedAtElapsedMs = null
            return
        }

        if (player.isPlaying) {
            if (currentHistoryStartedAtElapsedMs == null) {
                currentHistoryStartedAtElapsedMs = android.os.SystemClock.elapsedRealtime()
            }
        } else {
            flushCurrentHistoryPlayedTime()
        }

        syncHistoryThresholdJob()
    }

    private fun syncHistoryThresholdJob() {
        historyThresholdJob?.cancel()
        historyThresholdJob = null

        val mediaId = currentHistoryMediaId ?: return
        if (currentHistorySessionQueued) return
        if (dataStore.get(PauseListenHistoryKey, false)) return
        if (currentHistoryEventId != null && currentHistoryRemoteRegistered) return

        val thresholdMs = historyThresholdMs()
        val playedMs = currentHistoryPlayedMs()
        if (playedMs >= thresholdMs) {
            if (!currentHistoryImmediateAttempted) {
                maybeRecordCurrentPlaybackHistory()
            }
            return
        }
        if (!player.isPlaying) return

        historyThresholdJob = scope.launch {
            delay((thresholdMs - playedMs).coerceAtLeast(0L))
            maybeRecordCurrentPlaybackHistory()
        }
    }

    private fun maybeRecordCurrentPlaybackHistory() {
        val mediaId = currentHistoryMediaId ?: return
        if (currentHistorySessionQueued) return
        if (dataStore.get(PauseListenHistoryKey, false)) return

        val thresholdMs = historyThresholdMs()
        val playedMs = currentHistoryPlayedMs()
        if (playedMs < thresholdMs) {
            syncHistoryThresholdJob()
            return
        }

        val sessionToken = currentHistorySessionToken
        if (historyRecordingJobs.containsKey(sessionToken)) return
        currentHistoryImmediateAttempted = true

        val eventIdSnapshot = currentHistoryEventId
        val remoteRegisteredSnapshot = currentHistoryRemoteRegistered
        val mediaMetadataSnapshot = player.currentMetadata?.takeIf { it.id == mediaId }

        val deferred = scope.async {
            withContext(Dispatchers.IO) {
                val resolvedEventId = eventIdSnapshot
                    ?: insertPlaybackHistoryEvent(
                        mediaId = mediaId,
                        playTimeMs = playedMs,
                        mediaMetadata = mediaMetadataSnapshot,
                    )
                val remoteRegistered = remoteRegisteredSnapshot || registerRemotePlaybackHistory(mediaId)
                ImmediateHistoryResult(
                    eventId = resolvedEventId,
                    remoteRegistered = remoteRegistered,
                )
            }
        }

        historyRecordingJobs[sessionToken] = deferred
        scope.launch {
            val result = runCatching { deferred.await() }
                .onFailure(::reportException)
                .getOrNull()

            historyRecordingJobs.remove(sessionToken)

            if (result != null) {
                if (currentHistorySessionToken == sessionToken &&
                    !currentHistorySessionQueued &&
                    currentHistoryMediaId == mediaId
                ) {
                    currentHistoryEventId = result.eventId ?: currentHistoryEventId
                    currentHistoryRemoteRegistered = currentHistoryRemoteRegistered || result.remoteRegistered
                } else {
                    updatePendingHistoryFinalization(mediaId, sessionToken, result)
                }
            }

            syncHistoryThresholdJob()
        }
    }

    private suspend fun insertPlaybackHistoryEvent(
        mediaId: String,
        playTimeMs: Long,
        mediaMetadata: com.shahdullah.nomatune.models.MediaMetadata?,
    ): Long? {
        return try {
            val eventId =
                database.withTransaction {
                    if (song(mediaId).first() == null && mediaMetadata != null) {
                        insert(mediaMetadata)
                    }

                    insert(
                        Event(
                            songId = mediaId,
                            timestamp = LocalDateTime.now(),
                            playTime = playTimeMs,
                        ),
                    ).takeIf { it > 0L }
                }
            // A3: +10 stored XP only for a qualified listen (≥30s or half the
            // song) — the same rule the XP count query uses.
            if (eventId != null && isQualifiedPlay(playTimeMs, mediaId)) {
                awardQualifiedPlayXp()
            }
            eventId
        } catch (_: SQLException) {
            null
        } catch (throwable: Throwable) {
            reportException(throwable)
            null
        }
    }

    /** Same rule as the XP query — one source of truth in ProfileLevel (B8). */
    private suspend fun isQualifiedPlay(playTimeMs: Long, mediaId: String): Boolean {
        if (playTimeMs >= 30_000L) return true
        val durationS =
            runCatching { database.song(mediaId).first()?.song?.duration ?: -1 }
                .getOrDefault(-1)
        return ProfileLevel.isQualifiedPlay(playTimeMs, durationS)
    }

    /** Stored XP (A3): seed once from the qualified count, then +10 per play. */
    private suspend fun awardQualifiedPlayXp() {
        dataStore.edit { settings ->
            val current = settings[UserXpKey]
            settings[UserXpKey] =
                if (current == null) database.getQualifiedPlayCount().first() * 10L
                else current + 10L
        }
    }

    private suspend fun registerRemotePlaybackHistory(mediaId: String): Boolean {
        if (database.song(mediaId).first()?.song?.isLocal == true) {
            return false
        }

        suspend fun registerTracking(playbackTrackingUrl: String): Boolean {
            return YouTube.registerPlayback(
                playlistId = null,
                playbackTracking = playbackTrackingUrl,
            ).onFailure { throwable ->
                if (throwable is CancellationException) {
                    throw throwable
                }
                Timber.tag("MusicService").w(
                    throwable,
                    "Failed to register remote playback history for %s",
                    mediaId,
                )
            }.onSuccess {
                YouTube.notifyHistorySynced()
            }.isSuccess
        }

        remotePlaybackTrackingUrlCache[mediaId]?.let { cachedPlaybackTrackingUrl ->
            if (registerTracking(cachedPlaybackTrackingUrl)) {
                return true
            }
            remotePlaybackTrackingUrlCache.remove(mediaId, cachedPlaybackTrackingUrl)
        }

        val remotePlaybackTracking =
            retryWithoutPlaybackLoginContext {
                YTPlayerUtils.playerResponseForMetadata(mediaId)
            }.onFailure { throwable ->
                if (throwable is CancellationException) {
                    throw throwable
                }
                when (throwable) {
                    is YTPlayerUtils.InvalidPlaybackLoginContextException -> {
                        promptLoginRecovery(mediaId, throwable.targetUrl)
                    }

                    is YTPlayerUtils.LoginRequiredForPlaybackException -> {
                        Timber.tag("MusicService").w(
                            throwable,
                            "Playback confirmation is required before refreshing remote playback tracking for %s",
                            mediaId,
                        )
                    }

                    else -> {
                        Timber.tag("MusicService").w(
                            throwable,
                            "Failed to refresh remote playback tracking for %s",
                            mediaId,
                        )
                    }
                }
            }.getOrNull()?.playbackTracking

        val refreshedPlaybackTrackingUrl = remotePlaybackTracking?.remotePlaybackTrackingUrl()
        if (refreshedPlaybackTrackingUrl != null) {
            remotePlaybackTrackingUrlCache[mediaId] = refreshedPlaybackTrackingUrl
            return registerTracking(refreshedPlaybackTrackingUrl)
        }

        return false
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
    super.onMediaItemTransition(mediaItem, reason)

    beginHistorySession(mediaItem?.mediaId, forceNew = true)

    // Pre-load lyrics for upcoming songs in queue
    val currentIndex = player.currentMediaItemIndex
    // Convert media items to MediaMetadata for lyrics pre-loading
    val queue = player.mediaItems.mapNotNull { it.metadata }
    if (queue.isNotEmpty()) {
        lyricsPreloadManager?.onSongChanged(currentIndex, queue)
    }

    val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
    if (joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest) {
        val now = android.os.SystemClock.elapsedRealtime()
        val index = player.currentMediaItemIndex.coerceAtLeast(0)
        // Every transition reason is checked, not just SEEK.
        //
        // This used to run only for MEDIA_ITEM_TRANSITION_REASON_SEEK. A guest whose own player
        // reached the end of a track advanced itself with REASON_AUTO, unchecked and un-forwarded,
        // so it started playing a song the host was not playing. The host's next state then
        // disagreed with it, the guest rebuilt and re-prepared its queue, and the spinner never
        // cleared while the host's song kept going. A guest never drives the party forward: it
        // either asks the host, or it follows.
        val isEcho =
            isTogetherApplyingRemote() ||
                togetherAwaitingActorEcho.get() ||
                (now < togetherSuppressEchoUntilElapsedMs && togetherLastRemoteAppliedIndex == index)
        if (!isEcho) {
            if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                // Forced, because the room state we hold may be the one this phone just diverged
                // from and the staleness check would throw it away, leaving it on the wrong song.
                scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState, force = true) }
                return
            }
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
                val trackId = (mediaItem?.metadata ?: player.currentMetadata)?.id?.trim().orEmpty()
                requestTogetherControl(
                    if (trackId.isBlank()) {
                        com.shahdullah.nomatune.together.ControlAction.SeekToIndex(
                            index = index,
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                        )
                    } else {
                        com.shahdullah.nomatune.together.ControlAction.SeekToTrack(
                            trackId = trackId,
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                        )
                    },
                )
            }
            // AUTO / REPEAT / PLAYLIST_CHANGED used to force a revert here. That revert
            // skipped every staleness check and re-applied the OLD room state with force, so
            // when the guest deliberately changed song its own transition immediately undid
            // the host's answer and put it back on the old track at the old position - the
            // "host at 0:29, guest stuck at 3:08" report. A guest no longer advances itself at
            // all (below), so there is nothing to revert.
            
        }
    }

    if (recommendationRequest?.isActive == true &&
        recommendationSeed != null &&
        recommendationSeed != mediaItem?.mediaId
    ) {
        recommendationGeneration++
        recommendationRequest?.cancel()
        recommendationRequest = null
        recommendationSeed = null
        queueRecommendations.value = queueRecommendations.value.copy(loading = false, pendingChipId = null)
    }

    val timelineEmpty = player.currentTimeline.isEmpty || player.mediaItemCount == 0 || player.currentMediaItem == null
    currentMediaMetadata.value = if (timelineEmpty) null else (mediaItem?.metadata ?: player.currentMetadata)

    widgetUpdater.update()

    scrobbleManager?.onSongStop()

    // Auto-load more from queue if available
    if (!suppressAutoPlayback &&
        !timelineEmpty &&
        dataStore.get(AutoLoadMoreKey, true) &&
        player.mediaItemCount - player.getCurrentQueueIndex() <= 5 &&
        currentQueue.hasNextPage() &&
        (!currentQueue.recommendationOnlyContinuation ||
            (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT && player.repeatMode == REPEAT_MODE_OFF))
    ) {
        extendExplicitQueue()
    }

    if (!suppressAutoPlayback &&
        !timelineEmpty &&
        dataStore.get(AutoLoadMoreKey, true) &&
        reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
        player.repeatMode == REPEAT_MODE_OFF &&
        player.mediaItemCount - player.currentMediaItemIndex <= 3 &&
        !currentQueue.hasNextPage()
    ) {
        onInfiniteQueueEnabled()
    }

    if (player.playWhenReady && player.playbackState == Player.STATE_READY) {
        scrobbleManager?.onSongStart(player.currentMetadata, duration = player.duration)
    }

    scope.launch {
        val shouldSave = withContext(Dispatchers.IO) { dataStore.get(PersistentQueueKey, true) }
        if (shouldSave) {
            saveQueueToDisk()
        }
    }
    ensurePresenceManager()
    if (!isCrossfading) {
        scheduleCrossfade()
    }
}

    private fun isCurrentPlaybackItemLocal(currentMediaMetadata: com.shahdullah.nomatune.models.MediaMetadata): Boolean =
        currentSong.value?.song?.isLocal == true ||
            currentMediaMetadata.id.trim().isLocalMediaId() ||
            player.currentMediaItem
                ?.localConfiguration
                ?.uri
                ?.shouldBypassPlayerCache() == true

    override fun onPlaybackStateChanged(@Player.State playbackState: Int) {
    super.onPlaybackStateChanged(playbackState)

    updateHistoryTrackingPlaybackState()
    if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
        enqueueCurrentHistorySessionForFinalization()
            if (!isCrossfading || playbackState == Player.STATE_IDLE) {
                cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
            }
            if (playbackState == Player.STATE_ENDED &&
                !suppressAutoPlayback &&
                dataStore.get(AutoLoadMoreKey, true) &&
                player.repeatMode == REPEAT_MODE_OFF &&
                player.currentMediaItem != null
            ) {
                onInfiniteQueueEnabled()
            }
    } else if (playbackState == Player.STATE_READY) {
        scheduleCrossfade()
    }

    widgetUpdater.update()
    widgetUpdater.updateProgressTracking()

    scope.launch {
        val shouldSave = withContext(Dispatchers.IO) { dataStore.get(PersistentQueueKey, true) }
        if (shouldSave) {
            saveQueueToDisk()
        }
    }
}

override fun onPlayWhenReadyChanged(
    playWhenReady: Boolean,
    reason: Int,
) {
    super.onPlayWhenReadyChanged(playWhenReady, reason)
    secondaryCrossfadePlayer?.let { secondaryPlayer ->
        if (isCrossfading && !crossfadeHandoffInProgress) {
            val isEndOfOutgoingItemPause =
                !playWhenReady &&
                    reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM &&
                    player.pauseAtEndOfMediaItems
            if (!isEndOfOutgoingItemPause) {
                crossfadePlaybackRequested = playWhenReady
            }
            secondaryPlayer.playWhenReady = crossfadePlaybackRequested
            if (crossfadePlaybackRequested) {
                secondaryPlayer.play()
            } else if (!isEndOfOutgoingItemPause) {
                secondaryPlayer.pause()
            }
        }
    }
    if (playWhenReady && !isCrossfading) {
        scheduleCrossfade()
    } else if (!playWhenReady && !isCrossfading) {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        player.pauseAtEndOfMediaItems = false
        releaseSecondaryCrossfadePlayer()
    }
}

override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
    super.onPlaybackParametersChanged(playbackParameters)
    secondaryCrossfadePlayer?.playbackParameters = playbackParameters
}

override fun onIsPlayingChanged(isPlaying: Boolean) {
    super.onIsPlayingChanged(isPlaying)
    secondaryCrossfadePlayer?.let { secondaryPlayer ->
        if (isCrossfading && !crossfadeHandoffInProgress) {
            if (isPlaying) {
                secondaryPlayer.play()
            } else {
                secondaryPlayer.pause()
            }
        }
    }
    if (isPlaying && !isCrossfading) {
        scheduleCrossfade()
    }
    updateAudiblePlaybackRecovery()
    
    widgetUpdater.update()
    widgetUpdater.updateProgressTracking()
}

private fun onMediaItemTransitionInternal() {
    if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
        scrobbleManager?.onSongStop()
    }
    
    // Auto-start recommendations when playback ends (handoff finite queues into infinite)
    if (!suppressAutoPlayback &&
        player.playbackState == Player.STATE_ENDED &&
        dataStore.get(AutoLoadMoreKey, true) &&
        player.repeatMode == REPEAT_MODE_OFF &&
        player.currentMediaItem != null
    ) {
        onInfiniteQueueEnabled()
    }

    ensurePresenceManager()
    scope.launch {
        try {
            val token = withContext(Dispatchers.IO) { dataStore.get(DiscordTokenKey, "") }
            if (token.isNotBlank() && DiscordPresenceManager.isRunning()) {
                // Obtain the freshest Song from DB using current media item id to avoid stale currentSong.value
                val mediaId = player.currentMediaItem?.mediaId
                val song = if (mediaId != null) withContext(Dispatchers.IO) { database.song(mediaId).first() } else null
                val finalSong = song ?: player.currentMetadata?.let { createTransientSongFromMedia(it) }

                if (canUpdatePresence()) {
                    val success = withContext(Dispatchers.IO) {
                        DiscordPresenceManager.updateNow(
                            context = this@MusicService,
                            token = token,
                            song = finalSong,
                            positionMs = player.currentPosition,
                            isPaused = !player.playWhenReady,
                        )
                    }
                    if (!success) {
                        Timber.tag("MusicService").w("immediate presence update returned false — attempting restart")
                        if (DiscordPresenceManager.isRunning()) {
                            try {
                                if (DiscordPresenceManager.restart()) {
                                    Timber.tag("MusicService").d("presence manager restarted after failed update")
                                }
                            } catch (ex: Exception) {
                                Timber.tag("MusicService").e(ex, "restart after failed presence update threw")
                            }
                        }
                    }

                    try {
                        val lbEnabled = withContext(Dispatchers.IO) { dataStore.get(ListenBrainzEnabledKey, false) }
                        val lbToken = withContext(Dispatchers.IO) { dataStore.get(ListenBrainzTokenKey, "") }
                        if (lbEnabled && !lbToken.isNullOrBlank()) {
                            scope.launch(Dispatchers.IO) {
                                try {
                                    ListenBrainzManager.submitPlayingNow(this@MusicService, lbToken, finalSong, player.currentPosition)
                                } catch (ie: Exception) {
                                    Timber.tag("MusicService").v(ie, "ListenBrainz playing_now submit failed")
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }
            }
        } catch (e: Exception) {
            Timber.tag("MusicService").v(e, "immediate presence update failed")
        }
    }
}


    override fun onEvents(player: Player, events: Player.Events) {
        val currentMediaId = player.currentMediaItem?.mediaId
        if (currentMediaId == null && currentHistoryMediaId != null) {
            beginHistorySession(null, forceNew = true)
        } else if (currentHistoryMediaId == null && currentMediaId != null) {
            beginHistorySession(currentMediaId)
        }
        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            playbackStreamRecoveryTracker.onMediaItemChanged(currentMediaId)
        }
        if (
            (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) && player.playbackState == Player.STATE_READY) ||
            (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && player.isPlaying)
        ) {
            playbackStreamRecoveryTracker.onPlaybackRecovered(currentMediaId)
            ensureAudiblePlaybackVolume("player_event")
        }
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
            )
        ) {
            updateAudiblePlaybackRecovery()
        }
        if (events.contains(Player.EVENT_MEDIA_METADATA_CHANGED)) {
            currentMediaMetadata.value = player.currentMetadata
        }
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
            )
        ) {
            updateHistoryTrackingPlaybackState()
        }
    val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
    if (joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest &&
        events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED)
    ) {
        if (!joined.roomState.settings.allowGuestsToControlPlayback) {
            scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState) }
        } else {
            val now = android.os.SystemClock.elapsedRealtime()
            val playWhenReady = this.player.playWhenReady
            val isEcho =
                isTogetherApplyingRemote() ||
                    togetherAwaitingActorEcho.get() ||
                    (now < togetherSuppressEchoUntilElapsedMs &&
                        togetherLastRemoteAppliedPlayWhenReady != null &&
                        togetherLastRemoteAppliedPlayWhenReady == playWhenReady)
            if (!isEcho) {
                val action =
                    if (playWhenReady) {
                        com.shahdullah.nomatune.together.ControlAction.Play
                    } else {
                        com.shahdullah.nomatune.together.ControlAction.Pause
                    }
                requestTogetherControl(action)
            }
        }
    }
    if (events.contains(Player.EVENT_DEVICE_VOLUME_CHANGED)) {
        handleDeviceMuteStateChanged()
    }
    if (events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED) && isDeviceMutedNow() && this.player.playWhenReady) {
        handleDeviceMuteStateChanged(playbackRequestedWhileMuted = true)
    }
    if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) &&
        (this.player.playbackState == Player.STATE_IDLE || this.player.playbackState == Player.STATE_ENDED)
    ) {
        wasAutoPausedByDeviceMute = false
        unregisterMuteRecoveryObserver()
        updateAudiblePlaybackRecovery()
    }
    if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) &&
        isDeviceMutedNow() &&
        this.player.playWhenReady
    ) {
        handleDeviceMuteStateChanged(playbackRequestedWhileMuted = true)
    }
    if (events.contains(Player.EVENT_AUDIO_SESSION_ID)) {
        val newSessionId = this.player.audioSessionId
        val oldSessionId = openedAudioSessionId
        if (isAudioEffectSessionOpened && newSessionId > 0 && oldSessionId != null && oldSessionId > 0 && oldSessionId != newSessionId) {
            sendBroadcast(
                Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, oldSessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                },
            )
            openedAudioSessionId = newSessionId
            ensureAudioEffects(newSessionId)
            sendBroadcast(
                Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                    putExtra(AudioEffect.EXTRA_AUDIO_SESSION, newSessionId)
                    putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                    putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                },
            )
        }
    }
    if (events.containsAny(
            Player.EVENT_PLAYBACK_STATE_CHANGED,
            Player.EVENT_PLAY_WHEN_READY_CHANGED
        )
    ) {
        val playbackState = player.playbackState
        val keepAudioEffectSessionOpen =
            playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_READY
        if (player.playWhenReady && keepAudioEffectSessionOpen) {
            ensureAudioFocusForActivePlayback()
        }
        if (keepAudioEffectSessionOpen) {
            openAudioEffectSession()
        } else {
            closeAudioEffectSession()
        }
        updateWakeLock()
        if (hasResumablePlaybackNotification()) {
            cancelIdleStop()
            promoteToStartedService()
            ensureStartedAsForeground()
        } else {
            scheduleStopIfIdle()
        }
    }

        if (events.containsAny(EVENT_TIMELINE_CHANGED, EVENT_POSITION_DISCONTINUITY)) {
            currentMediaMetadata.value = player.currentMetadata
            // immediate update when media item transitions to avoid stale presence
            scope.launch {
                try {
                    val token = dataStore.get(DiscordTokenKey, "")
                    if (token.isNotBlank() && DiscordPresenceManager.isRunning()) {
                        val mediaId = player.currentMediaItem?.mediaId
                        val song = if (mediaId != null) withContext(Dispatchers.IO) { database.song(mediaId).first() } else null
                        val finalSong = song ?: player.currentMetadata?.let { createTransientSongFromMedia(it) }

                        if (canUpdatePresence()) {
                            val success = DiscordPresenceManager.updateNow(
                                context = this@MusicService,
                                token = token,
                                song = finalSong,
                                positionMs = player.currentPosition,
                                isPaused = !player.isPlaying,
                            )
                            if (!success) {
                                Timber.tag("MusicService").w("transition immediate presence update failed — attempting restart")
                                try { DiscordPresenceManager.stop(); DiscordPresenceManager.start(this@MusicService, dataStore.get(DiscordTokenKey, ""), { song }, { player.currentPosition }, { !player.isPlaying }, { getPresenceIntervalMillis(this@MusicService) }) } catch (_: Exception) {}
                            }
                            try {
                                val lbEnabled = dataStore.get(ListenBrainzEnabledKey, false)
                                val lbToken = dataStore.get(ListenBrainzTokenKey, "")
                                if (lbEnabled && !lbToken.isNullOrBlank()) {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            ListenBrainzManager.submitPlayingNow(this@MusicService, lbToken, finalSong, player.currentPosition)
                                        } catch (ie: Exception) {
                                            Timber.tag("MusicService").v(ie, "ListenBrainz playing_now submit failed on transition")
                                        }
                                    }
                                }
                                
                                // Last.fm now playing - handled by ScrobbleManager
                            } catch (_: Exception) {}
                        }
                    }
                } catch (e: Exception) {
                    Timber.tag("MusicService").v(e, "immediate presence update failed on transition")
                }
            }
        }
        if (events.contains(EVENT_TIMELINE_CHANGED) && !isCrossfading) {
            scheduleCrossfade()
        }

        // Also handle immediate update for play state and media item transition events explicitly
        if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
                currentMediaMetadata.value = player.currentMetadata
            }
            // Capture player state on Main thread
            val currentMediaId = player.currentMediaItem?.mediaId
            val currentMetadata = player.currentMetadata
            val currentPosition = player.currentPosition
            val isPlaying = player.isPlaying

            scope.launch {
                try {
                    val token = withContext(Dispatchers.IO) { dataStore.get(DiscordTokenKey, "") }
                    if (token.isNotBlank() && DiscordPresenceManager.isRunning()) {
                        val song = if (currentMediaId != null) withContext(Dispatchers.IO) { database.song(currentMediaId).first() } else null
                        val finalSong = song ?: currentMetadata?.let { createTransientSongFromMedia(it) }

                        if (canUpdatePresence()) {
                            // Run update on IO if possible, assuming updateNow is thread-safe or handles its own threading correctly
                            // If updateNow touches Views, this might break. Assuming it's network/logic.
                            val success = withContext(Dispatchers.IO) {
                                DiscordPresenceManager.updateNow(
                                    context = this@MusicService,
                                    token = token,
                                    song = finalSong,
                                    positionMs = currentPosition,
                                    isPaused = !isPlaying,
                                )
                            }
                            if (!success) {
                                Timber.tag("MusicService").w("isPlaying/mediaTransition immediate presence update failed — restarting manager")
                                if (DiscordPresenceManager.isRunning()) {
                                    try { DiscordPresenceManager.stop(); DiscordPresenceManager.restart() } catch (_: Exception) {}
                                }
                            }
                            try {
                                val lbEnabled = withContext(Dispatchers.IO) { dataStore.get(ListenBrainzEnabledKey, false) }
                                val lbToken = withContext(Dispatchers.IO) { dataStore.get(ListenBrainzTokenKey, "") }
                                if (lbEnabled && !lbToken.isNullOrBlank()) {
                                    scope.launch(Dispatchers.IO) {
                                        try {
                                            ListenBrainzManager.submitPlayingNow(this@MusicService, lbToken, finalSong, currentPosition)
                                        } catch (ie: Exception) {
                                            Timber.tag("MusicService").v(ie, "ListenBrainz playing_now submit failed for isPlaying/mediaTransition")
                                        }
                                    }
                                }
                                
                                // Last.fm now playing - handled by ScrobbleManager
                            } catch (_: Exception) {}
                        }
                    }
                } catch (e: Exception) {
                    Timber.tag("MusicService").v(e, "immediate presence update failed for isPlaying/mediaTransition")
                }
            }
        }

   if (events.containsAny(Player.EVENT_IS_PLAYING_CHANGED)) {
        ensurePresenceManager()
        // Scrobble: Track play/pause state
        scrobbleManager?.onPlayerStateChanged(player.isPlaying, player.currentMetadata, duration = player.duration)
    } else if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
        ensurePresenceManager()
    } else {
        ensurePresenceManager()
    }

    // Persist queue on play/pause so a force-stop right after pausing still restores the correct position
    if (events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED) && player.mediaItemCount > 0) {
        scope.launch(SilentHandler) {
            if (withContext(Dispatchers.IO) { dataStore.get(PersistentQueueKey, true) }) {
                saveQueueToDisk()
            }
        }
    }
  }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        super.onPositionDiscontinuity(oldPosition, newPosition, reason)
        val isSeekDiscontinuity =
            reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
        if (isSeekDiscontinuity) {
            if (!crossfadeHandoffInProgress) {
                cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
            }
        }
        if (!isCrossfading && !crossfadeHandoffInProgress) {
            scheduleCrossfade()
        }

        // A guest scrubbing within the current track produces a seek discontinuity but no
        // item transition, so the onMediaItemTransition path never ran and the seek was
        // never sent. The guest went on showing its own loading indicator forever while the
        // host kept playing from the old position. Forward it like any other guest control.
        if (isSeekDiscontinuity) {
            forwardGuestSeekToHost(newPosition.positionMs)
        }
    }

    /**
     * Sends a guest's in-track seek to the host, unless the seek came from applying a
     * remote state or the room forbids guest control.
     */
    private fun forwardGuestSeekToHost(positionMs: Long) {
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined ?: return
        if (joined.role !is com.shahdullah.nomatune.together.TogetherRole.Guest) return
        if (!joined.roomState.settings.allowGuestsToControlPlayback) return
        if (isTogetherApplyingRemote()) return

        // Show the move on this phone straight away. Without this the guest drags its thumb,
        // the player jumps back to the host's old position on the next frame, and the seek only
        // sticks once the host's answer arrives - which is what made a guest scrub feel like it
        // needed two or three goes. The host's answer still arrives a fraction of a second later
        // and is authoritative; this only fills the gap.
        if (kotlin.math.abs(player.currentPosition - positionMs) > 250L) {
            player.seekTo(positionMs.coerceAtLeast(0L))
        }

        // The echo flags are deliberately NOT consulted here.
        //
        // AwaitingActorEcho is set the moment the host answers a control request and is only
        // cleared 1.5 s later. Checking it meant every scrub made while that timer ran was
        // thrown away silently - the "guest has to try two or three times, and each try costs
        // five to ten seconds" report. togetherSuppressEchoUntilElapsedMs added another 1.2 s
        // window closed for the same reason.
        //
        // Neither guard is needed for a seek. A seek changes no queue row, so it cannot come
        // back as an echo of itself; the only thing these flags must keep out is a seek this
        // phone is currently applying on the host's behalf, which isTogetherApplyingRemote
        // already covers.

        val trackId = player.currentMediaItem?.metadata?.id?.trim().orEmpty()
        requestTogetherControl(
            if (trackId.isBlank()) {
                com.shahdullah.nomatune.together.ControlAction.SeekToIndex(
                    index = player.currentMediaItemIndex.coerceAtLeast(0),
                    positionMs = positionMs.coerceAtLeast(0L),
                )
            } else {
                com.shahdullah.nomatune.together.ControlAction.SeekToTrack(
                    trackId = trackId,
                    positionMs = positionMs.coerceAtLeast(0L),
                )
            },
        )
    }


    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        updateNotification()
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
        if (joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest) {
            if (!isTogetherApplyingRemote()) {
                if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                    scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState) }
                    return
                }
                requestTogetherControl(
                    com.shahdullah.nomatune.together.ControlAction.SetShuffleEnabled(
                        shuffleEnabled = shuffleModeEnabled,
                    ),
                )
            }
            return
        }
        if (shuffleModeEnabled) {
            applyCurrentFirstShuffleOrder()
        }
        
        // Save state when shuffle mode changes - must be on Main thread to access player
        scope.launch {
            if (dataStore.get(PersistentQueueKey, true)) {
                saveQueueToDisk()
            }
        }
        if (!isCrossfading) {
            scheduleCrossfade()
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNotification()
        val joined = togetherSessionState.value as? com.shahdullah.nomatune.together.TogetherSessionState.Joined
        if (joined?.role is com.shahdullah.nomatune.together.TogetherRole.Guest) {
            if (!isTogetherApplyingRemote()) {
                if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                    scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState) }
                    return
                }
                requestTogetherControl(
                    com.shahdullah.nomatune.together.ControlAction.SetRepeatMode(
                        repeatMode = repeatMode,
                    ),
                )
            }
            return
        }
        scope.launch {
            dataStore.edit { settings ->
                settings[RepeatModeKey] = repeatMode
            }
        }
        
        // Save state when repeat mode changes - must be on Main thread to access player
        scope.launch {
            if (dataStore.get(PersistentQueueKey, true)) {
                saveQueueToDisk()
            }
        }
        if (!isCrossfading) {
            scheduleCrossfade()
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        super.onPlayerError(error)
        // Section E: keep the failure in the shareable playback log.
        PlaybackLog.record(
            this,
            player.currentMediaItem?.mediaId,
            error.errorCodeName,
            error.message ?: error.cause?.message,
        )
        val snapshot =
            capturePlaybackRecoverySnapshot() ?: run {
                if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
                    skipOnError()
                } else {
                    stopOnError()
                }
                return
            }
        playbackErrorRecoveryJob?.cancel()
        playbackErrorRecoveryJob = scope.launch {
            handlePlaybackError(error, snapshot)
        }
    }

    private suspend fun handlePlaybackError(
        error: PlaybackException,
        recoverySnapshot: PlaybackRecoverySnapshot,
    ) {
        val currentMediaId = recoverySnapshot.mediaId
        val isLocalMedia =
            currentMediaId.isLocalMediaId() ||
                player.currentMediaItem?.localConfiguration?.uri?.shouldBypassPlayerCache() == true

        val (isFullyDownloadedMedia, hasAnyCachedData) =
            withContext(Dispatchers.IO) {
                if (isLocalMedia || currentMediaId in cacheBypassMediaIds) {
                    false to false
                } else {
                    runCatching {
                        downloadCache.isFullyCached(currentMediaId) to
                            (downloadCache.getCachedSpans(currentMediaId).isNotEmpty() ||
                                playerCache.getCachedSpans(currentMediaId).isNotEmpty())
                    }.getOrDefault(false to true)
                }
            }

        if (player.currentMediaItem?.mediaId != currentMediaId || player.playerError !== error) return

        if (error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND) {
            withContext(Dispatchers.IO) {
                runCatching { downloadCache.removeResource(currentMediaId) }
                runCatching { playerCache.removeResource(currentMediaId) }
            }
        }

        if (!isLocalMedia && isCacheCorruptionError(error, hasAnyCachedData)) {
            if (!isCurrentlyNetworkConnected()) {
                waitOnNetworkError()
                return
            }
            if (cacheBypassMediaIds.add(currentMediaId)) {
                Timber.tag("MusicService").w(
                    error,
                    "Retrying %s from network after damaged or mismatched cache span",
                    currentMediaId,
                )
                playbackUrlCache.remove(currentMediaId)
                resolveAudioStream.invalidate(currentMediaId)
                YTPlayerUtils.invalidateCachedStreamUrls(currentMediaId)
                withContext(Dispatchers.IO) {
                    runCatching { playerCache.removeResource(currentMediaId) }
                }
                if (player.currentMediaItem?.mediaId != currentMediaId || player.playerError !== error) return
                val retrySnapshot = capturePlaybackRecoverySnapshot() ?: recoverySnapshot
                player.stop()
                if (preparePlaybackFromSnapshot(retrySnapshot)) return
            }
        }

        val isConnectionError =
            (error.cause?.cause is PlaybackException) &&
                (error.cause?.cause as PlaybackException).errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED

        if (!isLocalMedia && !isFullyDownloadedMedia && (!isCurrentlyNetworkConnected() || isConnectionError)) {
            waitOnNetworkError()
            return
        }

        if (!isLocalMedia &&
            !isFullyDownloadedMedia &&
            error.isTransientNetworkFailure() &&
            retryPlaybackAfterNetworkFailure(currentMediaId, isFullyDownloadedMedia)
        ) {
            return
        }

        val retryableStreamFailure = findRetryableStreamFailure(error)
        if (retryableStreamFailure != null) {
            if (retryPlaybackAfterStreamFailure(currentMediaId, isFullyDownloadedMedia, retryableStreamFailure)) {
                return
            }
        }

        if (!isLocalMedia && !isFullyDownloadedMedia && YTPlayerUtils.isBotDetectionException(error)) {
            playbackUrlCache.remove(currentMediaId)
            resolveAudioStream.invalidate(currentMediaId)
            resolveAudioStream.invalidateSession()
            YTPlayerUtils.invalidateCachedStreamUrls(currentMediaId)
            YTPlayerUtils.clearPlaybackAuthCaches()
            if (playbackStreamRecoveryTracker.registerRetryAttempt(currentMediaId)) {
                Timber.tag("MusicService").i("Retrying playback for %s after bot-detection source error", currentMediaId)
                if (preparePlaybackFromSnapshot(capturePlaybackRecoverySnapshot() ?: recoverySnapshot)) return
            }
        }

        if (!isLocalMedia && !isFullyDownloadedMedia && YTPlayerUtils.isBadStreamPlayerResponseException(error)) {
            playbackUrlCache.remove(currentMediaId)
            resolveAudioStream.invalidate(currentMediaId)
            YTPlayerUtils.invalidateCachedStreamUrls(currentMediaId)
            if (playbackStreamRecoveryTracker.registerRetryAttempt(currentMediaId)) {
                withContext(Dispatchers.IO) {
                    runCatching { YTPlayerUtils.recoverFromBadStreamPlayerResponse(currentMediaId) }
                }
                if (player.currentMediaItem?.mediaId != currentMediaId || player.playerError !== error) return
                Timber.tag("MusicService").i("Retrying playback for %s after refreshing stream session", currentMediaId)
                if (preparePlaybackFromSnapshot(capturePlaybackRecoverySnapshot() ?: recoverySnapshot)) return
            }
        }

        if (!isLocalMedia && !isFullyDownloadedMedia && isRetryableRemoteParserFailure(error)) {
            playbackUrlCache.remove(currentMediaId)
            resolveAudioStream.invalidate(currentMediaId)
            YTPlayerUtils.invalidateCachedStreamUrls(currentMediaId)
            if (playbackStreamRecoveryTracker.registerRetryAttempt(currentMediaId)) {
                Timber.tag("MusicService").i(
                    "Retrying playback for %s after parser source error %d",
                    currentMediaId,
                    error.errorCode,
                )
                if (preparePlaybackFromSnapshot(capturePlaybackRecoverySnapshot() ?: recoverySnapshot)) return
            }
        }

        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            skipOnError()
        } else {
            stopOnError()
        }
    }

    private suspend fun trimPlayerCacheToBytes(limitBytes: Long) {
        if (limitBytes <= 0L) return

        withContext(Dispatchers.IO) {
            val cacheDir = StorageLocationRepository.cacheDirectory(this@MusicService, StorageFolderKind.SONG_CACHE)
            val currentSpace = runCatching { playerCache.cacheSpace }.getOrNull() ?: 0L
            var totalBytes = if (currentSpace > 0L) currentSpace else cacheDir.directorySizeBytes()
            if (totalBytes <= limitBytes) return@withContext

            data class Candidate(
                val key: String,
                val lastTouchTimestamp: Long,
                val sizeBytes: Long,
            )

            val candidates =
                runCatching {
                    playerCache.keys.mapNotNull { key ->
                        runCatching {
                            val spans = playerCache.getCachedSpans(key)
                            if (spans.isEmpty()) return@runCatching null
                            val oldestTouch = spans.minOf { it.lastTouchTimestamp }
                            val sizeBytes = spans.sumOf { it.length }
                            Candidate(key = key, lastTouchTimestamp = oldestTouch, sizeBytes = sizeBytes)
                        }.getOrNull()
                    }.sortedBy { it.lastTouchTimestamp }
                }.getOrNull().orEmpty()

            for (candidate in candidates) {
                if (totalBytes <= limitBytes) break
                val removedSize = candidate.sizeBytes.coerceAtLeast(0L)
                runCatching { playerCache.removeResource(candidate.key) }
                totalBytes -= removedSize
            }
        }
    }

    private fun Cache.isFullyCached(mediaId: String): Boolean {
        val contentLength = ContentMetadata.getContentLength(getContentMetadata(mediaId))
        return contentLength > 0L && isCached(mediaId, 0L, contentLength)
    }

    private fun createPlayerCacheDataSourceFactory(cacheWriteEnabled: Boolean): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(playerCache)
            .setUpstreamDataSourceFactory(createResolvedUpstreamDataSourceFactory())
            .apply {
                if (!cacheWriteEnabled) {
                    setCacheWriteDataSinkFactory(null)
                }
            }
            .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)

    private fun createDataSourceFactory(): DataSource.Factory {
        val downloadedFactory =
            CacheDataSource
                .Factory()
                .setCache(downloadCache)
                .setCacheWriteDataSinkFactory(null)
        val streamingFactory =
            DataSource.Factory {
                createPlayerCacheDataSourceFactory(
                    cacheWriteEnabled = !isLowDataModeActive(),
                ).createDataSource()
            }
        val directFactory = createResolvedUpstreamDataSourceFactory()

        return DataSource.Factory {
            SchemeRoutingDataSource { dataSpec ->
                val mediaId = dataSpec.key
                when {
                    dataSpec.uri.shouldBypassPlayerCache() || (mediaId != null && mediaId in cacheBypassMediaIds) ->
                        directFactory
                    else -> {
                        if (mediaId != null) {
                            scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                        }
                        if (mediaId != null && downloadCache.isFullyCached(mediaId)) {
                            downloadedFactory
                        } else {
                            streamingFactory
                        }
                    }
                }
            }
        }
    }

    private fun createResolvedUpstreamDataSourceFactory(): DataSource.Factory {
        val httpFactory =
            OkHttpDataSource.Factory(
                PlaybackHttpClient(this, mediaOkHttpClient),
            )
        val chunkedFactory =
            DataSource.Factory {
                ChunkedDataSource(httpFactory.createDataSource(), CHUNK_LENGTH)
            }
        val mediaFactory = DefaultDataSource.Factory(this, chunkedFactory)
        return ResolvingDataSource.Factory(mediaFactory, ::resolvePlaybackDataSpec)
    }

    private fun YTPlayerUtils.PlaybackData.toResolvedAudioStream(): ResolvedAudioStream =
        ResolvedAudioStream(
            url = streamUrl,
            requestHeaders = emptyMap(),
            formatId = format.itag,
            mimeType = format.mimeType.substringBefore(";"),
            codecs =
                format.mimeType
                    .substringAfter("codecs=", "")
                    .removeSurrounding("\"")
                    .substringBefore("\""),
            bitrate = format.bitrate,
            sampleRate = format.audioSampleRate,
            contentLength = format.contentLength ?: 0L,
            expiresAtMs = System.currentTimeMillis() + (streamExpiresInSeconds * 1000L),
            authFingerprint = authFingerprint,
            source = StreamSource.YOUTUBEI,
            title = videoDetails?.title,
            durationSeconds = videoDetails?.lengthSeconds?.toIntOrNull(),
            thumbnailUrl = videoDetails?.thumbnail?.thumbnails?.lastOrNull()?.url,
            loudnessDb = audioConfig?.loudnessDb,
            perceptualLoudnessDb = audioConfig?.perceptualLoudnessDb,
            playbackTrackingUrl = playbackTracking?.remotePlaybackTrackingUrl(),
        )

    private fun resolvePlaybackDataSpec(dataSpec: DataSpec): DataSpec {
        if (dataSpec.uri.shouldBypassYouTubeResolver()) {
            return dataSpec
        }
        val mediaId = dataSpec.key ?: return dataSpec
        val storedFormat =
            runBlocking(Dispatchers.IO) {
                database.format(mediaId).first()
            }
        val cachedMetadata =
            if (mediaId !in cacheBypassMediaIds && playerCache.getCachedSpans(mediaId).isNotEmpty()) {
                playerCache.getContentMetadata(mediaId)
            } else {
                null
            }
        val pinnedFormatId =
            cachedMetadata?.let { metadata ->
                metadata.get(PLAYBACK_FORMAT_ID_METADATA_KEY, -1L).toInt().takeIf { it > 0 }
                    ?: storedFormat?.itag?.takeIf { it > 0 }
            }

        // Single-pass stream resolution, the same shape upstream uses: the youtubei
        // resolver owns client rotation, PoToken minting and account recovery.
        // Resolving twice (resolver first, then YTPlayerUtils) handed ExoPlayer a
        // URL minted in a different request than the one the PoToken / cver binding
        // was issued for - which produced HTTP 403 "No stream available" on tracks
        // that had just resolved successfully.
        val lowDataModeActive = isLowDataModeActive()
        var resolvedRequestHeaders: Map<String, String> = emptyMap()
        // Section E: how long does minting a stream URL actually take?
        val resolveStartedAt = android.os.SystemClock.elapsedRealtime()
        val resolved =
            runCatching {
                resolveAudioStream
                    .resolveBlocking(
                        AudioStreamRequest(
                            mediaId = mediaId,
                            quality = if (lowDataModeActive) AudioQuality.LOW else audioQuality,
                            networkMetered = lowDataModeActive,
                            purpose = StreamPurpose.PLAYBACK,
                            authState = YouTube.currentPlaybackAuthState(),
                            pinnedFormatId = pinnedFormatId,
                            allowModules = false,
                        ),
                    ).also { stream -> resolvedRequestHeaders = stream.requestHeaders }
            }.getOrElse { throwable ->
                if (throwable is CancellationException) throw throwable
                PlaybackLog.record(
                    this@MusicService,
                    mediaId,
                    "STREAM_RESOLVE_FAILED",
                    "${throwable.javaClass.simpleName} after " +
                        "${android.os.SystemClock.elapsedRealtime() - resolveStartedAt}ms",
                )
                when {
                    throwable is YTPlayerUtils.InvalidPlaybackLoginContextException -> {
                        promptLoginRecovery(mediaId, throwable.targetUrl)
                        throw IOException(
                            getString(R.string.playback_requires_youtube_music_login_refresh),
                            throwable,
                        )
                    }

                    throwable is YTPlayerUtils.LoginRequiredForPlaybackException -> {
                        throw IOException(
                            getString(R.string.playback_requires_youtube_music_confirmation),
                            throwable,
                        )
                    }

                    throwable is YTPlayerUtils.BotDetectionPlaybackException -> {
                        throw IOException(
                            getString(R.string.error_no_stream),
                            throwable,
                        )
                    }

                    throwable is YTPlayerUtils.BadStreamPlayerResponseException -> {
                        throw DataSourceException(
                            getString(R.string.error_no_stream),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                        )
                    }

                    throwable is PlaybackException -> {
                        throw DataSourceException(
                            throwable.message,
                            throwable,
                            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                        )
                    }

                    throwable is ConnectException || throwable is UnknownHostException -> {
                        throw DataSourceException(
                            getString(R.string.error_no_internet),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                        )
                    }

                    throwable.isRequestTimeout() -> {
                        throw DataSourceException(
                            getString(R.string.error_timeout),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                        )
                    }

                    throwable is IOException -> throw throwable

                    else -> {
                        throw DataSourceException(
                            getString(R.string.error_unknown),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
                        )
                    }
                }
            }
        PlaybackLog.record(
            this,
            mediaId,
            "STREAM_RESOLVE_OK",
            "${android.os.SystemClock.elapsedRealtime() - resolveStartedAt}ms",
        )

        resolved.playbackTrackingUrl
            ?.takeIf { it.isNotBlank() }
            ?.let { remotePlaybackTrackingUrlCache[mediaId] = it }

        val loudnessDb = resolved.loudnessDb ?: storedFormat?.loudnessDb
        val perceptualLoudnessDb = resolved.perceptualLoudnessDb ?: storedFormat?.perceptualLoudnessDb
        val resolvedContentLength = resolved.contentLength.takeIf { it > 0L } ?: 0L
        val resolvedCodecs = resolved.codecs.ifBlank { storedFormat?.codecs.orEmpty() }
        resolvedContentLength.takeIf { it > 0L }?.let { contentLengthCache[mediaId] = it }

        val cachedContentLength = cachedMetadata?.let(ContentMetadata::getContentLength)
        if (cachedMetadata != null &&
            ((pinnedFormatId != null && resolved.formatId > 0 && resolved.formatId != pinnedFormatId) ||
                (cachedContentLength != null && cachedContentLength > 0L &&
                    resolvedContentLength > 0L && cachedContentLength != resolvedContentLength))
        ) {
            throw Cache.CacheException("Cached audio does not match the resolved stream")
        }
        if (mediaId !in cacheBypassMediaIds) {
            val mutations =
                ContentMetadataMutations()
                    .set(PLAYBACK_FORMAT_ID_METADATA_KEY, resolved.formatId.toLong())
            if (resolvedContentLength > 0L) {
                ContentMetadataMutations.setContentLength(mutations, resolvedContentLength)
            }
            playerCache.applyContentMetadataMutations(mediaId, mutations)
        }

        val formatEntity =
            FormatEntity(
                id = mediaId,
                itag = resolved.formatId.takeIf { it > 0 } ?: storedFormat?.itag ?: -1,
                mimeType = resolved.mimeType.substringBefore(";"),
                codecs = resolvedCodecs,
                bitrate = resolved.bitrate.takeIf { it > 0 } ?: storedFormat?.bitrate ?: 0,
                sampleRate = resolved.sampleRate ?: storedFormat?.sampleRate,
                contentLength = resolvedContentLength,
                loudnessDb = loudnessDb,
                perceptualLoudnessDb = perceptualLoudnessDb,
                playbackUrl = resolved.playbackTrackingUrl ?: storedFormat?.playbackUrl,
            )

        scope.launch {
            if (currentMediaMetadata.value?.id == mediaId &&
                dataStore.get(AudioNormalizationKey, true)
            ) {
                normalizeFactor.value = calculateAudioNormalizationFactor(formatEntity, normalizeAudio = true)
            }
        }

        database.query {
            upsert(formatEntity)
        }
        scope.launch(Dispatchers.IO) {
            recoverSong(
                mediaId = mediaId,
                durationSecondsHint = resolved.durationSeconds,
            )
        }

        val resolvedDataSpec =
            dataSpec
                .buildUpon()
                .setUri(resolved.url.toUri())
                .setHttpRequestHeaders(dataSpec.httpRequestHeaders + resolved.requestHeaders)
                .build()
        if (resolvedContentLength > 0L && dataSpec.position == resolvedContentLength) {
            return resolvedDataSpec.buildUpon().setLength(C.LENGTH_UNSET.toLong()).build()
        }
        val remainingLength = (resolvedContentLength - dataSpec.position).takeIf { resolvedContentLength > 0L && it > 0L }
        val length =
            remainingLength?.let { remaining ->
                if (dataSpec.length == C.LENGTH_UNSET.toLong()) remaining else minOf(dataSpec.length, remaining)
            }
        return length?.let { resolvedDataSpec.subrange(0L, it) } ?: resolvedDataSpec
    }

    private suspend fun resolveHiResLosslessPlayback(mediaId: String): Result<YTPlayerUtils.PlaybackData> =
        runCatching {
            val song = database.song(mediaId).first()
            val mediaItem = withContext(Dispatchers.Main) {
                player.findNextMediaItemById(mediaId)
                    ?: player.currentMediaItem?.takeIf { it.mediaId == mediaId }
            }
            val mediaMetadata = mediaItem?.metadata
            val mediaItemMetadata = mediaItem?.mediaMetadata
            val title =
                song?.song?.title?.takeIf { it.isNotBlank() }
                    ?: mediaMetadata?.title?.takeIf { it.isNotBlank() }
                    ?: mediaItemMetadata?.title?.toString()?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Missing track title for external stream lookup")
            val artists =
                song?.artists?.map { it.name }
                    ?.filter { it.isNotBlank() }
                    ?.takeIf { it.isNotEmpty() }
                    ?: mediaMetadata?.artists?.map { it.name }?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }
                    ?: mediaItemMetadata?.artist?.toString()
                        ?.split(',', '&')
                        ?.mapNotNull { it.trim().takeIf(String::isNotEmpty) }
                        .orEmpty()
            val durationSeconds =
                song?.song?.duration?.takeIf { it > 0 }
                    ?: mediaMetadata?.duration?.takeIf { it > 0 }

            HiResLosslessPlaybackResolver
                .resolve(
                    HiResLosslessPlaybackResolver.TrackIdentity(
                        title = title,
                        artists = artists,
                        durationSeconds = durationSeconds,
                    )
                ).getOrThrow()
        }

    private fun isCurrentlyNetworkConnected(): Boolean =
        runCatching { connectivityObserver.isCurrentlyConnected() }
            .getOrDefault(isNetworkConnected.value)

    private fun resolveCachedOnlyDataSpec(
        dataSpec: DataSpec,
        mediaId: String,
        knownContentLength: Long?,
    ): DataSpec? {
        val requestedLength =
            when {
                dataSpec.length > 0L -> dataSpec.length
                knownContentLength != null && knownContentLength > dataSpec.position ->
                    knownContentLength - dataSpec.position
                else -> CHUNK_LENGTH
            }

        val cachedLength =
            getContinuousCachedLength(
                mediaId = mediaId,
                position = dataSpec.position,
                requestedLength = requestedLength,
            )

        if (cachedLength <= 0L) return null

        return dataSpec.subrange(0L, cachedLength)
    }

    private fun getContinuousCachedLength(
        mediaId: String,
        position: Long,
        requestedLength: Long,
    ): Long {
        val targetEnd = position.saturatingAdd(requestedLength)
        var cursor = position
        val spans =
            (runCatching { downloadCache.getCachedSpans(mediaId).toList() }.getOrNull().orEmpty() +
                runCatching { playerCache.getCachedSpans(mediaId).toList() }.getOrNull().orEmpty())
                .asSequence()
                .filter { span -> span.position.saturatingAdd(span.length) > position }
                .sortedBy { span -> span.position }
                .toList()

        for (span in spans) {
            if (span.position > cursor) break
            val spanEnd = span.position.saturatingAdd(span.length)
            if (spanEnd > cursor) {
                cursor = minOf(spanEnd, targetEnd)
                if (cursor >= targetEnd) break
            }
        }

        return (cursor - position).coerceAtLeast(0L)
    }

    private fun Long.saturatingAdd(value: Long): Long {
        if (value <= 0L) return this
        val result = this + value
        return if (result < this) Long.MAX_VALUE else result
    }

    private fun Uri.shouldBypassYouTubeResolver(): Boolean {
        val normalizedScheme = scheme?.lowercase(Locale.US)
        return normalizedScheme == "content" ||
            normalizedScheme == "file" ||
            normalizedScheme == "android.resource" ||
            normalizedScheme == "http" ||
            normalizedScheme == "https"
    }

    private fun Uri.shouldBypassPlayerCache(): Boolean {
        val normalizedScheme = scheme?.lowercase(Locale.US)
        return normalizedScheme == "content" ||
            normalizedScheme == "file" ||
            normalizedScheme == "android.resource"
    }

    private fun deviceSupportsMimeType(mimeType: String): Boolean {
        return runCatching {
            val codecList = MediaCodecList(MediaCodecList.ALL_CODECS)
            codecList.codecInfos.any { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
            }
        }.getOrDefault(false)
    }

    private fun createMediaSourceFactory() =
        DefaultMediaSourceFactory(
            createDataSourceFactory(),
            DefaultExtractorsFactory(),
        )

    private class SchemeRoutingDataSource(
        private val selectFactory: (DataSpec) -> DataSource.Factory,
    ) : DataSource {
        private val transferListeners = mutableListOf<TransferListener>()
        private var delegate: DataSource? = null

        override fun addTransferListener(transferListener: TransferListener) {
            transferListeners += transferListener
            delegate?.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val selectedDataSource = selectFactory(dataSpec).createDataSource()
            transferListeners.forEach(selectedDataSource::addTransferListener)
            delegate = selectedDataSource
            return selectedDataSource.open(dataSpec)
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            checkNotNull(delegate).read(buffer, offset, length)

        override fun getUri(): Uri? = delegate?.uri

        override fun getResponseHeaders(): Map<String, List<String>> = delegate?.responseHeaders ?: emptyMap()

        override fun close() {
            delegate?.close()
            delegate = null
        }
    }

    private fun updateAudioOffload(enabled: Boolean) {
        val effectiveEnabled = enabled && !crossfadeEnabled
        runCatching {
            val builder = player.trackSelectionParameters.buildUpon()
            val audioOffloadPrefsClass = Class.forName("androidx.media3.common.AudioOffloadPreferences")
            val audioOffloadPrefsBuilderClass = Class.forName("androidx.media3.common.AudioOffloadPreferences\$Builder")

            val modeFieldName = if (effectiveEnabled) "AUDIO_OFFLOAD_MODE_ENABLED" else "AUDIO_OFFLOAD_MODE_DISABLED"
            val mode = audioOffloadPrefsClass.getField(modeFieldName).getInt(null)

            val prefsBuilder = audioOffloadPrefsBuilderClass.getDeclaredConstructor().newInstance()
            audioOffloadPrefsBuilderClass.getMethod("setAudioOffloadMode", Int::class.javaPrimitiveType).invoke(prefsBuilder, mode)
            val prefs = audioOffloadPrefsBuilderClass.getMethod("build").invoke(prefsBuilder)

            val setMethod =
                builder.javaClass.methods.firstOrNull { method ->
                    method.name == "setAudioOffloadPreferences" && method.parameterTypes.size == 1
                }
            if (setMethod != null) {
                setMethod.invoke(builder, prefs)
                player.trackSelectionParameters = builder.build()
            }
        }
        player.setOffloadEnabled(effectiveEnabled)
    }

    private fun updateWakeLock() {
        val wl = wakeLock ?: return
        val shouldHold = wakelockEnabled && player.isPlaying
        if (shouldHold && !wl.isHeld) {
            wl.acquire()
        } else if (!shouldHold && wl.isHeld) {
            wl.release()
        }
    }

    private fun createPrimaryLoadControl(): DefaultLoadControl =
        DefaultLoadControl
            .Builder()
            .setBufferDurationsMs(
                PRIMARY_MIN_BUFFER_MS,
                PRIMARY_MAX_BUFFER_MS,
                PRIMARY_BUFFER_FOR_PLAYBACK_MS,
                PRIMARY_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

    private fun createCrossfadeLoadControl(): DefaultLoadControl =
        DefaultLoadControl
            .Builder()
            .setBufferDurationsMs(
                CROSSFADE_MIN_BUFFER_MS,
                CROSSFADE_MAX_BUFFER_MS,
                CROSSFADE_MIN_BUFFER_BEFORE_START_MS.toInt(),
                CROSSFADE_MIN_BUFFER_BEFORE_START_MS.toInt(),
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

    private fun createRenderersFactory() =
        object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ) = DefaultAudioSink
                .Builder(context)
                .setEnableFloatOutput(false)
                .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                .setAudioProcessorChain(
                    DefaultAudioSink.DefaultAudioProcessorChain(
                        SilenceSkippingAudioProcessor(
                            1_500_000L,
                            0.35f,
                            500_000L,
                            10,
                            150.toShort(),
                        ),
                        SonicAudioProcessor(),
                    ),
                ).build()
        }

    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats,
    ) {
        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem
        val mediaId = mediaItem.mediaId
        val thresholdMs = historyThresholdMs()
        val pendingSession = popPendingHistoryFinalization(mediaId)
        val alreadyPersistedForSession = pendingSession?.eventId != null || pendingSession?.remoteRegistered == true
        val reachedHistoryThreshold = playbackStats.totalPlayTimeMs >= thresholdMs &&
            !dataStore.get(PauseListenHistoryKey, false)
        val shouldPersistHistory = alreadyPersistedForSession || reachedHistoryThreshold

        if (shouldPersistHistory) {
            ioScope.launch {
                val pendingResult = pendingSession?.let { session ->
                    historyRecordingJobs[session.sessionToken]
                        ?.let { deferred ->
                            runCatching { deferred.await() }
                                .onFailure(::reportException)
                                .getOrNull()
                        }
                        ?.let { result ->
                            session.copy(
                                eventId = result.eventId ?: session.eventId,
                                remoteRegistered = session.remoteRegistered || result.remoteRegistered,
                            )
                        }
                        ?: session
                }

                val fallbackMetadata = mediaItem.metadata
                val eventId = pendingResult?.eventId ?: insertPlaybackHistoryEvent(
                    mediaId = mediaId,
                    playTimeMs = playbackStats.totalPlayTimeMs,
                    mediaMetadata = fallbackMetadata,
                )

                if (eventId != null) {
                    runCatching {
                        database.updateEventPlayTime(eventId, playbackStats.totalPlayTimeMs)
                    }.onFailure(::reportException)
                }

                try {
                    database.withTransaction {
                        incrementTotalPlayTime(mediaId, playbackStats.totalPlayTimeMs)
                    }
                } catch (_: SQLException) {
                } catch (throwable: Throwable) {
                    reportException(throwable)
                }

                if (pendingResult?.remoteRegistered != true) {
                    registerRemotePlaybackHistory(mediaId)
                }
            }

            ioScope.launch {
                try {
                    val song = database.song(mediaId).first()
                        ?: return@launch

                    val lbEnabled = dataStore.get(ListenBrainzEnabledKey, false)
                    val lbToken = dataStore.get(ListenBrainzTokenKey, "")
                    if (lbEnabled && !lbToken.isNullOrBlank()) {
                        val endMs = System.currentTimeMillis()
                        val startMs = endMs - playbackStats.totalPlayTimeMs
                        try {
                            ListenBrainzManager.submitFinished(this@MusicService, lbToken, song, startMs, endMs)
                        } catch (ie: Exception) {
                            Timber.tag("MusicService").v(ie, "ListenBrainz finished submit failed")
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    // Create a transient Song object from current Player MediaMetadata when the DB doesn't have it.
    private fun createTransientSongFromMedia(media: com.shahdullah.nomatune.models.MediaMetadata): Song {
        val songEntity = SongEntity(
            id = media.id,
            title = media.title,
            duration = media.duration,
            thumbnailUrl = media.thumbnailUrl,
            albumId = media.album?.id,
            albumName = media.album?.title,
            explicit = media.explicit,
        )

        val artists = media.artists.map { artist ->
            ArtistEntity(
                id = artist.id ?: "LA_unknown_${artist.name}",
                name = artist.name,
                thumbnailUrl = if (!artist.thumbnailUrl.isNullOrBlank()) artist.thumbnailUrl else media.thumbnailUrl,
            )
        }

        val album = media.album?.let { alb ->
            AlbumEntity(
                id = alb.id,
                playlistId = null,
                title = alb.title,
                year = null,
                thumbnailUrl = media.thumbnailUrl,
                themeColor = null,
                songCount = 1,
                duration = media.duration,
            )
        }

        return Song(
            song = songEntity,
            artists = artists,
            album = album,
            format = null,
        )
    }

    private inline fun <reified T> readPersistentObject(fileName: String): T? {
        val persistentFile = filesDir.resolve(fileName)
        if (!persistentFile.exists() || !persistentFile.isFile) return null

        return synchronized(persistentStateLock) {
            runCatching {
                persistentFile.inputStream().use { fis ->
                    ObjectInputStream(fis).use { input ->
                        val payload = input.readObject()
                        check(payload is T) { "Unexpected persistent payload type for $fileName" }
                        payload
                    }
                }
            }.onFailure {
                Timber.tag(TAG).w(it, "Failed to read persistent file: $fileName")
            }.getOrNull()
        }
    }

    private fun clearPersistedQueueFiles() {
        persistentSaveGeneration.incrementAndGet()
        synchronized(persistentStateLock) {
            listOf(
                PERSISTENT_QUEUE_FILE,
                PERSISTENT_PLAYER_STATE_FILE,
                PERSISTENT_AUTOMIX_FILE,
            ).forEach { fileName ->
                val persistentFile = filesDir.resolve(fileName)
                val tempFile = filesDir.resolve("$fileName.tmp")
                runCatching {
                    if (persistentFile.exists() && !persistentFile.delete()) {
                        Timber.tag(TAG).w("Failed to delete persistent file: $fileName")
                    }
                    if (tempFile.exists() && !tempFile.delete()) {
                        Timber.tag(TAG).w("Failed to delete temporary persistent file: $fileName")
                    }
                }.onFailure {
                    Timber.tag(TAG).w(it, "Failed to clear persistent file: $fileName")
                }
            }
        }
    }

    private fun writePersistentObject(fileName: String, payload: Serializable) {
        val persistentFile = filesDir.resolve(fileName)
        val tempFile = filesDir.resolve("$fileName.tmp")

        synchronized(persistentStateLock) {
            runCatching {
                FileOutputStream(tempFile).use { fos ->
                    ObjectOutputStream(fos).use { output ->
                        output.writeObject(payload)
                        output.flush()
                    }
                }

                if (!tempFile.renameTo(persistentFile)) {
                    if (persistentFile.exists() && !persistentFile.delete()) {
                        error("Could not replace $fileName")
                    }
                    if (!tempFile.renameTo(persistentFile)) {
                        error("Could not atomically move $fileName")
                    }
                }
            }.onFailure {
                runCatching { tempFile.delete() }
                reportException(it)
            }
        }
    }

    private fun MediaItem.toPersistableMetadata(): com.shahdullah.nomatune.models.MediaMetadata? {
        val tagged = metadata
        if (tagged != null) return tagged

        val id =
            mediaId.trim().ifBlank {
                localConfiguration?.uri?.toString()?.trim().orEmpty()
            }.takeIf { it.isNotBlank() } ?: return null

        val title =
            mediaMetadata.title?.toString()?.trim().takeIf { !it.isNullOrBlank() }
                ?: id

        val artistText =
            mediaMetadata.artist?.toString()?.trim().takeIf { !it.isNullOrBlank() }
                ?: mediaMetadata.subtitle?.toString()?.trim().takeIf { !it.isNullOrBlank() }

        val artists =
            artistText
                ?.split(",")
                ?.mapNotNull { it.trim().takeIf(String::isNotBlank) }
                ?.map { name -> com.shahdullah.nomatune.models.MediaMetadata.Artist(id = null, name = name) }
                .orEmpty()

        val thumbnailUrl = mediaMetadata.artworkUri?.toString()
        val albumTitle = mediaMetadata.albumTitle?.toString()?.trim().takeIf { !it.isNullOrBlank() }
        val album =
            albumTitle?.let { titleValue ->
                com.shahdullah.nomatune.models.MediaMetadata.Album(id = titleValue, title = titleValue)
            }

        return com.shahdullah.nomatune.models.MediaMetadata(
            id = id,
            title = title,
            artists = artists,
            duration = -1,
            thumbnailUrl = thumbnailUrl,
            album = album,
            explicit = false,
            liked = false,
            likedDate = null,
            inLibrary = null,
        )
    }

    private suspend fun saveQueueToDisk() {
        val saveGeneration = persistentSaveGeneration.get()
        val snapshot =
            withContext(Dispatchers.Main.immediate) {
                if (
                    saveGeneration != persistentSaveGeneration.get() ||
                    isRestoringPersistentState ||
                    isHydratingRestoredQueue
                ) {
                    return@withContext null
                }

                val entrySnapshot = player.mediaItems.mapNotNull { item -> item.toPersistableMetadata()?.let { it to item } }
                val mediaItemsSnapshot = entrySnapshot.map { it.first }
                if (mediaItemsSnapshot.isEmpty()) return@withContext null

                val currentMediaItemIndex = player.currentMediaItemIndex
                val currentPosition = player.currentPosition
                val persistQueue = currentQueue.toPersistQueue(
                    title = queueTitle,
                    items = mediaItemsSnapshot,
                    mediaItemIndex = currentMediaItemIndex,
                    position = currentPosition,
                ).copy(
                    entryMetadata = entrySnapshot.map { (_, item) ->
                        PersistQueueEntry(item.queueEntryId ?: java.util.UUID.randomUUID().toString(), item.isQueueRecommendation)
                    },
                    recommendationData = recommendationQueue?.let { queue ->
                        QueueData.YouTubeData(
                            videoId = queue.endpoint.videoId,
                            playlistId = queue.endpoint.playlistId,
                            endpointParams = queue.endpoint.params,
                            followAutomixPreview = queue.followAutomixPreview,
                            continuation = queue.continuation,
                        )
                    },
                )
                val persistPlayerState = PersistPlayerState(
                    playWhenReady = player.playWhenReady,
                    repeatMode = player.repeatMode,
                    shuffleModeEnabled = player.shuffleModeEnabled,
                    volume = playerVolume.value,
                    currentPosition = currentPosition,
                    currentMediaItemIndex = currentMediaItemIndex,
                    playbackState = player.playbackState,
                )

                persistQueue to persistPlayerState
            } ?: return

        withContext(Dispatchers.IO) {
            if (saveGeneration != persistentSaveGeneration.get()) return@withContext
            writePersistentObject(PERSISTENT_QUEUE_FILE, snapshot.first)
            if (saveGeneration != persistentSaveGeneration.get()) return@withContext
            writePersistentObject(PERSISTENT_PLAYER_STATE_FILE, snapshot.second)
        }
    }


    override fun onDestroy() {
        super.onDestroy()
        cancelCrossfade(resetVolume = false, resetPauseAtEnd = true)
        audioRouteRecoveryJob?.cancel()
        if (audioDeviceCallbackRegistered) {
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
            audioDeviceCallbackRegistered = false
        }
        unregisterBluetoothReceiver()
        unregisterMuteRecoveryObserver()
        try {
            scope.launch { stopTogetherInternal() }
        } catch (_: Exception) {}
        try {
            DiscordPresenceManager.stop()
        } catch (_: Exception) {}
        try {
            connectivityObserver.unregister()
        } catch (_: Exception) {}
        abandonAudioFocus()
        try {
            releaseAudioEffects()
        } catch (_: Exception) {}
        try {
            if (dataStore.get(PersistentQueueKey, true) && player.mediaItemCount > 0) {
                runBlocking {
                    saveQueueToDisk()
                }
            }
        } catch (_: Exception) {}
        try {
            mediaSession.release()
        } catch (_: Exception) {}
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        try {
            player.removeListener(this)
            player.removeListener(sleepTimer)
            player.release()
        } catch (_: Exception) {}
        scopeJob.cancel()
    }

    override fun onBind(intent: Intent?): android.os.IBinder? {
        hasBoundClients = true
        cancelIdleStop()
        val result = super.onBind(intent) ?: binder
        if (player.mediaItemCount > 0 && player.currentMediaItem != null) {
            currentMediaMetadata.value = player.currentMetadata
            scope.launch {
                delay(50)
                updateNotification()
            }
        }
        return result
    }

    override fun onUnbind(intent: Intent?): Boolean {
        hasBoundClients = false
        scheduleStopIfIdle()
        return super.onUnbind(intent)
    }

    override fun onRebind(intent: Intent?) {
        hasBoundClients = true
        cancelIdleStop()
        super.onRebind(intent)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // When the user clears the app from Recents, ensure we clear Discord rich presence
        try { DiscordPresenceManager.stop() } catch (_: Exception) {}
        lastPresenceToken = null

        val stopMusicOnTaskClearEnabled = dataStore.get(StopMusicOnTaskClearKey, false)

        try {
            val state = togetherSessionState.value
            val isHostSessionActive =
                state is com.shahdullah.nomatune.together.TogetherSessionState.Hosting ||
                    state is com.shahdullah.nomatune.together.TogetherSessionState.HostingOnline ||
                    (state is com.shahdullah.nomatune.together.TogetherSessionState.Joined &&
                        state.role is com.shahdullah.nomatune.together.TogetherRole.Host)

            val isPlaybackInactive = player.playbackState == Player.STATE_IDLE || player.mediaItemCount == 0

            if (shouldStopServiceOnTaskRemoved(stopMusicOnTaskClearEnabled, isHostSessionActive, isPlaybackInactive)) {
                if (stopMusicOnTaskClearEnabled) {
                    runCatching { stopAndClearPlayback(clearPersistentState = true) }
                    stopForegroundAndSelf()
                    return
                }

                // A party must survive the app being swiped away.
                //
                // This branch ended a live party whenever the host removed the app from
                // Recents while its own player happened to be idle - which is the normal state
                // during a pause, or right after a track ends. Both phones then showed
                // "1 connected", the guest briefly saw "2 connected" as the relay reconciled,
                // and the activity log filled with a transfer and a leave nobody performed.
                // The relay notices a host that has really gone by its own socket timeout;
                // guessing from a task removal is what broke a party that was still running.
                if (isHostSessionActive && isPlaybackInactive && !hasLiveTogetherSession()) {
                    runCatching { scope.launch { stopTogetherInternal() } }
                    runCatching { togetherSessionState.value = com.shahdullah.nomatune.together.TogetherSessionState.Idle }
                    stopSelf()
                    return
                }
            }

            if (dataStore.get(PersistentQueueKey, true) && player.mediaItemCount > 0) {
                runBlocking { saveQueueToDisk() }
            }
        } catch (_: Exception) {}
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureStartedAsForeground()
        when (intent?.action) {
            "com.shahdullah.nomatune.WIDGET_PLAY_PAUSE" -> {
                if (player.isPlaying) player.pause() else player.play()
            }
            "com.shahdullah.nomatune.WIDGET_SKIP_NEXT" -> {
                if (player.hasNextMediaItem()) {
                    player.seekToNext()
                    player.prepare()
                    player.play()
                }
            }
            "com.shahdullah.nomatune.WIDGET_SKIP_PREV" -> {
                if (player.hasPreviousMediaItem()) {
                    player.seekToPrevious()
                    player.prepare()
                    player.play()
                }
            }
        }
        super.onStartCommand(intent, flags, startId)
        return START_NOT_STICKY
    }

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        val keepInForeground = startInForegroundRequired || hasResumablePlaybackNotification()
        if (keepInForeground) ensureStartedAsForeground()
        runCatching { super.onUpdateNotification(session, keepInForeground) }
            .onFailure { reportException(it) }
    }

    // ── Widget Support ────────────────────────────────────────────────────────────

    fun updateWidget() {
        widgetUpdater.update()
    }


    inner class MusicBinder : Binder() {
        val service: MusicService
            get() = this@MusicService
    }

    companion object {
        internal fun shouldStopServiceOnTaskRemoved(
            stopMusicOnTaskClearEnabled: Boolean,
            isHostSessionActive: Boolean,
            isPlaybackInactive: Boolean,
        ): Boolean = (isHostSessionActive && isPlaybackInactive) || stopMusicOnTaskClearEnabled

        const val ROOT = "root"
        const val HOME = "home"
        const val HOME_QUICK_PICKS = "home_quick_picks"
        const val HOME_FORGOTTEN_FAVORITES = "home_forgotten_favorites"
        const val HOME_KEEP_LISTENING = "home_keep_listening"
        const val HOME_SUGGESTED_SONGS = "home_suggested_songs"
        const val HOME_MIXES_AND_RADIOS = "home_mixes_and_radios"
        const val QUICK_PICKS = "quick_picks"
        const val RECENT = "recent"
        const val LIKED = "liked"
        const val DOWNLOADED = "downloaded"
        const val SONG = "song"
        const val ARTIST = "artist"
        const val ALBUM = "album"
        const val PLAYLIST = "playlist"
        const val ONLINE_PLAYLIST = "online_playlist"

        
        const val ACTION_MEDIA_NOTIFICATION_DISMISSED =
            "com.shahdullah.nomatune.action.MEDIA_NOTIFICATION_DISMISSED"
        const val EXTRA_MEDIA_NOTIFICATION_DELETE_INTENT =
            "com.shahdullah.nomatune.extra.MEDIA_NOTIFICATION_DELETE_INTENT"
private const val TAG = "MusicService"
        const val CHANNEL_ID = "music_channel_01"
        const val NOTIFICATION_ID = 888
        const val ERROR_CODE_NO_STREAM = 1000001
        const val CHUNK_LENGTH = 8 * 1024 * 1024L
        private const val PLAYBACK_FORMAT_ID_METADATA_KEY = "nomatune_format_id"
        val RETRYABLE_STREAM_RESPONSE_CODES = setOf(403, 404, 410, 416)
        const val PERSISTENT_QUEUE_FILE = "persistent_queue.data"
        const val PERSISTENT_AUTOMIX_FILE = "persistent_automix.data"
        const val PERSISTENT_PLAYER_STATE_FILE = "persistent_player_state.data"
        const val MAX_CONSECUTIVE_ERR = 5
        const val MIN_PRESENCE_UPDATE_INTERVAL = 20_000L
        const val AUDIO_ROUTE_CHANGE_DEBOUNCE_MS = 350L
        const val AUDIO_EFFECT_ROUTE_REBIND_DELAY_MS = 200L
        const val AUDIO_ROUTE_RECOVERY_MIN_INTERVAL_MS = 1_500L
        const val AUDIO_ROUTE_RECOVERY_RESUME_DELAY_MS = 150L
        const val DEVICE_MUTE_PLAYBACK_NOTICE_INTERVAL_MS = 1_200L
        const val MIN_AUDIO_FOCUS_VOLUME_FACTOR = 0.2f
        const val MIN_AUDIO_NORMALIZATION_FACTOR = 0.25f
        const val MIN_CROSSFADE_DURATION_MS = 500L
        const val CROSSFADE_END_GUARD_MS = 150L
        const val CROSSFADE_PREPARE_AHEAD_MS = 30_000L
        const val CROSSFADE_READY_TIMEOUT_MS = 5_000L
        const val CROSSFADE_HANDOFF_READY_TIMEOUT_MS = 5_000L
        const val CROSSFADE_HANDOFF_BUFFER_MS = 5_000L
        const val CROSSFADE_HANDOFF_SEEK_GUARD_MS = 750L
        const val CROSSFADE_MIN_BUFFER_BEFORE_START_MS = 5_000L
        const val CROSSFADE_MAX_BUFFER_BEFORE_START_MS = 12_500L
        const val PRIMARY_MIN_BUFFER_MS = 20_000
        const val PRIMARY_MAX_BUFFER_MS = 60_000
        const val PRIMARY_BUFFER_FOR_PLAYBACK_MS = 750
        const val PRIMARY_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 2_500
        const val CROSSFADE_MIN_BUFFER_MS = 15_000
        const val CROSSFADE_MAX_BUFFER_MS = 45_000
        const val CROSSFADE_FRAME_MS = 32L
        const val MIN_AUDIBLE_EFFECTIVE_VOLUME = 0.01f
        const val STUCK_MUTED_VOLUME_EPSILON = 0.001f
        const val AUDIBLE_PLAYBACK_VOLUME_CHECK_MS = 2_000L
    }
}
