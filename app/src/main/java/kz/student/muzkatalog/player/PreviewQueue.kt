package kz.student.muzkatalog.player

import kz.student.muzkatalog.domain.model.Track

/** Таңдалған сәттегі тізім. Превьюі жоқ тректер өткізілмейді. */
internal class PreviewQueue private constructor(
    private val tracks: List<Track>,
    private val index: Int,
    private val original: List<Track>? = null
) {
    val current get() = tracks[index]
    val hasPrevious get() = index > 0
    val hasNext get() = index < tracks.lastIndex
    fun previous() = if (hasPrevious) PreviewQueue(tracks, index - 1, original) else null
    fun next() = if (hasNext) PreviewQueue(tracks, index + 1, original) else null

    /** Қолмен ауыстыруға қайталау режимі әсер етпейді. */
    fun afterCompletion(repeatOne: Boolean): PreviewQueue? = if (repeatOne) this else next()

    val shuffled get() = original != null

    fun toggleShuffle(random: kotlin.random.Random = kotlin.random.Random.Default): PreviewQueue {
        if (tracks.size < 2) return this
        if (original != null) {
            return PreviewQueue(original, original.indexOfFirst { it.id == current.id })
        }
        val rest = tracks.filterNot { it.id == current.id }.shuffled(random)
        return PreviewQueue(listOf(current) + rest, 0, tracks)
    }

    companion object {
        fun select(track: Track, source: List<Track>): PreviewQueue? {
            if (track.previewUrl.isNullOrBlank()) return null
            val playable = source.filterNot { it.previewUrl.isNullOrBlank() }.distinctBy { it.id }
            val index = playable.indexOfFirst { it.id == track.id }
            return if (index < 0) PreviewQueue(listOf(track), 0) else PreviewQueue(playable, index)
        }
    }
}
