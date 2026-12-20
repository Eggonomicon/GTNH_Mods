"""Draws band I's boss art (2.10.0) from code, all original: the fourteen bosses' 64x64 skins (laid out for
client/RenderBoss.java's six box models), the boss items' 16x16 icons, the three armour pieces' layers, and the new
dungeons' blocks (vault bricks, the locked treasures) and the Saltdelver Lamp.

    python tools/gen_boss_art.py            # writes textures/entity/boss, items/boss, models/armor, blocks/vault, blocks/planet
    python tools/gen_boss_art.py --preview  # also docs/boss-art-preview.png
"""
import os
import random
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures')


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(c, f):
    return tuple(clamp(x * f) for x in c[:3])


def mix(a, b, t):
    return tuple(clamp(a[i] * (1 - t) + b[i] * t) for i in range(3))


def noisy(c, rnd, amount=0.08):
    return shade(c, 1 + rnd.uniform(-amount, amount))


# ---- skins ---------------------------------------------------------------------------------------------------------

# (u, v, w, h, d, role, mark)
SHAPES = {
    'GOLEM': [(0, 0, 8, 8, 8, 'body', 'eyes'), (0, 16, 14, 12, 8, 'body', 'cracks'), (44, 0, 5, 14, 5, 'body', 'cracks'),
              (0, 40, 6, 10, 6, 'dark', ''), (32, 0, 3, 6, 3, 'accent', 'crystal'), (44, 20, 4, 4, 2, 'glow', '')],
    'BIPED': [(0, 0, 8, 8, 8, 'dark', 'face'), (16, 16, 8, 12, 4, 'body', 'wrap'), (40, 16, 4, 12, 4, 'body', 'wrap'),
              (0, 16, 4, 12, 4, 'dark', ''), (0, 32, 10, 10, 6, 'body', 'runes'), (32, 32, 2, 6, 2, 'accent', 'crystal')],
    'QUAD': [(0, 0, 10, 10, 18, 'body', 'fur'), (0, 28, 6, 6, 8, 'body', 'eyes'), (28, 28, 3, 10, 3, 'dark', ''),
             (40, 28, 1, 8, 6, 'accent', 'crystal'), (0, 44, 2, 2, 6, 'accent', ''), (16, 44, 4, 3, 4, 'dark', ''),
             (32, 44, 2, 3, 1, 'accent', '')],
    'BEETLE': [(0, 0, 12, 6, 14, 'body', 'sheen'), (0, 20, 8, 5, 5, 'dark', 'eyes'), (26, 20, 2, 8, 2, 'dark', ''),
               (34, 20, 1, 1, 5, 'accent', ''), (0, 32, 10, 3, 12, 'dark', 'plates')],
    'SERPENT': [(0, 0, 8, 6, 10, 'body', 'eyes'), (0, 16, 8, 8, 8, 'body', 'gills'), (32, 16, 4, 4, 8, 'body', 'scales'),
                (36, 0, 1, 6, 6, 'accent', ''), (0, 32, 6, 2, 8, 'dark', '')],
    'TREE': [(0, 0, 10, 16, 8, 'body', 'bark'), (0, 24, 8, 8, 8, 'body', 'eyes'), (36, 0, 4, 16, 4, 'body', 'bark'),
             (32, 24, 5, 8, 5, 'dark', 'bark'), (52, 0, 1, 6, 1, 'accent', ''), (0, 40, 2, 2, 1, 'glow', '')],
}

