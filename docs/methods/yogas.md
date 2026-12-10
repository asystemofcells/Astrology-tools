# Yogas

**What it does.** Evaluates 82 yoga rules over a chart. The rules are **data** in `content/yogas.json` (generated from `content/src/yogas.py` and embedded into `YogaData.kt` by `tools/port/embed_json.py`). `Yogas.kt` interprets the rule kinds; there is no per-yoga code.

**Every entry has** an id, a category, a rule, a plain description, what the tradition says (neutral wording; no entry predicts death, illness or disaster), and a source citation `{text, chapter, verified:false, note}`. Chapter numbers are the drafter's understanding of Brihat Parashara Hora Shastra; **none is verified** and the test requires `verified:false` until a person checks chapter and verse. Entries from later usage (Kala Sarpa, Guru Chandala, Angaraka, Shrapit, Vish, the eclipse yogas) say so and cite no classical chapter. English and Hindi drafted, `review: pending`; Bengali and Odia `native-pending` (not yet written).

**Conventions.** Planets for conjunction: same sign. Aspects: graha drishti by sign (all 7th; Mars 4, 8; Jupiter 5, 9; Saturn 3, 10; Rahu and Ketu 5, 9, a school choice). "Related" lords: same sign, exchange, or mutual aspect. Benefic: Jupiter, Venus, Mercury, and the Moon when waxing. Malefic: Sun, Mars, Saturn, Rahu, Ketu. House counts are whole-sign from the lagna.

**Frequency.** `yoga-frequency.generated.md` counts each yoga over the 200 fixture charts. These are a test set, not a population sample; the app says so, and publishes the population frequency only after the stage-4 work. Yogas such as Budhaditya (108 of 200), Raja (147 of 200) and Vesi are common, and the user-facing text says so.

**Test.** `StrengthAndYogaTest`: at least 60 entries, citation fields present, none marked verified; evaluation on all 200 charts with logical invariants (exactly one Nabhasa Sankhya pattern per chart; Durudhara equals Sunapha and Anapha; Kemadruma excludes Sunapha and Anapha; Budhaditya equals same-sign; Mahapurusha implies kendra and own/exalted).

**Plain-language string.** "A yoga is a named arrangement of planets. The old texts attach a general meaning to each. Many arrangements are common, and none decides a life."
