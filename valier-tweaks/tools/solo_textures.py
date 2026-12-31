"""2.20.0: the single block machines' textures and the voltage cores, drawn here with tools/boiler_textures.py's brushes
(no image comes from outside).

    python tools/solo_textures.py [preview.png]

blocks/solo/*.png (32 x 32): what their models are made of, and a glyph for each machine. items/voltage_core_2..12.png.
"""
import math
import random
import sys

from PIL import Image, ImageDraw

import boiler_textures as b

S = 32
STEEL = [(58, 56, 66), (92, 88, 102), (130, 124, 140), (168, 162, 178), (212, 206, 222)]
COPPER = [(96, 40, 14), (160, 72, 24), (214, 112, 40), (250, 164, 74), (255, 214, 140)]
PARCEL = [(92, 54, 22), (132, 82, 36), (170, 110, 54), (200, 138, 74), (226, 170, 104)]


def line(d, n, pts, w=.07):
    d.line([(x * n, y * n) for x, y in pts], fill=255, width=max(2, int(n * w)), joint='curve')


def poly(d, n, pts, fill=255):
    d.polygon([(x * n, y * n) for x, y in pts], fill=fill)


def dot(d, n, x, y, r, fill=255):
    d.ellipse([(x - r) * n, (y - r) * n, (x + r) * n, (y + r) * n], fill=fill)


def ring(d, n, x, y, r, w=.07):
    d.ellipse([(x - r) * n, (y - r) * n, (x + r) * n, (y + r) * n], outline=255, width=max(2, int(n * w)))


def rect(d, n, x0, y0, x1, y1, w=.07):
    line(d, n, [(x0, y0), (x1, y0), (x1, y1), (x0, y1), (x0, y0)], w)


def rays(d, n, k, r0, r1, w=.06, off=0):
    for i in range(k):
        a = 2 * math.pi * i / k + off
        line(d, n, [(.5 + r0 * math.cos(a), .5 + r0 * math.sin(a)), (.5 + r1 * math.cos(a), .5 + r1 * math.sin(a))], w)


def gear(d, n, x=.5, y=.5, r=.26, teeth=8, hole=.12):
    for i in range(teeth):
        a = 2 * math.pi * i / teeth
        c, s = math.cos(a), math.sin(a)
        poly(d, n, [(x + c * r * .8 - s * r * .28, y + s * r * .8 + c * r * .28), (x + c * r * 1.45 - s * r * .2, y + s * r * 1.45 + c * r * .2),
                    (x + c * r * 1.45 + s * r * .2, y + s * r * 1.45 - c * r * .2), (x + c * r * .8 + s * r * .28, y + s * r * .8 - c * r * .28)])
    dot(d, n, x, y, r)
    dot(d, n, x, y, hole, 0)


def flask(d, n, x=.5, w=.3):
    line(d, n, [(x - w * .28, .14), (x - w * .28, .4), (x - w, .8), (x - w * .8, .88), (x + w * .8, .88), (x + w, .8), (x + w * .28, .4), (x + w * .28, .14)])
    line(d, n, [(x - w * .45, .14), (x + w * .45, .14)])
    poly(d, n, [(x - w * .62, .66), (x + w * .62, .66), (x + w * .8, .82), (x - w * .8, .82)])


def snow(d, n):
    for i in range(6):
        a = math.pi / 3 * i
        c, s = math.cos(a), math.sin(a)
        line(d, n, [(.5, .5), (.5 + c * .4, .5 + s * .4)], .06)
        for e in (-1, 1):
            q = a + e * .7
            line(d, n, [(.5 + c * .24, .5 + s * .24), (.5 + c * .24 + .13 * math.cos(q), .5 + s * .24 + .13 * math.sin(q))], .05)


def cube(d, n, k=1.0):
    p = lambda x, y: (.5 + (x - .5) * k, .5 + (y - .5) * k)
    line(d, n, [p(.5, .1), p(.86, .3), p(.86, .7), p(.5, .9), p(.14, .7), p(.14, .3), p(.5, .1)])
    line(d, n, [p(.14, .3), p(.5, .5), p(.86, .3)])
    line(d, n, [p(.5, .5), p(.5, .9)])


