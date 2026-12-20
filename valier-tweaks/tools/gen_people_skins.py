"""Draws the skins of Mars', Phobos' and Deimos' peoples (2.9.0), and band I's (2.10.0: Saltdelvers, Merrow, Lodekin, Hearthkin), from code, all original: the Verdani (tall, green,
dark-haired, in red-ochre robes with gold and copper), kobolds (rust and ember scales, a tool belt and a mining lamp)
and goblins (green-grey, big ears, a patched leather coat full of trinkets). 64x64, laid out for
client/RenderPeople.java's models (a biped, then each people's own parts from row 32).

    python tools/gen_people_skins.py            # writes .../textures/entity/{verdani,kobold,goblin}.png
    python tools/gen_people_skins.py --preview  # also docs/people-skins-preview.png
"""
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures', 'entity')


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, f):
    return tuple(clamp(x * f) for x in c)


def box(img, u, v, w, h, d, paint):
    """Paints a model box's six faces: paint(face, x, y, fw, fh) -> colour or None; faces top, bottom, right, front, left, back."""
    faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
             'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}
    for face, (fx, fy, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                c = paint(face, x, y, fw, fh)
                if c is not None:
                    img.putpixel((fx + x, fy + y), c + (255,) if len(c) == 3 else c)


def noisy(base, rnd, amount=0.08):
    return shade(base, 1 + rnd.uniform(-amount, amount))


def verdani():
    img, rnd = Image.new('RGBA', (64, 64), (0, 0, 0, 0)), random.Random(7001)
    skin, hair, robe, gold, copper = (78, 156, 96), (28, 22, 30), (172, 74, 40), (236, 196, 72), (196, 118, 64)

    def head(face, x, y, w, h):
        if face == 'top' or face == 'back' or (face in ('left', 'right') and y < 5) or (face == 'front' and y < 2):
            return noisy(hair, rnd, 0.12)
        if face == 'front':
            if y == 3 and x in (1, 2, 5, 6):
                return (250, 220, 90) if x in (2, 5) else (24, 40, 28)  # gold eyes
            if y == 6 and 2 <= x <= 5:
                return shade(skin, 0.7)
            if y == 2 and x in (3, 4):
                return gold  # a gold circlet stone
        if face in ('left', 'right') and y == 5 and x == 3:
            return gold  # earrings
        return noisy(skin, rnd, 0.05)
    box(img, 0, 0, 8, 8, 8, head)

    def body(face, x, y, w, h):
        if face == 'front' and y == 1:
            return gold if x % 2 == 0 else copper  # a necklace
        if face == 'front' and y in (6, 7):
            return copper  # a belt
        if face == 'front' and x in (3, 4) and y > 7:
            return shade(robe, 0.8)  # the robe's fold
        return noisy(robe, rnd)
    box(img, 16, 16, 8, 12, 4, body)

    def arm(face, x, y, w, h):
        if y >= 10:
            return noisy(skin, rnd, 0.05)  # hands
        if y in (7, 8):
            return gold  # armbands
        return noisy(shade(robe, 0.92), rnd)
    box(img, 40, 16, 4, 12, 4, arm)

    def leg(face, x, y, w, h):
        return noisy(copper, rnd) if y >= 10 else noisy(shade(robe, 0.8), rnd)
    box(img, 0, 16, 4, 12, 4, leg)

    def skirt(face, x, y, w, h):
        if y == h - 1:
            return gold  # the hem
        return noisy(robe, rnd) if (x + y) % 5 else shade(robe, 0.85)
    box(img, 0, 32, 9, 10, 5, skirt)
    box(img, 32, 32, 8, 6, 1, lambda f, x, y, w, h: noisy(hair, rnd, 0.12))
    return img


def kobold():
    img, rnd = Image.new('RGBA', (64, 64), (0, 0, 0, 0)), random.Random(7002)
    scale, dark, belly, belt, bone = (176, 78, 40), (110, 40, 22), (226, 170, 100), (90, 60, 36), (232, 220, 190)

    def scales(x, y):
        return shade(scale, 0.8) if (x + (y // 2) * 2) % 4 == 0 and y % 2 == 0 else noisy(scale, rnd, 0.1)

    def head(face, x, y, w, h):
        if face == 'front':
            if y == 3 and x in (1, 2, 5, 6):
                return (250, 230, 60) if x in (1, 6) else (20, 14, 10)  # slit-eyed
            if y == 0 and x in (3, 4):
                return (255, 250, 170)  # the mining lamp
            if y == 1 and 2 <= x <= 5:
                return (60, 60, 64)  # its strap
        if face == 'top' and y < 2:
            return shade(dark, 0.9)
        return scales(x, y)
    box(img, 0, 0, 8, 8, 8, head)

    def body(face, x, y, w, h):
        if y in (9, 10):
            return (200, 180, 60) if face == 'front' and x in (3, 4) else belt  # the tool belt and buckle
        if face == 'front' and 2 <= x <= 5 and y < 9:
            return noisy(belly, rnd, 0.06)
        if face == 'front' and y == 11 and x in (1, 6):
            return (150, 150, 160)  # tools hanging from it
        return scales(x, y)
    box(img, 16, 16, 8, 12, 4, body)
    box(img, 40, 16, 4, 12, 4, lambda f, x, y, w, h: (60, 40, 30) if y >= 11 else scales(x, y))
    box(img, 0, 16, 4, 12, 4, lambda f, x, y, w, h: shade(dark, 1.1) if y >= 10 else scales(x, y))
    box(img, 0, 32, 4, 3, 3, lambda f, x, y, w, h: (20, 10, 8) if f == 'front' and y == 0 and x in (0, 3) else scales(x, y))  # snout
    box(img, 16, 32, 1, 2, 1, lambda f, x, y, w, h: bone)  # horn nubs
    box(img, 24, 32, 3, 3, 9, lambda f, x, y, w, h: scales(x, y))  # tail
    return img


def goblin():
    img, rnd = Image.new('RGBA', (64, 64), (0, 0, 0, 0)), random.Random(7003)
    skin, coat, patch, pants, trinkets = (112, 142, 100), (112, 80, 50), [(150, 120, 70), (80, 96, 70), (130, 70, 60)], (60, 56, 64), [(240, 210, 80), (110, 180, 230), (230, 110, 90)]

    def head(face, x, y, w, h):
        if face == 'top' and y < 3:
            return noisy((70, 60, 50), rnd, 0.1)  # a scruff of hair
        if face == 'front':
            if y == 3 and x in (1, 2, 5, 6):
                return (240, 70, 40) if x in (2, 5) else (250, 236, 180)  # red eyes
            if y == 6 and 1 <= x <= 6:
                return (60, 50, 40) if x % 2 else (236, 230, 200)  # a toothy grin
        return noisy(skin, rnd, 0.06)
    box(img, 0, 0, 8, 8, 8, head)

    patches = {(rnd.randrange(8), rnd.randrange(12)): rnd.choice(patch) for _ in range(6)}

    def body(face, x, y, w, h):
        for (px, py), c in patches.items():
            if face in ('front', 'back') and abs(x - px) <= 1 and abs(y - py) <= 1:
                return c if (x, y) != (px - 1, py - 1) else (40, 30, 20)  # patches, stitched
        if face == 'front' and y % 3 == 1 and x in (1, 6):
            return rnd.choice(trinkets)  # pockets full of trinkets
        if face == 'front' and x == 4:
            return shade(coat, 0.7)
        return noisy(coat, rnd, 0.1)
    box(img, 16, 16, 8, 12, 4, body)
    box(img, 40, 16, 4, 12, 4, lambda f, x, y, w, h: noisy(skin, rnd, 0.06) if y >= 10 else noisy(coat, rnd, 0.1))
    box(img, 0, 16, 4, 12, 4, lambda f, x, y, w, h: (50, 40, 30) if y >= 10 else noisy(pants, rnd, 0.1))
    ear = lambda f, x, y, w, h: shade(skin, 0.85) if f == 'front' and 1 <= x <= 2 and y == 1 else noisy(skin, rnd, 0.06)
    box(img, 0, 32, 4, 3, 1, ear)
    box(img, 10, 32, 4, 3, 1, ear)
    box(img, 20, 32, 2, 2, 2, lambda f, x, y, w, h: shade(skin, 0.92))  # nose
    return img


# ---- 2.10.0: band I ------------------------------------------------------------------------------------------------

def saltdelver():
    img, rnd = Image.new('RGBA', (64, 64), (0, 0, 0, 0)), random.Random(7004)
    skin, beard, leather, iron, lamp = (200, 150, 120), (236, 236, 228), (110, 74, 44), (128, 132, 140), (255, 240, 170)

    def head(face, x, y, w, h):
        if y < 2 or face == 'top':
            return noisy(iron, rnd, 0.08)  # the helmet
        if face == 'front':
            if y == 3 and x in (1, 2, 5, 6):
                return (40, 60, 90) if x in (2, 5) else (250, 250, 250)
            if y >= 5:
                return noisy(beard, rnd, 0.05)
        if face in ('left', 'right', 'back') and y >= 3:
            return noisy(beard, rnd, 0.05) if (x + y) % 3 else shade(beard, 0.85)  # braids
        return noisy(skin, rnd, 0.05)
    box(img, 0, 0, 8, 8, 8, head)
    box(img, 16, 16, 8, 12, 4, lambda f, x, y, w, h: (180, 150, 60) if y in (8, 9) and f == 'front' and x in (3, 4)
        else shade(leather, 0.7) if y in (8, 9) else noisy(leather, rnd, 0.1))
    box(img, 40, 16, 4, 12, 4, lambda f, x, y, w, h: noisy(skin, rnd, 0.05) if y >= 10 else noisy(shade(leather, 0.9), rnd, 0.1))
    box(img, 0, 16, 4, 12, 4, lambda f, x, y, w, h: (50, 40, 34) if y >= 9 else noisy(iron, rnd, 0.1))
    box(img, 0, 32, 8, 5, 1, lambda f, x, y, w, h: noisy(beard, rnd, 0.06))  # beard
    box(img, 20, 32, 2, 2, 1, lambda f, x, y, w, h: lamp)  # helmet lamp
    return img


def merrow():
    img, rnd = Image.new('RGBA', (64, 64), (0, 0, 0, 0)), random.Random(7005)
    skin, fin, kelp, shell = (112, 140, 160), (80, 170, 190), (50, 110, 80), (236, 210, 196)

    def head(face, x, y, w, h):
        if face == 'front':
            if y == 3 and x in (1, 2, 5, 6):
                return (20, 30, 60) if x in (2, 5) else (200, 240, 255)  # large dark eyes
            if y == 6 and 2 <= x <= 5:
                return shade(skin, 0.7)
        if face in ('left', 'right') and y in (5, 6) and x in (2, 4):
            return shade(skin, 0.6)  # gills
        return noisy(skin, rnd, 0.06) if (x + y) % 4 else shade(skin, 1.08)
    box(img, 0, 0, 8, 8, 8, head)
    box(img, 16, 16, 8, 12, 4, lambda f, x, y, w, h: shell if f == 'front' and y == 1 and x % 2 == 0
        else noisy(kelp, rnd, 0.15) if y >= 3 or x % 2 == 0 else noisy(skin, rnd, 0.05))
    box(img, 40, 16, 4, 12, 4, lambda f, x, y, w, h: shade(fin, 0.9) if y >= 10 else noisy(skin, rnd, 0.06))
    box(img, 0, 16, 4, 12, 4, lambda f, x, y, w, h: noisy(kelp, rnd, 0.15) if y < 8 else noisy(skin, rnd, 0.06))
    box(img, 0, 32, 1, 4, 7, lambda f, x, y, w, h: noisy(fin, rnd, 0.1) if (x + y) % 3 else shade(fin, 1.2))  # fin-crest
    box(img, 18, 32, 1, 3, 3, lambda f, x, y, w, h: noisy(fin, rnd, 0.1))  # side fins
    return img


def lodekin():
    img, rnd = Image.new('RGBA', (64, 64), (0, 0, 0, 0)), random.Random(7006)
    skin, coat, copper, belt = (150, 152, 158), (60, 70, 96), (200, 120, 70), (40, 36, 40)

    def head(face, x, y, w, h):
        if face == 'front':
            if y == 3 and x in (1, 2, 5, 6):
                return (110, 220, 230) if x in (2, 5) else (40, 44, 50)  # pale glowing eyes
            if y == 6 and 3 <= x <= 4:
                return shade(skin, 0.7)
        if face == 'top' and (x + y) % 3 == 0:
            return copper
        return noisy(skin, rnd, 0.05)
    box(img, 0, 0, 8, 8, 8, head)
    box(img, 16, 16, 8, 12, 4, lambda f, x, y, w, h: belt if y in (7, 8) else copper if f == 'front' and x == 4 and y % 2 == 0
        else noisy(coat, rnd, 0.1))
    box(img, 40, 16, 4, 12, 4, lambda f, x, y, w, h: noisy(skin, rnd, 0.05) if y >= 10 else noisy(coat, rnd, 0.1))
    box(img, 0, 16, 4, 12, 4, lambda f, x, y, w, h: (40, 36, 40) if y >= 10 else noisy(shade(coat, 0.85), rnd, 0.1))
    box(img, 0, 32, 1, 4, 1, lambda f, x, y, w, h: noisy(copper, rnd, 0.1))  # crest stems
    box(img, 8, 32, 2, 1, 1, lambda f, x, y, w, h: noisy(copper, rnd, 0.1))  # tines
    box(img, 16, 32, 9, 8, 5, lambda f, x, y, w, h: shade(coat, 0.75) if y == h - 1 else noisy(coat, rnd, 0.1))  # coat tails
    return img


def hearthkin():
    img, rnd = Image.new('RGBA', (64, 64), (0, 0, 0, 0)), random.Random(7007)
    skin, straw, apron, shirt, patch = (214, 120, 96), (226, 196, 110), (150, 110, 80), (120, 60, 50), [(90, 120, 70), (70, 90, 140), (170, 140, 60)]

    def head(face, x, y, w, h):
        if face == 'top':
            return noisy((120, 70, 40), rnd, 0.1)
        if face == 'front':
            if y == 3 and x in (1, 2, 5, 6):
                return (60, 36, 20) if x in (2, 5) else (250, 240, 230)
            if y == 5 and x in (1, 6):
                return shade(skin, 1.12)  # ruddy cheeks
            if y == 6 and 2 <= x <= 5:
                return shade(skin, 0.75)
        return noisy(skin, rnd, 0.05)
    box(img, 0, 0, 8, 8, 8, head)
    patches = {(rnd.randrange(8), rnd.randrange(4, 12)): rnd.choice(patch) for _ in range(3)}

    def body(face, x, y, w, h):
        if face == 'front' and 1 <= x <= 6 and y >= 3:
            for (px, py), c in patches.items():
                if abs(x - px) <= 0 and abs(y - py) <= 1:
                    return c
            return noisy(apron, rnd, 0.08)  # the patched apron
        return noisy(shirt, rnd, 0.1)
    box(img, 16, 16, 8, 12, 4, body)
    box(img, 40, 16, 4, 12, 4, lambda f, x, y, w, h: noisy(skin, rnd, 0.05) if y >= 9 else noisy(shirt, rnd, 0.1))
    box(img, 0, 16, 4, 12, 4, lambda f, x, y, w, h: (70, 46, 30) if y >= 10 else noisy((96, 80, 60), rnd, 0.1))
    weave = lambda f, x, y, w, h: shade(straw, 0.85) if (x + y) % 2 else noisy(straw, rnd, 0.06)
    box(img, 0, 32, 12, 1, 12, weave)  # hat brim
    box(img, 0, 48, 6, 3, 6, lambda f, x, y, w, h: (150, 40, 40) if f != 'top' and f != 'bottom' and y == 2 else weave(f, x, y, w, h))  # crown, red band
    return img


def main():
    os.makedirs(OUT, exist_ok=True)
    skins = {'verdani': verdani(), 'kobold': kobold(), 'goblin': goblin(), 'saltdelver': saltdelver(), 'merrow': merrow(),
             'lodekin': lodekin(), 'hearthkin': hearthkin()}
    for name, img in skins.items():
        img.save(os.path.join(OUT, name + '.png'))
    print('wrote', ', '.join(skins), 'to', OUT)
    if '--preview' in sys.argv:
        sheet = Image.new('RGBA', (len(skins) * 64 * 6, 64 * 6), (40, 40, 48, 255))
        for i, img in enumerate(skins.values()):
            big = img.resize((64 * 6, 64 * 6), Image.NEAREST)
            sheet.paste(big, (i * 64 * 6, 0), big)
        sheet.save(os.path.join(ROOT, 'docs', 'people-skins-preview.png'))


if __name__ == '__main__':
    main()
