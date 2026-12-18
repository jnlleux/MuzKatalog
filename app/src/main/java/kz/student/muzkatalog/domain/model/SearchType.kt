package kz.student.muzkatalog.domain.model

/**
 * Іздеу қойындысы. apiEntity – iTunes-тің entity параметріне кететін мән.
 */
enum class SearchType(val apiEntity: String) {
    TRACK("song"),
    ALBUM("album")
}
