#!/usr/bin/env python3
"""Generate fixtures/charts.json: 200 reference charts with Swiss Ephemeris (Moshier) expected values.

Usage: /tmp/swe/bin/python tools/fixtures/gen_charts.py
Categories (counts): random 100, timezone 20, extreme-latitude 20, sign-boundary 20, nakshatra-boundary 20, tithi-boundary 20.
"""
import random, os, datetime as dt
import swisseph as swe
from lib import *

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "charts.json")
rng = random.Random(SEED)
UTC = dt.timezone.utc
HS = {"placidus": b"P", "equal": b"A", "porphyry": b"O"}


def place_jitter(c):
    name, lat, lon, tz = c
    return {"name": name, "lat": round(max(-60, min(66, lat + rng.uniform(-0.3, 0.3))), 4),
            "lon": round(lon + rng.uniform(-0.3, 0.3), 4), "tz": tz}


def local_info(utc_dt, tz):
    z = ZI(tz); l = utc_dt.astimezone(z)
    return l.replace(tzinfo=None).isoformat(timespec="seconds"), int(l.utcoffset().total_seconds() // 60)


def chart(cid, cat, label, place, utc_dt, extra=None, local_status="normal", local_in=None):
    jd = to_jd(utc_dt)
    pl = {}
    for n, b in PLANETS:
        lon, sp = body_lon(jd, b)
        pl[n] = {"lon": round(lon, 6), "speed": round(sp, 6), "retro": sp < 0}
    for nm, b in (("RahuMean", swe.MEAN_NODE), ("RahuTrue", swe.TRUE_NODE)):
        lon, sp = body_lon(jd, b)
        pl[nm] = {"lon": round(lon, 6), "speed": round(sp, 6), "retro": sp < 0}
        pl["Ketu" + nm[4:]] = {"lon": round(norm(lon + 180), 6), "speed": round(sp, 6), "retro": sp < 0}
    houses = {}
    asc = None
    for hn, code in HS.items():
        cusps, ascmc = swe.houses_ex(jd, place["lat"], place["lon"], code, swe.FLG_SIDEREAL)
        houses[hn] = [round(c, 6) for c in cusps]
        asc = ascmc[0]
        mc = ascmc[1]
    lagna = round(asc, 6)
    houses["whole_sign"] = [round(math.floor(lagna / 30) * 30 % 360 + 30 * i, 6) % 360 for i in range(12)]
    loc, off = local_in or local_info(utc_dt, place["tz"])
    rec = {"id": cid, "category": cat, "label": label, "place": place, "local": loc, "utc_offset_min": off,
           "local_status": local_status, "utc": iso(utc_dt), "jd_ut": round(jd, 8),
           "ayanamsa": round(swe.get_ayanamsa_ut(jd), 6), "lagna": lagna, "mc": round(mc, 6),
           "planets": pl, "houses": houses}
    if extra: rec["boundary"] = extra
    return rec


def rand_utc(y0=1900, y1=2100):
    a = dt.datetime(y0, 1, 2, tzinfo=UTC); b = dt.datetime(y1, 12, 30, tzinfo=UTC)
    return a + dt.timedelta(seconds=rng.randrange(int((b - a).total_seconds())))


charts = []
def add(cat, label, place, utc_dt, **kw):
    cid = f"c{len(charts)+1:03d}"
    charts.append(chart(cid, cat, label, place, utc_dt, **kw))

# 1. random, spread over places and 1900..2100
for i in range(100):
    c = rng.choice(WORLD)
    add("random", f"random {c[0]}", place_jitter(c), rand_utc())

# 2. time zone and daylight-saving edge cases (local wall time given; resolved with the IANA database)
TZCASES = [
    ("Asia/Kolkata", "1901-03-05T06:30:00", "Kolkata", 22.57, 88.36, "tzdata: Madras/Calcutta mean time before 1906"),
    ("Asia/Kolkata", "1943-07-01T09:15:00", "Delhi", 28.61, 77.21, "war time +06:30, 1942-45"),
    ("Asia/Kolkata", "1945-10-14T23:50:00", "Indore", 22.72, 75.86, "just before the end of war time"),
    ("Asia/Kolkata", "1962-11-15T14:00:00", "Mumbai", 19.08, 72.88, "1962 Indian emergency DST period"),
    ("Asia/Kolkata", "1985-06-21T05:45:00", "Indore", 22.72, 75.86, "ordinary IST"),
    ("Asia/Kolkata", "2000-01-01T00:00:00", "Chennai", 13.08, 80.27, "midnight, year start"),
    ("Asia/Kathmandu", "1985-12-31T23:55:00", "Kathmandu", 27.72, 85.32, "offset +05:30, before 1986 change to +05:45"),
    ("Asia/Kathmandu", "1986-01-01T00:10:00", "Kathmandu", 27.72, 85.32, "offset +05:45 just after the change"),
    ("America/New_York", "2024-03-10T02:30:00", "New York", 40.71, -74.01, "spring-forward gap: time does not exist"),
    ("America/New_York", "2024-11-03T01:30:00", "New York", 40.71, -74.01, "fall-back overlap: ambiguous (first occurrence used)"),
    ("America/Chicago", "1973-01-06T08:00:00", "Houston", 29.76, -95.37, "1973 early DST"),
    ("Europe/London", "1969-07-20T20:17:00", "London", 51.51, -0.13, "British Standard Time (+1 all year, 1968-71)"),
    ("Europe/London", "1996-10-27T01:30:00", "London", 51.51, -0.13, "fall-back overlap"),
    ("Australia/Lord_Howe", "2020-01-15T12:00:00", "Lord Howe", -31.55, 159.08, "30 minute DST"),
    ("Australia/Sydney", "2019-04-07T02:30:00", "Sydney", -33.87, 151.21, "southern hemisphere fall-back overlap"),
    ("Pacific/Apia", "2011-12-31T09:00:00", "Apia", -13.83, -171.76, "date line jump: 30 Dec 2011 did not exist"),
    ("Asia/Dubai", "1950-08-15T06:00:00", "Dubai", 25.20, 55.27, "pre-1960s Gulf offsets"),
    ("Europe/Moscow", "2011-03-27T02:30:00", "Moscow", 55.76, 37.62, "permanent +04 introduced 2011"),
    ("America/Sao_Paulo", "2018-11-04T00:30:00", "Sao Paulo", -23.55, -46.63, "midnight DST gap"),
    ("Asia/Kolkata", "2026-12-10T12:00:00", "Indore", 22.72, 75.86, "present day"),
]
for tz, ltxt, nm, la, lo, why in TZCASES:
    z = ZI(tz); naive = dt.datetime.fromisoformat(ltxt)
    a = naive.replace(tzinfo=z, fold=0); b = naive.replace(tzinfo=z, fold=1)
    status = "normal"
    if a.utcoffset() != b.utcoffset():
        # gap or overlap?  In a gap, fold=0 offset is the pre-transition (smaller... ) one; round-trip tells us.
        rt = a.astimezone(UTC).astimezone(z).replace(tzinfo=None)
        status = "gap" if rt != naive else "ambiguous"
    u = a.astimezone(UTC)
    off = int(a.utcoffset().total_seconds() // 60)
    # for a gap, report the offset actually used (pre-transition) and the wall time as typed
    add("timezone", f"{nm}: {why}", {"name": nm, "lat": la, "lon": lo, "tz": tz}, u, local_status=status, local_in=(ltxt, off))

# 3. extreme latitudes 60S..66N, all seasons
for i in range(20):
    lat = [-60, -58, -55, -50, -45, -30, 0, 0.5, 30, 50, 55, 58, 60, 62, 63, 64, 65, 65.5, 66, 66][i]
    lon = rng.uniform(-170, 170)
    tz = "UTC"
    add("extreme-latitude", f"latitude {lat}", {"name": f"lat {lat}", "lat": lat, "lon": round(lon, 3), "tz": tz}, rand_utc(1950, 2060))

# 4/5/6. boundary charts: 20 each; instant within +-60 s of the boundary
def near_boundary(f, step, limit=3.0):
    jd = to_jd(rand_utc(1930, 2090))
    return next_crossing(f, jd, step, limit_days=limit)

def lagna_f(lat, lon):
    return lambda jd: swe.houses_ex(jd, lat, lon, b"A", swe.FLG_SIDEREAL)[1][0]

def boundary_cases(cat, nm, make):
    for i in range(20):
        c = rng.choice(CITIES); pl = place_jitter(c)
        f, step, kind = make(i, pl)
        jd = near_boundary(f, step, 40.0 if kind == "sun-sign" else 3.0)
        off = rng.choice([-55, -40, -20, -5, 5, 20, 40, 55])
        jd2 = jd + off / 86400.0
        t = from_jd(jd2)
        add(cat, f"{nm}, {off:+d} s from boundary ({kind})", pl, t, extra={"kind": kind, "offset_s": off})

def sign_make(i, pl):
    if i < 10: return moon_lon, 30.0, "moon-sign"
    if i < 15: return sun_lon, 30.0, "sun-sign"
    return lagna_f(pl["lat"], pl["lon"]), 30.0, "lagna-sign"
boundary_cases("sign-boundary", "sign change", sign_make)
boundary_cases("nakshatra-boundary", "nakshatra change", lambda i, pl: (moon_lon, 360.0 / 27, "moon-nakshatra"))
def tithi_make(i, pl):
    return elong, 12.0, "tithi"
boundary_cases("tithi-boundary", "tithi change", tithi_make)

assert len(charts) == 200, len(charts)
write_json(OUT, {"generator": "tools/fixtures/gen_charts.py", "oracle": f"pyswisseph {swe.version} Moshier, Lahiri (SIDM_LAHIRI)",
                 "seed": SEED, "count": len(charts), "charts": charts})
print("wrote", len(charts), "charts")
