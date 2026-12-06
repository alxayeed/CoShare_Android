# Learn Native Android (through CoShare)

**Audience:** A Flutter developer (4+ years) working toward mid-to-senior native Android insight.

**Method:** Every concept is taught through real files in this repo, bridged from the Flutter equivalent.

**Status:** Living document. Part 1 is the plan; Part 2 fills in module by module.

> When every module is written, Part 1 becomes this document's table of contents. By then, the senior topics the repo doesn't cover yet will have been implemented in CoShare and folded into their modules.

Source paths below are relative to `app/src/main/kotlin/com/raindropstudio/coshare/` unless they start with `app/` or `gradle/`.

# Part 1: The Plan

The concepts mostly carry over from Flutter: declarative UI, state, async, and layering. What's new is the **platform**. Android can kill your app's process at any time, run several entry points, and enforce rules about background work, and the Flutter engine kept most of that away from you. Getting to senior level is mostly about learning that layer.

## 1.1 Flutter → Android map

| Flutter | Android (as used in CoShare) | What's genuinely different |
| --- | --- | --- |
| `runApp`, one engine | `Application` + `Activity` (`CoShareApplication.kt`, `MainActivity.kt`) | The OS can create, destroy and recreate these without asking you |
| Widget / `build()` | `@Composable` | Recomposition is smart: it skips work based on stability, not just when an ancestor rebuilds |
| `setState`, `ValueNotifier` | `mutableStateOf`, `SnapshotStateList` | It's a global snapshot system, a bit like an in-memory database transaction |
| Riverpod / Bloc | `ViewModel` + `StateFlow` | A ViewModel survives screen rotation, but not the OS killing the process |
| `Stream` | `Flow` (cold) / `StateFlow` / `SharedFlow` (hot) | Structured concurrency and cancellation come built in |
| `get_it` / Riverpod providers | Hilt (Dagger) | Dependencies are wired at compile time, with scopes tied to Android components |
| GoRouter | Navigation 3 (`core/navigation/Navigator.kt`) | The back stack is just a list you own |
| Drift / Hive | Room | Similar to Drift, but you also maintain schema migrations (`app/schemas/`) |
| `Isolate`, `compute` | Dispatchers, coroutines | Real multi-threading with shared memory, so thread safety matters |
| `workmanager` plugin | WorkManager (`core/sync/`) | This is what the plugin wraps; here you use it directly |
| `flutter_secure_storage` | Keystore + Tink (`core/security/`) | You handle the encryption yourself |
| `pubspec.yaml` | Gradle + version catalog (`gradle/libs.versions.toml`) | The build system is a program, not a config file |

## 1.2 The curriculum (12 modules)

### Part A: The platform (what Flutter hid from you)

1. **Process, lifecycle and startup.** Application vs Activity, configuration changes, process death vs rotation, why `MainActivity` extends `FragmentActivity`, edge-to-edge, and the manifest.
2. **Gradle and the build.** AGP, the version catalog, KSP annotation processing, `BuildConfig` fields from `local.properties`, build types, desugaring, and why the release build has `isMinifyEnabled = false`.

### Part B: Kotlin for Android

3. **Coroutines in depth.** Scopes, dispatchers, structured concurrency, and why `safeCall` rethrows `CancellationException` (`data/remote/ErrorMapper.kt`). Includes a subtle bug in the same file: `runCatching` around a `suspend` call swallows cancellation.
4. **Flow in depth.** Cold vs hot flows, `stateIn` / `SharingStarted`, `combine`, and one-off events. The repo uses two patterns for one-off events: `Channel` in `HomeViewModel.kt` and `MutableSharedFlow` in `ProjectDashboardViewModel.kt`. One of them can silently drop events.

### Part C: Architecture

5. **Hilt.** Components and scopes (`Singleton` vs `ActivityRetained` vs `ViewModel`), `@Binds` vs `@Provides`, multibinding (how feature screens register themselves in `HomeNavigationModule.kt`), and assisted injection for ViewModels and Workers.
6. **ViewModel, state and UDF.** The Route/Screen split, `collectAsStateWithLifecycle` vs `collectAsState`, and a 600-line ViewModel as a case study in when to split one up.
7. **Navigation 3.** How the back stack works, auth gating in `MainActivity`, and two real bugs: the back stack lives in a DI-scoped object, so it is lost on process death; and `SettingsKey` has no registered screen.

