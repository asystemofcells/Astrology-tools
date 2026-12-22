"""Shared helpers for fixture generators. DEV ONLY: pyswisseph must never be a dependency of shipped code.

Swiss Ephemeris is used with the built-in Moshier ephemeris (no data files needed): about 1 arcsecond for the
planets and 3 arcseconds for the Moon, 1800 to 2100. That is far below the 1 arcminute tolerance we test against.
"""
import math
import json
import datetime as dt
import zoneinfo
import swisseph as swe

ZI = zoneinfo.ZoneInfo
SEED = 20261210
FLAGS = swe.FLG_MOSEPH | swe.FLG_SIDEREAL | swe.FLG_SPEED
swe.set_sid_mode(swe.SIDM_LAHIRI)

PLANETS = [("Sun", swe.SUN), ("Moon", swe.MOON), ("Mars", swe.MARS), ("Mercury", swe.MERCURY),
           ("Jupiter", swe.JUPITER), ("Venus", swe.VENUS), ("Saturn", swe.SATURN)]

# 25 cities used for Panchang fixtures: name, lat, lon, tz id
CITIES = [
    ("Indore", 22.7196, 75.8577, "Asia/Kolkata"), ("Delhi", 28.6139, 77.2090, "Asia/Kolkata"),
    ("Mumbai", 19.0760, 72.8777, "Asia/Kolkata"), ("Kolkata", 22.5726, 88.3639, "Asia/Kolkata"),
    ("Chennai", 13.0827, 80.2707, "Asia/Kolkata"), ("Bengaluru", 12.9716, 77.5946, "Asia/Kolkata"),
    ("Hyderabad", 17.3850, 78.4867, "Asia/Kolkata"), ("Ahmedabad", 23.0225, 72.5714, "Asia/Kolkata"),
    ("Pune", 18.5204, 73.8567, "Asia/Kolkata"), ("Bhubaneswar", 20.2961, 85.8245, "Asia/Kolkata"),
    ("Puri", 19.8135, 85.8312, "Asia/Kolkata"), ("Cuttack", 20.4625, 85.8830, "Asia/Kolkata"),
    ("Varanasi", 25.3176, 82.9739, "Asia/Kolkata"), ("Ujjain", 23.1765, 75.7885, "Asia/Kolkata"),
    ("Jaipur", 26.9124, 75.7873, "Asia/Kolkata"), ("Lucknow", 26.8467, 80.9462, "Asia/Kolkata"),
    ("Guwahati", 26.1445, 91.7362, "Asia/Kolkata"), ("Thiruvananthapuram", 8.5241, 76.9366, "Asia/Kolkata"),
    ("Kathmandu", 27.7172, 85.3240, "Asia/Kathmandu"), ("Houston", 29.7604, -95.3698, "America/Chicago"),
    ("New York", 40.7128, -74.0060, "America/New_York"), ("London", 51.5074, -0.1278, "Europe/London"),
    ("Dubai", 25.2048, 55.2708, "Asia/Dubai"), ("Singapore", 1.3521, 103.8198, "Asia/Singapore"),
    ("Sydney", -33.8688, 151.2093, "Australia/Sydney"),
]

# World places used for the random charts: name, lat, lon, tz id (positions are jittered a little)
WORLD = CITIES + [
    ("Ushuaia", -54.8019, -68.3030, "America/Argentina/Ushuaia"), ("Punta Arenas", -53.1638, -70.9171, "America/Punta_Arenas"),
    ("Hobart", -42.8821, 147.3272, "Australia/Hobart"), ("Wellington", -41.2866, 174.7756, "Pacific/Auckland"),
    ("Cape Town", -33.9249, 18.4241, "Africa/Johannesburg"), ("Buenos Aires", -34.6037, -58.3816, "America/Argentina/Buenos_Aires"),
    ("Nairobi", -1.2921, 36.8219, "Africa/Nairobi"), ("Quito", -0.1807, -78.4678, "America/Guayaquil"),
    ("Lagos", 6.5244, 3.3792, "Africa/Lagos"), ("Colombo", 6.9271, 79.8612, "Asia/Colombo"),
    ("Tokyo", 35.6762, 139.6503, "Asia/Tokyo"), ("Moscow", 55.7558, 37.6173, "Europe/Moscow"),
    ("Los Angeles", 34.0522, -118.2437, "America/Los_Angeles"), ("Toronto", 43.6532, -79.3832, "America/Toronto"),
    ("Reykjavik", 64.1466, -21.9426, "Atlantic/Reykjavik"), ("Fairbanks", 64.8378, -147.7164, "America/Anchorage"),
    ("Oulu", 65.0121, 25.4651, "Europe/Helsinki"), ("Arkhangelsk", 64.5401, 40.5433, "Europe/Moscow"),
    ("Mauritius", -20.1609, 57.5012, "Indian/Mauritius"), ("Fiji", -18.1248, 178.4501, "Pacific/Fiji"),
]


