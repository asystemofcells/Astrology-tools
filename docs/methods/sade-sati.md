# Transits and Sade Sati

**What it does.** Saturn's passage over the 12th, 1st and 2nd signs from the natal Moon (Sade Sati), and the 4th and 8th (shown as separate, smaller phases). `SadeSati.kt` builds the windows from sidereal sign ingresses (`Transits.kt`, tolerance 3 h for Saturn, `tolerances.md`).

**Rules.** Sidereal Saturn sign vs natal Moon sign (Lahiri default). Retrograde re-entries produce separate windows, which is how Saturn actually moves; the app shows them as one phase with dates for each pass.

**Test.** `Phase3ModulesTest`: for three Moon signs over 2020–2035, each window's mid-point has Saturn in the sign that gives that phase; windows are contiguous. Ingress dates themselves are verified against Swiss Ephemeris in phase 1 (172 Saturn events).

**Plain-language string.** "Sade Sati is the roughly seven and a half years in which Saturn moves through the sign before, the sign of, and the sign after your birth Moon. Traditions read it as a period of slower, more demanding progress. It affects everyone with that sign in the same way on paper, which is why it is not a personal prediction."
