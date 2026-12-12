# CoShare Android Project Standards (`project_standards`)

Authoritative engineering invariants for `CoShareAndroid`. All code must satisfy this matrix alongside [`docs/CoShare Android Architecture & Engineering Guide.md`](../../docs/CoShare%20Android%20Architecture%20&%20Engineering%20Guide.md).

---

## 1. Non-Negotiable Architectural Matrix

| # | Pillar | Prohibited Anti-Pattern | Mandatory Standard | Verification Check |
| :--- | :--- | :--- | :--- | :--- |
| **1** | **Layer & Package Boundaries** | `feature/*` importing Room, Ktor, Supabase, or another `feature/*`; `domain/*` importing `android.*`, `androidx.room.*`, or `kotlinx.serialization.*` | Strict downward flow: `feature/*` → `domain/*` ← `data/*`. `domain/` stays pure Kotlin (`BigDecimal`, `java.time.*`) | `grep` imports in `domain/` & `feature/` |
| **2** | **3-Class Data Separation** | Exposing Room `@Entity` or `@Serializable` DTOs to ViewModels/UI; reusing one DTO for both `POST` and `GET` | `*Request` / `*Dto` (`data/remote/`), `*Entity` (`data/local/db/entity/`), pure `Model` (`domain/model/`). (2 classes if uncached online-only; 1 class if local prefs only) | Inspect `domain/model/`, `data/local/`, `data/remote/` |
| **3** | **Financial Precision** | Using `Float` or `Double` for amounts, balances, splits, or capital gaps | `java.math.BigDecimal` in `domain/` & `ui/`; `String` (or minor units) in DTOs and Room `@Entity` | `grep -inE "(Float\|Double)"` on ledger/project models |
| **4** | **State Hoisting & Pure UI** | Business math, validation rules, or repository calls inside `@Composable`s; passing `ViewModel` into stateless `*Screen` | Mandatory `*Route` (stateful, `hiltViewModel()`, `collectAsStateWithLifecycle()`) + `*Screen` (stateless `(uiState, onAction)`) split; ephemeral scroll/sheet state in `remember` | Inspect `*Screen.kt` & `*Route.kt` |
| **5** | **Theme, Parity & Adaptiveness** | Hardcoded `Color(0xFF...)`, raw `TextStyle(...)`, `isDark ? ... : ...` branches, fixed phone-only widths/heights, or drifting from `coshare_mvp_mockup.html` | `MaterialTheme.colorScheme`, `MaterialTheme.typography`, `CoShareTheme.colors` (`ExtendedColors`), `JetBrains Mono` + `tnum`, nested `colorHex`, 100% visual/icon parity with HTML mockup, and `WindowSizeClass` responsive/adaptive layouts | `grep` for `Color(0x` / `TextStyle(` in `feature/` + `studio_ui_state` |
| **6** | **Shared Component Reuse** | Re-implementing bottom-sheet pickers, currency text, sync badges, or avatars inside features | Scan `core/ui/component/` & `feature/<name>/component/` first (`CoShareBottomSheetPicker`, `MoneyText`, `SyncStatusBadge`, `PartnerAvatar`, etc.) | Codebase scan before UI creation |
| **7** | **Loading Skeletons** | Bare full-screen `CircularProgressIndicator` for list/detail data loads | Colocated structural shimmer skeletons matching loaded card/row geometry (placed at bottom of `*Screen.kt` or `component/`) | Visual preview & screen inspection |
| **8** | **Security & Offline-First** | Storing JWTs in plain DataStore or deprecated `EncryptedSharedPreferences`; rejecting offline entries client-side | Secrets/JWTs in `core/security/` (Keystore + Tink) & `BiometricPrompt`; UI settings in `data/local/preferences/`; offline entries queue via Room + `WorkManager` with UUID `idempotency_key` | Inspect `core/security/`, `core/sync/`, `data/local/` |
| **9** | **Navigation 3 Only** | Adding `navigation-compose` (`NavHostController` / string routes) | `@Serializable NavKey` + `Navigator` + `EntryProviderInstaller` (`lifecycle-viewmodel-navigation3`) | Check `libs.versions.toml` & `feature/` routes |
| **10** | **Error & Coroutine Safety** | Raw `try/catch` in ViewModels; swallowing `CancellationException`; leaking `Throwable.message` to UI | `safeCall { ... }` → `AppResult<T>` / `AppError` (always rethrowing `CancellationException`); UI renders `UiText` via `@StringRes` | Inspect `ErrorMapper.kt` & `UiText.kt` |
| **11** | **Human-Crafted Code Quality** | AI-slop narration comments (`// Create button`), speculative `Base*` wrappers, leftover `TODO`s/stubs, dead code, verbose Java-in-Kotlin | Idiomatic Kotlin/Compose (`sealed interface`, `when`, early returns), cohesive small functions, comments explaining *why* only, zero stubs/dead code | Code review & `grep` for `TODO` / empty `catch` |

