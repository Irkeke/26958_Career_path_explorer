# Architecture

Career Path Explorer follows **MVVM** with three layers. Each layer only talks to the one below it, and the domain layer is plain Kotlin with no Android or Firebase code, which is what makes the scoring and validation easy to unit test.

```
┌──────────────────────────────────────────────────────────────┐
│ UI (Jetpack Compose)                                         │
│   Screens observe a UiState and send user actions            │
│   presentation/*, navigation/*, ui/*                         │
└───────────────▲───────────────────────────┬──────────────────┘
                │ StateFlow<UiState>        │ user actions
┌───────────────┴───────────────────────────▼──────────────────┐
│ ViewModels (one per screen, injected by Hilt)                │
│   hold screen state, call repositories and the domain layer  │
└───────────────▲───────────────────────────┬──────────────────┘
                │ Flow / Result             │ calls
┌───────────────┴───────────────────────────▼──────────────────┐
│ Data layer: repository interfaces and implementations        │
│   Firebase Auth, Firestore, AI Logic, DataStore, seed assets │
└──────────────────────────────────────────────────────────────┘
            Domain (pure Kotlin, used by both layers above):
            models, ScoringEngine, Validators, AssistantPrompt
```

## 1. Packages

```
app/src/main/java/com/careerpathexplorer/
├── CareerPathApp.kt          Application class: Hilt entry point, App Check setup
├── MainActivity.kt           single activity hosting the Compose UI
├── di/                       Hilt modules: Firebase, repositories, dispatchers, app scope
├── data/
│   ├── local/                bundled seed data, DataStore preferences, saved quiz progress
│   ├── remote/               Firestore reads, AI assistant service, network monitor, mappers
│   └── repositories/         Auth, careers, quiz, results, favourites, chat, ContentStore
├── domain/
│   ├── models/               Career, Question, QuizResult, Dimension, ...
│   ├── scoring/              ScoringEngine
│   ├── validation/           Validators, ComparisonRules
│   └── assistant/            AssistantPrompt (grounding rules and career data for the AI)
├── navigation/               Routes, AppNavHost, bottom bar, app-level ViewModel
├── presentation/             one package per feature: Screen + ViewModel
│   ├── authentication/       splash, onboarding, login, register, forgot password
│   ├── home/                 dashboard
│   ├── quiz/                 intro and questions
│   ├── careers/              results, career list, favourites, career details
│   ├── comparison/           side-by-side comparison
│   ├── chat/                 AI assistant
│   ├── profile/              profile, sign out
│   └── setup/                App diagnostics
├── ui/
│   ├── theme/                palette (baby blue, baby pink, purple), typography, shapes, spacing
│   └── components/           shared composables: buttons, cards, match ring, offline banner, ...
└── utils/                    user-facing error messages
```

Debug and release differ only in `app/src/debug` and `app/src/release` (App Check provider, and a debug-only network setting for the test emulators).

## 2. Key design decisions

| Decision | Reason |
|---|---|
| Repository **interfaces** bound with Hilt (`di/RepositoryModule.kt`) | Screens never depend on Firebase directly; tests swap in fakes (`androidTest/.../fakes`) |
| Firebase objects injected through `Provider<...>` | The app launches even without `google-services.json`, and integration tests point the real repositories at the emulators |
| **ContentStore**: Firestore first, bundled seed as fallback | Careers and the quiz work offline and before Firestore is seeded |
| Quiz results store **answers**, not just scores | Results are recalculated with the current engine, so they never drift from the scoring rules |
| Quiz progress saved per account in **DataStore** | An interrupted quiz can be continued after the app is closed |
| One activity, **Navigation Compose** | A single navigation graph with typed route helpers prevents broken routes |
| Hilt used **without its Gradle plugin** | Explicit `Hilt_` base classes avoid a plugin incompatibility with this Android Gradle Plugin version (see `CareerPathApp.kt`) |

## 3. Navigation

```
Splash ─► Onboarding ─► Login ◄──► Register
                          │          Forgot password
                          ▼
   ┌──────────── Bottom bar: Home · Careers · Favourites · Assistant · Profile ───────────┐
   Home ─► Quiz intro ─► Quiz (20 questions) ─► Results ─► Career details ─► Compare
     │                                              ▲            │
     ├─► Continue quiz                              │            └─► Save / remove favourite
     ├─► Results / top matches ─────────────────────┘
     └─► Compare, Favourites, Assistant              Profile ─► App diagnostics, Sign out
```

Login and registration clear the back stack, so Back cannot return to the login screen after signing in, and signing out clears it again. Leaving a quiz asks for confirmation, and answers are kept.

## 4. Scoring algorithm (`domain/scoring/ScoringEngine.kt`)

Every quiz answer and every career is described with the same **10 dimensions**: analytical thinking, technology, creativity, working with people, communication, leadership, hands-on work, nature and outdoors, organisation and detail, helping and caring.

