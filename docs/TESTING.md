# Testing

Every push to `main` runs three GitHub Actions jobs. All three must be green.

| Job | What it runs | Where |
|---|---|---|
| Unit tests and APK | JVM unit tests, then builds the debug APK | `app/src/test` |
| Firestore security rules tests | The real `firestore.rules` in the Firestore emulator | `firestore-tests/rules.test.mjs` |
| UI and Firebase integration tests | Instrumented tests on an Android 14 emulator, next to the Auth and Firestore emulators | `app/src/androidTest` |

The device job uses a `demo-career-path` project, which the Firebase emulators treat as offline only. The tests can never read or write your real Firebase data.

## 1. Unit tests (`app/src/test`)

| Test class | Covers |
|---|---|
| `ScoringEngineTest` | Profile building, Pearson matching, 75% answer threshold, deterministic ranking, reasons |
| `SeedDataTest` | Bundled questions and careers are complete and balanced (each option's weights sum to 3) |
| `ValidatorsTest` | Email, password, name rules; comparison rejects the same career twice |
| `FirestoreMappingTest` | Career, question and quiz result conversion to and from Firestore |
| `AssistantPromptTest` | The assistant prompt contains the student's results and the career data, and nothing else |
| `QuizViewModelTest` | Answering, back and next, validation, saved progress, finishing |
| `ChatViewModelTest` | Consent, sending, offline handling, error messages, clearing history |
| `ScreenLogicTest` | Search, filtering, favourites and comparison screen logic |
| `PaletteContrastTest` | Baby blue, baby pink and purple colours meet WCAG contrast for text |

## 2. Security rules tests (`firestore-tests`)

Checks that signed-out users can read nothing private, students can only read and write their own profile, favourites, quiz results and chat, quiz results are append-only and validated, and careers and questions are read-only for the app.

## 3. UI flow tests (`androidTest/ui/AppFlowTest`)

Run the real app screens with fake repositories (`fakes/TestRepositoryModule`), so they are fast and do not depend on the network.

| Test | User flow |
|---|---|
| `loginValidatesInputThenSignsIn` | Empty login shows "Email is required"; valid login opens the home screen |
| `completingTheQuizShowsRankedResultsAndCareerCanBeSaved` | Answer all 20 questions, see ranked matches with reasons, save a career, find it in Favourites |
| `comparisonRejectsTheSameCareerTwice` | Comparison validation |
| `assistantAnswersASuggestedQuestion` | Consent, tap a suggested question, see the answer |
| `offlineBannerAppearsAndDisappears` | Offline banner follows the network state |

Each test saves screenshots (`01` to `14`), uploaded as the `app-screenshots` artifact.

## 4. Firebase integration tests (`androidTest/integration/FirebaseIntegrationTest`)

The app's real repositories against the Auth and Firestore emulators with the real rules. Every test signs up a new student.

| Test | Requirement |
|---|---|
| `registrationCreatesAccountAndProfileDocument` | Registration creates the account and `users/{uid}` |
| `loginWorksWithTheRightPasswordOnly` | Login, wrong password rejected, logout |
| `passwordResetRequestIsAccepted` | Forgot password |
| `favouritesAreSavedWithoutDuplicatesAndCanBeRemoved` | Favourites with no duplicates |
| `quizResultIsStoredAndRestoredAfterRestart` | Results saved and identical after an app restart |
| `chatHistoryIsSavedInOrderAndCanBeCleared` | Assistant chat history |
| `aStudentCannotReadAnotherStudentsData` | Privacy, enforced from the app's side |

These tests are skipped unless the `-PfirebaseEmulators=true` Gradle property is passed, which CI does.

## What is not automated, and why

The real Gemini request is not made in CI: App Check blocks requests that do not come from a registered app, which is the point of App Check. The assistant is covered by the prompt and ViewModel unit tests and the fake in the UI test. To check the live connection, open the app on Appetize, go to Profile, Diagnostics, and tap "Test the assistant".

## Where to see results

GitHub, Actions tab, open the latest run, scroll to Artifacts:

- `unit-test-report` and `device-test-report`: open `index.html`
- `app-screenshots`: PNGs of each step
- `firebase-emulator-log`: only if the device job failed
