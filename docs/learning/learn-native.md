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

1. **Process, lifecycle and startup.** The four components, the Application, the Activity lifecycle, configuration changes, recreation vs recomposition, process death, single Activity, Intents, a walk through `MainActivity`, and the manifest.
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
| **Deep links, App Links, PendingIntent** | How links and notifications open specific screens (Intents basics are in Module 1) | Invite links (`coshare.app/join/CODE`) that open Invite Preview |
| **Services, foreground services, FCM** | Background limits, Doze mode, notification channels | Push notifications that deep-link into an entry |
| **Runtime permissions** | The Android 13+ notification permission | `CAMERA` is already requested correctly; `POST_NOTIFICATIONS` is declared but never requested |
| **CameraX** | Hardware access, lifecycle-bound cameras | An in-app receipt camera (today CoShare hands off to the system camera app through the Activity Result API, covered in Module 1) |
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

Every lesson in Part 2 follows the same shape:

1. **The one idea:** the concept in plain words, with an everyday analogy and the Flutter equivalent.
2. **How CoShare does it:** a trace through the real files.
3. **Code sample:** the key snippet, trimmed and annotated.
4. **Going deeper** (optional): internals to skip on a first read.
5. **What goes wrong:** the failure mode, often a real flaw in this repo.

Each module ends with **interview questions** (with short model answers) and **exercises**. Side topics that come up while teaching get their own short sections inside the module. Issues found in the app are tracked in `docs/learning/app-improvements.md`.

# Part 2: Lessons

## Module 1: Process, lifecycle and startup

**Why this module comes first:** in Flutter, the engine sits inside one Android Activity and hides almost everything here. As a native developer you own it directly, and most hard Android bugs (lost state, crashes on return, duplicated work) trace back to it.

**How to read it:** each lesson starts with **The one idea** in plain words. **Going deeper** sections hold the internals; skip them on a first read.

### Lesson 1.1: An app has several doors

#### The one idea

**In Flutter, your app starts at `main()`. In Android, the system starts your app whenever it needs one of its "doors", and not every door is a screen.**

Think of your app as a shop with several doors. The front door is for customers: a screen. The back door is for deliveries that arrive while the shop is closed: background work, like a push message or a sync job. Android is the building manager. It holds the keys and opens whichever door is needed. Sometimes it opens only the back door: your app is running, but nothing is on screen.

#### The four doors (the four pillars)

| Door | Plain meaning | Everyday example | Where you met it in Flutter | In CoShare today |
| --- | --- | --- | --- | --- |
| **Activity** | A screen the user sees (the only door with a screen) | Opening WhatsApp | Your whole app is one `FlutterActivity` | `MainActivity` |
| **Service** | Ongoing work with no screen | Spotify playing after you leave it | `firebase_messaging`, `audio_service` | None yet (push notifications later) |
| **BroadcastReceiver** | A quick reaction to a system event | An alarm app re-setting alarms after a restart | `connectivity_plus`, battery listeners | Only through libraries (WorkManager) |
| **ContentProvider** | Sharing data with other apps | Picking a contact from the Contacts app | `image_picker`, contacts plugins | `FileProvider`, App Startup provider |

A few details on each:

- **Activity:** modern apps, CoShare included, use a single Activity and draw every screen inside it with Compose (see "One Activity or many?" after Lesson 1.3).
- **Service:** when a Service does something the user notices, Android requires it to show a notification. That's a **foreground service** (the "now playing" bar). Modern Android restricts background Services heavily, so "do this at some point, even if the app is closed" usually goes to **WorkManager** instead, as CoShare does for syncing.
- **BroadcastReceiver:** must finish within seconds. Longer work is handed to WorkManager. WorkManager's own receivers are how a pending CoShare sync survives a phone restart.
- **ContentProvider:** `FileProvider` safely hands a single file to another app (the camera app writes a receipt photo into it). `InitializationProvider` lets libraries set themselves up when the app starts (see Going deeper).

Every door must be declared in `AndroidManifest.xml`. Android reads the manifest, not your code, to know which doors exist.

#### What happens when a door opens

Whichever door it is:

1. Android creates your **Application** object (the "lights on" step).
2. Then it opens the door that was asked for.

The Application is created **once each time the app starts from scratch**, not once per door. If a background sync is already running and the user then taps the icon, the Application isn't created again; Android just opens the Activity.

The invisible doors can still show the user *something*: a Service handling a push message can post a notification, and tapping that notification opens an Activity.

#### How CoShare does it

`CoShareApplication.kt` is CoShare's Application (why it exists is covered in Lesson 1.6). `MainActivity.kt` is the front door: the one screen that hosts all the others.

**Why this matters:** your code can run without the user opening the app. CoShare's background sync runs with no screen at all. Never write background code that assumes a screen is open.

