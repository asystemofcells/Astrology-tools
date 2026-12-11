#!/usr/bin/env python3
"""Reference query for content/index.json (the apps and the site implement the same steps in their own language):
exact normalised alias match first; otherwise cosine similarity over the int8 vectors. Usage: search.py "query" """
import json, math, os, sys
sys.path.insert(0, os.path.dirname(__file__))
from build_index import normalise, embed
IDX = json.load(open(os.path.join(os.path.dirname(__file__), "..", "..", "content", "index.json"), encoding="utf-8"))
def search(q, k=5):
    n = normalise(q)
    exact = IDX["aliases"].get(n, [])
    qv = embed(q)
    sc = sorted(((sum(a * b for a, b in zip(qv, it["v"])) / (127 * 127), it) for it in IDX["items"]), key=lambda x: -x[0])
    return exact, [(round(s, 3), it["kind"], it["id"]) for s, it in sc[:k]]
if __name__ == "__main__":
    e, s = search(" ".join(sys.argv[1:])); print("exact:", e); print("nearest:", s)
