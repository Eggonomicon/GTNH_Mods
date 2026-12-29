"""2.19.0: the steam machines' textures, drawn here with tools/boiler_textures.py's brushes (no image comes from outside).

    python tools/steam_textures.py [preview.png]

Blocks (32 x 32): a front for each machine and the Runic Brass Core. Model: each machine's rune, and a swirl.
"""
import math
import sys

from PIL import Image, ImageDraw

import boiler_textures as b


def line(d, n, pts, w=.08):
    d.line([(x * n, y * n) for x, y in pts], fill=255, width=max(2, int(n * w)), joint='curve')


def dot(d, n, x, y, r, fill=255):
    d.ellipse([(x - r) * n, (y - r) * n, (x + r) * n, (y + r) * n], fill=fill)


def squasher(d, n):
    line(d, n, [(.5, .08), (.5, .46)], .1)
    d.polygon([(.32 * n, .36 * n), (.68 * n, .36 * n), (.5 * n, .58 * n)], fill=255)
    line(d, n, [(.14, .56), (.24, .72), (.5, .78), (.76, .72), (.86, .56)])
    line(d, n, [(.2, .9), (.8, .9)])


def macerator(d, n):
    for k in range(8):
        a = math.pi / 4 * k
        c, s = math.cos(a), math.sin(a)
        p = [(.5 + c * .27 - s * .09, .5 + s * .27 + c * .09), (.5 + c * .46 + s * .02, .5 + s * .46 - c * .02), (.5 + c * .27 + s * .11, .5 + s * .27 - c * .11)]
        d.polygon([(x * n, y * n) for x, y in p], fill=255)
    dot(d, n, .5, .5, .31)
    dot(d, n, .5, .5, .2, 0)
    dot(d, n, .5, .5, .09)


def washer(d, n):
    d.polygon([(x * n, y * n) for x, y in [(.5, .06), (.64, .3), (.7, .44), (.3, .44), (.36, .3)]], fill=255)
    dot(d, n, .5, .44, .2)
    dot(d, n, .5, .44, .09, 0)
    for y in (.76, .91):
        line(d, n, [(.12 + .076 * i, y + .04 * math.sin(i * math.pi / 2.5)) for i in range(11)], .06)


def separator(d, n):
    line(d, n, [(.5 + (.04 + .4 * t / 60) * math.cos(t * .2), .5 + (.04 + .4 * t / 60) * math.sin(t * .2)) for t in range(61)], .075)


def hammer(d, n):
    line(d, n, [(.28, .88), (.62, .4)], .11)
    d.polygon([(x * n, y * n) for x, y in [(.36, .24), (.54, .08), (.9, .4), (.74, .58)]], fill=255)


def fuser(d, n):
    for x, y in ((.5, .16), (.31, .4), (.69, .4)):
        d.polygon([(p * n, q * n) for p, q in [(x - .11, y), (x + .11, y), (x + .17, y + .17), (x - .17, y + .17)]], fill=255)
    line(d, n, [(.14, .7), (.26, .88), (.74, .88), (.86, .7)])


def mixer(d, n):
    d.ellipse([.1 * n, .1 * n, .9 * n, .9 * n], outline=255, width=int(.08 * n))
    for k in range(3):
        a = 2 * math.pi / 3 * k
        line(d, n, [(.5 + r * .3 * math.cos(a + r * 1.7), .5 + r * .3 * math.sin(a + r * 1.7)) for r in [i / 8 for i in range(9)]], .09)


def swirl(d, n):
    for k in range(3):
        a = 2 * math.pi / 3 * k
        for t in range(60):
            r, w = .04 + .42 * t / 60, .05 * (1 - t / 75)
            dot(d, n, .5 + r * math.cos(a + t * .055), .5 + r * math.sin(a + t * .055), w)


RUNES = [('runic_squasher', squasher), ('arcane_macerator', macerator), ('alchemical_washer', washer), ('arcane_separator', separator),
         ('runic_hammer', hammer), ('alloy_fuser', fuser), ('arcane_furnace', b.flame_rune), ('arcane_mixer', mixer)]
BLUE = [(8, 40, 100), (24, 96, 190), (60, 160, 255), (150, 214, 255), (232, 248, 255)]
AMBER = [(96, 34, 8), (190, 84, 16), (255, 150, 40), (255, 208, 110), (255, 246, 210)]


def main():
    for i, (name, draw) in enumerate(RUNES):
        cols = BLUE if name == 'alchemical_washer' else AMBER if name in ('alloy_fuser', 'arcane_furnace') else b.VIOLET
        im = b.bricks(20 + i)
        for x0, y0 in ((0, 0), (26, 0), (0, 26), (26, 26)):  # brass corners
            b.frame(im, x0, y0, x0 + 5, y0 + 5, 3)
        b.dark(im, 5, 5, 26, 26)
        b.frame(im, 4, 4, 27, 27, 3)
        b.paste(im, b.glow_draw(16, draw, cols), 8, 8)
        b.save(im, 'blocks/%s_front' % name)
        b.save(b.glow_draw(32, draw, cols), 'models/rune_%s' % name)
    core = b.staves(31)
    b.band(core, 0, 4)
    b.band(core, 28, 4, 8)
    core.alpha_composite(b.brass(12, 32, 12, vertical=True), (10, 0))
    b.dark(core, 13, 8, 18, 23)
    g = b.glow_draw(16, b.rune_a)
    core.alpha_composite(g.crop((3, 0, 13, 16)), (11, 8))
    b.save(core, 'blocks/arcane_core')
    top = b.frame(b.staves(32), 0, 0, 31, 31, 3)
    ImageDraw.Draw(top).ellipse([7, 7, 24, 24], fill=b.BRASS[2] + (255,), outline=b.BRASS[4] + (255,))
    ImageDraw.Draw(top).ellipse([11, 11, 20, 20], fill=(18, 12, 28, 255), outline=b.BRASS[1] + (255,))
    b.save(top, 'blocks/arcane_core_top')
    b.save(b.glow_draw(64, swirl, blur=1.4), 'models/boiler_swirl')
    if len(sys.argv) > 1:
        sheet = Image.new('RGBA', (6 * 132, (len(b.made) + 5) // 6 * 132), (70, 90, 70, 255))
        for i, im in enumerate(b.made.values()):
            sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (i % 6 * 132 + 2, i // 6 * 132 + 2))
        sheet.save(sys.argv[1])
    print('wrote', len(b.made))


if __name__ == '__main__':
    main()
