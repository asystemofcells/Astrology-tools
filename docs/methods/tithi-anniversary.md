# Tithi anniversary finder

**What it does.** Given a past event (a birth or a death) with date, time and place, it finds the civil date in another year on which the same tithi of the same lunar month falls. `TithiAnniversary.kt`.

**Rules.**
1. The event's instant is resolved from the local wall time (a time that did not exist, or happened twice, is reported: `time.md`).
2. Tithi = floor(elongation of the Moon from the Sun / 12°) + 1, counted 1 to 30 through the lunar month. Lunar month = the amanta month containing the instant (`panchang.md`).
3. In the target year the same amanta month is found, the tithi's time window inside it is found by solving for the elongation, and a civil day is chosen by the same day-picking rule used for festivals: `sunrise` (the tithi prevails at sunrise: the usual rule for a birthday) or `aparahna` (the most overlap with the afternoon: the usual rule for shraddha). See `festivals.md`.
4. Up to two dates can come back for one year, because a lunar month can start in one civil year and end in the next; both are shown.

**Adhik months.** If the original event fell in an Adhik month, the anniversary is sought in the ordinary month of the same name. Schools differ; the result says that the original month was Adhik.

**Test.** `TithiAnniversaryTest`: for Indore and Houston, years 2024 to 2027, every Pitru Paksha day found by the festival engine (itself checked against Drik Panchang, 160 of 160) is turned into a "death" in the afternoon of that day; the finder, asked for the next year with the shraddha rule, must return the Pitru Paksha day of the next year for the same tithi. 118 comparisons agree. The comparisons skipped (the afternoon of that day fell in the next tithi, so the "death" is a different tithi) are skipped, not loosened. This checks consistency with the festival engine, not an independent source for birthdays.

**Plain-language string.** "The same tithi of the same lunar month falls on a different calendar date each year. This finds this year's date. Families differ on the details, so check with your priest."
