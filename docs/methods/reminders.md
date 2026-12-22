# Reminders

Reminders are planned by pure functions in `apps/shared` and delivered by each platform.

- **Observances:** for every festival or monthly vrata in the next days (`Almanac.observances`), a reminder at the chosen hour (default 07:00 local) on the morning of its date at the chosen place.
- **People (tithi birthdays and shraddha):** `TithiAnniversaries.find` gives the civil date in the coming year on which the same tithi of the same lunar month falls (method: `tithi-anniversary.md`). A reminder is planned on the morning before and on the morning itself, both at the chosen hour. A birthday uses the sunrise rule; a death anniversary uses the aparahna rule, as for shraddha.
- **Once only:** each reminder has a stable key (`obs/<id>/<date>`, `person/<id>/<date>/eve|day`). The desktop `ReminderRunner` records every key it has shown, so a restart does not show it again; Android replaces the alarm with the same key instead of adding a second, and cancels alarms whose reminder no longer applies.
- **Late is not lost, but not stale:** a reminder due while the computer was asleep is shown if it is no more than 6 hours late; older ones are dropped.
- **Where it runs:** desktop: the system tray's own notification (Compose `Tray.sendNotification`), checked every minute. Android: `AlarmManager` with inexact alarms that may run while the phone sleeps, so a reminder can be some minutes late and no exact-alarm permission is needed. The next 15 days are planned at a time, and planned again every day, after a restart, after an update, and when the clock or time zone changes.
- **Off until asked:** reminders for festivals and vratas start switched off; each saved person has a switch of their own.
- Nothing is sent to a server. Names and dates stay in the app's own settings file.

Tests: `RemindersTest`, `ReminderRunnerTest` (apps/shared), `InstrumentedTests` (apps/android, on emulators in CI).
