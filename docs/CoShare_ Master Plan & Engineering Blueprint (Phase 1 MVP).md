# **CoShare: Master Plan & Engineering Blueprint**

**Status:** Living Planning Document (Phase 1 MVP Locked)  
**Core Entity Terminology:** Project  
**Primary Goal:** Master Rust (Backend) and Native Android (Kotlin \+ Jetpack Compose) by building a production-grade, multi-tenant collaborative finance platform on \$0, no-credit-card infrastructure.

# **1\. Project Goal & Long-Term Vision**

## **1.1 Product Overview**

CoShare is a multi-tenant group-finance and shared-venture platform. While consumer apps like Splitwise handle casual peer-to-peer dinner bills and enterprise ERPs like QuickBooks require formal accounting training, CoShare bridges the gap by wrapping an **audit-ready, double-entry financial ledger** inside a fast, intuitive mobile-first experience.

## **1.2 Mission & Vision**

* **Mission:** Eliminate financial friction, distrust, and spreadsheet errors in shared ventures and group investments by bringing institutional accounting accuracy and transparency to everyday partners.  
* **Vision:** Become the default operating system for collaborative wealth creation—scaling seamlessly from a 4-person agro-project to multi-share syndicates, asset pools, and managed ventures.

## **1.3 Long-Term Real-World Use Cases (The 5 Personas)**

Every architectural decision maps to five real-world group-finance scenarios. Phase 1 solves Case 1 completely while laying the exact database and RBAC foundation to unlock Cases 2–5 without schema rewrites:

1. **Tanvir — Shared Business (`shared_business`, Phase 1 Focus):** Four partners pool initial capital for farming or a small business. When the cash vault runs dry, partners pay for fertilizer, feed, and fuel out of personal pockets, log sales revenue, and need crystal-clear visibility into total contributions, cash held, and net positions—eventually supporting automated contra-offsetting against capital calls.  
2. **Farhan — Multi-Share Monthly Syndicate (Future Phase):** 24 batchmates pooling monthly funds for land with whole and fractional share multipliers (0.5, 1.0, 3.0), recurring billing, and an MFS/bank deposit proof verification queue.  
3. **Riyad — Seasonal Commodity Syndicate (Future Phase):** Short-term trading group with unequal capital weights requiring a strict 4-tier waterfall liquidation (External Debt \-\> Member Reimbursements \-\> Principal Return \-\> Pro-Rata Profit Split).  
4. **Nabil — Cash-Flow Asset Pool (Future Phase):** Commercial vehicle/asset co-owners needing automated maintenance sinking reserve withholding (e.g., 15% of rental revenue locked in a reserve vault).  
5. **Mahmud — Managed Venture (Future Phase):** Silent investors paired with an active operator needing recurring operator management fees deducted as operating expenses before net profit distribution.

# **2\. Current MVP Goal (Phase 1 Scope) & Business Rules**

## **2.1 Phase 1 MVP Goal**

Deliver a rock-solid, end-to-end Native Android app \+ Rust API covering Case 1 (**Shared Business**, `shared_business`) with zero-cost hosting:

* Authentication via **Google Sign-In only** (Jetpack Credential Manager) + editable profile (`PATCH /users/me` with Telegram-style country code + bio) and local app preferences (Light/Dark theme, Font Size, Biometric Lock, Default Feed View, Chat Style). Email/Phone \+ Password sign-in is deferred to Phase 2 (see 2.3).  
* Project creation (with cover photo, per-project `color_hex` theme, and optional `target_capital` / `target_end_date` financial plan) and two-way partner onboarding (invite link with Organizer approval + **in-app-only** email invite with Invite Preview—no mailing service in MVP).  
* Capital deposits and collection rounds (capital calls that credit partners who are ahead), expenses (Project Cash vs. My Own Pocket vs. Cash I Hold), income/sales (Project Cash vs. Held by Partner), and cash handovers to the vault—presented in plain, everyday language in the UI while posting double-entry lines under the hood.  
* Settlements: advance repayments, converting an advance into capital, partner-to-partner capital settlements, and profit distributions split by capital contributed.  
* Optional receipt photo uploads (compressed on Android, stored in Supabase Storage, with thumbnail preview before upload).  
* Compact **Memo** register (default) & **Cards** view with period/partner/type filters and live `In / Out` subtotals, plus real-time per-partner Contribution & Net Position summary.  
* Real-time Project Chat (WebSockets) with `Blended` (inline ledger events), `Bubbles`, and `Thread` styles, date/time stamps, and `Sent / Delivered / Seen by` read receipts.  
* Push notifications (FCM HTTP v1) for onboarding, ledger events, and chat.  
* Dynamic RBAC engine (seeded with **`Organizer`** and **`Partner`** system-default roles; custom roles created in the future React Web App) and an immutable Audit Trail.

## **2.2 Phase 1 Core Business Rules**

1. **Append-Only Double-Entry Ledger (No Direct Edits or Deletes) & Atomic Edit UX:**  
   * Every financial action posts a balanced Journal Entry (Sum of Debits \= Sum of Credits).  
   * Committed entries can never be updated or deleted (enforced by PostgreSQL triggers).  
   * Mistakes are corrected by posting a **Reversing Entry** referencing `reverses_entry_id` with a mandatory reason note.  
   * **Natural Edit UX (Atomic Reverse + Repost):** Tapping **Edit** on Entry Details opens the entry form pre-filled; saving runs a single PostgreSQL transaction that posts a reversing entry for the old record and posts the corrected entry.  
   * **Reversal Authorization:** Entry Creators can reverse/edit their own entries (`entry:reverse:own`); Project Organizers can reverse/edit any entry (`entry:reverse:any`). A unique constraint on `reverses_entry_id` prevents double-reversals, and every reversal triggers a push notification.  
   * Voided entries remain visible in the feed with a muted/strikethrough "Voided" badge.  
