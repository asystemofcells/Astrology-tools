import type { APIRoute } from 'astro';
import { allRoutes, langsOf } from '../lib/routes';
import { href, HTML_LANG } from '../lib/i18n';
export const GET: APIRoute = ({ site }) => {
  const at = (l: any, r: string) => new URL(href(l, r), site).href;
  const urls = allRoutes().filter((r) => langsOf(r.kind, r.id).includes(r.lang)).map((r) => {
    const ls = langsOf(r.kind, r.id);
    return `<url><loc>${at(r.lang, r.route)}</loc>${ls.length > 1 ? ls.map((l) => `<xhtml:link rel="alternate" hreflang="${HTML_LANG[l]}" href="${at(l, r.route)}"/>`).join('') : ''}</url>`;
  });
  return new Response(`<?xml version="1.0" encoding="UTF-8"?>\n<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9" xmlns:xhtml="http://www.w3.org/1999/xhtml">\n${urls.join('\n')}\n</urlset>\n`, { headers: { 'content-type': 'application/xml' } });
};