### Part D: Data and background work

8. **Room, offline-first and the outbox.** Entities, DAOs, `Flow` queries, migrations, transactions, and the single-source-of-truth pattern.
9. **WorkManager and background execution.** Constraints, chaining and backoff, `HiltWorkerFactory`, and why `ExistingWorkPolicy.REPLACE` in `SyncScheduler.kt` can cancel a photo upload that's halfway through.
10. **Networking and security.** Ktor and OkHttp, token refresh with a `Mutex`, the Keystore and Tink, and network security config (cleartext allowed only in debug).

### Part E: Compose at senior level

11. **Compose internals.** Composition, layout and draw phases, stability and skippability, `remember` vs `rememberSaveable`, `derivedStateOf`, side-effect APIs, CompositionLocals (theming), and adaptive layouts. `ProjectDashboardScreen.kt` (2,100 lines) is the case study.
12. **Testing.** Fakes vs mocks, `runTest` and test dispatchers, testing ViewModels, and the current gap: zero instrumented tests, so nothing tests Room, workers or the UI on a device.

## 1.3 Senior topics the repo doesn't cover yet, and where to practise them

| Topic | Why it matters | Where it fits in CoShare |
| --- | --- | --- |
| **Process death and `SavedStateHandle`** | The most common source of senior-level bugs | Keep the Add Entry draft and the nav back stack after the OS kills the app |
| **Intents, deep links, App Links, PendingIntent** | How Android apps talk to each other and to the OS | Invite links (`coshare.app/join/CODE`) that open Invite Preview |
| **Services, foreground services, FCM** | Background limits, Doze mode, notification channels | Push notifications that deep-link into an entry |
| **Runtime permissions** | The Android 13+ notification permission, camera | `POST_NOTIFICATIONS` and `CAMERA` are declared but never requested |
| **CameraX and Activity Result APIs** | Hardware access, lifecycle-bound cameras | Taking receipt photos in the app |
| **WebSockets and lifecycle-aware connections** | When to connect and disconnect (`repeatOnLifecycle`, `ProcessLifecycleOwner`) | Project Chat |
| **Paging 3** | Large lists with a database-plus-network setup (`RemoteMediator`) | The ledger feed currently pages by offset by hand |
| **R8, ProGuard and release builds** | Shrinking, obfuscation, rules for serialization and reflection | Turn on minify and fix what breaks |
| **Baseline profiles and performance** | Startup time, jank, Macrobenchmark, Perfetto | Cold start, and scrolling the dashboard |
| **Memory and leaks** | Context leaks, LeakCanary, the Android Studio profiler | Audit the Activity-scoped navigation and Context use |
| **Modularization** | Build speed, enforced boundaries, convention plugins | Split the single `:app` into `:core`, `:data` and `:feature:*` modules |
| **Accessibility and localization** | Semantics, TalkBack, plural strings, right-to-left layouts, Bengali | Money amounts read aloud correctly; a `values-bn` translation |
| **App widgets (Glance) and shortcuts** | Surfaces outside the app | A home-screen widget showing the vault balance |
| **CI and Play delivery** | App bundles, signing, staged rollouts, Play policies | The account-deletion requirement in the Master Plan |

## 1.4 Lesson format

Every module in Part 2 follows the same shape:

1. **Concept:** what it is, explained through the Flutter equivalent.
2. **How CoShare does it:** a trace through the real files.
3. **Code sample:** the key snippet, trimmed and annotated.
4. **What goes wrong:** the failure mode, often a real flaw in this repo.
5. **Interview questions:** with short model answers.
6. **Exercises:** things to try later.

# Part 2: Lessons

## Module 1: Process, lifecycle and startup

**Why this module comes first:** in Flutter, the engine sits inside one Android Activity and hides almost everything in this module. As a native developer you own it directly, and most hard Android bugs (lost state, crashes on resume, duplicated work) trace back to it.

### Lesson 1.1: An app is a process with several doors

#### Concept

An Android app is a Linux process, but you don't start it yourself. The OS starts it whenever one of the app's **components** is needed, and there are four kinds:

