"""Draws Mars', Phobos' and Deimos' block textures (2.9.0) from code: no image goes in (see ASSETS-PROVENANCE.md).

Blocks that take their biome's tint (turf, leaves, most plants) are drawn in light, near-neutral tones: Minecraft
multiplies them by the biome colour, so the colour comes from the biome and the art gives only light and shade.

    python tools/gen_planet_textures.py            # writes .../textures/blocks/planet/*.png
    python tools/gen_planet_textures.py --preview  # also docs/planet-textures-preview.png (8x, in rows of 8)
"""
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from gen_moon_textures import N, blank, clamp, grid, image, mix, put, regolith, smooth  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures', 'blocks', 'planet')


def solid(seed, dark, light, pits=3):
    return regolith(seed, dark, light, pits)


def turf_top(seed, dark, light, tips):
    soft, fine, rnd = smooth(grid(seed)), grid(seed + 1), random.Random(seed + 2)
    px = [[mix(dark, light, 0.6 * soft[y][x] + 0.4 * fine[y][x]) + (255,) for x in range(N)] for y in range(N)]
    for _ in range(14):
        x, y = rnd.randrange(N), rnd.randrange(N)
        px[y][x] = mix(px[y][x][:3], tips, 0.6) + (255,)
    return px


def turf_side(seed, soil_dark, soil_light, dark, light):
    px = regolith(seed, soil_dark, soil_light, 4)
    rnd = random.Random(seed + 1)
    for x in range(N):
        depth = 2 + rnd.randrange(3) + (1 if rnd.random() < 0.3 else 0)
        for y in range(depth):
            px[y][x] = mix(dark, light, rnd.random() * (1 - y / (depth + 1))) + (255,)
    return px


def bricks(seed, mortar, dark, light, rows=4):
    rnd, soft = random.Random(seed), smooth(grid(seed + 1))
    px = [[None] * N for _ in range(N)]
    h = N // rows
    for y in range(N):
        row = y // h
        for x in range(N):
            off = (h if row % 2 else 0)
            seam = y % h == h - 1 or (x + off) % 8 == 7
            c = mortar if seam else mix(dark, light, 0.6 * soft[y][x] + 0.4 * rnd.random())
            px[y][x] = c + (255,)
    return px


def glyphs(px, seed, glow, n=4):
    rnd = random.Random(seed)
    shapes = (((0, 0), (1, 0), (2, 0), (1, 1), (1, 2)), ((0, 0), (0, 1), (0, 2), (1, 2), (2, 2)),
              ((0, 0), (2, 0), (1, 1), (0, 2), (2, 2)), ((1, 0), (0, 1), (2, 1), (1, 2)))
    for _ in range(n):
        x, y = rnd.randrange(2, N - 4), rnd.randrange(2, N - 4)
        for dx, dy in rnd.choice(shapes):
            put(px, x + dx, y + dy, glow + (255,))
    return px


def glass(seed, body, streak, edge, alpha, glow_points=0, glow=(255, 255, 255)):
    rnd, soft = random.Random(seed), smooth(grid(seed + 1))
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            c = mix(body, streak, 0.4 * soft[y][x])
            if (x + y * 2) % 9 in (0, 1) and soft[y][x] > 0.45:
                c = mix(c, streak, 0.6)
            a = alpha
            if x in (0, N - 1) or y in (0, N - 1):
                c, a = edge, 255
            px[y][x] = c + (a,)
    for _ in range(glow_points):
        x, y = rnd.randrange(1, N - 1), rnd.randrange(1, N - 1)
        px[y][x] = glow + (255,)
    return px


def bark(seed, dark, light, marks):
    rnd, soft = random.Random(seed), smooth(grid(seed + 1))
    cols = [rnd.random() for _ in range(N)]
    px = [[mix(dark, light, 0.5 * cols[x] + 0.3 * soft[y][x] + 0.2 * rnd.random()) + (255,) for x in range(N)] for y in range(N)]
    for _ in range(5):
        x, y, w = rnd.randrange(N), rnd.randrange(N), 2 + rnd.randrange(3)
        for i in range(w):
            put(px, (x + i) % N, y, mix(px[y][(x + i) % N][:3], marks, 0.55) + (255,))
    return px


def rings(seed, core, ring, rim):
    rnd = random.Random(seed)
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            d = math.hypot(x - 7.5, y - 7.5)
            if x in (0, N - 1) or y in (0, N - 1):
                c = mix(rim, (0, 0, 0), 0.15 * rnd.random())
            else:
                c = mix(core, ring, 0.5 + 0.5 * math.cos(d * 1.9)) if d > 1.2 else mix(core, (255, 255, 255), 0.2)
            px[y][x] = c + (255,)
    return px


def planks(seed, dark, light, seam):
    rnd = random.Random(seed)
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        row = y // 4
        for x in range(N):
            t = 0.45 + 0.18 * math.sin((x + row * 5) * 0.9 + rnd.random() * 0.6) + 0.2 * rnd.random()
            c = mix(dark, light, t)
            if y % 4 == 3:
                c = mix(c, seam, 0.55)
            if x == (row * 7 + 3) % N and y % 4 != 3:
                c = mix(c, seam, 0.45)
            px[y][x] = c + (255,)
    return px


def thatch():
    rnd = random.Random(271)
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            t = 0.5 + 0.35 * math.sin(x * 1.7 + y * 0.35 + rnd.random()) + 0.15 * rnd.random()
            c = mix((150, 158, 168), (226, 232, 238), t)
            if y % 5 == 4:
                c = mix(c, (90, 96, 110), 0.5)
            px[y][x] = c + (255,)
    return px


def leaves(seed, dark, light, holes=0.16, glow=0):
    rnd, soft = random.Random(seed), smooth(grid(seed + 1))
    px = blank()
    for y in range(N):
        for x in range(N):
            if rnd.random() < holes:
                continue
            put(px, x, y, mix(dark, light, 0.6 * soft[y][x] + 0.4 * rnd.random()) + (255,))
    for _ in range(glow):
        put(px, rnd.randrange(N), rnd.randrange(N), (255, 255, 255, 255))
    return px


def sapling(stem, dark, light):
    px = blank()
    for y in range(8, 16):
        put(px, 8, y, stem + (255,))
    put(px, 7, 12, stem + (255,))
    for cx, cy, r in ((8, 5, 3), (5, 9, 2), (11, 8, 2)):
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                    put(px, x, y, mix(dark, light, (y - cy + r) / (2 * r + 1)) + (255,))
    return px


