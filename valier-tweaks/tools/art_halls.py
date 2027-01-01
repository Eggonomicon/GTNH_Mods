"""2.25.0: the three halls' own models (Runic Metalworks, Astral Separatorium, Cinder Manufactory) the Duskbell Arena's, the Waning Vault's, the Astral Worldheart's and the Celestial Collider's, written straight in the form that
client.art.ArtModel reads; see tools/pack_art.py for the form. Run from the repository's folder: python -I tools/art_halls.py
"""
import json
import math
from pathlib import Path

from PIL import Image

OUT = Path('src/main/resources/assets/valiertweaks')
VIOLET = 0xB46CFF
X, Y, Z = 0, 1, 2


class Model:
    def __init__(self, name, w, h, d, light):
        self.name, self.size, self.light = name, [w, h, d], light
        self.n, self.p, self.m = [], [[], [], [], [], []], [[], [], [], [], []]
        self.part = 0

    def skin(self, s):
        if s not in self.n:
            self.n.append(s)
        return self.n.index(s)

    def add(self, kind, skin, light, v, turn=None):
        lit = light if light is not None else self.light if skin in ('glow', 'vent', 'rune') else -1
        self.p[self.part].append([kind, self.skin(skin), lit] + [round(q, 2) for q in v] + ([] if turn is None else [round(q, 2) for q in turn]))

    def box(self, skin, x0, y0, z0, x1, y1, z1, light=None, turn=None):
        self.add(0, skin, light, [x0, y0, z0, x1, y1, z1], turn)

    def tube(self, skin, axis, x, y, z, a, b, r, r1=None, inner=0, sides=12, light=None, turn=None):
        """From a to b along the axis; the centre's own place on that axis is not used."""
        self.add(3, skin, light, [axis, x, y, z, a, b, inner, inner, r, r if r1 is None else r1, sides], turn)

    def crystal(self, skin, x, y0, y1, z, r, light=None):
        self.add(1, skin, light, [x, y0, y1, z, r])

    def plate(self, w, d, top=9):
        """The floor every hall stands on, with its gold line, feet and studs."""
        self.box('hull_dark', 1, 0, 1, w - 1, top - 3, d - 1)
        self.box('gold', .5, top - 4, .5, w - .5, top - 2.4, d - .5)
        self.box('hull', 2, top - 3, 2, w - 2, top, d - 2)
        for x in (4, w - 4):
            for z in (4, d - 4):
                self.tube('steel', Y, x, 0, z, 0, top + 1.5, 3.4, sides=8)
                self.tube('stud', Y, x, 0, z, top + 1.5, top + 2.6, 2.2, 1.4, sides=8)
        for i in range(int(w // 12)):
            x = 10 + i * (w - 20) / max(1, w // 12 - 1)
            self.box('stud', x - .8, 1.6, .2, x + .8, 3.2, 1.2)

    def panel(self, x):
        """The controller's face, one block wide, its glyph above."""
        self.box('hull_dark', x - 8, 0, 0, x + 8, 17, 6)
        self.box('gold', x - 8.3, 15.6, -.1, x + 8.3, 17.4, 6.4)
        self.box('steel', x - 6.4, 3, -.35, x + 6.4, 14.6, .2)
        self.box('chamber_void', x - 5, 6.4, -.6, x + 5, 13.4, -.2)
        for i in range(3):
            self.tube('glow', Z, x - 3 + 3 * i, 4.6, 0, -.9, 0, .8, sides=8)
        self.add(2, 'glyph', self.light, [0, x - 4.4, 6.6, x + 4.4, 13.2, -.7])

    def pillar(self, x, z, y0, y1, r=2.6):
        self.tube('hull_dark', Y, x, 0, z, y0, y0 + 3, r + 1.5, r + .6, sides=8)
        self.tube('steel', Y, x, 0, z, y0 + 3, y1 - 3, r, sides=8)
        for k in (.33, .66):
            y = y0 + (y1 - y0) * k
            self.tube('gold', Y, x, 0, z, y - .7, y + .7, r + .6, sides=8)
        self.tube('gold', Y, x, 0, z, y1 - 3, y1, r + .6, r + 1.6, sides=8)

    def crown(self, points):
        self.part = 4
        for x, y, z, r in points:
            self.crystal('glow', x, y, y + 4.2 * r, z, r, VIOLET)
        self.part = 0

    def save(self):
        w, h, d = self.size
        for p in self.p:
            for q in p:
                assert len(q) in (9, 14, 8, 9, 10, 19) or q[0] in (0, 1, 2, 3), q
        o = {'n': self.n, 'p': self.p, 'm': self.m, 'size': self.size, 'at': [w // 2, 0, 0]}
        (OUT / 'art' / (self.name + '.json')).write_text(json.dumps(o, separators=(',', ':')), encoding='utf-8')
        i = OUT / 'art/index.json'
        index = json.loads(i.read_text(encoding='utf-8'))
        skins = [k for n in self.n for k in (n, n + '_lit') if (OUT / 'textures/blocks/art' / (k + '.png')).exists() and k not in index['skins']]
        if self.name not in index['models'] or skins:
            index['skins'] += skins
            if self.name not in index['models']:
                index['models'].append(self.name)
            i.write_text(json.dumps(index, separators=(',', ':')), encoding='utf-8')
        print(self.name, [len(p) for p in self.p], self.n)


def glyph(name, rows):
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                im.putpixel((x, y), (255, 255, 255, 255) if c == '#' else (150, 150, 150, 255))
    im.save(OUT / 'textures/blocks/art/glyph' / (name + '.png'))


def metalworks():
    m = Model('runic_metalworks', 7, 4, 5, 0xFF9A3C)
    W, D = 112, 80
    m.plate(W, D)
    m.panel(56)
    for x in (8, 104):
        for z in (12, 68):
            m.pillar(x, z, 9, 58)
    # the gantry
    for z in (12, 68):
        m.box('hull', 4, 54, z - 3.4, 108, 60, z + 3.4)
        m.box('gold', 3.6, 59.2, z - 3.8, 108.4, 60.6, z + 3.8)
        for x in range(16, 100, 10):
            m.box('stud', x, 56, z - 4, x + 2, 58, z + 4)
    for x in (8, 38, 74, 104):
        m.box('steel', x - 2.4, 55, 12, x + 2.4, 58.6, 68)
    # the forge behind, open to the front
    m.box('kiln_clay', 34, 9, 56, 78, 34, 77)
    m.box('hull_dark', 32, 32, 54, 80, 37, 78.5)
    m.box('gold', 31.6, 36.4, 53.6, 80.4, 38, 78.9)
    m.box('chamber_void', 42, 13, 55.4, 70, 27, 56.4)
    for x in (44, 68):
        m.tube('hull_dark', Y, x, 0, 68, 38, 62, 4.6, 3.6)
        m.tube('gold', Y, x, 0, 68, 60.6, 63, 4.6, 5.2)
    # the anvil and the press' guides
    m.box('hull_dark', 44, 9, 26, 68, 14, 46)
    m.box('steel', 47, 14, 29, 65, 20, 43)
    m.box('hull', 45, 20, 27, 67, 23, 45)
    for x in (43, 69):
        m.tube('copper', Y, x, 0, 36, 9, 54, 1.7, sides=8)
        m.tube('gold', Y, x, 0, 36, 9, 12, 2.8, sides=8)
    m.box('hull', 40, 47, 28, 72, 54, 44)
    m.box('gold', 39.6, 46.2, 27.6, 72.4, 47.6, 44.4)
    # the rolling stands left and right
    for x0, x1 in ((13, 36), (76, 99)):
        for x in (x0, x1 - 3):
            m.box('hull_dark', x, 9, 24, x + 3, 36, 48)
            m.box('gold', x - .3, 35.4, 23.6, x + 3.3, 37, 48.4)
            m.tube('steel', X, 0, 28, 36, x - .6, x + 3.6, 3.4, sides=10)
            m.tube('steel', X, 0, 17, 36, x - .6, x + 3.6, 3.4, sides=10)
        m.box('steel', x0 + 2, 21.4, 14, x1 - 2, 22.8, 24)
        m.box('steel', x0 + 2, 21.4, 48, x1 - 2, 22.8, 58)
        m.tube('steel', X, 0, 17, 36, x0 + 3, x1 - 3, 4.6, sides=14)
        m.tube('copper', Y, (x0 + x1) / 2, 0, 62, 9, 40, 3)
        m.tube('gold', Y, (x0 + x1) / 2, 0, 62, 38, 41, 3.8)
        for k in range(3):
            m.box('rune', x0 + 5 + 5 * k, 25, 23.4, x0 + 7.4 + 5 * k, 31, 23.8)
        m.box('hull', x0 + 1, 24, 23.7, x1 - 1, 33, 25)
    # a shaft over the stands, with cogs: turns
    m.part = 1
    m.m[1] = [0, X, 0, 28, 36, 5]
    for x0, x1 in ((13, 36), (76, 99)):
        m.tube('steel', X, 0, 28, 36, x0 + 3, x1 - 3, 4.6, sides=14)
        for k in range(6):
            a = k * math.pi / 3
            y, z = 28 + 4.4 * math.sin(a), 36 + 4.4 * math.cos(a)
            m.box('gold', x0 + 5, y - .6, z - .6, x1 - 5, y + .6, z + .6)
        for x in (x0 - 3, x1 + 1):
            m.tube('copper', X, 0, 28, 36, x, x + 2, 7, inner=3, sides=16)
            for k in range(8):
                a = k * math.pi / 4
                y, z = 28 + 7.4 * math.sin(a), 36 + 7.4 * math.cos(a)
                m.box('copper', x, y - 1.1, z - 1.1, x + 2, y + 1.1, z + 1.1)
    # the hammer: rises and falls
    m.part = 2
    m.m[2] = [1, Y, 0, 0, 0, 5]
    m.tube('steel', Y, 56, 0, 36, 36, 48, 4.4, sides=12)
    m.box('hull_dark', 46, 30, 28, 66, 37, 44)
    m.box('gold', 45.6, 33, 27.6, 66.4, 34.6, 44.4)
    m.box('steel', 48, 27.4, 30, 64, 30, 42)
    for x in (43, 69):
        m.tube('gold', Y, x, 0, 36, 31, 36, 3, inner=1.7, sides=8)
        m.box('hull_dark', min(x, 56 + (-10 if x < 56 else 10)), 32, 34, max(x, 56 + (-10 if x < 56 else 10)), 35, 38)
    m.part = 3
    m.box('amber_liquid', 42.6, 13.4, 55.1, 69.4, 24, 55.8, 0xFFB050)
    m.box('glow', 50, 23, 32, 62, 24.6, 40, 0xFFC060)
    for x0, x1 in ((13, 36), (76, 99)):
        m.box('glow', x0 + 6, 22.8, 14, x1 - 6, 23.6, 58, 0xFF9A3C)
    for x in (44, 68):
        m.tube('glow', Y, x, 0, 68, 62.4, 63.4, 3.4, light=0xFF7A20)
    m.crown([(8, 60.4, 12, 1.5), (104, 60.4, 12, 1.5), (8, 60.4, 68, 1.5), (104, 60.4, 68, 1.5), (56, 58, 36, 1.4)])
    m.save()
    glyph(m.name, ['................', '..############..', '..############..', '..############..', '......####......', '......####......', '......####......', '......####......',
                   '................', '...##########...', '.##############.', '..############..', '.....######.....', '....########....', '...##########...', '................'])


def separatorium():
    m = Model('astral_separatorium', 5, 6, 5, 0x5CE0FF)
    W = D = 80
    m.plate(W, D)
    m.panel(40)
    # the middle drum: a cage round glass
    m.tube('hull_dark', Y, 40, 0, 42, 9, 15, 22, 19, sides=16)
    m.tube('gold', Y, 40, 0, 42, 15, 16.6, 19.6, sides=16)
    m.tube('hull', Y, 40, 0, 42, 62, 68, 19, 21, sides=16)
    m.tube('gold', Y, 40, 0, 42, 60.4, 62, 19.6, sides=16)
    m.tube('gold', Y, 40, 0, 42, 38, 39.6, 18.6, inner=16.6, sides=16)
    for k in range(8):
        a = (k + .5) * math.pi / 4
        x, z = 40 + 18 * math.cos(a), 42 + 18 * math.sin(a)
        m.tube('steel', Y, x, 0, z, 16, 61, 1.2, sides=6)
        m.box('stud', x - .9, 37.6, z - .9, x + .9, 40, z + .9)
    m.tube('chamber_cyan', Y, 40, 0, 42, 16.6, 60.4, 14.4, sides=16)
    # the head: dome, spire
    m.tube('hull_dark', Y, 40, 0, 42, 68, 75, 20, 13, sides=16)
    m.tube('gold', Y, 40, 0, 42, 74.4, 76, 13.8, sides=16)
    m.tube('steel', Y, 40, 0, 42, 76, 84, 5, 3.4, sides=8)
    m.tube('gold', Y, 40, 0, 42, 84, 85.4, 4.4, sides=8)
    # four vials on pillars, each another humour
    for (x, z, s, c) in ((10, 14, 'chamber_amber', 0xFFB040), (70, 14, 'chamber_rose', 0xFF6C9C), (10, 70, 'chamber_green', 0x6CF08C), (70, 70, 'chamber_ice', 0x9CE8FF)):
        m.pillar(x, z, 9, 24, 3)
        m.tube('hull_dark', Y, x, 0, z, 24, 27, 6.6, sides=10)
        m.tube(s, Y, x, 0, z, 27, 48, 5, sides=10)
        for k in range(4):
            a = (k + .5) * math.pi / 2
            m.tube('gold', Y, x + 5.6 * math.cos(a), 0, z + 5.6 * math.sin(a), 27, 48, .7, sides=6)
        m.tube('hull', Y, x, 0, z, 48, 51, 6.6, sides=10)
        m.tube('gold', Y, x, 0, z, 51, 54, 5, 1.6, sides=10)
        dx, dz = (1 if x < 40 else -1), (1 if z < 40 else -1)
        m.box('copper', min(x, x + 18 * dx), 52, z - 1.4, max(x, x + 18 * dx), 54.8, z + 1.4)
        m.box('copper', x + 18 * dx - 1.4, 52, min(z, z + 16 * dz), x + 18 * dx + 1.4, 54.8, max(z, z + 16 * dz))
        m.tube('gold', X, 0, 53.4, z, x + 8 * dx - 1, x + 8 * dx + 1, 2.4, sides=8)
        m.part = 3
        m.tube('glow', Y, x, 0, z, 25.6, 26.4, 7, inner=6, sides=10, light=c)
        m.part = 0
    for z in (24, 60):
        m.box('hull', 3, 9, z - 4, 15, 20, z + 4)
        m.box('hull', 65, 9, z - 4, 77, 20, z + 4)
        m.box('gold', 2.6, 19, z - 4.4, 15.4, 20.6, z + 4.4)
        m.box('gold', 64.6, 19, z - 4.4, 77.4, 20.6, z + 4.4)
        m.box('rune', 2.5, 11, z - 1.6, 2.9, 17, z + 1.6)
        m.box('rune', 77.1, 11, z - 1.6, 77.5, 17, z + 1.6)
    # the rotor in the glass (shows above and below it) and the ring of buckets round it
    m.part = 1
    m.m[1] = [0, Y, 40, 0, 42, 9]
    m.tube('gold', Y, 40, 0, 42, 44, 46.4, 17.4, inner=14.8, sides=16)
    m.tube('gold', Y, 40, 0, 42, 28, 30.4, 17.4, inner=14.8, sides=16)
    for k in range(6):
        a = k * math.pi / 3
        x, z = 40 + 15.6 * math.cos(a), 42 + 15.6 * math.sin(a)
        m.tube('copper', Y, x, 0, z, 26, 48, 1.8, sides=8)
        m.tube('steel', Y, x, 0, z, 47, 49.6, 2.3, sides=8)
        m.tube('steel', Y, x, 0, z, 24.4, 27, 2.3, sides=8)
    # the halo over the dome, the other way
    m.part = 2
    m.m[2] = [0, Y, 40, 0, 42, -2.2]
    m.tube('gold', Y, 40, 0, 42, 79, 81, 17, inner=14.6, sides=20)
    for k in range(4):
        a = k * math.pi / 2
        x, z = 40 + 15.8 * math.cos(a), 42 + 15.8 * math.sin(a)
        m.crystal('lens', x, 75.6, 84.4, z, 2.2)
    for k in range(2):
        m.box('steel', 40 - (15 if k == 0 else .7), 79.4, 42 - (.7 if k == 0 else 15), 40 + (15 if k == 0 else .7), 80.6, 42 + (.7 if k == 0 else 15))
    m.part = 3
    m.tube('glow', Y, 40, 0, 42, 16.8, 18, 16.4, inner=14.6, sides=16)
    m.tube('glow', Y, 40, 0, 42, 59, 60.2, 16.4, inner=14.6, sides=16)
    m.crystal('glow', 40, 86, 95, 42, 2.6)
    m.crown([(10, 54.4, 14, 1.4), (70, 54.4, 14, 1.4), (10, 54.4, 70, 1.4), (70, 54.4, 70, 1.4), (26, 69, 28, 1.3), (54, 69, 28, 1.3), (26, 69, 56, 1.3), (54, 69, 56, 1.3)])
    m.save()
    glyph(m.name, ['.......##.......', '......####......', '.......##.......', '.#....####....#.', '###...#..#...###', '.#...##..##...#.', '....##....##....', '..###......###..',
                   '..###......###..', '....##....##....', '.#...##..##...#.', '###...#..#...###', '.#....####....#.', '.......##.......', '......####......', '.......##.......'])


def manufactory():
    m = Model('cinder_manufactory', 7, 4, 5, 0xFF7A3C)
    W, D = 112, 80
    m.plate(W, D)
    m.panel(56)
    # left: the hearth tower
    m.box('kiln_clay', 6, 9, 14, 40, 40, 72)
    m.box('hull_dark', 4, 38, 12, 42, 44, 74)
    m.box('gold', 3.6, 43, 11.6, 42.4, 44.8, 74.4)
    m.tube('hull_dark', Y, 23, 0, 52, 44, 60, 10, 6, sides=12)
    m.tube('gold', Y, 23, 0, 52, 59, 62, 7, 8, sides=12)
    for x in (6, 40):
        for z in (14, 72):
            m.box('hull', x - 2, 9, z - 2, x + 2, 40, z + 2)
            m.box('stud', x - 2.4, 22, z - 2.4, x + 2.4, 24, z + 2.4)
    m.tube('gold', Z, 23, 24, 0, 11.4, 14.4, 11, inner=8.6, sides=16)
    m.tube('chamber_void', Z, 23, 24, 0, 13, 14.2, 8.8, sides=16)
    for z in (28, 44, 60):
        m.box('hull_dark', 4.6, 14, z - 4.4, 6.4, 32, z + 4.4)
        for k in range(3):
            m.box('vent', 4.3, 17 + 5 * k, z - 3, 4.8, 19 + 5 * k, z + 3)
    # right: the makers' tower
    m.box('hull', 72, 9, 14, 106, 20, 72)
    m.box('gold', 71.6, 19, 13.6, 106.4, 20.8, 72.4)
    for x in (74, 104):
        for z in (16, 70):
            m.pillar(x, z, 20, 50, 1.8)
    m.box('hull_dark', 70, 50, 12, 108, 56, 74)
    m.box('gold', 69.6, 55, 11.6, 108.4, 56.8, 74.4)
    m.box('chamber_amber', 76, 21, 60, 102, 48, 69)
    m.tube('copper', Y, 98, 0, 62, 56, 63, 3.4)
    m.tube('copper', Y, 80, 0, 62, 56, 61, 3.4)
    for k in range(4):
        m.box('steel', 77 + 7 * k, 20.8, 22, 81 + 7 * k, 25, 30)
        m.tube('copper', Y, 79 + 7 * k, 0, 26, 25, 27.4, 1.6, sides=8)
    m.box('rune', 107.8, 24, 30, 108.2, 44, 32)
    m.box('rune', 107.8, 24, 54, 108.2, 44, 56)
    # the line between them
    m.box('hull_dark', 40, 9, 30, 72, 18, 54)
    m.box('belt', 38, 18, 32, 74, 19.6, 52)
    for z in (31, 53):
        m.box('gold', 38, 18, z - .8, 74, 21, z + .8)
    m.box('steel', 44, 9, 60, 68, 30, 74)
    m.box('gold', 43.6, 29, 59.6, 68.4, 30.8, 74.4)
    m.tube('copper', X, 0, 34, 67, 40, 72, 2.4, sides=10)
    m.tube('gold', X, 0, 34, 67, 54, 58, 3.4, sides=10)
    m.box('hull', 42, 48, 38, 70, 52, 46)
    m.box('gold', 42, 51, 37.6, 70, 52.6, 46.4)
    # the great cog on the hearth's flank and its little ones: turn
    m.part = 1
    m.m[1] = [0, Z, 89, 34, 0, 3]
    m.tube('copper', Z, 89, 34, 0, 13, 15.4, 10, inner=6.4, sides=20)
    m.tube('gold', Z, 89, 34, 0, 12.6, 15.8, 2.6, sides=10)
    for k in range(10):
        a = k * math.pi / 5
        x, y = 89 + 10.6 * math.cos(a), 34 + 10.6 * math.sin(a)
        m.box('copper', x - 1.3, y - 1.3, 13, x + 1.3, y + 1.3, 15.4)
    m.box('steel', 82, 33, 13.6, 96, 35, 15)
    m.box('steel', 88, 27, 13.6, 90, 41, 15)
    # the arm over the belt: down and up
    m.part = 2
    m.m[2] = [1, Y, 0, 0, 0, 4]
    m.tube('steel', Y, 56, 0, 42, 32, 50, 2.6, sides=10)
    m.box('hull_dark', 50, 29, 37, 62, 33, 47)
    m.box('gold', 49.6, 32, 36.6, 62.4, 33.4, 47.4)
    for x in (52, 60):
        m.box('steel', x - 1, 25, 39, x + 1, 29, 45)
    m.part = 3
    m.tube('amber_liquid', Z, 23, 24, 0, 12.4, 13.2, 8.4, sides=16, light=0xFF8A30)
    m.tube('glow', Y, 23, 0, 52, 61, 62.4, 6, light=0xFF7A20)
    m.box('glow', 51, 19.6, 38, 61, 23, 46, 0xFFC060)
    for k in range(4):
        m.tube('glow', Y, 79 + 7 * k, 0, 26, 27.4, 28.6, 1.2, sides=8, light=0xFFD070)
    m.crown([(6, 44.8, 14, 1.4), (40, 44.8, 14, 1.4), (6, 44.8, 72, 1.4), (72, 56.8, 14, 1.3), (106, 56.8, 14, 1.3), (106, 56.8, 72, 1.3)])
    m.save()
    glyph(m.name, ['.......##.......', '......###.......', '.....####.#.....', '....#####.##....', '...######.###...', '...##.#######...', '..##...######...', '..##....##.##...',
                   '..##........##..', '...##......##...', '....########....', '................', '.##############.', '.##.##.##.##.##.', '.##############.', '................'])


def arena():
    m = Model('duskbell_arena', 5, 6, 5, 0xB07CFF)
    W = D = 80
    c = 40
    m.plate(W, D)
    m.panel(c)
    # the pit: a dark well with a gold lip, spikes in it
    m.tube('hull_dark', Y, c, 0, c, 9, 14, 30, 28.4, inner=22, sides=20)
    m.tube('gold', Y, c, 0, c, 14, 15.4, 28.8, inner=21.6, sides=20)
    m.tube('chamber_void', Y, c, 0, c, 9, 9.6, 22, sides=20)
    for r, n, h in ((7, 5, 9), (15, 11, 7)):
        for k in range(n):
            a = 2 * math.pi * k / n + r
            x, z = c + r * math.cos(a), c + r * math.sin(a)
            m.tube('steel', Y, x, 0, z, 9.4, 9.4 + h, 1.5, .1, sides=6)
            m.tube('gold', Y, x, 0, z, 9.4, 10.4, 1.9, sides=6)
    # low walls of dark glass between the pillars, a rail on them
    for a, b in ((16, 64),):
        for q in (4, 74.4):
            m.box('chamber_void', a, 9, q, b, 21, q + 1.6)
            m.box('chamber_void', q, 9, a, q + 1.6, 21, b)
            m.box('gold', a, 21, q - .5, b, 22.4, q + 2.1)
            m.box('gold', q - .5, 21, a, q + 2.1, 22.4, b)
    # four pillars, each with a claw that bends to the middle
    for x in (8, 72):
        for z in (8, 72):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 6.5, 9, z - 6.5, x + 6.5, 16, z + 6.5)
            m.box('gold', x - 6.9, 15, z - 6.9, x + 6.9, 16.6, z + 6.9)
            m.tube('hull_dark', Y, x, 0, z, 16, 60, 5.4, 4, sides=8)
            for y in (28, 44):
                m.tube('gold', Y, x, 0, z, y, y + 1.8, 6, 5.6, sides=8)
            m.tube('steel', Y, x, 0, z, 58, 62, 5, 6.4, sides=8)
            m.box('rune', x - .9, 30, z - 5.2 if z < c else z + 4.9, x + .9, 42, z - 4.9 if z < c else z + 5.2)
            px, py, pz = x, 62, z
            for k, (o, y, r) in enumerate(((3, 70, 4.6), (9, 77, 4), (17, 82, 3.4), (25, 85, 2.8))):
                qx, qz = x + dx * o, z + dz * o
                m.box('hull_dark', min(px, qx) - r, py - 1.5, min(pz, qz) - r, max(px, qx) + r, y, max(pz, qz) + r)
                m.box('gold', min(px, qx) - r - .3, y - 1.2, min(pz, qz) - r - .3, max(px, qx) + r + .3, y, max(pz, qz) + r + .3)
                px, py, pz = qx, y, qz
            m.tube('steel', Y, x + dx * 2, 0, z + dz * 2, 70, 80, 2.4, .3, sides=6)
            # a brazier on a bracket
            bx, bz = x + dx * 9, z + dz * 9
            m.box('steel', min(x, bx) - .8, 47, min(z, bz) - .8, max(x, bx) + .8, 48.6, max(z, bz) + .8)
            m.tube('copper', Y, bx, 0, bz, 48, 52, 1.6, 3.6, sides=10)
            m.tube('gold', Y, bx, 0, bz, 51.4, 52.6, 4, inner=2.8, sides=10)
            m.part = 3
            m.crystal('glow', bx, 51, 59, bz, 2.4)
            m.part = 0
    # the crown the claws hold, the bell's yoke
    m.tube('hull_dark', Y, c, 0, c, 80, 88, 11, 8, sides=12)
    m.tube('gold', Y, c, 0, c, 79, 80.6, 12, sides=12)
    m.tube('gold', Y, c, 0, c, 87.4, 89, 8.8, sides=12)
    m.tube('steel', Y, c, 0, c, 89, 93, 3, 1.4, sides=8)
    # round the pit's rim: a ring of blades, turns
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 6]
    m.tube('steel', Y, c, 0, c, 17, 19, 25.4, inner=23, sides=24)
    for k in range(8):
        a = k * math.pi / 4
        for r, w in ((21.4, 1.5), (18.6, 1.1), (16.2, .7)):
            x, z = c + r * math.cos(a), c + r * math.sin(a)
            m.box('steel', x - w * 1.6, 17.5, z - w * 1.6, x + w * 1.6, 18.5, z + w * 1.6)
        x, z = c + 24.2 * math.cos(a), c + 24.2 * math.sin(a)
        m.tube('gold', Y, x, 0, z, 16.4, 19.8, 2, sides=8)
    # the bell: sinks and rises
    m.part = 2
    m.m[2] = [1, Y, 0, 0, 0, 3]
    m.tube('steel', Y, c, 0, c, 66, 81, 1.8, sides=8)
    m.tube('gold', Y, c, 0, c, 64, 67, 4, 3, sides=12)
    for y0, y1, r0, r1 in ((60, 64, 12.6, 6), (52, 60, 14.6, 12.6), (44, 52, 16.6, 14.6), (39, 44, 20.4, 16.6)):
        m.tube('copper', Y, c, 0, c, y0, y1, r0, r1, sides=20)
    m.tube('gold', Y, c, 0, c, 37.4, 39.2, 21.4, 21, sides=20)
    m.tube('gold', Y, c, 0, c, 51, 52.6, 15.6, 15.2, sides=20)
    m.tube('gold', Y, c, 0, c, 59.2, 60.6, 13.4, sides=20)
    m.tube('hull_dark', Y, c, 0, c, 37, 37.5, 19, sides=20)
    m.tube('steel', Y, c, 0, c, 31, 38, 1.4, sides=8)
    m.tube('gold', Y, c, 0, c, 28, 32.4, 3.2, sides=12)
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        x, z = c + 16.4 * math.cos(a), c + 16.4 * math.sin(a)
        m.box('rune', x - 1, 45.6, z - 1, x + 1, 50, z + 1)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 9.7, 10.2, 20.6, inner=18.8, sides=20)
    m.tube('glow', Y, c, 0, c, 9.7, 10.2, 11.6, inner=10.4, sides=20)
    m.crystal('glow', c, 92, 96, c, 1.6)
    m.crown([(10, 79, 10, 1.6), (70, 79, 10, 1.6), (10, 79, 70, 1.6), (70, 79, 70, 1.6), (40, 88, 31, 1.2), (40, 88, 49, 1.2), (31, 88, 40, 1.2), (49, 88, 40, 1.2)])
    m.save()
    glyph(m.name, ['.......##.......', '......####......', '.....######.....', '....########....', '....########....', '...##########...', '...##########...', '...##########...',
                   '..############..', '..############..', '.##############.', '################', '................', '......####......', '.......##.......', '................'])


def vault():
    """An hourglass as high as the hall, green dust in it, between four caskets."""
    m = Model('waning_vault', 5, 5, 5, 0x9CF05A)
    c = 40
    m.plate(80, 80)
    m.panel(c)
    # the cradle under the glass and the yoke over it
    m.tube('hull_dark', Y, c, 0, c, 9, 14, 23, 20, sides=20)
    m.tube('gold', Y, c, 0, c, 13.4, 15, 20.8, sides=20)
    m.tube('hull_dark', Y, c, 0, c, 66, 71, 20, 23, sides=20)
    m.tube('gold', Y, c, 0, c, 65, 66.6, 20.8, sides=20)
    m.tube('hull', Y, c, 0, c, 71, 74, 19, 12, sides=20)
    m.tube('gold', Y, c, 0, c, 73.4, 75, 12.8, sides=20)
    # the glass: two bells that meet in a throat
    bells = ((15, 22, 15, 16.4), (22, 29, 16.4, 13.4), (29, 35, 13.4, 7.4), (35, 38.6, 7.4, 3.2))
    for y0, y1, r0, r1 in bells:
        m.tube('chamber_green', Y, c, 0, c, y0, y1, r0, r1, sides=16)
        m.tube('chamber_green', Y, c, 0, c, 80 - y1, 80 - y0, r1, r0, sides=16)
    m.tube('gold', Y, c, 0, c, 38.2, 41.8, 5, sides=12)
    m.tube('steel', Y, c, 0, c, 39.2, 40.8, 6, sides=12)
    # six rods round it, ringed at the throat
    for k in range(6):
        a = (k + .5) * math.pi / 3
        x, z = c + 19 * math.cos(a), c + 19 * math.sin(a)
        m.tube('steel', Y, x, 0, z, 14, 66, 1.5, sides=8)
        for y in (17, 39, 61):
            m.tube('gold', Y, x, 0, z, y, y + 2, 2.3, sides=8)
    # the caskets in the corners, each with a window and a pipe to the cradle
    for x in (13, 67):
        for z in (13, 67):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 8.5, 9, z - 8.5, x + 8.5, 13, z + 8.5)
            m.box('hull', x - 7.5, 13, z - 7.5, x + 7.5, 31, z + 7.5)
            m.box('gold', x - 8.1, 29.6, z - 8.1, x + 8.1, 31.4, z + 8.1)
            m.tube('hull_dark', Y, x, 0, z, 31.4, 37, 8, 4, sides=8)
            m.tube('gold', Y, x, 0, z, 36.6, 38, 4.6, sides=8)
            for q in (-1, 1):
                m.box('chamber_green', x + q * 7.5 - .5, 16, z - 4, x + q * 7.5 + .5, 26, z + 4)
                m.box('chamber_green', x - 4, 16, z + q * 7.5 - .5, x + 4, 26, z + q * 7.5 + .5)
                m.box('gold', x + q * 7.8 - .5, 26, z - 5, x + q * 7.8 + .5, 27.4, z + 5)
                m.box('gold', x - 5, 26, z + q * 7.8 - .5, x + 5, 27.4, z + q * 7.8 + .5)
            m.box('copper', min(x, x + 12 * dx), 32, z - 1.3, max(x, x + 12 * dx), 34.6, z + 1.3)
            m.tube('copper', Y, x + 12 * dx, 0, z, 11, 34.6, 1.7, sides=8)
            m.tube('gold', Y, x + 12 * dx, 0, z, 33.8, 35.4, 2.4, sides=8)
    # the moons round the throat: full to new
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 2]
    m.tube('steel', Y, c, 0, c, 47.4, 49, 28, inner=26.4, sides=28)
    m.tube('gold', Y, c, 0, c, 46.8, 49.6, 26.6, inner=25.8, sides=28)
    for k in range(8):
        a = k * math.pi / 4
        x, z = c + 27.4 * math.cos(a), c + 27.4 * math.sin(a)
        m.tube('chamber_void', Y, x, 0, z, 45.6, 50.8, 4, sides=12)
        r = abs(4 - k) / 4 * 3.4
        if r > .3:
            m.tube('lens', Y, x, 0, z, 50.8, 51.6, r, sides=12)
            m.tube('lens', Y, x, 0, z, 44.8, 45.6, r, sides=12)
    # a hand on the yoke that sweeps back
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -6]
    m.box('gold', c - 1, 75.4, c - 17, c + 1, 76.6, c + 6)
    m.tube('gold', Y, c, 0, c - 14, 75, 77, 2.6, inner=1.4, sides=10)
    m.tube('steel', Y, c, 0, c, 75, 78.4, 2.6, 1.6, sides=10)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 15.2, 16.2, 17.4, inner=15.6, sides=16)
    m.tube('glow', Y, c, 0, c, 63.8, 64.8, 17.4, inner=15.6, sides=16)
    m.tube('glow', Y, c, 0, c, 18, 62, .9, sides=6)
    m.crown([(13, 38, 13, 1.7), (67, 38, 13, 1.7), (13, 38, 67, 1.7), (67, 38, 67, 1.7), (24, 72, 40, 1.4), (56, 72, 40, 1.4), (40, 72, 24, 1.4), (40, 72, 56, 1.4)])
    m.save()
    glyph(m.name, ['.##############.', '..############..', '...#........#...', '...#.######.#...', '...##.####.##...', '....##.##.##....', '.....##..##.....', '......####......',
                   '......####......', '.....##..##.....', '....##.##.##....', '...##..##..##...', '...#..####..#...', '...#.######.#...', '..############..', '.##############.'])


