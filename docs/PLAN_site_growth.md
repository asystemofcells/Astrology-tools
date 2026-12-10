# Growth plan: shreemathibaliga.com

## 1. Where the site stands
- WordPress 4.8.25 (end of life, known vulnerabilities). Move off it.
- Her bank details are public on the current site. Remove them; share UPI privately on WhatsApp after she confirms a booking.
- About 55 posts exist and carry whatever search authority the domain has. Keep every URL alive (301 redirects).
- Name is spelled several ways (Shashwata / Shashvata / Shreemathi). Pick one canonical form, with the others as alternate names in structured data.

## 2. Stack
- Static site (Astro or Eleventy) built from the same guide content used in the prototype, hosted on Cloudflare Pages or Netlify (free tier is enough).
- One URL per language: `/`, `/hi/`, `/bn/`, `/or/`, with `hreflang` tags and a language switcher that links to the matching page. Do not rely on a JavaScript-only switch, because search engines will not index it.
- Content lives in Markdown files. A simple CMS (Decap or Pages CMS) lets her add a post from her phone.
- The Panchang, festival and birth-star tools run in the browser (the same engine as the prototype). Pre-render "Today's Panchang" for Indore daily so it is indexable.

## 3. Traffic: what people actually search
1. "Today's panchang / tithi today Indore" (daily, high volume, local). Pre-rendered page per day plus a monthly archive.
2. Festival-date queries ("Diwali 2026 date", "Pitru Paksha 2026 dates", "Ekadashi dates"). One page per festival per year, with the observance rule explained (the engine already does this).
3. Fear-driven queries ("Sade Sati effects", "Kaal Sarp dosh", "Mangal dosh"). The guide pages answer these honestly. Search interest is high and competitors are mostly sales pages, so a calm explainer stands out.
4. Local ("astrologer in Indore", "Vedic astrologer Indore Hindi"). Google Business Profile (below).
5. Language pages for Hindi, Bengali and Odia queries. Competition is thinner than in English.

## 4. Inbound links
- **Embeddable widget** ("Today's Panchang" for any city) that other sites paste in; the widget carries a plain link back to her site. Build it as one script tag plus an iframe-free container.
- Guest explainers for regional and community sites (Odia and Bengali associations in Indore, temple trusts, Brahmin sabhas, college cultural societies).
- Local directories: Justdial, Sulekha, Indore city guides. Same name, address and phone everywhere.
- Wikipedia-style citation: link out to sources from the guide (Brihat Parashara Hora Shastra etc.). Sites that cite carefully attract citations.
- Short clips (60 s "what does this word mean") posted on YouTube Shorts and Instagram, each linking to the matching guide page.

## 5. Google Business Profile
Category "Astrologer", Indore service area, hours, WhatsApp number, appointment link to `/book`. Ask satisfied clients (with permission) for reviews; do not buy or script reviews.

## 6. Telemetry (anonymous, no cookies)
- Self-hosted Plausible or Umami, or Cloudflare Web Analytics. No personal identifiers, no IP storage, no consent banner needed under those settings.
- Events: page view, language switch, lookup used (matched topic id only, never the typed text), guide opened, date opened, WhatsApp click (where), booking composed, copy clicked.
- Never collected: birth date, time, place, name, typed search text.
- The prototype already calls `track(event, props)`; point `TELEMETRY.url` at the collector.
- Monthly review: top guide topics (shows what people are worried about), WhatsApp clicks per page, language split.

## 7. Booking and contact
- Request flow, she confirms: visitor picks service, day and time; WhatsApp opens with the message ready. No backend, no stored data.
- Later option: a shared calendar (Cal.com self-hosted) if volume grows.
- Confirm her real hours and replace the placeholder slots (flag `PLACEHOLDER_HOURS` in the prototype).

## 8. Migration steps
1. Export all posts and media from WordPress; map each old URL to its new URL.
2. Build the new site on a staging domain; check every redirect.
3. Switch DNS; submit the sitemap in Google Search Console; watch coverage for 4 weeks.
4. Retire the WordPress install.

## 9. Open items for her to decide
- Wording of the "How consultations work" principles and the gemstone and Kaal Sarp guide text, because they affect how she presents her own remedy services.
- Whether to publish reader testimonials (needs each person's permission).
- Bengali and Odia text needs review by a native speaker before launch.
