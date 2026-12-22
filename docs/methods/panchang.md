# Panchang

Status: phase 2. Code: `Panchang.kt`, `RiseSet.kt`, `Sky.kt`. Port of `reference/src/panchang.js`.

## The five limbs, at sunrise of the civil day at the place

| Limb | Definition | Boundary step |
|---|---|---|
| Tithi (1 to 30) | Moon minus Sun longitude, each 12 degrees | 12 |
| Vara | Weekday of the civil date | |
| Nakshatra (27) | Sidereal Moon longitude, each 13 deg 20' (pada = quarter) | 13.333 |
| Yoga (27) | Sidereal Sun plus Moon longitude, each 13 deg 20' | 13.333 |
| Karana (60 per lunation) | Half a tithi, 6 degrees. Index 0 Kimstughna, 1 to 56 repeat Bava to Vishti, 57 to 59 Shakuni, Chatushpada, Naga | 6 |

End times are found by stepping forward one hour to bracket the boundary, then bisecting to half a second.

## Sunrise and sunset

Upper limb of the Sun's disc, standard refraction of 34 arcminutes, sea level, topocentric. The altitude is solved by half-hour scan and bisection to 0.1 second. Elevation is not used (Drik Panchang default). Search starts at local midnight of the civil date in the place's own time zone.

## Windows of the day

Day (sunrise to sunset) is split in eight for Rahu Kaal, Yamaganda and Gulika. Rahu Kaal part by weekday (Sunday first): 8, 2, 7, 5, 6, 4, 3. Yamaganda: 5, 4, 3, 2, 1, 7, 6. Gulika: 7, 6, 5, 4, 3, 2, 1. Abhijit is the 8th of 15 muhurtas; Drik Panchang does not show it on Wednesday and neither do we. Brahma Muhurta is 96 to 48 minutes before sunrise.

## Accuracy against fixtures (400 records, 25 cities)

Sunrise 0.07 min, sunset 0.06 min, tithi and karana end 0.35 min, nakshatra end 0.86 min, yoga end 1.37 min. Tolerances 1 and 2 minutes. All limb indices match.
