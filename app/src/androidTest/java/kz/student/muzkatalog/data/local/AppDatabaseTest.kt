package kz.student.muzkatalog.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.local.entity.AlbumEntity
import kz.student.muzkatalog.data.local.entity.CatalogBatchEntity
import kz.student.muzkatalog.data.local.entity.CatalogTrackEntity
import kz.student.muzkatalog.data.local.entity.FollowedArtistEntity
import kz.student.muzkatalog.data.local.entity.PlaylistEntity
import kz.student.muzkatalog.data.local.entity.PlaylistTrackEntity
import kz.student.muzkatalog.data.local.entity.ReviewEntity
import kz.student.muzkatalog.data.local.entity.SavedTrackEntity
import kz.student.muzkatalog.data.local.entity.SearchResultEntity
import kz.student.muzkatalog.data.local.entity.TrackEntity
import kz.student.muzkatalog.data.local.entity.TrackReactionEntity
import kz.student.muzkatalog.domain.model.CatalogSection
import kz.student.muzkatalog.domain.model.SearchType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val USER = 1L

/**
 * Нағыз SQLite-та тексереміз (эмулятор керек). База жадта жасалады,
 * сондықтан телефондағы деректерге тимейді.
 */
@RunWith(AndroidJUnit4::class)
class AppDatabaseTest {

    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    private fun track(id: Long, cachedAt: Long = 0) = TrackEntity(
        trackId = id, name = "Ән $id", artistName = "Орындаушы", albumId = 10L, albumName = "Альбом",
        artworkUrl = null, previewUrl = null, durationMs = 180_000L, trackNumber = id.toInt(), cachedAt = cachedAt
    )

    private fun album(id: Long, cachedAt: Long = 0) = AlbumEntity(
        albumId = id, name = "Альбом $id", artistName = "Орындаушы", artworkUrl = null,
        releaseYear = 2020, genre = "Pop", trackCount = 1, cachedAt = cachedAt
    )

    private fun review(albumId: Long, rating: Int, userId: Long = USER) = ReviewEntity(
        userId = userId, albumId = albumId, albumName = "Альбом $albumId", artistName = "Орындаушы",
        artworkUrl = null, rating = rating, text = "", updatedAt = 1L
    )

    @Test
    fun searchResultsKeepApiOrder() = runTest {
        val rows = listOf(2L, 1L).mapIndexed { index, id ->
            SearchResultEntity("dimash", SearchType.TRACK, id, index, cachedAt = 1L)
        }
        db.musicDao().saveTrackSearch("dimash", listOf(track(1), track(2)), rows)

        assertEquals(listOf(2L, 1L), db.musicDao().observeTracksForQuery("dimash").first().map { it.trackId })
    }

    @Test
    fun deletingPlaylistDeletesItsRows() = runTest {
        val dao = db.playlistDao()
        db.userDao().register(testUser("playlist-owner@mail.test"))
        db.musicDao().insertTracks(listOf(track(1)))
        val id = dao.insertPlaylist(PlaylistEntity(userId = USER, name = "Сүйікті", createdAt = 1L))
        dao.addTrack(PlaylistTrackEntity(id, 1L, addedAt = 1L))
        assertEquals(1, dao.observePlaylists(USER).first().single().trackCount)

        dao.deletePlaylist(id)

        // CASCADE: байланыс жолдары да өшті
        assertTrue(dao.observePlaylistIdsWithTrack(USER, 1L).first().isEmpty())
    }

    @Test
    fun sameTrackIsAddedOnlyOnce() = runTest {
        val dao = db.playlistDao()
        db.userDao().register(testUser("unique-playlist@mail.test"))
        db.musicDao().insertTracks(listOf(track(1)))
        val id = dao.insertPlaylist(PlaylistEntity(userId = USER, name = "Сүйікті", createdAt = 1L))

        dao.addTrack(PlaylistTrackEntity(id, 1L, addedAt = 1L))
        dao.addTrack(PlaylistTrackEntity(id, 1L, addedAt = 2L))

        assertEquals(1, dao.observePlaylistTracks(id).first().size)
    }

