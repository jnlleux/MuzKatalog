-- «Әуен каталогы»: SQLite дерекқоры (Room, 5-нұсқа, 16 кесте).
-- Қолданба бұл кестелерді өзі құрады. Файл – көрсету және DB Browser for SQLite ішінде ашу үшін.
PRAGMA foreign_keys = ON;

-- 1. Жергілікті аккаунт. Құпия сөздің өзі емес, тек хэші мен salt-ы сақталады.
CREATE TABLE users (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    name TEXT NOT NULL,
    email TEXT NOT NULL,
    passwordHash TEXT NOT NULL,
    salt TEXT NOT NULL,
    createdAt INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_users_email ON users (email);

-- 2. Желіден келген трек кэші. cachedAt – қашан сақталғаны (ескісін тазалау үшін).
CREATE TABLE tracks (
    trackId INTEGER NOT NULL,
    name TEXT NOT NULL,
    artistName TEXT NOT NULL,
    albumId INTEGER,
    albumName TEXT,
    artworkUrl TEXT,
    previewUrl TEXT,
    durationMs INTEGER,
    trackNumber INTEGER,
    cachedAt INTEGER NOT NULL,
    PRIMARY KEY(trackId)
);

-- 3. Альбом кэші.
CREATE TABLE albums (
    albumId INTEGER NOT NULL,
    name TEXT NOT NULL,
    artistName TEXT NOT NULL,
    artworkUrl TEXT,
    releaseYear INTEGER,
    genre TEXT,
    trackCount INTEGER,
    cachedAt INTEGER NOT NULL,
    PRIMARY KEY(albumId)
);

-- 4. Карусельдегі орындаушы фотосы.
CREATE TABLE artists (
    name TEXT NOT NULL,
    imageUrl TEXT NOT NULL,
    position INTEGER NOT NULL,
    PRIMARY KEY(name)
);

-- 5. Каталогқа кіретін трек. Трек дерегі tracks кестесінде, мұнда бөлімі мен реті ғана.
CREATE TABLE catalog_tracks (
    trackId INTEGER NOT NULL,
    section TEXT NOT NULL,
    position INTEGER NOT NULL,
    remoteId TEXT,
    downloadUrl TEXT,
    license TEXT,
    PRIMARY KEY(trackId)
);
CREATE INDEX index_catalog_tracks_section ON catalog_tracks (section);

-- 6. Жүктеліп болған бөлік: каталог толтыру үзілсе, қалғанынан жалғасады.
CREATE TABLE catalog_batches (
    batchKey TEXT NOT NULL,
    loadedAt INTEGER NOT NULL,
    PRIMARY KEY(batchKey)
);

-- 7. Осы аптаның танымал тректері. loadedAt бойынша күніне бір рет жаңарады.
CREATE TABLE trending_tracks (
    trackId INTEGER NOT NULL,
    position INTEGER NOT NULL,
    loadedAt INTEGER NOT NULL,
    PRIMARY KEY(trackId)
);

-- 8. Пайдаланушының плейлисттері.
CREATE TABLE playlists (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    name TEXT NOT NULL,
    createdAt INTEGER NOT NULL,
    userId INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX index_playlists_userId ON playlists (userId);

-- 9. Плейлист пен тректің байланысы (көп-көпке). Плейлист өшсе, оның жолдары да өшеді (CASCADE).
CREATE TABLE playlist_tracks (
    playlistId INTEGER NOT NULL,
    trackId INTEGER NOT NULL,
    addedAt INTEGER NOT NULL,
    PRIMARY KEY(playlistId, trackId),
    FOREIGN KEY(playlistId) REFERENCES playlists(id) ON UPDATE NO ACTION ON DELETE CASCADE
);
CREATE INDEX index_playlist_tracks_trackId ON playlist_tracks (trackId);

-- 10. Әр пайдаланушыдан альбомға бір рецензия. Альбом атауы мен мұқабасы осында да сақталады: кэш тазаланса да, рецензиялар экраны толық көрінеді.
CREATE TABLE reviews (
    userId INTEGER NOT NULL,
    albumId INTEGER NOT NULL,
    albumName TEXT NOT NULL,
    artistName TEXT NOT NULL,
    artworkUrl TEXT,
    rating INTEGER NOT NULL,
    text TEXT NOT NULL,
    updatedAt INTEGER NOT NULL,
    PRIMARY KEY(userId, albumId)
);

-- 11. «Ұнады» / «Ұнамады». Бір адам бір трекке бір ғана белгі қояды.
CREATE TABLE track_reactions (
    userId INTEGER NOT NULL,
    trackId INTEGER NOT NULL,
    isLiked INTEGER NOT NULL,
    updatedAt INTEGER NOT NULL,
    PRIMARY KEY(userId, trackId)
);

-- 12. Тыңдау тарихы: әр трек бір жол, соңғы уақыты мен қанша рет тыңдалғаны жаңарып отырады.
CREATE TABLE listen_history (
    userId INTEGER NOT NULL,
    trackId INTEGER NOT NULL,
    playCount INTEGER NOT NULL,
    lastPlayedAt INTEGER NOT NULL,
    PRIMARY KEY(userId, trackId)
);

-- 13. Пайдаланушы жазылған орындаушылар.
CREATE TABLE followed_artists (
    userId INTEGER NOT NULL,
    artistName TEXT NOT NULL,
    imageUrl TEXT,
    followedAt INTEGER NOT NULL,
    PRIMARY KEY(userId, artistName)
);

-- 14. Ән мәтіні. text бос болса: сұралған, бірақ мәтіні жоқ (қайта сұрамаймыз).
CREATE TABLE lyrics (
    trackId INTEGER NOT NULL,
    text TEXT NOT NULL,
    PRIMARY KEY(trackId)
);

-- 15. Телефонда сақталған трек. Аудионың өзі files/music/<fileName> ішінде: үлкен файлды дерекқорға салсақ, ол баяулап, шектен асады.
CREATE TABLE saved_tracks (
    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    userId INTEGER NOT NULL,
    remoteId TEXT NOT NULL,
    title TEXT NOT NULL,
    artist TEXT NOT NULL,
    artworkUrl TEXT,
    license TEXT,
    durationMs INTEGER,
    fileName TEXT NOT NULL,
    addedAt INTEGER NOT NULL
);
CREATE UNIQUE INDEX index_saved_tracks_userId_remoteId ON saved_tracks (userId, remoteId);

-- 16. Қай іздеу сөзіне қандай нәтиже келгенін есте сақтайды. Интернет болмаса, осы кесте арқылы бұрынғы нәтижені көрсетеміз.
CREATE TABLE search_results (
    query TEXT NOT NULL,
    type TEXT NOT NULL,
    itemId INTEGER NOT NULL,
    position INTEGER NOT NULL,
    cachedAt INTEGER NOT NULL,
    PRIMARY KEY(query, type, itemId)
);
-- ===== Мысал деректер =====
INSERT INTO users (id, name, email, passwordHash, salt, createdAt) VALUES
    (1, 'Айгерім Серікова', 'aigerim@example.com', 'd2RE5aJoQNMNdwtX0atSb2DDwSc7ky3bYBqOnVy6qKY=', 'iCp63F+SB0p3IbbjlhEoVQ==', 1797939600000),
    (2, 'Нұрлан Ахметов', 'nurlan@example.com', 'MYUNzWNsn48eu6c56aDQUj6xokXoeUBXFdufrNXkYQM=', '2bIZrrddeElKHoggaUhf0g==', 1797943200000),
    (3, 'Дана Қасымова', 'dana@example.com', 'k7V+pTt1Vw614E6bHCCDZHcrLvToi09T1qH3BMbLfBg=', 'B+LxOUsOqA4q3KAQ6oMY3w==', 1797946800000),
    (4, 'Ерлан Оспанов', 'erlan@example.com', 'O3W4JQBK6tsEbprJT0ifI5u+F2ECuRbgzr1np5l/J9Y=', 'LRo1ImyOGxBBhTj4qrY1tQ==', 1797950400000),
    (5, 'Мадина Төлеуова', 'madina@example.com', 'PVL3inncrV2ws5o3GP6wKXhQuFz9kEkch9uNHMz6bh0=', 'sZqATXz2BQoo2U3wKVE19Q==', 1797954000000);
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
INSERT INTO playlists (id, userId, name, createdAt) VALUES (1, 1, 'Менің күйлерім', 1797936000000);
INSERT INTO playlist_tracks VALUES (1, 9000000000000000, 1797936000000), (1, 9000000000000034, 1797936001000);
INSERT INTO track_reactions VALUES (1, 9000000000000034, 1, 1797936000000);
INSERT INTO listen_history VALUES (1, 9000000000000000, 7, 1797936000000), (1, 9000000000000034, 12, 1797936002000);
INSERT INTO playlists (id, userId, name, createdAt) VALUES (2, 2, 'Жолға арналған', 1798022400000), (3, 3, 'Термелер', 1798026000000);
INSERT INTO playlist_tracks VALUES (2, 9000000000000001, 1798022500000), (2, 9000000000000002, 1798022600000), (3, 9000000000010000, 1798026100000);
INSERT INTO track_reactions VALUES (2, 9000000000000001, 1, 1798022700000), (3, 9000000000000013, 1, 1798026200000), (4, 9000000000000020, 0, 1798031000000);
INSERT INTO listen_history VALUES (2, 9000000000000001, 9, 1798022700000), (2, 9000000000000002, 4, 1798022800000), (3, 9000000000000013, 6, 1798026200000), (4, 9000000000000020, 1, 1798031000000), (5, 9000000000000000, 3, 1798033000000);
INSERT INTO albums VALUES (-101, 'Дала күйлері (мысал)', 'Құрманғазы', NULL, 2024, 'Күй', 9, 1797936000000), (-102, 'Арқа шертпесі (мысал)', 'Тәттімбет', NULL, 2023, 'Күй', 5, 1797936000000);
INSERT INTO reviews VALUES (1, -101, 'Дала күйлері (мысал)', 'Құрманғазы', NULL, 5, 'Адай ерекше ұнады', 1797939600000), (2, -102, 'Арқа шертпесі (мысал)', 'Тәттімбет', NULL, 4, 'Кешке тыңдауға жақсы', 1798022900000);
INSERT INTO artists VALUES ('Құрманғазы', '', 0), ('Дина Нұрпейісова', '', 1), ('Тәттімбет', '', 2);
INSERT INTO followed_artists VALUES (1, 'Құрманғазы', NULL, 1797939700000), (3, 'Тәттімбет', NULL, 1798026300000);
INSERT INTO lyrics VALUES (9000000000010000, '(терменің мәтіні осы бағанда сақталады)');
INSERT INTO saved_tracks VALUES (1, 1, 'file:mysal', 'Менің жазбам', 'Айгерім', NULL, '', 95000, 'mysal-fail', 1797940000000);
INSERT INTO catalog_batches VALUES ('heritage:KUI:1', 1797936000000), ('heritage:TERME:1', 1797936000000);
INSERT INTO trending_tracks VALUES (9000000000000000, 0, 1797936000000), (9000000000000034, 1, 1797936000000);
INSERT INTO search_results VALUES ('адай', 'TRACK', 9000000000000000, 0, 1797941000000);

-- ===== Қорғауда көрсетуге болатын сұраныстар =====
-- Барлық клиент: id, аты, поштасы, құпия сөзінің хэші
SELECT id, name, email, passwordHash FROM users;

-- Базадағы барлық ән
SELECT trackId, name, artistName FROM tracks ORDER BY artistName, name;

-- Әр жанрда неше ән бар
SELECT section, COUNT(*) AS songs FROM catalog_tracks GROUP BY section ORDER BY songs DESC;

-- Ең көп әні бар орындаушылар
SELECT artistName, COUNT(*) AS songs FROM tracks GROUP BY artistName ORDER BY songs DESC LIMIT 10;

-- Плейлист ішіндегі әндер (JOIN)
SELECT p.name AS playlist, t.name AS song, t.artistName FROM playlists p JOIN playlist_tracks pt ON pt.playlistId = p.id JOIN tracks t ON t.trackId = pt.trackId ORDER BY pt.addedAt;

-- Ең көп тыңдалған әндер
SELECT t.name, t.artistName, h.playCount FROM listen_history h JOIN tracks t ON t.trackId = h.trackId ORDER BY h.playCount DESC LIMIT 10;

-- Ұнаған әндер
SELECT u.name AS user, t.name AS song FROM track_reactions r JOIN users u ON u.id = r.userId JOIN tracks t ON t.trackId = r.trackId WHERE r.isLiked = 1;
