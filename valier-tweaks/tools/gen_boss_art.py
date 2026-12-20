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
    # 2.11.0: band II
    'brimstone_behemoth': ('QUAD', (200, 180, 60), (90, 60, 20), (255, 120, 30), (255, 200, 60)),
    'plume_wraith': ('BIPED', (120, 116, 110), (60, 58, 56), (230, 220, 120), (255, 240, 150)),
    'scarp_basilisk': ('QUAD', (128, 112, 96), (70, 60, 50), (210, 170, 60), (255, 210, 80)),
    'mirror_wraith': ('BIPED', (210, 214, 220), (130, 134, 140), (255, 250, 220), (255, 255, 255)),
    'dome_tortoise': ('BEETLE', (70, 66, 64), (36, 34, 32), (180, 80, 40), (255, 120, 40)),
    'acid_wyrm': ('SERPENT', (170, 190, 60), (90, 110, 30), (220, 240, 90), (240, 255, 120)),
    'cinderbloom_queen': ('TREE', (150, 40, 30), (70, 20, 15), (255, 140, 40), (255, 210, 90)),
    'plume_serpent': ('SERPENT', (200, 230, 245), (110, 150, 180), (230, 250, 255), (180, 240, 255)),
    'deep_mother': ('TREE', (60, 80, 140), (30, 40, 80), (120, 200, 230), (160, 255, 240)),
    'methane_kraken': ('SERPENT', (60, 50, 40), (30, 24, 20), (150, 110, 50), (240, 170, 60)),
    'amber_sleeper': ('BEETLE', (190, 130, 40), (110, 70, 20), (240, 190, 80), (255, 220, 120)),
    'cryovolcano_drake': ('QUAD', (150, 150, 160), (80, 80, 96), (200, 230, 250), (220, 250, 255)),
    'duskcap_shambler': ('TREE', (110, 60, 140), (50, 26, 70), (170, 110, 200), (220, 170, 255)),
    'crown_warden': ('GOLEM', (130, 70, 170), (60, 30, 90), (200, 140, 240), (240, 200, 255)),
    'cliff_hunter': ('QUAD', (120, 124, 136), (60, 62, 70), (170, 176, 190), (200, 160, 255)),
    'red_eyed_stalker': ('QUAD', (34, 30, 32), (14, 12, 13), (80, 30, 30), (255, 40, 40)),
    'nightroot_heart': ('TREE', (30, 30, 40), (12, 12, 18), (40, 60, 110), (90, 170, 255)),
    'geyser_titan': ('GOLEM', (190, 200, 220), (60, 60, 80), (40, 40, 60), (200, 240, 255)),
    'starfallen': ('BIPED', (220, 220, 190), (120, 120, 100), (255, 250, 200), (255, 255, 230)),
    'sunwarden': ('GOLEM', (180, 130, 60), (100, 70, 30), (240, 190, 90), (255, 240, 160)),
    'stormcaller': ('SERPENT', (190, 200, 70), (100, 110, 30), (230, 240, 140), (200, 220, 255)),
    'haze_colossus': ('GOLEM', (200, 140, 50), (120, 80, 30), (230, 210, 160), (255, 180, 80)),
    'gloam_lich': ('BIPED', (70, 50, 90), (30, 20, 40), (150, 120, 180), (200, 160, 255)),
    'seamstress': ('BIPED', (140, 140, 150), (70, 70, 80), (180, 160, 220), (190, 130, 255)),
    'cinder_smith': ('GOLEM', (70, 64, 60), (34, 30, 28), (160, 80, 40), (255, 130, 40)),
    'retrograde': ('GOLEM', (240, 170, 200), (60, 30, 60), (250, 200, 220), (255, 220, 240)),
    # 2.12.0: band III
    'barrow_king': ('BIPED', (200, 210, 225), (90, 96, 110), (150, 200, 240), (200, 236, 255)),
    'heart_warden': ('GOLEM', (230, 226, 210), (150, 160, 180), (120, 190, 240), (220, 245, 255)),
    'hatchling': ('QUAD', (176, 150, 110), (100, 84, 60), (220, 190, 130), (255, 220, 120)),
    'prism_wyrm': ('SERPENT', (220, 230, 250), (150, 160, 210), (240, 200, 255), (255, 255, 255)),
    'twin_sun_phoenix': ('SERPENT', (240, 150, 40), (180, 60, 20), (255, 220, 90), (255, 250, 200)),
    'firethorn_behemoth': ('QUAD', (90, 50, 30), (40, 24, 14), (230, 90, 30), (255, 160, 40)),
    'glare_stalker': ('QUAD', (210, 225, 240), (150, 170, 200), (240, 248, 255), (255, 255, 255)),
    'abyss_leviathan': ('SERPENT', (40, 30, 70), (16, 12, 30), (80, 70, 140), (140, 220, 255)),
    'storm_gull': ('SERPENT', (150, 156, 166), (80, 84, 92), (230, 232, 236), (210, 230, 255)),
    'fog_leviathan': ('SERPENT', (150, 166, 160), (90, 100, 98), (200, 214, 210), (230, 240, 240)),
    'stone_shepherd': ('BIPED', (30, 28, 36), (12, 12, 16), (70, 60, 90), (190, 130, 255)),
    'nestmother': ('QUAD', (160, 70, 56), (90, 36, 28), (232, 220, 220), (255, 200, 180)),
    'spinning_sentinel': ('GOLEM', (200, 220, 240), (120, 140, 170), (240, 250, 255), (255, 255, 255)),
    'old_wyrm': ('QUAD', (170, 100, 50), (70, 40, 20), (230, 150, 70), (255, 140, 40)),
    'pressed_giant': ('GOLEM', (140, 110, 70), (80, 62, 40), (190, 160, 110), (90, 230, 210)),
    'green_eyed_warden': ('BIPED', (30, 28, 36), (12, 12, 16), (50, 60, 50), (80, 230, 110)),
    'shattered_choir': ('BIPED', (200, 190, 240), (130, 120, 190), (240, 220, 255), (255, 240, 255)),
    'tidelord': ('BEETLE', (60, 100, 96), (30, 50, 48), (230, 120, 140), (120, 230, 210)),
    # 2.13.0: Amun-Ra
    'orchard_stag': ('QUAD', (220, 210, 180), (130, 110, 80), (240, 200, 90), (255, 230, 150)),
    'garden_serpent': ('SERPENT', (40, 160, 90), (20, 80, 44), (120, 220, 140), (200, 255, 200)),
    'starseed_sentinel': ('TREE', (130, 110, 80), (70, 56, 40), (230, 236, 250), (255, 255, 255)),
    'porcodon_bull': ('QUAD', (120, 100, 110), (60, 50, 56), (48, 64, 64), (200, 240, 120)),
    'breathing_tree': ('TREE', (60, 110, 100), (30, 60, 54), (80, 200, 180), (160, 255, 230)),
    'dust_devil': ('GOLEM', (40, 38, 44), (16, 16, 20), (80, 80, 90), (120, 190, 255)),
    'obsidian_sphinx': ('QUAD', (24, 18, 34), (10, 8, 14), (230, 180, 60), (255, 220, 100)),
    'lava_delta_wyrm': ('SERPENT', (30, 20, 24), (12, 8, 10), (230, 90, 30), (255, 160, 50)),
    'lantern_mother': ('GOLEM', (230, 180, 60), (150, 100, 20), (255, 230, 140), (255, 250, 200)),
    'ice_breaker': ('SERPENT', (130, 150, 170), (60, 70, 90), (220, 236, 250), (200, 240, 255)),
    'eyeless_deep': ('SERPENT', (210, 206, 196), (120, 116, 110), (240, 236, 230), (250, 250, 250)),
    'last_archivist': ('GOLEM', (230, 228, 220), (150, 146, 136), (230, 190, 70), (255, 230, 140)),
    'hive_queen': ('BEETLE', (200, 130, 30), (110, 64, 10), (250, 200, 90), (220, 255, 120)),
    'gatekeeper': ('BIPED', (40, 44, 52), (14, 16, 20), (10, 12, 20), (120, 190, 255)),
    'pale_abbot': ('BIPED', (226, 220, 210), (150, 144, 136), (240, 236, 230), (200, 255, 240)),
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
    # 2.11.0: band II
    'sunken_observatory': ((150, 120, 80), (90, 70, 46), (255, 220, 120)),
    'storm_temple': ((70, 68, 66), (36, 34, 32), (220, 240, 120)),
    'lantern_temple': ((170, 110, 50), (100, 60, 26), (255, 200, 90)),
    'starless_crypt': ((52, 44, 62), (26, 22, 32), (170, 130, 230)),
    'seam_vault': ((120, 122, 134), (70, 70, 80), (190, 140, 255)),
    'ember_forge': ((130, 60, 50), (70, 30, 26), (255, 120, 50)),
    'backward_spire': ((236, 186, 206), (170, 120, 150), (255, 240, 250)),
    # 2.12.0: band III
    'egg_vault': ((176, 150, 110), (110, 90, 64), (255, 220, 120)),
    'spindle': ((200, 220, 240), (130, 150, 180), (255, 255, 255)),
    'ember_hoard': ((170, 130, 50), (90, 60, 26), (255, 150, 40)),
    'pressure_vault': ((120, 104, 80), (70, 60, 46), (90, 230, 210)),
    'watchers_hall': ((30, 28, 36), (12, 12, 16), (80, 230, 110)),
    'refraction_halls': ((190, 200, 240), (120, 130, 190), (240, 180, 255)),
    'sunken_city': ((70, 96, 88), (36, 52, 48), (120, 230, 210)),
    # 2.13.0: Amun-Ra
    'archive_beneath': ((226, 224, 216), (150, 148, 140), (230, 190, 70)),
    'hive_depths': ((60, 56, 50), (30, 28, 24), (230, 160, 40)),
    'gate_below': ((40, 44, 52), (14, 16, 20), (120, 190, 255)),
    'drowned_reliquary': ((150, 110, 80), (90, 64, 46), (220, 120, 150)),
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
    elif kind == 'dome_scute_plate':  # 2.11.0
        base, edge, glow = (70, 66, 64), (36, 34, 32), (255, 120, 40)
        boxes = [(16, 16, 8, 12, 4), (40, 16, 4, 12, 4)]
    elif kind == 'crown_shard_helm':
        base, edge, glow = (130, 70, 170), (60, 30, 90), (240, 200, 255)
        boxes = [(0, 0, 8, 8, 8)]
    elif kind == 'geyser_boots':
        base, edge, glow = (190, 200, 220), (60, 60, 80), (200, 240, 255)
        boxes = [(0, 16, 4, 12, 4)]
    elif kind == 'barrow_crown':  # 2.12.0
        base, edge, glow = (200, 210, 225), (90, 96, 110), (150, 200, 240)
        boxes = [(0, 0, 8, 8, 8)]
    elif kind == 'thornhide_plate':
        base, edge, glow = (90, 50, 30), (40, 24, 14), (255, 160, 40)
        boxes = [(16, 16, 8, 12, 4), (40, 16, 4, 12, 4)]
    elif kind == 'storm_feather_boots':
        base, edge, glow = (150, 156, 166), (80, 84, 92), (210, 230, 255)
        boxes = [(0, 16, 4, 12, 4)]
    elif kind == 'gold_antler_crown':  # 2.13.0
        base, edge, glow = (230, 190, 80), (130, 100, 30), (255, 240, 180)
        boxes = [(0, 0, 8, 8, 8)]
    elif kind == 'serpent_scale_boots':
        base, edge, glow = (40, 160, 90), (20, 80, 44), (200, 255, 200)
        boxes = [(0, 16, 4, 12, 4)]
    elif kind == 'living_bark_vest':
        base, edge, glow = (60, 110, 100), (30, 60, 54), (160, 255, 230)
        boxes = [(16, 16, 8, 12, 4), (40, 16, 4, 12, 4)]
    elif kind == 'glass_scale_plate':
        base, edge, glow = (30, 20, 24), (12, 8, 10), (255, 160, 50)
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
                    if kind in ('flare_pelt_boots', 'geyser_boots', 'storm_feather_boots', 'serpent_scale_boots') and face != 'top' and face != 'bottom' and y < fh - 5:
                        continue  # boots: the lower part only
                    if kind in ('wights_hood', 'crown_shard_helm', 'barrow_crown', 'gold_antler_crown') and face == 'front' and 1 <= x <= fw - 2 and 2 <= y <= fh - 1:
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


