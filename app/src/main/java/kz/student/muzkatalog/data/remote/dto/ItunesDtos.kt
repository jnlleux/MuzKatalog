package kz.student.muzkatalog.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * iTunes /search және /lookup жауабы: {"resultCount": 1, "results": [ ... ]}
 */
data class ItunesResponseDto(
    @SerializedName("resultCount") val resultCount: Int = 0,
    @SerializedName("results") val results: List<ItunesItemDto>? = null
)

/**
 * results ішіндегі бір элемент. Ол трек те ("wrapperType": "track"),
 * альбом да ("wrapperType": "collection") бола алады, сондықтан
 * барлық өріс nullable: API кейбір өрісті жібермесе, қолданба құламайды.
 */
data class ItunesItemDto(
    @SerializedName("wrapperType") val wrapperType: String?,
    @SerializedName("trackId") val trackId: Long?,
    @SerializedName("collectionId") val collectionId: Long?,
    @SerializedName("artistId") val artistId: Long?,
    @SerializedName("trackName") val trackName: String?,
    @SerializedName("collectionName") val collectionName: String?,
    @SerializedName("artistName") val artistName: String?,
    @SerializedName("artworkUrl100") val artworkUrl100: String?,
    @SerializedName("previewUrl") val previewUrl: String?,
    @SerializedName("trackTimeMillis") val trackTimeMillis: Long?,
    @SerializedName("trackNumber") val trackNumber: Int?,
    @SerializedName("trackCount") val trackCount: Int?,
    @SerializedName("releaseDate") val releaseDate: String?,
    @SerializedName("primaryGenreName") val primaryGenreName: String?
)