def ball(m, skin, x, y, z, r, n=8, sides=20):
    """A ball of rings, one over the other."""
    for k in range(n):
        a, b = math.pi * (k / n - .5), math.pi * ((k + 1) / n - .5)
        m.tube(skin, Y, x, 0, z, y + r * math.sin(a), y + r * math.sin(b), max(.4, r * math.cos(a)), max(.4, r * math.cos(b)), sides=sides)


def worldheart():
    """A small star held between two crowns, rings turning round it, on four horned pylons."""
    m = Model('astral_worldheart', 7, 7, 7, 0xFF6AD5)
    W = 112
    c, h = 56, 58
    m.plate(W, W)
    m.panel(c)
    # the lower crown
    m.tube('hull_dark', Y, c, 0, c, 9, 15, 32, 28, sides=24)
    m.tube('gold', Y, c, 0, c, 14.4, 16, 28.8, sides=24)
    m.tube('hull', Y, c, 0, c, 16, 22, 21, 15, sides=20)
    m.tube('gold', Y, c, 0, c, 21.4, 23, 15.8, sides=20)
    m.tube('steel', Y, c, 0, c, 23, 30, 9, 6, sides=12)
    m.tube('gold', Y, c, 0, c, 29.4, 31, 7, sides=12)
    m.tube('lens', Y, c, 0, c, 31, 36, 4.6, .6, sides=10)
    # the upper one
    m.tube('lens', Y, c, 0, c, 80, 85, .6, 4.6, sides=10)
    m.tube('gold', Y, c, 0, c, 85, 86.6, 7, sides=12)
    m.tube('steel', Y, c, 0, c, 86, 93, 6, 9, sides=12)
    m.tube('hull', Y, c, 0, c, 93, 98, 15, 20, sides=20)
    m.tube('gold', Y, c, 0, c, 92.4, 94, 15.8, sides=20)
    m.tube('hull_dark', Y, c, 0, c, 98, 104, 24, 20, sides=24)
    m.tube('gold', Y, c, 0, c, 97.4, 99, 24.8, sides=24)
    m.tube('gold', Y, c, 0, c, 103.4, 105, 20.6, sides=24)
    m.tube('hull', Y, c, 0, c, 105, 109, 12, 6, sides=16)
    m.tube('gold', Y, c, 0, c, 108.4, 110, 6.8, sides=16)
    # vessels for the plasmas round the foot, each another colour
    for k, (s, light) in enumerate((('chamber_rose', 0xFF6C9C), ('chamber_ice', 0x9CE8FF), ('chamber_amber', 0xFFB040), ('chamber_cyan', 0x5CE0FF), ('chamber_green', 0x6CF08C), ('chamber_rose', 0xFF6C9C), ('chamber_ice', 0x9CE8FF),
                                    ('chamber_amber', 0xFFB040))):
        a = (k + .5) * math.pi / 4
        x, z = c + 41 * math.cos(a), c + 41 * math.sin(a)
        if abs(x - c) < 18 and z < c:
            z += 3
        m.tube('hull_dark', Y, x, 0, z, 9, 13, 6, sides=10)
        m.tube(s, Y, x, 0, z, 13, 25, 4.4, sides=10)
        m.tube('gold', Y, x, 0, z, 25, 28, 5.6, 2, sides=10)
        m.box('steel', min(x, c + 28 * math.cos(a)) - .8, 26, min(z, c + 28 * math.sin(a)) - .8, min(x, c + 28 * math.cos(a)) + .8, 27.6, max(z, c + 28 * math.sin(a)) + .8)
        m.part = 3
        m.tube('glow', Y, x, 0, z, 12.6, 13.6, 6.2, inner=5, sides=10, light=light)
        m.part = 0
    # four pylons that lean in and hold the upper crown
    for x in (10, 102):
        for z in (10, 102):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 8.5, 9, z - 8.5, x + 8.5, 20, z + 8.5)
            m.box('gold', x - 9, 18.6, z - 9, x + 9, 20.4, z + 9)
            m.tube('hull_dark', Y, x, 0, z, 20, 74, 7, 5, sides=8)
            for y in (32, 48, 62):
                m.tube('gold', Y, x, 0, z, y, y + 2, 7.6, 7, sides=8)
            for q in (0, 1):
                ex, ez = (x + dx * 6.4, z) if q == 0 else (x, z + dz * 6.4)
                m.box('rune', ex - (.4 if q == 0 else 1.1), 35, ez - (1.1 if q == 0 else .4), ex + (.4 if q == 0 else 1.1), 47, ez + (1.1 if q == 0 else .4))
            m.tube('steel', Y, x, 0, z, 73, 78, 6.6, 8, sides=8)
            px, py, pz = x, 78, z
            for o, y, r in ((4, 87, 5.8), (11, 94, 5), (19, 99, 4.4), (27, 102, 3.8), (33, 103, 3.4)):
                qx, qz = x + dx * o, z + dz * o
                m.box('hull_dark', min(px, qx) - r, py - 1.5, min(pz, qz) - r, max(px, qx) + r, y, max(pz, qz) + r)
                m.box('gold', min(px, qx) - r - .3, y - 1.3, min(pz, qz) - r - .3, max(px, qx) + r + .3, y, max(pz, qz) + r + .3)
                px, py, pz = qx, y, qz
            m.tube('hull_dark', Y, x, 0, z, 87, 97, 3.4, 1.6, sides=8)
            m.tube('gold', Y, x, 0, z, 96.4, 98, 2.2, sides=8)
            # a lance towards the star
            m.box('copper', min(x, x + dx * 14), h - 2, min(z, z + dz * 5) - 0, max(x, x + dx * 14), h + 2, max(z, z + dz * 5))
            m.crystal('lens', x + dx * 15, h - 5, h + 5, z + dz * 5, 2.6)
    # the star, and what shows while it burns
    ball(m, 'chamber_rose', c, h, c, 13)
    m.part = 3
    for r, y in ((13.6, 0), (12.2, 6), (12.2, -6)):
        m.tube('glow', Y, c, 0, c, h + y - .8, h + y + .8, r, inner=r - 2, sides=20)
    m.tube('glow', Y, c, 0, c, 34, h - 12.6, 1.3, sides=8)
    m.tube('glow', Y, c, 0, c, h + 12.6, 82, 1.3, sides=8)
    m.crystal('glow', c, 110, 112, c, 1.4)
    # its rings
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 4]
    m.tube('gold', X, 0, h, c, c - 1.6, c + 1.6, 21, inner=18.6, sides=28)
    m.tube('steel', X, 0, h, c, c - 2.4, c + 2.4, 20.2, inner=19.4, sides=28)
    m.tube('steel', Y, c, 0, c, h - 1.2, h + 1.2, 23.4, inner=21, sides=28)
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        m.tube('gold', Y, c + 22.2 * math.cos(a), 0, c + 22.2 * math.sin(a), h - 3, h + 3, 2.2, sides=8)
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -2.4]
    m.tube('gold', Z, c, h, 0, c - 1.5, c + 1.5, 27.6, inner=25.4, sides=32)
    m.tube('hull_dark', Z, c, h, 0, c - 2.2, c + 2.2, 26.9, inner=26.1, sides=32)
    for k in range(8):
        a = k * math.pi / 4
        m.tube('steel', Z, c + 26.5 * math.cos(a), h + 26.5 * math.sin(a), 0, c - 3, c + 3, 2, sides=8)
    m.crown([(10, 98, 10, 2), (102, 98, 10, 2), (10, 98, 102, 2), (102, 98, 102, 2), (34, 104, 56, 1.6), (78, 104, 56, 1.6), (56, 104, 34, 1.6), (56, 104, 78, 1.6)])
    m.save()
    glyph(m.name, ['......####......', '....##....##....', '...#...##...#...', '..#....##....#..', '.#.....##.....#.', '.#...######...#.', '#...########...#', '#.############.#',
                   '#.############.#', '#...########...#', '.#...######...#.', '.#.....##.....#.', '..#....##....#..', '...#...##...#...', '....##....##....', '......####......'])



