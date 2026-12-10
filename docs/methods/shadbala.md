# Shadbala and Bhava bala

**What it does.** Six-fold planetary strength in virupas (60 virupas = 1 rupa) for the seven grahas, and the strength of the twelve houses. `Shadbala.kt`, after BPHS chapter 27.

**Components.** Sthana (uchcha, saptavargaja, ojayugma, kendradi, drekkana); Dig; Kala (natonnata, paksha, tribhaga, abda, masa, vara, hora, ayana); Cheshta; Naisargika (Sun 60, Moon 51.43, Venus 42.85, Jupiter 34.28, Mercury 25.71, Mars 17.14, Saturn 8.57); Drik. Required minimum totals: Sun 390, Moon 360, Mars 300, Mercury 420, Jupiter 390, Venus 330, Saturn 300 virupas.

**Choices that vary (all named options or constants).** Paksha bala for the Moon (doubled by default, a flag). Abda and masa lords by weekday at the Mesha sankranti or the sign ingress, using the engine's own sankranti times. Cheshta from the planet's mean longitude and a chesta-kendra formula; the Sun and Moon use the ayana-based substitutes. Hora lord from the sunrise-based hora (`DayContext.kt`). Day/night uses sunrise and sunset from the engine. Dig bala uses the strong cusp for each planet. Bhava dig: human signs strong in the 7th, water signs 4th, quadruped 10th, insect 1st.

**What is verified.** Internal sanity only (`StrengthAndYogaTest`): every total finite and plausible; Bhava bala has 12 values. **No reference values exist in this repository** (the phase-1 fixtures have no Shadbala from another program), so agreement with Jagannatha Hora is not claimed. See `jhora-checklist.md`, where each component is a separate hand-check line.

**Worked values.** `worked-values.generated.md`.

**Plain-language string.** "Shadbala adds up six kinds of strength for each planet: where it stands, which direction, what time, how fast it moves, its natural strength and the aspects it receives. It is a measure inside the tradition, not a score of a person."
