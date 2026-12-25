#!/usr/bin/env python3
"""The place list the apps offer (content/places.json), on top of the 25 cities in content/cities.json that the site and the fixtures use.

Source: Natural Earth, 1:10m Populated Places (public domain), https://www.naturalearthdata.com
Hindi and Bengali place names come with that file (it takes them from Wikidata, CC0). Nothing is typed by hand here except PRESENT and ALSO,
which only give present-day or everyday spellings, never coordinates.

  curl -o /tmp/ne.json https://raw.githubusercontent.com/nvkelso/natural-earth-vector/master/geojson/ne_10m_populated_places.geojson
  python3 tools/content/build_places.py /tmp/ne.json
"""
import json, os, re, sys, unicodedata, zoneinfo
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
base = json.load(open(os.path.join(ROOT, "content", "cities.json"), encoding="utf-8"))["cities"]
rows = [f["properties"] for f in json.load(open(sys.argv[1], encoding="utf-8"))["features"]]
ZONES = zoneinfo.available_timezones()
NEAR = {"India", "Nepal", "Bangladesh", "Sri Lanka", "Bhutan"}                # every place the source has
# present-day official spelling shown instead of the source's older one; the source's spelling stays searchable
PRESENT = {"Allahabad": "Prayagraj", "Dehra Dun": "Dehradun", "Gurgaon": "Gurugram", "Haora": "Howrah", "Vishakhapatnam": "Visakhapatnam", "Nasik": "Nashik", "Sholapur": "Solapur",
           "Jullundur": "Jalandhar", "Barddhaman": "Bardhaman", "Simla": "Shimla", "Raurkela": "Rourkela", "Tuticorin": "Thoothukudi", "Baramula": "Baramulla", "Rajahmundry": "Rajamahendravaram"}
ALSO = {"Bengaluru": ["Bangalore"], "Mysuru": ["Mysore"], "Mumbai": ["Bombay"], "Chennai": ["Madras"], "Kolkata": ["Calcutta"], "Vadodara": ["Baroda"], "Varanasi": ["Banaras", "Kashi"],
        "Kochi": ["Cochin"], "Thiruvananthapuram": ["Trivandrum"], "Vishakhapatnam": ["Vizag"], "Belagavi": ["Belgaum"], "Ballari": ["Bellary"], "Brahmapur": ["Berhampur"],
        "Puducherry": ["Pondicherry"], "Mangaluru": ["Mangalore"], "Hubballi": ["Hubli"], "Kalaburagi": ["Gulbarga"], "Shivamogga": ["Shimoga"], "Kozhikode": ["Calicut"], "Panaji": ["Panjim"]}
ascii_ = lambda s: unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode()
def close(a, b): return abs(a["lat"] - b["lat"]) < 0.35 and abs(a["lon"] - b["lon"]) < 0.35
def names(p):
    o = {}
    for k, l in (("NAME_HI", "hi"), ("NAME_BN", "bn")):
        if p.get(k): o[l] = re.sub(r"\s*\(.*?\)", "", p[k]).strip()
    return o
def alt(p):
    a = [x for x in [p.get("NAMEALT"), p.get("NAMEASCII")] if x]; a = [y.strip() for x in a for y in re.split(r"[|,]", x)] + ALSO.get(p["NAME"], []) + ([p["NAME"]] if p["NAME"] in PRESENT else [])
    return sorted({x for x in a if x and x != PRESENT.get(p["NAME"], p["NAME"])})
out, extra = [], {}
for p in sorted(rows, key=lambda p: (p["ADM0NAME"] != "India", -p["POP_MAX"], p["NAME"])):
    c = p["ADM0NAME"]; tz = p.get("TIMEZONE") or ("Asia/Kolkata" if c == "India" else None)
    if tz not in ZONES or not (c in NEAR or p["ADM0CAP"] == 1 or p["POP_MAX"] >= 700_000): continue
    if abs(p["LATITUDE"]) > 60: continue                                      # the fixtures cover 60 S to 66 N; the sun may not rise beyond that
    r = {"id": "ne-" + str(p["NE_ID"]), "name": PRESENT.get(p["NAME"], p["NAME"]), "country": c.replace("United States of America", "USA"), "lat": round(p["LATITUDE"], 4), "lon": round(p["LONGITUDE"], 4), "iana": tz}
    b = next((b for b in base if close(b, r) and (b["name"].split(",")[0].lower() in (r["name"].lower(), ascii_(r["name"]).lower()))), None)
    if b: extra[b["id"]] = {"country": r["country"], "names": names(p), "alt": alt(p)}; continue
    r["names"] = names(p); r["alt"] = alt(p); out.append(r)
seen = {}
for r in out: seen.setdefault((r["name"], r["country"]), []).append(r)
adm = {"ne-" + str(p["NE_ID"]): p["ADM1NAME"] for p in rows}
for (_, _), rs in seen.items():
    if len(rs) > 1:
        for r in rs: r["region"] = adm[r["id"]]                              # two places of the same name: say which state
extra["indore"]["names"]["hi"] = "इंदौर"; extra["indore"]["alt"].append("इन्दौर")                 # the spelling its people and newspapers use; the other one still finds it
missing = [b["id"] for b in base if b["id"] not in extra]
json.dump({"version": 1, "source": "Natural Earth 1:10m Populated Places (public domain); names in Hindi and Bengali from Wikidata (CC0) as carried by Natural Earth", "base": extra, "places": out},
          open(os.path.join(ROOT, "content", "places.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
print(len(out), "places,", sum(r["country"] == "India" for r in out), "in India; base cities without a match:", missing)
print("same name:", [(r["name"], r.get("region")) for r in out if "region" in r])