2. **Income Custody Tracking:**  
   * When logging sales/income, the member chooses: **Deposited to Project Cash Vault** (Dr 1010 Vault / Cr 4010 Sales Revenue) OR **Held by Me** (Dr 1030 Member Cash Custody / Cr 4010 Sales Revenue).  
   * Handing collected cash over to the shared pot posts a **Handover to Vault** entry (Dr 1010 Vault / Cr 1030 Member Cash Custody).  
   * A member holding sales cash can spend it directly on project costs with **Expense (Paid from Cash I'm Holding)** (Dr 5010 / Cr 1030), without a handover first.  
   * Member Net Position is defined in Rule 7.  
3. **Soft Member Departure / Removal:**  
   * `project_members` rows are never hard-deleted so historical receipts stay intact.  
   * Status transitions to `left` or `removed`, immediately revoking access, chat, and notifications. Historical balances remain visible under "Inactive / Former Members" until their Net Position (Rule 7) is settled to 0 through advance repayments, profit distributions or capital settlements.  
   * The Project Owner cannot leave without first transferring ownership or archiving the project.  
4. **Network Resilience via Idempotency Keys:**  
   * Android generates a UUID `idempotency_key` when opening the Add Entry form.  
   * PostgreSQL enforces `UNIQUE(project_id, idempotency_key)` on `journal_entries`. Retried requests safely return the existing entry (200 OK) without duplicate posting.  
5. **Immutable Audit Trail (Same-Transaction Atomicity):**  
   * Every governance and financial action writes an `audit_logs` row inside the exact same SQLx PostgreSQL transaction as the business write.  
   * `audit_logs` is append-only (database triggers block UPDATE/DELETE), uses PostgreSQL `now()` as the authoritative timestamp, and captures `before_state` / `after_state` JSONB snapshots.  
   * Snapshots reference people **by ID only**. Names, emails, phones and avatars are never copied into `audit_logs`, so account deletion (Rule 8) never conflicts with immutability.

6. **Offline-First Entries Are Never Rejected:**  
   * An entry recorded on the phone is a fact that already happened in the real world. The server always accepts it on sync, so the Room outbox never has a "rejected" state.  
   * **No balance checks:** the Project Cash Vault (1010) may go negative. A negative vault is shown as a **Vault Deficit** warning on the Summary tab, not blocked. Partners settle the deficit with a later capital deposit or handover.  
   * **Duplicates:** retries and double syncs resolve through `idempotency_key` (the existing entry is returned, 200 OK).  
   * **Membership changed while offline (Held for Owner Approval):** only members who are `active` at sync time can post directly to the ledger. If the author has since left or been removed, or the project was archived, the server does **not** post the entry and does **not** reject it. It stores it in `entry_submissions` with status `pending`, and notifies the Owner and the author.  
     * The Owner reviews it (amount, description, receipt photo, `client_recorded_at`) and approves it, which posts a normal journal entry linked back to the submission, or declines it with a mandatory reason.  
     * Every decision is written to `audit_logs` in the same transaction. The author is notified of the outcome, even after leaving.  
     * Why: a device's clock can't prove when an entry was really recorded offline, so a former member's backdated entry must never change the ledger without a human decision. Active members' entries post immediately as usual.  
   * **Three timestamps:** `occurred_on` (DATE the member says the transaction happened, defaults to today, may be in the past) orders the receipt feed. `client_recorded_at` (device time when the entry was logged) breaks ties. `created_at` (server `now()`) stays the authoritative posting time for the audit trail.  
   * **Receipt photos offline:** entries are immutable, so a photo can't be attached after posting. The Android outbox job uploads the photo first (signed upload URL, client-generated storage key) and posts the entry only after the upload succeeds. If the upload keeps failing, the entry stays queued on the phone (visible as "Waiting to upload photo") and is never posted without its photo unless the member removes the photo from the draft.  
   * **No server-only validation:** the Android client enforces the same input rules (positive amount, valid entry type and custody combination, required description) before saving to Room, so a synced entry can't fail validation. Server-side validation still runs as a safety net. A failure there is a bug to fix, never a user-facing rejection.

7. **Capital, Profit Sharing & Settlement:**  
   * **Profit and loss are split by capital contributed.** Each member's share = their Contributed Capital (3010) balance ÷ total Contributed Capital of all members, calculated at the moment of the summary or distribution.  
     * Known simplification: capital is not time-weighted, so a member who contributes late gets the same weight as one who contributed early. Collection rounds (below) keep capital close to equal in practice.  
   * **Out-of-pocket spending is the member's contribution** (changed in migration `202612130001`). It is posted Dr 5010 / Cr 3010 for that member, exactly like money put in the vault, so it counts toward their declared round and their profit share. Project Cash paying a member back (`advance_repayment`) is Dr 3010 / Cr 1010 and reduces what they have put in. Account 2010 is no longer created; existing balances were moved once with audited `advance_to_capital` entries.
   * **Collection rounds (capital calls):** the Owner creates a round with an amount per member (e.g. 10,000). Every active member's due in that round is the round amount; nothing is averaged. Dues are computed on read, never stored:  
     * A member's **contribution pool** is their net Contributed Capital (3010) movements since the first round: capital deposits, pocket spending, repayments (−), and member-to-member settlements received (−) or paid (+), excluding reversed entries. Everything a member has put in fills their **oldest unpaid round first**, then the next (a `capital_call_id` tag does not jump the queue). A round can be created for an earlier date and already closed, so earlier rounds can be recorded after the fact.  
     * The pool **fills rounds oldest-first**. For each round the member sees what they have paid, what is still owed (**carried in** from earlier rounds plus this round), and **to pay now**.  
     * Anything left after all rounds are covered is **extra**: it stays in the vault as the member's capital (it earns profit share, Rule 7) and is applied automatically to the next round. Nothing is refundable from the vault in Phase 1.  
     * A shortfall is not a ledger entry; it is a tracked amount that carries into the next round and is settled first.  
     * Example (round of 10k): Karim pays 12k, Tanvir pays 8k. Round 2 of 10k then asks Karim for 8k and Tanvir for 12k. If Tanvir instead hands Karim 2k in cash outside the app, they post a Capital Settlement (below) and both sit at exactly 10k, so round 2 asks each for 10k.  
     * Late joiners owe only rounds created after they joined. A leaving member's balance stays under Former Members and never rolls onto other partners.  
   * **Member-to-member settlement:** when members settle a capital gap in cash between themselves (outside the vault), post a **Capital Settlement** (Dr 3010 receiving member / Cr 3010 paying member). Only the member whose capital goes **down** (the one receiving the cash), or the Owner, can post it. No one can reduce someone else's capital on their own.  
   * **Advance repayment:** paying a member back from the vault posts Dr 2010 (member) / Cr 1010.  
   * **Profit distribution:** paying a member their profit share from the vault posts Dr 3020 Member Drawings (member) / Cr 1010. Owner only (`entry:distribute`). The app suggests each member's amount from the profit split.  
   * **Member Net Position (Summary tab, computed, never stored):**  
     * `Capital` = 3010 balance for the member  
     * `Profit Share` = (Capital ÷ total Capital) × (Sales Revenue 4010 − Operational Expenses 5010)  
     * `Drawings` = 3020 balance for the member  
     * `Advances Owed` = 2010 balance for the member  
     * `Cash Held` = 1030 balance for the member  
     * **`Net Position = Capital + Profit Share − Drawings + Advances Owed − Cash Held`**, i.e. what the member would receive if the project were wound up today.  
     * Also shown: **Capital Gap** = member's Capital − average Capital.  
   * **Who Has Put In What (Summary tab):** a plain list of each member's total Contributed Capital. There are no ahead / behind labels outside collection rounds; comparisons only appear per round (paid, owed, extra).  
     * Members settle cash gaps among themselves, outside the app, and record what actually happened with a **Capital Settlement** (Dr 3010 receiving member / Cr 3010 paying member) or a normal Capital Deposit. The app never decides who pays whom.  
     * A settlement can be partial; the receiving member posts it (or the Owner). The entry form previews both members' positions before saving.  
   * A former member is fully settled when their Net Position is 0 (Rule 3).

8. **Account Deletion (Google Play requirement):**  
   * `DELETE /users/me` anonymises the user instead of deleting the row: `full_name` becomes "Deleted user", `email` / `phone` / `avatar_url` / `password_hash` are set to NULL, `deleted_at` is set, and their `user_auth_providers`, `user_devices` and `refresh_tokens` rows are removed.  
   * Ledger lines, chat messages and audit logs keep the user ID, so every project's books stay balanced and readable.  
   * A user who is the Owner of an active project must transfer ownership or archive it first. Outstanding balances stay visible under "Inactive / Former Members" as "Deleted user".

## **2.3 Deferred to Phase 2**

* **Email/Phone \+ Password Sign-In (with verification):**  
  * Accounts created with email or phone stay unverified, and cannot receive direct invites or join projects, until verified by a one-time code (email OTP / SMS OTP).  
  * Password reset via the same verified channel.  
  * Argon2id password hashing (`argon2` crate); `users.phone` and `users.password_hash` are already nullable in the Phase 1 schema, so no breaking migration is needed. Phase 2 adds a verification-codes table and `email_verified_at` / `phone_verified_at` columns.  
  * Account linking: a verified email matching an existing Google account links to the same `users` row instead of creating a duplicate.  
  * Open question: SMS OTP has a per-message cost in Bangladesh, which conflicts with the \$0 infrastructure goal. Pick a provider (or ship email-only first) before Phase 2 starts.

## **2.4 Two-Stage MVP Delivery Strategy (Phase 1A: Supabase → Phase 1B: Rust Cutover)**

To ship to real users within **one day** while keeping the long-term Rust architecture intact, Phase 1 is delivered in two stages over the **exact same 16-table PostgreSQL schema**:

* **Phase 1A (Day-1 Launch — Android + Supabase):**  
  * **Database & Double-Entry Logic:** Run the full 16-table PostgreSQL schema, immutability triggers, and deferred balance trigger directly on **Supabase Postgres**. All ledger-mutating operations (`create_project`, `post_ledger_entry`, `edit_ledger_entry`, `reverse_ledger_entry`, `create_capital_call`, `get_project_summary`) execute inside PostgreSQL `SECURITY DEFINER` RPC functions—never via raw client inserts into `journal_entry_lines`.  
  * **Auth & Identity Mapping:** Supabase Google Auth handles sign-in and immediately syncs/preserves `public.users` and `public.user_auth_providers` (`provider = 'google'`, immutable Google `sub`), so user IDs remain identical across the cutover.  
  * **Media & Realtime:** Supabase Storage handles receipt/cover photos; Supabase Realtime (`Postgres Changes` on `project_messages`) powers live chat.  
  * **Android Clean Boundary:** ViewModels and Compose screens depend only on Repository interfaces (`AuthRepository`, `ProjectRepository`, `LedgerRepository`, `ChatRepository`), backed by Supabase DataSources in Phase 1A.
* **Phase 1B (Rust Backend Cutover):**  
  * Stand up the Rust (`axum` + `sqlx`) API and migrate Supabase Postgres data directly (`pg_dump` / restore) into Neon PostgreSQL with zero schema changes.  
  * Swap Android's DataSource implementations from Supabase SDK to Ktor REST + WebSockets behind the same Repository interfaces—zero UI or ViewModel rewrites.

# **3\. Chosen Tech Stack, Zero-Card Hosting & Exact Dependencies**

## **3.1 Zero-Cost, No-Credit-Card Infrastructure**

| Component | Provider & Plan | Implementation Details |
| :---- | :---- | :---- |
| **Database** | Neon PostgreSQL (Free Tier) | Serverless Postgres with Row-Level Security (RLS) support. |
| **Backend API** | Render (Free Web Service) | Compiled Rust binary (note \~30–50s cold start after 15 min inactivity). |
| **Media Storage** | Supabase Storage (Free Tier) | 1 GB storage, 5 GB egress, no card required. Local Android compression (\~150–250 KB) with direct presigned URLs. |
| **Push Notifications** | Firebase Cloud Messaging | FCM HTTP v1 (free, no card required, authenticated via Service Account JSON). |

## **3.2 Rust Backend Dependencies (`Cargo.toml`)**

* **Web & WebSockets:** `axum` 0.8.9 (with `ws` feature) — macro-free routing and native WebSocket support for real-time project chat.  
* **Async Runtime:** `tokio` 1.x (`full`) — powers async I/O, `tokio::sync::broadcast` in-memory chat rooms, and background `tokio::spawn` FCM push tasks.  
* **Middleware:** `tower-http` 0.6.x — CORS (ready for future React web portal), tracing, and compression.  
* **Database:** `sqlx` 0.9.1 (`postgres`, `runtime-tokio`, `tls-rustls`, `uuid`, `chrono`, `rust_decimal`, `json`, `migrate`) — compile-time checked raw SQL queries and ACID transactions.  
* **Financial Math:** `rust_decimal` 1.x (`serde`, `db-postgres`) — maps to PostgreSQL `NUMERIC(15,2)`. Floating-point types (`f32`/`f64`) are strictly forbidden for money.  
* **Serialization:** `serde` & `serde_json` 1.x — JSON payloads, WebSocket frames, and `audit_logs` JSONB snapshots.  
* **Auth & Security:** `jsonwebtoken` (issuing CoShare access/refresh JWTs and verifying Google OAuth ID tokens). `argon2` (Argon2id password hashing) is added in Phase 2 with email/phone sign-in.  
* **HTTP Client:** `reqwest` 0.12.x (`json`, `rustls-tls`) — Google JWKS fetching, Supabase Storage presigned URLs, and FCM HTTP v1 calls.  
* **IDs & Time:** `uuid` (`v4`, `v7`, `serde`) \+ `chrono` — time-ordered UUIDv7 primary keys for optimal PostgreSQL B-tree index performance.  
* **Observability & Config:** `thiserror`, `tracing`, `tracing-subscriber`, and `dotenvy`.

## **3.3 Native Android Dependencies (Kotlin 2.2+ with KSP & Gradle Version Catalog)**

* **UI Toolkit:** `androidx.compose:compose-bom` 2026.11.01 (Material 3, Foundation, Animation).  
* **Navigation:** `androidx.navigation:navigation-compose` (type-safe Compose navigation).  
* **Dependency Injection:** `com.google.dagger:hilt-android` 2.57.1 (with KSP).  
* **Local Persistence (Offline-First):** `androidx.room:room-ktx` 2.8.5 (with KSP) \+ `androidx.work:work-runtime-ktx` for offline receipt drafting and background sync.  
* **Networking & WebSockets:** Ktor Client 3.6.2 (`ktor-client-okhttp`, `websockets`, `content-negotiation`) \+ `kotlinx-serialization-json` (unified client for REST \+ real-time WebSockets).  
* **Auth & Secure Storage:** `androidx.credentials` \+ `googleid` (Jetpack Credential Manager for Sign in with Google) \+ `androidx.datastore:datastore-preferences` (Keystore-backed JWT storage).  
* **Camera & Media:** `CameraX` (in-app receipt capture & local compression) \+ `Coil 3` (`coil-compose`) for async image loading.  
* **Push Notifications:** `firebase-messaging-ktx` (via Firebase BoM).

# **4\. Database Architecture & 16-Table PostgreSQL Schema Blueprint**

## **4.1 Global Database Guardrails**

* **Multi-Tenant Isolation (Decision Locked):** All project-owned tables are scoped by `project_id` and enforced in the Rust service/middleware layer on every query and transaction (instead of DB-session `SET LOCAL` RLS, which keeps Neon/SQLx connection pooling fast and simple). Future Phase 2+ organization-level grouping can add a nullable `organization_id` on `projects` without breaking Phase 1 tables.  
* **Concurrency Safety:** All ledger-mutating transactions run in strict ACID blocks with explicit row locking (`SELECT ... FOR UPDATE`).  
* **Immutability Triggers:** `BEFORE UPDATE OR DELETE` triggers on `journal_entries`, `journal_entry_lines`, and `audit_logs` abort any mutation attempt.  
* **Balanced Entries:** a deferred constraint trigger rejects any COMMIT where an entry's debits ≠ credits (see `journal_entry_lines`).

## **4.2 Complete 16-Table Schema**

```
+-----------------------------------------------------------------------------------+
|                                 IDENTITY & DEVICES                                |
+-----------------------+----------------------------------+------------------------+
| users                 | user_auth_providers              | user_devices           |
| refresh_tokens        |                                  |                        |
+-----------------------+----------------------------------+------------------------+

+-----------------------------------------------------------------------------------+
|                              PROJECTS & DYNAMIC RBAC                              |
+-----------------------+----------------------------------+------------------------+
| projects              | permissions                      | project_roles          |
| project_members       | project_role_permissions         |                        |
+-----------------------+----------------------------------+------------------------+

+-----------------------------------------------------------------------------------+
|                            DOUBLE-ENTRY FINANCIAL LEDGER                          |
+-----------------------+----------------------------------+------------------------+
| accounts              | journal_entries                  | journal_entry_lines    |
| entry_submissions     | capital_calls                    |                        |
+-----------------------+----------------------------------+------------------------+

+-----------------------------------------------------------------------------------+
|                            REAL-TIME CHAT & GOVERNANCE AUDIT                      |
+----------------------------------+------------------------------------------------+
| project_messages                 | audit_logs                                     |
+----------------------------------+------------------------------------------------+
```

### **Identity & Devices**

1. **`users`**  
   * `id` (UUIDv7 PK), `email` (TEXT UNIQUE NULL), `phone_country_code` (TEXT NULL — e.g. `'+880'`), `phone` (TEXT UNIQUE NULL), `password_hash` (TEXT NULL — Argon2id), `full_name` (TEXT NOT NULL), `bio` (TEXT NULL), `avatar_url` (TEXT NULL), `created_at` (TIMESTAMPTZ DEFAULT now()), `updated_at` (TIMESTAMPTZ).  
   * Added column: `deleted_at` (TIMESTAMPTZ NULL — set when the account is anonymised, Rule 8).  
   * Constraint: `CHECK (deleted_at IS NOT NULL OR email IS NOT NULL OR phone IS NOT NULL)`.  
   * Phase 1: every user signs in with Google, so `email` is always set (from the verified Google ID token) and `password_hash` stays NULL (`phone_country_code`, `phone`, and `bio` are optional profile fields editable via `PATCH /users/me`).
2. **`user_auth_providers`**  
   * `id` (UUIDv7 PK), `user_id` (UUID FK \-\> `users.id`), `provider` (TEXT NOT NULL — e.g., `'google'`), `provider_user_id` (TEXT NOT NULL — immutable `sub` claim), `created_at` (TIMESTAMPTZ DEFAULT now()).  
   * Constraint: `UNIQUE(provider, provider_user_id)`.  
3. **`user_devices`**  
   * `id` (UUIDv7 PK), `user_id` (UUID FK \-\> `users.id`), `fcm_token` (TEXT UNIQUE NOT NULL), `platform` (TEXT NOT NULL — `'android'`, `'ios'`, `'web'`), `updated_at` (TIMESTAMPTZ DEFAULT now()).
4. **`refresh_tokens`** *(Session Revocation)*  
   * `id` (UUIDv7 PK), `user_id` (UUID FK \-\> `users.id`), `token_hash` (TEXT UNIQUE NOT NULL — SHA-256 of the token; the raw token is never stored), `family_id` (UUID NOT NULL — all rotations from one sign-in), `expires_at` (TIMESTAMPTZ NOT NULL), `revoked_at` (TIMESTAMPTZ NULL), `replaced_by` (UUID NULL FK \-\> `refresh_tokens.id`), `created_at` (TIMESTAMPTZ DEFAULT now()).  
   * Rotation: each `/auth/refresh` revokes the presented token and issues a new one. If an already-revoked token is presented again (a stolen copy), the whole `family_id` is revoked and the user must sign in again. Logout and account deletion revoke all of the user's tokens.  
   * Access tokens stay short-lived (≈15 min) and carry only `user_id`; project access is still checked live, so removing a member takes effect immediately.

### **Projects & Dynamic RBAC**

5. **`projects`**  
   * `id` (UUIDv7 PK), `name` (TEXT NOT NULL), `description` (TEXT NULL), `project_type` (TEXT NOT NULL DEFAULT `'shared_business'` — future: `'monthly_pool'`, `'seasonal_trade'`, `'shared_asset'`, `'managed_business'`), `currency` (TEXT NOT NULL DEFAULT `'BDT'`), `color_hex` (TEXT NOT NULL DEFAULT `'#0891B2'`), `cover_photo_key` (TEXT NULL — storage key, served via signed URL), `target_capital` (NUMERIC(15,2) NULL — optional planning goal), `target_end_date` (DATE NULL — optional cycle end date), `settings` (JSONB NOT NULL DEFAULT `'{"profit_split":"pro_rata_capital"}'`), `invite_code` (TEXT UNIQUE NOT NULL), `status` (TEXT NOT NULL DEFAULT `'active'` — `'active'`, `'archived'`), `created_by` (UUID FK \-\> `users.id`), `created_at` (TIMESTAMPTZ DEFAULT now()).  
6. **`permissions`** *(Global, System-Seeded)*  
   * `id` (UUID PK), `key` (TEXT UNIQUE NOT NULL), `description` (TEXT NOT NULL), `module` (TEXT NOT NULL).  
7. **`project_roles`** *(Project-Scoped — seeded with `Organizer` & `Partner`; custom roles added via React Web App)*  
   * `id` (UUIDv7 PK), `project_id` (UUID FK \-\> `projects.id`), `name` (TEXT NOT NULL), `is_system_default` (BOOLEAN NOT NULL DEFAULT false), `created_at` (TIMESTAMPTZ DEFAULT now()).  
   * Constraint: `UNIQUE(project_id, name)`.  
8. **`project_role_permissions`**  
   * `role_id` (UUID FK \-\> `project_roles.id`), `permission_id` (UUID FK \-\> `permissions.id`).  
   * Primary Key: `(role_id, permission_id)`.  
9. **`project_members`**  
   * `id` (UUIDv7 PK), `project_id` (UUID FK \-\> `projects.id`), `user_id` (UUID FK \-\> `users.id`), `role_id` (UUID FK \-\> `project_roles.id`), `status` (TEXT NOT NULL — `'pending_approval'`, `'invited'`, `'active'`, `'rejected'`, `'left'`, `'removed'`), `last_read_message_id` (UUID NULL — powers Chat "Seen by" read receipts), `joined_at` (TIMESTAMPTZ NULL), `created_at` (TIMESTAMPTZ DEFAULT now()).  
   * Constraint: `UNIQUE(project_id, user_id)`. Backend enforces that `role_id` belongs to the same `project_id`.

### **Double-Entry Financial Ledger**

10. **`accounts`** *(Auto-Seeded Chart of Accounts per Project)*  
   * `id` (UUIDv7 PK), `project_id` (UUID FK \-\> `projects.id`), `code` (TEXT NOT NULL), `name` (TEXT NOT NULL), `account_type` (TEXT NOT NULL — `'asset'`, `'liability'`, `'equity'`, `'revenue'`, `'expense'`), `normal_balance` (TEXT NOT NULL — `'debit'`, `'credit'`).  
   * Constraint: `UNIQUE(project_id, code)`.  
   * **Phase 1 Seeded Accounts:**  
     * `1010` Project Cash Vault (Asset, Debit)  
     * `1030` Member Cash Custody (Asset, Debit — sales cash held by a member)  
     * `2010` Member Advances Payable (Liability, Credit — out-of-pocket spending owed back)  
     * `3010` Contributed Capital (Equity, Credit — capital deposits and converted advances; drives the profit split)  
     * `3020` Member Drawings (Equity, Debit — profit distributions paid out to a member)  
     * `4010` Sales Revenue (Revenue, Credit)  
     * `5010` Operational Expenses (Expense, Debit)  
11. **`journal_entries`** *(Immutable Transaction Header)*  
    * `id` (UUIDv7 PK), `project_id` (UUID FK \-\> `projects.id`), `entry_type` (TEXT NOT NULL — `'capital_deposit'`, `'expense'`, `'income'`, `'handover'`, `'advance_repayment'`, `'advance_to_capital'`, `'capital_settlement'`, `'profit_distribution'`, `'reversal'`), `description` (TEXT NOT NULL), `occurred_on` (DATE NOT NULL — when the transaction happened), `photo_key` (TEXT NULL — Supabase Storage object key, never a URL; photos are served through short-lived signed download URLs), `capital_call_id` (UUID NULL FK \-\> `capital_calls.id`), `idempotency_key` (UUID NOT NULL), `reverses_entry_id` (UUID NULL FK \-\> `journal_entries.id`), `reversal_reason` (TEXT NULL), `created_by` (UUID FK \-\> `users.id`), `client_recorded_at` (TIMESTAMPTZ NOT NULL — device time the entry was logged, possibly offline), `review_flag` (TEXT NULL — `'vault_overdrawn'`), `submission_id` (UUID NULL UNIQUE FK \-\> `entry_submissions.id` — set when posted via Owner approval), `created_at` (TIMESTAMPTZ DEFAULT now() — server posting time).  
    * Constraints: `UNIQUE(project_id, idempotency_key)` and `UNIQUE(reverses_entry_id)` (prevents double-reversals). A reversal entry can't itself be reversed (checked by trigger); to redo a voided entry, post a new one.  
12. **`journal_entry_lines`** *(Immutable Double-Entry Math)*  
    * `id` (UUIDv7 PK), `journal_entry_id` (UUID FK \-\> `journal_entries.id`), `account_id` (UUID FK \-\> `accounts.id`), `member_id` (UUID NULL FK \-\> `users.id`), `debit` (NUMERIC(15,2) NOT NULL DEFAULT 0), `credit` (NUMERIC(15,2) NOT NULL DEFAULT 0).  
    * Constraint: `CHECK (debit >= 0 AND credit >= 0 AND NOT (debit > 0 AND credit > 0))`.
    * Balance enforcement: a `DEFERRABLE INITIALLY DEFERRED` constraint trigger checks at COMMIT that each journal entry's lines sum to equal debits and credits, and that it has at least two lines. An unbalanced entry can't be committed even if application code has a bug.  
13. **`capital_calls`** *(Collection Rounds — see Rule 7)*  
    * `id` (UUIDv7 PK), `project_id` (UUID FK \-\> `projects.id`), `title` (TEXT NOT NULL), `amount_per_member` (NUMERIC(15,2) NOT NULL CHECK \> 0), `due_on` (DATE NULL), `member_dues` (JSONB NOT NULL — immutable snapshot `[{member_id, capital_before, due}]` taken at creation), `status` (TEXT NOT NULL DEFAULT `'open'` — `'open'`, `'closed'`), `created_by` (UUID FK \-\> `users.id`), `created_at` (TIMESTAMPTZ DEFAULT now()).  
    * Paid-so-far per member is computed from Capital Deposits / Advance → Capital entries linked by `capital_call_id`, never stored.  

### **Real-Time Chat & Governance Audit**

14. **`project_messages`**  
    * `id` (UUIDv7 PK), `project_id` (UUID FK \-\> `projects.id`), `sender_id` (UUID FK \-\> `users.id`), `message_type` (TEXT NOT NULL DEFAULT `'text'` — `'text'`, `'ledger_event'`), `content` (TEXT NOT NULL), `referenced_entry_id` (UUID NULL FK \-\> `journal_entries.id`), `created_at` (TIMESTAMPTZ DEFAULT now()).  
15. **`entry_submissions`** *(Held Offline Entries Awaiting Owner Approval — see Rule 6)*  
    * `id` (UUIDv7 PK), `project_id` (UUID FK \-\> `projects.id`), `submitted_by` (UUID FK \-\> `users.id`), `idempotency_key` (UUID NOT NULL), `payload` (JSONB NOT NULL — the exact entry request: type, custody, amount, description, photo key), `client_recorded_at` (TIMESTAMPTZ NOT NULL), `hold_reason` (TEXT NOT NULL — `'author_inactive'`, `'project_archived'`), `status` (TEXT NOT NULL DEFAULT `'pending'` — `'pending'`, `'approved'`, `'declined'`), `decided_by` (UUID NULL FK \-\> `users.id`), `decision_reason` (TEXT NULL — required when declined), `decided_at` (TIMESTAMPTZ NULL), `created_at` (TIMESTAMPTZ DEFAULT now()).  
    * Constraint: `UNIQUE(project_id, idempotency_key)`. The entries endpoint checks both `journal_entries` and `entry_submissions` for the key, so a retried sync returns the existing entry or submission.  
    * Trigger: `payload`, `submitted_by` and `client_recorded_at` are immutable; `status` can only move `pending` → `approved` / `declined`, once. The row is never deleted.  
16. **`audit_logs`** *(Immutable Governance & Financial Audit Trail)*  
    * `id` (UUIDv7 PK), `project_id` (UUID NULL FK \-\> `projects.id`), `actor_id` (UUID FK \-\> `users.id`), `action` (TEXT NOT NULL), `entity_type` (TEXT NOT NULL), `entity_id` (UUID NOT NULL), `before_state` (JSONB NULL), `after_state` (JSONB NULL), `metadata` (JSONB NOT NULL DEFAULT '{}'), `created_at` (TIMESTAMPTZ DEFAULT now()).

## **4.3 Phase 1 Atomic RBAC Permission Dictionary**

JWTs carry only `user_id`. Every protected endpoint verifies permissions live against the database, and GET /projects/{project\_id} returns my\_permissions: Vec\<String\> for UI gating:

* `project:update` — Edit project name, description, cover photo, color scheme, target capital/date (Organizer)  
* `project:archive` — Archive/close project (Organizer)  
* `member:invite` — Generate invite links & send in-app invites (Organizer)  
* `member:approve` — Approve/reject join requests (Organizer)  
* `member:remove` — Remove a partner from the project (Organizer)  
* `role:manage` — Create/edit custom roles & assign roles (Organizer — React Web App / Phase 2 UI)  
* `entry:create:personal` — Log out-of-pocket expenses & income held by self (Organizer, Partner)  
* `entry:create:vault` — Log expenses/income directly against Project Cash Vault (Organizer, Partner)  
* `entry:reverse:own` — Void/reverse/edit entries created by self (Organizer, Partner)  
* `entry:reverse:any` — Void/reverse/edit any partner's entry (Organizer)  
* `chat:send` — Send messages & attach receipts in project chat (Organizer, Partner)  
* `audit:view` — View immutable project audit log (Organizer, Partner)  
* `entry:approve_held` — Approve/decline offline entries held for review (Organizer)  
* `capital_call:manage` — Create and close collection rounds (Organizer)  
* `entry:distribute` — Pay out profit distributions from the vault (Organizer)

## **4.4 Phase 1 Double-Entry Mapping Matrix**

| Transaction Type | Debit (Dr) Account | Credit (Cr) Account | Additional Logic / Constraints |
| :---- | :---- | :---- | :---- |
| **Capital Deposit** | `1010 Project Cash Vault` | `3010 Contributed Capital` | Attributed to member\_id. Optional `capital_call_id`. |
| **Expense (Paid from Cash I'm Holding)** | `5010 Operational Expenses` | `1030 Member Cash Custody` | Attributed to member\_id. |
| **Advance Repayment** | `2010 Member Advances Payable` | `1010 Project Cash Vault` | Attributed to member\_id. No balance check. |
| **Advance → Capital** | `2010 Member Advances Payable` | `3010 Contributed Capital` | Same member\_id on both lines. Only that member can post it. |
| **Capital Settlement (member to member)** | `3010` (receiving member) | `3010` (paying member) | Cash changes hands outside the vault. Posted by the receiving member or the Owner. |
| **Profit Distribution** | `3020 Member Drawings` | `1010 Project Cash Vault` | Owner only (`entry:distribute`). Suggested amount from the capital-weighted profit split. |
| **Expense (Personal Pocket)** | `5010 Operational Expenses` | `3010 Contributed Capital` (that member) | Counts as the member's contribution; may be tagged to a collection round. |
| **Expense (Project Vault)** | `5010 Operational Expenses` | `1010 Project Cash Vault` | No balance check (offline-first). Vault may go negative and shows a Vault Deficit warning; flagged `vault_overdrawn`. |
| **Income (Deposited to Vault)** | `1010 Project Cash Vault` | `4010 Sales Revenue` | Direct vault increase. |
| **Income (Held by Member)** | `1030 Member Cash Custody` | `4010 Sales Revenue` | Attributed to member\_id. |
| **Cash Handover to Vault** | `1010 Project Cash Vault` | `1030 Member Cash Custody` | Clears custody for member\_id. |
| **Reversing Entry** | *Mirrors original Credits* | *Mirrors original Debits* | Linked via reverses\_entry\_id. |

# **5\. Phase 1 API Inventory & Native Android Screen Map**

## **5.1 REST & WebSocket API Endpoints (`/api/v1`)**

### **Auth & Devices**

* `POST /auth/google` — Verify Google Credential Manager ID Token; create the user on first sign-in; issue CoShare JWTs.  
* *(Phase 2: `POST /auth/register`, `POST /auth/login`, `POST /auth/verify`, `POST /auth/password-reset` for email/phone sign-in.)*  
* `POST /auth/refresh` — Rotate the refresh token (reuse detection per `refresh_tokens`).  
* `POST /auth/logout` — Revoke the current refresh token family.  
* `PATCH /users/me` — Update profile (`full_name`, `phone_country_code`, `phone`, `bio`, `avatar_url`).  
* `PUT /users/me/devices` — Upsert FCM token in `user_devices`.  
* `DELETE /users/me` — Anonymise the account (Rule 8).

### **Projects & Membership**

* `GET /projects` — List active/archived projects, `portfolio_net_position`, and pending in-app invites (with preview summary & partner roster).  
* `POST /projects` — Create project (`project_type`, `color_hex`, optional `target_capital`, `target_end_date`, `settings`; seeds Chart of Accounts, `Organizer`/`Partner` roles, audit log).  
* `GET /projects/{project_id}` — Project details, cover photo, theme, financial plan, partners roster, and `my_permissions`.  
* `PATCH /projects/{project_id}` — Update name, description, cover photo, `color_hex`, `target_capital`, or `target_end_date` (`project:update`).  
* `POST /projects/{project_id}/invites` — Generate/refresh invite link or send in-app invite by registered Google email (`member:invite`; no mailing in MVP).  
* `POST /projects/join/{invite_code}` — Request to join via invite link (`pending_approval` \+ notify Organizer).  
* `POST /projects/{project_id}/members/{member_id}/respond` — Organizer approves/rejects join request (`member:approve`) or partner accepts/declines in-app invite.  
* `DELETE /projects/{project_id}/members/{member_id}` — Soft leave or remove partner (`member:remove`).  
* `POST /projects/{project_id}/transfer-ownership` — Move the `Organizer` role to another active partner (current Organizer only).  
* `POST /projects/{project_id}/archive` — Archive the project (`project:archive`).

### **Ledger, Contributions & Media**

* `POST /uploads/presign` — Short-lived Supabase Storage signed upload URL for a client-generated object key.  
* `GET /projects/{project_id}/photos/{photo_key}` — Redirect to a short-lived signed download URL (project partners only).  
* `GET /projects/{project_id}/summary` — Vault balance (with deficit warning), Capital Goal progress, total revenue/expenses, profit or loss, and per partner: Capital, Profit Share, Drawings, Advances Owed, Cash Held, Net Position, Capital Gap (ahead/behind the average; the server makes no pairing suggestions, Rule 7).  
* `POST /projects/{project_id}/capital-calls` — Create a collection round and snapshot each partner's due (`capital_call:manage`).  
* `GET /projects/{project_id}/capital-calls` — Rounds with due / paid / remaining per partner.  
* `POST /projects/{project_id}/capital-calls/{call_id}/close` — Close a round (`capital_call:manage`).  
* `GET /projects/{project_id}/entries` — Cursor-paginated ledger feed supporting Memo/Cards views, filters (`?from=&to=&member_id=&entry_type=&custody=&include_voided=`), and filtered `total_in` / `total_out` subtotals.  
* `POST /projects/{project_id}/entries` — Create any entry type in 4.4 (requires `idempotency_key`, `occurred_on` and `client_recorded_at`). Never rejects (see Rule 6): active partners' entries post immediately (no balance check); entries from authors no longer active, or into an archived project, return `202 Accepted` as a held `entry_submission`. Also emits an inline `ledger_event` message for Blended Chat. Anyone else gets `403`.  
* `GET /projects/{project_id}/entry-submissions` — Held entries awaiting approval (`entry:approve_held`); the author can see their own.  
* `POST /projects/{project_id}/entry-submissions/{submission_id}/decide` — Approve (posts the journal entry) or decline with a mandatory reason (`entry:approve_held`).  
* `POST /projects/{project_id}/entries/{entry_id}/edit` — Atomic Edit: in one transaction, reverses the old entry (`Voided (Edited)`) and posts the corrected entry (`entry:reverse:own` or `entry:reverse:any`).  
* `POST /projects/{project_id}/entries/{entry_id}/reverse` — Post formal reversing entry with mandatory reason note.

### **Real-Time Chat & Audit Trail**

* `GET /projects/{project_id}/messages` — Paginated chat history & reconnect catch-up (`?after={last_message_id}`), including `read_by` status.  
* `POST /projects/{project_id}/messages/read` — Update `last_read_message_id` for "Seen by" receipts.  
* `GET /ws/projects/{project_id}/chat` — Authenticated Axum WebSocket upgrade for real-time messaging (`chat:send`).  
* `GET /projects/{project_id}/audit-logs` — Paginated, read-only immutable activity log (`audit:view`).

## **5.2 Native Android Screen Inventory & Design System (`Docs/mockups/coshare_mvp_mockup.html`)**

* **Brand & Visual System:** Core Royal Violet (`#7C3AED` → `#A855F7`), **Deal + Growth** App Icon, per-project selectable `color_hex`, Light (`#F6F7FB` / `#FFFFFF`) and Soft Obsidian Dark (`#121622` / `#1A2030`) themes, `Inter`/`Roboto` + `JetBrains Mono` + `tnum` numerals, and unified `core/ui` + `feature/*` Jetpack Compose components.

1. **Onboarding & Sign In:** 3-step visual carousel (**Cards** → **Orbit** → **Split Donut**) with `Skip` / `Back` / `Next` and **Continue with Google** (Credential Manager).  
2. **Home (Ventures) & Invite Preview:** Attention-needed in-app invite banner above **Total Net Position** (tapping opens **Invite Preview** with cover, financial plan, and current partners before accepting), elevated venture cards, and docked `Join via Code` / `+ New Project`.  
3. **Create / Edit Project:** Cover photo banner, name, description, currency (`BDT`), optional Financial Plan (`Target Capital`, `Target End Date`, `Pro-rata split`), and compact circular color swatch grid + custom color picker.  
4. **Project Details, Partners & Roles (`4` & `4b`):** Overview card, in-app invite options (`Copy Link` + registered email invite), pending join requests, partner roster with share %, `Roles & Permissions` RBAC matrix (`Organizer` vs. `Partner`), and Audit Log link.  
5. **Project Dashboard (3-Tab Hub):**  
   * **Summary:** Project-themed Vault hero card (with deficit warning), Capital Goal progress bar, Collection Rounds with `Pay Due`, **Ahead / Behind** capital balancing, and per-partner Net Position.  
   * **Feed (Memo | Cards):** Compact **Memo** register (default) or **Cards** view with `CoShareBottomSheetPicker` filters (Time Period, Partner, Entry Type) and live `In / Out` subtotals.  
   * **Chat:** `Blended` (default, with clickable inline ledger events), `Bubbles`, or `Thread` styles, date separators, timestamps, and `Sent / Delivered / Seen by` receipts.  
6. **Entry Details (`6b`):** Full amount, source/custody, note, receipt photo preview, **`Edit`** (atomic reverse + repost), **`Void / Reverse`**, and **`Discuss in Chat`**.  
7. **Add Entry (`7. Record Money`):** Plain-language actions (*Put Money In*, *Paid for Project*, *Sold / Earned*, *Gave Cash to Pool*, *Got Paid Back*, *Partner Paid Me*, *Share Profit*), decimal amount input + quick-add chips, context-aware source picker (`CoShareBottomSheetPicker`), multiline note, and receipt photo thumbnail preview.  
8. **Profile & App Settings (`9`):** Avatar header, inline **Edit Profile** (with Telegram-style selectable country code + bio), interactive switches (**Dark Mode**, **Push Notifications**, **Biometric App Lock**, **Font Size: Small/Medium/Large**, **Default Feed View**, **Chat Style**), and **Sign Out** / **Delete Account** buttons.
