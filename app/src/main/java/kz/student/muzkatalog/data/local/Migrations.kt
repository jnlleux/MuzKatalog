package kz.student.muzkatalog.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Аккаунттар мен офлайн музыка қосылды. Ескі плейлисттер мен рецензиялар сақталады. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_1_2_SQL.forEach(db::execSQL)
    }
}

internal val MIGRATION_1_2_SQL = listOf(
    """CREATE TABLE IF NOT EXISTS `users` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL,
        `email` TEXT NOT NULL, `passwordHash` TEXT NOT NULL, `salt` TEXT NOT NULL,
        `createdAt` INTEGER NOT NULL)""",
    "CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`)",

    // Ескі плейлисттер «иесіз» (userId = 0): бірінші тіркелген адамға беріледі (UserDao.register)
    "ALTER TABLE `playlists` ADD COLUMN `userId` INTEGER NOT NULL DEFAULT 0",
    "CREATE INDEX IF NOT EXISTS `index_playlists_userId` ON `playlists` (`userId`)",

    // reviews: SQLite-та негізгі кілтті өзгерту мүмкін емес, сондықтан кесте қайта жасалады
    """CREATE TABLE IF NOT EXISTS `reviews_new` (
        `userId` INTEGER NOT NULL, `albumId` INTEGER NOT NULL, `albumName` TEXT NOT NULL,
        `artistName` TEXT NOT NULL, `artworkUrl` TEXT, `rating` INTEGER NOT NULL,
        `text` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`userId`, `albumId`))""",
    """INSERT INTO `reviews_new` (userId, albumId, albumName, artistName, artworkUrl, rating, text, updatedAt)
        SELECT 0, albumId, albumName, artistName, artworkUrl, rating, text, updatedAt FROM `reviews`""",
    "DROP TABLE `reviews`",
    "ALTER TABLE `reviews_new` RENAME TO `reviews`",

    """CREATE TABLE IF NOT EXISTS `saved_tracks` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL,
        `remoteId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL,
        `artworkUrl` TEXT, `license` TEXT, `durationMs` INTEGER, `fileName` TEXT NOT NULL,
        `addedAt` INTEGER NOT NULL)""",
    """CREATE UNIQUE INDEX IF NOT EXISTS `index_saved_tracks_userId_remoteId`
        ON `saved_tracks` (`userId`, `remoteId`)"""
)

/** Алдын ала толтырылатын каталог қосылды. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_2_3_SQL.forEach(db::execSQL)
    }
}

internal val MIGRATION_2_3_SQL = listOf(
    """CREATE TABLE IF NOT EXISTS `catalog_tracks` (
        `trackId` INTEGER NOT NULL, `section` TEXT NOT NULL, `position` INTEGER NOT NULL,
        PRIMARY KEY(`trackId`))""",
    "CREATE INDEX IF NOT EXISTS `index_catalog_tracks_section` ON `catalog_tracks` (`section`)",
    """CREATE TABLE IF NOT EXISTS `catalog_seeds` (
        `artist` TEXT NOT NULL, `loadedAt` INTEGER NOT NULL, PRIMARY KEY(`artist`))"""
)

/** Каталогқа жүктеу сілтемесі мен лицензия қосылды. Каталог желіден қайта толады, сондықтан кестені жаңадан жасаймыз. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_3_4_SQL.forEach(db::execSQL)
    }
}

internal val MIGRATION_3_4_SQL = listOf(
    "DROP TABLE IF EXISTS `catalog_seeds`",
    "DROP TABLE IF EXISTS `catalog_tracks`",
    """CREATE TABLE IF NOT EXISTS `catalog_tracks` (
        `trackId` INTEGER NOT NULL, `section` TEXT NOT NULL, `position` INTEGER NOT NULL,
        `remoteId` TEXT, `downloadUrl` TEXT, `license` TEXT, PRIMARY KEY(`trackId`))""",
    "CREATE INDEX IF NOT EXISTS `index_catalog_tracks_section` ON `catalog_tracks` (`section`)",
    """CREATE TABLE IF NOT EXISTS `catalog_batches` (
        `batchKey` TEXT NOT NULL, `loadedAt` INTEGER NOT NULL, PRIMARY KEY(`batchKey`))"""
)

/** Ұнаған тректер, тарих, жазылымдар, ән мәтіні, тренд және орындаушылар. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_4_5_SQL.forEach(db::execSQL)
    }
}

internal val MIGRATION_4_5_SQL = listOf(
    """CREATE TABLE IF NOT EXISTS `track_reactions` (
        `userId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, `isLiked` INTEGER NOT NULL,
        `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`userId`, `trackId`))""",
    """CREATE TABLE IF NOT EXISTS `listen_history` (
        `userId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, `playCount` INTEGER NOT NULL,
        `lastPlayedAt` INTEGER NOT NULL, PRIMARY KEY(`userId`, `trackId`))""",
    """CREATE TABLE IF NOT EXISTS `followed_artists` (
        `userId` INTEGER NOT NULL, `artistName` TEXT NOT NULL, `imageUrl` TEXT,
        `followedAt` INTEGER NOT NULL, PRIMARY KEY(`userId`, `artistName`))""",
    "CREATE TABLE IF NOT EXISTS `lyrics` (`trackId` INTEGER NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`trackId`))",
    """CREATE TABLE IF NOT EXISTS `artists` (
        `name` TEXT NOT NULL, `imageUrl` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`name`))""",
    """CREATE TABLE IF NOT EXISTS `trending_tracks` (
        `trackId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `loadedAt` INTEGER NOT NULL,
        PRIMARY KEY(`trackId`))"""
)
