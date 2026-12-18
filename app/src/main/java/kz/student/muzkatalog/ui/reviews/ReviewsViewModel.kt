package kz.student.muzkatalog.ui.reviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.ReviewRepository
import kz.student.muzkatalog.domain.model.Review

sealed interface ReviewsUiState {
    data object Loading : ReviewsUiState
    data object Empty : ReviewsUiState

    /** Соңғы өзгертілгені – бірінші (DAO-да ORDER BY updatedAt DESC). */
    data class Content(val reviews: List<Review>) : ReviewsUiState
}

class ReviewsViewModel(repository: ReviewRepository) : ViewModel() {

    val uiState: StateFlow<ReviewsUiState> = repository.observeReviews()
        .map { if (it.isEmpty()) ReviewsUiState.Empty else ReviewsUiState.Content(it) }
        // replayExpirationMillis = 0: экраннан кеткенде ескі мәнді ұмытамыз,
        // қайта оралғанда ескі тізім жыпылықтамай, Room-нан жаңасы келеді
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), ReviewsUiState.Loading)

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                ReviewsViewModel(app.container.reviewRepository)
            }
        }
    }
}
