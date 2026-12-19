"""Draws the Moon biome blocks' textures (2.6.0, the living Moon) from code: no image goes in (see ASSETS-PROVENANCE.md).

    python tools/gen_moon_textures.py            # writes .../textures/blocks/moon/*.png
    python tools/gen_moon_textures.py --preview  # also docs/moon-textures-preview.png (8x, in rows of 8)
"""
import math
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures', 'blocks', 'moon')
N = 16


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def grid(seed):
    rnd = random.Random(seed)
    return [[rnd.random() for _ in range(N)] for _ in range(N)]


def smooth(g):
    """A wrapped 3x3 blur, so the tile repeats without seams."""
    return [[sum(g[(y + j) % N][(x + i) % N] for i in (-1, 0, 1) for j in (-1, 0, 1)) / 9 for x in range(N)] for y in range(N)]


def regolith(seed, dark, light, pits):
    fine, soft, rnd = grid(seed), smooth(smooth(grid(seed + 1))), random.Random(seed + 2)
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            t = 0.55 * soft[y][x] + 0.45 * fine[y][x]
            px[y][x] = mix(dark, light, t) + (255,)
    for _ in range(pits):  # small pits: a dark pixel with a lit lower-right edge
        x, y = rnd.randrange(N), rnd.randrange(N)
        px[y][x] = mix(px[y][x][:3], (0, 0, 0), 0.35) + (255,)
        lx, ly = (x + 1) % N, (y + 1) % N
        px[ly][lx] = mix(px[ly][lx][:3], (255, 255, 255), 0.18) + (255,)
    return px


def moss_top():
    base = regolith(41, (78, 80, 84), (118, 120, 124), 3)
    clump, fine = smooth(grid(42)), grid(43)
    for y in range(N):
        for x in range(N):
            if clump[y][x] > 0.38 or fine[y][x] > 0.86:
                t = fine[y][x]
                base[y][x] = mix((64, 104, 92), (128, 168, 146), t) + (255,)
    return base


def moss_side():
    px = regolith(51, (100, 101, 104), (146, 147, 150), 4)
    rnd = random.Random(52)
    for x in range(N):
        depth = 2 + rnd.randrange(3) + (1 if rnd.random() < 0.25 else 0)
        for y in range(depth):
            t = rnd.random()
            px[y][x] = mix((60, 98, 86), (120, 160, 138), t * (1 - y / (depth + 1))) + (255,)
    return px


def glass(seed, body, streak, edge, alpha):
    rnd, soft = random.Random(seed), smooth(grid(seed + 1))
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            c = mix(body, streak, 0.35 * soft[y][x])
            if (x + y * 2) % 11 in (0, 1) and soft[y][x] > 0.45:  # flow lines in the glass
                c = mix(c, streak, 0.6)
            a = alpha
            if x == 0 or y == 0:
                c, a = mix(c, edge, 0.55), min(255, alpha + 30)
            elif x == N - 1 or y == N - 1:
                c, a = mix(c, (0, 0, 0), 0.3), min(255, alpha + 30)
            px[y][x] = c + (a,)
    for _ in range(3):  # bubbles
        x, y = rnd.randrange(2, N - 2), rnd.randrange(2, N - 2)
        px[y][x] = mix(px[y][x][:3], edge, 0.7) + (min(255, alpha + 20),)
    return px


def starglass():
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            band = (x + y) % 8  # diagonal facets, lighter on one side of each ridge
            t = band / 7
            c = mix((70, 150, 190), (196, 244, 255), 0.25 + 0.6 * abs(t - 0.5) * 2)
            a = 170 + int(40 * abs(t - 0.5) * 2)
            if x in (0, N - 1) or y in (0, N - 1):
                c, a = mix(c, (230, 252, 255), 0.6), 230
            px[y][x] = c + (a,)
    for x, y in ((4, 3), (11, 6), (6, 11), (12, 12), (2, 8)):  # sparkles
        px[y][x] = (250, 255, 255, 255)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 < nx < N - 1 and 0 < ny < N - 1:
                px[ny][nx] = mix(px[ny][nx][:3], (240, 255, 255), 0.5) + (230,)
    return px


def blank():
    return [[(0, 0, 0, 0)] * N for _ in range(N)]


def put(px, x, y, c):
    if 0 <= x < N and 0 <= y < N:
        px[y] = px[y][:x] + [c] + px[y][x + 1:]


def grass_top():
    soft, fine, rnd = smooth(grid(61)), grid(62), random.Random(63)
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            px[y][x] = mix((40, 104, 118), (96, 176, 178), 0.6 * soft[y][x] + 0.4 * fine[y][x]) + (255,)
    for _ in range(14):  # brighter blade tips
        x, y = rnd.randrange(N), rnd.randrange(N)
        px[y][x] = mix(px[y][x][:3], (170, 240, 230), 0.6) + (255,)
    for _ in range(3):  # cyan glints
        x, y = rnd.randrange(N), rnd.randrange(N)
        px[y][x] = (190, 255, 250, 255)
    return px