**Flutter bridge:** that's why `firebase_messaging`'s background handler and `workmanager`'s `callbackDispatcher` must be top-level functions marked `@pragma('vm:entry-point')`. Android opened a back door with no UI running, and the plugin had to start a headless Flutter engine just to run your Dart code.

#### Going deeper: the exact startup order

New processes are forked from **Zygote**, a process that already has the Android framework loaded, so a cold start doesn't load everything from scratch. Then:

1. `Application.attachBaseContext()`
2. `ContentProvider.onCreate()` for every provider in the merged manifest, **before** your `Application.onCreate()`
3. `Application.onCreate()`
4. The requested component: an Activity's `onCreate()`, a receiver's `onReceive()`, a job

Because providers run before your Application, libraries use them to initialize themselves with no code from you. That's convenient, but it's also why CoShare had to intervene for WorkManager.

**The WorkManager problem.** `OutboxSyncWorker` needs repositories injected by Hilt, so WorkManager must build workers with `HiltWorkerFactory`. Hilt's objects only exist after step 3. By default, WorkManager initializes itself in step 2, through App Startup's `InitializationProvider`, with its default factory: too early, and the wrong factory. CoShare fixes it in two parts:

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

`tools:node="remove"` tells the **manifest merger** to drop the WorkManager entry the library contributed. The provider itself stays, because other libraries still use it. The first time anything calls `WorkManager.getInstance(context)`, WorkManager asks the Application for its configuration and gets the Hilt factory.

**Doors you never wrote.** The APK ships a **merged manifest**: yours plus every library's. WorkManager typically adds services and receivers (one reschedules work after a reboot), Firebase Messaging adds a provider, a service and a receiver, and App Startup adds `InitializationProvider`. Check the real list in Android Studio's **Merged Manifest** tab, since library versions change it.

**Which processes are killed first.** Android ranks processes and kills from the bottom when it needs memory: foreground (a screen in use, or a foreground service), then visible, then service, then **cached** (nothing active, kept only for a fast relaunch). As soon as the user leaves CoShare, it's a cached process. That's why Lesson 1.4 matters, and why long work belongs in WorkManager rather than in a coroutine that dies with the process.

#### What goes wrong

- **Leaving the default WorkManager initializer in place:** WorkManager initializes with the default configuration before Hilt exists, and `Configuration.Provider` is never consulted. The default factory can't build CoShare's `@AssistedInject` workers, so every sync fails with "Could not instantiate worker".
- **Heavy work in `Application.onCreate()`:** it runs for every process start, including background ones, so it slows every launch and every sync.
- **Assuming a screen exists:** background code that touches UI state, or holds an Activity `Context`, crashes or leaks. Long-lived objects should use the Application context; CoShare's `SyncScheduler` asks for `@ApplicationContext`.

### Lesson 1.2: The life of a screen (Activity lifecycle)

#### The one idea

**Android calls six methods on your screen as it appears, gets covered, hides and goes away. Each one is a chance to start or stop something.**

#### The six methods, in pairs

They come in matching pairs, like opening and closing brackets. Whatever you start in one, you stop in its partner.

| Opens | Closes | The pair means |
| --- | --- | --- |
| `onCreate` | `onDestroy` | The screen **exists** |
| `onStart` | `onStop` | The screen is **visible** |
| `onResume` | `onPause` | The screen is **in front, taking input** |

| Method | What's happening | Do here | Flutter (rough match) |
| --- | --- | --- | --- |
| `onCreate` | The screen is built, once per instance | Build the UI (`setContent { }`) | `initState` |
| `onStart` | The screen becomes visible | Start things the user needs to see updating | `inactive` |
| `onResume` | In front, the user can interact | Things needing full focus, like a camera preview | `resumed` |
| `onPause` | Partly covered, losing focus | Pause focus-only things; keep it quick | `inactive` |
| `onStop` | Fully hidden | Stop invisible updates; save anything important | `hidden` / `paused` |
| `onDestroy` | Being thrown away | Final cleanup, but don't rely on it | `detached` |

#### Common journeys

| What the user does | Methods called |
| --- | --- |
| Opens the app | `onCreate` → `onStart` → `onResume` |
| A dialog covers part of the screen | `onPause` (then `onResume` when it closes) |
| Presses Home | `onPause` → `onStop` |
| Comes back | `onStart` → `onResume` (no new `onCreate`) |
| Presses Back to leave the app | `onPause` → `onStop` → `onDestroy` |
| Rotates the phone | `onPause` → `onStop` → `onDestroy`, then a new screen: `onCreate` → `onStart` → `onResume` |

**Visible but not in front means `onPause`; not visible at all means `onStop`.** The system permission dialog is a good test: it's a separate Activity from the Android system, drawn with a see-through background. Your screen gets `onPause` because another Activity is in front, but not `onStop`, because it's still visible behind it.