| Component | What it is | When the OS starts your process for it |
| --- | --- | --- |
| `Activity` | A screen with a window | User taps the launcher icon, a notification, or a link |
| `Service` | Work without a screen | Music playback, an ongoing upload, FCM delivering a push |
| `BroadcastReceiver` | A one-shot reaction to a system event | Boot completed, timezone changed, an alarm fired |
| `ContentProvider` | Shares data with other apps, or runs early setup | Another app queries it, or at process start |

Every component must be declared in `AndroidManifest.xml`. The OS reads the manifest, not your code, to decide what your app can do.

New processes are forked from **Zygote**, a process that already has the Android framework loaded, which is why a cold start doesn't load the whole framework from scratch. Then a fixed startup sequence runs:

1. `Application.attachBaseContext()`
2. `ContentProvider.onCreate()` for every provider in the manifest, **before** your `Application.onCreate()`
3. `Application.onCreate()`
4. The component that was asked for: for example `Activity.onCreate()`, or a `BroadcastReceiver.onReceive()` with **no Activity at all**

**Flutter bridge:** a Flutter app is usually one `FlutterActivity` hosting one engine, so you think in terms of `main()` → `runApp()`. On Android, `main()` doesn't exist for you. Your code can be woken up through a receiver or a worker while no screen exists, and anything that assumes "the UI has started" will break there.

#### How CoShare does it

`CoShareApplication.kt` is the `Application` subclass, named in the manifest with `android:name=".CoShareApplication"`. It does two things:

- `@HiltAndroidApp` makes Hilt generate the app-wide dependency container that lives as long as the process does.
- It implements `Configuration.Provider` so WorkManager builds workers through `HiltWorkerFactory`, which lets `OutboxSyncWorker` receive injected repositories.

That second point explains an odd block in the manifest. WorkManager normally initializes itself through the **App Startup** library's `InitializationProvider`, a `ContentProvider`, which runs before `Application.onCreate()` (step 2 above), before Hilt has created anything. CoShare removes that automatic initializer so WorkManager initializes lazily, on first use, by asking the `Application` for its configuration.

#### Code sample

```kotlin
// CoShareApplication.kt
@HiltAndroidApp
class CoShareApplication : Application(), Configuration.Provider {

  @Inject
  lateinit var workerFactory: HiltWorkerFactory

  // Read on first WorkManager use, after Hilt has injected workerFactory.
  override val workManagerConfiguration: Configuration
    get() = Configuration.Builder()
      .setWorkerFactory(workerFactory)
      .build()
}
```

```xml
<!-- AndroidManifest.xml: stop App Startup from initializing WorkManager too early -->
<provider
    android:name="androidx.startup.InitializationProvider"
    android:authorities="${applicationId}.androidx-startup"
    tools:node="merge">
    <meta-data
        android:name="androidx.work.WorkManagerInitializer"
        android:value="androidx.startup"
        tools:node="remove" />
</provider>
```

`tools:node="remove"` is an instruction to the **manifest merger**. Libraries ship their own manifests, and Gradle merges them all into one. This tells the merger to drop the WorkManager entry that the library contributed.

#### What goes wrong

- **Leaving the default initializer in place:** WorkManager initializes itself with the default configuration before Hilt exists, and `Configuration.Provider` is never consulted. The default factory can't build CoShare's `@AssistedInject` workers, so every sync fails with "Could not instantiate worker".
- **Heavy work in `Application.onCreate()`**: it runs for *every* process start, including one started just to deliver a broadcast or run a worker. Slow work here hurts cold start and background work alike.
- **Assuming an Activity exists**: code reached from a worker or receiver that touches UI state, or holds an Activity `Context`, crashes or leaks.

### Lesson 1.2: The Activity lifecycle

#### Concept

An Activity moves through states, and the system calls a method at each transition:

| Callback | State afterwards | Meaning | Flutter `AppLifecycleState` (rough match) |
| --- | --- | --- | --- |
| `onCreate` | Created | Set up the UI once per instance | — |
| `onStart` | Started | Visible, maybe not in front | `inactive` |
| `onResume` | Resumed | In front and receiving input | `resumed` |
| `onPause` | Started | Partly hidden, for example by a dialog or in multi-window | `inactive` |
| `onStop` | Created | No longer visible | `hidden` / `paused` |
| `onDestroy` | Destroyed | Finishing, **or being recreated** | `detached` |