def to_jd(d_utc):
    """datetime (aware, UTC) -> UT1 Julian day (UTC treated as UT1; <0.9 s apart since 1972)."""
    d = d_utc.astimezone(dt.timezone.utc)
    return swe.utc_to_jd(d.year, d.month, d.day, d.hour, d.minute, d.second + d.microsecond / 1e6, 1)[1]


def from_jd(jd):
    y, mo, d, h, mi, s = swe.jdut1_to_utc(jd, 1)
    sec = int(s)
    micro = int(round((s - sec) * 1e6))
    base = dt.datetime(y, mo, d, h, mi, sec, tzinfo=dt.timezone.utc)
    return base + dt.timedelta(microseconds=micro)


def iso(d):
    return d.astimezone(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%S.%f")[:-3] + "Z"


def norm(x):
    return x % 360.0


def sd(a, b):
    """signed difference a-b wrapped to (-180,180]"""
    d = (a - b) % 360.0
    return d - 360.0 if d > 180 else d


def body_lon(jd, body):
    xx, _ = swe.calc_ut(jd, body, FLAGS)
    return xx[0], xx[3]


def sun_lon(jd): return body_lon(jd, swe.SUN)[0]
def moon_lon(jd): return body_lon(jd, swe.MOON)[0]
def elong(jd): return norm(moon_lon(jd) - sun_lon(jd))   # tropical == sidereal difference
def yoga_lon(jd): return norm(sun_lon(jd) + moon_lon(jd))


def next_crossing(f, jd, step_deg, step_days=1 / 144.0, limit_days=3.0):
    """JD when f (increasing, wraps at 360) next reaches a multiple of step_deg after jd."""
    v0 = f(jd)
    k = math.floor(v0 / step_deg) + 1
    target = (k * step_deg) % 360.0
    a, b = jd, jd
    while True:
        b = a + step_days
        if sd(f(b), target) >= 0 and sd(f(a), target) < 0:
            break
        a = b
        if a - jd > limit_days:
            raise RuntimeError("no crossing")
    for _ in range(60):
        m = (a + b) / 2
        if sd(f(m), target) >= 0: b = m
        else: a = m
        if b - a < 1e-9: break
    return (a + b) / 2


def prev_crossing(f, jd, step_deg, step_days=1 / 144.0, limit_days=3.0):
    v0 = f(jd)
    k = math.floor(v0 / step_deg)
    target = (k * step_deg) % 360.0
    b = jd
    a = jd
    while True:
        a = b - step_days
        if sd(f(a), target) < 0 and sd(f(b), target) >= 0:
            break
        b = a
        if jd - b > limit_days:
            raise RuntimeError("no crossing")
    for _ in range(60):
        m = (a + b) / 2
        if sd(f(m), target) >= 0: b = m
        else: a = m
        if b - a < 1e-9: break
    return (a + b) / 2


def sun_rise_set(jd_start, lat, lon):
    """First sunrise and following sunset after jd_start. Upper limb, standard refraction (Drik convention)."""
    geo = (lon, lat, 0.0)
    r = swe.rise_trans(jd_start, swe.SUN, swe.CALC_RISE, geo, 1013.25, 15.0, swe.FLG_MOSEPH)
    rise = r[1][0]
    s = swe.rise_trans(rise, swe.SUN, swe.CALC_SET, geo, 1013.25, 15.0, swe.FLG_MOSEPH)
    return rise, s[1][0]


def write_json(path, obj):
    with open(path, "w") as fh:
        json.dump(obj, fh, indent=1, ensure_ascii=False)
        fh.write("\n")
