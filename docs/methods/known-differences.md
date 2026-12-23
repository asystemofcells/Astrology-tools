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

Run `gradle :engine:jvmTest`. Everything is inside tolerance. The engine reproduces the prototype to 6e-5 arcminute for every body.

### D-006 True Chitrapaksha ayanamsa fit (21 arcseconds)

The polynomial fit to Swiss Ephemeris `SIDM_TRUE_CITRA` leaves up to 21 arcseconds over 1800 to 2200 (0.35 arcminute, inside the 1 arcminute tolerance). Higher degrees do not help, so the value is not polynomial: it follows the star's actual motion. Lahiri, Raman and Krishnamurti fit to under 0.001 arcsecond. Stage 2 can compute Spica directly.

### D-007 True node is 0.89 arcminute from Swiss

The true node is the osculating node of the Moon's orbit from the engine's own Moon position and velocity. It is within 1 arcminute but close to the limit, because the osculating node amplifies small errors in the Moon's latitude. Mean node is exact (0.005 arcminute).

### D-008 Pitru Paksha: tithis that never touch Aparahna

For Houston 2024 (tithi 2) and Houston 2028 (Amavasya) no civil day overlaps the Aparahna window with the tithi, so the prototype and the Kotlin port both give no date. The engine returns `date = null`. Apps must show "no clear day, check with your priest" and not guess. Needs her decision on a fallback rule (candidates: the day whose sunrise has the tithi; the previous day).

### D-009 New moon instants

The Kotlin engine finds new moons on the same apparent elongation that defines the tithi. The prototype used a phase search on astrometric longitudes. They differ by up to 0.74 minute. The Kotlin choice keeps the month start equal to the end of the previous Amavasya tithi.

### D-010 Lagna and cusps 0.41 to 0.49 arcminute

Systematic, caused by a different nutation and obliquity model in the sidereal-time step than Swiss Ephemeris uses. Inside tolerance. Placidus differs by up to 0.49 arcminute.

## D-011 Phase 3 items with no reference values

Shadbala, Bhava bala, Vimshopaka, yogas, matching tables, Lal Kitab, Choghadiya and Panchaka have **no expected values** from another program in this repository, because no fixture generator exists for them (pyswisseph has no such features) and the brief forbids inventing expectations. They are tested for internal consistency only, and every item is on `jhora-checklist.md`. This is a gap, not a difference: it is closed only by the hand checks.

## D-012 Names of the two Ekadashis of an Adhik month (fixed 23 December 2026)

The prototype named the Ekadashis of an extra month after the month it doubles, so 2026 showed Nirjala twice (27 May and 25 June for Indore) and Yogini twice. In an Adhik month they are Padmini (Shukla) and Parama (Krishna), whichever month is doubled; Drik Panchang lists Padmini on 27 May 2026 and Parama on 11 June 2026. Corrected in the prototype (`reference/src/festivals.js`) and in the engine, and `fixtures/reference/observances.json` was generated again with `run_reference.js`: only those two names changed, no date did. Anyone who keeps the Nirjala fast would otherwise have been given a second, wrong day.
