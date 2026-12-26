package kz.student.muzkatalog.ui.artist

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
import kz.student.muzkatalog.data.repository.CatalogRepository
import kz.student.muzkatalog.data.repository.UserMusicRepository
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.Track

data class ArtistUiState(
    val artist: Artist,
    /** null – Room әлі жауап бермеді. */
    val tracks: List<Track>? = null,
    val isFollowed: Boolean = false
)

class ArtistViewModel(
    catalog: CatalogRepository,
    private val userMusic: UserMusicRepository,
    savedState: SavedStateHandle
) : ViewModel() {

    private val name: String = checkNotNull(savedState[ARG_NAME])

    val uiState: StateFlow<ArtistUiState> =
        combine(
            userMusic.observeArtistTracks(name),
            userMusic.observeFollowed(),
            catalog.observeArtists()
        ) { tracks, followed, artists ->
            // Фотосы жоқ болса, бір трегінің мұқабасы
            val image = artists.find { it.name == name }?.imageUrl ?: tracks.firstNotNullOfOrNull { it.artworkUrl }
            ArtistUiState(Artist(name, image), tracks, isFollowed = followed.any { it.name == name })
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArtistUiState(Artist(name, null)))

    fun toggleFollow() {
        val state = uiState.value
        viewModelScope.launch { userMusic.setFollowed(state.artist, !state.isFollowed) }
    }

    companion object {
        const val ARG_NAME = "name"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                ArtistViewModel(
                    app.container.catalogRepository, app.container.userMusicRepository, createSavedStateHandle()
                )
            }
        }
    }
}
