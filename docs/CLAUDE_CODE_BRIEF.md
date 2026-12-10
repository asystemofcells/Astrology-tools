# Build brief for Claude Code

Read `docs/PLAN.md` first. It sets the purpose and the principles. This brief says what to build in this session and in what order.

## 0. How to work

- Work through the phases in order. Do not start a phase until the previous phase's gate passes.
- Commit at the end of every phase with a message that names the phase. Keep `STATUS.md` at the repository root current: what is done, what is blocked, what was skipped and why.
- A feature is done only when it has code, tests, a method page in `docs/methods/` and a plain-language explanation string. See PLAN section 9.
- Never invent a test expectation. Expected values come from the fixture generators in phase 1 or from the prototype engine's output.
- If a number disagrees with a fixture, fix the code or record the difference with its cause in `docs/methods/known-differences.md`. Do not loosen a tolerance to make a test pass.
- If something outside the repository is unreachable (a download, a signing certificate, a payment account), write the code behind an interface, record the gap in `STATUS.md`, and continue.
- Do not add analytics, accounts, network calls or advertising to any app.
- Do not copy code from Maitreya, Jagannatha Hora or any GPL or AGPL project. Swiss Ephemeris (`pyswisseph`) may be used only inside `tools/fixtures/` to generate test data, and must never be a dependency of shipped code.
- Brand: every user-facing name comes from one constant, `BRAND_NAME = "Shashwata R. Baliga"`. No other brand appears in the products.
- Text that interprets a chart is drafted in English and Hindi and marked `review: pending` until she approves it. Bengali and Odia strings are marked `review: native-pending`.

## 1. Repository layout

```
/docs
  PLAN.md  PLAN_site_growth.md  CLAUDE_CODE_BRIEF.md
  /methods        one page per calculation
  /decisions      dated architecture notes
/reference        the prototype: verified JavaScript engine, guide, i18n, site page
/tools/fixtures   Python scripts that generate test fixtures (dev only)
/fixtures         generated JSON, committed
/engine           Kotlin Multiplatform library (commonMain; targets jvm, android)
/content          guide entries, checklists, strings in en, hi, bn, or (JSON)
/apps
  /android        free public app
  /workbench      Compose Multiplatform: desktop (macOS, Linux, Windows) and Android
  /panchang       Compose desktop tray and menu-bar app
/site             static website and online tools
/licensing        offline licence key verification, key generation script
```

Stack:
- Kotlin Multiplatform and Compose Multiplatform for the engine and all apps
- Gradle with version catalogs
- Astro (static output) for the site, one URL per language with `hreflang`
- SQLDelight with SQLCipher for local encrypted storage

## 2. Phases

### Phase 1: fixtures and reference

- Move the prototype into `/reference` unchanged. Add a Node script that runs its engine and writes outputs to `/fixtures/reference/`.
- Write `tools/fixtures/` generators using `pyswisseph`:
  - a reference set of 200 charts: 1900 to 2100, latitudes from 60°S to 66°N, time zone and daylight-saving edge cases, births within one minute of sign, nakshatra and tithi boundaries
  - for each chart: sidereal longitudes (Lahiri) of the Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn, mean and true Rahu, Ketu; lagna; house cusps; retrograde flags
  - Panchang for 400 dates at 25 cities: sunrise, sunset, tithi, nakshatra, yoga, karana with end times
  - sign-change times 1900 to 2100 for Saturn, Jupiter, Rahu
- Record tolerances in `docs/methods/tolerances.md`. Starting values: longitudes 1 arcminute with the launch ephemeris; Panchang end times 2 minutes; sunrise and sunset 1 minute; sign changes 3 hours for Saturn, 2 hours for Jupiter.

Gate: fixtures committed; the prototype's own outputs fall within tolerance of the Swiss fixtures; differences listed.

### Phase 2: engine core

In `/engine`:
- `Ephemeris` interface with one provider now: the Kotlin port of astronomy-engine (MIT). Leave a second provider stub, `JplEphemeris`, with its file format documented in `docs/methods/ephemeris.md`. The JPL provider is stage 2 work; build only the interface and a reader skeleton unless the DE440 file is reachable.
- Time: Julian day, Delta T, time zones from the IANA database, historical Indian time zones.
- Ayanamsa: Lahiri (default), Raman, Krishnamurti, true Chitrapaksha, user offset.
- Port from the prototype: Panchang, lunar months with Adhik detection, festival rules, monthly vratas, Sankranti, Pitru Paksha, eclipses, sign changes, Vimshottari.
- Rise and set, lagna, house systems: whole sign, equal, Sripati, Placidus (for KP).

Gate: all phase 1 fixtures pass on JVM. Pitru Paksha matches the prototype for Indore and Houston, 16 of 16.

### Phase 3: engine depth (Workbench stage 1)

- Divisional charts D1, D2, D3, D4, D7, D9, D10, D12, D16, D20, D24, D27, D30, D40, D45, D60, with the variant used named in each method page
- Dashas: Vimshottari to five levels, Yogini, Ashtottari
- Ashtakavarga: bhinna, sarva, trikona and ekadhipatya reductions
- Shadbala (six components) and Bhava bala
- Vimshopaka bala
- Yogas: at least 60 common yogas as data files, each citing its text
- KP: star lord, sub lord, sub-sub lord, house and planet significators
- Matching: Ashtakoot with each of the eight scores shown, Dashakoot, Mangal dosha with the cancellation rules listed
- Transits and Sade Sati windows
- Lal Kitab: chart, planet-in-house readings as data files, varshfal table
- Muhurta: Choghadiya, Hora, Tarabala, Chandrabala, Panchaka

