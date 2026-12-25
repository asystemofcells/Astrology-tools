#!/usr/bin/env python3
"""Builds the review sheets in docs/review from content/: what Shashwata R. Baliga has to read (English and Hindi side by side, with room to
tick or correct) and what a Bengali and an Odia writer have to supply. Nothing in the sheets is written here; it is all copied from content/.
  python3 tools/content/make_review.py            writes docs/review/*.html and docs/review/to-write-bn-or.csv
  python3 tools/content/make_review.py --check    fails if the sheets are older than the content"""
import csv, html, io, json, os, re, sys
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", ".."); OUT = os.path.join(ROOT, "docs", "review")
J = lambda f: json.load(open(os.path.join(ROOT, "content", f), encoding="utf-8")); E = html.escape
CSS = """@page{size:A4 landscape;margin:12mm}body{font:11pt/1.5 'Hanken Grotesk','Noto Sans','Noto Sans Devanagari',sans-serif;color:#1C2233;margin:24px auto;max-width:1080px}
h1{font:400 24pt 'Newsreader','Noto Serif','Noto Serif Devanagari',serif;margin:0 0 6px}h2{font:400 15pt 'Newsreader','Noto Serif','Noto Serif Devanagari',serif;margin:28px 0 4px;break-after:avoid}
p{margin:4px 0}table{border-collapse:collapse;width:100%;table-layout:fixed}th{font-weight:500;text-align:left;color:#5B6275;font-size:9.5pt;padding:4px 10px 4px 0}
td{border-top:1px solid #CDD1C6;vertical-align:top;padding:8px 12px 8px 0;overflow-wrap:break-word}tr{break-inside:avoid}.id{color:#5B6275;font-size:8.5pt}
.t{width:7%}.w{width:12%}.x{width:30%}.n{width:21%}.box{display:inline-block;width:14px;height:14px;border:1.2px solid #1C2233;margin-top:3px}thead{display:table-header-group}"""
HOW = ("Tick a row if both languages are right. If something should change, write it in the last column. A blank row means it has not been read yet.",
       "दोनों भाषाएँ ठीक हों तो निशान लगाएँ। कुछ बदलना हो तो अंतिम खाने में लिखें। खाली पंक्ति का अर्थ है कि वह अभी पढ़ी नहीं गई।")
def page(title, title_hi, sections, note=""):
    h = [f'<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width"><title>{E(title)}</title><style>{CSS}</style>',
         f"<h1>{E(title)} · {E(title_hi)}</h1><p>{HOW[0]}</p><p>{HOW[1]}</p>" + (f"<p>{E(note)}</p>" if note else "")]
    for name, rows in sections:
        h.append(f"<h2>{E(name)}</h2><table><thead><tr><th class=t>Right<br>ठीक<th class=w>Part<th class=x>English<th class=x>हिन्दी<th class=n>Correction<br>सुधार</thead>")
        for i, part, en, hi in rows: h.append(f"<tr><td><span class=box></span><td>{E(part)}<br><span class=id>{E(i)}</span><td>{E(en)}<td lang=hi>{E(hi) if hi else '<span class=id>no Hindi text yet</span>'}<td>")
        h.append("</table>")
    return "\n".join(h) + "</html>\n"
def pair(o, n=None): g = lambda l: (o.get(l) or "") if n is None else (o.get(l) or [])[n:n + 1]; return g("en"), g("hi")
def items(o): a, b = o.get("en", []), o.get("hi", []); return [(a[i] if i < len(a) else "", b[i] if i < len(b) else "") for i in range(max(len(a), len(b)))]

files = {}
guide = J("guide.json")["entries"]; HEAD = {"t": "Title", "one": "In one line", "what": "What it is", "say": "What the tradition says", "stat": "How common", "myths": "Often misunderstood", "ask": "Ask", "flags": "Warning sign"}
secs = []
for g in guide:
    rows = []
    for k, n in HEAD.items():
        o = g.get(k)
        if not o: continue
        if isinstance(o.get("en"), list): rows += [(g["id"], f"{n} {i + 1}", a, b) for i, (a, b) in enumerate(items(o))]
        else: rows.append((g["id"], n, *pair(o)))
    secs.append((g["t"]["en"], rows))
files["1-guide.html"] = page("Guide", "मार्गदर्शिका", secs)
obs = J("observances.json")["names"]; chk = J("checklists.json")["checklists"]
files["2-observances.html"] = page("Observances and checklists", "पर्व और सूचियाँ", [((obs.get(k) or {"en": "General list" if k == "generic" else k})["en"], ([(k, "Name", *pair(obs[k]))] if k in obs else []) + [(k, f"Step {i + 1}", a, b) for i, (a, b) in enumerate(items(v))]) for k, v in chk.items()],
    "The steps are common practice only. Say where your own practice, or the texts, differ.")
terms = J("terms.json")["terms"]; cats = {}
for t in terms: cats.setdefault(t["category"], []).append(t)
files["3-terms.html"] = page("Terms", "शब्द", [(c.capitalize(), [(t["id"], " / ".join(x for x in pair(t["label"]) if x), *pair(t["definition"])) for t in ts]) for c, ts in cats.items() if c != "yoga"])
yg = J("yogas.json")["yogas"]; by = {}
for y in yg: by.setdefault(y["category"], []).append(y)
def cite(y): s = y["source"]; return s["text"] + (", chapter " + s["chapter"] if s.get("chapter") else "") + (", verse " + s["verse"] if s.get("verse") else "")
files["4-yogas.html"] = page("Yogas", "योग", [(c.replace("_", " ").capitalize(), [r for y in ys for r in ((y["id"], " / ".join(pair(y["name"])) + " (rule)", *pair(y["plain"])), (y["id"], "What the texts say", *pair(y["tradition"])), (y["id"], "Source to check", cite(y), "")) ]) for c, ys in by.items()],
    "None of the citations has been checked against the printed book yet. Please correct chapter and verse, or strike the source out.")
