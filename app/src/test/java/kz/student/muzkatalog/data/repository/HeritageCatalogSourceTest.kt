package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.mapper.toTrack
import kz.student.muzkatalog.domain.model.CatalogSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeritageCatalogSourceTest {

    private val source = HeritageCatalogSource()

    private suspend fun items() = source.batches.flatMap { (source.load(it, 1L) as ApiResult.Success).data }

    @Test
    fun `күй мен терме өз бөлімінде, id-лері қайталанбайды`() = runTest {
        val items = items()
        assertEquals(setOf(CatalogSection.KUI, CatalogSection.TERME), items.map { it.info.section }.toSet())
        assertEquals(items.size, items.map { it.track.trackId }.toSet().size)
        assertTrue(items.all { it.track.trackId == it.info.trackId })
    }

    @Test
    fun `аудиосы болмаса да ойнатуға болады`() = runTest {
        val tracks = items().map { it.track.toTrack() }
        assertTrue(tracks.all { it.isVideoOnly && it.canPlay && !it.isFullTrack })
    }

    @Test
    fun `бір автордың туындысы екі рет жазылмаған`() = runTest {
        val keys = items().map { it.track.artistName to it.track.name }
        assertEquals(keys.size, keys.toSet().size)
    }
}
