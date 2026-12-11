# Time, time zones and local time

Status: phase 2. Code: `AstroTime.kt`, `Place.kt`.

- **Instant**: `AstroTime.ut`, days since J2000 UT. Conversions to and from epoch milliseconds and Julian Day. Julian Day (UT) = `ut + 2451545.0`.
- **Delta T**: Espenak and Meeus (NASA eclipse site) polynomials. Used for TT only; sidereal time and Earth rotation use UT.
- **Calendar**: proleptic Gregorian, `Civil` (days-from-civil algorithm, no platform dependency). Weekday 0 = Sunday.
- **Time zones**: IANA zone ids through kotlinx-datetime, which uses the platform tz database (JVM and Android). Historical Indian offsets come from tzdata: for example Kolkata is +05:21:10 (Madras time) before 1906, +06:30 during war time 1942 to 1945, and +05:30 otherwise.
- **Local wall time to instant** (`LocalTime.resolve`): a gap (the clock jumps over the time) uses the offset in force before the transition; an overlap (the clock repeats) uses the first occurrence. The result carries `LocalTimeStatus` (Normal, Gap, Ambiguous) so apps can warn: "This clock time did not exist (or happened twice) on that date." The same convention is in `fixtures/charts.json`, field `local_status`, and tested in `LocalTimeTest`.

Alternative conventions: some software moves a gap time forward by the gap length, or asks the user. We choose the pre-transition offset because it is what the fixtures use and because the wall time typed by the user is then interpreted as the clock the user remembers.
