package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.data.auth.forCurrentUser
import kz.student.muzkatalog.data.auth.requireUserId
import kz.student.muzkatalog.data.local.dao.UserMusicDao
import kz.student.muzkatalog.data.local.entity.FollowedArtistEntity
import kz.student.muzkatalog.data.local.entity.LyricsEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.local.entity.TrackReactionEntity
import kz.student.muzkatalog.data.mapper.bestLyrics
import kz.student.muzkatalog.data.mapper.decodeHtml
import kz.student.muzkatalog.data.mapper.mainArtist
import kz.student.muzkatalog.data.mapper.toLyrics
import kz.student.muzkatalog.data.mapper.toTrack
import kz.student.muzkatalog.data.mapper.withoutExtras
import kz.student.muzkatalog.data.remote.JamendoApi
import kz.student.muzkatalog.data.remote.LrclibApi
import kz.student.muzkatalog.data.remote.dto.LrclibLyricsDto
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.ListeningStats
import kz.student.muzkatalog.domain.model.Lyrics
import kz.student.muzkatalog.domain.model.Reaction
import kz.student.muzkatalog.domain.model.Track
import kz.student.muzkatalog.domain.model.TrackPlays

/** Ұнаған тректер, тарих, жазылымдар және ән мәтіні. Бәрі Room-да, интернетсіз де ашылады. */
interface UserMusicRepository {
    fun observeLiked(): Flow<List<Track>>
    fun observeReactions(): Flow<Map<Long, Reaction>>

    /** reaction null болса, белгі алынады. */
    suspend fun setReaction(track: Track, reaction: Reaction?)

    fun observeHistory(): Flow<List<Track>>
    fun observeStats(): Flow<ListeningStats>
    suspend fun recordPlay(track: Track)
    suspend fun clearHistory()

    fun observeFollowed(): Flow<List<Artist>>
    suspend fun setFollowed(artist: Artist, followed: Boolean)
    fun observeArtistTracks(name: String): Flow<List<Track>>

    /** null – мәтіні жоқ немесе әлі жүктелмеген. */
    fun observeLyrics(trackId: Long): Flow<Lyrics?>

    /** Базада жоқ болса, желіден іздейді: Jamendo трегінің өз мәтіні (remoteId), әйтпесе LRCLIB. */
    suspend fun loadLyrics(track: Track, remoteId: String?)
    suspend fun saveLyrics(trackId: Long, text: String)
}

