package kz.student.muzkatalog.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import kz.student.muzkatalog.data.local.entity.ArtistCover
import kz.student.muzkatalog.data.local.entity.ArtistEntity
import kz.student.muzkatalog.data.local.entity.CatalogBatchEntity
import kz.student.muzkatalog.data.local.entity.CatalogTrackEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.local.entity.TrendingTrackEntity
import kz.student.muzkatalog.domain.model.CatalogSection

/** Алдын ала толтырылған каталог (4500-ден көп трек). Интернетсіз де көрінеді. */
@Dao
interface CatalogDao {

    /** position бойынша реттейміз: әр жанрдың бірінші трегі, содан кейін екіншілері. */
    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN catalog_tracks c ON c.trackId = t.trackId
        ORDER BY c.position, c.trackId
        """
    )
    fun observeAll(): Flow<List<TrackEntity>>

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN catalog_tracks c ON c.trackId = t.trackId
        WHERE c.section = :section
        ORDER BY c.position, c.trackId
        """
    )
    fun observeSection(section: CatalogSection): Flow<List<TrackEntity>>

    @Query("SELECT batchKey FROM catalog_batches")
    fun observeLoadedBatches(): Flow<List<String>>

    @Query("SELECT * FROM catalog_tracks WHERE trackId = :trackId")
    suspend fun findInfo(trackId: Long): CatalogTrackEntity?

    @Query("SELECT * FROM tracks WHERE trackId = :trackId")
    suspend fun findTrack(trackId: Long): TrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<TrackEntity>)

    /** Трек бірнеше жанрға кірсе, бірінші жанрында қалады. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertItems(items: List<CatalogTrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: CatalogBatchEntity)

    /** Бір бөлік толық жазылады: үзілсе, келесі жолы сол бөліктен жалғасады. */
    @Transaction
    suspend fun saveBatch(batch: CatalogBatchEntity, tracks: List<TrackEntity>, items: List<CatalogTrackEntity>) {
        insertTracks(tracks)
        insertItems(items)
        insertBatch(batch)
    }

    @Query("DELETE FROM catalog_tracks")
    suspend fun deleteItems()

    @Query("DELETE FROM catalog_batches")
    suspend fun deleteBatches()

    @Transaction
    suspend fun clear() {
        deleteItems()
        deleteBatches()
        deleteTrending()
    }

    // --- Басты бет: тренд және орындаушылар каруселі ---

    @Query(
        """
        SELECT t.* FROM tracks t
        INNER JOIN trending_tracks tr ON tr.trackId = t.trackId
        ORDER BY tr.position
        """
    )
    fun observeTrending(): Flow<List<TrackEntity>>

    @Query("SELECT MAX(loadedAt) FROM trending_tracks")
    suspend fun trendingLoadedAt(): Long?

    @Query("SELECT * FROM artists ORDER BY position")
    fun observeArtists(): Flow<List<ArtistEntity>>

    /** iTunes орындаушы фотосын бермейді, сондықтан белгілі әншілерге бір мұқабасын аламыз. */
    @Query(
        """
        SELECT t.artistName AS name, MIN(t.artworkUrl) AS imageUrl FROM tracks t
        INNER JOIN catalog_tracks c ON c.trackId = t.trackId
        WHERE c.remoteId IS NULL AND t.artworkUrl IS NOT NULL
        GROUP BY t.artistName HAVING COUNT(*) > 5
        ORDER BY COUNT(*) DESC, t.artistName LIMIT 80
        """
    )
    fun observeArtistCovers(): Flow<List<ArtistCover>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrending(items: List<TrendingTrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtists(artists: List<ArtistEntity>)

    @Query("DELETE FROM trending_tracks")
    suspend fun deleteTrending()

    @Query("DELETE FROM artists")
    suspend fun deleteArtists()

    @Transaction
    suspend fun saveHome(
        tracks: List<TrackEntity>,
        items: List<CatalogTrackEntity>,
        trending: List<TrendingTrackEntity>,
        artists: List<ArtistEntity>
    ) {
        insertTracks(tracks)
        insertItems(items)
        deleteTrending()
        insertTrending(trending)
        deleteArtists()
        insertArtists(artists)
    }
}
