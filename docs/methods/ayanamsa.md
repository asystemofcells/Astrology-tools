# Ayanamsa

Status: phase 2. Code: `Ayanamsa.kt`, generated `AyanamsaData.kt`. Fit data and residuals: `fixtures/ayanamsa_fit.json`.

The ayanamsa is the angle between the tropical and sidereal zodiacs. Sidereal longitude = tropical longitude (true equinox of date) minus ayanamsa.

| Id | Definition | Used by |
|---|---|---|
| `lahiri` (default) | Chitrapaksha; value 23 deg 15' 00.658" at 21 March 1956, advancing by general precession | Indian Calendar Reform Committee, Drik Panchang, most Indian software |
| `raman` | B. V. Raman, about 1.4 degrees less than Lahiri in 2000 | Raman followers |
| `krishnamurti` | K. S. Krishnamurti, about 6 arcminutes less than Lahiri | KP system |
| `true_chitrapaksha` | Spica held at exactly 0 degrees Libra | Some Drik options |
| `user` | Lahiri plus a constant | Custom schools |

## Procedure

Each model is a degree 5 polynomial in Julian centuries from J2000, fitted by least squares to the Swiss Ephemeris values every 10 days from 1800 to 2200 (`tools/fixtures/gen_ayanamsa.py`). Only the fitted numbers are in the engine; Swiss Ephemeris is not a dependency.

Residuals over 1800 to 2200: Lahiri, Raman and Krishnamurti below 0.001 arcsecond. True Chitrapaksha 21 arcseconds, because the star-based value has a non-polynomial part (known-differences D-006).

Alternatives: a Surya Siddhanta ayanamsa and custom varga definitions are stage 3 work.
