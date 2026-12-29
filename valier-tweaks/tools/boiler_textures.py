"""2.18.0: the Arcane Boiler's textures, all drawn here (no image comes in from outside).

    python tools/boiler_textures.py [preview.png]

Blocks (32 x 32): casing, shell, chimney, tank, controller front, Ember Well and Aetheric Condenser. Model
(textures/models/boiler_*.png): brass, staves, fire strips (8 frames, orange and violet), glow, runes and magic circle.
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TEX = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'valiertweaks', 'textures')
S = 32
BRICK = [(44, 36, 56), (58, 48, 72), (72, 61, 87), (88, 76, 103), (108, 95, 123)]
BRASS = [(74, 40, 14), (128, 74, 22), (188, 120, 32), (232, 168, 52), (255, 220, 118)]
STAVE = [(34, 29, 42), (48, 41, 58), (62, 53, 73), (76, 66, 88), (94, 83, 107)]
VIOLET = [(58, 14, 96), (116, 34, 190), (176, 74, 255), (224, 150, 255), (252, 228, 255)]
MORTAR = (24, 19, 33)
made = {}


def ramp(cols, t):
    t = max(0.0, min(1.0, t)) * (len(cols) - 1)
    i = min(len(cols) - 2, int(t))
    f = t - i
    return tuple(int(round(cols[i][k] * (1 - f) + cols[i + 1][k] * f)) for k in range(3))


def quant(cols, t, n=9):
    return ramp(cols, round(t * n) / n)


def new(w=S, h=S, c=(0, 0, 0, 0)):
    return Image.new('RGBA', (w, h), c)


def bricks(seed=1, rows=4, per=2):
    """A tile of bevelled bricks in running bond; it repeats on every side."""
    r = random.Random(seed)
    im = new(c=MORTAR + (255,))
    px = im.load()
    bh, bw = S // rows, S // per
    for row in range(rows):
        off = bw // 2 if row % 2 else 0
        for b in range(per):
            tone = r.uniform(0.4, 0.7)
            for y in range(bh - 1):
                for x in range(bw - 1):
                    t = tone + r.uniform(-0.07, 0.07)
                    if y == 0:
                        t += 0.24
                    elif x == 0:
                        t += 0.12
                    if y == bh - 2:
                        t -= 0.22
                    elif x == bw - 2:
                        t -= 0.14
                    if (x, y) in ((0, 0), (bw - 2, 0), (0, bh - 2), (bw - 2, bh - 2)):
                        t -= 0.22
                    px[(b * bw + off + x) % S, row * bh + y] = quant(BRICK, t, 12) + (255,)
            for _ in range(2):  # chips
                x, y = r.randrange(2, bw - 3), r.randrange(1, bh - 2)
                px[(b * bw + off + x) % S, row * bh + y] = quant(BRICK, tone - 0.28, 12) + (255,)
    return im


def brass(w=S, h=S, seed=3, vertical=False):
    """Brushed brass, lit from the top; it repeats along its length."""
    r = random.Random(seed)
    im = new(w, h)
    px = im.load()
    for y in range(h):
        for x in range(w):
            k = (x / (w - 1)) if vertical else (y / (h - 1))
            t = 0.62 + 0.34 * math.exp(-((k - 0.24) / 0.13) ** 2) - 0.55 * max(0, k - 0.42) - (0.35 if k in (0, 1) else 0)
            t += r.uniform(-0.05, 0.05)
            px[x, y] = quant(BRASS, t, 11) + (255,)
    return im


def staves(seed=5):
    """The barrel's metal-dark staves, along the texture's v; it repeats."""
    r = random.Random(seed)
    im = new()
    px = im.load()
    w = 8
    for s in range(S // w):
        tone = r.uniform(0.35, 0.6)
        joint = r.randrange(S)
        for y in range(S):
            for x in range(w):
                t = tone + r.uniform(-0.06, 0.06) + 0.05 * math.sin((y + s * 9) * math.pi / 8)
                if x == 0:
                    t += 0.2
                if x == w - 1:
                    t = 0.0
                if y == joint and x < w - 1:
                    t -= 0.3
                px[s * w + x, y] = quant(STAVE, t, 12) + (255,)
    return im


def glow_draw(size, draw, cols=VIOLET, blur=1.6, ss=4, strength=0.9):
    """Draws white shapes at ss times the size, and turns them into a glowing rune in a colour ramp."""
    m = Image.new('L', (size * ss, size * ss), 0)
    draw(ImageDraw.Draw(m), size * ss)
    core = m.resize((size, size), Image.BOX).load()
    halo = m.filter(ImageFilter.GaussianBlur(blur * ss)).resize((size, size), Image.BOX).load()
    out = new(size, size)
    px = out.load()
    for y in range(size):
        for x in range(size):
            c, h = core[x, y] / 255, halo[x, y] / 255
            if c > 0.45:
                px[x, y] = quant(cols, 0.34 + 0.4 * c) + (255,)
            elif h > 0.04:
                a = min(1.0, h * 1.5) * strength
                px[x, y] = quant(cols, 0.25 + 0.5 * h) + (int(170 * a),)
    return out


def flame_rune(d, n):
    def p(pts):
        return [(x * n, y * n) for x, y in pts]
    d.polygon(p([(.50, .06), (.60, .22), (.58, .34), (.68, .28), (.71, .42), (.80, .40), (.82, .62), (.74, .80), (.60, .92), (.40, .92),
                 (.26, .80), (.18, .62), (.22, .44), (.30, .52), (.32, .34), (.42, .26)]), fill=255)
    d.polygon(p([(.50, .36), (.60, .54), (.64, .68), (.57, .82), (.43, .82), (.36, .68), (.40, .54)]), fill=0)
    d.polygon(p([(.50, .56), (.56, .68), (.50, .82), (.44, .68)]), fill=255)


def rune_a(d, n):
    w = max(2, int(n * .07))
    d.line([(.5 * n, .10 * n), (.5 * n, .9 * n)], fill=255, width=w)
    d.line([(.24 * n, .30 * n), (.5 * n, .52 * n), (.76 * n, .30 * n)], fill=255, width=w, joint='curve')
    d.line([(.24 * n, .72 * n), (.5 * n, .52 * n), (.76 * n, .72 * n)], fill=255, width=w, joint='curve')
    d.ellipse([.42 * n, .44 * n, .58 * n, .6 * n], fill=255)


def rune_b(d, n):
    w = max(2, int(n * .07))
    d.polygon([(.5 * n, .12 * n), (.72 * n, .42 * n), (.5 * n, .72 * n), (.28 * n, .42 * n)], outline=255)
    d.line([(.5 * n, .12 * n), (.72 * n, .42 * n), (.5 * n, .72 * n), (.28 * n, .42 * n), (.5 * n, .12 * n)], fill=255, width=w, joint='curve')
    d.ellipse([.43 * n, .35 * n, .57 * n, .49 * n], fill=255)
    d.line([(.28 * n, .88 * n), (.72 * n, .88 * n)], fill=255, width=w)
    d.line([(.5 * n, .72 * n), (.5 * n, .88 * n)], fill=255, width=w)


def circle(d, n):
    def ring(r, w):
        d.ellipse([n / 2 - r, n / 2 - r, n / 2 + r, n / 2 + r], outline=255, width=max(1, int(w)))
    u = n / 128
    ring(62 * u, 1.6 * u)
    ring(58 * u, 1 * u)
    ring(45 * u, 1.4 * u)
    ring(25 * u, 1.2 * u)
    for k in range(2):  # two triangles: a hexagram
        p = [(n / 2 + 45 * u * math.cos(math.radians(a + 60 * k - 90)), n / 2 + 45 * u * math.sin(math.radians(a + 60 * k - 90))) for a in (0, 120, 240, 360)]
        d.line(p, fill=255, width=max(1, int(1.4 * u)))
    r = random.Random(11)
    for k in range(18):  # small runes between the rings
        a = 2 * math.pi * k / 18
        c, s = math.cos(a), math.sin(a)

        def at(x, y):
            rr = 51.5 * u + y * u
            return (n / 2 + c * rr - s * x * u, n / 2 + s * rr + c * x * u)
        pts = [(-3, -4), (0, 4), (3, -4), (0, 0), (-3, 3), (3, 3)]
        r.shuffle(pts)
        d.line([at(*q) for q in pts[:4]], fill=255, width=max(1, int(1.3 * u)))
    for k in range(6):
        a = 2 * math.pi * k / 6 - math.pi / 2
        x, y = n / 2 + 45 * u * math.cos(a), n / 2 + 45 * u * math.sin(a)
        d.ellipse([x - 4 * u, y - 4 * u, x + 4 * u, y + 4 * u], fill=255)


def fire(cols, seed, frames=8, n=32):
    """A strip of frames, one under the other: a bed of flame that repeats sideways and in time."""
    r = random.Random(seed)
    out = new(n, n * frames)
    px = out.load()
    waves = [(r.randint(1, 4), r.randint(1, 2), r.uniform(0, 6.28), r.uniform(.4, 1)) for _ in range(9)]
    for f in range(frames):
        for y in range(n):
            for x in range(n):
                up = 1 - y / (n - 1)
                v = sum(a * math.sin(2 * math.pi * (kx * x / n + (kt * f / frames)) + up * (3 + kx) + ph) for kx, kt, ph, a in waves) / 5.5
                tongue = 0.62 + 0.3 * v
                t = 1.0 * (1 - up / max(0.08, tongue)) + 0.14
                t = min(1, max(0, t + r.uniform(-0.04, 0.04)))
                px[x, f * n + y] = quant(cols, t, 7) + (255,)
    return out


def paste(dst, src, x, y, size=None):
    if size:
        src = src.resize(size, Image.NEAREST)
    dst.alpha_composite(src, (x, y))
    return dst


def band(im, y, h, seed=7):
    """A brass band across a block's side, with rivets."""
    b = brass(S, h, seed)
    im.paste(b, (0, y))
    px = im.load()
    for x in range(S):
        px[x, y] = quant(BRASS, .92) + (255,)
        px[x, y + h - 1] = BRASS[0] + (255,)
    for x in (4, 12, 20, 28):
        c = y + h // 2
        px[x, c] = BRASS[4] + (255,)
        px[x + 1, c] = BRASS[1] + (255,)
    return im


