# Eclipses

Status: phase 2. Code: `Eclipses.kt`. Not a port of astronomy-engine's search; the geometry is written for this engine.

- **Lunar**: at each full moon find the minimum separation between the Moon and the anti-Sun point. Shadow radii at the Moon's distance use Earth radius 6371 km plus 88 km of atmosphere: umbra = pi_moon + pi_sun - s_sun, penumbra = pi_moon + pi_sun + s_sun. Total if the whole Moon is inside the umbra, partial if any part is, penumbral otherwise. Visible from a place if the Moon's apparent altitude (with refraction) is above 0 at mid-eclipse and the eclipse is not penumbral only.
- **Solar**: at each new moon find the minimum distance of Earth's centre from the Sun-Moon axis. An eclipse exists somewhere if that distance is less than Earth's radius plus the penumbra radius at Earth. Central eclipses are total or annular by the sign of the umbra radius at the near and far surface points. Visible from a place if the topocentric Sun-Moon separation falls below the sum of their radii while the Sun is above the horizon; obscuration from the overlap area of the two discs.

Against the prototype (astronomy-engine search) for 2026 to 2028: all 13 events agree in kind, visibility and peak time (within seconds).
