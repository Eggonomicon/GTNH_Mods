"""2.28.0: the arcane Grid Plug, Point, Cell and Controller, Loot Spawner and XP Crafter: our own models in the brushes of
our arcane machines. A light "tier" or "net" takes the block's tier colour or its network's when it is drawn.
python -I tools/arcane_blocks.py, then tools/pack_art.py network <resources>"""
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent / "art"
V, C, W, A, G = "#B064FF", "#54DCFF", "#EBB2FF", "#FFB252", "#8CFF5A"
INK, BRASS = "#211533", "#DFB372"


class Model:
    def __init__(self, id, name):
        self.id, self.name, self.parts, self.motion, self.count = id, name, {n: [] for n in ("body", "mover", "mover2", "hot")}, {}, 0

    def add(self, part, skin, light=None, turn=None, **v):
        if skin:
            v["skin"] = skin
        if light:
            v["light"] = light
        if turn:
            v["turn"] = turn
        self.parts[part].append(v)

    def box(self, to, skin, x, y, z, X, Y, Z, light=None, turn=None):
        self.add(to, skin, light, turn, box=[x, y, z, X, Y, Z])

    def tube(self, to, skin, ax, x, y, z, a, h, r, R=None, inner=None, light=None, n=12, turn=None):
        v = {"centre": [x, y, z], "r0": r, "r1": r if R is None else R, "sides": n, "from": a, "to": h}
        if inner:
            v.update(ring=ax, h0=inner, h1=inner)
        else:
            v["tube"] = ax
        self.add(to, skin, light, turn, **v)

    def gem(self, to, x, y, Y, z, r, light, turn=None):
        self.add(to, None, light, turn, crystal=[x, y, Y, z, r])

    def corners(self, a, b, s, skin="gold", to="body"):
        """Eight small cubes at a cube's corners, a to b."""
        for x in (a, b - s):
            for y in (a, b - s):
                for z in (a, b - s):
                    self.box(to, skin, x, y, z, x + s, y + s, z + s)

    def edges(self, a, b, s, t, skin="copper", ways="xyz"):
        """Bars t thick between corners s wide."""
        o = (s - t) / 2
        for p in (a + o, b - s + o):
            for q in (a + o, b - s + o):
                if "x" in ways:
                    self.box("body", skin, a + s, p, q, b - s, p + t, q + t)
                if "y" in ways:
                    self.box("body", skin, p, a + s, q, p + t, b - s, q + t)
                if "z" in ways:
                    self.box("body", skin, p, q, a + s, p + t, q + t, b - s)

    def save(self, seal):
        d = OUT / self.id
        d.mkdir(parents=True, exist_ok=True)
        im = Image.new("RGBA", (32, 32))
        seal(ImageDraw.Draw(im))
        im.save(d / "glyph.png")
        m = {"id": self.id, "name": self.name, "sheet": "Valier original", "parts": self.parts, "motion": self.motion}
        (d / "model.json").write_text(json.dumps(m, indent=1) + "\n", encoding="utf-8", newline="\n")
        print(self.id, sum(map(len, self.parts.values())), "shapes")


def seal(*ops):
    """Drawn twice: ink a little wider, then its colour."""
    def draw(d):
        for ink in (True, False):
            for kind, at, hue, w in ops:
                h = INK if ink else hue
                if kind == "line":
                    d.line(at, fill=h, width=w + (3 if ink else 0))
                elif kind == "ring":
                    x, y, r = at
                    k = 1.5 if ink else 0
                    d.ellipse((x - r - k, y - r - k, x + r + k, y + r + k), outline=h, width=w + (3 if ink else 0))
                else:
                    cx, cy = sum(p[0] for p in at) / len(at), sum(p[1] for p in at) / len(at)
                    k = 1.25 if ink else 1
                    d.polygon([(cx + (x - cx) * k, cy + (y - cy) * k) for x, y in at], fill=h)
    return draw


def diamond(x, y, r):
    return [(x, y - r), (x + r * .7, y), (x, y + r), (x - r * .7, y)]


