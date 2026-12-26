package kz.student.muzkatalog.ui.library

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.repository.ApiResult
import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.data.repository.LibraryRepository
import kz.student.muzkatalog.domain.model.DownloadStatus
import kz.student.muzkatalog.domain.model.FreeMusicPage
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.domain.model.SavedTrack
import kz.student.muzkatalog.testutil.FakeUserMusicRepository
import kz.student.muzkatalog.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private class FakeLibraryRepository(override val isFreeMusicAvailable: Boolean = true) : LibraryRepository {
        override val downloads = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
        val pages = mutableMapOf<Int, ApiResult<FreeMusicPage>>()
        val calls = mutableListOf<Pair<String, Int>>()

        override fun observeSaved(): Flow<List<SavedTrack>> = MutableStateFlow(emptyList())
        override suspend fun search(query: String, offset: Int): ApiResult<FreeMusicPage> {
            calls += query to offset
            return pages.getValue(offset)
        }

        override fun download(track: FreeTrack) = Unit
        override suspend fun import(uri: String): Boolean = uri.startsWith("audio")
        override suspend fun delete(id: Long) = Unit
    }

    private fun track(id: Int) = FreeTrack("$id", "Трек $id", "", null, "https://a", null, "", null)
    private fun page(ids: IntRange, next: Int?) = ApiResult.Success(FreeMusicPage(ids.map(::track), next))

    @Test
    fun `кілт жоқ болса желіге сұраныс кетпейді`() = runTest {
        val repository = FakeLibraryRepository(isFreeMusicAvailable = false)
        val viewModel = LibraryViewModel(repository, FakeUserMusicRepository())
        viewModel.loadPopularOnce()
        advanceUntilIdle()

        assertEquals(FreeMusicState.NotConfigured, viewModel.freeMusic.value)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `келесі бет қайталанусыз қосылады`() = runTest {
        val repository = FakeLibraryRepository()
        repository.pages[0] = page(1..3, next = 3)
        repository.pages[3] = page(3..5, next = null)
        val viewModel = LibraryViewModel(repository, FakeUserMusicRepository())
        viewModel.loadPopularOnce()
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()

        val state = viewModel.freeMusic.value as FreeMusicState.Content
        assertEquals(listOf("1", "2", "3", "4", "5"), state.tracks.map { it.id })
        assertTrue(state.isPopular)
        assertFalse(state.isLoadingMore)
    }

    @Test
    fun `келесі бет қате берсе, бар тізім жоғалмайды`() = runTest {
        val repository = FakeLibraryRepository()
        repository.pages[0] = page(1..3, next = 3)
        repository.pages[3] = ApiResult.Failure(AppError.NoInternet)
        val viewModel = LibraryViewModel(repository, FakeUserMusicRepository())
        viewModel.searchFor("rock")
        advanceUntilIdle()
        viewModel.loadMore()
        advanceUntilIdle()

        val state = viewModel.freeMusic.value as FreeMusicState.Content
        assertEquals(3, state.tracks.size)
        assertEquals(AppError.NoInternet, state.moreError)
        assertEquals(listOf("rock" to 0, "rock" to 3), repository.calls)
    }

    @Test
    fun `импорт қосылған және қосылмаған файлды санайды`() = runTest {
        var result: Pair<Int, Int>? = null
        LibraryViewModel(FakeLibraryRepository(), FakeUserMusicRepository()).import(listOf("audio1", "photo", "audio2")) { ok, bad -> result = ok to bad }
        advanceUntilIdle()
        assertEquals(2 to 1, result)
    }
}