# ---- 2.11.0: drawn masks (filled shapes, outlined automatically) ----------------------------------------------------


def drawn(paint):
    g = [['.'] * 16 for _ in range(16)]

    def put(x, y, ch):
        if 0 <= x < 16 and 0 <= y < 16:
            g[y][x] = ch
    paint(put)
    out = [r[:] for r in g]
    for y in range(16):
        for x in range(16):
            if g[y][x] == '.' and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and g[y + dy][x + dx] not in '.o'
                                      for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out[y][x] = 'o'
    return [''.join(r) for r in out]


def m_sword(length, thick=True):
    def p(put):
        x0, y0 = 13, 2
        for i in range(length):
            put(x0 - i, y0 + i, 'l')
            if thick:
                put(x0 - i + 1, y0 + i, 'b')
        ex, ey = x0 - length + 1, y0 + length - 1
        for k in (1, 2):
            put(ex - k, ey - k, 'a')
            put(ex + k, ey + k, 'a')
        put(ex - 1, ey + 1, 'b')
        put(ex - 2, ey + 2, 'b')
        put(ex - 3, ey + 3, 'g')
    return drawn(p)


def m_spear():
    def p(put):
        for i in range(10):
            put(2 + i, 13 - i, 'b')
        for (x, y) in ((12, 3), (13, 2), (12, 2), (13, 3), (14, 1), (11, 3), (12, 4), (13, 1), (14, 2)):
            put(x, y, 'l')
        put(10, 5, 'a')
        put(9, 6, 'g')
    return drawn(p)


