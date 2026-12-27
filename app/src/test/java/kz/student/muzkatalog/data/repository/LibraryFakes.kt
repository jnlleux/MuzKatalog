package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.audio.AudioStorage
import kz.student.muzkatalog.data.audio.ImportedAudio
import kz.student.muzkatalog.data.local.dao.SavedTrackDao
import kz.student.muzkatalog.data.local.dao.UserDao
import kz.student.muzkatalog.data.local.entity.SavedTrackEntity
import kz.student.muzkatalog.data.local.entity.PendingFileDeletionEntity
import kz.student.muzkatalog.data.local.entity.UserEntity
import kz.student.muzkatalog.data.remote.JamendoApi
import kz.student.muzkatalog.data.remote.dto.JamendoArtistDto
import kz.student.muzkatalog.data.remote.dto.JamendoArtistsDto
import kz.student.muzkatalog.data.remote.dto.JamendoHeadersDto
import kz.student.muzkatalog.data.remote.dto.JamendoResponseDto
import kz.student.muzkatalog.data.remote.dto.JamendoTrackDto
import java.io.IOException

class FakeAudioStorage : AudioStorage {
    /** «Дискідегі» файлдар. */
    val files = mutableSetOf<String>()
    var isOffline = false
    var failDelete = false
    var imported: (() -> ImportedAudio?) = { ImportedAudio(newFile(), "Менің әнім", null, 60_000L) }
    private var counter = 0

    private fun newFile(): String = "file${++counter}".also { files += it }

    override suspend fun download(urls: List<String>): String {
        if (isOffline) throw IOException("offline")
        return newFile()
    }

    /** null болса, мұқаба жүктелмейді. */
    var cover: String? = null
    override suspend fun downloadCover(url: String, fileName: String): String? = cover

    override suspend fun import(uri: String): ImportedAudio? = imported()
    override fun path(fileName: String): String = "/music/$fileName"
    override suspend fun delete(fileName: String) {
        if (failDelete) throw IOException("offline")
        files -= fileName
    }
}

class FakeSavedTrackDao : SavedTrackDao {
    val rows = MutableStateFlow<List<SavedTrackEntity>>(emptyList())
    private var nextId = 1L

    override fun observeAll(userId: Long): Flow<List<SavedTrackEntity>> =
        rows.map { list -> list.filter { it.userId == userId } }

    override suspend fun find(id: Long, userId: Long) = rows.value.find { it.id == id && it.userId == userId }
    override suspend fun fileNames(userId: Long) = rows.value.filter { it.userId == userId }.map { it.fileName }

    override suspend fun insert(track: SavedTrackEntity): Long {
        if (rows.value.any { it.userId == track.userId && it.remoteId == track.remoteId }) return -1
        val id = nextId++
        rows.value = rows.value + track.copy(id = id)
        return id
    }

    override suspend fun delete(id: Long, userId: Long) {
        rows.value = rows.value.filterNot { it.id == id && it.userId == userId }
    }
}

class FakeUserDao(private val savedTracks: FakeSavedTrackDao) : UserDao {
    val users = MutableStateFlow<List<UserEntity>>(emptyList())
    val claimedBy = mutableListOf<Long>()
    private val queuedFiles = linkedMapOf<String, PendingFileDeletionEntity>()

    override suspend fun insert(user: UserEntity): Long {
        if (users.value.any { it.email == user.email }) return -1
        val id = users.value.size + 1L
        users.value = users.value + user.copy(id = id)
        return id
    }

    override suspend fun findByEmail(email: String) = users.value.find { it.email == email }
    override suspend fun findByRemoteUserId(remoteUserId: String) = users.value.find { it.remoteUserId == remoteUserId }
    override suspend fun findById(userId: Long) = users.value.find { it.id == userId }
    override fun observeById(userId: Long) = users.map { list -> list.find { it.id == userId } }

