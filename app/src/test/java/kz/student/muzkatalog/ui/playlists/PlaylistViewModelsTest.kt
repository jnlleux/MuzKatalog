package kz.student.muzkatalog.ui.playlists

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.testutil.FakePlaylistRepository
import kz.student.muzkatalog.testutil.MainDispatcherRule
import kz.student.muzkatalog.testutil.testTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaylistViewModelsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val repository = FakePlaylistRepository()
    private val track = testTrack(1).also { repository.knownTracks[it.id] = it }

    /** stateIn(WhileSubscribed) жұмыс істеуі үшін жазылушы қосамыз. */
    private fun TestScope.subscribe(flow: StateFlow<*>) {
        backgroundScope.launch { flow.collect {} }
        runCurrent()
    }

    @Test
    fun `плейлист жоқ болса Empty, жасаған соң тізімде шығады`() = runTest {
        val viewModel = PlaylistsViewModel(repository)
        subscribe(viewModel.uiState)
        advanceUntilIdle()
        assertEquals(PlaylistsUiState.Empty, viewModel.uiState.value)

        assertTrue(viewModel.createPlaylist("  Жолға  "))
        advanceUntilIdle()

        val content = viewModel.uiState.value as PlaylistsUiState.Content
        assertEquals("Жолға", content.playlists.single().name)
    }

    @Test
    fun `бос атаумен плейлист жасалмайды`() = runTest {
        val viewModel = PlaylistsViewModel(repository)
        subscribe(viewModel.uiState)

        assertFalse(viewModel.createPlaylist("   "))
        advanceUntilIdle()

        assertEquals(PlaylistsUiState.Empty, viewModel.uiState.value)
    }

    @Test
    fun `терезеде басқанда трек қосылады, қайта басса алынады`() = runTest {
        val playlistId = repository.createPlaylist("Жолға")
        val viewModel = AddToPlaylistViewModel(repository)
        subscribe(viewModel.uiState)

        viewModel.open(track)
        advanceUntilIdle()
        viewModel.toggle(playlistId)
        advanceUntilIdle()
        assertEquals(setOf(playlistId), viewModel.uiState.value.selectedIds)

        viewModel.toggle(playlistId)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.selectedIds.isEmpty())
    }

    @Test
    fun `жаңа плейлист жасалып, трек бірден қосылады`() = runTest {
        val viewModel = AddToPlaylistViewModel(repository)
        subscribe(viewModel.uiState)
        viewModel.open(track)

        assertTrue(viewModel.createAndAdd("Кешкі тыңдау"))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.playlists.single().trackCount)
        assertEquals(setOf(state.playlists.single().id), state.selectedIds)
    }

    @Test
    fun `плейлист өшірілсе бетте NotFound`() = runTest {
        val playlistId = repository.createPlaylist("Жолға")
        val viewModel = PlaylistDetailViewModel(
            repository,
            SavedStateHandle(mapOf(PlaylistDetailViewModel.ARG_PLAYLIST_ID to playlistId))
        )
        subscribe(viewModel.uiState)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is PlaylistDetailUiState.Content)

        viewModel.deletePlaylist()
        advanceUntilIdle()

        assertEquals(PlaylistDetailUiState.NotFound, viewModel.uiState.value)
    }
}
