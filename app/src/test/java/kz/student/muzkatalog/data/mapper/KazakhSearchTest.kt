package kz.student.muzkatalog.data.mapper

import kz.student.muzkatalog.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KazakhSearchTest {

    @Test
    fun `қазақша атау латыншаға айналады`() {
        assertEquals(listOf("dimash"), "Димаш".latinVariants())
        assertEquals(listOf("kairat nurtas", "qairat nurtas"), "Қайрат Нұртас".latinVariants())
        assertEquals(listOf("aigerim"), "Әйгерім".latinVariants())
    }

    @Test
    fun `латынша сөз өзгермейді`() {
        assertTrue("Dimash 2024".latinVariants().isEmpty())
        assertEquals("rock", "Rock".toJamendoQuery())
    }

    @Test
    fun `жанр ағылшыншаға аударылады`() {
        assertEquals("jazz", "Джаз".toJamendoQuery())
        assertEquals("", "   ".toJamendoQuery())
    }

    @Test
    fun `жергілікті трек id-і тұрақты және iTunes id-імен қақтығыспайды`() {
        assertEquals(localTrackId("77"), localTrackId("77"))
        assertTrue(localTrackId("77") < 0)
        assertTrue(localTrackId("77") != localTrackId("78"))
    }

    @Test
    fun `өз mp3 файлы жазылуы басқаша болса да танылады`() {
        fun track(name: String, artist: String) = Track(1, name, artist, null, null, null, null, "3:00")
        val song = track("Өкініш", "Kairat Nurtas")
        assertTrue(track("Okinish", "Қайрат Нұртас").isSameSong(song))
        assertTrue(track("Kairat Nurtas - Okinish", "").isSameSong(song))
        assertFalse(track("Okinish", "Басқа әнші").isSameSong(song))
        assertFalse(track("Алматы түні", "Kairat Nurtas").isSameSong(song))
    }
}