# ---- the Grid's plugs and points: a gem in a gold cage, half a block wide; the arms are drawn by RenderGrid ----------
def node(id, name, point):
    m = Model(id, name)
    m.corners(4, 12, 1.7)
    m.edges(4, 12, 1.7, .8, "copper")
    m.gem("body", 8, 4.7, 11.3, 8, 2.1, "tier")
    if point:  # what comes in here goes out: spikes of its network's light through every side
        m.tube("body", "glow", "y", 8, 0, 8, 7.75, 8.25, 3.5, inner=2.9, light="net", n=8)
        for a in range(4):
            g = 90 * a
            m.gem("body", 8, 11.2, 13.4, 8, .75, "net", turn=["z", 8, 8, 8, g])
        for g in (90, 270):
            m.gem("body", 8, 11.2, 13.4, 8, .75, "net", turn=["x", 8, 8, 8, g])
    else:  # it draws in: a mouth of gold on every side, its network's light in the rim
        for ax in "xyz":
            for a, h in ((4.05, 4.65), (11.35, 11.95)):
                m.tube("body", "gold", ax, 8, 8, 8, a, h, 2.5, inner=1.7, n=8)
            m.tube("body", "glow", ax, 8, 8, 8, 4.6, 5, 2.2, inner=1.75, light="net", n=8)
            m.tube("body", "glow", ax, 8, 8, 8, 11, 11.4, 2.2, inner=1.75, light="net", n=8)
    if point:
        m.save(seal(("poly", diamond(16, 16, 7), C, 0), *[("line", l, BRASS, 2) for l in ((16, 1, 16, 6), (16, 26, 16, 31), (1, 16, 8, 16), (24, 16, 31, 16))]))
    else:
        m.save(seal(("ring", (16, 16, 13), BRASS, 2), ("poly", diamond(16, 16, 8), C, 0)))


node("grid_plug", "Valier Grid Plug", False)
node("grid_point", "Valier Grid Point", True)

# ---- the Cell: a column in a gilded frame, with a band of light for every quarter it holds ------------------------------
m = Model("grid_cell", "Valier Grid Cell")
for y, Y in ((.4, 2.6), (13.4, 15.6)):
    m.box("body", "hull", .4, y, .4, 15.6, Y, 15.6)
m.corners(0, 16, 3.2)
m.edges(0, 16, 3.2, 1.5, "copper", "y")
for x in (0, 14.9):
    for z in (0, 14.9):
        m.box("body", "glow", x + .35, 5.2, z + .35, x + .75, 10.8, z + .75, "net")
for y in (1.1, 14.1):  # runes round its foot and its head
    for a, b in ((.3, .5), (15.5, 15.7)):
        m.box("body", "rune", 4.4, y, a, 11.6, y + .8, b, "net")
        m.box("body", "rune", a, y, 4.4, b, y + .8, 11.6, "net")
m.tube("body", "gold", "y", 8, 0, 8, 2.6, 3.3, 5.4, 4.9)
m.tube("body", "gold", "y", 8, 0, 8, 12.7, 13.4, 4.9, 5.4)
m.tube("body", "chamber_void", "y", 8, 0, 8, 3.3, 12.7, 3.9)
for y in (5.35, 7.7, 10.05):
    m.tube("body", "gold", "y", 8, 0, 8, y, y + .6, 4.5, inner=3.8)
for y in (15.6, .3):
    m.tube("body", "gold", "y", 8, 0, 8, y, y + .35, 4.4, inner=3.4)
m.tube("body", "glow", "y", 8, 0, 8, 15.5, 15.8, 2.6, light="tier", n=8)
m.save(seal(*[("line", (7, y, 25, y), h, 3) for y, h in ((8, C), (14, C), (20, C), (26, BRASS))]))
for i in range(4):
    q = Model("grid_cell_lit_%d" % i, "Valier Grid Cell, a quarter")
    y = 3.35 + 2.35 * i
    q.tube("body", "glow", "y", 8, 0, 8, y + (.05 if i == 0 else .3), y + 1.95, 4.15, light="tier")
    q.save(seal(("line", (7, 16, 25, 16), C, 3)))

