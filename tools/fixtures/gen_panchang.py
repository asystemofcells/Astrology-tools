#!/usr/bin/env python3
"""Generate fixtures/panchang.json: 400 (date, city) records, 16 dates per city across 25 cities, 2000-2050.
Each record: sunrise, sunset (upper limb, refraction), and the five limbs at sunrise with end times, all from Swiss Ephemeris.
Use --full to write every date at every city (400 x 25 = 10000 records; large)."""
import random, sys, os, datetime as dt
import swisseph as swe
from lib import *

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "panchang.json")
rng = random.Random(SEED + 1)
UTC = dt.timezone.utc
STEP27 = 360.0 / 27

def record(city, date):
    name, lat, lon, tzid = city
    z = ZI(tzid)
    mid = dt.datetime(date.year, date.month, date.day, tzinfo=z).astimezone(UTC)
    jd0 = to_jd(mid)
    rise, sset = sun_rise_set(jd0 - 0.001, lat, lon)
    nxt, _ = sun_rise_set(sset, lat, lon)
    e = elong(rise); ti = int(e // 12)
    ml = moon_lon(rise); ni = int(ml // STEP27)
    yl = yoga_lon(rise); yi = int(yl // STEP27)
    ki = int(e // 6)
    return {
        "city": name, "lat": lat, "lon": lon, "tz": tzid, "date": date.isoformat(),
        "weekday": (date.weekday() + 1) % 7,   # 0 = Sunday
        "sunrise": iso(from_jd(rise)), "sunset": iso(from_jd(sset)), "next_sunrise": iso(from_jd(nxt)),
        "tithi": {"num": ti + 1, "end": iso(from_jd(next_crossing(elong, rise, 12.0)))},
        "nakshatra": {"idx": ni, "pada": int((ml % STEP27) // (STEP27 / 4)) + 1,
                      "end": iso(from_jd(next_crossing(moon_lon, rise, STEP27)))},
        "yoga": {"idx": yi, "end": iso(from_jd(next_crossing(yoga_lon, rise, STEP27)))},
        "karana": {"idx": ki, "end": iso(from_jd(next_crossing(elong, rise, 6.0)))},
        "moon_sign": int(ml // 30), "sun_sign": int(sun_lon(rise) // 30),
    }

def main():
    full = "--full" in sys.argv
    start, span = dt.date(2000, 1, 1), (dt.date(2050, 12, 31) - dt.date(2000, 1, 1)).days
    dates = sorted(start + dt.timedelta(days=rng.randrange(span)) for _ in range(400))
    recs = []
    if full:
        for d in dates:
            for c in CITIES: recs.append(record(c, d))
    else:
        # deal the 400 dates round-robin so each city gets 16 dates spread over the period
        shuffled = dates[:]; rng.shuffle(shuffled)
        for i, d in enumerate(shuffled): recs.append(record(CITIES[i % len(CITIES)], d))
        recs.sort(key=lambda r: (r["date"], r["city"]))
    write_json(OUT if not full else OUT.replace(".json", "_full.json"),
               {"generator": "tools/fixtures/gen_panchang.py", "oracle": f"pyswisseph {swe.version} Moshier, Lahiri",
                "seed": SEED + 1, "count": len(recs), "records": recs})
    print("wrote", len(recs))
main()
