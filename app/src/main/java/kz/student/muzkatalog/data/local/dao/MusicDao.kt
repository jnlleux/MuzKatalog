package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.AlbumEntity
import kz.student.muzkatalog.data.local.entity.SearchResultEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.domain.model.SearchType

/**
 * Желіден келген деректің кэші. Экран тек осы Flow-ларды тыңдайды,
 * ал Repository желіден жаңа дерек келгенде кестені жаңартады.
 */
@Dao
interface MusicDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbums(albums: List<AlbumEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchResults(results: List<SearchResultEntity>)

    @Query("DELETE FROM search_results WHERE `query` = :query AND type = :type")
    suspend fun deleteSearchResults(query: String, type: SearchType)

    /** Ескі нәтижені өшіріп, жаңасын жазу бір транзакцияда: экран жартылай тізімді көрмейді. */
    @Transaction
    suspend fun replaceSearchResults(query: String, type: SearchType, results: List<SearchResultEntity>) {
        deleteSearchResults(query, type)
        insertSearchResults(results)
    }

    /** Тректер мен іздеу нәтижесі бірге жазылады: не екеуі де, не ешқайсысы. */
    @Transaction
    suspend fun saveTrackSearch(query: String, tracks: List<TrackEntity>, results: List<SearchResultEntity>) {
        insertTracks(tracks)
        replaceSearchResults(query, SearchType.TRACK, results)
    }

    @Transaction
    suspend fun saveAlbumSearch(query: String, albums: List<AlbumEntity>, results: List<SearchResultEntity>) {
        insertAlbums(albums)
        replaceSearchResults(query, SearchType.ALBUM, results)
    }

    @Transaction
    suspend fun saveAlbumWithTracks(album: AlbumEntity?, tracks: List<TrackEntity>) {
        if (album != null) insertAlbums(listOf(album))
        insertTracks(tracks)
    }

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN search_results s ON s.itemId = t.trackId
        WHERE s.`query` = :query AND s.type = 'TRACK'
        ORDER BY s.position
        """
    )
    fun observeTracksForQuery(query: String): Flow<List<TrackEntity>>

    @Query(
        """
        SELECT a.* FROM albums a
        INNER JOIN search_results s ON s.itemId = a.albumId
        WHERE s.`query` = :query AND s.type = 'ALBUM'
        ORDER BY s.position
        """
    )
    fun observeAlbumsForQuery(query: String): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM albums WHERE albumId = :albumId")
    fun observeAlbum(albumId: Long): Flow<AlbumEntity?>

    @Query("SELECT * FROM tracks WHERE albumId = :albumId ORDER BY trackNumber")
    fun observeAlbumTracks(albumId: Long): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks WHERE trackId = :trackId")
    suspend fun getTrack(trackId: Long): TrackEntity?

    /** Интернетсіз іздеуге: базадағы барлық трек. */
    @Query("SELECT * FROM tracks")
    suspend fun allTracks(): List<TrackEntity>

    // --- Кэшті тазалау (WorkManager шақырады) ---

    @Query("DELETE FROM search_results WHERE cachedAt < :before")
    suspend fun deleteOldSearchResults(before: Long): Int

    /** Плейлисттегі, каталогтағы, белгіленген және тарихтағы тректерді өшірмейміз, әйтпесе олар бос қалады. */
    @Query(
        """
        DELETE FROM tracks WHERE cachedAt < :before
        AND trackId NOT IN (SELECT trackId FROM playlist_tracks)
        AND trackId NOT IN (SELECT trackId FROM catalog_tracks)
        AND trackId NOT IN (SELECT trackId FROM track_reactions)
        AND trackId NOT IN (SELECT trackId FROM listen_history)
        """
    )
    suspend fun deleteOldTracks(before: Long): Int

    /** Рецензия жазылған альбом қалады: оның беті офлайн да ашылуы керек. */
    @Query(
        """
        DELETE FROM albums WHERE cachedAt < :before
        AND albumId NOT IN (SELECT albumId FROM reviews)
        """
    )
    suspend fun deleteOldAlbums(before: Long): Int

    /** Үш кесте бір транзакцияда тазаланады, өшкен жол саны қайтарылады. */
    @Transaction
    suspend fun deleteOldCache(before: Long): Int =
        deleteOldSearchResults(before) + deleteOldTracks(before) + deleteOldAlbums(before)
}