Two facts matter more than the tables:

1. `onDestroy` doesn't mean the user left. It also happens on every configuration change (Lesson 1.3).
2. After `onStop`, Android may close the whole app **without** calling `onDestroy` (Lesson 1.4). Never wait until `onDestroy` to save something.

#### How CoShare does it

`MainActivity` only overrides `onCreate`. Everything else reacts to the lifecycle through lifecycle-aware tools:

```kotlin
// MainActivity.kt, inside setContent { }
val authState by authRepository.authState.collectAsStateWithLifecycle()
```

`collectAsStateWithLifecycle()` listens only while the screen is at least visible (started), and stops when the app goes to the background. It's like a `StreamBuilder` that pauses itself in the background, saving battery. The plain `collectAsState()` keeps listening in the background, which is why the project standards forbid it.

#### Other things with lifecycles

| Thing | Starts | Ends | One line |
| --- | --- | --- | --- |
| **Application** | The app process starts | The process is killed | Lives the longest; created once per run |
| **Activity** | `onCreate` | `onDestroy` | The six methods above |
| **ViewModel** | First used by a screen | The screen is truly finished | Survives rotation, which is its whole point (Module 6) |
| **Composable** | Enters the UI | Leaves the UI | `initState` / `dispose` via `LaunchedEffect` and `DisposableEffect` (Module 11) |
| **Service** | `onCreate` / start | `onDestroy` | Lives while background work runs |
| **BroadcastReceiver** | `onReceive` | When `onReceive` returns | One method; must finish in seconds |
| **ContentProvider** | `onCreate`, at app start | The process is killed | Created very early, lives as long as the app |

**The ladder:** the Application outlives the ViewModel, which outlives the Activity, which outlives a Composable. Where you keep state decides how long it lives. That's the thread through the rest of this module.

#### What goes wrong

- **Collecting flows with `lifecycleScope.launch { flow.collect { } }` in an Activity** keeps collecting after `onStop`. Outside Compose, use `repeatOnLifecycle(Lifecycle.State.STARTED) { ... }`.
- **Saving data in `onDestroy`:** it may never run. Save when data changes, or at the latest in `onStop`.

### Lesson 1.3: When Android rebuilds your screen

#### The one idea

**When certain phone settings change, Android destroys your screen and creates a brand-new one.** These are **configuration changes**: rotating the phone, switching the phone's dark mode, changing the phone's language or font size, unfolding a foldable, resizing in split-screen. Android rebuilds so the new screen loads the right layout, colours and text.

#### Flutter bridge: why this feels new

Rotate a Flutter app and your state survives, because Flutter's `MainActivity` declares `android:configChanges="orientation|screenSize|uiMode|locale|..."` in the manifest: "don't rebuild me, I'll handle it." Flutter then just rebuilds widgets. Native apps normally don't do that. They let Android rebuild, and keep state somewhere that survives. Using `configChanges` to dodge the rebuild is usually a shortcut that hides bugs instead of fixing them.

#### What survives

The new screen does **not** automatically get the previous state. It starts empty, then rebuilds itself from whatever state survived. Keeping that state safe is your job.

| Survives a rebuild | Lost in a rebuild |
| --- | --- |
| **ViewModel** | Variables kept on the Activity itself |
| `rememberSaveable { }` | Plain `remember { }` |
| Anything on disk (database, DataStore) | Anything holding a reference to the old Activity |
| The app's singletons (like repositories) | — |

**Analogy:** moving to a new house. The **ViewModel** is a moving box you take with you. `rememberSaveable` is a sticky note in your pocket. Plain `remember` is writing on the old house's whiteboard: it stays behind.

**The rule:** important screen state goes in a ViewModel. Small UI details the user would be annoyed to lose, like typed text, go in `rememberSaveable`. Plain `remember` is for things that are fine to reset. Example: a counter in `remember { mutableStateOf(0) }` tapped to 5 shows **0** after rotation.

#### Recreation vs recomposition

Two words that are easy to mix up:

- **Recreation:** destroy the old Activity and create a fresh one. Caused by **system** changes.
- **Recomposition:** the same Activity stays; Compose redraws the parts of the UI whose state changed, like Flutter's `build()` after `setState`. Happens constantly in a Compose app, for any state change.

| | Changed in CoShare's own settings | Changed in phone settings |
| --- | --- | --- |
| Activity | **Same one** stays alive | Old one **destroyed**, new one **created** |
| Lifecycle methods | None | `onPause` → `onStop` → `onDestroy`, then `onCreate` → `onStart` → `onResume` |
| What redraws the UI | Recomposition | A brand-new screen |

CoShare's own dark-mode and font-size settings only update a saved preference. `MainActivity` reads it as a live stream, and Compose recomposes with new colours. Nothing is destroyed.