def m_circle(r, fill, cx=7.5, cy=7.5, extra=None):
    def p(put):
        for y in range(16):
            for x in range(16):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                if d <= r:
                    put(x, y, fill(x, y, d))
        if extra:
            extra(put)
    return drawn(p)


MASKS2 = {
    'gloves': drawn(lambda put: [put(x, y, 'b' if y < 10 else 'a') for y in range(2, 13) for x in range(4, 11)
                                 if not (y < 5 and x % 2 == 1) and not (y >= 10 and x in (4, 10))] + [put(11, 6, 'b'), put(11, 7, 'b'), put(6, 7, 'l'),
                                                                                                       put(7, 11, 'g')]),
    'compass': m_circle(6.2, lambda x, y, d: 'a' if d > 5 else 'l', extra=lambda put: [put(7, y, 'g') for y in range(3, 8)] + [put(8, y, 'b') for y in range(8, 13)]),
    'eye': m_circle(6.5, lambda x, y, d: 'o' if d < 1.2 else 'g' if d < 3 else 'l' if abs(y - 7.5) < 4 else '.'),
    'seed': drawn(lambda put: [put(x, y, 'l' if (x - 6) ** 2 + (y - 6) ** 2 < 3 else 'g' if (x, y) == (9, 10) else 'b') for y in range(3, 14)
                               for x in range(4, 12) if ((x - 7.5) / 3.6) ** 2 + ((y - 8) / 5.2) ** 2 <= 1]),
    'star': drawn(lambda put: [put(x, y, 'g' if abs(x - 7.5) + abs(y - 7.5) < 3 else 'l') for y in range(16) for x in range(16)
                               if abs(x - 7.5) + abs(y - 7.5) < 3.5 or (abs(x - 7.5) < 1 and abs(y - 7.5) < 7) or (abs(y - 7.5) < 1 and abs(x - 7.5) < 7)]),
    'tooth': drawn(lambda put: [put(x, y, 'l' if x < 8 else 'b') for y in range(2, 15) for x in range(16) if abs(x - 7.5 - (y - 8) * 0.15) <= (14 - y) * 0.3]),
    'shard': drawn(lambda put: [put(x, y, 'g' if abs(x - 7.5) < 1 and y > 4 else 'l' if x < 8 else 'b') for y in range(1, 15) for x in range(16)
                                if abs(x - 7.5) <= 4 - abs(y - 8) * 0.55]),
    'claw': drawn(lambda put: [put(x, y, 'l' if y < 6 else 'b') for k in range(3) for t in range(10) for (x, y) in
                               [(3 + k * 4 + (1 if t > 6 else 0) + (1 if t > 8 else 0), 13 - t)]]),
    'core': m_circle(5.5, lambda x, y, d: 'g' if d < 2.2 else 'b', extra=lambda put: [put(i, 15 - i if i < 3 else i, 'a') for i in range(3)]
                     + [put(13 + i, 2 - i, 'a') for i in range(3)] + [put(2, 2, 'a'), put(13, 13, 'a')]),
    'ash': drawn(lambda put: [put(x, y, 'l' if (x * 7 + y * 3) % 11 == 0 else 'b') for y in range(6, 14) for x in range(16) if abs(x - 7.5) <= (y - 5) * 0.9]),
    'cap': drawn(lambda put: [put(x, y, 'l' if (x + y) % 5 == 0 else 'b') for y in range(3, 9) for x in range(16) if ((x - 7.5) / 6.5) ** 2 + ((y - 8.5) / 5.5) ** 2 <= 1]
                 + [put(x, y, 'a') for y in range(9, 14) for x in (7, 8)]),
}


