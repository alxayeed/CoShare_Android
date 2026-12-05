# CoShare: Native Android Architecture & Engineering Guide

**Status:** Locked Baseline for Phase 1A (Supabase) & Phase 1B (Rust Cutover)  
**Companion Master Doc:** [`CoShare_ Master Plan & Engineering Blueprint (Phase 1 MVP).md`](./CoShare_%20Master%20Plan%20&%20Engineering%20Blueprint%20(Phase%201%20MVP).md)  
**UI Mockup Reference:** [`mockups/coshare_mvp_mockup.html`](./mockups/coshare_mvp_mockup.html)  
**Audience:** Human developers and all AI coding agents working in `CoShareAndroid`.

> **Authority Rule:** Whenever an implementation detail here clarifies or refines an Android-specific technology choice in the Master Plan (for example, using Jetpack Navigation 3 instead of legacy `navigation-compose`), **this document is the authoritative source of truth for the Android client**.

---

## 1. Core Architectural Philosophy

CoShareAndroid follows **Google’s official Guide to App Architecture** (*Now in Android* & *Android Architecture Samples* conventions), adapted to a **single-module (`:app`)** project so iteration stays fast while keeping clean boundaries:

1. **Layered Data/Domain + Feature-Sliced UI:**
   * `domain/` and `data/` are organized **horizontally by data subject** (`auth`, `project`, `ledger`, `chat`), never duplicated inside each screen folder.
   * `feature/*` is **UI Layer only** (`NavKey`, `Route`, stateless `Screen`, `ViewModel`, `UiState`, feature-local components). Features never import from other features or access DAOs/network clients directly.
2. **Unidirectional Data Flow (UDF):**
   * `Repository` (`Flow` / `AppResult`) → `ViewModel` (`StateFlow<UiState>`) → `Route` → Stateless `Screen`.
   * User interactions flow upward as typed `Action` callbacks or `ViewModel` intents.
3. **Phase 1A → Phase 1B Swappability:**
   * `domain/repository/` defines pure Kotlin interfaces (`AuthRepository`, `ProjectRepository`, `LedgerRepository`, `ChatRepository`, `PreferencesRepository`).
   * Phase 1A (`data/remote/supabase/`) and Phase 1B (`data/remote/ktor/`) implement remote data sources behind those repositories. Swapping to the Rust (`axum` + `sqlx`) backend requires **zero changes** to `domain/`, `data/local/`, `core/sync/`, `ViewModel`s, or Compose screens.
4. **Offline-First & Financial Precision:**
   * Room is the local source of truth for synced project, ledger, member, and chat data, plus the `Outbox` queue.
   * **Floating-point types (`Float` / `Double`) are strictly forbidden for money.** Use `java.math.BigDecimal` in `domain` and `ui` models, and `String` (or integer minor units) in Room `@Entity` and JSON DTOs.

---

## 2. Baseline Toolchain & Tech Stack

Aligned with `gradle/libs.versions.toml` and `app/build.gradle.kts`:

| Concern | Choice | Notes |
| :--- | :--- | :--- |
| **Build / Language** | AGP `9.5.3`, Kotlin `2.3.20`, KSP, JVM 17 | `compileSdk = 37`, `targetSdk = 37`, `minSdk = 24` |
| **UI Toolkit** | Jetpack Compose (BOM `2026.03.01`), Material 3 | Edge-to-edge enabled in `MainActivity` |
| **Navigation** | **Jetpack Navigation 3** (`androidx.navigation3` `1.0.1`+) | Uses `@Serializable NavKey`, `Navigator`, `NavDisplay`, `entryProvider`, `lifecycle-viewmodel-navigation3`. **Do NOT downgrade to `navigation-compose` (Nav2).** |
| **DI** | Hilt (`dagger-hilt` + KSP) | `@HiltViewModel`, `@Singleton` repos, `@Binds` for 1A/1B swap |
| **Local DB & Sync** | Room (`room-ktx` + KSP) + WorkManager (`work-runtime-ktx`) | Offline receipt drafting, photo upload, outbox sync |
| **Preferences** | Preferences DataStore (`datastore-preferences`) | Non-sensitive UI settings only |
| **Security** | Android Keystore + Google Tink + `androidx.biometric` | Encrypted JWT/refresh token storage & Biometric App Lock. **Do NOT use deprecated `EncryptedSharedPreferences` or plain DataStore for tokens.** |
| **Remote (Phase 1A)** | Supabase Kotlin SDK (Auth, PostgREST RPC, Storage, Realtime) | Isolated inside `data/remote/supabase/` |
| **Remote (Phase 1B)** | Ktor Client (`okhttp`, `websockets`, `content-negotiation`) + `kotlinx-serialization-json` | Isolated inside `data/remote/ktor/` |
| **Auth** | Jetpack Credential Manager + `googleid` | Google Sign-In ID token flow |
| **Media** | CameraX + Coil 3 (`coil-compose`) | In-app receipt capture, ~150–250 KB compression, signed URL loading |
| **Push** | Firebase Cloud Messaging (`firebase-messaging-ktx`) | Foreground/background notifications & deep links |

