# Phase 1: Design Analysis, Screen Inventory and Implementation Plan

## 1. Source of the design

The Figma file could not be read: the account has a View seat, and Figma's design-data tools require edit access. The product owner chose to continue without it and specified the brand colors: **baby blue, baby pink and purple**.

Everything below is therefore a **documented design decision**, not a value copied from Figma. All tokens live in one place (`ui/theme/`) so they can be swapped for the real Figma values in minutes if access is granted later.

## 2. Color system

| Token | Hex | Role |
|---|---|---|
| Purple | `#6C4AB6` | Primary actions: buttons, progress bar, selected states, match % |
| PurpleDeep | `#3F2A86` | Headings on pastel backgrounds |
| Lavender | `#E9E1FF` | Primary container: selected quiz answer, active chip |
| BabyBlue | `#A7D8F5` | Secondary container: cards, info banners, skill chips |
| BlueDeep | `#2A73A3` | Blue used as text or icon on white |
| OnBabyBlue | `#173B52` | Text on BabyBlue |
| BabyPink | `#F8C8DC` | Tertiary container: favourites, highlights, "why it matches" |
| PinkDeep | `#B8487A` | Favourite heart, pink text or icons on white |
| OnBabyPink | `#5A1F38` | Text on BabyPink |
| Background | `#FBF9FF` | Screen background (lavender-tinted white) |
| Surface | `#FFFFFF` | Cards, sheets, inputs |
| Ink / InkMuted | `#2B2340` / `#6E6880` | Primary / secondary text |
| Error / Success | `#B3261E` / `#2E7D5B` | Validation and status |

**Rules**

1. Purple carries action. Baby blue and baby pink are surfaces.
2. Never put white text on baby blue or baby pink: contrast is about 1.5:1 and unreadable.
3. When blue or pink must be text or an icon, use the Deep variant.

**Measured contrast (WCAG, target 4.5:1 for body text)**

| Pair | Ratio |
|---|---|
| White on Purple (primary button) | 6.38 |
| Ink on Background | 14.18 |
| InkMuted on Background | 5.08 |
| OnBabyBlue on BabyBlue | 7.73 |
| OnBabyPink on BabyPink | 8.46 |
| PurpleDeep on BabyBlue | 7.31 |
| PinkDeep on white | 4.95 |
| BlueDeep on white | 5.15 |

`PaletteContrastTest` re-checks these on every `./gradlew test`, so a bad color change breaks the build.

**Gradients**

- *Soft* (baby blue → baby pink): auth headers, home hero. Dark text only.
- *Dreamy* (baby blue → lavender → baby pink): onboarding background.
- *Bold* (purple → deep purple): results hero card with white text.

## 3. Typography

System sans-serif (Roboto on most devices) until the Figma font is known.

| Style | Size / line | Weight | Used for |
|---|---|---|---|
| displaySmall | 32 / 40 | Bold | Match percentage |
| headlineMedium | 26 / 34 | Bold | Screen titles |
| headlineSmall | 22 / 30 | SemiBold | Section titles |
| titleLarge | 20 / 28 | SemiBold | Career title |
| titleMedium | 16 / 24 | SemiBold | Card titles, quiz question |
| bodyLarge | 16 / 24 | Regular | Answer options |
| bodyMedium | 14 / 20 | Regular | Paragraphs |
| bodySmall | 12 / 16 | Regular | Captions, disclaimers |
| labelLarge | 14 / 20 | SemiBold | Buttons |

## 4. Shape and spacing

- Corners: 6 (badge), 10 (chip, input), 16 (card, answer option), 24 (hero card, sheet), 32 (illustration frame). Primary buttons are pills.
- Spacing scale (dp): 2, 4, 8, 12, 16, 24, 32, 48. Screen side padding 20. Buttons 52 high, touch targets at least 48.

## 5. Reusable components (built in Phase 3)

| Component | Description |
|---|---|
| `PrimaryButton` / `SecondaryButton` / `TextLinkButton` | Pill buttons with loading state |
| `AppTextField` / `PasswordField` | Labelled input, inline error, show/hide password |
| `GradientHeader` | Soft gradient header with title and subtitle |
| `QuizProgressBar` | "Question 7 of 20" plus purple progress track |
| `AnswerOptionCard` | Selectable card, Lavender + purple border when selected |
| `CareerMatchCard` | Rank, title, match % ring, top reasons, favourite heart |
| `MatchRing` | Circular percentage indicator |
| `SkillChip` | Baby blue chip for skills and subjects |
| `SectionCard` | Titled card used on career details |
| `EmptyState` / `ErrorState` / `LoadingState` | Shared state views with an action |
| `VerificationBadge` | "Needs verification" label on unverified education routes |
| `ChatBubble` | User (purple) and assistant (white) bubbles |
| `AppBottomBar` | Five-tab bottom navigation |

