package kz.student.muzkatalog.ui.playlists

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.PlaylistRepository
import kz.student.muzkatalog.domain.model.Track

sealed interface PlaylistDetailUiState {
    data object Loading : PlaylistDetailUiState

    /** Плейлист өшірілген (мысалы, басқа экранда). */
    data object NotFound : PlaylistDetailUiState
    data class Content(val name: String, val tracks: List<Track>) : PlaylistDetailUiState
}

class PlaylistDetailViewModel(
    private val repository: PlaylistRepository,
    savedState: SavedStateHandle
) : ViewModel() {

    val playlistId: Long = checkNotNull(savedState[ARG_PLAYLIST_ID])

    val uiState: StateFlow<PlaylistDetailUiState> =
        combine(
            repository.observePlaylistName(playlistId),
            repository.observePlaylistTracks(playlistId)
        ) { name, tracks ->
            if (name == null) PlaylistDetailUiState.NotFound
            else PlaylistDetailUiState.Content(name, tracks)
        // replayExpirationMillis = 0: экраннан кеткенде ескі мәнді ұмытамыз,
        // қайта оралғанда ескі тізім жыпылықтамай, Room-нан жаңасы келеді
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), PlaylistDetailUiState.Loading)

    fun removeTrack(trackId: Long) {
        viewModelScope.launch { repository.removeTrack(playlistId, trackId) }
    }

    fun deletePlaylist() {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    companion object {
        const val ARG_PLAYLIST_ID = "playlistId"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                PlaylistDetailViewModel(app.container.playlistRepository, createSavedStateHandle())
            }
        }
    }
}
