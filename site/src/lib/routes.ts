import guide from '../data/guide.json';
import methods from '../data/methods.json';
import terms from '../data/terms.json';
import { LANGS, type Lang } from './i18n';

export const TOOLS = ['lookup', 'panchang', 'dates', 'birth', 'kundali', 'matching', 'muhurta', 'tithi', 'pitru', 'sade', 'rahukaal', 'eclipse', 'widget'] as const;
export type Route = { lang: Lang; route: string; kind: string; id?: string };

export function allRoutes(): Route[] {
  const base: [string, string, string?][] = [['', 'home'], ['learn', 'learn'], ['today', 'tool', 'panchang'], ['dates', 'tool', 'dates'], ['tools', 'tools'], ['book', 'book'], ['about', 'about'], ['software', 'software'], ['method', 'method'], ['accuracy', 'accuracy'], ['what-astrology-is', 'what']];
  const out: Route[] = [];
  for (const lang of LANGS) {
    for (const [route, kind, id] of base) out.push({ lang, route, kind, id });
    for (const g of (guide as any).entries) out.push({ lang, route: `learn/${g.id}`, kind: 'guide', id: g.id });
    for (const tl of TOOLS) if (tl !== 'panchang' && tl !== 'dates') out.push({ lang, route: `tools/${tl}`, kind: 'tool', id: tl });
    for (const m of methods as any[]) out.push({ lang, route: `method/${m.slug}`, kind: 'methodPage', id: m.slug });
    for (const tm of (terms as any).terms) out.push({ lang, route: `term/${tm.id}`, kind: 'term', id: tm.id });
  }
  return out;
}