---

## 2. Detailed Protocols

### 2.1 Semantic Naming & Domain Clarity
* Name classes and state fields after CoShare's domain concepts (`VaultBalance`, `MemberNetPosition`, `CapitalGap`, `CollectionRound`, `EntrySubmission`), never generic names like `Step1Data`, `Tab2State`, or `ScreenData`.
* Use CoShare's plain-language UI labels while posting accurate double-entry ledger types underneath (`1010`, `1030`, `2010`, `3010`, `3020`, `4010`, `5010`).

### 2.2 Phase 1A → Phase 1B Boundary Hygiene
* All Phase 1A Supabase calls (`Postgrest`, `Storage`, `Realtime`, `Auth`) stay strictly inside `data/remote/supabase/`.
* Never import Supabase SDK types inside `data/repository/` interfaces exposed to `domain/`, `core/sync/`, or `feature/`. Map Supabase DTOs to `domain/model/` inside `data/mapper/` + `data/repository/`.

### 2.3 Human-Crafted Code Quality (Anti-AI-Slop Standard)
Code must read as if authored by a thoughtful senior Android engineer—never bloated, repetitive, or machine-padded:
* **Zero Narration Comments:** Never write comments that restate obvious code (`// Initialize state`, `// Render column`). Comment **only** non-obvious *why* (business invariants, SQL/concurrency ordering, framework quirks).
* **No Speculative Boilerplate:** Never add `BaseViewModel`, `BaseRepository`, 1-line pass-through UseCases, or premature generic abstractions for hypothetical requirements.
* **Idiomatic Kotlin & Compose:** Favor concise Kotlin (`sealed interface`, `when`, `copy()`, trailing lambdas, early returns, shallow nesting) over verbose Java-style or Flutter-translated patterns.
* **Cohesive Decomposition:** Break oversized composables and functions into focused, cleanly named helpers instead of deeply nested 300-line blocks.
* **Zero Leftover Stubs or Dead Code:** Never leave `TODO` placeholders, hardcoded dummy data in production paths, unused imports/parameters, or silent `catch (_: Exception) {}` blocks.

### 2.4 Pre-Completion Verification Checklist
Before marking any task complete:
1. **Boundary Scan:** Verify zero forbidden imports in `domain/` and `feature/`.
2. **Hardcoded UI Scan:** Verify zero `Color(0x` or inline `TextStyle(` inside `feature/`.
3. **Gradle Build & Lint:** `./gradlew lintDebug` passes with 0 errors and 0 warnings.
4. **Test Suite:** `./gradlew testDebugUnitTest` passes 100% (plus `connectedDebugAndroidTest` when instrumented/UI tests are touched).
5. **Visual & Emulator Audit:** Compose Previews render cleanly (`studio_render_compose_preview`) and runtime UI flow is verified on emulator/device exclusively via `studio_ui_state` (`studio_deploy`, `studio_ui_state` without `studio_take_screenshot`, `studio_read_logcat`).

---

## 3. "Scan Project Against Project Standard" Audit Protocol

When the developer asks to scan or audit the project against the standard:
1. Run `studio_grep` checks across `app/src/main/kotlin/com/raindropstudio/coshare/` for:
   * Forbidden imports (`androidx.room`, `io.ktor`, `io.github.jan.supabase`, `android.`) inside `domain/`
   * Cross-feature or data-layer imports inside `feature/`
   * `Float` / `Double` in `domain/model/` and ledger/summary files
   * `Color(0x` or `TextStyle(` inside `feature/`
   * `NavController` / `NavHost` (Nav2 leftovers)
   * `EncryptedSharedPreferences` (deprecated)
   * `catch (` blocks missing `CancellationException` rethrow in `data/` / `core/`
2. Run `./gradlew testDebugUnitTest lintDebug` and report exact counts/results.
3. Categorize findings by severity (Data/Money Integrity, Security/Auth, Architecture/Boundaries, UI/Tokens) with exact file paths and line numbers.
4. Propose fixes and, if new recurring patterns or anti-patterns emerged, update `project_standards.md` in the same turn (Two-Way Evolution).
