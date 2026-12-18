package kz.student.muzkatalog.ui.album

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.data.repository.RefreshResult
import kz.student.muzkatalog.testutil.FakeMusicRepository
import kz.student.muzkatalog.testutil.FakeReviewRepository
import kz.student.muzkatalog.testutil.testReview
import kz.student.muzkatalog.testutil.MainDispatcherRule
import kz.student.muzkatalog.testutil.testAlbum
import kz.student.muzkatalog.testutil.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakeMusicRepository()
    private val reviews = FakeReviewRepository()
    private val album = testAlbum(10)
    private val tracks = listOf(testTrack(1), testTrack(2), testTrack(3))

    // Навигация аргументі SavedStateHandle арқылы келеді
    private val viewModel by lazy {
        AlbumViewModel(repository, reviews, SavedStateHandle(mapOf(AlbumViewModel.ARG_ALBUM_ID to album.id)))
    }

    /**
     * backgroundScope-тағы жазылушыны бірден іске қосамыз (runCurrent).
     * Әйтпесе advanceUntilIdle тек фондық тапсырма қалғанда оны орындамайды.
     */
    private fun TestScope.subscribe() {
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
    }

    private val state get() = viewModel.uiState.value

    @Test
    fun `желі бар – альбом мен тректер көрсетіледі`() = runTest {
        repository.remoteAlbum = album
        repository.remoteAlbumTracks = tracks

        subscribe()
        advanceUntilIdle()

        val content = state as AlbumUiState.Content
        assertEquals(album.id, content.album.id)
        assertEquals(3, content.tracks.size)
        assertEquals(false, content.isRefreshing)
        assertEquals(null, content.error)
    }

    @Test
    fun `интернет жоқ бірақ кэш бар – кэш пен қате бірге`() = runTest {
        repository.putAlbumInCache(album, tracks)
        repository.networkError = RefreshResult.Error(AppError.NoInternet)

        subscribe()
        advanceUntilIdle()

        val content = state as AlbumUiState.Content
        assertEquals(3, content.tracks.size)
        assertEquals(AppError.NoInternet, content.error)
    }

    @Test
    fun `кэш бос және қате – Error, Қайталау көмектеседі`() = runTest {
        repository.networkError = RefreshResult.Error(AppError.Timeout)
        subscribe()
        advanceUntilIdle()
        assertEquals(AlbumUiState.Error(AppError.Timeout), state)

        repository.networkError = null
        repository.remoteAlbum = album
        repository.remoteAlbumTracks = tracks
        viewModel.retry()
        advanceUntilIdle()

        assertTrue(state is AlbumUiState.Content)
    }

    @Test
    fun `iTunes альбомды таппаса NotFound`() = runTest {
        repository.remoteAlbum = null

        subscribe()
        advanceUntilIdle()

        assertEquals(AlbumUiState.NotFound, state)
    }

    @Test
    fun `рецензия бар болса – альбом күйінде көрсетіледі`() = runTest {
        repository.putAlbumInCache(album, tracks)
        reviews.put(testReview(album.id, rating = 5))

        subscribe()
        advanceUntilIdle()

        val content = state as AlbumUiState.Content
        assertEquals(5, content.review?.rating)
    }
}
