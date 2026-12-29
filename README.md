# Vault365

Vault365 is an offline Android app for a 365-day savings challenge. It helps you track daily PKR contributions, review progress, and stay on pace for the 2027 challenge year.

## Features

- 365 daily savings tiles grouped into tiers
- Two savings modes:
  - **Rounded tens:** Rs. 10 increments, totaling Rs. 68,450
  - **Exact:** contributions matching each day number, totaling Rs. 66,795
- Keypad and tile-grid views
- Completed, remaining, and all-tile filters
- Savings summary, streaks, pace, monthly breakdown, and activity log
- Dark Sage and Light Sage themes
- JSON backup export and import
- Local-only storage with no account or server required
- Android predictive-back support

## Tech Stack

- Kotlin
- Jetpack Compose and Material 3
- Android Room
- DataStore Preferences
- Kotlin Coroutines
- Kotlin Serialization
- KSP

## Requirements

- Android 8.0 (API 26) or newer
- Android Studio with JDK 17
- Android SDK 35

## Build and Run

Clone the repository and open it in Android Studio:

```bash
git clone https://github.com/hcne0/savings-365-android-app.git
cd savings-365-android-app
./gradlew assembleDebug
```

On Windows, use `gradlew.bat` instead:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

To run tests:

```bash
./gradlew testDebugUnitTest
```

## Project Structure

```text
app/src/main/java/com/vault365/app/
├── data/       # Room database, preferences, repositories, and backups
├── domain/     # Challenge rules, models, and statistics
├── ui/         # Compose screens, components, themes, and app state
└── MainActivity.kt
```

## Data and Backups

Vault365 stores progress locally on the device using Room and DataStore. Use the **Stats** screen to export a JSON backup or import one from local storage. Backups include savings mode, theme mode, and completed tile timestamps.
