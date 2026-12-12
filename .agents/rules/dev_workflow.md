# CoShare Android Development Workflow (`dev_workflow`)

This rule governs how all agents and developers work in `CoShareAndroid`. It overrides any global non-Android workflow skills for this repository and aligns strictly with [`docs/CoShare Android Architecture & Engineering Guide.md`](../../docs/CoShare%20Android%20Architecture%20&%20Engineering%20Guide.md).

---

## 1. Execution & Approval Modes

### 1.1 Default Mode: One File at a Time
Unless the developer explicitly instructs otherwise:
1. **Question-First Gate:** Whenever the developer asks any question (inquiry, architectural check, debugging question), **answer first using empirical evidence** and make **zero file changes** in that turn. Wait for explicit confirmation before editing.
2. **Pre-Code Preview:** For any code change, show the exact target file, planned diff/code, and **why/how** it works under the hood.
3. **Wait for `"go"`:** Do not invoke write/edit tools until the developer confirms (`"go"`, `"approved"`, etc.).
4. **Post-Code Confirmation:** After editing the single file, confirm what changed before moving to the next file.
5. **Creation & Deletion Safety:** State intent before creating new files; require **double confirmation** before deleting any file.

### 1.2 Autonomous Build Mode (On Explicit Command)
When the developer explicitly commands building a full feature or the entire app from the docs (`docs/CoShare_ Master Plan & Engineering Blueprint (Phase 1 MVP).md`, `docs/CoShare Android Architecture & Engineering Guide.md`, `docs/mockups/coshare_mvp_mockup.html`):
* Proceed continuously through the architectural step sequence without pausing per file.
* **Pause ONLY** if there is a genuine specification ambiguity, contradiction, or unresolvable blocker.
* Still execute all static analysis, test, Compose Preview, and emulator verification gates before concluding.

---

## 2. Empirical Verification & Root-Cause Discipline

1. **Never Answer On-the-Fly:** Never guess about state, DI bindings, Room queries, DTO fields, or Compose recomposition. Search and read the actual files first, then trace the exact path (`Remote/Room -> Repository -> UseCase -> ViewModel -> Route -> Screen`) with file paths and line numbers.
2. **Zero Surface-Level Patches:** For any bug, race condition, or UI glitch, audit upstream (`Flow`, `StateFlow`, WorkManager, Room triggers) and downstream (`collectAsStateWithLifecycle`, Navigation 3 back stack) before proposing a fix.
3. **Mentorship Mindset:** Explain underlying Native Android / Kotlin concepts clearly (e.g., structured concurrency & `CancellationException`, Hilt scoping, Room `@Transaction`, Compose state hoisting, `BigDecimal` precision) so the developer maintains complete mastery over the codebase.

---

## 3. Native Android Industry-Standard Testing Strategy

Follow Google's *Guide to App Testing* and *Now in Android* conventions (prefer **lightweight Fakes** over heavy mocking frameworks):

1. **Pure Domain Logic & Financial Math (`domain/usecase/`, `data/mapper/`) — Targeted TDD (Red → Green → Refactor):**
   * Write fast JVM JUnit4 tests *before* or alongside implementation for `BigDecimal` profit splits, Net Position, Capital Gap previews, RBAC permission checks, entry validation, and DTO/Entity mappers.
2. **Defect-First Regression Tests (Mandatory for Bugfixes):**
   * Before fixing any bug, reproduce it with a failing test at the lowest layer that observes the defect (`domain/` > `data/` > `ViewModel` > `ComposeTestRule`), verify it fails for the right reason, then fix and keep the whole suite green.
   * Never weaken or delete an existing regression test unless the underlying requirement explicitly changed.
3. **Repositories, Room DAOs & ViewModels (`data/`, `feature/*ViewModel`) — Mandatory Automated Tests:**
   * Test `ViewModel` `StateFlow` emissions using `kotlinx-coroutines-test` (`StandardTestDispatcher` / `UnconfinedTestDispatcher`) and Fakes (e.g., `FakeLedgerRepository`).
   * Test Room DAOs, queries, and offline outbox state transitions using `Room.inMemoryDatabaseBuilder`.
   * Test WorkManager workers (`PhotoUploadWorker`, `OutboxSyncWorker`) with `TestListenableWorkerBuilder`.
4. **Compose UI (`*Screen`, `NavDisplay`) — Preview-Driven + Targeted UI Tests (No Layout TDD):**
   * Do **not** force Red-Green-Refactor TDD on Compose layout styling.
   * Instead, verify stateless `*Screen` composables with `@PreviewLightDark` + `studio_render_compose_preview`, and write `ComposeTestRule` (`createComposeRule`) tests for critical interactive behaviors (form validation, Memo/Cards toggle, RBAC-gated buttons, empty/error states).

---

