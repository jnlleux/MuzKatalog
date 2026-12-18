package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.local.dao.MusicDao
import kz.student.muzkatalog.data.local.entity.SearchResultEntity
import kz.student.muzkatalog.data.mapper.normalizeQuery
import kz.student.muzkatalog.data.mapper.toAlbum
import kz.student.muzkatalog.data.mapper.toAlbumEntityOrNull
import kz.student.muzkatalog.data.mapper.toTrack
import kz.student.muzkatalog.data.mapper.toTrackEntityOrNull
import kz.student.muzkatalog.data.remote.ItunesApi
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.SearchType
import kz.student.muzkatalog.domain.model.Track

/**
 * Каталог деректері. Ереже: observe* тек Room-нан оқиды,
 * refresh* тек желіден алып, Room-ға жазады.
 */
interface MusicRepository {
    fun observeTracks(query: String): Flow<List<Track>>
    fun observeAlbums(query: String): Flow<List<Album>>
    suspend fun refreshSearch(query: String, type: SearchType): RefreshResult

    fun observeAlbum(albumId: Long): Flow<Album?>
    fun observeAlbumTracks(albumId: Long): Flow<List<Track>>
    suspend fun refreshAlbum(albumId: Long): RefreshResult

    /** Берілген уақыттан ескі кэшті өшіреді, өшкен жол санын қайтарады. */
    suspend fun clearOldCache(olderThan: Long): Int
}

class MusicRepositoryImpl(
    private val api: ItunesApi,
    private val dao: MusicDao,
    private val now: () -> Long = System::currentTimeMillis
) : MusicRepository {

    override fun observeTracks(query: String): Flow<List<Track>> =
        dao.observeTracksForQuery(query.normalizeQuery())
            .map { list -> list.map { it.toTrack() } }

    override fun observeAlbums(query: String): Flow<List<Album>> =
        dao.observeAlbumsForQuery(query.normalizeQuery())
            .map { list -> list.map { it.toAlbum() } }

    override suspend fun refreshSearch(query: String, type: SearchType): RefreshResult {
        val normalized = query.normalizeQuery()
        if (normalized.isEmpty()) return RefreshResult.Empty

        val response = when (val result = safeApiCall { api.search(normalized, type.apiEntity) }) {
            is ApiResult.Failure -> return RefreshResult.Error(result.error)
            is ApiResult.Success -> result.data
        }

        val time = now()
        val items = response.results.orEmpty()

        val savedIds = when (type) {
            SearchType.TRACK -> {
                val tracks = items.mapNotNull { it.toTrackEntityOrNull(time) }
                dao.saveTrackSearch(normalized, tracks, searchRows(normalized, type, tracks.map { it.trackId }, time))
                tracks.size
            }
            SearchType.ALBUM -> {
                val albums = items.mapNotNull { it.toAlbumEntityOrNull(time) }
                dao.saveAlbumSearch(normalized, albums, searchRows(normalized, type, albums.map { it.albumId }, time))
                albums.size
            }
        }
        return if (savedIds == 0) RefreshResult.Empty else RefreshResult.Success
    }

    override fun observeAlbum(albumId: Long): Flow<Album?> =
        dao.observeAlbum(albumId).map { it?.toAlbum() }

    override fun observeAlbumTracks(albumId: Long): Flow<List<Track>> =
        dao.observeAlbumTracks(albumId).map { list -> list.map { it.toTrack() } }

    override suspend fun refreshAlbum(albumId: Long): RefreshResult {
        val response = when (val result = safeApiCall { api.albumTracks(albumId) }) {
            is ApiResult.Failure -> return RefreshResult.Error(result.error)
            is ApiResult.Success -> result.data
        }

        val time = now()
        val items = response.results.orEmpty()
        // lookup жауабында алдымен альбомның өзі, содан кейін тректері келеді
        val album = items.firstNotNullOfOrNull { it.toAlbumEntityOrNull(time) }
        val tracks = items.mapNotNull { it.toTrackEntityOrNull(time) }

        dao.saveAlbumWithTracks(album, tracks)
        return if (album == null && tracks.isEmpty()) RefreshResult.Empty else RefreshResult.Success
    }

    override suspend fun clearOldCache(olderThan: Long): Int =
        dao.deleteOldSearchResults(olderThan) + dao.deleteOldTracks(olderThan)

    private fun searchRows(query: String, type: SearchType, ids: List<Long>, time: Long) =
        ids.mapIndexed { index, id ->
            SearchResultEntity(query = query, type = type, itemId = id, position = index, cachedAt = time)
        }
}
