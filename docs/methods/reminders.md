# Reminders

Reminders are planned by pure functions in `apps/shared` (`Reminders.plan`) and delivered by each system.

- **What:** four switches (festivals, Ekadashi, other vratas, Sankranti and eclipses and Pitru Paksha) and a bell on each observance's own page. The bell counts more than the switch, so a small observance can be asked for alone and a festival can be left out.
- **When:** the evening before at 19:00, the morning at a chosen hour (05:00 to 09:00), or both. The text says until when the tithi lasts.
- **People:** `FamilyDates` gives the days on which the same tithi of the same lunar month falls at the family's present place (`tithi-anniversary.md`), and for a shraddha also its day in Pitru Paksha. A reminder comes the day before and on the day, at the chosen hour. A birthday uses the sunrise rule; a death anniversary the aparahna rule.
- **Once only:** each reminder has a stable key (`obs/<id>/<date>/eve|day`, `person/<id>/<date>/eve|day`), kept for ten days after it was shown.
- **Late is not lost, but not stale:** one that fell while the device was off or asleep is shown if it is no more than six hours late; older ones are dropped.
- **Where it runs.** Desktop: the notification area, while the app runs in the tray. Android: `AlarmManager` with inexact alarms, so it can be some minutes late and needs no special permission; sixty days are planned at a time and again every day, after a restart, an update, a change of clock or zone. iPhone and iPad: the system's own scheduled notifications, the next 60 (it keeps at most 64), planned again whenever the app is opened. Ubuntu Touch lets no app set an alarm without its own push service, so there the app says that reminders are not available and offers the calendar instead.
- **Off until asked.** The system's permission is asked for only when a switch or a person's reminder is turned on.
- Nothing is sent to a server.

Tests: `RemindersTest`, `ReminderRunnerTest`, `FamilyDatesTest` (apps/shared), `InstrumentedTests` (apps/android, on emulators in CI).
