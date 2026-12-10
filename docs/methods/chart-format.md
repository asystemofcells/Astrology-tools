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
- Unknown fields are ignored on import. A different `format`, a `version` other than 1, or an impossible date or place is refused with a plain message naming the chart.
- An example that the tests parse is in `chart-format.example.json`.

## Storage at rest

`EncryptedVault` keeps the same JSON sealed with AES-256-GCM. The key comes from the passphrase by PBKDF2-HMAC-SHA256, 210 000 rounds, with a random 16-byte salt; a random 12-byte nonce is used for each save. File layout: `SHV1`, salt, nonce, ciphertext with tag. A wrong passphrase fails the tag and is reported as such; the passphrase is never stored, so a forgotten one cannot be recovered.

The brief names SQLDelight with SQLCipher. Neither can be built here (no Android SDK, no native SQLCipher), so storage sits behind the `ChartStore` interface and the encrypted-file implementation is what ships and is tested. Swapping in SQLCipher changes one class. Recorded in STATUS.md.
