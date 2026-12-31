"""2.26.0: the sheet of light client.HallFx draws the halls' effects from: 4 x 4 cells of 64, white on black (it is added to
what lies behind it, in the effect's colour). Our own drawing. Run from the repository's folder: python -I tools/hall_fx.py
Row 0: soft glow, star, beam (across), streak. Row 1: rune ring, thin ring, shockwave, flame. Rows 2 and 3: eight runes.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

C, BIG = 64, 4
sheet = Image.new('L', (C * 4, C * 4), 0)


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
Path('src/main/resources/assets/valiertweaks/textures/entity').mkdir(exist_ok=True)
Image.merge('RGBA', (Image.new('L', sheet.size, 255),) * 3 + (sheet,)).save('src/main/resources/assets/valiertweaks/textures/entity/hall_fx.png', optimize=True)
sheet.resize((768, 768)).save('build/hall_fx_look.png')
