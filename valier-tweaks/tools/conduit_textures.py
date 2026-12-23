"""2.16.0: Valier Conduit textures, drawn in code; colours taken only from our own art (the Machine hull barrel skin).

The conduit (client/RenderPipe) is a machine-hull casing with a window down its middle, through which a strip shows
the colour of what it carries, and glowing runes on its sides. The renderer samples a texture where a box lies in the
block (casing 4..11 across, the window 7..8), and turns the casing like a log, so the textures run along v:
- conduit_casing.png: hull plating (the Machine hull skin's grey-blue, its seam and rivet colours), a lit and a dark
  edge, panel seams every 8 px; the window (7..8) is cut out (see-through).
- conduit_<tier>.png (0..5): the core, pixels 3..12: hull plating framed, with a ring in the tier's colour (the item
  pipe's body: bronze, steel, blue, Universal purple with a teal eye, green, red).
- conduit_strand.png: grey, tinted in code: the strip behind the window, and the mode rings.
- conduit_plate.png: the hull plate where it meets a block, pixels 3..12.
- conduit_runes.png (+ .mcmeta): runes on the casing's two side bands, everything else see-through; 20 frames, 4 ticks
  each, the glow rising and falling (a 4 s pulse the texture atlas plays: nothing per conduit).
  conduit_runes_still.png: the same runes, steady (conduitRunePulse = false).
Run from the repo root: python -I tools/conduit_textures.py
"""
import json
import math
from PIL import Image

B = 'src/main/resources/assets/valiertweaks/textures/blocks/'
HULL = Image.open(B + 'barrel_hull_side_0.png').convert('RGBA')
LIGHT, RIVET, SEAM_LO, SEAM_HI, DARK = (0x8e, 0x95, 0xa1), (0x9c, 0xa3, 0xb1), (0x2a, 0x2d, 0x33), (0x81, 0x87, 0x92), (0x2e, 0x32, 0x38)
CLEAR = (0, 0, 0, 0)


def clamp(v):
    return max(0, min(255, int(round(v))))


def rgba(c):
    return tuple(c[:3]) + (255,)


def shade(c, f):
    return tuple(clamp(x * f) for x in c[:3]) + (255,)


def body(x, y):
    """Hull plating: the Machine hull skin's noisy grey-blue (its plain panel pixels)."""
    return rgba(HULL.getpixel((1 + (x * 5 + y * 3) % 6, 9 + (x + y * 2) % 3)))


def casing():
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = body(x, y)
            if x in (7, 8):
                c = CLEAR  # the window
            elif x in (4, 9):
                c = rgba(LIGHT)
            elif x in (6, 11):
                c = rgba(DARK)
            elif y % 8 == 0:
                c = rgba(SEAM_HI)
            elif y % 8 == 7:
                c = rgba(SEAM_LO)
            elif (x, y % 8) in ((5, 3), (10, 3)):
                c = rgba(RIVET)
            out.putpixel((x, y), c)
    out.save(B + 'conduit_casing.png')


def core(t):
    pipe = Image.open(B + 'item_pipe_%d.png' % t).convert('RGBA')
    tier, tier_light = pipe.getpixel((6, 2)), pipe.getpixel((0, 0))
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = body(x, y)
            if x in (3, 12) or y in (3, 12):
                c = rgba(DARK)
            elif x == 4 or y == 4:
                c = rgba(LIGHT)
            elif x == 11 or y == 11:
                c = rgba(SEAM_LO)
            elif x in (5, 10) or y in (5, 10):
                c = rgba(tier) if (x + y) % 2 else rgba(tier_light)
            elif (x, y) in ((6, 6), (9, 6), (6, 9), (9, 9)):
                c = rgba(RIVET)
            out.putpixel((x, y), c)
    if t == 3:  # the Universal Pipe: a teal eye in its core
        for y in range(7, 9):
            for x in range(7, 9):
                out.putpixel((x, y), (120, 250, 225, 255))
        for (x, y) in ((7, 6), (8, 6), (7, 9), (8, 9), (6, 7), (6, 8), (9, 7), (9, 8)):
            out.putpixel((x, y), (40, 150, 140, 255))
    out.save(B + 'conduit_%d.png' % t)


def strand():
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            v = clamp(226 + (8 if (x + 2 * y) % 5 == 0 else 0) - (10 if (x * 3 + y) % 7 == 0 else 0))
            out.putpixel((x, y), (v, v, v, 255))
    out.save(B + 'conduit_strand.png')


def plate():
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = body(x, y)
            if x <= 3 or x >= 12 or y <= 3 or y >= 12:
                c = rgba(DARK) if x in (3, 12) or y in (3, 12) else body(x, y)
            elif x == 4 or y == 4:
                c = rgba(LIGHT)
            elif x == 11 or y == 11:
                c = rgba(SEAM_LO)
            elif (x, y) in ((5, 5), (10, 5), (5, 10), (10, 10)):
                c = rgba(RIVET)
            elif 7 <= x <= 8 and 7 <= y <= 8:
                c = rgba(SEAM_LO)
            out.putpixel((x, y), c)
    out.save(B + 'conduit_plate.png')


# Runes: our own glyphs, 2 px wide and 4 tall, on the bands either side of the window (columns 5-6 and 9-10).
GLYPHS = [
    ["10", "11", "01", "10"],
    ["11", "10", "11", "01"],
    ["01", "11", "10", "11"],
    ["11", "01", "01", "11"],
]
PLACES = [(5, 2, 0), (9, 10, 2)]  # (column, first row, glyph): one rune each side of the window, staggered
GLOW = (110, 250, 228)


def runes(level):
    img = Image.new('RGBA', (16, 16), CLEAR)
    for (cx, ry, g) in PLACES:
        for dy, row in enumerate(GLYPHS[g]):
            for dx, bit in enumerate(row):
                if bit == '1':
                    y = (ry + dy) % 16
                    img.putpixel((cx + dx, y), tuple(clamp(c * level) for c in GLOW) + (255,))
    return img


def rune_textures():
    frames = 20
    sheet = Image.new('RGBA', (16, 16 * frames), CLEAR)
    for f in range(frames):
        level = 0.3 + 0.7 * (0.5 - 0.5 * math.cos(2 * math.pi * f / frames))
        sheet.paste(runes(level), (0, 16 * f))
    sheet.save(B + 'conduit_runes.png')
    with open(B + 'conduit_runes.png.mcmeta', 'w') as fh:
        json.dump({'animation': {'frametime': 4}}, fh)
    runes(0.9).save(B + 'conduit_runes_still.png')


def main():
    casing()
    for t in range(6):
        core(t)
    strand()
    plate()
    rune_textures()


if __name__ == '__main__':
    main()
