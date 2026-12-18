package kz.student.muzkatalog.ui.playlists

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.PlaylistRepository
import kz.student.muzkatalog.domain.model.Playlist

sealed interface PlaylistsUiState {
    data object Loading : PlaylistsUiState
    data object Empty : PlaylistsUiState
    data class Content(val playlists: List<Playlist>) : PlaylistsUiState
}

class PlaylistsViewModel(private val repository: PlaylistRepository) : ViewModel() {

    val uiState: StateFlow<PlaylistsUiState> = repository.observePlaylists()
        .map { if (it.isEmpty()) PlaylistsUiState.Empty else PlaylistsUiState.Content(it) }
        // replayExpirationMillis = 0: экраннан кеткенде ескі мәнді ұмытамыз,
        // қайта оралғанда ескі тізім жыпылықтамай, Room-нан жаңасы келеді
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), PlaylistsUiState.Loading)

    /** Атау дұрыс болса жасайды және true қайтарады; қате болса диалог ашық қалады. */
    fun createPlaylist(name: String): Boolean {
        if (validatePlaylistName(name) != null) return false
        viewModelScope.launch { repository.createPlaylist(name.trim()) }
        return true
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch { repository.deletePlaylist(playlistId) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                PlaylistsViewModel(app.container.playlistRepository)
            }
        }
    }
}
