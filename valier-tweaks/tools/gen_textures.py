"""Draws every Valier Tweaks texture from code (no image goes in; see ASSETS-PROVENANCE.md).

    python tools/gen_textures.py            # writes src/main/resources/assets/valiertweaks/textures/...
    python tools/gen_textures.py --preview  # also docs/textures-preview.png (8x, side by side)

Each texture is a function (x, y) -> (r, g, b, a) on a 16x16 grid. Shading is a fixed light from the top left.
"""
import os
import random
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures')
N = 16


def clamp(v):
    return max(0, min(255, int(round(v))))


def shade(rgb, f):
    return tuple(clamp(c * f) for c in rgb)


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def noise(seed):
    rnd = random.Random(seed)
    return [[rnd.random() for _ in range(N)] for _ in range(N)]


IRON = (58, 62, 70)
IRON_HI = (118, 124, 134)
GOLD = (196, 152, 52)
GOLD_HI = (246, 214, 120)
GOLD_LO = (120, 86, 26)


def loot_spawner():
    """A dark steel cage with a gold inner frame, gold bar tips and corner rivets; open (transparent) between bars."""
    n = noise(11)

    def px(x, y):
        edge = x in (0, 15) or y in (0, 15)
        inner = x in (1, 14) or y in (1, 14)
        bar = x in (4, 7, 8, 11) and 2 <= y <= 13
        cross = y in (7, 8) and 2 <= x <= 13
        rivet = (x in (1, 2, 13, 14)) and (y in (1, 2, 13, 14))
        if rivet:
            hi = (x in (1, 13)) and (y in (1, 13))
            return GOLD_HI + (255,) if hi else GOLD + (255,)
        if edge:
            f = 1.15 if (x == 0 or y == 0) else 0.75
            return shade(mix(IRON, IRON_HI, n[y][x] * 0.35), f) + (255,)
        if inner:
            f = 1.2 if (x == 1 or y == 1) else 0.7
            return shade(mix(GOLD_LO, GOLD, 0.6 + n[y][x] * 0.4), f) + (255,)
        if bar or cross:
            tip = bar and y in (2, 13)
            if tip:
                return GOLD + (255,)
            lit = x in (4, 8) if bar else y == 7
            return shade(mix(IRON, IRON_HI, 0.25 + n[y][x] * 0.3), 1.25 if lit else 0.85) + (255,)
        return (0, 0, 0, 0)

    return px


CASE = (46, 64, 60)
CASE_HI = (92, 118, 110)
XP = (126, 230, 60)
XP_HI = (214, 255, 150)
XP_LO = (52, 128, 26)


def casing(x, y, n, rim=True):
    """Machine casing: bevelled 1px rim, faint plate noise, rivets in the corners."""
    if rim and (x in (0, 15) or y in (0, 15)):
        f = 1.25 if (x == 0 or y == 0) else 0.65
        return shade(CASE_HI if (x == 0 or y == 0) else CASE, f)
    if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        return CASE_HI
    return shade(mix(CASE, CASE_HI, 0.15 + n[y][x] * 0.2), 1.0)


def xp_crafter_side():
    """Casing with a round window onto glowing liquid XP, swirled lighter towards the top left."""
    n = noise(23)

    def px(x, y):
        dx, dy = x - 7.5, y - 7.5
        d = (dx * dx + dy * dy) ** 0.5
        if d <= 4.6:
            t = max(0.0, min(1.0, (-(dx + dy) / 9.0) + 0.5 + (n[y][x] - 0.5) * 0.3))
            return mix(XP_LO, XP_HI, t) + (255,) if d < 3.6 else XP + (255,)
        if d <= 5.6:
            f = 1.3 if dy < 0 or dx < 0 else 0.7
            return shade(GOLD, f) + (255,)
        return casing(x, y, n) + (255,)

    return px


def xp_crafter_top():
    """Casing with a funnel grate (where liquid XP goes in), a green glow through the slots."""
    n = noise(31)

    def px(x, y):
        if 3 <= x <= 12 and 3 <= y <= 12:
            if x in (3, 12) or y in (3, 12):
                return shade(IRON_HI, 1.1 if (x == 3 or y == 3) else 0.7) + (255,)
            if y % 2 == 0:
                return mix(XP_LO, XP, 0.4 + n[y][x] * 0.4) + (255,)
            return shade(IRON, 1.0 + (0.2 if x < 8 else 0.0)) + (255,)
        return casing(x, y, n) + (255,)

    return px


def xp_crafter_bottom():
    n = noise(37)
    return lambda x, y: casing(x, y, n) + (255,)


