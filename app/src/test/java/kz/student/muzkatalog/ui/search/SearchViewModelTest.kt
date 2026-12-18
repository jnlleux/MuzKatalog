package kz.student.muzkatalog.ui.search

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.data.repository.RefreshResult
import kz.student.muzkatalog.domain.model.SearchType
import kz.student.muzkatalog.testutil.FakeMusicRepository
import kz.student.muzkatalog.testutil.MainDispatcherRule
import kz.student.muzkatalog.testutil.testAlbum
import kz.student.muzkatalog.testutil.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeMusicRepository()
    // by lazy: ViewModel setMain орындалғаннан кейін, тест ішінде жасалуы керек
    private val viewModel by lazy { SearchViewModel(repository, SavedStateHandle()) }

    /** stateIn(WhileSubscribed) жазылушы болғанда ғана жұмыс істейді – тестте «экранды» жалғаймыз. */
    private fun TestScope.subscribe() {
        backgroundScope.launch { viewModel.uiState.collect {} }
    }

    private val result get() = viewModel.uiState.value.result

    @Test
    fun `басында Idle күйі`() = runTest {
        subscribe()
        advanceUntilIdle()

        assertEquals(SearchResultState.Idle, result)
    }

    @Test
    fun `іздеу сөзінен кейін тректер көрсетіледі`() = runTest {
        subscribe()
        repository.remoteTracks = listOf(testTrack(1), testTrack(2))

        viewModel.onQueryChange("dimash")
        advanceUntilIdle()

        val state = result as SearchResultState.Results
        assertEquals(2, state.tracks.size)
        assertEquals(false, state.isRefreshing)
        assertEquals(null, state.offlineError)
    }

    @Test
    fun `тез жазғанда желіге бір-ақ сұраныс кетеді`() = runTest {
        subscribe()
        repository.remoteTracks = listOf(testTrack(1))

        viewModel.onQueryChange("d")
        advanceTimeBy(100)
        viewModel.onQueryChange("di")
        advanceTimeBy(100)
        viewModel.onQueryChange("dim")
        advanceUntilIdle()

        // «Барлығы» сүзгісі: тректер мен альбомдар, бірақ тек соңғы сөзбен
        assertEquals(
            setOf("dim" to SearchType.TRACK, "dim" to SearchType.ALBUM),
            repository.refreshCalls.toSet()
        )
        assertEquals(2, repository.refreshCalls.size)
    }

    @Test
    fun `интернет жоқ бірақ кэш бар – кэш пен ескерту көрсетіледі`() = runTest {
        subscribe()
        repository.putInCache("dimash", listOf(testTrack(1)))
        repository.networkError = RefreshResult.Error(AppError.NoInternet)

        viewModel.onQueryChange("dimash")
        advanceUntilIdle()

        val state = result as SearchResultState.Results
        assertEquals(1, state.tracks.size)
        assertEquals(AppError.NoInternet, state.offlineError)
    }

    @Test
    fun `интернет жоқ және кэш бос – Error, Қайталау көмектеседі`() = runTest {
        subscribe()
        repository.networkError = RefreshResult.Error(AppError.Timeout)

        viewModel.onQueryChange("dimash")
        advanceUntilIdle()
        assertEquals(SearchResultState.Error(AppError.Timeout), result)

        // Интернет қайта қосылды, пайдаланушы «Қайталау» басты
        repository.networkError = null
        repository.remoteTracks = listOf(testTrack(1))
        viewModel.retry()
        advanceUntilIdle()

        assertTrue(result is SearchResultState.Results)
    }

    @Test
    fun `ештеңе табылмаса Empty`() = runTest {
        subscribe()
        repository.remoteTracks = emptyList()

        viewModel.onQueryChange("qwertyzxc")
        advanceUntilIdle()

        assertEquals(SearchResultState.Empty, result)
    }

    @Test
    fun `Барлығы сүзгісі тректер мен альбомдарды бірге көрсетеді`() = runTest {
        subscribe()
        repository.remoteTracks = listOf(testTrack(1))
        repository.remoteAlbums = listOf(testAlbum(10))

        viewModel.onQueryChange("dimash")
        advanceUntilIdle()

        val state = result as SearchResultState.Results
        assertEquals(1, state.tracks.size)
        assertEquals(1, state.albums.size)
    }

    @Test
    fun `Альбомдар чипі тек альбомдарды сұрайды`() = runTest {
        subscribe()
        repository.remoteTracks = listOf(testTrack(1))
        repository.remoteAlbums = listOf(testAlbum(10))

        viewModel.onFilterChange(SearchFilter.ALBUMS)
        viewModel.onQueryChange("dimash")
        advanceUntilIdle()

        assertEquals(SearchFilter.ALBUMS, viewModel.uiState.value.filter)
        assertEquals(listOf("dimash" to SearchType.ALBUM), repository.refreshCalls)
        val state = result as SearchResultState.Results
        assertTrue(state.tracks.isEmpty())
        assertEquals(1, state.albums.size)
    }

    @Test
    fun `бір сұраныс сәтсіз болса қате көрсетіледі`() = runTest {
        subscribe()
        repository.networkError = RefreshResult.Error(AppError.NoInternet)

        viewModel.onQueryChange("dimash")
        advanceUntilIdle()

        assertEquals(SearchResultState.Error(AppError.NoInternet), result)
    }

    @Test
    fun `өрісті тазаласа Idle қайтады`() = runTest {
        subscribe()
        repository.remoteTracks = listOf(testTrack(1))
        viewModel.onQueryChange("dimash")
        advanceUntilIdle()

        viewModel.onQueryChange("")
        advanceUntilIdle()

        assertEquals(SearchResultState.Idle, result)
    }
}
