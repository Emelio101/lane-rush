# AGENTS.md

## Tech Stack
- **Language & UI**: Kotlin (`2.4.21`), Jetpack Compose (`composeBom` `2026.11.01`), Material 3, Navigation Compose.
- **Build System**: Gradle Kotlin DSL with version catalog (`gradle/libs.versions.toml`), AGP `9.5.3`, Java 11 compatibility (`compileSdk = 37`, `minSdk = 29`, `targetSdk = 36`).
- **Async & Persistence**: Kotlin Coroutines & `Flow`/`StateFlow`, DataStore Preferences (`SettingsRepository`), WorkManager (`SubmitScoreWorker`).
- **Backend & Auth**: Firebase BOM (`35.2.0`) — Firebase Auth and Cloud Firestore, Google Sign-In via Credential Manager (`androidx.credentials`, `googleid`) and Play Services Auth.
- **Media**: Coil Compose for images, `SoundManager` for `.wav` SFX/music.
- **Testing**: JUnit 4 (`testImplementation`), AndroidX JUnit / Espresso / Compose UI Test (`androidTestImplementation`).

## Key Directories
- `app/src/main/java/com/lanerush/MainActivity.kt` — App entry point, manual dependency wiring, `NavHost` routes (`login`, `home`, `level_select`, `settings`, `game`, `leaderboard`), and lifecycle-aware audio handling.
- `app/src/main/java/com/lanerush/domain/` — `model/` (`GameState.kt`, `Models.kt`) and `repository/Repositories.kt` (`AuthRepository`, `LeaderboardRepository`).
- `app/src/main/java/com/lanerush/data/` — `auth/` (`AuthRepositoryImpl`), `leaderboard/` (`LeaderboardRepositoryImpl`), `settings/` (`SettingsRepository` via DataStore), and `work/` (`ScoreSubmitRequest`, `SubmitScoreWorker`).
- `app/src/main/java/com/lanerush/engine/` — `GameEngine.kt` (coroutine delta-time game loop, physics, AI rivals, obstacles) and `SoundManager.kt`.
- `app/src/main/java/com/lanerush/ui/` — `screens/{game,home,leaderboard,login,settings}/` (Compose screens + ViewModels) and `theme/` (`Color.kt`, `Theme.kt`, `Type.kt`).
- `app/src/main/res/raw/` — Audio assets (`click.wav`, `crash.wav`, `lane_rush_theme_song.wav`, `victory.wav`).
- `app/src/test/java/com/lanerush/` — Local JVM unit tests.
- `app/src/androidTest/java/com/lanerush/` — Instrumented tests.
- `.github/workflows/android-release.yml` — CI release workflow (JDK 17, triggered on `v*` tags).

## Build, Lint & Test Commands
Run from the repository root via the Gradle wrapper:
- **Build debug APK**: `./gradlew assembleDebug`
- **Install debug APK on device/emulator**: `./gradlew installDebug`
- **Unit tests (JVM)**: `./gradlew testDebugUnitTest`
- **Android Lint**: `./gradlew lintDebug`
- **Instrumented tests (requires device/emulator)**: `./gradlew connectedDebugAndroidTest`

**Environment notes**:
- `app/google-services.json` is required by the `google-services` plugin (gitignored).
- `GOOGLE_WEB_CLIENT_ID` in `local.properties` (gitignored) populates `BuildConfig.GOOGLE_WEB_CLIENT_ID`.

## Coding Conventions
- **Formatting**: Official Kotlin code style (`kotlin.code.style=official` in `gradle.properties`).
- **Architecture**: Layered separation (`domain`, `data`, `engine`, `ui`). ViewModels depend on repository interfaces in `domain/repository/Repositories.kt`, not concrete `data/` implementations.
- **Dependency Injection**: Manual wiring in `MainActivity.kt` (no DI framework). Repositories are `by lazy`, ViewModels use inline `ViewModelProvider.Factory`, and a single `SoundManager` instance is `remember`ed in `LaneRushApp` and passed down.
- **State Management**: Expose immutable `StateFlow` (`_state.asStateFlow()` or `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ...)`).
- **UI & Previews**: Always include `@Preview(showBackground = true)` composables wrapped in `LaneRushTheme` for every UI screen or component (keep screen content in stateless composables so previews don't require ViewModels or repositories).
- **Background Sync**: Enqueue score submissions through `ScoreSubmitRequest.enqueue` (`WorkManager`) rather than calling `LeaderboardRepository` directly from `GameViewModel`.
- **Dependencies**: Declare versions and coordinates in `gradle/libs.versions.toml` and reference them via `libs.*` in `app/build.gradle.kts`.