def recycle(d, n):
    for i in range(3):
        a = 2 * math.pi * i / 3 - math.pi / 2
        pts = [(.5 + .33 * math.cos(a + t), .5 + .33 * math.sin(a + t)) for t in (.25, .7, 1.15, 1.5)]
        line(d, n, pts, .13)
        q = a + 1.5
        x, y, t = .5 + .33 * math.cos(q), .5 + .33 * math.sin(q), q + math.pi / 2 + .25
        poly(d, n, [(x + .2 * math.cos(t), y + .2 * math.sin(t)), (x + .17 * math.cos(t + 2.0), y + .17 * math.sin(t + 2.0)),
                    (x + .17 * math.cos(t - 2.0), y + .17 * math.sin(t - 2.0))])


def bolt(d, n, x=.5):
    poly(d, n, [(x + .1, .08), (x - .2, .54), (x - .02, .54), (x - .1, .92), (x + .2, .42), (x + .02, .42)])


def g_bender(d, n):
    line(d, n, [(.14 + .06 * i, .66 - .36 * math.sin(math.pi * i / 12)) for i in range(13)], .13)
    line(d, n, [(.2, .84), (.8, .84)])


def g_extruder(d, n):
    line(d, n, [(.08, .5), (.7, .5)], .12)
    poly(d, n, [(.62, .24), (.94, .5), (.62, .76)])
    line(d, n, [(.3, .2), (.3, .8)], .06)


def g_lathe(d, n):
    ring(d, n, .5, .5, .27)
    rays(d, n, 4, .08, .44)


def g_wiremill(d, n):
    line(d, n, [(.5 + .3 * math.cos(t * .4), .14 + .72 * t / 62 + .07 * math.sin(t * .4)) for t in range(63)], .055)


def g_cutter(d, n):
    gear(d, n, r=.29, teeth=10, hole=.1)


def g_press(d, n):
    line(d, n, [(.5, .08), (.5, .4)], .1)
    poly(d, n, [(.3, .34), (.7, .34), (.5, .58)])
    line(d, n, [(.14, .62), (.14, .84), (.86, .84), (.86, .62)], .08)


def g_thermal(d, n):
    ring(d, n, .5, .5, .38)
    rays(d, n, 8, .1, .36, .05)
    dot(d, n, .5, .5, .12)


def g_magnet(d, n):
    line(d, n, [(.24, .84), (.24, .42)] + [(.5 - .26 * math.cos(math.pi * i / 10), .42 - .28 * math.sin(math.pi * i / 10)) for i in range(11)] + [(.76, .42), (.76, .84)], .15)


def g_polarizer(d, n):
    ring(d, n, .5, .5, .3)
    ring(d, n, .5, .5, .12)
    rays(d, n, 8, .3, .45, .05)


def g_arc(d, n):
    line(d, n, [(.5, .06), (.5, .3)], .09)
    bolt(d, n)
    line(d, n, [(.18, .9), (.82, .9)])


def g_circuit(d, n):
    rect(d, n, .3, .3, .7, .7, .08)
    for i in (.38, .5, .62):
        for e, f in ((.1, .28), (.72, .9)):
            line(d, n, [(i, e), (i, f)], .05)
            line(d, n, [(e, i), (f, i)], .05)


def g_engraver(d, n):
    rays(d, n, 8, .05, .44, .05)
    dot(d, n, .5, .5, .13)


def g_canner(d, n):
    line(d, n, [(.4, .12), (.6, .12)], .1)
    line(d, n, [(.42, .16), (.42, .3), (.28, .42), (.28, .88), (.72, .88), (.72, .42), (.58, .3), (.58, .16)])
    poly(d, n, [(.34, .6), (.66, .6), (.66, .82), (.34, .82)])


def g_autoclave(d, n):
    line(d, n, [(.5, .06), (.76, .42), (.5, .94), (.24, .42), (.5, .06)])
    line(d, n, [(.24, .42), (.76, .42)], .05)
    line(d, n, [(.5, .06), (.5, .94)], .05)


def g_unpack(d, n):
    line(d, n, [(.16, .5), (.16, .86), (.84, .86), (.84, .5)])
    line(d, n, [(.16, .5), (.06, .34)])
    line(d, n, [(.84, .5), (.94, .34)])
    line(d, n, [(.5, .7), (.5, .2)], .09)
    poly(d, n, [(.32, .3), (.5, .06), (.68, .3)])


def g_furnace(d, n):
    b.flame_rune(d, n)


