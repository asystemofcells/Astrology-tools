# Android app (free)

**Status: written, not built.** The Android SDK is not available where this repository was assembled, so nothing in this folder has been compiled or run. See `STATUS.md`, Phase 6.

What is here: Gradle files (AGP 8.5, Kotlin 2.0.21, Compose), a manifest **without the INTERNET permission**, the notification scheduler (`Notifications.kt`, `AlarmManager` + boot receiver), `MainActivity.kt` with the screens, and instrumented tests (`app/src/androidTest`) for notifications, date calculations, the permission check and the WhatsApp message.

What is real and tested: everything the screens call. `apps/shared` (Almanac, Reminders and ReminderRunner, Checklists, People, Search, BirthStar, Whatsapp, Licensing) has JVM tests that run in the main build (`./gradlew :apps:shared:test`).

To build: install the Android SDK, then in this folder `./gradlew :app:assembleDebug` and `./gradlew :app:connectedDebugAndroidTest` on an emulator. Expect a first round of compile fixes: the sources were written without a compiler for this target.

Known next step: the desktop screens (`apps/ui`) use Compose for Desktop and cannot be reused on Android. Turning `apps/ui` into a Compose Multiplatform module with an Android target removes the duplicate screen code in `MainActivity.kt`.
