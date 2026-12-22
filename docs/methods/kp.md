# KP (Krishnamurti Paddhati)

**What it does.** Star lord, sub lord and sub-sub lord of any longitude from the 243 (and 2187) sub-divisions of the zodiac, and house significators (levels A to D). `Kp.kt`. Uses the KP ayanamsa when selected (`Ayanamsa.Krishnamurti`).

**Rules.** Each nakshatra (13°20′) is split into nine subs in Vimshottari proportions starting with the star lord; each sub splits again the same way. Significators: A planets in the star of an occupant of the house; B occupants; C planets in the star of the house lord; D the house lord.

**Test.** `DerivedFixtureTest`: 100 lord triples match the independent Python 243/2187 table. KP house system (Placidus cusps) is tested in `HousesTest`.

**Plain-language string.** "KP divides each star into smaller steps, each owned by a planet, to name which planets are linked to which house."