## 6. Screen inventory

All screens are **Derived** (no Figma frames available).

| # | Screen | Route | States |
|---|---|---|---|
| 1 | Splash / session gate | `splash` | Routes to onboarding, login or home |
| 2 | Onboarding (3 pages) | `onboarding` | Skip, next, get started |
| 3 | Login | `login` | Validation, loading, auth error |
| 4 | Register | `register` | Name, email, password rules, confirm |
| 5 | Forgot password | `forgot_password` | Sent confirmation, error |
| 6 | Home dashboard | `home` | No quiz yet vs. latest results summary |
| 7 | Quiz intro | `quiz/intro` | What it measures, time estimate, disclaimer |
| 8 | Quiz question | `quiz` | Progress, back, next, required-answer check, resume |
| 9 | Calculating | `quiz/calculating` | Loading |
| 10 | Results | `results` | Ranked list, top strengths, retake |
| 11 | Career details | `career/{careerId}` | 12 sections, favourite, compare, missing data |
| 12 | Career browser | `careers` | Search, category filter, empty search |
| 13 | Favourites | `favourites` | List, remove, empty state |
| 14 | Compare | `compare?careerA=&careerB=` | Pick either side, same-career block, side by side |
| 15 | AI chat | `chat` | Conversation, typing, offline, not configured |
| 16 | Profile | `profile` | Account info, retake quiz, logout |

## 7. Navigation map

```
splash ─┬─> onboarding ─> login <─> register
        │                   └─> forgot_password
        ├─> login (returning, signed out)
        └─> home (signed in)

Bottom bar: home · careers · favourites · chat · profile

home ─> quiz/intro ─> quiz ─> quiz/calculating ─> results ─> career/{id}
career/{id} ─> compare?careerA={id}
results / favourites / careers ─> career/{id}
profile ─> logout ─> login (back stack cleared)
```

Back from `results` returns to `home`, not into the finished quiz.

## 8. Project structure

```
com.careerpathexplorer
├── CareerPathApp.kt, MainActivity.kt
├── di/                    Hilt modules
├── data/
│   ├── local/             bundled JSON seed, DataStore (quiz progress)
│   ├── remote/            Firebase data sources, AI client
│   ├── models/            Firestore DTOs
│   └── repositories/
├── domain/
│   ├── models/            pure Kotlin models
│   ├── scoring/           ScoringEngine (no Android imports)
│   ├── validation/
│   └── usecases/
├── presentation/          one package per feature: Screen + ViewModel + UiState
├── navigation/            Routes, AppNavHost, bottom bar
├── ui/theme, ui/components
└── utils/
```

## 9. Data model decisions

- User-owned data lives under the user: `users/{uid}/favourites/{careerId}`, `users/{uid}/quizResults/{resultId}`, `users/{uid}/chats/{conversationId}`. Using `careerId` as the favourite's document ID makes duplicates impossible, and the security rule reduces to `request.auth.uid == uid`.
- `careers` and `quizQuestions` are public read, admin write only.
- Quiz questions and careers ship as bundled JSON so scoring works offline on first launch. Firestore copies override the bundle when newer (`dataVersion`).
- Every education route has `country`, `type` (University / TVET), `verified` and `sourceUrl`. Unverified routes show a "Needs verification" badge.

## 10. Scoring approach (implemented in Phase 5)

1. Ten dimensions: analytical, technical, creative, social, communication, leadership, practical (hands-on), nature/outdoor, detail/organisation, helping/caring.
2. Each answer option adds weights to two or three dimensions, which builds the student's profile vector.
3. Each career has a weight vector over the same dimensions.
4. Match = cosine similarity between the two vectors, scaled to 0 to 100.
5. Unanswered questions add nothing. They never count against a career.
6. Explanations are the dimensions contributing most to that career's score.
7. Deterministic, no randomness, fully unit-tested. The app labels results as guidance, not a prediction of success.

## 11. Assumptions

- Light theme only. The pastel palette is designed for light surfaces.
- Minimum Android 8.0 (API 26). Target API 35.
- Education routes start with Rwanda, configurable by country. Pending confirmation.
- AI provider is decided in Phase 6.
