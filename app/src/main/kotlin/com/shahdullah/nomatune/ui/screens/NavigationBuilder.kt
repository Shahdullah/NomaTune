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

package com.shahdullah.nomatune.ui.screens

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.shahdullah.nomatune.LocalPlayerAwareWindowInsets
import com.shahdullah.nomatune.BuildConfig
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.constants.DarkModeKey
import com.shahdullah.nomatune.constants.UpdateChannel
import com.shahdullah.nomatune.constants.PureBlackKey
import com.shahdullah.nomatune.ui.component.BottomSheet
import com.shahdullah.nomatune.ui.component.BottomSheetMenu
import com.shahdullah.nomatune.ui.component.LocalMenuState
import com.shahdullah.nomatune.ui.component.rememberBottomSheetState
import com.shahdullah.nomatune.ui.screens.BrowseScreen
import com.shahdullah.nomatune.ui.screens.artist.ArtistAlbumsScreen
import com.shahdullah.nomatune.ui.screens.artist.ArtistItemsScreen
import com.shahdullah.nomatune.ui.screens.artist.ArtistScreen
import com.shahdullah.nomatune.ui.screens.artist.ArtistSongsScreen
import com.shahdullah.nomatune.ui.screens.downloads.DownloadLibraryScreen
import com.shahdullah.nomatune.ui.screens.library.LocalSongScreen
import com.shahdullah.nomatune.ui.screens.library.LibraryScreen
import com.shahdullah.nomatune.ui.screens.playlist.AutoPlaylistScreen
import com.shahdullah.nomatune.ui.screens.playlist.LocalPlaylistScreen
import com.shahdullah.nomatune.ui.screens.playlist.OnlinePlaylistScreen
import com.shahdullah.nomatune.ui.screens.playlist.SpotifyPlaylistScreen
import com.shahdullah.nomatune.ui.screens.playlist.TopPlaylistScreen
import com.shahdullah.nomatune.ui.screens.playlist.CachePlaylistScreen
import com.shahdullah.nomatune.ui.screens.search.OnlineSearchResultArgument
import com.shahdullah.nomatune.ui.screens.search.OnlineSearchResultRoute
import com.shahdullah.nomatune.ui.screens.search.OnlineSearchResultRoutePrefix
import com.shahdullah.nomatune.ui.screens.search.OnlineSearchResult
import com.shahdullah.nomatune.ui.screens.settings.AboutScreen
import com.shahdullah.nomatune.ui.screens.settings.AccountSettings
import com.shahdullah.nomatune.ui.screens.settings.AiIntegrationSettings
import com.shahdullah.nomatune.ui.screens.settings.AodCustomizedScreen
import com.shahdullah.nomatune.ui.screens.settings.AppearanceSettings
import com.shahdullah.nomatune.ui.screens.settings.CustomizeBackground
import com.shahdullah.nomatune.ui.screens.settings.BackupAndRestore
import com.shahdullah.nomatune.ui.screens.settings.ChangelogScreen
import com.shahdullah.nomatune.ui.screens.settings.ContentSettings
import com.shahdullah.nomatune.ui.screens.settings.DarkMode
import com.shahdullah.nomatune.ui.screens.settings.DiscordSettings
import com.shahdullah.nomatune.ui.screens.settings.DebugSettings
import com.shahdullah.nomatune.ui.screens.settings.IntegrationScreen
import com.shahdullah.nomatune.ui.screens.settings.LastFMSettings
import com.shahdullah.nomatune.ui.screens.settings.LyricsAnimationSettings
import com.shahdullah.nomatune.ui.screens.settings.LyricsSettings
import com.shahdullah.nomatune.ui.screens.settings.MusicTogetherScreen
import com.shahdullah.nomatune.ui.screens.settings.PalettePickerScreen
import com.shahdullah.nomatune.ui.screens.settings.PlayerSettings
import com.shahdullah.nomatune.ui.screens.settings.PoTokenScreen
import com.shahdullah.nomatune.ui.screens.settings.PrivacySettings
import com.shahdullah.nomatune.ui.screens.settings.InternetSettings
import com.shahdullah.nomatune.ui.screens.settings.SettingsScreen
import com.shahdullah.nomatune.ui.screens.settings.StorageSettings
import com.shahdullah.nomatune.ui.screens.settings.ThemeCreatorScreen
import com.shahdullah.nomatune.ui.screens.settings.UpdateScreen
import com.shahdullah.nomatune.musicrecognition.MusicRecognitionRoute
import com.shahdullah.nomatune.ui.screens.musicrecognition.MusicRecognitionScreen
import com.shahdullah.nomatune.ui.utils.ShowMediaInfo
import com.shahdullah.nomatune.utils.rememberEnumPreference
import com.shahdullah.nomatune.ui.screens.onboarding.OnboardingRoute
import com.shahdullah.nomatune.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.navigationBuilder(
    navController: NavHostController,
    scrollBehavior: TopAppBarScrollBehavior,
    latestVersionName: () -> String,
    disableAnimations: Boolean = false,
    onClearUpdateBadge: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
) {
    composable(Screens.Home.route) {
        HomeScreen(navController)
    }
    /**
     * NomaTune's search is the expanding top bar rather than its own screen, so this
     * route exists purely as a navigation target: it pops straight back to Home and asks
     * the host to focus the search bar. Without it, any screen linking to
     * [Screens.Search.route] throws and the app crashes.
     */
    composable(Screens.Search.route) {
        LaunchedEffect(Unit) {
            navController.popBackStack(Screens.Home.route, inclusive = false)
            onOpenSearch()
        }
    }
    composable(
        Screens.Library.route,
    ) {
        LibraryScreen(navController, scrollBehavior)
    }
    composable("local_songs") {
        LocalSongScreen(navController)
    }
    composable("downloads") {
        DownloadLibraryScreen(navController)
    }
    composable("history") {
        HistoryScreen(navController)
    }
    composable("stats") {
        StatsScreen(navController)
    }
    composable("news") {
        NewsScreen(navController)
    }
    composable(
        route = "view_news/{newsId}",
        arguments = listOf(
            navArgument("newsId") { type = NavType.StringType },
        ),
    ) {
        ViewNewsScreen(navController)
    }
    composable(
        route = "year_in_music?year={year}",
        arguments = listOf(
            navArgument("year") {
                type = NavType.IntType
                defaultValue = -1
            }
        ),
    ) { backStackEntry ->
        val selectedYear = backStackEntry.arguments?.getInt("year")?.takeIf { it > 0 }
        YearInMusicScreen(
            navController = navController,
            initialYear = selectedYear,
        )
    }
    composable(MusicRecognitionRoute) {
        MusicRecognitionScreen(navController)
    }
    composable(Screens.MoodAndGenres.route) {
        MoodAndGenresScreen(navController)
    }
    composable("account") {
        AccountScreen(navController, scrollBehavior)
    }
    composable("new_release") {
        NewReleaseScreen(navController, scrollBehavior)
    }
    composable("charts_screen") {
       ChartsScreen(navController)
    }
    composable(
        route = "browse/{browseId}",
        arguments = listOf(
            navArgument("browseId") {
                type = NavType.StringType
            }
        )
    ) {
        BrowseScreen(
            navController,
            scrollBehavior,
            it.arguments?.getString("browseId")
        )
    }
    composable(
        route = OnlineSearchResultRoute,
        arguments =
        listOf(
            navArgument(OnlineSearchResultArgument) {
                type = NavType.StringType
            },
        ),
        enterTransition = {
            if (disableAnimations) {
                fadeIn(tween(0))
            } else {
                fadeIn(tween(250))
            }
        },
        exitTransition = {
            if (disableAnimations) {
                fadeOut(tween(0))
            } else if (targetState.destination.route?.startsWith(OnlineSearchResultRoutePrefix) == true) {
                fadeOut(tween(200))
            } else {
                fadeOut(tween(200)) + slideOutHorizontally { -it / 2 }
            }
        },
        popEnterTransition = {
            if (disableAnimations) {
                fadeIn(tween(0))
            } else if (initialState.destination.route?.startsWith(OnlineSearchResultRoutePrefix) == true) {
                fadeIn(tween(250))
            } else {
                fadeIn(tween(250)) + slideInHorizontally { -it / 2 }
            }
        },
        popExitTransition = {
            if (disableAnimations) {
                fadeOut(tween(0))
            } else {
                fadeOut(tween(200))
            }
        },
    ) {
        OnlineSearchResult(navController)
    }
    composable(
        route = "album/{albumId}",
        arguments =
        listOf(
            navArgument("albumId") {
                type = NavType.StringType
            },
        ),
    ) {
        AlbumScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}",
        arguments =
        listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        ArtistScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/songs",
        arguments =
        listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
        ),
    ) {
        ArtistSongsScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/albums",
        arguments = listOf(
            navArgument("artistId") {
                type = NavType.StringType
            }
        )
    ) {
        ArtistAlbumsScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/items?browseId={browseId}&params={params}",
        arguments =
        listOf(
            navArgument("artistId") {
                type = NavType.StringType
            },
            navArgument("browseId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        ArtistItemsScreen(navController, scrollBehavior)
    }
    composable(
        route = "online_playlist/{playlistId}",
        arguments =
        listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
    ) {
        OnlinePlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "local_playlist/{playlistId}",
        arguments =
        listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
    ) {
        LocalPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "spotify_playlist/{playlistId}",
        arguments =
        listOf(
            navArgument("playlistId") {
                type = NavType.StringType
            },
        ),
    ) {
        SpotifyPlaylistScreen(navController, scrollBehavior)
    }
    // The Liked Songs button in the Spotify library used to navigate to "spotify_liked_songs",
    // which was never registered - tapping it crashed the app. It is the same page as a
    // playlist, reading the account's saved tracks instead.
    composable(
        route = "spotify_liked_songs",
    ) {
        SpotifyPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "auto_playlist/{playlist}",
        arguments =
        listOf(
            navArgument("playlist") {
                type = NavType.StringType
            },
        ),
    ) {
        // The mixes tab already links to auto_playlist/downloaded; that used to land on an
        // empty auto-playlist. "downloaded" is a real page now, so route it there.
        val playlistArgument = it.arguments?.getString("playlist")
        if (playlistArgument == "downloaded") {
            DownloadLibraryScreen(navController)
        } else {
            AutoPlaylistScreen(navController, scrollBehavior)
        }
    }
    composable(
        route = "cache_playlist/{playlist}",
        arguments =
            listOf(
                navArgument("playlist") {
                    type = NavType.StringType
            },
        ),
    ) {
        CachePlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "top_playlist/{top}",
        arguments =
        listOf(
            navArgument("top") {
                type = NavType.StringType
            },
        ),
    ) {
        TopPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "youtube_browse/{browseId}?params={params}",
        arguments =
        listOf(
            navArgument("browseId") {
                type = NavType.StringType
                nullable = true
            },
            navArgument("params") {
                type = NavType.StringType
                nullable = true
            },
        ),
    ) {
        YouTubeBrowseScreen(navController)
    }
    composable("settings") {
        SettingsScreen(navController, scrollBehavior, latestVersionName())
    }
    composable("settings/account") {
        AccountSettings(navController, scrollBehavior, latestVersionName())
    }
    composable("settings/appearance") {
        AppearanceSettings(navController, scrollBehavior)
    }
    composable("settings/appearance/aod_customized") {
        AodCustomizedScreen(navController, scrollBehavior)
    }
    composable("settings/appearance/palette_picker") {
        PalettePickerScreen(navController)
    }
    composable("settings/appearance/lyrics_animations") {
        LyricsAnimationSettings(navController, scrollBehavior)
    }
    composable("settings/appearance/theme_creator") {
        ThemeCreatorScreen(navController)
    }
    composable("settings/content") {
        ContentSettings(navController)
    }
    composable("settings/lyrics") {
        LyricsSettings(navController)
    }
    composable("settings/internet") {
        InternetSettings(navController, scrollBehavior)
    }
    composable("settings/player") {
        PlayerSettings(navController, scrollBehavior)
    }
    composable("settings/storage") {
        StorageSettings(navController, scrollBehavior)
    }
    composable("settings/privacy") {
        PrivacySettings(navController, scrollBehavior)
    }
    composable("settings/backup_restore") {
        BackupAndRestore(navController, scrollBehavior)
    }
    composable("settings/discord") {
        DiscordSettings(navController, scrollBehavior)
    }
    composable("settings/integration") {
        IntegrationScreen(navController, scrollBehavior)
    }
    composable("settings/ai_integration") {
        AiIntegrationSettings(navController)
    }
    composable("settings/music_together") {
        MusicTogetherScreen(navController)
    }
    composable("settings/lastfm") {
        LastFMSettings(navController, scrollBehavior)
    }
    composable("settings/discord/experimental") {
        com.shahdullah.nomatune.ui.screens.settings.DiscordExperimental(navController)
    }
    composable("settings/misc") {
        DebugSettings(navController)
    }
    if (BuildConfig.UPDATER_AVAILABLE) {
        composable("settings/update") {
            UpdateScreen(navController, scrollBehavior, onUpToDate = onClearUpdateBadge)
        }
    }
    composable(
        route = "settings/changelog?channel={channel}",
        arguments = listOf(
            navArgument("channel") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        val channelName = backStackEntry.arguments?.getString("channel")
        val channel = channelName?.let {
            runCatching { UpdateChannel.valueOf(it) }.getOrNull()
        } ?: UpdateChannel.STABLE
        ChangelogScreen(navController, scrollBehavior, channel = channel)
    }
    composable("settings/about") {
        AboutScreen(navController, scrollBehavior)
    }
    composable("settings/po_token") {
        PoTokenScreen(navController, scrollBehavior)
    }
    composable("customize_background") {
        CustomizeBackground(navController)
    }
    composable(
        route = "$LOGIN_ROUTE?$LOGIN_URL_ARGUMENT={$LOGIN_URL_ARGUMENT}",
        arguments = listOf(
            navArgument(LOGIN_URL_ARGUMENT) {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            }
        )
    ) { backStackEntry ->
        // ArchiveTune pins the login WebView to constant system-bar insets instead of the
        // player-aware insets the rest of the app uses:
        //
        //     CompositionLocalProvider(
        //         LocalPlayerAwareWindowInsets provides WindowInsets.systemBars,
        //     ) { LoginScreen(...) }
        //
        // The player-aware value is recomputed whenever the mini-player, floating toolbar or
        // bottom sheet changes, and every recomputation re-pads and re-lays-out the WebView.
        // That relayout is what drops the WebView's painted layer and leaves the white window
        // background showing over the top of Google's form.
        CompositionLocalProvider(
            LocalPlayerAwareWindowInsets provides WindowInsets.systemBars,
        ) {
            LoginScreen(
                navController,
                startUrl = backStackEntry.arguments?.getString(LOGIN_URL_ARGUMENT)?.let(Uri::decode)
            )
        }
    }
    composable("welcome") {
        OnboardingRoute(
            onNavigateToHome = {
                navController.navigate(Screens.Home.route) {
                    popUpTo("welcome") { inclusive = true }
                }
            }
        )
    }
}
