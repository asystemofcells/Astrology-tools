import { BRAND_NAME } from '../brand';
import ui from '../data/ui.json';
import tools from '../data/tools.json';
import names from '../data/names.json';

export const LANGS = ['en', 'hi', 'bn', 'or'] as const;
export type Lang = (typeof LANGS)[number];
export const LANG_LABEL: Record<Lang, string> = { en: 'English', hi: 'हिन्दी', bn: 'বাংলা', or: 'ଓଡ଼ିଆ' };
export const HTML_LANG: Record<Lang, string> = { en: 'en', hi: 'hi', bn: 'bn', or: 'or' };

/** The name in each script; the English form is the one constant BRAND_NAME. Other scripts are the transliterations used by the content. */
const BRAND_LOCAL: Record<Lang, { full: string; first: string }> = {
  en: { full: BRAND_NAME, first: BRAND_NAME.split(' ')[0] },
  hi: { full: 'शाश्वता आर. बालिगा', first: 'शाश्वता' },
  bn: { full: 'শাশ্বতা আর. বালিগা', first: 'শাশ্বতা' },
  or: { full: 'ଶାଶ୍ୱତା ଆର୍. ବାଲିଗା', first: 'ଶାଶ୍ୱତା' },
};
export const brandFor = (l: Lang) => BRAND_LOCAL[l];
export const fill = (s: string, l: Lang) => s.replaceAll('{brand}', BRAND_LOCAL[l].full).replaceAll('{first}', BRAND_LOCAL[l].first);

/** A value with per-language fields. Missing bn or or falls back to English; the page shows a notice when that happens. */
export function pick(o: any, l: Lang): any { if (!o) return undefined; return (o as any)[l] ?? (o as any).en; }
export const hasLang = (o: Record<string, unknown> | undefined, l: Lang) => !!o && (o as any)[l] !== undefined;
export function t(key: string, l: Lang): string { const e = (ui as any).strings[key]; return e ? fill(pick(e, l) ?? key, l) : key; }
/** A string that is a list, such as the principles or the steps after booking. */
export function tl(key: string, l: Lang): string[] { return ((pick((ui as any).strings[key], l) ?? []) as string[]).map((x) => fill(x, l)); }
export function tt(tool: string, key: string, l: Lang): string { const e = (tools as any).tools[tool]?.[key]; return e ? (pick(e, l) || e.en) : ''; }
export function tg(key: string, l: Lang): string { const e = (tools as any).generic[key]; return e ? (pick(e, l) || e.en) : key; }
export const nm = names.names as any;

/** URL of a route in a language. en lives at the root. route is '' for home, else 'learn/sadesati'. */
export function href(l: Lang, route = ''): string { const r = route.replace(/^\/|\/$/g, ''); return l === 'en' ? `/${r ? r + '/' : ''}` : `/${l}/${r ? r + '/' : ''}`; }
