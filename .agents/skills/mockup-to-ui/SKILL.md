---
name: mockup-to-ui
description: Translates CoShare HTML/CSS mockups (docs/mockups/coshare_mvp_mockup.html) into production-grade Jetpack Compose Material 3 presentation code with exact visual parity, zero business logic in UI, 3-tier composable scoping, vector drawable icon extraction, structural shimmer skeletons, Compose Preview validation, and live emulator verification.
---

# Mockup-to-UI: CoShare Jetpack Compose Translation Skill

## 1. Purpose & Inputs
Use this skill whenever implementing or updating screens from CoShare's design mockups:
* **HTML Mockup:** `docs/mockups/coshare_mvp_mockup.html` (covers Screens 1–9 in Light `#F6F7FB` and Soft Obsidian Dark `#121622` themes, plus per-project `color_hex` theming).
* **Architecture Guide:** `docs/CoShare Android Architecture & Engineering Guide.md`.
* **Rules:** `.agents/rules/project_standards.md` and `.agents/rules/dev_workflow.md`.

---

## 2. Core Directives

### Directive 1: 100% Pixel, Color & Adaptive Parity
* Replicate every hex color token, corner radius, spacing, elevation, pill badge, typography scale, light/dark surface (`#F6F7FB` / `#121622`), and plain-language label from `docs/mockups/coshare_mvp_mockup.html` with **100% fidelity**.
* Support realistic CoShare content (long Bengali/English names, multi-digit `BDT` currency amounts using `JetBrains Mono` + `tnum` tabular numerals, voided strikethrough badges, sync status chips) without clipping critical numbers.
* **Responsive & Adaptive Layouts:** Never hardcode fixed phone widths; use `WindowSizeClass` (`Compact` / `Medium` / `Expanded`), responsive grids (`GridCells.Adaptive` / `FlowRow`), constrained max readable widths on tablets/foldables, and adaptive two-pane layouts where appropriate.
* Never invent extra form fields or omit mockup controls without confirming with the developer.

### Directive 2: Export All HTML Mockup SVG Icons
1. **Export Directly From HTML:** Inspect every inline `<svg>` icon in `docs/mockups/coshare_mvp_mockup.html` (Deal + Growth mark, onboarding cards/orbit/donut art, navigation/action/tab icons) and export them into Android Vector Drawables (`app/src/main/res/drawable/ic_<name>.xml`) or Compose `ImageVector`s—using `Icons.Rounded.*` only when the geometry is an exact match.
2. Tint dynamically using `MaterialTheme.colorScheme` or `CoShareTheme.colors`—never hardcode hex fills inside monochrome icon drawables.
3. Remove unused legacy drawables when replacing icons.

### Directive 3: 3-Tier Composable Scoping
Before creating any UI component, scan `core/ui/component/` and `feature/<name>/component/`:
1. **File Scope (Private):** Used only on the current screen → `private @Composable` functions at the bottom of `<Name>Screen.kt`.
2. **Feature Scope:** Shared across multiple screens/tabs inside one feature (e.g., dashboard tabs or entry flows) → `feature/<name>/component/`.
3. **Core Scope:** Shared across 2+ features or part of the global design system (`CoShareBottomSheetPicker`, `MoneyText`, `SyncStatusBadge`, `PartnerAvatar`, `CoShareTopAppBar`) → `core/ui/component/`.

### Directive 4: Route + Stateless Screen Split & Pure UI
* Every screen must follow the **State Hoisting** split:
  * `<Name>Route.kt` — Stateful: `hiltViewModel()`, `collectAsStateWithLifecycle()`, one-off `Snackbar` / navigation handling.
  * `<Name>Screen.kt` — Stateless: takes `(uiState: <Name>UiState, onAction: (<Name>Action) -> Unit, modifier: Modifier = Modifier)`. Zero `ViewModel`, `Hilt`, `Room`, or `Repository` references.
* Zero business calculations, currency math, RBAC permission logic, or validation rules inside `@Composable`s—pass pre-computed flags and formatted/typed domain state from `ViewModel` / `UiState`.
* Keep ephemeral UI state (`LazyListState`, `rememberModalBottomSheetState`, text field cursor/focus) inside Compose via `remember` / `rememberSaveable`.

### Directive 5: Token Discipline & Per-Project Theming
* **Zero Hardcoded Styles:** Never write `Color(0xFF...)`, inline `TextStyle(...)`, or `isDark` boolean branches inside `feature/*`.
* **Register Novel Tokens First:** If the mockup uses a semantic token not yet in `core/ui/theme/`, audit existing tokens first; if genuinely new, add both Light and Soft Obsidian Dark values to `Color.kt` / `ExtendedColors.kt` (or `Type.kt`) before referencing via `MaterialTheme` / `CoShareTheme.colors`.
* **Nested Project Accent:** Project-scoped screens (`ProjectDashboard`, `ProjectDetails`, `AddEntry` inside a project) wrap content in `CoShareTheme(accentHex = project.colorHex)`.

### Directive 6: Structural Shimmer Skeletons
* For async-loading lists and detail screens (`Home`, `Summary`, `Feed`, `EntryDetail`, `ProjectDetails`), provide a structural shimmer placeholder mirroring the loaded card/row geometry.
* Colocate screen-specific shimmers at the bottom of `<Name>Screen.kt` (or a shared `ShimmerBox` modifier in `core/ui/component/`) using theme surface tokens—never replace screen layouts with bare centered `CircularProgressIndicator` spinners.

---

## 3. Execution Runbook

1. **Inspect Mockup:** Read the target screen section in `docs/mockups/coshare_mvp_mockup.html` (both Light & Dark styling) and verify behavioral rules in `docs/CoShare_ Master Plan & Engineering Blueprint (Phase 1 MVP).md`.
2. **Inventory Components & State:** Scan `core/ui/component/` and target `feature/<name>/` files to map existing components, `ViewModel` state, and Navigation 3 `NavKey`.
3. **Extract Assets & Register Tokens:** Add any missing Vector Drawables (`res/drawable/`) and semantic theme tokens (`core/ui/theme/`).
4. **Implement Scoped Compose UI:** Build `<Name>Screen.kt` (stateless + shimmers + `@PreviewLightDark`), `<Name>Route.kt`, and any scoped components.
5. **Render Previews:** Call `studio_render_compose_preview` on Light and Dark previews to verify layout, typography (`tnum`), padding, and contrast before running on device.
6. **Verify Build & Tests:** Run `./gradlew lintDebug testDebugUnitTest` (plus `ComposeTestRule` UI tests for critical interactive flows).
7. **Live Emulator Verification:** Call `studio_deploy`, navigate to the screen, inspect exclusively with `studio_ui_state` (without calling `studio_take_screenshot`), and verify clean logs via `studio_read_logcat`.
