# Lucher

Lucher is a minimalist Android launcher built with Kotlin and Jetpack Compose. Its home screen combines essential system information, pinned applications, Android widgets, and a compact productivity dashboard for tasks, habits, and notes.

The app is designed to keep the home screen focused and customizable while remaining fully usable as a replacement Android launcher.

## Features

- **Minimal home screen**
  - Live clock and date
  - Battery level and charging state
  - Optional daily screen-time summary
  - AMOLED-friendly dark theme
  - Custom wallpaper support

- **Application launcher**
  - Alphabetical app drawer
  - Pin or unpin applications on the home screen
  - Rename applications locally
  - Hide applications from the drawer
  - Open application details or uninstall applications

- **Focused app launching**
  - Assign apps to left and right swipe gestures
  - Enter a random four-digit launch gate before opening swipe-assigned apps

- **Android widgets**
  - Add widgets through the Android widget picker
  - Browse available system widgets
  - Move, resize, and remove hosted widgets
  - Automatically remove widgets that are no longer available

- **Productivity tools**
  - Create and complete to-do items
  - Create habits and track daily streaks
  - Create, edit, and delete local notes

## Technology Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose and Material 3
- **Architecture:** ViewModel, repositories, and Flow-based state
- **Local storage:** Room and DataStore Preferences
- **Build system:** Gradle Kotlin DSL
- **Android APIs:** AppWidgetHost, UsageStatsManager, WallpaperManager

## Project Structure

```text
app/src/main/java/com/lucher/launcher/
├── data/
│   ├── local/          # Room database, entities, and DAOs
│   ├── preferences/    # Launcher and widget preferences
│   └── repository/     # App, productivity, and system-status repositories
├── ui/
│   ├── components/     # Reusable Compose dialogs and sheets
│   ├── screens/        # Home and app-drawer screens
│   └── theme/          # App color theme
├── widget/             # Android AppWidget host integration
├── LucherApplication.kt
└── MainActivity.kt
```

## Requirements

- Android SDK 29 or newer
- Android Studio with a JDK 17-compatible toolchain
- Android SDK Platform 37 for the configured build
- A physical device or emulator capable of running Android 10+

## Building and Running

Clone the repository and open the project root in Android Studio.

On Linux or macOS:

```bash
./gradlew assembleDebug
```

On Windows:

```powershell
.\gradlew.bat assembleDebug
```

Install the generated debug APK:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Alternatively, open the project in Android Studio and use **Run > Run 'app'**.

## Installing as the Home Launcher

After launching Lucher for the first time:

1. Open the Android launcher or default-app settings.
2. Choose Lucher as the default Home app.
3. Confirm the system prompt.

The app also exposes an **Open Default Launcher Settings** action in its settings sheet.

## Permissions

Lucher requests or uses the following Android capabilities:

- **Query all packages:** Lists launchable applications and detects system applications.
- **Usage access:** Calculates the current day's screen time.
- **Set wallpaper:** Applies an image selected by the user.
- **Delete packages:** Opens the system uninstall flow for non-system applications.
- **App widget binding:** Adds Android widgets selected from the widget picker.

The usage-access permission is optional. If it is not granted, the screen-time value remains unavailable. Android 10+ usage access must be enabled manually under system settings.

## Data Storage

- Todos, habits, notes, and app customizations are stored in a Room database named `lucher_launcher.db`.
- Pinned applications, swipe destinations, hosted widgets, and wallpaper state are stored with DataStore Preferences.
- The custom wallpaper is copied locally to the app's private files directory.
- No account or remote synchronization service is required.

## Configuration

The application module is configured in [`app/build.gradle.kts`](/home/catman/Projects/lucher_app/app/build.gradle.kts).

Key values:

| Setting | Value |
| --- | --- |
| Application ID | `com.lucher.launcher` |
| Minimum SDK | 29 |
| Target SDK | 35 |
| Compile SDK | 37 |
| Java/Kotlin target | 17 |
| Version | 1.0.0 |

Dependency and plugin versions are centralized in [`gradle/libs.versions.toml`](/home/catman/Projects/lucher_app/gradle/libs.versions.toml).

## Testing and Verification

The project currently does not include a dedicated test source set. To verify a build:

```bash
./gradlew test
./gradlew lint
```

The lint configuration aborts on lint errors while allowing warnings unless they are promoted by other build settings.
