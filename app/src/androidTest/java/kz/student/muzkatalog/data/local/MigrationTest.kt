package kz.student.muzkatalog.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.local.entity.UserEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 1-нұсқадағы базаны қолмен жасап, жаңа қолданбамен ашамыз.
 * Кестелер Entity-лерге сай келмесе, Room ашқан кезде қате лақтырады.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "migration-test.db"
    private val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AppDatabase::class.java)

    @Before
    @After
    fun deleteDatabase() {
        context.deleteDatabase(name)
    }

    @Test
    fun oldPlaylistsAndReviewsGoToFirstUser() = runTest {
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { db ->
            VERSION_1.forEach(db::execSQL)
            db.execSQL("INSERT INTO playlists (id, name, createdAt) VALUES (1, 'Сүйікті', 1)")
            db.execSQL("INSERT INTO reviews VALUES (10, 'Альбом', 'Орындаушы', NULL, 5, 'Керемет', 1)")
            db.version = 1
        }

        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8
            )
            .build()
        try {
            val user = UserEntity(name = "Аты", email = "a@mail.kz", passwordHash = "h", salt = "s", createdAt = 1L)
            val first = db.userDao().register(user)
            val second = db.userDao().register(user.copy(email = "b@mail.kz"))

            assertEquals("Сүйікті", db.playlistDao().observePlaylists(first).first().single().name)
            assertEquals("Керемет", db.reviewDao().observeReview(first, 10L).first()?.text)
            assertTrue(db.playlistDao().observePlaylists(second).first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun versionFiveDataMigratesWithForeignKeysAndLegacyDataIsClaimable() = runTest {
        helper.createDatabase(name, 5).use { db ->
            db.execSQL("INSERT INTO users (id, name, email, passwordHash, salt, createdAt) VALUES (7, 'User', 'user@mail.test', 'hash', 'salt', 1)")
            db.execSQL("INSERT INTO tracks (trackId, name, artistName, cachedAt) VALUES (101, 'Ән', 'Орындаушы', 1), (102, 'Ескі ән', 'Орындаушы', 1)")
            db.execSQL("INSERT INTO playlists (id, userId, name, createdAt) VALUES (1, 7, 'Менің плейлистім', 1), (2, 0, 'Ескі плейлист', 2), (3, 99, 'Иесі жоқ жарамсыз', 3)")
            db.execSQL("INSERT INTO playlist_tracks (playlistId, trackId, addedAt) VALUES (1, 101, 1), (2, 102, 2), (3, 101, 3)")
            db.execSQL("INSERT INTO reviews (userId, albumId, albumName, artistName, artworkUrl, rating, text, updatedAt) VALUES (7, 10, 'Альбом', 'Орындаушы', NULL, 5, 'Сақталды', 1), (0, 20, 'Ескі альбом', 'Орындаушы', NULL, 4, 'Иесіз', 2), (99, 30, 'Жарамсыз', 'Орындаушы', NULL, 3, 'Ескі иесі жоқ', 3)")
            db.execSQL("INSERT INTO saved_tracks (id, userId, remoteId, title, artist, fileName, addedAt) VALUES (1, 7, 'remote:1', 'Жүктелген', 'Орындаушы', 'valid-file', 1), (2, 99, 'remote:2', 'Жарамсыз', 'Орындаушы', 'orphan-file', 2)")
            db.execSQL("INSERT INTO track_reactions (userId, trackId, isLiked, updatedAt) VALUES (7, 101, 1, 1), (99, 102, 1, 2), (7, 999, 1, 3)")
            db.execSQL("INSERT INTO listen_history (userId, trackId, playCount, lastPlayedAt) VALUES (7, 101, 4, 1), (99, 102, 2, 2), (7, 999, 1, 3)")
            db.execSQL("INSERT INTO followed_artists (userId, artistName, imageUrl, followedAt) VALUES (7, 'Орындаушы', NULL, 1), (99, 'Ескі орындаушы', NULL, 2)")
        }

        helper.runMigrationsAndValidate(name, 8, true, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8).close()
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name).build()
        try {
            assertEquals("Менің плейлистім", db.playlistDao().observePlaylists(7L).first().single().name)
            assertEquals("Сақталды", db.reviewDao().observeReview(7L, 10L).first()?.text)
            assertEquals("valid-file", db.savedTrackDao().observeAll(7L).first().single().fileName)
            assertNull(db.userDao().findById(7L)?.remoteUserId)
            assertEquals(listOf(101L), db.userMusicDao().observeHistory(7L).first().map { it.trackId })
            assertEquals(listOf("Орындаушы"), db.userMusicDao().observeFollowed(7L).first().map { it.artistName })

            val firstNewUser = db.userDao().register(
                UserEntity(name = "Legacy owner", email = "legacy@mail.test", passwordHash = "test", salt = "test", createdAt = 3L)
            )
            assertEquals("Ескі плейлист", db.playlistDao().observePlaylists(firstNewUser).first().single().name)
            assertEquals("Иесіз", db.reviewDao().observeReview(firstNewUser, 20L).first()?.text)
            assertNull(db.reviewDao().observeReview(firstNewUser, 30L).first())
            assertEquals(0, db.savedTrackDao().observeAll(firstNewUser).first().size)
            assertTrue(db.userMusicDao().observeReactions(firstNewUser).first().isEmpty())
        } finally {
            db.close()
        }
    }

    private companion object {
        val VERSION_1 = listOf(
            "CREATE TABLE tracks (trackId INTEGER NOT NULL, name TEXT NOT NULL, artistName TEXT NOT NULL, " +
                "albumId INTEGER, albumName TEXT, artworkUrl TEXT, previewUrl TEXT, durationMs INTEGER, " +
                "trackNumber INTEGER, cachedAt INTEGER NOT NULL, PRIMARY KEY(trackId))",
            "CREATE TABLE albums (albumId INTEGER NOT NULL, name TEXT NOT NULL, artistName TEXT NOT NULL, " +
                "artworkUrl TEXT, releaseYear INTEGER, genre TEXT, trackCount INTEGER, " +
                "cachedAt INTEGER NOT NULL, PRIMARY KEY(albumId))",
            "CREATE TABLE search_results (query TEXT NOT NULL, type TEXT NOT NULL, itemId INTEGER NOT NULL, " +
                "position INTEGER NOT NULL, cachedAt INTEGER NOT NULL, PRIMARY KEY(query, type, itemId))",
            "CREATE TABLE playlists (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, " +
                "createdAt INTEGER NOT NULL)",
            "CREATE TABLE playlist_tracks (playlistId INTEGER NOT NULL, trackId INTEGER NOT NULL, " +
                "addedAt INTEGER NOT NULL, PRIMARY KEY(playlistId, trackId), " +
                "FOREIGN KEY(playlistId) REFERENCES playlists(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
            "CREATE INDEX index_playlist_tracks_trackId ON playlist_tracks (trackId)",
            "CREATE TABLE reviews (albumId INTEGER NOT NULL, albumName TEXT NOT NULL, artistName TEXT NOT NULL, " +
                "artworkUrl TEXT, rating INTEGER NOT NULL, text TEXT NOT NULL, updatedAt INTEGER NOT NULL, " +
                "PRIMARY KEY(albumId))"
        )
    }
}
