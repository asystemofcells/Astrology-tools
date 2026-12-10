# Known differences

Every difference between an implementation and the fixtures that is outside, or close to, tolerance, with its cause. Nothing here is hidden by a loosened tolerance.

## Prototype engine (reference/) against Swiss Ephemeris fixtures

Run `npm run fixtures:compare`. Result at Phase 1: all items within tolerance, with the following recorded.

### D-001 Slow-planet sign changes near a station (11 events)

The prototype is outside the stated time tolerance for 6 Saturn and 5 Jupiter sign changes, all in the pairs where a planet crosses a sign line, turns retrograde and crosses back. At those instants the planet moves 0.008 to 0.046 degrees a day, so the time difference is large while the position difference is small. In every case the implied position error is 0.15 to 0.31 arcminute, inside the 1 arcminute longitude tolerance. Cause: truncated VSOP87 series in astronomy-engine versus the Moshier ephemeris (arcsecond level). Worst cases: Saturn 7.4 hours (2041-01-27, 2041-02-06), Jupiter 2.7 hours (1935-02-23).

The headline figures in PLAN section 8 (Saturn within 2.2 hours, Jupiter within 1.1 hours) hold for the date ranges they were measured on and for events not near a station. Across 1900 to 2100 the maxima are 7.4 and 2.7 hours. PLAN section 8 should be updated by Madhav.

Maximum and mean over all events: Saturn 7.4 / 0.95 hours, Jupiter 2.7 / 0.55 hours, Rahu 0.04 / 0.02 hours.

### D-002 Moon longitude is close to the limit

Largest Moon difference is 0.99 arcminute against a 1 arcminute tolerance; mean 0.23. The Moon is the body that matters most for Panchang and dashas. If the Kotlin port is less accurate than the JavaScript it is ported from, it will fail here. This is the main reason for the stage 2 move to JPL files.

### D-003 Holika Dahan 2026 (suspected, not yet checked)

The prototype gives 2 March 2026 (Indore). Printed Panchangs commonly place Holika Dahan on 3 March 2026, because the Purnima evening on 2 March falls under Bhadra (Vishti karana), which the Holika rule avoids. The prototype's `pradosh` rule does not model Bhadra. Needs a hand check against Drik Panchang by a person. Do not change the rule until that is done.

### D-004 Not in the prototype

The prototype has no lagna, house cusps, true node, or divisional charts. Those are tested against Swiss fixtures only from the Kotlin engine (phase 2 onward).

### D-005 Fixed time zone offsets

The prototype takes a fixed offset per place, so Houston observances need the daylight offset passed by the caller (the Pitru Paksha fixtures use CDT, -300). The Kotlin engine resolves offsets from the IANA database, so for places with daylight time the result is expected to equal the prototype only when the offset the caller passed matches.

## Kotlin engine against fixtures

See `STATUS.md` and the test reports under `engine/build/reports` (not committed). Differences are added here as they appear.