def smeltery():
    """A great cauldron over violet fire, six phials of essentia on a wheel over it, a retort at each corner."""
    m = Model('thaumic_essentia_smeltery', 5, 5, 5, 0xC58CFF)
    c = 40
    m.plate(80, 80)
    m.panel(c)
    # the hearth: a ring of ribs with fire between them
    m.tube('hull_dark', Y, c, 0, c, 9, 12, 24, 22, sides=20)
    m.tube('gold', Y, c, 0, c, 11.6, 13, 22.8, sides=20)
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        x, z = c + 17.5 * math.cos(a), c + 17.5 * math.sin(a)
        m.tube('hull_dark', Y, x, 0, z, 12.6, 22, 2.8, 2, sides=8)
        m.tube('gold', Y, x, 0, z, 20.6, 22.4, 2.7, sides=8)
    # the cauldron on them
    for y0, y1, r0, r1 in ((22, 25, 11, 16.4), (25, 31, 16.4, 19.6), (31, 38, 19.6, 19.6), (38, 42, 19.6, 17.4)):
        m.tube('hull', Y, c, 0, c, y0, y1, r0, r1, sides=24)
    m.tube('gold', Y, c, 0, c, 30, 31.6, 20.2, sides=24)
    m.tube('copper', Y, c, 0, c, 41.6, 44.6, 19.6, inner=16.4, sides=24)
    m.tube('gold', Y, c, 0, c, 44, 45.4, 20.2, inner=16, sides=24)
    m.tube('chamber_void', Y, c, 0, c, 41.6, 43, 16.6, sides=24)
    for k in range(6):
        a = k * math.pi / 3
        x, z = c + 19.4 * math.cos(a), c + 19.4 * math.sin(a)
        m.tube('steel', Y, x, 0, z, 33, 37, 2.2, sides=8)
        m.tube('stud', Y, x, 0, z, 37, 38.4, 1.5, .8, sides=8)
    # corner retorts, each piped to the rim
    for x in (12, 68):
        for z in (12, 68):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 8, 9, z - 8, x + 8, 13, z + 8)
            m.box('gold', x - 8.5, 12, z - 8.5, x + 8.5, 13.6, z + 8.5)
            m.tube('steel', Y, x, 0, z, 13.6, 17, 6.4, 5.4, sides=12)
            m.tube('lens', Y, x, 0, z, 17, 30, 5.2, sides=12)
            m.tube('gold', Y, x, 0, z, 22.6, 24, 5.8, sides=12)
            m.tube('copper', Y, x, 0, z, 30, 36, 6.2, 2.4, sides=12)
            m.tube('copper', Y, x, 0, z, 36, 52, 1.9, sides=8)
            m.box('copper', min(x, x + 15 * dx) - (1.6 if dx < 0 else 0), 49.4, z - 1.6, max(x, x + 15 * dx) + (1.6 if dx > 0 else 0), 52.6, z + 1.6)
            m.box('copper', x + 15 * dx - 1.6, 49.4, min(z, z + 15 * dz), x + 15 * dx + 1.6, 52.6, max(z, z + 15 * dz))
            m.tube('copper', Y, x + 15 * dx, 0, z + 15 * dz, 44, 52, 1.9, sides=8)
            m.tube('gold', Y, x, 0, z, 47.6, 49.4, 2.8, sides=8)
            m.tube('gold', Y, x + 15 * dx, 0, z, 48.8, 53.2, 2.6, sides=8)
    # the still over it: a stem, a dome, a finial
    m.tube('steel', Y, c, 0, c, 43, 66, 2.2, sides=10)
    m.tube('hull_dark', Y, c, 0, c, 66, 69, 13, 11.6, sides=20)
    m.tube('gold', Y, c, 0, c, 65.4, 66.8, 13.6, sides=20)
    m.tube('copper', Y, c, 0, c, 69, 74, 11, 6, sides=20)
    m.tube('gold', Y, c, 0, c, 73.4, 75, 6.6, sides=16)
    m.tube('steel', Y, c, 0, c, 75, 78, 2.6, 1, sides=8)
    # the wheel of phials, each an aspect: turns
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 3]
    m.tube('gold', Y, c, 0, c, 59.4, 61, 15.4, inner=13.6, sides=28)
    m.tube('gold', Y, c, 0, c, 55, 57, 4, sides=10)
    for k, (s, light) in enumerate((('chamber_amber', 0xFFE070), ('chamber_rose', 0xFF6A3C), ('chamber_cyan', 0x4CC8FF), ('chamber_green', 0x5CE070), ('chamber_ice', 0xF0F4FF), ('chamber_rose', 0xC060FF))):
        a = k * math.pi / 3
        x, z = c + 14.5 * math.cos(a), c + 14.5 * math.sin(a)
        for q in (5, 8.4, 11.6):
            m.tube('steel', Y, c + q * math.cos(a), 0, c + q * math.sin(a), 59.6, 60.8, 1.2, sides=6)
        m.tube('gold', Y, x, 0, z, 57.4, 62, 2.6, sides=10)
        m.tube(s, Y, x, 0, z, 49.6, 57.4, 3.4, sides=10)
        m.tube('gold', Y, x, 0, z, 48.4, 49.8, 3.7, 3.7, sides=10)
        m.tube('glow', Y, x, 0, z, 50.4, 55, 2.2, sides=8, light=light)
        m.tube('steel', Y, x, 0, z, 46.6, 48.4, .5, 1.6, sides=8)
    # the brew heaves
    m.part = 2
    m.m[2] = [1, Y, 0, 0, 0, .7]
    m.tube('glow', Y, c, 0, c, 42.4, 43.8, 15.6, sides=24, light=0xA05CE8)
    for x, z, r in ((34, 36, 3), (46, 38, 2.2), (39, 48, 2.6), (47, 47, 1.6), (31, 44, 1.6)):
        m.tube('glow', Y, x, 0, z, 43.6, 45, r, r * .5, sides=10, light=0xD8A8FF)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 13, 13.8, 14.4, sides=20, light=0x9A50FF)
    for k in range(8):
        a = k * math.pi / 4
        r = 13.4 if k % 2 else 9
        m.crystal('glow', c + r * math.cos(a), 13.4, 21.4 if k % 2 else 23, c + r * math.sin(a), 2.2, 0xB46CFF if k % 2 else 0xE4B8FF)
    for x in (12, 68):
        for z in (12, 68):
            m.tube('glow', Y, x, 0, z, 17.4, 26, 3.6, sides=10)
    m.crown([(12, 52, 12, 1.6), (68, 52, 12, 1.6), (12, 52, 68, 1.6), (68, 52, 68, 1.6), (29, 69, 40, 1.4), (51, 69, 40, 1.4), (40, 69, 29, 1.4), (40, 69, 51, 1.4)])
    m.save()
    glyph(m.name, ['................', '...#...#....#...', '..#...##...##...', '..##...#....#...', '...#..#....#....', '................', '.##############.', '################',
                   '.##..........##.', '.##############.', '.##############.', '..############..', '...##########...', '....#......#....', '...#........#...', '................'])


def collider():
    """A ring that two lights run round against each other, through a barrel of coils for each of the four forces."""
    m = Model('celestial_collider', 7, 5, 7, 0x7CB8FF)
    c, h, R = 56, 41, 43
    m.plate(112, 112)
    m.panel(c)
    # what it stands on
    m.tube('hull_dark', Y, c, 0, c, 9, 13, 53, 51, sides=32)
    m.tube('gold', Y, c, 0, c, 12.6, 14, 51.6, inner=49, sides=32)
    # the ring: a pipe of glass between two hoops
    m.tube('hull_dark', Y, c, 0, c, h - 11, h - 6, R + 7, inner=R - 7, sides=32)
    m.tube('gold', Y, c, 0, c, h - 6.4, h - 5, R + 7.6, inner=R - 7.6, sides=32)
    m.tube('chamber_ice', Y, c, 0, c, h - 5, h + 5, R + 3.6, inner=R - 3.6, sides=32)
    m.tube('gold', Y, c, 0, c, h + 5, h + 6.4, R + 7.6, inner=R - 7.6, sides=32)
    m.tube('hull_dark', Y, c, 0, c, h + 6, h + 10, R + 7, inner=R - 7, sides=32)
    m.tube('steel', Y, c, 0, c, h + 9.6, h + 11, R + 4, inner=R - 4, sides=32)
    # magnets round it, and a leg under each second one
    for k in range(16):
        if k % 4 == 0:
            continue
        a = k * math.pi / 8
        x, z = c + R * math.cos(a), c + R * math.sin(a)
        m.tube('steel', Y, x, 0, z, h - 13, h - 5.4, 7.4, sides=8)
        m.tube('steel', Y, x, 0, z, h + 5.4, h + 13, 7.4, sides=8)
        m.tube('copper', Y, x, 0, z, h - 5.4, h - 3.6, 8.2, inner=5, sides=8)
        m.tube('copper', Y, x, 0, z, h + 3.6, h + 5.4, 8.2, inner=5, sides=8)
        m.tube('gold', Y, x, 0, z, h + 13, h + 14.4, 5.4, 3.6, sides=8)
        for s in (-1, 1):
            ex, ez = x + s * 7.6 * math.cos(a), z + s * 7.6 * math.sin(a)
            m.tube('hull_dark', Y, ex, 0, ez, h - 6, h + 6, 1.7, sides=6)
        if k % 2 == 0:
            m.tube('hull_dark', Y, x, 0, z, 12, 28, 6, 4, sides=8)
            m.tube('gold', Y, x, 0, z, 19, 20.6, 5.8, sides=8)
            for s in (-1, 1):
                m.crystal('lens', x + s * 7 * math.sin(a), 14, 23, z - s * 7 * math.cos(a), 1.8)
    # the four detectors
    for k, light in enumerate((0x5CE0FF, 0xFFB040, 0xFF6C9C, 0xB46CFF)):
        ax = Z if k % 2 == 0 else X
        x, z = ((c + R, c), (c, c + R), (c - R, c), (c, c - R))[k]
        at = z if ax == Z else x
        def coil(skin, a, b, r, inner=0, light=None):
            m.tube(skin, ax, x, h, z, at + a, at + b, r, inner=inner, sides=16, light=light)
        for s in (-1, 1):
            coil('hull', min(s * 9, s * 14), max(s * 9, s * 14), 12.4, 6)
            coil('gold', min(s * 13.6, s * 15), max(s * 13.6, s * 15), 11, 6)
            coil('gold', min(s * 8, s * 9.6), max(s * 8, s * 9.6), 12.9, 6)
        coil('hull_dark', -9, 9, 11, 8)
        for s in (-5, 0, 5):
            coil('copper', s - 1.4, s + 1.4, 11.9, 9)
        m.box('hull_dark', x - (11 if ax == X else 7), 12, z - (7 if ax == X else 11), x + (11 if ax == X else 7), 31, z + (7 if ax == X else 11))
        m.box('gold', x - (11.4 if ax == X else 7.4), 26, z - (7.4 if ax == X else 11.4), x + (11.4 if ax == X else 7.4), 27.4, z + (7.4 if ax == X else 11.4))
        m.part = 3
        for s in (-2.5, 2.5):
            coil('glow', s - .7, s + .7, 11.7, 10, light)
        m.part = 0
        m.tube('steel', Y, x, 0, z, h + 11, h + 15, 3.4, 2.2, sides=8)
        m.crystal('glow', x, h + 15, h + 24, z, 2.4, light)
    # the heart: where what is hit is caught
    m.tube('hull', Y, c, 0, c, 9, 15, 20, 17, sides=20)
    m.tube('gold', Y, c, 0, c, 14.6, 16, 17.6, sides=20)
    m.tube('steel', Y, c, 0, c, 16, 28, 8, 6, sides=12)
    m.tube('gold', Y, c, 0, c, 27.6, 29, 8, sides=12)
    m.tube('hull_dark', Y, c, 0, c, 29, 32, 10, 12, sides=16)
    m.tube('hull_dark', Y, c, 0, c, 50, 54, 12, 9, sides=16)
    m.tube('gold', Y, c, 0, c, 31.4, 32.8, 12.6, sides=16)
    m.tube('gold', Y, c, 0, c, 49.4, 50.8, 12.6, sides=16)
    ball(m, 'chamber_ice', c, h, c, 9)
    m.tube('steel', Y, c, 0, c, 54, 66, 5, 3, sides=10)
    m.tube('gold', Y, c, 0, c, 59, 60.4, 5.4, sides=10)
    m.tube('gold', Y, c, 0, c, 65.4, 67, 4, sides=10)
    m.crystal('lens', c, 67, 79, c, 3.4)
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        x, z = c + 11 * math.cos(a), c + 11 * math.sin(a)
        m.tube('steel', Y, x, 0, z, 32, 50, 1.6, sides=8)
        for r in (16, 21, 26, 31):
            m.tube('copper', Y, c + r * math.cos(a), 0, c + r * math.sin(a), h - 2.2, h + 2.2, 3.4, sides=8)
    # the lights, one lot each way
    for part, turn, off, light in ((1, 9, 0, 0x9CE8FF), (2, -9, math.pi / 8, 0xFFC860)):
        m.part = part
        m.m[part] = [0, Y, c, 0, c, turn]
        for k in range(4):
            for t in range(5):
                a = off + k * math.pi / 2 - t * .07 * (1 if turn > 0 else -1)
                m.tube('glow', Y, c + R * math.cos(a), 0, c + R * math.sin(a), h - 2.6 + t * .4, h + 2.6 - t * .4, 2.8 - t * .45, sides=8, light=light)
    m.part = 3
    m.tube('glow', Y, c, 0, c, h - 1, h + 1, 9.6, inner=8, sides=20)
    m.tube('glow', Y, c, 0, c, 15.4, 16.4, 13, inner=11.4, sides=20)
    m.crystal('glow', c, 32.6, 49.6, c, 2.2, 0xDFF4FF)
    m.crown([(c + R * math.cos(k * math.pi / 8), h + 14, c + R * math.sin(k * math.pi / 8), 1.5) for k in range(16) if k % 4 != 0 and k % 2 == 0] + [(c - 9, 54, c, 1.6), (c + 9, 54, c, 1.6), (c, 54, c - 9, 1.6), (c, 54, c + 9, 1.6)])
    m.save()
    glyph(m.name, ['......####......', '....##....##....', '...#........#...', '..#....##....#..', '.#.....##.....#.', '.#..#......#..#.', '#....#....#....#', '#..#...##...#..#',
                   '#..#...##...#..#', '#....#....#....#', '.#..#......#..#.', '.#.....##.....#.', '..#....##....#..', '...#........#...', '....##....##....', '......####......'])


def chipworks():
    """A chip the size of a room on its bench, cut by light from a gantry; ten small works stand round it."""
    m = Model('runelight_chipworks', 7, 5, 7, 0x8CFFC0)
    c = 56
    m.plate(112, 112)
    m.panel(c)
    # the bench, in steps
    m.box('hull_dark', 24, 13, 24, 88, 18, 88)
    m.box('gold', 23, 17.4, 23, 89, 19, 89)
    m.box('hull', 28, 19, 28, 84, 27, 84)
    m.box('gold', 27, 26.4, 27, 85, 28, 85)
    for x in (28, 84):
        for z in (28, 84):
            m.tube('steel', Y, x, 0, z, 13, 29, 3.4, sides=8)
            m.tube('gold', Y, x, 0, z, 28.4, 30, 3.8, sides=8)
    # the chip: a dark die on a ceramic, legs on all four sides
    m.box('hull_dark', 33, 28, 33, 79, 31, 79)
    for k in range(9):
        q = 36 + k * 5
        for a, b in ((29.5, 33.5), (78.5, 82.5)):
            m.box('gold', a, 28.4, q - 1, b, 29.8, q + 1)
            m.box('gold', q - 1, 28.4, a, q + 1, 29.8, b)
    m.box('chamber_ice', 43, 31, 43, 69, 33.4, 69)
    m.box('gold', 42, 31, 42, 70, 32, 70)
    # its lines, lit
    m.part = 3
    for k in range(4):
        for d, l in ((-9, 9), (-3, 12), (3, 12), (9, 9)):
            a, b = 70, 70 + l * .72
            if k == 0:
                m.box('glow', a, 31, c + d - .6, b, 31.7, c + d + .6, light=0x8CFFC0)
            elif k == 1:
                m.box('glow', c + d - .6, 31, a, c + d + .6, 31.7, b, light=0x7CD8FF)
            elif k == 2:
                m.box('glow', 112 - b, 31, c + d - .6, 112 - a, 31.7, c + d + .6, light=0x8CFFC0)
            else:
                m.box('glow', c + d - .6, 31, 112 - b, c + d + .6, 31.7, 112 - a, light=0x7CD8FF)
    for x in (48, 56, 64):
        for z in (48, 56, 64):
            m.box('glow', x - 2.4, 33.2, z - 2.4, x + 2.4, 33.9, z + 2.4, light=0xC8FFE0 if (x + z) % 16 else 0x9CC8FF)
    m.part = 0
    # the gantry
    for x in (9, 103):
        for z in (9, 103):
            m.tube('hull_dark', Y, x, 0, z, 12, 66, 5, 4, sides=8)
            for y in (16, 40, 62):
                m.tube('gold', Y, x, 0, z, y, y + 1.8, 5.8, sides=8)
            m.tube('steel', Y, x, 0, z, 66, 74, 6.4, 5, sides=8)
            m.tube('gold', Y, x, 0, z, 74, 75.4, 5.4, sides=8)
            m.crystal('lens', x, 75, 80, z, 2.4)
    for q in (9, 103):
        m.box('hull', 9, 67, q - 3, 103, 72, q + 3)
        m.box('gold', 9, 71.6, q - 3.5, 103, 72.8, q + 3.5)
        m.box('hull', q - 3, 67, 9, q + 3, 72, 103)
        m.box('gold', q - 3.5, 71.6, 9, q + 3.5, 72.8, 103)
    m.box('hull_dark', 9, 67.4, c - 4, 103, 71.4, c + 4)
    m.box('hull_dark', c - 4, 67.6, 9, c + 4, 71.2, 103)
    # what cuts: a lens in a tapering head
    m.tube('hull', Y, c, 0, c, 60, 76, 14, sides=16)
    m.tube('gold', Y, c, 0, c, 75.4, 77, 14.6, sides=16)
    m.tube('gold', Y, c, 0, c, 59.4, 61, 14.6, sides=16)
    m.tube('hull_dark', Y, c, 0, c, 52, 60, 6, 13, sides=16)
    m.tube('gold', Y, c, 0, c, 51, 52.4, 6.4, sides=16)
    m.crystal('lens', c, 44, 52, c, 3.4)
    # ten works round it, each with a light of its own
    lights = (0x5CE0FF, 0x8CFFC0, 0xFFD070, 0xFF9C6C, 0xFF7CB0, 0xC48CFF, 0x7C9CFF, 0xB8FF7C, 0xFFF0A0, 0x9CFFF0)
    spots = [(28, 101), (56, 101), (84, 101), (11, 40), (11, 72), (101, 40), (101, 72), (28, 11), (84, 11), (56, 15)]
    for (x, z), light in zip(spots[:9], lights):
        m.tube('hull_dark', Y, x, 0, z, 13, 17, 7, 6, sides=8)
        m.tube('hull', Y, x, 0, z, 17, 31, 5.6, sides=8)
        m.tube('gold', Y, x, 0, z, 20, 21.4, 6.2, sides=8)
        m.tube('gold', Y, x, 0, z, 29, 30.4, 6.2, sides=8)
        m.tube('steel', Y, x, 0, z, 31, 34, 5, 2.6, sides=8)
        m.part = 3
        m.tube('glow', Y, x, 0, z, 23.6, 26.6, 6, sides=8, light=light)
        m.crystal('glow', x, 34, 41, z, 1.9, light)
        m.part = 0
        dx, dz = c - x, c - z
        n = math.hypot(dx, dz)
        for t in (8, 13):  # a pipe to the bench
            m.tube('copper', Y, x + dx / n * t, 0, z + dz / n * t, 13, 16.6, 2.2, sides=8)
    # runes round the light, one ring each way
    for part, turn, r, y, light in ((1, 5, 21, 46, 0x8CFFC0), (2, -7, 27, 40, 0x9CC8FF)):
        m.part = part
        m.m[part] = [0, Y, c, 0, c, turn]
        m.tube('glow', Y, c, 0, c, y - .5, y + .5, r + .5, inner=r - .5, sides=32, light=light)
        for k in range(8):
            a = k * math.pi / 4
            m.crystal('glow', c + r * math.cos(a), y - 3.4, y + 3.4, c + r * math.sin(a), 1.5, light)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 33, 45, .8, 1.5, sides=8, light=0xE4FFF2)
    m.tube('glow', Y, c, 0, c, 66, 69, 14.4, sides=16, light=0x8CFFC0)
    m.crown([(x, 77, z, 1.7) for x in (9, 103) for z in (9, 103)] + [(c - 10, 77, c, 1.6), (c + 10, 77, c, 1.6), (c, 77, c - 10, 1.6), (c, 77, c + 10, 1.6)])
    m.save()
    glyph(m.name, ['................', '...#.#.##.#.#...', '...#.#.##.#.#...', '.##############.', '...#........#...', '.###.######.###.', '...#.#....#.#...', '.###.#.##.#.###.',
                   '.###.#.##.#.###.', '...#.#....#.#...', '.###.######.###.', '...#........#...', '.##############.', '...#.#.##.#.#...', '...#.#.##.#.#...', '................'])


