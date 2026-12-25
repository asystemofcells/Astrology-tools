# Status

Updated at the end of each phase. See `docs/CLAUDE_CODE_BRIEF.md` for the phases.

| Phase | State | Gate |
|---|---|---|
| 1. Fixtures and reference | passed | 200 charts, 400 panchang records, 618 sign changes committed; prototype within tolerance; 11 slow-planet ingress events and nothing else listed in known-differences |
| 2. Engine core | passed (JVM) | all fixtures pass; Pitru Paksha 160 of 160 for Indore and Houston, 2024 to 2028 |
| 3. Engine depth | partly done | Built and tested for internal consistency: vargas D1–D60 (1,600 values match an independent encoding), Vimshottari to 5 levels, Yogini, Ashtottari (match independent encoding), Ashtakavarga (tables, shodhana), KP (100 triples match), Shadbala, Bhava bala, Vimshopaka, 82 yogas as data (citations all `verified:false`), Ashtakoot, Dashakoot, Mangal dosha, Sade Sati, Lal Kitab layout, Choghadiya, Hora, Tarabala, Chandrabala, Panchaka. **Gap:** no reference values from another program for Shadbala, Bhava bala, Vimshopaka, yogas, matching tables, Choghadiya, Panchaka (known-differences D-011); `jhora-checklist.md` lists 17 hand checks. **Blocked:** Lal Kitab varshfal (source table not supplied; disabled). |
| 4. Content | passed | `tools/content/check.py`: 361 terms, 19 guide entries, 37 observances with checklists, 1,694 aliases; every Graha, dignity, rashi, nakshatra, tithi, karana, weekday, yoga, koota, porutham, choghadiya, varga D1 to D60 and strength component in the engine sources resolves to an entry; 17 retrieval queries in four scripts find their entry. Bengali and Odia are labels only where the prototype had them (native-pending); no myths or flags invented where the prototype had none. |
| 5. Astro site and tools | passed | `npx astro build`: 1,717 pages. `scripts/check-build.mjs`: 100 pages at 360 px (4 languages × 25 templates), no horizontal scroll, `lang` set, no console errors; dates match `/fixtures` (12 records plus visible page); every tool produces output; no third-party requests. Accessibility measured with axe-core (the rules Lighthouse's score is built on) on 23 templates at 360 px: no violations. Lighthouse itself would not start in this container (Chrome target closes), so the 95 score was **not** measured: run `site/scripts/lighthouse-a11y.mjs` where Lighthouse works. JS engine matches the JVM engine on all 400 fixture records |
| 6. Android app (free) | release candidate | See "Apps, 22 December 2026" below |
| 7. Desktop Panchang | release candidate, unsigned | See below |
| 8. Jyotish Workbench | release candidate, unsigned | Every panel value is compared with a direct engine call in `PanelsTest`; a scripted new-user flow (passphrase, chart, PDF in four languages) passes. **PDF limit:** pages are drawn with Skia text shaping and stored as pictures, so PDF text cannot be selected. Default report text is tested free of death, illness and disaster wording in four languages. **SQLCipher/SQLDelight not used:** storage sits behind `ChartStore` with an encrypted-file implementation (AES-256-GCM, PBKDF2). There is no Android build of the Workbench |
| 9. Licensing and release | passed | `licensing/keygen.sh` and `issue.sh` (OpenSSL Ed25519; refuse to write the private key inside the repository), offline verification in `apps/shared` (`LicenceTest` and `LicensingScriptsTest` run the real scripts). The shipped public key is empty, and such a build neither starts a trial nor shows a licence screen: everything works |

## Apps, 24 December 2026: every system

Both apps are now built for Android, iPhone, iPad, Ubuntu Touch, Windows, macOS (Apple silicon and Intel) and Linux from one set of screens. What each does where: `docs/platforms.md`. Three reviews (an astrologer's, a product designer's and a developer's, all played by Claude, none of them an approval) came first; the astrologer's and the designer's were repeated on the result. What changed because of them is in the commits and in D-016 to D-020.

- **Widgets:** Android small and wide (a shorter form where the place is low or the text large), iPhone and iPad small, medium and Lock Screen. They show the tithi and Rahu Kaal, and never a family name.
- **Contact:** a plain line in More, About and at the foot of guide pages opens WhatsApp; without WhatsApp the number is shown.
- **How it was tested:** unit and screen tests on every push; Android on emulators with Android 8 and 16; macOS, Windows and Linux started on machines of each kind; Ubuntu Touch's pages in a web engine as old as the phone's. No physical device of any kind has been used.

## Apps, 25 December 2026: greetings, letterhead, safer charts

Reviews and what comes next: `docs/roadmap.md`. New: **Greetings** in both apps (words in `content/greetings.json`, drawings in `apps/ui`, `GreetingArt.kt`; all `review: pending`), a letterhead on reports, a backup that never replaces a chart, three ways back from a file that will not open, and the other day named where lists disagree. iPhone and iPad: both apps open and stay open in the simulator since 25 December (two versions of kotlinx-datetime had met in one app); the widget has its words and its link works while the app runs. From cold the link still opens today (`docs/roadmap.md`).

## Apps, 23 December 2026

Everything here is checked by `.github/workflows/build.yml` on every push. No physical phone, Mac or Windows computer has been used. The pictures that the tests draw of every phone and desktop screen, in four languages, light and dark, were looked at on 23 December (drawn on a computer; the emulator pictures `android-screens-*` still have not been). What that found and changed:

- **Look:** the apps now share the website's colours (sandal-paste ground, maroon headings, saffron, gold, mango-leaf green), a garland on the first screen and Today, and one small ornament under a title. No picture of Ganesha: its rights are not checked. New icons and feature graphic in the same colours.
- **Wrong:** the Ekadashis of an extra month carried another Ekadashi's name, so Nirjala appeared twice in 2026 (D-012). The dasha tree marked the first sub-period as "running now" beside the real one.
- **Festivals:** some dropped out of a year without a word when their tithi missed the rule's window, for example Karwa Chauth 2025 and Maha Shivaratri 2031 (D-015). Seven were never in the list: Guru Purnima, Nag Panchami, Raksha Bandhan, Janmashtami, Hartalika Teej, Ganesh Chaturthi, Anant Chaturdashi (D-013). Four dates of 2027 differ by a day from a published list and are for her to decide (D-014).
- **Hard to read:** charts filled the window with tiny letters; tables stretched two columns across it; dates were written 2015-12-21; planets in Hindi charts, eclipse kinds, koota names, yoga kinds, strength columns and the names of the Ekadashis were in English on Hindi screens; method pages showed raw Markdown.
- **Missing:** the PDF report had no chart in it (now the birth chart and Navamsa, in the chosen style); a day did not say which observance falls on it; Brahma Muhurta, Yamaganda, Gulika and moonrise were calculated but shown nowhere (now "More times of this day"); the Lal Kitab page had a list and no chart; the Workbench did not say whose chart is open.
- On a wide window Today shows the whole day at once, in two columns.

**Android Panchang** (`apps/android`, screens in `apps/ui`)
- Target and compile API 36, AGP 8.13, minimum Android 8.0. Compiles, passes Android lint for release, and builds a shrunk (R8) bundle. The build is a gate: a failure fails the run.
- On emulators with Android 8 and Android 16: the instrumented tests, then the shrunk release build installed fresh and walked through (first screen, every tab, settings, dark mode, a tablet screen). On Android 16 the network is off for the walk-through; the Android 8 image does not let it be switched off. `scripts/ci-emulator.sh`.
- The phone app is also driven without a phone by `MobileAppTest`: first run, reminders, adding and removing a person, Back, other days, WhatsApp missing, and a layout check that no text is cut off, broken inside a word, overlapping or off the screen, on a 360 dp screen, in four languages and two text sizes.
- No internet permission (checked in the merged release build), inexact alarms planned two weeks ahead and again every day, nothing backed up.
- Signed release: `.github/workflows/signed-release.yml`, waiting for the four secrets named there.

**Desktop Panchang and Jyotish Workbench**
- CI builds `.deb` and `.tar.gz` (Linux), `.dmg` (macOS) and `.msi` (Windows) for both apps and starts each packaged app once with an empty home folder. Without certificates the Mac and Windows files carry UNSIGNED in their names.
- Fonts for all four languages travel with the apps. Icons for every system. 949 places without internet, and typed coordinates in the Workbench.
- The macOS menu bar shows an icon, not text (limit of the tray API).

**Text that nobody has reviewed yet** is marked in the data and says so on screen, in one shared place (`ReviewNote`, `RulesNote` in the app sources). Approvals are recorded in `content/src/approved.json`.

## Needs a person (cumulative)

- Jagannatha Hora hand checks: `docs/methods/jhora-checklist.md`.
- Verify every citation chapter and verse in `content/yogas.json` (all unverified).
- Review sheets for the next two points are ready to print in `docs/review/`.
- The greeting cards: `docs/review/7-greetings.html`.
- Review of all interpretive text (English, Hindi: `review: pending`); native-speaker review for Bengali and Odia (`native-pending`).
- Check the matching tables and Lal Kitab pakka ghar against a printed source.
- Supply the Lal Kitab varshfal table.
- Holika Dahan 2026 check (D-003); the four dates of 2027 where traditions differ, and Holi after them (D-014); Pitru Paksha fallback decision (D-008); update PLAN §8 ingress figures.
- Review of the 361 term definitions and 37 checklists (English, Hindi), and native-speaker writing and review of all Bengali and Odia text beyond the prototype's labels.
- Site: the list of old WordPress URLs is missing; `site/redirects/old-urls.csv` has a TODO header and two rows. The domain `shreemathibaliga.com` is taken from PLAN_site_growth: confirm it. Telemetry is off (the footer privacy line says so). Bengali and Odia pages fall back to English with a notice until native text exists.
- Lighthouse accessibility score (95) has not been measured, only axe-core: see Phase 5 row.
- macOS and Windows: certificates for signing and notarising, then one real computer of each kind (`docs/release.md`).
- Android: the upload key secrets, a Play Console account and a public address for the privacy policy (`docs/release.md`, `store/README.md`), then `DEVICE_CHECKS.md` on a phone.
- iPhone and iPad: an Apple Developer membership, the identifiers and the App Group, and the answer about encryption in App Store Connect (`docs/release.md`).
- Decide whether the desktop apps are sold, at what price and how. If they are: generate the licence key pair and put the public key in `Licensing.PUBLIC_KEY_BASE64`; the 14-day trial and the licence screen appear with it.
- Her review of the East Indian chart (`docs/methods/chart-styles.md`), of the app interface strings (`content/apps.json`, `review: pending`), and Bengali and Odia text for all of them (the apps show English with a notice until then).
- SQLCipher storage for the Workbench (the encrypted file is the working implementation).
- Run Lighthouse on the site (axe-core passes; Lighthouse would not start in the container).

## Known differences (summary; full text in `docs/methods/known-differences.md`)

- D-001 Slow-planet sign changes near a station: 6 Saturn and 5 Jupiter events miss the time tolerance by minutes to hours, with implied position error under 1 arcminute.
- D-002 Prototype Moon longitude is close to its limit; D-003 Holika Dahan 2026 suspected, not checked; D-004 features not in the prototype; D-005 fixed time zone offsets in the prototype.
- D-006 True Chitrapaksha ayanamsa fit 21 arcseconds; D-007 true node 0.89 arcminute from Swiss; D-008 Pitru Paksha tithis that never touch Aparahna (fallback to be decided); D-009 new moon instants; D-010 lagna and cusps 0.41 to 0.49 arcminute.
- D-011 Phase 3 items with no reference values (Shadbala, Bhava bala, Vimshopaka, yogas, matching tables, Lal Kitab): internal consistency only.
