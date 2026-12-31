"""2.28.0: the arcane look of pipes, conduits and the Arcane barrel skin, drawn in code in the brushes of our arcane
machines (violet-black brick, gold, light the colour of what flows). Run from the repo root:

    python -X utf8 -I tools/arcane_look.py

Pipes and conduits (client/ArcaneMesh), 64 px a block:
- arcane_light.png (+ .mcmeta), arcane_light_still.png: what shows through their runes: white light drifting along the
  pipe, coloured in code. One texture for every pipe there is.
- arcane_cage_<item|fluid|essentia>.png: a pipe's casing, 6 px wide, runes cut out of it.  arcane_cage_lane.png: a
  conduit lane's, 3 px wide, with a slit.
- arcane_joint_<tier>.png: (0,0) 28x28 where pipes meet, a hole in its middle; (28,0) 28x28 a collar's end; (0,28) 28x8 its rim.
- arcane_panel_<tier>.png, pipe_plate.png: read from each corner inwards, so they fit any size.
Barrels, 64 px: barrel_arcane_*, barrel_controller_arcane_*, {fluid,essentia}_{barrel,controller}_arcane_front*, and the
runes that glow on them, barrel_arcane_light_{side,top,front,controller}.png, coloured in code.
"""
import json
import math
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_textures as g  # noqa: E402
from PIL import Image  # noqa: E402

B = os.path.join(g.OUT, 'blocks') + '/'
LINE, HULL = (0x18, 0x13, 0x21), [(0x43, 0x39, 0x52), (0x48, 0x3d, 0x57), (0x4d, 0x42, 0x5c), (0x53, 0x47, 0x62)]
DARK = [(0x15, 0x10, 0x1e), (0x19, 0x14, 0x24), (0x1c, 0x16, 0x27), (0x20, 0x1a, 0x2d)]
GOLD = [(0x8e, 0x55, 0x18), (0xb3, 0x71, 0x1e), (0xd0, 0x8e, 0x29), (0xde, 0x9d, 0x2f), (0xf1, 0xbc, 0x4d), (0xff, 0xdc, 0x76)]
CLEAR = (0, 0, 0, 0)

# Signs of our own, not letters: 5 x 6 strokes, and narrow ones, 3 x 6
RUNES = [r.split('/') for r in (
    '.###./.#.#./.###./..#../..##./..#..', '#...#/##.##/#.#.#/#.#.#/##.##/#...#', '#.#.#/#.#.#/#####/#...#/.###./..#..', '..#../#####/#.#.#/..#../.###./#####',
    '#####/#...#/.#.#./.#.#./..#../..#..', '..#../.#.#./#...#/#...#/.#.#./..#..', '.#..#/#.##./...../.#..#/#.##./.....', '.##../..##./...##/...##/..##./.##..',
    '..#../#.#.#/.#.#./.#.#./#.#.#/..#..', '..#../..#../.#.#./.#.#./#...#/#####', '#####/#...#/#.#.#/#.###/#..../####.', '..#../.#.#./#.#.#/.#.#./#.#.#/.#.#.')]
SETS = {'item': (0, 1, 2, 3), 'fluid': (4, 7, 6, 5), 'essentia': (8, 9, 10, 11)}
NARROW = [r.split('/') for r in ('#.#/.#./.#./#.#/.#./.#.', '.#./#.#/.#./.#./###/.#.', '#../.#./..#/.#./#../.#.', '.#./###/.#./.#./#.#/.#.')]


def pick(l, x, y, s=0):
    return l[random.Random(x * 7919 + y * 104729 + s).randrange(len(l))]


def brick(x, y, s=0):
    """Rows of brick 6 high, 12 wide."""
    row = y // 6
    if y % 6 == 5 or (x + (row % 2) * 6) % 12 == 11:
        return LINE
    c = pick(HULL, x, y, s)
    return g.shade(c, 1.16 if y % 6 == 0 else .9 if y % 6 == 4 else 1)


def gold(x, y, lit):
    """lit: 1 its bright edge, 0 its middle, -1 its shadow."""
    return GOLD[5] if lit > 0 else GOLD[0] if lit < 0 else pick([GOLD[2], GOLD[3], GOLD[3], GOLD[4]], x, y)


def image(w, h, f):
    im = Image.new('RGBA', (w, h), CLEAR)
    for y in range(h):
        for x in range(w):
            c = f(x, y)
            if c:
                im.putpixel((x, y), tuple(c[:3]) + (255,) if len(c) == 3 else c)
    return im