    @Test
    fun refreshingTrackMetadataDoesNotCascadeDeleteUserData() = runTest {
        db.userDao().register(testUser("refresh-owner@mail.test"))
        val playlistId = db.playlistDao().insertPlaylist(
            PlaylistEntity(userId = USER, name = "Сүйікті", createdAt = 1L)
        )
        db.musicDao().insertTracks(listOf(track(1, cachedAt = 1L)))
        db.playlistDao().addTrack(PlaylistTrackEntity(playlistId, 1L, addedAt = 1L))
        db.userMusicDao().saveReaction(TrackReactionEntity(USER, 1L, isLiked = true, updatedAt = 1L))
        db.userMusicDao().recordPlay(USER, track(1), time = 1L)

        // Search refresh and catalog refresh both update the same track row.
        db.musicDao().insertTracks(listOf(track(1, cachedAt = 2L).copy(name = "Жаңартылған атау")))
        db.catalogDao().saveBatch(
            CatalogBatchEntity("refresh-test", 3L),
            listOf(track(1, cachedAt = 3L).copy(name = "Каталогтағы жаңа атау")),
            emptyList()
        )

        assertEquals("Каталогтағы жаңа атау", db.musicDao().getTrack(1L)?.name)
        assertEquals(1, db.playlistDao().observePlaylistTracks(playlistId).first().size)
        assertEquals(true, db.userMusicDao().observeReactions(USER).first().single().isLiked)
        assertEquals(listOf(1L), db.userMusicDao().observeHistory(USER).first().map { it.trackId })
    }

    @Test
    fun sameRemoteTrackCanOnlyBeSavedOncePerUser() = runTest {
        val userId = db.userDao().register(testUser("unique-download@mail.test"))
        val first = savedTrack(userId, "first-file").copy(remoteId = "jamendo:42")
        val duplicate = savedTrack(userId, "second-file").copy(remoteId = "jamendo:42")

        assertTrue(db.savedTrackDao().insert(first) > 0)
        assertEquals(-1L, db.savedTrackDao().insert(duplicate))
        assertEquals(1, db.savedTrackDao().observeAll(userId).first().size)
    }

    @Test
    fun secondReviewReplacesFirst() = runTest {
        db.userDao().register(testUser("review-owner@mail.test"))
        db.reviewDao().saveReview(review(albumId = 10L, rating = 2))
        db.reviewDao().saveReview(review(albumId = 10L, rating = 5))

        assertEquals(5, db.reviewDao().observeReviews(USER).first().single().rating)
    }

    @Test
    fun cleanupKeepsFreshAndUserData() = runTest {
        db.userDao().register(testUser("cleanup-owner@mail.test"))
        val music = db.musicDao()
        // 1 – ескі, 2 – ескі, бірақ плейлистте, 3 – жаңа, 4 – ескі, бірақ каталогта
        music.insertTracks(listOf(track(1, 10), track(2, 10), track(3, 200)))
        db.catalogDao().saveBatch(
            CatalogBatchEntity("itunes:a", 10),
            listOf(track(4, 10)),
            listOf(CatalogTrackEntity(4, CatalogSection.POP, 0))
        )
        // 10 – ескі, 20 – ескі, бірақ рецензиясы бар, 30 – жаңа
        music.insertAlbums(listOf(album(10, 10), album(20, 10), album(30, 200)))
        val playlistId = db.playlistDao().insertPlaylist(PlaylistEntity(userId = USER, name = "Сүйікті", createdAt = 1L))
        db.playlistDao().addTrack(PlaylistTrackEntity(playlistId, 2L, addedAt = 1L))
        db.reviewDao().saveReview(review(albumId = 20L, rating = 4))

        val deleted = music.deleteOldCache(before = 100)

        assertEquals(2, deleted)
        assertNull(music.getTrack(1))
        assertNotNull(music.getTrack(2))
        assertNotNull(music.getTrack(3))
        assertEquals(4L, db.catalogDao().observeSection(CatalogSection.POP).first().single().trackId)
        assertNull(music.observeAlbum(10).first())
        assertNotNull(music.observeAlbum(20).first())
        assertNotNull(music.observeAlbum(30).first())
    }

    @Test
    fun usersSeeOnlyTheirOwnData() = runTest {
        val first = db.userDao().register(testUser("a@mail.test"))
        val second = db.userDao().register(testUser("b@mail.test"))
        db.playlistDao().insertPlaylist(PlaylistEntity(userId = first, name = "Менікі", createdAt = 1L))
        db.reviewDao().saveReview(review(albumId = 10L, rating = 5, userId = first))
        db.reviewDao().saveReview(review(albumId = 10L, rating = 1, userId = second))

        assertTrue(db.playlistDao().observePlaylists(second).first().isEmpty())
        assertEquals(5, db.reviewDao().observeReview(first, 10L).first()?.rating)

        db.userDao().deleteUserWithData(first)
        assertTrue(db.playlistDao().observePlaylists(first).first().isEmpty())
        assertEquals(1, db.reviewDao().observeReview(second, 10L).first()?.rating)
    }