def stillpoint():
    """A drop of matter held perfectly still: a cold sphere between two horns, caged in slow rings, under a crown of ice."""
    m = Model('stillpoint_forge', 9, 7, 9, 0x9FDCFF)
    c = 72
    m.plate(144, 144)
    m.panel(c)
    # a round dais in three steps, a channel of light between them
    m.tube('hull_dark', Y, c, 0, c, 13, 18, 50, 48, sides=16)
    m.tube('gold', Y, c, 0, c, 17.4, 19, 48.6, sides=16)
    m.tube('hull', Y, c, 0, c, 19, 25, 38, 36, sides=16)
    m.tube('gold', Y, c, 0, c, 24.4, 26, 36.6, sides=16)
    m.tube('hull_dark', Y, c, 0, c, 26, 31, 25, 22, sides=16)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 18.6, 19.6, 43.6, inner=41.4, sides=32, light=0x4CB0FF)
    m.tube('glow', Y, c, 0, c, 25.6, 26.6, 31.4, inner=29.6, sides=32, light=0x3C98F8)
    m.part = 0
    # the lower horn and, from the roof, the upper one
    m.tube('hull', Y, c, 0, c, 31, 42, 14, 5, sides=16)
    m.tube('gold', Y, c, 0, c, 31, 32.6, 14.6, sides=16)
    m.tube('gold', Y, c, 0, c, 40.6, 42.4, 6, sides=16)
    m.crystal('lens', c, 41, 47, c, 2.6)
    m.tube('hull', Y, c, 0, c, 78, 98, 5, 17, sides=16)
    m.tube('gold', Y, c, 0, c, 77.6, 79.4, 6, sides=16)
    m.tube('gold', Y, c, 0, c, 96.6, 98.4, 17.6, sides=16)
    m.crystal('lens', c, 73, 79, c, 2.6)
    # eight cold coils on the dais, each with a pipe in
    for k in range(8):
        a = (k + .5) * math.pi / 4
        x, z = c + 44 * math.cos(a), c + 44 * math.sin(a)
        m.tube('hull_dark', Y, x, 0, z, 18, 22, 5.6, 5, sides=8)
        m.tube('chamber_ice', Y, x, 0, z, 22, 36, 4, sides=8)
        for y in (24, 28, 32):
            m.tube('copper', Y, x, 0, z, y, y + 1.6, 4.9, sides=8)
        m.tube('gold', Y, x, 0, z, 36, 38, 5, 3.4, sides=8)
        m.crystal('glow', x, 38, 44, z, 1.7, 0x5CC0FF)
        px, pz = c + 32 * math.cos(a), c + 32 * math.sin(a)
        m.tube('copper', Y, px, 0, pz, 25, 29, 2.4, sides=8)
        m.tube('gold', Y, px, 0, pz, 29, 30, 3, sides=8)
    # four pillars, and beams to the roof ring
    for x in (10, 134):
        for z in (10, 134):
            m.tube('hull_dark', Y, x, 0, z, 12, 96, 6, 4.6, sides=8)
            for y in (18, 50, 90):
                m.tube('gold', Y, x, 0, z, y, y + 2, 6.8, sides=8)
            m.tube('steel', Y, x, 0, z, 96, 106, 7.4, 6, sides=8)
            m.tube('gold', Y, x, 0, z, 106, 107.4, 6.4, sides=8)
            m.crystal('chamber_ice', x, 107, 111.5, z, 2.8)
    for q in (10, 134):
        m.box('hull', 10, 97, q - 3.4, 134, 103, q + 3.4)
        m.box('gold', 10, 102.4, q - 4, 134, 104, q + 4)
        m.box('hull', q - 3.4, 97, 10, q + 3.4, 103, 134)
        m.box('gold', q - 4, 102.4, 10, q + 4, 104, 134)
    m.box('hull_dark', 10, 98, c - 4, 134, 102, c + 4)
    m.box('hull_dark', c - 4, 98.2, 10, c + 4, 101.8, 134)
    m.tube('hull', Y, c, 0, c, 97, 105, 20, sides=16)
    m.tube('gold', Y, c, 0, c, 104.4, 106, 20.6, sides=16)
    # what is stilled: a sphere in slices, bright at the heart
    m.part = 3
    for k in range(8):
        y0, y1 = 48 + k * 3, 51 + k * 3
        r = lambda y: math.sqrt(max(4, 13 ** 2 - (y - 60) ** 2))
        m.tube('glow', Y, c, 0, c, y0, y1, r(y0), r(y1), sides=16, light=(0x1C58D8, 0x2C78E8, 0x3C98F8, 0x5CB8FF, 0x5CB8FF, 0x3C98F8, 0x2C78E8, 0x1C58D8)[k])
    m.tube('glow', Y, c, 0, c, 98.6, 100.4, 20.8, sides=16, light=0x4CB0FF)
    # its cage: rings that hardly turn, and frost at rest between them
    for part, turn, r, y, light in ((1, 2, 24, 60, 0x5CC0FF), (2, -3, 30, 66, 0x4CB0FF), (2, -3, 30, 54, 0x4CB0FF)):
        m.part = part
        m.m[part] = [0, Y, c, 0, c, turn]
        m.tube('gold', Y, c, 0, c, y - .9, y + .9, r + .8, inner=r - .8, sides=32)
        for k in range(12):
            a = k * math.pi / 6
            m.crystal('glow', c + r * math.cos(a), y - 3.2, y + 3.2, c + r * math.sin(a), 1.3, light)
    m.crown([(x, 111, z, 1.6) for x in (10, 134) for z in (10, 134)] + [(c - 14, 106, c, 1.8), (c + 14, 106, c, 1.8), (c, 106, c - 14, 1.8), (c, 106, c + 14, 1.8)])
    m.save()
    glyph(m.name, ['.......##.......', '....#..##..#....', '.....#.##.#.....', '..#...####...#..', '...#...##...#...', '......####......', '...#.######.#...', '####.######.####',
                   '####.######.####', '...#.######.#...', '......####......', '...#...##...#...', '..#...####...#..', '.....#.##.#.....', '....#..##..#....', '.......##.......'])


metalworks()
separatorium()
manufactory()
arena()
vault()
worldheart()
smeltery()
collider()
chipworks()
stillpoint()


def dock():
    """A quay for things that never land: a slim brass ship on its pad under a gate of stars, and drones that come and go."""
    m = Model('starward_dock', 7, 7, 7, 0x7FA8FF)
    c = 56
    m.plate(112, 112)
    m.panel(c)
    # the pad: two steps, a ring of light, eight lamps
    m.tube('hull_dark', Y, c, 0, c, 13, 18, 38, 36, sides=16)
    m.tube('gold', Y, c, 0, c, 17.4, 19, 36.8, sides=16)
    m.tube('hull', Y, c, 0, c, 19, 23, 25, 22, sides=16)
    m.tube('gold', Y, c, 0, c, 22.4, 24, 22.6, sides=16)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 18.6, 19.6, 32, inner=30, sides=32, light=0x4C78FF)
    m.part = 0
    for k in range(8):
        a = (k + .5) * math.pi / 4
        x, z = c + 33.6 * math.cos(a), c + 33.6 * math.sin(a)
        m.tube('hull_dark', Y, x, 0, z, 18, 23, 3, 2.4, sides=8)
        m.crystal('glow', x, 23, 28, z, 1.5, 0x5C90FF)
    # the ship: four fins, engine, a ribbed hull with portholes, a crystal for its prow
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        for r, y0, y1 in ((22, 24, 40), (18.4, 28, 52), (15, 34, 62)):
            x, z = c + r * math.cos(a), c + r * math.sin(a)
            m.tube('gold' if r == 22 else 'hull_dark', Y, x, 0, z, y0, y1, 2.6, 1.8, sides=8)
    m.tube('steel', Y, c, 0, c, 26, 33, 11, 7.6, sides=16)
    m.tube('hull', Y, c, 0, c, 33, 48, 10, 15.4, sides=16)
    m.tube('steel', Y, c, 0, c, 48, 70, 15.4, 14, sides=16)
    m.tube('hull', Y, c, 0, c, 70, 84, 14, 9, sides=16)
    m.tube('hull_dark', Y, c, 0, c, 84, 93, 9, 4.4, sides=16)
    for y, r in ((33, 10.6), (47.4, 16.2), (58, 15.6), (69, 15), (83.4, 9.8), (92, 5.2)):
        m.tube('gold', Y, c, 0, c, y, y + 1.8, r, sides=16)
    m.crystal('lens', c, 93, 108, c, 4)
    for k in range(8):
        a = k * math.pi / 4
        m.crystal('glow', c + 15.2 * math.cos(a), 50, 56.4, c + 15.2 * math.sin(a), 1.8, 0x5C90FF)
        m.crystal('glow', c + 14.6 * math.cos(a), 61.4, 67.8, c + 14.6 * math.sin(a), 1.8, 0x5C90FF)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 23.6, 26.4, 9, 10, sides=16, light=0x3C68FF)
    m.part = 0
    # four masts with cranes that reach for the ship, and the gate above
    for x in (9, 103):
        for z in (9, 103):
            m.tube('hull_dark', Y, x, 0, z, 12, 97, 5, 3.6, sides=8)
            for y in (18, 44, 70, 90):
                m.tube('gold', Y, x, 0, z, y, y + 2, 5.6, sides=8)
            m.tube('steel', Y, x, 0, z, 97, 105, 6, 5, sides=8)
            m.tube('gold', Y, x, 0, z, 105, 106.4, 5.4, sides=8)
            m.crystal('glow', x, 106.4, 111.5, z, 2, 0x5C90FF)
    for x in (9, 103): # arms from the sides, so that the front stays open
        s = 1 if x < c else -1
        m.box('steel', min(x, x + s * 32), 73, c - 2.4, max(x, x + s * 32), 76, c + 2.4)
        m.box('gold', min(x + s * 28, x + s * 32), 68, c - 1.6, max(x + s * 28, x + s * 32), 73, c + 1.6)
        m.box('hull_dark', x - 2.6, 71, 9, x + 2.6, 78, 103)
        m.box('gold', x - 3.2, 77.4, 9, x + 3.2, 79, 103)
    for q in (9, 103):
        m.box('hull', 9, 97, q - 3.2, 103, 102.4, q + 3.2)
        m.box('gold', 9, 102, q - 3.8, 103, 103.4, q + 3.8)
        m.box('hull', q - 3.2, 97, 9, q + 3.2, 102.4, 103)
        m.box('gold', q - 3.8, 102, 9, q + 3.8, 103.4, 103)
    # the gate of stars turns one way, the drones the other
    for part, turn, r, y, light in ((1, 2, 38, 100, 0x5C90FF), (2, -5, 30, 88, 0x5C90FF)):
        m.part = part
        m.m[part] = [0, Y, c, 0, c, turn]
        m.tube('gold', Y, c, 0, c, y - .8, y + .8, r + .8, inner=r - .8, sides=32)
        n = 12 if part == 1 else 4
        for k in range(n):
            a = k * 2 * math.pi / n
            x, z = c + r * math.cos(a), c + r * math.sin(a)
            if part == 1:
                m.crystal('glow', x, y - 3, y + 3, z, 1.3, light)
            else:
                m.tube('hull_dark', Y, x, 0, z, y - 3, y + 3, 5, 3, sides=8)
                m.tube('gold', Y, x, 0, z, y + 2.6, y + 4, 3.8, sides=8)
                m.crystal('glow', x, y - 7, y - 2.6, z, 2, light)
    m.crown([(x, 111, z, 1.6) for x in (9, 103) for z in (9, 103)] + [(c, 108, c, 2)])
    m.save()
    glyph(m.name, ['.......##.......', '......####......', '......####......', '.....##..##.....', '.....##..##.....', '.....######.....', '.....######.....', '.....##..##.....',
                   '.....##..##.....', '....########....', '...#.######.#...', '..##.######.##..', '..#...####...#..', '......#..#......', '#......##......#', '################'])



def daystar():
    """A small sun held over a basin of brass, eight mirrors like petals around it, and the sails that catch its light."""
    m = Model('daystar_array', 9, 5, 9, 0xFFA030)
    c = 72
    m.plate(144, 144)
    m.panel(c)
    # the basin: three steps, a ring of fire, and the cup below the sun
    m.tube('hull_dark', Y, c, 0, c, 9, 14, 50, 47, sides=32)
    m.tube('gold', Y, c, 0, c, 13.4, 15, 47.6, sides=32)
    m.tube('hull', Y, c, 0, c, 15, 19, 34, 31, sides=32)
    m.tube('gold', Y, c, 0, c, 18.4, 20, 31.4, sides=32)
    m.tube('steel', Y, c, 0, c, 20, 27, 14, 9, sides=16)
    m.tube('hull_dark', Y, c, 0, c, 27, 34, 6, 6, sides=16)
    m.tube('gold', Y, c, 0, c, 33, 38, 7, 15, inner=0, sides=16)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 14.6, 15.6, 42, inner=39.6, sides=32, light=0xFF8A18)
    m.tube('glow', Y, c, 0, c, 19.6, 20.6, 24, inner=22, sides=32, light=0xFF8A18)
    m.part = 0
    # eight mirrors, each a petal of three leaves that lean outward
    for k in range(8):
        a = (k + .5) * math.pi / 4
        ca, sa = math.cos(a), math.sin(a)
        for n, (r, y0, y1, w) in enumerate(((44, 14, 30, 6.4), (50, 26, 46, 8), (55.4, 42, 64, 6.4))):
            x, z = c + r * ca, c + r * sa
            m.tube('hull_dark', Y, x, 0, z, y0, y1, w, w - 1, sides=6)
            xi, zi = c + (r - 2.2) * ca, c + (r - 2.2) * sa
            m.tube('steel', Y, xi, 0, zi, y0 + 1, y1 - 1, w - .6, w - 1.6, sides=6)
            m.tube('gold', Y, x, 0, z, y1 - 1, y1 + .8, w - .4, sides=6)
        x, z = c + 55.4 * ca, c + 55.4 * sa
        m.crystal('glow', x, 64.8, 74, z, 2.2, 0xFFA030)
        m.crystal('glow', c + 46.4 * ca, 32, 42, c + 46.4 * sa, 1.8, 0xFFA030)
    # the sun
    m.part = 3
    ball(m, 'glow', c, 57, c, 14, n=10, sides=24)
    m.part = 0
    # sails: an inner ring one way, an outer ring the other
    for part, turn, r, y, n in ((1, 3, 21, 57, 6), (2, -2, 31, 57, 10)):
        m.part = part
        m.m[part] = [0, Y, c, 0, c, turn]
        m.tube('gold', Y, c, 0, c, y - .7, y + .7, r + .7, inner=r - .7, sides=32)
        for k in range(n):
            a = k * 2 * math.pi / n
            x, z = c + r * math.cos(a), c + r * math.sin(a)
            m.tube('steel', Y, x, 0, z, y - 5, y + 5, 2.8, 2.8, sides=6)
            m.tube('gold', Y, x, 0, z, y - 6, y - 5, 3.2, sides=6)
            m.tube('gold', Y, x, 0, z, y + 5, y + 6, 3.2, sides=6)
    m.crown([(c, 57, c, 5)] + [(c + 55.4 * math.cos((k + .5) * math.pi / 4), 74, c + 55.4 * math.sin((k + .5) * math.pi / 4), 1.6) for k in range(8)])
    m.save()
    glyph(m.name, ['.......##.......', '..#....##....#..', '...#........#...', '......####......', '....########....', '...###....###...', '...##......##...', '##.##..##..##.##',
                   '##.##..##..##.##', '...##......##...', '...###....###...', '....########....', '......####......', '...#........#...', '..#....##....#..', '.......##.......'])


dock()
daystar()


def eclipse():
    """A black sun held still: a dark ball in a burning corona, three great rings about it, and four horns that keep it there."""
    m = Model('eclipse_matrix', 9, 7, 9, 0xB06CFF)
    c, h = 72, 64
    m.plate(144, 144)
    m.panel(c)
    # the well below it
    m.tube('hull_dark', Y, c, 0, c, 9, 15, 46, 43, sides=32)
    m.tube('gold', Y, c, 0, c, 14.4, 16, 43.6, sides=32)
    m.tube('hull', Y, c, 0, c, 16, 21, 32, 28, sides=32)
    m.tube('gold', Y, c, 0, c, 20.4, 22, 28.6, sides=32)
    m.tube('steel', Y, c, 0, c, 22, 29, 13, 8, sides=16)
    m.tube('gold', Y, c, 0, c, 28.4, 30, 8.8, sides=16)
    m.crystal('lens', c, 30, 40, c, 3.4)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 15.6, 16.6, 39.4, inner=37, sides=32, light=0x9040F0)
    m.tube('glow', Y, c, 0, c, 21.6, 22.6, 23, inner=20.6, sides=32, light=0x9040F0)
    m.tube('glow', Y, c, 0, c, 38, h - 14, .9, sides=8, light=0x9040F0)
    m.part = 0
    # flasks for what steadies it, one by one round the well
    for k, (s, light) in enumerate((('chamber_rose', 0xFF6C9C), ('chamber_ice', 0x9CE8FF), ('chamber_amber', 0xFFB040), ('chamber_green', 0x6CF08C)) * 2):
        a = k * math.pi / 4
        x, z = c + 36 * math.cos(a), c + 36 * math.sin(a)
        m.tube('hull_dark', Y, x, 0, z, 16, 19, 5.4, sides=10)
        m.tube(s, Y, x, 0, z, 19, 30, 4, sides=10)
        m.tube('gold', Y, x, 0, z, 30, 32.6, 5, 2, sides=10)
        m.part = 3
        m.tube('glow', Y, x, 0, z, 18.4, 19.2, 5.8, inner=4.6, sides=10, light=light)
        m.part = 0
    # four horns
    for x in (12, 132):
        for z in (12, 132):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 8.5, 9, z - 8.5, x + 8.5, 19, z + 8.5)
            m.box('gold', x - 9, 17.6, z - 9, x + 9, 19.4, z + 9)
            m.tube('hull_dark', Y, x, 0, z, 19, 58, 7, 5.6, sides=8)
            for y in (28, 42, 55):
                m.tube('gold', Y, x, 0, z, y, y + 1.8, 7.4, sides=8)
            for k in range(12): # each leans a little further in than the one below
                o, y0, r = 26 * (k / 11) ** 1.45, 56 + 44 * (k / 11) ** .8, 5.6 - .26 * k
                m.tube('steel' if k % 3 == 2 else 'hull_dark', Y, x + dx * o, 0, z + dz * o, y0, y0 + 9 - .3 * k, r + .3, r - .3, sides=8)
                if k % 3 == 2:
                    m.tube('gold', Y, x + dx * o, 0, z + dz * o, y0 + 7.4 - .3 * k, y0 + 9.3 - .3 * k, r + .5, sides=8)
            m.crystal('glow', x + dx * 26, 105, 111.5, z + dz * 26, 2, 0xA050FF)
            m.box('rune', x + dx * 6.6, 32, z - 1.2, x + dx * 7.2, 40, z + 1.2)
            m.box('rune', x - 1.2, 32, z + dz * 6.6, x + 1.2, 40, z + dz * 7.2)
    # the black sun and its corona, seen from every side
    ball(m, 'chamber_void', c, h, c, 14, n=12, sides=28)
    m.part = 3
    m.tube('glow', Y, c, 0, c, h - .4, h + .4, 17, inner=14.2, sides=28, light=0xC060FF)
    m.tube('glow', Z, c, h, 0, c - .4, c + .4, 17, inner=14.2, sides=28, light=0xC060FF)
    m.tube('glow', X, 0, h, c, c - .4, c + .4, 17, inner=14.2, sides=28, light=0xC060FF)
    # the rings
    for part, turn, axis, r, skin in ((1, 3, X, 24, 'gold'), (2, -2, Z, 31, 'steel')):
        m.part = part
        m.m[part] = [0, Y, c, 0, c, turn]
        at = [c, h, c]
        at[axis] = 0
        m.tube(skin, axis, at[0], at[1], at[2], c - 1.8, c + 1.8, r + 1.2, inner=r - 1.2, sides=32)
        m.tube('hull_dark', axis, at[0], at[1], at[2], c - 2.6, c + 2.6, r + .5, inner=r - .5, sides=32)
        for k in range(8):
            a = (k + .5) * math.pi / 4
            u, v = r * math.cos(a), r * math.sin(a)
            p = (0, h + u, c + v) if axis == X else (c + u, h + v, 0)
            m.tube('gold', axis, p[0], p[1], p[2], c - 3.4, c + 3.4, 2.4, sides=8)
    m.part = 1
    m.tube('gold', Y, c, 0, c, h - 1, h + 1, 38.6, inner=36.8, sides=32)
    for k in range(6):
        a = k * math.pi / 3
        x, z = c + 37.6 * math.cos(a), c + 37.6 * math.sin(a)
        m.tube('hull_dark', Y, x, 0, z, h - 3.4, h + 3.4, 3, sides=8)
        m.crystal('glow', x, h + 3, h + 9, z, 1.6, 0xA050FF)
        m.crystal('glow', x, h - 9, h - 3, z, 1.6, 0xA050FF)
    m.crown([(c, 40, c, 1.2)] + [(x, 106, z, 1.2) for x in (38, 106) for z in (38, 106)])
    m.save()
    glyph(m.name, ['.......##.......', '..#....##....#..', '...#..####..#...', '....########....', '...##......##...', '..##........##..', '.##..........##.', '###..........###',
                   '###..........###', '.##..........##.', '..##........##..', '...##......##...', '....########....', '...#..####..#...', '..#....##....#..', '.......##.......'])


eclipse()


