# Career Path Explorer

An Android app that helps students discover careers that fit their interests and strengths, with education routes for Rwanda (university and TVET). Students take a 20-question quiz, get ranked and explained career matches, read detailed career pages, save favourites, compare two careers side by side, and ask an AI career assistant that answers from the app's own career data.

**Version 1.0.0.** Built with Kotlin, Jetpack Compose, MVVM, Hilt and Firebase (Authentication, Cloud Firestore, AI Logic, App Check).

Brand colours: baby blue, baby pink and purple.

## Features at a glance

| Area | What the student can do |
|---|---|
| Account | Register, log in, stay logged in, reset a forgotten password, log out |
| Quiz | Answer 20 questions with progress, back and next, required answers, and resume an unfinished quiz later |
| Results | See every career ranked by match percentage, why each one matches, and their three strongest areas |
| Careers | Browse and search all careers; open a 12-section details page with university and TVET routes |
| Favourites | Save and remove careers, synced to their account, no duplicates |
| Compare | Put two different careers side by side, including their personal match scores |
| AI assistant | Ask career questions; answers come from the app's career data, and quiz results are used only if the student allows it |
| Offline | The quiz, scoring and career pages work without internet; a banner shows when the phone is offline |

The full list, mapped to the project brief, is in [docs/FEATURES.md](docs/FEATURES.md).

## Documentation

| Document | Contents |
|---|---|
| [docs/SETUP.md](docs/SETUP.md) | How to run the app, Firebase setup, AI assistant and App Check setup, GitHub secrets, troubleshooting |
| [docs/DATABASE.md](docs/DATABASE.md) | Firestore structure, security rules explained, sample data and seeding |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Layers, packages, navigation, scoring algorithm, AI design, all dependencies |
| [docs/TESTING.md](docs/TESTING.md) | Unit, security rules, UI and Firebase integration tests, and how to run them |
| [docs/FEATURES.md](docs/FEATURES.md) | Implemented features, acceptance criteria checklist, assumptions, known limitations, future work |
| [docs/PHASE1_DESIGN_SPEC.md](docs/PHASE1_DESIGN_SPEC.md) | The design specification the UI was built from |

## Quick start

With Android Studio (Narwhal 2025.1 or newer):

1. Open this folder in Android Studio and wait for Gradle sync.
2. Put your Firebase `google-services.json` in `app/` (see [docs/SETUP.md](docs/SETUP.md)). Without it the app still runs on its bundled career data, but sign-in is unavailable.
3. Run the `app` configuration on an emulator or phone with Android 8.0 or newer.

Without Android Studio: every push to `main` builds a debug APK on GitHub Actions (download it from the run's **Artifacts**), which you can run in a browser on [Appetize.io](https://appetize.io). Details are in [docs/SETUP.md](docs/SETUP.md).

## Continuous integration

Every push to `main` runs three jobs in `.github/workflows/android.yml`:

1. **Unit tests and APK**
2. **Firestore security rules tests** against the Firestore emulator
3. **UI and Firebase integration tests** on an Android 14 emulator, next to the Firebase Auth and Firestore emulators, with screenshots of every step

`.github/workflows/seed-firestore.yml` is run by hand to upload careers and quiz questions to Firestore.

## Security in one paragraph

No API keys or credentials are in the source code. `google-services.json` and the Firebase service account are stored as GitHub secrets. The AI model is called through Firebase AI Logic, which keeps the Gemini key on Google's servers, and only accepts requests that pass App Check. Firestore security rules let each student read and write only their own data, validate every field, and make careers and questions read-only for the app.

## Project phases

| Phase | Status |
|---|---|
| 1. Design analysis | Done (Figma file not accessible; built from the brief and the brand colours) |
| 2. Project setup | Done |
| 3. UI, navigation, auth, quiz, scoring, favourites, comparison | Done |
| 4. Firebase: stored results, Firestore content, profile sync, validated rules, rules tests | Done |
| 5. Core functionality: saved quiz progress, offline banner, ViewModel unit tests | Done |
| 6. AI career assistant: Firebase AI Logic, App Check, grounding, consent, chat history | Done |
| 7. Testing: UI flow tests, Firebase emulator integration tests, screenshots | Done |
| 8. Final delivery: documentation, version 1.0.0 | Done |
