# Cloud accounts and cross-platform saves (foundation)

This directory contains an **undeployed** Supabase migration for a versioned per-account save; Google OAuth is not active until a real project has been configured and the Android/desktop clients have been integrated and tested.

## Why this architecture

- The pure Java `:core` Gradle module builds independently from Android. A desktop libGDX/LWJGL3 front end can reuse it, assets, save format and game progression. No Steam account is required for offline play.
- Optional Google OAuth through Supabase Auth (system browser/PKCE or Android Credential Manager as appropriate), with tokens stored through platform secure storage. Do not use an embedded Google login form.
- Supabase PostgreSQL RLS restricts each account to its own row. The `cinder_commit_save` RPC uses authenticated `auth.uid()` and compare-and-swap revision. Only a public/publishable key belongs in clients; service-role and Google OAuth client secrets remain server-side.
- Local checkpoints are versioned, bounded, and validated. Cloud sync stores an opaque Base64 checkpoint plus best scores with revision. No user passwords, arbitrary Google data, or analytics are required. Separate guest/account namespaces and explicit conflict resolution are required before enabling synchronization. Never silently replace another device's changed run. Cloud is not trusted as a ranked-authoritative leaderboard.
- Steam Cloud can also provide desktop-only backup later; use one canonical cross-device authority for Android + Windows + Linux to avoid two competing save systems.

## Local verification
Run `npm install && npm test` from `backend/`. Tests execute the migration in embedded PostgreSQL with simulated Supabase auth.uid() and two separate users. They verify RLS isolation, anonymous/direct-write denial, stale CAS conflict, score merge and delete cascade. They do not replace real hosted OAuth and end-to-end account sync tests.

## One-time setup (owner approval required)

1. Create a separate Supabase project in the owner's account, free plan for initial testing.
2. Configure Google OAuth client in the owner's Google Cloud project, minimal scopes, proper consent branding and redirect URI supplied by Supabase. Never enter client secrets in Android, public repository, chat or debug logs.
3. Apply migration `supabase/migrations/202612270001_cloud_saves.sql` and follow the two-account authorization/rollback tests in `supabase/tests/README.md`.
4. Configure project URL and publishable client key for builds, configure an exact app callback URI (or an HTTPS associated app link), and test login, token refresh, account switching, logout, conflict resolution and removal of cloud data. A real user consent flow is required.
5. Introduce desktop build after shared renderer/input work; build Windows and Linux packages and test controllers. Steam publishing uses the owner's Steamworks account and a separate per-game fee, not needed during development.

Sources: [Supabase Google sign-in](https://supabase.com/docs/guides/auth/social-sign-in/auth-google), [PKCE](https://supabase.com/docs/guides/auth/sessions/pkce-flow), [RLS](https://supabase.com/docs/guides/database/postgres/row-level-security), [libGDX](https://libgdx.com/), [Steam Cloud](https://partner.steamgames.com/doc/features/cloud), [Steam Direct fee](https://partner.steamgames.com/doc/gettingstarted/appfee).
