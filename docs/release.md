# Release: build, sign, notarise, publish

What can be done from this repository, and what needs an account, a certificate or a person. Nothing in this repository holds a secret.

## 0. Before any release
1. `./gradlew :engine:jvmTest :apps:shared:test :apps:ui:test :apps:panchang:test :apps:workbench:test` all pass.
2. `python3 tools/content/check.py` and `python3 tools/content/test_search.py` pass.
3. Generate the licence key (`licensing/keygen.sh`), put the public key in `Licensing.PUBLIC_KEY_BASE64`, rebuild. A build with the empty key accepts no licence.
4. Fonts: Newsreader, Hanken Grotesk, Noto Sans/Serif (Devanagari, Bengali), Noto Sans Oriya are open-licence (SIL OFL). The desktop apps currently use the system serif and sans-serif; to bundle the fonts, add the `.ttf` files under `apps/ui/src/main/resources/fonts/` and load them in `Theme.kt`. The site already self-hosts them through `@fontsource`.
5. Review status in `STATUS.md`: interpretive text is `review: pending` until she has read it.

## 1. Site (`site/`)
- Build: `cd site && npm ci && node scripts/build-engine.mjs && node scripts/prepare-data.mjs && npx astro build` (needs the engine built first: `./gradlew :engine:jsBrowserProductionLibraryDistribution`). Output: `site/dist`, static files only.
- Publish: any static host. **Needs:** the domain (`shreemathibaliga.com` is taken from `PLAN_site_growth.md`: confirm), DNS access, a host account (Cloudflare Pages, Netlify or similar). `site/public/_redirects` is generated from `site/redirects/old-urls.csv`; **the old WordPress URL list is still missing**, so the redirect map has two rows.
- Checks to run first: `node site/scripts/check-build.mjs`, `node site/scripts/axe-a11y.mjs`, and Lighthouse (`site/scripts/lighthouse-a11y.mjs`) on a machine where it starts.

## 2. Android (free app, `apps/android/`) — not built here
- **Needs:** Android SDK, a Google Play Console account (one-time fee), an upload keystore (generate with `keytool`; keep it offline and backed up; Play App Signing holds the release key).
- Build: `cd apps/android && ./gradlew :app:bundleRelease`, run `connectedDebugAndroidTest` on an emulator first. Expect compile fixes: the code was written without the SDK.
- Play listing: declare no data collected, no ads; the manifest has no INTERNET permission, which the instrumented test checks.

## 3. macOS (Panchang, Workbench)
- **Needs:** a Mac, an Apple Developer Program membership, a "Developer ID Application" certificate in the Mac's keychain, an app-specific password for notarisation.
- `MACOS_SIGN_IDENTITY="Developer ID Application: Name (TEAMID)" APPLE_ID=… APPLE_TEAM_ID=… APPLE_APP_PASSWORD=… apps/packaging/build-macos.sh panchang` (and `workbench`). The script builds the `.dmg`, signs, submits to `notarytool`, staples. Without the variables it builds an unsigned `.dmg` and says so. **Not run here** (no Mac).
- The menu-bar item is a drawn icon with the tithi number (Compose's tray API cannot set menu-bar text); the tooltip and menu carry the full tithi and nakshatra.

## 4. Windows
- **Needs:** Windows, WiX Toolset 3.x, a code-signing certificate (OV or EV; or Azure Trusted Signing). Without one the `.msi` works but SmartScreen warns.
- `apps\packaging\build-windows.ps1 panchang` (and `workbench`). **Not run here.**

## 5. Linux
- `apps/packaging/build-linux.sh panchang|workbench`: app image (run in place), `.deb` if `dpkg-deb` and `fakeroot` exist, `.AppImage` if `appimagetool` exists. The app image was built and started under a virtual display here; the `.deb` and `.AppImage` steps were not exercised. Linux needs no signing; publish a SHA-256 next to the download.
- Some desktops have no system tray; the app then opens as a normal window.

## 6. Selling and delivering licences
Outside this repository by decision (no payment integration). A workable manual flow: buyer pays by the publisher's chosen method; the publisher runs `licensing/issue.sh` and emails the file. See `licensing/README.md`.

## 7. After publishing
Keep the dated `STATUS.md`, tag the commit, store each build's SHA-256, and keep the private licence key and signing certificates in two offline places.
