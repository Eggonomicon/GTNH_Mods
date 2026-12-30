"""2.14.0: fluid and essentia barrels' fronts, recoloured from the item barrels' own fronts (every skin and tier).

    python tools/tank_barrel_fronts.py

The label panel's inside becomes a tinted glass window (blue for fluid, violet for essentia) with a small glint in its
top left corner; the rim, bands and tier metal stay as they are, so the tier and skin still show. No image comes in
from outside: the inputs are barrel_<skin>front_<tier>.png, drawn by gen_textures.py and codex_skins.py.
"""
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BLOCKS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures', 'blocks')
SKINS = ['', 'dark_', 'hull_', 'gilded_', 'scifi_']
TINTS = {'fluid': (70, 130, 220), 'essentia': (160, 90, 220)}
# The panel's inside on each face size: (x0, y0, x1, y1), inclusive.
WINDOW = {16: (4, 4, 11, 11), 32: (7, 5, 25, 21)}


def window(im, tint):
    im = im.convert('RGBA')
    px = im.load()
    x0, y0, x1, y1 = WINDOW[im.size[0]]
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            r, g, b, a = px[x, y]
            lum = (0.3 * r + 0.59 * g + 0.11 * b) / 255.0
            k = 0.35 + lum * 0.9  # keep the panel's grain, as glass over it
            c = [min(255, int(t * k)) for t in tint]
            glint = (x - x0) + (y - y0)
            if glint in (1, 2) and (x - x0) < 3 and (y - y0) < 3:
                c = [min(255, int(v * 0.4 + 255 * 0.6)) for v in c]
            px[x, y] = (c[0], c[1], c[2], a)
    return im


def main():
    n = 0
    for kind, tint in TINTS.items():
        for skin in SKINS:
            for tier in [t for t in range(15) if t != 7]:
                src = os.path.join(BLOCKS, 'barrel_%sfront_%d.png' % (skin, tier))
                out = os.path.join(BLOCKS, '%s_barrel_%sfront_%d.png' % (kind, skin, tier))
                window(Image.open(src), tint).save(out)
                n += 1
    print('wrote', n, 'fronts')


if __name__ == '__main__':
    main()
