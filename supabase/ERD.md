# Supabase library schema

```mermaid
erDiagram
    AUTH_USERS ||--o| PROFILES : owns
    AUTH_USERS ||--o{ PLAYLISTS : owns
    AUTH_USERS ||--o{ REVIEWS : writes
    AUTH_USERS ||--o{ TRACK_REACTIONS : reacts
    AUTH_USERS ||--o{ LISTEN_HISTORY : listens
    AUTH_USERS ||--o{ FOLLOWED_ARTISTS : follows
    AUTH_USERS ||--o{ SAVED_TRACKS : saves
    PLAYLISTS ||--o{ PLAYLIST_TRACKS : contains

    AUTH_USERS {
        uuid id PK
    }
    PROFILES {
        uuid user_id PK, FK
        string display_name
        timestamptz updated_at
    }
    PLAYLISTS {
        uuid id PK
        uuid user_id FK
        string name
        timestamptz updated_at
        timestamptz deleted_at
    }
    PLAYLIST_TRACKS {
        uuid playlist_id PK, FK
        uuid user_id FK
        string track_ref PK
        timestamptz updated_at
        timestamptz deleted_at
    }
    REVIEWS {
        uuid user_id PK, FK
        string album_ref PK
        int rating
        string body
        timestamptz updated_at
        timestamptz deleted_at
    }
    TRACK_REACTIONS {
        uuid user_id PK, FK
        string track_ref PK
        boolean is_liked
        timestamptz updated_at
        timestamptz deleted_at
    }
    LISTEN_HISTORY {
        uuid user_id PK, FK
        string track_ref PK
        bigint play_count
        timestamptz last_played_at
    }
    FOLLOWED_ARTISTS {
        uuid user_id PK, FK
        string artist_ref PK
        string artist_name
        timestamptz updated_at
        timestamptz deleted_at
    }
    SAVED_TRACKS {
        uuid user_id PK, FK
        string remote_id PK
        string title
        string license
        timestamptz updated_at
        timestamptz deleted_at
    }
```

Every table has RLS enabled. Authenticated CRUD is allowed only when its `user_id` equals `auth.uid()`. `playlist_tracks` also has a composite FK to `(playlists.id, playlists.user_id)`, so one user cannot attach a playlist row owned by another account. Deleting an Auth user cascades through every library table.

The current Android client does not call these tables yet. See [`README.md`](README.md) for setup and current scope.
