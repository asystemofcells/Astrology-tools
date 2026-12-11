import { WHATSAPP_NUMBER } from '../brand';
import type { Lang } from './i18n';
export const TELEMETRY_ENABLED = false;   // disabled by default; see site/README.md for how the hook works
export const waHref = (msg: string) => `https://wa.me/${WHATSAPP_NUMBER}?text=${encodeURIComponent(msg)}`;
export const SITE_STR = {
  privOff: { en: 'No account and no cookies. Birth details are never stored or sent. This site does not count visitors.', hi: 'कोई खाता नहीं और कोई कुकी नहीं। जन्म विवरण कभी सहेजे या भेजे नहीं जाते। यह साइट आगंतुकों की गिनती नहीं करती।' } as Record<string, string>,
  seeAlso: { en: 'See also', hi: 'यह भी देखें' } as Record<string, string>,
  notice: { en: 'This page is in English until a native speaker has reviewed a translation.', hi: '' } as Record<string, string>,
  readMore: { en: 'Read more', hi: 'और पढ़ें' } as Record<string, string>,
  allTools: { en: 'All tools', hi: 'सभी उपकरण' } as Record<string, string>,
};
export const s = (k: keyof typeof SITE_STR, l: Lang) => SITE_STR[k][l] || SITE_STR[k].en;
