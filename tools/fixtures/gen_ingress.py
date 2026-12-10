#!/usr/bin/env python3
"""Generate fixtures/ingress.json: sidereal (Lahiri) sign-change instants 1900-2100 for Saturn, Jupiter, mean Rahu."""
import os
import swisseph as swe
from lib import *
OUT = os.path.join(os.path.dirname(__file__), "..", "..", "fixtures", "ingress.json")
BODIES = {"Saturn": swe.SATURN, "Jupiter": swe.JUPITER, "Rahu": swe.MEAN_NODE}
t0 = to_jd(dt.datetime(1900, 1, 1, tzinfo=dt.timezone.utc)) if False else swe.utc_to_jd(1900, 1, 1, 0, 0, 0, 1)[1]
t1 = swe.utc_to_jd(2100, 12, 31, 0, 0, 0, 1)[1]
events = {}
for name, b in BODIES.items():
    f = lambda jd: body_lon(jd, b)[0]
    out = []; jd = t0; s0 = int(f(jd) // 30)
    while jd < t1:
        jn = jd + 1.0; s1 = int(f(jn) // 30)
        if s1 != s0:
            a, c = jd, jn
            for _ in range(60):
                m = (a + c) / 2
                if int(f(m) // 30) == s0: a = m
                else: c = m
                if c - a < 1e-9: break
            tm = (a + c) / 2
            retro = ((s1 - s0) % 12) == 11
            out.append({"time": iso(from_jd(tm)), "from": s0, "to": s1, "retro": retro, "speed": round(body_lon(tm, b)[1], 6)})
        jd, s0 = jn, s1
    events[name] = out
write_json(OUT, {"generator": "tools/fixtures/gen_ingress.py", "oracle": f"pyswisseph {swe.version} Moshier, Lahiri",
                 "range": "1900-01-01..2100-12-31", "events": events})
print({k: len(v) for k, v in events.items()})