# key: shape, body, dark, accent, glow
BOSSES = {
    'brine_ancient': ('GOLEM', (226, 222, 210), (160, 150, 142), (236, 196, 204), (255, 232, 160)),
    'pale_leviathan': ('SERPENT', (208, 218, 224), (128, 146, 160), (176, 196, 210), (120, 236, 255)),
    'rime_stag': ('QUAD', (204, 226, 240), (88, 118, 148), (168, 238, 255), (224, 255, 255)),
    'aurora_wyrm': ('SERPENT', (64, 42, 96), (30, 20, 50), (80, 236, 160), (204, 128, 255)),
    'ironshell_matriarch': ('BEETLE', (108, 114, 126), (58, 60, 70), (124, 164, 214), (214, 104, 70)),
    'cairn_wight': ('BIPED', (142, 142, 136), (64, 64, 68), (120, 180, 230), (200, 236, 255)),
    'dimroot_elder': ('TREE', (46, 36, 34), (22, 16, 15), (96, 40, 38), (255, 86, 52)),
    'flare_hound': ('QUAD', (182, 62, 30), (108, 30, 16), (255, 172, 64), (255, 228, 90)),
    'drift_wyrm': ('SERPENT', (122, 112, 102), (70, 64, 58), (172, 162, 142), (200, 222, 255)),
    'rimewarden': ('SERPENT', (150, 200, 230), (70, 110, 150), (190, 236, 250), (210, 255, 255)),
    'lodestone_colossus': ('GOLEM', (82, 82, 92), (44, 44, 52), (150, 170, 204), (124, 204, 255)),
    'unmoving_king': ('GOLEM', (150, 148, 140), (90, 88, 84), (212, 182, 92), (244, 224, 150)),
    'flare_warden': ('BIPED', (96, 74, 42), (40, 30, 20), (224, 184, 40), (255, 124, 42)),
    'rock_eater': ('SERPENT', (112, 106, 100), (60, 58, 55), (152, 142, 130), (255, 152, 82)),
}


def faces(u, v, w, h, d):
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
            'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + d + w + d, v + d, w, h)}