    override suspend fun updateName(userId: Long, name: String) = update(userId) { it.copy(name = name) }
    override suspend fun updatePassword(userId: Long, hash: String, salt: String) =
        update(userId) { it.copy(passwordHash = hash, salt = salt) }

    override suspend fun linkRemoteIdentity(userId: Long, email: String, name: String, remoteUserId: String): Int {
        if (users.value.any { it.id != userId && (it.email == email || it.remoteUserId == remoteUserId) }) return 0
        if (users.value.none { it.id == userId && (it.remoteUserId == null || it.remoteUserId == remoteUserId) }) return 0
        update(userId) { it.copy(email = email, name = name, remoteUserId = remoteUserId, passwordHash = "", salt = "") }
        return 1
    }

    private fun update(userId: Long, change: (UserEntity) -> UserEntity) {
        users.value = users.value.map { if (it.id == userId) change(it) else it }
    }

    override suspend fun claimPlaylists(userId: Long) {
        claimedBy += userId
    }

    override suspend fun claimReviews(userId: Long) = Unit
    override suspend fun deletePlaylistsOf(userId: Long) = Unit
    override suspend fun deleteReviewsOf(userId: Long) = Unit

    override suspend fun deleteSavedTracksOf(userId: Long) {
        savedTracks.rows.value = savedTracks.rows.value.filterNot { it.userId == userId }
    }

    override suspend fun deleteReactionsOf(userId: Long) = Unit
    override suspend fun deleteHistoryOf(userId: Long) = Unit
    override suspend fun deleteFollowedOf(userId: Long) = Unit

    override suspend fun deleteUser(userId: Long) {
        users.value = users.value.filterNot { it.id == userId }
    }

    override suspend fun enqueueOrphanedFiles(userId: Long, time: Long) {
        val own = savedTracks.rows.value.filter { it.userId == userId }.map { it.fileName }.toSet()
        val other = savedTracks.rows.value.filter { it.userId != userId }.map { it.fileName }.toSet()
        (own - other).forEach { queuedFiles.putIfAbsent(it, PendingFileDeletionEntity(it, time)) }
    }

    override suspend fun pendingFileDeletions(limit: Int): List<PendingFileDeletionEntity> =
        queuedFiles.values.take(limit)

    override suspend fun acknowledgeFileDeletion(fileName: String) {
        queuedFiles.remove(fileName)
    }

    override suspend fun deleteUserWithData(userId: Long, time: Long) {
        enqueueOrphanedFiles(userId, time)
        deleteSavedTracksOf(userId)
        deleteUser(userId)
    }
}

class FakeJamendoApi : JamendoApi {
    var response = JamendoResponseDto(JamendoHeadersDto(0), emptyList())
    val queries = mutableListOf<Pair<String?, String>>()
    /** Каталог сұраныстары: тег пен offset бойынша жауап. */
    var bySearch: JamendoResponseDto? = null
    var byTag: ((String, Int) -> JamendoResponseDto)? = null

    override suspend fun tracks(
        clientId: String, query: String?, order: String, offset: Int, limit: Int,
        tags: String?, format: String, audioFormat: String, imageSize: Int
    ): JamendoResponseDto {
        queries += query to order
        if (query != null) bySearch?.let { return it }
        if (tags != null) byTag?.let { return it(tags, offset) }
        return response
    }

    var artists: List<JamendoArtistDto> = emptyList()
    override suspend fun artists(clientId: String, ids: String, limit: Int, format: String) =
        JamendoArtistsDto(JamendoHeadersDto(0), artists.filter { it.id in ids.split("+") })

    var lyrics: String? = null
    var lyricsCalls = 0
    override suspend fun lyrics(clientId: String, trackId: String, include: String, format: String): JamendoResponseDto {
        lyricsCalls++
        val track = JamendoTrackDto(trackId, null, null, null, null, null, null, null, null, lyrics)
        return JamendoResponseDto(JamendoHeadersDto(0), listOf(track))
    }
}
