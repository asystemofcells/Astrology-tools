import { WHATSAPP_NUMBER } from '../brand';
import { t, type Lang } from './i18n';
/** Visitor counting is off. Turning it on also turns on the line in the footer that says so; see site/README.md. */
export const TELEMETRY_ENABLED = false;
export const waHref = (msg: string) => `https://wa.me/${WHATSAPP_NUMBER}?text=${encodeURIComponent(msg)}`;
export const helloHref = (l: Lang) => waHref(t('hello', l));
