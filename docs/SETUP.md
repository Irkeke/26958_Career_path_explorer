# Setup and running

This guide covers everything needed to run Career Path Explorer from a fresh copy of the code: tools, Firebase, the AI assistant, App Check and the GitHub secrets used by CI.

## 1. Requirements

| Tool | Version |
|---|---|
| Android Studio | Narwhal 2025.1 or newer (needed for Android Gradle Plugin 8.13) |
| JDK | 17 (bundled with Android Studio) |
| Android SDK | Platform 36 to compile; the app targets API 35 |
| Device or emulator | Android 8.0 (API 26) or newer |
| Node.js | 20, only for the Firestore rules tests and the seeding script |

## 2. Running the app

### Option A: Android Studio

1. **File, Open**, select the project folder, wait for Gradle sync.
2. Add `app/google-services.json` (section 3, step 3). Without it the app runs on its bundled career data and the Diagnostics screen reports Firebase as not configured; sign-in needs Firebase.
3. Select the `app` run configuration and an emulator or phone, then **Run**.

Command line equivalents:

```
./gradlew assembleDebug          # build the debug APK
./gradlew testDebugUnitTest      # unit tests
./gradlew installDebug           # install on a connected device
```

### Option B: no Android Studio (GitHub Actions and Appetize)

1. Push to `main`. The **Android CI** workflow builds `career-path-explorer-debug-apk`.
2. Open the run in the **Actions** tab and download that artifact. Unzip it to get the `.apk`.
3. Upload the APK to [Appetize.io](https://appetize.io) and run it in the browser (works from any device, including an iPhone).

### First run check

Open **Profile, App diagnostics**. With everything configured you should see:

- **Firebase**: connected to your project id
- **Career data**: 11 careers, loaded from Firestore (before seeding, from the bundled copy)
- **App Check**: "Token issued: AI requests will be accepted."
- **Test the assistant**: "Working. The assistant replied: OK"

## 3. Firebase setup

1. In the [Firebase console](https://console.firebase.google.com), create a project, for example `career-path-explorer`.
2. **Add app, Android**, with package name `com.careerpathexplorer`. Add the debug SHA-1 and SHA-256 fingerprints from section 5.
3. Download `google-services.json`.
   - Local builds: copy it to `app/google-services.json`.
   - CI builds: save its full contents as the GitHub secret `GOOGLE_SERVICES_JSON` (section 6).
   - Never commit it. It is listed in `.gitignore`.
4. **Authentication, Sign-in method**: enable **Email/Password**.
5. **Firestore Database, Create database**: production mode, any region close to your users.
6. **Firestore Database, Rules**: replace the contents with [`firestore.rules`](../firestore.rules) and click **Publish**. Publish again whenever that file changes.
7. Load the careers and quiz questions (section 4).

## 4. Loading careers and questions into Firestore

The app ships with the same data in `app/src/main/assets/seed`, so it works before this step, but Firestore is the source the app prefers, and updating it there updates every installed copy.

1. Firebase console, **Project settings, Service accounts, Generate new private key**. A JSON file downloads.
2. Save the entire file contents as the GitHub secret `FIREBASE_SERVICE_ACCOUNT`, then **delete the downloaded file**. This key has full admin access to the project. Never commit it or send it to anyone.
3. GitHub, **Actions, Seed Firestore, Run workflow**. Tick **dry run** first if you only want to validate the data.
4. The workflow writes `careers`, `quizQuestions` and `meta/content`, and removes records no longer in the seed files.

To change career information, edit `app/src/main/assets/seed/careers.json`, push, and run **Seed Firestore** again.

## 5. AI assistant and App Check

### How it is secured

- The app contains **no AI API key**. Requests go to Firebase AI Logic, which holds the Gemini key on Google's servers.
- Firebase AI Logic only accepts requests with a valid **App Check** token, which proves the request comes from this app. Firebase requires App Check for AI Logic since November 2026.
- Debug builds use the App Check **debug provider** with a token you register in the console. Release builds use **Play Integrity**.

### Steps

1. Firebase console, **AI Logic, Get started**, choose **Gemini Developer API** (available on the free Spark plan) and confirm.
2. Firebase console, **App Check, Apps**, open the menu on the Android app, **Manage debug tokens, Add debug token, Generate token**. Name it `CI debug builds` and save. Copy the token.
   - If Firebase first asks for an attestation provider, choose **Play Integrity** and enter the SHA-256 fingerprint below.
3. Save the token as the GitHub secret `APP_CHECK_DEBUG_TOKEN`. For local builds, add the line `appCheckDebugToken=<token>` to `local.properties` (never committed), or set the environment variable `APP_CHECK_DEBUG_TOKEN` before building. Without a token, a debug build generates its own and shows it on the Diagnostics screen so you can register it.
4. Rebuild, install, and use **Profile, App diagnostics, Test the assistant**.

Treat the debug token like a password: anyone with a debug APK built with it can use your AI quota. Delete the token in the console to revoke it.

Models used, in order: `gemini-3.5-flash-lite`, then `gemini-3.8-flash` if the first is unavailable (`data/remote/AssistantService.kt`).

### Debug signing key

`app/debug.keystore` is committed on purpose, so every debug build is signed the same way, installs over the previous one, and matches the fingerprints registered in Firebase. It is a debug key only and must not be used for release.

- SHA-1: `2E:A0:EB:23:62:75:D5:12:2D:40:85:C2:19:54:80:02:6A:80:EB:37`
- SHA-256: `08:D5:09:D6:B6:26:7B:37:27:06:D6:47:36:C2:6E:09:33:ED:B2:65:E3:E1:FF:F6:A6:37:01:40:6C:55:23:D6`

## 6. GitHub secrets

GitHub repository, **Settings, Secrets and variables, Actions, New repository secret**.

| Secret | Used by | Contents | Required |
|---|---|---|---|
| `GOOGLE_SERVICES_JSON` | Android CI | Full contents of `google-services.json` | For a Firebase-connected APK |
| `APP_CHECK_DEBUG_TOKEN` | Android CI | App Check debug token | For the AI assistant in debug APKs |
| `FIREBASE_SERVICE_ACCOUNT` | Seed Firestore | Full service account key JSON | Only to seed Firestore |

Without any secrets, CI still builds and tests the app; Firebase is simply reported as not configured.

## 7. Release build

A release build needs your own signing key and uses Play Integrity for App Check, which works for apps installed from Google Play.

1. Create an upload key in Android Studio (**Build, Generate Signed App Bundle**). Keep the keystore and passwords out of the repository.
2. Add the release key's SHA-256 to the Firebase Android app.
3. In Firebase, **App Check**, register **Play Integrity** for the app and link the Google Play project.
4. Build the bundle with **Build, Generate Signed App Bundle** and upload it to Google Play (an internal testing track is enough for a demonstration).

## 8. Troubleshooting

| Symptom | Cause and fix |
|---|---|
| Diagnostics: Firebase "Not configured yet" | `google-services.json` missing. Add the file locally or the `GOOGLE_SERVICES_JSON` secret, then rebuild. |
| Sign-in fails with a network message | No internet, or Email/Password sign-in not enabled in the console. |
| Diagnostics: career data from the bundled copy | Firestore not seeded yet, or offline. Run **Seed Firestore**. |
| "The database refused this request..." when saving | The published rules are out of date. Publish `firestore.rules` again. |
| Assistant: "This copy of the app isn't approved by App Check yet..." | App Check token missing or not registered. Repeat section 5, steps 2 and 3, and rebuild. |
| Assistant: "The AI assistant isn't switched on for this Firebase project yet" | Enable AI Logic (section 5, step 1). |
| Assistant: "The assistant is unavailable right now" | Often a retired model name. Update the list in `AssistantService.kt`. |
| Assistant: "usage limit reached" | The free Gemini quota is used up for the minute or day. Wait and retry. |
| CI build fails after Android Studio suggested upgrades | The versions in `gradle/libs.versions.toml` are a known-compatible set. Revert the upgrade, then upgrade one component at a time. |
