"""Original 2.8.0 Thaumcraft-side textures (Aspect Prism, Essentia Tubes), drawn here pixel by pixel.
python -I tools/gen_thaum_textures.py  (from the repo root)"""
import colorsys, os
from PIL import Image

ROOT = os.path.join('src', 'main', 'resources', 'assets', 'valiertweaks', 'textures')


def prism():
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = im.load()
    # a cut gem: rows give the half-width of the outline, widest at row 6
    half = [0, 1, 2, 3, 4, 5, 6, 6, 5, 4, 4, 3, 3, 2, 1, 0]
    for y in range(1, 15):
        h = half[y]
        for x in range(8 - h - 1, 8 + h + 1):
            if x < 0 or x > 15: continue
            edge = x == 8 - h - 1 or x == 8 + h
            if edge:
                px[x, y] = (34, 18, 52, 255)
                continue
            hue = ((x + y * 0.6) / 18.0) % 1.0           # diagonal rainbow bands, one per aspect family
            light = 0.62 if y < 7 else 0.48             # the upper facets catch the light
            if (x - 8) * (y - 6) > 0: light -= 0.08     # opposite facets a shade darker
            r, g, b = colorsys.hls_to_rgb(hue, light, 0.85)
            px[x, y] = (int(r * 255), int(g * 255), int(b * 255), 255)
    for y in range(2, 14):                               # the top outline
        pass
    for x in range(8 - 1, 8 + 1): px[x, 1] = (34, 18, 52, 255)
    for (x, y) in [(6, 3), (7, 3), (5, 4), (9, 2)]:      # highlights
        px[x, y] = (255, 255, 255, 230)
    px[8, 7] = (255, 250, 220, 255)                      # the bright core
    px[7, 7] = (255, 236, 180, 255)
    return im


if __name__ == '__main__':
    out = os.path.join(ROOT, 'items', 'aspect_prism.png')
    prism().save(out)
    prism().resize((128, 128), Image.NEAREST).save(os.path.join('docs', 'aspect-prism-preview.png'))
    print('wrote', out)
