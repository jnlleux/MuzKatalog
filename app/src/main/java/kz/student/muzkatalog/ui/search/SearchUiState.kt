package kz.student.muzkatalog.ui.search

import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.Track

/** Экрандағы чиптер. «Барлығы» тректер мен альбомдарды бірге көрсетеді. */
enum class SearchFilter { ALL, TRACKS, ALBUMS }

/** Іздеу экранының толық күйі. Іздеу мәтіні бөлек ағында (ViewModel.query). */
data class SearchUiState(
    val filter: SearchFilter = SearchFilter.ALL,
    val result: SearchResultState = SearchResultState.Idle
)

/** Нәтиже бөлігінің күйлері. Экран when арқылы әрқайсысын өз түрінде көрсетеді. */
sealed interface SearchResultState {
    /** Іздеу сөзі әлі енгізілмеген. */
    data object Idle : SearchResultState

    /** Кэште ештеңе жоқ, желіден күтіп отырмыз. */
    data object Loading : SearchResultState

    /** API ештеңе таппады. */
    data object Empty : SearchResultState

    /** Кэш бос және желі қатесі: «Қайталау» батырмасы көрсетіледі. */
    data class Error(val error: AppError) : SearchResultState

    /**
     * Көрсететін дерек бар.
     * isRefreshing – фонда жаңартылып жатыр;
     * offlineError – жаңарту сәтсіз болды, бірақ кэштегі дерек көрсетіліп тұр.
     */
    data class Results(
        val tracks: List<Track>,
        val albums: List<Album>,
        val isRefreshing: Boolean,
        val offlineError: AppError?
    ) : SearchResultState
}