    @Test
    fun sameEmailIsRejected() = runTest {
        db.userDao().register(testUser("a@mail.test"))
        assertEquals(-1L, db.userDao().register(testUser("a@mail.test")))
    }

    @Test
    fun historyAndLikesBelongToUser() = runTest {
        db.userDao().register(testUser("music-owner@mail.test"))
        val dao = db.userMusicDao()
        dao.recordPlay(USER, track(1), time = 1)
        dao.recordPlay(USER, track(2), time = 2)
        dao.recordPlay(USER, track(1), time = 3)
        dao.saveReaction(TrackReactionEntity(USER, 2, isLiked = true, updatedAt = 1))
        dao.saveReaction(TrackReactionEntity(USER, 1, isLiked = false, updatedAt = 1))

        assertEquals(listOf(1L, 2L), dao.observeHistory(USER).first().map { it.trackId })
        assertEquals(listOf(2L), dao.observeLiked(USER).first().map { it.trackId })
        assertTrue(dao.observeHistory(USER + 1).first().isEmpty())
        // Тарихтағы трек кэш тазаланғанда қалады
        db.musicDao().deleteOldCache(before = 100)
        assertEquals(2, dao.observeHistory(USER).first().size)
    }

    @Test
    fun deletingUserCascadesEveryOwnedRowAndKeepsOtherUsersRows() = runTest {
        val users = db.userDao()
        val first = users.register(testUser("first@mail.test"))
        val second = users.register(testUser("second@mail.test"))
        db.musicDao().insertTracks(listOf(track(1)))

        val firstPlaylist = db.playlistDao().insertPlaylist(
            PlaylistEntity(userId = first, name = "Бірінші", createdAt = 1L)
        )
        val secondPlaylist = db.playlistDao().insertPlaylist(
            PlaylistEntity(userId = second, name = "Екінші", createdAt = 2L)
        )
        db.playlistDao().addTrack(PlaylistTrackEntity(firstPlaylist, 1L, 1L))
        db.playlistDao().addTrack(PlaylistTrackEntity(secondPlaylist, 1L, 2L))
        db.reviewDao().saveReview(review(albumId = 10L, rating = 5, userId = first))
        db.reviewDao().saveReview(review(albumId = 10L, rating = 3, userId = second))
        db.savedTrackDao().insert(savedTrack(first, "first-file"))
        db.savedTrackDao().insert(savedTrack(second, "second-file"))
        db.savedTrackDao().insert(savedTrack(first, "shared-file"))
        db.savedTrackDao().insert(savedTrack(second, "shared-file"))

        val music = db.userMusicDao()
        music.saveReaction(TrackReactionEntity(first, 1L, true, 1L))
        music.saveReaction(TrackReactionEntity(second, 1L, true, 2L))
        music.recordPlay(first, track(1), 1L)
        music.recordPlay(second, track(1), 2L)
        music.follow(FollowedArtistEntity(first, "Бірінші орындаушы", null, 1L))
        music.follow(FollowedArtistEntity(second, "Екінші орындаушы", null, 2L))

        users.deleteUserWithData(first)

        assertNull(users.findById(first))
        assertTrue(db.playlistDao().observePlaylists(first).first().isEmpty())
        assertTrue(db.playlistDao().observePlaylistTracks(firstPlaylist).first().isEmpty())
        assertTrue(db.reviewDao().observeReviews(first).first().isEmpty())
        assertTrue(db.savedTrackDao().observeAll(first).first().isEmpty())
        assertTrue(music.observeReactions(first).first().isEmpty())
        assertTrue(music.observeHistory(first).first().isEmpty())
        assertTrue(music.observeFollowed(first).first().isEmpty())

        assertEquals("Екінші", db.playlistDao().observePlaylists(second).first().single().name)
        assertEquals(3, db.reviewDao().observeReview(second, 10L).first()?.rating)
        assertEquals(
            setOf("second-file", "shared-file"),
            db.savedTrackDao().observeAll(second).first().map { it.fileName }.toSet()
        )
        assertEquals(listOf("first-file"), users.pendingFileDeletions().map { it.fileName })
        assertTrue(db.savedTrackDao().observeAll(second).first().any { it.fileName == "shared-file" })
        assertEquals(1, music.observeHistory(second).first().size)
        assertEquals("Екінші орындаушы", music.observeFollowed(second).first().single().artistName)
    }

    private fun savedTrack(userId: Long, fileName: String) = SavedTrackEntity(
        userId = userId,
        remoteId = "jamendo:$fileName",
        title = "Жүктелген ән",
        artist = "Орындаушы",
        artworkUrl = null,
        license = null,
        durationMs = 100_000L,
        fileName = fileName,
        addedAt = 1L
    )
}
