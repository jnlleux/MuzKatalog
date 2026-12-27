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

/** Пайдаланушы деректеріне FK/CASCADE қосылады; ескі иесіз плейлист пен рецензия сақталады. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        MIGRATION_5_6_SQL.forEach(db::execSQL)
    }
}

internal val MIGRATION_5_6_SQL = listOf(
    // playlist_tracks-ті уақытша көшіреміз, себебі playlists кестесі қайта құрылады.
    "CREATE TEMP TABLE `playlist_tracks_v5` AS SELECT `playlistId`, `trackId`, `addedAt` FROM `playlist_tracks`",
    "DROP TABLE `playlist_tracks`",
    """CREATE TABLE `playlists_new` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER,
        `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL,
        FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
    )""",
    """INSERT INTO `playlists_new` (`id`, `userId`, `name`, `createdAt`)
        SELECT p.`id`, CASE WHEN p.`userId` = 0 THEN NULL ELSE p.`userId` END, p.`name`, p.`createdAt`
        FROM `playlists` p
        WHERE p.`userId` = 0 OR EXISTS (SELECT 1 FROM `users` u WHERE u.`id` = p.`userId`)""",
    "DROP TABLE `playlists`",
    "ALTER TABLE `playlists_new` RENAME TO `playlists`",
    "CREATE INDEX `index_playlists_userId` ON `playlists` (`userId`)",
    """CREATE TABLE `playlist_tracks` (
        `playlistId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL,
        PRIMARY KEY(`playlistId`, `trackId`),
        FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
        FOREIGN KEY(`trackId`) REFERENCES `tracks`(`trackId`) ON UPDATE NO ACTION ON DELETE CASCADE
    )""",
    """INSERT INTO `playlist_tracks` (`playlistId`, `trackId`, `addedAt`)
        SELECT p.`playlistId`, p.`trackId`, p.`addedAt` FROM `playlist_tracks_v5` p
        INNER JOIN `playlists` l ON l.`id` = p.`playlistId`
        INNER JOIN `tracks` t ON t.`trackId` = p.`trackId`""",
    "CREATE INDEX `index_playlist_tracks_trackId` ON `playlist_tracks` (`trackId`)",
    "DROP TABLE `playlist_tracks_v5`",

    """CREATE TABLE `reviews_new` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER, `albumId` INTEGER NOT NULL,
        `albumName` TEXT NOT NULL, `artistName` TEXT NOT NULL, `artworkUrl` TEXT,
        `rating` INTEGER NOT NULL, `text` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL,
        FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
    )""",
    """INSERT INTO `reviews_new` (`userId`, `albumId`, `albumName`, `artistName`, `artworkUrl`, `rating`, `text`, `updatedAt`)
        SELECT CASE WHEN r.`userId` = 0 THEN NULL ELSE r.`userId` END, r.`albumId`, r.`albumName`,
            r.`artistName`, r.`artworkUrl`, r.`rating`, r.`text`, r.`updatedAt`
        FROM `reviews` r
        WHERE r.`userId` = 0 OR EXISTS (SELECT 1 FROM `users` u WHERE u.`id` = r.`userId`)""",
    "DROP TABLE `reviews`",
    "ALTER TABLE `reviews_new` RENAME TO `reviews`",
    "CREATE UNIQUE INDEX `index_reviews_userId_albumId` ON `reviews` (`userId`, `albumId`)",

    """CREATE TABLE `saved_tracks_new` (
        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `remoteId` TEXT NOT NULL,
        `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `artworkUrl` TEXT, `license` TEXT,
        `durationMs` INTEGER, `fileName` TEXT NOT NULL, `addedAt` INTEGER NOT NULL,
        FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
    )""",
    """INSERT INTO `saved_tracks_new` (`id`, `userId`, `remoteId`, `title`, `artist`, `artworkUrl`, `license`, `durationMs`, `fileName`, `addedAt`)
        SELECT s.`id`, s.`userId`, s.`remoteId`, s.`title`, s.`artist`, s.`artworkUrl`, s.`license`, s.`durationMs`, s.`fileName`, s.`addedAt`
        FROM `saved_tracks` s INNER JOIN `users` u ON u.`id` = s.`userId`""",
    "DROP TABLE `saved_tracks`",
    "ALTER TABLE `saved_tracks_new` RENAME TO `saved_tracks`",
    "CREATE UNIQUE INDEX `index_saved_tracks_userId_remoteId` ON `saved_tracks` (`userId`, `remoteId`)",

    """CREATE TABLE `track_reactions_new` (
        `userId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, `isLiked` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
        PRIMARY KEY(`userId`, `trackId`),
        FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
        FOREIGN KEY(`trackId`) REFERENCES `tracks`(`trackId`) ON UPDATE NO ACTION ON DELETE CASCADE
    )""",
    """INSERT INTO `track_reactions_new` (`userId`, `trackId`, `isLiked`, `updatedAt`)
        SELECT r.`userId`, r.`trackId`, r.`isLiked`, r.`updatedAt` FROM `track_reactions` r
        INNER JOIN `users` u ON u.`id` = r.`userId` INNER JOIN `tracks` t ON t.`trackId` = r.`trackId`""",
    "DROP TABLE `track_reactions`",
    "ALTER TABLE `track_reactions_new` RENAME TO `track_reactions`",
    "CREATE INDEX `index_track_reactions_trackId` ON `track_reactions` (`trackId`)",

    """CREATE TABLE `listen_history_new` (
        `userId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, `playCount` INTEGER NOT NULL, `lastPlayedAt` INTEGER NOT NULL,
        PRIMARY KEY(`userId`, `trackId`),
        FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
        FOREIGN KEY(`trackId`) REFERENCES `tracks`(`trackId`) ON UPDATE NO ACTION ON DELETE CASCADE
    )""",
    """INSERT INTO `listen_history_new` (`userId`, `trackId`, `playCount`, `lastPlayedAt`)
        SELECT h.`userId`, h.`trackId`, h.`playCount`, h.`lastPlayedAt` FROM `listen_history` h
        INNER JOIN `users` u ON u.`id` = h.`userId` INNER JOIN `tracks` t ON t.`trackId` = h.`trackId`""",
    "DROP TABLE `listen_history`",
    "ALTER TABLE `listen_history_new` RENAME TO `listen_history`",
    "CREATE INDEX `index_listen_history_trackId` ON `listen_history` (`trackId`)",

    """CREATE TABLE `followed_artists_new` (
        `userId` INTEGER NOT NULL, `artistName` TEXT NOT NULL, `imageUrl` TEXT, `followedAt` INTEGER NOT NULL,
        PRIMARY KEY(`userId`, `artistName`),
        FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
    )""",
    """INSERT INTO `followed_artists_new` (`userId`, `artistName`, `imageUrl`, `followedAt`)
        SELECT f.`userId`, f.`artistName`, f.`imageUrl`, f.`followedAt` FROM `followed_artists` f
        INNER JOIN `users` u ON u.`id` = f.`userId`""",
    "DROP TABLE `followed_artists`",
    "ALTER TABLE `followed_artists_new` RENAME TO `followed_artists`"
)

/** Аккаунт өшкеннен кейін файл тазалауды қайта іске қосуға мүмкіндік беретін тұрақты кезек. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS `pending_file_deletions` (
                `fileName` TEXT NOT NULL, `enqueuedAt` INTEGER NOT NULL,
                PRIMARY KEY(`fileName`)
            )"""
        )
    }
}

/** Supabase UUID-і жергілікті Room id-ден бөлек, тұрақты сәйкестік ретінде сақталады. */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `users` ADD COLUMN `remoteUserId` TEXT")
        db.execSQL("CREATE UNIQUE INDEX `index_users_remoteUserId` ON `users` (`remoteUserId`)")
        db.execSQL("CREATE INDEX `index_saved_tracks_userId_addedAt` ON `saved_tracks` (`userId`, `addedAt`)")
    }
}
