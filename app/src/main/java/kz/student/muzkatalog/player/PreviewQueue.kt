package kz.student.muzkatalog.player

import kz.student.muzkatalog.domain.model.Track
import kotlin.random.Random

/** Бастапқы рет бөлек сақталады. Кезек тек режим өзгергенде қайта құрылады. */
internal class PreviewQueue(private val random: Random = Random.Default) {
    private var original = emptyList<Track>()
    private var order = emptyList<Track>()
    private var shuffled = false

    fun select(current: Track, source: List<Track>, shuffle: Boolean) {
        val tracks = source.distinctBy { it.id }
        original = if (tracks.any { it.id == current.id }) tracks else listOf(current) + tracks
        shuffled = false
        order = original
        setShuffle(current, shuffle)
    }

    fun setShuffle(current: Track, enabled: Boolean) {
        if (enabled == shuffled) return
        shuffled = enabled
        order = if (enabled) {
            listOf(current) + original.filterNot { it.id == current.id }.shuffled(random)
        } else original
    }

    fun append(tracks: List<Track>) {
        // Толқын бұрын тыңдалған әндерді жаңа айналымда қайта бере алады.
        val added = tracks.distinctBy { it.id }
        val moved = added.mapTo(mutableSetOf()) { it.id }
        original = original.filterNot { it.id in moved } + added
        order = if (shuffled) order.filterNot { it.id in moved } + added.shuffled(random) else original
    }

    fun neighbour(track: Track, step: Int): Track? {
        val index = order.indexOfFirst { it.id == track.id }
        return if (index < 0) null else order.getOrNull(index + step)
    }

    fun upcoming(track: Track, limit: Int): List<Track> {
        val index = order.indexOfFirst { it.id == track.id }
        return if (index < 0) emptyList() else order.drop(index + 1).take(limit)
    }
}
