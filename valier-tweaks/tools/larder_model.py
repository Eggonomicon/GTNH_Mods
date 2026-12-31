"""The Astral Larder (2.26.0): our own model in the brushes of the network's other blocks.
python -I tools/larder_model.py, then tools/pack_art.py network <resources>"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
OUT = HERE / "art/astral_larder"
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


# The seal, 32 x 32: three shelves, filled from a star above
OUT.mkdir(parents=True, exist_ok=True)
im = Image.new("RGBA", (32, 32))
d = ImageDraw.Draw(im)
for w, hue in ((5, "#211533"), (2, "#DFB372")):
    for y in (15, 21, 27):
        d.line((5, y, 26, y), fill=hue, width=w)
for g, hue in ((1.6, "#211533"), (0, C)):
    d.polygon([(16, 2 - g), (18 + g, 6 - g), (22 + g, 8), (18 + g, 10 + g), (16, 14 + g), (14 - g, 10 + g), (10 - g, 8), (14 - g, 6 - g)], fill=hue)
im.save(OUT / "glyph.png")

# A cabinet with gilded corners, open at its front (z = 0): a back, two sides, a top and a bottom
box("body", "hull", 1, .4, 6, 15, 15.6, 15.6)
box("body", "hull", 1, .4, 1.2, 2.4, 15.6, 6)
box("body", "hull", 13.6, .4, 1.2, 15, 15.6, 6)
box("body", "hull", 2.4, .4, 1.2, 13.6, 1.8, 6)
box("body", "hull", 2.4, 14.2, 1.2, 13.6, 15.6, 6)
for x in (.2, 13.8):
    for y in (0, 14):
        box("body", "gold", x, y, .4, x + 2, y + 2, 2.6)
        box("body", "gold", x, y, 13.8, x + 2, y + 2, 16)
        box("body", "copper", x + .4, y + .4, 2.6, x + 1.6, y + 1.6, 13.8)
for x in (.5, 14.1):
    box("body", "copper", x, 2, .8, x + 1.4, 14, 2)
    box("body", "copper", x, 2, 14.4, x + 1.4, 14, 15.7)
for y in (.3, 14.3):
    box("body", "copper", 2.2, y, .8, 13.8, y + 1.4, 2)
    box("body", "copper", 2.2, y, 14.4, 13.8, y + 1.4, 15.7)

# Two boards and two uprights make nine places
for y in (5.7, 9.8):
    box("body", "gold", 2.4, y, 1, 13.6, y + .5, 6)
for x in (5.85, 9.65):
    box("body", "copper", x, 1.8, 1.4, x + .5, 14.2, 6)

# What stands there: jars, ingots and crystals, and a light behind each
LIGHTS = (C, V, A, W, C, M, A, V, C)
for i in range(9):
    x, y = (4.15, 8, 11.85)[i % 3], (1.8, 6.2, 10.3)[i // 3]
    hue = LIGHTS[i]
    box("hot", "glow", x - 1.1, y + 2.9, 5.7, x + 1.1, y + 3.1, 5.95, hue)
    if i % 3 == (i // 3) % 3:
        tube("body", "copper", "y", x, 0, 3.6, y, y + .5, 1.05)
        tube("hot", "glow", "y", x, 0, 3.6, y + .5, y + 2, .85, light=hue)
        tube("body", "gold", "y", x, 0, 3.6, y + 2, y + 2.4, .95, .6)
    elif i % 3 == (i // 3 + 1) % 3:
        box("body", "gold", x - 1.2, y, 2.6, x - .1, y + .7, 4.8)
        box("body", "gold", x + .1, y, 2.6, x + 1.2, y + .7, 4.8)
        box("body", "copper", x - .6, y + .7, 2.8, x + .6, y + 1.4, 4.6)
    else:
        gem("hot", x, y, y + 2.6, 3.6, .75, hue)
        gem("hot", x + .9, y, y + 1.5, 3.1, .45, hue)

# Lit channels to the back, and on top a turning star that fills it
for x, X in ((.86, 1.02), (14.98, 15.14)):
    for y in (5, 7.7, 10.4):
        box("hot", "glow", x, y, 4, X, y + .6, 13, M)
tube("body", "gold", "y", 8, 0, 9, 15.5, 15.95, 4.4, inner=3.5)
add("body", "glyph", picture="up", rect=[4.6, 5.6, 11.4, 12.4], at=15.7)
for i in range(4):
    a = math.tau * i / 4
    x, z = 8 + 3.95 * math.cos(a), 9 + 3.95 * math.sin(a)
    gem("mover", x, 15.7, 16.4, z, .35, W if i % 2 else C)
tube("oc", "glow", "y", 8, 0, 9, 15.95, 16.05, 4.9, inner=4.6, light=A)

m = {"id": "astral_larder", "name": "Astral Larder", "sheet": "Valier original / Arcane Dimensional Network", "parts": P,
     "motion": {"mover": "spin y 8 0 9 speed 1.2"}, "overclock": {"motif": "Outer ring", "shapes": OC, "motion": "spin y 8 0 9 speed 1.6"}}
(OUT / "model.json").write_text(json.dumps(m, indent=1) + "\n", encoding="utf-8", newline="\n")
print(sum(map(len, P.values())) + len(OC), "shapes")
