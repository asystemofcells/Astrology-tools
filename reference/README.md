# Reference prototype

The published website prototype and its verified JavaScript engine.

- `src/panchang.js`, `src/festivals.js`, `src/sky.js`: the engine (uses astronomy-engine, MIT, bundled as `src/astronomy.min.js`)
- `src/i18n.js`, `src/guide.js`, `src/pages.js`: strings and content in en, hi, bn, or
- `src/app.js`, `src/head.html`: the page
- `build.py`: joins `src/` into `index.html`

The engine files are UMD modules. In Node they need the `astronomy-engine` npm package installed.
