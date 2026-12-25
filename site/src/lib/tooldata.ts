import { href, nm, t, type Lang } from './i18n';
import obs from '../data/observances.json';
import chk from '../data/checklists.json';
import cities from '../data/cities.json';
import tools from '../data/tools.json';
import yogas from '../../../content/yogas.json';

const flat = (o: any, l: Lang) => Object.fromEntries(Object.entries(o).map(([k, v]: any) => [k, v[l] || v.en]));
const UI = ['adhik', 'amanta', 'b_dasha', 'b_date', 'b_go', 'b_note', 'b_now', 'b_pada', 'b_place', 'b_ruler', 'b_time', 'birth_h', 'copied', 'copy', 'ecl_seen', 'ecl_sutak', 'ev_aparahna', 'ev_bhadra', 'ev_bhadra_all', 'ev_bhadra_none', 'ev_early', 'ev_hari_vasara', 'ev_madhyahna', 'ev_moonrise', 'ev_next_sunrise', 'ev_nishita', 'ev_parana', 'ev_parana_after', 'ev_pradosh', 'ev_purvahna', 'ev_sankranti', 'ev_short', 'ev_sunset', 'ev_vaishnava', 'learn_more', 'lookup_h', 'lookup_none', 'lookup_p', 'lookup_ph', 'moon_sign', 'more_dates', 'next_weeks', 'practice_varies', 'purnimanta', 'samvat', 'show', 'sun_sign', 'tithi_runs', 'today_note', 'w_dhaiya', 'w_first', 'w_last', 'w_moon_pick', 'w_none', 'w_note', 'w_peak', 'w_saturn_now', 'w_saturn_next', 'w_year_dates', 'whole_year'];

/** Everything public/tools.js needs on a page that holds the tools named in ids. */
export function toolData(lang: Lang, ids: string[], site: string) {
  const dates = ids.some((x) => ['dates', 'coming', 'fest'].includes(x));
  return {
    lang, base: href(lang), root: '/', site: site.replace(/\/$/, ''),
    generic: flat((tools as any).generic, lang), strings: Object.fromEntries(ids.filter((x) => (tools as any).tools[x]).map((x) => [x, flat((tools as any).tools[x], lang)])),
    names: nm, cities: (cities as any).cities, ui: Object.fromEntries(UI.map((k) => [k, t(k, lang)])),
    obsNames: dates ? flat((obs as any).names, lang) : undefined, checklists: dates ? flat((chk as any).checklists, lang) : undefined,
    ekadashi: dates && lang !== 'en' ? flat((tools as any).ekadashi, lang) : undefined,
    yogaNames: ids.includes('kundali') ? Object.fromEntries((yogas as any).yogas.map((y: any) => [y.id, y.name[lang] || y.name.en])) : undefined,
  };
}
