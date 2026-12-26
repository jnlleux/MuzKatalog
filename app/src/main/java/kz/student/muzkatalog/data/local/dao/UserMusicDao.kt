package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.FollowedArtistEntity
import kz.student.muzkatalog.data.local.entity.ListenHistoryEntity
import kz.student.muzkatalog.data.local.entity.LyricsEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.local.entity.TrackReactionEntity
import kz.student.muzkatalog.domain.model.ArtistPlays
import kz.student.muzkatalog.domain.model.GenrePlays

/** Статистика сұранысының нәтижесі. */
data class ListeningTotals(val plays: Int, val tracks: Int, val artists: Int)

data class TrackPlaysRow(@Embedded val track: TrackEntity, val plays: Int)

/** Әр пайдаланушының музыкасы: ұнағандары, тарихы, жазылымдары. */
@Dao
interface UserMusicDao {

    /** Телефоннан қосылған трек tracks кестесінде болмауы мүмкін: тізімде көрінуі үшін қосамыз. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTrackIfNew(track: TrackEntity): Long

    // --- Ұнады / ұнамады ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReaction(reaction: TrackReactionEntity)

    @Query("DELETE FROM track_reactions WHERE userId = :userId AND trackId = :trackId")
    suspend fun deleteReaction(userId: Long, trackId: Long)

    @Query("SELECT * FROM track_reactions WHERE userId = :userId")
    fun observeReactions(userId: Long): Flow<List<TrackReactionEntity>>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN track_reactions r ON r.trackId = t.trackId
        WHERE r.userId = :userId AND r.isLiked = 1
        ORDER BY r.updatedAt DESC
        """
    )
    fun observeLiked(userId: Long): Flow<List<TrackEntity>>

    // --- Тарих ---

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHistory(item: ListenHistoryEntity): Long

    @Query(
        """
        UPDATE listen_history SET playCount = playCount + 1, lastPlayedAt = :time
        WHERE userId = :userId AND trackId = :trackId
        """
    )
    suspend fun bumpHistory(userId: Long, trackId: Long, time: Long)

    @Transaction
    suspend fun recordPlay(userId: Long, track: TrackEntity, time: Long) {
        insertTrackIfNew(track)
        val inserted = insertHistory(ListenHistoryEntity(userId, track.trackId, playCount = 1, lastPlayedAt = time))
        if (inserted == -1L) bumpHistory(userId, track.trackId, time)
    }

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN listen_history h ON h.trackId = t.trackId
        WHERE h.userId = :userId
        ORDER BY h.lastPlayedAt DESC LIMIT 200
        """
    )
    fun observeHistory(userId: Long): Flow<List<TrackEntity>>

    // --- Статистика ---

    @Query(
        """
        SELECT COALESCE(SUM(h.playCount), 0) AS plays, COUNT(*) AS tracks, COUNT(DISTINCT t.artistName) AS artists
        FROM listen_history h INNER JOIN tracks t ON t.trackId = h.trackId
        WHERE h.userId = :userId
        """
    )
    fun observeTotals(userId: Long): Flow<ListeningTotals>

    @Query(
        """
        SELECT t.artistName AS name, SUM(h.playCount) AS plays
        FROM listen_history h INNER JOIN tracks t ON t.trackId = h.trackId
        WHERE h.userId = :userId AND t.artistName != ''
        GROUP BY t.artistName ORDER BY plays DESC, name LIMIT 5
        """
    )
    fun observeTopArtists(userId: Long): Flow<List<ArtistPlays>>

    @Query(
        """
        SELECT t.*, h.playCount AS plays
        FROM listen_history h INNER JOIN tracks t ON t.trackId = h.trackId
        WHERE h.userId = :userId
        ORDER BY h.playCount DESC, h.lastPlayedAt DESC LIMIT 5
        """
    )
    fun observeTopTracks(userId: Long): Flow<List<TrackPlaysRow>>

    @Query(
        """
        SELECT c.section AS section, SUM(h.playCount) AS plays
        FROM listen_history h INNER JOIN catalog_tracks c ON c.trackId = h.trackId
        WHERE h.userId = :userId
        GROUP BY c.section ORDER BY plays DESC LIMIT 5
        """
    )
    fun observeTopGenres(userId: Long): Flow<List<GenrePlays>>

    @Query("DELETE FROM listen_history WHERE userId = :userId")
    suspend fun clearHistory(userId: Long)

    // --- Орындаушылар ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun follow(artist: FollowedArtistEntity)

    @Query("DELETE FROM followed_artists WHERE userId = :userId AND artistName = :name")
    suspend fun unfollow(userId: Long, name: String)

    @Query("SELECT * FROM followed_artists WHERE userId = :userId ORDER BY followedAt DESC")
    fun observeFollowed(userId: Long): Flow<List<FollowedArtistEntity>>

    /** Толық тректер (теріс id) бірінші тұрады. */
    @Query("SELECT * FROM tracks WHERE artistName = :name ORDER BY trackId > 0, name")
    fun observeArtistTracks(name: String): Flow<List<TrackEntity>>

    // --- Мәтін ---

    @Query("SELECT * FROM lyrics WHERE trackId = :trackId")
    fun observeLyrics(trackId: Long): Flow<LyricsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLyrics(lyrics: LyricsEntity)
}
