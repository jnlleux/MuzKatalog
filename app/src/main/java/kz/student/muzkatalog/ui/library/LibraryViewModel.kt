package kz.student.muzkatalog.ui.library

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kz.student.muzkatalog.MuzKatalogApp
import kz.student.muzkatalog.data.repository.ApiResult
import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.data.repository.LibraryRepository
import kz.student.muzkatalog.data.repository.UserMusicRepository
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.DownloadStatus
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.domain.model.SavedTrack
import kz.student.muzkatalog.domain.model.Track

/** «Тегін музыка» тізімінің күйлері. */
sealed interface FreeMusicState {
    /** Jamendo кілті қосылмаған. */
    data object NotConfigured : FreeMusicState
    data object Loading : FreeMusicState
    data object Empty : FreeMusicState
    data class Error(val error: AppError) : FreeMusicState
    data class Content(
        val tracks: List<FreeTrack>,
        /** null – бәрі көрсетілді. */
        val nextOffset: Int?,
        val isPopular: Boolean,
        val isLoadingMore: Boolean = false,
        val moreError: AppError? = null
    ) : FreeMusicState
}

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val userMusic: UserMusicRepository
) : ViewModel() {

    val liked: StateFlow<List<Track>?> = userMusic.observeLiked()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val history: StateFlow<List<Track>?> = userMusic.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val followed: StateFlow<List<Artist>?> = userMusic.observeFollowed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun unlike(track: Track) {
        viewModelScope.launch { userMusic.setReaction(track, null) }
    }

    fun clearHistory() {
        viewModelScope.launch { userMusic.clearHistory() }
    }

    /** null – Room әлі жауап бермеді. */
    val saved: StateFlow<List<SavedTrack>?> = repository.observeSaved()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val downloads: StateFlow<Map<String, DownloadStatus>> = repository.downloads

    var query by mutableStateOf("")
        private set

    private val _freeMusic = MutableStateFlow<FreeMusicState>(FreeMusicState.Loading)
    val freeMusic: StateFlow<FreeMusicState> = _freeMusic.asStateFlow()

    /** Тізімде қай сөздің нәтижесі тұр (өрістегі мәтін өзгеріп үлгеруі мүмкін). */
    private var shownQuery: String? = null
    private var searchJob: Job? = null

    fun onQueryChange(value: String) {
        query = value
    }

    /** Бөлім алғаш ашылғанда танымал тректерді жүктейді. */
    fun loadPopularOnce() {
        if (shownQuery == null) search()
    }

    fun searchFor(text: String) {
        query = text
        search()
    }

    /** «Іздеу» пернесі басылғанда ғана сұраймыз: Jamendo-да сұраныс саны шектеулі. */
    fun search() {
        if (!repository.isFreeMusicAvailable) {
            _freeMusic.value = FreeMusicState.NotConfigured
            return
        }
        val text = query.trim()
        shownQuery = text
        searchJob?.cancel()
        _freeMusic.value = FreeMusicState.Loading
        searchJob = viewModelScope.launch {
            _freeMusic.value = when (val result = repository.search(text, offset = 0)) {
                is ApiResult.Failure -> FreeMusicState.Error(result.error)
                is ApiResult.Success ->
                    if (result.data.tracks.isEmpty()) FreeMusicState.Empty
                    else FreeMusicState.Content(result.data.tracks, result.data.nextOffset, isPopular = text.isEmpty())
            }
        }
    }

    fun loadMore() {
        val current = _freeMusic.value as? FreeMusicState.Content ?: return
        val offset = current.nextOffset ?: return
        if (current.isLoadingMore) return
        _freeMusic.value = current.copy(isLoadingMore = true, moreError = null)
        searchJob = viewModelScope.launch {
            _freeMusic.value = when (val result = repository.search(shownQuery.orEmpty(), offset)) {
                is ApiResult.Failure -> current.copy(moreError = result.error)
                is ApiResult.Success -> current.copy(
                    // Беттер арасында трек қайталануы мүмкін, ал LazyColumn кілті бірегей болуы керек
                    tracks = (current.tracks + result.data.tracks).distinctBy { it.id },
                    nextOffset = result.data.nextOffset,
                    moreError = null
                )
            }
        }
    }

    fun download(track: FreeTrack) = repository.download(track)

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    /** onDone(қосылғаны, қосылмағаны). */
    fun import(uris: List<String>, onDone: (Int, Int) -> Unit) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val added = uris.count { repository.import(it) }
            onDone(added, uris.size - added)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as MuzKatalogApp
                LibraryViewModel(app.container.libraryRepository, app.container.userMusicRepository)
            }
        }
    }
}
