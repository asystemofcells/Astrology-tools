# Site

Astro, static output, four languages (`/`, `/hi/`, `/bn/`, `/or/`), no server, no cookies, no analytics, no third-party requests (fonts are self-hosted). Node 22 is all it needs.

```bash
cd site
npm install
npm run build        # puts the engine in place and checks it, lays the site's wording over the shared content, then astro build
npm test             # needs playwright: 360 px, four languages, links, dates vs fixtures, tools, search, booking, redirects, no third-party requests
node scripts/axe-a11y.mjs      # accessibility, light and dark (needs axe-core)
node scripts/screenshots.mjs shots   # pictures of the main pages
node scripts/check-engine-js.mjs   # the JavaScript engine against fixtures/panchang.json
LIGHTHOUSE=/tmp/lh node scripts/lighthouse-a11y.mjs   # needs: npm i --prefix /tmp/lh lighthouse
```

The checks run on GitHub for every pull request (`.github/workflows/site-check.yml`).

## Changing the site
- **Wording.** `content/ui.json` (menus, home, booking, about), `content/guide.json` (the 19 topics), `content/pages.json` (longer pages), `content/tools.json` (tools). These are laid over the shared `../content`, which the apps also use, so a change here never changes the apps.
- **A page she has read.** Add its id to `approved` in `content/guide.json` for that language, and the draft note on the page goes away.
- **A blog post.** One Markdown file in `content/blog`; see the README there.
- **Her hours.** `content/hours.json`. Until `confirmed` is true the booking page asks for a part of the day.

## Cloudflare
A Worker that only serves files (`wrangler.jsonc`). In the dashboard: Workers & Pages, Create application, import this repository, root directory `site`, build command `npm run build`, deploy command `npx wrangler deploy`. Every push to the production branch then goes live by itself. `public/_headers` and the generated `_redirects` go up with the files. The domain is attached in the dashboard, under the Worker's Domains.

## How it fits together
- **Engine.** The tools run the same Kotlin engine as the apps, compiled to JavaScript (`engine/src/jsMain/.../JsApi.kt`, `ShashwataEngine`). The bundle is committed in `vendor/`, so the site builds without Kotlin or Java; `scripts/build-engine.mjs --update` renews it after a change in `engine/`, and the Build workflow fails when that was forgotten.
- **Content.** `../content/*.json` is copied into `src/data` by `scripts/prepare-data.mjs`; `docs/methods/*.md` is rendered into method pages; `fixtures/reference/diff-summary.json` and the engine check feed the accuracy page.
- **Theme.** One file: `src/styles/theme.css`. Brand name: one constant, `src/brand.ts` (`BRAND_NAME`).
- **Pages.** `src/pages/[...slug].astro` builds every route for every language from `src/lib/routes.ts`.
- **Widget.** `public/widget.js` (one script tag, no iframe). Documented on `/tools/widget/`.
- **Redirects.** `redirects/old-urls.csv` becomes `public/_redirects` (format: `old new 301`, read by Cloudflare). The list was collected from search results on 23 December 2026, so check it against a WordPress export when there is one.
- **Telemetry.** Disabled (`TELEMETRY_ENABLED = false` in `src/lib/site.ts`). The footer says what is true in each state. The hook is not implemented beyond the flag because no collector exists.
- **Booking.** A WhatsApp request to +91 93010 34842, built in the browser. No backend, no payment.
