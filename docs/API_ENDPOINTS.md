# CoShare Android — Phase 1A API & Realtime Inventory

Complete inventory of every HTTP endpoint, pre-signed Storage URL call, and Supabase Realtime WebSocket channel consumed by `CoShareAndroid` (`app/src/main/kotlin/com/raindropstudio/coshare/data/remote/`).

---

## 1. Transport, Base URLs & Auth Headers

- **REST Base URL (`BuildConfig.API_BASE_URL`):**
  - `dev` flavor (`COSHARE_TARGET=local`): `http://10.0.2.2:54421/functions/v1/api`
  - `uat` flavor (`COSHARE_TARGET=remote`): `https://<project-ref>.supabase.co/functions/v1/api`
  - Future Phase 1B Rust (`axum`) cutover: `https://api.coshare.app`
- **Realtime URL (`BuildConfig.REALTIME_URL`):**
  - `dev` flavor: `ws://10.0.2.2:54421/realtime/v1`
  - `uat` flavor: `wss://<project-ref>.supabase.co/realtime/v1`
- **Standard Request Headers (`CoShareApiClient.kt`):**
  - Public endpoints: `apikey: <SUPABASE_ANON_KEY>`
  - Authenticated endpoints: `apikey: <SUPABASE_ANON_KEY>` and `Authorization: Bearer <access_token>`
  - Automatic `401` refresh: `CoShareApiClient.executeAuthorized` serializes concurrent refreshes with a `Mutex` and retries once after `POST /v1/auth/refresh`.
  - Pre-signed binary upload (`PUT <signedUrl>`): `Content-Type` + `x-upsert: true` (authorized by the signed URL token).

---

## 2. Authentication & Session (`AuthRemoteDataSource.kt`, `CoShareApiClient.kt`)

| Method | Path | Auth | Request Payload / Query | Response | Notes |
|---|---|---|---|---|---|
| `POST` | `/v1/auth/google` | Public (`apikey`) | `{ id_token, nonce? }` | `AuthSessionDto` | Exchanges Credential Manager Google ID token via Supabase Auth (`grant_type=id_token`). |
| `POST` | `/v1/auth/dev` | Public (`apikey`) | `{ email, full_name }` | `AuthSessionDto` | Local/debug dev bypass; returns `404` on remote unless `ALLOW_DEV_AUTH=true`. |
| `POST` | `/v1/auth/refresh` | Public (`apikey`) | `{ refresh_token }` | `RefreshSessionDto` | Called automatically by `CoShareApiClient` on `401` responses. |
| `POST` | `/v1/auth/logout` | Bearer JWT | Empty | `204 No Content` | Revokes the active Supabase Auth session. |

---

## 3. User Profile, Devices & Account (`AuthRemoteDataSource.kt`)

| Method | Path | Auth | Request Payload / Query | Response | Notes |
|---|---|---|---|---|---|
| `GET` | `/v1/users/me` | Bearer JWT | — | `UserDto` | Fetches current authenticated user's profile (`get_my_profile` RPC). |
| `PATCH` | `/v1/users/me` | Bearer JWT | `{ full_name?, phone_country_code?, phone?, bio?, avatar_url? }` | `UserDto` | Updates editable profile fields (`update_my_profile` RPC). |
| `PUT` | `/v1/users/me/devices` | Bearer JWT | `{ fcm_token, platform }` | `204 No Content` | Registers/refreshes Android FCM push token (`upsert_my_device` RPC). |
| `DELETE` | `/v1/users/me` | Bearer JWT | — | `204 No Content` | Deletes user profile data (`delete_my_account` RPC) and Auth account. |

---

## 4. Projects, Invites & Governance (`ProjectRemoteDataSource.kt`)

