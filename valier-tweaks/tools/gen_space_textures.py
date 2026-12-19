"""Original art for the space infusions (Valier Tweaks 2.7.0), drawn here from shapes (no sources).

python -I tools/gen_space_textures.py   (from the valier-tweaks folder; needs Pillow)

Writes textures/research/{voidLungs,thermalHide,starSkin}.png (32x32, Thaumonomicon icons) and
textures/gui/space_infusions.png (144x16: the Vat menu's icons, in ID order: Void Lungs I-III, Thermal Hide I-III,
an empty cell, Star Skin II-III), and docs/space-infusions-preview.png.
"""
import math, os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures')


def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def disc(size, inner, outer):
    """A soft round backdrop, darker at the edge."""
    im = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c) / (size / 2)
            if d <= 0.98:
                col = lerp(inner, outer, min(1, d))
                im.putpixel((x, y), col + (255,))
            elif d <= 1.0:
                im.putpixel((x, y), (20, 16, 28, 255))
    return im


def void_lungs(size):
    im = disc(size, (58, 40, 92), (18, 12, 34))
    d = ImageDraw.Draw(im)
    s = size / 32
    # windpipe and two lungs
    d.line([(16 * s, 5 * s), (16 * s, 13 * s)], fill=(196, 180, 236), width=max(1, int(2 * s)))
    for side in (-1, 1):
        cx = 16 + side * 6.5
        d.ellipse([(cx - 5) * s, 11 * s, (cx + 5) * s, 26 * s], fill=(120, 92, 196), outline=(206, 190, 250))
        d.line([(16 * s, 13 * s), ((16 + side * 5) * s, 17 * s)], fill=(206, 190, 250), width=max(1, int(s)))
    # stars inside: the void
    for x, y in ((10, 17), (12, 22), (21, 16), (23, 21), (9, 20), (20, 23)):
        im.putpixel((int(x * s), int(y * s)), (255, 255, 255, 255))
    return im


def thermal_hide(size):
    im = disc(size, (70, 54, 48), (24, 18, 20))
    d = ImageDraw.Draw(im)
    s = size / 32
    # scales, warm on the left, cold on the right
    for row in range(5):
        for col in range(5):
            x = 5 + col * 5.5 + (2.7 if row % 2 else 0)
            y = 6 + row * 4.4
            if math.hypot(x - 16, y - 16) > 12.5: continue
            t = (x - 5) / 24
            fill = lerp((240, 120, 40), (90, 190, 250), t)
            d.ellipse([(x - 2.6) * s, (y - 2.2) * s, (x + 2.6) * s, (y + 2.6) * s], fill=fill + (255,), outline=(30, 20, 20, 255))
    return im


def star_skin(size):
    im = disc(size, (40, 52, 74), (10, 14, 26))
    d = ImageDraw.Draw(im)
    s = size / 32
    # an eight-point star over a lead-grey plate
    d.rectangle([9 * s, 9 * s, 23 * s, 23 * s], fill=(92, 98, 116, 255), outline=(150, 156, 176, 255))
    pts = []
    for i in range(16):
        r = (11 if i % 2 == 0 else 4.2) * s
        a = math.pi * i / 8 - math.pi / 2
        pts.append((16 * s + r * math.cos(a), 16 * s + r * math.sin(a)))
    d.polygon(pts, fill=(255, 226, 120, 255), outline=(255, 250, 220, 255))
    d.ellipse([13.5 * s, 13.5 * s, 18.5 * s, 18.5 * s], fill=(255, 255, 240, 255))
    return im


def pips(im, tier):
    """Tier marks: one to three small bright dots along the bottom."""
    for i in range(tier):
        x = im.width // 2 - (tier - 1) * 2 + i * 4
        for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
            im.putpixel((x + dx - 1, im.height - 3 + dy), (255, 255, 255, 255))
    return im


def main():
    big = {'voidLungs': void_lungs, 'thermalHide': thermal_hide, 'starSkin': star_skin}
    os.makedirs(os.path.join(ASSETS, 'research'), exist_ok=True)
    os.makedirs(os.path.join(ASSETS, 'gui'), exist_ok=True)
    for k, f in big.items(): f(32).save(os.path.join(ASSETS, 'research', k + '.png'))
    strip = Image.new('RGBA', (144, 16), (0, 0, 0, 0))
    order = [('voidLungs', 1), ('voidLungs', 2), ('voidLungs', 3), ('thermalHide', 1), ('thermalHide', 2), ('thermalHide', 3),
             (None, 0), ('starSkin', 2), ('starSkin', 3)]
    for i, (k, t) in enumerate(order):
        if k: strip.paste(pips(big[k](16), t), (i * 16, 0))
    strip.save(os.path.join(ASSETS, 'gui', 'space_infusions.png'))
    prev = Image.new('RGBA', (3 * 136 + 8, 136 + 8 + 72), (30, 30, 36, 255))
    for i, k in enumerate(big): prev.paste(Image.open(os.path.join(ASSETS, 'research', k + '.png')).resize((128, 128), Image.NEAREST), (8 + i * 136, 8))
    prev.paste(strip.resize((144 * 2, 32), Image.NEAREST), (8, 152))
    os.makedirs(os.path.join(ROOT, 'docs'), exist_ok=True)
    prev.save(os.path.join(ROOT, 'docs', 'space-infusions-preview.png'))
    print('written')


if __name__ == '__main__':
    main()
