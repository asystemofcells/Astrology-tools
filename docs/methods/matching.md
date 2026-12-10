# Matching: Ashtakoot, Dashakoot, Mangal dosha

**Ashtakoot (36).** Varna 1, Vashya 2, Tara 3, Yoni 4, Graha Maitri 5, Gana 6, Bhakoot 7, Nadi 8, from the two Moon positions. `Matching.kt`. Tables: varna rank by sign; vashya five groups with a 5×5 score matrix (Sagittarius and Capricorn split at 15°); tara by count mod 9 in both directions; the 14×14 yoni matrix (tested symmetric with a full diagonal) and nakshatra animals; maitri from natural friendship both ways; gana by nakshatra; bhakoot zero at 2/12, 5/9, 6/8; nadi by a repeating Adi-Madhya-Antya-Antya-Madhya-Adi pattern.

**Dashakoot.** Ten poruthams, each pass or fail: Dina, Gana, Mahendra, Stree Deergha, Yoni, Rasi, Rasyadhipati, Vasya, Rajju, Vedha. Southern schools differ on several (notably Rasi, Stree Deergha and the Vedha pairs); the notes in each result say what was tested.

**Mangal dosha.** Mars in houses 1, 2, 4, 7, 8, 12 from the lagna, the Moon or Venus. Cancellations reported separately from presence: Mars in own or exalted sign; Mars in the signs the tradition lists for houses 2, 4, 7, 8, 12; Jupiter with or aspecting Mars. Counting from the lagna alone the dosha is present in about half of all charts, so the app shows it neutrally and shows the cancellations beside it. It never states that a match "fails".

**Honesty note.** Every table above was written from the drafter's recollection of the widely printed tables, not from a scan of a printed source. Tests check structure (symmetry, group sizes of 9 for nadi and gana, scores within range, self-match properties), not agreement with a reference program. Each table is a line in `jhora-checklist.md` for a hand check.

**Plain-language string.** "Matching compares two Moon positions on eight points, out of 36. It is a tradition's checklist, one input among many, and not a verdict on a relationship."
