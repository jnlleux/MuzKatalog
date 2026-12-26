package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.UserEntity

@Dao
interface UserDao {

    /** Пошта бос болмаса, -1 қайтарады (email бағаны UNIQUE). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE email = :email")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun findById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId")
    fun observeById(userId: Long): Flow<UserEntity?>

    @Query("UPDATE users SET name = :name WHERE id = :userId")
    suspend fun updateName(userId: Long, name: String)

    @Query("UPDATE users SET passwordHash = :hash, salt = :salt WHERE id = :userId")
    suspend fun updatePassword(userId: Long, hash: String, salt: String)

    @Query("UPDATE playlists SET userId = :userId WHERE userId = 0")
    suspend fun claimPlaylists(userId: Long)

    @Query("UPDATE reviews SET userId = :userId WHERE userId = 0")
    suspend fun claimReviews(userId: Long)

    /**
     * Аккаунт жасайды. Авторизация жоқ кездегі (1-нұсқа) плейлисттер мен рецензиялар
     * «иесіз» (userId = 0) тұр: олар бірінші тіркелген адамға беріледі.
     */
    @Transaction
    suspend fun register(user: UserEntity): Long {
        val id = insert(user)
        if (id != -1L) {
            claimPlaylists(id)
            claimReviews(id)
        }
        return id
    }

    @Query("DELETE FROM playlists WHERE userId = :userId")
    suspend fun deletePlaylistsOf(userId: Long)

    @Query("DELETE FROM reviews WHERE userId = :userId")
    suspend fun deleteReviewsOf(userId: Long)

    @Query("DELETE FROM saved_tracks WHERE userId = :userId")
    suspend fun deleteSavedTracksOf(userId: Long)

    @Query("DELETE FROM track_reactions WHERE userId = :userId")
    suspend fun deleteReactionsOf(userId: Long)

    @Query("DELETE FROM listen_history WHERE userId = :userId")
    suspend fun deleteHistoryOf(userId: Long)

    @Query("DELETE FROM followed_artists WHERE userId = :userId")
    suspend fun deleteFollowedOf(userId: Long)

    @Query("DELETE FROM users WHERE id = :userId")
    suspend fun deleteUser(userId: Long)

    /** Аккаунт пен оның барлық дерегі бірге өшеді: не бәрі, не ештеңе. */
    @Transaction
    suspend fun deleteUserWithData(userId: Long) {
        deletePlaylistsOf(userId) // playlist_tracks CASCADE арқылы өшеді
        deleteReviewsOf(userId)
        deleteSavedTracksOf(userId)
        deleteReactionsOf(userId)
        deleteHistoryOf(userId)
        deleteFollowedOf(userId)
        deleteUser(userId)
    }
}
