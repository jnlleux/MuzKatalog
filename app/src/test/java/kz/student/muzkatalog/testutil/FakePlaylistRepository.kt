package kz.student.muzkatalog.testutil

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.repository.PlaylistRepository
import kz.student.muzkatalog.domain.model.Playlist
import kz.student.muzkatalog.domain.model.Track

/** Room-сыз плейлист репозиторийі: бәрі жадта, MutableStateFlow арқылы. */
class FakePlaylistRepository : PlaylistRepository {

    private val names = MutableStateFlow<Map<Long, String>>(emptyMap())
    private val items = MutableStateFlow<Map<Long, List<Track>>>(emptyMap())
    private var nextId = 1L

    /** Тректі «Room-ға» алдын ала салу үшін (addTrack тек id береді). */
    val knownTracks = mutableMapOf<Long, Track>()

    override fun observePlaylists(): Flow<List<Playlist>> =
        combine(names, items) { n, i ->
            n.map { (id, name) -> Playlist(id, name, i[id].orEmpty().size) }
        }

    override fun observePlaylistName(playlistId: Long): Flow<String?> = names.map { it[playlistId] }

    override fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> =
        items.map { it[playlistId].orEmpty() }

    override fun observePlaylistIdsWithTrack(trackId: Long): Flow<List<Long>> =
        items.map { all -> all.filterValues { list -> list.any { it.id == trackId } }.keys.toList() }

    override suspend fun createPlaylist(name: String): Long {
        val id = nextId++
        names.value = names.value + (id to name)
        return id
    }

    override suspend fun deletePlaylist(playlistId: Long) {
        names.value = names.value - playlistId
        items.value = items.value - playlistId
    }

    override suspend fun addTrack(playlistId: Long, trackId: Long) {
        val track = knownTracks.getValue(trackId)
        val current = items.value[playlistId].orEmpty()
        if (current.none { it.id == trackId }) {
            items.value = items.value + (playlistId to current + track)
        }
    }

    override suspend fun removeTrack(playlistId: Long, trackId: Long) {
        items.value = items.value + (playlistId to items.value[playlistId].orEmpty().filter { it.id != trackId })
    }
}
