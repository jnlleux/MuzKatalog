package kz.student.muzkatalog.domain.model

/** Экранда көрсетілетін модельдер: Room мен Retrofit туралы ештеңе білмейді. */

data class Track(
    val id: Long,
    val name: String,
    val artistName: String,
    val albumId: Long?,
    val albumName: String?,
    val artworkUrl: String?,
    val previewUrl: String?,
    val durationText: String
)

data class Album(
    val id: Long,
    val name: String,
    val artistName: String,
    val artworkUrl: String?,
    val releaseYear: Int?,
    val genre: String?,
    val trackCount: Int?
)

data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    /** Алғашқы төрт тректің мұқабасы (2×2 мозаика). */
    val coverUrls: List<String> = emptyList()
)

data class Review(
    val albumId: Long,
    val albumName: String,
    val artistName: String,
    val artworkUrl: String?,
    val rating: Int,
    val text: String,
    val updatedAt: Long
)
