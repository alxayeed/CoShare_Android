# CoShare app improvements (found while learning)

Issues and gaps in the CoShare app discovered during the learning track. Learning sessions only record them; fixing happens later, on `feat/*` or `fix/*` branches under `.agents/rules/dev_workflow.md`.

**Status values:**
- **Confirmed:** seen in the code.
- **Needs device check:** follows from the code, but not yet reproduced on an emulator or phone.
- **Decision:** not a bug; a product choice worth revisiting.

Source paths are relative to `app/src/main/kotlin/com/raindropstudio/coshare/` unless they start with `app/`.

## Open

*(nothing open)*

## Done

| # | Issue | Resolution |
| --- | --- | --- |
| 1 | Screen stack lost on process death | `Navigator` saves/restores the stack as JSON through the activity's saved state (`NavigatorTest`). |
| 2 | Add Entry draft lost on process death | Amount and description are kept in `SavedStateHandle` for new entries. |
| 3 | Camera photo dropped on rotation | Pending capture path is `rememberSaveable` (Add Entry and Chat). |
| 4 | Theme flash on recreate | Already handled: the splash holds until preferences load before any UI draws. |
| 5 | Settings screen not registered | Stale: `SettingsNavigationModule` registers it. |
| 6 | Two splash screens | Stale: only the system splash remains (`AuthLoadingSplash` is gone). |
| 7 | Notification permission never requested | Requested once after sign-in on Android 13+. |
| 8 | Default theme Light | New installs default to System; saved choices are unchanged. |
