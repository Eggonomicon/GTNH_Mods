"""The Astral Bridge (2.25.0): our own model in the brushes of the network's other blocks.
python -I tools/bridge_model.py, then tools/pack_art.py network <resources>"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
OUT = HERE / "art/astral_bridge"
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


# The seal, 32 x 32: an arch between two stars, one of each network
OUT.mkdir(parents=True, exist_ok=True)
im = Image.new("RGBA", (32, 32))
d = ImageDraw.Draw(im)
for w, hue in ((6, "#211533"), (3, "#DFB372")):
    d.arc((5, 10, 26, 31), 180, 360, fill=hue, width=w)
    d.line([(4, 24), (27, 24)], fill=hue, width=w)
for cx, hue in ((8, C), (23, V)):
    for r, h in ((7, "#211533"), (5.4, hue), (2, "#F2FBFF")):
        d.polygon([(cx + math.cos(math.tau * i / 8) * (r if i % 2 == 0 else r * .42), 8.5 + math.sin(math.tau * i / 8) * (r if i % 2 == 0 else r * .42)) for i in range(8)], fill=h)
im.save(OUT / "glyph.png")

# A foot and a crown, four pillars between them: one sees through
for y, Y in ((.2, 3), (13, 15.8)):
    box("body", "hull", 1, y, 1, 15, Y, 15)
for y, Y in ((.8, 2.2), (13.8, 15.2)):
    for a in (.4, 14.4):
        box("body", "copper", 2.6, y, a, 13.4, Y, a + 1.2)
        box("body", "copper", a, y, 2.6, a + 1.2, Y, 13.4)
for x in (.2, 13.4):
    for z in (.2, 13.4):
        for y in (0, 12.8):
            box("body", "gold", x, y, z, x + 2.4, y + 3.2, z + 2.4)
        box("body", "copper", x + .5, 3.2, z + .5, x + 1.9, 12.8, z + 1.9)
        box("hot", "glow", x + .25, 6, z + .25, x + 2.15, 6.35, z + 2.15, M)
        box("hot", "glow", x + .25, 9.65, z + .25, x + 2.15, 10, z + 2.15, M)

# On each side a round socket for a cable, held by bars
for ax, (x, z, y) in {"z": (8, 0, 8), "x": (0, 8, 8)}.items():
    for a, h, lit in ((.1, 1.3, (0, .12)), (14.7, 15.9, (15.88, 16))):
        tube("body", "gold", ax, x, y, z, a, h, 3.2, 3.2, inner=2.3)
        tube("hot", "glow", ax, x, y, z, *lit, 2.95, inner=2.55, light=C if ax == "z" else V)
    for a in (.45, 14.75):
        for b, B in ((2.2, 4.9), (11.1, 13.8)):
            box("body", "copper", *((b, 7.4, a, B, 8.6, a + .8) if ax == "z" else (a, 7.4, b, a + .8, 8.6, B)))
for y, a, h, lit in ((0, .02, .3, (0, .06)), (0, 15.7, 15.98, (15.94, 16))):
    tube("body", "gold", "y", 8, y, 8, a, h, 4.4, inner=3.4)
    tube("hot", "glow", "y", 8, y, 8, *lit, 4.1, inner=3.7, light=W)
add("body", "glyph", picture="up", rect=[4.9, 4.9, 11.1, 11.1], at=15.84)

# The two networks: two rings through each other round one light
tube("body", "gold", "y", 8, 0, 8, 3, 3.7, 2.2, 1.5)
tube("body", "gold", "y", 8, 0, 8, 12.3, 13, 1.5, 2.2)
gem("hot", 8, 6, 10, 8, 1.15, W)
tube("mover", "glow", "x", 0, 8, 8, 7.6, 8.4, 3.9, inner=3.25, light=C, n=16)
tube("mover2", "glow", "z", 8, 8, 0, 7.6, 8.4, 3.1, inner=2.5, light=V, n=16)
for i in range(4):
    a = math.tau * i / 4 + math.tau / 8
    gem("oc", 8 + 4.6 * math.cos(a), 7.4, 8.6, 8 + 4.6 * math.sin(a), .35, A)

m = {"id": "astral_bridge", "name": "Astral Bridge", "sheet": "Valier original / Arcane Dimensional Network", "parts": P,
     "motion": {"mover": "spin y 8 0 8 speed 1.2", "mover2": "spin y 8 0 8 speed -1.2"}, "overclock": {"motif": "Outer ring", "shapes": OC, "motion": "spin y 8 0 8 speed 1.6"}}
(OUT / "model.json").write_text(json.dumps(m, indent=1) + "\n", encoding="utf-8", newline="\n")
print(sum(map(len, P.values())) + len(OC), "shapes")
