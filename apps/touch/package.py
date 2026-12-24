#!/usr/bin/env python3
"""Packs the two apps for Ubuntu Touch (run after  ./gradlew :apps:touch:jsBrowserDistribution).
  python3 apps/touch/package.py            writes dist/touch/<app>-<system>/, each ready for  clickable build --arch all
The packages hold no compiled code, only the page, the drawing library for the phone's web engine and a QML frame, so one file fits every device.
Two of each: Ubuntu Touch 20.04 and 24.04 name their frameworks differently."""
import base64, glob, json, os, shutil
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.join(HERE, "..", ".."); BUILT = os.path.join(HERE, "build", "dist", "js", "productionExecutable"); OUT = os.path.join(ROOT, "dist", "touch")
read = lambda *p: open(os.path.join(*p), encoding="utf-8").read(); b64 = lambda *p: base64.b64encode(open(os.path.join(*p), "rb").read()).decode()
VERSION = [l.split("=")[1].strip() for l in read(ROOT, "gradle.properties").splitlines() if l.startswith("app.version=")][0]
APPS = {"panchang": ("Panchang", "Tithi, nakshatra, vratas and festivals for your place, without internet"), "workbench": ("Jyotish Workbench", "Charts, dashas, matching, muhurta and reports for astrologers, without internet")}
SYSTEMS = {"20.04": ("ubuntu-sdk-20.04.1", 20.04), "24.04": ("ubuntu-touch-24.04-1.x", 2404.1)}

def files():
    """Every text the apps read, by the name they know it under."""
    f = {"content/" + os.path.basename(p): read(p) for p in glob.glob(os.path.join(ROOT, "content", "*.json")) + [os.path.join(ROOT, "content", "notices.txt")] if os.path.basename(p) not in ("index.json", "yogas.json")}
    f.update({"methods/" + os.path.basename(p): read(p) for p in glob.glob(os.path.join(ROOT, "docs", "methods", "*.md"))})
    # the report is a page of its own and needs the Indian letters too
    f["fonts.css"] = "".join("@font-face{font-family:'%s';src:url(data:font/ttf;base64,%s)}" % (name, b64(HERE, "..", "ui", "src", d, x)) for name, d, x in (("Hanken Grotesk", "fonts", "hanken_grotesk.ttf"), ("Newsreader", "fonts", "newsreader.ttf"), ("Noto Sans Devanagari", "fonts-indic", "noto_sans_devanagari.ttf"), ("Noto Sans Bengali", "fonts-indic", "noto_sans_bengali.ttf"), ("Noto Sans Oriya", "fonts-indic", "noto_sans_oriya.ttf")))
    return f
def page(app, to):
    os.makedirs(to); name = APPS[app][0]
    w = lambda n, t: open(os.path.join(to, n), "w", encoding="utf-8").write(t)
    w("index.html", read(HERE, "page", "index.html").replace("@NAME@", name).replace("@APP@", app).replace("@VERSION@", VERSION))
    w("files.js", "window.shashwataFiles=" + json.dumps(files(), ensure_ascii=False).replace("</", "<\\/") + ";")
    w("fonts.js", "window.shashwataFonts={" + ",".join('"%s":bytes("%s")' % (os.path.splitext(os.path.basename(p))[0], b64(p)) for d in ("fonts", "fonts-indic") for p in sorted(glob.glob(os.path.join(HERE, "..", "ui", "src", d, "*.ttf")))) + "};")
    w("drawing.js", 'window.shashwataDrawing="' + b64(BUILT, "skiko.wasm") + '";')
    for n in ("skiko.js", "screens.js", "screens.js.LICENSE.txt"): shutil.copy(os.path.join(BUILT, n), to)
def package(app, system):
    name, what = APPS[app]; framework, policy = SYSTEMS[system]; d = os.path.join(OUT, f"{app}-{system}"); shutil.rmtree(d, ignore_errors=True); page(app, os.path.join(d, "www")); full = f"{app}.shashwata"
    w = lambda n, t: (os.makedirs(os.path.dirname(os.path.join(d, n)), exist_ok=True), open(os.path.join(d, n), "w", encoding="utf-8").write(t))
    w("qml/Main.qml", read(HERE, "qml", "Main.qml").replace("@PACKAGE@", full)); shutil.copy(os.path.join(ROOT, "apps", "packaging", "icons", app + ".png"), os.path.join(d, "icon.png"))
    w("manifest.json", json.dumps({"name": full, "title": name, "description": what, "version": VERSION, "architecture": "all", "framework": framework, "maintainer": "A System of Cells <asystemofcells@users.noreply.github.com>", "hooks": {app: {"apparmor": "app.apparmor", "desktop": "app.desktop"}}}, indent=2))
    w("app.apparmor", json.dumps({"policy_groups": ["webview", "content_exchange", "content_exchange_source"], "policy_version": policy}, indent=2))   # no "networking"
    w("app.desktop", f"[Desktop Entry]\nName={name}\nExec=qmlscene %u qml/Main.qml\nIcon=icon.png\nTerminal=false\nType=Application\nX-Lomiri-Touch=true\nX-Lomiri-Splash-Color=#FBF3E4\n")
    w("clickable.yaml", "clickable_minimum_required: 8.0.0\nbuilder: precompiled\nframework: " + framework + "\nrestrict_arch: all\nkill: qmlscene\n")
    return d
if __name__ == "__main__":
    for a in APPS:
        for s in SYSTEMS: d = package(a, s); print(os.path.relpath(d, ROOT), sum(os.path.getsize(os.path.join(r, f)) for r, _, fs in os.walk(d) for f in fs) // 1024, "KB")