#### Phone settings vs app state

There are two kinds of information:

1. **The phone's settings** (dark mode, language, font size, orientation): Android calls these the **configuration**. Your app doesn't own or save them; it reads them from Android.
2. **Your app's state** (typed text, selected tab, loaded data): what you keep in a ViewModel or `rememberSaveable`.

When the phone switches from dark to light:

1. Android updates the configuration to light. This happens first.
2. The old screen closes (`onPause` → `onStop`). Android saves its saved state: a snapshot of *your* state, not the theme.
3. `onDestroy` on the old screen.
4. The new screen is created with the **new** configuration, the saved state, and the same ViewModel.
5. When it draws, it asks the phone "dark mode?" and gets no.

**Never copy a phone setting into your state.** A ViewModel that stored `isDark = true` would survive the rebuild still saying `true`, and the app would wrongly stay dark. Read it from Android when you need it.

#### How CoShare decides between its setting and the phone's

Settings changed inside CoShare are saved by CoShare in **DataStore** (`data/local/preferences/UserPreferencesDataSource.kt`), the equivalent of Flutter's `shared_preferences`. The phone's settings are owned by Android. CoShare's theme preference has three options, and one of them means "follow the phone":

```kotlin
// core/ui/theme/Theme.kt
fun ThemePreference.isDarkResolved(): Boolean = when (this) {
  ThemePreference.SYSTEM -> isSystemInDarkTheme() // ask the phone, right now
  ThemePreference.LIGHT -> false                  // the app's choice wins
  ThemePreference.DARK -> true                    // the app's choice wins
}
```

There's no conflict to resolve: the **user** decides, through that choice. It's Flutter's `ThemeMode.light / dark / system`. CoShare saves the **choice**, not the result, so System is always correct after a change. If the user picked Dark in CoShare and the phone switches to light, the screen is still recreated, but CoShare stays dark.

**Default for new users:** `domain/model/UserPreferences.kt` sets `themePreference = ThemePreference.LIGHT`, so a new user with a dark phone sees a light app until they change it. That's a product decision, not a rule; many apps default to System.

**Choose Dark in CoShare, then rotate:** Compose recomposes to dark, then rotation recreates the Activity, and the new one reads the preference again. The choice survives because it's **on disk**, not because it was in the screen's saved state.

#### What goes wrong

- **Adding `android:configChanges` to stop rotation bugs:** hides the bug for the listed changes only. Process death (Lesson 1.4) still rebuilds everything.
- **Holding an Activity in a longer-lived object** (a singleton, a ViewModel): the old Activity can't be garbage collected after recreation. That's a leak, and calling into it crashes.
- **A possible flash in CoShare (unverified):** `MainActivity` collects preferences with `initialValue = UserPreferences()`, whose default theme is Light. A new Activity uses that value until the saved preference is read, so a dark-theme user may see a brief light flash when rotating.
- **A photo that can be lost in CoShare (unverified):** `feature/ledger/entry/AddEditEntryRoute.kt` keeps `pendingCameraUri` and `pendingCameraFile` in plain `remember`. While the camera app is open, CoShare is in the background. If the phone rotates then, CoShare's Activity is recreated, both reset to `null`, and the photo is ignored when the camera returns. `rememberSaveable` would keep them.

### Side topic: One Activity or many?

#### The one idea

**In CoShare, and most modern apps, there is exactly one Activity, like Flutter. Screens are composables, the equivalent of Flutter widgets.**

| Flutter | CoShare |
| --- | --- |
| One `FlutterActivity` | One `MainActivity` |
| Screens are widgets | Screens are composables (`HomeScreen`, `ProjectDashboardScreen`) |
| Navigator / GoRouter switches widgets | Navigation 3 switches composables |

Older Android apps used **one Activity per screen** (`LoginActivity`, `HomeActivity`), moving between them with Intents. You'll still meet this in older codebases and interviews. Single-Activity replaced it because moving between composables is faster, sharing state is easier, and configuration changes are handled in one place.

Other Activities still appear on top of yours: system ones (the permission dialog, the Google sign-in sheet), other apps' (the camera app), and occasionally a second Activity of your own for a special entry point such as a home-screen widget. CoShare's manifest declares only `MainActivity`.

### Side topic: Intents

#### The one idea

**An Intent is a message to Android saying "I want something done." Android finds the right door and opens it.**

| Kind | You say | Example |
| --- | --- | --- |
| **Explicit** | *Exactly which* component to open | "Open `SettingsActivity` in my app" |
| **Implicit** | *What* you want done; Android finds an app | "Take a photo", "open this link", "share this text" |

**Flutter bridge:** `url_launcher` (view a URL), `share_plus` (share) and `image_picker` (camera or gallery) all send implicit Intents for you.

