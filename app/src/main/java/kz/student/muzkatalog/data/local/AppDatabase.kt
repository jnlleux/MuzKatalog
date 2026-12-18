package kz.student.muzkatalog.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import kz.student.muzkatalog.data.local.dao.MusicDao
import kz.student.muzkatalog.data.local.dao.PlaylistDao
import kz.student.muzkatalog.data.local.dao.ReviewDao
import kz.student.muzkatalog.data.local.entity.AlbumEntity
import kz.student.muzkatalog.data.local.entity.PlaylistEntity
import kz.student.muzkatalog.data.local.entity.PlaylistTrackEntity
import kz.student.muzkatalog.data.local.entity.ReviewEntity
import kz.student.muzkatalog.data.local.entity.SearchResultEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity

@Database(
    entities = [
        TrackEntity::class,
        AlbumEntity::class,
        SearchResultEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        ReviewEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun musicDao(): MusicDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun reviewDao(): ReviewDao

    companion object {
        /** applicationContext береміз: Activity context-ті ұстасақ, жад ағады (5, 14-дәріс). */
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "muzkatalog.db"
            ).build()
    }
}
