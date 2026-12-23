// Puts the browser engine at public/engine.js, which exposes the global `ShashwataEngine`.
// If the Kotlin engine has just been built (./gradlew :engine:jsBrowserProductionLibraryDistribution) it is bundled afresh with its
// two npm dependencies. Otherwise the committed bundle in vendor/engine.js is used, so the site can be built on a host that has Node
// and no Kotlin or Java (Cloudflare). The repository's checks build it from source every time and fail if the committed bundle is old:
// after changing engine/, run the Gradle task above and then `node scripts/build-engine.mjs --update`.
import { build } from 'esbuild';
import { existsSync, writeFileSync, mkdirSync, statSync, copyFileSync, readFileSync } from 'node:fs';
import { resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
const here = dirname(fileURLToPath(import.meta.url));
const root = resolve(here, '..', '..');
const dist = resolve(root, 'engine/build/dist/js/productionLibrary/astrology-tools-engine.js');
const vendor = resolve(here, '../vendor/engine.js'), out = resolve(here, '../public/engine.js');
mkdirSync(resolve(here, '../public'), { recursive: true });
if (existsSync(dist)) {
  const entry = resolve(here, '.engine-entry.js');
  writeFileSync(entry, `import '@js-joda/timezone';\nconst E = require(${JSON.stringify(dist)});\nglobalThis.ShashwataEngine = E.app.shashwata.engine.ShashwataEngine;\n`);
  await build({ entryPoints: [entry], bundle: true, minify: true, format: 'iife', target: 'es2020', outfile: out, nodePaths: [resolve(here, '../node_modules')], logLevel: 'warning', legalComments: 'none' });
  if (process.argv.includes('--update')) copyFileSync(out, vendor);
  if (process.argv.includes('--check') && !readFileSync(out).equals(readFileSync(vendor))) { console.error('site/vendor/engine.js is older than engine/. Run: node scripts/build-engine.mjs --update'); process.exit(1); }
} else copyFileSync(vendor, out);
console.log(`public/engine.js ${(statSync(out).size / 1024).toFixed(0)} KB, ${existsSync(dist) ? 'built from engine/' : 'from vendor/'}`);
