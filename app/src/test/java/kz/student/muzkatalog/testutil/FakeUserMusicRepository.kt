package kz.student.muzkatalog.testutil

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.mapper.toLyrics
import kz.student.muzkatalog.data.repository.UserMusicRepository
import kz.student.muzkatalog.domain.model.Artist
import kz.student.muzkatalog.domain.model.ListeningStats
import kz.student.muzkatalog.domain.model.Lyrics
import kz.student.muzkatalog.domain.model.Reaction
import kz.student.muzkatalog.domain.model.Track

class FakeUserMusicRepository : UserMusicRepository {
    private val reactions = MutableStateFlow<Map<Track, Reaction>>(emptyMap())
    private val lyrics = MutableStateFlow<Map<Long, String>>(emptyMap())
    private val history = MutableStateFlow<List<Track>>(emptyList())
    private val followed = MutableStateFlow<List<Artist>>(emptyList())

    override fun observeLiked(): Flow<List<Track>> = reactions.map { it.filterValues { r -> r == Reaction.LIKE }.keys.toList() }
    override fun observeReactions(): Flow<Map<Long, Reaction>> = reactions.map { it.mapKeys { (track, _) -> track.id } }
    override suspend fun setReaction(track: Track, reaction: Reaction?) {
        reactions.value = if (reaction == null) reactions.value - track else reactions.value + (track to reaction)
    }

    override fun observeHistory(): Flow<List<Track>> = history
    override fun observeStats(): Flow<ListeningStats> = history.map { ListeningStats(plays = it.size, tracks = it.size) }
    override suspend fun recordPlay(track: Track) {
        history.value = listOf(track) + (history.value - track)
    }

    override suspend fun clearHistory() {
        history.value = emptyList()
    }

    override fun observeFollowed(): Flow<List<Artist>> = followed
    override suspend fun setFollowed(artist: Artist, followed: Boolean) {
        this.followed.value = if (followed) this.followed.value + artist else this.followed.value - artist
    }

    override fun observeArtistTracks(name: String): Flow<List<Track>> = history.map { list -> list.filter { it.artistName == name } }
    override fun observeLyrics(trackId: Long): Flow<Lyrics?> = lyrics.map { it[trackId]?.toLyrics() }
    override suspend fun loadLyrics(track: Track, remoteId: String?) = Unit
    override suspend fun saveLyrics(trackId: Long, text: String) {
        lyrics.value += trackId to text
    }
}
