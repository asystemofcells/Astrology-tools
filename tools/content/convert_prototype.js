#!/usr/bin/env node
// Converts the prototype's guide and i18n tables (reference/src) to JSON under content/. Run: node tools/content/convert_prototype.js
// The wording is the prototype's, unchanged. Review state is added: en and hi 'pending' (author's review), bn and or 'native-pending'.
const vm = require('vm'), fs = require('fs'), path = require('path');
const root = path.join(__dirname, '..', '..');
const src = ['i18n', 'guide'].map(f => fs.readFileSync(path.join(root, 'reference/src', f + '.js'), 'utf8')).join('\n');
const appSrc = fs.readFileSync(path.join(root, 'reference/src/app.js'), 'utf8'); const citiesSrc = appSrc.slice(appSrc.indexOf('const CITIES'), appSrc.indexOf('/* ---------- state'));
const pagesSrc = fs.readFileSync(path.join(root, 'reference/src/pages.js'), 'utf8');
const out = vm.runInNewContext(src + '\n' + pagesSrc + '\n' + citiesSrc + '\n({GUIDE, UI, NM, FEST, TODO, LANGS, LANG_LABEL, PAGES, CITIES})', {});
// The person's name is not written into content: it becomes {brand} (full) and {first}, filled in from the one BRAND_NAME constant of each app.
const NAME_FORMS = [['Shashwata R. Baliga', '{brand}'], ['Shashwata Baliga', '{brand}'], ['शाश्वता आर. बालिगा', '{brand}'], ['শাশ্বতা আর. বালিগা', '{brand}'], ['ଶାଶ୍ୱତା ଆର୍. ବାଲିଗା', '{brand}'],
  ['Shashwata', '{first}'], ['शाश्वता', '{first}'], ['শাশ্বতা', '{first}'], ['ଶାଶ୍ୱତା', '{first}']];
const tokenise = o => JSON.parse(NAME_FORMS.reduce((s, [a, b]) => s.split(a).join(b), JSON.stringify(o)));
const REVIEW = { en: 'pending', hi: 'pending', bn: 'native-pending', or: 'native-pending' };
const w = (f, o) => { fs.mkdirSync(path.join(root, 'content'), { recursive: true }); fs.writeFileSync(path.join(root, 'content', f), JSON.stringify(o, null, 1) + '\n'); };

// Guide: keep each entry's structure: what it is (one, what), what the tradition says (say), how common (stat), myths, warning signs (flags), what to ask (ask), sources (src).
out.UI = tokenise(out.UI); out.PAGES = tokenise(out.PAGES); out.GUIDE = tokenise(out.GUIDE);
const guide = out.GUIDE.map(g => ({ ...g, review: REVIEW, languagesPresent: ['t', 'one', 'what', 'say', 'stat', 'myths', 'ask', 'flags'].reduce((m, k) => (g[k] ? (m[k] = Object.keys(g[k]), m) : m), {}) }));
w('guide.json', { version: 1, note: 'Converted from the prototype guide. Interpretive wording is pending review by Shashwata R. Baliga; bn and or are native-pending.', entries: guide });
const ui = {}; for (const [k, v] of Object.entries(out.UI)) ui[k] = Object.fromEntries(out.LANGS.map((l, i) => [l, v[i]]));
w('ui.json', { version: 1, review: REVIEW, strings: ui });
w('names.json', { version: 1, review: REVIEW, names: out.NM });
const fest = {}; for (const [k, v] of Object.entries(out.FEST)) fest[k] = Object.fromEntries(out.LANGS.map((l, i) => [l, v[i]]));
w('observances.json', { version: 1, review: REVIEW, names: fest });
const extra = JSON.parse(fs.readFileSync(path.join(root, 'content/src/checklists_extra.json'), 'utf8'));
const checklists = { ...out.TODO }; for (const [k, v] of Object.entries(extra)) checklists[k] = v;
w('checklists.json', { version: 1, review: REVIEW, note: 'Common practice only. bn and or fall back to English until native review.', checklists });
w('pages.json', { version: 1, review: REVIEW, note: 'Long-form pages from the prototype: what astrology is, method, software. bn and or fall back to English with a notice where a field has no bn or or text.', pages: out.PAGES });
w('cities.json', { version: 1, cities: out.CITIES });
console.log('pages', Object.keys(out.PAGES).length, 'cities', out.CITIES.length);
console.log('guide', guide.length, 'ui', Object.keys(ui).length, 'observances', Object.keys(fest).length, 'checklists', Object.keys(checklists).length);