| Method | Path | Auth | Request Payload / Query | Response | Notes |
|---|---|---|---|---|---|
| `GET` | `/v1/projects` | Bearer JWT | — | `ProjectsOverviewDto` | Home portfolio net position, active/archived projects, and non-expired `pending_invites` (including auto-claimed pre-registration email invites) with `expires_at`. |
| `POST` | `/v1/projects` | Bearer JWT | `{ name, description?, project_type?, currency?, color_hex?, cover_photo_key?, target_capital?, target_end_date? }` | `201` `CreateProjectResponseDto` | Creates project + owner membership + default roles (`create_project` RPC, 7-day `invite_code_expires_at`). |
| `GET` | `/v1/projects/{projectId}` | Bearer JWT | — | `ProjectDetailsDto` / `ProjectRowDto` | Returns full project details, `invite_code_expires_at`, members (with `invite_expires_at`), pending `email_invites`, roles, permissions (`get_project_details` RPC). |
| `PATCH` | `/v1/projects/{projectId}` | Bearer JWT | `{ name?, description?, color_hex?, cover_photo_key?, target_capital?, target_end_date? }` | `ProjectRowDto` | Updates project metadata and theme swatch/cover (`update_project` RPC). |
| `GET` | `/v1/projects/invite-preview/{inviteCode}` | Bearer JWT | Path: URL-encoded `inviteCode` | `InvitePreviewDto` | Preview before joining a venture via invite link/code; enforces 7-day `invite_code_expires_at` (`410`/`400` on expired code). |
| `POST` | `/v1/projects/join/{inviteCode}` | Bearer JWT | Path: URL-encoded `inviteCode` | `JoinProjectResponseDto` | Joins venture using non-expired code (`join_project_by_code` RPC). |
| `POST` | `/v1/projects/{projectId}/invites` | Bearer JWT | `{ email?, refresh_code? }` | `CreateInviteResponseDto` | Invites registered users directly or queues a 7-day pre-registration email invite (`pending_registration: true, email_invite_id, expires_at`) and/or refreshes invite code (7-day TTL). |
| `DELETE` | `/v1/projects/{projectId}/email-invites/{inviteId}` | Bearer JWT | — | `204 No Content` | Cancels a pending pre-registration email invite (`cancel_email_invite` RPC). |
| `POST` | `/v1/projects/{projectId}/members/{memberId}/respond` | Bearer JWT | `{ accept }` | `204 No Content` | Accepts or declines a non-expired pending project invitation (`respond_to_membership` RPC). |
| `DELETE` | `/v1/projects/{projectId}/members/{memberId}` | Bearer JWT | — | `204 No Content` | Removes a partner (owner/governor), cancels a pending member invite, or leaves the project (self). |
| `POST` | `/v1/projects/{projectId}/transfer-ownership` | Bearer JWT | `{ new_owner_user_id }` | `204 No Content` | Transfers project ownership to an active partner. |
| `POST` | `/v1/projects/{projectId}/archive` | Bearer JWT | Empty | `204 No Content` | Archives the project (`archive_project` RPC). |
| `GET` | `/v1/projects/{projectId}/audit-logs` | Bearer JWT | Query: `limit`, `offset` | `List<AuditLogDto>` | Paginated immutable audit log feed for governance actions. |

---

## 5. Media Storage (`ProjectRemoteDataSource.kt`, `CoShareApiClient.kt`)

| Method | Path | Auth | Request Payload / Query | Response | Notes |
|---|---|---|---|---|---|
| `POST` | `/v1/uploads/presign` | Bearer JWT | `{ project_id, object_key }` | `PresignUploadResponseDto` | Verifies active project membership and mints signed upload URL in `coshare-media`. |
| `PUT` | `<signedUrl>` | Signed URL token | Binary image bytes + `x-upsert: true` | `200 OK` | Direct upload to Supabase Storage signed upload URL returned by `/v1/uploads/presign`. |
| `GET` | `/v1/projects/{projectId}/photos/{photoKey}` | Bearer JWT | Path: URL-encoded `photoKey` (optional `?redirect=1` on backend) | `SignedUrlResponseDto` | Returns short-lived (`300s`) signed download URL (`{ url, expires_in }`). |

---

## 6. Ledger, Capital Calls & Held Submissions (`LedgerRemoteDataSource.kt`)