Two facts matter more than the table:

1. `onDestroy` does not mean the user left. It also happens on every configuration change (Lesson 1.3).
2. After `onStop`, the process may be killed **without** `onDestroy` ever being called (Lesson 1.4). Never rely on `onDestroy` to save anything.

Jetpack wraps these callbacks in the **Lifecycle** library: a `LifecycleOwner` exposes the current state, and lifecycle-aware code reacts to it instead of overriding callbacks.

#### How CoShare does it

`MainActivity.kt` overrides only `onCreate`. Everything else reacts to the lifecycle indirectly:

```kotlin
// MainActivity.kt, inside setContent { }
val prefs by preferencesRepository.preferences.collectAsStateWithLifecycle(
  initialValue = UserPreferences(),
)
val authState by authRepository.authState.collectAsStateWithLifecycle()
```

`collectAsStateWithLifecycle()` collects the flow only while the lifecycle is at least `STARTED`, and stops when the app goes to the background. The plain `collectAsState()` would keep collecting in the background, wasting battery and doing work for a screen nobody sees. This is why the project standards make it mandatory.

#### What goes wrong

- **Collecting flows with `lifecycleScope.launch { flow.collect { } }`** in an Activity keeps collecting after `onStop`. The correct pattern outside Compose is `repeatOnLifecycle(Lifecycle.State.STARTED) { ... }`.
- **Saving data in `onDestroy`**: may never run. Persist when the data changes, or at the latest in `onStop`.

### Lesson 1.3: Configuration changes

#### Concept

A **configuration change** happens when something the UI might depend on changes: screen rotation, dark mode, language, font size, screen size (foldables, multi-window, resizable windows), keyboard attached. By default, Android **destroys the Activity and creates a new one** so every resource can be reloaded for the new configuration.

**Flutter bridge:** this almost never happens to a Flutter app, because Flutter's Android template declares `android:configChanges="orientation|screenSize|uiMode|locale|..."` on `FlutterActivity`. That tells Android "don't recreate me, I'll handle it", and the engine simply rebuilds widgets. Native apps normally do **not** do this. They let recreation happen and design state to survive it.

What survives a configuration change:

| Kept | Lost |
| --- | --- |
| `ViewModel`s (retained across the recreation) | Fields on the Activity object |
| Hilt `ActivityRetainedComponent` objects | Plain `remember { }` state in Compose |
| `rememberSaveable { }` state and the saved-state `Bundle` | Anything that holds a reference to the old Activity |
| Everything in the process: singletons, Room, DataStore | — |

#### How CoShare does it

`Navigator` (`core/navigation/Navigator.kt`) is annotated `@ActivityRetainedScoped`, and its Hilt module is installed in `ActivityRetainedComponent`. That component lives exactly as long as Activity-level ViewModels: it survives rotation, so the back stack survives rotation. `MainActivity` gets the *same* `Navigator` after being recreated.

```kotlin
@ActivityRetainedScoped
class Navigator @Inject constructor(
  startDestination: NavKey,   // provided as AuthKey by NavigationModule
) {
  val backStack: SnapshotStateList<NavKey> = mutableStateListOf(startDestination)
  ...
}
```

`calculateWindowSizeClass(this)` in `MainActivity` is the other half of the story: it recomputes when the window size changes (rotation, unfolding, multi-window), and screens adapt their layout through `LocalWindowSizeClass`.

#### What goes wrong

- **Adding `android:configChanges` to stop rotation bugs.** It hides the bug for rotation only; process death (next lesson) and other changes still recreate the Activity. Seniors treat this as a code smell outside special cases like video players or games.
- **Holding an Activity in a longer-lived object** (a singleton, a retained component, a ViewModel): after recreation, the old Activity can't be garbage collected. That's a memory leak, and calling into it crashes with "Activity has been destroyed".

### Lesson 1.4: Process death, the bug Flutter developers don't expect

#### Concept

When the user leaves your app and the device needs memory, Android **kills your process**. No callback runs. Later the user returns through Recents, and Android tries to make it look as if nothing happened:

