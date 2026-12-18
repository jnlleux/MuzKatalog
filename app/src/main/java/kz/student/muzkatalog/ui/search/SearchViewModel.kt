package kz.student.muzkatalog.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.MusicRepository
import kz.student.muzkatalog.data.repository.RefreshResult
import kz.student.muzkatalog.domain.model.SearchType

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val repository: MusicRepository,
    private val savedState: SavedStateHandle
) : ViewModel() {

    /** TextField осыны тікелей көрсетеді. SavedStateHandle процесс өлсе де мәтінді сақтайды. */
    val query: StateFlow<String> = savedState.getStateFlow(KEY_QUERY, "")
    private val filter: StateFlow<SearchFilter> = savedState.getStateFlow(KEY_FILTER, SearchFilter.ALL)
    private val retryCount = MutableStateFlow(0)

    val uiState: StateFlow<SearchUiState> =
        combine(
            // Әр әріпке сұраныс жібермейміз: жазу 500 мс тоқтағанда ғана іздейміз.
            // Өріс тазаланса, бірден Idle көрсетеміз.
            query.debounce { if (it.isBlank()) 0L else DEBOUNCE_MS }
                .map { it.trim() }
                .distinctUntilChanged(),
            filter,
            retryCount
        ) { text, selected, _ -> text to selected }
            // Жаңа сөз не сүзгі келсе, ескі іздеу (желі сұранысы да) тоқтатылады
            .flatMapLatest { (text, selected) ->
                if (text.isEmpty()) flowOf(SearchResultState.Idle) else search(text, selected)
            }
            .combine(filter) { result, selected -> SearchUiState(selected, result) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = SearchUiState()
            )

    fun onQueryChange(text: String) {
        savedState[KEY_QUERY] = text
    }

    fun onFilterChange(newFilter: SearchFilter) {
        savedState[KEY_FILTER] = newFilter
    }

    fun retry() {
        retryCount.update { it + 1 }
    }

    /**
     * Room-дағы кэшті бірден көрсетеміз, ал қатар желіден жаңартамыз.
     * refresh ағыны: алдымен null (жүріп жатыр), содан кейін нәтиже.
     */
    private fun search(text: String, selected: SearchFilter): Flow<SearchResultState> {
        val refresh: Flow<RefreshResult?> = flow {
            emit(null)
            emit(refreshFor(text, selected))
        }
        val tracks = if (selected == SearchFilter.ALBUMS) flowOf(emptyList()) else repository.observeTracks(text)
        val albums = if (selected == SearchFilter.TRACKS) flowOf(emptyList()) else repository.observeAlbums(text)

        return combine(tracks, albums, refresh) { trackList, albumList, result ->
            if (trackList.isNotEmpty() || albumList.isNotEmpty()) {
                SearchResultState.Results(
                    tracks = trackList,
                    albums = albumList,
                    isRefreshing = result == null,
                    offlineError = (result as? RefreshResult.Error)?.error
                )
            } else {
                when (result) {
                    // Желі әлі жауап бермеді немесе Room жаңа тізімді енді жібереді
                    null, RefreshResult.Success -> SearchResultState.Loading
                    RefreshResult.Empty -> SearchResultState.Empty
                    is RefreshResult.Error -> SearchResultState.Error(result.error)
                }
            }
        }
    }

    /** «Барлығы»: тректер мен альбомдарды параллель сұраймыз (async, 9-дәріс). */
    private suspend fun refreshFor(text: String, selected: SearchFilter): RefreshResult =
        when (selected) {
            SearchFilter.TRACKS -> repository.refreshSearch(text, SearchType.TRACK)
            SearchFilter.ALBUMS -> repository.refreshSearch(text, SearchType.ALBUM)
            SearchFilter.ALL -> coroutineScope {
                val tracks = async { repository.refreshSearch(text, SearchType.TRACK) }
                val albums = async { repository.refreshSearch(text, SearchType.ALBUM) }
                mergeResults(tracks.await(), albums.await())
            }
        }

    /** Екі нәтижені біріктіру: қате болса – қате, әйтпесе біреуі табылса – Success. */
    private fun mergeResults(first: RefreshResult, second: RefreshResult): RefreshResult = when {
        first is RefreshResult.Error -> first
        second is RefreshResult.Error -> second
        first == RefreshResult.Success || second == RefreshResult.Success -> RefreshResult.Success
        else -> RefreshResult.Empty
    }

    companion object {
        private const val KEY_QUERY = "query"
        private const val KEY_FILTER = "filter"
        const val DEBOUNCE_MS = 500L

        /** Қолмен DI: репозиторийді AppContainer-ден аламыз. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                SearchViewModel(app.container.musicRepository, createSavedStateHandle())
            }
        }
    }
}
