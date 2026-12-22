"""2.16.0: Valier Conduit textures (conduit_0..5), made only from our own pipe art.

Each tier keeps its pipe body (item_pipe_<tier>: bronze, steel, blue, purple for the Universal Pipe, green, red) and
carries the three lanes' bands across it: the item pipe's dark band (rows 3-4), the fluid pipe's blue band (rows 6-9)
and the Essentia Tube's pink band (rows 11-12). A darker seam frames each band, as the barrels' hoops frame their staves.
Run from the repo root: python -I tools/conduit_textures.py
"""
import sys
from PIL import Image

B = 'src/main/resources/assets/valiertweaks/textures/blocks/'


def band_rows(base, other):
    rows = [y for y in range(16) if any(base.getpixel((x, y)) != other.getpixel((x, y)) for x in range(16))]
    return rows


def main():
    for t in range(6):
        item = Image.open(B + 'item_pipe_%d.png' % t).convert('RGBA')
        fluid = Image.open(B + 'fluid_pipe_%d.png' % t).convert('RGBA')
        ess = Image.open(B + 'essentia_pipe_%d.png' % t).convert('RGBA')
        out = item.copy()
        dark = item.getpixel((1, 7))
        cols = [x for x in range(16) if item.getpixel((x, 7)) == dark]  # where the item pipe's band is
        for x in range(16):  # plain body where the item band was
            out.putpixel((x, 7), item.getpixel((x, 6)))
            out.putpixel((x, 8), item.getpixel((x, 9)))
        pink = [ess.getpixel((3, 7)), ess.getpixel((3, 8))]
        for x in cols:
            out.putpixel((x, 3), item.getpixel((x, 7)))  # items: the dark band, rows 3-4
            out.putpixel((x, 4), item.getpixel((x, 8)))
            for y in (6, 7, 8, 9):  # fluids: the fluid pipe's blue band, rows 6-9
                out.putpixel((x, y), fluid.getpixel((x, y)))
            for dy, sy in ((11, 0), (12, 1)):  # essentia: the tube's pink band, rows 11-12
                out.putpixel((x, dy), pink[sy])
        out.save(B + 'conduit_%d.png' % t)
        print('conduit_%d.png' % t)


if __name__ == '__main__':
    sys.exit(main())
