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

package com.shahdullah.nomatune.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import com.shahdullah.nomatune.LocalPlayerAwareWindowInsets
import com.shahdullah.nomatune.R
import com.shahdullah.nomatune.constants.GridThumbnailHeight
import com.shahdullah.nomatune.constants.ShowProfileCardKey
import com.shahdullah.nomatune.utils.rememberPreference
import com.shahdullah.nomatune.ui.component.ChipsRow
import com.shahdullah.nomatune.ui.component.IconButton
import com.shahdullah.nomatune.ui.component.LocalMenuState
import com.shahdullah.nomatune.ui.component.YouTubeGridItem
import com.shahdullah.nomatune.ui.component.shimmer.GridItemPlaceHolder
import com.shahdullah.nomatune.ui.component.shimmer.ShimmerHost
import com.shahdullah.nomatune.ui.menu.YouTubeAlbumMenu
import com.shahdullah.nomatune.ui.menu.YouTubeArtistMenu
import com.shahdullah.nomatune.ui.menu.YouTubePlaylistMenu
import com.shahdullah.nomatune.ui.utils.backToMain
import com.shahdullah.nomatune.viewmodels.AccountViewModel
import com.shahdullah.nomatune.viewmodels.AccountContentType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AccountScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current

    val coroutineScope = rememberCoroutineScope()

    val playlists by viewModel.playlists.collectAsState()
    val albums by viewModel.albums.collectAsState()
    val artists by viewModel.artists.collectAsState()
    val totalPlays by viewModel.totalPlays.collectAsState()
    val qualifiedPlays by viewModel.qualifiedPlays.collectAsState()
    val playsThisMonth by viewModel.playsThisMonth.collectAsState()
    val badgeUnlocks by viewModel.badgeUnlocks.collectAsState()
    // Section C badge statistics.
    val streakDays by viewModel.streakDays.collectAsState()
    val distinctArtistCount by viewModel.distinctArtistCount.collectAsState()
    val newArtistToday by viewModel.newArtistToday.collectAsState()
    val nightPlays by viewModel.nightPlays.collectAsState()
    val dawnPlays by viewModel.dawnPlays.collectAsState()
    val albumCompleted by viewModel.albumCompleted.collectAsState()
    val maxSongPlays by viewModel.maxSongPlays.collectAsState()
    val likedSongCount by viewModel.likedSongCount.collectAsState()
    val localPlaylistCount by viewModel.localPlaylistCount.collectAsState()
    val downloadedSongCount by viewModel.downloadedSongCount.collectAsState()
    val topSongTitle by viewModel.topSongTitle.collectAsState()
    val topArtistName by viewModel.topArtistName.collectAsState()
    val totalListeningTimeMs by viewModel.totalListeningTimeMs.collectAsState()
    val selectedContentType by viewModel.selectedContentType.collectAsState()
    // Section D: one switch (Settings > Appearance) hides the card and
    // everything gamified with it.
    val (showProfileCard, _) = rememberPreference(key = ShowProfileCardKey, defaultValue = true)

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
        contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            if (showProfileCard) {
            NomaTuneProfileSection(
                playlistCount = playlists?.size ?: 0,
                albumCount = albums?.size ?: 0,
                artistCount = artists?.size ?: 0,
                totalPlays = totalPlays,
                qualifiedPlays = qualifiedPlays,
                playsThisMonth = playsThisMonth,
                persistedUnlocks = badgeUnlocks.toSet(),
                onBadgeUnlock = viewModel::unlockBadge,
                streakDays = streakDays,
                distinctArtists = distinctArtistCount,
                newArtistToday = newArtistToday,
                nightPlays = nightPlays,
                dawnPlays = dawnPlays,
                albumCompleted = albumCompleted,
                maxSongPlays = maxSongPlays,
                likedCount = likedSongCount,
                localPlaylistCount = localPlaylistCount,
                downloadedCount = downloadedSongCount,
                topSong = topSongTitle ?: "\u2014",
                topArtist = topArtistName ?: "\u2014",
                listeningTimeMs = totalListeningTimeMs,
            )
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            ChipsRow(
                chips = listOf(
                    AccountContentType.PLAYLISTS to stringResource(R.string.filter_playlists),
                    AccountContentType.ALBUMS to stringResource(R.string.filter_albums),
                    AccountContentType.ARTISTS to stringResource(R.string.filter_artists),
                ),
                currentValue = selectedContentType,
                onValueUpdate = { viewModel.setSelectedContentType(it) },
            )
        }

        when (selectedContentType) {
            AccountContentType.PLAYLISTS -> {
                items(
                    items = playlists.orEmpty().distinctBy { it.id },
                    key = { it.id },
                ) { item ->
                    YouTubeGridItem(
                        item = item,
                        fillMaxWidth = true,
                        modifier = Modifier
                            .combinedClickable(
                                onClick = {
                                    navController.navigate("online_playlist/${item.id}")
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    menuState.show {
                                        YouTubePlaylistMenu(
                                            playlist = item,
                                            coroutineScope = coroutineScope,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                },
                            ),
                    )
                }

                if (playlists == null) {
                    items(8) {
                        ShimmerHost {
                            GridItemPlaceHolder(fillMaxWidth = true)
                        }
                    }
                }
            }

            AccountContentType.ALBUMS -> {
                items(
                    items = albums.orEmpty().distinctBy { it.id },
                    key = { it.id }
                ) { item ->
                    YouTubeGridItem(
                        item = item,
                        fillMaxWidth = true,
                        modifier = Modifier
                            .combinedClickable(
                                onClick = {
                                    navController.navigate("album/${item.id}")
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    menuState.show {
                                        YouTubeAlbumMenu(
                                            albumItem = item,
                                            navController = navController,
                                            onDismiss = menuState::dismiss
                                        )
                                    }
                                }
                            )
                    )
                }

                if (albums == null) {
                    items(8) {
                        ShimmerHost {
                            GridItemPlaceHolder(fillMaxWidth = true)
                        }
                    }
                }
            }

            AccountContentType.ARTISTS -> {
                items(
                    items = artists.orEmpty().distinctBy { it.id },
                    key = { it.id }
                ) { item ->
                    YouTubeGridItem(
                        item = item,
                        fillMaxWidth = true,
                        modifier = Modifier
                            .combinedClickable(
                                onClick = {
                                    navController.navigate("artist/${item.id}")
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    menuState.show {
                                        YouTubeArtistMenu(
                                            artist = item,
                                            onDismiss = menuState::dismiss
                                        )
                                    }
                                }
                            )
                    )
                }

                if (artists == null) {
                    items(8) {
                        ShimmerHost {
                            GridItemPlaceHolder(fillMaxWidth = true)
                        }
                    }
                }
            }
        }
    }

    TopAppBar(
        title = { Text(stringResource(R.string.account)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back),
                    contentDescription = null,
                )
            }
        },
    )
}