def empyrean():
    """2.26.0: a gold crown of seven horns floating over a small sun, on a stepped dais with a bowl for each ascension."""
    m = Model('empyrean_crown', 9, 7, 9, 0xFFD36B)
    c, h = 72, 62
    m.plate(144, 144)
    m.panel(c)
    # the dais
    for y0, y1, r0, r1, s, n in ((9, 14, 50, 48, 'hull_dark', 7), (14, 20, 38, 36, 'hull', 28), (20, 25, 24, 21, 'hull_dark', 28)):
        m.tube(s, Y, c, 0, c, y0, y1, r0, r1, sides=max(n, 28))
        m.tube('gold', Y, c, 0, c, y1 - .6, y1 + 1, r1 + .8, inner=r1 - 1.6, sides=28)
    m.tube('steel', Y, c, 0, c, 25, 34, 9, 12, sides=16)
    m.tube('gold', Y, c, 0, c, 33, 36, 12.6, 14, inner=9, sides=16)
    m.tube('lens', Y, c, 0, c, 33, 38, 8, 3, sides=14)
    # an offering bowl for each ascension, the first beside the door
    bowls = (0xFF6C9C, 0xFF9A3C, 0xFFD36B, 0x6CF08C, 0x5CE0FF, 0x7C8CFF, 0xC58CFF)
    for k in range(7):
        a = -math.pi / 2 + (k + .5) * 2 * math.pi / 7
        x, z = c + 43 * math.cos(a), c + 43 * math.sin(a)
        m.tube('hull_dark', Y, x, 0, z, 14, 17, 5.6, 4, sides=10)
        m.tube('steel', Y, x, 0, z, 17, 22, 2.2, 3, sides=10)
        m.tube('gold', Y, x, 0, z, 22, 26, 3.4, 6.4, inner=0, sides=12)
        m.part = 3
        m.tube('glow', Y, x, 0, z, 26, 26.8, 5.4, sides=12, light=bowls[k])
        m.crystal('glow', x, 27, 34, z, 1.8, bowls[k])
        m.part = 0
    # four columns, each with an arm that ends short of the crown
    for x in (12, 132):
        for z in (12, 132):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 9, 9, z - 9, x + 9, 18, z + 9)
            m.box('gold', x - 9.5, 16.6, z - 9.5, x + 9.5, 18.4, z + 9.5)
            m.tube('hull', Y, x, 0, z, 18, 74, 6.4, 5.4, sides=12)
            for y in (26, 44, 62):
                m.tube('gold', Y, x, 0, z, y, y + 2.2, 7, sides=12)
            m.box('rune', x + dx * 6, 31, z - 1.2, x + dx * 6.7, 41, z + 1.2)
            m.box('rune', x - 1.2, 31, z + dz * 6, x + 1.2, 41, z + dz * 6.7)
            m.tube('gold', Y, x, 0, z, 73, 78, 6.4, 8.6, sides=12)
            m.box('hull_dark', x - 8, 78, z - 8, x + 8, 84, z + 8)
            m.box('gold', x - 8.4, 82.8, z - 8.4, x + 8.4, 84.6, z + 8.4)
            for k in range(9): # one arm of close steps, with a gold rail on it
                o, q = 6 + 2.4 * k, 3.6 - .22 * k
                m.box('hull_dark', x + dx * o - q, 78.4 + .3 * k, z + dz * o - q, x + dx * o + q, 83.6, z + dz * o + q)
                m.box('gold', x + dx * o - q * .45, 83.4, z + dz * o - q * .45, x + dx * o + q * .45, 84.4, z + dz * o + q * .45)
            m.crystal('lens', x + dx * 29, 76, 88, z + dz * 29, 2.4)
            m.tube('hull_dark', Y, x, 0, z, 84.6, 98, 4.4, 1.4, sides=8)
            m.tube('gold', Y, x, 0, z, 96.8, 98.6, 2.2, sides=8)
    # the sun
    ball(m, 'chamber_amber', c, h, c, 12, n=12, sides=28)
    m.part = 3
    for k in range(12): # it burns while the hall works
        a, b = math.pi * (k / 12 - .5), math.pi * ((k + 1) / 12 - .5)
        m.tube('glow', Y, c, 0, c, h + 12.3 * math.sin(a), h + 12.3 * math.sin(b), max(.4, 12.3 * math.cos(a)), max(.4, 12.3 * math.cos(b)), sides=28, light=0xFF9A2E)
    m.tube('glow', Y, c, 0, c, h - .5, h + .5, 15.6, inner=12.4, sides=28, light=0xFFE9A0)
    m.tube('glow', Z, c, h, 0, c - .5, c + .5, 15.6, inner=12.4, sides=28, light=0xFFE9A0)
    m.tube('glow', X, 0, h, c, c - .5, c + .5, 15.6, inner=12.4, sides=28, light=0xFFE9A0)
    m.tube('glow', Y, c, 0, c, 37, h - 11.6, 1.2, sides=8, light=0xFFE9A0)
    m.tube('glow', Y, c, 0, c, h + 11.6, 84, .9, sides=8, light=0xFFE9A0)
    m.part = 0
    # the crown over it, which turns slowly
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 1.2]
    m.tube('gold', Y, c, 0, c, 78, 87, 29, 30.5, inner=27, sides=28)
    m.tube('hull_dark', Y, c, 0, c, 80.6, 84.4, 30.6, 31.2, inner=27.4, sides=28)
    m.tube('gold', Y, c, 0, c, 76.8, 78.6, 30.2, inner=26.6, sides=28)
    m.tube('gold', Y, c, 0, c, 86.4, 88.2, 32, inner=27.6, sides=28)
    for k in range(7):
        a = k * 2 * math.pi / 7
        x, z = c + 30.6 * math.cos(a), c + 30.6 * math.sin(a)
        m.crystal('glow', x, 78.6, 86.4, z, 2.6, bowls[k])
        for i in range(7): # a horn that leans out and then up
            o, y0, r = 29.4 + 5.2 * math.sin(i / 6 * math.pi * .6), 87 + 2.7 * i, 3.8 - .46 * i
            m.tube('gold', Y, c + o * math.cos(a), 0, c + o * math.sin(a), y0, y0 + 3.1, r, r - .4, sides=8)
        o = 29.4 + 5.2 * math.sin(math.pi * .6)
        m.crystal('glow', c + o * math.cos(a), 104.6, 111.5, c + o * math.sin(a), 1.5, bowls[k])
        b = a + math.pi / 7
        m.tube('gold', Y, c + 29.4 * math.cos(b), 0, c + 29.4 * math.sin(b), 87.4, 93, 2.2, .6, sides=8)
        m.crystal('lens', c + 29.4 * math.cos(b), 92, 96, c + 29.4 * math.sin(b), 1)
    # a ring about the sun
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -2.4]
    m.tube('gold', X, 0, h, c, c - 1.4, c + 1.4, 21.6, inner=19.4, sides=32)
    m.tube('steel', X, 0, h, c, c - 2.2, c + 2.2, 20.9, inner=20.1, sides=32)
    for k in range(7):
        a = k * 2 * math.pi / 7
        m.tube('steel', X, 0, h + 20.5 * math.cos(a), c + 20.5 * math.sin(a), c - 2.8, c + 2.8, 1.9, sides=8)
    m.crown([(x, 98.6, z, 1.5) for x in (12, 132) for z in (12, 132)])
    m.save()
    glyph(m.name, ['................', '#......##......#', '##.....##.....##', '#.#...#..#...#.#', '#..#..#..#..#..#', '#...##....##...#', '#..............#', '.#............#.',
                   '.##############.', '................', '.....######.....', '....########....', '....########....', '.....######.....', '.......##.......', '................'])


def dais(m, c, steps, sides=28):
    """Round steps with a gold rim: (y0, y1, radius, skin)."""
    for y0, y1, r, skin in steps:
        m.tube(skin, Y, c, 0, c, y0, y1, r, r - 1.4, sides=sides)
        m.tube('gold', Y, c, 0, c, y1 - .6, y1 + .8, r - .7, inner=r - 3, sides=sides)


def leyheart():
    """2.26.0: a crystal heart floating over a basin, four pylons with coils that lean to it; the lightning is client.HallFx's."""
    m = Model('leyheart', 7, 6, 7, 0xC58CFF)
    c, h = 56, 66
    m.plate(112, 112)
    m.panel(c)
    dais(m, c, ((9, 13, 38, 'hull_dark'), (13, 17, 27, 'hull')))
    m.tube('steel', Y, c, 0, c, 17, 26, 6, 10, sides=16)
    m.tube('gold', Y, c, 0, c, 25, 29, 11, 15, inner=8, sides=20)
    m.tube('lens', Y, c, 0, c, 24, 27, 9, sides=16)
    for x in (12, 100): # the pylons
        for z in (12, 100):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 8, 9, z - 8, x + 8, 17, z + 8)
            m.box('gold', x - 8.5, 15.8, z - 8.5, x + 8.5, 17.4, z + 8.5)
            m.tube('hull', Y, x, 0, z, 17, 70, 5.8, 4.2, sides=12)
            for k in range(6): # copper windings
                m.tube('copper' if k % 2 else 'gold', Y, x, 0, z, 24 + 7 * k, 27 + 7 * k, 7 - .25 * k, sides=12)
            m.box('rune', x + dx * 5.6, 20, z - 1.2, x + dx * 6.2, 23.4, z + 1.2)
            for k in range(7): # an arm that leans in
                o, q = 1.4 * k, 4.4 - .36 * k
                m.box('hull_dark', x + dx * o - q, 68 + 2.4 * k, z + dz * o - q, x + dx * o + q, 71.4 + 2.4 * k, z + dz * o + q)
            m.tube('gold', Y, x + dx * 9.4, 0, z + dz * 9.4, 84, 87, 3, 4, sides=10)
            m.crystal('lens', x + dx * 9.4, 82, 95, z + dz * 9.4, 2.6)
            m.part = 3
            m.crystal('glow', x + dx * 9.4, 80, 96, z + dz * 9.4, 3)
            m.part = 0
    # four jars of essentia at the foot
    for k in range(4):
        a = k * math.pi / 2
        x, z = c + 33 * math.cos(a), c + 33 * math.sin(a)
        if k == 3: continue # the door's side
        m.tube('hull_dark', Y, x, 0, z, 13, 16, 6, 5, sides=12)
        m.tube('chamber_blue', Y, x, 0, z, 16, 27, 4.4, sides=12)
        m.tube('gold', Y, x, 0, z, 27, 29, 5, 3.4, sides=12)
        m.tube('copper', Y, x, 0, z, 29, 33, 1.4, sides=8)
    # the heart
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 1]
    m.tube('chamber_violet', Y, c, 0, c, h - 21, h - 3, .6, 11.5, sides=8)
    m.tube('chamber_violet', Y, c, 0, c, h - 3, h + 7, 11.5, 9.5, sides=8)
    m.tube('chamber_violet', Y, c, 0, c, h + 7, h + 21, 9.5, .6, sides=8)
    for k in range(4):
        a = k * math.pi / 2 + .4
        m.crystal('glow', c + 15 * math.cos(a), h - 8, h + 6, c + 15 * math.sin(a), 2.2)
    m.part = 3
    m.tube('glow', Y, c, 0, c, h - 11, h + 11, 3, 3, sides=8, light=0xD8A0FF)
    # a gold cage of two rings about it
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -2]
    for axis in (X, Z):
        at = [c, h, c]
        at[axis] = 0
        m.tube('gold', axis, at[0], at[1], at[2], c - 1.2, c + 1.2, 25.6, inner=23.6, sides=32)
        m.tube('steel', axis, at[0], at[1], at[2], c - 1.9, c + 1.9, 24.9, inner=24.2, sides=32)
    m.crown([(x, 97, z, 1.2) for x in (21.4, 90.6) for z in (21.4, 90.6)])
    m.save()
    glyph(m.name, ['................', '...###....###...', '..#####..#####..', '.######..######.', '.#####..#######.', '.####..########.', '.#####..#######.', '..#####..#####..',
                   '..####..######..', '...####..####...', '....##..####....', '.....##..##.....', '......####......', '.......##.......', '................', '................'])


def starwell():
    """2.26.0: a well of polished silver under a ring of lenses that the light falls through."""
    m = Model('starwell', 7, 6, 7, 0x8FC4FF)
    c = 56
    m.plate(112, 112)
    m.panel(c)
    dais(m, c, ((9, 13, 40, 'hull_dark'), (13, 16, 31, 'hull')))
    # the well
    m.tube('steel', Y, c, 0, c, 16, 30, 19, 22, inner=0, sides=28)
    m.tube('gold', Y, c, 0, c, 29, 32, 22.6, 23.6, inner=18, sides=28)
    m.tube('chamber_void', Y, c, 0, c, 30, 30.6, 18.4, sides=28)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 30.6, 31, 17.4, sides=28, light=0x4C86E8)
    m.part = 0
    m.tube('steel', Y, c, 0, c, 30, 62, 3, 2, sides=12)
    for k in range(3):
        m.tube('gold', Y, c, 0, c, 36 + 9 * k, 38 + 9 * k, 4, sides=12)
    m.tube('gold', Y, c, 0, c, 61, 66, 3, 13, inner=0, sides=20) # the bowl that takes the beam
    m.tube('gold', Y, c, 0, c, 66, 72, 13, 16, inner=11.5, sides=24)
    m.tube('lens', Y, c, 0, c, 65, 71, 11.6, 6, sides=20)
    for k in range(8): # runes on the well
        a = (k + .5) * math.pi / 4
        x, z = c + 21.2 * math.cos(a), c + 21.2 * math.sin(a)
        m.box('rune', x - 1.4, 19, z - 1.4, x + 1.4, 25, z + 1.4)
    for x in (12, 100):
        for z in (12, 100):
            m.box('hull_dark', x - 8, 9, z - 8, x + 8, 16, z + 8)
            m.box('gold', x - 8.5, 14.8, z - 8.5, x + 8.5, 16.4, z + 8.5)
            m.tube('hull', Y, x, 0, z, 16, 78, 5, 4, sides=12)
            for y in (30, 48, 66):
                m.tube('gold', Y, x, 0, z, y, y + 2, 5.8, sides=12)
            m.tube('gold', Y, x, 0, z, 76, 80, 5, 7.4, sides=12)
            m.box('hull_dark', x - 6.6, 80, z - 6.6, x + 6.6, 90, z + 6.6)
            m.crystal('lens', x, 89, 100, z, 3)
    # the ring of lenses above
    m.tube('hull_dark', Y, c, 0, c, 82, 88, 52, inner=45, sides=36)
    m.tube('gold', Y, c, 0, c, 87.4, 89.4, 52.6, inner=44.4, sides=36)
    m.tube('gold', Y, c, 0, c, 80.8, 82.4, 52.6, inner=44.4, sides=36)
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, .8]
    m.tube('steel', Y, c, 0, c, 83, 86, 42, inner=39.6, sides=32)
    for k in range(8):
        a = k * math.pi / 4
        x, z = c + 36 * math.cos(a), c + 36 * math.sin(a)
        m.tube('gold', Y, x, 0, z, 82.6, 86.4, 5.8, inner=4.4, sides=16)
        m.tube('lens', Y, x, 0, z, 83.6, 85.4, 4.5, sides=16)
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -1.4]
    m.tube('gold', Y, c, 0, c, 90, 92, 30, inner=28, sides=32)
    for k in range(6): # planets on their ring
        a = k * math.pi / 3
        ball(m, ('chamber_blue', 'chamber_amber', 'chamber_violet')[k % 3], c + 29 * math.cos(a), 91, c + 29 * math.sin(a), 2.2 + .5 * (k % 3), n=6, sides=12)
    m.part = 0
    m.crown([(x, 100, z, 1.2) for x in (12, 100) for z in (12, 100)])
    m.save()
    glyph(m.name, ['.......##.......', '.......##.......', '.......##.......', '..#....##....#..', '.......##.......', '....#.####.#....', '.....######.....', '###############.',
                   '.....######.....', '....#.####.#....', '.......##.......', '..#....##....#..', '...##########...', '..############..', '...##########...', '................'])


def maelstrom():
    """2.26.0: a pit of fire in a black ring, with eight claws about it; the fire itself is client.HallFx's."""
    m = Model('ember_maelstrom', 7, 6, 7, 0xFF7A28)
    c = 56
    m.plate(112, 112)
    m.panel(c)
    dais(m, c, ((9, 14, 42, 'hull_dark'), ))
    m.tube('kiln_clay', Y, c, 0, c, 14, 24, 35, 32, inner=0, sides=28)
    m.tube('gold', Y, c, 0, c, 23, 26, 33, 34, inner=27, sides=28)
    m.tube('chamber_void', Y, c, 0, c, 23.4, 24.4, 27.4, sides=28)
    m.part = 3
    for r0, r1, col in ((26, 19, 0xB02A10), (19, 12, 0xE85A18), (12, 5, 0xFFA53C), (5, 0, 0xFFF0C0)):
        m.tube('glow', Y, c, 0, c, 24.4 + (26 - r0) * .05, 24.8 + (26 - r0) * .05, r0, inner=r1, sides=28, light=col)
    m.part = 0
    for k in range(8): # claws that bend over the pit
        a = (k + .5) * math.pi / 4
        for i in range(9):
            o, y0, r = 34 + 5 * math.sin(i / 8 * math.pi * .9) - .9 * i * (i > 5), 22 + 4.4 * i, 4.4 - .4 * i
            m.tube('hull_dark' if i % 3 else 'gold', Y, c + o * math.cos(a), 0, c + o * math.sin(a), y0, y0 + 4.9, r + .3, r, sides=8)
        x, z = c + 27.4 * math.cos(a), c + 27.4 * math.sin(a)
        m.part = 3
        m.crystal('glow', x, 60, 68, z, 1.7, 0xFFC060)
        m.part = 0
        b = a + math.pi / 8
        x, z = c + 34.6 * math.cos(b), c + 34.6 * math.sin(b)
        m.box('rune', x - 1.6, 15.6, z - 1.6, x + 1.6, 21, z + 1.6)
    for x in (12, 100): # braziers at the corners
        for z in (12, 100):
            m.box('hull_dark', x - 8, 9, z - 8, x + 8, 17, z + 8)
            m.box('gold', x - 8.5, 15.8, z - 8.5, x + 8.5, 17.4, z + 8.5)
            m.tube('hull', Y, x, 0, z, 17, 66, 4.8, 3.6, sides=12)
            for y in (28, 42, 56):
                m.tube('copper', Y, x, 0, z, y, y + 3, 5.8, sides=12)
            m.tube('gold', Y, x, 0, z, 65, 76, 4, 10, inner=0, sides=14)
            m.tube('hull_dark', Y, x, 0, z, 75.4, 78, 10.4, inner=8, sides=14)
            m.part = 3
            m.tube('glow', Y, x, 0, z, 76, 77, 8.2, sides=14, light=0xFF8A30)
            m.tube('glow', Y, x, 0, z, 77, 92, 5, .4, sides=8, light=0xFF9A3C)
            m.tube('glow', Y, x, 0, z, 77, 86, 3, .3, sides=8, light=0xFFF0C0)
            m.part = 0
    # a broken ring that whirls with the fire
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, -4]
    for k in range(6):
        a = k * math.pi / 3
        for i in range(5):
            b = a + i * .13
            x, z = c + 45 * math.cos(b), c + 45 * math.sin(b)
            m.tube('gold' if i == 2 else 'steel', Y, x, 0, z, 60 - i * .8, 64 + i * .8, 3.4 - .3 * abs(i - 2), sides=8)
    m.part = 0
    m.crown([(x, 93, z, 1) for x in (12, 100) for z in (12, 100)])
    m.save()
    glyph(m.name, ['.......#........', '......##...#....', '.....###..##....', '....###..###....', '...####..####.#.', '..#####...#####.', '.####.#....####.', '.###..##....###.',
                   '.###..####..###.', '.###...###..###.', '.####.....####..', '..############..', '...##########...', '.....######.....', '................', '................'])


def pillar():
    """2.26.0: an open floor of runes between four great horns; you walk in from any side. The light is client.HallFx's."""
    m = Model('ascendant_pillar', 7, 6, 7, 0x7CF0E0)
    c = 56
    m.plate(112, 112)
    m.panel(c)
    # flat enough to walk on: the blocks under it end at 16
    m.tube('hull_dark', Y, c, 0, c, 9, 15.2, 46, sides=32)
    m.tube('gold', Y, c, 0, c, 15, 16, 46.6, inner=43.6, sides=32)
    m.tube('hull', Y, c, 0, c, 15, 16.1, 43.6, inner=26, sides=32)
    m.tube('gold', Y, c, 0, c, 15, 16.4, 26, inner=24, sides=32)
    m.tube('chamber_void', Y, c, 0, c, 15, 16, 24, sides=32)
    m.tube('lens', Y, c, 0, c, 15.6, 16.3, 9, sides=20)
    m.tube('gold', Y, c, 0, c, 15.6, 16.5, 10, inner=8.8, sides=20)
    for k in range(12):
        a = k * math.pi / 6
        x, z = c + 34.6 * math.cos(a), c + 34.6 * math.sin(a)
        m.tube('steel', Y, x, 0, z, 16, 16.5, 4, sides=10)
        m.part = 3
        m.tube('glow', Y, x, 0, z, 16.5, 16.8, 2.6, sides=10, light=0x7CF0E0 if k % 2 else 0xFFD98A)
        m.part = 0
    for x in (10, 102): # the horns: up, out and in again
        for z in (10, 102):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 9, 9, z - 9, x + 9, 22, z + 9)
            m.box('gold', x - 9.5, 20.6, z - 9.5, x + 9.5, 22.4, z + 9.5)
            for i in range(15):
                u = i / 14
                o, y0, r = 17 * u ** 2.4, 22 + 5 * i, 7 - 4.6 * u
                m.tube('gold' if i % 5 == 4 else 'hull', Y, x + dx * o, 0, z + dz * o, y0, y0 + 5.5, r + .2, r, sides=12)
            m.box('rune', x + dx * 6.6, 30, z - 1.2, x + dx * 7.4, 46, z + 1.2)
            m.box('rune', x - 1.2, 30, z + dz * 6.6, x + 1.2, 46, z + dz * 7.4)
            m.crystal('lens', x + dx * 18, 90, 104, z + dz * 18, 3)
            m.part = 3
            m.crystal('glow', x + dx * 18, 88, 106, z + dz * 18, 3.4)
            m.part = 0
    # two rings that turn high over the floor
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 1.6]
    m.tube('gold', Y, c, 0, c, 74, 77, 34, inner=30.6, sides=32)
    m.tube('steel', Y, c, 0, c, 74.8, 76.2, 35, inner=29.6, sides=32)
    for k in range(8):
        a = k * math.pi / 4
        m.crystal('glow', c + 32.3 * math.cos(a), 70, 81, c + 32.3 * math.sin(a), 1.8, 0xFFD98A)
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -2.4]
    m.tube('gold', Y, c, 0, c, 86, 88.6, 26, inner=23.4, sides=32)
    for k in range(4):
        a = k * math.pi / 2
        x, z = c + 24.7 * math.cos(a), c + 24.7 * math.sin(a)
        m.tube('hull_dark', Y, x, 0, z, 84.6, 90, 3.4, sides=10)
        m.crystal('glow', x, 89, 94, z, 1.6)
    m.part = 0
    m.crown([(x, 108, z, 1.2) for x in (28, 84) for z in (28, 84)])
    m.save()
    glyph(m.name, ['.......##.......', '......####......', '.....######.....', '....###..###....', '...###.##.###...', '..###.####.###..', '......####......', '.......##.......',
                   '..#....##....#..', '..##...##...##..', '...#...##...#...', '...##..##..##...', '....########....', '..############..', '.##############.', '................'])


def starfall():
    """2.26.0: a black altar bowl in a circle of standing stones, scarred by what lands in it."""
    m = Model('starfall_altar', 9, 6, 9, 0xFF9A3C)
    c = 72
    m.plate(144, 144)
    m.panel(c)
    dais(m, c, ((9, 14, 60, 'hull_dark'), (14, 18, 46, 'hull'), (18, 22, 31, 'hull_dark')))
    m.tube('steel', Y, c, 0, c, 22, 30, 15, 20, sides=24) # the bowl
    m.tube('hull_dark', Y, c, 0, c, 29, 40, 20, 29, inner=0, sides=28)
    m.tube('gold', Y, c, 0, c, 38.6, 42, 29, 31, inner=24, sides=28)
    m.tube('chamber_void', Y, c, 0, c, 39.6, 40.4, 24.6, sides=28)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 40.4, 40.9, 23.4, sides=28, light=0x8A3CE0)
    m.tube('glow', Y, c, 0, c, 40.9, 41.3, 14, sides=24, light=0xFF9A3C)
    m.part = 0
    for k in range(6): # cracks of light in its side
        a = (k + .5) * math.pi / 3
        x, z = c + 25.4 * math.cos(a), c + 25.4 * math.sin(a)
        m.box('rune', x - 1.5, 31, z - 1.5, x + 1.5, 37.6, z + 1.5)
    for k in range(8): # the standing stones
        a = (k + .5) * math.pi / 4
        x, z = c + 53 * math.cos(a), c + 53 * math.sin(a)
        m.tube('hull_dark', Y, x, 0, z, 14, 18, 7.6, 6.6, sides=6)
        m.tube('hull', Y, x, 0, z, 18, 60, 5.8, 4.6, sides=6)
        m.tube('gold', Y, x, 0, z, 30, 32, 6.4, sides=6)
        m.tube('gold', Y, x, 0, z, 52, 54, 5.8, sides=6)
        m.tube('hull_dark', Y, x, 0, z, 60, 72, 5.2, .8, sides=6)
        q = 5.6
        m.box('rune', x - q * math.cos(a) - 1.2, 36, z - q * math.sin(a) - 1.2, x - q * math.cos(a) + 1.2, 48, z - q * math.sin(a) + 1.2, light=0xB46CFF)
    for x in (11, 133): # corner spires with a hook to the sky
        for z in (11, 133):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 9, 9, z - 9, x + 9, 20, z + 9)
            m.box('gold', x - 9.5, 18.6, z - 9.5, x + 9.5, 20.4, z + 9.5)
            for i in range(12):
                u = i / 11
                o = 13 * math.sin(u * math.pi * .75)
                m.tube('gold' if i % 4 == 3 else 'hull_dark', Y, x + dx * o, 0, z + dz * o, 20 + 5.6 * i, 26 + 5.6 * i, 6.4 - 4.4 * u + .2, 6.4 - 4.4 * u, sides=10)
            m.part = 3
            m.crystal('glow', x + dx * 9.2, 84, 95, z + dz * 9.2, 2.6)
            m.part = 0
    # shards of old stars that circle the bowl
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 1.4]
    for k in range(7):
        a = k * 2 * math.pi / 7
        x, z, y = c + 36 * math.cos(a), c + 36 * math.sin(a), 52 + 5 * math.sin(k * 2.2)
        m.crystal('hull_dark', x, y - 5, y + 6, z, 3.4)
        m.crystal('glow', x, y - 3, y + 8, z, 1.5, 0xFFB060 if k % 2 else 0xB46CFF)
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -1]
    m.tube('gold', Y, c, 0, c, 60, 62.4, 42, inner=39.6, sides=36)
    for k in range(12):
        a = k * math.pi / 6
        m.box('hull_dark', c + 40.8 * math.cos(a) - 2, 59, c + 40.8 * math.sin(a) - 2, c + 40.8 * math.cos(a) + 2, 63.4, c + 40.8 * math.sin(a) + 2)
    m.part = 0
    m.crown([(x, 88, z, 1.2) for x in (20, 124) for z in (20, 124)])
    m.save()
    glyph(m.name, ['..............#.', '............##..', '..........###...', '.......#####....', '.....######.....', '....#######.....', '...#######......', '...######.......',
                   '...#####........', '....###.........', '................', '.##..........##.', '..##........##..', '...##########...', '....########....', '......####......'])


