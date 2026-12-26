package kz.student.muzkatalog.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kz.student.muzkatalog.data.auth.SessionStore
import kz.student.muzkatalog.data.auth.forCurrentUser
import kz.student.muzkatalog.data.auth.requireUserId
import kz.student.muzkatalog.data.local.dao.ReviewDao
import kz.student.muzkatalog.data.local.entity.ReviewEntity
import kz.student.muzkatalog.data.mapper.toReview
import kz.student.muzkatalog.domain.model.Album
import kz.student.muzkatalog.domain.model.Review

interface ReviewRepository {
    fun observeReviews(): Flow<List<Review>>
    fun observeReview(albumId: Long): Flow<Review?>
    suspend fun saveReview(album: Album, rating: Int, text: String)
    suspend fun deleteReview(albumId: Long)
}

class ReviewRepositoryImpl(
    private val dao: ReviewDao,
    private val session: SessionStore,
    private val now: () -> Long = System::currentTimeMillis
) : ReviewRepository {

    override fun observeReviews(): Flow<List<Review>> =
        session.forCurrentUser(emptyList()) { userId ->
            dao.observeReviews(userId).map { list -> list.map { it.toReview() } }
        }

    override fun observeReview(albumId: Long): Flow<Review?> =
        session.forCurrentUser<Review?>(empty = null) { userId ->
            dao.observeReview(userId, albumId).map { it?.toReview() }
        }

    override suspend fun saveReview(album: Album, rating: Int, text: String) {
        // Баға әрқашан 1..5 аралығында болсын
        require(rating in 1..5) { "rating must be 1..5" }
        dao.saveReview(
            ReviewEntity(
                userId = session.requireUserId(),
                albumId = album.id,
                albumName = album.name,
                artistName = album.artistName,
                artworkUrl = album.artworkUrl,
                rating = rating,
                text = text.trim(),
                updatedAt = now()
            )
        )
    }

    override suspend fun deleteReview(albumId: Long) =
        dao.deleteReview(session.requireUserId(), albumId)
}
