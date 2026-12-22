# Ashtakavarga

**What it does.** Bhinnashtakavarga (one table per planet: for each sign, benefic points given by the other seven planets and the lagna), Sarvashtakavarga (the sum), Trikona shodhana and Ekadhipatya shodhana reductions. `Ashtakavarga.kt`.

**Rules used.** BPHS tables of contributing houses for Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn. Totals per planet are fixed by the tables: Sun 48, Moon 49, Mars 39, Mercury 54, Jupiter 56, Venus 52, Saturn 39 (sum 337). The Sarva total including the lagna is 337 points across 12 signs.

**Reductions.** Trikona shodhana: within each of four trikona groups of signs, subtract the smallest from each (with the textual exceptions). Ekadhipatya shodhana: for planets owning two signs, reduce the pair by the occupancy rules. The vacant-sign case differs between texts; two named rules are implemented (`SubtractOccupied`, default; `ReduceToOccupied`) and listed in the checklist.

**Test.** Table totals equal the textual totals; per-chart invariants (Sarva sums to 337; every bhinna cell in 0..8; reductions never increase a cell). These check internal consistency, not agreement with a reference program.

**Plain-language string.** "Ashtakavarga gives each sign a score out of the help it receives from each planet. A higher score is read as an easier sign."
