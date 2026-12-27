# Supabase schema

`migrations/20261225120000_user_library.sql` creates the remote library tables, ownership constraints, indexes, timestamps, soft-delete fields, and owner-only RLS policies. Audio bytes are not stored in Supabase.

The relationships are shown in [`ERD.md`](ERD.md).

## Apply in a project

1. Open the project's Supabase Dashboard → SQL Editor.
2. Run the complete contents of `migrations/20261225120000_user_library.sql`.
3. Run `setup.sql` to install the authenticated `delete_my_account()` function.
4. Keep the mobile app configured with only the project's publishable/anon key. Never add a `service_role` or secret key to Android.

The SQL migration is committed, but the repository has no linked Supabase project credentials. It has not been applied to a live project. The Android repositories still use Room for playlist/review/history writes; this schema alone does not enable cross-device synchronization. The `users.remoteUserId` column stores the stable Auth UUID to local Room identity mapping needed by a future sync client.

## Data model guarantees

- All user rows default to `auth.uid()` and have an owner-only RLS policy for authenticated users.
- Owner columns reference `auth.users(id) ON DELETE CASCADE`.
- Reviews enforce ratings from 1 through 5; names, text, and provider references have length limits.
- Composite keys prevent duplicate playlist items, reviews, reactions, history entries, artist follows, and saved metadata.
- `updated_at` is maintained by a trigger. `deleted_at` is available for sync tombstones.
- `saved_tracks` stores metadata only. Audio files remain in the Android app's private storage.
