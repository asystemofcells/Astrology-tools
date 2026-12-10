# Shashwata R. Baliga Jyotish: direction and plan

Status: direction set December 2026. Review once a year. Sections 1 to 3 are meant to stay fixed; sections 4 onward are expected to change.

Open item before anything ships: the spelling of her name as the brand (Shashwata, Shashvata or Shreemathi). It is held in one constant, `BRAND_NAME`, everywhere. This document uses "Shashwata R. Baliga".

## 1. Purpose

Remove the fear and suspense around astrology. Tell people plainly what it is, how each claim is calculated and how common it is, then leave them free to accept it or reject it.

The practice earns its living from consultations. Everything else exists to build her name and to make the purpose real.

## 2. Principles that do not change

1. **Explain before predicting.** Every term has a plain meaning, a source text, a note on how common it is, and a note on where schools disagree.
2. **No fear.** No prediction of death, illness or disaster. No remedy sold against a threat. No deadlines.
3. **Belief is optional.** The site and the software say that astrology is a tradition of interpretation, not a science. They serve believers and sceptics alike.
4. **Checkable calculations.** Every calculation has a published method and test charts. Accuracy against other software is published, including where we differ.
5. **Private.** No account. Birth details and charts stay on the person's device.
6. **Pay once, fair price.** No subscription, no advertising, no dark patterns.
7. **Her name means her review.** No interpretive text ships until she has approved it.
8. **It must outlive its maintainer.** Documented methods, open file formats, test fixtures in the repository. Someone else must be able to pick it up.

## 3. The three layers

| Layer | What | Role |
|---|---|---|
| Consultations | Her time, booked by WhatsApp request | Income |
| Free education | Website, guide, free online tools, free Android app | Trust and reach; where the fear is removed |
| Tools for astrologers | Jyotish Workbench, Panchang for desktop | Her name among astrologers; small steady revenue |

Maintained by Madhav Baliga. Owned by her and sold under her name alone.

## 4. Products

| Product | Platforms | Price | Audience |
|---|---|---|---|
| Website | Web, 4 languages (en, hi, bn, or) | Free | Public and clients |
| Online tools | Web | Free | Public |
| Android app | Android | Free | Public and clients |
| Panchang for desktop | macOS, Linux, Windows | ₹999 / US$10.99 once | Households, astrologers |
| Jyotish Workbench | macOS, Linux, Windows, Android | ₹999 / US$10.99 once | Astrologers, students |

Notes:
- She works on an Android phone today (Drik Panchang, a Hindu calendar app and a kundli app). The Workbench therefore also builds for Android, so she is its first tester on the device she already uses.
- Defaults follow what she already trusts: Lahiri ayanamsa, Drik conventions, North Indian chart first.
- Lal Kitab is a module inside the Workbench, not a separate product.
- There is one public app, not one per generation. Depth is a setting: a calm daily view by default, traditional detail one step deeper.

## 5. Free online tools

Live in the prototype:
- Look up a term (guide search)
- Today's Panchang for a city
- Coming festival and vrat dates with checklists
- Birth star, Moon sign and Vimshottari periods
- Pitru Paksha dates by city
- Sade Sati check
- Rahu Kaal for the week
- Eclipse visibility by city

