"""2.16.1: Valier Conduit textures, drawn in code after the user's own reference picture (tools/conduit-reference.webp).

Each lane is a slim dark gunmetal tube; along it runs a glowing strip: a thin dashed line along the tube's upper edge
and one bright lamp segment a block. Plates at machine faces carry one small lit icon per lane. The renderer
(client/ConduitRender) maps these textures itself, so the tube textures use only their top rows and repeat every 16 px
along a run:
- conduit_tube.png: rows 0-2: the tube's face (a faint highlight, the dark channel the glow line runs in, a dark edge). Tinted a little toward the lane's colour in code.
- conduit_glow.png (+ .mcmeta) and conduit_glow_still.png: rows 0-2: the glow (white, tinted to the lane colour in code,
  drawn at full brightness): dashes 2 on 2 off along row 1 (in the channel), the lamp at 6..9. Everything else see-through. The
  animated one rises and falls over 20 frames of 4 ticks (a 4 s pulse the texture atlas plays: one clock for all).
- conduit_<tier>.png (0..5): collars and cores: dark gunmetal with a fine tier-coloured pattern (Universal: teal).
- conduit_ring.png: light grey, tinted in code to the plate's face mode colour.
- conduit_plate.png: the plate on a machine face: dark gunmetal, a bevel, a seam.
- conduit_icon_0..3.png: the plate's lane icons: items (an ingot), fluid (a drop), gas (a cloud), essentia (a swirl),
  lit, on dark glass.
Run from the repo root: python -I tools/conduit_textures.py
"""
import json
import math
from PIL import Image

B = 'src/main/resources/assets/valiertweaks/textures/blocks/'
CLEAR = (0, 0, 0, 0)
GUN = [(0x1c, 0x20, 0x26), (0x20, 0x24, 0x2b), (0x18, 0x1c, 0x21), (0x22, 0x27, 0x2e)]
EDGE_HI, EDGE_LO, CHANNEL = (0x3a, 0x41, 0x4b), (0x0f, 0x12, 0x16), (0x0b, 0x0e, 0x11)


def clamp(v):
    return max(0, min(255, int(round(v))))


def rgba(c, a=255):
    return tuple(c[:3]) + (a,)


def gun(x, y):
    return rgba(GUN[(x * 3 + y * 5 + (x * y) % 3) % 4])


def tube():
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = gun(x, y)
            if y == 0:
                c = rgba(EDGE_HI) if x % 8 else rgba(EDGE_LO)
            elif y == 1:
                c = rgba(CHANNEL)
            elif y == 2:
                c = rgba(EDGE_LO)
            out.putpixel((x, y), c)
    out.save(B + 'conduit_tube.png')


def glow(level):
    img = Image.new('RGBA', (16, 16), CLEAR)
    for x in range(16):
        if x % 4 in (0, 1):
            img.putpixel((x, 1), (clamp(235 * level),) * 3 + (255,))
    for x in range(6, 10):  # the lamp
        for y in range(3):
            v = 255 if 7 <= x <= 8 else 205
            img.putpixel((x, y), (clamp(v * level),) * 3 + (255,))
    return img


def glow_textures():
    frames = 20
    sheet = Image.new('RGBA', (16, 16 * frames), CLEAR)
    for f in range(frames):
        level = 0.62 + 0.38 * (0.5 - 0.5 * math.cos(2 * math.pi * f / frames))
        sheet.paste(glow(level), (0, 16 * f))
    sheet.save(B + 'conduit_glow.png')
    with open(B + 'conduit_glow.png.mcmeta', 'w') as fh:
        json.dump({'animation': {'frametime': 4}}, fh)
    glow(0.95).save(B + 'conduit_glow_still.png')


def core(t):
    pipe = Image.open(B + 'item_pipe_%d.png' % t).convert('RGBA')
    tier = pipe.getpixel((6, 2))
    accent = (40, 200, 185) if t == 3 else tier[:3]
    spark = (214, 130, 255) if t > 10 else accent  # the Universal Pipes above the first
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = gun(x, y)
            if x % 4 == 0 or y % 4 == 0:
                c = rgba(EDGE_LO)
            elif (x % 4, y % 4) == (2, 2):
                c = rgba(spark if (x // 4 + y // 4) % 2 else accent)
            elif x % 4 == 1 and y % 4 == 1:
                c = rgba(EDGE_HI)
            out.putpixel((x, y), c)
    out.save(B + 'conduit_%d.png' % t)


def plate():
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = gun(x, y)
            if x in (0, 15) or y in (0, 15):
                c = rgba(EDGE_LO)
            elif x == 1 or y == 1:
                c = rgba(EDGE_HI)
            elif y == 8:
                c = rgba(EDGE_LO)
            out.putpixel((x, y), c)
    out.save(B + 'conduit_plate.png')


ICONS = {
    0: ((52, 230, 210), [  # items: an ingot
        "................", "................", "................", "................",
        "................", "......######....", ".....########...", "....##########..",
        "...##########...", "..##########....", "..#########.....", "................",
        "................", "................", "................", "................"]),
    1: ((60, 140, 255), [  # fluid: a drop
        "................", "................", ".......##.......", "......####......",
        "......####......", ".....######.....", ".....######.....", "....########....",
        "....########....", "....########....", "....########....", ".....######.....",
        "......####......", "................", "................", "................"]),
    2: ((245, 240, 190), [  # gas: a cloud
        "................", "................", "................", "................",
        "......###.......", ".....#####......", "...########.....", "..###########...",
        ".#############..", ".#############..", "..###########...", "................",
        "................", "................", "................", "................"]),
    3: ((180, 95, 255), [  # essentia: a swirl
        "................", "................", ".....######.....", "....##....##....",
        "...##......##...", "...#...##...#...", "...#..#..#..#...", "...#..#.##..#...",
        "...#..#.....#...", "...##..#####....", "....##..........", ".....#######....",
        "................", "................", "................", "................"]),
}


def icons():
    for k, (col, rows) in ICONS.items():
        out = Image.new('RGBA', (16, 16))
        for y in range(16):
            for x in range(16):
                if rows[y][x] == '#':
                    c = rgba(col)
                elif x in (0, 15) or y in (0, 15):
                    c = rgba(EDGE_HI)
                else:
                    c = rgba((0x10, 0x14, 0x19))
                out.putpixel((x, y), c)
        out.save(B + 'conduit_icon_%d.png' % k)


def ring():
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            out.putpixel((x, y), (200, 200, 200, 255) if 0 < x < 15 and 0 < y < 15 else (150, 150, 150, 255))
    out.save(B + 'conduit_ring.png')


def main():
    ring()
    tube()
    glow_textures()
    for t in [t for t in range(15) if t != 6]:
        core(t)
    plate()
    icons()


if __name__ == '__main__':
    main()
