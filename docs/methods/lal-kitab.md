# Lal Kitab

**What it does.** The Lal Kitab layout drops the signs: every planet keeps the house it has from the lagna, and the first house is then read as Mesha, the second as Vrishabha, and so on. (Until 24 December 2026 the app took the sign number as the house, which is right only when Mesha rises.) `LalKitab.kt`: layout, house themes, pakka ghar table, and a templated one-line reading per planet and house (English and Hindi, `review: pending`).

**Not built.** The annual chart (varshfal) needs the source table, which was not supplied: `VARSHFAL_ENABLED = false` and the screen is hidden. Recorded in `STATUS.md`.

**Unverified.** The pakka ghar table (Sun 1, Moon 4, Mars 3, Mercury 7, Jupiter 2, Venus 7, Saturn 8, Rahu 12, Ketu 6) is from the drafter's recollection and needs a hand check. The readings are neutral house themes, not remedies; the app offers no remedies.

**Plain-language string.** "The Lal Kitab is a separate tradition. It keeps each planet in its house from the lagna and reads the twelve houses as the twelve signs."
