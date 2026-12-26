package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kz.student.muzkatalog.data.audio.AudioStorage
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.data.auth.forCurrentUser
import kz.student.muzkatalog.data.auth.requireUserId
import kz.student.muzkatalog.data.local.dao.SavedTrackDao
import kz.student.muzkatalog.data.local.entity.SavedTrackEntity
import kz.student.muzkatalog.data.mapper.toFreeTrackOrNull
import kz.student.muzkatalog.data.mapper.toJamendoQuery
import kz.student.muzkatalog.data.mapper.toSavedTrack
import kz.student.muzkatalog.data.remote.JamendoApi
import kz.student.muzkatalog.domain.model.DownloadStatus
import kz.student.muzkatalog.domain.model.FreeMusicPage
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.domain.model.SavedTrack
import java.io.IOException
import java.util.UUID

/** Толық тректер: Jamendo-дан іздеу, жүктеу, телефоннан қосу және офлайн тыңдау. */
interface LibraryRepository {
    fun observeSaved(): Flow<List<SavedTrack>>

    /** Жүктеліп жатқан не жүктелмей қалған тректер (кілті – FreeTrack.id). */
    val downloads: StateFlow<Map<String, DownloadStatus>>

    /** false – Jamendo кілті қосылмаған (README). */
    val isFreeMusicAvailable: Boolean

    /** query бос болса, осы айдың танымал тректері. */
    suspend fun search(query: String, offset: Int): ApiResult<FreeMusicPage>
    fun download(track: FreeTrack)

    /** Телефондағы файлды қосады. Аудио емес болса, false. */
    suspend fun import(uri: String): Boolean
    suspend fun delete(id: Long)
}

class LibraryRepositoryImpl(
    private val api: JamendoApi,
    private val clientId: String,
    private val dao: SavedTrackDao,
    private val storage: AudioStorage,
    private val session: SessionStore,
    /** Қолданба деңгейіндегі scope: экран жабылса да, жүктеу жалғаса береді. */
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis
) : LibraryRepository {

    private val _downloads = MutableStateFlow<Map<String, DownloadStatus>>(emptyMap())
    override val downloads: StateFlow<Map<String, DownloadStatus>> = _downloads.asStateFlow()

    override fun observeSaved(): Flow<List<SavedTrack>> = session.forCurrentUser(emptyList()) { userId ->
        dao.observeAll(userId).map { list -> list.map { it.toSavedTrack(storage.path(it.fileName)) } }
    }

    override val isFreeMusicAvailable: Boolean = clientId.isNotBlank()

    override suspend fun search(query: String, offset: Int): ApiResult<FreeMusicPage> {
        val text = query.toJamendoQuery().ifEmpty { null }
        val order = if (text == null) "popularity_month" else "relevance"
        val response = when (val result = safeApiCall { api.tracks(clientId, text, order, offset, PAGE_SIZE) }) {
            is ApiResult.Failure -> return result
            is ApiResult.Success -> result.data
        }
        if (response.headers?.code != 0) return ApiResult.Failure(AppError.Unknown)

        val items = response.results.orEmpty()
        return ApiResult.Success(
            FreeMusicPage(
                tracks = items.mapNotNull { it.toFreeTrackOrNull() },
                // Бет толық келсе, жалғасы болуы мүмкін
                nextOffset = if (items.size == PAGE_SIZE) offset + PAGE_SIZE else null
            )
        )
    }

    override fun download(track: FreeTrack) {
        val url = track.downloadUrl ?: return
        if (_downloads.value[track.id] == DownloadStatus.IN_PROGRESS) return
        val userId = session.requireUserId()
        _downloads.update { it + (track.id to DownloadStatus.IN_PROGRESS) }
        scope.launch {
            try {
                val fileName = storage.download(listOf(url, track.audioUrl))
                // Мұқаба жүктелмесе де, трек сақталады
                val cover = track.artworkUrl?.let { storage.downloadCover(it, fileName) ?: it }
                save(
                    SavedTrackEntity(
                        userId = userId,
                        remoteId = track.id,
                        title = track.title,
                        artist = track.artist,
                        artworkUrl = cover,
                        license = track.license,
                        durationMs = track.durationMs,
                        fileName = fileName,
                        addedAt = now()
                    )
                )
                _downloads.update { it - track.id }
            } catch (e: IOException) {
                _downloads.update { it + (track.id to DownloadStatus.FAILED) }
            }
        }
    }

    override suspend fun import(uri: String): Boolean {
        val userId = session.requireUserId()
        val audio = storage.import(uri) ?: return false
        save(
            SavedTrackEntity(
                userId = userId,
                remoteId = "device:${UUID.randomUUID()}",
                title = audio.title,
                artist = audio.artist.orEmpty(),
                artworkUrl = audio.coverPath,
                license = null,
                durationMs = audio.durationMs,
                fileName = audio.fileName,
                addedAt = now()
            )
        )
        return true
    }

    override suspend fun delete(id: Long) {
        val userId = session.requireUserId()
        val track = dao.find(id, userId) ?: return
        dao.delete(id, userId)
        storage.delete(track.fileName)
    }

    /** Трек бұрыннан бар болса (-1), жаңа файл артық: оны өшіреміз. */
    private suspend fun save(entity: SavedTrackEntity) {
        if (dao.insert(entity) == -1L) storage.delete(entity.fileName)
    }

    companion object {
        const val PAGE_SIZE = 50
    }
}
