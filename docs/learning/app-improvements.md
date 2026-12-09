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
| 10 | The app lock asks for fingerprint/face again after every rotation or system setting change | `MainActivity.kt` (`isAppLocked` and `hasAppliedInitialColdLock` are fields on the Activity) | Recreation resets both, so the cold-start lock runs again on the new Activity | Keep the lock state somewhere that survives recreation (a ViewModel or saved state) | Module 1 refresh (Lesson 1.3) | Needs device check |
| 11 | A notification deep link may be applied again when the Activity is recreated | `MainActivity.kt` (`onCreate` parses `intent` every time) | After opening from a notification and moving on, a rotation (or a return after process death) could jump back to the notification's screen | Handle the launch intent only when `savedInstanceState == null`; `onNewIntent` handles later ones | Module 1 refresh (Lessons 1.3, 1.4) | Needs device check |

## Done

| # | Issue | Resolved by |
| --- | --- | --- |
| 1 | Screen stack lost on process death | `Navigator` saves/restores the stack as JSON through the activity's saved state (`NavigatorTest`). |
| 2 | Add Entry draft lost on process death | Amount and description are kept in `SavedStateHandle` for new entries. |
| 3 | Camera photo dropped on rotation | Pending capture path is `rememberSaveable` (Add Entry and Chat). |
| 4 | Theme flash on recreate | Already handled: the splash holds until preferences load before any UI draws. |
| 5 | Settings screen not registered | Upstream merge `417910e` (Profile & Settings screen, `feature/settings/SettingsNavigationModule.kt`). |
| 6 | Two splash screens | Stale: only the system splash remains (`AuthLoadingSplash` is gone). |
| 7 | Notification permission never requested | Requested once after sign-in on Android 13+ (see 9). |
| 8 | Default theme Light | New installs default to System; saved choices are unchanged. |
| 9 | Notification permission only asked from the Settings toggle | `MainActivity` now asks once after sign-in on Android 13+. |
