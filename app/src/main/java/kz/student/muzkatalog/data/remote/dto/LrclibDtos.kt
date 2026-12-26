package kz.student.muzkatalog.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LrclibLyricsDto(
    @SerializedName("trackName") val trackName: String?,
    @SerializedName("artistName") val artistName: String?,
    /** Секундпен. */
    @SerializedName("duration") val duration: Double?,
    @SerializedName("plainLyrics") val plainLyrics: String?,
    /** LRC пішімі: әр жолдың басында [мм:сс.жж]. */
    @SerializedName("syncedLyrics") val syncedLyrics: String?
)