**Rule of thumb:** an Intent that talks to **another app** is almost always implicit, because you can't know which camera, browser or gallery is installed. Explicit Intents are mostly for **your own app's components**. Targeting another app by package name is possible but breaks if it isn't installed.

#### Intent vs intent filter

The manifest doesn't contain Intents; it contains **intent filters**, an app's advertisement of what it can handle. CoShare's `MainActivity` has one:

```xml
<intent-filter>
    <action android:name="android.intent.action.MAIN" />
    <category android:name="android.intent.category.LAUNCHER" />
</intent-filter>
```

| | Who writes it | What it says |
| --- | --- | --- |
| Intent filter (`MAIN` + `LAUNCHER`) | CoShare, in its manifest | "Show me in the app drawer; this Activity is my start screen" |
| Intent | The launcher, when the icon is tapped | "Start that Activity" |

When CoShare is installed, the launcher finds every Activity with `MAIN` + `LAUNCHER` and shows an icon for it. Remove the filter and CoShare installs fine but has no icon.

#### When several apps can handle it

Android shows a chooser. Your Intent stays implicit; **Android resolves it** and delivers it to the chosen app's Activity. Every Intent ends at exactly one component; the difference is who decided. "Always" makes that app the default, so the chooser is skipped next time (users can clear defaults in Settings). Share sheets use `Intent.createChooser(...)` to force the chooser every time.

#### In CoShare: receipt photos

`feature/ledger/entry/AddEditEntryRoute.kt` uses the **Activity Result API**: launch another app's Activity and get a result back.

```kotlin
val cameraLauncher = rememberLauncherForActivityResult(
  contract = ActivityResultContracts.TakePicture(),
) { success ->
  // runs when the camera app returns: true if a photo was taken
}

cameraLauncher.launch(uri) // "camera app, please save a photo here"
```

| CoShare code | Intent underneath | Kind |
| --- | --- | --- |
| `ActivityResultContracts.TakePicture()` | `ACTION_IMAGE_CAPTURE` (any camera app) | Implicit |
| `ActivityResultContracts.PickVisualMedia()` | Android's Photo Picker (`ACTION_OPEN_DOCUMENT` on older phones) | Implicit |
| `ActivityResultContracts.RequestPermission()` | The system permission dialog | Implicit |

The `uri` comes from `FileProvider`, which gives the camera app permission to write into one specific CoShare file and nothing else.

**For later:** a **deep link** is an intent filter that lets a URL open your app (CoShare invite links, not built yet). A **PendingIntent** is an Intent handed to someone else to fire later on your behalf, like a notification that opens your app when tapped.

### Lesson 1.4: When Android closes your whole app

#### The one idea

**If your app is in the background and the phone needs memory, Android can close your entire app without warning. When the user comes back, Android tries to make it look as if nothing happened, but only some things come back.** This is **process death**.

1. The user is in CoShare, then switches to their bank app.
2. The phone runs low on memory. Android closes CoShare completely. **No lifecycle method is called**, not even `onDestroy`.
3. Later, the user taps CoShare in Recents.
4. Android starts CoShare **from scratch** (a new `CoShareApplication`), then tries to bring back the screen the user was on.

To the user it looks like returning. To your code it's a brand-new start. It's normal, not a crash, and most common on phones with less memory.

#### Rotation vs process death

| | Rotation (1.3) | Process death (1.4) |
| --- | --- | --- |
| What's thrown away | Just the screen | **The whole app** |
| ViewModel | Survives | **Lost** |
| Repositories, `Navigator` (singletons) | Survive | **Lost** |
| `rememberSaveable` | Survives | **Survives** |
| Disk (database, DataStore, WorkManager jobs) | Survives | **Survives** |

**Analogy:** rotation is moving house with your boxes. Process death is the house burning down: only the sticky note in your pocket (`rememberSaveable`) and the bank vault (disk) survive.

#### How the sticky note survives

Before your app goes into the background, Android asks it for a small package called the **saved state**, and keeps it **outside** your app. When your app is rebuilt, Android hands it back. `rememberSaveable` writes into it, and so does a ViewModel's `SavedStateHandle` (Module 6). Keep it small (well under the roughly 1 MB limit) and use it for **where the user was**: which screen, which tab, what they were typing. Real data belongs on disk.

**Flutter bridge:** Flutter apps face this too; `RestorationMixin` exists for it, but most Flutter apps never use it.

#### In CoShare: what comes back today

| | After process death | Why |
| --- | --- | --- |
| The login | **Comes back** | Saved on disk (`core/security/TokenStore.kt`) |
| Entries already synced | **Come back** | On the server, and cached in Room |
| Entries not yet synced | **Come back** | Waiting in the outbox in Room; WorkManager still sends them |
| The screen the user was on | **Lost** | The screen list lives in `Navigator`, in memory |
| A half-typed Add Entry form | **Lost** | The draft lives in the ViewModel, in memory |