def lamp2(frame, light, seed):
    rnd = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            fr = x in (0, 15) or y in (0, 15) or (x in (7, 8) and y in (0, 1, 14, 15)) or (y in (7, 8) and x in (0, 1, 14, 15))
            c = frame if fr else mix(light, (255, 255, 235), rnd.random() * 0.4)
            img.putpixel((x, y), noisy(c, rnd, 0.05) + (255,))
    return img


def statue():
    rnd = random.Random(4711)
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            c = noisy((190, 130, 40), rnd, 0.06)
            if x in (0, 15) or y in (0, 15):
                c = (110, 70, 20)
            elif 5 <= x <= 10 and 3 <= y <= 12 and abs(x - 7.5) <= 2.5 - abs(y - 7.5) * 0.15:
                c = mix(c, (255, 220, 120), 0.5)
            img.putpixel((x, y), c + (255,))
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
    # 2.11.0: band II's charms, trophies, keys, gear and blocks
    M = dict(MASKS, **MASKS2)
    for name, mask, base, dark, light, glow, accent in [
        ('ash_veil', 'charm', (120, 116, 110), (50, 48, 46), (200, 196, 190), (255, 200, 90), (230, 220, 120)),
        ('mirror_amulet', 'amulet', (210, 214, 220), (110, 114, 120), (255, 255, 255), (255, 250, 210), (230, 200, 120)),
        ('deep_pearl', 'amulet', (120, 200, 230), (40, 60, 110), (220, 250, 255), (160, 255, 240), (200, 200, 210)),
        ('krakens_grip', 'gloves', (60, 50, 40), (26, 20, 16), (120, 96, 70), (240, 170, 60), (150, 110, 50)),
        ('frostheart_charm', 'charm', (150, 150, 160), (70, 70, 86), (220, 240, 255), (200, 240, 255), (200, 230, 250)),
        ('shamblers_censer', 'lantern', (110, 60, 140), (40, 20, 56), (170, 110, 200), (220, 170, 255), (150, 140, 120)),
        ('cliff_claw_gauntlets', 'gloves', (120, 124, 136), (50, 52, 60), (170, 176, 190), (200, 160, 255), (90, 94, 104)),
        ('stalkers_eye', 'eye', (80, 30, 30), (14, 12, 13), (60, 54, 56), (255, 40, 40), (255, 40, 40)),
        ('brimstone_heart', 'heart', (200, 180, 60), (90, 60, 20), (255, 230, 120), (255, 120, 30), (255, 200, 60)),
        ('wraith_ash', 'ash', (120, 116, 110), (60, 58, 56), (200, 196, 190), (230, 220, 120), (90, 88, 86)),
        ('basilisk_eye', 'eye', (128, 112, 96), (40, 30, 24), (220, 200, 160), (255, 210, 80), (210, 170, 60)),
        ('mirror_shard', 'shard', (200, 206, 214), (110, 114, 120), (255, 255, 255), (255, 250, 220), (230, 230, 230)),
        ('dome_scute', 'carapace', (70, 66, 64), (30, 28, 26), (120, 110, 100), (255, 120, 40), (180, 80, 40)),
        ('acid_wyrm_tooth', 'tooth', (170, 190, 60), (70, 90, 20), (230, 245, 160), (240, 255, 120), (170, 190, 60)),
        ('queens_seed', 'seed', (150, 40, 30), (60, 16, 12), (255, 140, 40), (255, 210, 90), (200, 80, 40)),
        ('plume_coil', 'scale', (200, 230, 245), (90, 130, 160), (240, 250, 255), (180, 240, 255), (160, 200, 220)),
        ('glow_tendril', 'baleen', (60, 80, 140), (24, 34, 70), (120, 200, 230), (160, 255, 240), (60, 80, 140)),
        ('kraken_beak', 'tooth', (60, 50, 40), (20, 16, 12), (150, 110, 50), (240, 170, 60), (60, 50, 40)),
        ('sleepers_amber', 'shard', (200, 140, 40), (110, 70, 20), (250, 200, 90), (255, 230, 140), (190, 130, 40)),
        ('drake_frostheart', 'heart', (180, 210, 235), (70, 80, 100), (240, 250, 255), (200, 240, 255), (220, 250, 255)),
        ('shambler_cap', 'cap', (110, 60, 140), (44, 22, 60), (220, 170, 255), (220, 170, 255), (170, 150, 120)),
        ('crown_shard', 'shard', (130, 70, 170), (60, 30, 90), (200, 140, 240), (240, 200, 255), (130, 70, 170)),
        ('cliff_claw', 'claw', (120, 124, 136), (50, 52, 60), (200, 200, 210), (200, 160, 255), (120, 124, 136)),
        ('stalker_eye', 'eye', (40, 34, 36), (10, 8, 9), (90, 40, 40), (255, 40, 40), (255, 40, 40)),
        ('nightroot_core', 'core', (30, 30, 40), (10, 10, 14), (60, 80, 130), (90, 170, 255), (40, 36, 34)),
        ('titans_frost', 'scale', (190, 200, 220), (40, 40, 60), (240, 245, 255), (200, 240, 255), (60, 60, 80)),
        ('fallen_star', 'star', (220, 220, 190), (110, 110, 90), (255, 250, 200), (255, 255, 230), (220, 220, 190)),
        ('star_compass', 'compass', (220, 220, 190), (90, 80, 60), (250, 245, 220), (255, 80, 60), (180, 150, 90)),
    ]:
        save_icon(name, icon(M[mask], base, dark, light, glow, accent))
    for name, (base, mortar, glow) in zip(['observatory_key', 'storm_temple_key', 'lantern_temple_key', 'starless_crypt_key', 'seam_vault_key',
                                           'ember_forge_key', 'backward_spire_key', 'egg_vault_key', 'spindle_key', 'ember_hoard_key',
                                           'pressure_vault_key', 'watchers_hall_key', 'refraction_halls_key', 'sunken_city_key',
                                           'archive_beneath_key', 'hive_depths_key', 'gate_below_key', 'drowned_reliquary_key'], list(VAULTS.values())[5:]):
        save_icon(name, icon(MASKS['key'], shade(base, 1.2), shade(mortar, 0.6), base, glow, base))
    save_icon('brimstone_maul', icon(m_sword(8), (90, 60, 20), (40, 26, 10), (200, 180, 60), (255, 120, 30), (255, 200, 60)))
    save_icon('basilisk_fang_dagger', icon(m_sword(5, False), (128, 112, 96), (50, 40, 30), (230, 220, 190), (255, 210, 80), (210, 170, 60)))
    save_icon('acid_fang', icon(m_sword(9), (110, 130, 40), (50, 60, 16), (220, 240, 90), (240, 255, 120), (90, 110, 30)))
    save_icon('plume_fang_spear', icon(m_spear(), (110, 90, 70), (60, 80, 100), (230, 250, 255), (180, 240, 255), (200, 230, 245)))
    save_icon('dome_scute_plate', icon(MASKS['chest'], (70, 66, 64), (30, 28, 26), (120, 110, 100), (255, 120, 40), (180, 80, 40)))
    save_icon('crown_shard_helm', icon(MASKS['helm'], (130, 70, 170), (50, 24, 76), (200, 140, 240), (240, 200, 255), (130, 70, 170)))
    save_icon('geyser_boots', icon(MASKS['boots'], (190, 200, 220), (60, 60, 80), (240, 245, 255), (200, 240, 255), (60, 60, 80)))
    for i in range(4):
        save_icon('nightroot_bow' + ('' if i == 0 else '_pull_%d' % (i - 1)),
                  icon(bow_frame(i), (30, 30, 40), (60, 80, 130), (200, 200, 200), (90, 170, 255), (40, 60, 110)))
    for name, im in [('cinderbloom_lantern', lamp2((150, 40, 30), (255, 170, 70), 91)), ('amber_lamp', lamp2((150, 100, 30), (255, 210, 110), 92)),
                     ('nightroot_lantern', lamp2((30, 30, 40), (120, 190, 255), 93)), ('star_lantern', lamp2((200, 200, 170), (255, 255, 220), 94)),
                     ('sleeper_statue', statue())]:
        im.save(os.path.join(out['planet'], name + '.png'))
        made.append(('blocks/planet/' + name, im))
    # 2.12.0: band III's charms, trophies, gear and blocks
    for name, mask, base, dark, light, glow, accent in [
        ('heartglass_lens', 'amulet', (120, 190, 240), (40, 70, 110), (230, 250, 255), (220, 245, 255), (200, 200, 210)),
        ('hatchlings_shell_charm', 'charm', (176, 150, 110), (90, 76, 54), (230, 210, 170), (255, 220, 120), (200, 180, 130)),
        ('phoenix_feather', 'charm', (240, 150, 40), (150, 50, 16), (255, 220, 90), (255, 250, 200), (255, 120, 40)),
        ('glare_glass_cloak', 'chest', (210, 225, 240), (120, 140, 170), (250, 252, 255), (255, 255, 255), (190, 210, 240)),
        ('abyss_lantern', 'lantern', (40, 30, 70), (16, 12, 30), (90, 80, 150), (140, 220, 255), (100, 100, 120)),
        ('fog_ray_glider_cape', 'chest', (150, 166, 160), (80, 90, 88), (200, 214, 210), (230, 240, 240), (120, 136, 130)),
        ('barrow_rune', 'shard', (150, 156, 166), (70, 74, 84), (210, 220, 230), (150, 200, 240), (120, 126, 136)),
        ('heartglass_core', 'core', (120, 190, 240), (40, 70, 110), (230, 250, 255), (220, 245, 255), (60, 90, 130)),
        ('egg_shell_shard', 'shard', (176, 150, 110), (90, 76, 54), (230, 210, 170), (255, 220, 120), (176, 150, 110)),
        ('prism_scale', 'scale', (220, 230, 250), (130, 140, 200), (250, 240, 255), (255, 200, 255), (200, 255, 230)),
        ('sunfire_ash', 'ash', (200, 120, 50), (100, 50, 20), (255, 210, 120), (255, 240, 160), (200, 120, 50)),
        ('firethorn_hide', 'pelt', (90, 50, 30), (40, 24, 14), (160, 90, 50), (255, 160, 40), (230, 90, 30)),
        ('glare_lens', 'eye', (210, 225, 240), (120, 140, 170), (250, 252, 255), (255, 255, 255), (210, 225, 240)),
        ('leviathan_lantern_scale', 'scale', (40, 30, 70), (16, 12, 30), (80, 70, 140), (140, 220, 255), (60, 50, 100)),
        ('storm_feather', 'tooth', (150, 156, 166), (70, 74, 84), (230, 232, 236), (210, 230, 255), (150, 156, 166)),
        ('fog_ray_hide', 'pelt', (150, 166, 160), (80, 90, 88), (200, 214, 210), (230, 240, 240), (150, 166, 160)),
        ('shepherd_stone', 'core', (30, 28, 36), (10, 10, 14), (70, 60, 90), (190, 130, 255), (40, 36, 50)),
    ]:
        save_icon(name, icon(M[mask], base, dark, light, glow, accent))
    save_icon('barrow_crown', icon(MASKS['helm'], (200, 210, 225), (70, 76, 90), (240, 245, 255), (150, 200, 240), (200, 210, 225)))
    save_icon('thornhide_plate', icon(MASKS['chest'], (90, 50, 30), (40, 24, 14), (160, 90, 50), (255, 160, 40), (230, 90, 30)))
    save_icon('storm_feather_boots', icon(MASKS['boots'], (150, 156, 166), (70, 74, 84), (230, 232, 236), (210, 230, 255), (150, 156, 166)))
    save_icon('shepherds_crook', icon(m_spear(), (40, 36, 50), (20, 18, 26), (90, 80, 110), (190, 130, 255), (70, 60, 90)))
    # 2.13.0: Amun-Ra's charms, trophies, gear and lamp
    for name, mask, base, dark, light, glow, accent in [
        ('storm_eye_amulet', 'amulet', (40, 38, 44), (16, 16, 20), (90, 90, 100), (120, 190, 255), (160, 160, 170)),
        ('sphinxs_riddle_stone', 'charm', (24, 18, 34), (10, 8, 14), (70, 60, 90), (240, 190, 60), (230, 180, 60)),
        ('lantern_heart', 'lantern', (230, 180, 60), (150, 100, 20), (255, 230, 140), (255, 250, 200), (200, 160, 60)),
        ('pale_pearl', 'charm', (226, 222, 214), (140, 136, 130), (250, 250, 246), (255, 255, 255), (200, 196, 190)),
        ('gold_antler', 'tooth', (230, 190, 80), (130, 100, 30), (255, 230, 150), (255, 240, 180), (230, 190, 80)),
        ('serpent_scale', 'scale', (40, 160, 90), (20, 80, 44), (120, 220, 140), (200, 255, 200), (40, 160, 90)),
        ('heartseed', 'core', (200, 210, 230), (90, 100, 130), (240, 244, 255), (255, 255, 255), (150, 160, 190)),
        ('basalt_tusk', 'tooth', (60, 70, 72), (24, 30, 30), (110, 120, 120), (200, 240, 120), (60, 70, 72)),
        ('living_bark', 'pelt', (60, 110, 100), (30, 60, 54), (100, 160, 140), (160, 255, 230), (60, 110, 100)),
        ('storm_eye_gem', 'eye', (40, 38, 44), (16, 16, 20), (90, 90, 100), (120, 190, 255), (40, 38, 44)),
        ('sphinx_gold_eye', 'eye', (230, 180, 60), (130, 90, 20), (255, 220, 100), (255, 240, 160), (24, 18, 34)),
        ('wyrm_glass_scale', 'scale', (30, 20, 24), (12, 8, 10), (90, 60, 60), (255, 160, 50), (230, 90, 30)),
        ('lantern_string', 'shard', (230, 180, 60), (150, 100, 20), (255, 230, 140), (255, 250, 200), (230, 180, 60)),
    ]:
        save_icon(name, icon(M[mask], base, dark, light, glow, accent))
    save_icon('gold_antler_crown', icon(MASKS['helm'], (230, 190, 80), (130, 100, 30), (255, 230, 150), (255, 240, 180), (230, 190, 80)))
    save_icon('serpent_scale_boots', icon(MASKS['boots'], (40, 160, 90), (20, 80, 44), (120, 220, 140), (200, 255, 200), (40, 160, 90)))
    save_icon('living_bark_vest', icon(MASKS['chest'], (60, 110, 100), (30, 60, 54), (100, 160, 140), (160, 255, 230), (60, 110, 100)))
    save_icon('glass_scale_plate', icon(MASKS['chest'], (30, 20, 24), (12, 8, 10), (90, 60, 60), (255, 160, 50), (230, 90, 30)))
    save_icon('basalt_tusk_spear', icon(m_spear(), (60, 70, 72), (24, 30, 30), (110, 120, 120), (200, 240, 120), (60, 70, 72)))
    save_icon('ice_breaker_horn', icon(m_spear(), (130, 150, 170), (60, 70, 90), (220, 236, 250), (200, 240, 255), (130, 150, 170)))
    for name, im in [('starseed_lamp', lamp2((200, 210, 230), (255, 255, 255), 96))]:
        im.save(os.path.join(out['planet'], name + '.png'))
        made.append(('blocks/planet/' + name, im))
    for name, im in [('prism_lamp', lamp2((190, 200, 240), (250, 220, 255), 95))]:
        im.save(os.path.join(out['planet'], name + '.png'))
        made.append(('blocks/planet/' + name, im))
    pg = Image.new('RGBA', (16, 16))
    tints = ((255, 190, 200), (200, 255, 210), (190, 210, 255), (255, 240, 180))
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            c = (230, 236, 250) if edge else tints[((x // 4) + (y // 4)) % 4]
            pg.putpixel((x, y), c + ((230,) if edge else (110,)))
    pg.save(os.path.join(out['planet'], 'prism_glass.png'))
    made.append(('blocks/planet/prism_glass', pg))
    for k in ('aurora_scale_cloak', 'wights_hood', 'flare_pelt_boots', 'dome_scute_plate', 'crown_shard_helm', 'geyser_boots', 'barrow_crown', 'thornhide_plate',
              'storm_feather_boots', 'gold_antler_crown', 'serpent_scale_boots', 'living_bark_vest', 'glass_scale_plate'):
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
