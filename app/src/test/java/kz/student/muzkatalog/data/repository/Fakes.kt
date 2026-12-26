package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.local.dao.MusicDao
import kz.student.muzkatalog.data.local.entity.AlbumEntity
import kz.student.muzkatalog.data.local.entity.SearchResultEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.remote.ItunesApi
import kz.student.muzkatalog.data.remote.dto.ItunesResponseDto
import kz.student.muzkatalog.domain.model.SearchType

/** Жалған API: не жауап қайтаратынын немесе қандай қате лақтыратынын тест өзі айтады. */
class FakeItunesApi : ItunesApi {
    var response = ItunesResponseDto()
    var error: Throwable? = null

    /** Белгілі бір сөзге бөлек жауап; болмаса – response. */
    val responsesByTerm = mutableMapOf<String, ItunesResponseDto>()
    val searchedTerms = mutableListOf<String>()

    override suspend fun search(
        term: String, entity: String, limit: Int, country: String, attribute: String?
    ): ItunesResponseDto {
        searchedTerms += term
        error?.let { throw it }
        return responsesByTerm[term] ?: response
    }

    override suspend fun albumTracks(collectionId: Long, entity: String, country: String): ItunesResponseDto {
        error?.let { throw it }
        return response
    }
}

/** Жадта жұмыс істейтін жалған DAO: Room-сыз, жай JVM тестінде. */
class FakeMusicDao : MusicDao {
    val tracks = MutableStateFlow<Map<Long, TrackEntity>>(emptyMap())
    val albums = MutableStateFlow<Map<Long, AlbumEntity>>(emptyMap())
    val results = MutableStateFlow<List<SearchResultEntity>>(emptyList())

    override suspend fun insertTracks(tracks: List<TrackEntity>) {
        this.tracks.value = this.tracks.value + tracks.associateBy { it.trackId }
    }

    override suspend fun insertAlbums(albums: List<AlbumEntity>) {
        this.albums.value = this.albums.value + albums.associateBy { it.albumId }
    }

    override suspend fun insertSearchResults(results: List<SearchResultEntity>) {
        this.results.value = this.results.value + results
    }

    override suspend fun deleteSearchResults(query: String, type: SearchType) {
        results.value = results.value.filterNot { it.query == query && it.type == type }
    }

    override fun observeTracksForQuery(query: String): Flow<List<TrackEntity>> =
        results.map { rows ->
            rows.filter { it.query == query && it.type == SearchType.TRACK }
                .sortedBy { it.position }
                .mapNotNull { tracks.value[it.itemId] }
        }

    override fun observeAlbumsForQuery(query: String): Flow<List<AlbumEntity>> =
        results.map { rows ->
            rows.filter { it.query == query && it.type == SearchType.ALBUM }
                .sortedBy { it.position }
                .mapNotNull { albums.value[it.itemId] }
        }

    override fun observeAlbum(albumId: Long): Flow<AlbumEntity?> = albums.map { it[albumId] }

    override fun observeAlbumTracks(albumId: Long): Flow<List<TrackEntity>> =
        tracks.map { all -> all.values.filter { it.albumId == albumId }.sortedBy { it.trackNumber } }

    override suspend fun allTracks(): List<TrackEntity> = tracks.value.values.toList()

    override suspend fun getTrack(trackId: Long): TrackEntity? = tracks.value[trackId]

    override suspend fun deleteOldSearchResults(before: Long): Int {
        val old = results.value.filter { it.cachedAt < before }
        results.value = results.value - old.toSet()
        return old.size
    }

    override suspend fun deleteOldTracks(before: Long): Int {
        val old = tracks.value.values.filter { it.cachedAt < before }
        tracks.value = tracks.value - old.map { it.trackId }.toSet()
        return old.size
    }

    override suspend fun deleteOldAlbums(before: Long): Int {
        val old = albums.value.values.filter { it.cachedAt < before }
        albums.value = albums.value - old.map { it.albumId }.toSet()
        return old.size
    }
}
