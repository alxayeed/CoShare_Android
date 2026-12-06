# CoShare (Android)

**CoShare** is a native Android client for a multi-tenant collaborative finance and shared-venture platform. It wraps an audit-ready, double-entry financial ledger inside a plain-language mobile experience—built to eliminate spreadsheet errors and financial friction among business partners.

> **Status:** Early scaffolding / Phase 1 MVP in active development.

---

## Core Phase 1 Features (Planned)

* **Google Sign-In & Profile:** Passwordless authentication via Jetpack Credential Manager, editable profile, and local preferences (Light & Soft Obsidian Dark theme, font scaling, biometric app lock).
* **Shared Projects & Two-Way Invites:** Create projects with cover photos, per-project accent themes (`color_hex`), and optional capital goals; join via invite codes or in-app invite previews with Organizer approval.
* **Plain-Language Double-Entry Ledger:** Log capital deposits, collection rounds (capital calls), out-of-pocket expenses, project vault expenses, sales income (vault vs. partner custody), cash handovers, advance repayments/conversions, partner-to-partner capital settlements, and profit distributions.
* **Offline-First Outbox & Receipt Photos:** Record entries offline with UUID `idempotency_key` deduplication, local receipt photo compression, and background WorkManager sync.
* **Real-Time Summaries & Feed:** Live vault balance (with deficit warnings), capital goal progress, **Ahead / Behind** capital balancing, per-partner net position, **Memo** & **Cards** ledger views, and live filtered subtotals.
* **Project Chat & Audit Trail:** Real-time project chat (`Blended` with inline ledger events, `Bubbles`, and `Thread` views), read receipts, FCM push notifications, dynamic RBAC permissions, and an immutable audit log.

---

## Tech Stack

* **Language & UI:** Kotlin, Jetpack Compose (Material 3), Edge-to-Edge
* **Navigation:** Jetpack Navigation 3 (`androidx.navigation3`)
* **Architecture:** Single-module Clean Architecture + MVVM (`domain/`, `data/local/` + `data/remote/`, `core/`, `feature/`)
* **Local Persistence & Sync:** Room, Preferences DataStore, Android Keystore + Tink, WorkManager
* **Backend Integration:**
  * **Phase 1A:** Supabase (Postgres RPCs, Auth, Storage, Realtime)
  * **Phase 1B:** Rust (`axum` + `sqlx`) REST + WebSockets via Ktor Client
* **Media & Notifications:** CameraX, Coil 3, Firebase Cloud Messaging (HTTP v1)

---

## Project Documentation

* [Master Plan & Engineering Blueprint (Phase 1 MVP)](docs/CoShare_%20Master%20Plan%20&%20Engineering%20Blueprint%20(Phase%201%20MVP).md)
* [Native Android Architecture & Engineering Guide](docs/CoShare%20Android%20Architecture%20&%20Engineering%20Guide.md)
* [Phase 1 MVP Interactive HTML Mockup](docs/mockups/coshare_mvp_mockup.html)
* [Learn Native Android](docs/learning/README.md): learning track for Flutter developers, built into `docs/Learn Native Android.docx`

---

## Requirements

* Android Studio (AGP `9.5.3` / Kotlin `2.3.20`)
* JDK `17`
* Android SDK `37` (`minSdk 24`)
