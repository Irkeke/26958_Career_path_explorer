# Career Path Explorer

Android app (Kotlin, Jetpack Compose, MVVM, Hilt, Firebase) that helps students discover careers from an interests-and-strengths quiz.

**Current state: Phase 5 (core functionality) delivered, pending CI.**

What works:

- Splash, onboarding, register, login, logout and password reset (Firebase Authentication)
- 20-question quiz with progress, back/next, required answers and a calculating state
- Transparent scoring engine (`domain/scoring/ScoringEngine.kt`) with ranked, explained matches
- Results saved to the student's account and restored after restarts or on a new device
- Careers and questions read from Cloud Firestore, with the bundled copy in `app/src/main/assets/seed` as the offline fallback
- Career browser, 12-section career details, favourites synced to Firestore, side-by-side comparison
- Security rules with field validation, tested against the Firestore emulator on every push
- Unfinished quizzes are saved on the device per account: "Continue your quiz" on Home, "Continue" or "Start over" on the quiz intro
- An offline banner on every screen; careers, the quiz and scoring keep working without internet

Not yet: the AI assistant shows a "not connected" state until Phase 6.

## Firestore data model

| Path | Contents | Who can access |
|---|---|---|
| `users/{uid}` | userId, fullName, email, createdAt, lastLoginAt | that user only |
| `users/{uid}/favourites/{careerId}` | careerId, createdAt (doc id = career id, so no duplicates) | that user only |
| `users/{uid}/quizResults/{autoId}` | answers, topMatches, strengths, counts, completedAt, algorithmVersion (append-only) | that user only |
| `users/{uid}/chats/...` | reserved for Phase 6 | that user only |
| `careers/{careerId}` | full career record | read: everyone; write: seed workflow only |
| `quizQuestions/{questionId}` | question, options with dimension weights, order | read: everyone; write: seed workflow only |
| `meta/content` | data versions and counts | read: everyone; write: seed workflow only |

Quiz results store the **answers**; the app recalculates the matches from them, so stored results always agree with the scoring rules.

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

Every push to `main` runs `.github/workflows/android.yml`, which has two jobs:

- **Unit tests and APK**: JVM unit tests, then a debug APK (download it from the run's **Artifacts**).
- **Firestore security rules tests**: `firestore-tests/rules.test.mjs` against the official Firestore emulator.

`.github/workflows/seed-firestore.yml` is run by hand to upload careers and questions to Firestore.

## Local verification (if you have Android Studio)

1. **Open** the `CareerPathExplorer` folder in Android Studio and let Gradle sync finish.
2. **Build**: *Build → Make Project*, or `./gradlew assembleDebug`.
3. **Unit tests**: `./gradlew testDebugUnitTest`. Covers scoring, ranking and percentages, seed data, Firestore mapping, input validation, quiz answer processing, favourite management, career search and comparison logic.
4. **Run** on an emulator or phone. Profile → App diagnostics shows whether Firebase is connected.

If anything fails, copy the full error from the *Build* window and send it back.

## Firebase setup

1. Firebase console → create a project, for example `career-path-explorer`.
2. Add an Android app with package name `com.careerpathexplorer` and download `google-services.json`.
3. Save its contents as the GitHub secret `GOOGLE_SERVICES_JSON` (Settings → Secrets and variables → Actions). For local builds, place the file in `app/`. Never commit it.
4. Enable **Authentication → Email/Password**.
5. Create a **Cloud Firestore** database in production mode.
6. **Firestore → Rules**: paste [`firestore.rules`](firestore.rules) and click **Publish**. Re-publish whenever this file changes.
7. Load careers and questions into Firestore:
   1. Project settings → **Service accounts** → **Generate new private key**. A JSON file downloads.
   2. Save its entire contents as the GitHub secret `FIREBASE_SERVICE_ACCOUNT`, then delete the downloaded file. This key has admin access to the project: never commit it or share it.
   3. Actions → **Seed Firestore** → **Run workflow**.
8. In the app, Profile → App diagnostics should show Firebase ✓ and "11 careers from Cloud Firestore".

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
| 3. UI, navigation, auth, quiz, scoring, favourites, comparison | Done |
| 4. Firebase: stored results, Firestore content, profile sync, validated rules, rules tests | Done |
| 5. Core functionality: saved quiz progress, offline banner, ViewModel unit tests | Delivered, pending CI |
| 6. AI career assistant | Next |
| 7. Testing | Not started |
| 8. Delivery | Not started |