1. It starts a **new process**: new `Application`, new Hilt singletons, everything in memory starts empty.
2. It recreates the Activity that was on top, passing the `savedInstanceState: Bundle` that was saved when the Activity was stopped.
3. Only what was in that `Bundle`, or on disk, comes back.

| Survives process death | Lost on process death |
| --- | --- |
| Saved-state `Bundle`: `rememberSaveable`, `SavedStateHandle` in ViewModels | `ViewModel`s |
| Room, DataStore, files | Hilt singletons and `ActivityRetained` objects |
| WorkManager jobs (stored in its own database) | Any in-memory cache, `StateFlow`, or static field |

The `Bundle` is small (keep it well under the roughly 1 MB binder limit) and holds only simple, serializable values. It's for **UI position and in-progress input**: which screen, which tab, the text typed in a form. Real data belongs on disk.

**Flutter bridge:** Flutter apps lose their state on process death too, and Flutter's `RestorationMixin` / `restorationScopeId` exists exactly for this. Most Flutter apps never use it, so this is usually the first time a Flutter developer meets the problem.

#### How CoShare does it, and where it falls short

The back stack lives in `Navigator`, an `ActivityRetained` object. That survives rotation but **not** process death. Here's what a user sees today:

1. They open a project and start recording an expense (`AddEditEntryKey`), typing an amount and a note.
2. They switch to their bank app to check a figure. Android kills CoShare in the background.
3. They come back. The new `Navigator` starts at `AuthKey`. `AuthState` starts as `Loading`, so the splash shows; then it becomes `Authenticated`, and `MainActivity`'s `LaunchedEffect` calls `navigator.replaceAll(HomeKey)`.
4. They land on Home. The project screen, the entry form and the typed amount are all gone.

The user stays signed in because the session is on disk (`TokenStore`), which shows the rule: disk survives, memory doesn't.

#### Code sample: the fix pattern

Navigation 3 provides a back stack that saves itself into the `Bundle`, because every `NavKey` in CoShare is already `@Serializable`:

```kotlin
// Saved into the saved-state Bundle, so it survives process death.
val backStack = rememberNavBackStack(AuthKey)
```

For form input, a ViewModel can keep its draft in `SavedStateHandle`, which is backed by the same `Bundle`:

```kotlin
@HiltViewModel
class DraftExampleViewModel @Inject constructor(
  private val savedState: SavedStateHandle,
) : ViewModel() {
  // Restored automatically after process death.
  val amount: StateFlow<String> = savedState.getStateFlow("amount", "")

  fun onAmountChanged(value: String) {
    savedState["amount"] = value
  }
}
```

We'll design the full fix for CoShare in Module 7 (Navigation 3) and Module 6 (ViewModel).

#### How to reproduce process death

- **Real process death:** open the app, go to the screen you're testing, press Home, then run `adb shell am kill com.raindropstudio.coshare` and reopen the app from Recents. `am kill` only kills apps in the background, which is exactly what the OS does.
- **Developer options → "Don't keep activities":** destroys every Activity as soon as you leave it. It tests recreation from the `Bundle`, but the process (and its singletons) stays alive, so it isn't a full substitute.
- **Not process death: Force stop** (in Settings, or `adb shell am force-stop`). It also discards the saved state, so the app starts fresh. Useful for testing a clean start, not restoration.

#### What goes wrong

- Screens that read an ID from an in-memory singleton ("the current project") crash or show empty after process death. Pass IDs through the nav key instead, as CoShare does with `ProjectDashboardKey(projectId)`.
- Large objects in the `Bundle` throw `TransactionTooLargeException`.
- A ViewModel that loads data only in its constructor is fine. One that expects a previous screen to have put data into a shared object is not.

### Lesson 1.5: Walking through MainActivity

#### Concept

Modern Android apps use a **single Activity**: one window, with every screen drawn in Compose and switched by a navigation library. That's the same mental model as Flutter's single `FlutterActivity`.

#### How CoShare does it

`MainActivity.kt`, line by line:

**`@AndroidEntryPoint` and `@Inject lateinit var`.** The OS creates Activities through a no-argument constructor, so constructor injection is impossible. Hilt uses field injection instead, filling the fields during `super.onCreate()`. Never touch them before that call.