---

## 3. Canonical Folder & Package Structure

All code lives under `app/src/main/kotlin/com/raindropstudio/coshare/`:

```text
com/raindropstudio/coshare/
├── CoShareApplication.kt              # @HiltAndroidApp + HiltWorkerFactory (WorkManager)
├── MainActivity.kt                    # Single-Activity edge-to-edge host, biometric gate, root Theme + NavDisplay
│
├── domain/                            # Pure Kotlin layer (ZERO Android, Room, Ktor, or Supabase imports)
│   ├── model/                         # Clean business models + AppResult<T> / AppError
│   │   ├── AppResult.kt               # AppResult<T> & sealed AppError
│   │   ├── User.kt
│   │   ├── Project.kt
│   │   ├── ProjectMember.kt           # Includes Role & Permission set
│   │   ├── LedgerEntry.kt             # Uses BigDecimal, LocalDate, EntryType, Custody, SyncStatus
│   │   ├── ProjectSummary.kt          # Vault balance, NetPosition, CapitalGap, CapitalCallProgress
│   │   ├── CapitalCall.kt
│   │   ├── ChatMessage.kt
│   │   └── UserPreferences.kt
│   ├── repository/                    # Interfaces ONLY
│   │   ├── AuthRepository.kt
│   │   ├── ProjectRepository.kt
│   │   ├── LedgerRepository.kt
│   │   ├── ChatRepository.kt
│   │   └── PreferencesRepository.kt
│   └── usecase/                       # OPTIONAL: Only for multi-repo orchestration or complex business math
│       ├── ObserveProjectSummaryUseCase.kt
│       ├── PreviewCapitalSettlementUseCase.kt
│       ├── ValidateEntryInputUseCase.kt
│       └── CheckPermissionUseCase.kt
│
├── data/                              # Everything data-related (symmetric local/ + remote/)
│   ├── local/
│   │   ├── db/
│   │   │   ├── CoShareDatabase.kt     # RoomDatabase definition + TypeConverters
│   │   │   ├── dao/                   # ProjectDao, LedgerDao, OutboxDao, MemberDao, ChatDao
│   │   │   └── entity/                # Room @Entity classes ONLY (*Entity suffix, incl. OutboxEntryEntity)
│   │   └── preferences/
│   │       └── UserPreferencesDataSource.kt   # Preferences DataStore (theme, font size, feed/chat defaults)
│   ├── remote/
│   │   ├── supabase/                  # Phase 1A implementation (isolated for clean removal in 1B)
│   │   │   ├── dto/                   # *Request & *Dto classes for Supabase RPCs / Realtime
│   │   │   └── source/                # SupabaseAuthDataSource, SupabaseLedgerDataSource, etc.
│   │   ├── ktor/                      # Phase 1B implementation (added during Rust cutover)
│   │   │   ├── dto/                   # *Request & *Dto classes for Rust REST / WebSockets
│   │   │   └── source/                # KtorAuthDataSource, KtorLedgerDataSource, etc.
│   │   └── ErrorMapper.kt             # Maps network/SDK exceptions -> AppError (safeCall helper)
│   ├── mapper/                        # Extension functions: Dto <-> Entity <-> Domain Model
│   ├── repository/                    # OfflineFirst*Repository implementations + Hilt @Binds module
│   └── di/                            # DataModule, DatabaseModule, NetworkModule
│
├── core/                              # Cross-cutting Android platform & UI infrastructure
│   ├── security/
│   │   ├── CryptoManager.kt           # Android Keystore + Google Tink AEAD
│   │   ├── TokenStore.kt              # Encrypted storage for access/refresh tokens
│   │   └── BiometricAuthenticator.kt  # BiometricPrompt wrapper for App Lock
│   ├── sync/
│   │   ├── PhotoUploadWorker.kt       # Uploads receipt photo via presigned URL before entry post
│   │   ├── OutboxSyncWorker.kt        # Syncs queued entries using idempotency_key
│   │   └── SyncScheduler.kt           # Enqueues unique WorkManager chains
│   ├── media/
│   │   ├── ReceiptImageCompressor.kt  # Downscales & compresses receipt photos (~150-250 KB)
│   │   └── CameraCaptureManager.kt    # CameraX helper
│   ├── notifications/
│   │   ├── CoShareMessagingService.kt # FCM HTTP v1 receiver + token upsert
│   │   └── NotificationHelper.kt      # Notification channels & Nav3 deep-link intents
│   ├── navigation/
│   │   ├── Navigator.kt               # Activity-retained Nav3 backStack controller
│   │   ├── EntryProviderInstaller.kt  # Typealias for Hilt multibinding feature routes
│   │   └── AppNavigation.kt           # Root NavDisplay + auth-state switching + Snackbar host
│   └── ui/
│       ├── theme/
│       │   ├── Color.kt               # Royal Violet, Light (#F6F7FB), Soft Obsidian Dark (#121622)
│       │   ├── Type.kt                # Inter/Sans + JetBrains Mono + tnum fontFeatureSettings
│       │   ├── ExtendedColors.kt      # staticCompositionLocalOf (profit, deficit, warning, voided)
│       │   └── Theme.kt               # CoShareTheme (dark/light, fontScale, nested project colorHex)
│       ├── component/                 # Shared across 2+ features
│       │   ├── CoShareBottomSheetPicker.kt
│       │   ├── MoneyText.kt           # BigDecimal formatter + tnum + signed colors
│       │   ├── SyncStatusBadge.kt
│       │   ├── PartnerAvatar.kt
│       │   ├── CoShareTopAppBar.kt
│       │   └── EmptyStateView.kt
│       └── error/
│           └── UiText.kt              # AppError.toUiText() using @StringRes (no raw exceptions in UI)
│
└── feature/                           # UI Layer ONLY (NavKey + Route + Screen + ViewModel + UiState)
    ├── auth/                          # Screen 1: 3-step onboarding + Credential Manager Google Sign-In
    ├── home/                          # Screen 2: Ventures list, Total Net Position, Invite Preview
    ├── project/
    │   ├── createedit/                # Screen 3: Cover photo, color_hex swatch/picker, financial plan
    │   ├── details/                   # Screen 4 & 4b: Roster, invite link/email, RBAC matrix, Audit Log
    │   └── dashboard/                 # Screen 5: 3-tab Project Hub host
    │       ├── summary/               # Vault hero, Deficit warning, Collection Rounds, Ahead/Behind, Net Position
    │       ├── feed/                  # Memo (default) & Cards views, filter sheets, live In/Out subtotals
    │       └── chat/                  # Blended (inline ledger events), Bubbles, Thread, Read receipts
    ├── entry/
    │   ├── record/                    # Screen 7: Add/Edit Entry (plain-language actions, quick chips, photo)
    │   └── detail/                    # Screen 6b: Entry Details, Atomic Edit, Void/Reverse, Discuss in Chat
    └── settings/                      # Screen 9: Profile edit (country code + bio), preferences, delete account
```

