package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.ReviewEntity

@Dao
interface ReviewDao {

    @Query("SELECT * FROM reviews WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeReviews(userId: Long): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE userId = :userId AND albumId = :albumId")
    fun observeReview(userId: Long, albumId: Long): Flow<ReviewEntity?>

    /** Бір альбомға бір рецензия: қайта сақтасақ, ескісі ауысады. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReview(review: ReviewEntity)

    @Query("DELETE FROM reviews WHERE userId = :userId AND albumId = :albumId")
    suspend fun deleteReview(userId: Long, albumId: Long)
}