def brush(seed, dark, light, berries=None):
    """A spiky shrub of thin crossing twigs."""
    rnd = random.Random(seed)
    px = blank()
    for _ in range(9):
        a = rnd.uniform(-1.2, 1.2)
        length = 7 + rnd.randrange(7)
        for i in range(length):
            x, y = 7.5 + math.sin(a) * i, 15 - math.cos(a) * i * 0.95
            put(px, int(round(x)), int(round(y)), mix(dark, light, i / length) + (255,))
            if i > 3 and rnd.random() < 0.25:
                put(px, int(round(x)) + rnd.choice((-1, 1)), int(round(y)), mix(dark, light, 1) + (255,))
    if berries:
        for _ in range(5):
            put(px, rnd.randrange(3, 13), rnd.randrange(2, 10), berries + (255,))
    return px


def tufts(seed, dark, light, n=7):
    rnd = random.Random(seed)
    px = blank()
    for _ in range(n):
        x0, h = rnd.randrange(1, 15), 4 + rnd.randrange(8)
        lean = rnd.uniform(-0.4, 0.4)
        for i in range(h):
            put(px, int(round(x0 + lean * i)), 15 - i, mix(dark, light, i / h) + (255,))
    return px


def fern(dark, light, seed):
    rnd = random.Random(seed)
    px = blank()
    for angle in (-1.15, -0.45, 0.4, 1.1):
        length = 10 + rnd.randrange(3)
        for i in range(length):
            t = i / length
            a = angle * (0.35 + 0.9 * t)
            x, y = 7.5 + math.sin(a) * i * 0.75, 15 - math.cos(a) * i * 0.95
            put(px, int(round(x)), int(round(y)), mix(dark, light, t) + (255,))
            if i % 2 == 1 and i < length - 1:
                for side in (-1, 1):
                    lx, ly = x + side * math.cos(a) * 1.3, y + side * math.sin(a) * 1.3
                    put(px, int(round(lx)), int(round(ly)), mix(dark, light, min(1, t + 0.15)) + (255,))
    return px


def lichen():
    """Flat, frilly lichen rosettes close to the ground, glowing at their rims."""
    rnd = random.Random(281)
    px = blank()
    for cx, cy, r in ((4, 12, 3), (11, 13, 2.5), (8, 9, 2.2), (12, 8, 1.6)):
        for y in range(N):
            for x in range(N):
                d = math.hypot(x - cx, (y - cy) * 1.4)
                if d <= r:
                    put(px, x, y, (mix((170, 176, 172), (236, 240, 236), d / r) if d < r - 0.8 else (255, 255, 255)) + (255,))
    for _ in range(4):
        put(px, rnd.randrange(N), rnd.randrange(8, N), (255, 255, 255, 255))
    return px


def shelf():
    """Fungal shelves: half-discs stacked up a wall, amber with glowing gills."""
    px = blank()
    for cx, cy, r in ((5, 4, 4), (11, 9, 3.5), (6, 13, 3)):
        for y in range(N):
            for x in range(N):
                dx, dy = x - cx, y - cy
                d = math.hypot(dx, dy * 2.2)
                if d <= r and dy >= -1:
                    c = (250, 220, 120) if dy >= 1 and d > r - 1.2 else mix((170, 110, 60), (226, 160, 80), d / r)
                    put(px, x, y, c + (255,))
    return px


def tendril():
    rnd = random.Random(291)
    px = blank()
    for x in (2, 6, 9, 13):
        off = 0
        for y in range(N):
            if rnd.random() < 0.25:
                off = max(-1, min(1, off + rnd.choice((-1, 1))))
            put(px, x + off, y, mix((176, 168, 184), (232, 226, 240), rnd.random()) + (255,))
            if rnd.random() < 0.12:
                put(px, x + off + 1, y, (255, 255, 255, 255))
    return px


def stem_tex(seed, dark, light):
    rnd = random.Random(seed)
    cols = [rnd.random() for _ in range(N)]
    return [[mix(dark, light, 0.6 * cols[x] + 0.4 * rnd.random()) + (255,) for x in range(N)] for y in range(N)]


def cap(seed, base, light, spot, spots):
    rnd, soft = random.Random(seed), smooth(grid(seed + 1))
    px = [[mix(base, light, soft[y][x]) + (255,) for x in range(N)] for y in range(N)]
    for _ in range(spots):
        x, y = rnd.randrange(1, N - 1), rnd.randrange(1, N - 1)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            put(px, x + dx, y + dy, spot + (255,))
    return px


def fungus(seed, stalk, capc, glow):
    rnd = random.Random(seed)
    px = blank()
    for x0, h, r in ((4, 7, 2), (10, 10, 3), (7, 4, 1)):
        for i in range(h):
            put(px, x0, 15 - i, stalk + (255,))
        top = 15 - h
        for dx in range(-r, r + 1):
            for dy in (0, -1):
                if abs(dx) + abs(dy) <= r:
                    put(px, x0 + dx, top + dy, (glow if dy == 0 and abs(dx) == r else capc) + (255,))
    return px


def flower(seed, stem, petal, centre):
    rnd = random.Random(seed)
    px = blank()
    for sx, top in ((5, 5), (10, 3), (8, 9)):
        for y in range(top + 2, 16):
            put(px, sx, y, stem + (255,))
        for dx, dy in ((0, -2), (-2, 0), (2, 0), (0, 2), (-1, -1), (1, -1), (-1, 1), (1, 1)):
            put(px, sx + dx, top + dy, petal + (200,))
        put(px, sx, top, centre + (255,))
    return px


def crystal_reed():
    rnd = random.Random(301)
    px = blank()
    for x in (2, 5, 8, 11, 14):
        top = 1 + rnd.randrange(6)
        for y in range(top, 16):
            put(px, x, y, mix((150, 180, 210), (210, 236, 255), rnd.random()) + (230,))
        put(px, x, top, (250, 255, 255, 255))
    return px


