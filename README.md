![Career Path Explorer poster](poster.png)

# Career Path Explorer

An Android app that helps secondary school students discover careers that fit their interests and strengths, and shows them where to study in Rwanda.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20AI%20Logic-FFCA28?logo=firebase&logoColor=black)
![Architecture](https://img.shields.io/badge/Architecture-MVVM-6C4AB6)
![Hilt](https://img.shields.io/badge/DI-Hilt-2A73A3)
![Tests](https://img.shields.io/badge/tests-unit%20%7C%20UI%20%7C%20integration-B8487A)

**[Download](#download)** · **[Features](#features)** · **[Screenshots](#screenshots)** · **[How it is built](#how-it-is-built)** · **[Run it yourself](#run-it-yourself)** · **[Author](#author)**

## Download

<a href="https://github.com/Irkeke/26958_Career_path_explorer/releases/latest"><img src="https://img.shields.io/badge/Download-APK%20v1.0.0-6C4AB6?style=for-the-badge&logo=android&logoColor=white" alt="Download the APK"></a>

<img src="docs/images/download-qr.png" width="150" alt="QR code to the latest release">

Scan the code with an Android phone, download `career-path-explorer-v1.0.0.apk`, open it and allow installing from this source. Needs Android 8.0 or newer.

## Features

**Account**
- Sign up, log in, stay logged in, reset a forgotten password, log out
- Clear validation and error messages for every field

**Interests and strengths quiz**
- 20 questions on interests, strengths, creativity, problem solving, communication, technology and work preferences
- Progress bar, back and next, required answers, change any answer
- Unfinished quizzes are saved and can be continued later

**Career matches**
- Every career scored from your answers and ranked from best to weakest match, as a percentage
- "Why this matches you" for each career, and your three strongest areas
- Results saved to your account and restored on any phone

**Careers**
- Search and filter all careers
- A details page for each career: overview, responsibilities, a day in the life, skills, school subjects, university and TVET routes, qualifications, opportunities and progression
- Save careers to favourites, synced to your account
- Compare two careers side by side, including your match score for each

**AI career assistant**
- Ask questions about careers, subjects and where to study
- Answers come only from the app's career data; your quiz results are used only if you allow it
- Conversation saved to your account

**Works offline**
- The quiz, scoring and career pages work without internet; a banner shows when you are offline

## Screenshots

**Sign in and home**

<img src="screenshots/02_login_validation.png" width="230"> <img src="screenshots/03_home_signed_in.png" width="230"> <img src="screenshots/09_home_with_results.png" width="230">

**Quiz and results**

<img src="screenshots/04_quiz_intro.png" width="230"> <img src="screenshots/06_quiz_question.png" width="230"> <img src="screenshots/07_results.png" width="230">

**Careers, favourites and comparison**

<img src="screenshots/08_career_details.png" width="230"> <img src="screenshots/10_favourites.png" width="230"> <img src="screenshots/12_compare_side_by_side.png" width="230">

**AI assistant and offline mode**

<img src="screenshots/13_assistant_answer.png" width="230"> <img src="screenshots/14_offline_banner.png" width="230">

## How it is built

| Part | Choice |
|---|---|
| Language and UI | Kotlin, Jetpack Compose, Material 3 |
| Architecture | MVVM: Compose screens, ViewModels with `StateFlow` UI state, repositories |
| State management | `StateFlow` in ViewModels, collected with `collectAsStateWithLifecycle` |
| Dependency injection | Hilt |
| Navigation | Navigation Compose, one activity |
| Backend | Firebase Authentication, Cloud Firestore (with security rules), Firebase AI Logic (Gemini) protected by App Check |
| Local storage | DataStore for saved quiz progress and settings; bundled career data for offline use |
| Testing | JUnit unit tests, Compose UI tests, Firebase emulator integration tests, Firestore rules tests, all on GitHub Actions |

**Scoring:** every answer adds points to 10 dimensions (for example analytical thinking, creativity, helping and caring). Your profile is compared with each career's profile using the Pearson correlation and shown as 0 to 100%. The same answers always give the same results, and no match depends on a single answer.

**Folder structure (layers):**

```
app/src/main/java/com/careerpathexplorer/
├── presentation/   UI layer: one folder per feature (Screen + ViewModel)
│                   authentication, home, quiz, careers, comparison, chat, profile
├── navigation/     routes, navigation graph, bottom bar
├── domain/         pure Kotlin: models, scoring engine, validation, AI prompt rules
├── data/
│   ├── repositories/   auth, careers, quiz, results, favourites, chat
│   ├── remote/         Firestore, AI assistant, network monitor
│   └── local/          bundled career data, DataStore
├── di/             Hilt modules
├── ui/             theme (baby blue, baby pink, purple) and shared components
└── utils/          user-friendly error messages
```

More detail: [architecture](docs/ARCHITECTURE.md) · [database and security rules](docs/DATABASE.md) · [testing](docs/TESTING.md) · [features checklist](docs/FEATURES.md)

## Run it yourself

**You need:** Android Studio (Narwhal 2025.1 or newer), JDK 17 (bundled), and a phone or emulator with Android 8.0+.

```bash
git clone https://github.com/Irkeke/26958_Career_path_explorer.git
cd 26958_Career_path_explorer
./gradlew assembleDebug        # build the APK
./gradlew testDebugUnitTest    # run the unit tests
./gradlew installDebug         # install on a connected phone or emulator
```

Or open the folder in Android Studio and press **Run**.

**Set up Firebase first** (full steps in [docs/SETUP.md](docs/SETUP.md)):

1. Create a Firebase project and add an Android app with package `com.careerpathexplorer`.
2. Download `google-services.json` into `app/` (it is never committed).
3. Enable **Email/Password** sign-in and create a **Cloud Firestore** database.
4. Publish [`firestore.rules`](firestore.rules).
5. For the AI assistant: enable **AI Logic** (Gemini Developer API) and register an **App Check** debug token.

Without Firebase the app still opens and shows its bundled career data, but signing in needs Firebase.

No passwords or API keys are stored in this repository: Firebase config and tokens are kept in GitHub secrets, and the AI key stays on Google's servers.

## Author

**Ineza Rwibasira Kenia**
Student ID: 26958
Mobile Programming, AUCA Innovation Center
