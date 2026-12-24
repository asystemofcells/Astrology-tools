# Chart file format

The Workbench imports and exports charts as one JSON file. The format is a contract: other tools can write it, and a file exported today must open in every later version.

```json
{
  "format": "shashwata-charts",
  "version": 1,
  "charts": [
    { "id": "1", "name": "Example", "y": 1990, "m": 5, "d": 17, "hh": 6, "mm": 30, "ss": 0,
      "placeName": "Delhi", "lat": 28.61, "lon": 77.21, "tz": "Asia/Kolkata", "notes": "", "group": "" }
  ]
}
```

- Time is **local civil time at the place** with an IANA zone id; the engine resolves the offset for that date (see `time.md`), so a birth in 1945 uses the offset in force then.
- `lat` is north-positive, `lon` east-positive, both in degrees. `notes` and `group` are free text and optional.
- `time` is optional: `exact` (the default), `about` or `unknown`. With `about`, `give` is how many minutes it may be off. With `unknown`, houses, divisional charts and everything else that needs a lagna are left out and the chart is counted from the Moon.
- `opened` is optional: when the chart was last opened, in milliseconds. It only sorts the list.
- Unknown fields are ignored on import. A different `format`, a `version` other than 1, or an impossible date or place is refused with a plain message naming the chart.
- An example that the tests parse is in `chart-format.example.json`.

## Storage at rest

`EncryptedVault` keeps the same JSON sealed with AES-256-GCM. The key comes from the passphrase by PBKDF2-HMAC-SHA256, 210 000 rounds, with a random 16-byte salt; a random 12-byte nonce is used for each save. File layout: `SHV1`, salt, nonce, ciphertext with tag. A wrong passphrase fails the tag and is reported as such; the passphrase is never stored, so a forgotten one cannot be recovered.

A backup made in the app is this same sealed file under the passphrase in use that day. Android and the desktop use the system's own AES and PBKDF2; iPhone and Ubuntu Touch use `SoftCrypto`, written in Kotlin, and `SoftCryptoTest` checks that both give the same bytes, so one file opens everywhere. Before each save the file as it was is kept beside it as `.bak`.

The brief names SQLDelight with SQLCipher. The encrypted file sits behind the `ChartStore` interface and is what ships; it works unchanged on every system. Recorded in STATUS.md.