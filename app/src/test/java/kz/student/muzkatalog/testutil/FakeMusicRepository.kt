package kz.student.muzkatalog.testutil

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.repository.MusicRepository
import kz.student.muzkatalog.data.repository.RefreshResult
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.SearchType
import kz.student.muzkatalog.domain.model.Track

/**
 * ViewModel тесттеріне арналған жалған репозиторий.
 * cache – «Room», remote – «сервер не қайтарады», nextResult – желі жағдайы.
 */
class FakeMusicRepository : MusicRepository {

    private val trackCache = MutableStateFlow<Map<String, List<Track>>>(emptyMap())
    private val albumCache = MutableStateFlow<Map<String, List<Album>>>(emptyMap())

    /** Сервер қайтаратын тректер (желі «бар» кезде кэшке жазылады). */
    var remoteTracks: List<Track> = emptyList()
    var remoteAlbums: List<Album> = emptyList()

    /** null болса – желі жұмыс істейді; әйтпесе осы қате қайтарылады. */
    var networkError: RefreshResult.Error? = null

    /** Қай сөздермен желіге барғанын тексеру үшін. */
    val refreshCalls = mutableListOf<Pair<String, SearchType>>()

    fun putInCache(query: String, tracks: List<Track>) {
        trackCache.value = trackCache.value + (key(query) to tracks)
    }

    private fun key(query: String) = query.trim().lowercase()

    override fun observeTracks(query: String): Flow<List<Track>> =
        trackCache.map { it[key(query)].orEmpty() }

    override fun observeAlbums(query: String): Flow<List<Album>> =
        albumCache.map { it[key(query)].orEmpty() }

    override suspend fun refreshSearch(query: String, type: SearchType): RefreshResult {
        refreshCalls += query to type
        networkError?.let { return it }
        return when (type) {
            SearchType.TRACK -> {
                trackCache.value = trackCache.value + (key(query) to remoteTracks)
                if (remoteTracks.isEmpty()) RefreshResult.Empty else RefreshResult.Success
            }
            SearchType.ALBUM -> {
                albumCache.value = albumCache.value + (key(query) to remoteAlbums)
                if (remoteAlbums.isEmpty()) RefreshResult.Empty else RefreshResult.Success
            }
        }
    }

    override fun observeAlbum(albumId: Long): Flow<Album?> = albumCache.map { all ->
        all.values.flatten().firstOrNull { it.id == albumId }
    }

    override fun observeAlbumTracks(albumId: Long): Flow<List<Track>> = trackCache.map { all ->
        all.values.flatten().filter { it.albumId == albumId }
    }

    /** lookup сұранысына сервер не қайтарады. */
    var remoteAlbum: Album? = null
    var remoteAlbumTracks: List<Track> = emptyList()

    fun putAlbumInCache(album: Album, tracks: List<Track>) {
        albumCache.value = albumCache.value + ("lookup:${album.id}" to listOf(album))
        trackCache.value = trackCache.value + ("lookup:${album.id}" to tracks)
    }

    override suspend fun refreshAlbum(albumId: Long): RefreshResult {
        networkError?.let { return it }
        val album = remoteAlbum ?: return RefreshResult.Empty
        putAlbumInCache(album, remoteAlbumTracks)
        return RefreshResult.Success
    }

    override suspend fun clearOldCache(olderThan: Long): Int = 0
}

fun testTrack(id: Long, name: String = "Ән $id") = Track(
    id = id, name = name, artistName = "Орындаушы", albumId = 10L, albumName = "Альбом",
    artworkUrl = null, previewUrl = null, durationText = "3:00"
)

fun testAlbum(id: Long, name: String = "Альбом $id") = Album(
    id = id, name = name, artistName = "Орындаушы", artworkUrl = null,
    releaseYear = 2020, genre = "Pop", trackCount = 10
)