def g_macerator(d, n):
    gear(d, n, .34, .36, .16, 7, .07)
    gear(d, n, .66, .66, .16, 7, .07)


def g_compressor(d, n):
    for y, s in ((.08, 1), (.92, -1)):
        line(d, n, [(.5, y), (.5, y + s * .2)], .1)
        poly(d, n, [(.32, y + s * .16), (.68, y + s * .16), (.5, y + s * .34)])
    line(d, n, [(.16, .5), (.84, .5)], .1)


def g_extractor(d, n):
    poly(d, n, [(.5, .06), (.7, .44), (.3, .44)])
    dot(d, n, .5, .6, .26)
    dot(d, n, .42, .64, .08, 0)


def g_mixer(d, n):
    line(d, n, [(.5 + (.05 + .36 * t / 50) * math.cos(t * .22), .5 + (.05 + .36 * t / 50) * math.sin(t * .22)) for t in range(51)], .08)
    dot(d, n, .84, .22, .08)


def g_alloy(d, n):
    poly(d, n, [(.26, .52), (.74, .52), (.9, .84), (.1, .84)])
    for x in (.34, .5, .66):
        line(d, n, [(x, .12), (x, .4)], .06)


def g_bath(d, n):
    for y in (.44, .62, .8):
        line(d, n, [(.1 + .08 * i, y + .05 * math.sin(i * math.pi / 2.5)) for i in range(11)])
    dot(d, n, .5, .2, .1)


def g_distillery(d, n):
    flask(d, n, .34, .24)
    line(d, n, [(.34, .14), (.76, .14), (.76, .5)])
    dot(d, n, .76, .7, .12)


def g_centrifuge(d, n):
    for r in (.4, .24):
        ring(d, n, .5, .5, r)
    dot(d, n, .5, .5, .09)


def g_heater(d, n):
    for x in (.24, .5, .76):
        line(d, n, [(x + .08 * math.sin(i * math.pi / 5), .1 + .08 * i) for i in range(11)], .08)


def g_hammer(d, n):
    line(d, n, [(.24, .9), (.6, .44)], .11)
    poly(d, n, [(.34, .28), (.52, .1), (.9, .42), (.72, .62)])


def g_fermenter(d, n):
    line(d, n, [(.5, .92), (.5, .42)])
    for s in (-1, 1):
        poly(d, n, [(.5, .52), (.5 + s * .16, .24), (.5 + s * .42, .2), (.5 + s * .34, .42)])
    line(d, n, [(.26, .92), (.74, .92)])


def g_brewer(d, n):
    flask(d, n, .3, .2)
    flask(d, n, .7, .2)


def g_implosion(d, n):
    for i in range(8):
        a = math.pi / 4 * i
        c, s = math.cos(a), math.sin(a)
        line(d, n, [(.5 + c * .46, .5 + s * .46), (.5 + c * .22, .5 + s * .22)], .05)
        poly(d, n, [(.5 + c * .14, .5 + s * .14), (.5 + c * .27 - s * .07, .5 + s * .27 + c * .07), (.5 + c * .27 + s * .07, .5 + s * .27 - c * .07)])


def g_roller(d, n):
    for y in (.3, .7):
        for x in (.3, .7):
            ring(d, n, x, y, .17, .08)
            dot(d, n, x, y, .05)


def g_plater(d, n):
    for y in (.3, .5, .7):
        line(d, n, [(.14, y), (.5, y + .16), (.86, y)], .08)
    poly(d, n, [(.14, .28), (.5, .1), (.86, .28), (.5, .44)])


def g_molder(d, n):
    line(d, n, [(.5, .06), (.5, .3)], .12)
    poly(d, n, [(.24, .28), (.76, .28), (.76, .42), (.24, .42)])
    poly(d, n, [(.34, .52), (.66, .52), (.72, .64), (.28, .64)])
    poly(d, n, [(.22, .7), (.78, .7), (.86, .86), (.14, .86)])


def g_worktable(d, n):
    rect(d, n, .12, .12, .88, .88, .08)
    for i in (.373, .627):
        line(d, n, [(i, .12), (i, .88)], .055)
        line(d, n, [(.12, i), (.88, i)], .055)
    poly(d, n, [(.4, .4), (.6, .4), (.6, .6), (.4, .6)])