**`class MainActivity : FragmentActivity()`.** `ComponentActivity` would be enough for a pure Compose app. CoShare uses `FragmentActivity` because `BiometricPrompt` (`core/security/BiometricAuthenticator.kt`) is built on Fragments and requires one. It's preparation for the biometric lock, which isn't wired in yet.

**`enableEdgeToEdge()`.** Draws the app behind the status and navigation bars. Apps targeting Android 15+ get edge-to-edge enforced anyway (CoShare targets API 37), so every screen must handle **insets**: `Scaffold` padding, `WindowInsets.systemBars`, and `Modifier.imePadding()` for the keyboard.

**`setContent { }`.** The bridge from the Activity world into Compose, the equivalent of `runApp`.

**The auth gate.**

```kotlin
LaunchedEffect(authState) {
  when (authState) {
    AuthState.Loading -> Unit
    AuthState.Unauthenticated -> {
      val top = navigator.backStack.lastOrNull()
      if (top is CoShareNavKey && top.requiresAuth) navigator.replaceAll(AuthKey)
      else if (top == null) navigator.replaceAll(AuthKey)
    }
    is AuthState.Authenticated -> {
      val top = navigator.backStack.lastOrNull()
      if (top == null || top == AuthKey) navigator.replaceAll(HomeKey)
    }
  }
}
```

`authState` comes from `AuthRepositoryImpl`, which turns the stored session into a `StateFlow` using `stateIn(applicationScope, SharingStarted.Eagerly, AuthState.Loading)`. `LaunchedEffect(authState)` restarts each time the state changes: signing out from anywhere sends the user back to sign-in, and signing in moves them to Home. Module 4 explains `stateIn`.

**The splash.** While `authState` is `Loading`, the composable `AuthLoadingSplash()` is shown.

#### What goes wrong

- **Two splash screens.** Since Android 12 the system always shows its own splash (app icon on a plain background) during cold start. CoShare then shows a second, in-app splash. The standard fix is the `androidx.core:core-splashscreen` library, using `installSplashScreen().setKeepOnScreenCondition { authState is AuthState.Loading }` so the system splash stays until auth is resolved.
- **Navigation logic in the Activity** is fine at this size, but it isn't unit-testable. Module 7 discusses moving the auth-routing decision somewhere testable.

### Lesson 1.6: The manifest

#### Concept

The manifest is the contract between your app and the OS: identity, components, permissions, and platform behaviour. Gradle merges your manifest with every library's manifest and with build-type overlays.

#### How CoShare does it

`app/src/main/AndroidManifest.xml`, entry by entry:

| Entry | What it does | Why it matters |
| --- | --- | --- |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Normal permissions, granted at install | No prompt needed |
| `CAMERA`, `POST_NOTIFICATIONS` | **Dangerous** (runtime) permissions | Declaring them isn't enough: they must be requested at runtime, and CoShare doesn't do that yet |
| `uses-feature camera required="false"` | Camera is optional | Without it, Google Play hides the app from devices with no camera |
| `android:exported="true"` on `MainActivity` | Other apps (the launcher) may start it | Required since Android 12 for any component with an intent filter |
| `android:allowBackup="false"` plus extraction rules | No cloud backup or device-to-device transfer | Restored encrypted tokens would be unreadable, because Keystore keys never leave the device |
| `windowSoftInputMode="adjustResize"` | The window resizes for the keyboard | With edge-to-edge, screens must also apply `imePadding()` |
| `FileProvider` | Shares files as `content://` URIs | Passing `file://` URIs to other apps (like a camera app) throws `FileUriExposedException` |
| `InitializationProvider` with `tools:node="remove"` | Disables WorkManager auto-init | See Lesson 1.1 |