def bar(m, skin, x0, y0, x1, y1, z0, z1, thick):
    """A straight bar in the plane across the hall, from one place to another: a piece of an arch."""
    cx, cy, half = (x0 + x1) / 2, (y0 + y1) / 2, math.hypot(x1 - x0, y1 - y0) / 2 + thick * .35
    m.box(skin, cx - half, cy - thick / 2, z0, cx + half, cy + thick / 2, z1, turn=[Z, cx, cy, 0, math.degrees(math.atan2(y1 - y0, x1 - x0))])


def everbloom():
    """2.27.0: a glasshouse of brass ribs over six beds, with a heart tree in blossom; the crops, the petals and the light in it are the client's own."""
    m = Model('everbloom_conservatory', 9, 7, 9, 0xFF8FC8)
    c, green, gold = 72, 0x9CF05A, 0xFFD98A
    m.plate(144, 144)
    m.panel(c)
    m.box('timber', 62, 9, 8, 82, 10, 136) # the path down the middle
    for z in range(14, 136, 12):
        m.box('gold', 62, 9.8, z - .5, 82, 10.4, z + .5)
    for x0, x1, inner in ((16, 58, 58), (86, 128, 86)): # six beds
        for z0 in (14, 56, 98):
            z1 = z0 + 32
            m.box('hull_dark', x0, 9, z0, x1, 20, z1)
            m.box('timber', x0 - .6, 12, z0 - .6, x1 + .6, 18, z1 + .6)
            for q in (x0 - 1, x1 - 3):
                for w in (z0 - 1, z1 - 3):
                    m.box('gold', q, 9, w, q + 4, 23, w + 4)
                    m.tube('gold', Y, q + 2, 0, w + 2, 23, 25, 1.8, .6, sides=8)
            m.box('gold', x0 - .8, 19, z0 - .8, x1 + .8, 21, z0 + 1.2)
            m.box('gold', x0 - .8, 19, z1 - 1.2, x1 + .8, 21, z1 + .8)
            m.box('gold', x0 - .8, 19, z0, x0 + 1.2, 21, z1)
            m.box('gold', x1 - 1.2, 19, z0, x1 + .8, 21, z1)
            m.box('bloom_soil', x0 + 1, 18, z0 + 1, x1 - 1, 20.2, z1 - 1)
            m.box('rune', inner - .9, 13.4, z0 + 13, inner + .9, 16.6, z0 + 19, light=green)
    # the wall about it: a low sill, posts, panes with leaded bars
    for z in (8, 136):
        m.box('hull', 8, 9, z - 3, 60 if z == 8 else 136, 18, z + 3)
        if z == 8: m.box('hull', 84, 9, 5, 136, 18, 11)
    for x in (8, 136):
        m.box('hull', x - 3, 9, 8, x + 3, 18, 136)
        m.box('gold', x - 3.4, 17.4, 8, x + 3.4, 19, 136)
    ribs, rise, spring = (8, 40, 72, 104, 136), 46, 58
    arch = [(c - 64 * math.cos(math.pi * k / 16), spring + rise * math.sin(math.pi * k / 16)) for k in range(17)]
    for z in ribs:
        for x in (8, 136):
            m.tube('hull_dark', Y, x, 0, z, 9, 22, 5.4, 4.2, sides=8)
            m.tube('gold', Y, x, 0, z, 22, 24, 4.8, sides=8)
            m.tube('steel', Y, x, 0, z, 24, 56, 2.6, sides=8)
            m.tube('gold', Y, x, 0, z, 39, 41, 3.4, sides=8)
            m.tube('gold', Y, x, 0, z, 55, 59, 3, 4.6, sides=8)
        for a, b in zip(arch, arch[1:]):
            bar(m, 'gold', a[0], a[1], b[0], b[1], z - 1.7, z + 1.7, 3.6)
            bar(m, 'steel', a[0], a[1], b[0], b[1], z - 2.3, z + 2.3, 1.6)
        # a leaf of brass where it meets
        m.tube('gold', Z, c, spring + rise, 0, z - 2.6, z + 2.6, 4.2, sides=8)
        m.tube('lens', Z, c, spring + rise, 0, z - 3, z + 3, 2.4, sides=8)
    for k in (0, 4, 8, 12, 16): # purlins from end to end
        x, y = arch[k]
        m.tube('gold' if k % 8 == 0 else 'steel', Z, x, y, 0, 8, 136, 1.4 if k % 8 == 0 else .9, sides=6)
    for x in (8, 136):
        for z in range(16, 136, 8):
            if z % 32 == 24: m.box('steel', x - .4, 19, z - .4, x + .4, 58, z + .4)
        m.box('steel', x - .6, 38, 8, x + .6, 39.2, 136)
    for z in (8, 136): # the end walls: a fan of bars, and a door in front
        for k in (3, 5, 11, 13):
            x, y = arch[k]
            if z == 8 and 58 < x < 86: m.box('steel', x - .5, 50, z - .5, x + .5, y, z + .5)
            else: m.box('steel', x - .4, 18, z - .4, x + .4, y, z + .4)
        for y in (38, spring):
            for a, b in ((8, 60), (84, 136)) if z == 8 and y < 50 else ((8, 136),):
                m.box('gold' if y == spring else 'steel', a, y - .8, z - .8, b, y + .8, z + .8)
        m.tube('gold', Z, c, spring + 18, 0, z - 1.6, z + 1.6, 13, inner=11.2, sides=24) # a rose window
        for k in range(6):
            a = k * math.pi / 3
            m.tube('chamber_rose' if k % 2 else 'chamber_amber', Z, c + 6.6 * math.cos(a), spring + 18 + 6.6 * math.sin(a), 0, z - .8, z + .8, 3.6, sides=10)
        m.part = 3
        m.tube('glow', Z, c, spring + 18, 0, z - 1.2, z + 1.2, 2.6, sides=10)
        m.part = 0
    for x in (60, 84):
        m.box('gold', x - 1.6, 9, 5.5, x + 1.6, 51, 10.5)
    m.box('gold', 58.4, 49.4, 5.5, 85.6, 52, 10.5)
    # vines along the ribs
    for z, turns in ((40, 0), (72, 2), (104, 1)):
        for k in range(1, 16):
            if (k + turns) % 3 == 0: continue
            x, y = arch[k]
            r = 2.6 + 1.6 * ((k * 7 + turns) % 3) / 2
            m.box('verdant_bough', x - r, y - 5 - r, z - r, x + r, y - 3 + r * .4, z + r)
            if k % 3 == turns: m.crystal('glow', x, y - 13, y - 8, z, 1.5, 0xFF8FC8 if k % 2 else gold)
    # the heart tree
    m.tube('hull_dark', Y, c, 0, c, 9, 15, 15, 14, sides=20)
    m.tube('gold', Y, c, 0, c, 14, 16.4, 14.6, inner=11.6, sides=20)
    m.tube('bloom_soil', Y, c, 0, c, 13, 15.6, 12, sides=20)
    for k in range(7): # roots
        a = k * 2 * math.pi / 7 + .3
        m.tube('timber', Y, c + 6 * math.cos(a), 0, c + 6 * math.sin(a), 14, 19.5, 3.2, 1.2, sides=8)
    for k in range(9): # the trunk leans one way and then the other
        o, w = 2.4 * math.sin(k * .8), 1.6 * math.cos(k * .7)
        m.tube('timber', Y, c + o, 0, c + w, 15 + 4.6 * k, 20.4 + 4.6 * k, 5.6 - .32 * k, 5.2 - .34 * k, sides=10)
    crowns = [(0, 72, 0, 18)] + [(20 * math.cos(k * math.pi / 3 + .5), 62 + 5 * (k % 2), 20 * math.sin(k * math.pi / 3 + .5), 13) for k in range(6)] + [(8, 85, -5, 12), (-9, 82, 6, 11)]
    for k, (x, y, z, r) in enumerate(crowns):
        if 0 < k < 7:
            for q in range(4): # its branch
                u = (q + 1) / 5
                m.tube('timber', Y, c + x * u, 0, c + z * u, 44 + 4.2 * q, 50 + 4.2 * q, 2.6 - .3 * q, 2.2 - .3 * q, sides=8)
        ball(m, 'bloom_petal' if k % 3 != 1 else 'verdant_bough', c + x, y, c + z, r, n=6, sides=12)
        for q in range(5):
            a, u = q * 2.4 + k, .35 + .3 * (q % 3)
            m.crystal('glow', c + x + r * .96 * math.cos(a) * math.cos(u), y + r * math.sin(u) - 1.6, y + r * math.sin(u) + 1.8, c + z + r * .96 * math.sin(a) * math.cos(u), 1.1, gold if q % 2 else 0xFFB8E0)
    # lamps that go round under the glass, and a ring that waters the beds
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 1.1]
    for k in range(6):
        a = k * math.pi / 3
        x, z = c + 33 * math.cos(a), c + 33 * math.sin(a)
        m.tube('gold', Y, x, 0, z, 66, 67.4, 2.8, 1.4, sides=8)
        m.crystal('glow', x, 58, 66, z, 2.3, gold)
        m.tube('gold', Y, x, 0, z, 57, 58.2, 1.2, 2, sides=8)
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -2.2]
    m.tube('copper', Y, c, 0, c, 47, 49.4, 44, inner=41.6, sides=36)
    for k in range(4):
        a = k * math.pi / 2
        m.tube('chamber_blue', Y, c + 42.8 * math.cos(a), 0, c + 42.8 * math.sin(a), 43.4, 51, 3.6, sides=10)
        m.tube('gold', Y, c + 42.8 * math.cos(a), 0, c + 42.8 * math.sin(a), 41.6, 43.4, 1.2, 3.8, sides=10)
    m.part = 0
    m.crown([(x, 60, z, 1.2) for x in (8, 136) for z in (8, 136)])
    m.save()
    glyph(m.name, ['......####......', '....##+##+##....', '...#++####++#...', '..##+######+##..', '..#+##+##+##+#..', '..############..', '...##+####+##...', '.....######.....',
                   '.......##.......', '.......##..###..', '..###..##.####..', '..####.#####....', '....######......', '.......##.......', '......####......', '..############..'])


def moonshade():
    """2.27.0: a witch's great pot on claws, four glass alembics that drip into it, a spinning wheel, and a ring that holds the moon; the brew and the moon are client.HallFx's."""
    m = Model('moonshade_distillery', 7, 6, 7, 0x9CF0B4)
    c, violet = 56, 0xB46CFF
    m.plate(112, 112)
    m.panel(c)
    dais(m, c, ((9, 12, 34, 'hull'), (12, 14.6, 26, 'hull_dark')))
    # the fire under it, of moonlight
    for k in range(9):
        a = k * 2 * math.pi / 9
        m.box('timber', c + 9 * math.cos(a) - 2, 14.6, c + 9 * math.sin(a) - 2, c + 9 * math.cos(a) + 2, 17.4, c + 9 * math.sin(a) + 2, turn=[Y, c + 9 * math.cos(a), 0, c + 9 * math.sin(a), 40 * k])
    m.part = 3
    for k in range(8):
        a = k * math.pi / 4 + .3
        m.crystal('glow', c + 6.5 * math.cos(a), 15, 22 + 2.5 * (k % 3), c + 6.5 * math.sin(a), 1.8, violet if k % 2 else 0x8FC4FF)
    m.part = 0
    # the pot
    for k in range(4): # on claws
        a = (k + .5) * math.pi / 2
        for q in range(4):
            o = 19 + 3.2 * math.sin(q * 1.2)
            m.tube('hull_dark', Y, c + o * math.cos(a), 0, c + o * math.sin(a), 13 + 3.6 * q, 17.4 + 3.6 * q, 2 + .5 * q, 2.4 + .5 * q, sides=8)
        m.tube('gold', Y, c + 19 * math.cos(a), 0, c + 19 * math.sin(a), 12.6, 14.4, 3, 2, sides=8)
    prof = [(23, 12), (25, 17), (28, 21), (32, 23.6), (37, 24), (41, 22.6), (44, 20.4)]
    for (y0, r0), (y1, r1) in zip(prof, prof[1:]):
        m.tube('hull_dark', Y, c, 0, c, y0, y1, r0, r1, inner=0 if y1 < 30 else 17, sides=24)
    m.tube('gold', Y, c, 0, c, 33.4, 35.6, 24.6, inner=20, sides=24)
    m.tube('hull_dark', Y, c, 0, c, 44, 47, 20.4, 23, inner=17, sides=24)
    m.tube('gold', Y, c, 0, c, 46.4, 48.4, 23.4, inner=18, sides=24)
    m.tube('chamber_void', Y, c, 0, c, 41, 43.4, 17.4, sides=24)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 43.4, 44, 17, sides=24)
    m.part = 0
    for k in range(8): # signs about its belly
        a = (k + .5) * math.pi / 4
        x, z = c + 24.2 * math.cos(a), c + 24.2 * math.sin(a)
        m.box('rune', x - 1.4, 37.4, z - 1.4, x + 1.4, 40.6, z + 1.4)
    for x in (c - 24, c + 24): # its rings
        m.tube('steel', Z, x, 40, 0, c - 1.2, c + 1.2, 4.6, inner=3.2, sides=14)
    # four alembics, their necks bent down over the pot
    for i, (x, z, glass) in enumerate(((14, 16, 'chamber_green'), (98, 16, 'chamber_violet'), (14, 98, 'chamber_amber'), (98, 98, 'chamber_cyan'))):
        dx, dz = (1 if x < c else -1), (1 if z < c else -1)
        m.box('hull_dark', x - 9, 9, z - 9, x + 9, 14, z + 9)
        m.box('gold', x - 9.4, 13.2, z - 9.4, x + 9.4, 14.6, z + 9.4)
        for a in (.8, 2.4, 3.9, 5.5): # its stand
            m.tube('steel', Y, x + 7 * math.cos(a), 0, z + 7 * math.sin(a), 14, 31, 1, sides=6)
        m.tube('gold', Y, x, 0, z, 29.6, 31.4, 8.6, inner=6, sides=16)
        m.tube('copper', Y, x, 0, z, 14.6, 18, 4.4, 3.2, sides=12)
        m.part = 3
        m.crystal('glow', x, 18, 25, z, 2.2, violet)
        m.part = 0
        ball(m, glass, x, 38, z, 10.6, n=8, sides=16)
        m.tube(glass, Y, x, 0, z, 46.5, 55, 4.6, 3, sides=12)
        m.tube('gold', Y, x, 0, z, 46, 47.6, 5.4, sides=12)
        m.tube('copper', Y, x, 0, z, 54.4, 58, 3.6, 3, sides=12)
        n = 11
        for k in range(n): # the swan's neck
            u = k / (n - 1)
            o, y = 25 * u, 58 + 9 * math.sin(u * math.pi * .78) - 5.4 * u * u
            m.tube('gold' if k % 5 == 2 else 'copper', Y, x + dx * o, 0, z + dz * o, y - 2.2, y + 2.2, 2.7 - .9 * u + (.4 if k % 5 == 2 else 0), sides=8)
        m.tube('copper', Y, x + dx * 25, 0, z + dz * 25, 50, 57, 1.1, 1.8, sides=8)
        m.part = 3
        m.crystal('glow', x + dx * 25, 45.6, 50.4, z + dz * 25, 1.1)
        m.part = 0
    # jars and a wheel along the sides
    for k, skin in enumerate(('chamber_rose', 'chamber_blue', 'chamber_green')):
        z = 40 + 16 * k
        m.tube('hull_dark', Y, 9, 0, z, 9, 11.4, 4.6, 4.2, sides=10)
        m.tube(skin, Y, 9, 0, z, 11.4, 19, 3.8, sides=10)
        m.tube('gold', Y, 9, 0, z, 19, 20.6, 4.2, 2.6, sides=10)
        m.tube('timber', Y, 9, 0, z, 20.6, 22, 1.8, sides=8)
    m.box('timber', 98, 9, 38, 108, 13, 74)
    for z in (52, 60):
        m.box('timber', 101, 13, z - 1.4 if z < 56 else z - 1.4, 105, 32, z + 1.4)
    m.tube('gold', X, 0, 27, 56, 97, 109, 1.8, sides=8)
    m.tube('steel', Y, 103, 0, 42, 13, 27, 1, sides=6)
    m.tube('drape_violet', Y, 103, 0, 42, 17, 25, 2.8, 1.6, sides=10)
    m.part = 1
    m.m[1] = [0, X, 0, 27, 56, 4]
    m.tube('timber', X, 0, 27, 56, 97.6, 99.8, 13.4, inner=11, sides=24)
    m.tube('gold', X, 0, 27, 56, 98, 99.4, 14, inner=13.2, sides=24)
    for k in range(4):
        m.box('timber', 98, 26.2, 44, 99.4, 27.8, 68, turn=[X, 0, 27, 56, 45 * k])
    m.part = 0
    # two horns that rise from the back and front corners and carry the moon's ring
    for x in (14, 98):
        d = 1 if x < c else -1
        horn = [(x - d * 7 + d * 29.6 * (k / 14) ** 1.7, 12 + 62 * k / 14, 4 - 2 * k / 14) for k in range(15)]
        for k in range(14):
            (ax, ay, r), (bx, by, _) = horn[k], horn[k + 1]
            g = .5 if k % 5 == 4 else 0
            bar(m, 'gold' if g else 'hull_dark', ax, ay, bx, by, c - r - g, c + r + g, 2 * r + 2 * g)
        m.box('hull_dark', x - d * 7 - 6, 9, c - 6, x - d * 7 + 6, 14, c + 6)
    m.tube('gold', Z, c, 76, 0, c - 2, c + 2, 19, inner=16.4, sides=32)
    m.tube('steel', Z, c, 76, 0, c - 1.3, c + 1.3, 19.8, inner=15.8, sides=32)
    for k in range(8):
        a = k * math.pi / 4 + math.pi / 8
        m.tube('lens', Z, c + 17.7 * math.cos(a), 76 + 17.7 * math.sin(a), 0, c - 2.6, c + 2.6, 1.9, sides=8)
    m.crystal('gold', c, 95, 101, c, 2)
    # drops that go round over the pot
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -2.6]
    for k in range(5):
        a = k * 2 * math.pi / 5
        m.crystal('glow', c + 14 * math.cos(a), 51 + 2 * (k % 2), 56 + 2 * (k % 2), c + 14 * math.sin(a), 1.2, violet if k % 2 else None)
    m.part = 0
    m.crown([(x, 63, z, 1.1) for x in (14, 98) for z in (16, 98)])
    m.save()
    glyph(m.name, ['.....####.......', '...###..........', '..###...........', '..###...........', '..###........#..', '...####....###..', '.....#######....', '................',
                   '.##############.', '..############..', '..##+######+##..', '..#+########+#..', '..##+######+##..', '...##########...', '....########....', '...##......##...'])


def skin(name, f):
    """2.30.0: a texture of our own for a hall, 32 by 32: f gives the colour of a pixel."""
    im = Image.new('RGBA', (32, 32))
    im.putdata([tuple(int(max(0, min(255, v))) for v in f(x, y)) + (255,) for y in range(32) for x in range(32)])
    im.save(OUT / 'textures/blocks/art' / (name + '.png'))


def grain(x, y, k=0):
    n = (x * 374761393 + y * 668265263 + k * 982451653) & 0xffffffff
    n = ((n ^ n >> 13) * 1274126177) & 0xffffffff
    return ((n ^ n >> 16) & 255) / 255 - .5


LEATHER = ((122, 34, 48), (38, 58, 110), (40, 92, 70), (92, 48, 126), (120, 78, 40), (30, 34, 56), (150, 104, 44), (70, 30, 84))


def spines(x, y):
    """Two rows of books on a shelf."""
    row, h = y // 16, y % 16
    if h >= 14: return (92, 58, 34) if h == 14 else (52, 31, 22)
    at, k = 0, row * 31
    while True:
        k += 1
        w = 3 + int((grain(k, 7) + .5) * 2.99)
        if x < at + w or at + w >= 31: break
        at += w
    top = int((grain(k, 3) + .5) * 4)
    if h < top: return (20, 14, 28)
    c, edge = LEATHER[int((grain(k, 5) + .5) * 7.99)], x == at
    f = .62 if edge else 1.18 if x == at + 1 else .92
    if h in (top + 2, 11) and not edge: return (222, 178, 84)
    if h == top + 5 and not edge and k % 3: return (238, 206, 128)
    return tuple(v * f + 14 * grain(x, y) for v in c)


