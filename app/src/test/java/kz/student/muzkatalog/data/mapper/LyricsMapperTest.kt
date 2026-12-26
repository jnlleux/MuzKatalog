package kz.student.muzkatalog.data.mapper

import kz.student.muzkatalog.data.remote.dto.LrclibLyricsDto
import kz.student.muzkatalog.domain.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsMapperTest {

    private val track = Track(1, "Бара алмадым (Remix)", "Қайрат Нұртас, Басқа", null, null, null, null, "4:08", durationMs = 248_000)

    private fun item(title: String, artist: String, seconds: Double, plain: String? = "мәтін", synced: String? = null) =
        LrclibLyricsDto(title, artist, seconds, plain, synced)

    @Test
    fun `LRC жолдары уақыт ретімен тұрады`() {
        val lyrics = "[ar: Әнші]\n[length:3:20]\n[00:10.50]Бірінші\n[00:05.00][01:00.00]Қайырма\n[00:20.00]".toLyrics()!!
        assertEquals(listOf(5_000L, 10_500L, 20_000L, 60_000L), lyrics.lines.map { it.timeMs })
        assertEquals(listOf("Қайырма", "Бірінші", "", "Қайырма"), lyrics.lines.map { it.text })
        assertEquals(-1, lyrics.lineAt(4_999))
        assertEquals(1, lyrics.lineAt(15_000))
        // 30 секундтық үзіндіде не басқа нұсқада жолдар сәйкес келмейді
        assertTrue(lyrics.isSyncedWith(201_000))
        assertFalse(lyrics.isSyncedWith(30_000))
    }

    @Test
    fun `жай мәтін сол қалпында, бос мәтін жоққа тең`() {
        assertEquals("Бір\n\n[Қайырма]\nЕкі", "Бір\n\n[Қайырма]\nЕкі".toLyrics()?.text)
        assertNull("  \n".toLyrics())
    }

    @Test
    fun `ұзақтығы сай және уақыты бар мәтін таңдалады`() {
        val found = listOf(
            item("Бара Алмадым", "Kairat Nurtas", 248.0),
            item("Бара Алмадым", "Kairat Nurtas", 249.0, synced = "[00:01.00]жол"),
            item("Бара Алмадым", "Kairat Nurtas", 180.0, synced = "[00:01.00]басқа")
        )
        assertEquals("[length:4:09]\n[00:01.00]жол", found.bestLyrics(track))
        assertEquals("мәтін", found.take(1).bestLyrics(track))
    }

    @Test
    fun `бөтен әннің мәтіні алынбайды`() {
        assertNull(listOf(item("Бара алмадым", "Басқа әнші", 248.0)).bestLyrics(track))
        assertNull(listOf(item("Арман", "Kairat Nurtas", 248.0)).bestLyrics(track))
        assertNull(listOf(item("Бара алмадым", "Kairat Nurtas", 248.0, plain = null)).bestLyrics(track))
    }
}
