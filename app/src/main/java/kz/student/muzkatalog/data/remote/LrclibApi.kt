package kz.student.muzkatalog.data.remote

import kz.student.muzkatalog.data.remote.dto.LrclibLyricsDto
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/** LRCLIB – ән мәтіндерінің ашық базасы, кілт керек емес. https://lrclib.net/docs */
interface LrclibApi {
    /** Ең көбі 20 нәтиже. query берілсе, қалған екеуі ескерілмейді. */
    @GET("api/search")
    suspend fun search(
        @Query("track_name") title: String? = null,
        @Query("artist_name") artist: String? = null,
        @Query("q") query: String? = null,
        // Сервис қолданбаның атын көрсетуді сұрайды
        @Header("User-Agent") agent: String = "MuzKatalog/1.0 (student Android project)"
    ): List<LrclibLyricsDto>
}
