# Site

Astro, static output, four languages (`/`, `/hi/`, `/bn/`, `/or/`), no server, no cookies, no analytics, no third-party requests (fonts are self-hosted).

```bash
cd site
npm install
npm run build        # builds the engine bundle, copies content and docs into src/data, then astro build
npm test             # gate checks on dist/: 360 px, four languages, dates vs fixtures, tools, redirects, no third-party requests
node scripts/check-engine-js.mjs   # the JavaScript engine against fixtures/panchang.json
LIGHTHOUSE=/tmp/lh node scripts/lighthouse-a11y.mjs   # needs: npm i --prefix /tmp/lh lighthouse
```

## How it fits together
- **Engine.** The tools run the same Kotlin engine as the apps, compiled to JavaScript (`engine/src/jsMain/.../JsApi.kt`, `ShashwataEngine`). `scripts/build-engine.mjs` bundles it with `@js-joda` (time zones) into `public/engine.js`.
- **Content.** `../content/*.json` is copied into `src/data` by `scripts/prepare-data.mjs`; `docs/methods/*.md` is rendered into method pages; `fixtures/reference/diff-summary.json` and the engine check feed the accuracy page.
- **Theme.** One file: `src/styles/theme.css`. Brand name: one constant, `src/brand.ts` (`BRAND_NAME`).
- **Pages.** `src/pages/[...slug].astro` builds every route for every language from `src/lib/routes.ts`.
- **Widget.** `public/widget.js` (one script tag, no iframe). Documented on `/tools/widget/`.
- **Redirects.** `redirects/old-urls.csv` becomes `public/_redirects` (format: `old new 301`, understood by Netlify and Cloudflare Pages; other hosts need the same rows in their own format). **The list of old WordPress URLs was not supplied: TODO in `STATUS.md`.**
- **Telemetry.** Disabled (`TELEMETRY_ENABLED = false` in `src/lib/site.ts`). The footer says what is true in each state. The hook is not implemented beyond the flag because no collector exists.
- **Booking.** A WhatsApp request to +91 93010 34842, built in the browser. No backend, no payment.