def save(im, name, meta=None):
    im.save(B + name + '.png', optimize=True)
    if meta:
        with open(B + name + '.png.mcmeta', 'w', newline='\n') as f:
            json.dump({'animation': meta}, f)


def tier(t, hi=False):
    if t == 6:  # Creative
        return (245, 130, 235) if hi else (120, 225, 245)
    a, b = g.TIER_METAL[t]
    c = b if hi else g.mix(a, b, .55)
    m = max(c)
    return tuple(int(v * (255 if hi else 215) / m) for v in c)


# ---- pipes ------------------------------------------------------------------------------------------------------------

def light(f):
    def px(x, y):
        a = .5 + .5 * math.cos(2 * math.pi * (x - f) / 32)
        b = .5 + .5 * math.cos(2 * math.pi * (2 * x - f) / 32 + 1.3 + y * .2)
        v = .66 + .24 * a ** 2 + .1 * b + (random.Random(x * 31 + y * 97).random() - .5) * .06
        return (int(255 * max(.5, min(1, v))),) * 3
    return image(32, 32, px)


def cage(kind):
    at = {}
    for k, x0 in zip(SETS[kind], (5, 17, 37, 49)):
        for y, row in enumerate(RUNES[k]):
            for x, c in enumerate(row):
                if c == '#':
                    for i in range(4):
                        at[x0 + x * 2 + i % 2, 6 + y * 2 + i // 2] = 1

    def px(x, y):
        if y > 23:
            return None
        if at.get((x, y)):
            return CLEAR
        if x in (0, 63):  # where two blocks meet
            return GOLD[1]
        if x in (1, 2, 61, 62):
            return gold(x, y, 1 if y < 3 else -1 if y > 20 else 0)
        if y in (0, 23):
            return LINE
        if y in (1, 2, 21, 22):
            stud = x % 8 in (3, 4)
            return gold(x, y, 1 if y in (1, 21) and not stud else 0) if y in (1, 21) or stud else GOLD[1]
        if y in (3, 20):
            return LINE
        near = any(at.get((x + i, y + j)) for i in (-1, 0, 1) for j in (-1, 0, 1))
        c = pick(DARK, x, y)
        if near:  # the cut's edge
            return g.shade(HULL[3], 1.25) if at.get((x, y - 1)) or at.get((x - 1, y)) else g.shade(DARK[0], .7)
        return g.shade(HULL[y % 4], .82) if y in (4, 19) else c
    return image(64, 64, px)


def lane():
    def px(x, y):
        if y > 11:
            return None
        if x in (0, 1, 62, 63):
            return gold(x, y, 1 if y < 2 else -1 if y > 9 else 0)
        slit = 4 <= y <= 7 and (4 <= x <= 25 or 38 <= x <= 59)
        if slit and not (x % 16 in (10, 11) and y < 6 or x % 16 in (2, 3) and y > 5 and 6 < x < 58):
            return CLEAR
        if y == 0:
            return g.shade(HULL[3], 1.35)
        if y == 11:
            return LINE
        if y in (3, 8):
            return GOLD[3] if x % 4 else GOLD[5]
        if 4 <= y <= 7:
            return GOLD[1]
        return pick(HULL if y < 3 else DARK, x, y)
    return image(64, 64, px)


def frame(x, y, n):
    """How far from the nearer edge of an n wide square, and whether that is the lit side."""
    d = min(x, y, n - 1 - x, n - 1 - y)
    return d, 1 if d in (x, y) else -1


def joint(t):
    lo, hi = tier(t), tier(t, True)

    def px(x, y):
        if x < 28 and y < 28:
            d, side = frame(x, y, 28)
            r = abs(x - 13.5) + abs(y - 13.5)
            corner = min(x, 27 - x) < 7 and min(y, 27 - y) < 7
            if r < 6:
                return CLEAR
            if r < 8:
                return gold(x, y, 1 if x + y < 27 else 0)
            if d == 0:
                return GOLD[0]
            if d in (1, 2) or corner and d < 5:
                return gold(x, y, side if d == 1 or corner and d == 4 else 0)
            if d == 3:
                return LINE
            if d in (4, 5):
                return hi if side > 0 and d == 4 else lo
            if r < 9.5:
                return LINE
            return pick(DARK, x, y)
        if 28 <= x < 56 and y < 28:
            d, side = frame(x - 28, y, 28)
            return gold(x, y, side if d == 0 else 0)
        if x < 28 and 28 <= y < 36:
            q = y - 28
            if 9 <= x <= 18:  # the tier's gem
                if x in (9, 18) or q in (0, 7):
                    return LINE
                return (255, 255, 255) if (x, q) in ((11, 2), (12, 2)) else hi if q < 3 or x < 12 else lo if q < 6 else g.shade(lo, .7)
            return gold(x, y, 1 if q == 0 else -1 if q == 7 else 0) if x % 27 else GOLD[1]
        return None
    return image(64, 64, px)


def panel(t):
    """Read from a corner inwards."""
    lo, hi = (GOLD[2], GOLD[4]) if t is None else (tier(t), tier(t, True))

    def px(x, y):
        x, y = min(x, 63 - x), min(y, 63 - y)
        d, corner = min(x, y), x < 9 and y < 9
        if corner:
            if x == 0 or y == 0:
                return GOLD[5]
            if 3 <= x <= 5 and 3 <= y <= 5:
                return hi if x + y < 8 else lo
            return LINE if x == 8 or y == 8 else gold(x, y, 0)
        if d == 0:
            return GOLD[4]
        if d < 3:
            return gold(x, y, 0) if d == 1 else GOLD[1]
        if d == 3:
            return LINE
        if d == 5 and t is not None:
            return lo if max(x, y) % 6 else hi
        return brick(x, y)
    return image(64, 64, px)


# ---- barrels ----------------------------------------------------------------------------------------------------------
N, MID = 64, 31.5


def rim(t, x, y):
    """The tier's metal round it, with gold over its corners; None inside."""
    d, side = frame(x, y, N)
    a, b = min(x, 63 - x), min(y, 63 - y)
    if a < 13 and b < 13 and d < 7 and not (a > 6 and b > 6):
        if (a - 3) ** 2 + (b - 3) ** 2 < 3:
            return GOLD[5] if a + b < 6 else GOLD[4]
        if a == 12 or b == 12 or d == 6:
            return GOLD[0]
        return gold(x, y, side if d == 0 else 0)
    if d < 4:
        if t is None:
            return gold(x, y, side if d in (0, 3) else 0)
        lo, hi = g.CREATIVE_BANDS[((x + y) // 12) % 3] if t == 7 else g.BARREL_METAL[t]
        c = hi if side > 0 else lo
        return g.shade(c, (1.08, .95, .9, .7)[d] if side > 0 else (.7, 1.1, 1.2, .8)[d])
    return LINE if d == 4 else None


def polar(x, y):
    return math.hypot(x - MID, y - MID), math.atan2(y - MID, x - MID)


def sign(rune, x, y):
    x, y = x // 2, y // 2
    return 0 <= y < 6 and 0 <= x < len(rune[0]) and rune[y][x] == '#'


def line(x, y, a, b, w):
    """Near the line from a to b."""
    dx, dy = b[0] - a[0], b[1] - a[1]
    k = max(0, min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / (dx * dx + dy * dy)))
    return math.hypot(x - a[0] - k * dx, y - a[1] - k * dy) < w


def star(x, y, r, corners, step, turn=0.0, w=.8):
    at = [(MID + r * math.sin(math.tau * i / corners + turn), MID - r * math.cos(math.tau * i / corners + turn)) for i in range(corners)]
    return any(line(x, y, at[i], at[(i + step) % corners], w) for i in range(corners))


def marks(face, x, y):
    """What glows on a barrel's face: true where it does."""
    r, a = polar(x, y)
    if face == 'side':
        return abs(r - 19) < .8 or star(x, y, 18.4, 4, 1) or abs(r - 7) < .8 or r < 3.2
    if face == 'top':
        return abs(r - 22) < .8 or star(x, y, 21.4, 8, 3, 0, .7) or abs(r - 6.5) < .8 or r < 2.6
    if face == 'controller':
        return abs(r - 23) < .8 or abs(r - 10.5) < .8 or r < 6.4 or any(sign(RUNES[k], x - i, y - j) for k, i, j in ((8, 27, 9), (5, 27, 43), (1, 9, 26), (2, 45, 26)))
    return any(sign(NARROW[k], x - i, y - j) for k, i, j in ((0, 6, 17), (1, 6, 34), (2, 52, 17), (3, 52, 34)))


def under(face, x, y, c):
    """The stone round what glows: cut in."""
    if marks(face, x, y):
        return DARK[0]
    if marks(face, x - 1, y) or marks(face, x, y - 1):
        return g.shade(c, 1.35)
    if marks(face, x + 1, y) or marks(face, x, y + 1):
        return g.shade(c, .6)
    return c


def ringed(x, y, r, a, at, w):
    """A gold ring, lit from the top left; None off it."""
    if abs(r - at) > w:
        return None
    up = math.cos(a + math.pi * .75)
    return GOLD[5] if up > .55 and r > at else GOLD[0] if up < -.55 and r > at else GOLD[1] if r < at - w + 1 else gold(x, y, 0)


def barrel(face, t):
    def px(x, y):
        c = rim(t, x, y)
        if c:
            return c
        r, a = polar(x, y)
        if face == 'front':
            d = max(abs(x - MID), abs(y - MID))
            if d < 16:  # the void behind the label
                c = g.shade((0x26, 0x19, 0x40), .7 + .55 * (1 - r / 22) + (.1 if abs(r - 13) < .7 else 0))
                q = random.Random(x * 71 + y * 13).random()
                return g.mix(c, (190, 160, 255), .6) if q > .988 else g.shade(c, .95 + .1 * q)
            if d < 19.6:
                k, side = frame(x - 12, y - 12, 40)
                return gold(x, y, side if k == 0 else -side if k == 3 else 0)
            if 52 <= y <= 57 and 13 < x < 50:  # the count's plaque
                return pick(DARK, x, y) if 52 <= y <= 56 and 14 < x < 49 else GOLD[2]
            return under(face, x, y, brick(x, y))
        at = 21.6 if face == 'side' else 24.6
        return ringed(x, y, r, a, at, 1.6) or under(face, x, y, pick(DARK, x, y) if r < at else brick(x, y))
    return image(N, N, px)


def controller(face):
    if face != 'front':
        return barrel(face, None)

    def px(x, y):
        r, a = polar(x, y)
        return rim(None, x, y) or ringed(x, y, r, a, 25.6, 1.6) or ringed(x, y, r, a, 8.4, 1.6) or under('controller', x, y, pick(DARK, x, y) if r < 25 else brick(x, y))
    return image(N, N, px)


def glow(face):
    """20 pictures: a wave of light that goes round the seal, or up the runes."""
    n = 20
    sheet = Image.new('RGBA', (N, N * n), CLEAR)
    on = [(x, y) + polar(x, y) for y in range(N) for x in range(N) if marks(face, x, y)]
    for f in range(n):
        for x, y, r, a in on:
            p = y / 64.0 if face == 'front' else a / math.tau * 2 + r * .02
            v = .78 + .22 * math.cos(math.tau * (p + f / n)) if r > 6.5 or face == 'front' else .92 + .08 * math.cos(math.tau * f / n)
            sheet.putpixel((x, y + N * f), (int(255 * v),) * 3 + (255,))
    return sheet


def tinted(im, tint, k):
    """The label's void in a colour: a fluid or essentia barrel's window."""
    im = im.copy()
    for y in range(16, 48):
        for x in range(16, 48):
            c = im.getpixel((x, y))
            im.putpixel((x, y), tuple(g.mix(c[:3], tint, k)) + (255,))
    return im


def main():
    sheet = Image.new('RGBA', (32, 32 * 32))
    for f in range(32):
        sheet.paste(light(f), (0, 32 * f))
    save(sheet, 'arcane_light', {'frametime': 2})
    save(light(0), 'arcane_light_still')
    for kind in SETS:
        save(cage(kind), 'arcane_cage_' + kind)
    save(lane(), 'arcane_cage_lane')
    for t in range(15):
        save(joint(t), 'arcane_joint_%d' % t)
        save(panel(t), 'arcane_panel_%d' % t)
    save(panel(None), 'pipe_plate')
    for t in range(15):
        for face in ('side', 'top', 'front'):
            im = barrel(face, t)
            save(im, 'barrel_arcane_%s_%d' % (face, t))
            if face == 'front' and t != 7:
                save(tinted(im, (40, 90, 190), .4), 'fluid_barrel_arcane_front_%d' % t)
                save(tinted(im, (130, 60, 200), .4), 'essentia_barrel_arcane_front_%d' % t)
    for face in ('front', 'side', 'top'):
        save(controller(face), 'barrel_controller_arcane_' + face)
    for kind in ('fluid', 'essentia'):
        save(controller('front'), kind + '_controller_arcane_front')
    for face in ('side', 'top', 'front', 'controller'):
        save(glow(face), 'barrel_arcane_light_' + face, {'frametime': 3})
    print('drawn')


if __name__ == '__main__':
    main()
