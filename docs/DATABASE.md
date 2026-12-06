# Database structure and security rules

Career Path Explorer uses **Cloud Firestore**. Private student data lives under each student's own user document, and shared reference data (careers and quiz questions) lives in top-level collections that the app can read but never write.

## 1. Structure

```
users/{uid}                                  profile
├── favourites/{careerId}                    one document per saved career
├── quizResults/{autoId}                     one document per completed quiz (append-only)
└── chats/main/messages/{autoId}             AI assistant conversation

careers/{careerId}                           career records (read-only for the app)
quizQuestions/{questionId}                   quiz questions and answer weights (read-only)
meta/content                                 data versions and counts (read-only)
```

### users/{uid}

Created at registration. The document id is the Firebase Authentication user id.

| Field | Type | Notes |
|---|---|---|
| `userId` | string | Same as the document id; cannot change |
| `fullName` | string | 1 to 100 characters |
| `email` | string | Up to 254 characters |
| `createdAt` | timestamp | Server time; cannot change |
| `lastLoginAt` | timestamp | Updated on each sign-in |

### users/{uid}/favourites/{careerId}

| Field | Type | Notes |
|---|---|---|
| `careerId` | string | Must equal the document id |
| `createdAt` | timestamp | Server time |

The document id **is** the career id, so saving the same career twice writes the same document. Duplicates are impossible by design, not by checking.

### users/{uid}/quizResults/{autoId}

| Field | Type | Notes |
|---|---|---|
| `answers` | map | questionId to chosen optionId. This is the source of truth |
| `topMatches` | list | Up to 5 `{careerId, percent}`, kept for quick display and history |
| `strengths` | list | Up to 3 dimension names, for example `ANALYTICAL` |
| `answeredCount`, `totalQuestions` | int | |
| `completedAtMillis` | int | Device time when the quiz was finished; used for ordering |
| `completedAt` | timestamp | Server time |
| `algorithmVersion` | int | Scoring version that produced `topMatches` (currently 1) |

Results are **append-only**: a retake adds a new document and the latest one is shown. When a result is loaded, the app recalculates the full ranking from `answers` with the current scoring engine and career data, so a stored result can never disagree with the scoring rules.

### users/{uid}/chats/main/messages/{autoId}

| Field | Type | Notes |
|---|---|---|
| `role` | string | `user` or `assistant` |
| `text` | string | 1 to 4000 characters |
| `createdAtMillis` | int | Used for ordering |
| `createdAt` | timestamp | Server time |

Messages cannot be edited. The student can clear the whole conversation from the chat screen.

### careers/{careerId}

| Field | Type |
|---|---|
| `id`, `title`, `category`, `overview`, `description`, `dayInLife` | string |
| `responsibilities`, `skills`, `subjects`, `qualifications`, `opportunities`, `progression` | list of strings |
| `educationRoutes` | list of `{country, type (UNIVERSITY or TVET), institution, programme, notes, verified, sourceUrl}` |
| `profile` | map of the 10 dimensions to a value from 0.0 to 1.0 |

`educationRoutes` carry a `country` code, so routes for other countries can be added without code changes. Every route has `verified: false` until someone checks it against an official source; the app then shows a **Needs verification** badge instead of presenting it as fact.

### quizQuestions/{questionId}

| Field | Type |
|---|---|
| `id`, `text`, `category` | string |
| `options` | list of `{id, text, weights}`, where `weights` maps dimensions to points |
| `order` | int, keeps the questions in sequence |

### meta/content

`careersVersion`, `questionsVersion`, `careersCount`, `questionsCount`, `updatedAt`.

## 2. How this maps to the suggested collections

The brief suggested flat collections and allowed improvements. These changes make the security rules simpler and stronger:

| Suggested | Implemented as | Why |
|---|---|---|
| `users` | `users/{uid}` | Same; id is the Auth uid |
| `quizResults` with `userId` | `users/{uid}/quizResults` | Ownership comes from the path, so a student cannot read or forge another student's results, and no query filter is needed |
| `favourites` with `favouriteId`, `userId` | `users/{uid}/favourites/{careerId}` | Path gives ownership; career id as document id prevents duplicates |
| `chatHistory` | `users/{uid}/chats/main/messages` | One document per message instead of a growing array; avoids the 1 MB document limit and allows ordering |
| `quizQuestions` with `weight` | `options[].weights` per dimension | An answer can count towards several dimensions, which makes scoring explainable |
| `careers` | `careers` plus `profile` and structured `educationRoutes` | Needed for scoring and for country-specific, verifiable routes |

## 3. Security rules

The rules are in [`firestore.rules`](../firestore.rules). In summary:

| Path | Read | Create | Update | Delete |
|---|---|---|---|---|
| `users/{uid}` | owner | owner, valid fields, `userId` = uid, server `createdAt` | owner, `userId` and `createdAt` unchanged | never |
| `.../favourites/{careerId}` | owner | owner, `careerId` = document id, server time | same as create | owner |
| `.../quizResults/{id}` | owner | owner, only allowed fields, sizes and types checked, server time | never | never |
| `.../chats/{chatId}/messages/{id}` | owner | owner, role `user` or `assistant`, text 1 to 4000 chars, server time | never | owner |
| `careers`, `quizQuestions`, `meta` | anyone | never | never | never |
| anything else | denied | denied | denied | denied |

Key points:

- **Owner only.** Every private path checks `request.auth.uid == uid`. Signed-out users can read nothing private.
- **Field allow-lists.** `keys().hasOnly([...])` rejects unexpected fields, so the app cannot be used to store arbitrary data.
- **Server timestamps.** `createdAt == request.time` stops a client from back-dating records.
- **Immutable history.** Quiz results and chat messages cannot be edited.
- **Reference data is read-only.** Careers and questions are written only by the **Seed Firestore** workflow, which uses an admin service account that is not subject to rules and never ships in the app.

The rules are tested on every push by `firestore-tests/rules.test.mjs` against the Firestore emulator, and the Android integration tests check the same rules from the app's side (see [TESTING.md](TESTING.md)).

## 4. Sample data

`app/src/main/assets/seed/` contains the data uploaded to Firestore and bundled in the app as an offline fallback:

- **careers.json**: 11 careers: Software Developer, Data Analyst, UI/UX Designer, Medical Doctor, Registered Nurse, Civil Engineer, Electrician, Accountant, Secondary School Teacher, Agronomist, Business Manager / Entrepreneur. Each has all 12 detail sections, a 10-dimension profile, and education routes for Rwanda.
- **questions.json**: 20 questions covering interests, strengths, creativity, problem solving, communication, technical interests, working environment and personal preferences. Every answer option's weights add up to 3 points, so no option counts more than another.

The `SeedDataTest` unit test checks these files on every build. To upload or update them, see [SETUP.md](SETUP.md), section 4.

## 5. Loading, errors and offline behaviour

- Careers and questions are read from Firestore first and fall back to the bundled copy if Firestore is empty or unreachable, so the quiz and scoring always work.
- Firestore's local cache keeps the student's favourites, results and chat readable offline; writes made offline are sent when the connection returns.
- Every screen that loads data shows a loading state, and Firebase failures are turned into plain messages (for example "The database is unreachable. Check your connection.") with a retry where it makes sense.
