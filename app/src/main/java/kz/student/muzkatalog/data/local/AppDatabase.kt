package kz.student.muzkatalog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import kz.student.muzkatalog.data.local.dao.CatalogDao
import kz.student.muzkatalog.data.local.dao.MusicDao
import kz.student.muzkatalog.data.local.dao.PlaylistDao
import kz.student.muzkatalog.data.local.dao.ReviewDao
import kz.student.muzkatalog.data.local.dao.SavedTrackDao
import kz.student.muzkatalog.data.local.dao.UserDao
import kz.student.muzkatalog.data.local.dao.UserMusicDao
import kz.student.muzkatalog.data.local.entity.AlbumEntity
import kz.student.muzkatalog.data.local.entity.CatalogBatchEntity
import kz.student.muzkatalog.data.local.entity.CatalogTrackEntity
import kz.student.muzkatalog.data.local.entity.PlaylistEntity
import kz.student.muzkatalog.data.local.entity.PlaylistTrackEntity
import kz.student.muzkatalog.data.local.entity.PendingFileDeletionEntity
import kz.student.muzkatalog.data.local.entity.ReviewEntity
import kz.student.muzkatalog.data.local.entity.SavedTrackEntity
import kz.student.muzkatalog.data.local.entity.SearchResultEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.local.entity.UserEntity
import kz.student.muzkatalog.data.local.entity.TrackReactionEntity
import kz.student.muzkatalog.data.local.entity.ListenHistoryEntity
import kz.student.muzkatalog.data.local.entity.FollowedArtistEntity
import kz.student.muzkatalog.data.local.entity.LyricsEntity
import kz.student.muzkatalog.data.local.entity.ArtistEntity
import kz.student.muzkatalog.data.local.entity.TrendingTrackEntity

@Database(
    entities = [
        TrackEntity::class,
        AlbumEntity::class,
        SearchResultEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        ReviewEntity::class,
        UserEntity::class,
        SavedTrackEntity::class,
        CatalogTrackEntity::class,
        CatalogBatchEntity::class,
        TrackReactionEntity::class,
        ListenHistoryEntity::class,
        FollowedArtistEntity::class,
        LyricsEntity::class,
        ArtistEntity::class,
        TrendingTrackEntity::class,
        PendingFileDeletionEntity::class
    ],
    version = 8,
    // Схема app/schemas ішіне жазылады: келесі нұсқада миграция жазуға керек
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun musicDao(): MusicDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun reviewDao(): ReviewDao
    abstract fun userDao(): UserDao
    abstract fun savedTrackDao(): SavedTrackDao
    abstract fun catalogDao(): CatalogDao
    abstract fun userMusicDao(): UserMusicDao

    companion object {
        /** applicationContext береміз: Activity context-ті ұстасақ, жад ағады (5, 14-дәріс). */
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "muzkatalog.db"
            )
                // fallbackToDestructiveMigration қолданбаймыз: ол пайдаланушының дерегін өшіреді
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8
                )
                .build()
    }
}