Every calculation gets a method page that states the source, the convention chosen, the alternatives, and worked values for three fixture charts.

Gate: unit tests for every item against hand-checked values for at least three charts each; a `docs/methods/jhora-checklist.md` listing what must be compared by hand in Jagannatha Hora before release.

### Phase 4: content

- Convert the prototype's guide (19 entries) and i18n tables into `/content` JSON. Keep the entry structure: what it is, what the tradition says, how common it is, myths, warning signs, what to ask, sources.
- Add entries for every term the Workbench displays, so each label in the apps can open its explanation.
- Add checklists per observance.
- Retrieval index over the guide: normalised aliases plus a small multilingual embedding index built at build time. No generated text in this session.

Gate: every user-facing technical term in the apps resolves to a content entry.

### Phase 5: website and online tools

- Astro static site reproducing the prototype's pages and behaviour: home, learn, guide pages, today, dates, book, about, software, method, "what astrology is".
- Online tools listed in PLAN section 5, including the ones marked "to add".
- Embeddable Panchang widget: one script tag, no iframe, with a plain link back.
- Pre-rendered daily Panchang for Indore and per-festival pages for the current and next year.
- A method page on the site for each `docs/methods/` page, and an accuracy page built from the fixture results.
- 301 map file for the existing WordPress URLs (list in `PLAN_site_growth.md`; leave a TODO where the old URL list is missing).
- Telemetry hook as in the prototype, disabled by default.
- Booking stays a WhatsApp request to +91 93010 34842. No backend.

Gate: Lighthouse accessibility at 95 or above on every template; no horizontal scroll at 360 px; all four languages render; dates match `/fixtures`.

### Phase 6: Android app (free)

- Panchang for the chosen place, with local notifications
- Dates: festivals, vratas, Sankranti, Pitru Paksha, eclipses
- Tithi anniversaries: enter a person and a date; the app finds the tithi and reminds each year
- Checklists with local ticks
- Guide, offline, four languages, with search
- Birth star and Vimshottari
- "Ask what this means": retrieval only, showing the matching guide entries
- "Talk to Shashwata": opens WhatsApp with a message naming the topic being read; the message begins "Via the app"
- No network permission beyond opening WhatsApp and the site in the browser

Gate: instrumented tests for notifications and date calculations; app works in airplane mode.

### Phase 7: Panchang for desktop

- Tray or menu-bar item showing today's tithi and nakshatra
- Popover: the day line (sunrise to sunset with Rahu Kaal and Abhijit), the five limbs with end times, next three observances
- Window: month view, city picker, tithi anniversaries, reminders through system notifications
- Launch at login option
- Licence key entry; 14-day trial without a key

Gate: builds for macOS, Linux and Windows; runs offline; packaging scripts for dmg, AppImage and msi (signing left as documented TODOs).

### Phase 8: Jyotish Workbench

- Chart library: people, birth data, notes, tags; encrypted; import and export in a documented JSON format
- Chart view: D1 with any second varga beside it; North, South and East styles; planet table with degrees, nakshatra, pada, dignity, retrograde
- Panels for every phase 3 calculation; each panel has an "explain" control that opens the content entry and a "method" control that opens the method page
- Dasha tree with dates to five levels
- Transit view with a date slider
- Matching view for two charts
- Muhurta view
- Lal Kitab view
- Reports: PDF in four languages; the default templates contain no prediction of death, illness or disaster
- Settings: ayanamsa, node type, house system, chart style, language
- Android build of the same app with phone layouts
- Licence key entry; 14-day trial

Gate: every panel's values match the engine tests; a new user can create a chart and export a PDF without reading documentation.

### Phase 9: licensing and release notes

- `/licensing`: Ed25519 key pair generation script (private key never committed), licence file format, offline verification in the apps
- `docs/release.md`: how to build, sign, notarise and publish each app; what accounts are needed
- `docs/handover.md`: how a new maintainer would take over

## 3. Interface direction

Final screen designs are being prepared separately. Build against a single theme file per app so the look can be replaced without touching screens.

Carry over from the website:
- Colours, light: ground `#F2F3EF`, text `#1C2233`, muted `#5B6275`, rule `#CDD1C6`, accent `#9A5B00`, indigo `#2B3A67`
- Colours, dark: ground `#12151D`, text `#E7E5DD`, muted `#98A0B3`, rule `#2C3344`, accent `#E3AE45`
- Type: Newsreader for headings, Hanken Grotesk for text, Noto Sans and Noto Serif for Devanagari and Bengali, Noto Sans Oriya for Odia
- Layout: whitespace and hairline rules instead of boxes and cards; one accent; no gradients; no decorative icons
- The day line (sunrise to sunset with marked windows) is the signature element and appears in every product
- Plain words first, the Sanskrit term second; every term can be tapped for its explanation

## 4. Things not to build in this session

- Payment integration
- The on-device language model
- Workbench stages 2 to 4
- Cloud sync, accounts or any server

## 5. Final report

End the session by updating `STATUS.md` with:
- each phase: passed, partly done or blocked, with the gate result
- every known difference from the fixtures
- every TODO that needs a person: accounts, certificates, her review, native-speaker review, Jagannatha Hora hand checks
