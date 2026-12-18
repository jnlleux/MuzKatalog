package kz.student.muzkatalog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kz.student.muzkatalog.domain.model.SearchType

/** Желіден келген трек кэші. cachedAt – қашан сақталғаны (ескісін тазалау үшін). */
@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val trackId: Long,
    val name: String,
    val artistName: String,
    val albumId: Long?,
    val albumName: String?,
    val artworkUrl: String?,
    val previewUrl: String?,
    val durationMs: Long?,
    val trackNumber: Int?,
    val cachedAt: Long
)

/** Альбом кэші. */
@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val albumId: Long,
    val name: String,
    val artistName: String,
    val artworkUrl: String?,
    val releaseYear: Int?,
    val genre: String?,
    val trackCount: Int?,
    val cachedAt: Long
)

/**
 * Қай іздеу сөзіне қандай нәтиже келгенін есте сақтайды.
 * Интернет болмаса, осы кесте арқылы бұрынғы нәтижені көрсетеміз.
 */
@Entity(
    tableName = "search_results",
    primaryKeys = ["query", "type", "itemId"]
)
data class SearchResultEntity(
    val query: String,
    val type: SearchType,
    val itemId: Long,
    val position: Int,
    val cachedAt: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long
)

/**
 * Плейлист пен тректің байланысы (көп-көпке).
 * Плейлист өшсе, оның жолдары да өшеді (CASCADE).
 */
@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackId")]
)
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: Long,
    val addedAt: Long
)

/**
 * Альбомға бір рецензия. Альбом атауы мен мұқабасы осында да сақталады:
 * кэш тазаланса да, рецензиялар экраны толық көрінеді.
 */
@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val albumId: Long,
    val albumName: String,
    val artistName: String,
    val artworkUrl: String?,
    val rating: Int,
    val text: String,
    val updatedAt: Long
)

/** Плейлисттер тізіміне: плейлист + ішіндегі тректер саны (JOIN нәтижесі). */
data class PlaylistWithCount(
    val id: Long,
    val name: String,
    val createdAt: Long,
    val trackCount: Int
)

/** Плейлист мұқабасы үшін: қай плейлистте қандай трек мұқабасы бар (Entity емес, сұраныс нәтижесі). */
data class PlaylistCover(
    val playlistId: Long,
    val artworkUrl: String?
)
