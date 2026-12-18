package kz.student.muzkatalog.ui.reviews

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.testutil.FakeMusicRepository
import kz.student.muzkatalog.testutil.FakeReviewRepository
import kz.student.muzkatalog.testutil.MainDispatcherRule
import kz.student.muzkatalog.testutil.testAlbum
import kz.student.muzkatalog.testutil.testReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewViewModelsTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val music = FakeMusicRepository()
    private val reviews = FakeReviewRepository(now = { 42L })
    private val album = testAlbum(7)

    /** Навигация аргументтері SavedStateHandle арқылы келеді (rating – міндетті емес). */
    private fun editor(rating: Int = 0) = ReviewEditorViewModel(
        music,
        reviews,
        SavedStateHandle(
            mapOf(
                ReviewEditorViewModel.ARG_ALBUM_ID to album.id,
                ReviewEditorViewModel.ARG_RATING to rating
            )
        )
    )

    /** Жазылушыны бірден іске қосамыз, әйтпесе stateIn жұмыс істемейді. */
    private fun TestScope.subscribe(vm: ReviewEditorViewModel) {
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        advanceUntilIdle()
    }

    private val ReviewEditorViewModel.editing get() = uiState.value as ReviewEditorUiState.Editing

    @Test
    fun `альбом бетінде басылған жұлдыз бірден таңдалады`() = runTest {
        music.putAlbumInCache(album, emptyList())
        val vm = editor(rating = 4)
        subscribe(vm)

        val state = vm.editing
        assertEquals(4, state.rating)
        assertTrue(state.isNew)
        assertTrue(state.canSave)
    }

    @Test
    fun `бар рецензия жүктеледі, өзгеріс болмаса сақтау сөнік`() = runTest {
        music.putAlbumInCache(album, emptyList())
        reviews.put(testReview(album.id, rating = 3, text = "Орташа"))
        val vm = editor()
        subscribe(vm)

        val state = vm.editing
        assertEquals(3, state.rating)
        assertEquals("Орташа", state.text)
        // Мәтін өрісі де бар рецензияның мәтінін көрсетеді
        assertEquals("Орташа", vm.text)
        assertFalse(state.isNew)
        assertFalse(state.isDirty)
        assertFalse(state.canSave)
    }

    @Test
    fun `сақтағанда мәтін кесіледі және экран жабылады`() = runTest {
        music.putAlbumInCache(album, emptyList())
        val vm = editor()
        subscribe(vm)

        vm.setRating(5)
        vm.updateText("  Керемет  ")
        // Өріс үшін мәтін бірден жаңарады (корутинаны күтпей)
        assertEquals("  Керемет  ", vm.text)
        runCurrent()
        vm.save()
        advanceUntilIdle()

        val saved = reviews.get(album.id)!!
        assertEquals(5, saved.rating)
        assertEquals("Керемет", saved.text)
        assertEquals(42L, saved.updatedAt)
        assertTrue(vm.finished.value)
    }

    @Test
    fun `тым ұзын мәтін сақталмайды`() = runTest {
        music.putAlbumInCache(album, emptyList())
        val vm = editor(rating = 4)
        subscribe(vm)

        vm.updateText("а".repeat(REVIEW_TEXT_MAX + 1))
        runCurrent()
        assertEquals(ReviewError.TEXT_TOO_LONG, vm.editing.error)

        vm.save()
        advanceUntilIdle()
        assertNull(reviews.get(album.id))
        assertFalse(vm.finished.value)
    }

    @Test
    fun `өшіргенде рецензия жойылады`() = runTest {
        music.putAlbumInCache(album, emptyList())
        reviews.put(testReview(album.id))
        val vm = editor()
        subscribe(vm)

        vm.delete()
        advanceUntilIdle()

        assertNull(reviews.get(album.id))
        assertTrue(vm.finished.value)
    }

    @Test
    fun `альбом кэштен өшсе, рецензиядағы атауы қолданылады`() = runTest {
        reviews.put(testReview(album.id))
        val vm = editor()
        subscribe(vm)

        assertEquals("Альбом ${album.id}", vm.editing.album.name)
    }

    @Test
    fun `альбом да, рецензия да жоқ – NotFound`() = runTest {
        val vm = editor()
        subscribe(vm)

        assertEquals(ReviewEditorUiState.NotFound, vm.uiState.value)
    }

    @Test
    fun `рецензиялар тізімі бос, сосын соңғысы бірінші`() = runTest {
        val vm = ReviewsViewModel(reviews)
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        assertEquals(ReviewsUiState.Empty, vm.uiState.value)

        reviews.put(testReview(1, updatedAt = 1))
        reviews.put(testReview(2, updatedAt = 2))
        runCurrent()

        val content = vm.uiState.value as ReviewsUiState.Content
        // Соңғы өзгертілгені – бірінші
        assertEquals(listOf(2L, 1L), content.reviews.map { it.albumId })
    }
}
