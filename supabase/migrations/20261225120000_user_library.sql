-- MuzKatalog remote library schema.
-- Run with Supabase CLI (`supabase db push`) or Supabase SQL Editor.
-- Audio bytes stay on-device; this schema stores only portable metadata.

begin;

create table if not exists public.profiles (
    user_id uuid primary key default auth.uid() references auth.users(id) on delete cascade,
    display_name text not null check (char_length(trim(display_name)) between 1 and 40),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.playlists (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    name text not null check (char_length(trim(name)) between 1 and 80),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    unique (id, user_id)
);
create index if not exists playlists_user_updated_idx
    on public.playlists (user_id, updated_at desc);

create table if not exists public.playlist_tracks (
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    playlist_id uuid not null,
    track_ref text not null check (char_length(track_ref) between 1 and 200),
    title text not null check (char_length(title) between 1 and 300),
    artist text not null default '' check (char_length(artist) <= 300),
    artwork_url text,
    added_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    primary key (playlist_id, track_ref),
    foreign key (playlist_id, user_id)
        references public.playlists(id, user_id) on delete cascade
);
create index if not exists playlist_tracks_user_playlist_added_idx
    on public.playlist_tracks (user_id, playlist_id, added_at);

create table if not exists public.reviews (
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    album_ref text not null check (char_length(album_ref) between 1 and 200),
    album_name text not null check (char_length(album_name) between 1 and 300),
    artist_name text not null default '' check (char_length(artist_name) <= 300),
    artwork_url text,
    rating smallint not null check (rating between 1 and 5),
    body text not null default '' check (char_length(body) <= 5000),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    primary key (user_id, album_ref)
);

create table if not exists public.track_reactions (
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    track_ref text not null check (char_length(track_ref) between 1 and 200),
    is_liked boolean not null,
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    primary key (user_id, track_ref)
);
create index if not exists track_reactions_user_liked_updated_idx
    on public.track_reactions (user_id, is_liked, updated_at desc);

create table if not exists public.listen_history (
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    track_ref text not null check (char_length(track_ref) between 1 and 200),
    play_count bigint not null check (play_count >= 1),
    last_played_at timestamptz not null,
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    primary key (user_id, track_ref)
);
create index if not exists listen_history_user_last_played_idx
    on public.listen_history (user_id, last_played_at desc);

create table if not exists public.followed_artists (
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    artist_ref text not null check (char_length(artist_ref) between 1 and 200),
    artist_name text not null check (char_length(trim(artist_name)) between 1 and 300),
    image_url text,
    followed_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    primary key (user_id, artist_ref)
);

create table if not exists public.saved_tracks (
    user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    remote_id text not null check (char_length(remote_id) between 1 and 500),
    title text not null check (char_length(title) between 1 and 300),
    artist text not null default '' check (char_length(artist) <= 300),
    artwork_url text,
    license text,
    duration_ms bigint check (duration_ms is null or duration_ms >= 0),
    added_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz,
    primary key (user_id, remote_id)
);
create index if not exists saved_tracks_user_added_idx
    on public.saved_tracks (user_id, added_at desc);

create or replace function public.touch_library_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    new.updated_at := now();
    return new;
end;
$$;
do $$
declare
    table_name text;
begin
    foreach table_name in array array[
        'profiles', 'playlists', 'playlist_tracks', 'reviews',
        'track_reactions', 'listen_history', 'followed_artists', 'saved_tracks'
    ] loop
        execute format('alter table public.%I enable row level security', table_name);
        execute format('drop policy if exists own_rows on public.%I', table_name);
        execute format(
            'create policy own_rows on public.%I for all to authenticated using (user_id = (select auth.uid())) with check (user_id = (select auth.uid()))',
            table_name
        );
        execute format('revoke all on table public.%I from anon', table_name);
        execute format('grant select, insert, update, delete on table public.%I to authenticated', table_name);
        execute format('drop trigger if exists touch_updated_at on public.%I', table_name);
        execute format(
            'create trigger touch_updated_at before update on public.%I for each row execute function public.touch_library_updated_at()',
            table_name
        );
    end loop;
end;
$$;

commit;
