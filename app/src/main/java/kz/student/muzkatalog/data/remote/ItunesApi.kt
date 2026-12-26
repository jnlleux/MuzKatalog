package kz.student.muzkatalog.data.remote

import kz.student.muzkatalog.data.remote.dto.ItunesResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * iTunes Search API. Кілт керек емес.
 * Құжаттама: https://performance-partners.apple.com/search-api
 */
interface ItunesApi {

    /** Мысал: /search?term=dimash&entity=song&limit=100&country=KZ */
    @GET("search")
    suspend fun search(
        @Query("term") term: String,
        @Query("entity") entity: String,
        @Query("limit") limit: Int = 100,
        @Query("country") country: String = "KZ",
        /** "artistTerm" – тек орындаушы атынан іздейді; null болса, жіберілмейді. */
        @Query("attribute") attribute: String? = null
    ): ItunesResponseDto

    /**
     * Альбомның тректері: /lookup?id=1635316238&entity=song
     * Жауаптың бірінші элементі – альбомның өзі, қалғаны – тректер.
     */
    @GET("lookup")
    suspend fun albumTracks(
        @Query("id") collectionId: Long,
        @Query("entity") entity: String = "song",
        @Query("country") country: String = "KZ"
    ): ItunesResponseDto
}