def frame(im, x0, y0, x1, y1, w=2):
    """A brass picture frame round (x0, y0)-(x1, y1), inclusive."""
    px = im.load()
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            e = min(x - x0, y - y0, x1 - x, y1 - y)
            if e >= w:
                continue
            lit = (x - x0 == e) or (y - y0 == e)
            px[x, y] = (BRASS[4] if lit and e == 0 else BRASS[3] if lit else BRASS[1] if e == w - 1 else BRASS[2]) + (255,)
    return im


def dark(im, x0, y0, x1, y1, c=(18, 12, 28)):
    ImageDraw.Draw(im).rectangle([x0, y0, x1, y1], fill=c + (255,))
    return im


def save(im, name):
    p = os.path.join(TEX, name + '.png')
    os.makedirs(os.path.dirname(p), exist_ok=True)
    im.save(p)
    made[name] = im


def main():
    ORANGE = [(70, 14, 8), (150, 36, 10), (226, 84, 14), (255, 150, 30), (255, 214, 84), (255, 248, 200)]
    PURPLE = [(38, 8, 70), (84, 20, 150), (140, 44, 226), (190, 96, 255), (226, 168, 255), (255, 240, 255)]
    casing = bricks()
    f_orange, f_purple = fire(ORANGE, 4), fire(PURPLE, 9)
    flame = glow_draw(32, flame_rune)
    save(casing, 'blocks/arcane_casing')
    # Shell: staves between two brass bands; its top is a hatch
    sh = staves()
    sh = band(band(sh, 2, 5), 25, 5, 8)
    save(sh, 'blocks/boiler_shell')
    t = frame(staves(6), 0, 0, 31, 31, 3)
    save(frame(t, 9, 9, 22, 22, 2), 'blocks/boiler_shell_top')
    ch = band(band(bricks(4), 0, 4), 28, 4, 8)
    save(ch, 'blocks/arcane_chimney')
    save(dark(frame(bricks(5), 6, 6, 25, 25, 3), 9, 9, 22, 22, (10, 7, 14)), 'blocks/arcane_chimney_top')
    # Tank: glass between brass caps; see-through in the middle (cut out), with a lit edge
    tk = new()
    px = tk.load()
    for y in range(6, 26):
        for x in range(4, 28):
            if x in (4, 27):
                px[x, y] = (150, 120, 190, 255)
            elif x in (5, 26):
                px[x, y] = (92, 70, 124, 255)
            elif x == 8 and 8 < y < 20 or x == 9 and 8 < y < 14:
                px[x, y] = (236, 226, 255, 255)
            elif y > 15:
                k = 0.45 + 0.25 * math.sin(x * 0.9) + (0.5 if y == 16 else 0)
                px[x, y] = quant(VIOLET, k) + (255,)
    band(tk, 0, 6)
    band(tk, 26, 6, 8)
    save(tk, 'blocks/arcane_tank')
    save(frame(frame(brass(), 0, 0, 31, 31, 2), 8, 8, 23, 23, 2), 'blocks/arcane_tank_top')
    # Controller: the flame rune over a fire opening
    fr = bricks(2)
    dark(fr, 6, 1, 25, 18)
    frame(fr, 6, 1, 25, 18, 2)
    paste(fr, flame, 8, 2, (16, 16))
    for y in range(20, 31):
        inset = 3 if y == 20 else 1 if y == 21 else 0
        for x in range(6 + inset, 26 - inset):
            fr.putpixel((x, y), f_orange.getpixel((x, 32 + y)))
    save(fr, 'blocks/arcane_boiler_front')
    # Ember Well and Aetheric Condenser: a brass-framed window, fire or aether behind it
    for name, strip, rune in (('ember_well', f_orange, rune_b), ('aetheric_condenser', f_purple, rune_a)):
        s = band(band(bricks(8), 0, 4), 28, 4, 8)
        if name == 'ember_well':
            for y in range(8, 25):
                for x in range(7, 25):
                    s.putpixel((x, y), strip.getpixel((x, y + 6)))
            frame(s, 6, 7, 25, 25, 2)
            d = ImageDraw.Draw(s)
            for x in (12, 16, 19):
                d.line([(x, 9), (x, 23)], fill=(30, 22, 30, 255))
        else:
            dark(s, 6, 7, 25, 25)
            frame(s, 6, 7, 25, 25, 2)
            paste(s, glow_draw(16, rune), 8, 8)
        save(s, 'blocks/' + name)
        tp = frame(bricks(9), 0, 0, 31, 31, 3)
        dark(tp, 8, 8, 23, 23)
        for y in range(9, 23):
            for x in range(9, 23):
                r = math.hypot(x - 15.5, y - 15.5) / 9.5
                if r < 0.75:
                    tp.putpixel((x, y), quant(ORANGE if name == 'ember_well' else PURPLE, 1.02 - r) + (255,))
        frame(tp, 7, 7, 24, 24, 2)
        save(tp, 'blocks/%s_top' % name)
    # The finished boiler's own
    save(brass(), 'models/boiler_brass')
    save(staves(), 'models/boiler_staves')
    save(f_orange, 'models/boiler_fire')
    save(f_purple, 'models/boiler_fire_violet')
    panel = dark(new(), 0, 0, 31, 31)
    frame(panel, 0, 0, 31, 31, 3)
    save(panel, 'models/boiler_panel')
    save(flame, 'models/boiler_rune_flame')
    save(glow_draw(32, rune_a), 'models/boiler_rune_a')
    save(glow_draw(32, rune_b), 'models/boiler_rune_b')
    save(glow_draw(128, circle, blur=1.4), 'models/boiler_circle')
    # A tube of light: bright along its middle (u), for glass pipes and crystals
    g = new()
    for y in range(S):
        for x in range(S):
            k = 1 - abs(x - 15.5) / 16
            g.putpixel((x, y), quant([(110, 110, 120), (170, 170, 180), (225, 225, 235), (255, 255, 255)], k ** 0.8 + 0.12 * math.sin(y * math.pi / 8)) + (255,))
    save(g, 'models/boiler_glow')
    gl = new(c=(190, 170, 230, 38))
    for y in range(S):
        for x in (3, 4, 5, 9):
            gl.putpixel((x, y), (255, 250, 255, 120))
    save(gl, 'models/boiler_glass')
    if len(sys.argv) > 1:
        names = [n for n in made if made[n].size[1] <= 128]
        sheet = Image.new('RGBA', (6 * 170, (len(names) // 6 + 1) * 180), (90, 110, 90, 255))
        d = ImageDraw.Draw(sheet)
        for i, n in enumerate(names):
            x, y = i % 6 * 170 + 4, i // 6 * 180 + 4
            im = made[n]
            tile = Image.new('RGBA', (64, 64)) if im.size == (32, 32) else im.copy()
            if im.size == (32, 32):
                for a in range(2):
                    for b in range(2):
                        tile.paste(im, (a * 32, b * 32))
            sheet.alpha_composite(tile.resize((160, 160), Image.NEAREST), (x, y))
            d.text((x, y + 161), n.split('/')[1], fill=(255, 255, 255))
        sheet.save(sys.argv[1])
    print('wrote', len(made))


if __name__ == '__main__':
    main()
