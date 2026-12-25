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

## D-013 Seven festivals added (23 December 2026)

The prototype listed 21 festivals and left out some that every Panchang carries. Guru Purnima, Nag Panchami, Raksha Bandhan, Janmashtami, Hartalika Teej, Ganesh Chaturthi and Anant Chaturdashi were added to the prototype and to the engine, and the dates in `fixtures/reference/observances.json` for 2024 to 2031 were generated with `run_reference.js`. They were compared by eye with published lists for India: all agree for 2027 except Janmashtami (D-014), and the ones on the 2028 list agree. No published date is used as an expected value in a test.

`udaya3` is a new rule: the day whose sunrise has the tithi, if the tithi lasts three muhurtas (a fifth of the day) after it, otherwise the day before. It gives Raksha Bandhan on 9 August 2025 and 30 August 2023, which a plain sunrise or Aparahna rule does not. Bhadra on the day itself is not modelled.

Holi (the day of colours) is still not listed, because it follows Holika Dahan and waits for D-003.

## D-014 Dates where traditions differ in 2027 (open, for Shashwata Baliga)

Compared with a published 2027 list for India, three of the app's dates are one day earlier. Each follows the rule written in `festivals.md`. No rule was changed.

| Observance | App | Published | Why |
|---|---|---|---|
| Janmashtami | 24 August | 25 August | Ashtami is present only at the first midnight; the second day has Ashtami at sunrise and Rohini at midnight, which some traditions prefer |
| Sharad Purnima | 14 October | 15 October | the full moon tithi is present at the first midnight; the list uses the second evening |
| Kartik Purnima | 13 November | 14 November | the full moon tithi is present in the first evening; the list uses the second sunrise |

Since 25 December 2026 the page of each of these days names the other day and the reason (the tithi at that sunrise). Holika Dahan does the same when Bhadra covers the whole of Pradosh, which also covers D-003. Which day leads is still open. The sentence says which part belongs to which day (the lamps of Kartik Purnima and its bath, the Smarta and the Vaishnava Janmashtami). For Holika Dahan it depends on when Bhadra ends: before the middle of the night the fire is lit the same night after it (2024, 2025, 2031); later than that panchangs differ (2026, 2027), and then the page of Holi says so as well.

## D-015 Festivals that dropped out of a year (fixed 23 December 2026)

When a tithi never met the window its rule asks for, the prototype and the engine gave no date at all, and the festival was missing from that year without a word: Karwa Chauth 2025, Dhanteras and Govardhan Puja 2029, Naraka Chaturdashi 2030, Maha Shivaratri 2031 (Indore), and Sankashti Chaturthi in five of 57 months, the next of them February 2027. The date is now the day whose sunrise has the tithi (or, if no sunrise has it, the day with most of it in daylight), which is the rule already used for `sunrise`. Checked against published dates where one was found: Karwa Chauth on 10 October 2025 and Dhanteras on 4 November 2029, both as the engine now gives them. Pitru Paksha and the shraddha anniversary keep "no clear day" (D-008), because that choice is hers.

(Vijaya Ekadashi, 3 or 4 March, was a fourth line here until D-016.)

## D-016 Ekadashi: two days when the traditions differ (24 December 2026)

Until now the app took the first sunrise with the Ekadashi tithi. Published panchangs do otherwise in three cases a year or so: when two sunrises have Ekadashi they take the second; when Dwadashi is lost they take the day before. Both are now done, in the prototype and in the engine, and the Vaishnava day (never a day with Dashami at dawn; the second day when Dwadashi meets the next two sunrises) is shown beside the first whenever it is another day. All 74 Ekadashis of 2025, 2026 and 2027 were compared for New Delhi with a published list that gives both days: every one agrees, for both.

`fixtures/reference/observances.json` was generated again with `run_reference.js`. No date was typed by hand.

## D-017 More observances, and a change for Akshaya Tritiya and Pradosh (24 December 2026)

Main festivals added: Holi (the day after Holika Dahan, so it still waits for D-003), Rang Panchami, Buddha Purnima. Fourteen smaller ones, shown under "more" and not in the main list: Sheetala Ashtami, Gangaur, Parashurama Jayanti, Vat Savitri, Rath Yatra, Hariyali Teej, Kajari Teej, Rishi Panchami, Radha Ashtami, Ahoi Ashtami, Tulsi Vivah, Kaal Bhairav Jayanti, Dattatreya Jayanti, Ratha Saptami; every month Vinayaka Chaturthi and Durga Ashtami; the Mondays of Shravana. The 2027 dates were compared by eye with a published list. Known to differ by a day: Rishi Panchami (4 or 5 September). Whether Indore keeps Sheetala **Saptami**, Vat Savitri on the **new** moon and Tulsi Vivah on **Dwadashi** is asked of the astrologer.

Akshaya Tritiya now uses `udaya3` (the tithi at sunrise and for three muhurtas after). Pradosh uses the evening of the thirteenth.

## D-018 Two tables of Guna Milan corrected (24 December 2026)

Varna ranked Kshatriya signs below Vaishya ones; the order is now Brahmin, Kshatriya, Vaishya, Shudra. In the Yoni table the pair Sheep and Monkey, sworn enemies, scored more than zero. Both came from the prototype. The rest of the tables still wait for a printed source.

## D-019 Eclipses seen partly from a place (24 December 2026)

An eclipse was called visible when the Sun or Moon was up at its greatest phase. The Moon can rise already eclipsed, as it did at Indore on 3 March 2026 (seen from 18:33 to 18:47). The app now says so and gives the times seen. Moonrise and moonset are the upper edge at the horizon with refraction, as published almanacs give them; the older texts' rising of the middle of the disc is about two minutes later.

## D-020 Lal Kitab houses, the East Indian chart and the end of the Ekadashi fast (24 December 2026)

Found in the second review. Lal Kitab took the sign number as the house; the tradition keeps the house from the lagna. The East Indian style drew houses in a ring; it now draws the Bengal and Odisha chart. On an Ekadashi whose Dwadashi is lost (next on 18 January 2027) the page pointed to the next sunrise, when Ekadashi still runs; it now gives the time of parana.
