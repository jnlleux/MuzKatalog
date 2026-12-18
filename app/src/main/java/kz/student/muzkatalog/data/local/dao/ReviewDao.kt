package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.ReviewEntity

@Dao
interface ReviewDao {

    @Query("SELECT * FROM reviews ORDER BY updatedAt DESC")
    fun observeReviews(): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE albumId = :albumId")
    fun observeReview(albumId: Long): Flow<ReviewEntity?>

    /** Бір альбомға бір рецензия: қайта сақтасақ, ескісі ауысады. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReview(review: ReviewEntity)

    @Query("DELETE FROM reviews WHERE albumId = :albumId")
    suspend fun deleteReview(albumId: Long)
}