def g_vat(d, n):
    for x, y, r in ((.34, .36, .2), (.7, .3, .11), (.68, .66, .17), (.32, .76, .1)):
        ring(d, n, x, y, r, .07)
        dot(d, n, x, y, r * .3)


def g_algae(d, n):
    for x, y in ((.24, .4), (.5, .1), (.76, .3)):
        line(d, n, [(x, .9), (x, y)], .08)
        for k in range(2):
            for s in (-1, 1):
                line(d, n, [(x, y + .26 + .22 * k), (x + s * .11, y + .12 + .22 * k)], .06)


def g_apiary(d, n):
    for x, y in ((.5, .28), (.29, .66), (.71, .66)):
        line(d, n, [(x + .22 * math.sin(math.pi / 3 * i), y + .22 * math.cos(math.pi / 3 * i)) for i in range(7)], .07)
        dot(d, n, x, y, .07)


def g_regulator(d, n):
    line(d, n, [(.36, .66), (.36, .18)], .22)
    line(d, n, [(.36, .66), (.36, .18)], .08)
    dot(d, n, .36, .74, .19)
    for y in (.16, .32, .48):
        line(d, n, [(.6, y), (.82, y)], .07)


def g_transposer(d, n):
    for s in (-1, 1):
        line(d, n, [(.5 - s * .34 * math.cos(math.pi * i / 10), .5 - s * .34 * math.sin(math.pi * i / 10)) for i in range(9)], .09)
        x, y = .5 + s * .34, .5 + s * .02
        poly(d, n, [(x - .15, y - s * .08), (x + .15, y - s * .08), (x, y + s * .16)])
    line(d, n, [(.5, .32), (.61, .5), (.5, .68), (.39, .5), (.5, .32)], .06)


def g_infuser(d, n):
    pts = []
    for i in range(8):
        r = .44 if i % 2 == 0 else .13
        pts.append((.5 + r * math.sin(math.pi / 4 * i), .5 - r * math.cos(math.pi / 4 * i)))
    poly(d, n, pts)
    for x, y in ((.2, .2), (.8, .2), (.2, .8), (.8, .8)):
        dot(d, n, x, y, .07)


def g_analyzer(d, n):
    ring(d, n, .42, .4, .3, .09)
    line(d, n, [(.64, .62), (.9, .88)], .13)
    line(d, n, [(.28, .4), (.56, .4)], .06)


def g_replicator(d, n):
    rect(d, n, .1, .1, .54, .54, .08)
    poly(d, n, [(.42, .42), (.9, .42), (.9, .9), (.42, .9)])
    poly(d, n, [(.63, .52), (.69, .52), (.69, .8), (.63, .8)], 0)
    poly(d, n, [(.52, .63), (.8, .63), (.8, .69), (.52, .69)], 0)


def g_station(d, n):
    line(d, n, [(.2, .84), (.62, .4)], .15)
    ring(d, n, .7, .3, .19, .12)
    poly(d, n, [(.7, .3), (.86, .02), (1, .16)], 0)


# In SoloKind's order: {id, how to draw it, colours}
VIOLET = b.VIOLET
BLUE = [(6, 40, 90), (16, 90, 180), (50, 160, 250), (140, 220, 255), (230, 250, 255)]
GREEN = [(10, 50, 8), (40, 120, 16), (100, 210, 40), (170, 250, 90), (235, 255, 200)]
FIRE = [(90, 20, 6), (180, 60, 10), (250, 130, 30), (255, 200, 90), (255, 245, 210)]
ROSE = [(80, 10, 60), (170, 40, 130), (240, 110, 210), (255, 180, 240), (255, 235, 252)]
def g_forester(d, n):
    """A leaf over a saw blade's teeth."""
    poly(d, n, [(.50, .08), (.70, .24), (.72, .44), (.50, .62), (.28, .44), (.30, .24)])
    d.line([(.50 * n, .20 * n), (.50 * n, .60 * n)], fill=0, width=max(1, int(.05 * n)))
    poly(d, n, [(.12, .88)] + [p for k in range(6) for p in ((.12 + .127 * k, .70), (.2 + .127 * k, .80))] + [(.88, .70), (.88, .88)])


