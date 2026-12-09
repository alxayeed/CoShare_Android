# CoShare app improvements (found while learning)

Issues and gaps in the CoShare app discovered during the learning track. Learning sessions only record them; fixing happens later, on `feat/*` or `fix/*` branches under `.agents/rules/dev_workflow.md`.

**Status values:**
- **Confirmed:** seen in the code.
- **Needs device check:** follows from the code, but not yet reproduced on an emulator or phone.
- **Decision:** not a bug; a product choice worth revisiting.

Source paths are relative to `app/src/main/kotlin/com/raindropstudio/coshare/` unless they start with `app/`.

## Open

| # | Issue | Where | Why it matters | Fix idea | Found in | Status |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | The list of open screens is lost on process death | `core/navigation/Navigator.kt` (`@ActivityRetainedScoped`, in-memory list) | A user who leaves the app and returns lands on Home instead of where they were | Keep the back stack in saved state, for example Navigation 3's `rememberNavBackStack` | Lesson 1.4 | Confirmed |
| 2 | An Add Entry draft (amount, note) is lost on process death | `feature/ledger/entry/AddEditEntryViewModel.kt` | Typed input disappears if the user checks another app mid-entry | Keep the draft in `SavedStateHandle` | Lesson 1.4 | Confirmed |
| 3 | A photo taken with the camera can be dropped if the screen is recreated while the camera app is open | `feature/ledger/entry/AddEditEntryRoute.kt` (`pendingCameraUri` and `pendingCameraFile` in plain `remember`) | Rotating the phone while taking a receipt photo resets these to `null`, so the photo is ignored | Use `rememberSaveable` for both | Lesson 1.3 | Needs device check |
| 4 | Possible brief light-theme flash when the screen is recreated, for users who chose Dark | `MainActivity.kt` (`collectAsStateWithLifecycle(initialValue = UserPreferences())`, default theme Light) | A one-frame flicker on rotation or system changes | Read the saved preference before the first frame, or hold the system splash until it's loaded | Lesson 1.3 | Needs device check |
| 6 | Two splash screens on cold start | `MainActivity.kt` (`AuthLoadingSplash`) | The system splash is followed by a second, in-app splash | Use `core-splashscreen` with `setKeepOnScreenCondition` | Lesson 1.5 | Confirmed |
| 8 | Default theme is Light rather than System | `domain/model/UserPreferences.kt` | New users with a dark phone still see a light app | Consider defaulting to `ThemePreference.SYSTEM` | Lesson 1.3 | Decision |
| 9 | Notification permission is only asked from the Settings toggle, while push is on by default | `domain/model/UserPreferences.kt` (`pushNotificationsEnabled = true`), `feature/settings/SettingsRoute.kt` | A new user on Android 13+ is never prompted, so push messages arrive but are silently not shown | Ask for `POST_NOTIFICATIONS` at a natural moment after sign-in, or keep push off until it's granted | Module 1 refresh | Confirmed |
| 10 | The app lock asks for fingerprint/face again after every rotation or system setting change | `MainActivity.kt` (`isAppLocked` and `hasAppliedInitialColdLock` are fields on the Activity) | Recreation resets both, so the cold-start lock runs again on the new Activity | Keep the lock state somewhere that survives recreation (a ViewModel or saved state) | Module 1 refresh (Lesson 1.3) | Needs device check |
| 11 | A notification deep link may be applied again when the Activity is recreated | `MainActivity.kt` (`onCreate` parses `intent` every time) | After opening from a notification and moving on, a rotation (or a return after process death) could jump back to the notification's screen | Handle the launch intent only when `savedInstanceState == null`; `onNewIntent` handles later ones | Module 1 refresh (Lessons 1.3, 1.4) | Needs device check |

## Done

| # | Issue | Resolved by |
| --- | --- | --- |
| 5 | Settings screen was navigated to but never registered | Upstream merge `417910e` (Profile & Settings screen, `feature/settings/SettingsNavigationModule.kt`) |
| 7 | Notification permission was declared but never requested | Upstream merge `417910e` (requested from the Settings push toggle; item 9 covers the remaining gap) |
