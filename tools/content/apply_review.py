#!/usr/bin/env python3
"""Writes the approvals in content/src/approved.json into the `review` fields the apps read (terms, guide, checklists, greetings).
Run after an approval is added and after any of the content generators. python3 tools/content/apply_review.py [--check]"""
import json, os, sys
C = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "content")
ok = json.load(open(os.path.join(C, "src", "approved.json"), encoding="utf-8")); wrong = []
def state(kind, i, l): return "approved" if i in ok[kind][l] else "pending"
for f, kind, key in (("terms.json", "terms", "terms"), ("guide.json", "guide", "entries"), ("checklists.json", "checklists", None), ("greetings.json", "greetings", None)):
    p = os.path.join(C, f); raw = open(p, encoding="utf-8").read(); d = json.loads(raw); changed = False
    rows = [(e["id"], e["review"]) for e in d[key]] if key else [(None, d["review"])]
    unknown = set(sum((ok[kind][l] for l in ("en", "hi")), [])) - {i for i, _ in rows} if key else set()
    if unknown: sys.exit(f"{f}: approved.json names entries that do not exist: {sorted(unknown)}")
    for i, r in rows:
        for l in ("en", "hi"):
            want = state(kind, i, l) if key else ("approved" if l in ok[kind] else "pending")
            if r[l] != want: wrong.append(f"{f} {i or ''} {l}: {r[l]}, approved.json says {want}"); r[l] = want; changed = True
    if changed and "--check" not in sys.argv:
        ind = 1 if raw.startswith("{\n ") and not raw.startswith("{\n  ") else 2 if raw.startswith("{\n") else None
        open(p, "w", encoding="utf-8").write(json.dumps(d, ensure_ascii=False, indent=ind))
if "--check" in sys.argv and wrong: print("\n".join(wrong)); sys.exit(1)
print("review fields match approved.json" if not wrong else f"{len(wrong)} review fields updated")
