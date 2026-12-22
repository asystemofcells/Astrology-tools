# Divisional charts (vargas) D1–D60

**What it does.** Splits each sign into equal parts and assigns each part a sign, giving the sixteen Parashari vargas: D1, 2, 3, 4, 7, 9, 10, 12, 16, 20, 24, 27, 30, 40, 45, 60. Code: `Vargas.kt`.

**Rules used.** D1 rashi. D2 hora: odd signs first half Leo, second Cancer; even signs reversed. D3 drekkana: the sign, its 5th, its 9th. D4: the sign and its 4th, 7th, 10th. D7: starts at the sign (odd) or its 7th (even). D9: starts at Mesha for fire signs, Makara for earth, Tula for air, Karka for water. D10: starts at the sign (odd) or its 9th (even). D12: starts at the sign. D16: Mesha / Simha / Dhanu for movable / fixed / dual. D20: Mesha / Dhanu / Simha. D24: Simha (odd) / Karka (even). D27: Mesha / Karka / Tula / Makara by element. D30: unequal parts (5, 5, 8, 7, 5 degrees; even signs reversed), D40: Mesha (odd) / Tula (even). D45: Mesha / Simha / Dhanu by modality. D60: sign plus the 0.5-degree part number, counted from the sign itself.

**Choices that vary.** D2 has two traditions (Parashari Leo/Cancer hora, used here; Jaimini/Parashari-alternative differs). D60 starting rule varies; ours is the common "sign + part" count. Every choice is a named constant in `Vargas.kt`.

**Test.** `DerivedFixtureTest`: 1,600 values (10 charts × 10 points × 16 vargas) match `fixtures/derived.json`, which is produced by `tools/fixtures/gen_derived.py`. That generator is an independent encoding (explicit start tables), not a copy of the Kotlin formulas. It does not validate the rule choices themselves, only that the code implements the stated tables. **Not checked against Jagannatha Hora**: see `jhora-checklist.md`.

**Worked values.** `worked-values.generated.md` (D9, D10 columns).

**Plain-language string.** "A divisional chart looks at one area of life by dividing each sign into equal slices. The slice a planet falls in gives it a sign in that chart."
