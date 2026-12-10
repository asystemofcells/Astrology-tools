# Content

Everything a person reads in an app or on the site comes from here, keyed by id, in English (`en`), Hindi (`hi`), Bengali (`bn`) and Odia (`or`).

| File | What | Source |
|---|---|---|
| `guide.json` | The 19 guide entries: what it is, what the tradition says, how common, myths, warning signs, what to ask, sources | converted from the prototype by `tools/content/convert_prototype.js` |
| `ui.json` | Interface strings (108) | same |
| `names.json`, `observances.json` | Names of panchang terms and observances | same |
| `checklists.json` | A checklist per observance (30). The 15 added in this build are in `src/checklists_extra.json` | prototype plus `src/` |
| `terms.json` | 361 entries, one for every technical term the apps display (grahas, signs, nakshatras, houses, dashas, vargas, strengths, matching, muhurta, and the 82 yogas) | `src/terms.py` |
| `yogas.json` | 82 yoga rules as data with citations (all `verified:false`) | `src/yogas.py` |
| `index.json` | Retrieval index: normalised aliases plus a small multilingual vector index | `tools/content/build_index.py` |

## Review state
Every entry carries `review`. English and Hindi are `pending` (Shashwata R. Baliga's review). Bengali and Odia are `native-pending`: where the prototype supplied a Bengali or Odia string it is kept, otherwise the app falls back to English and shows the fallback. No Bengali or Odia interpretive text has been written without a native speaker.

## Rules kept
- No generated text in the retrieval index: it is built only from the authored titles, aliases and one-line descriptions. The vectors are hashed character 3-grams (deterministic, no model download, any script). A learned multilingual model can replace them behind the same file format (the `method` field names the scheme).
- Entries do not predict death, illness or disaster. Where the tradition does, the entry says what the tradition claims and that it is a claim.
- Guide entries keep the prototype's structure. `myths`, `ask`, `flags` and `stat` are present where the prototype had them and are not invented where it did not.

## Build and gate
```bash
node tools/content/convert_prototype.js
python3 content/src/terms.py
python3 content/src/yogas.py && python3 tools/port/embed_json.py
python3 tools/content/build_index.py
python3 tools/content/check.py        # the Phase 4 gate
python3 tools/content/test_search.py
```
The gate fails if any grahas, dignities, signs, nakshatras, tithis, karanas, weekdays, yogas, kootas, poruthams, choghadiya names, vargas D1 to D60, strength components or other displayed term read from the engine sources has no entry, or an observance has no checklist.
