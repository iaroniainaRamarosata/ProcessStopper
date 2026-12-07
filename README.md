# ProcessStopper (Android)

An Android utility app written in Kotlin + Material 3 to detect active/installed apps and stop their processes.

## How Stopping Works on Modern Android
Because Android restricts silent `force-stop` to system-signed apps, **ProcessStopper** supports three methods:

1. **Accessibility Force-Stop (No Root — Recommended)**:
   Opens the target app's system **App Info** screen and automatically clicks **Force stop** -> **OK** via `AppKillerAccessibilityService`.
2. **Background Process Kill (`ActivityManager.killBackgroundProcesses`)**:
   Immediately asks Android to terminate background/cached processes for the package using `KILL_BACKGROUND_PROCESSES` (does not stop active foreground services).
3. **Root (`su -c am force-stop <package>`)**:
   If your device is rooted and you enable the **Use Root** switch, ProcessStopper runs `am force-stop` silently in the background.

## Setup
1. Open the `ProcessStopper` folder in **Android Studio** (Jellyfish / Koala or newer).
2. Let Gradle sync and build the APK (`Run` or `Build > Build APK(s)`).
3. On your device:
   - Grant **Usage Access** (to see recently active apps).
   - Enable **ProcessStopper Accessibility Service** (for automated Force Stop without root).
