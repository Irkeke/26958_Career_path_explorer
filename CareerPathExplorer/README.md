# Career Path Explorer

Android app (Kotlin, Jetpack Compose, MVVM, Hilt, Firebase) that helps students discover careers from an interests-and-strengths quiz.

**Current state: Phase 2 (project setup) complete.** The app launches into a Setup Check screen that proves the toolchain, theme, navigation and dependency injection work, and reports whether Firebase is connected.

Design decisions and the screen inventory: [`docs/PHASE1_DESIGN_SPEC.md`](docs/PHASE1_DESIGN_SPEC.md).

## Requirements

- Android Studio (Ladybug 2024.2 or newer)
- JDK 17 (bundled with Android Studio)
- Android SDK Platform 35
- An emulator or device on Android 8.0 (API 26) or newer

## Toolchain versions

| Component | Version |
|---|---|
| Android Gradle Plugin | 8.7.3 |
| Gradle wrapper | 8.9 |
| Kotlin / Compose compiler | 2.0.21 |
| KSP | 2.0.21-1.0.28 |
| Compose BOM | 2024.12.01 |
| Hilt | 2.52 |
| Navigation Compose | 2.8.5 |
| Firebase BoM | 33.7.0 |

These are a known-compatible set. Android Studio may offer upgrades. Accept them only after the project builds once as-is.

## Phase 2 verification

1. **Open** the `CareerPathExplorer` folder in Android Studio and let Gradle sync finish.
2. **Build**: *Build → Make Project*, or `./gradlew assembleDebug`.
3. **Unit tests**: `./gradlew testDebugUnitTest`. Expected: `PaletteContrastTest`, 6 tests passing.
4. **Run** on an emulator. Expected Setup Check screen:
   - Compose, Navigation and theme: ✓
   - Dependency injection (Hilt): ✓
   - Firebase: "Not configured yet" until step 5 is done, then ✓ with your project ID
   - "Run checks again" increments the counter

If anything fails, copy the full error from the *Build* window and send it back.

## Firebase setup (needed from Phase 4, can be done now)

1. Go to the Firebase console and create a project, for example `career-path-explorer`.
2. Add an Android app with package name `com.careerpathexplorer`.
3. Download `google-services.json` and place it in `app/` (next to `app/build.gradle.kts`).
4. In the console, enable **Authentication → Email/Password**.
5. Create a **Cloud Firestore** database in production mode. Security rules are added in Phase 4.
6. Rebuild. The Setup Check screen should now show Firebase ✓.

`google-services.json` is not a secret key, but keep it out of public repositories anyway.

## Project layout

```
app/src/main/java/com/careerpathexplorer/
├── di/              Hilt modules (Firebase, dispatchers)
├── data/            local seed, remote sources, DTOs, repositories
├── domain/          pure-Kotlin models, scoring, validation, use cases
├── presentation/    one package per feature (Screen + ViewModel + UiState)
├── navigation/      Routes and AppNavHost
├── ui/theme         Palette, colors, typography, shapes, spacing
├── ui/components    shared composables (Phase 3)
└── utils/
```

## Phase status

| Phase | Status |
|---|---|
| 1. Design analysis | Done (no Figma access; see spec) |
| 2. Project setup | Done, pending your build check |
| 3. UI implementation | Next |
| 4. Firebase | Not started |
| 5. Core features | Not started |
| 6. AI assistant | Not started |
| 7. Testing | Not started |
| 8. Delivery | Not started |
