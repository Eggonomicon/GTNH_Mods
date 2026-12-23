"""2.16.0: Valier Conduit textures, drawn in code; colours taken only from our own pipe art.

The conduit is drawn as a slim bundle (client/RenderPipe): a small core, one 2 px strand per carried kind, and a square
plate where it meets a block. The renderer samples a texture where a box lies in the block, so each texture is drawn
for the pixels its box covers:
- conduit_<tier>.png (0..5): the core, pixels 4..11: a dark rim, a lit top-left edge and the tier's colour (the item
  pipe's body: bronze, steel, blue, Universal purple with a teal eye, green, red).
- conduit_strand.png: grey, tinted per strand in code (items amber, essentia violet, fluids and gases by what flows):
  2 px strands at pixels 5-6 and 9-10, lit on one edge and shaded on the other, so they read as round.
- conduit_plate.png: the plate, pixels 3..12: a dark frame, a lit inner edge, a recessed middle.
Run from the repo root: python -I tools/conduit_textures.py
"""
from PIL import Image

B = 'src/main/resources/assets/valiertweaks/textures/blocks/'


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, f):
    return tuple(clamp(x * f) for x in c[:3]) + (255,)


def core(t):
    pipe = Image.open(B + 'item_pipe_%d.png' % t).convert('RGBA')
    body, light = pipe.getpixel((6, 2)), pipe.getpixel((0, 0))
    out = Image.new('RGBA', (16, 16), body)
    for y in range(16):
        for x in range(16):
            c = body
            if x in (4, 11) or y in (4, 11):
                c = shade(body, 0.5)
            elif x == 5 or y == 5:
                c = light
            elif x == 10 or y == 10:
                c = shade(body, 0.75)
            elif 7 <= x <= 8 and 7 <= y <= 8:
                c = shade(body, 1.12)
            out.putpixel((x, y), c)
    if t == 3:  # the Universal Pipe: a teal eye in its core
        for y in range(6, 10):
            for x in range(6, 10):
                edge = x in (6, 9) or y in (6, 9)
                out.putpixel((x, y), (40, 150, 140, 255) if edge else (120, 250, 225, 255))
    out.save(B + 'conduit_%d.png' % t)


def strand():
    def hl(v):
        return 28 if v in (5, 9) else -34 if v in (6, 10) else 0
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            v = clamp(212 + hl(x) + 0.5 * hl(y) + (6 if (x + 2 * y) % 5 == 0 else 0))
            out.putpixel((x, y), (v, v, v, 255))
    out.save(B + 'conduit_strand.png')


def plate():
    out = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            if x in (3, 12) or y in (3, 12) or x < 3 or x > 12 or y < 3 or y > 12:
                v = 62
            elif x == 4 or y == 4:
                v = 178
            elif x == 11 or y == 11:
                v = 96
            elif x in (5, 10) or y in (5, 10):
                v = 104
            else:
                v = 128
            out.putpixel((x, y), (v, v, clamp(v * 1.06), 255))
    out.save(B + 'conduit_plate.png')


def main():
    for t in range(6):
        core(t)
    strand()
    plate()


if __name__ == '__main__':
    main()