def paper(x, y):
    ink = 3 < x < 28 and 3 < y < 29 and y % 3 == 0 and x < 28 - 7 * (y % 9 == 0) and grain(x // 2, y, 2) > -.3
    v = 1 + .07 * grain(x, y) - .12 * (min(x, y, 31 - x, 31 - y) == 0)
    return (118, 88, 84) if ink else (240 * v, 224 * v, 190 * v)


def leather(x, y):
    e = min(x, y, 31 - x, 31 - y)
    if e in (2, 3) or min(x, 31 - x) + min(y, 31 - y) < 7: return (226 + 40 * grain(x, y), 178 + 30 * grain(x, y), 82)
    r = math.hypot(x - 15.5, y - 15.5)
    if 5.4 < r < 7 or r < 1.8: return (226, 180, 88)
    v = 1 + .3 * grain(x, y) - .25 * (e == 0)
    return (74 * v, 38 * v, 112 * v)


def upright(m, skin, x0, z0, x1, z1, y0, y1, thick, light=None):
    """A board that stands, from one place on the floor to another: a page of an open book."""
    cx, cz, half = (x0 + x1) / 2, (z0 + z1) / 2, math.hypot(x1 - x0, z1 - z0) / 2 + thick * .3
    m.box(skin, cx - half, y0, cz - thick / 2, cx + half, y1, cz + thick / 2, light, turn=[Y, cx, 0, cz, -math.degrees(math.atan2(z1 - z0, x1 - x0))])


def librarium():
    """2.30.0: a round reading room under a dome of brass ribs, shelves two floors high, and one great book that stands open in the air."""
    skin('book_spines', spines)
    skin('book_page', paper)
    skin('book_leather', leather)
    skin('book_page_lit', lambda x, y: (max(paper(x, y)) * 1.05,) * 3)
    m = Model('arcane_librarium', 9, 7, 9, 0x3C78FF)
    c, ink, gold = 72, 0x3C78FF, 0xFFB44A
    m.plate(144, 144)
    m.panel(c)
    dais(m, c, ((9, 11.4, 46, 'hull'), (11.4, 13.8, 34, 'hull_dark'), (13.8, 16.4, 17, 'hull')), 40)
    for k in range(12): # the hours, set in the floor
        a = k * math.pi / 6
        m.box('rune' if k % 3 else 'glow', c + 40 * math.cos(a) - 1.6, 11.2, c + 40 * math.sin(a) - 1.6, c + 40 * math.cos(a) + 1.6, 11.9, c + 40 * math.sin(a) + 1.6, None if k % 3 else gold)
    # the shelves: left, right and behind
    for side in range(3):
        for k in range(5):
            p = 32 + 16 * k
            def put(s, a0, y0, d0, a1, y1, d1, light=None):
                if side == 0: m.box(s, d0, y0, a0, d1, y1, a1, light)
                elif side == 1: m.box(s, 144 - d1, y0, a0, 144 - d0, y1, a1, light)
                else: m.box(s, a0, y0, 144 - d1, a1, y1, 144 - d0, light)
            put('hull_dark', p, 9, 1, p + 16, 47, 4)
            for y in (12, 28.6): # two shelves a floor
                put('book_spines', p + 1.4, y, 4, p + 14.6, y + 15, 12.4)
            for y in (9, 27, 43.6):
                put('timber', p, y, 3, p + 16, y + 1.6 + 1.4 * (y == 9), 14)
            for q in (p - .9, p + 15.1):
                put('timber', q, 9, 3, q + 1.8, 46, 14.4)
                put('gold', q - .2, 25.8, 13.4, q + 2, 29.2, 14.9)
            put('gold', p, 45.2, 1, p + 16, 47, 15)
            # above them a window of night glass
            put('hull_dark', p, 47, 1, p + 2.2, 74, 8)
            put('hull_dark', p + 13.8, 47, 1, p + 16, 74, 8)
            put('chamber_violet' if k % 2 else 'chamber_blue', p + 2.2, 47, 3.4, p + 13.8, 70, 5)
            put('gold', p + 7.5, 47, 2.8, p + 8.5, 70, 5.8)
            put('gold', p + 2.2, 58, 2.8, p + 13.8, 59, 5.8)
            put('hull_dark', p, 69, 1, p + 16, 75, 8)
            m.part = 3
            put('glow', p + 6.4, 60.6, 5.1, p + 9.6, 63.8, 5.5, gold if k % 2 else ink)
            m.part = 0
            m.part = 4
            put('glow', p + 3, 47.4, 5.1, p + 13, 48.4, 5.6, VIOLET)
            m.part = 0
            # a rail to lean on
            put('gold', p, 52, 13.6, p + 16, 53, 14.6)
            for q in (p + 2, p + 8, p + 14):
                put('steel', q - .4, 47, 13.7, q + .4, 52, 14.5)
    for x in (4, 140): # a ladder on each side
        d = 1 if x < c else -1
        for z in (59, 68):
            m.box('timber', x + d * 14 - .8, 9, z - .8, x + d * 14 + .8, 54, z + .8, turn=[Z, x + d * 14, 9, 0, d * 9])
        for k in range(8):
            m.box('timber', x + d * 14 - .6, 13 + 5 * k, 59, x + d * 14 + .6, 14.2 + 5 * k, 68, turn=[Z, x + d * 14, 9, 0, d * 9])
    # four pillars, and the ring they carry
    for x in (24, 120):
        for z in (24, 120):
            m.box('hull_dark', x - 7.5, 9, z - 7.5, x + 7.5, 15, z + 7.5)
            m.box('gold', x - 7.9, 14, z - 7.9, x + 7.9, 15.6, z + 7.9)
            m.tube('hull', Y, x, 0, z, 15, 70, 5, 4.2, sides=12)
            for y in (22, 43, 62):
                m.tube('gold', Y, x, 0, z, y, y + 1.8, 5.7, sides=12)
            m.tube('gold', Y, x, 0, z, 67, 74, 5, 8, sides=12)
            m.box('rune', x - 2, 28, z - 5.4, x + 2, 38, z + 5.4)
            m.box('drape_navy', x - 3.4, 44.6, z - 5.4, x + 3.4, 61, z + 5.4)
    m.tube('hull_dark', Y, c, 0, c, 74, 80, 71, inner=61, sides=40)
    m.tube('gold', Y, c, 0, c, 73.2, 75, 71.4, inner=60.4, sides=40)
    m.tube('gold', Y, c, 0, c, 79.4, 81, 71.4, inner=62, sides=40)
    # the ribs of the dome, and the eye at its top
    for k in range(8):
        a = (k + .5) * math.pi / 4
        for q in range(14):
            u, v = q / 14, (q + 1) / 14
            r0, y0, y1 = 15 + 51 * math.cos(u * math.pi / 2) ** .9, 80 + 26 * math.sin(u * math.pi / 2), 80 + 26 * math.sin(v * math.pi / 2)
            m.tube('gold' if q in (4, 9) else 'hull', Y, c + r0 * math.cos(a), 0, c + r0 * math.sin(a), y0 - 1.6, y1 + 1.2, 2.9 - .06 * q + .5 * (q in (4, 9)), sides=8)
    for u, w in ((.36, 1.6), (.7, 1.4)):
        r, y = 15 + 51 * math.cos(u * math.pi / 2) ** .9, 80 + 26 * math.sin(u * math.pi / 2)
        m.tube('gold', Y, c, 0, c, y - w / 2, y + w / 2, r + 1, inner=r - 1, sides=40)
    m.tube('hull_dark', Y, c, 0, c, 103, 108, 18, 16, inner=11, sides=24)
    m.tube('gold', Y, c, 0, c, 107, 109, 17, inner=11, sides=24)
    # the stand under the book
    m.tube('gold', Y, c, 0, c, 16, 18, 9, 6, sides=16)
    m.tube('hull_dark', Y, c, 0, c, 18, 27, 4.6, 3, sides=12)
    m.tube('gold', Y, c, 0, c, 22, 23.4, 4.8, sides=12)
    m.tube('gold', Y, c, 0, c, 27, 30, 3.4, 9, inner=0, sides=16)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 30, 30.5, 7.6, sides=16)
    m.part = 0
    # an astrolabe that turns under the dome
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, .8]
    m.tube('gold', X, 0, 88, c, c - 1.2, c + 1.2, 13, inner=11.2, sides=32)
    m.tube('steel', Z, c, 88, 0, c - .8, c + .8, 10.4, inner=9, sides=28)
    m.tube('gold', Y, c, 0, c, 87.2, 88.8, 26, inner=24.4, sides=36)
    for k in range(6):
        a = k * math.pi / 3
        m.crystal('glow', c + 25.2 * math.cos(a), 85.4, 90.6, c + 25.2 * math.sin(a), 1.5, gold if k % 2 else ink)
        m.box('steel', c + 11, 87.7, c - .4, c + 25, 88.3, c + .4, turn=[Y, c, 0, c, 60 * k])
    m.crystal('lens', c, 82.5, 93.5, c, 4.4)
    # the great book, open to the front, rising and sinking
    m.part = 2
    m.m[2] = [1, Y, 0, 0, 0, 1.6]
    y0, y1, z = 36, 66, 74
    for s in (-1, 1):
        upright(m, 'book_leather', c + s * 1, z + 3, c + s * 25, z - 7, y0, y1, 1.6)
        leaf = [(0, z + .6), (4, z - 3.8), (9, z - 5.8), (16, z - 7.2), (23.4, z - 8.8)]
        for (ax, az), (bx, bz) in zip(leaf, leaf[1:]):
            for d in (0, 1.5, 3):
                upright(m, 'book_page', c + s * ax, az + d, c + s * bx, bz + d, y0 + 1.6, y1 - 1.6, .7, 0xC49A62 if d == 0 else None)
        for y in (y0 + 3.6, y1 - 6): # clasps
            upright(m, 'gold', c + s * 22.6, z - 6, c + s * 26, z - 7.4, y, y + 2.4, 2.4)
    m.tube('gold', Y, c, 0, z + 3.4, y0 - .4, y1 + .4, 1.9, sides=10)
    m.part = 0
    m.crown([(x, 74, z, 1.5) for x in (24, 120) for z in (24, 120)])
    m.save()
    glyph(m.name, ['................', '.......##.......', '......####......', '.......##.......', '..####....####..', '.######..######.', '.#++++####++++#.', '.#++++####++++#.',
                   '.#++++####++++#.', '.#++++####++++#.', '.#++++####++++#.', '.######..######.', '...####..####...', '......####......', '.......##.......', '................'])


def horn(u):
    """How far a spire's middle is from the hall's, and how thick it is there."""
    return 59 - 33 * u ** 2.2 + 3 * math.sin(u * math.pi), 6.6 - 5 * u


def chalice():
    """2.30.0: a great cup of brass and night stone, held in a crown of dark horns under a heart that beats."""
    m = Model('crimson_chalice', 7, 6, 7, 0xFF3048)
    c, red, gold = 56, 0xFF3048, 0xFFD98A
    m.plate(112, 112)
    m.panel(c)
    dais(m, c, ((9, 12, 38, 'hull_dark'), (12, 15, 28, 'hull'), (15, 17.4, 18, 'hull_dark')), 32)
    for k in range(4): # runnels from the horns to the cup
        t = [Y, c, 0, c, 45 + 90 * k]
        m.box('chamber_void', c + 18, 11.9, c - 2.4, c + 50, 12.5, c + 2.4, turn=t)
        m.box('gold', c + 18, 11.9, c - 3.4, c + 50, 13, c - 2.4, turn=t)
        m.box('gold', c + 18, 11.9, c + 2.4, c + 50, 13, c + 3.4, turn=t)
        m.part = 3
        m.box('glow', c + 18, 12.4, c - 1.7, c + 50, 12.8, c + 1.7, red, turn=t)
        m.part = 0
    for k in range(8): # signs in the step
        a = k * math.pi / 4
        m.box('rune', c + 32.8 * math.cos(a) - 1.8, 11.8, c + 32.8 * math.sin(a) - 1.8, c + 32.8 * math.cos(a) + 1.8, 12.6, c + 32.8 * math.sin(a) + 1.8)
    # the great horns
    for k in range(4):
        a = (k + .5) * math.pi / 2
        x, z = c + 60 * math.cos(a), c + 60 * math.sin(a)
        m.box('hull_dark', x - 8.5, 9, z - 8.5, x + 8.5, 16, z + 8.5)
        m.box('gold', x - 8.9, 15, z - 8.9, x + 8.9, 17, z + 8.9)
        n = 30
        for q in range(n):
            (o, r), (_, r1) = horn(q / n), horn((q + 1) / n)
            y0, y1 = 16 + 72 * q / n, 16 + 72 * (q + 1) / n
            band = q % 8 == 7
            m.tube('gold' if band else 'hull_dark' if q % 2 else 'hull', Y, c + o * math.cos(a), 0, c + o * math.sin(a), y0 - .4, y1 + .5, r + .7 * band, r1 + .7 * band, sides=10)
        o, _ = horn(1)
        m.part = 3
        m.crystal('glow', c + o * math.cos(a), 86, 95, c + o * math.sin(a), 1.7, red)
        m.part = 0
        for q in (6, 14, 22): # thorns, and a drop of glass between
            o, r = horn(q / n)
            y = 16 + 72 * q / n
            m.crystal('gold', c + (o + r) * math.cos(a), y - 1, y + 7, c + (o + r) * math.sin(a), 1.3)
            m.crystal('glow', c + (o - r) * math.cos(a), y - 2, y + 3.6, c + (o - r) * math.sin(a), 1.2, red)
    # small horns left, right and behind
    for a in (0, math.pi, math.pi / 2):
        for q in range(12):
            o, r = 47 - 9 * (q / 12) ** 2, 4 - 3.2 * q / 12
            m.tube('gold' if q == 5 else 'hull_dark', Y, c + o * math.cos(a), 0, c + o * math.sin(a), 9 + 3.2 * q, 12.6 + 3.2 * q, r + .5 * (q == 5), r - .25 + .5 * (q == 5), sides=8)
    # the cup: foot, stem with a knot, bowl
    m.tube('gold', Y, c, 0, c, 17.4, 19.4, 15, 14, sides=28)
    m.tube('hull_dark', Y, c, 0, c, 19.4, 24, 13, 6, sides=28)
    m.tube('gold', Y, c, 0, c, 24, 25.6, 6.6, 5.4, sides=20)
    m.tube('hull', Y, c, 0, c, 25.6, 31, 4, 3.6, sides=16)
    ball(m, 'gold', c, 34, c, 6.4, n=6, sides=16)
    for k in range(6):
        a = k * math.pi / 3
        m.crystal('glow', c + 6.4 * math.cos(a), 31.6, 36.4, c + 6.4 * math.sin(a), 1.2, red)
    m.tube('hull', Y, c, 0, c, 38, 43, 3.6, 5, sides=16)
    cup = [(43, 5.4), (45.4, 13), (48.6, 18.6), (53, 22.6), (58, 25), (63.4, 26), (68, 26.4)]
    for (y0, r0), (y1, r1) in zip(cup, cup[1:]):
        m.tube('hull_dark', Y, c, 0, c, y0, y1, r0, r1, inner=0 if y1 < 54 else 21, sides=32)
    for k in range(8): # leaves of brass hold it
        a = k * math.pi / 4
        for (y0, r0), (y1, r1) in zip(cup[:4], cup[1:5]):
            r = (r0 + r1) / 2 + .5
            m.tube('gold', Y, c + r * math.cos(a), 0, c + r * math.sin(a), y0, y1, 1.7, 1.3, sides=6)
        m.crystal('gold', c + 26 * math.cos(a), 55, 63, c + 26 * math.sin(a), 1.4)
        a += math.pi / 8
        m.box('rune', c + 25.2 * math.cos(a) - 1.6, 57.4, c + 25.2 * math.sin(a) - 1.6, c + 25.2 * math.cos(a) + 1.6, 61.4, c + 25.2 * math.sin(a) + 1.6)
    m.tube('gold', Y, c, 0, c, 66.4, 69.6, 27.6, 28.6, inner=22, sides=32)
    m.tube('gold', Y, c, 0, c, 52, 53.4, 23.6, inner=20, sides=32)
    m.tube('chamber_void', Y, c, 0, c, 52.4, 53.6, 21.4, sides=32)
    # the heart, in a cage that turns
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, 1.4]
    m.crystal('glow', c, 80.5, 94, c, 4.6, red)
    for k in range(3):
        a = k * 2 * math.pi / 3
        for q in range(7):
            w = (q + .5) / 7 * math.pi
            m.tube('gold', Y, c + 7.6 * math.sin(w) * math.cos(a + q * .22), 0, c + 7.6 * math.sin(w) * math.sin(a + q * .22), 87 - 8.6 * math.cos(w) - 1.5, 87 - 8.6 * math.cos(w) + 1.5, .9, sides=6)
    m.tube('gold', Y, c, 0, c, 86.4, 87.6, 8.8, inner=7.4, sides=20)
    # drops of glass that go round the cup the other way
    m.part = 2
    m.m[2] = [0, Y, c, 0, c, -.9]
    for k in range(10):
        a = k * math.pi / 5
        m.crystal('glow', c + 34 * math.cos(a), 57 + 3 * (k % 2), 62 + 4 * (k % 2), c + 34 * math.sin(a), 1.1 + .4 * (k % 2), gold if k % 5 == 0 else red)
    m.part = 0
    m.crown([(c + 60 * math.cos((k + .5) * math.pi / 2), 17, c + 60 * math.sin((k + .5) * math.pi / 2) - 6, 1.1) for k in range(4)])
    m.save()
    glyph(m.name, ['.......#........', '......###.......', '......###.......', '.......#........', '..############..', '..#++++++++++#..', '..############..', '...##########...',
                   '....########....', '.....######.....', '.......##.......', '......####......', '.......##.......', '.......##.......', '.....######.....', '....########....'])


def moss(x, y):
    """Short grass with a flower here and there."""
    v, f = grain(x, y), grain(x, y, 9)
    if f > .485: return (255, 240, 170) if (x + y) % 2 else (190, 240, 255)
    blade = .16 * ((x * 5 + y * 3) % 7 < 2) - .12 * ((x * 3 + y * 7) % 11 < 3)
    k = 1 + .5 * v + blade
    return (44 * k, 122 * k, 62 * k)


