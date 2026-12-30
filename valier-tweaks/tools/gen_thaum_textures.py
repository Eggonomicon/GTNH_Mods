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


def tube(tier):
    """An Essentia Tube tier: our own fluid pipe's tier shell, its blue stripe turned into glowing essentia
    (violet to magenta, with bright motes) and a thaumium-dark rim."""
    src = Image.open(os.path.join(ROOT, 'blocks', 'fluid_pipe_%d.png' % tier)).convert('RGBA')
    base = Image.open(os.path.join(ROOT, 'blocks', 'fluid_pipe_0.png')).convert('RGBA').load()  # the stripe's shape
    im = src.copy()
    px, sp = im.load(), src.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = sp[x, y]
            if a == 0: continue
            br, bg, bb_, _ = base[x, y]
            if bb_ > br + 40 and bb_ > bg + 10:                         # the stripe (where the Basic pipe's is)
                b = bb_
                t_ = (x + (y - 5) * 2) / 26.0
                hue = 0.76 + 0.12 * t_                                  # violet to magenta
                light = 0.42 + 0.30 * ((b - 150) / 105.0 if b > 150 else 0)
                rr, gg, bb = colorsys.hls_to_rgb(hue % 1.0, min(0.85, light), 0.9)
                px[x, y] = (int(rr * 255), int(gg * 255), int(bb * 255), 255)
            elif x in (0, 15) or y in (0, 15):                          # the rim: thaumium-dark
                px[x, y] = (int(r * 0.35 + 40), int(g * 0.25 + 20), int(b * 0.4 + 60), a)
    for (x, y) in [(3, 7), (11, 8), (7, 6), (13, 6)]:                   # motes of essentia
        if 5 <= y <= 10: px[x, y] = (255, 230, 255, 255)
    return im


if __name__ == '__main__':
    for t_ in range(15):
        tube(t_).save(os.path.join(ROOT, 'blocks', 'essentia_pipe_%d.png' % t_))
    sheet = Image.new('RGBA', (15 * 136, 128), (20, 20, 28, 255))
    for t_ in range(15): sheet.paste(tube(t_).resize((128, 128), Image.NEAREST), (t_ * 136, 0))
    sheet.save(os.path.join('docs', 'essentia-tube-preview.png'))
    out = os.path.join(ROOT, 'items', 'aspect_prism.png')
    prism().save(out)
    prism().resize((128, 128), Image.NEAREST).save(os.path.join('docs', 'aspect-prism-preview.png'))
    print('wrote', out)