def g_splice(d, n):
    """Two blades that cross over a seam."""
    poly(d, n, [(.14, .10), (.26, .10), (.62, .62), (.52, .68)])
    poly(d, n, [(.86, .10), (.74, .10), (.38, .62), (.48, .68)])
    for x in (.34, .66):
        d.ellipse([(x - .12) * n, .66 * n, (x + .12) * n, .90 * n], fill=255)
        d.ellipse([(x - .05) * n, .73 * n, (x + .05) * n, .83 * n], fill=0)


def g_soul(d, n):
    """A wisp with two eyes."""
    d.ellipse([.24 * n, .14 * n, .76 * n, .66 * n], fill=255)
    poly(d, n, [(.24, .40), (.76, .40), (.76, .88), (.66, .76), (.58, .90), (.50, .76), (.42, .90), (.34, .76), (.24, .88)])
    for x in (.40, .60):
        d.ellipse([(x - .06) * n, .34 * n, (x + .06) * n, .50 * n], fill=0)


def g_painter(d, n):
    """A brush across a frame."""
    d.rectangle([.12 * n, .12 * n, .70 * n, .70 * n], outline=255, width=max(1, int(.07 * n)))
    poly(d, n, [(.90, .30), (.96, .38), (.62, .72), (.52, .62)])
    poly(d, n, [(.50, .64), (.62, .74), (.48, .90), (.30, .92), (.40, .82), (.40, .72)])


def g_lectern(d, n):
    """An open book and a spark over it."""
    poly(d, n, [(.08, .46), (.30, .40), (.48, .50), (.48, .86), (.30, .76), (.08, .82)])
    poly(d, n, [(.92, .46), (.70, .40), (.52, .50), (.52, .86), (.70, .76), (.92, .82)])
    poly(d, n, [(.50, .06), (.56, .20), (.68, .24), (.56, .28), (.50, .42), (.44, .28), (.32, .24), (.44, .20)])


GLYPH = [('bender', g_bender), ('extruder', g_extruder), ('lathe', g_lathe), ('wiremill', g_wiremill), ('cutter', g_cutter), ('press', g_press),
         ('thermal_centrifuge', g_thermal, FIRE), ('electromagnetic_separator', g_magnet), ('polarizer', g_polarizer), ('chemical_reactor', flask),
         ('arc_furnace', g_arc), ('recycler', recycle, GREEN), ('assembler', gear), ('circuit_assembler', g_circuit), ('laser_engraver', g_engraver),
         ('canner', g_canner), ('packaging_unit', cube), ('autoclave', g_autoclave, BLUE), ('unpackager', g_unpack), ('electric_furnace', g_furnace, FIRE),
         ('grinder', g_macerator), ('compressor', g_compressor), ('extractor', g_extractor, BLUE), ('blender', g_mixer), ('alloy_smelter', g_alloy, FIRE),
         ('chemical_bath', g_bath, BLUE), ('distillery', g_distillery), ('electrolyzer', bolt), ('centrifuge', g_centrifuge), ('fluid_heater', g_heater, FIRE),
         ('fluid_cooler', snow, BLUE), ('sledgehammer', g_hammer), ('printer', lambda d, n: (cube(d, n), dot(d, n, .5, .5, .09))),
         ('fermenter', g_fermenter, GREEN), ('brewer', g_brewer), ('void_freezer', snow, BLUE), ('void_compressor', g_implosion),
         ('rolling_machine', g_roller), ('plating_machine', g_plater, ROSE), ('material_press', g_molder), ('worktable', g_worktable),
         ('bacterial_vat', g_vat, GREEN), ('algae_reactor', g_algae, GREEN), ('apiary', g_apiary, FIRE), ('temperature_regulator', g_regulator, FIRE),
         ('essentia_transposer', g_transposer), ('infuser', g_infuser), ('analyzer', g_analyzer, ROSE), ('replicator', g_replicator),
         ('charger', bolt), ('maintenance_station', g_station, ROSE), ('foresters_bench', g_forester, GREEN), ('splice_bench', g_splice, ROSE),
         ('soul_vessel', g_soul, BLUE), ('veil_painter', g_painter), ('lectern', g_lectern, BLUE)]


