package kz.student.muzkatalog.ui.reviews

import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.Review

/** Ең жоғары баға (жұлдыз саны). */
const val RATING_MAX = 5

/** Пікір мәтінінің ең үлкен ұзындығы. */
const val REVIEW_TEXT_MAX = 500

/** Рецензияны сақтауға неге болмайды. */
enum class ReviewError { NO_RATING, TEXT_TOO_LONG }

/**
 * Рецензияны тексеру: баға (1..5) міндетті,
 * мәтін міндетті емес, бірақ 500 таңбадан аспауы керек.
 * Шеткі бос орындар есептелмейді (сақтағанда олар кесіледі).
 */
fun validateReview(rating: Int, text: String): ReviewError? = when {
    rating !in 1..RATING_MAX -> ReviewError.NO_RATING
    text.trim().length > REVIEW_TEXT_MAX -> ReviewError.TEXT_TOO_LONG
    else -> null
}

/** Кэште альбом жоқ болса, рецензияда сақталған атауы мен мұқабасы жетеді. */
fun Review.toAlbum() = Album(
    id = albumId,
    name = albumName,
    artistName = artistName,
    artworkUrl = artworkUrl,
    releaseYear = null,
    genre = null,
    trackCount = null
)
