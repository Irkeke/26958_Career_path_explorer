# Career Path Explorer

Android app (Kotlin, Jetpack Compose, MVVM, Hilt, Firebase) that helps students discover careers from an interests-and-strengths quiz.

**Current state: Phase 3 (UI and navigation) delivered, pending CI build.**

What works in this build:

- Splash, onboarding, register, login, logout and password reset (Firebase Authentication)
- 20-question quiz with progress, back/next, required answers and a calculating state
- Transparent scoring engine (`domain/scoring/ScoringEngine.kt`) with ranked, explained matches
- Results, career browser with search and category filter, full career details (12 sections)
- Favourites synced to Firestore (`users/{uid}/favourites/{careerId}`, duplicates impossible)
- Side-by-side comparison of any two different careers
- Career and quiz data bundled in `app/src/main/assets/seed`, so the quiz works offline

Not yet: quiz results are kept in memory only (Phase 4 stores them in Firestore), and the AI assistant shows a "not connected" state until Phase 6.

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

## Build verification (GitHub Actions)

Every push to `main` runs `.github/workflows/android.yml`: unit tests, then a debug APK. Download the APK from the run's **Artifacts** section.

## Local verification (if you have Android Studio)

1. **Open** the `CareerPathExplorer` folder in Android Studio and let Gradle sync finish.
2. **Build**: *Build → Make Project*, or `./gradlew assembleDebug`.
3. **Unit tests**: `./gradlew testDebugUnitTest`. Expected: palette, scoring, validation and seed-data tests all passing.
4. **Run** on an emulator or phone. Profile → App diagnostics shows whether Firebase is connected.

If anything fails, copy the full error from the *Build* window and send it back.

## Firebase setup (needed to sign in)

1. Go to the Firebase console and create a project, for example `career-path-explorer`.
2. Add an Android app with package name `com.careerpathexplorer`.
3. Download `google-services.json` and place it in `app/` (next to `app/build.gradle.kts`).
4. In the console, enable **Authentication → Email/Password**.
5. Create a **Cloud Firestore** database in production mode.
6. Open **Firestore → Rules**, replace the contents with [`firestore.rules`](firestore.rules) and click **Publish**. Without this, saving favourites fails with a permissions message.
7. Rebuild. Profile → App diagnostics should show Firebase ✓.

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
| 2. Project setup | Done |
| 3. UI, navigation, auth, quiz, scoring, favourites, comparison | Delivered, pending CI |
| 4. Firebase hardening (stored results, profile sync, rule tests) | Next |
| 5. Core feature polish and edge cases | Not started |
| 6. AI assistant | Not started |
| 7. Testing | Not started |
| 8. Delivery | Not started |