class UserMusicRepositoryImpl(
    private val dao: UserMusicDao,
    private val session: SessionStore,
    private val api: JamendoApi,
    private val clientId: String,
    private val lyricsApi: LrclibApi,
    private val now: () -> Long = System::currentTimeMillis
) : UserMusicRepository {

    override fun observeLiked(): Flow<List<Track>> = session.forCurrentUser(emptyList()) { userId ->
        dao.observeLiked(userId).map { list -> list.map { it.toTrack() } }
    }

    override fun observeReactions(): Flow<Map<Long, Reaction>> = session.forCurrentUser(emptyMap()) { userId ->
        dao.observeReactions(userId).map { list ->
            list.associate { it.trackId to if (it.isLiked) Reaction.LIKE else Reaction.DISLIKE }
        }
    }

    override suspend fun setReaction(track: Track, reaction: Reaction?) {
        val userId = session.requireUserId()
        if (reaction == null) {
            dao.deleteReaction(userId, track.id)
        } else {
            dao.insertTrackIfNew(track.toEntity())
            dao.saveReaction(TrackReactionEntity(userId, track.id, reaction == Reaction.LIKE, now()))
        }
    }

    override fun observeHistory(): Flow<List<Track>> = session.forCurrentUser(emptyList()) { userId ->
        dao.observeHistory(userId).map { list -> list.map { it.toTrack() } }
    }

    override suspend fun recordPlay(track: Track) {
        // Шығып үлгерген болса, жазатын адам жоқ
        val userId = session.currentUserId.value ?: return
        dao.recordPlay(userId, track.toEntity(), now())
    }

    override suspend fun clearHistory() = dao.clearHistory(session.requireUserId())

    override fun observeStats(): Flow<ListeningStats> = session.forCurrentUser(ListeningStats()) { userId ->
        combine(
            dao.observeTotals(userId), dao.observeTopArtists(userId), dao.observeTopTracks(userId), dao.observeTopGenres(userId)
        ) { totals, artists, tracks, genres ->
            ListeningStats(
                plays = totals.plays,
                tracks = totals.tracks,
                artists = totals.artists,
                topArtists = artists,
                topTracks = tracks.map { TrackPlays(it.track.toTrack(), it.plays) },
                topGenres = genres
            )
        }
    }

    override fun observeFollowed(): Flow<List<Artist>> = session.forCurrentUser(emptyList()) { userId ->
        dao.observeFollowed(userId).map { list -> list.map { Artist(it.artistName, it.imageUrl) } }
    }

    override suspend fun setFollowed(artist: Artist, followed: Boolean) {
        val userId = session.requireUserId()
        if (followed) {
            dao.follow(FollowedArtistEntity(userId, artist.name, artist.imageUrl, now()))
        } else {
            dao.unfollow(userId, artist.name)
        }
    }

    override fun observeArtistTracks(name: String): Flow<List<Track>> =
        dao.observeArtistTracks(name).map { list -> list.map { it.toTrack() } }

    override fun observeLyrics(trackId: Long): Flow<Lyrics?> = dao.observeLyrics(trackId).map { it?.text?.toLyrics() }

    override suspend fun loadLyrics(track: Track, remoteId: String?) {
        // Бос мәтін – сұралған, бірақ табылмаған
        if (dao.observeLyrics(track.id).first() != null) return
        val own = if (remoteId == null || clientId.isBlank()) "" else jamendoLyrics(remoteId) ?: return
        val text = own.ifBlank { openLyrics(track) ?: return }
        dao.saveLyrics(LyricsEntity(track.id, text))
    }

    /** null – желі қатесі: ештеңе жазбаймыз, келесі ашқанда қайта сұралады. */
    private suspend fun jamendoLyrics(remoteId: String): String? {
        val result = safeApiCall { api.lyrics(clientId, remoteId) }
        if (result !is ApiResult.Success || result.data.headers?.code != 0) return null
        return result.data.results?.firstOrNull()?.lyrics.orEmpty().withoutHtml()
    }

    /** Дәл атауымен іздейді; табылмаса, бір сөзбен: орындаушы кейде кирилл, кейде латын әрпімен жазылған. */
    private suspend fun openLyrics(track: Track): String? {
        val title = track.name.withoutExtras()
        if (title.isEmpty() || track.artistName.isBlank()) return ""
        val artist = track.mainArtist()
        val requests: List<suspend () -> List<LrclibLyricsDto>> = listOf(
            { lyricsApi.search(title = title, artist = artist) },
            { lyricsApi.search(query = "$artist $title") },
            { lyricsApi.search(title = title) }
        )
        requests.forEachIndexed { index, request ->
            if (index > 0) delay(LYRICS_PAUSE_MS)
            val result = safeApiCall { request() }
            if (result !is ApiResult.Success) return null
            result.data.bestLyrics(track)?.let { return it }
        }
        return ""
    }

    override suspend fun saveLyrics(trackId: Long, text: String) = dao.saveLyrics(LyricsEntity(trackId, text.trim()))

    private companion object {
        /** Сервис сұраныстар арасында 200–500 мс күтуді сұрайды. */
        const val LYRICS_PAUSE_MS = 300L
    }

    private fun Track.toEntity() = TrackEntity(
        trackId = id,
        name = name,
        artistName = artistName,
        albumId = albumId,
        albumName = albumName,
        artworkUrl = artworkUrl,
        previewUrl = previewUrl,
        durationMs = durationMs,
        trackNumber = null,
        cachedAt = now()
    )
}

/** «Бірінші жол<br />Екінші» → екі жол. */
internal fun String.withoutHtml(): String =
    replace(Regex("\\s*<br\\s*/?>\\s*", RegexOption.IGNORE_CASE), "\n").replace(Regex("<[^>]+>"), "").decodeHtml().trim()
