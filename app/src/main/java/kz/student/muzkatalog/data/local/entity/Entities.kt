package kz.student.muzkatalog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kz.student.muzkatalog.domain.model.CatalogSection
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

/** Жергілікті аккаунт және Supabase Auth пайдаланушысына қауіпсіз сәйкестік. */
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true), Index(value = ["remoteUserId"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Әрқашан кіші әріппен, бос орынсыз (normalizeEmail). */
    val email: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long,
    /** Supabase auth.users.id UUID; жергілікті аккаунтта null. */
    val remoteUserId: String? = null
)

/**
 * Телефонда сақталған трек. Аудионың өзі files/music/<fileName> ішінде:
 * үлкен файлды дерекқорға салсақ, ол баяулап, шектен асады.
 */
@Entity(
    tableName = "saved_tracks",
    indices = [Index(value = ["userId", "remoteId"], unique = true), Index(value = ["userId", "addedAt"])],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class SavedTrackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val remoteId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val license: String?,
    val durationMs: Long?,
    val fileName: String,
    val addedAt: Long
)

/** Аккаунт өшірілгеннен кейін файл жүйесінде қалуы мүмкін аудио/мұқабаларды тазалау кезегі. */
@Entity(tableName = "pending_file_deletions")
data class PendingFileDeletionEntity(
    @PrimaryKey val fileName: String,
    val enqueuedAt: Long
)

/** Каталогқа кіретін трек. Трек дерегі tracks кестесінде, мұнда бөлімі мен реті ғана. */
@Entity(tableName = "catalog_tracks", indices = [Index("section")])
data class CatalogTrackEntity(
    @PrimaryKey val trackId: Long,
    val section: CatalogSection,
    val position: Int,
    /** Jamendo id-і; iTunes превьюінде null. */
    val remoteId: String? = null,
    /** null – автор жүктеуге рұқсат бермеген. */
    val downloadUrl: String? = null,
    val license: String? = null
)

/** Жүктеліп болған бөлік: каталог толтыру үзілсе, қалғанынан жалғасады. */
@Entity(tableName = "catalog_batches")
data class CatalogBatchEntity(
    @PrimaryKey val batchKey: String,
    val loadedAt: Long
)

@Entity(
    tableName = "playlists",
    indices = [Index("userId")],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** null тек аккаунттары енгізілгенге дейінгі ескі иесіз дерекке қолданылады. */
    val userId: Long?,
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
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["trackId"],
            childColumns = ["trackId"],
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
 * Әр пайдаланушыдан альбомға бір рецензия. Альбом атауы мен мұқабасы осында да сақталады:
 * кэш тазаланса да, рецензиялар экраны толық көрінеді.
 */
@Entity(
    tableName = "reviews",
    indices = [Index(value = ["userId", "albumId"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ReviewEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** null тек аккаунттары енгізілгенге дейінгі ескі иесіз дерекке қолданылады. */
    val userId: Long?,
    val albumId: Long,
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
