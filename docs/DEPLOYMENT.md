# CoShare Android — Product Flavors & Backend Cutover Guide

This project separates local development from hosted UAT/production using Android **Product Flavors** (`flavorDimensions += "environment"`) in `app/build.gradle.kts`, paired with overrides in `local.properties` (never committed).

---

## 1. Product Flavors (`dev` vs `uat`)

### `dev` Flavor (`devDebug`, `devRelease`) — Local Supabase Docker Stack

- **Application ID:** `com.raindropstudio.coshare` (Room DB `coshare_dev.db` & `coshare_secure_auth_dev` isolated from `uat`)
- **App Name:** `CoShare Dev`
- **Target (`COSHARE_TARGET`):** `local` (`isDevAuthAvailable = true` enables the **Local Dev Sign In** dialog)
- **Manifest / Network (`app/src/dev/`):** Includes `ACCESS_LOCAL_NETWORK` and `network_security_config.xml` allowing cleartext HTTP strictly to `10.0.2.2`, `127.0.0.1`, and `localhost`.
- **Optional `local.properties` overrides:**

```properties
COSHARE_LOCAL_API_BASE_URL=http://10.0.2.2:54421/functions/v1/api
COSHARE_LOCAL_REALTIME_URL=ws://10.0.2.2:54421/realtime/v1
COSHARE_LOCAL_SUPABASE_ANON_KEY=<local_anon_key>
GOOGLE_WEB_CLIENT_ID=<web_client_id>
```

### `uat` Flavor (`uatDebug`, `uatRelease`) — Hosted Supabase (`HTTPS` / `WSS` Only)

- **Application ID:** `com.raindropstudio.coshare` (matches Google OAuth Android client & Firebase `google-services.json`)
- **App Name:** `CoShare UAT`
- **Target (`COSHARE_TARGET`):** `remote` (`isDevAuthAvailable = false`, Google Sign-In only)
- **Network Security:** Excludes `app/src/dev/` cleartext config and `ACCESS_LOCAL_NETWORK`.
- **`local.properties` configuration:**

```properties
COSHARE_REMOTE_API_BASE_URL=https://<project-ref>.supabase.co/functions/v1/api
COSHARE_REMOTE_REALTIME_URL=wss://<project-ref>.supabase.co/realtime/v1
COSHARE_REMOTE_SUPABASE_ANON_KEY=<remote_anon_key>
GOOGLE_WEB_CLIENT_ID=<web_client_id>
```

### Provisioning & Seeding Supabase (`supabase/`)

```bash
# Run from the repository root (the Supabase CLI project root). Copy supabase/.env.example to supabase/.env first.

# 1. Start local Supabase & seed identical demo data for `dev`
npx supabase start
python3 supabase/scripts/seed_demo.py --target local

# 2. Authenticate, link, push migrations, deploy Edge Function & seed `uat`
npx supabase login
npx supabase link --project-ref <project-ref>
npx supabase db push --remote
npx supabase functions deploy api --no-verify-jwt --project-ref <project-ref>
python3 supabase/scripts/seed_demo.py --target remote --project-ref <project-ref>
```

> Note: `--no-verify-jwt` lets public endpoints (`GET /v1/health`, `POST /v1/auth/google`, `POST /v1/auth/refresh`) reach the Edge Function; all protected routes enforce `requireUser(req)` using the bearer JWT inside `api/index.ts`, and `POST /v1/auth/dev` returns `404` on remote hosts.

---

## 2. Phase 1B Rust (`axum`) Backend Cutover

Every REST call in `CoShareApiClient` and data sources appends paths relative to `BuildConfig.API_BASE_URL` (see [API Endpoints Inventory](API_ENDPOINTS.md) for the complete list of HTTP endpoints + Realtime WebSocket channel).

To point the `uat` (or future `prod`) flavor to the dedicated Rust (`axum`) backend without changing any application code:

1. Update `COSHARE_REMOTE_API_BASE_URL` in `local.properties` (or CI build environment):
   ```properties
   COSHARE_REMOTE_API_BASE_URL=https://api.coshare.app
   COSHARE_REMOTE_REALTIME_URL=wss://api.coshare.app/realtime/v1
   ```
2. Rebuild (`./gradlew assembleUatRelease`). Because the REST contract (`/v1/*` JSON schemas, error codes, and bearer JWT auth) is identical, zero Kotlin source changes are required.

---

## 3. Firebase Push Notifications (`google-services.json`)

- Place `app/google-services.json` from Firebase Console (package `com.raindropstudio.coshare`).
- `CoShareMessagingService` receives FCM updates and `CoShareNotificationHelper` registers tokens via `PUT /v1/users/me/devices` whenever the user is authenticated and Push Notifications are enabled in `Profile & Settings`.
- Notification deep links support `type` payloads: `chat`, `entry` / `ledger_entry` / `entry_detail`, `capital_call` / `settlement` / `summary`, `feed` / `held_submission`, and `invite`.

---

## 4. Verification Commands

```bash
# Unit tests + Android Lint for dev & uat flavors
./gradlew testDevDebugUnitTest testUatDebugUnitTest lintDevDebug lintUatDebug

# Build debug APKs
./gradlew assembleDevDebug assembleUatDebug
```

## Photo archive job

`supabase/functions/archive-photos` shrinks chat photos older than 30 days to thumbnails (receipts are
never touched). One-time setup, then any scheduler can call it:

```bash
npx supabase db push --project-ref <project-ref>                 # migration 202612110001
npx supabase secrets set ARCHIVE_SECRET=<long random string> --project-ref <project-ref>
npx supabase functions deploy archive-photos --no-verify-jwt --project-ref <project-ref>

# schedule it monthly (1st, 03:00 UTC); passes the secrets on the command line, nothing is stored in git
psql "$(cat supabase/.temp/pooler-url)" -v ON_ERROR_STOP=1 -v project_url='https://<project-ref>.supabase.co' \
  -v archive_secret='<ARCHIVE_SECRET>' -v anon_key='<anon key>' -f supabase/scripts/schedule_photo_archive.sql

# dry run (changes nothing), then the real run; repeat daily from any cron
curl -X POST https://<project-ref>.supabase.co/functions/v1/archive-photos \
  -H "x-archive-secret: <ARCHIVE_SECRET>" -d '{"dry_run": true}'
```

One run works through batches of 20 until nothing is due or 100 seconds pass; leftovers wait for the next run. See `docs/MIGRATION.md` for how this moves.
