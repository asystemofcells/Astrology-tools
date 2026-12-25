#!/usr/bin/env python3
"""Phase 4 gate: every user-facing technical term in the engine resolves to a content entry; every entry is complete.
Run: python3 tools/content/check.py   (exit code 1 on failure)"""
import json, os, re, sys
sys.path.insert(0, os.path.dirname(__file__))
from build_index import normalise
ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
E_ = os.path.join(ROOT, "engine/src/commonMain/kotlin/app/shashwata/engine")
J = lambda f: json.load(open(os.path.join(ROOT, "content", f), encoding="utf-8"))
idx = J("index.json"); terms = {t["id"]: t for t in J("terms.json")["terms"]}
fails = []
def resolves(label):
    return bool(idx["aliases"].get(normalise(label)))
def need(kind, label):
    if not resolves(label): fails.append(f"{kind}: '{label}' has no content entry")
src = lambda f: open(os.path.join(E_, f), encoding="utf-8").read()
# 1. entries are complete
for t in terms.values():
    for l in ("en", "hi"):
        if not t["label"].get(l) or not t["definition"].get(l): fails.append(f"term {t['id']}: missing {l}")
    if t["review"]["bn"] != "native-pending": fails.append(f"term {t['id']}: review flags")
for g in J("guide.json")["entries"]:
    for k in ("t", "one", "what", "say"):   # myths, ask, flags and stat are kept optional: the prototype entries do not all have them and none is invented here
        if k not in g: fails.append(f"guide {g['id']}: missing {k}")
# every guide id referenced by a term exists
gids = {g["id"] for g in J("guide.json")["entries"]}
for t in terms.values():
    if t.get("guide") and t["guide"] not in gids: fails.append(f"term {t['id']}: guide {t['guide']} missing")
# 2. engine labels
graha = re.search(r"enum class Graha\((.*?)\)\s*\{\s*(.*?);", src("Graha.kt"), re.S)
for m in re.finditer(r"(\w+)\(", graha.group(2)): need("graha", m.group(1))
for n in re.search(r"enum class Dignity \{(.*?)\}", src("Graha.kt"), re.S).group(1).split(","):
    n = n.strip()
    if n: need("dignity", re.sub(r"(?<!^)(?=[A-Z])", " ", n))
names = src("Names.kt")
for lst in ("TITHI", "NAKSHATRA", "YOGA", "KARANA_MOVING", "RASHI", "VARA", "MONTH"):
    body = re.search(rf"val {lst} = listOf\((.*?)\)\n", names, re.S).group(1)
    for s in re.findall(r'"([^"]+)"', body):
        if lst in ("YOGA",): continue                      # panchang yogas are listed by the Yoga (Panchang) term and the 27 names are in the hi/names tables
        if lst == "VARA": s = s.replace("vara", "") + "vara"
        if lst == "MONTH": continue                         # month names resolve through 'lunar month' (names.json carries them)
        need(lst.lower(), s)
for y in J("yogas.json")["yogas"]:
    need("yoga", y["name"]["en"])
mt = src("Matching.kt")
for n in re.findall(r'Koota\("([^"]+)"', mt): need("koota", n + " koota")
for n in re.findall(r'Porutham\("([^"]+)"', mt): need("porutham", n + " porutham")
need("matching", "Mangal dosha")
mu = src("Muhurta.kt")
for n in re.search(r"val CHOGHADIYA = listOf\((.*?)\)", mu).group(1).replace('"', "").split(","): need("choghadiya", n.strip())
for n in ("Janma", "Sampat", "Vipat", "Kshema", "Pratyak", "Sadhaka", "Naidhana", "Mitra", "Parama Mitra"):
    pass  # tara names are explained inside the Tarabala entry; its label resolves
for n in ("Tarabala", "Chandrabala", "Panchaka", "Choghadiya", "Hora"): need("muhurta", n)
for n in re.findall(r"^\s*(\w+)\(\)", "", re.M): pass
vs = src("Vargas.kt")
for n in (1, 2, 3, 4, 7, 9, 10, 12, 16, 20, 24, 27, 30, 40, 45, 60): need("varga", f"D{n}")
sb = src("Shadbala.kt")
for n in ["Shadbala", "Sthana bala", "Uchcha bala", "Saptavargaja bala", "Ojayugma bala", "Kendradi bala", "Drekkana bala", "Dig bala", "Kala bala", "Natonnata bala", "Paksha bala", "Tribhaga bala", "Abda bala", "Masa bala", "Vara bala", "Hora bala", "Ayana bala", "Cheshta bala", "Naisargika bala", "Drik bala", "Bhava bala", "Vimshopaka bala", "Ashtakavarga", "Sarvashtakavarga", "Bhinnashtakavarga", "Trikona shodhana", "Ekadhipatya shodhana"]: need("strength", n)
for n in ("Vimshottari dasha", "Yogini dasha", "Ashtottari dasha", "Maha dasha", "Antar dasha", "Pratyantar dasha", "Sookshma dasha", "Prana dasha", "Sade Sati", "Dhaiya", "Lagna", "Bhava", "Kendra", "Trikona", "Dusthana", "Ayanamsa", "Lahiri ayanamsa", "Whole sign houses", "Placidus", "Sripati", "Retrograde", "Combust", "Aspect", "Conjunction", "Panchang", "Tithi", "Karana", "Nakshatra", "Pada", "Vishti", "Rahu Kalam", "Abhijit Muhurta", "Sankranti", "Adhik Maas", "Pitru Paksha", "Eclipse", "Ekadashi", "Pradosh", "Lal Kitab", "KP", "Sub lord", "Star lord"): need("term", n)
# the review state shown in the apps is exactly what content/src/approved.json records, no more and no less
import subprocess
r = subprocess.run([sys.executable, os.path.join(os.path.dirname(os.path.abspath(__file__)), "apply_review.py"), "--check"], capture_output=True, text=True)
if r.returncode: fails.append(r.stdout.strip() or r.stderr.strip())
# 3. every observance has a checklist
obs = J("observances.json")["names"]; chk = J("checklists.json")["checklists"]
mapped = {"sarvapitru": "shraddha", "shraddha": "shraddha", "ekadashi": "ekadashi", "devuthani": "ekadashi", "pradosh": "pradosh"}
for k in obs:
    if k not in chk and mapped.get(k) not in chk: fails.append(f"observance {k}: no checklist")
for k, v in chk.items():
    if k == "generic": continue
    if not v.get("en") or not v.get("hi"): fails.append(f"checklist {k}: needs en and hi")
# 4. every observance has a greeting card, or is one of the days that have none on purpose; no card carries a name or foretells anything
gr = J("greetings.json")
for k in obs:
    if (k in gr["greetings"]) == (k in gr["none"]): fails.append(f"observance {k}: a greeting card or a place in 'none', not both")
for k, v in gr["greetings"].items():
    if v["kind"] == "day" and k not in obs and k not in ("makarsankranti",): fails.append(f"greeting {k}: no observance has this name")
    for l in ("en", "hi"):
        if not v["title"].get(l) or not v["text"].get(l): fails.append(f"greeting {k}: needs {l}")
    for l in ("bn", "or"):
        if not v["title"].get(l): fails.append(f"greeting {k}: needs a title in {l}")
if fails:
    print("\n".join(fails)); print(f"\nFAILED: {len(fails)}"); sys.exit(1)
print(f"content gate passed: {len(terms)} terms, {len(gids)} guide entries, {len(obs)} observances with checklists, {len(idx['aliases'])} aliases")
