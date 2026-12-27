package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.UserEntity
import kz.student.muzkatalog.data.local.entity.PendingFileDeletionEntity

@Dao
interface UserDao {

    /** Пошта бос болмаса, -1 қайтарады (email бағаны UNIQUE). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(user: UserEntity): Long

    @Query("SELECT * FROM users WHERE email = :email")
    suspend fun findByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE remoteUserId = :remoteUserId")
    suspend fun findByRemoteUserId(remoteUserId: String): UserEntity?

    /** Server UUID тұрақты қалады; Room id әр телефонда бөлек болуы мүмкін. */
    @Query(
        """UPDATE users SET email = :email, name = :name, remoteUserId = :remoteUserId,
           passwordHash = '', salt = ''
           WHERE id = :userId AND (remoteUserId IS NULL OR remoteUserId = :remoteUserId)"""
    )
    suspend fun linkRemoteIdentity(userId: Long, email: String, name: String, remoteUserId: String): Int

    @Query("SELECT * FROM users WHERE id = :userId")
    suspend fun findById(userId: Long): UserEntity?

    @Query("SELECT * FROM users WHERE id = :userId")
    fun observeById(userId: Long): Flow<UserEntity?>

    @Query("UPDATE users SET name = :name WHERE id = :userId")
    suspend fun updateName(userId: Long, name: String)

    @Query("UPDATE users SET passwordHash = :hash, salt = :salt WHERE id = :userId")
    suspend fun updatePassword(userId: Long, hash: String, salt: String)

    @Query("UPDATE playlists SET userId = :userId WHERE userId IS NULL OR userId = 0")
    suspend fun claimPlaylists(userId: Long)

    @Query("UPDATE reviews SET userId = :userId WHERE userId IS NULL OR userId = 0")
    suspend fun claimReviews(userId: Long)

    /**
     * Аккаунт жасайды. Авторизация жоқ кездегі ескі плейлисттер мен рецензиялар
     * иесіз күйде сақталып, бірінші тіркелген адамға бір транзакцияда беріледі.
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

    /** Аккаунттан басқа иесі жоқ аудио файлдарын тұрақты кезекке тіркейміз. */
    @Query(
        """INSERT OR IGNORE INTO pending_file_deletions (fileName, enqueuedAt)
           SELECT DISTINCT s.fileName, :time FROM saved_tracks s
           WHERE s.userId = :userId AND NOT EXISTS (
               SELECT 1 FROM saved_tracks other
               WHERE other.fileName = s.fileName AND other.userId != :userId
           )"""
    )
    suspend fun enqueueOrphanedFiles(userId: Long, time: Long)

    @Query("SELECT * FROM pending_file_deletions ORDER BY enqueuedAt LIMIT :limit")
    suspend fun pendingFileDeletions(limit: Int = 100): List<PendingFileDeletionEntity>

    @Query("DELETE FROM pending_file_deletions WHERE fileName = :fileName")
    suspend fun acknowledgeFileDeletion(fileName: String)

    /** Аккаунт пен оның барлық дерегі бірге өшеді: не бәрі, не ештеңе. */
    @Transaction
    suspend fun deleteUserWithData(userId: Long, time: Long = System.currentTimeMillis()) {
        // Барлық userId FK-і ON DELETE CASCADE: бір DELETE толық тазалайды.
        enqueueOrphanedFiles(userId, time)
        deleteUser(userId)
    }
}
