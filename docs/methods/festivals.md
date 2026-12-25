# Festivals, vratas, Sankranti, Pitru Paksha

Status: phase 2. Code: `Festivals.kt`, `Panchang.lunarMonth`. Port of `reference/src/festivals.js`.

## Lunar month and Adhik

Amanta months run new moon to new moon. The month is named after the sidereal sign the Sun is in at the start, plus one. A lunation whose start and end fall in the same solar sign contains no Sankranti and is Adhik; it takes the name of the following month. Example (fixtures): Adhik Shravana 2023, Adhik Jyeshtha 2026.

New moons are found where the Moon minus Sun longitude, on the same apparent positions used for tithi, crosses 0. The prototype used a phase search on astrometric longitudes; the two differ by at most 0.74 minute (see known-differences D-009).

## Choosing the civil day

Every observance has a tithi (month, paksha, number) and a rule that picks the civil day when the tithi spans two:

- `sunrise`: the day whose sunrise falls in the tithi (if none, the day with most daytime overlap)
- `udaya3`: the day whose sunrise falls in the tithi, if the tithi lasts three muhurtas (a fifth of the day) after it; otherwise the day before
- `purvahna`, `madhyahna`, `aparahna`: the day with the longest overlap with the first, middle or fourth fifth of the day (earliest wins ties)
- `pradosh`: 144 minutes from sunset; `nishita`: 48 minutes around the middle of the night; `arunodaya`: 96 minutes before sunrise
- `ekadashi`: the day whose sunrise has the tithi; the second of two such days; the day before when Dwadashi would be lost. The Vaishnava day is worked out beside it: never a day with Dashami at dawn, and the second day when Dwadashi meets the next two sunrises (D-016)
- `+1`: the day after the day another rule gives (Holi after Holika Dahan)
- `moonrise`: the day on which the Moon rises during the tithi

If the tithi never meets the window on any day, the observance falls on the day whose sunrise has the tithi (D-015). Pitru Paksha does not use this fallback (D-008).

Rules are data in `Festivals.defs`; the source text for each is cited in `content/` (phase 4). Overlap is measured by 24 samples.

## Monthly vratas

Ekadashi (named by month), Purnima, Amavasya, Pradosh, Sankashti Chaturthi, Masik Shivaratri, and among the smaller ones Vinayaka Chaturthi and Durga Ashtami, from the same machinery. Krishna paksha ekadashis are named by the purnimanta month.

## Sankranti

Instant the Sun enters a sidereal sign. The observed date is the civil date of the instant at the place, or the next day if the instant is after local sunset.

## Pitru Paksha

Shukla Purnima of amanta Bhadrapada and Krishna 1 to 15 (16 days), Shraddha day by Aparahna overlap. Fixtures: Indore and Houston, 2024 to 2028, 160 of 160 dates equal the prototype's. For two tithis (Houston 2024 tithi 2, Houston 2028 Amavasya) no day touches Aparahna and both engines return no date (D-008).

## Alternatives

The app gives both the Smarta and the Vaishnava day of an Ekadashi where they differ. Other differences, such as avoiding Bhadra for Holika, are not implemented; D-003 lists Holika, D-014 lists the dates of 2027 that differ from a published list.

## Ending the Ekadashi fast (parana)

The page of every Ekadashi gives the time in which the fast is broken: from the later of the next sunrise and the end of Hari Vasara (the first quarter of Dwadashi) to the end of Dwadashi. When Dwadashi is over before that sunrise, the fast ends with the sunrise. Families that do not keep Hari Vasara begin at sunrise once Ekadashi is over; the page says until when Hari Vasara lasts. `Almanac.times`, `Almanac.notes`; checked for every Ekadashi from 2026 to 2030 by `theTimeToBreakAnEkadashiFastIsPossible`.

When Bhadra covers the whole of Pradosh on the day of Holika Dahan, as in 2027, the page says so and leaves the hour to the priest.
