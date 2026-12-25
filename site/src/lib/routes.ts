import guide from '../data/guide.json';
import methods from '../data/methods.json';
import terms from '../data/terms.json';
import blog from '../data/blog.json';
import { LANGS, type Lang } from './i18n';

export const TOOLS = ['panchang', 'dates', 'birth', 'kundali', 'matching', 'tithi', 'muhurta', 'rahukaal', 'sade', 'pitru', 'eclipse', 'lookup', 'widget'] as const;
export const toolRoute = (k: string) => (k === 'panchang' ? 'today' : k === 'dates' ? 'dates' : `tools/${k}`);
export const SERVICES = ['full', 'edu', 'rem', 'match', 'ask'] as const;
export type Route = { lang: Lang; route: string; kind: string; id?: string };

export function allRoutes(): Route[] {
  const base: [string, string, string?][] = [['', 'home'], ['learn', 'learn'], ['tools', 'tools'], ['blog', 'blog'], ['book', 'book'], ['about', 'about'], ['software', 'software'], ['method', 'method'], ['accuracy', 'accuracy'], ['what-astrology-is', 'what'], ['privacy', 'privacy']];
  const out: Route[] = [];
  for (const lang of LANGS) {
    for (const [route, kind, id] of base) out.push({ lang, route, kind, id });
    for (const g of (guide as any).entries) out.push({ lang, route: `learn/${g.id}`, kind: 'guide', id: g.id });
    for (const tl of TOOLS) out.push({ lang, route: toolRoute(tl), kind: 'tool', id: tl });
    for (const m of methods as any[]) out.push({ lang, route: `method/${m.slug}`, kind: 'methodPage', id: m.slug });
    for (const tm of (terms as any).terms) out.push({ lang, route: `term/${tm.id}`, kind: 'term', id: tm.id });
    for (const p of blog as any[]) out.push({ lang, route: `blog/${p.id}`, kind: 'post', id: p.id });
  }
  return out;
}

/** The languages a page really exists in. The other addresses still work, in English, but search engines are pointed at these. */
export function langsOf(kind: string, id?: string): readonly Lang[] {
  if (kind === 'methodPage' || kind === 'accuracy' || kind === 'privacy') return ['en'];
  if (kind === 'term') { const d = (terms as any).terms.find((x: any) => x.id === id).definition; return LANGS.filter((l) => d[l]); }
  if (kind === 'post') { const p = (blog as any[]).find((x) => x.id === id); return LANGS.filter((l) => p.t[l]); }
  return LANGS;
}
