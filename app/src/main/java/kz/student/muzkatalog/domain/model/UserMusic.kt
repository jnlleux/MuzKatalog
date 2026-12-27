package kz.student.muzkatalog.domain.model

enum class Reaction { LIKE, DISLIKE }

data class Artist(val name: String, val imageUrl: String?)

/** Плеер баптауы. Автоойнату сақталады, жылдамдық қолданба ашылғанда 1x-ке қайтады. */
data class PlayerSettings(
    val speed: Float = 1f,
    val autoplay: Boolean = true,
    /** true – белгілі әндер YouTube-тан толық ойнайды; false – видео да, ондай әндер де көрінбейді. */
    val usesYoutube: Boolean = true,
    val repeatOne: Boolean = false,
    val shuffle: Boolean = false
) {
    companion object {
        val SPEEDS = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    }
}
