#!/usr/bin/env python3
"""Draws every icon from one set of shapes: the desktop .png, .ico and .icns, the iPhone icon, the Play listing icon and feature graphic, and prints nothing
that is not a file. The Android launcher icon is the same drawing as vector XML (apps/android/app/src/main/res/drawable).
Needs Pillow. Run: python3 apps/packaging/icons/make_icons.py"""
import io, os, struct
from PIL import Image, ImageDraw, ImageFont
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.join(HERE, "..", "..", "..")
MAROON, SHADE, CREAM, MARIGOLD, GROUND = (107, 26, 28), (138, 51, 48), (251, 232, 191), (242, 154, 31), (251, 243, 228)
U = 108.0                                   # the drawing is laid out on Android's 108 unit icon square

def moon(d, s, cx, cy, r, k=0.35):
    """A waxing crescent: the right half of the rim, back along the terminator. k is the terminator's half width as a part of r."""
    import math
    d.ellipse([(cx - r) * s, (cy - r) * s, (cx + r) * s, (cy + r) * s], fill=SHADE)
    rim = [(cx + r * math.sin(a), cy - r * math.cos(a)) for a in [math.pi * i / 180 for i in range(181)]]
    back = [(cx + k * r * math.sin(a), cy - r * math.cos(a)) for a in [math.pi * i / 180 for i in range(180, -1, -1)]]
    d.polygon([(x * s, y * s) for x, y in rim + back], fill=CREAM)
def bar(d, s, x0, y0, x1, y1, c): d.rectangle([x0 * s, y0 * s, x1 * s, y1 * s], fill=c)
def panchang(d, s):
    moon(d, s, 54, 46.4, 18.4); bar(d, s, 29, 73.8, 79, 75.2, CREAM); bar(d, s, 47, 68, 54, 71.6, CREAM); bar(d, s, 60, 77.4, 70, 81, MARIGOLD)
def workbench(d, s):
    a, b, m = 32, 76, 54; w = max(1, int(1.5 * s)); L = lambda *p, c=CREAM: d.line([(x * s, y * s) for x, y in p], fill=c, width=w)
    L((a, a), (b, a), (b, b), (a, b), (a, a), (a, a + .1)); L((a, a), (b, b)); L((b, a), (a, b))
    d.polygon([(x * s, y * s) for x, y in ((m, a), (65, 43), (m, m), (43, 43))], fill=MARIGOLD)   # the first house
    L((m, a), (b, m), (m, b), (a, m), (m, a))
def draw(what, px, crop=0.0, radius=0.0):
    """crop trims the outer part of the 108 square (the desktop shows more of the drawing); radius rounds the corners (0 for Play)."""
    k = 4; n = px * k; full = n / (1 - 2 * crop); s = full / U; big = Image.new("RGB", (int(full), int(full)), MAROON); what(ImageDraw.Draw(big), s)
    o = int(full * crop); im = big.crop((o, o, o + n, o + n)).convert("RGBA")
    if radius: mask = Image.new("L", (n, n), 0); ImageDraw.Draw(mask).rounded_rectangle([0, 0, n - 1, n - 1], radius=int(n * radius), fill=255); im.putalpha(mask)
    return im.resize((px, px), Image.LANCZOS)
def png(im): b = io.BytesIO(); im.save(b, "PNG", optimize=True); return b.getvalue()
def icns(pics):    # each entry is a PNG with a four-letter size code
    body = b"".join(c + struct.pack(">I", len(p) + 8) + p for c, p in pics); return b"icns" + struct.pack(">I", len(body) + 8) + body

for name, what in (("panchang", panchang), ("workbench", workbench)):
    pic = lambda px: draw(what, px, 0.14, 0.22)
    open(os.path.join(HERE, name + ".png"), "wb").write(png(pic(512)))
    pic(256).save(os.path.join(HERE, name + ".ico"), sizes=[(i, i) for i in (16, 24, 32, 48, 64, 128, 256)])
    open(os.path.join(HERE, name + ".icns"), "wb").write(icns([(b"icp4", png(pic(16))), (b"icp5", png(pic(32))), (b"ic07", png(pic(128))), (b"ic08", png(pic(256))), (b"ic09", png(pic(512))), (b"ic10", png(pic(1024)))]))
for name, what in (("Panchang", panchang), ("Workbench", workbench)):    # iPhone and iPad: a full square, the system rounds it
    draw(what, 1024, 0.14).convert("RGB").save(os.path.join(ROOT, "apps", "ios", name, "Assets.xcassets", "AppIcon.appiconset", "icon-1024.png"), optimize=True)
play = os.path.join(ROOT, "store", "play"); draw(panchang, 512, 0.14).convert("RGB").save(os.path.join(play, "icon-512.png"), optimize=True)

# feature graphic, 1024 x 500, no transparency: the day line across the whole width with the moon above it
k = 4; W, H = 1024 * k, 500 * k; im = Image.new("RGB", (W, H), MAROON); d = ImageDraw.Draw(im); moon(d, k, 800, 206, 108)
font = lambda f, px: ImageFont.truetype(os.path.join(ROOT, "apps", "ui", "src", "fonts", f), px * k)
d.text((88 * k, 128 * k), "Panchang", font=font("newsreader.ttf", 104), fill=GROUND); d.text((92 * k, 262 * k), "Tithi, nakshatra and observances", font=font("hanken_grotesk.ttf", 32), fill=CREAM)
d.text((92 * k, 306 * k), "for your place, without internet", font=font("hanken_grotesk.ttf", 32), fill=CREAM)
bar(d, k, 88, 409, 936, 411.5, CREAM); bar(d, k, 470, 390, 540, 403, CREAM); bar(d, k, 640, 418, 746, 431, MARIGOLD)
im.resize((1024, 500), Image.LANCZOS).save(os.path.join(play, "feature-1024x500.png"), optimize=True)
