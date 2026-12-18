package kz.student.muzkatalog.testutil

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.repository.ReviewRepository
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.Review

/** Room-сыз рецензия репозиторийі: бәрі жадта. Уақытты тест өзі береді. */
class FakeReviewRepository(private val now: () -> Long = { 1_000L }) : ReviewRepository {

    private val reviews = MutableStateFlow<Map<Long, Review>>(emptyMap())

    /** Тест алдында рецензияны дайындап қою үшін. */
    fun put(review: Review) {
        reviews.value = reviews.value + (review.albumId to review)
    }

    fun get(albumId: Long): Review? = reviews.value[albumId]

    override fun observeReviews(): Flow<List<Review>> =
        reviews.map { all -> all.values.sortedByDescending { it.updatedAt } }

    override fun observeReview(albumId: Long): Flow<Review?> = reviews.map { it[albumId] }

    // Нағыз репозиторийдегідей: мәтін кесіледі, баға 1..5
    override suspend fun saveReview(album: Album, rating: Int, text: String) {
        require(rating in 1..5)
        put(Review(album.id, album.name, album.artistName, album.artworkUrl, rating, text.trim(), now()))
    }

    override suspend fun deleteReview(albumId: Long) {
        reviews.value = reviews.value - albumId
    }
}

fun testReview(albumId: Long, rating: Int = 4, text: String = "Жақсы альбом", updatedAt: Long = 1L) =
    Review(albumId, "Альбом $albumId", "Орындаушы", null, rating, text, updatedAt)