Android was ready to hand back the saved state; CoShare just doesn't put its screen list or drafts there yet. The fix:

```kotlin
// Navigation 3: a back stack saved into the saved state
// (every CoShare NavKey is already @Serializable, which this needs).
val backStack = rememberNavBackStack(AuthKey)
```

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

The full design is in Module 7 (Navigation 3) and Module 6 (ViewModel).

#### How to see it yourself

- **Real process death:** open the app, go to the screen you're testing, press Home, run `adb shell am kill com.raindropstudio.coshare`, then reopen from Recents. `am kill` only kills background apps, which is exactly what the OS does.
- **Developer options → "Don't keep activities":** destroys each Activity as soon as you leave it. It tests recreation from the saved state, but the process and its singletons stay alive, so it's close to process death, not identical.
- **Not process death: Force stop** (Settings, or `adb shell am force-stop`). It discards the saved state too, so the app starts fresh. Useful for testing a clean start.

#### What goes wrong

- Screens that read an ID from an in-memory singleton ("the current project") crash or show empty. Pass IDs through the nav key, as CoShare does with `ProjectDashboardKey(projectId)`.
- Large objects in the saved state throw `TransactionTooLargeException`.

**The rule to take away:** memory for speed, saved state for where the user was, disk for real data.

### Lesson 1.5: Walking through MainActivity

#### The one idea

**`MainActivity` is CoShare's front door, and its `main()` + `runApp()` rolled into one. It gets its tools, prepares the window, and hands everything to Compose.**

#### Part 1: Getting its tools

```kotlin
@AndroidEntryPoint
class MainActivity : FragmentActivity() {

  @Inject
  lateinit var authRepository: AuthRepository
  ...
}
```

`@AndroidEntryPoint` tells Hilt to fill in this Activity's dependencies; each `@Inject lateinit var` is one of them. They can't come through the constructor because **Android creates the Activity**, always through an empty constructor, so nothing can be passed in. Hilt fills the fields in during `super.onCreate()`; `lateinit` means "set later, before I use it". The same applies to the other pillars and the Application, which is why `CoShareApplication` also uses `@Inject lateinit var`. **Flutter bridge:** like `ref.read(...)` instead of constructor parameters.

#### Part 2: Which kind of Activity

`ComponentActivity` would be enough for a pure Compose app. CoShare uses `FragmentActivity` because the fingerprint/face dialog (`BiometricPrompt`, in `core/security/BiometricAuthenticator.kt`) requires it: preparation for the app lock, which isn't switched on yet.

#### Part 3: Drawing behind the system bars

`enableEdgeToEdge()` lets the app draw behind the status and navigation bars. Content must then avoid sitting under them, using **insets** (`Scaffold` padding, `WindowInsets.systemBars`, `Modifier.imePadding()` for the keyboard). **Flutter bridge:** what `SafeArea` does. Apps targeting Android 15+ are edge-to-edge whether they call this or not (CoShare targets API 37).

#### Part 4: Handing over to Compose

```kotlin
setContent {
  CoShareTheme(...) {
    AppNavigation(...)
  }
}
```

`setContent` is the bridge into Compose: your `runApp()`. The theme wraps everything, like `MaterialApp`'s theme, and `AppNavigation` shows the current screen.

#### Part 5: The sign-in gate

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

`authState` comes from `AuthRepositoryImpl`, which turns the stored session into a live value. `LaunchedEffect(authState)` runs its block every time it changes: signing out from anywhere goes to sign-in, signing in goes to Home. **Flutter bridge:** GoRouter's `redirect` reacting to an auth notifier. While the state is `Loading`, `AuthLoadingSplash()` shows the CoShare logo.

#### What goes wrong

- **Two splash screens.** Since Android 12, Android always shows its own splash during a cold start, then CoShare shows a second one. The fix is the `androidx.core:core-splashscreen` library, using `installSplashScreen().setKeepOnScreenCondition { authState is AuthState.Loading }`.
- **Navigation logic in the Activity** is fine at this size, but not unit-testable. Module 7 discusses moving it.

**The rule to take away:** keep `MainActivity` thin. Get tools, set up the window, hand over to Compose. CoShare follows this well.

### Lesson 1.6: The manifest

#### The one idea

**`AndroidManifest.xml` is your app's ID card. Android reads it, not your code, to know what your app is, which doors it has, and what it may do.** It's the same file you edited in Flutter to add permissions or deep links; now you own all of it. If a component isn't declared, Android doesn't know it exists.

| Section | What it says | CoShare's |
| --- | --- | --- |
| **Permissions** | "My app may need these" | Internet, network state, camera, notifications |
| **Application** | App-wide settings | Its class (`.CoShareApplication`), icon, name, theme |
| **Components** | The doors | `MainActivity`, `FileProvider`, `InitializationProvider` |