1. **Profile.** Each chosen answer adds its weights to the student's dimension totals. Every option is worth 3 points in total, so no answer counts more than another. Unanswered questions add nothing.
2. **Shape match.** For each career, the student's profile is compared with the career's profile using the **Pearson correlation**. This compares which dimensions are high and which are low, not the overall size, so a student who chose "strong" answers everywhere is not matched to everything.
3. **Percentage.** The correlation r (from -1 to 1) becomes `(r + 1) / 2 × 100`, rounded. 50% means no particular alignment, 100% means the same shape.
4. **Reasons.** A dimension is a reason when both the student and the career are above their own average on it, ordered by how much it contributes. Up to 3 are shown as "Why this matches you".
5. **Strengths.** The student's 3 highest dimensions.
6. **Ranking.** Highest percentage first; ties broken by exact correlation, then title, so identical answers always give identical results.

Safeguards required by the brief: no randomness; at least 75% of questions must be answered (the quiz itself requires every answer); a score always depends on all 10 dimensions, so no recommendation rests on a single answer. The app states that percentages describe fit with the student's answers and are not a prediction of success.

`ScoringEngineTest` covers each of these rules.

## 5. AI assistant design

```
ChatScreen ─► ChatViewModel ─► AssistantPrompt (rules + career data + optional results)
                                   │
                                   ▼
                          FirebaseAssistantService ─► Firebase AI Logic ─► Gemini
                                   ▲                    (checks App Check token)
                          App Check token (debug provider or Play Integrity)
```

- **Secure backend:** Firebase AI Logic is the server side. The Gemini key never reaches the app, and requests without a valid App Check token are rejected.
- **Grounding:** each request carries all career records from the app and rules to answer only from them, to say when information is missing, never to invent institutions or admission requirements, and to describe unverified routes as unverified.
- **Consent:** quiz results are included only while the student has "Use my quiz results" switched on. The setting is saved on the device.
- **History:** messages are saved in Firestore under the student's account; the last 10 turns are sent with each question for context.
- **Errors:** offline, timeouts, quota limits, blocked prompts and App Check problems each produce a specific message, and a failed question can be retried.
- **Fallback models:** `gemini-3.5-flash-lite`, then `gemini-3.8-flash` if the first is unavailable.

## 6. Offline behaviour

- A network monitor drives an offline banner shown on every screen.
- The quiz, scoring, career pages and comparison work offline from the bundled data or Firestore's cache.
- Favourites, results and chat history saved offline are uploaded when the connection returns.
- The assistant needs a connection and says so instead of failing silently.

## 7. Dependencies

Versions are pinned in `gradle/libs.versions.toml`. They are a tested, compatible set.

### Build

| Component | Version |
|---|---|
| Android Gradle Plugin | 8.13.2 |
| Gradle wrapper | 8.14.4 |
| Kotlin (with Compose and serialization compiler plugins) | 2.4.20 |
| KSP | 2.3.12 |
| Google Services plugin | 4.4.2 (applied only when `google-services.json` exists) |
| compileSdk / targetSdk / minSdk | 36 / 35 / 26 |
| JDK | 17 |

### Libraries

| Purpose | Library | Version |
|---|---|---|
| UI | Compose BOM (Material 3, icons extended, UI tooling) | 2024.12.01 |
| UI | Activity Compose | 1.9.3 |
| Navigation | Navigation Compose | 2.8.5 |
| Lifecycle | Lifecycle runtime, runtime-compose, viewmodel-compose | 2.8.7 |
| Dependency injection | Hilt (android, compiler) | 2.59 |
| Dependency injection | Hilt Navigation Compose | 1.2.0 |
| Dependency injection | kotlin-metadata-jvm (lets Hilt read Kotlin 2.4 classes) | 2.4.20 |
| Firebase | Firebase BoM: Auth, Firestore, AI Logic (`firebase-ai`), App Check | 35.2.0 |
| Firebase | App Check debug provider (debug builds), Play Integrity (release builds) | from BoM |
| Async | kotlinx-coroutines-android, -play-services | 1.10.2 |
| Data | kotlinx-serialization-json | 1.8.1 |
| Data | DataStore Preferences | 1.1.1 |
| Core | AndroidX Core KTX | 1.15.0 |

### Testing

| Library | Version |
|---|---|
| JUnit | 4.13.2 |
| kotlinx-coroutines-test | 1.10.2 |
| AndroidX Test: ext-junit, runner, rules, Espresso | 1.2.1, 1.6.2, 1.6.1, 3.6.1 |
| Compose UI test (junit4, manifest) | from Compose BOM |
| Hilt testing | 2.59 |
| Node: `@firebase/rules-unit-testing`, `firebase`, `firebase-tools` | 3.0.4, 10.14.1, 13.35.1 |

## 8. Extending the app

- **More careers or questions:** edit the JSON files in `app/src/main/assets/seed`, push, run **Seed Firestore**. No code changes.
- **Another country:** add `educationRoutes` with that country's code. The data model already supports it.
- **Scoring changes:** change `ScoringEngine` and raise `QuizResultMapper.ALGORITHM_VERSION`. Stored answers are rescored automatically.
- **New feature screen:** add a route in `navigation/Routes.kt`, a `presentation/<feature>` package with Screen and ViewModel, and a repository interface in `data/repositories` bound in `di/RepositoryModule.kt`.
