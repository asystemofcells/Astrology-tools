# Hand-check list against Jagannatha Hora

Nothing in this repository is checked against Jagannatha Hora; it cannot be run here and its source must not be copied. Each line below is a check for a person who owns the program: open the chart given (fixture id and settings), read the value in the program, and compare with the engine's value in `worked-values.generated.md`. Where they differ, record the difference and its cause in `known-differences.md`; do not change a tolerance.

Settings in the program to match: Lahiri ayanamsa, mean node, whole-sign houses (for the engine default), 365.2425-day dasha year (set the program to its Gregorian-year option, or record the difference).

| # | Item | Chart(s) | What to compare | Convention in the engine that may differ |
|---|---|---|---|---|
| 1 | Vargas D2, D3, D4, D7, D9, D10, D12, D16, D20, D24, D27, D30, D40, D45, D60 | c001, c025, c101 | Every planet sign in each | D2 hora; D60 counting; D30 even-sign order |
| 2 | Vimshottari to 5 levels | c001, c025, c101 | Start and end of maha/antar/pratyantar | Year length |
| 3 | Yogini, Ashtottari | same | Maha and antar | Ashtottari nakshatra allocation; Abhijit excluded |
| 4 | Ashtakavarga bhinna, sarva | same | Per sign | none expected (table-driven) |
| 5 | Trikona and Ekadhipatya shodhana | same | Reduced totals | Vacant-sign rule (`SubtractOccupied` vs `ReduceToOccupied`) |
| 6 | Shadbala (every component) | same | Each of the 17 columns | Moon paksha doubling; abda/masa lords; cheshta formula; hora by sunrise |
| 7 | Bhava bala | same | Per house | Bhava dig by sign type; drishti calculation |
| 8 | Vimshopaka (3 sets) | same | Score per planet | Points per dignity; D60 weight |
| 9 | Yogas | same | Present or not, for each id in the chart's list | Aspect rules for Rahu and Ketu; "related lords"; all 82 conventions in `yogas.md` |
| 10 | KP lords | c001 | Star/sub/sub-sub per planet | KP ayanamsa |
| 11 | Ashtakoot (eight scores) | any pair | Each koota | Vashya matrix; Yoni matrix; Gana scores; Tara rule |
| 12 | Dashakoot | any pair | Each porutham | Rasi, Stree Deergha, Vedha pair list |
| 13 | Mangal dosha and cancellations | three charts | Present, cancellations | Cancellation list |
| 14 | Sade Sati dates | Moon in Meena and Simha | Window start and end | Sidereal sign boundary uses Lahiri |
| 15 | Choghadiya, hora | any date and place | Slot names and times | Night sequence |
| 16 | Tarabala, Chandrabala, Panchaka | any | Names | Panchaka formula |
| 17 | Lal Kitab layout and pakka ghar | c001 | Houses | Pakka ghar table |

Also a printed-source check for the citations in `content/yogas.json` (every `verified` is false).
