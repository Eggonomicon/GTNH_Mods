"""Draws the skins of Mars', Phobos' and Deimos' peoples (2.9.0), and band I's (2.10.0: Saltdelvers, Merrow, Lodekin, Hearthkin) and band II's (2.11.0: Slagborn, Dusklings, Emberkin, Lanternfolk, Gloamfolk, Nixies), from code, all original: the Verdani (tall, green,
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


# ---- 2.11.0: band II ----

def biped(seed, skin, top, legs, eyes, head_extra=None, body_extra=None):
    """A plain biped on rows 0-31: head, body, arm, leg; returns (img, rnd)."""
    img, rnd = Image.new('RGBA', (64, 64), (0, 0, 0, 0)), random.Random(seed)

    def head(face, x, y, w, h):
        if head_extra:
            c = head_extra(face, x, y, rnd)
            if c is not None:
                return c
        if face == 'front':
            if y == 3 and x in (1, 2, 5, 6):
                return eyes[0] if x in (2, 5) else eyes[1]
            if y == 6 and 3 <= x <= 4:
                return shade(skin, 0.7)
        return noisy(skin, rnd, 0.06)
    box(img, 0, 0, 8, 8, 8, head)

    def body(face, x, y, w, h):
        if body_extra:
            c = body_extra(face, x, y, rnd)
            if c is not None:
                return c
        return noisy(top, rnd, 0.1)
    box(img, 16, 16, 8, 12, 4, body)
    box(img, 40, 16, 4, 12, 4, lambda f, x, y, w, h: noisy(skin, rnd, 0.06) if y >= 8 else noisy(top, rnd, 0.1))
    box(img, 0, 16, 4, 12, 4, lambda f, x, y, w, h: noisy(legs, rnd, 0.1))
    return img, rnd


def slagborn():
    skin, crack, brass = (52, 48, 50), (255, 140, 40), (200, 150, 60)
    img, rnd = biped(7011, skin, (70, 60, 56), (46, 42, 44), ((255, 200, 80), (255, 120, 30)),
                     lambda f, x, y, r: crack if (x * 3 + y * 5) % 11 == 0 else None,
                     lambda f, x, y, r: crack if (x + y * 3) % 9 == 0 else None)
    box(img, 0, 32, 9, 2, 1, lambda f, x, y, w, h: noisy(shade(skin, 0.8), rnd, 0.1))  # brow
    box(img, 20, 32, 8, 8, 1, lambda f, x, y, w, h: shade(brass, 0.8) if y == 0 or x in (0, 7) else noisy(brass, rnd, 0.08))  # apron
    box(img, 40, 32, 5, 3, 5, lambda f, x, y, w, h: crack if (x + y) % 5 == 0 else noisy(skin, rnd, 0.1))  # rock shoulders
    return img


def duskling():
    fur, wing, eye = (120, 104, 90), (150, 130, 110), ((10, 10, 16), (40, 36, 40))
    img, rnd = biped(7012, fur, shade(fur, 0.85), shade(fur, 0.75), eye,
                     lambda f, x, y, r: eye[0] if f == 'front' and y in (2, 3, 4) and x in (1, 2, 5, 6) else None)
    patt = lambda f, x, y, w, h: (220, 200, 150) if (x - 3) ** 2 + (y - 5) ** 2 <= 2 else shade(wing, 0.7) if y in (0, h - 1) else noisy(wing, rnd, 0.1)
    box(img, 0, 32, 6, 12, 1, patt)  # wing-cloaks
    box(img, 14, 32, 6, 12, 1, patt)
    box(img, 28, 32, 1, 4, 1, lambda f, x, y, w, h: (210, 190, 150) if y == 0 else noisy(shade(fur, 1.2), rnd, 0.1))  # antennae
    return img


def emberkin():
    red, black, brass = (190, 50, 36), (30, 20, 22), (210, 160, 70)
    img, rnd = biped(7013, red, black, shade(red, 0.8), ((255, 220, 60), (30, 10, 10)),
                     lambda f, x, y, r: black if (x + y * 2) % 7 == 0 else None,
                     lambda f, x, y, r: brass if (x + y) % 4 == 0 else None)
    box(img, 0, 32, 12, 6, 1, lambda f, x, y, w, h: (255, 150, 60) if y == 0 else noisy(red, rnd, 0.12) if x % 3 else black)  # frill
    box(img, 26, 32, 2, 2, 12, lambda f, x, y, w, h: black if y % 3 == 0 else noisy(red, rnd, 0.1))  # tail
    return img


def lanternfolk():
    skin, wrap, glow = (176, 160, 140), (150, 96, 40), (255, 210, 90)
    img, rnd = biped(7014, skin, wrap, shade(skin, 0.8), ((40, 30, 20), (230, 220, 200)))
    box(img, 0, 32, 10, 9, 7, lambda f, x, y, w, h: shade(wrap, 0.8) if y % 3 == 0 else noisy(wrap, rnd, 0.1) if y > 2 else noisy(skin, rnd, 0.05))  # body
    box(img, 34, 32, 4, 3, 2, lambda f, x, y, w, h: noisy(glow, rnd, 0.06))  # throat sac
    return img


def gloamfolk():
    skin, robe, silver = (120, 96, 150), (70, 64, 80), (200, 200, 216)
    img, rnd = biped(7015, skin, robe, robe, ((10, 6, 16), (20, 14, 30)),
                     lambda f, x, y, r: (10, 6, 16) if f == 'front' and y in (3, 4) and x in (1, 2, 5, 6) else None,
                     lambda f, x, y, r: silver if f == 'front' and x == 4 else None)
    box(img, 0, 32, 9, 3, 9, lambda f, x, y, w, h: shade((110, 60, 110), 0.8) if y == h - 1 else noisy((110, 60, 110), rnd, 0.1))  # hood
    box(img, 0, 44, 9, 12, 5, lambda f, x, y, w, h: silver if y == h - 2 else noisy(robe, rnd, 0.1) if x % 3 else noisy((110, 60, 110), rnd, 0.1))  # robe
    return img


def nixie():
    skin, robe, ice = (200, 200, 230), (230, 236, 250), (170, 220, 255)
    img, rnd = biped(7016, skin, robe, robe, ((60, 120, 220), (240, 250, 255)),
                     lambda f, x, y, r: noisy(ice, r, 0.08) if f == 'top' or (f in ('back', 'left', 'right') and y < 3) else None,
                     lambda f, x, y, r: (240, 190, 220) if (x + y) % 5 == 0 else None)
    box(img, 0, 32, 1, 4, 1, lambda f, x, y, w, h: shade(ice, 1.1 - y * 0.05))  # icicles
    box(img, 4, 32, 8, 6, 1, lambda f, x, y, w, h: noisy(ice, rnd, 0.08))  # hair down the back
    return img


def rimetroll():
    hide, fur, frost = (150, 176, 200), (110, 120, 140), (236, 244, 255)
    img, rnd = biped(7017, hide, fur, shade(fur, 0.85), ((30, 60, 110), (220, 230, 240)),
                     lambda f, x, y, r: frost if f == 'top' or (f == 'front' and y == 1) else None)
    box(img, 0, 32, 6, 6, 1, lambda f, x, y, w, h: shade(frost, 1 - y * 0.04) if (x + y) % 3 else noisy((200, 214, 236), rnd, 0.06))  # beard
    box(img, 14, 32, 9, 2, 1, lambda f, x, y, w, h: (120, 200, 230) if x % 2 else (230, 200, 120))  # beads
    box(img, 40, 32, 5, 3, 5, lambda f, x, y, w, h: noisy(frost, rnd, 0.05) if y == 0 else noisy(fur, rnd, 0.1))  # shoulders
    return img


def drakeling():
    scale, belly, brass = (176, 74, 40), (220, 160, 90), (210, 170, 70)
    img, rnd = biped(7018, scale, scale, shade(scale, 0.8), ((255, 210, 40), (40, 20, 10)),
                     lambda f, x, y, r: shade(scale, 0.75) if (x + y) % 3 == 0 else None,
                     lambda f, x, y, r: noisy(belly, r, 0.06) if f == 'front' and 2 <= x <= 5 else shade(scale, 0.8) if (x + y) % 3 == 0 else None)
    box(img, 0, 32, 1, 4, 1, lambda f, x, y, w, h: shade((230, 220, 190), 1 - y * 0.08))  # horns
    box(img, 6, 32, 9, 2, 5, lambda f, x, y, w, h: shade(brass, 0.75) if y == 1 else noisy(brass, rnd, 0.08))  # collar
    box(img, 34, 32, 2, 2, 12, lambda f, x, y, w, h: shade(scale, 0.7) if y % 3 == 0 else noisy(scale, rnd, 0.1))  # tail
    return img


def mosskin():
    bark, moss, pod = (100, 76, 50), (80, 140, 60), (200, 255, 140)
    img, rnd = biped(7019, bark, moss, shade(bark, 0.85), ((220, 255, 140), (40, 30, 20)),
                     lambda f, x, y, r: noisy(moss, r, 0.12) if f == 'top' or y < 2 else shade(bark, 0.8) if x % 3 == 0 else None,
                     lambda f, x, y, r: noisy(bark, r, 0.1) if (x + y) % 4 == 0 else None)
    box(img, 0, 32, 10, 3, 10, lambda f, x, y, w, h: noisy((60, 150, 50), rnd, 0.15) if (x * 7 + y * 3) % 5 else noisy((150, 200, 80), rnd, 0.1))  # leaf crown
    box(img, 40, 32, 3, 3, 3, lambda f, x, y, w, h: noisy(pod, rnd, 0.06))  # seed-pods
    return img


def prismfolk():
    glass, edge, glow = (190, 210, 240), (140, 160, 220), (255, 240, 255)
    tints = ((255, 190, 200), (200, 255, 210), (190, 210, 255), (255, 240, 180))
    img, rnd = biped(7020, glass, glass, shade(glass, 0.9), (glow, glow),
                     lambda f, x, y, r: (glow if f == 'front' and y == 4 and 2 <= x <= 5 else  # no face: one band of light
                                         tints[(x + y) % 4] if (x * 3 + y) % 7 == 0 else edge if x in (0, 7) or y in (0, 7) else None),
                     lambda f, x, y, r: tints[(x + y) % 4] if (x + y * 2) % 6 == 0 else None)
    box(img, 0, 32, 2, 5, 2, lambda f, x, y, w, h: tints[y % 4] if x == 0 else noisy(glow, rnd, 0.04))  # head shards
    box(img, 8, 32, 2, 3, 2, lambda f, x, y, w, h: tints[(x + y) % 4])  # shoulder shards
    return img


def selkie():
    skin, spot, cloak = (130, 136, 140), (80, 84, 90), (90, 96, 104)
    img, rnd = biped(7021, skin, (70, 110, 120), shade(skin, 0.85), ((20, 20, 26), (60, 60, 70)),
                     lambda f, x, y, r: spot if (x * 5 + y * 3) % 9 == 0 else None,
                     lambda f, x, y, r: (200, 220, 230) if f == 'front' and y == 0 else None)
    box(img, 0, 32, 9, 14, 1, lambda f, x, y, w, h: spot if (x * 5 + y * 3) % 8 == 0 else noisy(cloak, rnd, 0.08))  # cloak
    box(img, 20, 32, 9, 4, 4, lambda f, x, y, w, h: (16, 16, 20) if f == 'front' and y == 1 and x in (2, 6) else noisy(cloak, rnd, 0.08))  # seal-head hood
    return img



def thalwen():  # 2.13.0
    skin, silver, robe, bronze = (232, 210, 160), (220, 224, 232), (60, 130, 80), (180, 120, 60)
    img, rnd = biped(7022, skin, robe, (230, 236, 226), ((90, 160, 120), (240, 240, 230)),
                     lambda f, x, y, r: noisy(silver, r, 0.06) if f in ('top', 'back') or y < 2 or f in ('left', 'right') and y < 6 else None,
                     lambda f, x, y, r: (236, 240, 230) if x in (3, 4) else None)
    box(img, 0, 32, 1, 2, 4, lambda f, x, y, w, h: noisy(skin, rnd, 0.05))  # ears
    box(img, 10, 32, 9, 1, 9, lambda f, x, y, w, h: noisy(bronze, rnd, 0.1) if (x + y) % 3 else (120, 180, 90))  # circlet
    return img


def mireling():
    skin, spot, pod, eye = (90, 130, 70), (110, 70, 130), (80, 110, 50), (240, 190, 40)
    img, rnd = biped(7023, skin, pod, shade(skin, 0.85), ((30, 20, 10), shade(skin, 0.9)),
                     lambda f, x, y, r: spot if (x * 5 + y * 3) % 7 == 0 else None,
                     lambda f, x, y, r: shade(pod, 0.8) if (x + y) % 3 == 0 else None)
    box(img, 0, 32, 3, 3, 3, lambda f, x, y, w, h: (20, 14, 6) if f == 'front' and x == 1 and y == 1 else noisy(eye, rnd, 0.06))  # eyes
    box(img, 12, 32, 9, 10, 1, lambda f, x, y, w, h: noisy(pod, rnd, 0.12) if (x * 3 + y) % 4 else shade(pod, 0.7))  # pod cloak
    return img


def glasswright():
    skin, linen, gold, eye = (24, 20, 30), (236, 232, 220), (230, 180, 60), (255, 130, 30)
    img, rnd = biped(7024, skin, linen, linen, (eye, skin),
                     lambda f, x, y, r: (60, 54, 70) if (x + y * 3) % 11 == 0 else None,
                     lambda f, x, y, r: gold if y == 0 else None)
    box(img, 0, 32, 9, 2, 5, lambda f, x, y, w, h: noisy(gold, rnd, 0.08) if (x + y) % 3 else (255, 160, 60))  # collar
    box(img, 28, 32, 9, 1, 9, lambda f, x, y, w, h: noisy(gold, rnd, 0.08))  # headband
    return img


def coralkin():
    pink, teal, gold, polyp = (220, 120, 150), (60, 170, 160), (230, 190, 80), (200, 255, 240)
    tints = (pink, teal, gold)
    img, rnd = biped(7025, pink, teal, gold, (polyp, polyp),
                     lambda f, x, y, r: tints[(x + y) % 3] if (x * 3 + y * 5) % 7 == 0 else None,
                     lambda f, x, y, r: tints[(x + y) % 3] if (x + y) % 5 == 0 else None)
    box(img, 0, 32, 2, 6, 2, lambda f, x, y, w, h: polyp if y == 0 else noisy(pink, rnd, 0.1))  # head branches
    box(img, 8, 32, 2, 4, 2, lambda f, x, y, w, h: polyp if y == 0 else noisy(teal, rnd, 0.1))  # shoulder branches
    return img

def main():
    os.makedirs(OUT, exist_ok=True)
    skins = {'verdani': verdani(), 'kobold': kobold(), 'goblin': goblin(), 'saltdelver': saltdelver(), 'merrow': merrow(),
             'lodekin': lodekin(), 'hearthkin': hearthkin(), 'slagborn': slagborn(), 'duskling': duskling(), 'emberkin': emberkin(),
             'lanternfolk': lanternfolk(), 'gloamfolk': gloamfolk(), 'nixie': nixie(),
             'rimetroll': rimetroll(), 'drakeling': drakeling(), 'mosskin': mosskin(), 'prismfolk': prismfolk(), 'selkie': selkie(),
             'thalwen': thalwen(), 'mireling': mireling(), 'glasswright': glasswright(), 'coralkin': coralkin()}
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