# ---- the Controller: an orb in turning rings, in an open frame --------------------------------------------------------------
m = Model("grid_controller", "Valier Grid Controller")
m.corners(0, 16, 3)
m.edges(0, 16, 3, 1.9, "hull")
m.edges(.35, 15.65, 2.3, .5, "gold", "xz")
m.box("body", "hull", 1, .2, 1, 15, 1.6, 15)
m.tube("body", "gold", "y", 8, 0, 8, 1.6, 2.2, 5.6, inner=4.7, n=16)
m.tube("body", "glow", "y", 8, 0, 8, 1.6, 1.8, 4.6, inner=4, light="net", n=16)
m.add("body", "void_swirl", None, picture="up", rect=[4.6, 4.6, 11.4, 11.4], at=1.7)
for r, R, a, h in ((1.2, 2.3, 5.4, 6.4), (2.3, 2.9, 6.4, 7.4), (2.9, 2.9, 7.4, 8.8), (2.9, 2.3, 8.8, 9.8), (2.3, 1.2, 9.8, 10.8)):
    m.tube("body", "glow", "y", 8, 0, 8, a, h, r, R, light="net", n=10)
m.tube("mover", "gold", "y", 8, 0, 8, 7.6, 8.6, 5.6, inner=4.9, n=16)
m.tube("mover", "rune", "y", 8, 0, 8, 7.75, 8.45, 5.7, inner=4.8, light="net", n=16)
for i in range(4):
    a = math.tau * i / 4
    m.gem("mover", 8 + 5.25 * math.cos(a), 7, 9.2, 8 + 5.25 * math.sin(a), .55, W if i % 2 else A)
m.tube("mover2", "gold", "x", 0, 8.1, 8, 7.7, 8.3, 4.6, inner=4.1, n=16, turn=["y", 8, 8, 8, 35])
m.tube("mover2", "glow", "x", 0, 8.1, 8, 7.85, 8.15, 4.7, inner=4.4, light="net", n=16, turn=["y", 8, 8, 8, 35])
m.motion = {"mover": "spin y 8 0 8 speed 1", "mover2": "spin y 8 0 8 speed -1.7"}
m.save(seal(("ring", (16, 16, 14), BRASS, 2), ("ring", (16, 16, 8), C, 2), ("poly", diamond(16, 16, 4), W, 0)))

# ---- the Loot Spawner: a cage for a soul ------------------------------------------------------------------------------------
m = Model("loot_spawner", "Valier Loot Spawner")
for y, Y in ((.3, 1.9), (14.1, 15.7)):
    m.box("body", "hull", .3, y, .3, 15.7, Y, 15.7)
m.corners(0, 16, 3)
m.edges(0, 16, 3, 1.3, "steel", "y")
for x in (1.05, 14.75):  # runes down the inside of the posts
    for z in (1.05, 14.75):
        m.box("body", "glow", x - .15, 4, z - .15, x + .35, 12, z + .35, V)
for p in (5.2, 8, 10.8):  # bars between them
    for q in (.55, 15):
        m.box("body", "gold", p - .22, 1.9, q, p + .22, 14.1, q + .45)
        m.box("body", "gold", q, 1.9, p - .22, q + .45, 14.1, p + .22)
for y in (4.6, 11):
    for q in (.5, 14.95):
        m.box("body", "copper", 2.6, y, q, 13.4, y + .45, q + .55)
        m.box("body", "copper", q, y, 2.6, q + .55, y + .45, 13.4)
m.add("body", "void_swirl", None, picture="up", rect=[3.4, 3.4, 12.6, 12.6], at=1.96)
m.tube("body", "gold", "y", 8, 0, 8, 1.9, 2.3, 5.2, inner=4.6, n=16)
m.tube("body", "glow", "y", 8, 0, 8, 1.9, 2.1, 4.6, inner=4.3, light=V, n=16)
m.tube("body", "gold", "y", 8, 0, 8, 13.5, 14.1, 2.2, 3.2, n=8)
m.gem("body", 8, 11.6, 13.7, 8, .9, C)
m.tube("body", "gold", "y", 8, 0, 8, 15.7, 16, 4.6, inner=3.8, n=16)
m.tube("body", "rune", "y", 8, 0, 8, 15.7, 15.8, 3.8, inner=2.6, light=V, n=16)
for i in range(3):
    a = math.tau * i / 3
    m.gem("mover", 8 + 3.9 * math.cos(a), 2.6, 4.4, 8 + 3.9 * math.sin(a), .4, C if i % 2 else W)
