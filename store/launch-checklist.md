# Launch checklist

Items marked YOU need your own account, device or decision.

## 1. Before building the release
- [ ] YOU: choose the final package name (replace `com.example.expensetracker` in `app/build.gradle.kts`, the `namespace`, and the folder/package lines in the Kotlin files; Android Studio: right-click the package, Refactor, Rename). It cannot change after publishing.
- [ ] YOU: replace the placeholder icon (`res/drawable/ic_launcher_foreground.xml`, `ic_launcher_background.xml`)
- [ ] Fill the [placeholders] in `docs/privacy-policy.html`
- [ ] Host the privacy policy: on GitHub open Settings, Pages, deploy from branch `main`, folder `/docs`. The page will be at `https://YOUR-USERNAME.github.io/REPO-NAME/privacy-policy.html`. Put that address in `res/values/strings.xml` (`privacy_policy_url`) and in Play Console.
- [ ] Run the tests: Android Studio, right-click `app/src/test`, Run Tests (they also run on GitHub for every push)

## 2. Firebase (only if you ship sync)
- [ ] Follow the steps in README.md
- [ ] Add the SHA-1 and SHA-256 of your RELEASE key and of Google Play's app signing key (Play Console, Setup, App signing) to the Firebase app, or Google sign-in will fail in the store build
- [ ] Download the new `google-services.json` into `app/`

## 3. Signing and the App Bundle
1. Android Studio menu (hamburger), Build, Generate Signed App Bundle or APK, Android App Bundle, Create new keystore. Save the `.jks` file and both passwords somewhere safe and backed up. Losing it can lock you out of updates unless you use Play App Signing (recommended, Play asks on first upload).
2. Optional, to build from the command line: create `keystore.properties` next to `settings.gradle.kts`:
   ```
   storeFile=path/to/your.jks
   storePassword=...
   keyAlias=...
   keyPassword=...
   ```
   (this file is in `.gitignore`; never commit it or the `.jks`)
3. Build the bundle (`.aab`) with release type.
4. Install and test a release build on a real phone before uploading. Minification is currently off; if you turn it on later, test sign-in, export and backup again.

## 4. Play Console
- [ ] YOU: create the developer account (one-time registration fee, identity check)
- [ ] Create the app, fill the store listing from `store/listing.md`, upload the graphics
- [ ] App content: privacy policy URL, ads (no), content rating, target audience, Data safety (use `store/data-safety.md`)
- [ ] Target API: new apps and updates must target Android 16 (API 36) from 31 Aug 2026. The project already targets 36.
- [ ] Personal accounts created after 13 Nov 2023: run a closed test with at least 12 testers opted in for 14 days in a row, then apply for production access. (Organization accounts are exempt but need a D-U-N-S number.)
- [ ] Upload the `.aab` to Closed testing, add the testers' emails, share the opt-in link
- [ ] After 14 days: apply for production, answer the questions, submit for review

## 5. After launch
- [ ] Watch Android vitals and reviews in Play Console
- [ ] Ship fixes by increasing `versionCode` in `app/build.gradle.kts` each time
