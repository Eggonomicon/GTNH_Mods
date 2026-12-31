"""The Astral Sentinel (2.25.0): our own model in the brushes of the network's other blocks.
python -I tools/sentinel_model.py, then tools/pack_art.py network <resources>"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
OUT = HERE / "art/astral_sentinel"
V, C, W, A, M = "#B064FF", "#54DCFF", "#EBB2FF", "#FFB252", "#8E84FF"
P = {n: [] for n in ("body", "mover", "mover2", "hot")}
OC = []


def add(part, skin, light=None, turn=None, **v):
    if skin:
        v["skin"] = skin
    if light:
        v["light"] = light
    if turn:
        v["turn"] = turn
    (OC if part == "oc" else P[part]).append(v)


def box(to, skin, x, y, z, X, Y, Z, light=None):
    add(to, skin, light, box=[x, y, z, X, Y, Z])


def tube(to, skin, ax, x, y, z, a, h, r, R=None, inner=None, light=None, n=12):
    v = {"centre": [x, y, z], "r0": r, "r1": r if R is None else R, "sides": n, "from": a, "to": h}
    if inner:
        v.update(ring=ax, h0=inner, h1=inner)
    else:
        v["tube"] = ax
    add(to, skin, light, **v)


def gem(to, x, y, Y, z, r, light):
    add(to, None, light, crystal=[x, y, Y, z, r])



# The seal, 32 x 32: an open eye
OUT.mkdir(parents=True, exist_ok=True)
im = Image.new("RGBA", (32, 32))
d = ImageDraw.Draw(im)
for w, hue in ((6, "#211533"), (3, "#DFB372")):
    d.arc((2, 8, 29, 34), 205, 335, fill=hue, width=w)
    d.arc((2, -3, 29, 23), 25, 155, fill=hue, width=w)
for r, hue in ((6, "#211533"), (4.6, C), (2, "#F2FBFF")):
    d.ellipse((15.5 - r, 15.5 - r, 15.5 + r, 15.5 + r), fill=hue)
im.save(OUT / "glyph.png")

# A square body with gilded corners; its front is z = 0
OUT.mkdir(parents=True, exist_ok=True)
box("body", "hull", 1, .4, 2.2, 15, 15.6, 15.6)
for x in (.2, 13.8):
    for y in (0, 14):
        box("body", "gold", x, y, .6, x + 2, y + 2, 2.8)
        box("body", "gold", x, y, 13.8, x + 2, y + 2, 16)
        box("body", "copper", x + .4, y + .4, 2.8, x + 1.6, y + 1.6, 13.8)
for x in (.5, 14.1):
    box("body", "copper", x, 2, 1.1, x + 1.4, 14, 2.4)
    box("body", "copper", x, 2, 14.4, x + 1.4, 14, 15.7)
for y in (.3, 14.3):
    box("body", "copper", 2.2, y, 1.1, 13.8, y + 1.4, 2.4)
    box("body", "copper", 2.2, y, 14.4, 13.8, y + 1.4, 15.7)

# The pane it writes on, sunk in a frame: x 3 to 13, y 3 to 13 at z = 2.1
box("body", "gold", 2.2, 2, 1.5, 13.8, 2.7, 2.3)
box("body", "gold", 2.2, 13.3, 1.5, 13.8, 14, 2.3)
for x in (2.2, 13.1):
    box("body", "gold", x, 2.7, 1.5, x + .7, 13.3, 2.3)
for y in (2.75, 13.1):
    box("hot", "glow", 3, y, 1.85, 13, y + .15, 2.15, C)
for x in (2.95, 12.9):
    box("hot", "glow", x, 2.9, 1.85, x + .15, 13.1, 2.15, C)

# On top an eye under a ring, on the sides and behind lit slits
tube("body", "gold", "y", 8, 0, 9, 15.5, 15.95, 4.4, inner=3.5)
add("body", "glyph", picture="up", rect=[4.6, 5.6, 11.4, 12.4], at=15.7)
tube("mover", "glow", "y", 8, 0, 9, 15.75, 15.98, 3.4, inner=3.05, light=V)
for x, X in ((.86, 1.02), (14.98, 15.14)):
    for z in (5.2, 8.2, 11.2):
        box("hot", "glow", x, 4.5, z, X, 11.5, z + .6, M)
for x in (4.7, 7.7, 10.7):
    box("hot", "glow", x, 4.5, 15.55, x + .6, 11.5, 15.75, M)
tube("oc", "glow", "y", 8, 0, 9, 15.6, 15.86, 5.2, inner=4.8, light=A)
gem("mover2", 8, 15.8, 16, 9, .4, W)

m = {"id": "astral_sentinel", "name": "Astral Sentinel", "sheet": "Valier original / Arcane Dimensional Network", "parts": P,
     "motion": {"mover": "spin y 8 0 9 speed 1.2", "mover2": "spin y 8 0 9 speed 1"}, "overclock": {"motif": "Outer ring", "shapes": OC, "motion": "spin y 8 0 9 speed 1.6"}}
(OUT / "model.json").write_text(json.dumps(m, indent=1) + "\n", encoding="utf-8", newline="\n")
print(sum(map(len, P.values())) + len(OC), "shapes")

# The Far Glass: a lens in a gilded ring, with a handle
ITEMS = HERE.parent / "src/main/resources/assets/valiertweaks/textures/items"
im = Image.new("RGBA", (16, 16))
gold, dark, lit = (223, 170, 74, 255), (92, 58, 22, 255), (250, 214, 132, 255)
for y in range(16):
    for x in range(16):
        r = math.hypot(x - 9.5, y - 5.5)
        if r < 3.9:
            t = (x - 6 + y - 2) / 8
            im.putpixel((x, y), (int(60 + 60 * t), int(40 + 130 * (1 - t)), int(140 + 100 * (1 - t)), 255))
        elif r < 5.1:
            im.putpixel((x, y), lit if x + y < 14 else gold)
        elif r < 5.9 and x + y >= 15:
            im.putpixel((x, y), dark)
for i in range(5):
    im.putpixel((1 + i, 14 - i), gold)
    im.putpixel((2 + i, 14 - i), dark)
    im.putpixel((1 + i, 13 - i), lit)
for p, c in (((8, 4), (240, 252, 255, 255)), ((7, 5), (150, 236, 255, 255)), ((9, 3), (150, 236, 255, 255)), ((11, 7), (200, 140, 255, 255)), ((10, 8), (176, 100, 255, 255))):
    im.putpixel(p, c)
im.save(ITEMS / "far_glass.png")
