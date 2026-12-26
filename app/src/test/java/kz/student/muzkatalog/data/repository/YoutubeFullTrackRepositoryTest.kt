package kz.student.muzkatalog.data.repository

import com.google.gson.Gson
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.remote.YoutubeApi
import kz.student.muzkatalog.data.remote.dto.YoutubeSearchDto
import kz.student.muzkatalog.data.remote.dto.YoutubeVideosDto
import kz.student.muzkatalog.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class YoutubeFullTrackRepositoryTest {

    private class FakeApi(private val answer: () -> YoutubeSearchDto) : YoutubeApi {
        val queries = mutableListOf<String>()
        override suspend fun search(
            apiKey: String, query: String, part: String, type: String,
            embeddable: String, syndicated: String, limit: Int
        ): YoutubeSearchDto {
            queries += query
            return answer()
        }

        override suspend fun videos(apiKey: String, ids: String, part: String) = YoutubeVideosDto(emptyList())
    }

    /** Тест жауабы: id, атауы, арнасы және ұзақтығы. */
    private fun video(id: Char, title: String, channel: String = "", duration: Long = 0) = FoundVideo("$id".repeat(11), title, channel, duration)

    private class FakeStore : VideoIdStore {
        val saved = mutableMapOf<Long, List<String>>()
        override fun load(trackId: Long) = saved[trackId]
        override fun save(trackId: Long, videoIds: List<String>) { saved[trackId] = videoIds }
        private val artists = mutableMapOf<String, List<FoundVideo>>()
        override fun loadArtist(artist: String) = artists[artist].orEmpty()
        override fun saveArtist(artist: String, videos: List<FoundVideo>) { artists[artist] = videos }
    }

    private val track = Track(7, "WILDFLOWER", "Billie Eilish", null, null, null, null, "4:21")

    private fun json(vararg videos: Pair<String, String>): YoutubeSearchDto = Gson().fromJson(
        videos.joinToString(",", """{"items":[""", "]}") { (id, title) ->
            """{"id":{"kind":"youtube#video","videoId":"$id"},"snippet":{"title":"$title"}}"""
        },
        YoutubeSearchDto::class.java
    )

    @Test
    fun `аты сәйкес келетін түпнұсқа бірінші тұрады`() = runTest {
        val api = FakeApi {
            json(
                "aaaaaaaaaaa" to "Another song",
                "bbbbbbbbbbb" to "Wildflower (Karaoke)",
                "ccccccccccc" to "Billie Eilish - WILDFLOWER (Official)"
            )
        }
        val result = YoutubeFullTrackRepository(api, "k", FakeStore()).findVideos(track)
        assertEquals(ApiResult.Success(listOf("ccccccccccc", "bbbbbbbbbbb")), result)
        assertEquals(listOf("Billie Eilish WILDFLOWER"), api.queries)
    }

    @Test
    fun `екінші рет YouTube-тан сұралмайды`() = runTest {
        val api = FakeApi { json("ccccccccccc" to "Wildflower") }
        val repository = YoutubeFullTrackRepository(api, "k", FakeStore())
        repeat(2) { repository.findVideos(track) }
        assertEquals(1, api.queries.size)
    }

    @Test
    fun `бір іздеу орындаушының басқа әндеріне де жетеді`() = runTest {
        val api = FakeApi {
            json(
                "ccccccccccc" to "Billie Eilish - WILDFLOWER",
                "ddddddddddd" to "Billie Eilish - ocean eyes (Official)",
                "eeeeeeeeeee" to "bad guy (cover by Someone)"
            )
        }
        val repository = YoutubeFullTrackRepository(api, "k", FakeStore())
        repository.findVideos(track)
        assertEquals(ApiResult.Success(listOf("ddddddddddd")), repository.findVideos(track.copy(id = 8, name = "ocean eyes")))
        assertEquals(1, api.queries.size)
        // Кавер дайын жауап бола алмайды: қайта ізделеді
        repository.findVideos(track.copy(id = 9, name = "bad guy"))
        assertEquals(2, api.queries.size)
    }

    @Test
    fun `күмәнді id өткізілмейді, бос жауап сақталмайды`() = runTest {
        val store = FakeStore()
        val api = FakeApi { json("');alert(1)//" to "Wildflower") }
        assertEquals(ApiResult.Success(emptyList<String>()), YoutubeFullTrackRepository(api, "k", store).findVideos(track))
        assertEquals(emptyMap<Long, List<String>>(), store.saved)
    }

    @Test
    fun `интернет жоқ болса қате қайтады`() = runTest {
        val api = FakeApi { throw IOException() }
        assertEquals(
            ApiResult.Failure(AppError.NoInternet),
            YoutubeFullTrackRepository(api, "k", FakeStore()).findVideos(track)
        )
    }

    @Test
    fun `аты ұқсас бөгде ән қосылмайды`() {
        val rise = Track(1, "RISE OF LEGEND", "RaiM", null, null, null, null, "3:33", durationMs = 213_000)
        assertFalse(VideoMatch(video('a', "RISE (ft. The Glitch Mob) | Worlds 2018", "League of Legends", 211_000), rise).isAcceptable)
        assertTrue(VideoMatch(video('b', "Rise of Legend", "RaiM - Topic", 213_000), rise).isExact)
    }

    @Test
    fun `кирилл мен латын жазуы бірдей саналады`() {
        val song = Track(1, "Өкініш", "Kairat Nurtas", null, null, null, null, "4:00", durationMs = 240_000)
        assertTrue(VideoMatch(video('a', "Қайрат Нұртас - Өкініш", "KN", 242_000), song).isExact)
        // Ұзақтығы жақын нұсқа бірінші тұрады
        val clip = VideoMatch(video('b', "Қайрат Нұртас - Өкініш (клип)", "KN", 330_000), song)
        assertTrue(VideoMatch(video('a', "Қайрат Нұртас - Өкініш", "KN", 242_000), song).penalty < clip.penalty)
    }
}
