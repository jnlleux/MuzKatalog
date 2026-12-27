-- MuzKatalog Room schema v6 mirror; no user records or credentials.
PRAGMA foreign_keys = ON;

-- tracks
CREATE TABLE IF NOT EXISTS `tracks` (`trackId` INTEGER NOT NULL, `name` TEXT NOT NULL, `artistName` TEXT NOT NULL, `albumId` INTEGER, `albumName` TEXT, `artworkUrl` TEXT, `previewUrl` TEXT, `durationMs` INTEGER, `trackNumber` INTEGER, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`trackId`));

-- albums
CREATE TABLE IF NOT EXISTS `albums` (`albumId` INTEGER NOT NULL, `name` TEXT NOT NULL, `artistName` TEXT NOT NULL, `artworkUrl` TEXT, `releaseYear` INTEGER, `genre` TEXT, `trackCount` INTEGER, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`albumId`));

-- search_results
CREATE TABLE IF NOT EXISTS `search_results` (`query` TEXT NOT NULL, `type` TEXT NOT NULL, `itemId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `cachedAt` INTEGER NOT NULL, PRIMARY KEY(`query`, `type`, `itemId`));

-- playlists
CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER, `name` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_playlists_userId` ON `playlists` (`userId`);

-- playlist_tracks
CREATE TABLE IF NOT EXISTS `playlist_tracks` (`playlistId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`playlistId`, `trackId`), FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`trackId`) REFERENCES `tracks`(`trackId`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_playlist_tracks_trackId` ON `playlist_tracks` (`trackId`);

-- reviews
CREATE TABLE IF NOT EXISTS `reviews` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER, `albumId` INTEGER NOT NULL, `albumName` TEXT NOT NULL, `artistName` TEXT NOT NULL, `artworkUrl` TEXT, `rating` INTEGER NOT NULL, `text` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE UNIQUE INDEX IF NOT EXISTS `index_reviews_userId_albumId` ON `reviews` (`userId`, `albumId`);

-- users
CREATE TABLE IF NOT EXISTS `users` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `email` TEXT NOT NULL, `passwordHash` TEXT NOT NULL, `salt` TEXT NOT NULL, `createdAt` INTEGER NOT NULL);
CREATE UNIQUE INDEX IF NOT EXISTS `index_users_email` ON `users` (`email`);

-- saved_tracks
CREATE TABLE IF NOT EXISTS `saved_tracks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `userId` INTEGER NOT NULL, `remoteId` TEXT NOT NULL, `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `artworkUrl` TEXT, `license` TEXT, `durationMs` INTEGER, `fileName` TEXT NOT NULL, `addedAt` INTEGER NOT NULL, FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE UNIQUE INDEX IF NOT EXISTS `index_saved_tracks_userId_remoteId` ON `saved_tracks` (`userId`, `remoteId`);

-- catalog_tracks
CREATE TABLE IF NOT EXISTS `catalog_tracks` (`trackId` INTEGER NOT NULL, `section` TEXT NOT NULL, `position` INTEGER NOT NULL, `remoteId` TEXT, `downloadUrl` TEXT, `license` TEXT, PRIMARY KEY(`trackId`));
CREATE INDEX IF NOT EXISTS `index_catalog_tracks_section` ON `catalog_tracks` (`section`);

-- catalog_batches
CREATE TABLE IF NOT EXISTS `catalog_batches` (`batchKey` TEXT NOT NULL, `loadedAt` INTEGER NOT NULL, PRIMARY KEY(`batchKey`));

-- track_reactions
CREATE TABLE IF NOT EXISTS `track_reactions` (`userId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, `isLiked` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`userId`, `trackId`), FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`trackId`) REFERENCES `tracks`(`trackId`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_track_reactions_trackId` ON `track_reactions` (`trackId`);

-- listen_history
CREATE TABLE IF NOT EXISTS `listen_history` (`userId` INTEGER NOT NULL, `trackId` INTEGER NOT NULL, `playCount` INTEGER NOT NULL, `lastPlayedAt` INTEGER NOT NULL, PRIMARY KEY(`userId`, `trackId`), FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`trackId`) REFERENCES `tracks`(`trackId`) ON UPDATE NO ACTION ON DELETE CASCADE );
CREATE INDEX IF NOT EXISTS `index_listen_history_trackId` ON `listen_history` (`trackId`);

-- followed_artists
CREATE TABLE IF NOT EXISTS `followed_artists` (`userId` INTEGER NOT NULL, `artistName` TEXT NOT NULL, `imageUrl` TEXT, `followedAt` INTEGER NOT NULL, PRIMARY KEY(`userId`, `artistName`), FOREIGN KEY(`userId`) REFERENCES `users`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE );

-- lyrics
CREATE TABLE IF NOT EXISTS `lyrics` (`trackId` INTEGER NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`trackId`));

