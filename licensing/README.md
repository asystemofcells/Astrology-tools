# Licensing

Offline, no accounts, no server. A licence is a small JSON file signed with an Ed25519 private key that only the publisher holds. The apps contain the public key and check the signature on the device. The paid apps (Panchang desktop, Jyotish Workbench) run a 14-day trial first; the free Android app has no licence.

## Format (version 1)

```json
{ "v": 1, "product": "workbench", "holder": "Ananya Sharma", "issued": "2026-12-10", "expires": "", "sig": "<base64>" }
```

- `product`: `panchang`, `workbench`, or `bundle` (valid for both).
- `expires`: an ISO date, or empty for a licence with no end.
- `sig`: base64 Ed25519 signature over the UTF-8 text `shashwata-licence-v1\n<product>\n<holder>\n<issued>\n<expires>` (newline-separated, no trailing newline).
- Changing any field, the holder's name included, invalidates the signature. The app shows the holder's name on screen so a shared file is visibly someone else's.

Verification is `Licensing.verify` in `apps/shared` (JDK `Ed25519`). With no public key set (the repository ships with an empty one) every licence is rejected, so a build made before the key is generated cannot be unlocked by accident.

## Trial

The first time the app asks for its status it stores the date. The trial lasts 14 days from that date (`Licensing.TRIAL_DAYS`). It is a courtesy, not copy protection: a person who clears the app's settings file gets another 14 days. Nothing is checked online; that is the price of having no server.

## Steps

1. `licensing/keygen.sh` writes `private.pem` and `public.b64` into `~/.shashwata-licensing/` (it refuses to write inside this repository). **Back up `private.pem` offline.** If it is lost, no new licences can be issued for builds that carry the old public key; if it leaks, anyone can issue licences.
2. Paste the contents of `public.b64` into `Licensing.PUBLIC_KEY_BASE64` (`apps/shared/.../Licence.kt`) and rebuild every app.
3. For each purchase: `licensing/issue.sh workbench "Holder Name" > holder.json`, and send `holder.json` to the buyer. In the app: Licence, paste the file's text, enter.
4. `.gitignore` excludes `licensing/private*` and `*.pem`; a test (`LicensingScriptsTest.noPrivateKeyIsCommitted`) fails if one appears in the tree.

While `Licensing.PUBLIC_KEY_BASE64` is empty, as it is now, the apps work in full, start no trial and show no licence screen.

Payment is not part of this repository. How a buyer pays and how the file reaches them is a decision for the publisher: see `docs/handover.md`.
