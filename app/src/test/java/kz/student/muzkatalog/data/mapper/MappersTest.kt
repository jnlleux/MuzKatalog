package kz.student.muzkatalog.data.mapper

import kz.student.muzkatalog.data.remote.dto.ItunesItemDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import kz.student.muzkatalog.data.local.entity.PlaylistCover
import org.junit.Test

class MappersTest {

    private val now = 1_000L

    private fun dto(
        wrapperType: String? = "track",
        trackId: Long? = 1L,
        trackName: String? = "Знать",
        collectionId: Long? = 10L,
        collectionName: String? = "Альбом",
        artistName: String? = "Орындаушы"
    ) = ItunesItemDto(
        wrapperType = wrapperType,
        trackId = trackId,
        collectionId = collectionId,
        artistId = 5L,
        trackName = trackName,
        collectionName = collectionName,
        artistName = artistName,
        artworkUrl100 = "https://img/100x100bb.jpg",
        previewUrl = "https://audio/preview.m4a",
        trackTimeMillis = 185_000L,
        trackNumber = 2,
        trackCount = 12,
        releaseDate = "2021-05-01T07:00:00Z",
        primaryGenreName = "Pop"
    )

    @Test
    fun `трек DTO-сы Entity-ге дұрыс айналады`() {
        val entity = dto().toTrackEntityOrNull(now)

        assertNotNull(entity)
        assertEquals(1L, entity!!.trackId)
        assertEquals(10L, entity.albumId)
        assertEquals("https://img/600x600bb.jpg", entity.artworkUrl)
        assertEquals(now, entity.cachedAt)
    }

    @Test
    fun `id немесе атауы жоқ трек өткізіліп жіберіледі`() {
        assertNull(dto(trackId = null).toTrackEntityOrNull(now))
        assertNull(dto(trackName = null).toTrackEntityOrNull(now))
    }

    @Test
    fun `альбом элементі трекке айналмайды`() {
        assertNull(dto(wrapperType = "collection").toTrackEntityOrNull(now))
    }

    @Test
    fun `альбом DTO-сы Entity-ге айналады және жылы есептеледі`() {
        val entity = dto(wrapperType = "collection").toAlbumEntityOrNull(now)

        assertEquals(10L, entity!!.albumId)
        assertEquals(2021, entity.releaseYear)
        assertEquals(12, entity.trackCount)
    }

    @Test
    fun `орындаушы жоқ болса бос жол`() {
        val entity = dto(artistName = null).toTrackEntityOrNull(now)
        assertEquals("", entity!!.artistName)
    }

    @Test
    fun `Entity экран моделіне айналады`() {
        val track = dto().toTrackEntityOrNull(now)!!.toTrack()

        assertEquals("Знать", track.name)
        assertEquals("3:05", track.durationText)
    }

    @Test
    fun `плейлист мозаикасы 4 түрлі мұқабадан аспайды`() {
        val covers = listOf("a", "a", "b", null, "c", "d", "e").map { PlaylistCover(1L, it) } +
            PlaylistCover(2L, "x")

        val map = covers.toCoverMap()

        assertEquals(listOf("a", "b", "c", "d"), map[1L])
        assertEquals(listOf("x"), map[2L])
    }
}
