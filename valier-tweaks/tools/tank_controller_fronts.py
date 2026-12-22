"""2.15.0: the fluid and essentia controllers' fronts, recoloured from the barrel controller's own fronts (every skin).

    python tools/tank_controller_fronts.py

16px skins: the four little barrel windows become tinted glass (blue for fluid, violet for essentia) with a glint, and
the red core takes the tint. The sci-fi skin (32px): its cyan screen and circuit lines take the tint. Sides and tops are
the barrel controller's own. No image comes in from outside: the inputs are barrel_controller_<skin>front.png.
"""
import colorsys
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BLOCKS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures', 'blocks')
SKINS = ['', 'dark_', 'hull_', 'gilded_', 'scifi_']
TINTS = {'fluid': (70, 130, 220), 'essentia': (160, 90, 220)}
# The four windows on a 16px front (x0, y0, x1, y1 inclusive) and the 2x2 core.
WINDOWS = [(3, 3, 6, 5), (10, 3, 13, 5), (3, 10, 6, 12), (10, 10, 13, 12)]
CORE = (7, 7, 8, 8)


def glass(px, box, tint):
    x0, y0, x1, y1 = box
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            r, g, b, a = px[x, y]
            lum = (0.3 * r + 0.59 * g + 0.11 * b) / 255.0
            k = 0.45 + lum * 0.8
            c = [min(255, int(t * k)) for t in tint]
            if (x - x0, y - y0) in ((0, 0), (1, 0), (0, 1)):
                c = [min(255, int(v * 0.4 + 255 * 0.6)) for v in c] if (x - x0, y - y0) == (0, 0) else \
                    [min(255, int(v * 0.7 + 255 * 0.3)) for v in c]
            px[x, y] = (c[0], c[1], c[2], a)


def hue_to(px, size, tint):
    th, ts, tv = colorsys.rgb_to_hsv(*[t / 255.0 for t in tint])
    for y in range(size):
        for x in range(size):
            r, g, b, a = px[x, y]
            if not (g > r + 25 and b > r + 25) and not (r > 180 and g < 90):
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            nr, ng, nb = colorsys.hsv_to_rgb(th, max(s, ts * 0.8), v)
            px[x, y] = (int(nr * 255), int(ng * 255), int(nb * 255), a)


def main():
    n = 0
    for kind, tint in TINTS.items():
        for skin in SKINS:
            im = Image.open(os.path.join(BLOCKS, 'barrel_controller_%sfront.png' % skin)).convert('RGBA')
            px = im.load()
            if im.size[0] == 16:
                for w in WINDOWS:
                    glass(px, w, tint)
                x0, y0, x1, y1 = CORE
                for y in range(y0, y1 + 1):
                    for x in range(x0, x1 + 1):
                        hi = (x, y) == (x0, y0)
                        c = [min(255, int(t * (1.35 if hi else 0.95) + (60 if hi else 0))) for t in tint]
                        px[x, y] = (c[0], c[1], c[2], 255)
            else:
                hue_to(px, im.size[0], tint)
            im.save(os.path.join(BLOCKS, '%s_controller_%sfront.png' % (kind, skin)))
            n += 1
    print('wrote', n, 'fronts')


if __name__ == '__main__':
    main()