def grass_side():
    px = regolith(71, (100, 101, 104), (146, 147, 150), 4)
    rnd = random.Random(72)
    for x in range(N):
        depth = 2 + rnd.randrange(3) + (1 if rnd.random() < 0.3 else 0)
        for y in range(depth):
            px[y][x] = mix((44, 110, 122), (104, 184, 184), rnd.random() * (1 - y / (depth + 1))) + (255,)
    return px


def bark():
    rnd, soft = random.Random(81), smooth(grid(82))
    px = [[None] * N for _ in range(N)]
    cols = [rnd.random() for _ in range(N)]
    for y in range(N):
        for x in range(N):
            t = 0.5 * cols[x] + 0.3 * soft[y][x] + 0.2 * rnd.random()
            px[y][x] = mix((150, 162, 176), (226, 234, 242), t) + (255,)
    for _ in range(5):  # dark bark marks across the grain
        x, y, w = rnd.randrange(N), rnd.randrange(N), 2 + rnd.randrange(3)
        for i in range(w):
            put(px, (x + i) % N, y, mix(px[y][(x + i) % N][:3], (60, 70, 90), 0.55) + (255,))
    return px


def rings(seed, core, ring, rim):
    px = [[None] * N for _ in range(N)]
    rnd = random.Random(seed)
    for y in range(N):
        for x in range(N):
            d = math.hypot(x - 7.5, y - 7.5)
            if x in (0, N - 1) or y in (0, N - 1):
                c = mix(rim, (0, 0, 0), 0.15 * rnd.random())
            else:
                c = mix(core, ring, 0.5 + 0.5 * math.cos(d * 1.9)) if d > 1.2 else mix(core, (255, 255, 255), 0.2)
            px[y][x] = c + (255,)
    return px


def planks():
    rnd = random.Random(91)
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        row = y // 4
        for x in range(N):
            t = 0.45 + 0.18 * math.sin((x + row * 5) * 0.9 + rnd.random() * 0.6) + 0.2 * rnd.random()
            c = mix((158, 172, 188), (214, 224, 236), t)
            if y % 4 == 3:
                c = mix(c, (80, 90, 110), 0.55)  # seam between boards
            if x == (row * 7 + 3) % N and y % 4 != 3:
                c = mix(c, (90, 100, 120), 0.45)  # board ends
            px[y][x] = c + (255,)
    return px


def leaves():
    rnd, soft = random.Random(101), smooth(grid(102))
    px = blank()
    for y in range(N):
        for x in range(N):
            if rnd.random() < 0.16:
                continue  # holes: the leaves are see-through
            t = 0.6 * soft[y][x] + 0.4 * rnd.random()
            put(px, x, y, mix((40, 110, 190), (140, 214, 255), t) + (255,))
    for _ in range(7):
        x, y = rnd.randrange(N), rnd.randrange(N)
        put(px, x, y, (210, 245, 255, 255))  # glowing points
    return px


def sapling():
    px = blank()
    for y in range(8, 16):
        put(px, 8, y, (200, 210, 224, 255))
    put(px, 7, 12, (200, 210, 224, 255))
    for cx, cy, r in ((8, 5, 3), (5, 9, 2), (11, 8, 2)):
        for y in range(cy - r, cy + r + 1):
            for x in range(cx - r, cx + r + 1):
                if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                    put(px, x, y, mix((50, 120, 200), (150, 220, 255), (y - cy + r) / (2 * r + 1)) + (255,))
    put(px, 8, 4, (220, 250, 255, 255))
    return px


def stem():
    rnd = random.Random(111)
    px = [[None] * N for _ in range(N)]
    cols = [rnd.random() for _ in range(N)]
    for y in range(N):
        for x in range(N):
            px[y][x] = mix((196, 186, 214), (238, 232, 248), 0.6 * cols[x] + 0.4 * rnd.random()) + (255,)
    return px


def cap(seed, spots):
    rnd, soft = random.Random(seed), smooth(grid(seed + 1))
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            px[y][x] = mix((120, 60, 190), (200, 120, 240), soft[y][x]) + (255,)
    for _ in range(spots):
        x, y = rnd.randrange(1, N - 1), rnd.randrange(1, N - 1)
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            put(px, x + dx, y + dy, (236, 214, 255, 255) if (dx, dy) == (0, 0) else (214, 170, 250, 255))
    return px


def gills():
    px = [[None] * N for _ in range(N)]
    for y in range(N):
        for x in range(N):
            a = math.atan2(y - 7.5, x - 7.5)
            px[y][x] = ((120, 240, 220) if math.sin(a * 12) > 0.6 else (80, 40, 120)) + (255,)
    return px


def starbloom():
    px = blank()
    for sx, top in ((5, 4), (11, 7), (8, 10)):
        for y in range(top + 2, 16):
            put(px, sx, y, (70, 140, 130, 255))
        for dx, dy in ((0, -2), (-2, 0), (2, 0), (-1, 2), (1, 2), (0, -1), (-1, 0), (1, 0), (0, 1), (-1, 1), (1, 1)):
            put(px, sx + dx, top + dy, (250, 236, 170, 255))
        put(px, sx, top, (150, 250, 255, 255))
    return px


