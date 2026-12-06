# Implemented features and acceptance checklist

This document lists what Career Path Explorer 1.0.0 does, maps it to the project brief, and records the assumptions and limitations. "Tested by" names the automated tests that cover each item (see [TESTING.md](TESTING.md)).

## 1. Features

### Feature 1: User authentication

| Requirement | Implementation | Tested by |
|---|---|---|
| Registration | Full name, email, password and confirmation; creates the Firebase account and `users/{uid}` profile | `registrationCreatesAccountAndProfileDocument` |
| Login and logout | Email and password; sign out from Profile with confirmation | `loginWorksWithTheRightPasswordOnly`, `loginValidatesInputThenSignsIn` |
| Password reset | "Forgot password" sends Firebase's reset email | `passwordResetRequestIsAccepted` |
| Email and password validation | Valid email format; new passwords need 8+ characters with a letter and a number; confirmation must match | `ValidatorsTest` |
| Error handling | Wrong password, unknown account, existing email, weak password, no internet and rate limits each have a clear message | `loginShowsTheFailureMessage`, `loginWorksWithTheRightPasswordOnly` |
| Session persistence | Firebase keeps the student signed in; the splash screen routes straight to Home | manual (Appetize) |
| Private data | Security rules allow each student only their own documents | `rules.test.mjs`, `aStudentCannotReadAnotherStudentsData` |

### Feature 2: Interests and strengths quiz

| Requirement | Implementation | Tested by |
|---|---|---|
| About 20 questions | 20 questions across interests, strengths, creativity, problem solving, communication, technical interests, working environment and personal preferences | `SeedDataTest` |
| Clear questions, selectable options, progress | One question per screen, option cards, "Question n of 20" with a progress bar | `completingTheQuiz...` |
| Move between questions, go back and change answers | Back and Next; earlier answers stay selected | `QuizViewModelTest` |
| Validate required answers | Next is refused with "Please choose an answer to continue." | `QuizViewModelTest`, `completingTheQuiz...` |
| Save answers | Saved on the device per account after every answer; "Continue your quiz" on Home, "Continue" or "Start over" on the intro | `QuizViewModelTest` |
| Submit and loading indicator | "See my results" shows "Calculating your matches..." then the results | `finishingCalculatesSavesResultAndClearsProgress`, `completingTheQuiz...` |
| Manageable data structure | Questions and weights in `assets/seed/questions.json` and Firestore `quizQuestions` | `SeedDataTest`, `FirestoreMappingTest` |

### Feature 3: Scoring and recommendations

| Requirement | Implementation | Tested by |
|---|---|---|
| Answers linked to interests, strengths and skills | Each option adds weights to 10 dimensions | `ScoringEngineTest` |
| Career profiles | Each career has a 10-dimension profile | `SeedDataTest` |
| Score, rank and show percentages for all careers | Pearson correlation mapped to 0 to 100%, all 11 careers ranked | `ScoringEngineTest`, `completingTheQuiz...` |
| Explain matches | "Why this matches you": shared above-average dimensions | `ScoringEngineTest` |
| Strongest interests and skills | "Your strongest areas": top 3 dimensions | `ScoringEngineTest` |
| Consistent, normalised, not random, not from one answer, unanswered handled, deterministic | See [ARCHITECTURE.md](ARCHITECTURE.md), section 4 | `ScoringEngineTest` |
| Works offline | Scoring runs on the device with bundled or cached data | `ScoringEngineTest` (pure Kotlin) |
| Results stored | Saved to `users/{uid}/quizResults` and restored on any device | `quizResultIsStoredAndRestoredAfterRestart` |

### Feature 4: Career details

| Requirement | Implementation | Tested by |
|---|---|---|
| All 12 sections | Overview, description, responsibilities, a day in the life, skills, school subjects, university routes, TVET routes, courses and qualifications, opportunities, progression, and why it matches the student | `completingTheQuiz...` |
| Stored in Firestore | `careers` collection, with the bundled copy as fallback | `FirestoreMappingTest` |
| No invented institutions; routes configurable by country and flagged | Every route has a country code and a **Needs verification** badge until verified | `SeedDataTest` |
| Missing information | Empty sections show "Not available" instead of crashing | `FirestoreMappingTest` |

### Feature 5: Favourites

| Requirement | Implementation | Tested by |
|---|---|---|
| Add, remove, view | Heart button on career pages and lists; Favourites tab | `favouritesAreSaved...`, `completingTheQuiz...` |
| No duplicates | Career id is the document id | `favouritesAreSaved...` |
| Synced, kept after logging out and in | Stored under the account in Firestore | `favouritesAreSaved...` |
| Empty state | Message with a button to browse careers | manual (Appetize) |

### Feature 6: Career comparison

