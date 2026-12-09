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
7. **Navigation 3.** How the back stack works, auth gating in `MainActivity`, notification deep links (`NotificationDeepLinkParser`), and a real bug: the back stack lives in a DI-scoped object, so it is lost on process death.

### Part D: Data and background work

8. **Room, offline-first and the outbox.** Entities, DAOs, `Flow` queries, migrations, transactions, and the single-source-of-truth pattern.
9. **WorkManager and background execution.** Constraints, chaining and backoff, `HiltWorkerFactory`, and why `ExistingWorkPolicy.REPLACE` in `SyncScheduler.kt` can cancel a photo upload that's halfway through.
10. **Networking and security.** Ktor and OkHttp, token refresh with a `Mutex`, the Keystore and Tink, and network security config (cleartext allowed only in debug).

### Part E: Compose at senior level

11. **Compose internals.** Composition, layout and draw phases, stability and skippability, `remember` vs `rememberSaveable`, `derivedStateOf`, side-effect APIs, CompositionLocals (theming), and adaptive layouts. `ProjectDashboardScreen.kt` (2,100 lines) is the case study.
12. **Testing.** Fakes vs mocks, `runTest` and test dispatchers, testing ViewModels, and the current gap: zero instrumented tests, so nothing tests Room, workers or the UI on a device.

## 1.3 Senior topics, and where CoShare stands

CoShare is being built while this track is written, so this table tracks each topic. **Built** means CoShare now has it and a module teaches it; **Partly** means some of it exists; **Not yet** means it's still to practise.

| Topic | Why it matters | Where it fits in CoShare | Status |
| --- | --- | --- | --- |
| **Process death and `SavedStateHandle`** | The most common source of senior-level bugs | Keep the Add Entry draft and the nav back stack after the OS kills the app | Not yet |
| **Deep links, App Links, PendingIntent** | How links and notifications open specific screens (Intents basics are in Module 1) | Notification taps open the right screen (`core/notifications/`); invite links (`coshare.app/join/CODE`) still to do | Partly |
| **Services, foreground services, FCM** | Background limits, Doze mode, notification channels | `CoShareMessagingService` receives push messages; `CoShareNotificationHelper` owns the channel | Built |
| **Runtime permissions** | The Android 13+ notification permission | `CAMERA` asked before taking a photo; `POST_NOTIFICATIONS` asked from the Settings push toggle | Built |
| **Biometric authentication** | `BiometricPrompt`, app lock, lifecycle timing | App lock overlay in `MainActivity` | Built |
| **CameraX** | Hardware access, lifecycle-bound cameras | An in-app receipt camera (today CoShare hands off to the system camera app through the Activity Result API, covered in Module 1) | Not yet |
| **WebSockets and lifecycle-aware connections** | When to connect and disconnect (`repeatOnLifecycle`, `ProcessLifecycleOwner`) | Project Chat (`data/remote/source/ChatRealtimeSource.kt`) | Built |
| **Paging 3** | Large lists with a database-plus-network setup (`RemoteMediator`) | The ledger feed currently pages by offset by hand | Not yet |
| **R8, ProGuard and release builds** | Shrinking, obfuscation, rules for serialization and reflection | Turn on minify and fix what breaks | Not yet |
| **Baseline profiles and performance** | Startup time, jank, Macrobenchmark, Perfetto | Cold start, and scrolling the dashboard | Not yet |
| **Memory and leaks** | Context leaks, LeakCanary, the Android Studio profiler | Audit the Activity-scoped navigation and Context use | Not yet |
| **Modularization** | Build speed, enforced boundaries, convention plugins | Split the single `:app` into `:core`, `:data` and `:feature:*` modules | Not yet |
| **Accessibility and localization** | Semantics, TalkBack, plural strings, right-to-left layouts, Bengali | Money amounts read aloud correctly; a `values-bn` translation | Partly (accessible colour swatches) |
| **App widgets (Glance) and shortcuts** | Surfaces outside the app | A home-screen widget showing the vault balance | Not yet |
| **CI and Play delivery** | App bundles, signing, staged rollouts, Play policies | The account-deletion requirement in the Master Plan | Not yet |

## 1.4 Lesson format

Every lesson in Part 2 follows the same shape:

1. **Real-life moment:** a short work situation this lesson helps you handle, so you know why it's worth learning.
2. **The one idea:** the concept in plain words, with an everyday analogy and the Flutter equivalent.
3. **How CoShare does it:** a trace through the real files.
4. **Code sample:** the key snippet, trimmed and annotated.
5. **Going deeper** (optional): internals to skip on a first read.
6. **What goes wrong:** the failure mode, often a real flaw in this repo.

Each module ends with **interview questions** (fundamentals, then real-world scenarios, each with a short model answer) and **exercises** (exploring the app, then real-world drills). Side topics that come up while teaching get their own short sections inside the module. Issues found in the app are tracked in `docs/learning/app-improvements.md`.

# Part 2: Lessons

## Module 1: Process, lifecycle and startup

**Why this module comes first:** in Flutter, the engine sits inside one Android Activity and hides almost everything here. As a native developer you own it directly, and most hard Android bugs (lost state, crashes on return, duplicated work) trace back to it.

**How to read it:** each lesson starts with **The one idea** in plain words. **Going deeper** sections hold the internals; skip them on a first read.

### Lesson 1.1: An app has several doors

> **Real-life moment:** A push message arrives while CoShare is closed. No screen appears, yet `CoShareApplication.onCreate` runs, and if it does heavy work there, every push slows the phone down. After this lesson you'll know which of your code runs when, and why "the app isn't open" doesn't mean your code isn't running.

#### The one idea

**In Flutter, your app starts at `main()`. In Android, the system starts your app whenever it needs one of its "doors", and not every door is a screen.**

Think of your app as a shop with several doors. The front door is for customers: a screen. The back door is for deliveries that arrive while the shop is closed: background work, like a push message or a sync job. Android is the building manager. It holds the keys and opens whichever door is needed. Sometimes it opens only the back door: your app is running, but nothing is on screen.

#### The four doors (the four pillars)

| Door | Plain meaning | Everyday example | Where you met it in Flutter | In CoShare today |
| --- | --- | --- | --- | --- |
| **Activity** | A screen the user sees (the only door with a screen) | Opening WhatsApp | Your whole app is one `FlutterActivity` | `MainActivity` |
| **Service** | Ongoing work with no screen | Spotify playing after you leave it | `firebase_messaging`, `audio_service` | `CoShareMessagingService` (receives push messages) |
| **BroadcastReceiver** | A quick reaction to a system event | An alarm app re-setting alarms after a restart | `connectivity_plus`, battery listeners | Only through libraries (WorkManager) |
| **ContentProvider** | Sharing data with other apps | Picking a contact from the Contacts app | `image_picker`, contacts plugins | `FileProvider`, App Startup provider |

A few details on each:

- **Activity:** modern apps, CoShare included, use a single Activity and draw every screen inside it with Compose (see "One Activity or many?" after Lesson 1.3).
- **Service:** when a Service does something the user notices, Android requires it to show a notification. That's a **foreground service** (the "now playing" bar). Modern Android restricts background Services heavily, so "do this at some point, even if the app is closed" usually goes to **WorkManager** instead, as CoShare does for syncing. CoShare's one Service, `core/notifications/CoShareMessagingService.kt`, is woken by Firebase when a push message arrives, even if the app is closed: a back door in action.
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

> **Real-life moment:** A video keeps playing after the user switches apps, or the camera stays busy so other apps can't use it. Both bugs mean something wasn't stopped in the right callback. This lesson tells you which callback is the right one.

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

> **Real-life moment:** A user rotates the phone halfway through typing an expense, and the form goes blank. It's one of the most common Android bug reports. After this lesson you'll know why it happens and which state survives.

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

> **Real-life moment:** In a code review or an interview, someone asks: "Why does this app have only one Activity, and when would you add a second?" This short topic gives you the answer.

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

> **Real-life moment:** Sharing a receipt, opening a link, taking a photo with the camera app, opening the right screen from a notification: all of these are Intents. When "Share" crashes on one user's phone, this is where you look.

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

#### In CoShare: notifications use an explicit Intent

When a push message arrives, `core/notifications/CoShareNotificationHelper.kt` builds the Intent a tap will send:

```kotlin
val launchIntent = Intent(context, MainActivity::class.java).apply { // explicit: names MainActivity
  flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
  NotificationDeepLinkParser.writeToIntent(this, data) // extras: which project or entry to open
}
val pendingIntent = PendingIntent.getActivity(
  context, requestCode, launchIntent,
  PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
)
```