To add:
- Tithi anniversary finder (a death or birth tithi mapped to this year's civil date)
- Embeddable "Today's Panchang" widget with a link back (the main inbound-link tool)
- Basic kundali (D1, D9) as a taste of the Workbench
- Ashtakoot matching with the score explained line by line
- Muhurta day view

## 6. Workbench roadmap: past Jagannatha Hora in stages

Each stage ships only when its output agrees with the reference set (section 8).

**Stage 1, launch: the daily core**
- Charts D1 to D60; North, South and East Indian styles
- Lagna, bhava (whole sign, equal, Sripati, KP/Placidus)
- Vimshottari to five levels; Yogini; Ashtottari
- Ashtakavarga (bhinna, sarva, reductions)
- Shadbala and Bhava bala
- Common yogas with source citation
- KP basics: sub-lords, significators
- Ashtakoot and Dashakoot matching
- Transits, Sade Sati, eclipses
- Panchang and muhurta
- Lal Kitab chart and varshfal
- PDF reports in four languages
- Chart library with local, encrypted storage

**Stage 2, year 1: the schools**
- Jaimini: chara karakas, arudhas, argala, rashi drishti, Chara and Narayana dasha
- Kalachakra, Shoola, Sudasa and other dashas
- Full KP: ruling planets, horary by number
- Tajika varshaphal: muntha, sahams, Tajika yogas
- Prashna
- Muhurta finder with rule sets
- Move the ephemeris to NASA JPL DE files read directly

**Stage 3, year 2: the long tail**
- The remaining dashas found in Jagannatha Hora
- Special lagnas, upagrahas, sahams in full
- Sarvatobhadra, Sudarshana, Kota and other chakras
- Tithi pravesha, rectification aids
- Custom ayanamsas; Surya Siddhanta option
- Custom varga definitions

**Stage 4, year 3 on: depth nobody else offers**
- Base rates: for any yoga or combination, how often it occurs across a large generated set of charts
- Rules engine: every rule is a readable file that cites its text; users can add their own
- Research mode: search a chart library for combinations
- Regional schools: Lal Kitab in full, Nadi, Kerala, Bengali and Odia panjika conventions
- Reports reviewed by her in all supported languages
- Scripting interface

Stage 4 is where the purpose becomes a feature. "This yoga appears in one chart in four" does more against scare-selling than a disclaimer.

## 7. Technical direction

- **One engine, written once.** Kotlin Multiplatform. Shared by the Android app, the Workbench and the desktop Panchang.
- **Website engine.** The verified JavaScript engine from the prototype stays the website's engine and the reference implementation until the Kotlin engine can compile to the web.
- **Ephemeris.** Launch on the MIT-licensed astronomy-engine (about one arcminute). Move to NASA JPL DE files, read directly, in stage 2. Swiss Ephemeris is used only as a development-time test oracle and is never shipped.
- **No reuse of GPL code.** Maitreya is a test reference only.
- **Storage.** Local, encrypted, with an open documented export format.
- **Licensing.** Offline licence keys verified with a public key. No licence server.
- **Explainer.** Retrieval over the guide first. A small on-device model later, gated by an evaluation set. It explains; it does not predict.
- **Telemetry.** Website only: anonymous, no cookies, no identifiers, no birth data, no typed text. None in any app.

## 8. Accuracy policy

- A fixed reference set of charts covers 1900 to 2100, high latitudes, both hemispheres, time zone edge cases and boundary cases.
- Every calculation is compared against Swiss Ephemeris-based fixtures automatically, and against Jagannatha Hora by hand for a sample.
- Tolerances are written down per calculation. A difference outside tolerance blocks release.
- Results, including known differences and why, are published on the site's method pages.

Verified so far (prototype engine):
- Pitru Paksha days, Indore and Houston: 16 of 16 match Drik Panchang
- Saturn sign changes: within 2.2 hours of Swiss Ephemeris
- Jupiter sign changes: within 1.1 hours
- Rahu sign changes: within one minute

## 9. Documentation policy

No feature is done until it has:
1. A method page: what is calculated, the formula or procedure, the source text, the conventions chosen and the alternatives
2. Test fixtures with expected values
3. A user-facing explanation in plain words
4. An entry in the changelog

Architecture decisions are recorded as short dated notes in `docs/decisions/`.

## 10. Website and traffic

See `PLAN_site_growth.md` for the migration off WordPress, the search plan, inbound links, the business profile and telemetry design. Additions since:
- Software pages, method pages and an accuracy page are public marketing as well as documentation.
- A "What astrology is, and what it is not" page is linked from the home page and the footer.

## 11. Business notes

- Revenue from software is expected to be small. The goal is her name.
- Payment provider, tax registration and who receives the income are decisions for an accountant.
- macOS distribution needs an Apple Developer account for notarisation.
- Support requests come to Madhav, not to her.

## 12. Things only she can decide

- The wording of the consultation principles and of the gemstone and Kaal Sarp guide pages
- Her real consultation hours (the site shows placeholders)
- Whether to publish testimonials, each with the person's permission
- Sign-off on every interpretive text and translation

## 13. Annual review

Each year, check:
- Are the principles in section 2 still being kept?
- Top guide topics (what people are worried about)
- WhatsApp requests by source: site, Android app, software
- Software: licences sold, support load, accuracy issues reported
- Which roadmap stage is complete, and what moved
