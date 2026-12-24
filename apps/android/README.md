# Android apps

Two apps in one build: `app` (Panchang, free) and `workbench` (Jyotish Workbench, `app.shashwata.workbench`, no permission at all). `common` holds what both need from the phone: files, sharing, printing, WhatsApp.

Application ID `app.shashwata.panchang.free`, Android 8.0 (API 26) and later, target API 36. No internet permission; CI fails if one appears.

A separate Gradle build, so that the desktop and engine builds need no Android SDK. It compiles three things from the rest of the repository:

- `engine/` and `apps/shared/`: the calculations, content, reminders and storage logic, tested on the JVM by the main build.
- `apps/ui/src/commonMain`: the screens. They are plain Compose, so the desktop apps and this app use the same files. The phone's shell (five tabs, first screen, settings) is `Mobile.kt` there, driven by `MobileAppTest` without a phone.
- `apps/ui/src/fonts`: the two Latin fonts. `apps/ui/src/fonts-indic` holds the Indian ones for the other systems; Android has its own.

What is only here: `DayWidget.kt` (the two widgets), `MainActivity.kt` (system bars, Back, clock format, permission, opening WhatsApp) and `Notifications.kt` (inexact alarms sixty days ahead, planned again every night, on restart, on update and when the clock changes).

```
cd apps/android
../../gradlew :app:assembleDebug
../../gradlew :app:lintRelease :app:bundleRelease
../../gradlew :app:connectedDebugAndroidTest      # with a device or emulator
../../scripts/ci-emulator.sh 36                   # what CI does: tests, then the shrunk release build from a fresh install
```

Signing for Play: `.github/workflows/signed-release.yml` and `docs/release.md`.
