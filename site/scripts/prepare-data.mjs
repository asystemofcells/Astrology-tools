// Copies the shared content and docs into src/data for the build, renders docs/methods/*.md, builds the lookup index and redirects.
import { readFileSync, writeFileSync, mkdirSync, readdirSync, copyFileSync, existsSync } from 'node:fs';
import { resolve, dirname, basename } from 'node:path';
import { fileURLToPath } from 'node:url';
import { marked as _marked } from 'marked';
// Wide tables and code scroll sideways, so they must be reachable by keyboard.
const marked = { parse: (s) => _marked.parse(s).replace(/<table>/g, '<table tabindex="0">').replace(/<pre>/g, '<pre tabindex="0">') };
const here = dirname(fileURLToPath(import.meta.url));
const root = resolve(here, '..', '..'), data = resolve(here, '../src/data'), pub = resolve(here, '../public');
mkdirSync(data, { recursive: true }); mkdirSync(pub, { recursive: true });
const J = f => JSON.parse(readFileSync(resolve(root, f), 'utf8'));

// The shared content (../content) is used by the apps too. The website's own wording is in site/content and is laid over it here, field by
// field and language by language, so a change to the site never changes the apps.
const own = f => JSON.parse(readFileSync(resolve(here, '../content', `${f}.json`), 'utf8'));
const put = (f, o) => writeFileSync(resolve(data, `${f}.json`), JSON.stringify(o));
const over = (base, top) => { for (const k in top) base[k] = base[k] && typeof top[k] === 'object' && !Array.isArray(top[k]) && !Array.isArray(base[k]) ? over(base[k], top[k]) : top[k]; return base; };
for (const f of ['names', 'checklists', 'cities', 'terms']) copyFileSync(resolve(root, `content/${f}.json`), resolve(data, `${f}.json`));
const ui = J('content/ui.json'); over(ui.strings, own('ui').strings); put('ui', ui);
const tools = J('content/tools.json'); { const o = own('tools'); over(tools.generic, o.generic); over(tools.tools, o.tools); tools.ekadashi = o.ekadashi; } put('tools', tools);
const pages = J('content/pages.json'); over(pages.pages, own('pages').pages); put('pages', pages);
// The festivals only some families or regions keep (minor in the engine) are left off the site's list, so their names stay out of its data and search.
const observances = J('content/observances.json'); over(observances.names, own('tools').observances);
for (const id of ['sheetalaashtami', 'gangaur', 'parashurama', 'vatsavitri', 'rathyatra', 'hariyaliteej', 'kajariteej', 'rishipanchami', 'radhaashtami', 'ahoiashtami', 'tulsivivah', 'kaalbhairav', 'dattatreya', 'rathasaptami', 'shravansomvar', 'vinayaka', 'durgashtami']) delete observances.names[id];
put('observances', observances);
const guideAll = J('content/guide.json'), guideOwn = own('guide');
for (const g of guideAll.entries) { over(g, guideOwn.entries[g.id] || {}); g.approved = Object.fromEntries(['en', 'hi', 'bn', 'or'].map(l => [l, (guideOwn.approved[l] || []).includes(g.id)])); }
put('guide', guideAll);
put('hours', own('hours'));

