# Hillview Homes: booking app for Android

Shows and manages the same bookings as the Hillview Homes website and its `/admin` page (Firebase project `hillviewhomes-30e38`).

## Access

The app uses the website's Firestore rules, kept in the website project (`Hillviewhomes/firestore.rules`). Don't publish other rules: that would break the website.

Sign in with the website's admin username and password. To add another admin, create the user in Firebase Authentication, then add an empty document to the `admins` collection whose id is that user's UID.

## Build

Needs JDK 21 and the Android SDK. Download `google-services.json` from the Firebase console (Project settings > Your apps) into `app/`. It is kept out of git.

    export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
    ./gradlew testDebugUnitTest assembleRelease
    cp app/build/outputs/apk/release/app-release.apk HillviewHomes.apk

Raise `versionCode` in `app/build.gradle.kts` for each update. Only share `HillviewHomes.apk`: a file named `unsigned` won't install.

The `signing` folder holds the key and its password. Back it up somewhere private and never share it. Without it, phones can't update the app without uninstalling it first. For Google Play, run `bundleRelease`.

To test without touching live data, run the Firebase emulators and build with `-PfirebaseEmulator=10.0.2.2`.

## How dates work

- A booking holds each night from check-in up to, but not including, check-out.
- Pending, confirmed and blocked dates are all closed on the website.
- The rules don't allow a booking's dates or guest details to be changed. Cancel it and make a new one.
- Rooms are fixed. If you add one on the website, also add it to `ROOMS` in `Models.kt` with the same id.