def fern(dark, light, seed):
    """Four arching fronds from one root, each with leaflets on both sides."""
    rnd = random.Random(seed)
    px = blank()
    for angle in (-1.15, -0.45, 0.4, 1.1):
        length = 10 + rnd.randrange(3)
        for i in range(length):
            t = i / length
            a = angle * (0.35 + 0.9 * t)  # the frond bends outward as it grows
            x, y = 7.5 + math.sin(a) * i * 0.75, 15 - math.cos(a) * i * 0.95
            c = mix(dark, light, t) + (255,)
            put(px, int(round(x)), int(round(y)), c)
            if i % 2 == 1 and i < length - 1:  # leaflets, square to the stem
                for side in (-1, 1):
                    lx, ly = x + side * math.cos(a) * 1.3, y + side * math.sin(a) * 1.3
                    put(px, int(round(lx)), int(round(ly)), mix(dark, light, min(1, t + 0.15)) + (255,))
    return px


def reeds():
    rnd = random.Random(131)
    px = blank()
    for x in (2, 5, 7, 10, 13):
        top = 1 + rnd.randrange(5)
        for y in range(top, 16):
            put(px, x, y, mix((90, 110, 100), (150, 176, 160), rnd.random()) + (255,))
        put(px, x, top, (210, 220, 190, 255))
        put(px, x, top + 1, (180, 190, 160, 255))
    return px


def vine():
    rnd = random.Random(141)
    px = blank()
    for x in (3, 7, 12):
        off = 0
        for y in range(N):
            if rnd.random() < 0.2:
                off = max(-1, min(1, off + rnd.choice((-1, 1))))
            put(px, x + off, y, (60, 130, 110, 255))
            if rnd.random() < 0.18:
                put(px, x + off + 1, y, (170, 255, 230, 255))  # glowing bulbs
    return px


def pad():
    px = blank()
    for y in range(N):
        for x in range(N):
            d = math.hypot(x - 7.5, y - 7.5)
            if d > 7.2 or (x > 8 and abs(y - 7.5) < 1.2):
                continue  # round, with a notch
            vein = abs((x - 7.5) - (y - 7.5)) < 0.7 or abs((x - 7.5) + (y - 7.5)) < 0.7
            put(px, x, y, ((200, 236, 230) if vein else mix((110, 170, 180), (170, 210, 220), d / 7.2)) + (255,))
    return px


TEXTURES = {
    'mare_soil': lambda: regolith(11, (38, 39, 44), (74, 75, 82), 6),
    'moon_dirt': lambda: regolith(21, (104, 105, 108), (150, 151, 154), 5),
    'lunar_moss_top': moss_top,
    'lunar_moss_side': moss_side,
    'alien_grass_top': grass_top,
    'alien_grass_side': grass_side,
    'impact_glass': lambda: glass(31, (34, 46, 36), (92, 120, 84), (160, 190, 150), 205),
    'starglass': starglass,
    'silverwood_log': bark,
    'silverwood_log_top': lambda: rings(85, (214, 220, 230), (176, 184, 200), (150, 162, 176)),
    'silverwood_planks': planks,
    'silverwood_leaves': leaves,
    'silverwood_sapling': sapling,
    'glowcap_stem': stem,
    'glowcap_stem_top': lambda: rings(115, (240, 236, 250), (204, 194, 222), (190, 180, 210)),
    'glowcap_cap': lambda: cap(121, 4),
    'glowcap_cap_top': lambda: cap(124, 6),
    'glowcap_cap_gills': gills,
    'starbloom': starbloom,
    'alien_fern': lambda: fern((40, 100, 96), (110, 200, 180), 151),
    'frost_fern': lambda: fern((150, 176, 200), (232, 244, 255), 152),
    'moon_reeds': reeds,
    'glow_vine': vine,
    'floating_pad': pad,
}


def image(px):
    im = Image.new('RGBA', (N, N))
    for y in range(N):
        for x in range(N):
            im.putpixel((x, y), px[y][x])
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    images = {}
    for name, draw in TEXTURES.items():
        images[name] = image(draw())
        images[name].save(os.path.join(OUT, name + '.png'))
    if '--preview' in sys.argv:
        s, cols = 8, 8
        rows = (len(images) + cols - 1) // cols
        sheet = Image.new('RGBA', (cols * (N * s + 8) + 8, rows * (N * s + 8) + 8), (24, 24, 30, 255))
        for i, im in enumerate(images.values()):
            sheet.alpha_composite(im.resize((N * s, N * s), Image.NEAREST), (8 + i % cols * (N * s + 8), 8 + i // cols * (N * s + 8)))
        sheet.save(os.path.join(ROOT, 'docs', 'moon-textures-preview.png'))
    print('wrote', len(images), 'textures to', OUT)


if __name__ == '__main__':
    main()