m.motion = {"mover": "spin y 8 0 8 speed 1.4"}
m.save(seal(("ring", (16, 14, 9), C, 3), ("line", (12, 22, 12, 29), C, 2), ("line", (16, 23, 16, 30), C, 2), ("line", (20, 22, 20, 29), C, 2), ("line", (4, 2, 4, 30), BRASS, 2), ("line", (28, 2, 28, 30), BRASS, 2)))

# ---- the XP Crafter: an altar over four vials of experience ------------------------------------------------------------------
m = Model("xp_crafter", "Valier XP Crafter")
m.box("body", "hull", .4, 0, .4, 15.6, 2.4, 15.6)
for x in (0, 13.4):
    for z in (0, 13.4):
        m.box("body", "gold", x, 0, z, x + 2.6, 2.8, z + 2.6)
        m.tube("body", "glow", "y", x + 1.3, 0, z + 1.3, 2.8, 8.2, 1, light=G, n=8)
        m.box("body", "gold", x, 8.2, z, x + 2.6, 10.8, z + 2.6)
        s, t = (1 if x < 8 else -1), (1 if z < 8 else -1)
        m.box("body", "gold", x + .8, 10.8, z + .8, x + 1.8, 13, z + 1.8)
        a, b = x + 1.3 + 1 * s, z + 1.3 + 1 * t
        m.box("body", "gold", a - .5, 12.6, b - .5, a + .5, 14.6, b + .5)
        m.gem("body", a + .7 * s, 14.2, 15.9, b + .7 * t, .45, A)
m.box("body", "hull", 2.9, 2.4, 2.9, 13.1, 8.4, 13.1)
for a, b in ((2.75, 2.95), (13.05, 13.25)):  # a rune in each side
    m.box("body", "rune", 6, 3.6, a, 10, 7.2, b, G)
    m.box("body", "rune", a, 3.6, 6, b, 7.2, 10, G)
m.box("body", "hull", 1, 8.4, 1, 15, 10.4, 15)
for q in (.4, 14.6):
    m.box("body", "copper", 2.6, 8.7, q, 13.4, 10, q + 1)
    m.box("body", "copper", q, 8.7, 2.6, q + 1, 10, 13.4)
m.tube("body", "gold", "y", 8, 0, 8, 10.4, 10.9, 5, inner=4.3, n=16)
m.tube("body", "rune", "y", 8, 0, 8, 10.4, 10.55, 4.3, inner=2.6, light=G, n=16)
m.tube("body", "gold", "y", 8, 0, 8, 10.4, 10.8, 2.4, 1.9, n=8)
for r, R, a, h in ((.6, 1.5, 11.6, 12.2), (1.5, 1.9, 12.2, 12.9), (1.9, 1.5, 12.9, 13.7), (1.5, .6, 13.7, 14.3)):
    m.tube("mover", "glow", "y", 8, 0, 8, a, h, r, R, light=G, n=8)
for i in range(3):
    a = math.tau * i / 3
    m.gem("mover2", 8 + 3 * math.cos(a), 12.2, 13.7, 8 + 3 * math.sin(a), .35, "#E8FF7A")
m.motion = {"mover": "slide y 8 0 8 speed .5", "mover2": "spin y 8 0 8 speed 1.8"}
m.save(seal(("ring", (16, 12, 8), G, 4), ("line", (6, 26, 26, 26), BRASS, 3), ("line", (10, 30, 22, 30), BRASS, 2)))