src = open(os.path.join(ROOT, "engine/src/commonMain/kotlin/app/shashwata/engine/LalKitab.kt"), encoding="utf-8").read()
arr = lambda n: re.findall(r'"([^"]+)"', re.search(rf"val {n} = listOf\((.*?)\)\n", src).group(1)); pakka = re.findall(r"Graha\.(\w+) to (\d+)", src)
names = J("names.json")["names"]["planet"]["hi"]
files["5-lal-kitab.html"] = page("Lal Kitab", "लाल किताब", [("What each house stands for", [(f"house {i + 1}", f"House {i + 1}", a, b) for i, (a, b) in enumerate(zip(arr("HOUSE_THEME_EN"), arr("HOUSE_THEME_HI")))]), ("Permanent house (pakka ghar) of each planet", [("pakka ghar", g, f"House {h}", f"{names[g]}: भाव {h}") for g, h in pakka])],
    "The yearly (varshfal) table is not in the apps. It can be added when a printed source for it is given.")
apps = J("apps.json")["strings"]; files["6-app-words.html"] = page("Words on the screens", "स्क्रीन के शब्द", [("Buttons, labels and notes", [(k, "", *pair(v)) for k, v in apps.items()])])

gr = J("greetings.json"); files["7-greetings.html"] = page("Greeting cards", "शुभकामना कार्ड", [(n, [r for k, v in gr["greetings"].items() if v["kind"] == kind for r in ((k, "Title", *(" ".join(x for x in t if x) for t in zip(pair(v["title"]), pair(v["under"])))), (k, "Message", *pair(v["text"])), *((k, "Message", a, b) for a, b in zip(v.get("more", {}).get("en", []), v.get("more", {}).get("hi", []))))]) for n, kind in (("Festivals and vratas", "day"), ("Days found from another one", "also"), ("Days of the civil calendar", "fixed"), ("Family days", "own"))],
    "Whoever sends a card can change its words first. Pitru Paksha, Sarva Pitru Amavasya, Amavasya and eclipses have no card.")

# what a native Bengali and a native Odia speaker have to write
buf = io.StringIO(); w = csv.writer(buf); w.writerow(["file", "id", "part", "English", "Hindi", "Bengali", "Odia"]); n = 0
def need(f, i, part, o):
    global n
    if not isinstance(o, dict) or "en" not in o or ("bn" in o and "or" in o): return
    for j, (a, b) in enumerate(items(o)) if isinstance(o["en"], list) else [(None, pair(o))]:
        ex = lambda l: "" if l not in o else o[l] if j is None else o[l][j] if j < len(o[l]) else ""
        w.writerow([f, i, part + ("" if j is None else f" {j + 1}"), a, b, ex("bn"), ex("or")]); n += 1
for k, v in apps.items(): need("apps.json", k, "", v)
for k, v in chk.items(): need("checklists.json", k, "step", v)
for g in guide:
    for k in HEAD: need("guide.json", g["id"], HEAD[k], g.get(k))
for k, v in gr["greetings"].items(): need("greetings.json", k, "message", v["text"])
for t in terms: need("terms.json", t["id"], "label", t["label"]); need("terms.json", t["id"], "definition", t["definition"])
files["to-write-bn-or.csv"] = "\ufeff" + buf.getvalue()
files["README.md"] = f"""# Review sheets

Made by `python3 tools/content/make_review.py` from `content/`. Do not edit them by hand.

**For Shashwata R. Baliga.** Open a sheet in a browser and print it (landscape), or read it on a tablet. English and Hindi stand side by side, with a box to tick and a column for corrections. In the order that helps most:

1. `2-observances.html`: names and checklists of the {len(chk) - 1} observances. Shown in the free Android app.
2. `1-guide.html`: the {len(guide)} guide entries. Shown in the free Android app.
3. `6-app-words.html`: {len(apps)} words and notes on the screens.
4. `3-terms.html`: {sum(len(v) for c, v in cats.items() if c != "yoga")} short definitions.
5. `7-greetings.html`: titles and messages of the {len(gr["greetings"])} greeting cards.
6. `4-yogas.html` and `5-lal-kitab.html`: {len(yg)} yoga rules with their sources, and the Lal Kitab houses. Shown in the Jyotish Workbench only.

**For a native Bengali and a native Odia speaker.** `to-write-bn-or.csv` opens in any spreadsheet: {n} pieces of text with the English and Hindi beside them. Until they are written the apps show English and say so.

**Putting approvals in.** Correct the text in `content/` (or its source in `content/src/`), add the entry's id to `content/src/approved.json`, run `python3 tools/content/apply_review.py`, then `python3 tools/content/check.py`. The note "Draft text" disappears from that entry in every app.
"""
stale = []
for f, t in files.items():
    p = os.path.join(OUT, f)
    if "--check" in sys.argv:
        if not os.path.exists(p) or open(p, encoding="utf-8", newline="").read() != t: stale.append(f)
    else: open(p, "w", encoding="utf-8", newline="").write(t)
if stale: sys.exit("review sheets are older than the content: " + ", ".join(stale) + ". Run python3 tools/content/make_review.py")
print("review sheets", "are current" if "--check" in sys.argv else "written:", "" if "--check" in sys.argv else ", ".join(files), "|", n, "strings to write in Bengali and Odia")