#### `android:name=".CoShareApplication"`

This attribute on `<application>` tells Android which class to create as the Application. The leading `.` means "inside my app's package", filled in from `namespace = "com.raindropstudio.coshare"` in `app/build.gradle.kts`, so it expands to `com.raindropstudio.coshare.CoShareApplication`. `.MainActivity` works the same way.

Without it, Android uses the plain default `Application`, so `@HiltAndroidApp` never runs, Hilt is never set up, and the app **crashes on launch** when `MainActivity` asks for its dependencies. There's no compile error: manifest mistakes show up as crashes. If you rename the class, use Android Studio's Refactor → Rename, which updates the manifest too.

#### Why a separate CoShareApplication?

Because CoShare needs app-wide setup that runs once, before any door opens. The default `Application` does nothing, so you subclass it. It's the equivalent of the code in Flutter's `main()` before `runApp()`, with one difference: it runs for **every** door, including a background sync with no screen. CoShare's does two things, and both require it:

1. `@HiltAndroidApp` builds Hilt's app-wide container. Hilt requires an Application to attach to; without it, no `@AndroidEntryPoint` works.
2. It hands WorkManager the Hilt-aware worker factory (Lesson 1.1).

Keep it small and fast: it runs on every start, so heavy work slows every launch and every background job. Set things up lazily instead.

#### Permissions: two kinds

| Kind | Example | How it's granted |
| --- | --- | --- |
| **Normal** | `INTERNET` | Automatically, at install. Declaring is enough. |
| **Dangerous (runtime)** | `CAMERA`, `POST_NOTIFICATIONS` | Declaring isn't enough: the app must ask the user while running, and the user can refuse or later revoke it. |

- **`CAMERA` is handled correctly.** Before opening the camera, `AddEditEntryRoute.kt` checks the permission every time and asks if needed with `cameraPermissionLauncher.launch(Manifest.permission.CAMERA)`. If the user refuses, it shows a message instead of crashing. **Flutter bridge:** what `permission_handler` does.
- **`POST_NOTIFICATIONS` is declared but never requested.** This permission only exists from **Android 13**; on older phones notifications are allowed by default, so the same code works on an old phone and fails on a new one. Without it, a push message still **arrives** and the app's code still runs (it could quietly refresh a ledger), but the visible notification is silently **not shown**. CoShare has no push setup yet, so it must be requested when push notifications are built.

#### Two settings worth understanding

- **`android:exported="true"` on `MainActivity`:** "other apps may open this." The launcher is another app, so `MainActivity` must be exported. Since Android 12, every component with an intent filter must state `true` or `false`, or the build fails.
- **`android:allowBackup="false"`:** turns off Google's automatic backup. CoShare's login token is encrypted with a key that never leaves the phone, so a restored token couldn't be decrypted on a new phone and would cause confusing sign-in errors. Users simply sign in again.

| Other entries | What they do |
| --- | --- |
| `uses-feature camera required="false"` | Camera is optional; without it, Google Play would hide CoShare from phones with no camera |
| `windowSoftInputMode="adjustResize"` | The window resizes for the keyboard; with edge-to-edge, screens also apply `imePadding()` |
| `FileProvider` | Shares single files as `content://` URIs; passing `file://` URIs to other apps throws `FileUriExposedException` |

#### The manifest you write isn't the final one

At build time, Gradle merges your manifest, every library's manifest (WorkManager and Firebase add their own doors), and build-type extras. `app/src/debug/AndroidManifest.xml` applies only to **debug** builds: it adds a network security config that allows plain HTTP to the local test server at `10.0.2.2` (the emulator's name for your computer), plus a local-network permission. Release builds never get it, so the real app only uses HTTPS. See the result in Android Studio's **Merged Manifest** tab.

#### What goes wrong

- **Declared but never requested runtime permissions:** notifications never appear on Android 13+; camera access throws `SecurityException`.
- **Forgetting `exported`:** the build fails when targeting Android 12+.
- **Cleartext in release:** if the network security config lived in `src/main`, release builds would accept unencrypted HTTP.

**The rule to take away:** if Android needs to know it before your code runs (doors, permissions, app-wide behaviour), it goes in the manifest. Dangerous permissions need both: declared, and requested at runtime.

### Module 1 interview questions

**Q1. What happens, in order, when Android cold-starts an app?**

The process is forked from Zygote; then `Application.attachBaseContext()`, every `ContentProvider.onCreate()`, `Application.onCreate()`, and finally the requested component. Providers running before `Application.onCreate()` is why libraries (and App Startup) use them for early initialization, and why CoShare disables WorkManager's.

**Q2. Name the four Android components and when each is used.**

