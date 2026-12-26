package kz.student.muzkatalog.domain.model

/** plays – осы ән, әнші не жанр неше рет қосылғаны. */
data class TrackPlays(val track: Track, val plays: Int)
data class ArtistPlays(val name: String, val plays: Int)
data class GenrePlays(val section: CatalogSection, val plays: Int)

/** Бір пайдаланушының тыңдау статистикасы, listen_history кестесінен есептеледі. */
data class ListeningStats(
    val plays: Int = 0,
    val tracks: Int = 0,
    val artists: Int = 0,
    val topArtists: List<ArtistPlays> = emptyList(),
    val topTracks: List<TrackPlays> = emptyList(),
    val topGenres: List<GenrePlays> = emptyList()
)
