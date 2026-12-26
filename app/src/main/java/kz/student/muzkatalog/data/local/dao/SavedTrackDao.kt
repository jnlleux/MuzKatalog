package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.SavedTrackEntity

/** Телефонда сақталған музыка. Файлдың өзі files/music ішінде, мұнда тек сипаттамасы. */
@Dao
interface SavedTrackDao {

    @Query("SELECT * FROM saved_tracks WHERE userId = :userId ORDER BY addedAt DESC")
    fun observeAll(userId: Long): Flow<List<SavedTrackEntity>>

    @Query("SELECT * FROM saved_tracks WHERE id = :id AND userId = :userId")
    suspend fun find(id: Long, userId: Long): SavedTrackEntity?

    @Query("SELECT fileName FROM saved_tracks WHERE userId = :userId")
    suspend fun fileNames(userId: Long): List<String>

    /** Трек бұрыннан сақталған болса, -1 қайтарады. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(track: SavedTrackEntity): Long

    @Query("DELETE FROM saved_tracks WHERE id = :id AND userId = :userId")
    suspend fun delete(id: Long, userId: Long)
}