-- artists
CREATE TABLE IF NOT EXISTS `artists` (`name` TEXT NOT NULL, `imageUrl` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`name`));

-- trending_tracks
CREATE TABLE IF NOT EXISTS `trending_tracks` (`trackId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `loadedAt` INTEGER NOT NULL, PRIMARY KEY(`trackId`));

-- Safe catalog-only example rows. Test accounts live only in androidTest fixtures.
INSERT INTO tracks VALUES
    (9000000000000000, 'Адай', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000001, 'Сарыарқа', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000002, 'Балбырауын', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000003, 'Серпер', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000004, 'Төремұрат', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000005, 'Қызыл қайың', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000006, 'Ақсақ киік', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000007, 'Ақбай', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000008, 'Кішкентай', 'Құрманғазы', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000009, 'Бұлбұл', 'Дина Нұрпейісова', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000010, 'Байжұма', 'Дина Нұрпейісова', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000011, 'Әсем қоңыр', 'Дина Нұрпейісова', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000012, 'Той бастар', 'Дина Нұрпейісова', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000013, 'Саржайлау', 'Тәттімбет', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000014, 'Сылқылдақ', 'Тәттімбет', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000015, 'Былқылдақ', 'Тәттімбет', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000016, 'Бес төре', 'Тәттімбет', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000017, 'Көкейкесті', 'Тәттімбет', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000018, 'Жігер', 'Дәулеткерей', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000019, 'Қосалқа', 'Дәулеткерей', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000020, 'Топан', 'Дәулеткерей', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000021, 'Көрұғлы', 'Дәулеткерей', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000022, 'Құдаша', 'Дәулеткерей', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000023, 'Домалатпай', 'Қазанғап', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000024, 'Ақжелең', 'Қазанғап', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000025, 'Көкіл', 'Қазанғап', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000026, 'Қаратау шертпесі', 'Сүгір', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000027, 'Бозінген', 'Сүгір', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000028, 'Телқоңыр', 'Сүгір', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000029, 'Жезкиік', 'Ықылас', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000030, 'Ерден', 'Ықылас', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000031, 'Қасқыр', 'Ықылас', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000032, 'Қоңыр', 'Қорқыт ата', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000033, 'Желмая', 'Қорқыт ата', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000034, 'Аққу', 'Нұрғиса Тілендиев', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000035, 'Әлқисса', 'Нұрғиса Тілендиев', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000036, 'Ата толғауы', 'Нұрғиса Тілендиев', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000037, 'Махамбет', 'Нұрғиса Тілендиев', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000038, 'Ақсақ құлан', 'Халық күйі', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000039, 'Нар идірген', 'Халық күйі', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000000040, 'Боз айғыр', 'Халық күйі', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010000, 'Қанеки, тілім, сөйлеші', 'Нұртуған', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010001, 'Терме', 'Алмас Алматов', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010002, 'Терме', 'Бекболат Тілеуханов', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010003, 'Терме', 'Елмұра Жаңабергенова', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010004, 'Терме', 'Ұлжан Байбосынова', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010005, 'Терме', 'Майлықожа', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010006, 'Терме', 'Құлыншақ', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010007, 'Терме', 'Шораяқтың Омары', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010008, 'Терме', 'Нартай Бекежанов', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010009, 'Терме', 'Балқы Базар', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010010, 'Терме', 'Тұрмағамбет Ізтілеуов', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000),
    (9000000000010011, 'Терме', 'Кете Жүсіп', NULL, NULL, NULL, NULL, NULL, NULL, 1797936000000);
INSERT INTO catalog_tracks (trackId, section, position) VALUES
    (9000000000000000, 'KUI', 0),
    (9000000000000001, 'KUI', 1),
    (9000000000000002, 'KUI', 2),
    (9000000000000003, 'KUI', 3),
    (9000000000000004, 'KUI', 4),
    (9000000000000005, 'KUI', 5),
    (9000000000000006, 'KUI', 6),
    (9000000000000007, 'KUI', 7),
    (9000000000000008, 'KUI', 8),
    (9000000000000009, 'KUI', 9),
    (9000000000000010, 'KUI', 10),
    (9000000000000011, 'KUI', 11),
    (9000000000000012, 'KUI', 12),
    (9000000000000013, 'KUI', 13),
    (9000000000000014, 'KUI', 14),
    (9000000000000015, 'KUI', 15),
    (9000000000000016, 'KUI', 16),
    (9000000000000017, 'KUI', 17),
    (9000000000000018, 'KUI', 18),
    (9000000000000019, 'KUI', 19),
    (9000000000000020, 'KUI', 20),
    (9000000000000021, 'KUI', 21),
    (9000000000000022, 'KUI', 22),
    (9000000000000023, 'KUI', 23),
    (9000000000000024, 'KUI', 24),
    (9000000000000025, 'KUI', 25),
    (9000000000000026, 'KUI', 26),
    (9000000000000027, 'KUI', 27),
    (9000000000000028, 'KUI', 28),
    (9000000000000029, 'KUI', 29),
    (9000000000000030, 'KUI', 30),
    (9000000000000031, 'KUI', 31),
    (9000000000000032, 'KUI', 32),
    (9000000000000033, 'KUI', 33),
    (9000000000000034, 'KUI', 34),
    (9000000000000035, 'KUI', 35),
    (9000000000000036, 'KUI', 36),
    (9000000000000037, 'KUI', 37),
    (9000000000000038, 'KUI', 38),
    (9000000000000039, 'KUI', 39),
    (9000000000000040, 'KUI', 40),
    (9000000000010000, 'TERME', 0),
    (9000000000010001, 'TERME', 1),
    (9000000000010002, 'TERME', 2),
    (9000000000010003, 'TERME', 3),
    (9000000000010004, 'TERME', 4),
    (9000000000010005, 'TERME', 5),
    (9000000000010006, 'TERME', 6),
    (9000000000010007, 'TERME', 7),
    (9000000000010008, 'TERME', 8),
    (9000000000010009, 'TERME', 9),
    (9000000000010010, 'TERME', 10),
    (9000000000010011, 'TERME', 11);
INSERT INTO albums VALUES (-101, 'Дала күйлері (мысал)', 'Құрманғазы', NULL, 2024, 'Күй', 9, 1797936000000), (-102, 'Арқа шертпесі (мысал)', 'Тәттімбет', NULL, 2023, 'Күй', 5, 1797936000000);
INSERT INTO artists VALUES ('Құрманғазы', '', 0), ('Дина Нұрпейісова', '', 1), ('Тәттімбет', '', 2);
INSERT INTO lyrics VALUES (9000000000010000, '(терменің мәтіні осы бағанда сақталады)');
INSERT INTO catalog_batches VALUES ('heritage:KUI:1', 1797936000000), ('heritage:TERME:1', 1797936000000);
INSERT INTO trending_tracks VALUES (9000000000000000, 0, 1797936000000), (9000000000000034, 1, 1797936000000);
INSERT INTO search_results VALUES ('адай', 'TRACK', 9000000000000000, 0, 1797941000000);

-- Catalog-only example queries; user data queries are intentionally not included.
SELECT trackId, name, artistName FROM tracks ORDER BY artistName, name LIMIT 20;
SELECT section, COUNT(*) AS trackCount FROM catalog_tracks GROUP BY section ORDER BY trackCount DESC;

PRAGMA user_version = 6;
