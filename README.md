# ASCEND Lite

**Create. Conquer. Ascend.**

ASCEND Lite is an Android fitness-tracking app that turns workout goals into customizable quests. Set a target, choose when it repeats, complete your workout, and build a record of your progress through experience points, levels, ranks, and streaks. It is the lightweight companion to the planned ASCEND project.

## Contents

- [Features](#features)
- [How it works](#how-it-works)
- [Requirements](#requirements)
- [Get the source](#get-the-source)
- [Build and run](#build-and-run)
- [Project structure](#project-structure)
- [Data and permissions](#data-and-permissions)
- [Dependencies](#dependencies)
- [Contributing](#contributing)
- [License](#license)

## Features

- **Custom workout quests:** Create activities with rep and set goals, a difficulty, a duration, and a scheduled date.
- **Flexible schedules:** Set a quest to happen once, daily, or on selected days of the week.
- **Guided workout sessions:** Track progress toward a quest and use its workout timer controls.
- **Progression:** Earn XP and advance your level and rank as you complete quests.
- **Streaks:** Track consecutive days of completed daily quests and review past daily results in a calendar.
- **Analytics:** Review XP and rep trends, consistency, completed quests, and other workout statistics.
- **Exercise glossary:** Search quick descriptions of common exercises, including push-ups, squats, planks, and lunges.
- **Personal settings:** Update your profile and adjust notification and music settings.

## How it works

1. Create a quest and enter its workout goal, difficulty, duration, and schedule.
2. Open the quest when you are ready to exercise, then track the session and complete its goal.
3. Completing quests contributes to your XP, level, rank, streak, and analytics.
4. Review your history and trends from the analytics and streak-calendar screens.

Recurring quests are refreshed according to their schedule. Scheduled refreshes and notifications can depend on Android's alarm and notification permissions and device settings.

## Requirements

- Android Studio with support for Android Gradle Plugin **9.1.1**
- JDK **21** for the Gradle build
- Android SDK Platform **36**
- An Android device or emulator running Android **7.0 (API 24)** or later

The app is configured with `minSdk 24`, `targetSdk 35`, and Java 11 source compatibility. Gradle uses the included wrapper, configured for Gradle 9.3.1.

## Get the source

Clone the repository:

```bash
git clone https://github.com/benedictyongyc-rgb/ASCEND-Lite.git
cd ASCEND-Lite
```

You can also use GitHub's **Code → Download ZIP** option and extract the archive.

## Build and run

### Android Studio

1. Open Android Studio and choose **Open**.
2. Select the cloned `ASCEND-Lite` project folder.
3. Allow Gradle to sync. If prompted, install Android SDK Platform 36 and accept the required SDK licenses.
4. Start an API 24+ emulator or connect an Android device with USB debugging enabled.
5. Select the `app` run configuration and click **Run**.

### Command line

From the project root, build a debug APK:

**Windows PowerShell**

```powershell
.\gradlew.bat assembleDebug
```

**macOS / Linux**

```bash
./gradlew assembleDebug
```

To install and launch on a connected device or running emulator, use `installDebug` instead:

```powershell
.\gradlew.bat installDebug
```

```bash
./gradlew installDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project structure

```text
.
├── app/
│   ├── src/main/java/com/example/ascendlite/   # Java activities, fragments, and data classes
│   ├── src/main/res/                           # Layouts, strings, themes, and media
│   └── build.gradle.kts                        # Android app configuration and dependencies
├── gradle/
│   ├── libs.versions.toml                      # Dependency version catalog
│   └── wrapper/                                # Gradle wrapper configuration
├── build.gradle.kts
└── settings.gradle.kts
```

The app uses a single Android application module. Its profile, quests, and performance records are managed with Android's SQLite APIs.

## Data and permissions

The project stores profile, quest, and performance data in a local SQLite database. The repository does not document an account or cloud-sync service.

ASCEND Lite may request notification permission and uses Android alarm scheduling for recurring quest refreshes. Allow the relevant permissions in Android settings if you want scheduled notifications and refreshes to work as intended. Availability can vary with Android version and device power-management settings.

ASCEND Lite is a personal fitness tracker, not a medical or diagnostic application.

## Dependencies

The Android app is written in Java and uses Android Views with XML layouts. Key libraries include:

- AndroidX AppCompat and Activity
- Material Components and ConstraintLayout
- Glide for image loading
- MPAndroidChart for analytics charts

Gradle downloads dependencies during the first sync or build, so an internet connection is required initially.

## Contributing

Bug reports and feature ideas are welcome through the repository's [Issues](https://github.com/benedictyongyc-rgb/ASCEND-Lite/issues). For code contributions, open a pull request with a clear description of the change and any relevant testing.

## License

No license file is currently included in this repository. Please contact the repository owner before reusing or redistributing the project.