def frost():
    soft, fine, rnd = smooth(grid(311)), grid(312), random.Random(313)
    px = [[mix((196, 214, 230), (246, 250, 255), 0.6 * soft[y][x] + 0.4 * fine[y][x]) + (255,) for x in range(N)] for y in range(N)]
    for _ in range(4):  # cracks
        x, y = rnd.randrange(N), rnd.randrange(N)
        for i in range(5):
            put(px, (x + i) % N, (y + (i // 2)) % N, (160, 186, 214, 255))
    return px


def pillar_side():
    px = solid(321, (170, 140, 108), (212, 186, 150), 2)
    for y in range(N):
        for x in (3, 7, 11):  # flutes
            px[y][x] = mix(px[y][x][:3], (110, 88, 66), 0.45) + (255,)
    for x in range(N):
        for y in (0, N - 1):
            px[y][x] = (130, 104, 80, 255)
    return px


def fossil():
    px = solid(331, (150, 120, 92), (196, 168, 132), 3)
    rnd = random.Random(332)
    for cx, cy in ((5, 6), (11, 11)):  # spiral shells and a bone
        for t in range(26):
            a, r = t * 0.5, 0.25 * t * 0.55
            put(px, int(round(cx + math.cos(a) * r)), int(round(cy + math.sin(a) * r)), (230, 220, 196, 255))
    for i in range(6):
        put(px, 2 + i, 13 - i // 3, (236, 228, 206, 255))
    return px


def monolith():
    px = solid(341, (36, 40, 54), (64, 70, 90), 2)
    return glyphs(px, 342, (140, 220, 255), 5)


TEXTURES = {
    # Mars
    'mars_soil': lambda: solid(401, (128, 62, 40), (176, 92, 58), 5),
    'rust_grass_top': lambda: turf_top(411, (176, 172, 168), (236, 232, 226), (255, 250, 240)),
    'rust_grass_side': lambda: turf_side(412, (150, 120, 110), (196, 164, 150), (176, 172, 168), (236, 232, 226)),
    'red_moss_top': lambda: turf_top(421, (150, 146, 146), (214, 208, 208), (250, 244, 244)),
    'red_moss_side': lambda: turf_side(422, (150, 120, 110), (196, 164, 150), (150, 146, 146), (214, 208, 208)),
    'volcanic_crust': lambda: solid(431, (30, 26, 28), (66, 56, 56), 8),
    'mars_frost': frost,
    'rustbrush': lambda: brush(441, (150, 140, 132), (238, 232, 226), (250, 250, 250)),
    'teal_lichen': lichen,
    'fungal_shelf': shelf,
    'tendril_vine': tendril,
    'emberwood_log': lambda: bark(451, (96, 44, 24), (156, 78, 42), (40, 18, 10)),
    'emberwood_log_top': lambda: rings(452, (214, 136, 80), (176, 96, 52), (112, 52, 28)),
    'emberwood_planks': lambda: planks(453, (150, 76, 40), (204, 118, 66), (70, 34, 18)),
    'emberwood_leaves': lambda: leaves(454, (160, 150, 140), (240, 232, 222), 0.16, 2),
    'emberwood_sapling': lambda: sapling((120, 60, 32), (170, 160, 150), (240, 232, 222)),
    'sporecap_stem': lambda: stem_tex(461, (200, 190, 206), (240, 236, 246)),
    'sporecap_stem_top': lambda: rings(462, (238, 232, 246), (206, 196, 220), (190, 180, 206)),
    'sporecap': lambda: cap(463, (150, 60, 180), (210, 110, 230), (120, 255, 220), 4),
    'sporecap_top': lambda: cap(464, (150, 60, 180), (210, 110, 230), (120, 255, 220), 7),
    'bloodglass': lambda: glass(471, (150, 10, 24), (230, 60, 70), (100, 0, 12), 200, 4, (255, 150, 150)),
    'levitation_crystal': lambda: glass(472, (110, 170, 240), (200, 240, 255), (70, 110, 200), 190, 5, (255, 255, 255)),
    'rust_glass': lambda: glass(473, (170, 96, 60), (220, 150, 110), (110, 56, 30), 150),
    'fossil_stone': fossil,
    'ancient_brick': lambda: bricks(481, (120, 96, 72), (176, 146, 110), (214, 186, 146)),
    'glyph_stone': lambda: glyphs(bricks(482, (120, 96, 72), (176, 146, 110), (214, 186, 146), 2), 483, (120, 240, 255), 3),
    'ancient_pillar': pillar_side,
    'ancient_pillar_top': lambda: rings(491, (212, 186, 150), (180, 150, 116), (130, 104, 80)),
    'ochre_brick': lambda: bricks(492, (130, 70, 40), (196, 110, 56), (230, 150, 80)),
    # Phobos
    'phobos_soil': lambda: solid(501, (78, 62, 58), (118, 98, 90), 6),
    'phobos_grass_top': lambda: turf_top(511, (170, 164, 160), (232, 226, 222), (255, 250, 246)),
    'phobos_grass_side': lambda: turf_side(512, (96, 80, 76), (136, 118, 110), (170, 164, 160), (232, 226, 222)),
    'phobos_tuft': lambda: tufts(521, (150, 140, 136), (240, 234, 230)),
    'marsglow_log': lambda: bark(531, (64, 30, 30), (110, 56, 52), (30, 10, 10)),
    'marsglow_log_top': lambda: rings(532, (176, 96, 86), (136, 64, 56), (80, 36, 34)),
    'marsglow_planks': lambda: planks(533, (110, 54, 50), (160, 90, 80), (50, 20, 20)),
    'marsglow_leaves': lambda: leaves(534, (170, 160, 156), (250, 244, 240), 0.2, 6),
    'marsglow_sapling': lambda: sapling((90, 44, 40), (170, 160, 156), (250, 244, 240)),
    'violet_fungus': lambda: fungus(541, (210, 200, 230), (140, 70, 210), (230, 180, 255)),
    'mist_flower': lambda: flower(551, (120, 150, 170), (220, 230, 255), (255, 255, 255)),
    'halo_stone': lambda: solid(561, (150, 130, 120), (204, 186, 172), 2),
    # Deimos
    'deimos_soil': lambda: solid(601, (128, 124, 124), (170, 166, 164), 5),
    'deimos_grass_top': lambda: turf_top(611, (186, 186, 190), (244, 244, 248), (255, 255, 255)),
    'deimos_grass_side': lambda: turf_side(612, (128, 124, 124), (170, 166, 164), (186, 186, 190), (244, 244, 248)),
    'silver_fern': lambda: fern((168, 172, 176), (250, 252, 255), 621),
    'duskwillow_log': lambda: bark(631, (70, 74, 88), (120, 126, 142), (34, 36, 46)),
    'duskwillow_log_top': lambda: rings(632, (180, 184, 196), (140, 146, 160), (90, 94, 110)),
    'duskwillow_planks': lambda: planks(633, (120, 124, 140), (172, 178, 192), (60, 62, 76)),
    'duskwillow_leaves': lambda: leaves(634, (180, 184, 190), (246, 248, 252), 0.24),
    'duskwillow_sapling': lambda: sapling((80, 84, 98), (180, 184, 190), (246, 248, 252)),
    'crystal_reed': crystal_reed,
    'glyph_monolith': monolith,
    'fern_thatch': thatch,
    # ---- 2.10.0: Ceres ----
    'ceres_soil': lambda: solid(701, (96, 94, 90), (140, 138, 132), 6),
    'dust_grass_top': lambda: turf_top(711, (170, 170, 166), (232, 232, 228), (255, 255, 250)),
    'dust_grass_side': lambda: turf_side(712, (96, 94, 90), (140, 138, 132), (170, 170, 166), (232, 232, 228)),
    'salt_crust': lambda: solid(721, (214, 214, 208), (250, 250, 246), 2),
    'glow_salt': lambda: glass(722, (226, 236, 240), (255, 255, 255), (180, 200, 210), 255, 6, (200, 240, 255)),
    'brine_reed': lambda: tufts(723, (150, 156, 156), (236, 244, 244), 5),
    'ice_mud': lambda: solid(724, (70, 92, 90), (120, 150, 146), 4),
    'salt_crystal': lambda: glass(725, (150, 190, 240), (230, 246, 255), (90, 130, 200), 200, 5, (240, 250, 255)),
    'salt_brick': lambda: bricks(726, (170, 170, 164), (220, 220, 214), (248, 248, 242)),
    # ---- Europa ----
    'europa_soil': lambda: solid(731, (176, 190, 204), (220, 230, 240), 3),
    'frost_moss_top': lambda: turf_top(732, (168, 160, 160), (236, 230, 228), (255, 250, 248)),
    'frost_moss_side': lambda: turf_side(733, (176, 190, 204), (220, 230, 240), (168, 160, 160), (236, 230, 228)),
    'rimebark_log': lambda: bark(734, (170, 186, 200), (222, 232, 242), (110, 130, 150)),
    'rimebark_log_top': lambda: rings(735, (220, 232, 244), (184, 200, 216), (140, 160, 180)),
    'rimebark_planks': lambda: planks(736, (176, 192, 206), (222, 232, 242), (120, 138, 156)),
    'rimeglass_leaves': lambda: leaves(737, (90, 160, 220), (190, 230, 255), 0.2, 6),
    'rimebark_sapling': lambda: sapling((160, 176, 192), (90, 160, 220), (190, 230, 255)),
    'rime_lily': lambda: flower(738, (120, 170, 160), (220, 240, 255), (140, 220, 255)),
    'lumen_frond': lambda: fern((40, 150, 200), (160, 250, 255), 739),
    'glow_bell': lambda: list(reversed(flower(740, (90, 120, 150), (160, 220, 255), (255, 255, 255)))),
    'glyph_ice': lambda: glyphs(glass(741, (150, 190, 230), (220, 240, 255), (110, 150, 200), 255), 742, (120, 255, 255), 3),
    # ---- Ganymede ----
    'ganymede_soil': lambda: solid(751, (88, 92, 84), (132, 138, 126), 5),
    'ganymede_turf_top': lambda: turf_top(752, (168, 172, 164), (232, 236, 228), (255, 255, 250)),
    'ganymede_turf_side': lambda: turf_side(753, (88, 92, 84), (132, 138, 126), (168, 172, 164), (232, 236, 228)),
    'aurora_grass': lambda: tufts(754, (80, 210, 150), (200, 140, 255), 8),
    'lodewood_log': lambda: bark(755, (50, 58, 72), (92, 104, 124), (24, 28, 36)),
    'lodewood_log_top': lambda: rings(756, (130, 140, 156), (96, 106, 122), (60, 66, 80)),
    'lodewood_planks': lambda: planks(757, (70, 80, 98), (112, 124, 146), (36, 40, 50)),
    'lodewood_leaves': lambda: leaves(758, (150, 156, 166), (236, 240, 248), 0.18),
    'lodewood_sapling': lambda: sapling((60, 68, 84), (150, 156, 166), (236, 240, 248)),
    'lodestone': lambda: solid(759, (52, 56, 66), (100, 108, 124), 7),
    'aurora_glass': lambda: glass(760, (90, 200, 160), (200, 150, 255), (60, 120, 180), 190, 6, (230, 255, 240)),
    # ---- Callisto ----
    'callisto_soil': lambda: solid(771, (74, 62, 50), (112, 98, 82), 6),
    'callisto_turf_top': lambda: turf_top(772, (160, 156, 150), (220, 214, 206), (240, 236, 230)),
    'callisto_turf_side': lambda: turf_side(773, (74, 62, 50), (112, 98, 82), (160, 156, 150), (220, 214, 206)),
    'old_moss_top': lambda: turf_top(774, (150, 154, 160), (214, 220, 228), (236, 242, 250)),
    'old_moss_side': lambda: turf_side(775, (74, 62, 50), (112, 98, 82), (150, 154, 160), (214, 220, 228)),
    'frost_pinnacle': lambda: glass(776, (200, 220, 240), (250, 252, 255), (150, 176, 210), 230, 2),
    'stillwood_log': lambda: bark(777, (110, 110, 112), (160, 160, 162), (70, 70, 74)),
    'stillwood_log_top': lambda: rings(778, (176, 176, 178), (136, 136, 140), (96, 96, 100)),
    'stillwood_planks': lambda: planks(779, (124, 124, 128), (168, 168, 172), (80, 80, 84)),
    'rune_cairn': lambda: glyphs(bricks(780, (90, 90, 96), (130, 130, 136), (170, 168, 172), 3), 781, (240, 220, 140), 3),
    # ---- Ross 128 b ----
    'ross_soil': lambda: solid(791, (92, 56, 40), (136, 88, 64), 4),
    'red_grass_top': lambda: turf_top(792, (160, 156, 156), (230, 226, 226), (250, 246, 246)),
    'red_grass_side': lambda: turf_side(793, (92, 56, 40), (136, 88, 64), (160, 156, 156), (230, 226, 226)),
    'dimroot_log': lambda: bark(794, (24, 18, 22), (60, 44, 52), (150, 30, 30)),
    'dimroot_log_top': lambda: rings(795, (90, 60, 70), (60, 40, 48), (30, 20, 26)),
    'dimroot_planks': lambda: planks(796, (54, 38, 46), (90, 66, 76), (24, 16, 20)),
    'dimroot_leaves': lambda: leaves(797, (140, 136, 140), (220, 214, 220), 0.14),
    'dimroot_sapling': lambda: sapling((40, 28, 34), (140, 136, 140), (220, 214, 220)),
    'copperleaf_leaves': lambda: leaves(798, (160, 156, 150), (244, 236, 226), 0.16),
    'copperleaf_sapling': lambda: sapling((100, 76, 50), (160, 156, 150), (244, 236, 226)),
    'redlight_flower': lambda: flower(799, (70, 60, 70), (170, 30, 60), (255, 120, 90)),
    'thornbush': lambda: brush(800, (140, 130, 120), (230, 220, 210), (200, 40, 40)),
    'flare_glass': lambda: glass(801, (150, 80, 40), (230, 160, 90), (90, 40, 20), 170),
    'starwell_stone': lambda: glyphs(solid(802, (180, 176, 196), (230, 226, 244), 2), 803, (200, 170, 255), 3),
    'red_tile': lambda: bricks(804, (90, 30, 26), (150, 52, 40), (196, 76, 56), 4),
    # ---- 2.11.0: Io ----
    'sulphur_crust': lambda: solid(901, (190, 160, 40), (240, 214, 80), 5),
    'io_ash': lambda: solid(902, (60, 58, 56), (104, 100, 96), 6),
    'salt_frost': lambda: solid(903, (220, 220, 212), (250, 250, 246), 2),
    'sulphur_crystal': lambda: glass(904, (220,200,40), (255,250,150), (160,130,20), 210, 5, (255,255,200)),
    'black_glass': lambda: glass(905, (20,16,20), (70,60,70), (6,4,6), 230),
    'brimcap_stem': lambda: stem_tex(906, (150,60,30), (210,110,60)),
    'brimcap_stem_top': lambda: rings(907, (220,130,70), (180,90,40), (120,50,20)),
    'brimcap_cap': lambda: cap(908, (200,60,20), (250,130,40), (255,230,90), 4),
    'brimcap_cap_top': lambda: cap(909, (200,60,20), (250,130,40), (255,230,90), 7),
    'glowpipe_glass': lambda: glass(910, (230,140,30), (255,220,120), (170,80,10), 220, 6, (255,240,180)),
    # ---- Mercury ----
    'scorched_turf_top': lambda: turf_top(911, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'scorched_turf_side': lambda: turf_side(912, (70, 62, 54), (112, 100, 88), (168, 166, 164), (232, 230, 228)),
    'mercury_soil': lambda: solid(913, (70, 62, 54), (112, 100, 88), 5),
    'slag_glass': lambda: glass(914, (60,66,74), (130,140,150), (30,34,40), 220, 2, (200,220,240)),
    'sunvine_log': lambda: bark(915, (130, 100, 40), (190, 150, 70), (70, 50, 20)),
    'sunvine_log_top': lambda: rings(916, (220, 180, 90), (180, 140, 60), (120, 90, 30)),
    'sunvine_planks': lambda: planks(917, (130, 100, 40), (190, 150, 70), (70, 50, 20)),
    'sunvine_leaves': lambda: leaves(918, (170, 160, 140), (250, 240, 210), 0.18, 4),
    'sunvine_sapling': lambda: sapling((130, 100, 40), (170, 160, 140), (250, 240, 210)),
    'shadow_fern': lambda: fern((120,170,210), (230,246,255), 919),
    'mirror_flower': lambda: flower(920, (110,110,100), (240,240,250), (255,230,140)),
    # ---- Venus ----
    'basalt_crust': lambda: solid(921, (36, 30, 32), (76, 64, 64), 7),
    'sulphur_dust': lambda: solid(922, (170, 150, 50), (220, 200, 90), 3),
    'acid_glass': lambda: glass(923, (150,190,40), (220,250,110), (90,130,20), 190, 4, (230,255,150)),
    'scorchwood_log': lambda: bark(924, (90, 30, 30), (140, 56, 48), (40, 10, 10)),
    'scorchwood_log_top': lambda: rings(925, (190, 90, 70), (150, 60, 50), (90, 30, 26)),
    'scorchwood_planks': lambda: planks(926, (90, 30, 30), (140, 56, 48), (40, 10, 10)),
    'scorchwood_leaves': lambda: leaves(927, (170, 160, 150), (250, 240, 226), 0.18, 2),
    'scorchwood_sapling': lambda: sapling((90, 30, 30), (170, 160, 150), (250, 240, 226)),
    'fulgurite_glass': lambda: glass(928, (120,80,200), (210,180,255), (70,40,140), 200, 5, (240,230,255)),
    'cinderbloom': lambda: flower(929, (70,40,30), (240,120,30), (255,230,90)),
    'cloud_block': lambda: glass(930, (226,220,200), (250,248,240), (200,194,176), 170),
    'basalt_brick': lambda: bricks(931, (24,20,22), (60,50,52), (96,82,82)),
    # ---- Enceladus ----
    'frost_grass_top': lambda: turf_top(932, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'frost_grass_side': lambda: turf_side(933, (170, 190, 210), (220, 232, 244), (168, 166, 164), (232, 230, 228)),
    'enceladus_soil': lambda: solid(934, (170, 190, 210), (220, 232, 244), 3),
    'plume_ice': lambda: glass(935, (140,200,240), (230,250,255), (90,150,200), 220, 3, (220,250,255)),
    'frost_flower': lambda: flower(936, (120,160,190), (210,240,255), (150,230,255)),
    'ringfrost_log': lambda: bark(937, (180, 196, 214), (226, 236, 246), (120, 140, 160)),
    'ringfrost_log_top': lambda: rings(938, (226, 236, 246), (190, 206, 220), (140, 160, 180)),
    'ringfrost_planks': lambda: planks(939, (180, 196, 214), (226, 236, 246), (120, 140, 160)),
    'ringfrost_leaves': lambda: leaves(940, (150, 200, 240), (220, 244, 255), 0.18, 5),
    'ringfrost_sapling': lambda: sapling((180, 196, 214), (150, 200, 240), (220, 244, 255)),
    'deepbloom': lambda: fungus(941, (80,60,140), (140,90,230), (200,170,255)),
    # ---- Titan ----
    'haze_sand': lambda: solid(942, (120, 80, 40), (176, 124, 70), 3),
    'tar_marsh_top': lambda: turf_top(943, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'tar_marsh_side': lambda: turf_side(944, (50, 36, 22), (86, 64, 40), (168, 166, 164), (232, 230, 228)),
    'titan_soil': lambda: solid(945, (50, 36, 22), (86, 64, 40), 5),
    'tarreed': lambda: tufts(946, (150,146,130), (236,230,214), 6),
    'floating_mat': lambda: solid(947, (90, 70, 30), (150, 120, 60), 2),
    'gas_bladder': lambda: cap(948, (220,150,40), (255,210,90), (255,250,190), 3),
    'gas_bladder_top': lambda: cap(949, (220,150,40), (255,210,90), (255,250,190), 5),
    'tarwood_log': lambda: bark(950, (40, 30, 20), (80, 62, 40), (18, 12, 8)),
    'tarwood_log_top': lambda: rings(951, (150, 110, 60), (110, 80, 40), (60, 42, 20)),
    'tarwood_planks': lambda: planks(952, (40, 30, 20), (80, 62, 40), (18, 12, 8)),
    'tarwood_leaves': lambda: leaves(953, (170, 160, 140), (250, 240, 214), 0.18, 0),
    'tarwood_sapling': lambda: sapling((40, 30, 20), (170, 160, 140), (250, 240, 214)),
    'amber_spire': lambda: glass(954, (210,130,30), (255,200,90), (150,80,10), 220, 4, (255,230,160)),
    # ---- Oberon ----
    'russet_turf_top': lambda: turf_top(955, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'russet_turf_side': lambda: turf_side(956, (70, 46, 40), (110, 76, 66), (168, 166, 164), (232, 230, 228)),
    'oberon_soil': lambda: solid(957, (70, 46, 40), (110, 76, 66), 5),
    'gloam_frost': lambda: solid(958, (50, 60, 90), (90, 104, 140), 2),
    'duskcap_stem': lambda: stem_tex(959, (90,70,100), (150,130,166)),
    'duskcap_stem_top': lambda: rings(960, (160,140,176), (120,100,136), (80,64,96)),
    'duskcap_cap': lambda: cap(961, (80,30,110), (140,70,180), (150,230,255), 4),
    'duskcap_cap_top': lambda: cap(962, (80,30,110), (140,70,180), (150,230,255), 7),
    'crown_crystal': lambda: glass(963, (130,70,210), (220,180,255), (80,30,160), 200, 6, (250,230,255)),
    # ---- Miranda ----
    'miranda_turf_top': lambda: turf_top(964, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'miranda_turf_side': lambda: turf_side(965, (80, 86, 104), (124, 130, 150), (168, 166, 164), (232, 230, 228)),
    'miranda_soil': lambda: solid(966, (80, 86, 104), (124, 130, 150), 5),
    'seamstone': lambda: glyphs(solid(967, (70,64,96), (110,104,140), 2), 968, (190,130,255), 4),
    'shardgrass': lambda: tufts(969, (170,150,220), (240,230,255), 8),
    'veil_ice': lambda: glass(970, (190,170,230), (246,240,255), (140,120,190), 200, 3, (250,240,255)),
    # ---- Ross128ba ----
    'ember_moss_top': lambda: turf_top(971, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'ember_moss_side': lambda: turf_side(972, (70, 40, 34), (110, 66, 56), (168, 166, 164), (232, 230, 228)),
    'ross128ba_soil': lambda: solid(973, (70, 40, 34), (110, 66, 56), 5),
    'violet_turf_top': lambda: turf_top(974, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'violet_turf_side': lambda: turf_side(975, (70, 40, 34), (110, 66, 56), (168, 166, 164), (232, 230, 228)),
    'red_glass': lambda: glass(976, (180,20,20), (250,90,70), (110,6,6), 200, 4, (255,160,140)),
    'violet_tuft': lambda: tufts(977, (160,156,170), (240,236,250), 7),
    'cinderthorn_log': lambda: bark(978, (30, 16, 16), (70, 36, 32), (200, 60, 30)),
    'cinderthorn_log_top': lambda: rings(979, (110, 50, 40), (80, 30, 26), (40, 16, 14)),
    'cinderthorn_planks': lambda: planks(980, (30, 16, 16), (70, 36, 32), (200, 60, 30)),
    'cinderthorn_leaves': lambda: leaves(981, (150, 140, 136), (230, 220, 214), 0.18, 3),
    'cinderthorn_sapling': lambda: sapling((30, 16, 16), (150, 140, 136), (230, 220, 214)),
    # ---- Proteus ----
    'soot_turf_top': lambda: turf_top(982, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'soot_turf_side': lambda: turf_side(983, (30, 32, 34), (60, 62, 66), (168, 166, 164), (232, 230, 228)),
    'proteus_soil': lambda: solid(984, (30, 32, 34), (60, 62, 66), 6),
    'gloomgrass': lambda: tufts(985, (150,156,150), (230,240,230), 8),
    'gel_block': lambda: glass(986, (80,200,70), (180,255,160), (40,140,30), 180, 4, (220,255,200)),
    'nightroot': lambda: bark(987, (20,26,50), (50,64,110), (100,150,255)),
    'nightroot_top': lambda: rings(988, (60,76,130), (40,50,96), (20,26,50)),
    'sap_lamp': lambda: cap(989, (40,80,200), (100,160,255), (220,240,255), 3),
    'sap_lamp_top': lambda: cap(990, (40,80,200), (100,160,255), (220,240,255), 5),
    # ---- Triton ----
    'nitrogen_frost': lambda: solid(991, (214, 200, 208), (250, 240, 246), 2),
    'pink_ice': lambda: solid(992, (200, 150, 170), (240, 200, 214), 2),
    'retrograde_log': lambda: bark(993, (70, 40, 100), (120, 80, 160), (200, 170, 255)),
    'retrograde_log_top': lambda: rings(994, (170, 140, 210), (130, 100, 170), (80, 50, 110)),
    'retrograde_planks': lambda: planks(995, (70, 40, 100), (120, 80, 160), (200, 170, 255)),
    'retrograde_leaves': lambda: leaves(996, (150, 120, 200), (230, 210, 255), 0.18, 4),
    'retrograde_sapling': lambda: sapling((70, 40, 100), (150, 120, 200), (230, 210, 255)),
    'glassheart_crystal': lambda: glass(997, (110,170,240), (220,240,255), (60,110,200), 200, 6, (240,250,255)),
    'star_stone': lambda: glyphs(solid(998, (40,36,50), (80,74,96), 3), 999, (255,230,150), 5),
    # ---- 2.12.0: Makemake ----
    'red_frost_top': lambda: turf_top(1101, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'red_frost_side': lambda: turf_side(1102, (90, 40, 34), (140, 66, 56), (168, 166, 164), (232, 230, 228)),
    'makemake_soil': lambda: solid(1103, (90, 40, 34), (140, 66, 56), 4),
    'ember_ice': lambda: glass(1104, (200,50,20), (255,140,60), (130,20,10), 220, 6, (255,190,120)),
    'featherfrost': lambda: fern((200,190,196), (250,246,250), 1105),
    'ruby_ice': lambda: glass(1106, (170,16,50), (240,90,120), (100,6,30), 200, 4, (255,150,170)),
    'egg_stone': lambda: glyphs(solid(1107, (150,130,100), (200,180,150), 2), 1108, (255,220,120), 3),
    # ---- Pluto ----
    'pluto_frost_top': lambda: turf_top(1111, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'pluto_frost_side': lambda: turf_side(1112, (110, 96, 100), (160, 146, 150), (168, 166, 164), (232, 230, 228)),
    'pluto_soil': lambda: solid(1113, (110, 96, 100), (160, 146, 150), 4),
    'nitrogen_glacier': lambda: solid(1114, (226, 220, 200), (252, 248, 236), 2),
    'cell_ridge_ice': lambda: solid(1115, (190, 196, 210), (236, 240, 248), 3),
    'ice_blade': lambda: glass(1116, (170,200,240), (240,250,255), (110,150,200), 210, 2, (240,250,255)),
    'dark_frost': lambda: solid(1117, (80, 40, 30), (126, 70, 56), 5),
    'heartglass': lambda: glass(1118, (100,170,240), (210,240,255), (50,110,200), 200, 7, (230,250,255)),
    'barrow_stone': lambda: glyphs(solid(1119, (90,92,104), (140,144,156), 4), 1120, (170,220,255), 4),
    # ---- Haumea ----
    'crystal_ice': lambda: solid(1121, (220, 236, 250), (255, 255, 255), 2),
    'spin_ice': lambda: solid(1122, (170, 196, 226), (220, 236, 250), 3),
    'red_spot_frost': lambda: solid(1123, (110, 30, 36), (160, 60, 66), 4),
    'prism_crystal': lambda: glass(1124, (200,170,240), (255,240,255), (150,110,210), 190, 7, (255,250,255)),
    'shard_block': lambda: glass(1125, (220,230,250), (255,255,255), (170,190,230), 200, 3, (255,255,255)),
    # ---- Alpha Centauri Bb ----
    'bright_grunt_top': lambda: turf_top(1131, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'bright_grunt_side': lambda: turf_side(1132, (120, 76, 40), (170, 116, 70), (168, 166, 164), (232, 230, 228)),
    'acentauri_soil': lambda: solid(1133, (120, 76, 40), (170, 116, 70), 5),
    'firethorn': lambda: brush(1134, (30, 20, 18), (70, 46, 36), (255, 150, 40)),
    'brass_log': lambda: bark(1135, (150, 110, 40), (210, 170, 80), (90, 60, 20)),
    'brass_log_top': lambda: rings(1136, (230, 190, 100), (190, 150, 70), (130, 90, 30)),
    'brass_planks': lambda: planks(1137, (150, 110, 40), (210, 170, 80), (90, 60, 20)),
    'brass_leaves': lambda: leaves(1138, (200, 160, 60), (250, 220, 120), 0.18, 3),
    'brass_sapling': lambda: sapling((150, 110, 40), (200, 160, 60), (250, 220, 120)),
    'bone_arch': lambda: solid(1139, (220, 210, 190), (250, 244, 230), 3),
    'sunwell_glass': lambda: glass(1140, (230,170,40), (255,230,120), (170,110,10), 220, 7, (255,250,200)),
    # ---- Barnarda E ----
    'pressed_turf_top': lambda: turf_top(1141, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'pressed_turf_side': lambda: turf_side(1142, (50, 64, 66), (86, 104, 106), (168, 166, 164), (232, 230, 228)),
    'barnardae_soil': lambda: solid(1143, (50, 64, 66), (86, 104, 106), 5),
    'iron_fern': lambda: fern((90,96,100), (170,176,180), 1144),
    'gold_fleck_stone': lambda: glyphs(solid(1145, (80,84,86), (120,124,126), 3), 1146, (240,200,80), 6),
    'spiral_plant': lambda: flower(1147, (30,110,100), (60,220,200), (200,255,240)),
    # ---- Barnarda F ----
    'glow_lichen': lambda: tufts(1151, (90,180,90), (190,255,170), 8),
    'radiant_crystal': lambda: glass(1152, (60,200,90), (180,255,190), (20,130,50), 200, 6, (220,255,220)),
    'standing_stone': lambda: solid(1153, (20, 18, 26), (50, 46, 60), 4),
    'starbridge_stone': lambda: glyphs(solid(1154, (190,190,210), (236,236,250), 2), 1155, (255,255,255), 5),
    # ---- Vega B ----
    'glare_turf_top': lambda: turf_top(1161, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'glare_turf_side': lambda: turf_side(1162, (110, 120, 150), (160, 170, 200), (168, 166, 164), (232, 230, 228)),
    'vegab_soil': lambda: solid(1163, (110, 120, 150), (160, 170, 200), 4),
    'glass_crust': lambda: solid(1164, (214, 226, 240), (250, 252, 255), 2),
    'prismwood_log': lambda: bark(1165, (170, 190, 220), (230, 240, 255), (200, 150, 255)),
    'prismwood_log_top': lambda: rings(1166, (230, 240, 255), (190, 206, 236), (150, 120, 220)),
    'prismwood_planks': lambda: planks(1167, (170, 190, 220), (230, 240, 255), (200, 150, 255)),
    'prismwood_leaves': lambda: leaves(1168, (160, 200, 250), (240, 220, 255), 0.18, 6),
    'prismwood_sapling': lambda: sapling((170, 190, 220), (160, 200, 250), (240, 220, 255)),
    'blue_flame_flower': lambda: flower(1169, (40,60,120), (70,130,255), (200,230,255)),
    'lightfall_glass': lambda: glass(1170, (220,230,255), (255,255,255), (170,190,240), 200, 7, (255,255,255)),
    # ---- T Ceti E ----
    'sea_grass_top': lambda: turf_top(1171, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'sea_grass_side': lambda: turf_side(1172, (150, 136, 100), (200, 186, 150), (168, 166, 164), (232, 230, 228)),
    'tcetie_soil': lambda: solid(1173, (150, 136, 100), (200, 186, 150), 4),
    'glow_kelp': lambda: tufts(1174, (40,150,110), (140,255,210), 7),
    'coral_stone': lambda: solid(1175, (200, 90, 120), (250, 150, 170), 6),
    'kelp_mat': lambda: solid(1176, (70, 90, 30), (120, 140, 60), 3),
    'glow_sand': lambda: solid(1177, (90, 140, 210), (170, 210, 255), 5),
    'wave_glyph_stone': lambda: glyphs(solid(1178, (60,80,70), (100,124,110), 3), 1179, (120,230,210), 5),
    'vent_stone': lambda: glyphs(solid(1180, (40,30,60), (80,60,110), 3), 1181, (200,140,255), 7),
    # ---- 2.13.0: Neper ----
    'gold_grass_top': lambda: turf_top(1201, (168, 166, 164), (232, 230, 228), (255, 252, 250)),
    'gold_grass_side': lambda: turf_side(1202, (96, 70, 46), (140, 106, 74), (168, 166, 164), (232, 230, 228)),
    'neper_soil': lambda: solid(1203, (96, 70, 46), (140, 106, 74), 4),
    'silverbark_log': lambda: bark(1204, (170, 176, 180), (226, 230, 232), (110, 116, 120)),
    'silverbark_log_top': lambda: rings(1205, (230, 220, 190), (196, 186, 150), (150, 156, 160)),
    'silverbark_planks': lambda: planks(1206, (180, 170, 140), (226, 216, 186), (130, 120, 96)),
    'silverbark_leaves': lambda: leaves(1207, (110, 150, 110), (190, 220, 180), 0.18, 0),
    'silverbark_sapling': lambda: sapling((170, 176, 180), (110, 150, 110), (190, 220, 180)),
    'moonlit_leaves': lambda: leaves(1208, (30, 50, 110), (110, 140, 210), 0.16, 5),
    'lotus_pad': lambda: solid(1209, (220, 150, 180), (250, 210, 226), 3),
    'starseed': lambda: glass(1210, (230,236,250), (255,255,255), (180,190,220), 210, 8, (255,255,255)),
    'white_tower_stone': lambda: bricks(1211, (170, 168, 160), (220, 218, 210), (246, 244, 238)),
    'vine_concrete': lambda: glyphs(solid(1212, (150, 150, 146), (196, 196, 190), 4), 1213, (70, 150, 60), 9),
    # ---- Maahes ----
    'giant_pod': lambda: bark(1221, (90, 50, 120), (150, 100, 180), (60, 30, 80)),
    'glowpod': lambda: glass(1222, (130,70,200), (220,170,255), (80,30,140), 220, 7, (240,210,255)),
    'mire_reed': lambda: tufts(1223, (60, 90, 50), (120, 160, 90), 7),
    'hive_resin': lambda: glass(1224, (200,130,30), (250,200,90), (140,80,10), 230, 3, (255,220,140)),
    # ---- Anubis ----
    'rime_basalt': lambda: solid(1231, (190, 200, 214), (236, 242, 250), 4),
    'cold_light': lambda: glass(1232, (100,160,240), (210,236,255), (50,100,200), 210, 7, (230,245,255)),
    'black_ice': lambda: solid(1233, (10, 12, 20), (40, 44, 60), 2),
    'frost_rune_stone': lambda: glyphs(solid(1234, (30, 34, 44), (64, 70, 84), 3), 1235, (120, 190, 255), 6),
    # ---- Horus ----
    'ember_glass': lambda: glass(1241, (60,20,20), (230,80,30), (30,10,10), 230, 6, (255,140,60)),
    'gold_glyph_obsidian': lambda: glyphs(solid(1242, (16, 10, 26), (44, 30, 60), 3), 1243, (240, 190, 60), 7),
    'stone_tablet': lambda: glyphs(solid(1244, (110, 100, 90), (150, 140, 126), 3), 1245, (60, 50, 40), 8),
    # ---- Seth ----
    'tube_plant': lambda: tufts(1251, (160, 50, 40), (240, 140, 110), 6),
    'lantern_jelly': lambda: glass(1252, (230,170,50), (255,236,140), (170,110,20), 180, 7, (255,250,200)),
    'coral_spire': lambda: solid(1253, (210, 110, 140), (250, 180, 200), 6),
    'floor_sponge': lambda: solid(1254, (170, 166, 150), (210, 206, 190), 7),
    # ---- village walls ----
    'gloam_brick': lambda: bricks(1001, (24, 20, 30), (56, 50, 70), (84, 76, 104)),
    'frost_brick': lambda: bricks(1002, (200, 170, 190), (230, 196, 214), (250, 226, 240)),
}


def main():
    os.makedirs(OUT, exist_ok=True)
    images = {name: image(f()) for name, f in TEXTURES.items()}
    for name, img in images.items():
        img.save(os.path.join(OUT, name + '.png'))
    print('wrote', len(images), 'textures to', OUT)
    if '--preview' in sys.argv:
        from PIL import Image
        names = sorted(images)
        cols, scale = 8, 8
        rows = (len(names) + cols - 1) // cols
        sheet = Image.new('RGBA', (cols * N * scale, rows * N * scale), (40, 40, 48, 255))
        for i, name in enumerate(names):
            sheet.paste(images[name].resize((N * scale, N * scale), Image.NEAREST), ((i % cols) * N * scale, (i // cols) * N * scale), images[name].resize((N * scale, N * scale), Image.NEAREST))
        sheet.save(os.path.join(ROOT, 'docs', 'planet-textures-preview.png'))


if __name__ == '__main__':
    main()