def rock(x, y):
    """Pale living rock, in rough layers."""
    lay = (y + int(2.4 * math.sin(x / 32 * 2 * math.pi) + 1.4 * math.sin(x / 32 * 6 * math.pi))) % 8
    k = (.62 if lay == 0 else 1.12 if lay == 1 else .94) + .26 * grain(x, y) - .2 * (grain(x // 3, y // 8, 4) > .36)
    return (132 * k, 128 * k, 150 * k)


def grove():
    """2.31.0: an island afloat over a well of light, with a spring of mana on it, trees in blossom, and a gate of leaves that opens when the elves trade."""
    skin('grove_moss', moss)
    skin('grove_rock', rock)
    m = Model('manaspring_grove', 9, 8, 9, 0x58E0FF)
    c, cyan, green, gold, rose = 72, 0x28B8FF, 0x4CF07A, 0xFFD98A, 0xFF7CC4
    m.plate(144, 144)
    m.panel(c)
    dais(m, c, ((9, 11.4, 56, 'hull'), (11.4, 13.6, 42, 'hull_dark')), 36)
    # the well the island hangs over
    m.tube('gold', Y, c, 0, c, 13.4, 15.4, 27, inner=23, sides=32)
    m.tube('chamber_void', Y, c, 0, c, 13, 14, 23.4, sides=32)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 14, 14.4, 15, inner=12.6, sides=32, light=cyan)
    m.part = 0
    for k in range(12):
        a = k * math.pi / 6
        m.box('rune', c + 34.5 * math.cos(a) - 1.8, 13.2, c + 34.5 * math.sin(a) - 1.8, c + 34.5 * math.cos(a) + 1.8, 14.2, c + 34.5 * math.sin(a) + 1.8, light=cyan if k % 3 else gold)
    # two basins where the falls come down
    for s in (-1, 1):
        x = c + s * 45
        m.tube('grove_rock', Y, x, 0, c - 6, 9, 16, 10.6, 9.6, inner=7.4, sides=14)
        m.tube('gold', Y, x, 0, c - 6, 15.4, 16.8, 9.8, inner=7.6, sides=14)
        m.part = 3
        m.tube('glow', Y, x, 0, c - 6, 14, 14.6, 7.4, sides=14, light=cyan)
        m.part = 0
    # four standing stones hold it up with their light
    for x in (12, 132):
        for z in (12, 132):
            dx, dz = (1 if x < c else -1), (1 if z < c else -1)
            m.box('hull_dark', x - 8, 9, z - 8, x + 8, 15, z + 8)
            m.box('gold', x - 8.4, 14, z - 8.4, x + 8.4, 15.8, z + 8.4)
            for q in range(7):
                r = 5.8 - .42 * q
                m.box('grove_rock', x - r + dx * .7 * q, 15 + 5.6 * q, z - r + dz * .7 * q, x + r + dx * .7 * q, 20.8 + 5.6 * q, z + r + dz * .7 * q)
            m.box('gold', x - 5.6 + dx * 1.6, 27.4, z - 5.6 + dz * 1.6, x + 5.6 + dx * 1.6, 29, z + 5.6 + dz * 1.6)
            m.box('rune', x - 1.8 + dx * .8, 18, z - 5.9, x + 1.8 + dx * .8, 25, z + 5.9, light=cyan)
            m.box('grove_moss', x - 4 + dx * 4, 53.6, z - 4 + dz * 4, x + 4 + dx * 4, 55.4, z + 4 + dz * 4)
            m.part = 3
            m.crystal('glow', x + dx * 4, 58, 69, z + dz * 4, 2.6, cyan)
            m.part = 0
            for (ox, oz) in ((-5, 2), (4, -5)):
                m.box('verdant_bough', x + ox - 2.6, 9.4, z + oz - 2.6, x + ox + 2.6, 13 + abs(ox), z + oz + 2.6)
    # the island: living rock that tapers to a point, moss on it
    prof = [(20, 2), (25, 7), (30, 12.5), (35, 20), (40, 28.5), (44.6, 36), (48.6, 41.6), (52, 44)]
    for (y0, r0), (y1, r1) in zip(prof, prof[1:]):
        m.tube('grove_rock', Y, c, 0, c, y0, y1, r0, r1, sides=18)
    for k in range(26): # rough lumps of it
        a, u = k * 2.39996, .12 + .8 * ((k * 7) % 13) / 13
        y = 24 + 26 * u
        r = 5 + 35 * u ** 1.15
        w = 3 + 2.4 * ((k * 5) % 7) / 7
        x, z = c + r * math.cos(a), c + r * math.sin(a)
        m.box('grove_rock', x - w, y - 1.3 * w, z - w, x + w, y + w, z + w, turn=[Y, x, 0, z, 37 * k])
    for k in range(9): # roots, and stones of light between them
        a, r = k * 2 * math.pi / 9 + .2, 15 + 11 * (k % 3) / 2
        x, z, y = c + r * math.cos(a), c + r * math.sin(a), 30 + .62 * r
        for q in range(4):
            m.tube('timber', Y, x + 1.1 * math.sin(k + q * 1.7), 0, z + 1.1 * math.cos(k * 2 + q * 1.3), y - 3.6 * (q + 1), y - 3.6 * q + .8, 1.25 - .26 * q, 1.5 - .26 * q, sides=6)
        a += math.pi / 9
        m.crystal('glow', c + (r + 2) * math.cos(a), y - 9 - 2 * (k % 2), y, c + (r + 2) * math.sin(a), 1.7, cyan if k % 3 else green)
    m.tube('grove_moss', Y, c, 0, c, 52, 54.4, 45, 43.6, sides=18)
    for k in range(18): # its edge hangs over
        a, h = (k + .5) * math.pi / 9, 2.4 + 3.4 * ((k * 5) % 7) / 7
        if k in (17, 8, 9, 0): continue
        x, z = c + 42.6 * math.cos(a), c + 42.6 * math.sin(a)
        m.box('verdant_bough', x - 1.6, 53 - h, z - 7, x + 1.6, 54, z + 7, turn=[Y, x, 0, z, -math.degrees(a)])
    # the spring: a ring of stones, a lip of gold, and channels to the two falls
    sz = c - 6
    m.tube('grove_rock', Y, c, 0, sz, 53.6, 57.6, 24, 22.6, inner=18, sides=24)
    m.tube('gold', Y, c, 0, sz, 57, 58.6, 21.4, inner=18.2, sides=24)
    m.tube('chamber_void', Y, c, 0, sz, 54, 55, 18.4, sides=24)
    for k in range(12):
        a = (k + .5) * math.pi / 6
        m.box('grove_rock', c + 22.6 * math.cos(a) - 2.4, 53.6, sz + 22.6 * math.sin(a) - 2.4, c + 22.6 * math.cos(a) + 2.4, 58.4 + 1.2 * (k % 3), sz + 22.6 * math.sin(a) + 2.4, turn=[Y, c + 22.6 * math.cos(a), 0, sz + 22.6 * math.sin(a), 30 * k + 15])
    for s in (-1, 1):
        x0, x1 = sorted((c + s * 19, c + s * 45))
        m.box('grove_rock', x0, 53.6, sz - 5, x1, 56.8, sz - 3.2)
        m.box('grove_rock', x0, 53.6, sz + 3.2, x1, 56.8, sz + 5)
        m.part = 3
        m.box('glow', x0, 55.4, sz - 3.2, x1, 56, sz + 3.2, cyan)
        m.part = 0
    # a flower of crystal stands in the spring
    m.tube('gold', Y, c, 0, sz, 55, 60, 3.4, 1.4, sides=10)
    m.part = 2
    m.m[2] = [0, Y, c, 0, sz, .9]
    m.crystal('glow', c, 60, 73, sz, 2.8, cyan)
    for k in range(6):
        a = k * math.pi / 3
        for q in range(3):
            m.crystal('lens' if q == 1 else 'bloom_petal', c + (2.6 + 1.7 * q) * math.cos(a), 59.6 + 1.5 * q, 65 + 1.9 * q, sz + (2.6 + 1.7 * q) * math.sin(a), 1.25)
    m.part = 0
    # the gate of leaves behind it
    gz, half, spring = c + 32, 23, 82
    arch = [(c - half * math.cos(math.pi * k / 14), spring + 24 * math.sin(math.pi * k / 14)) for k in range(15)]
    for s in (-1, 1):
        x = c + s * half
        m.tube('grove_rock', Y, x, 0, gz, 53.6, 58, 6, 4.6, sides=10)
        m.tube('timber', Y, x, 0, gz, 57, spring + 1, 3.6, 2.9, sides=10)
        for y in (62, 73):
            m.tube('gold', Y, x, 0, gz, y, y + 1.6, 4.1, sides=10)
        m.crystal('glow', x, 64.6, 72.4, gz - 3.2, 1.5, green)
    for a, b in zip(arch, arch[1:]):
        bar(m, 'timber', a[0], a[1], b[0], b[1], gz - 2.8, gz + 2.8, 5.4)
        bar(m, 'gold', a[0], a[1], b[0], b[1], gz - 3.3, gz + 3.3, 1.2)
    for k, (x, y) in enumerate(arch): # leaves all over it, blossom between them
        r = 4.2 + 1.5 * ((k * 5) % 4) / 3
        ox, oy = (x - c) / half * 2.6, (y - spring) / 24 * 2.6
        m.box('verdant_bough', x + ox - r, y + oy - r * .8, gz - r, x + ox + r, y + oy + r * .8, gz + r, turn=[Z, x + ox, y + oy, 0, 25 * k])
        if k % 2: ball(m, 'bloom_petal', x + ox * 1.9, y + oy * 1.9, gz - 3.8, 2.5, n=4, sides=8)
    for s in (-1, 1):
        for q in range(4):
            m.box('verdant_bough', c + s * half - 4.4, 59 + 6.4 * q, gz - 4 + (q % 2) * 3, c + s * half + 4.4, 62.4 + 6.4 * q, gz + 1.6 + (q % 2) * 3)
    m.part = 3
    m.crystal('glow', c, spring + 25, spring + 35, gz, 2.8, gold)
    m.part = 0
    # two trees in blossom
    for s, z, h in ((-1, c + 14, 22), (1, c + 12, 18)):
        x = c + s * 33
        for q in range(5):
            m.tube('timber', Y, x + s * .8 * q * q / 4, 0, z + .5 * q, 54 + h * q / 5, 54.6 + h * (q + 1) / 5, 2.6 - .3 * q, 2.3 - .3 * q, sides=8)
        for k, (ox, oy, oz, r) in enumerate(((0, 2, 0, 8), (-5, -1, 3, 5.6), (5, -.6, -3, 5.8), (1, 6, 1, 5.6), (-1, 0, -6, 4.8))):
            ball(m, 'verdant_bough' if k == 1 else 'bloom_petal', x + s * 3 + ox, 54 + h + oy, z + 2 + oz, r, n=6, sides=10)
    # tufts, stones and toadstools on the moss
    for k in range(22):
        a, r = k * 2.39996 + .7, 29 + 11 * ((k * 3) % 5) / 4
        x, z = c + r * math.cos(a), c + r * math.sin(a)
        if abs(z - sz) < 8 or (z > gz - 9 and abs(x - c) < 30) or math.hypot(x - c, z - sz) < 27: continue
        if k % 3 == 0: m.box('verdant_bough', x - 2.2, 54, z - 2.2, x + 2.2, 57.4, z + 2.2, turn=[Y, x, 0, z, 40 * k])
        elif k % 3 == 1:
            m.tube('book_page', Y, x, 0, z, 54, 57, .8, sides=6)
            m.tube('glow', Y, x, 0, z, 56.6, 58.4, 2.4, .6, sides=8, light=(rose, cyan, gold)[k % 9 // 3])
        else: m.box('grove_rock', x - 2, 54, z - 1.6, x + 2, 56, z + 1.6, turn=[Y, x, 0, z, 25 * k])
    # small islands that go round the great one
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, .25]
    for k, (r, y, w) in enumerate(((56, 70, 6), (58, 84, 4.6), (54, 62, 4.2), (57, 92, 3.8))):
        a = k * math.pi / 2 + .5
        x, z = c + r * math.cos(a), c + r * math.sin(a)
        for q in range(3):
            m.tube('grove_rock', Y, x, 0, z, y - 2.6 * (q + 1), y - 2.6 * q, w * (.66 - .3 * q), w * (.96 - .3 * q), sides=9)
        m.tube('grove_moss', Y, x, 0, z, y, y + 1.3, w, w * .9, sides=9)
        m.crystal('glow', x, y - 14, y - 7, z, 1.1, cyan)
        if k % 2 == 0:
            m.tube('timber', Y, x, 0, z, y + 1, y + 6, .9, sides=6)
            ball(m, 'bloom_petal', x, y + 8, z, 3.4, n=5, sides=8)
        else: m.crystal('glow', x, y + 1, y + 7, z, 1.3, (rose, gold)[k // 2])
    m.part = 0
    m.crown([(x, 16, z - 10, 1.1) for x in (12, 132) for z in (12, 132)])
    m.save()
    glyph(m.name, ['.......##.......', '......####......', '......#++#......', '..##..#++#..##..', '..#+#.#++#.#+#..', '..#++##++##++#..', '...#++#++#++#...', '....#++++++#....',
                   '.....######.....', '................', '..############..', '.#++++++++++++#.', '..############..', '....#++++++#....', '......####......', '.......##.......'])


def night(x, y):
    """A chart of the sky: deep blue, fine gold circles, small stars."""
    n, d = grain(x, y, 21), math.hypot(x - 15.5, y - 15.5)
    if n > .482: return (255, 246, 214)
    if n > .462: return (130, 170, 255)
    if abs(d - 11) < .55 or abs(x - y) < 1 and d < 11: return (150, 112, 46)
    k = 1 + .5 * grain(x // 2, y // 2, 5)
    return (14 * k, 20 * k, 62 * k)


def brass(x, y):
    """Turned brass with fine lines engraved in it."""
    k = 1 + .18 * grain(x, y // 3, 2) - .3 * (y % 8 == 0) + .16 * (y % 8 == 1) - .14 * (x % 8 == 0 and y % 8 < 5)
    return (206 * k, 150 * k, 62 * k)


def observatory():
    """2.32.0: a brass orrery under an open dome, with telescopes, six vessels of vis, and room inside its rings for stars of light."""
    skin('star_chart', night)
    skin('brass', brass)
    m = Model('auric_observatory', 11, 8, 11, 0xFFC95A)
    c, gold, blue, hub = 88, 0xFFC95A, 0x3C78FF, 80
    vis = (0xFFF070, 0xFF6A18, 0x30C0FF, 0x58D030, 0xE4E8FF, 0x9A58F0)
    pol = lambda a, r: (c + r * math.cos(a), c + r * math.sin(a))
    # the floor: a round terrace with a chart of the sky let into it
    m.tube('hull_dark', Y, c, 0, c, 0, 6, 87, sides=32)
    m.tube('gold', Y, c, 0, c, 4.6, 6.4, 87.6, inner=80, sides=32)
    m.tube('hull', Y, c, 0, c, 6, 9, 86, sides=32)
    for k in range(32):
        x, z = pol((k + .5) * math.pi / 16, 86.6)
        m.box('stud', x - 1, 1.6, z - 1, x + 1, 3.6, z + 1)
    m.panel(c)
    dais(m, c, ((9, 11, 64, 'hull_dark'), (11, 13, 54, 'hull')), 40)
    m.tube('star_chart', Y, c, 0, c, 11, 13.3, 49, sides=40)
    m.tube('brass', Y, c, 0, c, 13, 14, 50.4, inner=48.4, sides=40)
    m.tube('brass', Y, c, 0, c, 13, 13.7, 33.6, inner=32.4, sides=36)
    for k in range(24): # the hours round the edge
        x, z = pol(k * math.pi / 12, 59)
        w = 2 if k % 6 == 0 else 1.2
        m.box('rune' if k % 2 == 0 else 'gold', x - w, 10.6, z - w, x + w, 11.9 + .5 * (k % 6 == 0), z + w, blue if k % 2 == 0 else None, turn=[Y, x, 0, z, -15 * k])
    for k in range(8): # rays over the chart
        a = (k + .5) * math.pi / 4
        x0, z0 = pol(a, 17)
        x1, z1 = pol(a, 48)
        upright(m, 'brass', x0, z0, x1, z1, 13, 13.8, .8)
    # the foot of the orrery, and the cradle of its rings
    m.tube('hull_dark', Y, c, 0, c, 13, 17, 16, 14.6, sides=24)
    m.tube('gold', Y, c, 0, c, 16.4, 18, 14.8, sides=24)
    m.tube('hull', Y, c, 0, c, 18, 22, 11, 7, sides=20)
    m.tube('brass', Y, c, 0, c, 22, 34, 5, 3.6, sides=16)
    for y in (24, 29, 33): m.tube('gold', Y, c, 0, c, y, y + 1.4, 5.8, sides=16)
    m.part = 3
    m.tube('glow', Y, c, 0, c, 18.2, 19.6, 12.2, inner=10.4, sides=24, light=blue)
    m.part = 0
    for k in range(4): # four arms in a bow from the foot to the horizon ring
        a = (k + .5) * math.pi / 2
        for q in range(40):
            u, v = q / 40, (q + 1) / 40
            r, y0, y1 = 3 + 42 * math.sin(u * math.pi / 2), 33 + 44 * (1 - math.cos(u * math.pi / 2)), 33 + 44 * (1 - math.cos(v * math.pi / 2))
            x, z = pol(a, r)
            m.tube('gold' if q % 13 == 12 else 'brass', Y, x, 0, z, y0 - 1.5, y1 + 1.5, 1.9 + .6 * (q % 13 == 12), sides=8)
        x, z = pol(a, 46)
        ball(m, 'gold', x, 76, z, 3.6, n=5, sides=10)
    m.tube('brass', Y, c, 0, c, hub - 1.6, hub + 1.6, 48, inner=43.5, sides=48)
    for s in (-1, 1): m.tube('gold', Y, c, 0, c, hub + s * 2 - .6, hub + s * 2 + .6, 48.6, inner=47, sides=48)
    for k in range(36):
        x, z = pol(k * math.pi / 18, 45.6)
        w = 1.1 if k % 3 == 0 else .6
        m.box('stud', x - w, hub + 1.4, z - w, x + w, hub + 2.4, z + w, turn=[Y, x, 0, z, -10 * k])
    # the rings that turn: two meridians one way, the path of the sun the other
    m.part = 1
    m.m[1] = [0, Y, c, 0, c, .8]
    m.tube('brass', Z, c, hub, 0, c - 1.8, c + 1.8, 42, inner=39.4, sides=48)
    m.tube('gold', X, 0, hub, c, c - 1.4, c + 1.4, 41.4, inner=39.8, sides=48)
    for s in (-1, 1):
        m.tube('gold', Y, c, 0, c, hub + s * 41.5 - 2.6, hub + s * 41.5 + 2.6, 3, sides=12)
    for k in range(12):
        a = k * math.pi / 6
        m.box('stud', c + 42 * math.cos(a) - 1, hub + 42 * math.sin(a) - 1, c - 2.3, c + 42 * math.cos(a) + 1, hub + 42 * math.sin(a) + 1, c + 2.3, turn=[Z, c + 42 * math.cos(a), hub + 42 * math.sin(a), 0, 30 * k])
    for k, (r, y, w, s, l) in enumerate(((30, 12, 3.4, 'copper', None), (34, -10, 2.6, 'lens', None), (22, -20, 2.2, 'glow', blue))): # planets on thin arms
        a = k * 2.1
        x, z = pol(a, r)
        m.box('steel', c, hub + y - .4, c - .4, c + r, hub + y + .4, c + .4, turn=[Y, c, 0, c, -math.degrees(a)])
        if l: m.crystal(s, x, hub + y - w * 1.4, hub + y + w * 1.4, z, w, l)
        else: ball(m, s, x, hub + y, z, w, n=6, sides=12)
        m.tube('gold', Y, x, 0, z, hub + y - .5, hub + y + .5, w + 1.7, inner=w + .9, sides=16)
    m.part = 2
    m.m[2] = [0, X, 0, hub, c, 1.3]
    m.tube('brass', Y, c, 0, c, hub - 2.2, hub + 2.2, 37.6, inner=35.6, sides=44)
    for k in range(12): # the signs on it
        x, z = pol(k * math.pi / 6, 38)
        m.box('rune', x - 1.7, hub - 1.7, z - 1.7, x + 1.7, hub + 1.7, z + 1.7, gold if k % 3 else blue, turn=[Y, x, 0, z, -30 * k])
    m.part = 0
    m.tube('steel', Y, c, 0, c, 34, 124, .7, sides=8) # its axis
    # eight pillars with lamps, and the ring they carry
    spots = [(c + x, c + z) for x, z in ((-32, -64), (32, -64), (-64, -32), (64, -32), (-64, 32), (64, 32), (-32, 64), (32, 64))]
    for k, (x, z) in enumerate(spots):
        m.tube('hull_dark', Y, x, 0, z, 9, 14, 8, 7, sides=12)
        m.tube('gold', Y, x, 0, z, 13.4, 15.2, 7.2, sides=12)
        m.tube('hull', Y, x, 0, z, 15, 84, 4.8, 4, sides=12)
        for q in range(6):
            a = q * math.pi / 3
            m.tube('brass', Y, x + 4.6 * math.cos(a), 0, z + 4.6 * math.sin(a), 15, 82, .8, .7, sides=6)
        for y in (34, 58): m.tube('gold', Y, x, 0, z, y, y + 2, 6, sides=12)
        m.tube('gold', Y, x, 0, z, 80, 87, 5, 8.6, sides=12)
        d = math.hypot(x - c, z - c)
        ix, iz = x - 8 * (x - c) / d, z - 8 * (z - c) / d
        m.box('gold', ix - .7, 50, iz - .7, ix + .7, 57, iz + .7)
        m.crystal('glow', ix, 42, 51, iz, 2.2, gold)
        m.tube('gold', Y, ix, 0, iz, 50, 51.2, 2.4, sides=8)
    m.tube('hull_dark', Y, c, 0, c, 86, 92, 78, inner=65, sides=40)
    m.tube('gold', Y, c, 0, c, 85, 87, 78.6, inner=64.4, sides=40)
    m.tube('gold', Y, c, 0, c, 91.4, 93, 78.6, inner=66, sides=40)
    for k in range(32):
        x, z = pol((k + .5) * math.pi / 16, 78.2)
        m.box('rune' if k % 4 == 0 else 'stud', x - 1.3, 87.8, z - 1.3, x + 1.3, 90.4, z + 1.3, blue if k % 4 == 0 else None, turn=[Y, x, 0, z, -(k + .5) * 11.25])
    # the open dome
    arc = lambda u: (20 + 51 * math.cos(u * math.pi / 2) ** .9, 92 + 29 * math.sin(u * math.pi / 2))
    for x, z in spots:
        a = math.atan2(z - c, x - c)
        for q in range(44):
            r0, y0 = arc(q / 44)
            r1, y1 = arc((q + 1) / 44)
            px, pz = pol(a, r0)
            m.tube('gold' if q % 15 == 13 else 'hull', Y, px, 0, pz, y0 - 2, y1 + 1.4, 2.9 - .02 * q + .7 * (q % 15 == 13), sides=8)
    for u, w in ((.3, 1.8), (.62, 1.5)):
        r, y = arc(u)
        m.tube('brass', Y, c, 0, c, y - w / 2, y + w / 2, r + 1, inner=r - 1, sides=40)
    m.tube('hull_dark', Y, c, 0, c, 117, 122, 24, 22, inner=17, sides=28)
    m.tube('gold', Y, c, 0, c, 121, 123.4, 23, inner=17, sides=28)
    for k in range(4): # a cross that holds the axis
        a = k * math.pi / 2
        x, z = pol(a, 18)
        upright(m, 'gold', c, c, x, z, 121, 122.4, 1.2)
    m.crystal('glow', c, 121, 128, c, 2.2, gold)
    for k in range(8):
        x, z = pol((k + .5) * math.pi / 4, 21)
        m.crystal('glow', x, 122, 127, z, 1.4, blue)
    # two telescopes that look out past the ribs, left and right
    for s in (-1, 1):
        x, z = c + 62 * s, c
        m.tube('hull_dark', Y, x, 0, z, 9, 12, 8, 7, sides=14)
        for k in range(3):
            a = k * 2 * math.pi / 3 + .5
            for q in range(5): m.tube('timber', Y, x + (6 - 1.1 * q) * math.cos(a), 0, z + (6 - 1.1 * q) * math.sin(a), 11.4 + 4 * q, 16 + 4 * q, 1.1, sides=6)
        m.tube('gold', Y, x, 0, z, 29, 34, 2.4, 3.4, sides=10)
        t = [Z, x, 38, 0, -38 * s]
        m.tube('brass', Y, x, 0, z, 22, 44, 3.4, 3.8, sides=14, turn=t)
        m.tube('brass', Y, x, 0, z, 42, 58, 4.6, 5, sides=14, turn=t)
        m.tube('steel', Y, x, 0, z, 16, 24, 2.2, sides=10, turn=t)
        for y, r in ((22, 4), (42, 5.2), (56, 5.8), (16, 2.8)): m.tube('gold', Y, x, 0, z, y, y + 1.8, r, sides=14, turn=t)
        m.tube('glow', Y, x, 0, z, 57.6, 58.2, 4.2, sides=14, light=blue, turn=t)
    # six vessels, one for each kind of vis
    for k in range(6):
        a = (k + .5) * math.pi / 3
        x, z = pol(a, 41)
        m.tube('hull_dark', Y, x, 0, z, 13, 18, 5, 4, sides=10)
        m.tube('gold', Y, x, 0, z, 17.4, 19, 4.4, sides=10)
        m.crystal('glow', x, 19.4, 30, z, 2.5, vis[k])
        for q in range(4):
            b = a + q * math.pi / 2
            m.box('gold', x + 3.5 * math.cos(b) - .45, 18, z + 3.5 * math.sin(b) - .45, x + 3.5 * math.cos(b) + .45, 31, z + 3.5 * math.sin(b) + .45)
        m.tube('gold', Y, x, 0, z, 30.6, 32, 4.3, sides=10)
        m.tube('gold', Y, x, 0, z, 32, 34.4, 2.4, .8, sides=8)
    m.crown([(x, 93, z, 1.5) for x, z in spots])
    m.save()
    glyph(m.name, ['.......##.......', '.......##.......', '....########....', '..###..++..###..', '.##....++....##.', '.#...++++++...#.', '##..++....++..##', '#..++..##..++..#',
                   '#..++..##..++..#', '##..++....++..##', '.#...++++++...#.', '.##....++....##.', '..###..++..###..', '....########....', '.......##.......', '.....######.....'])


for hall in (observatory,):
    hall()
