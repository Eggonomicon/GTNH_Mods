"""2.26.0: the sheet of light client.HallFx draws the halls' effects from: 4 x 8 cells of 64, white on black (it is added to
what lies behind it, in the effect's colour). Our own drawing. Run from the repository's folder: python -I tools/hall_fx.py
Row 0: soft glow, star, beam (across), streak. Row 1: rune ring, thin ring, shockwave, flame. Rows 2 and 3: eight runes.
Row 4 (2.27.0): petal, leaf, bubble, moon. Row 5: a wisp of steam.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

C, BIG = 64, 4
sheet = Image.new('L', (C * 4, C * 8), 0)


def put(i, im):
    sheet.paste(im, (i % 4 * C, i // 4 * C))


def field(f):
    im = Image.new('L', (C, C))
    im.putdata([max(0, min(255, int(255 * f((x + .5) / C * 2 - 1, (y + .5) / C * 2 - 1)))) for y in range(C) for x in range(C)])
    return im


def drawn(f, blur=1.2):
    """Drawn large, made small, with a glow about its lines."""
    im = Image.new('L', (C * BIG, C * BIG), 0)
    f(ImageDraw.Draw(im), C * BIG)
    halo = im.filter(ImageFilter.GaussianBlur(BIG * blur * 2.2)).point(lambda v: int(v * .8))
    return Image.composite(im, halo, im).resize((C, C), Image.LANCZOS)


def edge(r):
    return max(0, 1 - r) ** 1.0


put(0, field(lambda x, y: edge(math.hypot(x, y)) ** 2.2))
put(1, field(lambda x, y: edge(math.hypot(x, y)) * (edge(math.hypot(x, y)) ** 3 * 1.6 + .03 / (abs(x) + .03) * edge(abs(y)) * .8 + .03 / (abs(y) + .03) * edge(abs(x)) * .8)))
put(2, field(lambda x, y: edge(abs(x)) ** 3 * .75 + edge(abs(x) * 3.2) ** 1.2 * .5))
put(3, field(lambda x, y: edge(abs(x)) ** 2 * ((1 - y) / 2) ** 1.6))


def runes(d, s):
    c = s / 2
    for r, w in ((.96, .018), (.70, .018), (.655, .010)):
        d.ellipse([c - c * r, c - c * r, c + c * r, c + c * r], outline=255, width=int(s * w))
    for k in range(12):
        a = k * math.pi / 6
        glyph(d, k % 8, c + c * .83 * math.cos(a), c + c * .83 * math.sin(a), s * .043, a + math.pi / 2, int(s * .012))
    for q in range(2): # a star of two triangles in the middle
        p = [(c + c * .65 * math.cos(q * math.pi / 3 + k * 2 * math.pi / 3), c + c * .65 * math.sin(q * math.pi / 3 + k * 2 * math.pi / 3)) for k in range(3)]
        d.line(p + p[:1], fill=170, width=int(s * .010))


GLYPHS = (((0, -1, 0, 1), (0, -1, .7, -.3), (0, 0, .7, .6)), ((-.6, -1, -.6, 1), (-.6, -1, .6, 0), (.6, 0, -.6, 1)), ((0, -1, 0, 1), (-.7, -.4, .7, .4)),
          ((-.6, 1, 0, -1), (0, -1, .6, 1), (-.3, .1, .3, .1)), ((-.6, -1, .6, 1), (.6, -1, -.6, 1), (-.6, -1, -.6, 1)), ((0, -1, .7, 0), (.7, 0, 0, 1), (0, 1, -.7, 0), (-.7, 0, 0, -1)),
          ((0, -1, 0, 1), (0, -1, -.6, -.3), (0, -1, .6, -.3), (-.6, .7, .6, .7)), ((-.6, -1, -.6, .2), (-.6, .2, .6, -.4), (.6, -.4, .6, 1)))


def glyph(d, n, x, y, s, a, w):
    ca, sa = math.cos(a), math.sin(a)
    for x0, y0, x1, y1 in GLYPHS[n]:
        d.line([x + s * (x0 * ca - y0 * sa), y + s * (x0 * sa + y0 * ca), x + s * (x1 * ca - y1 * sa), y + s * (x1 * sa + y1 * ca)], fill=255, width=w)


put(4, drawn(runes, .7))
put(5, drawn(lambda d, s: d.ellipse([s * .04, s * .04, s * .96, s * .96], outline=255, width=int(s * .02)), 1))
put(6, field(lambda x, y: edge(abs(math.hypot(x, y) - .82) * 6) ** 1.5 + .35 * edge(math.hypot(x, y)) ** .5 * (math.hypot(x, y) ** 3)))
put(7, field(lambda x, y: edge(math.hypot(x * (1.15 + .9 * -min(0, y)), (y - .35) * (.75 if y < .35 else 1.6))) ** 1.4 * (1 + .25 * math.sin(9 * x + 5 * y))))
for n in range(8):
    put(8 + n, drawn(lambda d, s, n=n: glyph(d, n, s / 2, s / 2, s * .36, 0, int(s * .07)), 1.6))


def petal(x, y):
    w = .52 * math.sin(math.pi * min(1, max(0, (y + .9) / 1.8)) ** 1.5) + .001 # wide at the top, a notch in it
    if y > .72: w -= max(0, .16 - abs(x)) * 0
    d = abs(x) / w
    return 0 if abs(y) > .9 or d > 1 or (y > .62 and abs(x) < (y - .62) * .7) else (.55 + .45 * d ** 2) * min(1, (1 - d) * 5) * (.7 + .3 * math.cos(5 * x))


def leaf(x, y):
    w = .42 * math.sin(math.pi * min(1, max(0, (y + .92) / 1.84))) + .001
    d = abs(x) / w
    if abs(y) > .92 or d > 1: return 0
    vein = .45 if abs(x) < .035 or abs((y * 5 + abs(x) * 6) % 1 - .5) < .1 else 0
    return min(1, (1 - d) * 4) * (.5 + vein)


def bubble(x, y):
    r = math.hypot(x, y)
    return 0 if r > .92 else .16 + .84 * max(0, 1 - abs(r - .82) * 9) + 1.1 * max(0, 1 - math.hypot(x + .34, y - .36) * 6) + .4 * max(0, 1 - math.hypot(x - .4, y + .42) * 7)


SEAS = ((-.28, .3, .34), (.22, .38, .24), (.42, .02, .2), (-.42, -.18, .24), (.05, -.05, .16), (-.1, -.56, .15), (.4, -.42, .12))


def moon(x, y):
    r = math.hypot(x, y)
    if r > .96: return 0
    dark = max(max(0, 1 - math.hypot(x - a, y - b) / s) ** .6 for a, b, s in SEAS)
    pits = max(max(0, 1 - abs(math.hypot(x - a, y - b) - s) * 22) for a, b, s in ((.1, -.72, .1), (-.62, .42, .08), (.66, .3, .09), (-.22, -.3, .07), (.2, .12, .06)))
    return min(1, (.96 - r) * 22) * (.92 - .42 * dark + .12 * pits - .12 * r * r)


def wisp(x, y):
    q = x + .28 * math.sin(3.1 * y + .6)
    return edge(math.hypot(q * 1.9, y)) ** 1.5 * (.75 + .25 * math.sin(7 * q + 4 * y))


def vitae(x, y): # 2.30.0: the face of the blood in the chalice, turning in on itself
    r, a = math.hypot(x, y), math.atan2(y, x)
    if r > .97: return 0
    s = math.sin(3 * a + 7 * r) * .5 + .5
    return min(1, (.97 - r) * 14) * (.34 + .34 * s * (1 - r * .5) + .5 * max(0, 1 - abs(r - .9) * 14) + .3 * max(0, 1 - r * 3.4))


def drop(x, y):
    r = math.hypot(x, max(0, y - .3) if y > .3 else 0) if y > .3 else abs(x)
    w = .52 if y > .3 else .52 * max(0, (y + .92) / 1.22) ** 1.5
    d = r / max(.001, w)
    return 0 if d > 1 or y < -.92 else min(1, (1 - d) * 3) * .75 + .6 * max(0, 1 - math.hypot(x + .18, y - .2) * 6)


def page(x, y): # a leaf of writing
    if abs(x) > .66 or abs(y) > .9: return 0
    line = (y + .74) % .22
    ink = -.74 < y < .74 and line < .09 and abs(x) < .5 - .22 * (int((y + .74) / .22) % 3 == 2) and (int((x + 1) * 13) * 7 + int((y + 1) * 5) * 3) % 5
    return .95 if ink else .26 + .4 * max(0, 1 - (.66 - abs(x)) * 16) + .4 * max(0, 1 - (.9 - abs(y)) * 16)


def heart(x, y): # a drop seen from above as it lands: a crown of drops
    r, a = math.hypot(x, y), math.atan2(y, x)
    return edge(abs(r - .62) * 5) * (.55 + .45 * math.cos(a * 9)) + .5 * edge(r * 3) + .8 * max(0, 1 - math.hypot((r - .86) * 9, math.sin(a * 4.5) * 3.2))


for n, f in enumerate((petal, leaf, bubble, moon, wisp, vitae, drop, page, heart)):
    put(16 + n, field(f))
Path('src/main/resources/assets/valiertweaks/textures/entity').mkdir(exist_ok=True)
Image.merge('RGBA', (Image.new('L', sheet.size, 255),) * 3 + (sheet,)).save('src/main/resources/assets/valiertweaks/textures/entity/hall_fx.png', optimize=True)
sheet.resize((768, 1536)).save('build/hall_fx_look.png')
