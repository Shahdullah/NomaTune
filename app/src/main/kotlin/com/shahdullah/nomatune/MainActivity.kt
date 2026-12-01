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

package com.shahdullah.nomatune

import android.annotation.SuppressLint
import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.os.IBinder
import android.view.View
import android.view.WindowManager
import android.webkit.MimeTypeMap
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.core.content.ContextCompat
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.datastore.preferences.core.edit
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata.MEDIA_TYPE_MUSIC
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.visibleEntries
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import androidx.window.core.layout.WindowSizeClass
import androidx.core.content.IntentCompat
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.valentinilk.shimmer.LocalShimmerTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import com.shahdullah.nomatune.utils.PreferenceStore
import com.shahdullah.nomatune.utils.isLowRamDevice
import kotlinx.coroutines.withContext
import com.shahdullah.nomatune.constants.AppBarHeight
import com.shahdullah.nomatune.constants.AppFontPreference
import com.shahdullah.nomatune.constants.AppLanguageKey
import com.shahdullah.nomatune.constants.CustomFontUriKey
import com.shahdullah.nomatune.constants.CustomThemeColorKey
import com.shahdullah.nomatune.constants.DarkModeKey
import com.shahdullah.nomatune.constants.DefaultOpenTabKey
import com.shahdullah.nomatune.constants.DisableAnimationsKey
import com.shahdullah.nomatune.constants.DisableScreenshotKey
import com.shahdullah.nomatune.constants.DynamicThemeKey
import com.shahdullah.nomatune.constants.FloatingToolbarBottomPadding
import com.shahdullah.nomatune.constants.FloatingToolbarHeight
import com.shahdullah.nomatune.constants.FloatingToolbarHorizontalPadding
import com.shahdullah.nomatune.constants.FontPreferenceKey
import com.shahdullah.nomatune.constants.HasPressedStarKey
import com.shahdullah.nomatune.constants.LaunchCountKey
import com.shahdullah.nomatune.constants.MiniPlayerBottomSpacing
import com.shahdullah.nomatune.constants.MiniPlayerHeight
import com.shahdullah.nomatune.constants.MiniPlayerLastAnchorKey
import com.shahdullah.nomatune.constants.NavigationBarAnimationSpec
import com.shahdullah.nomatune.constants.PauseSearchHistoryKey
import com.shahdullah.nomatune.constants.PureBlackKey
import com.shahdullah.nomatune.constants.PlayerBackgroundStyle
import com.shahdullah.nomatune.constants.PlayerBackgroundStyleKey
import com.shahdullah.nomatune.constants.PlayerDesignStyle
import com.shahdullah.nomatune.constants.PlayerDesignStyleKey
import com.shahdullah.nomatune.constants.RemindAfterKey
import com.shahdullah.nomatune.constants.SYSTEM_DEFAULT
import com.shahdullah.nomatune.constants.SearchSource
import com.shahdullah.nomatune.constants.SearchSourceKey
import com.shahdullah.nomatune.constants.NomaTuneOnboardingCompletedKey
import com.shahdullah.nomatune.constants.StopMusicOnTaskClearKey
import com.shahdullah.nomatune.constants.UseSystemFontKey
import com.shahdullah.nomatune.db.MusicDatabase
import com.shahdullah.nomatune.db.entities.SearchHistory
import com.shahdullah.nomatune.db.entities.Album
import com.shahdullah.nomatune.db.entities.Artist
import com.shahdullah.nomatune.db.entities.Playlist
import com.shahdullah.nomatune.db.entities.Song

import com.shahdullah.nomatune.innertube.YouTube
import com.shahdullah.nomatune.innertube.models.AlbumItem
import com.shahdullah.nomatune.innertube.models.ArtistItem
import com.shahdullah.nomatune.innertube.models.PlaylistItem
import com.shahdullah.nomatune.innertube.models.SongItem
import com.shahdullah.nomatune.extensions.toMediaItem
import com.shahdullah.nomatune.models.toMediaMetadata
import com.shahdullah.nomatune.musicrecognition.ACTION_MUSIC_RECOGNITION
import com.shahdullah.nomatune.musicrecognition.MusicRecognitionRoute
import com.shahdullah.nomatune.musicrecognition.openMusicRecognition
import com.shahdullah.nomatune.playback.DownloadUtil
import com.shahdullah.nomatune.playback.MusicService
import com.shahdullah.nomatune.playback.MusicService.MusicBinder
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.shahdullah.nomatune.constants.EnableHapticFeedbackKey
import com.shahdullah.nomatune.constants.UpdateChannel
import com.shahdullah.nomatune.constants.UpdateChannelKey
import com.shahdullah.nomatune.utils.rememberPreference
import com.shahdullah.nomatune.playback.PlayerConnection
import com.shahdullah.nomatune.playback.queues.LocalAlbumRadio
import com.shahdullah.nomatune.playback.queues.ListQueue
import com.shahdullah.nomatune.playback.queues.Queue
import com.shahdullah.nomatune.playback.queues.YouTubeAlbumRadio
import com.shahdullah.nomatune.playback.queues.YouTubeQueue
import com.shahdullah.nomatune.ui.component.BottomSheetMenu
import com.shahdullah.nomatune.ui.component.BottomSheetPage
import com.shahdullah.nomatune.ui.component.COLLAPSED_ANCHOR
import com.shahdullah.nomatune.ui.component.CreatePlaylistDialog
import com.shahdullah.nomatune.ui.component.DISMISSED_ANCHOR
import com.shahdullah.nomatune.ui.component.EXPANDED_ANCHOR
import com.shahdullah.nomatune.ui.component.FloatingNavigationToolbar
import com.shahdullah.nomatune.ui.component.IconButton
import com.shahdullah.nomatune.ui.component.LocalBottomSheetPageState
import com.shahdullah.nomatune.ui.component.LocalMenuState
import com.shahdullah.nomatune.ui.component.NetworkStatusBanner
import com.shahdullah.nomatune.ui.component.StarDialog
import com.shahdullah.nomatune.ui.component.TvNavigationRail
import com.shahdullah.nomatune.ui.component.MarkdownText
import com.shahdullah.nomatune.ui.component.TopSearch
import com.shahdullah.nomatune.ui.component.rememberBottomSheetState
import com.shahdullah.nomatune.ui.component.shimmer.ShimmerTheme
import com.shahdullah.nomatune.ui.menu.YouTubeSongMenu
import com.shahdullah.nomatune.ui.back.BackOwnershipPolicy
import com.shahdullah.nomatune.ui.player.BottomSheetPlayer
import com.shahdullah.nomatune.ui.screens.LOGIN_URL_ARGUMENT
import com.shahdullah.nomatune.ui.screens.onboarding.OnboardingRoute
import com.shahdullah.nomatune.onboarding.OnboardingScreenState
import com.shahdullah.nomatune.onboarding.OnboardingViewModel
import com.shahdullah.nomatune.ui.screens.LoginScreen
import com.shahdullah.nomatune.ui.screens.Screens
import com.shahdullah.nomatune.ui.screens.LOGIN_ROUTE
import com.shahdullah.nomatune.ui.screens.buildLoginRoute
import com.shahdullah.nomatune.ui.screens.navigationBuilder
import com.shahdullah.nomatune.ui.screens.search.LocalSearchScreen
import com.shahdullah.nomatune.ui.screens.search.OnlineSearchScreen
import com.shahdullah.nomatune.ui.screens.search.OnlineSearchResultArgument
import com.shahdullah.nomatune.ui.screens.search.OnlineSearchResultRoutePrefix
import com.shahdullah.nomatune.ui.screens.search.decodeOnlineSearchQuery
import com.shahdullah.nomatune.ui.screens.search.onlineSearchResultRoute
import com.shahdullah.nomatune.ui.screens.settings.DarkMode
import com.shahdullah.nomatune.ui.screens.settings.DiscordPresenceManager
import com.shahdullah.nomatune.ui.screens.settings.NavigationTab
import com.shahdullah.nomatune.ui.theme.NomaTuneTheme
import com.shahdullah.nomatune.ui.theme.ColorSaver
import com.shahdullah.nomatune.ui.theme.DefaultThemeColor
import com.shahdullah.nomatune.ui.theme.extractThemeColor
import com.shahdullah.nomatune.ui.utils.appBarScrollBehavior
import com.shahdullah.nomatune.ui.utils.backToMain
import com.shahdullah.nomatune.ui.utils.resetHeightOffset
import com.shahdullah.nomatune.utils.SyncUtils
import com.shahdullah.nomatune.utils.AppUpdateInstaller
import com.shahdullah.nomatune.utils.Updater
import com.shahdullah.nomatune.utils.dataStore
import com.shahdullah.nomatune.utils.get
import com.shahdullah.nomatune.utils.getAsync
import com.shahdullah.nomatune.utils.rememberEnumPreference
import com.shahdullah.nomatune.utils.rememberPreference
import com.shahdullah.nomatune.utils.reportException
import com.shahdullah.nomatune.utils.setAppLocale
import com.shahdullah.nomatune.viewmodels.HomeViewModel
import com.shahdullah.nomatune.viewmodels.NetworkBannerViewModel
import com.shahdullah.nomatune.viewmodels.NewsViewModel
import java.util.Locale
import javax.inject.Inject
import kotlin.random.Random
import kotlin.time.Duration.Companion.days
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.shahdullah.nomatune.constants.NavigationBarBackgroundStyle
import com.shahdullah.nomatune.constants.NavigationBarBackgroundStyleKey
import com.shahdullah.nomatune.constants.NavigationBarHeight
import com.shahdullah.nomatune.constants.NavigationBarMode
import com.shahdullah.nomatune.constants.NavigationBarModeKey
import com.shahdullah.nomatune.constants.NavigationBarHorizontalPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import com.shahdullah.nomatune.ui.component.TopAppBarOverflowMenu
import com.shahdullah.nomatune.viewmodels.MainMenuDestination
import com.shahdullah.nomatune.viewmodels.MenuProfile
import com.shahdullah.nomatune.viewmodels.MenuProfileState
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription

@Suppress("DEPRECATION", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE")
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var downloadUtil: DownloadUtil

    @Inject
    lateinit var syncUtils: SyncUtils

    private lateinit var navController: NavHostController
    private var pendingIntent: Intent? = null
    private var pendingDeepLinkQueue: Queue? = null
    private var pendingVoiceSearchQuery: String? = null
    private var pendingTogetherJoinLink: String? = null
    private var latestVersionName by mutableStateOf(BuildConfig.VERSION_NAME)

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)
    private var isMusicServiceBound = false
    
    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
                isMusicServiceBound = true
                if (service is MusicBinder) {
                    playerConnection =
                        PlayerConnection(this@MainActivity, service, database, lifecycleScope)
                    playPendingDeepLinkQueueIfReady()
                    playPendingVoiceSearchIfReady()
                    joinPendingTogetherIfReady()
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                isMusicServiceBound = false
                playerConnection?.dispose()
                playerConnection = null
            }
        }

    private fun playPendingDeepLinkQueueIfReady() {
        val pending = pendingDeepLinkQueue ?: return
        val connection = playerConnection ?: return
        pendingDeepLinkQueue = null
        connection.playQueue(pending)
    }

    private fun playPendingVoiceSearchIfReady() {
        val query = pendingVoiceSearchQuery ?: return
        val connection = playerConnection ?: return
        pendingVoiceSearchQuery = null
        connection.playFromVoiceSearch(query)
    }

    private fun joinPendingTogetherIfReady() {
        val pending = pendingTogetherJoinLink ?: return
        val connection = playerConnection ?: return
        pendingTogetherJoinLink = null
        lifecycleScope.launch(Dispatchers.IO) {
            val displayName =
                runCatching { dataStore.data.first()[com.shahdullah.nomatune.constants.TogetherDisplayNameKey] }
                    .getOrNull()
                    ?.trim()
                    .orEmpty()
                    .ifBlank { Build.MODEL ?: getString(R.string.app_name) }
            withContext(Dispatchers.Main) {
                connection.service.joinTogether(pending, displayName)
            }
        }
    }

    private suspend fun awaitRestorablePlayback(connection: PlayerConnection): Boolean {
        repeat(15) {
            if (
                connection.player.currentMediaItem != null ||
                connection.player.mediaItemCount > 0 ||
                connection.mediaMetadata.value != null
            ) {
                return true
            }
            delay(100)
        }

        return (
            connection.player.currentMediaItem != null ||
                connection.player.mediaItemCount > 0 ||
                connection.mediaMetadata.value != null
            )
    }

    override fun onStart() {
        super.onStart()
        isMusicServiceBound =
            bindService(
                Intent(this, MusicService::class.java),
                serviceConnection,
                Context.BIND_AUTO_CREATE
            )
        playPendingDeepLinkQueueIfReady()
    }

    private fun safeUnbindMusicService() {
        if (!isMusicServiceBound) return
        try {
            unbindService(serviceConnection)
        } catch (e: IllegalArgumentException) {
        } catch (e: Exception) {
            reportException(e)
        } finally {
            isMusicServiceBound = false
        }
    }

    override fun onStop() {
        safeUnbindMusicService()
        super.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Only clear/stop presence when the activity is actually finishing (not on rotation)
        // and do not clear it for transient configuration changes.
        if (isFinishing && !isChangingConfigurations) {
            try { DiscordPresenceManager.stop() } catch (_: Exception) {}
        }

        val shouldStopOnTaskClear =
            if (!isFinishing) {
                false
            } else {
                dataStore.get(StopMusicOnTaskClearKey, false)
            }

        if (shouldStopOnTaskClear) {
            playerConnection?.service?.stopAndClearPlayback(clearPersistentState = true)
            safeUnbindMusicService()
            stopService(Intent(this, MusicService::class.java))
            playerConnection = null
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::navController.isInitialized) {
            handleIntent(intent, navController)
        } else {
            pendingIntent = intent
        }
    }

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_LTR
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            val initialLocale = PreferenceStore.get(AppLanguageKey)
                ?.takeUnless { it == SYSTEM_DEFAULT }
                ?.let { Locale.forLanguageTag(it) }
                ?: Locale.getDefault()
            setAppLocale(this, initialLocale)

            lifecycleScope.launch(Dispatchers.IO) {
                runCatching {
                    dataStore.data.first()[AppLanguageKey]
                }.onSuccess { lang ->
                    val targetLocale = lang
                        ?.takeUnless { it == SYSTEM_DEFAULT }
                        ?.let { Locale.forLanguageTag(it) }
                        ?: Locale.getDefault()
                    if (targetLocale != initialLocale) {
                        withContext(Dispatchers.Main) {
                            setAppLocale(this@MainActivity, targetLocale)
                            recreate()
                        }
                    }
                }
            }
        }
        
        lifecycleScope.launch(Dispatchers.IO) {
            dataStore.data
                .map { it[DisableScreenshotKey] ?: false }
                .distinctUntilChanged()
                .collectLatest {
                    withContext(Dispatchers.Main) {
                        if (it) {
                            window.setFlags(
                                WindowManager.LayoutParams.FLAG_SECURE,
                                WindowManager.LayoutParams.FLAG_SECURE,
                            )
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    }
                }
        }

        setContent {
            val notificationPermissionLauncher =
                rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
                    if (isGranted) {
                        playerConnection?.service?.refreshPlaybackNotification()
                    }
                }

            val updateChannel by rememberEnumPreference(UpdateChannelKey, defaultValue = UpdateChannel.STABLE)

            LaunchedEffect(Unit) {
                val isOnboardingDone = PreferenceStore.get(NomaTuneOnboardingCompletedKey) ?: false
                if (isOnboardingDone && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }

                while (playerConnection == null) {
                    delay(100)
                }
                delay(500)

                if (
                    BuildConfig.UPDATER_AVAILABLE &&
                    System.currentTimeMillis() - Updater.lastCheckTime > 1.days.inWholeMilliseconds
                ) {
                    val channelString = withContext(Dispatchers.IO) { dataStore.data.first()[UpdateChannelKey] }
                    val actualChannel = channelString?.let {
                        try { UpdateChannel.valueOf(it) } catch (_: IllegalArgumentException) { null }
                    } ?: UpdateChannel.STABLE

                    if (actualChannel != UpdateChannel.NIGHTLY) {
                        val versionResult = when (actualChannel) {
                            UpdateChannel.DAILY_NIGHTLY -> Updater.getLatestDailyNightlyVersionName()
                            else -> Updater.getLatestVersionName()
                        }
                        versionResult.onSuccess {
                            // Always record the latest published version. Previously this was
                            // only assigned when an update existed, so the Updates screen kept
                            // showing a stale value ("you are on the latest release") even after
                            // the release list had moved on.
                            latestVersionName = it
                        }
                    }
                }
                com.shahdullah.nomatune.utils.UpdateNotificationManager.checkForUpdates(this@MainActivity)
            }

                    // Use remembered instances so the same state object is used everywhere
                    // (previously retrieving the composition local directly created different
                    // instances in different composition scopes which caused the update
                    // bottom sheet to not appear and overlay interactions to be blocked).
                    val bottomSheetPageState = remember { com.shahdullah.nomatune.ui.component.BottomSheetPageState() }
                    val menuState = remember { com.shahdullah.nomatune.ui.component.MenuState() }
                    val uriHandler = LocalUriHandler.current
                    val mainActivityUpdateScope = rememberCoroutineScope()
                    val mainActivityContext = LocalContext.current
                    val releaseNotesState = remember { mutableStateOf<String?>(null) }
                    val updateSheetContent: @Composable ColumnScope.() -> Unit = { // receiver: ColumnScope
                        Text(
                            text = stringResource(R.string.new_update_available),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(top = 16.dp)
                        )

                        Spacer(Modifier.height(8.dp))

                        androidx.compose.material3.OutlinedButton(
                            onClick = {},
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                horizontal = 5.dp,
                                vertical = 5.dp
                            ),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(text = latestVersionName, style = MaterialTheme.typography.labelLarge)
                        }

                        Spacer(Modifier.height(12.dp))

                        Box(modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                        ) {
                            val notes = releaseNotesState.value
                            if (notes != null && notes.isNotBlank()) {
                                MarkdownText(
                                    markdown = notes,
                                    modifier = Modifier
                                        .fillMaxWidth().padding(end = 8.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                val currentVer = BuildConfig.VERSION_NAME
                                val latestVer = latestVersionName.removePrefix("v")
                                val changelogUrl = "https://github.com/Shahdullah/NomaTune/compare/v${currentVer}...v${latestVer}"
                                val changelogLabel = "Full Changelog: v${currentVer}...v${latestVer}"
                                Text(
                                    text = changelogLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                                    ),
                                    modifier = Modifier.clickable {
                                        try { uriHandler.openUri(changelogUrl) } catch (_: Exception) {}
                                    },
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        var updateSheetProgress by remember { mutableStateOf<Float?>(null) }
                        var updateSheetFailure by remember { mutableStateOf<String?>(null) }
                        val downloadFailedLabel = stringResource(R.string.update_download_failed)

                        androidx.compose.material3.Button(
                            onClick = {
                                mainActivityUpdateScope.launch {
                                    updateSheetFailure = null
                                    updateSheetProgress = 0f
                                    val result =
                                        runCatching {
                                            val downloadUrl = when (updateChannel) {
                                                UpdateChannel.DAILY_NIGHTLY -> Updater.getLatestDailyNightlyDownloadUrl()
                                                UpdateChannel.NIGHTLY -> Updater.getLatestNightlyDownloadUrl()
                                                UpdateChannel.STABLE -> Updater.getLatestDownloadUrl()
                                            }
                                            // Download and hand the APK to the package installer
                                            // directly - never bounce the user to github.com.
                                            AppUpdateInstaller.downloadAndInstall(
                                                mainActivityContext,
                                                downloadUrl,
                                            ) { progress ->
                                                updateSheetProgress = progress.fraction
                                            }
                                        }.getOrElse { Result.failure(it) }
                                    updateSheetProgress = null
                                    // A silent failure here looked like a dead button.
                                    result.onFailure { error ->
                                        updateSheetFailure = error.message ?: downloadFailedLabel
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(
                                text = stringResource(R.string.update_text),
                                modifier = if (updateSheetProgress != null) {
                                    Modifier.fillMaxWidth(0.6f)
                                } else {
                                    Modifier
                                },
                                maxLines = 1,
                            )
                        }

                        updateSheetProgress?.let { fraction ->
                            Spacer(Modifier.height(8.dp))
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        updateSheetFailure?.let { message ->
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // fetch release notes and show sheet when a new version is detected
                    LaunchedEffect(latestVersionName) {
                        if (
                            BuildConfig.UPDATER_AVAILABLE &&
                            Updater.isUpdateAvailable(latestVersionName, BuildConfig.VERSION_NAME)
                        ) {
                            val releaseNotesResult = when (updateChannel) {
                                UpdateChannel.DAILY_NIGHTLY -> Updater.getLatestDailyNightlyReleaseNotes()
                                else -> Updater.getLatestReleaseNotes()
                            }
                            releaseNotesResult.onSuccess {
                                releaseNotesState.value = it
                            }.onFailure {
                                releaseNotesState.value = null
                            }

                            bottomSheetPageState.show(updateSheetContent)
                        }
                    }

            val enableDynamicTheme by rememberPreference(DynamicThemeKey, defaultValue = true)
            val customThemeColorValue by rememberPreference(CustomThemeColorKey, defaultValue = "default")
            val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
            val defaultDisableAnimations = remember(this@MainActivity) { applicationContext.isLowRamDevice() }
            val disableAnimations by rememberPreference(
                DisableAnimationsKey,
                defaultValue = defaultDisableAnimations,
            )
            val fontPreference by rememberEnumPreference(FontPreferenceKey, defaultValue = AppFontPreference.DEFAULT)
            val customFontUri by rememberPreference(CustomFontUriKey, defaultValue = "")
            val legacyUseSystemFont by rememberPreference(UseSystemFontKey, defaultValue = false)
            val isSystemInDarkTheme = isSystemInDarkTheme()
            val useDarkTheme =
                remember(darkTheme, isSystemInDarkTheme) {
                    if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
                }
            val pureBlackEnabled by rememberPreference(PureBlackKey, defaultValue = false)
            val pureBlack = pureBlackEnabled && useDarkTheme

            val customThemeSeedPalette = remember(customThemeColorValue) {
                if (customThemeColorValue.startsWith("#")) {
                    null
                } else if (customThemeColorValue.startsWith("seedPalette:")) {
                    com.shahdullah.nomatune.ui.theme.ThemeSeedPaletteCodec.decodeFromPreference(customThemeColorValue)
                } else {
                    com.shahdullah.nomatune.ui.screens.settings.ThemePalettes
                        .findById(customThemeColorValue)
                        ?.let {
                            com.shahdullah.nomatune.ui.theme.ThemeSeedPalette(
                                primary = it.primary,
                                secondary = it.secondary,
                                tertiary = it.tertiary,
                                neutral = it.neutral,
                            )
                        }
                }
            }

            val customThemeColor = remember(customThemeColorValue, customThemeSeedPalette) {
                if (customThemeColorValue.startsWith("#")) {
                    try {
                        val colorString = customThemeColorValue.removePrefix("#")
                        Color(android.graphics.Color.parseColor("#$colorString"))
                    } catch (e: Exception) {
                        DefaultThemeColor
                    }
                } else {
                    customThemeSeedPalette?.primary ?: DefaultThemeColor
                }
            }

            var themeColor by rememberSaveable(stateSaver = ColorSaver) {
                mutableStateOf(DefaultThemeColor)
            }

            LaunchedEffect(legacyUseSystemFont) {
                if (!legacyUseSystemFont) return@LaunchedEffect
                val preferences = dataStore.data.first()
                if (preferences[FontPreferenceKey] == null) {
                    dataStore.edit { it[FontPreferenceKey] = AppFontPreference.SYSTEM.name }
                }
            }

            LaunchedEffect(playerConnection, enableDynamicTheme, isSystemInDarkTheme, customThemeColor) {
                val playerConnection = playerConnection
                if (!enableDynamicTheme || playerConnection == null) {
                    themeColor = if (!enableDynamicTheme) customThemeColor else DefaultThemeColor
                    return@LaunchedEffect
                }
                playerConnection.service.currentMediaMetadata.collectLatest { song ->
                    if (song != null) {
                        withContext(Dispatchers.Default) {
                            try {
                                val result = imageLoader.execute(
                                    ImageRequest
                                        .Builder(this@MainActivity)
                                        .data(song.thumbnailUrl)
                                        .allowHardware(false)
                                        .build(),
                                )
                                val extractedColor = result.image?.toBitmap()?.extractThemeColor()
                                withContext(Dispatchers.Main) {
                                    themeColor = extractedColor ?: DefaultThemeColor
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) {
                                    themeColor = DefaultThemeColor
                                }
                            }
                        }
                    } else {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            themeColor = DefaultThemeColor
                        } else {
                            themeColor = customThemeColor
                        }
                    }
                }
            }

            NomaTuneTheme(
                darkTheme = useDarkTheme,
                pureBlack = pureBlack,
                themeColor = themeColor,
                seedPalette = if (!enableDynamicTheme) customThemeSeedPalette else null,
                disableAnimations = disableAnimations,
                fontPreference = fontPreference,
                customFontUri = customFontUri,
            ) {
                // ArchiveTune gates the UI behind onboarding and shows LoginScreen before the main
                // scaffold. NomaTune had no such gate - login was reachable only from Settings >
                // Account. Ported with an if/else because an early return is not allowed here.
                // ArchiveTune creates the NavHost controller here, above the onboarding
                // branch, and hands the SAME controller to LoginScreen. The previous port
                // created a second throwaway NavHost inside the branch, which rebuilt the
                // view tree underneath the login WebView on every recomposition.
                val navController = rememberNavController()
                val gateViewModel: OnboardingViewModel = hiltViewModel()
                val gateState by gateViewModel.screenState.collectAsStateWithLifecycle()
                var showGateLogin by rememberSaveable { mutableStateOf(false) }
                val onboardingContentState = rememberSaveableStateHolder()
                val gateShowsOnboarding =
                    when (val st = gateState) {
                        OnboardingScreenState.Loading -> true
                        OnboardingScreenState.Empty -> true
                        is OnboardingScreenState.Error -> true
                        is OnboardingScreenState.Success -> st.uiState.shouldShowOnboarding
                    }

                if (gateShowsOnboarding) {
                    CompositionLocalProvider(LocalAnimationsDisabled provides disableAnimations) {
                        if (showGateLogin) {
                            // ArchiveTune MainActivity lines 917-918, verbatim: the gate supplies
                            // LocalPlayerAwareWindowInsets itself because the gate branch sits
                            // OUTSIDE the main shell that normally provides it. Without this,
                            // LoginScreen's insetsPadding read throws "No WindowInsets provided".
                            CompositionLocalProvider(
                                LocalPlayerAwareWindowInsets provides WindowInsets.systemBars,
                            ) {
                                LoginScreen(
                                    navController = navController,
                                    onLoginComplete = {
                                        gateViewModel.onLoginCompleted()
                                        showGateLogin = false
                                    },
                                    onNavigateBack = {
                                        gateViewModel.onLoginDismissed()
                                        showGateLogin = false
                                    },
                                )
                            }
                        } else {
                            onboardingContentState.SaveableStateProvider("setup") {
                                OnboardingRoute(
                                    viewModel = gateViewModel,
                                    onLoginRequested = { showGateLogin = true },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                } else {
                    BoxWithConstraints(
                        modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                if(pureBlack) Color.Black else MaterialTheme.colorScheme.surface
                            )
                    ) {
                    val focusManager = LocalFocusManager.current
                    val density = LocalDensity.current
                    val windowsInsets = WindowInsets.systemBars
                    val topInset = with(density) { windowsInsets.getTop(density).toDp() }
                    val bottomInset = with(density) { windowsInsets.getBottom(density).toDp() }
                    val bottomInsetDp = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
                        
                    val isTvDevice = remember { applicationContext.isTvDevice() }
                    val useRail = isTvDevice || currentWindowAdaptiveInfo().windowSizeClass
                        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

                    // reuse the controller created above, as ArchiveTune does
                    val coroutineScope = rememberCoroutineScope()
                    val homeViewModel: HomeViewModel = hiltViewModel()
                    val networkBannerViewModel: NetworkBannerViewModel = hiltViewModel()
                    val newsViewModel: NewsViewModel = hiltViewModel()
                    val allLocalItems by homeViewModel.allLocalItems.collectAsState()
                    val allYtItems by homeViewModel.allYtItems.collectAsState()
                    val networkBannerState by networkBannerViewModel.bannerState.collectAsStateWithLifecycle()
                    val hasUnreadNews by newsViewModel.hasUnreadNews.collectAsStateWithLifecycle()
                    // Ported from ArchiveTune: the top-app-bar overflow menu shows a profile
                    // header, driven by the account identity HomeViewModel already observes.
                    var overflowMenuExpanded by rememberSaveable { mutableStateOf(false) }
                    val menuAccountName by homeViewModel.accountName.collectAsStateWithLifecycle()
                    val menuAccountImageUrl by homeViewModel.accountImageUrl.collectAsStateWithLifecycle()
                    val menuProfileState: MenuProfileState =
                        remember(menuAccountName) {
                            if (menuAccountName.isBlank()) {
                                MenuProfileState.Empty
                            } else {
                                MenuProfileState.Success(MenuProfile(name = menuAccountName))
                            }
                        }
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val (previousTab) = rememberSaveable { mutableStateOf("home") }
                    val currentRoute = navBackStackEntry?.destination?.route
                    val isYearInMusicScreen = currentRoute?.startsWith("year_in_music") == true

                    val navigationItems = remember(isTvDevice) {
                        if (isTvDevice) Screens.TvMainScreens else Screens.MainScreens
                    }
                    val (savedMiniPlayerAnchor, setSavedMiniPlayerAnchor) = rememberPreference(
                        MiniPlayerLastAnchorKey,
                        defaultValue = COLLAPSED_ANCHOR
                    )
                    val defaultOpenTab by rememberEnumPreference(DefaultOpenTabKey, NavigationTab.HOME)
                    val pauseSearchHistory by rememberPreference(PauseSearchHistoryKey, defaultValue = false)
                    val tabOpenedFromShortcut =
                        remember {
                            when (intent?.action) {
                                ACTION_LIBRARY -> NavigationTab.LIBRARY
                                ACTION_SEARCH -> NavigationTab.SEARCH
                                else -> null
                            }
                        }
                    val launchMusicRecognitionFromShortcut =
                        remember {
                            intent?.action == ACTION_MUSIC_RECOGNITION
                        }

                    val onboardingCompleted = remember {
                        PreferenceStore.get(NomaTuneOnboardingCompletedKey) ?: false
                    }

                    val topLevelScreens = remember(navigationItems) {
                        navigationItems.map(Screens::route) + "settings"
                    }

                    val (query, onQueryChange) =
                        rememberSaveable(stateSaver = TextFieldValue.Saver) {
                            mutableStateOf(TextFieldValue())
                        }

                    var active by rememberSaveable {
                        mutableStateOf(false)
                    }

                    val onActiveChange: (Boolean) -> Unit = { newActive ->
                        active = newActive
                        if (!newActive) {
                            focusManager.clearFocus()
                            if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                                onQueryChange(TextFieldValue())
                            }
                        }
                    }

                    var searchSource by rememberEnumPreference(SearchSourceKey, SearchSource.ONLINE)

                    val searchBarFocusRequester = remember { FocusRequester() }
                    val tvRailFocusRequester = remember { FocusRequester() }
                    val contentAreaFocusRequester = remember { FocusRequester() }

                    val openSearch: () -> Unit = {
                        onActiveChange(true)
                        searchBarFocusRequester.requestFocus()
                    }

                    val onSearch: (String) -> Unit = {
                        if (it.isNotEmpty()) {
                            onActiveChange(false)
                            navController.navigate(onlineSearchResultRoute(it))
                            if (!pauseSearchHistory) {
                                database.query {
                                    insert(SearchHistory(query = it))
                                }
                            }
                        }
                    }

                    var openSearchImmediately: Boolean by remember {
                        mutableStateOf(intent?.action == ACTION_SEARCH)
                    }

                    val shouldShowSearchBar =
                        remember(active, navBackStackEntry) {
                            active ||
                                    navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } ||
                                    navBackStackEntry?.destination?.route?.startsWith(OnlineSearchResultRoutePrefix) == true
                        }

                    val shouldShowNavigationBar =
                        remember(navBackStackEntry, active) {
                            navBackStackEntry?.destination?.route == null ||
                                    navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } &&
                                    !active
                        }

                    val shouldShowHomeShuffleButton =
                        currentRoute == Screens.Home.route &&
                            (allLocalItems.isNotEmpty() || allYtItems.isNotEmpty())
                    val shouldShowLibraryCreatePlaylistButton =
                        currentRoute == Screens.Library.route

                    fun getBottomNavPadding(): Dp {
                        return if (shouldShowNavigationBar && !useRail) {
                            FloatingToolbarHeight
                        } else {
                            0.dp
                        }
                    }

                    val floatingBarsBottomPadding = FloatingToolbarBottomPadding
                    val navVisibleHeight = NavigationBarHeight
                    val hazeState = rememberHazeState()
                    // ArchiveTune MainActivity.kt:1020-1034. While the login WebView is on
                    // screen the route is NOT registered as a haze source and the floating
                    // bars do not source from it either. A WebView inside a hazeSource subtree
                    // is asked for a blurred snapshot of a hardware layer it has not finished
                    // drawing; the snapshot comes back with the text and hairlines (vector
                    // content) but without the images and filled pills, which is exactly the
                    // login page arriving with no Google mark and no Next button.
                    val visibleBackStackEntries by navController.visibleEntries.collectAsStateWithLifecycle()
                    val hasVisibleLoginWebView =
                        remember(currentRoute, visibleBackStackEntries) {
                            currentRoute?.substringBefore('?') == LOGIN_ROUTE ||
                                visibleBackStackEntries.any { entry ->
                                    entry.destination.route?.substringBefore('?') == LOGIN_ROUTE
                                }
                        }
                    val floatingBarsHazeSourceModifier =
                        remember(hazeState, hasVisibleLoginWebView) {
                            if (hasVisibleLoginWebView) Modifier else Modifier.hazeSource(hazeState)
                        }
                    val navigationBarBackgroundStyle by rememberEnumPreference(
                        NavigationBarBackgroundStyleKey,
                        defaultValue = NavigationBarBackgroundStyle.GLASS,
                    )
                    val navigationBarMode by rememberEnumPreference(
                        NavigationBarModeKey,
                        defaultValue = NavigationBarMode.CONNECTED,
                    )

                    val bottomNavigationBarHeightState =
                        animateDpAsState(
                            targetValue = if (shouldShowNavigationBar && !useRail) navVisibleHeight else 0.dp,
                            animationSpec = if (disableAnimations) snap() else NavigationBarAnimationSpec,
                            label = "",
                        )
                    val bottomNavigationBarHeight by bottomNavigationBarHeightState

                    val playerBottomSheetState =
                        rememberBottomSheetState(
                            dismissedBound = 0.dp,
                            collapsedBound =
                                bottomInset +
                                    (if (shouldShowNavigationBar && !useRail) floatingBarsBottomPadding else 0.dp) +
                                    getBottomNavPadding() +
                                    MiniPlayerBottomSpacing +
                                    MiniPlayerHeight,
                            expandedBound = maxHeight,
                        )

                    // Ported from ArchiveTune: the quick-actions FAB hides while the player
                    // sheet is expanded, and collapses its menu when it disappears.
                    // Declared after playerBottomSheetState so it can be referenced.
                    var homeOverflowMenuExpanded by rememberSaveable { mutableStateOf(false) }
                    val showHomeOverflowFab =
                        shouldShowHomeShuffleButton &&
                            !useRail &&
                            (playerBottomSheetState.isDismissed || playerBottomSheetState.isCollapsed)
                    LaunchedEffect(showHomeOverflowFab) {
                        if (!showHomeOverflowFab) {
                            homeOverflowMenuExpanded = false
                        }
                    }

                    val playerBackground by rememberEnumPreference(
                        key = PlayerBackgroundStyleKey,
                        defaultValue = PlayerBackgroundStyle.DEFAULT,
                    )
                    val playerDesignStyle by rememberEnumPreference(
                        key = PlayerDesignStyleKey,
                        defaultValue = PlayerDesignStyle.V4,
                    )

                    val aodModeEnabled by remember(playerConnection) {
                        playerConnection?.aodModeEnabled ?: MutableStateFlow(false)
                    }.collectAsStateWithLifecycle()

                    LaunchedEffect(aodModeEnabled) {
                        val controller = WindowCompat.getInsetsController(window, window.decorView)
                        if (aodModeEnabled) {
                            controller.systemBarsBehavior =
                                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                            controller.hide(WindowInsetsCompat.Type.systemBars())
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            controller.show(WindowInsetsCompat.Type.systemBars())
                            controller.systemBarsBehavior =
                                WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }

                    LaunchedEffect(useDarkTheme, playerBottomSheetState.isExpanded, playerBackground, aodModeEnabled) {
                        if (aodModeEnabled) return@LaunchedEffect
                        val isDarkStatusBar = if (playerBottomSheetState.isExpanded &&
                            playerBackground != PlayerBackgroundStyle.DEFAULT
                        ) {
                            true
                        } else {
                            useDarkTheme
                        }
                        setSystemBarAppearance(isDarkStatusBar)
                    }

                    val miniPlayerAnchor by remember {
                        derivedStateOf {
                            when {
                                playerBottomSheetState.isExpanded -> EXPANDED_ANCHOR
                                playerBottomSheetState.isDismissed -> DISMISSED_ANCHOR
                                else -> COLLAPSED_ANCHOR
                            }
                        }
                    }

                    var miniPlayerAnchorPersistenceEnabled by remember(playerConnection) {
                        mutableStateOf(false)
                    }

                    LaunchedEffect(miniPlayerAnchor, isYearInMusicScreen, miniPlayerAnchorPersistenceEnabled) {
                        if (!isYearInMusicScreen && miniPlayerAnchorPersistenceEnabled) {
                            setSavedMiniPlayerAnchor(miniPlayerAnchor)
                        }
                        }

                    var yearInMusicSavedPlayerAnchor by rememberSaveable { mutableStateOf(-1) }

                    val shouldHideStatusBars =
                        isYearInMusicScreen ||
                            (playerBottomSheetState.isExpanded && playerDesignStyle == PlayerDesignStyle.V7)

                    LaunchedEffect(shouldHideStatusBars, aodModeEnabled) {
                        if (aodModeEnabled) return@LaunchedEffect
                        val controller = WindowCompat.getInsetsController(window, window.decorView)
                        if (shouldHideStatusBars) {
                            controller.systemBarsBehavior =
                                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                            controller.hide(WindowInsetsCompat.Type.statusBars())
                        } else {
                            controller.show(WindowInsetsCompat.Type.statusBars())
                        }
                    }

                    LaunchedEffect(isYearInMusicScreen, playerConnection) {
                        val connection = playerConnection ?: return@LaunchedEffect
                        val player = connection.player

                        if (isYearInMusicScreen) {
                            if (yearInMusicSavedPlayerAnchor == -1) {
                                yearInMusicSavedPlayerAnchor =
                                    when {
                                        playerBottomSheetState.isExpanded -> EXPANDED_ANCHOR
                                        playerBottomSheetState.isCollapsed -> COLLAPSED_ANCHOR
                                        playerBottomSheetState.isDismissed -> DISMISSED_ANCHOR
                                        else -> COLLAPSED_ANCHOR
                                    }
                            }

                            if (!playerBottomSheetState.isDismissed) {
                                playerBottomSheetState.dismiss()
                            }
                        } else if (yearInMusicSavedPlayerAnchor != -1) {
                            val anchorToRestore = yearInMusicSavedPlayerAnchor
                            yearInMusicSavedPlayerAnchor = -1

                            if (!awaitRestorablePlayback(connection)) {
                                playerBottomSheetState.dismiss()
                            } else {
                                when (anchorToRestore) {
                                    EXPANDED_ANCHOR -> playerBottomSheetState.expandSoft()
                                    COLLAPSED_ANCHOR -> playerBottomSheetState.collapseSoft()
                                    DISMISSED_ANCHOR -> playerBottomSheetState.collapseSoft()
                                    else -> playerBottomSheetState.collapseSoft()
                                }
                            }
                        }
                    }

                    // The Updates screen must reserve the mini-player height like every other
                    // screen. Excluding it here (added in v1.3.37) let the content run underneath
                    // the player bar, which pushed the update sheet's "Update" button off the
                    // visible bottom edge.
                    val playerAwareWindowInsets =
                        remember(
                            useRail,
                            bottomInset,
                            shouldShowNavigationBar,
                            playerBottomSheetState.isDismissed,
                        ) {
                            var bottom = bottomInset
                            if (shouldShowNavigationBar && !useRail) {
                                bottom += getBottomNavPadding() + floatingBarsBottomPadding
                            }
                            if (!playerBottomSheetState.isDismissed) {
                                bottom += MiniPlayerHeight + MiniPlayerBottomSpacing
                            }
                            windowsInsets
                                .only((if(useRail) {
                                    WindowInsetsSides.Right
                                } else WindowInsetsSides.Horizontal) + WindowInsetsSides.Top)
                                .add(WindowInsets(top = AppBarHeight, bottom = bottom))
                        }

                    appBarScrollBehavior(
                        canScroll = {
                            navBackStackEntry?.destination?.route?.startsWith(OnlineSearchResultRoutePrefix) == false &&
                                    navBackStackEntry?.destination?.route != Screens.Library.route &&
                                    (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                        }
                    )

                    val searchBarScrollBehavior =
                        appBarScrollBehavior(
                            canScroll = {
                                navBackStackEntry?.destination?.route?.startsWith(OnlineSearchResultRoutePrefix) == false &&
                                        navBackStackEntry?.destination?.route != Screens.Library.route &&
                                        (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                            },
                        )
                    val topAppBarScrollBehavior =
                        appBarScrollBehavior(
                            canScroll = {
                                navBackStackEntry?.destination?.route?.startsWith(OnlineSearchResultRoutePrefix) == false &&
                                        navBackStackEntry?.destination?.route != Screens.Library.route &&
                                        (playerBottomSheetState.isCollapsed || playerBottomSheetState.isDismissed)
                            },
                        )

                    val handlePrimaryNavigationClick: (Screens, Boolean) -> Unit = { screen, isSelected ->
                        if (screen.route == Screens.Search.route) {
                            openSearch()
                        } else if (isSelected) {
                            navController.currentBackStackEntry?.savedStateHandle?.set("scrollToTop", true)
                            coroutineScope.launch {
                                searchBarScrollBehavior.state.resetHeightOffset()
                            }
                        } else {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }

                    var previousRoute by rememberSaveable { mutableStateOf<String?>(null) }

                    LaunchedEffect(navBackStackEntry) {
                        val currentRoute = navBackStackEntry?.destination?.route
                        val wasOnNonTopLevelScreen = previousRoute != null &&
                            previousRoute !in topLevelScreens &&
                            previousRoute?.startsWith(OnlineSearchResultRoutePrefix) != true
                        val isReturningToHomeOrLibrary = currentRoute == Screens.Home.route ||
                            currentRoute == Screens.Library.route

                        if (wasOnNonTopLevelScreen && isReturningToHomeOrLibrary) {
                            searchBarScrollBehavior.state.resetHeightOffset()
                            topAppBarScrollBehavior.state.resetHeightOffset()
                        }

                        val isEnteringSubScreen = currentRoute != null &&
                            currentRoute !in topLevelScreens &&
                            currentRoute.startsWith(OnlineSearchResultRoutePrefix) != true
                        if (isEnteringSubScreen) {
                            topAppBarScrollBehavior.state.contentOffset = 0f
                        }

                        previousRoute = currentRoute

                        if ((currentRoute?.startsWith("artist/") == true ||
                                currentRoute?.startsWith("album/") == true) &&
                            playerBottomSheetState.isExpanded
                        ) {
                            playerBottomSheetState.collapseSoft()
                        }

                        if (navBackStackEntry?.destination?.route?.startsWith(OnlineSearchResultRoutePrefix) == true) {
                            val searchQuery = decodeOnlineSearchQuery(
                                navBackStackEntry
                                    ?.arguments
                                    ?.getString(OnlineSearchResultArgument)
                                    .orEmpty()
                            )
                            onQueryChange(
                                TextFieldValue(
                                    searchQuery,
                                    TextRange(searchQuery.length)
                                )
                            )
                        } else if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } || navBackStackEntry?.destination?.route in topLevelScreens) {
                            onQueryChange(TextFieldValue())
                            if (navBackStackEntry?.destination?.route != Screens.Home.route) {
                                searchBarScrollBehavior.state.resetHeightOffset()
                                topAppBarScrollBehavior.state.resetHeightOffset()
                            }
                        }
                    }
                    LaunchedEffect(active) {
                        if (active) {
                            searchBarScrollBehavior.state.resetHeightOffset()
                            topAppBarScrollBehavior.state.resetHeightOffset()
                            searchBarFocusRequester.requestFocus()
                        }
                    }

                    LaunchedEffect(isTvDevice, useRail, active, currentRoute, shouldShowNavigationBar) {
                        if (
                            isTvDevice &&
                            useRail &&
                            shouldShowNavigationBar &&
                            !active &&
                            currentRoute in topLevelScreens
                        ) {
                            delay(100)
                            tvRailFocusRequester.requestFocus()
                        }
                    }

                    var restoredMiniPlayerAnchor by remember(playerConnection) { mutableStateOf(false) }

                    LaunchedEffect(playerConnection, savedMiniPlayerAnchor, isYearInMusicScreen) {
                        if (restoredMiniPlayerAnchor) return@LaunchedEffect
                        val connection = playerConnection ?: return@LaunchedEffect
                        connection.queueRestoreCompleted.first { it }
                        if (!awaitRestorablePlayback(connection)) {
                            if (!playerBottomSheetState.isDismissed) {
                                playerBottomSheetState.dismiss()
                            }
                        } else {
                            if (!isYearInMusicScreen) {
                                when (savedMiniPlayerAnchor) {
                                    EXPANDED_ANCHOR -> playerBottomSheetState.expandSoft()
                                    COLLAPSED_ANCHOR -> playerBottomSheetState.collapseSoft()
                                    DISMISSED_ANCHOR -> playerBottomSheetState.collapseSoft()
                                    else -> playerBottomSheetState.collapseSoft()
                                }
                            }
                        }
                        restoredMiniPlayerAnchor = true
                        miniPlayerAnchorPersistenceEnabled = true
                    }

                    val currentPlayerBottomSheetState = rememberUpdatedState(playerBottomSheetState)
                    val currentIsYearInMusicScreen = rememberUpdatedState(isYearInMusicScreen)

                    DisposableEffect(playerConnection) {
                        val player =
                            playerConnection?.player ?: return@DisposableEffect onDispose { }
                        val listener =
                            object : Player.Listener {
                                private fun collapseDismissedMiniPlayerForActivePlayback() {
                                    if (
                                        player.mediaItemCount > 0 &&
                                        player.currentMediaItem != null &&
                                        player.playWhenReady &&
                                        player.playbackState != Player.STATE_IDLE &&
                                        player.playbackState != Player.STATE_ENDED &&
                                        currentPlayerBottomSheetState.value.isDismissed &&
                                        !currentIsYearInMusicScreen.value
                                    ) {
                                        currentPlayerBottomSheetState.value.collapseSoft()
                                    }
                                }

                                override fun onMediaItemTransition(
                                    mediaItem: MediaItem?,
                                    reason: Int,
                                ) {
                                    collapseDismissedMiniPlayerForActivePlayback()
                                }

                                override fun onTimelineChanged(
                                    timeline: Timeline,
                                    reason: Int,
                                ) {
                                    collapseDismissedMiniPlayerForActivePlayback()
                                }

                                override fun onPlaybackStateChanged(playbackState: Int) {
                                    collapseDismissedMiniPlayerForActivePlayback()
                                }

                                override fun onPlayWhenReadyChanged(
                                    playWhenReady: Boolean,
                                    reason: Int,
                                ) {
                                    collapseDismissedMiniPlayerForActivePlayback()
                                }
                            }
                        player.addListener(listener)
                        onDispose {
                            player.removeListener(listener)
                        }
                    }

                    var shouldShowTopBar by rememberSaveable { mutableStateOf(false) }

                    LaunchedEffect(navBackStackEntry) {
                        shouldShowTopBar =
                            !active && navBackStackEntry?.destination?.route in topLevelScreens && 
                            navBackStackEntry?.destination?.route != "settings"
                    }

                    var sharedSong: SongItem? by remember {
                        mutableStateOf(null)
                    }

                    LaunchedEffect(Unit) {
                        if (pendingIntent != null) {
                            handleIntent(pendingIntent, navController)
                            pendingIntent = null
                        } else {
                            handleIntent(intent, navController)
                        }
                    }

                    // Ask once for notification permission so the background update check
                    // can actually post. Without this the worker runs, finds a release, and
                    // silently fails to notify on Android 13+.
                    var askedForNotificationPermission by rememberSaveable { mutableStateOf(false) }
                    val notificationPermissionLauncher =
                        rememberLauncherForActivityResult(
                            androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                        ) { /* result handled by the OS; nothing else to do */ }
                    LaunchedEffect(Unit) {
                        if (askedForNotificationPermission) return@LaunchedEffect
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                android.Manifest.permission.POST_NOTIFICATIONS,
                            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                        ) {
                            askedForNotificationPermission = true
                            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    var showStarDialog by remember { mutableStateOf(false) }

                    LaunchedEffect(Unit) {
                        kotlinx.coroutines.delay(3000)
                        
                        withContext(Dispatchers.IO) {
                            val current = dataStore[LaunchCountKey] ?: 0
                            val newCount = current + 1
                            dataStore.edit { prefs ->
                                prefs[LaunchCountKey] = newCount
                            }
                        }

                        val shouldShow = withContext(Dispatchers.IO) {
                            val hasPressed = dataStore[HasPressedStarKey] ?: false
                            val remindAfter = dataStore[RemindAfterKey] ?: 3
                            !hasPressed && (dataStore[LaunchCountKey] ?: 0) >= remindAfter
                        }

                        if (shouldShow) {
                            var waited = 0L
                            val waitStep = 500L
                            val maxWait = 30_000L
                            while (bottomSheetPageState.isVisible && waited < maxWait) {
                                delay(waitStep)
                                waited += waitStep
                            }
                            showStarDialog = true
                        }
                    }

                    if (showStarDialog) {
                        StarDialog(
                            onDismissRequest = { showStarDialog = false },
                            onSupport = {
                                coroutineScope.launch {
                                    try {
                                        withContext(Dispatchers.IO) {
                                            dataStore.edit { prefs ->
                                                prefs[HasPressedStarKey] = true
                                                prefs[RemindAfterKey] = Int.MAX_VALUE
                                            }
                                        }
                                    } catch (e: Exception) {
                                        reportException(e)
                                    } finally {
                                        showStarDialog = false
                                    }
                                }
                            },
                            onLater = {
                                coroutineScope.launch {
                                    try {
                                        val launch = withContext(Dispatchers.IO) { dataStore[LaunchCountKey] ?: 0 }
                                        withContext(Dispatchers.IO) {
                                            dataStore.edit { prefs ->
                                                prefs[RemindAfterKey] = launch + 10
                                            }
                                        }
                                    } catch (e: Exception) {
                                        reportException(e)
                                    } finally {
                                        showStarDialog = false
                                    }
                                }
                            }
                        )
                    }

                    val currentTitleRes = remember(navBackStackEntry) {
                        when (navBackStackEntry?.destination?.route) {
                            Screens.Home.route -> R.string.home
                            Screens.Search.route -> R.string.search
                            Screens.Library.route -> R.string.filter_library
                            else -> null
                        }
                    }
                    var showCreatePlaylistDialog by rememberSaveable { mutableStateOf(false) }

                    val haptic = LocalHapticFeedback.current
                    val (enableHapticFeedback) = rememberPreference(EnableHapticFeedbackKey, true)
                    val customHaptic = remember(haptic, enableHapticFeedback) {
                        object : HapticFeedback {
                            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                                if (enableHapticFeedback) {
                                    haptic.performHapticFeedback(hapticFeedbackType)
                                }
                            }
                        }
                    }

                    val playerBackDispatcherOwner = checkNotNull(LocalNavigationEventDispatcherOwner.current)
                    val screenBackEnabled by remember(playerBottomSheetState) {
                        derivedStateOf {
                            BackOwnershipPolicy.screensHandleBack(
                                isAppUpdateScreen = false,
                                isExpandedOrExpanding = playerBottomSheetState.isExpandedOrExpanding,
                            )
                        }
                    }
                    val screenBackDispatcherOwner =
                        rememberNavigationEventDispatcherOwner(
                            enabled = screenBackEnabled,
                            parent = playerBackDispatcherOwner,
                        )

                    CompositionLocalProvider(
                        LocalHapticFeedback provides customHaptic,
                        LocalAnimationsDisabled provides disableAnimations,
                        LocalDatabase provides database,
                        LocalContentColor provides if (pureBlack) Color.White else contentColorFor(MaterialTheme.colorScheme.surface),
                        LocalPlayerConnection provides playerConnection,
                        LocalPlayerAwareWindowInsets provides playerAwareWindowInsets,
                        LocalDownloadUtil provides downloadUtil,
                        LocalShimmerTheme provides ShimmerTheme,
                        LocalSyncUtils provides syncUtils,
                        com.shahdullah.nomatune.ui.component.LocalBottomSheetPageState provides bottomSheetPageState,
                        com.shahdullah.nomatune.ui.component.LocalMenuState provides menuState,
                    ) {
                        if (showCreatePlaylistDialog) {
                            CreatePlaylistDialog(
                                onDismiss = { showCreatePlaylistDialog = false },
                            )
                        }

                        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides screenBackDispatcherOwner) {
                        Row {
                            AnimatedVisibility(
                                visible = useRail && shouldShowNavigationBar,
                                enter = fadeIn(animationSpec = tween(durationMillis = if (disableAnimations) 0 else 150)),
                                exit = fadeOut(animationSpec = tween(durationMillis = if (disableAnimations) 0 else 100)),
                            ) {
                                if (isTvDevice) {
                                    TvNavigationRail(
                                        items = navigationItems,
                                        selectedItemRoute = if (active) {
                                            Screens.Search.route
                                        } else {
                                            currentRoute
                                        },
                                        modifier = Modifier,
                                        firstItemFocusRequester = tvRailFocusRequester,
                                        contentFocusRequester =
                                            if (active || navBackStackEntry?.destination?.route?.startsWith(OnlineSearchResultRoutePrefix) == true) {
                                                searchBarFocusRequester
                                            } else {
                                                contentAreaFocusRequester
                                            },
                                        onItemClick = { screen ->
                                            val wasPlayerActive = playerBottomSheetState.isExpanded
                                            if (wasPlayerActive) {
                                                playerBottomSheetState.collapse(if (disableAnimations) snap() else spring())
                                            }
                                            val isSelected =
                                                if (screen.route == Screens.Search.route) active
                                                else navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } == true
                                            if (wasPlayerActive && isSelected && screen.route != Screens.Search.route) {
                                                return@TvNavigationRail
                                            }
                                            handlePrimaryNavigationClick(screen, isSelected)
                                        },
                                    )
                                } else {
                                    NavigationRail(
                                        containerColor = if(pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = if(pureBlack) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        header = { Spacer(Modifier.height(24.dp)) }
                                    ) {
                                        navigationItems.fastForEach { screen ->
                                            val isSelected =
                                                navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } == true

                                            NavigationRailItem(
                                                selected = isSelected,
                                                icon = {
                                                    Icon(
                                                        painter = painterResource(
                                                            id = if (isSelected) screen.iconIdActive else screen.iconIdInactive
                                                        ),
                                                        contentDescription = null,
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = stringResource(screen.titleId),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                onClick = {
                                                    val wasPlayerActive = playerBottomSheetState.isExpanded
                                                    
                                                    if(wasPlayerActive) {
                                                        playerBottomSheetState.collapse(if (disableAnimations) snap() else spring())
                                                    }
                                                    
                                                    if(wasPlayerActive && isSelected) return@NavigationRailItem
                                                    handlePrimaryNavigationClick(screen, isSelected)
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                            
                            Scaffold(
                                topBar = {
                                    if (shouldShowTopBar) {
                                        val shouldUseFloatingTopBar = remember(navBackStackEntry) {
                                            navBackStackEntry?.destination?.route == Screens.Home.route ||
                                                navBackStackEntry?.destination?.route == Screens.MoodAndGenres.route ||
                                                navBackStackEntry?.destination?.route == Screens.Library.route
                                        }
                                        val shouldShowBlurBackground = remember(navBackStackEntry) {
                                            shouldUseFloatingTopBar
                                        }

                                        val surfaceColor = MaterialTheme.colorScheme.surface
                                        val currentScrollBehavior = if (shouldUseFloatingTopBar) searchBarScrollBehavior else topAppBarScrollBehavior
                                        val isLibraryRoute = navBackStackEntry?.destination?.route == Screens.Library.route

                                        Box(
                                            modifier = Modifier.offset {
                                                IntOffset(
                                                    x = 0,
                                                    y = if (isLibraryRoute) 0 else currentScrollBehavior.state.heightOffset.toInt()
                                                )
                                            }
                                        ) {
                                            // Gradient shadow background
                                            if (shouldShowBlurBackground) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(AppBarHeight + with(LocalDensity.current) {
                                                            WindowInsets.systemBars.getTop(LocalDensity.current).toDp()
                                                        })
                                                        .background(
                                                            Brush.verticalGradient(
                                                                colors = listOf(
                                                                    surfaceColor.copy(alpha = 0.95f),
                                                                    surfaceColor.copy(alpha = 0.85f),
                                                                    surfaceColor.copy(alpha = 0.6f),
                                                                    Color.Transparent
                                                                )
                                                            )
                                                        )
                                                )
                                            }

                                            TopAppBar(
                                                windowInsets = WindowInsets.safeDrawing.only((if(useRail) {
                                                    WindowInsetsSides.Right
                                                } else WindowInsetsSides.Horizontal) + WindowInsetsSides.Top),
                                                title = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        // app icon
                                                        Icon(
                                                            painter = painterResource(R.drawable.about_appbar_tight),
                                                            contentDescription = null,
                                                            modifier = Modifier
                                                                .size(28.dp)
                                                                .padding(end = 6.dp)
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.app_name),
                                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                },
                                                actions = {
                                                    // Ported from ArchiveTune: one overflow menu (⋮) instead of
                                                    // four separate icons in the app bar.
                                                    Box {
                                                        IconButton(onClick = { overflowMenuExpanded = true }) {
                                                            Icon(
                                                                Icons.Default.MoreVert,
                                                                contentDescription = stringResource(R.string.more_options),
                                                                modifier = Modifier.size(24.dp)
                                                            )
                                                        }
                                                        TopAppBarOverflowMenu(
                                                            expanded = overflowMenuExpanded,
                                                            profileState = menuProfileState,
                                                            accountImageUrl = menuAccountImageUrl,
                                                            hazeState = hazeState,
                                                            pureBlack = pureBlack,
                                                            hasUnreadNews = hasUnreadNews,
                                                            hasUpdateAvailable = BuildConfig.UPDATER_AVAILABLE &&
                                                                Updater.isUpdateAvailable(latestVersionName, BuildConfig.VERSION_NAME),
                                                            onDismissRequest = { overflowMenuExpanded = false },
                                                            onSelect = { destination ->
                                                                overflowMenuExpanded = false
                                                                navController.navigate(destination.route)
                                                            },
                                                            onDiscordClick = {
                                                                overflowMenuExpanded = false
                                                                runCatching {
                                                                    uriHandler.openUri("https://discord.gg/SA9k2THhnG")
                                                                }
                                                            },
                                                        )
                                                    }
                                                },
                                                scrollBehavior = if (navBackStackEntry?.destination?.route == Screens.Library.route) null else if (shouldUseFloatingTopBar) searchBarScrollBehavior else topAppBarScrollBehavior,
                                                colors = TopAppBarDefaults.topAppBarColors(
                                                    containerColor = if (shouldUseFloatingTopBar) Color.Transparent else if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface,
                                                    scrolledContainerColor = if (shouldUseFloatingTopBar) Color.Transparent else if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface,
                                                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                                                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                        }
                                    }
                                    AnimatedVisibility(
                                        visible = active || navBackStackEntry?.destination?.route?.startsWith(OnlineSearchResultRoutePrefix) == true,
                                        enter = fadeIn(animationSpec = tween(durationMillis = if (disableAnimations) 0 else 300)),
                                        exit = fadeOut(animationSpec = tween(durationMillis = if (disableAnimations) 0 else 200))
                                    ) {
                                        TopSearch(
                                            query = query,
                                            onQueryChange = onQueryChange,
                                            onSearch = onSearch,
                                            active = active,
                                            onActiveChange = onActiveChange,
                                            placeholder = {
                                                Text(
                                                    text = stringResource(
                                                        when (searchSource) {
                                                            SearchSource.LOCAL -> R.string.search_library
                                                            SearchSource.ONLINE -> R.string.search_yt_music
                                                        }
                                                    ),
                                                )
                                            },
                                            leadingIcon = {
                                                IconButton(
                                                    onClick = {
                                                        when {
                                                            active -> onActiveChange(false)
                                                            !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } -> {
                                                                navController.navigateUp()
                                                            }

                                                            else -> onActiveChange(true)
                                                        }
                                                    },
                                                    onLongClick = {
                                                        when {
                                                            active -> {}
                                                            !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } -> {
                                                                navController.backToMain()
                                                            }
                                                            else -> {}
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        painterResource(
                                                            if (active ||
                                                                !navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }
                                                            ) {
                                                                R.drawable.arrow_back
                                                            } else {
                                                                R.drawable.search
                                                            },
                                                        ),
                                                        contentDescription = null,
                                                    )
                                                }
                                            },
                                            trailingIcon = {
                                                Row {
                                                    if (active) {
                                                        if (query.text.isNotEmpty()) {
                                                            IconButton(
                                                                onClick = {
                                                                    onQueryChange(
                                                                        TextFieldValue(
                                                                            ""
                                                                        )
                                                                    )
                                                                },
                                                            ) {
                                                                Icon(
                                                                    painter = painterResource(R.drawable.close),
                                                                    contentDescription = null,
                                                                )
                                                            }
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                searchSource =
                                                                    if (searchSource == SearchSource.ONLINE) SearchSource.LOCAL else SearchSource.ONLINE
                                                            },
                                                        ) {
                                                            Icon(
                                                                painter = painterResource(
                                                                    when (searchSource) {
                                                                        SearchSource.LOCAL -> R.drawable.library_music
                                                                        SearchSource.ONLINE -> R.drawable.language
                                                                    },
                                                                ),
                                                                contentDescription = null,
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                            modifier =
                                                Modifier
                                                    .focusRequester(searchBarFocusRequester)
                                                    .let { with(this@BoxWithConstraints) { it.align(Alignment.TopCenter) } },
                                            focusRequester = searchBarFocusRequester,
                                            leftFocusRequester = tvRailFocusRequester,
                                            colors = if (pureBlack && active) {
                                                SearchBarDefaults.colors(
                                                    containerColor = Color.Black,
                                                    dividerColor = Color.DarkGray,
                                                    inputFieldColors = TextFieldDefaults.colors(
                                                        focusedTextColor = Color.White,
                                                        unfocusedTextColor = Color.Gray,
                                                        focusedContainerColor = Color.Transparent,
                                                        unfocusedContainerColor = Color.Transparent,
                                                        cursorColor = Color.White,
                                                        focusedIndicatorColor = Color.Transparent,
                                                        unfocusedIndicatorColor = Color.Transparent,
                                                    )
                                                )
                                            } else {
                                                SearchBarDefaults.colors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                                )
                                            }
                                        ) {
                                            Crossfade(
                                                targetState = searchSource,
                                                animationSpec = tween(durationMillis = if (disableAnimations) 0 else 300),
                                                label = "",
                                                modifier =
                                                    Modifier
                                                        .fillMaxSize()
                                                        // ArchiveTune registers the search overlay as a haze source
                                                        // too, so the bars have content to sample while searching -
                                                        // but never while the login WebView is on screen.
                                                        .then(
                                                            if (hasVisibleLoginWebView) Modifier
                                                            else Modifier.hazeSource(hazeState, zIndex = 1f)
                                                        )
                                                        .padding(bottom = if(!playerBottomSheetState.isDismissed) MiniPlayerHeight else 0.dp)
                                                        .navigationBarsPadding(),
                                            ) { searchSource ->
                                                when (searchSource) {
                                                    SearchSource.LOCAL ->
                                                        LocalSearchScreen(
                                                            query = query.text,
                                                            navController = navController,
                                                            onDismiss = { onActiveChange(false) },
                                                            pureBlack = pureBlack,
                                                        )

                                                    SearchSource.ONLINE ->
                                                        OnlineSearchScreen(
                                                            query = query.text,
                                                            onQueryChange = onQueryChange,
                                                            navController = navController,
                                                            onSearch = {
                                                                navController.navigate(onlineSearchResultRoute(it))
                                                                if (!pauseSearchHistory) {
                                                                    database.query {
                                                                        insert(SearchHistory(query = it))
                                                                    }
                                                                }
                                                            },
                                                            onDismiss = { onActiveChange(false) },
                                                            pureBlack = pureBlack
                                                        )
                                                }
                                            }
                                        }
                                    }
                                },
                                bottomBar = {
                                    Box {
                                        // Ported from ArchiveTune: the mini-player morphs toward the dock's
                                        // geometry in proportion to nav proximity, so it needs the real value.
                                        val navigationProximityProvider: () -> Float =
                                            remember(playerBottomSheetState, bottomNavigationBarHeightState) {
                                                {
                                                    val navRatio =
                                                        (bottomNavigationBarHeightState.value / navVisibleHeight)
                                                            .coerceIn(0f, 1f)
                                                    val isNavTransitioning =
                                                        bottomNavigationBarHeightState.value > 0.dp &&
                                                            bottomNavigationBarHeightState.value < navVisibleHeight
                                                    val morphThreshold = MiniPlayerHeight + MiniPlayerBottomSpacing
                                                    val swipeDeviation =
                                                        if (isNavTransitioning &&
                                                            playerBottomSheetState.targetAnchor == COLLAPSED_ANCHOR
                                                        ) {
                                                            0.dp
                                                        } else {
                                                            playerBottomSheetState.value.let { v ->
                                                                if (v < playerBottomSheetState.collapsedBound) {
                                                                    playerBottomSheetState.collapsedBound - v
                                                                } else {
                                                                    v - playerBottomSheetState.collapsedBound
                                                                }
                                                            }
                                                        }
                                                    val sheetPresence =
                                                        (1f - (swipeDeviation / morphThreshold)).coerceIn(0f, 1f)
                                                    navRatio * sheetPresence
                                                }
                                            }

                                        CompositionLocalProvider(LocalNavigationEventDispatcherOwner provides playerBackDispatcherOwner) {
                                            BottomSheetPlayer(
                                                state = playerBottomSheetState,
                                                navController = navController,
                                                pureBlack = pureBlack,
                                                navigationProximityProvider = navigationProximityProvider,
                                                navigationBarMode = navigationBarMode,
                                            )
                                        }

                                        if(useRail) return@Box

                        val navSlideDistance =
                            bottomInset + floatingBarsBottomPadding + navVisibleHeight

                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .height(navSlideDistance)
                                    .offset {
                                        if (bottomNavigationBarHeight == 0.dp) {
                                            IntOffset(
                                                x = 0,
                                                y = navSlideDistance.roundToPx(),
                                            )
                                        } else {
                                            val slideOffset =
                                                navSlideDistance *
                                                    playerBottomSheetState.progress.coerceIn(
                                                        0f,
                                                        1f,
                                                    )
                                            val hideOffset =
                                                navSlideDistance *
                                                    (1 - bottomNavigationBarHeight.coerceAtMost(navVisibleHeight) / navVisibleHeight)
                                            IntOffset(
                                                x = 0,
                                                y = (slideOffset + hideOffset).roundToPx(),
                                            )
                                        }
                                    },
                        ) {
                                            FloatingNavigationToolbar(
                                                items = navigationItems,
                                                pureBlack = pureBlack,
                                                backgroundStyle = navigationBarBackgroundStyle,
                                                hazeState = hazeState,
                                                navigationBarMode = navigationBarMode,
                                                miniPlayerProximityProvider = navigationProximityProvider,
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .padding(
                                                        start = NavigationBarHorizontalPadding,
                                                        end = NavigationBarHorizontalPadding,
                                                        bottom = bottomInset + floatingBarsBottomPadding,
                                                    ).height(navVisibleHeight),
                                                isSelected = { screen ->
                                                    navBackStackEntry?.destination?.hierarchy?.any { it.route == screen.route } ==
                                                        true
                                                },
                                                onItemClick = { screen, isSelected ->
                                                    val wasPlayerActive = playerBottomSheetState.isExpandedOrExpanding
                                                    if (wasPlayerActive) {
                                                        playerBottomSheetState.collapse(
                                                            if (disableAnimations) snap() else spring(),
                                                        )
                                                    }
                                                    if (!wasPlayerActive || !isSelected) {
                                                        handlePrimaryNavigationClick(screen, isSelected)
                                                    }
                                                },
                                                onSearchItemDoubleClick = {
                                                    searchSource = SearchSource.ONLINE
                                                    openSearch()
                                                },
                                            )

                                        }
                                        // Ported from ArchiveTune: the home quick-actions FAB.
                                        // shouldShowHomeShuffleButton was computed but unused, which is
                                        // why the shuffle/recognition/together button was missing.
                                        val homeOverflowFabBottomPadding =
                                            bottomInset +
                                                floatingBarsBottomPadding +
                                                navVisibleHeight +
                                                HomeOverflowFabSpacing +
                                                if (playerBottomSheetState.isCollapsed) {
                                                    MiniPlayerHeight + MiniPlayerBottomSpacing
                                                } else {
                                                    0.dp
                                                }
                                        HomeOverflowFabVisibility(
                                            visible = showHomeOverflowFab,
                                            modifier =
                                                Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(
                                                        end = NavigationBarHorizontalPadding,
                                                        bottom = homeOverflowFabBottomPadding,
                                                    ),
                                        ) {
                                            // Use the composition locals, not the Activity's injected
                                            // fields: HomeOverflowFab lives inside the content lambda.
                                            val fabDatabase = LocalDatabase.current
                                            val fabPlayerConnection = LocalPlayerConnection.current
                                            HomeOverflowFab(
                                                expanded = homeOverflowMenuExpanded,
                                                onExpandedChange = { homeOverflowMenuExpanded = it },
                                                onShuffleClick = {
                                                    val useLocalSource =
                                                        when {
                                                            allLocalItems.isNotEmpty() && allYtItems.isNotEmpty() -> {
                                                                Random.nextFloat() < 0.5f
                                                            }

                                                            allLocalItems.isNotEmpty() -> {
                                                                true
                                                            }

                                                            else -> {
                                                                false
                                                            }
                                                        }

                                                    coroutineScope.launch(Dispatchers.Main) {
                                                        if (useLocalSource) {
                                                            when (val luckyItem = allLocalItems.random()) {
                                                                is Song -> {
                                                                    fabPlayerConnection?.playQueue(
                                                                        if (luckyItem.song.isLocal) {
                                                                            ListQueue(items = listOf(luckyItem.toMediaItem()))
                                                                        } else {
                                                                            YouTubeQueue.radio(luckyItem.toMediaMetadata())
                                                                        },
                                                                    )
                                                                }

                                                                is Album -> {
                                                                    val albumWithSongs =
                                                                        withContext(Dispatchers.IO) {
                                                                            fabDatabase.albumWithSongs(luckyItem.id).first()
                                                                        }

                                                                    albumWithSongs?.let {
                                                                        fabPlayerConnection?.playQueue(LocalAlbumRadio(it))
                                                                    }
                                                                }

                                                                else -> Unit
                                                            }
                                                        } else {
                                                            when (val luckyItem = allYtItems.random()) {
                                                                is SongItem -> {
                                                                    fabPlayerConnection?.playQueue(
                                                                        YouTubeQueue.radio(luckyItem.toMediaMetadata()),
                                                                    )
                                                                }

                                                                is AlbumItem -> {
                                                                    fabPlayerConnection?.playQueue(
                                                                        YouTubeAlbumRadio(luckyItem.playlistId),
                                                                    )
                                                                }

                                                                is ArtistItem -> {
                                                                    luckyItem.radioEndpoint?.let {
                                                                        fabPlayerConnection?.playQueue(YouTubeQueue(it))
                                                                    }
                                                                }

                                                                is PlaylistItem -> {
                                                                    luckyItem.playEndpoint?.let {
                                                                        fabPlayerConnection?.playQueue(YouTubeQueue.playlist(it))
                                                                    }
                                                                }

                                                                else -> Unit
                                                            }
                                                        }
                                                    }
                                                },
                                                onMusicRecognitionClick = {
                                                    navController.navigate(MusicRecognitionRoute)
                                                },
                                                onMusicTogetherClick = {
                                                    navController.navigate("settings/music_together")
                                                },
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(searchBarScrollBehavior.nestedScrollConnection)
                            ) {
                                var transitionDirection =
                                    AnimatedContentTransitionScope.SlideDirection.Left

                                if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route }) {
                                    if (navigationItems.fastAny { it.route == previousTab }) {
                                        val curIndex = navigationItems.indexOf(
                                            navigationItems.fastFirstOrNull {
                                                it.route == navBackStackEntry?.destination?.route
                                            }
                                        )

                                        val prevIndex = navigationItems.indexOf(
                                            navigationItems.fastFirstOrNull {
                                                it.route == previousTab
                                            }
                                        )

                                        if (prevIndex > curIndex)
                                            AnimatedContentTransitionScope.SlideDirection.Right.also {
                                                transitionDirection = it
                                            }
                                    }
                                }

                                NavHost(
                                    navController = navController,
                                    startDestination = when {
                                        launchMusicRecognitionFromShortcut -> MusicRecognitionRoute
                                        !onboardingCompleted -> "welcome"
                                        else -> when (tabOpenedFromShortcut ?: defaultOpenTab) {
                                            NavigationTab.HOME -> Screens.Home.route
                                            NavigationTab.LIBRARY -> Screens.Library.route
                                            else -> Screens.Home.route
                                        }
                                    },
                                    enterTransition = {
                                        if (disableAnimations) {
                                            fadeIn(tween(0))
                                        } else if (initialState.destination.route in topLevelScreens && targetState.destination.route in topLevelScreens) {
                                            fadeIn(tween(250))
                                        } else {
                                            fadeIn(tween(250)) + slideInHorizontally(animationSpec = tween(250)) { it }
                                        }
                                    },
                                    exitTransition = {
                                        if (disableAnimations) {
                                            fadeOut(tween(0))
                                        } else if (initialState.destination.route in topLevelScreens && targetState.destination.route in topLevelScreens) {
                                            fadeOut(tween(200))
                                        } else {
                                            fadeOut(tween(200)) + slideOutHorizontally(animationSpec = tween(200)) { -it }
                                        }
                                    },
                                    popEnterTransition = {
                                        if (disableAnimations) {
                                            fadeIn(tween(0))
                                        } else if ((initialState.destination.route in topLevelScreens || initialState.destination.route?.startsWith(OnlineSearchResultRoutePrefix) == true) && targetState.destination.route in topLevelScreens) {
                                            fadeIn(tween(250))
                                        } else {
                                            fadeIn(tween(250)) + slideInHorizontally(animationSpec = tween(250)) { -it }
                                        }
                                    },
                                    popExitTransition = {
                                        if (disableAnimations) {
                                            fadeOut(tween(0))
                                        } else if ((initialState.destination.route in topLevelScreens || initialState.destination.route?.startsWith(OnlineSearchResultRoutePrefix) == true) && targetState.destination.route in topLevelScreens) {
                                            fadeOut(tween(200))
                                        } else {
                                            fadeOut(tween(200)) + slideOutHorizontally(animationSpec = tween(200)) { it }
                                        }
                                    },
                                    modifier = Modifier
                                        .then(floatingBarsHazeSourceModifier)
                                        .then(
                                            if (isTvDevice) Modifier
                                                .focusRequester(contentAreaFocusRequester)
                                                .focusGroup()
                                                .focusable()
                                            else Modifier
                                        )
                                        .nestedScroll(
                                            if (navigationItems.fastAny { it.route == navBackStackEntry?.destination?.route } ||
                                                navBackStackEntry?.destination?.route?.startsWith(OnlineSearchResultRoutePrefix) == true
                                            ) {
                                                searchBarScrollBehavior.nestedScrollConnection
                                            } else {
                                                topAppBarScrollBehavior.nestedScrollConnection
                                            }
                                        )
                                ) {
                                    navigationBuilder(
                                        navController,
                                        topAppBarScrollBehavior,
                                        { latestVersionName },
                                        disableAnimations,
                                        onClearUpdateBadge = { latestVersionName = BuildConfig.VERSION_NAME },
                                        onOpenSearch = openSearch,
                                    )
                                }
                            }
                        }
                        }

                        BottomSheetMenu(
                            state = LocalMenuState.current,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )

                        BottomSheetPage(
                            state = LocalBottomSheetPageState.current,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )

                        sharedSong?.let { song ->
                            playerConnection?.let {
                                Dialog(
                                    onDismissRequest = { sharedSong = null },
                                    properties = DialogProperties(usePlatformDefaultWidth = false),
                                ) {
                                    Surface(
                                        modifier = Modifier.padding(24.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        color = AlertDialogDefaults.containerColor,
                                        tonalElevation = AlertDialogDefaults.TonalElevation,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            YouTubeSongMenu(
                                                song = song,
                                                navController = navController,
                                                onDismiss = { sharedSong = null },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        NetworkStatusBanner(
                            state = networkBannerState,
                            modifier =
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(
                                        top = if (shouldShowTopBar) topInset + AppBarHeight + 8.dp else topInset + 8.dp,
                                        start = 16.dp,
                                        end = 16.dp,
                                    )
                                    .zIndex(10f),
                        )
                    }

                    LaunchedEffect(shouldShowSearchBar, openSearchImmediately) {
                        if (shouldShowSearchBar && openSearchImmediately) {
                            onActiveChange(true)
                            try {
                                delay(100)
                                searchBarFocusRequester.requestFocus()
                            } catch (_: Exception) {
                            }
                            openSearchImmediately = false
                        }
                    }
                }
                }
            }
        }
    }

    private fun handleIntent(intent: Intent?, navController: NavHostController) {
        if (intent == null) return
        // In-app deep routes delivered by our own notifications (e.g. the update
        // notification sends "settings/update"). Without this the notification
        // just reopens the app on whatever screen it was last on.
        intent.getStringExtra(EXTRA_NAVIGATE_TO)?.takeIf { it.isNotBlank() }?.let { route ->
            intent.removeExtra(EXTRA_NAVIGATE_TO)
            navController.navigate(route) {
                launchSingleTop = true
            }
            return
        }
        if (intent.action == ACTION_MUSIC_RECOGNITION) {
            navController.openMusicRecognition()
            return
        }
        if (intent.action == "android.media.action.MEDIA_PLAY_FROM_SEARCH") {
            val query =
                (intent.getStringExtra("query")
                    ?: intent.getStringExtra("android.intent.extra.TITLE")
                    ?: "").trim()
            if (query.isNotBlank()) {
                pendingVoiceSearchQuery = query
                startMusicServiceSafely()
                playPendingVoiceSearchIfReady()
            }
            return
        }
        if (handleExternalAudioIntent(intent)) {
            return
        }
        handleDeepLinkIntent(intent, navController)
    }

    private fun handleExternalAudioIntent(intent: Intent): Boolean {
        val incomingUris = buildList {
            intent.data?.let(::add)
            when (intent.action) {
                Intent.ACTION_SEND -> {
                    IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(::add)
                }
                Intent.ACTION_SEND_MULTIPLE -> {
                    addAll(
                        IntentCompat.getParcelableArrayListExtra(
                            intent,
                            Intent.EXTRA_STREAM,
                            Uri::class.java
                        ).orEmpty()
                    )
                }
            }
        }.distinct()

        if (incomingUris.isEmpty()) return false

        val fallbackMimeType = intent.type
        val playableUris = incomingUris.filter { uri ->
            val mimeType = contentResolver.getType(uri)
            mimeType.isAudioMimeType() || fallbackMimeType.isAudioMimeType() || uri.hasAudioExtension()
        }
        if (playableUris.isEmpty()) return false

        pendingDeepLinkQueue = ListQueue(items = playableUris.map(::toExternalAudioMediaItem))
        startMusicServiceSafely()
        playPendingDeepLinkQueueIfReady()
        return true
    }

    private fun toExternalAudioMediaItem(uri: Uri): MediaItem {
        val mediaId = uri.toString()
        val title = resolveExternalAudioTitle(uri)
        val metadata =
            com.shahdullah.nomatune.models.MediaMetadata(
                id = mediaId,
                title = title,
                artists = emptyList(),
                duration = -1,
            )
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(uri)
            .setTag(metadata)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(title)
                    .setIsPlayable(true)
                    .setMediaType(MEDIA_TYPE_MUSIC)
                    .build()
            )
            .build()
    }

    private fun resolveExternalAudioTitle(uri: Uri): String {
        val displayName =
            runCatching {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    val columnIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (columnIndex >= 0 && cursor.moveToFirst()) cursor.getString(columnIndex) else null
                }
            }.getOrNull()
        return displayName
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBefore('?')?.trim()?.takeIf { it.isNotBlank() }
            ?: getString(R.string.unknown)
    }

    private fun String?.isAudioMimeType(): Boolean =
        this?.startsWith("audio/", ignoreCase = true) == true

    private fun Uri.hasAudioExtension(): Boolean {
        val extension = MimeTypeMap.getFileExtensionFromUrl(toString()).orEmpty()
        val normalized = extension.lowercase(Locale.US)
        return normalized in setOf("aac", "flac", "m4a", "mp3", "ogg", "opus", "wav", "webm")
    }

    private fun handleDeepLinkIntent(intent: Intent, navController: NavHostController) {
        val uri = intent.data ?: intent.extras?.getString(Intent.EXTRA_TEXT)?.toUri() ?: return
        val coroutineScope = lifecycleScope

        val authority = uri.authority?.lowercase()
        if (uri.scheme.equals("nomatune", ignoreCase = true) && authority == "together") {
            pendingTogetherJoinLink = uri.toString()
            startMusicServiceSafely()
            joinPendingTogetherIfReady()
            return
        }

        if (uri.scheme.equals("nomatune", ignoreCase = true) && authority == "login") {
            navController.navigate(buildLoginRoute(uri.getQueryParameter(LOGIN_URL_ARGUMENT)))
            return
        }

        when (val path = uri.pathSegments.firstOrNull()) {
            "playlist" -> uri.getQueryParameter("list")?.let { playlistId ->
                if (playlistId.startsWith("OLAK5uy_")) {
                    coroutineScope.launch {
                        YouTube.albumSongs(playlistId).onSuccess { songs ->
                            songs.firstOrNull()?.album?.id?.let { browseId ->
                                navController.navigate("album/$browseId")
                            }
                        }.onFailure { reportException(it) }
                    }
                } else {
                    navController.navigate("online_playlist/$playlistId")
                }
            }

            "browse" -> uri.lastPathSegment?.let { browseId ->
                navController.navigate("album/$browseId")
            }

            "channel", "c" -> uri.lastPathSegment?.let { artistId ->
                navController.navigate("artist/$artistId")
            }

            else -> {
                val videoId = when {
                    path == "watch" -> uri.getQueryParameter("v")
                    uri.host == "youtu.be" -> uri.pathSegments.firstOrNull()
                    else -> null
                }
                val playlistId = uri.getQueryParameter("list")
                val shouldShufflePlaylist = uri.requestsShuffledPlayback()

                videoId?.let { vid ->
                    coroutineScope.launch {
                        val result = withContext(Dispatchers.IO) {
                            YouTube.queue(listOf(vid), playlistId)
                        }

                        result.onSuccess { queued ->
                            val mediaItem =
                                queued.firstOrNull { it.id == vid }?.toMediaItem()
                                    ?: queued.firstOrNull()?.toMediaItem()
                                    ?: MediaItem
                                        .Builder()
                                        .setMediaId(vid)
                                        .setUri(vid)
                                        .setCustomCacheKey(vid)
                                        .build()
                            pendingDeepLinkQueue = ListQueue(items = listOf(mediaItem))
                            startMusicServiceSafely()
                            playPendingDeepLinkQueueIfReady()
                        }.onFailure {
                            reportException(it)
                        }
                    }
                    return
                }

                if (path == "watch" && !playlistId.isNullOrBlank()) {
                    coroutineScope.launch {
                        val result = withContext(Dispatchers.IO) {
                            YouTube.playlist(playlistId)
                        }

                        result.onSuccess { playlistPage ->
                            val endpoint =
                                when {
                                    shouldShufflePlaylist -> playlistPage.playlist.shuffleEndpoint
                                        ?: playlistPage.playlist.playEndpoint
                                    else -> playlistPage.playlist.playEndpoint
                                        ?: playlistPage.playlist.shuffleEndpoint
                                }

                            endpoint?.let {
                                pendingDeepLinkQueue = YouTubeQueue.playlist(it)
                                startMusicServiceSafely()
                                playPendingDeepLinkQueueIfReady()
                            } ?: navController.navigate("online_playlist/$playlistId")
                        }.onFailure {
                            reportException(it)
                        }
                    }
                }
            }
        }
    }

    private fun android.net.Uri.requestsShuffledPlayback(): Boolean {
        val value = getQueryParameter("shuffle")?.trim()?.lowercase(Locale.US) ?: return false
        return value == "1" || value == "true"
    }

    private fun startMusicServiceSafely() {
        runCatching { startService(Intent(this, com.shahdullah.nomatune.playback.MusicService::class.java)) }
            .onFailure { reportException(it) }
    }

    @SuppressLint("ObsoleteSdkInt")
    private fun setSystemBarAppearance(isDark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView.rootView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            window.statusBarColor =
                (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            window.navigationBarColor =
                (if (isDark) Color.Transparent else Color.Black.copy(alpha = 0.2f)).toArgb()
        }
    }

    companion object {
        const val ACTION_SEARCH = "com.shahdullah.nomatune.action.SEARCH"
        const val ACTION_LIBRARY = "com.shahdullah.nomatune.action.LIBRARY"

        /** Intent extra carrying an in-app navigation route, e.g. "settings/update". */
        const val EXTRA_NAVIGATE_TO = "navigate_to"

        /** Route of the in-app Updates screen. */
        const val ROUTE_UPDATE_SETTINGS = "settings/update"
    }
}

val LocalDatabase = staticCompositionLocalOf<MusicDatabase> { error("No database provided") }
val LocalPlayerConnection =
    staticCompositionLocalOf<PlayerConnection?> { error("No PlayerConnection provided") }
val LocalPlayerAwareWindowInsets =
    compositionLocalOf<WindowInsets> { error("No WindowInsets provided") }
val LocalDownloadUtil = staticCompositionLocalOf<DownloadUtil> { error("No DownloadUtil provided") }
val LocalSyncUtils = staticCompositionLocalOf<SyncUtils> { error("No SyncUtils provided") }

private fun Context.isTvDevice(): Boolean {
    val isTelevisionUiMode =
        (resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) ==
            Configuration.UI_MODE_TYPE_TELEVISION
    return isTelevisionUiMode ||
        packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
        packageManager.hasSystemFeature(PackageManager.FEATURE_TELEVISION)
}

/*
 * Ported from ArchiveTune's MainActivity.kt (HomeOverflowFab + HomeOverflowFabVisibility).
 * The composable bodies are unchanged. The shuffle action's PodcastItem/EpisodeItem
 * branches are omitted because NomaTune has no podcast browse route.
 */

private val HomeOverflowFabSpacing = 12.dp
private const val HomeOverflowFabIconRotation = 90f

@Composable
private fun HomeOverflowFabVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter =
            fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                scaleIn(
                    initialScale = 0.8f,
                    animationSpec = motionScheme.defaultSpatialSpec(),
                ),
        exit =
            fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                scaleOut(
                    targetScale = 0.8f,
                    animationSpec = motionScheme.fastSpatialSpec(),
                ),
        label = "homeOverflowFabVisibility",
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeOverflowFab(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onShuffleClick: () -> Unit,
    onMusicRecognitionClick: () -> Unit,
    onMusicTogetherClick: () -> Unit,
) {
    BackHandler(expanded) { onExpandedChange(false) }
    val moreLabel = stringResource(R.string.more)
    val stateLabel =
        stringResource(if (expanded) R.string.home_fab_menu_expanded else R.string.home_fab_menu_collapsed)

    FloatingActionButtonMenu(
        expanded = expanded,
        button = {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = onExpandedChange,
                modifier =
                    Modifier.semantics {
                        traversalIndex = -1f
                        stateDescription = stateLabel
                        contentDescription = moreLabel
                    },
            ) {
                val icon by remember {
                    derivedStateOf { if (checkedProgress > 0.5f) R.drawable.close else R.drawable.more_horiz }
                }
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    modifier =
                        with(ToggleFloatingActionButtonDefaults) {
                            Modifier
                                .animateIcon({ checkedProgress })
                                .graphicsLayer { rotationZ = checkedProgress * HomeOverflowFabIconRotation }
                        },
                )
            }
        },
    ) {
        FloatingActionButtonMenuItem(
            onClick = {
                onExpandedChange(false)
                onMusicRecognitionClick()
            },
            icon = { Icon(painterResource(R.drawable.mic), contentDescription = null) },
            text = { Text(stringResource(R.string.music_recognition)) },
        )
        FloatingActionButtonMenuItem(
            onClick = {
                onExpandedChange(false)
                onMusicTogetherClick()
            },
            icon = { Icon(painterResource(R.drawable.multi_user), contentDescription = null) },
            text = { Text(stringResource(R.string.music_together)) },
        )
        FloatingActionButtonMenuItem(
            onClick = {
                onExpandedChange(false)
                onShuffleClick()
            },
            icon = { Icon(painterResource(R.drawable.shuffle), contentDescription = null) },
            text = { Text(stringResource(R.string.shuffle)) },
        )
    }
}
