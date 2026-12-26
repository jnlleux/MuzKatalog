package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.PlaylistCover
import kz.student.muzkatalog.data.local.entity.PlaylistEntity
import kz.student.muzkatalog.data.local.entity.PlaylistTrackEntity
import kz.student.muzkatalog.data.local.entity.PlaylistWithCount
import kz.student.muzkatalog.data.local.entity.TrackEntity

@Dao
interface PlaylistDao {

    @Query(
        """
        SELECT p.id, p.name, p.createdAt, COUNT(pt.trackId) AS trackCount
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON pt.playlistId = p.id
        WHERE p.userId = :userId
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylists(userId: Long): Flow<List<PlaylistWithCount>>

    /** Барлық плейлисттің трек мұқабалары, қосылу ретімен (2×2 мозаика үшін). */
    @Query(
        """
        SELECT pt.playlistId AS playlistId, t.artworkUrl AS artworkUrl
        FROM playlist_tracks pt
        INNER JOIN tracks t ON t.trackId = pt.trackId
        INNER JOIN playlists p ON p.id = pt.playlistId
        WHERE p.userId = :userId
        ORDER BY pt.addedAt
        """
    )
    fun observePlaylistCovers(userId: Long): Flow<List<PlaylistCover>>

    /** Трек қай плейлисттерде бар: «Плейлистке қосу» терезесіндегі белгі үшін. */
    @Query(
        """
        SELECT pt.playlistId FROM playlist_tracks pt
        INNER JOIN playlists p ON p.id = pt.playlistId
        WHERE p.userId = :userId AND pt.trackId = :trackId
        """
    )
    fun observePlaylistIdsWithTrack(userId: Long, trackId: Long): Flow<List<Long>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId")
    fun observePlaylist(playlistId: Long): Flow<PlaylistEntity?>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN playlist_tracks pt ON pt.trackId = t.trackId
        WHERE pt.playlistId = :playlistId
        ORDER BY pt.addedAt
        """
    )
    fun observePlaylistTracks(playlistId: Long): Flow<List<TrackEntity>>

    /** Жаңа плейлисттің id-ін қайтарады. */
    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    /** Трек плейлистте бұрыннан болса, ештеңе істемейміз (IGNORE). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrack(item: PlaylistTrackEntity)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrack(playlistId: Long, trackId: Long)
}
