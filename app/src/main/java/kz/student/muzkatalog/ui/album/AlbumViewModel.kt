package kz.student.muzkatalog.ui.album

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.data.repository.MusicRepository
import kz.student.muzkatalog.data.repository.RefreshResult
import kz.student.muzkatalog.data.repository.ReviewRepository
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.Review
import kz.student.muzkatalog.domain.model.Track

/** Альбом бетінің күйлері. */
sealed interface AlbumUiState {
    data object Loading : AlbumUiState

    /** Альбом кэште жоқ және желіден де алынбады. */
    data class Error(val error: AppError) : AlbumUiState

    /** iTunes мұндай альбомды қайтармады. */
    data object NotFound : AlbumUiState

    /**
     * Альбом бар. Тректер әлі жүктелуі мүмкін (isRefreshing),
     * немесе желі қатесі болып, кэш көрсетіліп тұруы мүмкін (error).
     * review – пайдаланушының осы альбомға жазған рецензиясы (жоқ болса null).
     */
    data class Content(
        val album: Album,
        val tracks: List<Track>,
        val isRefreshing: Boolean,
        val error: AppError?,
        val review: Review? = null
    ) : AlbumUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumViewModel(
    private val repository: MusicRepository,
    private val reviewRepository: ReviewRepository,
    savedState: SavedStateHandle
) : ViewModel() {

    /** Навигация аргументі: "album/{albumId}". */
    private val albumId: Long = checkNotNull(savedState[ARG_ALBUM_ID])
    private val retryCount = MutableStateFlow(0)

    val uiState: StateFlow<AlbumUiState> = retryCount
        .flatMapLatest { load() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AlbumUiState.Loading
        )

    fun retry() {
        retryCount.update { it + 1 }
    }

    /** Іздеудегідей: Room бірден көрсетіледі, қатар желіден жаңартылады. */
    private fun load(): Flow<AlbumUiState> {
        val refresh = flow<RefreshResult?> {
            emit(null)
            emit(repository.refreshAlbum(albumId))
        }
        return combine(
            repository.observeAlbum(albumId),
            repository.observeAlbumTracks(albumId),
            // Рецензия альбоммен бірге келеді: бет алдымен «рецензия жоқ» деп жыпылықтамайды
            reviewRepository.observeReview(albumId),
            refresh
        ) { album, tracks, review, result ->
            when {
                album != null -> AlbumUiState.Content(
                    album = album,
                    tracks = tracks,
                    isRefreshing = result == null,
                    error = (result as? RefreshResult.Error)?.error,
                    review = review
                )
                result == null || result == RefreshResult.Success -> AlbumUiState.Loading
                result is RefreshResult.Error -> AlbumUiState.Error(result.error)
                else -> AlbumUiState.NotFound
            }
        }
    }

    companion object {
        const val ARG_ALBUM_ID = "albumId"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                AlbumViewModel(
                    app.container.musicRepository,
                    app.container.reviewRepository,
                    createSavedStateHandle()
                )
            }
        }
    }
}
