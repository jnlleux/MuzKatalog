package kz.student.muzkatalog.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kz.student.muzkatalog.data.local.entity.UserEntity
import org.junit.After
import org.junit.Assert.assertEquals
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
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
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