- It's **explicit**, because it targets CoShare's own Activity.
- **Extras** are small key-value values carried by an Intent, here the project and entry IDs.
- A **PendingIntent** is an Intent handed to someone else (here, the system's notification shade) to fire later on your behalf. `FLAG_IMMUTABLE` stops the receiver changing it.
- **Deep link:** `NotificationDeepLinkParser` turns those extras into a list of screens. URL deep links (for invite links) are still to come.

The Module 1 refresh below shows how `MainActivity` receives this Intent.

### Lesson 1.4: When Android closes your whole app

> **Real-life moment:** A user leaves to copy a one-time code from their bank app, comes back, and the form is empty. QA can't reproduce it, because it only happens when the phone is short of memory. This lesson shows why, and how to reproduce it in ten seconds.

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

> **Real-life moment:** On your first day in a new Android team, `MainActivity` is usually the first file you open. Reading it quickly tells you how the app starts, signs users in and shows its UI.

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

`ComponentActivity` would be enough for a pure Compose app. CoShare uses `FragmentActivity` because the fingerprint/face dialog (`BiometricPrompt`, in `core/security/BiometricAuthenticator.kt`) requires it. CoShare now has an app lock built on it (see the Module 1 refresh).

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

> **Real-life moment:** Notifications never show on Android 13 phones, or Google Play rejects the upload because of a manifest error. The manifest is where Android reads what your app is and what it's allowed to do, so both problems start here.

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
- **`POST_NOTIFICATIONS` is asked only from Settings.** This permission only exists from **Android 13**; on older phones notifications are allowed by default, so the same code works on an old phone and fails on a new one. Without it, a push message still **arrives** and the app's code still runs (it could quietly refresh a ledger), but the visible notification is silently **not shown**. CoShare asks when the user turns on push in Settings (`feature/settings/SettingsRoute.kt`), and `CoShareNotificationHelper` checks the permission before every notification. The gap: push is **on by default**, so a new user who never opens Settings is never asked (item 9 in `docs/learning/app-improvements.md`).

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

### Module 1 refresh: what the app added since

> **Real-life moment:** A user taps a notification while the app is already open, and a second copy of the screen appears. Or the app lock doesn't kick in when the app goes to the background. This section shows how CoShare handles both.

CoShare kept growing after this module was first written. Push notifications, the app lock and Settings added new Module 1 material to `MainActivity.kt`.

#### `singleTop` and `onNewIntent`

**The one idea: when CoShare is already open and a notification is tapped, Android hands the new Intent to the existing screen instead of opening a second copy.**

The manifest now declares `android:launchMode="singleTop"` on `MainActivity`, and the notification's Intent adds `FLAG_ACTIVITY_SINGLE_TOP`. If `MainActivity` is already on top, Android doesn't create a new one; it calls `onNewIntent` on the existing one:

```kotlin
override fun onNewIntent(intent: Intent) {
  super.onNewIntent(intent)
  setIntent(intent) // so later reads of `intent` see the new one
  NotificationDeepLinkParser.parseIntent(intent)?.let { deepLink ->
    pendingDeepLink = deepLink
  }
}
```

| How the Intent arrives | Which method sees it |
| --- | --- |
| App not running, notification tapped | `onCreate`, via `intent` |
| App already open, notification tapped | `onNewIntent` |

Both paths parse the notification's extras into `pendingDeepLink`. The sign-in gate then navigates there, but only once the user is signed in and the app isn't locked.

#### Reacting to a lifecycle event from Compose

The app lock locks CoShare whenever it goes to the background:

```kotlin
LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
  if (authState is AuthState.Authenticated && prefs.biometricLockEnabled /* ... */) {
    isAppLocked = true
  }
}
```

`LifecycleEventEffect` runs its block when the Activity reaches that lifecycle event: `onStop` from Lesson 1.2, without overriding `onStop` in the Activity. When the user returns, the lock overlay is already showing, and `BiometricPrompt` asks for a fingerprint or face.

#### State on the Activity: Lesson 1.3 in real code

`MainActivity` now keeps some state as fields on the Activity itself:

```kotlin
private var pendingDeepLink by mutableStateOf<List<CoShareNavKey>?>(null)
private var isAppLocked by mutableStateOf(false)
private var hasAppliedInitialColdLock by mutableStateOf(false)
```

Lesson 1.3's table says fields on the Activity are **lost** when it's recreated. Two likely consequences, both still to be checked on a device:

- **The lock may ask again after every rotation.** The new Activity starts with `hasAppliedInitialColdLock = false`, so the "lock on cold start" logic runs again, even though the user just unlocked.
- **A notification deep link may be applied again.** `onCreate` parses `intent` on every creation, so after a rotation (or a return after process death) the original notification Intent can be read a second time. A common fix is to handle the launch Intent only when `savedInstanceState == null`, the sign that this is a genuinely new start.

Both are tracked in `docs/learning/app-improvements.md` (items 10 and 11).

### Module 1 interview questions

Q1–Q23 check the basics. Q24 onwards are asked the way interviews usually do: a real bug or complaint, where they're checking whether you can find the cause.

#### Fundamentals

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

**Q18. What are the launch modes?**

`standard` (the default: a new instance every time), `singleTop` (reuse the instance if it's already on top of the task, delivering the Intent to `onNewIntent`), `singleTask` (one instance in its task; anything above it is cleared) and `singleInstance` (one instance, alone in its own task). Android 12 added `singleInstancePerTask`. CoShare's `MainActivity` uses `singleTop`.

**Q19. When is `onNewIntent` called, and why call `setIntent` inside it?**

When an existing Activity is reused for a new Intent (`singleTop` on top, or `singleTask`) instead of creating a new one. `getIntent()` still returns the *original* Intent unless you call `setIntent(intent)`, so code that reads `intent` later would see stale data.

**Q20. What is a `PendingIntent`, and why must it say mutable or immutable?**

An Intent wrapped as a token that another app (the notification system, alarms) can fire later *as your app*. Since Android 12, apps targeting it must choose `FLAG_IMMUTABLE` or `FLAG_MUTABLE`. Immutable is the safe default, because nobody else can change where it points; CoShare's notifications use it.

**Q21. When is `onSaveInstanceState` called?**

When the Activity might be destroyed and recreated later: on configuration changes and when it goes to the background. On Android 9 and newer it runs after `onStop`; before that it ran before `onStop`. It isn't called when the user finishes the Activity with Back, because nothing needs restoring.

**Q22. Why use lifecycle-aware tools instead of overriding `onStart` and `onStop`?**

They keep the start and stop code together and can't forget the "stop" half. `collectAsStateWithLifecycle` stops collecting a Flow when the screen goes below STARTED, and `LifecycleEventEffect` reacts to a single event from Compose. Overriding callbacks spreads one feature across several methods of the Activity.

**Q23. What is a task, and how does it relate to Recents?**

A task is a stack of Activities the user moves through for one job; each card in Recents is a task. Back pops the top Activity; when the task is empty it closes. Activities from other apps can join your task (like the camera app during a receipt photo).

#### Real-world scenarios

**Q24. Users say: "I filled the form, switched to my bank app for the OTP, came back, and everything was empty." Why, and how do you fix it?**

While the user was away, Android killed the process to free memory (process death). The form lived only in memory, in the ViewModel or plain `remember`, so it was lost. Keep typed input in `SavedStateHandle` or `rememberSaveable`, and test with `adb shell am kill`. CoShare's Add Entry screen has exactly this gap (improvement 2).

**Q25. Crash reports show a `NullPointerException` (or `lateinit property has not been initialized`) that you can't reproduce. The stack trace is on a detail screen. What's a likely cause?**

Process death. After it, Android restarts the app directly on the last screen, skipping the screens that normally set things up. If an earlier screen put "the current project" into a singleton, that singleton is now empty. Pass what a screen needs as arguments, or reload it from disk, and never rely on a singleton filled in by an earlier screen.

**Q26. Cold start takes three seconds. How do you investigate it?**

Measure first: Logcat's `Displayed` line, or `adb shell am start -W`, reports the time to the first frame. Then look at what runs before it: `Application.onCreate`, library ContentProviders, and work in the first Activity's `onCreate`. Fixes: move work off the main thread or make it lazy, initialize libraries on demand (App Startup), use Baseline Profiles, and use the SplashScreen API to keep the system splash up instead of a second in-app one (CoShare's improvement 6).

**Q27. Tapping a notification while the app is open creates a second copy of the screen, and Back shows the first one. What's wrong?**

The Activity uses the default `standard` launch mode, so each Intent creates a new instance. Use `singleTop` (in the manifest or with `FLAG_ACTIVITY_SINGLE_TOP`) and handle the Intent in `onNewIntent`, which is what CoShare does.

**Q28. After rotating the phone, a one-time action happens again: the app lock asks again, a snackbar re-shows, or navigation jumps back. Why?**

The "already done" flag lived somewhere that doesn't survive recreation (a field on the Activity), or the action is read again on every creation (like the launch Intent in `onCreate`). Keep the flag in a ViewModel or saved state, and handle the launch Intent only when `savedInstanceState == null`. CoShare has both risks (improvements 10 and 11).

**Q29. Memory keeps growing every time the user rotates the screen. What's the classic cause?**

Something long-lived holds a reference to the Activity: a singleton, a static field, a ViewModel or a callback storing an Activity `Context`. After each rotation the old Activity can't be freed. Use the application `Context` for long-lived objects (Hilt's `@ApplicationContext`), never put Views or Activities in a ViewModel, and catch leaks with LeakCanary.

**Q30. Work started in a background Service stops when the user leaves the app, or crashes with `IllegalStateException` on Android 8+. Why?**

Android 8 limited background execution: apps in the background can't start ordinary services, and running ones are stopped after a short time. For deferrable work use WorkManager (CoShare's sync uses it); for work the user is aware of right now, use a foreground service with a visible notification.

**Q31. Analytics shows the app's start-up code running twice per launch. How?**

The app has more than one process (a component declared with `android:process`, often by a library). Each process creates its own `Application` and runs `onCreate`. Check the current process name and only initialize what that process needs.

**Q32. The app crashes with `TransactionTooLargeException` when the user presses Home. What happened?**

When the app goes to the background, the saved state is sent to the system in one parcel, limited to about 1 MB for everything in flight. Something large was put in it: a list, a bitmap, a big object. On Android 7+ that crashes the app. Save IDs, and reload the data.

**Q33. A user denied the camera permission twice, and now tapping "Take photo" does nothing. Why?**

Since Android 11, two denials mean "don't ask again": the system no longer shows the dialog, and the request returns denied immediately. Check `shouldShowRequestPermissionRationale` to explain why you need it, and once it's permanently denied, offer a button that opens the app's system settings.

**Q34. Opening a link or "Share" crashes on some phones with `ActivityNotFoundException`. Why?**

An implicit Intent was sent, but no app on that phone handles it. Catch the exception, or check first. Since Android 11, checking which apps can handle an Intent also needs a `<queries>` entry in the manifest (package visibility); without it the check says "none" even when an app exists.

**Q35. A user taps a notification while signed out. What should happen, and how does CoShare handle it?**

Don't drop the deep link and don't show the protected screen. Remember the destination, sign the user in (and unlock the app), then navigate. CoShare keeps it in `pendingDeepLink`, and the sign-in gate applies it only when the user is signed in and the app isn't locked.

**Q36. The app loses the user's place when they open split screen or unfold a foldable phone. Why?**

Both change the window size, which is a configuration change, so the Activity is recreated, just like rotation. On large screens and foldables this happens far more often than rotation. The fix is the same: keep state in a ViewModel and saved state, not in the Activity. Testing only on a phone held upright hides these bugs.

**Q37. "The app freezes and Android shows 'App isn't responding'." What is that, and what usually causes it?**

An ANR: the main thread was blocked, for example no response to a tap within about 5 seconds, or a BroadcastReceiver running longer than about 10 seconds. Common causes are disk or network work on the main thread (often in `Application.onCreate` or `onCreate`), a lock held by a background thread, or a very slow database query. Find them with the ANR traces in Play Console, and catch them early with `StrictMode` in debug builds.

**Q38. A BroadcastReceiver uploads data when it fires, but the upload often never finishes. Why?**

`onReceive` runs on the main thread and the system may kill the process soon after it returns, since a receiver alone doesn't keep the app alive. Even `goAsync()` only buys about 10 seconds. Hand the work to WorkManager from `onReceive` and return straight away.

**Q39. A receiver declared in the manifest for "network connectivity changed" stopped firing on newer phones. Why?**

Since Android 8, receivers declared in the manifest no longer get most *implicit* broadcasts (ones not addressed to your app); only a short list of exceptions, like `BOOT_COMPLETED`, still arrive. Register the receiver at runtime while the app is running, or better, use WorkManager with a network constraint, which runs the work when the network is available.

**Q40. Scheduled reminders stop after the phone restarts, and for some users after they "force stop" the app. Why?**

Alarms are cleared on reboot: re-schedule them from a `BOOT_COMPLETED` receiver (which needs the `RECEIVE_BOOT_COMPLETED` permission). WorkManager does that for you. Force stop is stronger: Android cancels the app's alarms and jobs, and the app receives no broadcasts until the user opens it again. Nothing can work around that, by design.

**Q41. A reminder that should fire at 9:00 fires at 9:20 when the phone has been idle. Why?**

Doze and App Standby: an idle phone batches background work into maintenance windows to save battery, so inexact alarms and WorkManager jobs are deferred. For truly time-critical alarms there are exact alarms, which since Android 12 need the `SCHEDULE_EXACT_ALARM` permission (on Android 14 it's denied by default for most apps; calendar and alarm-clock apps can use `USE_EXACT_ALARM`). For server-driven events, a high-priority FCM message can wake the app.

**Q42. A security review says "another app can open your internal screen with crafted data". How is that possible?**

The Activity is **exported**: any app can start it. Since Android 12, every component with an intent filter must state `android:exported`. Only the launcher Activity and real entry points should be exported, and their Intent extras must be treated as untrusted input. In CoShare only `MainActivity` is exported (it has to be, for the launcher); the providers and the messaging service are `exported="false"`. Its notification extras are parsed by `NotificationDeepLinkParser`, which should reject anything unexpected.

**Q43. Code that starts an Activity from a Service crashes with "Calling startActivity() from outside of an Activity context requires FLAG_ACTIVITY_NEW_TASK". And even with the flag, nothing opens on Android 10+. Why?**

A non-Activity `Context` has no task to put the new screen in, so the flag is required. And since Android 10 apps generally can't open screens while they're in the background, so a sudden screen doesn't interrupt the user. The supported way is a notification whose tap opens the screen, which is exactly CoShare's push design.

**Q44. The camera returns a photo, but the app had been killed while the camera was open. Does the result arrive?**

Yes, if the launcher is registered every time the screen is created: `registerForActivityResult` (or Compose's `rememberLauncherForActivityResult`) before the screen is started, never conditionally inside a click handler. Android then delivers the stored result to the new instance. What gets lost is anything the screen kept only in memory, like the `Uri` it asked the camera to write to. That's CoShare's improvement 3 (`pendingCameraUri` in plain `remember`).

**Q45. After raising `targetSdk` to Android 15, a button at the bottom of the screen is hidden behind the navigation bar. Why?**

Android 15 enforces edge-to-edge for apps targeting it: the app draws behind the status and navigation bars, and the app must move its own content out of the way. In Compose use `Scaffold` padding or `Modifier.windowInsetsPadding` / `safeDrawingPadding`. Lesson 1.5 shows CoShare drawing behind the system bars.

**Q46. You override `onBackPressed` to show "Discard changes?", but on newer phones the back gesture skips it. Why?**

`onBackPressed` is deprecated, and with predictive back (Android 14+, when the app opts in) the system needs to know *in advance* whether the app will handle Back, so it can show the right animation. Register handling ahead of time with `OnBackPressedDispatcher`, or `BackHandler(enabled = ...)` in Compose, switching it on only while there's something to discard. CoShare's Settings screen does exactly that while the profile is being edited.

**Q47. A user changes the phone's language and half the app is still in the old language. Why?**

The Activity is recreated, so text from resources reloads, but text computed earlier and stored somewhere longer-lived doesn't: strings built in a ViewModel, in the `Application` or in a singleton with `getString`. Keep resource IDs in state and resolve the text in the UI, or rebuild those strings when the configuration changes. It's Q8's lesson again: configuration belongs to Android.

### Module 1 exercises

Exercises 1–7 explore the app as it is. Exercises 8 onwards copy real situations: a bug report or a measurement, which you reproduce and explain. Several also settle "Needs device check" items in `docs/learning/app-improvements.md`; update an item's status when you've seen the result. Anything you edit to experiment, put back afterwards.

#### Explore the app

1. In Android Studio, open the **Merged Manifest** tab for `app/src/main/AndroidManifest.xml`. Find which libraries contributed components, and confirm the WorkManager initializer is gone.
2. On an emulator, open a project, start recording an entry, then reproduce process death with `adb shell am kill`. Write down what you see and compare it with Lesson 1.4.
3. Repeat exercise 2 with "Don't keep activities" turned on. Note the differences and explain them.
4. Rotate the emulator on the dashboard. Which state survives, and which code keeps each part? Then set CoShare's theme to Dark and rotate: do you see a brief light flash?
5. Start taking a receipt photo, rotate the phone while the camera app is open, then take the photo. Is it attached? Explain with Lesson 1.3.
6. Change the phone's dark mode with CoShare's theme set to System, then to Light. Predict what happens before you try it.
7. Sketch, without coding, how you'd replace `Navigator`'s in-memory list with `rememberNavBackStack` while keeping features able to navigate. Keep the sketch for Module 7.

#### Real-world drills

8. **"The app is slow to open."** Run `adb shell am force-stop com.raindropstudio.coshare`, then `adb shell am start -W -n com.raindropstudio.coshare/.MainActivity` and note `TotalTime` (a cold start). Press Back and start it again (warm), then press Home and start it again (hot). Why are the three numbers different? Which Lesson 1.1 steps does each one skip? (Interview Q26.)
9. **"Which callbacks ran?"** Temporarily add a `LifecycleEventObserver` in `MainActivity` that logs every event. *Before* each action, write down your prediction, then check Logcat: press Home; open Recents; rotate; open the camera for a receipt photo; trigger the notification permission dialog from Settings. Which ones gave only `ON_PAUSE`, and why? Remove the logging afterwards. (Lesson 1.2, Q4.)
10. **"Is there a second copy?"** With CoShare open, run `adb shell am start -n com.raindropstudio.coshare/.MainActivity`. Then run `adb shell dumpsys activity activities` and count the `MainActivity` entries in CoShare's task. Explain the result using `singleTop`, and predict what you'd see with the default `standard` mode. (Q18, Q27.)
11. **Bug check: the lock after rotation (improvement 10).** Turn on the app lock in Settings, press Home, return and unlock, then rotate. Does the fingerprint/face prompt appear again? (On an emulator, add a fingerprint in the phone's settings and use the emulator's *Extended controls > Fingerprint* to touch it.) Explain what you see with Lesson 1.3. (Q28.)
12. **Bug check: the deep link after rotation (improvement 11).** If push notifications work on your setup, open CoShare from a notification, go back to Home inside the app, then rotate. Do you land on the notification's screen again? Then try the same after a process death (`adb shell am kill`). (Q28, Q19.)
13. **"The form was empty when I came back."** On the Add Entry screen, type an amount and a note, press Home, run `adb shell am kill com.raindropstudio.coshare`, and return through Recents. What survived, what didn't, and which line of code would keep it? (Q24, improvement 2.)
14. **"Notifications never show up."** On an Android 13+ emulator, uninstall and reinstall CoShare, sign in, and use the app without opening Settings. Run `adb shell dumpsys package com.raindropstudio.coshare` and find `POST_NOTIFICATIONS`: is it granted? Then deny it twice from the Settings toggle and see what the toggle does the third time. (Q16, Q33, improvement 9.)
15. **Leak hunt, on paper.** Search the code for `@ApplicationContext` (for example `data/di/DatabaseModule.kt`). For each place, explain why it must be the application `Context` and not an Activity. Then look for any singleton or ViewModel that stores a `Context`, `View` or `Activity`. (Q29.)
16. **Mock interview: from tap to first frame.** Without notes, explain out loud, in two minutes, what happens from tapping CoShare's icon until the first screen is drawn: the launcher Intent, Zygote, `CoShareApplication`, providers, `MainActivity`, `setContent`, the sign-in gate. Record yourself, then check it against Lessons 1.1, 1.5 and 1.6.
17. **"It resets on my foldable."** With the lifecycle logging from exercise 9 in place, put CoShare in split screen and drag the divider, or use a resizable or foldable emulator and fold it. Count how many times `MainActivity` is recreated. Which screens keep their state, and which don't? (Q36.)
18. **"Half the app is in the old language."** Open a CoShare screen, then change the phone's language in system settings and return. Is the Activity recreated? CoShare only ships `res/values/` (English), so the text won't change: what *would* you need to add to translate it, and where could stale text hide? (Q47.)
19. **Security review: exported components.** Open the Merged Manifest and list every component with `android:exported="true"`, including ones added by libraries. For each one, write who is allowed to start it and why it must be exported. Then read `NotificationDeepLinkParser` and note what happens if another app sends `MainActivity` unexpected extras. (Q42.)
20. **"Find the ANR before users do."** Temporarily turn on `StrictMode` in `CoShareApplication.onCreate` for debug builds (`detectDiskReads`, `detectDiskWrites`, `detectNetwork`, `penaltyLog`). Use the app for a few minutes and collect every violation from Logcat. Which ones happen at start-up? Remove it afterwards. (Q37, Q26.)
21. **"Did the back gesture skip my dialog?"** Open Settings, start editing the profile, and use the back gesture. Then find the `BackHandler` in `feature/settings/SettingsRoute.kt` and explain why it has `enabled = uiState.isEditingProfile` instead of always being on. (Q46.)

## Module 2: Gradle and the build

**Why this module matters:** in Flutter, `flutter build apk` hid the Android build from you, but it was running Gradle underneath the whole time. In native Android, the build is yours: which libraries, which Android versions, which settings go into each kind of build. Most "it works on my machine" problems live here.

### Lesson 2.1: What Gradle is, and the files that drive it

> **Real-life moment:** A new teammate clones CoShare, and the build fails with a Gradle version error, while yours works fine. Knowing the wrapper and the build files lets you fix that in minutes instead of an afternoon.

#### The one idea

**Gradle is the build tool that turns CoShare's code and resources into an installable app. A handful of files tell it what to do, and unlike `pubspec.yaml`, they're written in code (Kotlin).**

**Analogy:** Gradle is a kitchen. The build files are the recipe: which ingredients (libraries), which appliances (plugins), how to cook each dish (debug or release). `pubspec.yaml` is a shopping list; a Gradle file is a recipe that can include decisions ("if it's raining, use the oven").

**Flutter bridge:** every Flutter app has an `android/` folder containing Gradle files, and `flutter build apk` ends up running Gradle there. You've probably edited `android/app/build.gradle` to change `minSdkVersion`. In CoShare that folder *is* the project.

#### The files, top to bottom

| File | What it decides | Flutter equivalent |
| --- | --- | --- |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/` | Which Gradle version runs | FVM pinning a Flutter version |
| `settings.gradle.kts` | Which modules exist, and where libraries are downloaded from | The list of packages in a workspace |
| `build.gradle.kts` (root) | Which plugins the project may use | — |
| `app/build.gradle.kts` | The app's recipe: plugins, Android settings, dependencies | `pubspec.yaml` + `android/app/build.gradle` |
| `gradle/libs.versions.toml` | Every library and its version, in one list | The `dependencies:` section of `pubspec.yaml` |
| `gradle.properties` | Settings for the build itself (memory, caching) | — |
| `local.properties` | Machine-specific values, never committed | A git-ignored `.env` file |

#### How CoShare does it

**The wrapper.** `gradle/wrapper/gradle-wrapper.properties` pins the Gradle version:

```properties
distributionUrl=https\://services.gradle.org/distributions/gradle-9.9.3-bin.zip
```

You never install Gradle yourself. Running `./gradlew` (or `gradlew.bat` on Windows) downloads exactly this version the first time, so every developer and every CI machine builds with the same one.

**`settings.gradle.kts`** names the modules and the download sources:

```kotlin
rootProject.name = "CoShare"
include(":app")   // CoShare has a single module, :app
```

Its `repositories` blocks list where libraries come from: `google()` (Android and AndroidX libraries) and `mavenCentral()` (most other Kotlin and Java libraries). These play the role of pub.dev.

**The two `build.gradle.kts` files.** The root one only *declares* the plugins (`apply false`); `app/build.gradle.kts` *uses* them. With one module that split looks unnecessary, but it's the standard shape that lets more modules share plugin versions later (see Modularization in Part 1).

**`gradle.properties`** tunes the build: `org.gradle.jvmargs=-Xmx2048m` gives Gradle 2 GB of memory, `org.gradle.caching=true` reuses earlier build results, and `org.gradle.configuration-cache=true` skips re-reading the build files when nothing changed. Those last two are why the second build is much faster than the first.

#### Going deeper: two Java versions

Gradle is a Java program, so it needs a JDK to run, and CoShare's code is compiled for a Java version too. They aren't the same here:

- `gradle/gradle-daemon-jvm.properties` asks for **JDK 25 to run Gradle itself**. The `foojay-resolver-convention` plugin in `settings.gradle.kts` downloads it automatically if it's missing.
- `app/build.gradle.kts` says `jvmToolchain(17)`: **CoShare's code is compiled with JDK 17**.

The README's "JDK 17" requirement describes the second; Gradle fetches the first for you.

#### What goes wrong

- **Running a globally installed `gradle` instead of `./gradlew`:** a different Gradle version may not understand the build files. Always use the wrapper.
- **Committing `local.properties`:** it holds paths and values for your machine only. CoShare's `.gitignore` excludes it, and `local.properties.example` shows what goes in it.

### Lesson 2.2: Libraries and the version catalog

> **Real-life moment:** You add one library and the build fails with a version conflict, or the app grows by several megabytes because a test library shipped inside it. This lesson shows where libraries are declared and how to see what actually got included.

#### The one idea

**Every library CoShare uses is listed once, with its version, in `gradle/libs.versions.toml`. `app/build.gradle.kts` then picks from that list, and says *how* each library is used.**

#### The version catalog

`gradle/libs.versions.toml` has three main sections:

```toml
[versions]
room = "2.8.5"

[libraries]
androidx-room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
androidx-room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }

[plugins]
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
```

- `[versions]` names each version once. Updating Room means changing one line, and both Room libraries follow.
- `[libraries]` gives each library a short name.
- `[plugins]` does the same for plugins (Lesson 2.3).

In the build file, each name becomes a typed accessor: dashes turn into dots, so `androidx-room-runtime` becomes `libs.androidx.room.runtime`. Android Studio autocompletes them, and a typo is a build error instead of a silent mistake.

**Flutter bridge:** like the `dependencies:` section of `pubspec.yaml`, but kept in its own file so several modules can share it.

#### How a library is used: the configuration

Each line in `dependencies { }` starts with a word saying *when and how* the library is needed:

| Configuration | Meaning | CoShare example |
| --- | --- | --- |
| `implementation` | Compiled into the app | `implementation(libs.androidx.room.runtime)` |
| `ksp` | A code generator, run at build time only (Lesson 2.6) | `ksp(libs.androidx.room.compiler)` |
| `testImplementation` | Only for unit tests on your computer | `testImplementation(libs.junit)` |
| `androidTestImplementation` | Only for tests that run on a device | `androidTestImplementation(libs.androidx.test.runner)` |
| `debugImplementation` | Only in debug builds | `debugImplementation(libs.androidx.compose.ui.tooling)` (Compose previews) |
| `coreLibraryDesugaring` | Makes newer Java APIs work on older phones (Lesson 2.4) | `coreLibraryDesugaring(libs.desugar.jdk.libs)` |

**Flutter bridge:** `implementation` is a normal dependency and `testImplementation` is a `dev_dependency`. Flutter has nothing like `ksp`, because `build_runner` sits outside the build; Gradle runs code generators as part of every build.

#### BOMs: versions chosen as a set

Some libraries come in families that must match. Instead of versioning each one, CoShare imports a **BOM** (Bill of Materials), a published list of versions known to work together:

```kotlin
val composeBom = platform(libs.androidx.compose.bom)
implementation(composeBom)
implementation(libs.androidx.compose.material3) // no version: the BOM supplies it
```

The same happens with `platform(libs.firebase.bom)` for Firebase. That's why some `[libraries]` entries in the catalog have no version at all.

#### What goes wrong

- **Version conflicts:** two libraries need different versions of a third. Gradle picks the highest by default, which usually works, but not always. `./gradlew :app:dependencies` prints the full tree, showing what was picked and why.
- **`implementation` where `testImplementation` was meant:** the test library ships inside the real app, making it bigger.

### Lesson 2.3: Plugins

> **Real-life moment:** After upgrading Kotlin, the build suddenly says Hilt's generated classes don't exist. Plugins and their versions are usually behind errors like that, and this lesson shows how they fit together.

#### The one idea

**A plugin teaches Gradle a new skill. Out of the box, Gradle doesn't know what an Android app or Kotlin code is; plugins add that.**

#### CoShare's plugins

The top of `app/build.gradle.kts`:

```kotlin
plugins {
  alias(libs.plugins.android.application)    // Android Gradle Plugin (AGP): build an Android app
  alias(libs.plugins.compose.compiler)       // compile @Composable functions
  alias(libs.plugins.kotlin.serialization)   // generate JSON code for @Serializable classes
  alias(libs.plugins.ksp)                    // run code generators (Room, Hilt)
  alias(libs.plugins.hilt)                   // wire Hilt into the build
}
```

| Plugin | Skill it adds | Without it |
| --- | --- | --- |
| **Android Gradle Plugin** (`android.application`) | Everything Android: the `android { }` block, resources, the manifest, packaging the app. It also compiles Kotlin. | Gradle couldn't build an app at all |
| **Compose compiler** | Turns `@Composable` functions into code that can recompose | Compose code fails to compile |
| **Kotlin serialization** | Writes the JSON code for `@Serializable` classes (DTOs, nav keys) | `@Serializable` classes can't be converted to JSON |
| **KSP** | Runs annotation processors (Lesson 2.6) | Room and Hilt generate nothing |
| **Hilt** | Connects Hilt's generated code to your classes | `@AndroidEntryPoint` and `@HiltAndroidApp` don't work |
| **Google Services** | Reads `google-services.json` for Firebase (push) | Firebase can't find its project settings |

**Flutter bridge:** Flutter's `android/app/build.gradle` has a `plugins { }` block too, usually with `com.android.application` and `dev.flutter.flutter-gradle-plugin`. The Flutter plugin is what compiles and packages your Dart code.

#### Going deeper: where's the Kotlin plugin?

Older Android projects also listed `org.jetbrains.kotlin.android`. CoShare doesn't, because AGP 9 compiles Kotlin by itself ("built-in Kotlin"). The Compose compiler and serialization plugins are still separate, because they add extra steps on top of normal Kotlin compilation.

#### A Gradle file is code

On the machine this module was written on, `app/build.gradle.kts` had a local, uncommitted change: the Google Services plugin is applied only if a `google-services.json` file exists.

```kotlin
if (file("google-services.json").exists() ||
  file("src/debug/google-services.json").exists() ||
  file("src/release/google-services.json").exists()
) {
  apply(plugin = libs.plugins.google.services.get().pluginId)
}
```

The committed version applies the plugin always, so a build fails on any machine without that (secret, git-ignored) file. This version lets the app build without it, at the cost of push notifications not working in that build. It's a good illustration: `pubspec.yaml` can't make decisions, but a Gradle file can.

#### What goes wrong

- **A plugin in the root file without `apply false`:** it gets applied to the root project too, which isn't an app, and the build fails.
- **Plugin versions that don't match:** for example, a KSP version made for a different Kotlin version. Keeping every version in the catalog makes these easy to line up.

### Lesson 2.4: The `android { }` block

> **Real-life moment:** Google Play rejects your upload ("target API level too low" or "version code already used"), or the app crashes only on Android 7 phones. All three come from settings in this one block.

#### The one idea

**The `android { }` block describes the app to Android: its identity, which Android versions it supports, and its version number.**

```kotlin
android {
  namespace = "com.raindropstudio.coshare"
  compileSdk = 37

  defaultConfig {
    applicationId = "com.raindropstudio.coshare"
    minSdk = 24
    targetSdk = 37
    versionCode = 1
    versionName = "1.0.0"
  }
}
```

#### Two names that look the same

| Setting | What it is | Can it change later? |
| --- | --- | --- |
| `applicationId` | The app's identity on phones and on Google Play | **Never** after publishing; a new ID is a different app |
| `namespace` | The Kotlin/Java package for generated code like `R` and `BuildConfig`, and what `.MainActivity` in the manifest expands to (Lesson 1.6) | Yes, it's internal |

They're equal in CoShare, which is common, but they mean different things. Flutter's `android/app/build.gradle` has both too.

#### Three SDK numbers

| Setting | Meaning | CoShare |
| --- | --- | --- |
| `minSdk` | The oldest Android version the app installs on | 24 (Android 7.0) |
| `targetSdk` | The Android version the app is designed and tested for; Android applies that version's rules | 37 |
| `compileSdk` | The Android version whose APIs the code can see while compiling | 37 |

`targetSdk` is a promise: "I've handled the rules up to this version." Several Module 1 behaviours come from it. Edge-to-edge is enforced because CoShare targets Android 15 or later, and the notification permission applies because it targets Android 13 or later. Google Play also requires a recent `targetSdk` for new updates.

#### Version number and name

- `versionCode = 1` is a whole number that **must increase** with every release; Google Play rejects an upload with the same or a lower code.
- `versionName = "1.0.0"` is what users see.

**Flutter bridge:** `version: 1.0.0+1` in `pubspec.yaml` is exactly these two: `1.0.0` is the version name, and `+1` is the version code.

#### Going deeper: Java versions and desugaring

```kotlin
compileOptions {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
  isCoreLibraryDesugaringEnabled = true
}
```

CoShare uses `java.time` (`LocalDate`, `Instant`, `Duration`) for dates, for example in `data/mapper/ChatMapper.kt`. Android only includes `java.time` from **Android 8.0 (API 26)**, but CoShare's `minSdk` is 24. **Desugaring** fixes that: at build time, the build adds a copy of the needed `java.time` code to the app, so it also runs on Android 7. That's what `isCoreLibraryDesugaringEnabled` and the `coreLibraryDesugaring` dependency do.

#### What goes wrong

- **Using an API newer than `minSdk`:** the app compiles (because `compileSdk` is newer) but crashes on older phones. Android Studio's lint warns about this; that's why CoShare's notification code checks `Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU` before using the Android 13 permission.
- **Raising `targetSdk` without testing:** new rules switch on. Always check the "behaviour changes" notes for that Android version.

### Lesson 2.5: Build-time configuration

> **Real-life moment:** QA tests a build that talks to your laptop's server instead of the real one, and a whole day of bug reports is useless. Build-time configuration decides which server each build talks to.

#### The one idea

**Some values, like the server address, differ between your laptop and the real app. CoShare reads them from `local.properties` when building, and bakes them into a generated class called `BuildConfig`.**

**Flutter bridge:** this is `--dart-define=API_URL=...` or an `.env` file read by a package like `envied`.

#### How CoShare does it

1. **`local.properties`** (git-ignored) holds the values for your machine:

```properties
COSHARE_TARGET=local
COSHARE_LOCAL_API_BASE_URL=http://10.0.2.2:54421/functions/v1/api
```

2. **`app/build.gradle.kts` reads them**, and chooses based on `COSHARE_TARGET`:

```kotlin
val targetEnv = prop("COSHARE_TARGET", "local").lowercase()
val apiBaseUrl = if (targetEnv == "remote") {
  prop("COSHARE_REMOTE_API_BASE_URL", prop("COSHARE_API_BASE_URL"))
} else {
  prop("COSHARE_LOCAL_API_BASE_URL", "http://10.0.2.2:54421/functions/v1/api")
}
```

3. **It writes them into `BuildConfig`:**

```kotlin
buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
```

4. **The code reads `BuildConfig`** like any Kotlin constant, in `data/di/NetworkModule.kt`:

```kotlin
fun provideApiBaseUrl(): String = BuildConfig.API_BASE_URL
```

`BuildConfig` is generated in the `namespace` package (`com.raindropstudio.coshare.BuildConfig`) on every build. `buildFeatures { buildConfig = true }` switches it on.

CoShare also uses the target to change behaviour: `feature/auth/AuthUiState.kt` only offers the developer sign-in when `BuildConfig.COSHARE_TARGET` is `local`. `docs/DEPLOYMENT.md` describes switching between local and remote.

#### What goes wrong

- **Treating `BuildConfig` as a hiding place for secrets.** Anything in it ships inside the app, and an app can be unpacked. CoShare's defaults (a Supabase anonymous key and a Google client ID) are designed to be public; real secrets must stay on the server.
- **Changing `local.properties` and expecting a running app to update.** The values are baked in at build time, so you must rebuild.

### Lesson 2.6: Build types and code generation

> **Real-life moment:** The app works perfectly in debug, then the release build crashes the night before launch. Knowing exactly what differs between debug and release is how you find the cause fast.

#### The one idea

**Every build is one of two types, debug or release, and Gradle adjusts the app for each. Along the way, it also writes code for you.**

#### Debug vs release

| | Debug | Release |
| --- | --- | --- |
| Purpose | Day-to-day development | Shipping to users |
| Signed with | An automatic debug key | Your own release key (required by Play) |
| `BuildConfig.DEBUG` | `true` | `false` |
| `app/src/debug/` files | Included | Excluded |

CoShare uses both differences from Module 1 and this module:

- **`BuildConfig.DEBUG`** turns on network logging only in debug builds (`data/di/NetworkModule.kt`), so a release build never writes requests to the log.
- **`app/src/debug/AndroidManifest.xml`** is a **source set**: files under `src/debug/` are merged in only for debug builds. That's how cleartext HTTP to the local server is allowed in debug and never in release (Lesson 1.6).

**Flutter bridge:** `flutter run` builds debug, `flutter build apk --release` builds release, and `kReleaseMode` is roughly `!BuildConfig.DEBUG`.

#### The release build today

```kotlin
buildTypes {
  release {
    isMinifyEnabled = false
    proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
  }
}
```

- **`isMinifyEnabled = false`:** R8, the tool that shrinks and obfuscates the release app, is off. The app is bigger than it needs to be, and easier to reverse-engineer. Turning it on usually needs "keep" rules for code that uses reflection, such as serialization (Part 1, "R8, ProGuard and release builds").
- **`proguard-rules.pro` doesn't exist** in the repo. That's harmless while minify is off, because the file is never read, but it will need creating when R8 is switched on.
- **There's no release signing configuration yet.** Release builds need one before they can go to Google Play.

#### Code generation (KSP)

Some libraries write code for you at build time, from your annotations. **KSP** (Kotlin Symbol Processing) runs them:

```kotlin
ksp(libs.hilt.compiler)            // reads @Inject, @Module, @HiltViewModel → writes the wiring
ksp(libs.androidx.room.compiler)   // reads @Entity, @Dao, @Database → writes the SQL code
```

The generated files go to `app/build/generated/`, never into `src/`, and are rewritten on every build.

**Flutter bridge:** this is `build_runner` generating `.g.dart` or `.freezed.dart` files, except you never run a separate command or commit the output: Gradle does it as part of every build.

Room also gets settings through KSP:

```kotlin
ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}
```

That makes Room write a JSON description of the database to `app/schemas/` for each database version (`1.json` up to `5.json` today). Those files *are* committed, because they're the history Room needs for migrations (Module 8).

#### What goes wrong

- **A "cannot find symbol" error for a class you never wrote**, like `Hilt_MainActivity`: the code generator failed earlier. Scroll up in the build output for the first KSP error; that's the real problem.
- **Forgetting that the generated code is rebuilt:** editing files in `app/build/generated/` does nothing lasting.

### Module 2 interview questions

Q1–Q18 check the basics. Q19 onwards are the way interviewers usually ask: a real situation ("the build fails on CI…"), where they're checking whether you can find the cause, not whether you can recite a definition.

#### Fundamentals

**Q1. What is the Gradle wrapper, and why use it?**

`gradlew` with `gradle/wrapper/gradle-wrapper.properties` downloads and runs a pinned Gradle version, so every developer and CI machine uses the same one without installing Gradle.

**Q2. What's in `settings.gradle.kts`?**

Which modules make up the project (`include(":app")`), where plugins and libraries are downloaded from (`google()`, `mavenCentral()`), and settings-level plugins.

**Q3. What is a version catalog, and what does it give you?**

`gradle/libs.versions.toml`: one central list of versions, libraries and plugins. It gives a single place to update versions, shared versions across modules, and type-safe accessors (`libs.androidx.room.runtime`) with autocompletion.

**Q4. `implementation` vs `testImplementation` vs `ksp`?**

`implementation` is compiled into the app; `testImplementation` is only available to local unit tests; `ksp` adds a code generator that runs at build time and isn't shipped.

**Q5. What is a BOM?**

A Bill of Materials: a published set of library versions known to work together. Importing it with `platform(...)` lets you omit versions for that family (Compose, Firebase).

**Q6. `applicationId` vs `namespace`?**

`applicationId` identifies the app on devices and Google Play and must never change after publishing. `namespace` is the package for generated classes (`R`, `BuildConfig`) and for relative manifest names. They're often equal but independent.

**Q7. `minSdk` vs `targetSdk` vs `compileSdk`?**

`minSdk` is the oldest version the app installs on. `targetSdk` is the version whose behaviour rules the app opts into. `compileSdk` is the API level the code is compiled against. Typically `minSdk <= targetSdk <= compileSdk`.

**Q8. What is desugaring, and why does CoShare need it?**

It backports newer Java library APIs into the app at build time. CoShare uses `java.time`, which Android only has from API 26, while its `minSdk` is 24.

**Q9. How do you inject build-time values into an Android app?**

Read them in the build script (for example from `local.properties`) and write them with `buildConfigField`, then read the generated `BuildConfig` class in code. Other options are resource values and build flavors.

**Q10. Can you hide an API secret in `BuildConfig`?**

No. It's compiled into the app, and apps can be decompiled. Secrets belong on the server; only public identifiers belong in the client.

**Q11. Debug vs release build types?**

They differ in signing, `BuildConfig.DEBUG`, debuggability, optimization (R8 when minify is on) and source sets: files in `src/debug/` or `src/release/` are only included in that build type.

**Q12. What does R8 do, and what's the usual catch?**

It shrinks unused code, optimizes, and obfuscates names in release builds. Code that uses reflection (serialization, some DI or networking libraries) may need keep rules, or it breaks at runtime only in release.

**Q13. What does KSP do?**

It runs annotation processors that generate code at build time from your annotations, like Hilt's dependency wiring and Room's database code. The output lives in `build/generated/` and is regenerated on every build.

**Q14. Why are Room's schema JSON files committed but generated code isn't?**

Generated code can always be recreated from the source. Schema files are history: each database version's shape, which Room needs to verify and test migrations.

**Q15. What are Gradle's three build phases, and why does it matter which one your code runs in?**

Initialization (read `settings.gradle.kts`, decide which modules exist), configuration (run every build script and build the task graph) and execution (run only the tasks needed). Code written directly in a build script runs in the configuration phase on *every* build, even `./gradlew help`. Slow work there, like reading files or calling the network, slows down every build. Real work belongs inside tasks.

**Q16. kapt vs KSP?**

Both run annotation processors. kapt first generates Java stubs of your Kotlin code so Java-based processors can read it, which is slow. KSP reads Kotlin directly and is typically up to twice as fast. kapt is in maintenance mode; Room and Hilt both support KSP, which is what CoShare uses.

**Q17. `implementation` vs `api`?**

They only differ in multi-module projects. With `api`, a library becomes visible to every module that depends on yours; with `implementation`, it stays private. Prefer `implementation`: less leaks between modules, and changing that library recompiles fewer modules, so builds are faster. CoShare has one module, so only `implementation` appears.

**Q18. APK vs AAB?**

An APK is what gets installed on a phone. An AAB (Android App Bundle, `./gradlew bundleRelease`) is what you upload to Google Play, which is required for new apps. Play then builds small APKs for each device, containing only that phone's screen density, CPU architecture and language resources, so downloads are smaller.

#### Real-world scenarios

**Q19. The build works on your laptop but fails on CI with "SDK location not found". What happened?**

The build finds the Android SDK through `sdk.dir` in `local.properties` or the `ANDROID_HOME` environment variable. `local.properties` is git-ignored, so CI doesn't have it. Fix: set `ANDROID_HOME` on the CI machine. For CoShare, CI also needs the `COSHARE_*` values that `local.properties` normally supplies (Lesson 2.5), passed in from CI secrets.

**Q20. The debug build works perfectly. The release build crashes when it parses a server response. Where do you look first?**

At what's different only in release: R8. It may have removed or renamed classes that are used through reflection, such as JSON models. Check the stack trace (decode it with R8's `mapping.txt`), add keep rules, and test the release build itself before shipping, not just debug. In CoShare today minify is off, so the next suspect would be the `src/debug` source set: anything that only works because of a debug-only file (like cleartext HTTP) fails in release.

**Q21. Google Play rejects your upload: "Version code 1 has already been used." What do you do, and how do you stop it happening again?**

Increase `versionCode`; each upload needs a higher one than any before. To stop it happening again, generate it automatically, for example from the CI build number or the git commit count, instead of editing it by hand. `versionName` can stay the same, because Play only checks the code.

**Q22. Crash reports show `NoSuchMethodError` only on Android 7 and 8 phones. What's likely wrong?**

The code calls an API newer than `minSdk`. It compiled because `compileSdk` is newer, but the method doesn't exist on older phones. Fix: guard the call with `Build.VERSION.SDK_INT`, use an AndroidX compat version (like `ContextCompat`), or, for Java APIs such as `java.time`, enable desugaring. Don't ignore lint's `NewApi` warning; it catches this before release.

**Q23. Two libraries need different versions of OkHttp. How does Gradle decide, and how do you take control?**

By default Gradle picks the highest version requested. Find who asked for what with `./gradlew :app:dependencyInsight --dependency okhttp --configuration releaseRuntimeClasspath`. To take control, add a dependency constraint or a `strictly` version, or import the library's BOM so the whole family moves together. Then test, because a library built for the older version can fail at runtime.

**Q24. You raise `targetSdk` by one Android version. What do you check before releasing?**

That version's "behaviour changes for apps targeting it" page, because targeting it switches those rules on. Real examples: targeting Android 13 made notifications need `POST_NOTIFICATIONS`; Android 14 made foreground services declare a type; Android 15 enforced edge-to-edge. Test the affected screens, and remember Google Play sets a deadline each year for raising `targetSdk`.

**Q25. A teammate renamed `applicationId` "to match the new brand" and published. What happens?**

Google Play and every phone treat it as a brand-new app. Existing users don't get the update, and their data stays with the old app. Once published, `applicationId` is permanent. Renaming `namespace` or the Kotlin packages is safe, because users never see them.

**Q26. You need the debug and release builds installed on the same phone side by side. How?**

Give debug a different `applicationId` with `applicationIdSuffix = ".debug"` in the debug build type, and ideally a different app name or icon so you can tell them apart. Catch: Firebase's `google-services.json` must contain a client for the new package name too, or the Google Services plugin fails the build.

**Q27. The app needs dev, staging and production servers, each installable separately. How would you set it up, and how does it compare to CoShare?**

Use product flavors: one `flavorDimensions` entry with `dev`, `staging` and `prod`, each with its own `buildConfigField` for the URL and an `applicationIdSuffix`. Build variants are every flavor × build type pair (`devDebug`, `prodRelease`…), and each flavor can have its own source set. CoShare instead switches with `COSHARE_TARGET` in `local.properties`: simpler, but it's one setting per machine, so you can't build both targets side by side, and CI has to supply the file's values.

**Q28. The company lost the keystore used to sign the app. Can you still ship updates?**

With Play App Signing (the default for new apps), Google holds the real app signing key and you only hold an *upload* key. A lost upload key can be reset through Play Console support. Without Play App Signing, a lost key means you can never update that app again; you'd publish a new one. That's why release keystores live in a password manager or a secrets store, never only on one laptop and never in git.

**Q29. How do you keep an API key out of git, and does that make it secret?**

Keep it in `local.properties`, an environment variable or a CI secret, and read it into `BuildConfig` at build time (CoShare's pattern, Lesson 2.5). That keeps it out of the repository, but not out of the app: anyone can unpack the APK and read it. Truly secret keys belong on a server, and the app calls that server.

**Q30. A build fails with "cannot find symbol: Hilt_MainActivity". What do you do?**

`Hilt_MainActivity` is generated by Hilt's KSP processor, so the generator failed earlier. Scroll up to the *first* error in the output: usually a missing `@Inject` constructor, a binding nobody provides, or a KSP version that doesn't match the Kotlin version. Fixing that error makes the "cannot find symbol" disappear.

**Q31. Builds have become slow. How do you investigate and speed them up?**

Measure first: `./gradlew assembleDebug --profile` writes a report to `build/reports/profile/`, showing which tasks take the time. Common fixes: turn on the build cache and configuration cache (CoShare already has both in `gradle.properties`), keep work out of the configuration phase (Q15), use KSP instead of kapt, give Gradle enough memory, and split a large app into modules so a change recompiles less.

**Q32. How do you upgrade Gradle, and what usually breaks?**

Run `./gradlew wrapper --gradle-version <version>` and commit the changed wrapper files. What breaks is compatibility: each Android Gradle Plugin version needs a minimum Gradle version, and Kotlin, KSP and AGP versions must line up. Check AGP's compatibility table, upgrade one thing at a time, and build both debug and release.

**Q33. The build fails with "Duplicate class … found in modules A and B". What's going on?**

Two dependencies contain the same class, usually because one library was split or renamed and an old version of it still comes in through another dependency. Find both with `./gradlew :app:dependencies`, then align versions (often via a BOM), or exclude the old module from the dependency that pulls it in.

**Q34. Adding a library fails with "Manifest merger failed: uses-sdk:minSdkVersion 24 cannot be smaller than version 26 declared in library…". Options?**

The library supports fewer Android versions than the app. Either raise your `minSdk`, choose another version of the library, or (only if you guard every call by API level) override the check with `tools:overrideLibrary`. Other merger failures, like two manifests setting the same attribute differently, are resolved with `tools:replace` or `tools:node="remove"`; CoShare uses the latter to drop WorkManager's initializer (Lesson 1.6).

**Q35. Nothing changed in the code, but today's build fails or behaves differently than yesterday's. What could cause that?**

Something outside the code changed. A dynamic version (`1.+`, `latest.release`) or a `-SNAPSHOT` dependency resolved to a new release; a repository was down; or the machine's JDK or Android Studio's Gradle JDK changed. Pin exact versions (the version catalog makes this natural), consider dependency locking, and let the wrapper and toolchains pin Gradle and the JDK.

**Q36. Sync fails with "Android Gradle plugin requires Java 17 to run. You are currently using Java 11." The terminal build works. Why?**

Android Studio runs Gradle with its own configured JDK (*Settings > Build Tools > Gradle > Gradle JDK*), which can differ from the `JAVA_HOME` your terminal uses. Point both at the same JDK. CoShare's daemon JVM criteria (`gradle-daemon-jvm.properties`, Lesson 2.1) exist to make this consistent automatically.

**Q37. Crash reports from release builds show names like `a.b.c()` and are unreadable. What do you do?**

R8 renamed the code, and its `mapping.txt` translates names back. When you upload an AAB, the mapping file is included and Play Console de-obfuscates crashes automatically; tools like Crashlytics upload it through their Gradle plugin. Keep each release's mapping file: without the one from that exact build, its stack traces can't be decoded.

**Q38. A debug-only tool, like LeakCanary or a network inspector, showed up in a production build. How?**

It was added with `implementation` instead of `debugImplementation`, or its setup code lives in `src/main` instead of `src/debug`. The build type decides what's included only if you tell it. Check the release classpath with `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`. CoShare does this correctly for Compose's preview tooling.

**Q39. After an Android Gradle Plugin upgrade, `R.string.something` from a library no longer resolves in your code. Why?**

AGP 8 made R classes non-transitive by default: each module's `R` contains only its own resources, not its dependencies'. Refer to the library's resources through the library's own `R` class (`com.library.R.string.something`). Builds are faster because each `R` is smaller.

**Q40. How would you protect the build from a compromised dependency or a tampered Gradle download?**

The wrapper file pins a `distributionSha256Sum` so a tampered Gradle download is rejected, and CI can validate the wrapper JAR. For libraries, Gradle's dependency verification (`gradle/verification-metadata.xml`) records the expected checksums and fails the build when one changes. Add only trusted repositories, in a deliberate order: CoShare lists only `google()` and `mavenCentral()`.

**Q41. Some phones crash at launch with `UnsatisfiedLinkError: couldn't find "libxyz.so"`. Why?**

A dependency contains native code, compiled separately for each CPU type (ABI: `arm64-v8a`, `armeabi-v7a`, `x86_64`). The phone's ABI isn't in the app, usually because of an over-strict `abiFilters`, or a library that doesn't ship that ABI. Check the APK's `lib/` folder with *Analyze APK*. With an AAB, Play delivers only the right ABI to each phone automatically.

### Module 2 exercises

Exercises 1–6 explore the build as it is. Exercises 7 onwards copy real situations from work: something breaks or must be decided, and you find out why. None of them should leave a change in the repo; anything you edit to experiment, put back afterwards.

#### Explore the build

1. Run `./gradlew --version` in the repo. Which Gradle version and which JVM does it report? Compare with `gradle-wrapper.properties` and `gradle-daemon-jvm.properties`.
2. Run `./gradlew :app:dependencies --configuration debugRuntimeClasspath`. Find Room, and find one library you never listed yourself. Which library pulled it in?
3. Find `BuildConfig.java` (or `.kt`) under `app/build/generated/` after a build. Which fields does it contain, and where does each value come from?
4. In `local.properties`, set `COSHARE_TARGET=remote` without the remote values. Predict what `BuildConfig.API_BASE_URL` becomes, then rebuild and check. Set it back afterwards.
5. Look in `app/build/generated/` for files Hilt and Room created. Find the generated class for `MainActivity` and the generated implementation of one DAO.
6. Without changing anything, list what would need to happen to turn on `isMinifyEnabled` for release, using Lesson 2.6 and Part 1's R8 topic.

#### Real-world drills

7. **"Who brought this library in?"** CoShare never lists `kotlinx-coroutines-core` for the app, only `kotlinx-coroutines-test` for tests. Run `./gradlew :app:dependencyInsight --dependency kotlinx-coroutines-core --configuration debugRuntimeClasspath`. Which version was chosen, which libraries asked for it, and did any of them ask for a different version? (Interview Q23.)
8. **"Can we ship this?"** Run `./gradlew assembleRelease` and look in `app/build/outputs/apk/release/`. Why is the file called `...-unsigned.apk`? Try `adb install` on it and note the error. Write down the three things CoShare needs before a release can reach Google Play (signing, AAB, and Lesson 2.6's minify work). (Q18, Q28.)
9. **"Why is the app so big?"** Build debug and release APKs, then open each in Android Studio with *Build > Analyze APK*. Compare the total size and the size of the `classes*.dex` files. Which parts are largest? Predict what would shrink if R8 were switched on. (Q12.)
10. **"It crashes on old phones."** Run `./gradlew :app:lintDebug` and open `app/build/reports/lint-results-debug.html`. Look for `NewApi` or other version warnings. Then find the `Build.VERSION.SDK_INT` checks in CoShare's code: for each one, what would happen on an Android 7 phone without it? (Q22.)
11. **"The update won't install."** Install a debug build. Then, only locally, raise `versionCode` to 2, install again, put it back to 1, and install once more. Record the error the last install gives (`INSTALL_FAILED_VERSION_DOWNGRADE`) and connect it to Q21. Revert the change afterwards.
12. **"Debug works, release doesn't."** Open `app/src/main/AndroidManifest.xml` in Android Studio, switch to the *Merged Manifest* tab, and compare the debug and release variants. What differs, and which file contributes it? Which CoShare feature would break in a release build pointing at the local server, and why? (Q20, Lesson 1.6.)
13. **"Why is my build slow?"** Run `./gradlew clean`, then `./gradlew assembleDebug --profile` twice. Open both reports in `app/build/reports/profile/` (or the root `build/reports/profile/`). Which tasks took longest the first time, and which were skipped as `UP-TO-DATE` or `FROM-CACHE` the second time? (Q31.)
14. **Design on paper: three environments.** Without editing the repo, write the `productFlavors` block that would replace `COSHARE_TARGET` with `dev`, `staging` and `prod` flavors: a `buildConfigField` for the URL, an `applicationIdSuffix`, and a different app name for each. List the build variants it produces, and what `google-services.json` would need. Then argue for or against switching CoShare to it. (Q26, Q27.)
15. **Mock interview: explain the build in two minutes.** Without notes, explain out loud what happens between typing `./gradlew assembleDebug` and getting an APK: wrapper, settings, plugins, dependencies, `BuildConfig`, KSP, compiling, packaging, signing. Record yourself, then check it against Lessons 2.1–2.6.
16. **"Read the error, not the panic."** Locally, break the build three ways, one at a time, and read the first real error each time: misspell a catalog accessor (`libs.androidx.room.runtim`), remove a `ksp(...)` line, and turn off `buildConfig = true` in `buildFeatures`. For each, write down which phase failed (configuration, compilation, or a later task) and how you'd recognise that error again. Revert after each. (Q15, Q30.)
17. **"What will users download?"** Run `./gradlew bundleRelease` and find the `.aab` under `app/build/outputs/bundle/`. Compare its size with the release APK from exercise 8. Explain why Play's downloads are smaller than both. (Q18, Q41.)
18. **"Is anything debug-only leaking into release?"** Compare `./gradlew :app:dependencies --configuration debugRuntimeClasspath` with `releaseRuntimeClasspath`. List the libraries that appear only in debug, and confirm each one is declared with `debugImplementation`. (Q38.)
19. **"Could this build be tampered with?"** Open `gradle/wrapper/gradle-wrapper.properties`: is there a `distributionSha256Sum`? Does the repo have `gradle/verification-metadata.xml`? Write a short note on what each would protect against, and whether CoShare should add them. (Q40.)
20. **"It builds in the terminal but not in Studio."** Run `./gradlew --version` in the terminal, then look up Android Studio's Gradle JDK setting. Are they the same JDK? Explain which one actually builds CoShare in each case, and how `gradle-daemon-jvm.properties` affects it. (Q36.)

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