# Pipe tiers (metadata order): Basic bronze, Advanced steel, Elite aluminium blue, Wireless ender violet, Superior
# emerald, Ultimate crimson, Creative (its colours come in diagonal bands, see pipe()).
TIER_METAL = [((150, 98, 48), (222, 168, 96)), ((86, 90, 98), (170, 176, 186)), ((70, 110, 160), (150, 196, 240)),
              ((88, 52, 120), (186, 130, 230)), ((34, 104, 70), (120, 215, 160)), ((116, 28, 44), (226, 96, 112)),
              ((70, 70, 78), (235, 235, 240))]
# 2.25.0: Astral (night blue), Celestial (pale gold), Cosmic (deep teal), Eternal (black and white), then the same four as
# Wireless: their bands glow ender violet, and a violet spark sits between them.
TIER_METAL += [((40, 38, 120), (140, 146, 255)), ((176, 138, 44), (255, 242, 176)), ((6, 58, 70), (54, 232, 220)), ((20, 20, 28), (246, 246, 255))] * 2
CREATIVE = 6
CREATIVE_BANDS = [((150, 40, 150), (245, 130, 235)), ((30, 120, 150), (120, 225, 245)), ((150, 120, 30), (245, 220, 110))]


def pipe(tier, fluid):
    """Banded metal pipe: lit edge rows, a darker seam band every 8 px; fluid pipes show a glass stripe of water."""
    lo, hi = TIER_METAL[tier]
    n = noise(41 + tier * 3 + (1 if fluid else 0))

    def px(x, y):
        if y in (0, 15):
            return shade(hi, 1.05 if y == 0 else 0.7) + (255,)
        if tier > 10 and (x % 8 in (0, 7) or not 5 <= y <= 10 and x % 8 in (3, 4) and y in (3, 12)):
            return (((214, 130, 255) if x % 8 == 0 else (150, 60, 220)) if x % 8 in (0, 7) else (236, 186, 255)) + (255,)
        if x % 8 in (0, 7):
            return shade(mix(lo, hi, 0.3), 0.8 if x % 8 == 7 else 1.15) + (255,)
        if fluid and 6 <= y <= 9:
            glass = (70, 130, 220) if y in (7, 8) else (150, 200, 245)
            return mix(glass, (255, 255, 255), 0.15 if (x + y) % 5 == 0 else 0.0) + (255,)
        if not fluid and y in (7, 8):
            return shade(lo, 0.75) + (255,)
        t = 0.35 + (1 - abs(y - 7.5) / 7.5) * 0.45 + (n[y][x] - 0.5) * 0.12
        if tier == CREATIVE:
            blo, bhi = CREATIVE_BANDS[((x + y) // 3) % 3]
            return mix(blo, bhi, t) + (255,)
        return mix(lo, hi, t) + (255,)

    return px


def pipe_plate():
    """The plate where a pipe touches a block: light grey (tinted by the face's mode), bevelled, a centre dot."""
    n = noise(53)

    def px(x, y):
        if x in (0, 15) or y in (0, 15):
            return shade((235, 235, 235), 1.0 if (x == 0 or y == 0) else 0.6) + (255,)
        if 6 <= x <= 9 and 6 <= y <= 9:
            return (120, 120, 120, 255)
        v = 200 + int((n[y][x] - 0.5) * 24)
        return (v, v, v, 255)

    return px


def pipe_configurator():
    """The Pipe Configurator: a clipboard (wooden board, steel clip) with a short Elite-blue pipe drawn on its paper and
    two lines of notes under it."""
    n = noise(61)
    K = (24, 24, 28)

    def px(x, y):
        if 6 <= x <= 9 and 1 <= y <= 3:  # the clip
            if x in (6, 9) or y == 1:
                return K + (255,)
            return shade((170, 176, 186), 1.1 if y == 2 else 0.85) + (255,)
        if 2 <= x <= 13 and 2 <= y <= 15:
            if x in (2, 13) or y in (2, 15):
                return K + (255,)
            if 4 <= x <= 11 and 4 <= y <= 13:  # paper
                if 6 <= y <= 8 and 5 <= x <= 10:  # the pipe on it
                    if y == 6:
                        return (150, 196, 240, 255)
                    if y == 8:
                        return (50, 80, 125, 255)
                    return (70, 110, 160, 255) if x not in (5, 10) else (40, 60, 95, 255)
                if y in (10, 12) and 5 <= x <= (10 if y == 10 else 8):
                    return (120, 120, 130, 255)
                return shade((236, 232, 220), 0.97 + n[y][x] * 0.06) + (255,)
            wood = mix((120, 78, 40), (170, 118, 66), n[y][x])  # the board
            return wood + (255,)
        return (0, 0, 0, 0)

    return px


# Barrel tiers (metadata order): Basic iron bands, then the GregTech hull metal of each tier: LV steel, MV aluminium,
# HV stainless steel, EV titanium, IV tungstensteel, LuV chrome.
BARREL_METAL = [(IRON, IRON_HI), ((86, 90, 98), (170, 176, 186)), ((118, 148, 186), (198, 222, 248)),
                ((140, 146, 156), (222, 228, 236)), ((136, 96, 156), (216, 176, 236)), ((58, 58, 98), (128, 128, 188)),
                ((186, 156, 156), (255, 228, 228))]
# 2.25.0, after the Creative one (7): ZPM iridium, UV osmium, UHV neutronium, UEV infinity, UIV transcendent metal, UMV
# spacetime, UXV magmatter.
BARREL_METAL += [None, ((150, 170, 176), (236, 250, 250)), ((40, 56, 140), (110, 140, 250)), ((96, 96, 104), (250, 250, 250)), ((130, 124, 130), (255, 246, 190)),
                 ((96, 40, 120), (232, 120, 255)), ((10, 60, 84), (60, 220, 240)), ((120, 20, 8), (255, 128, 40))]
BARREL_TIERS = [t for t in range(15) if t != 7]
WOOD_LO = (84, 56, 30)
WOOD = (128, 88, 48)
WOOD_HI = (178, 130, 76)

# Barrel skins (2.4.4, BarrelSkin in Java, same order): the same barrel or Barrel Controller in another look, picked in
# its menu. Classic keeps its 2.3/2.4 textures and names; every other skin has its own set, named
# barrel_<skin>_side_<tier> (and _front_, _top_) and barrel_controller_<skin>_<face>. Every skin keeps the tier's metal
# on the rim and bands (the tier still shows at a glance) and a dark label panel (the white count still reads).
BARREL_SKINS = ['classic', 'dark', 'hull', 'gilded']
DARK_WOOD = ((30, 20, 14), (58, 38, 26), (92, 62, 40))
MAHOGANY = ((60, 22, 20), (104, 40, 32), (146, 66, 46))
HULL_LO, HULL, HULL_HI = (52, 56, 64), (88, 92, 102), (136, 142, 154)
SKIN_WOOD = {'classic': (WOOD_LO, WOOD, WOOD_HI), 'dark': DARK_WOOD, 'gilded': MAHOGANY}
# The Gilded skin's gold flourishes: the corners inside the rim, and four studs round each band gap.
GILT_CORNERS = {(1, 1), (2, 1), (1, 2), (14, 1), (13, 1), (14, 2), (1, 14), (2, 14), (1, 13), (14, 14), (13, 14), (14, 13)}
GILT_STUDS = {(6, 4), (7, 5), (8, 5), (9, 4), (6, 11), (7, 10), (8, 10), (9, 11)}


def barrel_wood(x, y, n, wood=None):
    """Vertical staves, a dark seam every 4 px, grain from the noise (wood: (lo, mid, hi), classic oak by default)."""
    lo, mid, hi = wood or (WOOD_LO, WOOD, WOOD_HI)
    if x % 4 == 0:
        return shade(lo, 0.95)
    t = 0.3 + n[y][x] * 0.45 + (0.1 if x % 4 == 1 else 0.0)
    return mix(mid, hi, t)


def hull_plate(x, y, n):
    """The Machine hull skin's body: riveted steel plates with a seam down the middle (light on its right edge)."""
    if x == 8:
        return shade(HULL_LO, 0.8)
    if x == 9:
        return shade(HULL_HI, 0.95)
    if x in (6, 11) and y in (4, 11):
        return shade(HULL_HI, 1.15)
    return shade(mix(HULL, HULL_HI, 0.1 + n[y][x] * 0.25), 1.0)


def skin_body(skin, x, y, n):
    """What a skin's barrel is made of, between its bands: staves of its wood, or hull plates."""
    return hull_plate(x, y, n) if skin == 'hull' else barrel_wood(x, y, n, SKIN_WOOD[skin])


def barrel_metal(tier, x, y):
    """(lo, hi) of a barrel tier's metal at a pixel: the Creative barrel's (7) comes in diagonal bands."""
    return CREATIVE_BANDS[((x + y) // 3) % 3] if tier == 7 else BARREL_METAL[tier]


def barrel_side(tier, label=False, skin='classic'):
    """Wooden staves held by two metal bands (the tier's metal) and a metal rim; the front has a recessed label panel
    where the item and its count are drawn. Skins: dark oak staves; hull plates (a dark steel panel behind the label);
    mahogany with gold corners, studs, rivets and label frame."""
    n = noise(71 + tier * 5 + (2 if label else 0))
    gilt = skin == 'gilded'

    def px(x, y):
        lo, hi = barrel_metal(tier, x, y)
        if x in (0, 15) or y in (0, 15):
            return shade(hi if (x == 0 or y == 0) else lo, 1.05 if (x == 0 or y == 0) else 0.8) + (255,)
        if label and 3 <= x <= 12 and 3 <= y <= 12:
            if x in (3, 12) or y in (3, 12):
                if gilt:
                    return (GOLD_HI if (x == 3 or y == 3) else GOLD_LO) + (255,)
                return shade(hi if (x == 3 or y == 3) else lo, 1.0) + (255,)
            if skin == 'hull':
                return shade(HULL_LO, 0.55 + n[y][x] * 0.1) + (255,)
            wlo, wmid, _ = SKIN_WOOD[skin]
            return shade(mix(wlo, wmid, 0.3 + n[y][x] * 0.2), 0.75) + (255,)
        if gilt and not label:
            if (x, y) in GILT_CORNERS:
                return (GOLD_HI if x + y < 16 else GOLD) + (255,)
            if (x, y) in GILT_STUDS:
                return shade(GOLD, 1.05) + (255,)
        if y in (2, 13) or (not label and y in (7, 8)):
            if x in (2, 13) and y in (2, 13):
                return shade(GOLD_HI if gilt else hi, 1.2) + (255,)  # rivets
            return shade(mix(lo, hi, 0.45 + n[y][x] * 0.2), 1.1 if y in (2, 7) else 0.85) + (255,)
        return skin_body(skin, x, y, n) + (255,)

    return px


def barrel_top(tier, skin='classic'):
    """The lid: a 2 px metal rim, planks across, and a small metal plate in the middle (Gilded: a gold plate; Machine
    hull: four plates with corner rivets instead of planks)."""
    n = noise(97 + tier * 5)

    def px(x, y):
        lo, hi = barrel_metal(tier, x, y)
        if x in (0, 15) or y in (0, 15):
            return shade(hi if (x == 0 or y == 0) else lo, 1.05 if (x == 0 or y == 0) else 0.8) + (255,)
        if x in (1, 14) or y in (1, 14):
            return shade(mix(lo, hi, 0.5), 0.95) + (255,)
        if 6 <= x <= 9 and 6 <= y <= 9:
            if skin == 'gilded':
                return (GOLD_HI if (x == 6 or y == 6) else GOLD) + (255,)
            return shade(mix(lo, hi, 0.6), 1.15 if (x == 6 or y == 6) else 0.9) + (255,)
        if skin == 'hull':
            if x == 8 or y == 8:
                return shade(HULL_LO, 0.8) + (255,)
            if (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
                return shade(HULL_HI, 1.15) + (255,)
            return shade(mix(HULL, HULL_HI, 0.1 + n[y][x] * 0.25), 1.0) + (255,)
        return skin_body(skin, y, x, n) + (255,)

    return px


def barrel_upgrade(tier):
    """A Barrel Upgrade: a band of the tier's metal (a ring, lit from the top left) around an up arrow."""
    lo, hi = BARREL_METAL[tier]

    def px(x, y):
        dx, dy = x - 7.5, y - 7.5
        d = (dx * dx + dy * dy) ** 0.5
        if 5.0 <= d <= 7.4:
            lit = (dx + dy) < 0
            return shade(mix(lo, hi, 0.55), 1.2 if lit else 0.8) + (255,)
        arrow = (y >= 4 and y <= 11 and x in (7, 8)) or (y >= 4 and abs(x - 7.5) <= (y - 3) and y <= 7)
        if arrow:
            return ((120, 230, 110) if x <= 7 else (70, 170, 60)) + (255,)
        return (0, 0, 0, 0)

    return px


STONE_LO = (84, 84, 88)
STONE = (120, 120, 124)
STONE_HI = (160, 160, 164)
CTRL_RED = (214, 40, 30)
CTRL_RED_HI = (255, 150, 120)
GEM = (70, 200, 210)
GEM_HI = (190, 250, 250)
# A Barrel Controller skin: its frame's (lo, mid, hi), and the metal (lo, hi) of its band, cross and ring.
CTRL_SKINS = {
    'classic': ((STONE_LO, STONE, STONE_HI), (IRON, IRON_HI)),
    'dark': (((30, 30, 36), (52, 52, 60), (84, 84, 96)), (IRON, IRON_HI)),  # dark basalt
    'hull': ((HULL_LO, HULL, HULL_HI), ((40, 44, 50), (120, 126, 138))),  # a steel casing with corner rivets
    'gilded': ((GOLD_LO, GOLD, GOLD_HI), (GOLD_LO, GOLD_HI)),  # gold
}


def ctrl_frame(x, y, n, frame=None, rivets=False):
    """The Barrel Controller's 2 px frame (stone unless a skin's), lit from the top left; None inside it."""
    lo, mid, hi = frame or (STONE_LO, STONE, STONE_HI)
    if x in (0, 15) or y in (0, 15):
        return shade(mix(mid, hi if (x == 0 or y == 0) else lo, 0.6), 1.05 if (x == 0 or y == 0) else 0.8)
    if x in (1, 14) or y in (1, 14):
        if rivets and x in (1, 14) and y in (1, 14):
            return shade(hi, 1.2)
        return shade(mix(lo, mid, 0.5 + n[y][x] * 0.3), 1.1 if (x == 1 or y == 1) else 0.85)
    return None


def barrel_controller(face, skin='classic'):
    """The Valier Barrel Controller (2.4.0): a stone block around barrel wood. Sides: staves with an iron band. Front:
    four little barrel heads round a red lamp. Top: smooth stone with a diamond set in the middle. Skins (2.4.4): the
    frame in dark basalt, riveted steel or gold, around the skin's barrel body; the band, cross and ring in its metal."""
    n = noise({'side': 131, 'front': 137, 'top': 139}[face])
    frame, (lo, hi) = CTRL_SKINS[skin]
    flo, fmid, fhi = frame

    def px(x, y):
        f = ctrl_frame(x, y, n, frame, skin == 'hull')
        if f is not None:
            return f + (255,)
        if face == 'side':
            if y in (7, 8):
                if x in (2, 13):
                    return shade(hi, 1.2) + (255,)
                return shade(mix(lo, hi, 0.45 + n[y][x] * 0.2), 1.1 if y == 7 else 0.85) + (255,)
            return skin_body(skin, x, y, n) + (255,)
        if face == 'front':
            if 7 <= x <= 8 and 7 <= y <= 8:
                return (CTRL_RED_HI if (x == 7 and y == 7) else CTRL_RED) + (255,)
            if x in (7, 8) or y in (7, 8):
                return shade(mix(lo, hi, 0.35 + n[y][x] * 0.2), 0.9) + (255,)
            tx, ty = x - 2 if x < 7 else x - 9, y - 2 if y < 7 else y - 9
            if tx in (0, 4) or ty in (0, 4):
                return shade(mix(lo, hi, 0.5), 1.15 if (tx == 0 or ty == 0) else 0.8) + (255,)
            return shade(skin_body(skin, x, y, n), 0.95) + (255,)
        # top
        d = abs(x - 7.5) + abs(y - 7.5)
        if d <= 2.0:
            return (GEM_HI if (x + y) <= 14 and d <= 1.0 else GEM) + (255,)
        if d <= 3.0:
            return shade(hi, 1.1 if (x + y) < 15 else 0.8) + (255,)
        return shade(mix(fmid, fhi, 0.25 + n[y][x] * 0.3), 1.0) + (255,)

    return px


# Satchel and Flask tiers (metadata order): LV to LuV in the barrels' hull metals, then Creative's bands.
LEATHER_LO = (92, 54, 30)
LEATHER = (138, 86, 48)
LEATHER_HI = (184, 128, 80)


def tier_metal(t, x=0, y=0):
    """(lo, hi) of a Satchel/Flask tier; Creative's come in diagonal bands."""
    if t >= 6:
        return CREATIVE_BANDS[((x + y) // 3) % 3]
    return BARREL_METAL[t + 1]


def satchel(t):
    """A leather satchel: a rounded body, a flap over its top half with a clasp of the tier's metal, a strap loop."""
    n = noise(131 + t)

    def px(x, y):
        lo, hi = tier_metal(t, x, y)
        if y in (1, 2) and 5 <= x <= 10 and not (y == 2 and 6 <= x <= 9):  # the strap loop
            return shade(LEATHER_LO, 1.1 if y == 1 else 0.9) + (255,)
        body = 3 <= y <= 14 and 2 <= x <= 13 and not ((x in (2, 13)) and y in (3, 14))
        if not body:
            return (0, 0, 0, 0)
        edge = x in (2, 13) or y in (3, 14) or (x in (3, 12) and y in (3, 14))
        if edge:
            return shade(LEATHER_LO, 0.85) + (255,)
        if 7 <= x <= 8 and 7 <= y <= 9:  # the clasp
            return shade(hi if (x == 7 and y == 7) else mix(lo, hi, 0.5), 1.15 if y == 7 else 0.9) + (255,)
        if y <= 8:  # the flap
            if y == 8:  # the flap's edge, in the tier's metal so tiers tell apart
                return shade(mix(lo, hi, 0.5), 1.0) + (255,)
            return mix(LEATHER, LEATHER_HI, 0.35 + n[y][x] * 0.35 + (0.15 if y == 4 else 0.0)) + (255,)
        return mix(LEATHER_LO, LEATHER, 0.45 + n[y][x] * 0.4) + (255,)

    return px


def flask(t):
    """A glass flask: a round body with a fluid in it, a neck, and a band and cap of the tier's metal."""
    n = noise(151 + t)

    def px(x, y):
        lo, hi = tier_metal(t, x, y)
        if 6 <= x <= 9 and y in (1, 2):  # cap
            return shade(hi if y == 1 else lo, 1.1 if x == 6 else 0.9) + (255,)
        if 6 <= x <= 9 and y == 4:  # band round the neck
            return shade(mix(lo, hi, 0.6), 1.0) + (255,)
        if 7 <= x <= 8 and y in (3, 5):  # neck
            return (200, 225, 240, 255)
        dx, dy = x - 7.5, y - 10.0
        d = (dx * dx + dy * dy) ** 0.5
        if d > 5.4:
            return (0, 0, 0, 0)
        if d > 4.5:
            return (190, 215, 235, 255) if (dx + dy) < 0 else (110, 140, 170, 255)
        if y >= 9:
            return mix((40, 90, 200), (110, 170, 245), 0.3 + n[y][x] * 0.3 + (0.25 if x < 7 and y < 12 else 0.0)) + (255,)
        return (215, 235, 250, 255) if (x + y) % 4 == 0 else (175, 205, 230, 255)

    return px


def storage_upgrade(t, fluid):
    """Satchel/Flask Upgrades: the barrel upgrade's band (of the tier's metal) around a small satchel or a drop."""
    lo, hi = BARREL_METAL[t + 1]

    def px(x, y):
        dx, dy = x - 7.5, y - 7.5
        d = (dx * dx + dy * dy) ** 0.5
        if 5.0 <= d <= 7.4:
            return shade(mix(lo, hi, 0.55), 1.2 if (dx + dy) < 0 else 0.8) + (255,)
        if fluid:
            ddx, ddy = x - 7.5, y - 8.5
            if (ddx * ddx + ddy * ddy) ** 0.5 <= 2.6 or (y in (5, 6) and abs(ddx) <= (y - 4) * 0.8):
                return ((120, 180, 250) if x <= 7 and y <= 8 else (50, 100, 210)) + (255,)
            return (0, 0, 0, 0)
        if 5 <= x <= 10 and 6 <= y <= 10:
            if y == 6 or x in (5, 10) or y == 10:
                return shade(LEATHER_LO, 0.9) + (255,)
            return (LEATHER_HI if y == 7 else LEATHER) + (255,)
        return (0, 0, 0, 0)

    return px


STEEL_LO, STEEL_HI = BARREL_METAL[1]


def dock(face, holds=None):
    """The Satchel Dock: a steel casing; its top a recessed tray, showing a satchel or a flask when one is docked."""
    n = noise(171 + (0 if face == 'side' else 1 if face == 'bottom' else 2))

    def px(x, y):
        if x in (0, 15) or y in (0, 15):
            return shade(STEEL_HI if (x == 0 or y == 0) else STEEL_LO, 1.1 if (x == 0 or y == 0) else 0.7) + (255,)
        if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
            return STEEL_HI + (255,)
        if face == 'top' and 3 <= x <= 12 and 3 <= y <= 12:
            if x in (3, 12) or y in (3, 12):
                return shade(STEEL_LO, 0.8 if (x == 3 or y == 3) else 1.2) + (255,)
            if holds is not None:
                c = (satchel if holds == 'satchel' else flask)(0)(x, y)
                if c[3] > 0:
                    return c
            return shade(STEEL_LO, 0.55 + n[y][x] * 0.1) + (255,)
        if face == 'side' and y in (7, 8) and 3 <= x <= 12:
            return (90, 200, 120, 255) if y == 7 else (50, 140, 80, 255)  # a green status strip
        return shade(mix(STEEL_LO, STEEL_HI, 0.25 + n[y][x] * 0.2), 1.0) + (255,)

    return px


# Valier Grid tiers (LV to UV) in GregTech's voltage colours, a bit brighter so they read on the dark casing.
GRID_COLOURS = [(190, 190, 190), (85, 235, 235), (255, 170, 0), (190, 60, 200), (90, 90, 255), (255, 100, 255), (255, 85, 85),
                (0, 190, 190), (200, 30, 40), (85, 255, 85), (0, 160, 60), (255, 255, 85), (255, 255, 255)]
GRID_CASE = (40, 44, 52)
GRID_CASE_HI = (88, 94, 106)


def grid(kind, tier):
    """Grid blocks: a dark casing with a bevelled rim and corner rivets, and in the middle, in the tier's colour: a plug's
    socket (two prongs pointing in), a point's emitter (a dot with four rays), a cell's charge bars, or the controller's
    ring around a dot."""
    c = GRID_COLOURS[tier]
    n = noise(191 + {'plug': 0, 'point': 1, 'cell': 2}.get(kind, 3) * 11 + tier)

    def px(x, y):
        if x in (0, 15) or y in (0, 15):
            return shade(GRID_CASE_HI if (x == 0 or y == 0) else GRID_CASE, 1.2 if (x == 0 or y == 0) else 0.7) + (255,)
        if (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
            return shade(c, 0.8) + (255,)
        dx, dy = x - 7.5, y - 7.5
        if kind == 'plug':
            if 4 <= x <= 11 and 4 <= y <= 11 and (x in (4, 11) or y in (4, 11)):
                return shade(c, 0.9) + (255,)
            if x in (6, 9) and 5 <= y <= 9:
                return shade(c, 1.15 if y < 8 else 0.85) + (255,)
        elif kind == 'point':
            d = (dx * dx + dy * dy) ** 0.5
            if d <= 1.8:
                return shade(c, 1.2) + (255,)
            if (abs(dx) < 1 and 3 <= abs(dy) <= 6) or (abs(dy) < 1 and 3 <= abs(dx) <= 6):
                return shade(c, 0.95) + (255,)
        elif kind == 'cell':
            if 4 <= x <= 11 and 3 <= y <= 12:
                if x in (4, 11) or y in (3, 12):
                    return shade(GRID_CASE_HI, 1.1) + (255,)
                if y in (5, 7, 9, 11) and 5 <= x <= 10:
                    return shade(c, 1.15 - (y - 5) * 0.05) + (255,)
                return shade(GRID_CASE, 0.6) + (255,)
            if 6 <= x <= 9 and y == 2:
                return shade(GRID_CASE_HI, 1.0) + (255,)
        else:
            d = (dx * dx + dy * dy) ** 0.5
            if 4.2 <= d <= 5.4 or d <= 1.5:
                return shade(c, 1.2 if dx + dy < 0 else 0.85) + (255,)
        return shade(mix(GRID_CASE, GRID_CASE_HI, 0.15 + n[y][x] * 0.2), 1.0) + (255,)

    return px


def grid_light():
    """The ring of light a Grid block shows in its network's colour: one pixel inside the rim, white (the game tints it),
    brighter on the lit top and left; transparent elsewhere."""

    def px(x, y):
        if not (1 <= x <= 14 and 1 <= y <= 14) or not (x in (1, 14) or y in (1, 14)):
            return (0, 0, 0, 0)
        v = 255 if (x == 1 or y == 1) and not (x == 14 or y == 14) else 185 if (x == 14 or y == 14) and not (x == 1 or y == 1) else 220
        return (v, v, v, 255)

    return px


def grid_arm(tier):
    """A Grid plug's or point's arm, and the plate where it meets an energy block: dark casing with a cross of the tier's
    colour through the middle and dark edges beside it, so an arm (a thin slice through the middle) shows a coloured
    stripe down its length and its plate a cross."""
    c = GRID_COLOURS[tier]
    n = noise(311 + tier)

    def px(x, y):
        if x in (7, 8) or y in (7, 8):
            return shade(c, 1.15 if 7 in (x, y) else 0.85) + (255,)
        if x in (6, 9) or y in (6, 9):
            return shade(GRID_CASE, 0.7) + (255,)
        return shade(mix(GRID_CASE, GRID_CASE_HI, 0.25 + n[y][x] * 0.2), 1.0) + (255,)

    return px


# name -> (folder, function)
TEXTURES = {
    'pipe_configurator': ('items', pipe_configurator),
    'pipe_plate': ('blocks', pipe_plate),
    'item_pipe_0': ('blocks', lambda: pipe(0, False)),
    'item_pipe_1': ('blocks', lambda: pipe(1, False)),
    'item_pipe_2': ('blocks', lambda: pipe(2, False)),
    'item_pipe_3': ('blocks', lambda: pipe(3, False)),
    'item_pipe_4': ('blocks', lambda: pipe(4, False)),
    'item_pipe_5': ('blocks', lambda: pipe(5, False)),
    'item_pipe_6': ('blocks', lambda: pipe(6, False)),
    'fluid_pipe_0': ('blocks', lambda: pipe(0, True)),
    'fluid_pipe_1': ('blocks', lambda: pipe(1, True)),
    'fluid_pipe_2': ('blocks', lambda: pipe(2, True)),
    'fluid_pipe_3': ('blocks', lambda: pipe(3, True)),
    'fluid_pipe_4': ('blocks', lambda: pipe(4, True)),
    'fluid_pipe_5': ('blocks', lambda: pipe(5, True)),
    'fluid_pipe_6': ('blocks', lambda: pipe(6, True)),
    'loot_spawner': ('blocks', loot_spawner),
    'xp_crafter_side': ('blocks', xp_crafter_side),
    'xp_crafter_top': ('blocks', xp_crafter_top),
    'xp_crafter_bottom': ('blocks', xp_crafter_bottom),
}
for _t in range(7, 15):
    TEXTURES['item_pipe_%d' % _t] = ('blocks', (lambda t: lambda: pipe(t, False))(_t))
    TEXTURES['fluid_pipe_%d' % _t] = ('blocks', (lambda t: lambda: pipe(t, True))(_t))
for _s in BARREL_SKINS:
    _k = '' if _s == 'classic' else _s + '_'  # Classic keeps its first names
    for _t in range(15):
        TEXTURES['barrel_%sside_%d' % (_k, _t)] = ('blocks', (lambda t, s: lambda: barrel_side(t, False, s))(_t, _s))
        TEXTURES['barrel_%sfront_%d' % (_k, _t)] = ('blocks', (lambda t, s: lambda: barrel_side(t, True, s))(_t, _s))
        TEXTURES['barrel_%stop_%d' % (_k, _t)] = ('blocks', (lambda t, s: lambda: barrel_top(t, s))(_t, _s))
    for _f in ('side', 'front', 'top'):
        TEXTURES['barrel_controller_%s%s' % (_k, _f)] = ('blocks', (lambda f, s: lambda: barrel_controller(f, s))(_f, _s))
for _t in BARREL_TIERS[1:]:
    TEXTURES['barrel_upgrade_%d' % _t] = ('items', (lambda t: lambda: barrel_upgrade(t))(_t))
for _t in range(7):
    TEXTURES['satchel_%d' % _t] = ('items', (lambda t: lambda: satchel(t))(_t))
    TEXTURES['flask_%d' % _t] = ('items', (lambda t: lambda: flask(t))(_t))
for _t in range(1, 6):
    TEXTURES['satchel_upgrade_%d' % _t] = ('items', (lambda t: lambda: storage_upgrade(t, False))(_t))
    TEXTURES['flask_upgrade_%d' % _t] = ('items', (lambda t: lambda: storage_upgrade(t, True))(_t))
TEXTURES['satchel_dock_side'] = ('blocks', lambda: dock('side'))
TEXTURES['satchel_dock_bottom'] = ('blocks', lambda: dock('bottom'))
TEXTURES['satchel_dock_top'] = ('blocks', lambda: dock('top'))
TEXTURES['satchel_dock_top_satchel'] = ('blocks', lambda: dock('top', 'satchel'))
TEXTURES['satchel_dock_top_flask'] = ('blocks', lambda: dock('top', 'flask'))
for _t in range(13):
    for _k in ('plug', 'point', 'cell'):
        TEXTURES['grid_%s_%d' % (_k, _t)] = ('blocks', (lambda k, t: lambda: grid(k, t))(_k, _t))
TEXTURES['grid_controller'] = ('blocks', lambda: grid('controller', 1))
TEXTURES['grid_light'] = ('blocks', grid_light)
for _t in range(13):
    TEXTURES['grid_arm_%d' % _t] = ('blocks', (lambda t: lambda: grid_arm(t))(_t))


def render(fn):
    img = Image.new('RGBA', (N, N))
    for y in range(N):
        for x in range(N):
            img.putpixel((x, y), fn(x, y))
    return img


def main():
    images = []
    import gui_icons
    icons = gui_icons.strip()
    os.makedirs(os.path.join(OUT, 'gui'), exist_ok=True)
    icons.save(os.path.join(OUT, 'gui', 'pipe_icons.png'))
    print('wrote gui/pipe_icons.png')
    for name, (folder, make) in TEXTURES.items():
        img = render(make())
        d = os.path.join(OUT, folder)
        os.makedirs(d, exist_ok=True)
        img.save(os.path.join(d, name + '.png'))
        images.append(img)
        print('wrote', os.path.join(folder, name + '.png'))
    if '--preview' in sys.argv:
        scale = 8
        sheet = Image.new('RGBA', (len(images) * (N * scale + 8), N * scale), (40, 40, 40, 255))
        for i, img in enumerate(images):
            big = img.resize((N * scale, N * scale), Image.NEAREST)
            sheet.alpha_composite(big, (i * (N * scale + 8), 0))
        os.makedirs(os.path.join(ROOT, 'docs'), exist_ok=True)
        sheet.save(os.path.join(ROOT, 'docs', 'textures-preview.png'))
        bg = Image.new('RGBA', (256 * 4 + 8, 16 * 4 + 8), (198, 198, 198, 255))
        bg.alpha_composite(icons.resize((256 * 4, 16 * 4), Image.NEAREST), (4, 4))
        bg.save(os.path.join(ROOT, 'docs', 'pipe-icons-preview.png'))
        print('wrote docs/textures-preview.png')


if __name__ == '__main__':
    main()
