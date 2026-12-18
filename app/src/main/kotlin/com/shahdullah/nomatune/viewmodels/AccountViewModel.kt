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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shahdullah.nomatune.db.MusicDatabase
import com.shahdullah.nomatune.ui.screens.ProfileLevel
import com.shahdullah.nomatune.innertube.YouTube
import com.shahdullah.nomatune.innertube.models.AlbumItem
import com.shahdullah.nomatune.innertube.models.ArtistItem
import com.shahdullah.nomatune.innertube.models.PlaylistItem
import com.shahdullah.nomatune.innertube.utils.completed
import com.shahdullah.nomatune.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AccountContentType {
    PLAYLISTS, ALBUMS, ARTISTS
}

@HiltViewModel
class AccountViewModel
    @Inject
    constructor(
        private val database: MusicDatabase,
    ) : ViewModel() {
    val playlists = MutableStateFlow<List<PlaylistItem>?>(null)
    val albums = MutableStateFlow<List<AlbumItem>?>(null)
    val artists = MutableStateFlow<List<ArtistItem>?>(null)

    /** Total songs played — drives the Pilot card's XP and levels. */
    val totalPlays =
        database.getTotalPlays()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Only real listens (≥30s or half the song) count toward XP. */
    val qualifiedPlays =
        database.getQualifiedPlayCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Badge ids unlocked at least once — unlocks are permanent (A2). */
    val badgeUnlocks =
        database.observeBadgeUnlockIds()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun unlockBadge(id: String) {
        viewModelScope.launch {
            database.insertBadgeUnlock(
                com.shahdullah.nomatune.db.entities.BadgeUnlock(id, System.currentTimeMillis()),
            )
        }
    }

    // ── Section C: badge statistics for the new badges ──────────────────────
    val streakDays =
        database.observeQualifiedPlayDays()
            .map { ProfileLevel.currentStreakDays(it, java.time.LocalDate.now().toEpochDay()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val distinctArtistCount =
        database.observeDistinctArtistCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val newArtistToday =
        database.observeNewArtistToday()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val nightPlays =
        database.observeNightPlayCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val dawnPlays =
        database.observeDawnPlayCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val albumCompleted =
        database.observeCompletedAlbumCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val maxSongPlays =
        database.observeMaxSongPlayCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val likedSongCount =
        database.observeLikedSongCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val localPlaylistCount =
        database.observeLocalPlaylistCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val downloadedSongCount =
        database.observeDownloadedSongCount()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    // Section D: card-back stats.
    val topSongTitle =
        database.observeTopSongTitle()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val topArtistName =
        database.observeTopArtistName()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val totalListeningTimeMs =
        database.observeTotalListeningTime()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    /** Songs played since the1st of the current month — shown on the card's recap side. */
    val playsThisMonth =
        database.getPlaysSince(
            java.time.LocalDate.now()
                .withDayOfMonth(1)
                .atStartOfDay(java.time.ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli(),
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    
    // Selected content type for chips
    val selectedContentType = MutableStateFlow(AccountContentType.PLAYLISTS)

    init {
        viewModelScope.launch {
            YouTube.library("FEmusic_liked_playlists").completed().onSuccess {
                playlists.value = it.items.filterIsInstance<PlaylistItem>()
                    .filterNot { it.id == "SE" }
            }.onFailure {
                reportException(it)
            }
            YouTube.library("FEmusic_liked_albums").completed().onSuccess {
                albums.value = it.items.filterIsInstance<AlbumItem>()
            }.onFailure {
                reportException(it)
            }
            YouTube.library("FEmusic_library_corpus_artists").completed().onSuccess {
                artists.value = it.items.filterIsInstance<ArtistItem>()
            }.onFailure {
                reportException(it)
            }
        }
    }
    
    fun setSelectedContentType(contentType: AccountContentType) {
        selectedContentType.value = contentType
    }
}
