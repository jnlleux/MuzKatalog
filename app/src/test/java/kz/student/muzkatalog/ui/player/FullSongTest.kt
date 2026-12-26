package kz.student.muzkatalog.ui.player

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.repository.ApiResult
import kz.student.muzkatalog.data.repository.AppError
import kz.student.muzkatalog.data.repository.FullTrackRepository
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.player.PlayerState
import kz.student.muzkatalog.testutil.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FullSongTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private class FakeVideos(private val result: ApiResult<List<String>>) : FullTrackRepository {
        var calls = 0
        override suspend fun findVideos(track: Track): ApiResult<List<String>> {
            calls++
            return result
        }
    }

    private val song = Track(1, "Song", "Artist", null, null, null, "https://a", "3:00")
    private fun request(number: Int, track: Track = song) = PlayerState(track, isVideo = true, videoRequests = number)

    @Test
    fun `ән бірден толық ашылады, бет ауысқанда қайта ізделмейді`() = runTest {
        val videos = FakeVideos(ApiResult.Success(listOf("a", "b")))
        val vm = VideoViewModel(videos)
        vm.onPlayerState(request(1))
        advanceUntilIdle()
        assertEquals("a", vm.song.value.videoId)

        vm.onPlayerState(request(1)) // экран бұрылды
        vm.onPlayerState(request(2)) // сол ән: кідірту не жалғастыру
        advanceUntilIdle()
        assertEquals(1, videos.calls)
        assertEquals("a", vm.song.value.videoId)

        vm.onPlayerState(request(3, song.copy(id = 2)))
        advanceUntilIdle()
        assertEquals(2, videos.calls)
    }

    @Test
    fun `аудио файл қосылса, видео жабылады`() = runTest {
        val vm = VideoViewModel(FakeVideos(ApiResult.Success(listOf("a"))))
        vm.onPlayerState(request(1))
        advanceUntilIdle()
        vm.onPlayerState(PlayerState(song.copy(id = -1, isFullTrack = true), videoRequests = 1))
        assertEquals(FullSongStatus.OFF, vm.song.value.status)
    }

    @Test
    fun `видео ашылмаса, келесісі қосылады, бәрі бітсе FAILED`() = runTest {
        val vm = VideoViewModel(FakeVideos(ApiResult.Success(listOf("a", "b"))))
        vm.onPlayerState(request(1))
        advanceUntilIdle()
        vm.onVideoError("a")
        vm.onVideoError("a") // кешіккен хабар келесі видеоны өшірмейді
        assertEquals("b", vm.song.value.videoId)
        vm.onVideoError("b")
        assertEquals(FullSongStatus.FAILED, vm.song.value.status)
    }

    @Test
    fun `интернет жоқ болса қате көрінеді, қайталаса қайта ізделеді`() = runTest {
        val videos = FakeVideos(ApiResult.Failure(AppError.NoInternet))
        val vm = VideoViewModel(videos)
        vm.onPlayerState(request(1))
        advanceUntilIdle()
        assertTrue(request(1).withVideo(vm.song.value, vm.progress.value).hasError)
        vm.retry()
        advanceUntilIdle()
        assertEquals(2, videos.calls)
    }

    @Test
    fun `экрандағы уақыт видеодан алынады`() {
        val shown = request(1).withVideo(FullSong(FullSongStatus.PLAYING, listOf("a")), VideoProgress(5_000, 200_000, true))
        assertTrue(shown.isPlaying)
        assertFalse(shown.isLoading)
        assertEquals(5_000L to 200_000L, shown.positionMs to shown.durationMs)
    }
}
