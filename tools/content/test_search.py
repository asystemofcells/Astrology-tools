#!/usr/bin/env python3
"""Retrieval checks: every expectation is an entry the author wrote (alias or title), not a generated answer."""
import os, sys, unittest
sys.path.insert(0, os.path.dirname(__file__))
from search import search

CASES = [("kal sarp dosh", "guide", "kaalsarp"), ("manglik", "guide", "mangal"), ("sade satti", "guide", "sadesati"), ("साढ़ेसाती", "guide", "sadesati"),
         ("পিতৃপক্ষ", "guide", "pitrupaksha"), ("ସାଢ଼େସାତୀ", "guide", "sadesati"), ("shradh", "guide", "pitrupaksha"), ("rahu kaal", "term", "rahu_kalam"),
         ("chaughadiya", "term", "choghadiya"), ("ayanansh", "term", "ayanamsa"), ("navamsa", "term", "varga_d9"), ("ashtakavarga", "term", "ashtakavarga"),
         ("shadbala", "term", "shadbala"), ("gun milan", "guide", "gunmilan"), ("पंचांग", "term", "panchang"), ("tithi", "term", "tithi"), ("lagna", "term", "lagna")]

class T(unittest.TestCase):
    def test_cases(self):
        for q, kind, id in CASES:
            exact, near = search(q, 5)
            hit = [(e["kind"], e["id"]) for e in exact] + [(k, i) for _, k, i in near]
            self.assertIn((kind, id), hit, f"{q!r} did not find {kind}:{id}; got {hit[:6]}")

    def test_guide_fields_have_four_languages_for_titles(self):
        import json
        for g in json.load(open(os.path.join(os.path.dirname(__file__), "..", "..", "content", "guide.json"), encoding="utf-8"))["entries"]:
            self.assertEqual({"en", "hi", "bn", "or"}, set(g["t"]), g["id"])

if __name__ == "__main__": unittest.main()