**Build-type overlays.** `app/src/debug/AndroidManifest.xml` is merged only into debug builds. It adds `networkSecurityConfig`, which allows plain HTTP to the local Supabase server at `10.0.2.2` (the emulator's alias for your computer), and a local-network permission. Release builds never get cleartext access. Android Studio's **Merged Manifest** tab shows the final result.

#### What goes wrong

- **Declared but never requested runtime permissions:** on Android 13+, notifications silently never appear, and camera access throws `SecurityException`.
- **Forgetting `exported`:** the build fails when targeting Android 12+.
- **Cleartext in release:** if the network security config lived in `src/main`, release builds would accept unencrypted HTTP.

### Module 1 interview questions

**Q1. What happens, in order, when Android cold-starts an app?**

The process is forked from Zygote; then `Application.attachBaseContext()`, every `ContentProvider.onCreate()`, `Application.onCreate()`, and finally the component that was requested. Providers running before `Application.onCreate()` is why libraries (and App Startup) use them for early initialization, and why CoShare disables WorkManager's.

**Q2. What's the difference between a configuration change and process death?**

A configuration change destroys and recreates the Activity in the same process, so ViewModels, retained objects and singletons survive. Process death kills the whole process; only the saved-state `Bundle` and data on disk survive. Code that handles rotation correctly can still lose everything on process death.

**Q3. Does `onDestroy()` always run?**

No. It isn't called when the system kills a background process. And when it does run, it may be for a configuration change rather than the user leaving (`isChangingConfigurations` tells you which). Never use it to save state.

**Q4. Why do ViewModels survive rotation, and why don't they survive process death?**

The Activity hands its `ViewModelStore` to the next instance during recreation (the "non-configuration instance" mechanism), so it never leaves memory. Process death clears memory, so it's gone. `SavedStateHandle` covers that gap by writing selected values into the saved-state `Bundle`.

**Q5. Why not add `android:configChanges` to avoid recreation?**

It only covers the listed changes, and process death still recreates everything, so state bugs remain, just rarer and harder to reproduce. It also makes you responsible for reloading resources yourself. It's justified for things like video or camera screens, not as a fix for lost state.

**Q6. How do you test process death?**

Background the app, then run `adb shell am kill <package>` and return through Recents. "Don't keep activities" tests Activity recreation but keeps the process alive. Force stop is a different path: it discards saved state, so the app starts fresh with nothing restored.

**Q7. What belongs in the saved-state `Bundle`, and what doesn't?**

Small UI state needed to put the user back where they were: IDs, selected tab, scroll position, unsaved input. Not data that can be reloaded from the database or network, and nothing large, because of the roughly 1 MB binder transaction limit (`TransactionTooLargeException`).

**Q8. Why can't Activities use constructor injection?**

The framework creates them through reflection with a no-argument constructor. Hilt generates a base class that injects fields during `onCreate`, which is why injected fields are `lateinit var`.

**Q9. What's the difference between normal and dangerous permissions?**

Normal permissions (like `INTERNET`) are granted at install. Dangerous ones (camera, location, and notifications on Android 13+) must also be requested at runtime, and the user can refuse or revoke them at any time, so the app must handle denial.

**Q10. Why might an app disable backup?**

Backed-up data restored to a new device may be useless or harmful. Encrypted tokens, for example, can't be decrypted because Keystore keys don't transfer, which can cause crashes or confusing sign-in states. The alternative is to exclude specific files through backup rules instead of turning backup off entirely.

### Module 1 exercises

1. In Android Studio, open the **Merged Manifest** tab for `app/src/main/AndroidManifest.xml` and find which libraries contributed entries. Confirm the WorkManager initializer is gone.
2. Run the app on an emulator, open a project, start recording an entry, then reproduce process death with `adb shell am kill`. Write down exactly what you see and match it against Lesson 1.4.
3. Repeat exercise 2 with "Don't keep activities" turned on. Note what's different, and explain why.
4. Rotate the emulator on the dashboard. Which state survives, and which component in the code is responsible for each part?
5. Sketch, without coding, how you'd replace `Navigator`'s in-memory list with `rememberNavBackStack` while keeping feature modules able to navigate. Keep your sketch for Module 7.

## Module 2: Gradle and the build *(not started)*

## Module 3: Coroutines in depth *(not started)*

## Module 4: Flow in depth *(not started)*

## Module 5: Hilt *(not started)*

## Module 6: ViewModel, state and UDF *(not started)*

## Module 7: Navigation 3 *(not started)*

## Module 8: Room, offline-first and the outbox *(not started)*

## Module 9: WorkManager and background execution *(not started)*

## Module 10: Networking and security *(not started)*

## Module 11: Compose internals *(not started)*

## Module 12: Testing *(not started)*
