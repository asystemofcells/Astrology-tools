# Lagna and houses

Status: phase 2. Code: `Houses.kt`.

## Ascendant and midheaven

With RAMC = local apparent sidereal time x 15, true obliquity e and latitude phi: Ascendant = atan2(cos RAMC, -(sin RAMC cos e + tan phi sin e)); Midheaven = atan2(sin RAMC, cos RAMC cos e). Sidereal values subtract the ayanamsa.

## Systems

| System | Cusp 1 | Notes |
|---|---|---|
| Whole sign (default for Jyotish) | 0 degrees of the sidereal sign holding the lagna | |
| Equal | Lagna, then every 30 degrees | |
| Sripati | Porphyry trisection of the quadrants Midheaven to Lagna to Imum Coeli (Swiss code `O`) | Bhava madhya at the cusps; sandhi are midpoints between neighbouring madhyas |
| Placidus | Time-based division of each semi-arc, solved by fixed-point iteration | For KP. Not defined inside the polar circles; the engine refuses above 66.5 degrees |

Placidus cusp 11, 12 take 1/3 and 2/3 of the semi-diurnal arc east of the meridian; cusps 2 and 3 take 1/3 and 2/3 of the semi-nocturnal arc below the horizon.

## Accuracy (200 charts, Swiss)

Lagna and Sripati/equal cusps 0.41, midheaven 0.39, Placidus 0.49 arcminute, whole sign exact. Tolerance 1.
