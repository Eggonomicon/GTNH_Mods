"""Draws the Moon biome blocks' textures (2.6.0) from code: no image goes in (see ASSETS-PROVENANCE.md).

    python tools/gen_moon_textures.py            # writes .../textures/blocks/moon/*.png
    python tools/gen_moon_textures.py --preview  # also docs/moon-textures-preview.png (8x, side by side)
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


def moonbloom():
    px = [[(0, 0, 0, 0)] * N for _ in range(N)]

    def put(x, y, c):
        if 0 <= x < N and 0 <= y < N:
            px[y] = px[y][:x] + [c] + px[y][x + 1:]

    stalk, stalk_hi = (150, 140, 170, 255), (196, 188, 214, 255)
    # (stalk x, cap top y, cap half width, stalk bottom y)
    for sx, cy, w, by in ((5, 3, 3, 15), (11, 6, 2, 15), (8, 9, 2, 15)):
        for y in range(cy + 2, by + 1):
            put(sx, y, stalk if y % 3 else stalk_hi)
        for y in range(cy, cy + 2 + (1 if w > 2 else 0)):
            half = w - (1 if y == cy else 0)
            for x in range(sx - half, sx + half + 1):
                edge = x in (sx - half, sx + half) or y == cy
                put(x, y, (238, 230, 255, 255) if not edge else (196, 172, 236, 255))
        put(sx - w + 1, cy + 1, (255, 255, 255, 255))  # glow spots
        put(sx + w - 1, cy + 2 if w > 2 else cy + 1, (220, 255, 250, 255))
    for x, y in ((3, 14), (13, 13), (9, 14)):  # tiny buttons at the base
        put(x, y, (210, 196, 240, 255))
    return px


TEXTURES = {
    'mare_regolith': lambda: regolith(11, (38, 39, 44), (74, 75, 82), 6),
    'mare_regolith_light': lambda: regolith(21, (104, 105, 108), (150, 151, 154), 5),
    'lunar_moss_top': moss_top,
    'lunar_moss_side': moss_side,
    'impact_glass': lambda: glass(31, (34, 46, 36), (92, 120, 84), (160, 190, 150), 205),
    'starglass': starglass,
    'moonbloom': moonbloom,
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
        s = 8
        sheet = Image.new('RGBA', (len(images) * (N * s + 8) + 8, N * s + 16), (24, 24, 30, 255))
        for i, im in enumerate(images.values()):
            sheet.alpha_composite(im.resize((N * s, N * s), Image.NEAREST), (8 + i * (N * s + 8), 8))
        sheet.save(os.path.join(ROOT, 'docs', 'moon-textures-preview.png'))
    print('wrote', len(images), 'textures to', OUT)


if __name__ == '__main__':
    main()