def bevel(cols, seed, base=.5, stud=False, lines=0):
    """A square plate: lit on its top and left, dark below, for a part's whole side."""
    r = random.Random(seed)
    im = b.new()
    px = im.load()
    for y in range(S):
        for x in range(S):
            t = base + r.uniform(-.05, .05) + .14 * (1 - y / S)
            e = min(x, y, S - 1 - x, S - 1 - y)
            if e < 3:
                t += (.3 if min(x, y) == e else -.32) * (1 if e < 2 else .5)
            if lines and e >= 3 and y % lines == 0:
                t -= .22
            if stud:
                k = max(abs(x - 15.5), abs(y - 15.5))
                if k < 5:
                    t = base - .3 if k > 4 else base + .3 - .05 * (x + y - 31) / 2
            px[x, y] = b.quant(cols, t, 13) + (255,)
    return im


def noise(cols, seed, lo, hi):
    r = random.Random(seed)
    im = b.new()
    px = im.load()
    for y in range(0, S, 2):
        for x in range(0, S, 2):
            c = b.quant(cols, r.uniform(lo, hi), 12) + (255,)
            for q in range(4):
                px[x + q % 2, y + q // 2] = c
    return im


def skins():
    hull = b.bricks(11, 4, 2)
    b.save(hull, 'blocks/solo/hull')
    b.save(noise([(16, 12, 24), (30, 24, 42), (44, 36, 58)], 2, .1, .7), 'blocks/solo/hull_dark')
    b.save(bevel(b.BRASS, 3, .62), 'blocks/solo/gold')
    b.save(bevel(b.BRASS, 4, .6, True), 'blocks/solo/stud')
    b.save(bevel(STEEL, 5, .5), 'blocks/solo/steel')
    b.save(bevel(COPPER, 6, .55, False, 4), 'blocks/solo/copper')
    b.save(bevel(STEEL, 7, .34, False, 6), 'blocks/solo/belt')
    g = b.new()  # light, coloured where it is used
    r, px = random.Random(8), g.load()
    for y in range(0, S, 2):
        for x in range(0, S, 2):
            v = int(255 * min(1, r.uniform(.72, 1.0)))
            for q in range(4):
                px[x + q % 2, y + q // 2] = (v, v, v, 255)
    b.save(g, 'blocks/solo/glow')
    rune = b.new(c=(38, 14, 62, 255))  # a strip five times as high as wide, stretched to a square
    small = Image.new('L', (7 * 4, 32 * 4), 0)
    d = ImageDraw.Draw(small)
    for i, y in enumerate((2, 10, 18, 26)):
        q = [[(6, 0), (20, 6), (6, 12), (20, 18)], [(13, 0), (13, 20), (5, 10), (21, 10)], [(6, 18), (6, 4), (20, 4), (20, 16)], [(5, 2), (13, 16), (21, 2)]][i]
        d.line([(x, y * 4 + v) for x, v in q], fill=255, width=5)
    small = small.resize((S, S), Image.BOX).load()
    px = rune.load()
    for y in range(S):
        for x in range(S):
            e = min(x, S - 1 - x)
            t = small[x, y] / 255
            px[x, y] = (b.quant(VIOLET, .28 + .1 * math.sin(y * .6) + .7 * t, 10) if e > 3 else (62, 20, 104)) + (255,)
    b.save(rune, 'blocks/solo/rune')
    vent = b.new(c=(20, 14, 26, 255))
    px = vent.load()
    for y in range(3, S - 3):
        for x in range(S):
            if x % 11 in (2, 3, 4, 5, 6, 7) and x < 31:
                px[x, y] = b.quant(FIRE, .5 + .4 * (1 - abs(x % 11 - 4.5) / 3) + .1 * (1 - y / S), 9) + (255,)
    b.save(vent, 'blocks/solo/vent')
    board = b.new(c=(44, 38, 62, 255))
    d = ImageDraw.Draw(board)
    for q in ([(4, 4), (4, 12), (11, 12)], [(28, 4), (22, 10), (20, 10)], [(4, 27), (9, 22), (11, 22)], [(28, 28), (28, 21), (21, 21)], [(15, 2), (15, 10)], [(16, 22), (16, 30)]):
        d.line(q, fill=(236, 176, 70, 255))
        d.point(q[0], fill=(255, 230, 150, 255))
    d.rectangle([11, 11, 20, 21], fill=(120, 50, 190, 255), outline=(236, 176, 70, 255))
    d.rectangle([14, 14, 17, 18], fill=(200, 130, 255, 255))
    b.save(board, 'blocks/solo/board')
    parcel = bevel(PARCEL, 9, .5)
    d = ImageDraw.Draw(parcel)
    for k in (15, 16):
        d.line([(k, 0), (k, 31)], fill=(236, 200, 120, 255))
        d.line([(0, k), (31, k)], fill=(236, 200, 120, 255))
    d.rectangle([12, 12, 19, 19], fill=(120, 40, 190, 255), outline=(200, 130, 255, 255))
    b.save(parcel, 'blocks/solo/parcel')
    swirl = b.glow_draw(S, lambda d, n: [ring(d, n, .5, .5, .4, .1), ring(d, n, .5, .5, .2, .08), dot(d, n, .5, .5, .07)])
    b.save(on_dark(swirl, (30, 14, 48)), 'blocks/solo/swirl')
    side = b.glow_draw(S, lambda d, n: [line(d, n, [(.12, .3), (.12, .7), (.32, .7)]), line(d, n, [(.88, .7), (.88, .3), (.68, .3)]), ring(d, n, .5, .5, .13)])
    b.save(on_dark(side, (34, 26, 46)), 'blocks/solo/side')
    fire = b.fire([(70, 14, 8), (150, 36, 10), (226, 84, 14), (255, 150, 30), (255, 214, 84), (255, 248, 200)], 4)
    b.save(on_dark(fire.crop((0, 0, 32, 32)), (26, 12, 12)), 'blocks/solo/fire')


def on_dark(im, c):
    out = b.new(c=c + (255,))
    out.alpha_composite(im)
    return out


TIER = [None, None, (255, 150, 60), (240, 220, 70), (150, 110, 255), (90, 150, 255), (255, 120, 220), (90, 240, 230), (110, 255, 120), (255, 80, 80),
        (190, 90, 255), (60, 200, 255), (255, 240, 200)]


def core(tier):
    """A brass bound crystal in the tier's colour, with a stud for each tier over LV."""
    c = TIER[tier]
    dark = tuple(v // 4 for v in c)
    cols = [dark, tuple(v // 2 for v in c), c, tuple((v + 255) // 2 for v in c), (255, 255, 255)]
    im = b.new()
    px = im.load()
    for y in range(S):
        for x in range(S):
            k = abs(x - 15.5) + abs(y - 15.5) * .72
            if k < 9.6:
                t = .5 + (.22 if x < 15.5 else -.12) + (.16 if y < 15.5 else -.14) + (.3 if k < 2.4 else 0)
                px[x, y] = b.quant(cols, t, 9) + (255,)
    frame = b.brass(S, S, 3)
    f = frame.load()
    for y in range(S):
        for x in range(S):
            r = max(abs(x - 15.5), abs(y - 15.5), (abs(x - 15.5) + abs(y - 15.5)) * .74)
            if 11 < r <= 14.6:
                t = .85 if r > 13.6 and x + y < 31 else .2 if r > 13.6 else .62
                px[x, y] = b.quant(b.BRASS, t + (sum(f[x, y][:3]) / 765 - .5) * .2, 11) + (255,)
            elif 10 < r <= 11:
                px[x, y] = (34, 20, 48, 255)
    for i in range(tier - 1):
        a = -math.pi / 2 + 2 * math.pi * i / 11
        x, y = int(round(15.5 + 12.4 * math.cos(a))), int(round(15.5 + 12.4 * math.sin(a)))
        for dx in (0, 1):
            for dy in (0, 1):
                px[min(31, x + dx), min(31, y + dy)] = (b.ramp(cols, .8 - .3 * dy)) + (255,)
    return im


def main():
    skins()
    for g in GLYPH:
        cols = g[2] if len(g) > 2 else VIOLET
        b.save(on_dark(b.glow_draw(S, g[1], cols, 1.2), (26, 20, 36)), 'blocks/solo/glyph_arcane_' + g[0])
    for t in range(2, 13):
        b.save(core(t), 'items/voltage_core_%d' % t)
    if len(sys.argv) > 1:
        n, w = len(b.made), 13
        sheet = Image.new('RGBA', (w * 100, (n + w - 1) // w * 100), (70, 70, 80, 255))
        for i, im in enumerate(b.made.values()):
            sheet.paste(im.resize((96, 96), Image.NEAREST), (i % w * 100, i // w * 100), im.resize((96, 96), Image.NEAREST))
        sheet.convert('RGB').save(sys.argv[1])


if __name__ == '__main__':
    main()
