package kz.student.muzkatalog.data.remote

import kz.student.muzkatalog.data.remote.dto.YoutubeSearchDto
import kz.student.muzkatalog.data.remote.dto.YoutubeVideosDto
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/**
 * YouTube Data API: әннің видеосын табу ғана. Ойнататын – YouTube-тың ресми плеері.
 * Кілт адреске емес, header-ге жазылады: сұраныс журналында (Logcat) көрінбейді.
 * Тегін шек: күніне 100 іздеу. https://developers.google.com/youtube/v3/docs/search/list
 */
interface YoutubeApi {
    @GET("youtube/v3/search")
    suspend fun search(
        @Header("X-Goog-Api-Key") apiKey: String,
        @Query("q") query: String,
        @Query("part") part: String = "snippet",
        @Query("type") type: String = "video",
        // Басқа қолданбада ойнатуға рұқсат берілген видеолар ғана
        @Query("videoEmbeddable") embeddable: String = "true",
        @Query("videoSyndicated") syndicated: String = "true",
        @Query("maxResults") limit: Int = 50
    ): YoutubeSearchDto

    /** Видеолардың ұзақтығы. Іздеу шегін жұмсамайды (бөлек, күніне 10 000 сұраныс). */
    @GET("youtube/v3/videos")
    suspend fun videos(
        @Header("X-Goog-Api-Key") apiKey: String,
        @Query("id") ids: String,
        @Query("part") part: String = "contentDetails"
    ): YoutubeVideosDto
}
