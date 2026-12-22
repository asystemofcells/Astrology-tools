# Vimshopaka bala

**What it does.** Strength of each planet by its dignity across several vargas, out of 20. `Vimshopaka.kt`.

**Weights.** Shadvarga: D1 6, D2 2, D3 4, D9 5, D12 2, D30 1. Saptavarga: D1 5, D2 2, D3 3, D7 2.5, D9 4.5, D12 2, D30 1. Dashavarga: D1 3, D2 1.5, D3 1.5, D7 1.5, D9 1.5, D10 1.5, D12 1.5, D16 1.5, D30 1.5, D60 5. Each set sums to 20 (tested).

**Points per placement (of 20).** Own, exalted or moolatrikona 20; great friend 18; friend 15; neutral 10; enemy 7; great enemy 5; debilitated 5. Friendship within a varga uses natural friendship plus temporary friendship between the planets' signs in that same varga.

**Choices that vary.** The Dashavarga D60 weight and the points table differ in sources; the values above are one published scheme. Moolatrikona is credited as own at sign level (no degree test inside a varga sign).

**Test.** `Phase3ModulesTest`: weights sum to 20; all values within 5..20. No external reference. **Plain-language string.** "Vimshopaka scores how comfortably a planet sits across the divisional charts, out of 20."