| Method | Path | Auth | Request Payload / Query | Response | Notes |
|---|---|---|---|---|---|
| `GET` | `/v1/projects/{projectId}/summary` | Bearer JWT | — | `ProjectSummaryDto` / `ProjectCapitalSummaryDto` | Project vault balance, P&L, and per-member equity/cash-held/net-position breakdown. |
| `GET` | `/v1/projects/{projectId}/capital-calls` | Bearer JWT | — | `List<CapitalCallDto>` | Lists capital calls with member-level due/paid/remaining breakdown. |
| `POST` | `/v1/projects/{projectId}/capital-calls` | Bearer JWT | `{ title, amount_per_member, due_on? }` | `201` `CreateCapitalCallResponseDto` | Creates a new capital call (`create_capital_call` RPC). |
| `POST` | `/v1/projects/{projectId}/capital-calls/{callId}/close` | Bearer JWT | Empty | `204 No Content` | Closes an open capital call. |
| `GET` | `/v1/projects/{projectId}/entries` | Bearer JWT | Query: `from?`, `to?`, `member_id?`, `entry_type?`, `custody?`, `include_voided` (`true`), `limit` (`50`), `offset` (`0`) | `LedgerFeedResponseDto` | Paginated, filtered ledger entries + `total_in` / `total_out`. |
| `GET` | `/v1/projects/{projectId}/entries/{entryId}` | Bearer JWT | — | `LedgerEntryDetailDto` | Entry header + immutable double-entry debit/credit journal lines. |
| `POST` | `/v1/projects/{projectId}/entries` | Bearer JWT | `{ idempotency_key, entry_type, custody?, amount, description, occurred_on, client_recorded_at, photo_key?, capital_call_id?, target_member_id? }` | `201` / `202` `PostLedgerEntryResponseDto` | Posts immediately (`201`, `status="posted"`) or queues for review (`202`, `status="held"`). |
| `POST` | `/v1/projects/{projectId}/entries/{entryId}/edit` | Bearer JWT | `{ new_idempotency_key, entry_type, custody?, amount, description, occurred_on, photo_key?, capital_call_id?, target_member_id? }` | `EditLedgerEntryResponseDto` | Appends reversal entry + replacement entry (`reversal_entry_id`, `new_entry_id`). |
| `POST` | `/v1/projects/{projectId}/entries/{entryId}/reverse` | Bearer JWT | `{ reason, idempotency_key }` | `ReverseLedgerEntryResponseDto` | Reverses an immutable entry with reason (`reversal_entry_id`). |
| `GET` | `/v1/projects/{projectId}/entry-submissions` | Bearer JWT | — | `List<EntrySubmissionDto>` | Lists pending/decided held entry submissions for partner review. |
| `POST` | `/v1/projects/{projectId}/entry-submissions/{submissionId}/decide` | Bearer JWT | `{ approve, reason? }` | `DecideSubmissionResponseDto` | Approves (posts entry) or rejects a held submission. |

---

## 7. Project Chat & Realtime (`ChatRemoteDataSource.kt`, `ChatRealtimeSource.kt`)

| Transport / Method | Path / Endpoint | Auth | Payload / Query | Response / Events | Notes |
|---|---|---|---|---|---|
| `GET` | `/v1/projects/{projectId}/messages` | Bearer JWT | Query: `limit` (`50`), `after?` | `List<ChatMessageDto>` | Loads project chat messages and `read_by` receipts (`get_project_messages` RPC). |
| `POST` | `/v1/projects/{projectId}/messages` | Bearer JWT | `{ content, referenced_entry_id? }` | `201` `ChatMessageDto` | Sends text or ledger-entry-referenced message. |
| `POST` | `/v1/projects/{projectId}/messages/read` | Bearer JWT | `{ last_read_message_id }` | `204 No Content` | Updates member read watermark (`mark_messages_read` RPC). |
| `WS` | `{REALTIME_URL}/websocket?apikey={anonKey}&vsn=1.0.0` | `apikey` query + JWT `access_token` in `phx_join` | Phoenix `phx_join` on `realtime:public:project_messages:project_id=eq.{projectId}` (`postgres_changes` `INSERT`) + `phoenix` `heartbeat` every 25s | `postgres_changes` frames | Triggers incremental message sync whenever new rows insert into `public.project_messages`. |

---

## 8. Backend Health Endpoint (`CoShareSupabase/supabase/functions/api/index.ts`)

| Method | Path | Auth | Response | Notes |
|---|---|---|---|---|
| `GET` | `/v1/health` | Public | `{ "status": "ok", "stage": "phase1a-supabase" }` | Available on the Supabase Edge Function for smoke-testing remote deployment. |
