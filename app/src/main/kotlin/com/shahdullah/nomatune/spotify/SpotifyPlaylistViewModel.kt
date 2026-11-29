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

package com.shahdullah.nomatune.spotify

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.shahdullah.nomatune.spotify.models.SpotifyPlaylist
import com.shahdullah.nomatune.spotify.models.SpotifyTrack
import com.shahdullah.nomatune.utils.reportException
import javax.inject.Inject

@HiltViewModel
class SpotifyPlaylistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: SpotifyLibraryRepository,
) : ViewModel() {
    private val playlistId: String = savedStateHandle.get<String>("playlistId").orEmpty()

    // "Liked Songs" is not a playlist: Spotify keeps it as the account's saved tracks, so
    // the page is the same one with a different source.
    // The "spotify_liked_songs" route carries no playlist id, so a blank one means the
    // saved tracks rather than a broken link.
    private val isLikedSongs: Boolean =
        playlistId.isBlank() || playlistId == LIKED_SONGS_ID

    private val _uiState = MutableStateFlow(SpotifyPlaylistUiState(isLoading = true))
    val uiState: StateFlow<SpotifyPlaylistUiState> = _uiState.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        if (isLikedSongs) {
            viewModelScope.launch(Dispatchers.IO) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
                try {
                    val tracks = repository.likedSongs()
                    _uiState.value = SpotifyPlaylistUiState(
                        tracks = tracks,
                        isLikedSongs = true,
                        isLoading = false,
                    )
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    reportException(error)
                    _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                }
            }
            return
        }
        if (playlistId.isBlank()) {
            _uiState.value = SpotifyPlaylistUiState(errorMessage = "Missing Spotify playlist")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val playlist = repository.playlist(playlistId)
                val tracks = repository.playlistTracks(playlistId)
                _uiState.value = SpotifyPlaylistUiState(
                    playlist = playlist,
                    tracks = tracks,
                    isLoading = false,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                reportException(error)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.message,
                    )
                }
            }
        }
    }
}

@Immutable
data class SpotifyPlaylistUiState(
    val playlist: SpotifyPlaylist? = null,
    val isLikedSongs: Boolean = false,
    val tracks: List<SpotifyTrack> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)
