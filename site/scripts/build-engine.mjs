// Puts the browser engine at public/engine.js, which exposes the global `ShashwataEngine`.
// If the Kotlin engine has just been built (./gradlew :engine:jsBrowserProductionLibraryDistribution) it is bundled afresh with its
// two npm dependencies. Otherwise the committed bundle in vendor/engine.js is used, so the site can be built on a host that has Node
// and no Kotlin or Java (Cloudflare). After changing engine/, run the Gradle task above and then `node scripts/build-engine.mjs --update`.
// `--check` fails when engine/ has changed since the bundle was committed. It compares a fingerprint of the source, kept in
// vendor/engine-source.sha256, because two Kotlin builds of the same source are not the same file.
import { build } from 'esbuild';
import { createHash } from 'node:crypto';
import { existsSync, writeFileSync, mkdirSync, statSync, copyFileSync, readFileSync, readdirSync } from 'node:fs';
import { resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
const here = dirname(fileURLToPath(import.meta.url));
const root = resolve(here, '..', '..');
const dist = resolve(root, 'engine/build/dist/js/productionLibrary/astrology-tools-engine.js');
const vendor = resolve(here, '../vendor/engine.js'), out = resolve(here, '../public/engine.js');
const print = resolve(here, '../vendor/engine-source.sha256');
const fingerprint = () => { const h = createHash('sha256'); for (const d of ['commonMain', 'jsMain']) { const at = resolve(root, 'engine/src', d); for (const f of readdirSync(at, { recursive: true }).map(String).sort()) if (statSync(resolve(at, f)).isFile()) h.update(`${d}/${f}\n`).update(readFileSync(resolve(at, f))); } return h.digest('hex'); };
if (process.argv.includes('--check') && readFileSync(print, 'utf8').trim() !== fingerprint()) { console.error('engine/ has changed since site/vendor/engine.js was made. Build the engine, then run: node scripts/build-engine.mjs --update'); process.exit(1); }
mkdirSync(resolve(here, '../public'), { recursive: true });
if (existsSync(dist)) {
  const entry = resolve(here, '.engine-entry.js');
  writeFileSync(entry, `import '@js-joda/timezone';\nconst E = require(${JSON.stringify(dist)});\nglobalThis.ShashwataEngine = E.app.shashwata.engine.ShashwataEngine;\n`);
  await build({ entryPoints: [entry], bundle: true, minify: true, format: 'iife', target: 'es2020', outfile: out, nodePaths: [resolve(here, '../node_modules')], logLevel: 'warning', legalComments: 'none' });
  if (process.argv.includes('--update')) { copyFileSync(out, vendor); writeFileSync(print, fingerprint() + '\n'); }
} else copyFileSync(vendor, out);
console.log(`public/engine.js ${(statSync(out).size / 1024).toFixed(0)} KB, ${existsSync(dist) ? 'built from engine/' : 'from vendor/'}`);
