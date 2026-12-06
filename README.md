# Career Path Explorer

Android app (Kotlin, Jetpack Compose, MVVM, Hilt, Firebase) that helps students discover careers from an interests-and-strengths quiz.

**Current state: Phase 7 (testing) delivered, pending CI. See [docs/TESTING.md](docs/TESTING.md).**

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

- AI career assistant (Gemini through Firebase AI Logic), grounded in the app's career data, with quiz results shared only when the student switches it on; chat history saved to the account

## Firestore data model

| Path | Contents | Who can access |
|---|---|---|
| `users/{uid}` | userId, fullName, email, createdAt, lastLoginAt | that user only |
| `users/{uid}/favourites/{careerId}` | careerId, createdAt (doc id = career id, so no duplicates) | that user only |
| `users/{uid}/quizResults/{autoId}` | answers, topMatches, strengths, counts, completedAt, algorithmVersion (append-only) | that user only |
| `users/{uid}/chats/main/messages/{autoId}` | role (user/assistant), text, createdAtMillis, createdAt (no edits) | that user only |
| `careers/{careerId}` | full career record | read: everyone; write: seed workflow only |
| `quizQuestions/{questionId}` | question, options with dimension weights, order | read: everyone; write: seed workflow only |
| `meta/content` | data versions and counts | read: everyone; write: seed workflow only |

Quiz results store the **answers**; the app recalculates the matches from them, so stored results always agree with the scoring rules.

## Requirements

- Android Studio (Narwhal 2025.1 or newer, for AGP 8.13)
- JDK 17 (bundled with Android Studio)
- Android SDK Platform 35
- An emulator or device on Android 8.0 (API 26) or newer

## Toolchain versions

| Component | Version |
|---|---|
| Android Gradle Plugin | 8.13.2 |
| Gradle wrapper | 8.14.4 |
| Kotlin / Compose compiler | 2.4.20 |
| KSP | 2.3.12 |
| Compose BOM | 2024.12.01 |
| Hilt | 2.59, used without its Gradle plugin (explicit `Hilt_` base classes) |
| Navigation Compose | 2.8.5 |
| Firebase BoM | 35.2.0 |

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

## AI assistant setup

**How it stays secure:** the app contains no AI API key. Requests go to Firebase AI Logic, which keeps the Gemini key on Google's servers, and Firebase only accepts requests carrying a valid **App Check** token, which proves they come from this app. Firebase made App Check mandatory for AI Logic in November 2026.

**How answers stay grounded:** every request includes the app's career records and rules telling the model to answer only from them, to say when information is missing, never to invent institutions or admission requirements, and to describe unverified routes as unverified (`domain/assistant/AssistantPrompt.kt`). Quiz results are included only when the student turns on "Use my quiz results".

Steps:

1. Firebase console → **AI Logic** → **Get started** → choose **Gemini Developer API** (free on the Spark plan) and confirm.
2. Firebase console → **App Check** → **Apps** → open the menu (⋮) on the Android app → **Manage debug tokens** → **Add debug token** → **Generate token** → name it `CI debug builds` → **Save**. Copy the token.
   - If Firebase asks you to register an attestation provider first, choose **Play Integrity** and enter the debug key's SHA-256 fingerprint below.
3. GitHub → Settings → Secrets and variables → Actions → New repository secret: name `APP_CHECK_DEBUG_TOKEN`, value = the token.
4. Push (or re-run **Android CI**), install the new APK, then Profile → App diagnostics: **App Check** should be ✓, and **Test the assistant** should reply "OK".

The debug token is built into debug APKs only, so a shared debug APK can use your AI quota until you delete the token in the console. Release builds use Play Integrity instead (`app/src/release`).

**Debug signing key** (`app/debug.keystore`, committed so every build is signed the same way and installs over the previous one):

- SHA-1: `2E:A0:EB:23:62:75:D5:12:2D:40:85:C2:19:54:80:02:6A:80:EB:37`
- SHA-256: `08:D5:09:D6:B6:26:7B:37:27:06:D6:47:36:C2:6E:09:33:ED:B2:65:E3:E1:FF:F6:A6:37:01:40:6C:55:23:D6`

Models: `gemini-3.5-flash-lite`, then `gemini-3.8-flash` if the first is unavailable (`data/remote/AssistantService.kt`).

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
| 5. Core functionality: saved quiz progress, offline banner, ViewModel unit tests | Done |
| 6. AI career assistant: Firebase AI Logic, App Check, grounding, consent, chat history | Done |
| 7. Testing: UI flow tests, Firebase emulator integration tests, screenshots | Delivered, pending CI |
| 8. Delivery | Next |
