package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.data.auth.forCurrentUser
import kz.student.muzkatalog.data.auth.requireUserId
import kz.student.muzkatalog.data.local.dao.PlaylistDao
import kz.student.muzkatalog.data.local.entity.PlaylistEntity
import kz.student.muzkatalog.data.local.entity.PlaylistTrackEntity
import kz.student.muzkatalog.data.mapper.toCoverMap
import kz.student.muzkatalog.data.mapper.toPlaylist
import kz.student.muzkatalog.data.mapper.toTrack
import kz.student.muzkatalog.domain.model.Playlist
import kz.student.muzkatalog.domain.model.Track

/** Плейлисттер тек құрылғыда, Room-да сақталады (желі жоқ). Әр пайдаланушы тек өзінікін көреді. */
interface PlaylistRepository {
    fun observePlaylists(): Flow<List<Playlist>>
    fun observePlaylistName(playlistId: Long): Flow<String?>
    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>>
    fun observePlaylistIdsWithTrack(trackId: Long): Flow<List<Long>>
    suspend fun createPlaylist(name: String): Long
    suspend fun deletePlaylist(playlistId: Long)
    suspend fun addTrack(playlistId: Long, trackId: Long)
    suspend fun removeTrack(playlistId: Long, trackId: Long)
}

class PlaylistRepositoryImpl(
    private val dao: PlaylistDao,
    private val session: SessionStore,
    private val now: () -> Long = System::currentTimeMillis
) : PlaylistRepository {

    /** Плейлисттер мен олардың мұқабалары екі сұраныстан біріктіріледі (combine). */
    override fun observePlaylists(): Flow<List<Playlist>> =
        session.forCurrentUser(emptyList()) { userId ->
            combine(dao.observePlaylists(userId), dao.observePlaylistCovers(userId)) { playlists, covers ->
                val coverMap = covers.toCoverMap()
                playlists.map { it.toPlaylist(coverMap[it.id].orEmpty()) }
            }
        }

    override fun observePlaylistName(playlistId: Long): Flow<String?> =
        dao.observePlaylist(playlistId).map { it?.name }

    override fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> =
        dao.observePlaylistTracks(playlistId).map { list -> list.map { it.toTrack() } }

    override fun observePlaylistIdsWithTrack(trackId: Long): Flow<List<Long>> =
        session.forCurrentUser(emptyList()) { userId -> dao.observePlaylistIdsWithTrack(userId, trackId) }

    override suspend fun createPlaylist(name: String): Long =
        dao.insertPlaylist(PlaylistEntity(userId = session.requireUserId(), name = name.trim(), createdAt = now()))

    override suspend fun deletePlaylist(playlistId: Long) = dao.deletePlaylist(playlistId)

    override suspend fun addTrack(playlistId: Long, trackId: Long) =
        dao.addTrack(PlaylistTrackEntity(playlistId = playlistId, trackId = trackId, addedAt = now()))

    override suspend fun removeTrack(playlistId: Long, trackId: Long) =
        dao.removeTrack(playlistId, trackId)
}
