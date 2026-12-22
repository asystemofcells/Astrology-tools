# Tolerances

Status: fixed before the first comparison run (Phase 1, December 2026). Changing a value here needs a dated note in `docs/decisions/` and a reason other than "the test failed".

Expected values come from Swiss Ephemeris (Moshier mode, no data files; planets about 1 arcsecond, Moon about 3 arcseconds), used only by the scripts in `tools/fixtures/`. See `fixtures/README.md` for how the fixtures are made.

| Quantity | Tolerance | Notes |
|---|---|---|
| Sidereal longitude, any body (Lahiri) | 1 arcminute | Launch ephemeris is astronomy-engine, about 1 arcminute by design |
| Ayanamsa (Lahiri) | 1 arcminute | The prototype uses a fitted polynomial; the Kotlin engine must do no worse |
| Lagna and house cusps | 1 arcminute | Ascendant moves about 15 arcminutes per minute of time; time-sensitive tests use the exact UTC instant in the fixture |
| Sunrise, sunset | 1 minute | Upper limb, standard refraction (34 arcminutes), sea level, as Drik Panchang does |
| Tithi, nakshatra, yoga, karana end times | 2 minutes | |
| Limb index at sunrise | exact, except when a boundary lies within the end-time tolerance of sunrise | Then either neighbour is accepted |
| Saturn sign change | 3 hours | |
| Jupiter sign change | 2 hours | |
| Rahu (mean node) sign change | 10 minutes | Not given in the brief; set before measuring. Mean node moves 0.053 degrees a day |
| Retrograde flag | exact, except when the planet's speed is below 0.01 degrees a day | Within a day of a station the flag is not a meaningful test |

## How the slow-planet time tolerances are applied

A sign change near a station of Saturn or Jupiter can be crossed twice within weeks. There the planet moves 0.01 to 0.05 degrees a day, so a position error of a few arcseconds becomes several hours of time error. The time tolerances above are therefore kept as written, and an event outside them is listed as a known difference only if the implied position error (time difference times speed) is inside the 1 arcminute longitude tolerance. Anything else fails. See `known-differences.md` for the list.

## Boundary charts

Fixture charts in the categories `sign-boundary`, `nakshatra-boundary` and `tithi-boundary` sit within 60 seconds of a boundary. A moon-sign boundary 60 seconds away is 0.55 arcminute from the line, close to the 1 arcminute longitude tolerance. Tests of those charts compare longitudes, and compare the discrete result (sign, nakshatra, tithi) only when the distance to the boundary exceeds the longitude tolerance. Otherwise either neighbour passes.

## Time zones

Fixture charts carry the UTC instant (authoritative) and the local wall time with its offset. A gap (nonexistent local time) uses the offset before the transition; an overlap uses the first occurrence. The fixture records which one occurred in `local_status`. The engine must resolve the same offset from the IANA database; it must also expose the status so apps can warn the user.