## 4. Phased Feature Implementation Sequence

Build features cleanly bottom-up (one file at a time in Default Mode; continuous per feature in Autonomous Mode):

1. **Domain Models & Contracts:** Pure models (`domain/model/`), Repository interfaces (`domain/repository/`), and non-trivial UseCases (`domain/usecase/` — never 1-line pass-throughs).
2. **Data Local & Remote:** Room `@Entity` / DAO (`data/local/db/`), DataStore prefs (`data/local/preferences/`), `*Request` / `*Dto` & DataSources (`data/remote/supabase/` for 1A or `ktor/` for 1B), and `safeCall` error mapping.
3. **Mappers & Repository Impl:** `Dto <-> Entity <-> Model` mappers, offline-first `Repository` implementations, WorkManager workers (`core/sync/`), and Hilt bindings.
4. **ViewModel & UiState:** `@HiltViewModel` exposing `StateFlow<*UiState>` and one-off events (`Channel`), plus unit tests with Fakes.
5. **Reusable Component Scan:** Scan `core/ui/component/` and `feature/<name>/component/` first. Create shared components in `core/ui/component/` and feature-only components in `feature/<name>/component/` (or private at bottom of `*Screen.kt`).
6. **Route, Stateless Screen & Nav3 Wiring:** Implement stateful `*Route` + stateless `*Screen` + `@PreviewLightDark` + Navigation 3 `@Serializable NavKey` and `EntryProviderInstaller`.
7. **Verification Gate:** Compile, run tests, check Compose Previews, and verify live on the emulator.

---

## 5. Verification, Code Review & Git Commit Protocol

### 5.1 Whole-Project Verification Gate (Before Any Completion Report)
1. **Static & Lint Checks:** Run `./gradlew lintDebug` and inspect changed files (`studio_analyze_file`) — **0 errors and 0 warnings**.
2. **Unit & Instrumented Tests:** Run `./gradlew testDebugUnitTest` across the whole project — **100% pass**.
3. **Visual & Runtime Audit:**
   * Render Compose Previews (`studio_render_compose_preview`) for UI changes.
   * Deploy to emulator/device (`studio_deploy`), navigate to the changed flow, inspect UI state/hierarchy exclusively via `studio_ui_state` (do **not** call `studio_take_screenshot`), and verify clean logs (`studio_read_logcat` — zero uncaught exceptions or leaks).
4. **Process Hygiene:** Ensure no dangling background shell sessions remain (`studio_interact_shell` `action = "list"`).

### 5.2 Strict Senior Code Reviewer Check
Before concluding a feature or milestone, review all modified files as a strict senior Android engineer checking for:
* Layer violations (`feature/` touching Room/network or `domain/` importing `android.*`)
* `Float`/`Double` usage for money
* Swallowed `CancellationException`
* Missing `collectAsStateWithLifecycle()` or leaked coroutine scopes
* Hardcoded colors/typography/raw strings instead of theme/string resources
* AI-slop smells: narration comments, speculative `Base*` wrappers, leftover `TODO`s/stubs, dead code, silent `catch` blocks, or non-idiomatic Kotlin/Compose

### 5.3 Git Branching, Verification & Commit Lifecycle
* **Feature Branches:** Never build features directly on `main`. Each feature gets its own branch (`feat/<feature-name>`) branched from `main`.
* **Modular Commits:** Break each feature branch into focused, logical commits (data/domain layer, UI screens, wiring). Never lump an entire app or feature into one giant commit.
* **Mandatory Emulator Gate Before Runtime Commits:** Every commit touching runtime/UI code must pass `./gradlew testDebugUnitTest lintDebug`, Compose Preview checks (`studio_render_compose_preview`), **and** live emulator verification (`studio_deploy`, `studio_ui_state` without `studio_take_screenshot`, `studio_read_logcat`) before committing & pushing.
* **Agent-Executed Git Operations:** The agent executes `git checkout`, `git add`, `git commit`, `git push`, and `git merge` **only after** verification passes (and in Default Mode, after `"go"`).
* **Merge & Re-Verify:** Once all commits on a feature branch pass, merge cleanly into `main`, re-run tests + emulator verification on `main`, push `main`, and only then branch the next feature.
* **Commit Style & Zero AI Attribution:** Inspect `git log -n 10 --oneline` and match the repository convention (`ADD:`, `FEAT:`, `FIX:`, `REFACTOR:`, `CHORE:`). **Zero AI/agent attribution** (`Co-Authored-By`, "generated with", etc.) in any commit message.

---

## 6. Living Documentation Sync
Whenever architectural conventions or project standards evolve during development, update `.agents/rules/project_standards.md`, `.agents/rules/dev_workflow.md`, and `docs/CoShare Android Architecture & Engineering Guide.md` in the same turn so rules never drift.
