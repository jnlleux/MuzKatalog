package kz.student.muzkatalog.ui.reviews

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.MusicRepository
import kz.student.muzkatalog.data.repository.ReviewRepository
import kz.student.muzkatalog.domain.model.Album

/** Рецензия жазу бетінің күйлері. */
sealed interface ReviewEditorUiState {
    data object Loading : ReviewEditorUiState

    /** Альбом кэште де, рецензияда да жоқ: көрсететін ештеңе жоқ. */
    data object NotFound : ReviewEditorUiState

    data class Editing(
        val album: Album,
        val rating: Int,
        val text: String,
        /** true – жаңа рецензия, false – бұрынғысын өзгертіп жатыр. */
        val isNew: Boolean,
        val error: ReviewError?,
        /** Сақталғаннан бір нәрсе өзгерді ме (шыққанда сұрау керек пе). */
        val isDirty: Boolean
    ) : ReviewEditorUiState {
        val canSave: Boolean get() = error == null && isDirty
    }
}

class ReviewEditorViewModel(
    musicRepository: MusicRepository,
    private val reviewRepository: ReviewRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    /** Навигация аргументтері: "review/{albumId}?rating={rating}". */
    private val albumId: Long = checkNotNull(savedState[ARG_ALBUM_ID])

    // Жазылып жатқан баға мен мәтін SavedStateHandle-да тұрады:
    // экран бұрылса немесе жүйе қолданбаны жауып тастаса да жоғалмайды.
    // Альбом бетінде жұлдыз басылса, баға навигация аргументінен келеді.
    private val rating: StateFlow<Int> = savedState.getStateFlow(ARG_RATING, 0)
    private val textFlow: StateFlow<String> = savedState.getStateFlow(KEY_TEXT, "")
    private val loaded: StateFlow<Boolean> = savedState.getStateFlow(KEY_LOADED, false)

    private val existing = reviewRepository.observeReview(albumId)

    /**
     * Мәтін өрісі үшін – Compose State, бірден (синхронды) жаңарады.
     * Егер TextField мәнді Flow → combine → stateIn арқылы алса, ол бір кадрға
     * кешігеді де, жылдам тергенде әріптер жоғалады. Сондықтан өріс осыны оқиды,
     * ал тексеру мен санауыш textFlow арқылы есептеледі.
     */
    var text by mutableStateOf(textFlow.value)
        private set

    private val _finished = MutableStateFlow(false)

    /** true болғанда экран жабылады (сақталды немесе өшірілді). */
    val finished: StateFlow<Boolean> = _finished.asStateFlow()

    init {
        // Бар рецензияны жобаға бір рет қана көшіреміз.
        // Экран қайта құрылса, loaded = true, сондықтан пайдаланушының өзгерістері сақталады.
        if (!loaded.value) {
            viewModelScope.launch {
                existing.first()?.let { review ->
                    savedState[ARG_RATING] = review.rating
                    savedState[KEY_TEXT] = review.text
                    text = review.text
                }
                savedState[KEY_LOADED] = true
            }
        }
    }

    /** Альбом кэштен өшіп қалса, рецензиядағы атауы мен мұқабасы жетеді. */
    private val album: Flow<Album?> =
        combine(musicRepository.observeAlbum(albumId), existing) { album, review ->
            album ?: review?.toAlbum()
        }

    val uiState: StateFlow<ReviewEditorUiState> =
        combine(album, existing, rating, textFlow, loaded) { album, review, rating, text, loaded ->
            when {
                !loaded -> ReviewEditorUiState.Loading
                album == null -> ReviewEditorUiState.NotFound
                else -> ReviewEditorUiState.Editing(
                    album = album,
                    rating = rating,
                    text = text,
                    isNew = review == null,
                    error = validateReview(rating, text),
                    isDirty = rating != (review?.rating ?: 0) || text.trim() != (review?.text ?: "")
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReviewEditorUiState.Loading)

    fun setRating(value: Int) {
        savedState[ARG_RATING] = value.coerceIn(1, RATING_MAX)
    }

    fun updateText(value: String) {
        text = value
        savedState[KEY_TEXT] = value
    }

    fun save() {
        val state = uiState.value as? ReviewEditorUiState.Editing ?: return
        if (!state.canSave) return
        viewModelScope.launch {
            reviewRepository.saveReview(state.album, state.rating, state.text)
            _finished.value = true
        }
    }

    fun delete() {
        viewModelScope.launch {
            reviewRepository.deleteReview(albumId)
            _finished.value = true
        }
    }

    companion object {
        const val ARG_ALBUM_ID = "albumId"
        const val ARG_RATING = "rating"
        private const val KEY_TEXT = "text"
        private const val KEY_LOADED = "loaded"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                ReviewEditorViewModel(
                    app.container.musicRepository,
                    app.container.reviewRepository,
                    createSavedStateHandle()
                )
            }
        }
    }
}
