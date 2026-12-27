package kz.student.muzkatalog.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** «Ұнады» / «Ұнамады». Бір адам бір трекке бір ғана белгі қояды. */
@Entity(
    tableName = "track_reactions",
    primaryKeys = ["userId", "trackId"],
    indices = [Index("trackId")],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["trackId"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class TrackReactionEntity(
    val userId: Long,
    val trackId: Long,
    val isLiked: Boolean,
    val updatedAt: Long
)

/** Тыңдау тарихы: әр трек бір жол, соңғы уақыты мен қанша рет тыңдалғаны жаңарып отырады. */
@Entity(
    tableName = "listen_history",
    primaryKeys = ["userId", "trackId"],
    indices = [Index("trackId")],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TrackEntity::class,
            parentColumns = ["trackId"],
            childColumns = ["trackId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ListenHistoryEntity(
    val userId: Long,
    val trackId: Long,
    val playCount: Int,
    val lastPlayedAt: Long
)

/** Пайдаланушы жазылған орындаушылар. */
@Entity(
    tableName = "followed_artists",
    primaryKeys = ["userId", "artistName"],
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class FollowedArtistEntity(
    val userId: Long,
    val artistName: String,
    val imageUrl: String?,
    val followedAt: Long
)

/** Ән мәтіні. text бос болса: сұралған, бірақ мәтіні жоқ (қайта сұрамаймыз). */
@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey val trackId: Long,
    val text: String
)

/** Карусельдегі орындаушы фотосы. */
@Entity(tableName = "artists")
data class ArtistEntity(
    @PrimaryKey val name: String,
    val imageUrl: String,
    val position: Int
)

/** Осы аптаның танымал тректері. loadedAt бойынша күніне бір рет жаңарады. */
@Entity(tableName = "trending_tracks")
data class TrendingTrackEntity(
    @PrimaryKey val trackId: Long,
    val position: Int,
    val loadedAt: Long
)

/** Сұраныс нәтижесі (кесте емес): орындаушы және оның бір мұқабасы. */
data class ArtistCover(val name: String, val imageUrl: String?)
