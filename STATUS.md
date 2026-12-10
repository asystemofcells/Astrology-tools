# Status

Updated at the end of each phase. See `docs/CLAUDE_CODE_BRIEF.md` for the phases.

| Phase | State | Gate |
|---|---|---|
| 1. Fixtures and reference | passed | 200 charts, 400 panchang records, 618 sign changes committed; prototype within tolerance; 11 slow-planet ingress events and nothing else listed in known-differences |
| 2. Engine core | passed (JVM) | all fixtures pass; Pitru Paksha 160 of 160 for Indore and Houston, 2024 to 2028 |
| 3. Engine depth | partly done | Built and tested for internal consistency: vargas D1–D60 (1,600 values match an independent encoding), Vimshottari to 5 levels, Yogini, Ashtottari (match independent encoding), Ashtakavarga (tables, shodhana), KP (100 triples match), Shadbala, Bhava bala, Vimshopaka, 82 yogas as data (citations all `verified:false`), Ashtakoot, Dashakoot, Mangal dosha, Sade Sati, Lal Kitab layout, Choghadiya, Hora, Tarabala, Chandrabala, Panchaka. **Gap:** no reference values from another program for Shadbala, Bhava bala, Vimshopaka, yogas, matching tables, Choghadiya, Panchaka (known-differences D-011); `jhora-checklist.md` lists 17 hand checks. **Blocked:** Lal Kitab varshfal (source table not supplied; disabled). |
| 4. Content | passed | `tools/content/check.py`: 361 terms, 19 guide entries, 30 observances with checklists, 1,694 aliases; every Graha, dignity, rashi, nakshatra, tithi, karana, weekday, yoga, koota, porutham, choghadiya, varga D1 to D60 and strength component in the engine sources resolves to an entry; 17 retrieval queries in four scripts find their entry. Bengali and Odia are labels only where the prototype had them (native-pending); no myths or flags invented where the prototype had none. |
| 5. Astro site and tools | passed | `npx astro build`: 1,717 pages. `scripts/check-build.mjs`: 100 pages at 360 px (4 languages × 25 templates), no horizontal scroll, `lang` set, no console errors; dates match `/fixtures` (12 records plus visible page); every tool produces output; no third-party requests. Accessibility measured with axe-core (the rules Lighthouse's score is built on) on 23 templates at 360 px: no violations. Lighthouse itself would not start in this container (Chrome target closes), so the 95 score was **not** measured: run `site/scripts/lighthouse-a11y.mjs` where Lighthouse works. JS engine matches the JVM engine on all 400 fixture records |

## Needs a person (cumulative)

- Jagannatha Hora hand checks: `docs/methods/jhora-checklist.md`.
- Verify every citation chapter and verse in `content/yogas.json` (all unverified).
- Review of all interpretive text (English, Hindi: `review: pending`); native-speaker review for Bengali and Odia (`native-pending`).
- Check the matching tables and Lal Kitab pakka ghar against a printed source.
- Supply the Lal Kitab varshfal table.
- Holika Dahan 2026 check (D-003); Pitru Paksha fallback decision (D-008); update PLAN §8 ingress figures.
- Review of the 361 term definitions and 30 checklists (English, Hindi), and native-speaker writing and review of all Bengali and Odia text beyond the prototype's labels.
- No Android SDK in the build container: the Android target of the engine is added in phase 6.
- Site: the list of old WordPress URLs is missing; `site/redirects/old-urls.csv` has a TODO header and two rows. The domain `shreemathibaliga.com` is taken from PLAN_site_growth: confirm it. Telemetry is off (the footer privacy line says so). Bengali and Odia pages fall back to English with a notice until native text exists.
- Lighthouse accessibility score (95) has not been measured, only axe-core: see Phase 5 row.