# ---- the Arcane Compressed Chest: a gilded coffer that light shows through, and its lid, which RenderArcaneBlock opens ------
S = "#34E6D2"  # the light of items, as on their pipes
m = Model("arcane_chest", "Arcane Compressed Chest")
m.box("body", "hull", 1.4, .8, 1.4, 14.6, 2, 14.6)  # its floor and four walls
for a, b, c, d in ((1.4, 1.4, 14.6, 2.6), (1.4, 13.4, 14.6, 14.6), (1.4, 2.6, 2.6, 13.4), (13.4, 2.6, 14.6, 13.4)):
    m.box("body", "hull", a, 2, b, c, 9.2, d)
for x in (.7, 12.9):  # feet, posts and their caps
    for z in (.7, 12.9):
        m.box("body", "gold", x, 0, z, x + 2.4, 2.2, z + 2.4)
        m.box("body", "copper", x + .3, 2.2, z + .3, x + 2.1, 7.6, z + 2.1)
        m.box("body", "gold", x, 7.6, z, x + 2.4, 9.6, z + 2.4)
        m.box("body", "glow", x + .15, 3.4, z + .15, x + 2.25, 3.9, z + 2.25, S)
        m.box("body", "glow", x + .15, 5.9, z + .15, x + 2.25, 6.4, z + 2.25, S)
for q in (1, 13.8):  # a gold rim, and copper round its foot
    m.box("body", "gold", 3.1, 8.5, q, 12.9, 9.4, q + 1.2)
    m.box("body", "gold", q, 8.5, 3.1, q + 1.2, 9.4, 12.9)
    m.box("body", "copper", 3.1, .9, q, 12.9, 1.7, q + 1.2)
    m.box("body", "copper", q, .9, 3.1, q + 1.2, 1.7, 12.9)
for a, b in ((1.25, 1.45), (14.55, 14.75)):  # runes in every side
    m.box("body", "rune", a, 3, 5.2, b, 7.4, 10.8, S)
    m.box("body", "rune", 3.9, 3.4, a, 6.1, 7, b, S)
    m.box("body", "rune", 9.9, 3.4, a, 12.1, 7, b, S)
m.box("body", "rune", 6.4, 3, 14.55, 9.6, 7.4, 14.75, S)
m.tube("body", "gold", "z", 8, 5.2, 0, .9, 1.5, 2, inner=1.35, n=12)  # the seal on its front
m.tube("body", "rune", "z", 8, 5.2, 0, 1.1, 1.45, 1.4, light=S, n=12)
m.box("body", "glow", 2.6, 2, 2.6, 13.4, 2.3, 13.4, "#0E5F66")  # inside: light at the bottom, a circle and shards turning over it
m.tube("mover", "rune", "y", 8, 0, 8, 6.2, 6.3, 5, inner=2.4, light=S, n=16)
m.gem("mover", 8, 3, 8.6, 8, 1.3, "#C8FFF6")
for i in range(5):
    a = math.tau * i / 5
    m.gem("mover2", 8 + 3.8 * math.cos(a), 4.6, 7.6, 8 + 3.8 * math.sin(a), .6, W if i % 2 else S)
m.motion = {"mover": "spin y 8 0 8 speed .7", "mover2": "spin y 8 0 8 speed -1.6"}
m.save(seal(("line", (3, 13, 29, 13), BRASS, 3), ("line", (5, 28, 27, 28), BRASS, 3), ("poly", diamond(16, 18, 7), S, 0)))

m = Model("arcane_chest_lid", "Arcane Compressed Chest's lid")
m.box("body", "glow", 2, 9.45, 2, 14, 9.95, 14, S)  # the light between chest and lid
m.box("body", "hull", 1.2, 9.95, 1.2, 14.8, 12.4, 14.8)
m.box("body", "hull", 2.6, 12.4, 2.6, 13.4, 13.6, 13.4)
for q in (.9, 14):
    m.box("body", "gold", .9, 9.95, q, 15.1, 10.8, q + 1.1)
    m.box("body", "gold", q, 9.95, 2, q + 1.1, 10.8, 14)
for x in (3.3, 11.3):  # two straps over it
    m.box("body", "gold", x, 10.8, .95, x + 1.4, 12.7, 1.6)
    m.box("body", "gold", x, 10.8, 14.4, x + 1.4, 12.7, 15.05)
    m.box("body", "gold", x, 12.4, 1.2, x + 1.4, 12.75, 14.8)
    m.box("body", "gold", x, 12.7, 2.4, x + 1.4, 13.95, 13.6)
