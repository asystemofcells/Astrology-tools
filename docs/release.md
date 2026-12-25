# Release: build, sign, notarise, publish

What can be done from this repository, and what needs an account, a certificate or a person. Nothing in this repository holds a secret.

## 0. Before any release
1. `./gradlew :engine:jvmTest :apps:shared:test :apps:ui:test :apps:panchang:test :apps:workbench:test` all pass.
2. `python3 tools/content/check.py` and `python3 tools/content/test_search.py` pass.
3. Selling the desktop apps is not decided. While `Licensing.PUBLIC_KEY_BASE64` is empty the apps work in full, start no trial and show no licence screen. To sell: run `licensing/keygen.sh`, put the public key there and rebuild; the 14-day trial and the licence screen then appear. Do this before giving out a build that is meant to be paid for: a copy without the key never asks.
4. Fonts travel with the apps: Newsreader, Hanken Grotesk, Noto Sans Devanagari, Bengali and Oriya, all SIL Open Font License, with their licence files beside them in `apps/ui/src`. The apps list them under About.
5. Review status in `STATUS.md`: interpretive text is `review: pending` until she has read it, and the apps say so. The sheets are in `docs/review/`.

## 1. Site (`site/`)
- Build: `cd site && npm ci && node scripts/build-engine.mjs && node scripts/prepare-data.mjs && npx astro build` (needs the engine built first: `./gradlew :engine:jsBrowserProductionLibraryDistribution`). Output: `site/dist`, static files only.
- Publish: any static host. **Needs:** the domain (`shreemathibaliga.com` is taken from `PLAN_site_growth.md`: confirm), DNS access, a host account (Cloudflare Pages, Netlify or similar). `site/public/_redirects` is generated from `site/redirects/old-urls.csv`; **the old WordPress URL list is still missing**, so the redirect map has two rows.
- Checks to run first: `node site/scripts/check-build.mjs`, `node site/scripts/axe-a11y.mjs`, and Lighthouse (`site/scripts/lighthouse-a11y.mjs`) on a machine where it starts.

## 2. Android (free app, `apps/android/`)
In order:
1. **Upload key.** Once, on your own computer: `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000`. Keep the file and its passwords in two safe places. Google holds the final signing key (Play App Signing); this one only proves that uploads are yours.
2. **Secrets.** GitHub, repository Settings, Secrets and variables, Actions: `ANDROID_KEYSTORE_BASE64` (the file, base64 encoded), `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
3. **Build.** Actions, "Signed release (Play upload)", Run workflow. The artifact `panchang-release-signed` holds the `.aab` for Play and an `.apk` for your own phone. Without the secrets the same run gives files named UNSIGNED, which Play refuses.
4. **Check** on a phone: `DEVICE_CHECKS.md`.
5. **Play Console.** Create the app, copy the listing and the answers from `store/`, put the privacy policy at a public address, upload the `.aab` to internal testing first. A personal developer account created after November 2023 needs a closed test with 12 testers for 14 days before production.
6. Every later upload needs a higher version: `app.version` in `gradle.properties`, one number for every system. The application ID can never change after the first upload.

CI proves each push: build, lint, and both the tests and the shrunk release build on Android 8 and Android 16 emulators.

## 3. macOS (Panchang, Workbench)
- CI builds both `.dmg` files twice, for Apple silicon and for Intel, and starts each app once. Without a certificate their names end in UNSIGNED: macOS then refuses to open the app on a double click, and the person has to allow it in System Settings, Privacy and Security. Fine for testing, not for giving to customers.
- **To sign:** an Apple Developer Program membership and a "Developer ID Application" certificate. Save the secrets with `scripts/set-secrets.sh`; the next build is signed, notarised and stapled. That path has not been run, because there is no certificate.
- The menu-bar item is a drawn icon with the tithi number (Compose's tray API cannot set menu-bar text); the tooltip and menu carry the full tithi and nakshatra.

## 4. Windows
- CI builds both `.msi` files and starts each app once. Without a certificate their names end in UNSIGNED and SmartScreen warns.
- **To sign:** a code-signing certificate as a `.pfx`, saved with `scripts/set-secrets.sh` (`WIN_CERT_PFX_BASE64`, `WIN_CERT_PASSWORD`). Newer certificates live on a hardware key or in Azure Trusted Signing and cannot be exported; the signing step in `apps/packaging/build-windows.ps1` then has to be changed for that service. Not run, because there is no certificate.

## 5. Linux
- `apps/packaging/build-linux.sh panchang|workbench` puts a `.tar.gz` (unpack and run) and a `.deb` in `dist/`, each with a SHA-256 file. CI builds both and starts the app under a virtual display. Linux packages are not signed.
- Some desktops have no system tray; the app then opens as a normal window.

## 6. iPhone and iPad (`apps/ios`)
CI builds both apps for the simulator, runs the widget test and walks through the app. To put them on a phone or in the App Store, in order:
1. An Apple Developer Program membership (yearly fee).
2. In the developer account: the identifiers `app.shashwata.panchang`, `app.shashwata.panchang.today` (the widget) and `app.shashwata.workbench`, and the App Group `group.app.shashwata.panchang` on the first two. The Team ID goes into `apps/ios/project.yml`.
3. App Store Connect asks whether an app uses encryption. Panchang uses none of its own. The Workbench locks its chart file with standard AES. The answer is a legal statement, so it is the account holder's to give.
4. Archive in Xcode, TestFlight first, then `DEVICE_CHECKS.md`.

## 7. Ubuntu Touch (`apps/touch`)
`apps/touch/build-clicks.sh` makes four `.click` files: each app for 20.04 and 24.04. They can be installed by hand. OpenStore needs an account and the names `panchang.shashwata` and `workbench.shashwata`.

## 8. Selling and delivering licences
Outside this repository by decision (no payment integration). A workable manual flow: buyer pays by the publisher's chosen method; the publisher runs `licensing/issue.sh` and emails the file. See `licensing/README.md`.

## 9. After publishing
Keep the dated `STATUS.md`, tag the commit, store each build's SHA-256, and keep the private licence key and signing certificates in two offline places.
