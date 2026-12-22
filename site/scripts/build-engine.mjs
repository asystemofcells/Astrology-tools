// Bundles the Kotlin/JS engine (engine/build/dist/js/productionLibrary) with its two npm dependencies into public/engine.js,
// which exposes the global `ShashwataEngine`. If the engine has not been built yet it is built with Gradle first.
import { build } from 'esbuild';
import { existsSync, writeFileSync, mkdirSync, statSync } from 'node:fs';
import { execSync } from 'node:child_process';
import { resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
const here = dirname(fileURLToPath(import.meta.url));
const root = resolve(here, '..', '..');
const dist = resolve(root, 'engine/build/dist/js/productionLibrary/astrology-tools-engine.js');
if (!existsSync(dist)) execSync('gradle --no-daemon -q :engine:jsBrowserProductionLibraryDistribution', { cwd: root, stdio: 'inherit' });
const entry = resolve(here, '.engine-entry.js');
writeFileSync(entry, `import '@js-joda/timezone';\nconst E = require(${JSON.stringify(dist)});\nglobalThis.ShashwataEngine = E.app.shashwata.engine.ShashwataEngine;\n`);
mkdirSync(resolve(here, '../public'), { recursive: true });
await build({ entryPoints: [entry], bundle: true, minify: true, format: 'iife', target: 'es2020', outfile: resolve(here, '../public/engine.js'), nodePaths: [resolve(here, '../node_modules')], logLevel: 'warning', legalComments: 'none' });
console.log('public/engine.js', (statSync(resolve(here, '../public/engine.js')).size / 1024).toFixed(0), 'KB');
