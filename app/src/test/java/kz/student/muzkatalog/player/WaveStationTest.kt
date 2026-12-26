package kz.student.muzkatalog.player

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.repository.CatalogRepository
import kz.student.muzkatalog.data.repository.RefreshResult
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.CatalogProgress
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.domain.model.Reaction
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.testutil.FakeUserMusicRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

@OptIn(ExperimentalCoroutinesApi::class)
class WaveStationTest {

    private fun track(id: Long, artist: String) = Track(id, "Ән $id", artist, null, null, null, "https://a", "3:00")

    /** 40 орындаушы, әрқайсысында 5 ән. */
    private val pool = List(200) { track(it.toLong(), "Әнші ${it % 40}") }

    private fun batch(taste: WaveTaste, mode: WaveMode = WaveMode.FOR_YOU, exclude: Set<Long> = emptySet()) =
        waveBatch(pool, taste, mode, exclude, Random(1))

    @Test
    fun `сүйікті орындаушы араласады, бір адам қатар келмейді`() {
        val batch = batch(WaveTaste(loved = setOf("Әнші 1", "Әнші 2", "Әнші 3", "Әнші 4")))
        assertEquals(20, batch.map { it.id }.toSet().size)
        assertTrue(batch.count { it.artistName in setOf("Әнші 1", "Әнші 2", "Әнші 3", "Әнші 4") } >= 7)
        assertTrue(batch.zipWithNext().all { (a, b) -> a.artistName != b.artistName })
    }

    @Test
    fun `режимдер таңдауды өзгертеді`() {
        val taste = WaveTaste(loved = setOf("Әнші 1", "Әнші 2"), known = setOf("Әнші 1", "Әнші 2"))
        assertTrue(batch(taste, WaveMode.LOVED).all { it.artistName in taste.loved })
        assertTrue(batch(taste, WaveMode.NEW).none { it.artistName in taste.known })
        // Белгі әлі жоқ болса да, тізім бос қалмайды
        assertEquals(20, batch(WaveTaste(), WaveMode.LOVED).size)
    }

    @Test
    fun `екі әні ұнамаған орындаушы шықпайды, берілген ән қайталанбайды`() {
        val given = (0L until 150L).toSet()
        val batch = batch(WaveTaste(disliked = setOf(1L, 41L)), exclude = given)
        assertTrue(batch.none { it.artistName == "Әнші 1" || it.id in given })
        assertTrue(waveBatch(emptyList(), WaveTaste(), WaveMode.FOR_YOU).isEmpty())
    }

    @Test
    fun `толқын бітпейді, ал басқа тізім қосылса тоқтайды`() = runTest(UnconfinedTestDispatcher()) {
        val player = FakePlayer()
        val station = station(player, FakeUserMusicRepository())
        station.start(WaveMode.FOR_YOU)
        assertEquals(WaveMode.FOR_YOU, station.mode.value)
        val played = mutableListOf<Long>()
        repeat(150) {
            played += player.state.value.track!!.id
            assertTrue("${it + 1}-әннен кейін кезек бос", player.state.value.hasNext)
            player.next()
        }
        assertEquals(150, played.toSet().size)
        repeat(150) { player.next() } // каталогтан ұзақ тыңдаса да жалғасады
        assertTrue(player.state.value.hasNext)

        station.stop()
        player.playQueue(pool[0], listOf(pool[0], pool[1]))
        assertNull(station.mode.value)
        assertEquals(listOf(pool[1]), player.state.value.upNext)
    }

    @Test
    fun `тыңдап отырып ұнамады десе, сол орындаушы енді келмейді`() = runTest(UnconfinedTestDispatcher()) {
        val player = FakePlayer()
        val user = FakeUserMusicRepository()
        station(player, user).start(WaveMode.FOR_YOU)
        listOf(7L, 47L).forEach { user.setReaction(pool[it.toInt()], Reaction.DISLIKE) }
        repeat(20) { player.next() } // бұрын берілген бөлік
        val later = List(100) { player.next(); player.state.value.track!!.artistName }
        assertFalse("Әнші 7" in later)
    }

    private fun TestScope.station(player: PreviewPlayer, user: FakeUserMusicRepository) =
        WaveStation(player, FakeCatalog(), user, backgroundScope, Random(1))

    private inner class FakeCatalog : CatalogRepository {
        override val sections = emptyList<CatalogSection>()
        override fun observeTracks(section: CatalogSection?): Flow<List<Track>> = flowOf(pool)
        override fun observeProgress(): Flow<CatalogProgress> = flowOf(CatalogProgress(1, 1))
        override fun observeTrending(): Flow<List<Track>> = flowOf(emptyList())
        override fun observeArtists(): Flow<List<Artist>> = flowOf(emptyList())
        override suspend fun fill(): RefreshResult = RefreshResult.Success
        override suspend fun findFreeTrack(trackId: Long): FreeTrack? = null
    }

    private class FakePlayer : PreviewPlayer {
        override val state = MutableStateFlow(PlayerState())
        private var queue = emptyList<Track>()

        private fun show(track: Track) = state.update {
            PlayerState(track, isPlaying = true, upNext = queue.drop(queue.indexOfLast { it.id == track.id } + 1).take(10))
        }

        override fun play(track: Track) = playQueue(track, emptyList())
        override fun playQueue(track: Track, queue: List<Track>) {
            this.queue = queue
            show(track)
        }
        override fun jumpTo(track: Track) = show(track)
        override fun addToQueue(tracks: List<Track>) {
            queue = queue.dropWhile { it.id != state.value.track?.id } + tracks
            state.value.track?.let { current -> state.update { it.copy(upNext = queue.drop(1).take(10)) } }
        }
        override fun next() {
            state.value.upNext.firstOrNull()?.let { next ->
                queue = queue.drop(1)
                state.value = PlayerState(next, isPlaying = true, upNext = queue.drop(1).take(10))
            }
        }
        override fun togglePause() = Unit
        override fun seekTo(positionMs: Long) = Unit
        override fun previous() = Unit
        override fun stop() = Unit
    }
}
