# Dashas: Vimshottari to five levels, Yogini, Ashtottari

**What it does.** Nested planetary periods from the Moon's nakshatra at birth. `Dashas.kt`; the maha-dasha level of Vimshottari is also in `Vimshottari.kt` (phase 2, see `vimshottari.md`).

**Vimshottari.** 120-year cycle, order Ketu 7, Venus 20, Sun 6, Moon 10, Mars 7, Rahu 18, Jupiter 16, Saturn 19, Mercury 17. Start lord from the Moon's nakshatra; the balance is the unexpired fraction of that nakshatra. Sub-periods at each level are proportional: sub-length = parent length × (lord's years / 120), starting with the parent's own lord. Levels: maha, antar, pratyantar, sookshma, prana. Year length: 365.2425 days (the Gregorian mean year; a constant, `YEAR_DAYS`). Other programs offer 360 and 365.25 as options, 365.25 moves dates by less than a day over a lifetime. A 360-day year (savana) is a different convention: it brings each date about five days a year earlier, more than a year by the age of eighty. It is not offered as a setting yet; see the questions for the astrologer.

**Yogini.** 36-year cycle: Mangala 1, Pingala 2, Dhanya 3, Bhramari 4, Bhadrika 5, Ulka 6, Siddha 7, Sankata 8. Start index = (nakshatra number + 3) mod 8, counting Ashwini as 1.

**Ashtottari.** 108-year cycle: Sun 6, Moon 15, Mars 8, Mercury 17, Saturn 10, Jupiter 19, Rahu 12, Venus 21. Nakshatras are grouped 4,3,3,4,3,3,3,4 from Ardra; Abhijit is not used. Applicable by the traditional rule that Rahu is not in the lagna and is in a kendra or trikona from the lagna lord (`ashtottariApplicable`); the app shows it but does not hide other systems.

**Test.** `DerivedFixtureTest`: maha and antar flattened for all three systems on 10 charts, plus 12 deterministic five-level probes per chart, match the independent Python encoding. Ashtottari's nakshatra allocation is the least-settled item in the tradition; see the checklist.

**Plain-language string.** "A dasha is a long period named for a planet. Each is divided into smaller periods named for planets in the same order, down to a few days."