// Blog: one Markdown file per post in site/content/blog, named like the address it gets. See content/blog/README.md.
const blogDir = resolve(here, '../content/blog'), posts = [];
for (const f of readdirSync(blogDir).filter(x => x.endsWith('.md') && x !== 'README.md')) {
  const m = readFileSync(resolve(blogDir, f), 'utf8').match(/^---\r?\n([\s\S]*?)\r?\n---\r?\n([\s\S]*)$/); if (!m) throw new Error(`content/blog/${f}: the lines between --- and --- are missing`);
  const head = Object.fromEntries(m[1].split(/\r?\n/).filter(l => l.includes(':')).map(l => [l.slice(0, l.indexOf(':')).trim(), l.slice(l.indexOf(':') + 1).trim().replace(/^["']|["']$/g, '')]));
  if (!head.title || !/^\d{4}-\d{2}-\d{2}$/.test(head.date || '')) throw new Error(`content/blog/${f}: needs a title and a date like 2027-01-14`);
  if (head.draft === 'true') continue;
  const [, id, lang = 'en'] = basename(f, '.md').match(/^(.+?)(?:\.(en|hi|bn|or))?$/);
  if (!/^[a-z0-9-]+$/.test(id)) throw new Error(`content/blog/${f}: use small letters, numbers and - in the file name`);
  let p = posts.find(x => x.id === id); if (!p) posts.push(p = { id, date: head.date, t: {}, sum: {}, html: {}, tags: [] });
  if (lang === 'en' || !p.date) p.date = head.date;
  p.t[lang] = head.title; p.sum[lang] = head.summary || ''; p.html[lang] = marked.parse(m[2]); p.tags.push(...(head.tags || '').split(',').map(x => x.trim()).filter(Boolean));
}
posts.sort((a, b) => b.date.localeCompare(a.date)); put('blog', posts);

// A link from one method file to another (ayanamsa.md) becomes a link to its page; a link to a file that is not on the site becomes plain text.
const siteLinks = (html) => html.replace(/<a href="([^"]+)"[^>]*>([\s\S]*?)<\/a>/g, (all, to, text) => {
  if (/^(https?:|#)/.test(to)) return all;
  const f = basename(to.split('#')[0], '.md').replace('.generated', '-generated');
  return /\.md(#|$)/.test(to) && !/^(jhora-checklist|chart-format)/.test(f) && existsSync(resolve(root, 'docs/methods', basename(to.split('#')[0]))) ? `<a href="../${f}/">${text}</a>` : text;
});
// Method pages: one per docs/methods/*.md, rendered at build time.
const dir = resolve(root, 'docs/methods'); const methods = [];
const order = ['panchang', 'ephemeris', 'time', 'ayanamsa', 'houses', 'festivals', 'eclipses', 'vimshottari', 'vargas', 'dashas', 'ashtakavarga', 'shadbala', 'vimshopaka', 'yogas', 'kp', 'matching', 'sade-sati', 'lal-kitab', 'muhurta', 'tolerances', 'known-differences', 'worked-values.generated', 'yoga-frequency.generated'];
// jhora-checklist is a list of jobs for whoever tests the apps, so it stays in the repository and off the site
for (const f of readdirSync(dir).filter(x => x.endsWith('.md') && x !== 'jhora-checklist.md')) {
  const slug = basename(f, '.md').replace('.generated', '-generated'); const md = readFileSync(resolve(dir, f), 'utf8');
  const title = (md.match(/^#\s+(.+)$/m) || [, slug])[1];
  if (/^chart-format/.test(slug)) continue;                 // a file format of the desktop app
  methods.push({ slug, title, html: siteLinks(marked.parse(md.replace(/^#\s+.+\n/, ''))), source: `docs/methods/${f}` });
}
methods.sort((a, b) => order.indexOf(a.slug.replace('-generated', '.generated')) - order.indexOf(b.slug.replace('-generated', '.generated')));
writeFileSync(resolve(data, 'methods.json'), JSON.stringify(methods));

// The app's privacy policy has one text, in store/, for Google Play and for the site's privacy page.
put('privacy', { app: marked.parse(readFileSync(resolve(root, 'store/privacy-policy.md'), 'utf8').replace(/^#\s+.+\n/, '')) });

// Accuracy page data: phase-1 comparison summary and the known-differences page
writeFileSync(resolve(data, 'accuracy-reference.json'), JSON.stringify(J('fixtures/reference/diff-summary.json')));
const kd = readFileSync(resolve(root, 'docs/methods/known-differences.md'), 'utf8');
writeFileSync(resolve(data, 'known-differences.json'), JSON.stringify({ html: siteLinks(marked.parse(kd.replace(/^#\s+.+\n/, ''))) }));
if (!existsSync(resolve(data, 'accuracy-engine.json'))) writeFileSync(resolve(data, 'accuracy-engine.json'), JSON.stringify({ records: 0, worstMinutes: {}, outside: 0 }));

// Lookup index for the "look up a term" tool: aliases, vectors and a compact entry table (title and one line in each language)
const idx = J('content/index.json'); const terms = J('content/terms.json').terms; const guide = guideAll.entries;
const entries = {};
for (const t of terms) entries[`term:${t.id}`] = { t: t.label, one: t.definition, g: t.guide || null };
for (const g of guide) entries[`guide:${g.id}`] = { t: g.t, one: g.one, g: g.id };
writeFileSync(resolve(pub, 'lookup.json'), JSON.stringify({ method: idx.method, dim: idx.dim, aliases: idx.aliases, items: idx.items.map(i => ({ k: `${i.kind}:${i.id}`, v: i.v })), entries }));

// What the search box in the header looks through: one small file per language, read the first time someone types.
const nrm = s => String(s || '').toLowerCase().normalize('NFKD').replace(/[\u0300-\u036f]/g, '').replace(/[^\p{L}\p{M}\p{N}]+/gu, ' ').trim();
const all = o => [...new Set(Object.values(o || {}).filter(x => typeof x === 'string').map(nrm).filter(Boolean))];
const obs = observances.names, S = ui.strings, TT = tools.tools;
const EXTRA = { panchang: 'panchang panchangam aaj today tithi nakshatra yoga karana rahu kaal muhurat sunrise sunset', dates: 'festival festivals vrat upvas calendar dates ekadashi purnima amavasya sankranti', birth: 'birth star janma nakshatra rashi moon sign dasha mahadasha', kundali: 'kundli kundali janam patri birth chart horoscope lagna navamsa', matching: 'match matching kundli milan gun guna marriage shaadi vivah', muhurta: 'muhurat muhurta choghadiya hora auspicious time', tithi: 'tithi shraddha death anniversary punyatithi birthday', pitru: 'pitru paksha shraddha tarpan', sade: 'sade sati shani dhaiya saturn', rahukaal: 'rahu kaal rahu kalam yamaganda', eclipse: 'eclipse grahan surya chandra sutak', lookup: 'word meaning look up', widget: 'widget website panchang embed' };
const SVCX = { match: 'matchmaking kundli milan gun guna marriage shaadi vivah', rem: 'upay remedy remedies dosha shanti', ask: 'prashna question horary', edu: 'career education study abroad job', full: 'kundli horoscope janam patri reading' };
for (const l of ['en', 'hi', 'bn', 'or']) {
  const v = o => (o && (o[l] || o.en)) || '', x = [], add = (kind, href, t, sub, names, extra) => x.push([kind, href, t, String(sub || '').slice(0, 140), names, nrm(extra)]);
  for (const g of guide) add('guide', `learn/${g.id}/`, v(g.t), v(g.one), [...new Set([...all(g.t), ...(g.alias || []).map(nrm)])], '');
  for (const id of Object.keys(TT)) add('tool', id === 'panchang' ? 'today/' : id === 'dates' ? 'dates/' : `tools/${id}/`, v(TT[id].title), v(TT[id].intro), all(TT[id].title), EXTRA[id]);
  add('page', 'book/', v(S.book_h), v(S.book_p), all(S.book_h), 'consultation book booking appointment fees price whatsapp reading');
  add('page', 'about/', v(S.about_h), v(S.brand_role), all(S.about_h), 'about shashwata baliga astrologer indore contact phone palmistry');
  add('page', 'what-astrology-is/', v(pages.pages.what.t), v(pages.pages.what.lead), all(pages.pages.what.t), 'jyotish astrology vedic what is');
  add('page', 'method/', v(pages.pages.method.t), v(pages.pages.method.lead), all(pages.pages.method.t), 'calculation method ayanamsa lahiri ephemeris accuracy');
  add('page', 'software/', v(pages.pages.soft.t), v(pages.pages.soft.lead), all(pages.pages.soft.t), 'software app android windows mac');
  add('page', 'privacy/', v(S.privacy), '', all(S.privacy), 'privacy policy data cookies');
  add('page', 'blog/', v(S.blog_h), v(S.blog_p), all(S.blog_h), 'blog articles posts notes');
  for (const k of Object.keys(SVCX)) add('svc', `book/?service=${k}`, v(S[`svc_${k}`]), v(S[`svc_${k}_d`]), all(S[`svc_${k}`]), SVCX[k]);
  for (const id of Object.keys(obs)) add('fest', 'dates/', v(obs[id]), v(S.dates_h), all(obs[id]), id);
  for (const p of posts) add('post', `blog/${p.id}/`, v(p.t) || Object.values(p.t)[0], v(p.sum), all(p.t), p.tags.join(' '));
  for (const t of terms) add('term', `term/${t.id}/`, v(t.label), v(t.definition), [...new Set([...all(t.label), ...(t.aliases || []).map(nrm)])], '');
  writeFileSync(resolve(pub, `search-${l}.json`), JSON.stringify(x));
}

// 301 map: redirects/old-urls.csv (old path,new path) becomes public/_redirects, which Cloudflare reads. Exact rows come first, then the * rows.
const rows = readFileSync(resolve(here, '../redirects/old-urls.csv'), 'utf8').split('\n').map(l => l.trim()).filter(l => l && !l.startsWith('#') && !l.startsWith('old,')).map(l => l.split(',').map(s => s.trim()));
const seen = new Set(); for (const [a] of rows) { if (seen.has(a)) throw new Error(`redirects/old-urls.csv: ${a} is there twice`); seen.add(a); }
rows.sort((a, b) => a[0].includes('*') - b[0].includes('*'));
writeFileSync(resolve(pub, '_redirects'), '# Made by scripts/prepare-data.mjs from redirects/old-urls.csv. Format: old new status.\n' + rows.map(([a, b]) => `${a} ${b} 301`).join('\n') + '\n');
put('redirects', rows);
console.log(`data ready: ${methods.length} method pages, ${Object.keys(entries).length} lookup entries, ${posts.length} posts, ${rows.length} redirects`);
