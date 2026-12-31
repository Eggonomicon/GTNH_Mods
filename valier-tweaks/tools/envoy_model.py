"""The Arcane Envoy (2.25.0): our own model in the brushes of the network's other blocks, and the Astral Thread's texture.
python -I tools/envoy_model.py, then tools/pack_art.py network <resources>"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
OUT = HERE / "art/arcane_envoy"
ITEMS = HERE.parent / "src/main/resources/assets/valiertweaks/textures/items"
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


# The seal, 32 x 32: an open hand under a star
OUT.mkdir(parents=True, exist_ok=True)
im = Image.new("RGBA", (32, 32))
d = ImageDraw.Draw(im)
for pts, hue, w in (([(5, 19), (8, 26), (23, 26), (26, 19)], "#DFB372", 3), ([(10, 25), (10, 20)], "#DFB372", 2), ([(21, 25), (21, 20)], "#DFB372", 2)):
    d.line([(x, y + 1) for x, y in pts], fill="#211533", width=w + 2, joint="curve")
    d.line(pts, fill=hue, width=w, joint="curve")
for r, hue in ((8, "#211533"), (7, V), (4, C), (2, "#F2FBFF")):
    s = [(15.5 + math.cos(math.tau * i / 8) * (r if i % 2 == 0 else r * .42), 10.5 + math.sin(math.tau * i / 8) * (r if i % 2 == 0 else r * .42)) for i in range(8)]
    d.polygon(s, fill=hue)
im.save(OUT / "glyph.png")

# A dark heart in a gold frame: it hands things out on every side alike
box("body", "hull", 1.5, 1.5, 1.5, 14.5, 14.5, 14.5)
for x in (.2, 13.2):
    for y in (.2, 13.2):
        for z in (.2, 13.2):
            box("body", "gold", x, y, z, x + 2.6, y + 2.6, z + 2.6)
for a in (.55, 13.65):
    for b in (.55, 13.65):
        box("body", "copper", 2.8, a, b, 13.2, a + 1.8, b + 1.8)
        box("body", "copper", a, 2.8, b, a + 1.8, 13.2, b + 1.8)
        box("body", "copper", a, b, 2.8, a + 1.8, b + 1.8, 13.2)
for a in (1.05, 14.15):
    for b in (1.05, 14.15):
        box("hot", "glow", a, 5, b - .62 if b < 8 else b + .62, a + .8, 11, b + .18 if b < 8 else b + 1.42, M)

# On each side a round gate: a gold rim, a lit ring, the void behind it, the seal on front and back
for ax, (x, z, y) in {"z": (8, 0, 8), "x": (0, 8, 8), "y": (8, 8, 0)}.items():
    for a, h, lit, deep in ((.42, 1.5, (.3, .46), (1.2, 1.44)), (14.5, 15.58, (15.54, 15.7), (14.56, 14.8))):
        tube("body", "gold", ax, x, y, z, a, h, 4.9, 4.9, inner=3.5)
        tube("body", "chamber_void", ax, x, y, z, *deep, 3.55)
        tube("hot", "glow", ax, x, y, z, *lit, 4.45, inner=3.95, light=C)
for face, at in (("north", 1.12), ("south", 14.88), ("west", 1.12), ("east", 14.88), ("up", 14.88)):
    add("body", "glyph", picture=face, rect=[5.5, 5.5, 10.5, 10.5], at=at)

# Orbits: beads run round the gates
for i in range(3):
    a = math.tau * i / 3
    for z in (.62, 15.38):
        gem("mover", 8 + 4.2 * math.cos(a), 8 + 4.2 * math.sin(a) - .55, 8 + 4.2 * math.sin(a) + .55, z, .38, W)
    for y in (.62, 15.38):
        gem("mover2", 8 + 4.2 * math.cos(a), y - .38, y + .38, 8 + 4.2 * math.sin(a), .55, A)
for x in (1.5, 14.5):
    for y in (1.5, 14.5):
        for z in (.12, 15.88):
            box("hot", "glow", x - .45, y - .45, z - .1, x + .45, y + .45, z + .1, V)
tube("oc", "glow", "y", 8, 0, 8, 15.6, 15.86, 5.6, inner=5.1, light=V)

m = {"id": "arcane_envoy", "name": "Arcane Envoy", "sheet": "Valier original / Arcane Dimensional Network", "parts": P,
     "motion": {"mover": "spin z 8 8 0 speed 1.4", "mover2": "spin y 8 0 8 speed 1.1"}, "overclock": {"motif": "Outer ring", "shapes": OC, "motion": "spin y 8 0 8 speed 1.6"}}
(OUT / "model.json").write_text(json.dumps(m, indent=1) + "\n", encoding="utf-8", newline="\n")
print(sum(map(len, P.values())) + len(OC), "shapes")

# The Astral Thread: a spindle with a lit thread
img = Image.new("RGBA", (16, 16))
d = ImageDraw.Draw(img)
gold, dark, lit, pale = (223, 170, 74, 255), (92, 58, 22, 255), (176, 100, 255, 255), (150, 236, 255, 255)
for y0, y1 in ((2, 3), (12, 13)):
    d.rectangle((3, y0, 12, y1), fill=gold)
    d.line((3, y1, 12, y1), fill=dark)
    d.point([(3, y0), (12, y0)], fill=dark)
for y in range(4, 12):
    w = 3 if 5 <= y <= 10 else 2
    for x in range(8 - w, 8 + w):
        img.putpixel((x, y), pale if (x + y * 2) % 4 == 0 else lit if (x + y * 2) % 4 < 3 else (92, 44, 150, 255))
for p in ((11, 9), (12, 10), (13, 9), (13, 8), (14, 7), (14, 6)):
    img.putpixel(p, pale)
img.putpixel((14, 5), (255, 255, 255, 255))
img.save(ITEMS / "astral_thread.png")