| Requirement | Implementation | Tested by |
|---|---|---|
| Two careers side by side | Description, skills, subjects, qualifications, university and TVET routes, daily responsibilities, opportunities | `comparisonRejectsTheSameCareerTwice` |
| Personal compatibility scores | Each career's match ring when the student has results; otherwise a prompt to take the quiz | manual (Appetize) |
| Readable on a phone | Two narrow columns per section with a section heading | screenshot `12_compare_side_by_side` |
| Change either career, swap | Tap a career to change it; "Swap careers" | `ScreenLogicTest` |
| Same career twice prevented | Already selected career is marked and refused | `ValidatorsTest`, `comparisonRejectsTheSameCareerTwice` |

### Feature 7: AI career assistant

| Requirement | Implementation | Tested by |
|---|---|---|
| Answers from the app's career data | All career records are sent with strict grounding rules | `AssistantPromptTest` |
| Uses quiz results only when allowed | "Use my quiz results" switch, off until the student turns it on | `AssistantPromptTest`, `ChatViewModelTest` |
| Conversation history | Saved in Firestore; can be cleared | `chatHistoryIsSavedInOrderAndCanBeCleared` |
| Friendly interface | Chat bubbles, suggested questions, typing indicator | `assistantAnswersASuggestedQuestion` |
| Network errors | Offline and service errors shown with Try again | `ChatViewModelTest` |
| Avoids unsupported information | Rules forbid invented institutions or admission requirements; unverified routes described as unverified | `AssistantPromptTest` |
| Secure backend, no key in the app | Firebase AI Logic with App Check | manual: Diagnostics, Test the assistant |

### Also included

- Career browser with search and category filter, ordered by the student's match when results exist.
- Home dashboard with top matches, strongest areas, quiz progress and shortcuts.
- Offline banner on every screen.
- App diagnostics screen (Profile) that checks Firebase, the data source, App Check and the assistant.
- Accessibility: brand colours checked for WCAG text contrast (`PaletteContrastTest`), content descriptions on icon buttons.

## 2. Acceptance criteria (brief, section 14)

| Criterion | Status | Evidence |
|---|---|---|
| Runs in Android Studio | Met | Standard Gradle project; built on every push by CI; runs on Appetize |
| Interface follows the Figma design | Partly met | The Figma file could not be opened with the available access, so the UI follows the brief and the stated brand colours (see section 3) |
| Register and log in | Met | Integration and UI tests |
| About 20-question quiz | Met | 20 questions; UI test answers all of them |
| Meaningful career matches | Met | `ScoringEngineTest` |
| Ranked and explained | Met | Results screen, `ScoringEngineTest` |
| Detailed page for every career | Met | 11 careers, all sections filled (`SeedDataTest`) |
| Save and remove favourites | Met | Integration and UI tests |
| Compare two different careers | Met | UI test, `ValidatorsTest` |
| AI assistant answers from app data | Met | Tested live on Appetize; prompt rules covered by `AssistantPromptTest` |
| Firebase stores data securely | Met | Rules tests and integration tests |
| Navigation works | Met | UI flow tests |
| Validation works | Met | `ValidatorsTest`, `QuizViewModelTest`, UI tests |
| Major features tested | Met | 3 CI jobs: unit, rules, UI and integration |
| No known critical compile errors or crashes | Met | All CI jobs green on version 1.0.0 |

## 3. Assumptions and deviations

| Item | Decision |
|---|---|
| Figma design | The Figma file was not accessible (view-only seat without editor access for the design tools). With your agreement, the UI was built from the brief and the brand colours **baby blue, baby pink and purple**, using Material 3 components. The design specification is in [PHASE1_DESIGN_SPEC.md](PHASE1_DESIGN_SPEC.md). |
| Database layout | Private data is stored in sub-collections under each user instead of flat collections, for stronger security rules. See [DATABASE.md](DATABASE.md), section 2. |
| Education routes | Routes are for Rwanda and all marked **Needs verification**. No institution, fee or admission requirement is presented as fact until checked against an official source. |
| Match percentages | Describe how closely answers fit a career, not the chance of success. The app says so on the quiz intro, results and profile screens. |
| Profile pictures | Not included; Firebase Storage now requires a paid plan. |

## 4. Known limitations

- **Optional features not built:** "People like you chose" and "Parent view" (brief, section 7) were deferred until the core was complete, as agreed in Phase 1.
- **Education routes need verification** by someone with access to official HEC and Rwanda TVET Board sources.
- **Release build:** the code for Play Integrity is in place, but a signed release has not been built or tested; that needs your own signing key and a Google Play listing (see [SETUP.md](SETUP.md), section 7).
- **Live AI calls are not run in CI**, because App Check rightly blocks unregistered test devices. They were tested manually through the Diagnostics screen and the chat on Appetize.
- **No account deletion or profile editing in the app.** Accounts can be removed by an administrator in the Firebase console.
- **One country.** The data model supports several countries, but the app has no country selector yet.

## 5. Possible future work

- "People like you chose", using anonymous, opt-in aggregates (for example counts of favourites by top strength), never individual records.
- "Parent view": a read-only, student-approved share of results, strengths and suggested pathways.
- Verified education routes with source links, and a country selector.
- Account deletion and profile editing.
- More careers and questions, managed through the existing seed workflow.