Activity (a screen), Service (ongoing work with no screen, often a foreground service with a notification), BroadcastReceiver (a short reaction to a system event, finishing within seconds), ContentProvider (sharing data with other apps, also used by libraries for early initialization). All must be declared in the manifest.

**Q3. Does `onDestroy()` always run?**

No. It isn't called when the system kills a background process. When it does run, it may be for a configuration change rather than the user leaving (`isChangingConfigurations` tells you which). Never use it to save state.

**Q4. A dialog-style Activity opens over yours. Which callbacks does your Activity get?**

Only `onPause`, because it's still visible behind the other Activity. `onStop` comes only when it's fully hidden.

**Q5. What's the difference between a configuration change and process death?**

A configuration change destroys and recreates the Activity in the same process, so ViewModels, retained objects and singletons survive. Process death kills the whole process; only the saved state and disk survive. Code that handles rotation correctly can still lose everything on process death.

**Q6. Recreation vs recomposition?**

Recreation destroys and creates the Activity, caused by configuration changes. Recomposition redraws the parts of the Compose UI whose state changed, with the same Activity. An in-app theme toggle is recomposition; changing the phone's dark mode is recreation.

**Q7. Why do ViewModels survive rotation but not process death?**

The Activity hands its `ViewModelStore` to the next instance during recreation, so it never leaves memory. Process death clears memory. `SavedStateHandle` covers the gap by writing selected values into the saved state.

**Q8. Why shouldn't you store a value like "is the phone in dark mode" in a ViewModel?**

It's configuration, owned by Android. The ViewModel survives the recreation caused by changing it, so the stored copy goes stale. Read configuration from Android when needed, and store only the user's choice (Light / Dark / System).

**Q9. Why not add `android:configChanges` to avoid recreation?**

It only covers the listed changes, and process death still recreates everything, so the state bugs remain, just rarer. It also makes you reload resources yourself. It's justified for screens like video or camera, not as a fix for lost state.

**Q10. How do you test process death?**

Background the app, run `adb shell am kill <package>`, return through Recents. "Don't keep activities" tests Activity recreation but keeps the process alive. Force stop discards saved state, so it tests a clean start instead.

**Q11. What belongs in the saved state, and what doesn't?**

Small UI state needed to put the user back where they were: IDs, selected tab, scroll position, unsaved input. Not data that can be reloaded, and nothing large (`TransactionTooLargeException` past roughly 1 MB).

**Q12. Why can't Activities use constructor injection?**

The framework creates them through a no-argument constructor. Hilt generates a base class that injects fields during `onCreate`, hence `@Inject lateinit var`. The same holds for Services, receivers and the Application.

**Q13. Why do most apps have a custom `Application` class?**

For app-wide setup that must exist before any component runs; Hilt requires one (`@HiltAndroidApp`). It runs on every process start, including background ones, so it must stay light.

**Q14. Explicit vs implicit Intent? Intent vs intent filter?**

An explicit Intent names the component; an implicit one describes an action and lets Android (or the user, through a chooser) pick the app. An intent filter is the manifest declaration of what a component can handle; the Intent is the request. Every Intent ends at one component; the difference is who chose it.

**Q15. Normal vs dangerous permissions?**

Normal permissions are granted at install. Dangerous ones (camera, location, notifications on Android 13+) must also be requested at runtime, and the user can refuse or revoke them, so check before each use.

**Q16. Without `POST_NOTIFICATIONS`, does a push message arrive?**

Yes. Delivery and your code still run; only showing the visible notification is blocked. On Android 12 and older the permission doesn't exist and notifications are allowed by default.

**Q17. Why might an app disable backup?**

Restored data may be useless or harmful on a new device. Keystore-encrypted tokens can't be decrypted there because keys don't transfer. The alternative is excluding specific files with backup rules.

### Module 1 exercises

1. In Android Studio, open the **Merged Manifest** tab for `app/src/main/AndroidManifest.xml`. Find which libraries contributed components, and confirm the WorkManager initializer is gone.
2. On an emulator, open a project, start recording an entry, then reproduce process death with `adb shell am kill`. Write down what you see and compare it with Lesson 1.4.
3. Repeat exercise 2 with "Don't keep activities" turned on. Note the differences and explain them.
4. Rotate the emulator on the dashboard. Which state survives, and which code keeps each part? Then set CoShare's theme to Dark and rotate: do you see a brief light flash?
5. Start taking a receipt photo, rotate the phone while the camera app is open, then take the photo. Is it attached? Explain with Lesson 1.3.
6. Change the phone's dark mode with CoShare's theme set to System, then to Light. Predict what happens before you try it.
7. Sketch, without coding, how you'd replace `Navigator`'s in-memory list with `rememberNavBackStack` while keeping features able to navigate. Keep the sketch for Module 7.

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