---

## 4. Data Representation Rules (DTO vs. Entity vs. Model)

To match native Android standards and keep clean boundaries:

1. **Network DTO (`data/remote/.../dto/`):**
   * Separate **`*Request`** (outgoing `POST`/`PATCH`/RPC bodies) and **`*Dto` / `*Response`** (incoming `GET`/mutation payloads) rather than reusing one class for both.
   * Uses `@Serializable` and `snake_case` `@SerialName` mappings; money as `String`, timestamps/dates as ISO `String`.
2. **Room Entity (`data/local/db/entity/`):**
   * Annotated with `@Entity`, `@PrimaryKey`, `@ForeignKey`, `@Index`.
   * Always suffixed with `*Entity` (e.g., `LedgerEntryEntity`, `OutboxEntryEntity`, `ProjectEntity`).
   * Holds local-only offline columns (`syncStatus`, `localPhotoUri`, `retryCount`) that never appear in network JSON or domain models.
3. **Domain Model (`domain/model/`):**
   * Pure Kotlin `data class` / `sealed interface` with **zero** Room or serialization annotations.
   * Exposed by `Repository` interfaces and consumed by `UseCase`s, `ViewModel`s, and Compose screens.

**Pragmatic Rule (Avoid Boilerplate):**
* **Synced offline-first data** (`Project`, `ProjectMember`, `LedgerEntry`, `CapitalCall`, `ChatMessage`) → **All 3** (`Dto` + `Entity` + `Model`).
* **Online-only reads** (`AuditLogItem`, `InvitePreview`, `ProjectSummary` if computed remotely) → **2 classes** (`Dto` → `Model`, no Room `@Entity` unless cached).
* **Local-only preferences** (`UserPreferences`) → **1 class** (`Model` mapped directly from Preferences DataStore).

