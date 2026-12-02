# Spoiler Shield

Cinematic spoiler-blocking app for Android (Kotlin, Jetpack Compose, Material 3, DataStore, AccessibilityService, NotificationListenerService). Min SDK 26, target/compile SDK 35.

## Build the APK

1. Install Android Studio (Ladybug or newer) with the Android SDK 35 and JDK 17.
2. Open this folder (`SpoilerShield`) as a project and let Gradle sync.
   The wrapper JAR is not included; Android Studio uses its bundled Gradle, or run `gradle wrapper` once.
3. Build: `./gradlew assembleRelease`
   Output: `app/build/outputs/apk/release/app-release.apk`
   (release is signed with the debug key so it can be sideloaded; use your own keystore for Play.)
4. Unit tests: `./gradlew testDebugUnitTest`
5. Install: `adb install app/build/outputs/apk/release/app-release.apk`

## Enable protection on the device

Open the app, follow the permission setup:
- Accessibility Service (scans text in the apps you select, masks matches)
- Notification Access (filters/hides spoiler notifications)
- Display over other apps (draws the shield overlay)

On a Samsung Galaxy A23 you may also need to allow restricted settings for sideloaded apps:
Settings > Apps > Spoiler Shield > ⋮ > Allow restricted settings.

## Privacy

All matching runs on-device. There is no backend, account, ads or analytics. History stores only app, profile, matched keyword and time, never post content.

## Status

Source was written without access to the Android SDK, so it has not been compiled or run on a device or emulator. Expect to fix small compile errors on first sync.
