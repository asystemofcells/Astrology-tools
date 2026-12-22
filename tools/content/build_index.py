#!/usr/bin/env python3
"""Builds content/index.json: the retrieval index over the guide and the terms.

Two parts, both built only from authored text (no generated text):
 1. aliases: normalised alias -> list of {kind, id}. Normalisation: Unicode NFKC, lower case, combining marks removed for Latin only
    (Devanagari, Bengali and Odia vowel signs are kept because they change the word), punctuation to space, spaces collapsed.
 2. vectors: a small multilingual embedding. Character 3-grams of each entry's label, aliases and one-line description are hashed
    into 256 dimensions with a sign bit of an FNV-1a hash, weighted by 1+log(count), L2-normalised and stored as int8. It needs no model download, works
    in every script, and is deterministic. A learned multilingual model can replace it behind the same file format ("method": field).
Run: python3 tools/content/build_index.py"""
import json, math, os, re, unicodedata
ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
C = lambda f: json.load(open(os.path.join(ROOT, "content", f), encoding="utf-8"))
DIM = 256

def normalise(s):
    s = unicodedata.normalize("NFKC", s).lower()
    out = []
    for ch in s:
        cat = unicodedata.category(ch)
        if cat.startswith("M") and ord(ch) < 0x0900: continue            # strip Latin diacritics only
        out.append(ch if cat[0] in "LMN" else " ")
    return re.sub(r"\s+", " ", "".join(out)).strip()

def grams(s, n=3):
    s = f" {normalise(s)} "
    return [s[i:i + n] for i in range(max(len(s) - n + 1, 1))]

def embed(text):
    v = [0.0] * DIM; counts = {}
    for g in grams(text): counts[g] = counts.get(g, 0) + 1
    for g, c in counts.items():
        h = 0xcbf29ce484222325                                   # FNV-1a, 64 bit, over the UTF-8 bytes (the page repeats this in JavaScript)
        for b in g.encode("utf-8"): h = ((h ^ b) * 0x100000001b3) & 0xFFFFFFFFFFFFFFFF
        v[h % DIM] += (1 if (h >> 63) & 1 else -1) * (1 + math.log(c))
    n = math.sqrt(sum(x * x for x in v)) or 1.0
    return [round(x / n * 127) for x in v]

def main():
    entries = []   # kind, id, title(en,hi), text for embedding, aliases
    for t in C("terms.json")["terms"]:
        entries.append(("term", t["id"], t["label"], " ".join([t["label"]["en"], t["label"]["hi"], t["definition"]["en"]]), t["aliases"] + list(t["label"].values())))
    for g in C("guide.json")["entries"]:
        entries.append(("guide", g["id"], g["t"], " ".join([g["t"]["en"], g["t"].get("hi", ""), g["one"]["en"]]), list(g["alias"]) + list(g["t"].values())))
    aliases = {}
    for kind, id, _, _, al in entries:
        for a in al:
            n = normalise(a)
            if n: aliases.setdefault(n, [])
            if n and {"kind": kind, "id": id} not in aliases[n]: aliases[n].append({"kind": kind, "id": id})
    out = {"version": 1, "method": "char-3gram-fnv1a-signed-256-int8", "dim": DIM,
           "note": "Built from authored text only. No generated text.",
           "aliases": dict(sorted(aliases.items())),
           "items": [{"kind": k, "id": i, "title": t, "v": embed(x)} for k, i, t, x, _ in entries]}
    json.dump(out, open(os.path.join(ROOT, "content", "index.json"), "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    print(len(entries), "items,", len(aliases), "aliases")

if __name__ == "__main__": main()
