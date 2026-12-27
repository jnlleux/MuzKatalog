# Room дерекқорының ER диаграммасы

Бұл диаграмма Room 8-нұсқасындағы қолданба кестелері мен нақты FK байланыстарын көрсетеді. Интернеттен трек жаңартылғанда негізгі кесте жолы `@Upsert` арқылы жаңарады, сондықтан оған сілтейтін пайдаланушы деректері сақталады. `pending_file_deletions` — аккаунтты өшіргеннен кейін аяқталмаған аудио тазалауын қолданба қайта ашылғанда жалғастыратын кезек. `users.remoteUserId` Supabase UUID-ін әр құрылғыдағы бөлек Room id-мен сәйкестендіреді.

```mermaid
erDiagram
    USERS o|--o{ PLAYLISTS : owns
    USERS o|--o{ REVIEWS : writes
    USERS ||--o{ SAVED_TRACKS : saves
    USERS ||--o{ TRACK_REACTIONS : reacts
    USERS ||--o{ LISTEN_HISTORY : listens
    USERS ||--o{ FOLLOWED_ARTISTS : follows
    PLAYLISTS ||--o{ PLAYLIST_TRACKS : contains
    TRACKS ||--o{ PLAYLIST_TRACKS : appears_in
    TRACKS ||--o{ TRACK_REACTIONS : receives
    TRACKS ||--o{ LISTEN_HISTORY : appears_in
    ALBUMS o|..o{ TRACKS : album_cache_id
    TRACKS ||..o| CATALOG_TRACKS : cached_track_id
    TRACKS ||..o| TRENDING_TRACKS : cached_track_id
    TRACKS ||..o| LYRICS : cached_track_id

    USERS {
        int id PK
        string email UK
        string remoteUserId UK
        string name
        string passwordHash
        string salt
        long createdAt
    }
    PLAYLISTS {
        int id PK
        int userId FK
        string name
        long createdAt
    }
    PLAYLIST_TRACKS {
        int playlistId PK, FK
        long trackId PK, FK
        long addedAt
    }
    REVIEWS {
        long id PK
        int userId FK
        long albumId
        string albumName
        string artistName
        int rating
        string text
        long updatedAt
    }
    SAVED_TRACKS {
        long id PK
        int userId FK
        string remoteId
        string fileName
        long addedAt
    }
    TRACKS {
        long trackId PK
        string name
        string artistName
        long cachedAt
    }
    TRACK_REACTIONS {
        int userId PK, FK
        long trackId PK, FK
        boolean isLiked
        long updatedAt
    }
    LISTEN_HISTORY {
        int userId PK, FK
        long trackId PK, FK
        int playCount
        long lastPlayedAt
    }
    FOLLOWED_ARTISTS {
        int userId PK, FK
        string artistName PK
        string imageUrl
        long followedAt
    }
    ALBUMS {
        long albumId PK
        string name
        string artistName
        long cachedAt
    }
    SEARCH_RESULTS {
        string query PK
        string type PK
        long itemId PK
        int position
        long cachedAt
    }
    CATALOG_TRACKS {
        long trackId PK
        string section
        int position
        string remoteId
        string license
    }
    CATALOG_BATCHES {
        string batchKey PK
        long loadedAt
    }
    TRENDING_TRACKS {
        long trackId PK
        int position
        long loadedAt
    }
    LYRICS {
        long trackId PK
        string text
    }
    ARTISTS {
        string name PK
        string imageUrl
        int position
    }
    PENDING_FILE_DELETIONS {
        string fileName PK
        long enqueuedAt
    }
```

## Шектеулер

- Пайдаланушының email-ы бірегей.
- Supabase Auth UUID (`remoteUserId`) да жергілікті пайдаланушылар арасында бірегей; жергілікті аккаунттарда ол `NULL`.
- `playlist_tracks`, `track_reactions`, `listen_history` және `followed_artists` өздерінің құрама primary key-лері арқылы қайталанатын байланысқа жол бермейді.
- `reviews` бір пайдаланушыға бір альбомнан бір жол сақтайды; `saved_tracks` бір пайдаланушыға бір remote ID-ді бір рет сақтайды.
- Пайдаланушы немесе playlist өшсе, оған тиесілі жолдар `ON DELETE CASCADE` арқылы жойылады.
- Бұрынғы аккаунтсыз плейлист пен рецензия миграциядан кейін `userId = NULL` күйінде сақталады. Бірінші тіркелген жергілікті пайдаланушы оларды атомарлы түрде алады.
- Үздіксіз сызық нақты FK-ді, үзік сызық Room-да шектеу қойылмаған кэш ID сәйкестігін көрсетеді. `search_results.itemId`-дің нысаны `type` өрісімен анықталатындықтан, ол полиморфты сілтеме.
- Альбом мен орындаушы атаулары provider-ден келетін кэш/снимок ретінде сақталады; сондықтан review `albums` кэшіне, ал жазылған орындаушы `artists` кэшіне FK қоймайды.
- Аккаунтты өшіру кезінде orphan аудио файлдары кезекке және пайдаланушыға тиесілі кестелер CASCADE-пен бір транзакцияда тіркеледі. Файл өшкен соң кезек жолы алынады; сәтсіз болса, келесі іске қосылғанда қайта өңделеді.
