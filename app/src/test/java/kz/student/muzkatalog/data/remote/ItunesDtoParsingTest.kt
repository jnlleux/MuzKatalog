package kz.student.muzkatalog.data.remote

import com.google.gson.Gson
import kz.student.muzkatalog.data.remote.dto.ItunesResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * DTO-ның JSON-мен сәйкестігін тексереміз: интернетсіз, Gson-ның өзімен.
 */
class ItunesDtoParsingTest {

    private val gson = Gson()

    @Test
    fun `трек жауабы дұрыс оқылады`() {
        val json = """
            {"resultCount":1,"results":[{"wrapperType":"track","trackId":1708304281,
            "collectionId":1708304004,"artistName":"Dimash","trackName":"S.O.S",
            "previewUrl":"https://audio.example/preview.m4a","trackTimeMillis":245000}]}
        """.trimIndent()

        val response = gson.fromJson(json, ItunesResponseDto::class.java)
        val item = response.results!!.first()

        assertEquals(1, response.resultCount)
        assertEquals("track", item.wrapperType)
        assertEquals(1708304281L, item.trackId)
        assertEquals("Dimash", item.artistName)
        assertEquals(245000L, item.trackTimeMillis)
    }

    @Test
    fun `альбомда жоқ өрістер null болады`() {
        val json = """
            {"resultCount":1,"results":[{"wrapperType":"collection",
            "collectionId":1635316238,"collectionName":"Stranger - Single","trackCount":1}]}
        """.trimIndent()

        val item = gson.fromJson(json, ItunesResponseDto::class.java).results!!.first()

        assertNull(item.trackId)
        assertNull(item.previewUrl)
        assertEquals(1, item.trackCount)
    }

    @Test
    fun `бос жауап құламайды`() {
        val response = gson.fromJson("""{"resultCount":0,"results":[]}""", ItunesResponseDto::class.java)

        assertEquals(0, response.resultCount)
        assertTrue(response.results.isNullOrEmpty())
    }
}
