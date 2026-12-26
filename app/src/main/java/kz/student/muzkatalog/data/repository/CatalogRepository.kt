package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.local.dao.CatalogDao
import kz.student.muzkatalog.data.local.entity.CatalogBatchEntity
import kz.student.muzkatalog.data.local.entity.TrendingTrackEntity
import kz.student.muzkatalog.data.mapper.toTrack
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.CatalogProgress
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.FreeTrack
import kz.student.muzkatalog.domain.model.Track

interface CatalogRepository {
    /** Дереккөзде бар бөлімдер (сүзгі чиптері). */
    val sections: List<CatalogSection>

    /** section null болса, бәрі. */
    fun observeTracks(section: CatalogSection?): Flow<List<Track>>
    fun observeProgress(): Flow<CatalogProgress>
    fun observeTrending(): Flow<List<Track>>

    /** Белгілі әншілер (мұқабасымен) және Jamendo-ның фотосы бар орындаушылары. */
    fun observeArtists(): Flow<List<Artist>>

    /** Жетпейтін бөліктерді желіден алып, базаға қосады. Үзілген жерінен жалғасады. */
    suspend fun fill(): RefreshResult

    /** Каталогтағы толық тректің жүктеу мәліметі; iTunes превьюі болса, null. */
    suspend fun findFreeTrack(trackId: Long): FreeTrack?
}

class CatalogRepositoryImpl(
    private val source: CatalogSource,
    private val dao: CatalogDao,
    /** false – тек толық аудиосы бар әндер көрінеді: YouTube өшірулі, ал 30 секундтық үзінді керек емес. */
    private val showsYoutube: Flow<Boolean> = flowOf(true),
    private val now: () -> Long = System::currentTimeMillis
) : CatalogRepository {

    override val sections: List<CatalogSection> = source.batches.map { it.section }.distinct().sorted()

    override fun observeTracks(section: CatalogSection?): Flow<List<Track>> {
        val tracks = if (section == null) dao.observeAll() else dao.observeSection(section)
        return combine(tracks, showsYoutube) { list, showsAll ->
            list.map { it.toTrack() }.filter { showsAll || it.isFullTrack }
        }
    }

    override fun observeProgress(): Flow<CatalogProgress> = dao.observeLoadedBatches().map { loaded ->
        val done = loaded.toSet()
        CatalogProgress(loaded = source.batches.count { it.key in done }, total = source.batches.size)
    }

    override suspend fun fill(): RefreshResult {
        var loaded = dao.observeLoadedBatches().first().toSet()
        // Дереккөз ауысты (мысалы, Jamendo кілті қосылды): ескі каталог орнына жаңасы толады
        val known = source.batches.map { it.key }.toSet()
        if (loaded.any { it !in known }) {
            dao.clear()
            loaded = emptySet()
        }
        source.batches.filterNot { it.key in loaded }.forEachIndexed { index, batch ->
            if (index > 0) delay(batch.pauseMs)
            val time = now()
            when (val result = source.load(batch, time)) {
                is ApiResult.Failure -> return RefreshResult.Error(result.error)
                is ApiResult.Success -> dao.saveBatch(
                    CatalogBatchEntity(batch.key, time),
                    result.data.map { it.track },
                    result.data.map { it.info }
                )
            }
        }
        return refreshHome()
    }

    /** Тренд пен карусель күніне бір рет жаңарады. */
    private suspend fun refreshHome(): RefreshResult {
        val time = now()
        val updatedAt = dao.trendingLoadedAt()
        if (updatedAt != null && time - updatedAt < REFRESH_MS) return RefreshResult.Success
        val trending = when (val result = source.loadTrending(time)) {
            is ApiResult.Failure -> return RefreshResult.Error(result.error)
            is ApiResult.Success -> result.data
        }
        val artists = when (val result = source.loadArtists()) {
            is ApiResult.Failure -> return RefreshResult.Error(result.error)
            is ApiResult.Success -> result.data
        }
        dao.saveHome(
            tracks = trending.map { it.track },
            // Жалпы тізімде каталогтан кейін тұрсын
            items = trending.map { it.info.copy(position = it.info.position + TRENDING_OFFSET) },
            trending = trending.mapIndexed { index, item -> TrendingTrackEntity(item.track.trackId, index, time) },
            artists = artists
        )
        return RefreshResult.Success
    }

    override fun observeTrending(): Flow<List<Track>> = dao.observeTrending().map { list -> list.map { it.toTrack() } }

    override fun observeArtists(): Flow<List<Artist>> =
        combine(dao.observeArtists(), dao.observeArtistCovers(), showsYoutube) { photos, covers, showsAll ->
            // Хэш бойынша араластырамыз: карусельде әр жанр мен әр елдің әншісі кезектесіп тұрады
            val known = covers.filter { showsAll }.sortedBy { it.name.hashCode() }.map { Artist(it.name, it.imageUrl) }
            (known + photos.map { Artist(it.name, it.imageUrl) }).distinctBy { it.name }
        }

    override suspend fun findFreeTrack(trackId: Long): FreeTrack? {
        val info = dao.findInfo(trackId) ?: return null
        val track = dao.findTrack(trackId) ?: return null
        return FreeTrack(
            id = info.remoteId ?: return null,
            title = track.name,
            artist = track.artistName,
            artworkUrl = track.artworkUrl,
            audioUrl = track.previewUrl ?: return null,
            downloadUrl = info.downloadUrl,
            license = info.license.orEmpty(),
            durationMs = track.durationMs
        )
    }

    private companion object {
        const val REFRESH_MS = 24 * 60 * 60 * 1000L
        const val TRENDING_OFFSET = 100_000
    }
}