def skin(key):
    shape, body, dark, accent, glow = BOSSES[key]
    rnd = random.Random(sum(map(ord, key)) * 31 + 9021)
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    cols = {'body': body, 'dark': dark, 'accent': accent, 'glow': glow}
    for (u, v, w, h, d, role, mark) in SHAPES[shape]:
        base = cols[role]
        for face, (fx, fy, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    c = noisy(base, rnd, 0.1 if role != 'glow' else 0.04)
                    if face == 'top':
                        c = shade(c, 1.12)
                    elif face == 'bottom':
                        c = shade(c, 0.8)
                    if mark == 'cracks' and rnd.random() < 0.06:
                        c = glow if rnd.random() < 0.4 else shade(dark, 0.8)
                    elif mark == 'crystal':
                        c = mix(c, glow, (y / max(1, fh - 1)) * -0.5 + 0.5)
                    elif mark == 'fur' and (x + y * 3) % 5 == 0:
                        c = shade(c, 0.85)
                    elif mark == 'fur' and face == 'top' and rnd.random() < 0.1:
                        c = accent
                    elif mark == 'sheen' and face == 'top':
                        c = mix(c, accent, max(0.0, 0.6 - abs(x - fw / 2) / fw * 1.6))
                    elif mark == 'plates' and y % 3 == 0:
                        c = shade(c, 0.7)
                    elif mark == 'gills' and face in ('left', 'right') and x % 3 == 1 and 1 <= y <= fh - 2:
                        c = glow
                    elif mark == 'scales' and (x + (y // 2)) % 3 == 0:
                        c = shade(c, 1.15)
                    elif mark == 'bark' and x % 3 == 0:
                        c = shade(c, 0.7)
                    elif mark == 'bark' and rnd.random() < 0.03:
                        c = glow
                    elif mark == 'wrap' and y % 4 == 0:
                        c = shade(c, 0.75)
                    elif mark == 'runes' and face == 'front' and rnd.random() < 0.08:
                        c = glow
                    if face == 'front' and mark in ('eyes', 'face'):
                        ey = max(1, fh // 2 - 1)
                        if y == ey and x in (1, fw - 2):
                            c = glow
                        elif mark == 'face' and 1 <= x <= fw - 2 and 1 <= y <= fh - 2:
                            c = mix(dark, glow, 0.25) if not (y == ey and x in (1, fw - 2)) else glow
                    img.putpixel((fx + x, fy + y), c + (255,))
    return img


# ---- icons ---------------------------------------------------------------------------------------------------------

MASKS = {
    'ring': ["................", "................", ".....oooooo.....", "....obbbbbbo....", "...oboooooobo...", "..obo......obo..",
             "..obo......obo..", "..obo......obo..", "..obo......obo..", "..obo......obo..", "...oboooooobo...", "....obbbbbbo....",
             ".....oggggo.....", "......oggo......", ".......oo.......", "................"],
    'charm': ["................", "......ooo.......", ".....o...o......", ".....o...o......", "......ooo.......", ".......o........",
              "......oao.......", ".....oaaao......", "....obbbbbo.....", "...obbgglbbo....", "...obgggglbo....", "...obgggglbo....",
              "...obbggbbbo....", "....obbbbbo.....", ".....ooooo......", "................"],
    'amulet': ["...o........o...", "...o........o...", "....o......o....", "....o......o....", ".....o....o.....", ".....o....o.....",
               "......oaao......", ".....oaaaao.....", "....obbbbbbo....", "...obbllbbbbo...", "...obllggbbbo...", "...obbggggbbo...",
               "....obbggbbo....", ".....obbbbo.....", "......oooo......", "................"],
    'belt': ["................", "................", "................", "................", "oooooooooooooooo", "bbbbbbboooobbbbb",
             "lbbbbboaaaaobbbl", "bbbbbboaggaobbbb", "bbbbbboaggaobbbb", "lbbbbboaaaaobbbl", "bbbbbbboooobbbbb", "oooooooooooooooo",
             "................", "................", "................", "................"],
    'lantern': ["......oooo......", ".....o....o.....", "......oooo......", ".....obbbbo.....", "....obbbbbbo....", "...obggggggbo...",
                "...ogglllggo....", "...oglllllgo....", "...oglllllgo....", "...ogglllggo....", "...obggggggbo...", "....obbbbbbo....",
                ".....oooooo.....", "......obbo......", ".......oo.......", "................"],
    'heart': ["................", "................", "...ooo....ooo...", "..obbbo..obbbo..", ".obllbbooobbbbo.", ".oblgbbbbbbbbbo.",
              ".obgggbbbbbbbbo.", ".obgggbbbbbbbbo.", "..obgbbbbbbbbo..", "...obbbbbbbbo...", "....obbbbbbo....", ".....obbbbo.....",
              "......obbo......", ".......oo.......", "................", "................"],
    'baleen': ["................", "..oooooooooooo..", "..obbbbbbbbbbo..", "..oblblblblblo..", "..oblblblblblo..", "..oblblblblblo..",
               "..oblblblblblo..", "..oblblblblblo..", "..oblblblblblo..", "...olololololo..", "...ol.l.l.l.lo..", "....l.l.l.l.l...",
               "....l.l.l.l.....", "................", "................", "................"],
    'antler': ["..o.......o.....", "..ao.....oa.....", "...ao...oa......", "...ao..oa...o...", "....aooa...oa...", "....aaaa..oa....",
               ".....aaaooa.....", ".....aaaaa......", "......aaa.......", "......aaa.......", ".....aaga.......", ".....aaga.......",
               "....aaga........", "....aga.........", "....oo..........", "................"],
    'scale': ["................", "......oooo......", ".....obbbbo.....", "....obllbbbo....", "...obllgbbbbo...", "...oblggbbbbo...",
              "..obbggbbbbbbo..", "..obbbbbbbbbbo..", "..obbbbbbbbbbo..", "...obbbbbbbbo...", "...obbbbbbbbo...", "....obbbbbbo....",
              ".....obbbbo.....", "......oooo......", "................", "................"],
    'carapace': ["................", "................", ".....oooooo.....", "...ooblllbboo...", "..obllllbbbbbo..", ".obllbbbobbbbbo.",
                 ".oblbbbbobbbbbo.", "obbbbbbbobbbbbbo", "obbbbbbbobbbbbbo", "oaaaaaaaoaaaaaao", ".oooooooooooooo.", "................",
                 "................", "................", "................", "................"],
    'cloth': ["................", "..oooooooooooo..", "..obbbbbbbbbbo..", "..obbbbbbbbbbo..", "..obbgbbbbgbbo..", "..obbbgbbgbbbo..",
              "..obbbbggbbbbo..", "..obbbgbbgbbbo..", "..obbgbbbbgbbo..", "..obbbbbbbbbbo..", "..oblbbbbbbblo..", "..obbbbbbbbbbo..",
              "..oooooooooooo..", "................", "................", "................"],
    'heartwood': ["................", "......oooo......", "....oobbbboo....", "...obbaaaabbo...", "..obaabbbbaabo..", "..obabbggbbabo..",
                  ".obabbgggbbabo..", ".obabbgggbbabo..", "..obabbggbbabo..", "..obaabbbbaabo..", "...obbaaaabbo...", "....oobbbboo....",
                  "......oooo......", "................", "................", "................"],
    'pelt': ["................", "...a........a...", "..oao......oao..", "..obbooooooobbo.", "...obbbbbbbbbo..", "...oblbbbbbbbo..",
             "..obblbbbbbbbbo.", "..obbbbbbbbbbbo.", "..obbbbbbbbbbbo.", "...obbbbbbbbbo..", "...obbbbbbbbbo..", "..obbo....obbo..",
             "..oao......oao..", "...a........a...", "................", "................"],
    'key': ["................", "....oooo........", "...obbbbo.......", "..obo..obo......", "..obo..obo......", "..obo..obo......",
            "...obbbbo.......", "....obbo........", ".....obo........", ".....obo........", ".....obboo......", ".....obbbo......",
            ".....obo........", ".....obboo......", ".....ogggo......", "......ooo......."],
    'chest': ["................", "...oo......oo...", "..obbooooooobbo.", "..obbbbbbbbbbbo.", "...obbllllbbbo..", "...oblbbbblbbo..",
              "...obbbggbbbbo..", "...obbbbbbbbbo..", "...obbbggbbbbo..", "...obbbbbbbbbo..", "...obbbbbbbbbo..", "...oaaaaaaaaao..",
              "...ooooooooooo..", "................", "................", "................"],
    'helm': ["................", "................", ".....oooooo.....", "....obbbbbbo....", "...obllbbbbbo...", "..obbbbbbbbbbo..",
             "..obbooooooobbo.", "..obo.g..g.obo..", "..obo......obo..", "..obo......obo..", "..obbo....obbo..", "...obbo..obbo...",
             "....ooo..ooo....", "................", "................", "................"],
    'boots': ["................", "................", "................", "...oooo..oooo...", "...obbo..obbo...", "...obbo..obbo...",
              "...obbo..obbo...", "...obbo..obbo...", "...oblo..oblo...", "..obbbo.obbbo...", ".obbbbooobbbbo..", ".oaaaaoooaaaao..",
              ".oooooo.oooooo..", "................", "................", "................"],
}

# the bow frames: limbs of antler, a string ('s')
BOW = ["..........aaa...", ".........aa.s...", "........aa..s...", ".......aa...s...", "......aa....s...", ".....aa.....s...",
       "....aa......s...", "...ag.......s...", "...ag.......s...", "....aa......s...", ".....aa.....s...", "......aa....s...",
       ".......aa...s...", "........aa..s...", ".........aa.s...", "..........aaa..."]


def icon(mask, base, dark, light, glow, accent):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    rnd = random.Random(sum(map(ord, ''.join(mask))))
    pal = {'o': dark, 'b': base, 'l': light, 'g': glow, 'a': accent, 's': (230, 230, 230)}
    for y, row in enumerate(mask):
        for x, ch in enumerate(row):
            if ch in pal:
                img.putpixel((x, y), noisy(pal[ch], rnd, 0.05 if ch != 'o' else 0.0) + (255,))
    return img


def bow_frame(pull):
    rows = [list(r) for r in BOW]
    if pull > 0:  # the string drawn back, an arrow on it
        for y in range(16):
            for x in range(16):
                if rows[y][x] == 's':
                    rows[y][x] = '.'
        for y in range(1, 15):
            off = int(round((1 - abs(y - 7.5) / 7.5) * (pull * 2)))
            rows[y][12 - off] = 's'
        for x in range(1, 12 - pull * 2):
            rows[7][x] = 'o' if x < 3 else 'b'
        rows[7][0] = 'g'
    return [''.join(r) for r in rows]


# ---- blocks --------------------------------------------------------------------------------------------------------

VAULTS = {  # dungeon: brick base, mortar, glow
    'reliquary': ((120, 170, 210), (70, 110, 150), (190, 240, 255)),
    'lodestone_vault': ((86, 88, 100), (48, 50, 58), (130, 180, 240)),
    'barrow': ((128, 128, 122), (78, 78, 74), (150, 200, 240)),
    'flare_bunker': ((150, 140, 128), (96, 88, 80), (255, 130, 50)),
    'hollow_vault': ((112, 104, 96), (62, 58, 54), (200, 220, 255)),
}


def brick(base, mortar, glow, seed):
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            row = y // 4
            off = 4 if row % 2 else 0
            m = y % 4 == 3 or (x + off) % 8 == 7
            c = noisy(mortar if m else base, rnd, 0.06)
            if not m and rnd.random() < 0.02:
                c = glow
            img.putpixel((x, y), c + (255,))
    return img


def treasure(base, mortar, glow, seed):
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    wood = (110, 78, 46)
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            band = y in (5, 6)
            c = mortar if edge else base if band else noisy(wood, rnd, 0.08)
            if 6 <= x <= 9 and 4 <= y <= 8:
                c = shade(base, 0.6) if (x in (6, 9) or y in (4, 8)) else glow
            img.putpixel((x, y), noisy(c, rnd, 0.04) + (255,))
    return img


def lamp():
    rnd = random.Random(77)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            frame = x in (0, 15) or y in (0, 15) or x in (7, 8) or y in (7, 8)
            c = (196, 186, 176) if frame else mix((255, 236, 180), (255, 255, 230), rnd.random() * 0.5)
            img.putpixel((x, y), noisy(c, rnd, 0.04) + (255,))
    return img


# ---- armour --------------------------------------------------------------------------------------------------------

def armour(kind):
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    rnd = random.Random(sum(map(ord, kind)))
    if kind == 'aurora_scale_cloak':
        base, edge, glow = (64, 42, 96), (30, 20, 50), (80, 236, 160)
        boxes = [(16, 16, 8, 12, 4), (40, 16, 4, 12, 4)]
    elif kind == 'wights_hood':
        base, edge, glow = (142, 142, 136), (64, 64, 68), (150, 210, 255)
        boxes = [(0, 0, 8, 8, 8)]
    else:
        base, edge, glow = (182, 62, 30), (108, 30, 16), (255, 172, 64)
        boxes = [(0, 16, 4, 12, 4)]
    for (u, v, w, h, d) in boxes:
        for face, (fx, fy, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    if kind == 'flare_pelt_boots' and face != 'top' and face != 'bottom' and y < fh - 5:
                        continue  # boots: the lower part only
                    if kind == 'wights_hood' and face == 'front' and 1 <= x <= fw - 2 and 2 <= y <= fh - 1:
                        continue  # the face stays open
                    c = noisy(base, rnd, 0.08)
                    if (x in (0, fw - 1)) or y in (0, fh - 1):
                        c = edge
                    elif rnd.random() < 0.05:
                        c = glow
                    elif kind == 'aurora_scale_cloak' and (x + y // 2) % 3 == 0:
                        c = mix(c, glow, 0.3)
                    img.putpixel((fx + x, fy + y), c + (255,))
    return img


def main():
    out = {'entity': os.path.join(TEX, 'entity', 'boss'), 'items': os.path.join(TEX, 'items', 'boss'),
           'armor': os.path.join(TEX, 'models', 'armor'), 'vault': os.path.join(TEX, 'blocks', 'vault'),
           'planet': os.path.join(TEX, 'blocks', 'planet')}
    for p in out.values():
        os.makedirs(p, exist_ok=True)
    made = []
    for k in BOSSES:
        im = skin(k)
        im.save(os.path.join(out['entity'], k + '.png'))
        made.append(('entity/boss/' + k, im))

    def save_icon(name, im):
        im.save(os.path.join(out['items'], name + '.png'))
        made.append(('items/boss/' + name, im))

    # the charms
    save_icon('salt_ward', icon(MASKS['ring'], (226, 222, 210), (120, 112, 104), (255, 255, 250), (255, 232, 160), (236, 196, 204)))
    save_icon('leviathans_lantern', icon(MASKS['lantern'], (176, 196, 210), (60, 74, 86), (230, 250, 255), (120, 236, 255), (200, 210, 220)))
    save_icon('lodestone_pendant', icon(MASKS['amulet'], (108, 114, 126), (40, 42, 50), (170, 190, 220), (124, 164, 214), (200, 200, 210)))
    save_icon('heartwood_charm', icon(MASKS['charm'], (96, 40, 38), (30, 18, 16), (150, 80, 70), (255, 86, 52), (200, 180, 120)))
    save_icon('drift_scale_belt', icon(MASKS['belt'], (122, 112, 102), (50, 46, 42), (172, 162, 142), (200, 222, 255), (210, 190, 120)))
    # the trophies
    save_icon('brine_heart', icon(MASKS['heart'], (236, 196, 204), (130, 100, 104), (255, 240, 240), (255, 232, 160), (255, 255, 255)))
    save_icon('leviathan_baleen', icon(MASKS['baleen'], (208, 218, 224), (110, 124, 136), (240, 248, 250), (120, 236, 255), (176, 196, 210)))
    save_icon('rime_antler', icon(MASKS['antler'], (168, 238, 255), (88, 118, 148), (230, 255, 255), (224, 255, 255), (168, 238, 255)))
    save_icon('aurora_scale', icon(MASKS['scale'], (64, 42, 96), (24, 16, 40), (120, 90, 170), (80, 236, 160), (204, 128, 255)))
    save_icon('lodestone_carapace', icon(MASKS['carapace'], (108, 114, 126), (44, 46, 54), (124, 164, 214), (214, 104, 70), (80, 84, 96)))
    save_icon('rune_cloth', icon(MASKS['cloth'], (142, 142, 136), (64, 64, 68), (180, 180, 174), (150, 210, 255), (100, 100, 100)))
    save_icon('elder_heartwood', icon(MASKS['heartwood'], (70, 50, 40), (22, 16, 15), (110, 80, 60), (255, 86, 52), (40, 30, 26)))
    save_icon('flare_pelt', icon(MASKS['pelt'], (182, 62, 30), (90, 26, 14), (220, 110, 50), (255, 228, 90), (255, 172, 64)))
    save_icon('drift_scale', icon(MASKS['scale'], (122, 112, 102), (60, 54, 48), (172, 162, 142), (200, 222, 255), (150, 140, 130)))
    # the keys
    for name, (base, mortar, glow) in zip(['reliquary_key', 'lodestone_vault_key', 'barrow_key', 'bunker_key', 'hollow_vault_key'], VAULTS.values()):
        save_icon(name, icon(MASKS['key'], shade(base, 1.2), shade(mortar, 0.6), base, glow, base))
    # the gear
    for i in range(4):
        save_icon('rime_antler_bow' + ('' if i == 0 else '_pull_%d' % (i - 1)),
                  icon(bow_frame(i), (110, 78, 46), (80, 60, 40), (200, 200, 200), (224, 255, 255), (168, 238, 255)))
    save_icon('aurora_scale_cloak', icon(MASKS['chest'], (64, 42, 96), (24, 16, 40), (120, 90, 170), (80, 236, 160), (204, 128, 255)))
    save_icon('wights_hood', icon(MASKS['helm'], (142, 142, 136), (54, 54, 58), (180, 180, 174), (150, 210, 255), (100, 100, 100)))
    save_icon('flare_pelt_boots', icon(MASKS['boots'], (182, 62, 30), (90, 26, 14), (220, 110, 50), (255, 228, 90), (255, 172, 64)))
    for k in ('aurora_scale_cloak', 'wights_hood', 'flare_pelt_boots'):
        im = armour(k)
        im.save(os.path.join(out['armor'], k + '.png'))
        made.append(('models/armor/' + k, im))
    for i, (name, (base, mortar, glow)) in enumerate(VAULTS.items()):
        b = brick(base, mortar, glow, 900 + i)
        b.save(os.path.join(out['vault'], 'vault_brick_' + name + '.png'))
        t = treasure(base, mortar, glow, 950 + i)
        t.save(os.path.join(out['vault'], 'vault_treasure_' + name + '.png'))
        made += [('blocks/vault/vault_brick_' + name, b), ('blocks/vault/vault_treasure_' + name, t)]
    lp = lamp()
    lp.save(os.path.join(out['planet'], 'saltdelver_lamp.png'))
    made.append(('blocks/planet/saltdelver_lamp', lp))
    print('made', len(made), 'textures')
    if '--preview' in sys.argv:
        cols, cell = 8, 136
        rows = (len(made) + cols - 1) // cols
        sheet = Image.new('RGBA', (cols * cell, rows * cell), (40, 40, 44, 255))
        for i, (n, im) in enumerate(made):
            s = 128 // max(im.size) * 1 if max(im.size) > 16 else 8
            big = im.resize((im.size[0] * max(1, 128 // im.size[0]), im.size[1] * max(1, 128 // im.size[0])), Image.NEAREST)
            sheet.paste(big, ((i % cols) * cell + 4, (i // cols) * cell + 4), big)
        sheet.save(os.path.join(ROOT, 'docs', 'boss-art-preview.png'))


if __name__ == '__main__':
    main()
