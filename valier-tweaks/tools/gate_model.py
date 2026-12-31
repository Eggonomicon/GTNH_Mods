"""The Astral Gate (2.25.0): our own model in the brushes of the network's other blocks.
python -I tools/gate_model.py, then tools/pack_art.py network <resources>"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
OUT = HERE / "art/astral_gate"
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



# The seal, 32 x 32: an arrow into a ring and one out of it
OUT.mkdir(parents=True, exist_ok=True)
im = Image.new("RGBA", (32, 32))
d = ImageDraw.Draw(im)
for w, hue in ((6, "#211533"), (3, "#DFB372")):
    d.ellipse((4, 4, 27, 27), outline=hue, width=w)
for g, hue in ((1.6, "#211533"), (0, None)):
    d.polygon([(8 - g, 13 + g), (13, 6 - 1.6 * g), (18 + g, 13 + g)], fill=hue or C)
    d.polygon([(13 - g, 18 - g), (18, 25 + 1.6 * g), (23 + g, 18 - g)], fill=hue or V)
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

# Its mouth: a round gate with a turning iris
tube("body", "gold", "z", 8, 8, 0, 1.2, 2.6, 5.7, 5.9, inner=4.6)
tube("body", "copper", "z", 8, 8, 0, 1.9, 2.4, 4.7, 4.7)
tube("hot", "glow", "z", 8, 8, 0, 1.1, 1.3, 5.4, inner=5, light=C, n=20)
for i in range(6):
    a = math.tau * i / 6
    x, y = 8 + 3.3 * math.cos(a), 8 + 3.3 * math.sin(a)
    gem("mover", x, y - .8, y + .8, 1.7, .5, V if i % 2 else C)
tube("mover2", "glow", "z", 8, 8, 0, 1.6, 1.85, 2.1, inner=1.6, light=W, n=16)
gem("hot", 8, 7.1, 8.9, 1.6, .6, W)
for x in (2.6, 12.3):
    for y in (2.6, 12.3):
        box("hot", "glow", x, y, 2, x + 1.1, y + 1.1, 2.3, A)

# Lit channels to the back, where a seal shows what it does
for x, X in ((.86, 1.02), (14.98, 15.14)):
    for y in (5, 7.7, 10.4):
        box("hot", "glow", x, y, 4, X, y + .6, 13, M)
tube("body", "gold", "y", 8, 0, 9, 15.5, 15.95, 4.4, inner=3.5)
add("body", "glyph", picture="up", rect=[4.6, 5.6, 11.4, 12.4], at=15.7)
tube("oc", "glow", "z", 8, 8, 0, .95, 1.1, 6.6, inner=6.2, light=A)

m = {"id": "astral_gate", "name": "Astral Gate", "sheet": "Valier original / Arcane Dimensional Network", "parts": P,
     "motion": {"mover": "spin z 8 8 0 speed 1.4", "mover2": "spin z 8 8 0 speed -2"}, "overclock": {"motif": "Outer ring", "shapes": OC, "motion": "spin z 8 8 0 speed 1.6"}}
(OUT / "model.json").write_text(json.dumps(m, indent=1) + "\n", encoding="utf-8", newline="\n")
print(sum(map(len, P.values())) + len(OC), "shapes")
