# Handover

For the next person (or session) taking this over. Read `docs/PLAN.md` first, then `STATUS.md` (what is done, what is not, what needs a person).

## What is where
| Folder | What |
|---|---|
| `engine/` | Kotlin Multiplatform calculation engine (JVM and JS). Ephemeris is a Kotlin port of astronomy-engine (MIT). All panchang, charts, dashas, strengths, yogas, matching, muhurta. |
| `tools/fixtures/`, `fixtures/` | Python scripts using Swiss Ephemeris (development only, never shipped) that generate the expected values the engine is tested against. |
| `reference/` | The earlier JavaScript prototype, used as a second source of expected values. |
| `content/` | Everything that is words: guide, terms, interface strings, checklists, retrieval index. English and Hindi drafted (`review: pending`); Bengali and Odia `native-pending`. |
| `site/` | Astro static site, online tools, widget, accuracy page. Uses the engine compiled to JavaScript. |
| `apps/shared` | App logic with no screens: almanac, reminders, people, checklists, search, licence check, encrypted chart vault, panels, report model, workbench model. |
| `apps/ui` | The one theme file, day line, components and screens, for the desktop apps and the phone alike. `src/desktop` holds what only a computer has. |
| `apps/panchang`, `apps/workbench` | The two desktop apps. |
| `apps/android` | Free Android app: a separate Gradle build that compiles the shared screens. |
| `apps/packaging` | Icons (one script draws all of them), installers for the three desktop systems, and a script that starts a packaged app once. |
| `store/` | Play listing, privacy policy text, answers for Play's forms, graphics. |
| `docs/review/` | Printable review sheets and the list of missing Bengali and Odia text, made by `tools/content/make_review.py`. |
| `licensing/` | Ed25519 key generation and licence issuing scripts. |
| `docs/methods/` | One page per method, with tolerances and known differences. |

## How to check everything
```
./gradlew :engine:jvmTest :apps:shared:test :apps:ui:test :apps:panchang:test :apps:workbench:test
python3 tools/content/check.py && python3 tools/content/test_search.py && python3 tools/content/make_review.py --check
cd apps/android && ../../gradlew :app:lintRelease :app:bundleRelease       # needs the Android SDK
scripts/ci-emulator.sh 36                                                 # needs Linux with KVM
node site/scripts/check-engine-js.mjs && node site/scripts/check-build.mjs && node site/scripts/axe-a11y.mjs
```
Screenshots of every desktop screen in four languages are written to `apps/*/build/screens` by the tests.

## Rules that must not be broken
- Expected values come from the fixture generators or the prototype, never typed by hand. A tolerance is never loosened to make a test pass: fix the code, or record the difference and its cause in `docs/methods/known-differences.md`.
- `pyswisseph` only in `tools/fixtures/`. No code from Maitreya, Jagannatha Hora or any GPL/AGPL project.
- No network calls, accounts, analytics or advertising in any app. A test scans the app sources for networking APIs.
- The name appears only through `BRAND_NAME` (and `{brand}` in content).
- Text that nobody has reviewed says so on screen. Only an entry in `content/src/approved.json` removes the note.
- Files in `apps/ui/src/main` must stay free of desktop-only and Android-only calls: both builds compile them.
- Kotlin stays at 2.0.21 with Compose 1.7 in both builds until they are raised together, and `kotlin-js-store/yarn.lock` with them.
- No generated text in the retrieval index. "Ask what this means" only retrieves.
- Default report templates contain no prediction of death, illness or disaster (tested in four languages).

## Decisions that are the owner's
- Whether the desktop apps are sold at all, at what price, and how to take payment, and how licence files reach buyers.
- The domain and host (the brief and `PLAN_site_growth.md` name `shreemathibaliga.com`).
- Which ayanamsa and festival rules are the default, where schools differ (`docs/methods/festivals.md`, `known-differences.md`).
- Whether to build the Workbench Android version and the later Workbench stages (not built, per the brief).

## People needed
Her: review of all English and Hindi interpretive text; the yoga citations; the matching tables and Lal Kitab pakka ghar against a printed source; the Lal Kitab varshfal table; Jagannatha Hora hand checks (`docs/methods/jhora-checklist.md`); the East Indian chart layout.
Native speakers: Bengali and Odia text.
An Android phone, a Mac and a Windows machine for the checks in `DEVICE_CHECKS.md`, and the accounts in `docs/release.md`.