---

## 5. Domain Layer & UseCase Rules

Unlike strict Flutter Clean Architecture, **the Domain UseCase layer is optional in Native Android**:
* **Do NOT create pass-through UseCases** (e.g., `GetProjectsUseCase` that only calls `projectRepository.observeProjects()`). ViewModels call `Repository` methods directly for simple reads/writes.
* **DO create a `UseCase`** (in `domain/usecase/` with `operator fun invoke(...)`) when logic:
  1. Combines multiple repositories (e.g., `ObserveProjectSummaryUseCase`),
  2. Encapsulates reusable financial/domain calculations (e.g., `PreviewCapitalSettlementUseCase` computing Ahead/Behind deltas before saving, `ValidateEntryInputUseCase` enforcing Rule 6 client validation), or
  3. Is shared across multiple ViewModels (e.g., `CheckPermissionUseCase`).

---

## 6. Centralized Error Handling & Offline-First Sync Rules

### 6.1 `AppResult` + `AppError`
* Never throw raw exceptions from Repositories or expose `Throwable` in `UiState`.
* Use `AppResult<T>` (`Success<T>` | `Error(AppError)`) mapped in **one place** (`data/remote/ErrorMapper.kt`) via `safeCall { ... }`.
* **Coroutine Cancellation Rule:** `safeCall` **must always** catch and rethrow `kotlin.coroutines.cancellation.CancellationException` before mapping errors, so ViewModel/Flow cancellation is never swallowed.
* **UI Presentation:**
  * `AppError.toUiText()` maps errors to `@StringRes` resources via `UiText`.
  * Screen-load failures render an inline/full-screen retry state (`UiState.Error`).
  * Action failures emit one-off events (`Channel`) shown via the scaffold `SnackbarHostState`.
  * `AppError.Unauthorized` updates auth session state so root `AppNavigation` clears the back stack back to Onboarding/Sign-In.

### 6.2 Offline-First Outbox (Master Plan Rule 6)
* Recording an entry offline is **never an error**:
  1. Client validates positive amount, valid entry type/custody combination, and required description (`ValidateEntryInputUseCase`) before persisting.
  2. `LedgerRepository.createEntry(...)` generates a UUID `idempotencyKey`, saves the draft to Room (`OutboxEntryEntity` / `LedgerEntryEntity` with `syncStatus`), schedules `SyncScheduler`, and immediately returns `AppResult.Success`.
  3. If a receipt photo is attached, `PhotoUploadWorker` compresses it (`ReceiptImageCompressor`), requests `/uploads/presign`, uploads the binary, and chains `OutboxSyncWorker` to post the entry. Entries with pending photos stay queued as `"Waiting to upload photo"` and are never posted without their photo unless removed by the user.
  4. Transient network errors in `WorkManager` return `Result.retry()` silently.
  5. If the user is no longer active or the project was archived while offline, the server returns `202 Accepted` (`entry_submissions`), and the local entry updates to `"Held for Owner Approval"`.

---

## 7. Navigation 3 Conventions

