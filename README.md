# Expense tracker (Android 14 and above)

Kotlin, Jetpack Compose, Room. Offline first. Cloud sync is optional.

## Open and run
1. Install the latest stable Android Studio. Open this folder.
2. Let Gradle sync. If it offers to update the Android Gradle Plugin, Kotlin or library versions, accept.
3. Pick an emulator or phone running Android 14 or newer and press Run.
The app works fully offline without any further setup.

## Turn on sign-in and sync (optional)
1. In the Firebase console create a project and add an Android app with package name `com.example.expensetracker`
   (change the package in `app/build.gradle.kts` first if you rename it).
2. Add your debug and release SHA-1 fingerprints (Project settings, your app).
3. Authentication: enable Email/Password and Google.
4. Firestore Database: create it, then set these rules:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}
```
5. Download `google-services.json` into the `app/` folder and sync again. The Firebase plugin switches on by itself when that file exists.

## Where things are
- `data/` Room entities, queries, repository, settings, first-run categories
- `work/` recurring entries (WorkManager) and the daily reminder
- `export/` PDF and CSV reports
- `sync/` Firebase sign-in and sync, account deletion
- `ui/` theme, bottom bar, navigation, and one file per screen in `ui/screens/`

## Before publishing
- Change the package name and the app icon (`res/drawable/ic_launcher_*`).
- Set `privacy_policy_url` in `res/values/strings.xml` to your hosted page.
- Set up app signing and build an App Bundle (Build, Generate Signed App Bundle).
