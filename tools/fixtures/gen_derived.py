#!/usr/bin/env python3
"""Generate fixtures/derived.json: expected values for derived calculations (vargas, dashas, KP lords) on 10 fixture charts.

These are NOT from Swiss Ephemeris, which has no such functions. They come from an independent Python encoding of the same
published rules (explicit sign tables rather than the formulas in the Kotlin engine), run on the Swiss longitudes. They
catch coding mistakes; they cannot catch a misreading of the rule that both encodings share. The hand checks against
Jagannatha Hora in docs/methods/jhora-checklist.md cover that."""
import os, json, bisect, datetime as dt
from lib import write_json, iso, to_jd, from_jd
import swisseph as swe

ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
charts = json.load(open(os.path.join(ROOT, "fixtures", "charts.json")))["charts"]
PICK = ["c001", "c002", "c003", "c025", "c050", "c075", "c101", "c121", "c141", "c161"]
SIGNS = "Ar Ta Ge Cn Le Vi Li Sc Sg Cp Aq Pi".split()

# ---- vargas: explicit start-sign tables. Sign index 0 = Aries. An "odd" sign has an even index.
def tbl(f): return [f(i) for i in range(12)]
ODD = lambda i: i % 2 == 0
STARTS = {   # n: (size in degrees, start sign of the run for each sign, or None for the special cases)
    3: (10.0, tbl(lambda i: i), [0, 4, 8]),
    4: (7.5, tbl(lambda i: i), [0, 3, 6, 9]),
    7: (30 / 7, tbl(lambda i: i if ODD(i) else (i + 6) % 12), None),
    9: (30 / 9, [0, 9, 6, 3, 0, 9, 6, 3, 0, 9, 6, 3], None),
    10: (3.0, tbl(lambda i: i if ODD(i) else (i + 8) % 12), None),
    12: (2.5, tbl(lambda i: i), None),
    16: (30 / 16, tbl(lambda i: [0, 4, 8][i % 3]), None),
    20: (1.5, tbl(lambda i: [0, 8, 4][i % 3]), None),
    24: (1.25, tbl(lambda i: 4 if ODD(i) else 3), None),
    27: (30 / 27, tbl(lambda i: [0, 3, 6, 9][i % 4]), None),
    40: (0.75, tbl(lambda i: 0 if ODD(i) else 6), None),
    45: (30 / 45, tbl(lambda i: [0, 4, 8][i % 3]), None),
    60: (0.5, tbl(lambda i: i), None),
}
def varga_sign(lon, n):
    lon %= 360; s = int(lon // 30); d = lon - s * 30
    if n == 1: return s
    if n == 2:
        return (4 if d < 15 else 3) if ODD(s) else (3 if d < 15 else 4)
    if n == 30:
        edges = [5, 10, 18, 25, 30] if ODD(s) else [5, 12, 20, 25, 30]
        rulers = [0, 10, 8, 2, 6] if ODD(s) else [1, 5, 11, 9, 7]
        return rulers[next(i for i, e in enumerate(edges) if d < e)]
    size, starts, offs = STARTS[n]
    k = min(int((d + 1e-9) // size), int(round(30 / size)) - 1)
    return (starts[s] + (offs[k] if offs else k)) % 12
def vargas_for(lon):
    return {str(n): varga_sign(lon, n) for n in (1, 2, 3, 4, 7, 9, 10, 12, 16, 20, 24, 27, 30, 40, 45, 60)}

# ---- Vimshottari and friends
YEAR = 365.2425
VIM = [("Ketu", 7), ("Venus", 20), ("Sun", 6), ("Moon", 10), ("Mars", 7), ("Rahu", 18), ("Jupiter", 16), ("Saturn", 19), ("Mercury", 17)]
YOG = [("Mangala", 1), ("Pingala", 2), ("Dhanya", 3), ("Bhramari", 4), ("Bhadrika", 5), ("Ulka", 6), ("Siddha", 7), ("Sankata", 8)]
ASH = [("Sun", 6), ("Moon", 15), ("Mars", 8), ("Mercury", 17), ("Saturn", 10), ("Jupiter", 19), ("Rahu", 12), ("Venus", 21)]
ASH_NAK = {}   # nakshatra index -> (lord index, position in group, group size)
groups = [("Sun", ["Ardra", "Punarvasu", "Pushya", "Ashlesha"]), ("Moon", ["Magha", "Purva Phalguni", "Uttara Phalguni"]), ("Mars", ["Hasta", "Chitra", "Swati"]),
          ("Mercury", ["Vishakha", "Anuradha", "Jyeshtha", "Mula"]), ("Saturn", ["Purva Ashadha", "Uttara Ashadha", "Shravana"]), ("Jupiter", ["Dhanishta", "Shatabhisha", "Purva Bhadrapada"]),
          ("Rahu", ["Uttara Bhadrapada", "Revati", "Ashwini"]), ("Venus", ["Bharani", "Krittika", "Rohini", "Mrigashira"])]
NAKS = ["Ashwini", "Bharani", "Krittika", "Rohini", "Mrigashira", "Ardra", "Punarvasu", "Pushya", "Ashlesha", "Magha", "Purva Phalguni", "Uttara Phalguni", "Hasta", "Chitra", "Swati", "Vishakha", "Anuradha", "Jyeshtha", "Mula", "Purva Ashadha", "Uttara Ashadha", "Shravana", "Dhanishta", "Shatabhisha", "Purva Bhadrapada", "Uttara Bhadrapada", "Revati"]
for gi, (lord, names) in enumerate(groups):
    for pos, nm in enumerate(names): ASH_NAK[NAKS.index(nm)] = (gi, pos, len(names))

def sub_periods(system, idx, start, length, depth, total):
    out = []
    for k in range(len(system)):
        j = (idx + k) % len(system); l = length * system[j][1] / total
        node = {"lord": system[j][0], "start": start, "end": start + l}
        if depth > 1: node["sub"] = sub_periods(system, j, start, l, depth - 1, total)
        out.append(node); start += l
    return out

def to_iso_ut(jd): return iso(from_jd(jd))

def dasha(system, total, jd_birth, idx, elapsed, levels):
    top = []; vstart = jd_birth - elapsed * system[idx][1] * YEAR; i = idx
    while vstart - jd_birth < 120 * YEAR:
        L = system[i][1] * YEAR; node = {"lord": system[i][0], "start": max(vstart, jd_birth), "end": vstart + L}
        if levels > 1: node["sub"] = sub_periods(system, i, vstart, L, levels - 1, total)
        top.append(node); vstart += L; i = (i + 1) % len(system)
    return top

def flatten(nodes, depth, maxd, keep):
    out = []
    for n in nodes:
        if n["end"] <= keep: continue
        d = {"lord": n["lord"], "start": to_iso_ut(max(n["start"], keep)), "end": to_iso_ut(n["end"])}
        if depth < maxd and "sub" in n: d["sub"] = flatten(n["sub"], depth + 1, maxd, keep)
        out.append(d)
    return out

def running(nodes, jd):
    path = []
    while True:
        hit = next((n for n in nodes if n["start"] <= jd < n["end"]), None)
        if not hit: break
        path.append(hit["lord"]); nodes = hit.get("sub", [])
    return path

# ---- KP: explicit table of all 243 subs and 2187 sub-subs along the zodiac
VYEARS = {n: y for n, y in VIM}
ORDER = [n for n, _ in VIM]
def build_kp():
    edges = []; sub_lords = []; step = 360.0 / 27; pos = 0.0
    for nk in range(27):
        star = ORDER[nk % 9]; si = ORDER.index(star)
        for a in range(9):
            sl = ORDER[(si + a) % 9]; sw = step * VYEARS[sl] / 120.0
            for b in range(9):
                ssl = ORDER[(ORDER.index(sl) + b) % 9]; ssw = sw * VYEARS[ssl] / 120.0
                pos += ssw; edges.append(pos); sub_lords.append((star, sl, ssl))
    return edges, sub_lords
KP_EDGES, KP_LORDS = build_kp()
def kp(lon):
    i = bisect.bisect_right(KP_EDGES, lon % 360.0); return KP_LORDS[min(i, len(KP_LORDS) - 1)]

out = []
for cid in PICK:
    c = next(x for x in charts if x["id"] == cid)
    jd = c["jd_ut"]
    pl = {k: v["lon"] for k, v in c["planets"].items() if k in ("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn", "RahuMean", "KetuMean")}
    pl["Lagna"] = c["lagna"]
    rec = {"id": cid, "vargas": {k: vargas_for(v) for k, v in pl.items()}}
    moon = pl["Moon"]; step = 360 / 27; n = int(moon // step); frac = (moon % step) / step
    vim = dasha(VIM, 120, jd, n % 9, frac, 5)
    yi = ((n + 1) + 3) % 8; yi = (8 if yi == 0 else yi) - 1
    yog = dasha(YOG, 36, jd, yi, frac, 3)
    g, pos, size = ASH_NAK[n]
    ash = dasha(ASH, 108, jd, g, (pos + frac) / size, 3)
    rec["vimshottari"] = flatten(vim, 1, 2, jd)             # maha and antar; deeper levels are checked by the probes
    rec["yogini"] = flatten(yog, 1, 2, jd); rec["ashtottari"] = flatten(ash, 1, 2, jd)
    probes = []
    import random; r = random.Random(sum(map(ord, cid)))
    for _ in range(12):
        t = jd + r.uniform(0.01, 100 * 365)
        path = running(vim, t); probes.append({"time": to_iso_ut(t), "running": path})
    rec["vimshottari_probes"] = probes
    rec["kp"] = {k: dict(zip(("star", "sub", "subsub"), kp(v))) for k, v in pl.items()}
    out.append(rec)
write_json(os.path.join(ROOT, "fixtures", "derived.json"), {"generator": "tools/fixtures/gen_derived.py", "note": "independent Python encoding of the rules, run on Swiss longitudes; see module docstring", "charts": out})
print("wrote", len(out), "charts")