for a, b in ((1.05, 1.25), (14.75, 14.95)):
    m.box("body", "rune", 5.2, 10.95, a, 10.8, 12.25, b, S)
    m.box("body", "rune", a, 10.95, 3, b, 12.25, 13, S)
m.tube("body", "gold", "y", 8, 0, 8, 13.6, 14.2, 3, inner=2.3, n=16)
m.tube("body", "rune", "y", 8, 0, 8, 13.6, 13.8, 2.3, light=S, n=16)
m.gem("body", 8, 13.7, 15.7, 8, .8, "#C8FFF6")
m.box("body", "gold", 7.1, 8, .5, 8.9, 11, 1.3)  # the clasp
m.gem("body", 8, 8.6, 10.6, .55, .5, S)
m.save(seal(("poly", diamond(16, 16, 9), S, 0)))

# ---- 2.30.0, the Satchel Dock: a small altar with a round bed of light, over which the Satchel or the Flask floats ----------
DEEP = "#6A22F0"  # a paler violet turns pink under shaders
m = Model("satchel_dock", "Satchel Dock")
m.box("body", "hull", .8, 0, .8, 15.2, 2.2, 15.2)
for x in (.3, 12.9):  # gilded feet, and a claw on each that holds a gem over the bed
    for z in (.3, 12.9):
        m.box("body", "gold", x, 0, z, x + 2.8, 2.8, z + 2.8)
        m.box("body", "copper", x + .5, 2.8, z + .5, x + 2.3, 8.4, z + 2.3)
        m.box("body", "gold", x + .2, 8.4, z + .2, x + 2.6, 9.8, z + 2.6)
        s, t = (1 if x < 8 else -1), (1 if z < 8 else -1)
        a, b = x + 1.4 + .8 * s, z + 1.4 + .8 * t
        m.box("body", "gold", a - .6, 9.8, b - .6, a + .6, 11.6, b + .6)
        m.gem("body", a + .5 * s, 11.4, 13.4, b + .5 * t, .5, DEEP)
m.box("body", "hull", 2.6, 2.2, 2.6, 13.4, 6.4, 13.4)
for a, b in ((2.45, 2.65), (13.35, 13.55)):  # a lit panel of runes in each side, framed
    for k, up in ((5.2, .5), (7.4, 0), (9.6, .5)):
        m.box("body", "rune", k, 3.2 + up, a, k + 1.2, 5.5 - up, b, DEEP)
        m.box("body", "rune", a, 3.2 + up, k, b, 5.5 - up, k + 1.2, DEEP)
for a, b in ((2.2, 2.7), (13.3, 13.8)):
    for y in (2.4, 5.8):
        m.box("body", "gold", 4.6, y, a, 11.4, y + .5, b)
        m.box("body", "gold", a, y, 4.6, b, y + .5, 11.4)
m.tube("body", "hull", "y", 8, 0, 8, 6.4, 7.8, 5.2, 6.2, n=16)
m.tube("body", "gold", "y", 8, 0, 8, 7.8, 8.5, 6.4, inner=5.2, n=16)
m.tube("body", "hull", "y", 8, 0, 8, 7.8, 7.95, 5.2, n=16)
m.tube("body", "rune", "y", 8, 0, 8, 7.95, 8.05, 5.1, inner=4.1, light=DEEP, n=16)
m.tube("body", "glow", "y", 8, 0, 8, 7.95, 8.15, 2.6, inner=2.1, light="#18A8FF", n=16)
m.tube("mover", "gold", "y", 8, 0, 8, 9, 9.35, 4.7, inner=4.35, n=16)
for i in range(4):
    a = math.tau * i / 4
    m.gem("mover", 8 + 4.5 * math.cos(a), 8.5, 9.9, 8 + 4.5 * math.sin(a), .4, "#18A8FF")
m.motion = {"mover": "spin y 8 0 8 speed .8"}
m.save(seal(("ring", (16, 15, 9), V, 4), ("line", (7, 27, 25, 27), BRASS, 3)))
