package kz.student.muzkatalog.data.remote.dto

import com.google.gson.annotations.SerializedName

data class JamendoResponseDto(
    @SerializedName("headers") val headers: JamendoHeadersDto?,
    @SerializedName("results") val results: List<JamendoTrackDto>? = null
)

/** Jamendo қатені де HTTP 200 арқылы жібереді: code 0 болмаса, сұраныс сәтсіз. */
data class JamendoHeadersDto(@SerializedName("code") val code: Int?)

data class JamendoTrackDto(
    @SerializedName("id") val id: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("artist_name") val artistName: String?,
    @SerializedName("image") val image: String?,
    @SerializedName("audio") val audio: String?,
    @SerializedName("audiodownload") val audioDownload: String?,
    @SerializedName("audiodownload_allowed") val downloadAllowed: Boolean?,
    @SerializedName("license_ccurl") val licenseUrl: String?,
    /** Секундпен. */
    @SerializedName("duration") val duration: Long?,
    @SerializedName("lyrics") val lyrics: String? = null,
    @SerializedName("artist_id") val artistId: String? = null
)

data class JamendoArtistsDto(
    @SerializedName("headers") val headers: JamendoHeadersDto?,
    @SerializedName("results") val results: List<JamendoArtistDto>? = null
)

data class JamendoArtistDto(
    @SerializedName("id") val id: String?,
    @SerializedName("name") val name: String?,
    @SerializedName("image") val image: String?
)