* Every destination is a `@Serializable` object or data class implementing `NavKey` (e.g., `AuthRouteKey`, `HomeRouteKey`, `ProjectDashboardKey(val projectId: String)`, `AddEntryKey(val projectId: String, val entryId: String? = null)`).
* Features register routes using `EntryProviderInstaller` (`EntryProviderScope<NavKey>.() -> Unit`) bound via Hilt `@IntoSet`, assembled in `core/navigation/AppNavigation.kt`.
* Auth gating happens at the root `NavDisplay` by observing `AuthRepository.authState` (Logged Out → `Auth`, Logged In → `Home`), and deep links from FCM notifications construct synthetic back stacks via `Navigator`.
* Per-entry ViewModels use `hiltViewModel()` scoped to the `NavEntry` via `lifecycle-viewmodel-navigation3`.

---

## 8. Presentation Layer & Design System Conventions

### 8.1 Centralized Theme (`core/ui/theme/`)
* **Palette:** Royal Violet brand accent (`#7C3AED` → `#A855F7`), Light surfaces (`#F6F7FB` background / `#FFFFFF` cards), Soft Obsidian Dark (`#121622` background / `#1A2030` cards).
* **Extended Semantic Tokens (`ExtendedColors.kt`):** Exposed via `staticCompositionLocalOf` on `CoShareTheme.colors` (Android equivalent of Flutter's `ThemeExtension`) for profit green, deficit/voided red, pending amber, and muted surfaces.
* **Typography (`Type.kt`):** `Inter` / system sans for prose + `JetBrains Mono` with `fontFeatureSettings = "tnum"` on numeric/currency styles.
* **Font Size Setting:** `CoShareTheme` overrides `LocalDensity` (`fontScale`) based on `UserPreferences.fontSize` (`Small` / `Medium` / `Large`).
* **Per-Project `color_hex` Theming:** Project-scoped routes wrap their content in a nested `CoShareTheme(accentHex = project.colorHex)` override so the Vault card, tabs, and primary actions reflect the project's chosen color without affecting the rest of the app.

### 8.2 Screen & Component Authoring Rules
* **Route + Stateless Screen Split (Mandatory):**
  * `XxxRoute` (stateful): retrieves `hiltViewModel()`, collects `StateFlow<XxxUiState>` with `collectAsStateWithLifecycle()`, handles one-off `Channel` side effects (Snackbar / Navigation).
  * `XxxScreen` (stateless): accepts `(uiState: XxxUiState, onAction: (XxxAction) -> Unit, modifier: Modifier = Modifier)`. Zero `ViewModel`, `Hilt`, or repository references—enabling fast `@Preview` rendering and isolated UI tests.
* **Ephemeral UI State:** Scroll positions (`LazyListState`), bottom-sheet visibility, and transient text-field focus stay in Compose (`remember` / `rememberSaveable`), not in `ViewModel`.
* **Reusable Components:**
  * Used in 2+ features → `core/ui/component/` (using Compose Slot APIs like `trailingContent: @Composable (() -> Unit)?`).
  * Used in 1 feature → `feature/<name>/component/`.

---

## 9. Agent Guardrails & Pre-Flight Checklist

Every agent editing or creating code in `CoShareAndroid` must verify:

1. **Package Boundaries:** Does any `feature/*` file import Room, Ktor, Supabase, or another `feature/*` package? *(Must be NO.)*
2. **Domain Purity:** Does `domain/*` import `android.*`, `androidx.room.*`, or network serialization libraries? *(Must be NO—pure Kotlin + `java.math.BigDecimal` / `java.time.*` only.)*
3. **Money Types:** Are all monetary calculations and fields using `BigDecimal` (domain/UI) or `String`/minor-units (DB/DTO), with zero `Float`/`Double`?
4. **Navigation:** Are all new screens wired via Navigation 3 `NavKey` + `entryProvider`, never Navigation 2 (`NavHostController`)?
5. **Security vs. Preferences:** Are tokens/secrets in `core/security/` (Keystore + Tink) and only non-sensitive UI settings in `data/local/preferences/` (DataStore)?
6. **Error & Coroutine Safety:** Are network/DB failures mapped through `safeCall` → `AppResult<T>` / `AppError`, and is `CancellationException` always rethrown?
7. **State Hoisting & Previews:** Is every screen split into a stateful `*Route` and stateless `*Screen` with `@Preview` coverage?
8. **Zero Unused Legacy Code:** When replacing starter template files (`MainScreen.kt`, `DataRepository.kt`, `Navigation.kt`, `NavigationKeys.kt`, `ui/theme/*`), remove obsolete stubs and keep tests green.
