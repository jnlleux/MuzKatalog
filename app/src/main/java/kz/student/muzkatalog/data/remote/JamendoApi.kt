package kz.student.muzkatalog.data.remote

import kz.student.muzkatalog.data.remote.dto.JamendoArtistsDto
import kz.student.muzkatalog.data.remote.dto.JamendoResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Jamendo API: Creative Commons лицензиялы толық тректер.
 * client_id тегін: https://devportal.jamendo.com (README, «Jamendo кілті»).
 * Құжаттама: https://developer.jamendo.com/v3.0/tracks
 */
interface JamendoApi {

    /** query null болса, Retrofit оны жібермейді де, order бойынша танымал тректер келеді. */
    @GET("v3.0/tracks/")
    suspend fun tracks(
        @Query("client_id") clientId: String,
        @Query("search") query: String?,
        @Query("order") order: String,
        @Query("offset") offset: Int,
        @Query("limit") limit: Int,
        @Query("tags") tags: String? = null,
        @Query("format") format: String = "json",
        @Query("audioformat") audioFormat: String = "mp32",
        @Query("imagesize") imageSize: Int = 600
    ): JamendoResponseDto

    /**
     * Орындаушылардың фотосы. ids – «+» арқылы жазылған id-лер: 510867+463402.
     * encoded = true: әйтпесе Retrofit «+» белгісін %2B етіп жібереді де, сервер бөле алмайды.
     */
    @GET("v3.0/artists/")
    suspend fun artists(
        @Query("client_id") clientId: String,
        @Query("id", encoded = true) ids: String,
        @Query("limit") limit: Int = 200,
        @Query("format") format: String = "json"
    ): JamendoArtistsDto

    /** Бір тректің мәтіні (авторы қосқан болса). */
    @GET("v3.0/tracks/")
    suspend fun lyrics(
        @Query("client_id") clientId: String,
        @Query("id") trackId: String,
        @Query("include") include: String = "lyrics",
        @Query("format") format: String = "json"
    ): JamendoResponseDto
}
