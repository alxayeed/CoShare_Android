# CoShare Android — Build Targets & Backend Cutover Guide

This project separates local development defaults from remote/production targets via `local.properties` (never committed) and `BuildConfig` fields injected in `app/build.gradle.kts`.

---

## 1. Environment Selection (`local.properties`)

`app/build.gradle.kts` reads `COSHARE_TARGET` from `local.properties` (`local` by default):

### Local Development (Default — Android Emulator + Local Supabase CLI)

```properties
COSHARE_TARGET=local
COSHARE_LOCAL_API_BASE_URL=http://10.0.2.2:54421/functions/v1/api
COSHARE_LOCAL_REALTIME_URL=ws://10.0.2.2:54421/realtime/v1
COSHARE_LOCAL_SUPABASE_ANON_KEY=<local_anon_key>
GOOGLE_WEB_CLIENT_ID=<web_client_id>
```

Debug builds automatically include:
- `app/src/debug/AndroidManifest.xml`: `android.permission.ACCESS_LOCAL_NETWORK` and `android:networkSecurityConfig="@xml/network_security_config"`.
- `app/src/debug/res/xml/network_security_config.xml`: Cleartext HTTP allowed strictly for `10.0.2.2` and `127.0.0.1` only in debug builds.
- Ktor HTTP logging at `LogLevel.HEADERS` with `Authorization` and `apikey` headers redacted.

### Remote Staging / Production (HTTPS Only)

```properties
COSHARE_TARGET=remote
COSHARE_REMOTE_API_BASE_URL=https://<project-ref>.supabase.co/functions/v1/api
COSHARE_REMOTE_REALTIME_URL=wss://<project-ref>.supabase.co/realtime/v1
COSHARE_REMOTE_SUPABASE_ANON_KEY=<remote_anon_key>
GOOGLE_WEB_CLIENT_ID=<web_client_id>
```

Release builds (`assembleRelease` / `bundleRelease`):
- Exclude debug cleartext network rules and `ACCESS_LOCAL_NETWORK`.
- Disable Ktor HTTP logging (`BuildConfig.DEBUG == false`).

### Provisioning the Live Supabase Backend (`CoShareSupabase`)

Before flipping `COSHARE_TARGET=remote` in `local.properties`, deploy the sibling `CoShareSupabase` repo to a hosted Supabase project:

```bash
cd ../CoShareSupabase

# 1. Authenticate & link to your remote Supabase project
npx supabase login
npx supabase link --project-ref <project-ref>

# 2. Apply all 4 SQL migrations (core schema, RLS, RPCs, storage bucket)
npx supabase db push

# 3. Deploy the unified Phase 1A Edge Function API
npx supabase functions deploy api --no-verify-jwt
```

> Note: `--no-verify-jwt` lets public endpoints (`GET /v1/health`, `POST /v1/auth/google`, `POST /v1/auth/refresh`) reach the Edge Function; all protected routes still enforce `requireUser(req)` using the bearer JWT inside `api/index.ts`, and `POST /v1/auth/dev` automatically returns `404` on remote hosts.
> In Supabase Dashboard → **Authentication → Providers → Google**, enable Google with your Web Client ID/Secret so `grant_type=id_token` succeeds in production.

---

## 2. Phase 1B Rust (`axum`) Backend Cutover

Every REST call in `CoShareApiClient` and data sources appends paths relative to `BuildConfig.API_BASE_URL` (see [API Endpoints Inventory](API_ENDPOINTS.md) for the complete list of 37 HTTP endpoints + 1 Realtime WebSocket channel).

To point the Android app to the future dedicated Rust (`axum`) backend without changing any application code:

1. Update `COSHARE_REMOTE_API_BASE_URL` in `local.properties` (or CI build environment):
   ```properties
   COSHARE_TARGET=remote
   COSHARE_REMOTE_API_BASE_URL=https://api.coshare.app
   COSHARE_REMOTE_REALTIME_URL=wss://api.coshare.app/realtime/v1
   ```
2. Rebuild (`./gradlew assembleRelease`). Because the REST contract (`/v1/*` JSON schemas, error codes, and bearer JWT auth) is identical, zero Kotlin source changes are required.

---

## 3. Firebase Push Notifications (`google-services.json`)

- Place `app/google-services.json` from Firebase Console (package `com.raindropstudio.coshare`).
- `CoShareMessagingService` receives FCM updates and `CoShareNotificationHelper` registers tokens via `PUT /v1/users/me/devices` whenever the user is authenticated and Push Notifications are enabled in `Profile & Settings`.
- Notification deep links support `type` payloads: `chat`, `entry` / `ledger_entry` / `entry_detail`, `capital_call` / `settlement` / `summary`, `feed` / `held_submission`, and `invite`.

---

## 4. Verification Commands

```bash
# Unit tests + Android Lint
./gradlew testDebugUnitTest lintDebug

# Build debug APK
./gradlew assembleDebug
```
