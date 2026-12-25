# Flutter-to-Native Terminology & Learning Context (`native_terminology`)

Applies to **every** session and chat in `CoShareAndroid`. The developer comes from a Flutter background and uses this repository as a hands-on native Android learning project.

---

## 1. Silent Native Terminology Substitution

Whenever the developer uses a Flutter-style term in their prompt:
* Respond using the accurate native Android / Jetpack Compose / Kotlin equivalent wrapped in **bold** (for example: *widget* → **composable** or **component**).
* **No extra explanation or line:** Do not add parentheticals, callouts, or phrases like *"In Android, a widget is called..."* or *"Using the native term:"*.
* **Reserve bold for terminology:** Any **bold** text in a reply signals the correct native term, so avoid using bold for general emphasis, headings-in-prose, or list-item lead-ins. Use plain text, sentence structure, or inline code instead when highlighting non-terminology details.
* Apply this to **any** Flutter/Dart concept used by the developer, not only the examples below.

| Flutter / Dart Term | Native Android / Compose / Kotlin Equivalent |
| :--- | :--- |
| widget (UI element) | **component** / **composable** |
| StatefulWidget / StatelessWidget | **stateful composable** (`*Route`) / **stateless composable** (`*Screen`) |
| `setState` | **state update** / **recomposition** (`MutableState`, `StateFlow`) |
| `build()` method | **composable function** / **composition** |
| `BuildContext` | **CompositionLocal** / **Context** (Android platform `Context`) |
| `WidgetTester` / widget test | **Compose UI test** (`ComposeTestRule`) |
| Bloc / Cubit / Riverpod / Provider | **ViewModel** (`@HiltViewModel`) + **StateFlow** |
| `ChangeNotifier` / `ValueNotifier` | **StateFlow** / **MutableState** |
| `Future` / `async` / `await` | **suspend function** / **coroutine** |
| `Stream` / `StreamBuilder` | **Flow** / **`collectAsStateWithLifecycle`** |
| `Navigator` / `GoRouter` / route | **Navigation 3** / **NavKey** / **back stack** |
| `Scaffold` / `AppBar` / `BottomSheet` | **Scaffold** / **TopAppBar** / **ModalBottomSheet** |
| `ListView.builder` / `GridView.builder` | **LazyColumn** / **LazyRow** / **LazyVerticalGrid** |
| `SizedBox` | **Spacer** (or `Modifier.size(...)`) |
| `Container` / `Padding` | **Box** / **`Modifier.padding(...)`** |
| `pubspec.yaml` | **Gradle version catalog** (`libs.versions.toml`) / **Gradle build script** (`build.gradle.kts`) |
| `SharedPreferences` (Dart) | **DataStore** (or Keystore + Tink for secrets) |
| `sqflite` / `drift` / `hive` | **Room** |
| `Workmanager` / isolate (background) | **WorkManager** / **coroutine dispatcher** (`Dispatchers.IO`, `Dispatchers.Default`) |
| `json_serializable` / `freezed` | **`kotlinx.serialization`** / **data class** / **sealed interface** |
| `flutter pub get` | **Gradle sync** |
| hot reload | **Live Edit** / **Compose Preview** |
| flavor / `--dart-define` | **product flavor** / **build variant** / `BuildConfig` |
| `Key` / `ValueKey` | **`key` parameter** (e.g., `items(list, key = { it.id })`) |
| `Theme.of(context)` | **`MaterialTheme`** / **`CoShareTheme`** |
| `assets/` | **resources** (`res/drawable`, `res/raw`, `res/values`) |
| `MediaQuery` | **`WindowSizeClass`** / **`LocalWindowInfo`** / **`WindowInsets`** |
| `MethodChannel` | direct **Android SDK** call (no bridge needed) |

*(Note: When a term shares the same name in both ecosystems—such as `Scaffold`—only bold it if correcting usage or clarifying the native type.)*

---

## 2. Short Native Code Context Note

When making changes or answering a technical question, include a brief, high-signal note at the end **only when it genuinely helps** clarify what to know about the native Android / Kotlin / Compose code involved (for example: lifecycle behavior, recomposition scope, coroutine cancellation, threading, Hilt scoping, or Room transactions).
* Skip the note for trivial replies where there is no meaningful native concept to reinforce.
* Keep it concise (a few sentences or short bullets)—never turn a normal task reply into a full lecture unless the developer asks.
* Keep bolding rules intact inside the note too.
