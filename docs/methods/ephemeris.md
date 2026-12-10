# Ephemeris

Status: phase 2. Code: `engine/.../Ephemeris.kt`, `Frames.kt`, `AstroTime.kt`, generated `VsopData.kt`, `MoonData.kt`.

## What is calculated

Apparent geocentric ecliptic longitude, latitude and distance of the Sun, Moon, Mercury, Venus, Mars, Jupiter and Saturn, referred to the true equinox and ecliptic of date; the mean and true lunar node. Rahu is the ascending node, Ketu is Rahu plus 180 degrees.

## Source and procedure

The launch provider is a Kotlin port of astronomy-engine 2.1.19 (MIT licence, Don Cross). The port covers only what Jyotish needs:

- Planets: VSOP87 truncated series (Earth, Mercury to Saturn) in `VsopData.kt`. Light travel is solved by iteration (aberration path of astronomy-engine); then precession (IAU 2006), nutation (IAU 2000B) and the true obliquity.
- Sun: Earth's heliocentric position reversed, evaluated one light-day-fraction back (1/173.14 day), then the same frames.
- Moon: the series of Chapront-Touze and Chapront as simplified by Montenbruck and Pfleger (104 solar terms and 10 latitude terms in `MoonData.kt`), then nutation and the true obliquity.
- Mean node: Meeus, chapter 47. True node: osculating node of the Moon's orbit from its position and velocity (central difference over half an hour) on the ecliptic of date.
- Time: UT is days since J2000; TT = UT + Delta T (Espenak and Meeus polynomials). UT1 and UTC are treated as equal (under 0.9 s since 1972).

The tables are not retyped: `tools/port/gen_kotlin_data.js` extracts them from the astronomy-engine source. The Kotlin code reproduces the JavaScript engine to 6e-5 arcminute (fixtures are rounded to 1e-6 degree); see `EphemerisTest`.

## Accuracy

Against Swiss Ephemeris (Moshier mode), 200 charts: Sun 0.33, Moon 0.99, Mars 0.44, Mercury 0.43, Jupiter 0.40, Venus 0.38, Saturn 0.40 arcminutes at worst; mean node 0.005; true node 0.89. Tolerance 1 arcminute. The Moon sits near the limit (known-differences D-002), and the true node is within 0.11 arcminute of it (D-007).

## Alternatives and the stage 2 provider

`Ephemeris` is an interface. `JplEphemeris` is a stub. It will read NASA JPL DE440 directly (stage 2), which brings the Moon to better than 0.01 arcminute.

### DE440 file format to be read (for the stage 2 implementer)

NASA distributes DE440 as SPICE SPK kernels (`de440.bsp`, 114 MB for 1550 to 2650) and as ASCII Chebyshev coefficient blocks (`ascp*.440`). The provider should read the SPK (DAF/SPK type 2) format:

1. DAF file record (1024 bytes): `LOCIDW` = `DAF/SPK `, `ND` = 2, `NI` = 6, `FWARD` = record number of the first summary record.
2. Summary records: each holds up to 25 segment summaries of 2 doubles (start and end ET, in seconds past J2000 TDB) and 6 integers (target, centre, frame, type, start address, end address). We need target and centre pairs: 10 (Sun) from 0 (SSB); 3 (Earth-Moon barycentre) from 0; 399 (Earth) from 3; 301 (Moon) from 3; 1 to 9 (planet barycentres) from 0.
3. Type 2 segment data: records of `2 + 3 * (degree + 1)` doubles: MID, RADIUS, then X, Y and Z Chebyshev coefficients. The last four doubles of the segment give INIT, INTLEN, RSIZE, N. Evaluate position by Clenshaw recurrence at `(ET - MID) / RADIUS`; velocity from the derivative.
4. The provider converts ICRF rectangular kilometres to geocentric apparent ecliptic of date using the same `Frames` code as the launch provider.

The file is about 114 MB, so the Workbench ships it as an optional download; the free app stays on the launch provider. `JplFileReader` is the platform hook that supplies bytes. Nothing in the repository reads the file yet. Test data for stage 2: `fixtures/charts.json` with a tolerance of 0.05 arcminute.
