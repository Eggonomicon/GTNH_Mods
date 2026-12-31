"""2.20.0: writes the guide's pages about our machines (GuideNH: hold G on an item), into the jar's assets.

    python tools/guide_pages.py

The pictures come from the structures themselves (machine/StructurePreview.java), so only the words and numbers are here.
"""
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from grand_words import WORDS  # noqa: E402

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(HERE, 'src/main/resources/assets/valiertweaks/guidenh/_en_us')
JAVA = os.path.join(HERE, 'src/main/java/com/valier/tweaks/machine')
PART = ['Arcane Brick Casing', 'Brass-Bound Boiler Shell', 'Arcane Chimney', 'Ember Glass Tank', 'Runic Brass Core']


def boiler(a, h, d, n):  # as BoilerShape.part
    if h in (3, 4):
        if d == 0 and a == 0:
            return 2
        return 3 if h == 3 and d == n - 1 else -2
    if d == 0:
        return -1 if a == 0 and h == 1 else 0
    return 0 if h == 0 else 1


def long(a, h, d, n):  # as LongShape.part
    if h == 3:
        return 3 if a == 0 and d % 2 == 1 else -2
    if h > 3:
        return -2
    if d == 0:
        return -1 if a == 0 and h == 1 else 0
    if d == n - 1:
        return 1 if a == 0 and h == 1 else 0
    return 0 if h != 1 else 4 if a == 0 else 1


def cells(shape, n):
    return [(a, h, d, shape(a, h, d, n)) for h in range(5) for d in range(n) for a in (-1, 0, 1)]


def item(i):
    return '<ItemImage id="%s"/> <ItemLink id="%s"/>' % (i, i)


def part(k):
    return item('valiertweaks:machine_part:%d' % k)


def head(title, ids, parent=None, icon=None, pos=None):
    s = '---\nitem_ids:\n' + ''.join('  - %s\n' % i for i in ids) if ids else '---\n'
    s += 'navigation:\n  title: "%s"\n' % title
    if parent:
        s += '  parent: %s\n' % parent
    if icon:
        s += '  icon: %s\n' % icon
    if pos is not None:
        s += '  position: %d\n' % pos
    return s + '---\n\n# %s\n\n' % title


def scene(ctrl):
    return ('<GameScene width="380" height="160" interactive={true}>\n'
            '  <ImportStructureLib controller="%s" tier="3" />\n</GameScene>\n\n' % ctrl)


HOW = '''Drag the picture to turn it. Under it, the **Tier** slider changes the length: 1 is 3 long and 5 is 7 long. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.
'''
SWAP = '''## What can go where

There is nothing to swap, and nothing to get wrong. Every place takes the one block shown, in any finished machine of any length.

| You may be used to | Here |
| --- | --- |
| Input and output buses | Not needed. Any block of the machine takes items from pipes, hoppers and AE2 |
| Input and output hatches | Not needed. Any block takes and gives fluids |
| Energy or steam hatch | Not needed |
| Maintenance hatch | Not needed |
| Muffler hatch | Not needed |
| Swapping casings for hatches | Never. A foreign block leaves the machine unfinished |

'''
BUILD = '''## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. One projector in the stack shows it 3 long, five show it 7 long. Sneak and right-click to build from your inventory.

You can make it longer later: **Make it longer** in its menu takes the blocks for one more row from your inventory and moves its back along.

'''


def structure(shape, more):
    s = '## Blocks\n\n| Length |' + ''.join(' %s |' % part(k) for k in range(5) if any(c[3] == k for c in cells(shape, 7))) + more[0] + '\n'
    ks = [k for k in range(5) if any(c[3] == k for c in cells(shape, 7))]
    s += '| --- |' + ' --- |' * (len(ks) + more[0].count('|')) + '\n'
    for n in range(3, 8):
        s += '| %d |' % n + ''.join(' %d |' % sum(c[3] == k for c in cells(shape, n)) for k in ks) + more[1](n) + '\n'
    s += '\nAnd one controller.\n\n## Layers, 5 long\n\nSeen from above, bottom layer first. '
    s += '**C** controller, ' + ', '.join('**%s** %s' % ('ASHGR'[k], PART[k]) for k in ks) + '.\n\n'
    row = lambda h, d: ' '.join({-1: 'C', -2: '-'}.get(shape(a, h, d, 5)) or 'ASHGR'[shape(a, h, d, 5)] for a in (-1, 0, 1))
    hs = [h for h in range(5) if any(row(h, d) != '- - -' for d in range(5))]
    s += '| |' + ''.join(' Layer %d |' % (h + 1) for h in hs) + '\n| --- |' + ' --- |' * len(hs) + '\n'
    for d in range(4, -1, -1):
        s += '| %s |' % {4: 'Back', 0: 'Front'}.get(d, '') + ''.join(' %s |' % row(h, d) for h in hs) + '\n'
    s += '\n'
    return s


OC = '''## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
%s
Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

'''
TAGS = '''## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

'''


def write(name, text):
    p = os.path.join(OUT, name)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    open(p, 'w', encoding='utf-8', newline='\n').write(text)


def kinds(f, pat):
    return re.findall(pat, open(os.path.join(JAVA, f), encoding='utf-8').read(), re.M)


STEAM_WORDS = {
    'runic_squasher': 'Presses dusts, ingots and plates together, as a compressor does.',
    'arcane_macerator': 'Grinds ores and anything else a macerator takes, and gives the byproducts too.',
    'alchemical_washer': 'Washes crushed ores. It switches between **ore washing** and **simple washing** in its menu, and needs water.',
    'arcane_separator': 'Spins dusts and fluids apart, as a centrifuge does.',
    'runic_hammer': 'Hammers ores, stone and ingots, as a forge hammer does.',
    'alloy_fuser': 'Melts two things into one, as an alloy smelter does.',
    'arcane_furnace': 'Smelts. It switches between **Smelt** (everything), **Smoke** (food) and **Blast** (ores).',
    'arcane_mixer': 'Mixes dusts and fluids.',
}


# 2.21.0: the ones that don't only run a GregTech recipe map
SPECIAL = {
    'rolling_machine': 'Railcraft\'s rolling recipes: tracks, plates, rebar. Put what you want in the **Make** row, or leave the row empty and it rolls whatever it has the parts for.',
    'material_press': 'GregTech\'s extruder recipes, without the shapes. Put what you want in the **Make** row. It takes only what that needs.',
    'worktable': 'Crafts by itself. Put up to six things in the **Make** row. It makes the first one it has the parts for, so put parts before what is made of them. '
                 'Tools stay in it and wear down, and empty buckets come out.',
    'bacterial_vat': 'GregTech\'s Bacterial Vat recipes in one block, up to 100 times at once.\n\n- The **culture** goes in one slot and is never used up.\n'
                     '- There is no glass to choose. Its [Voltage Core](voltage_cores.md) counts as the glass of that tier.\n- Recipes that want **radiation** take magical charge in its place.\n- It needs no half-full tank to keep.',
    'algae_reactor': 'Grows algae out of nothing but power. A better core grows better kinds. **Compost** makes the next harvest as good as one tier up.',
    'apiary': 'Keeps bees. Put in a princess and a drone, or a queen.\n\n- Climate, rain, night and flowers don\'t matter.\n- One queen\'s life is one job, and all she makes comes out at its end.\n'
              '- **Keep breeding** puts the new princess and one drone back in. **Give all the bees** sends them out.\n- A better core makes her work more, in less time.\n- Mutations have the same chances as in an apiary.',
    'temperature_regulator': 'Every Valier machine that touches it works faster: 20%, or 30%, 40% and 50% when it is overclocked. That counts for multiblocks as well, by any of their blocks. Two of them don\'t add up.',
    'essentia_transposer': 'Breaks items down into **all** the essentia in them, with none lost.\n\n- **Essentia to** names essentia barrels. Each aspect goes to the barrel that has it, or to an empty one.\n'
                           '- Jars and essentia barrels touching it are filled too.\n- Essentia tubes can take from any side.\n- It holds 4,096 and stops when it is full.\n- For whole loads there is the [Essentia Smeltery](thaumic_essentia_smeltery.md).',
    'infuser': 'Thaumcraft\'s infusions in one block: no altar, no pedestals, and nothing goes wrong.\n\n- Put what you want in the **Make** row.\n'
               '- **Essentia from** names the essentia barrels it may use, with commas between them. Jars touching it count as well.\n- Parts come by pipe, or straight from the barrels in **Items from**. An infusion of more than nine different parts needs some of them from barrels.\n- Whoever placed it needs to have done the **research**.\n'
               '- Unstable infusions need a better core:\n\n| Instability | Core |\n| --- | --- |\n| 0 to 2 | None, LV |\n| 3 to 5 | MV |\n| 6 to 8 | HV |\n| 9 to 11 | EV |\n| 12 and up | IV |',
    'analyzer': 'GregTech\'s Scanner. It scans elements to data orbs, copies orbs and sticks, and reads bees, plants, maps and prospecting data. Bees, trees and plants need honey.',
    'replicator': 'Makes an element out of UU-Matter, by a data orb that the [Analyzer](#arcane-analyzer) scanned. The orb is not used up.',
    'charger': 'Charges anything that holds power, one after the other: batteries, tools, armour, jetpacks. Full ones come out by pipe or tag. **Wands** and staves are filled with vis, out of magical charge.',
    'maintenance_station': 'Repairs worn tools and armour, GregTech\'s hand tools included, for 200 EU a point.\n\n- Put them in by hand, pipe or tag. They come out whole.\n- Or only stand near it. It repairs the armour you wear and what is on your hotbar.\n'
                           '- It reaches 8 blocks at LV, and 2 more with each tier.\n- Tinkers\' tools, powered tools and turbine rotors are left alone.\n\nGregTech\'s own maintenance is switched off on this server. Where it is on, this machine takes care of that as well.',
}


def special(solo, sid):
    at = [(n, i, d) for n, (i, d) in enumerate(solo) if i in SPECIAL]
    assert len(at) == len(SPECIAL), at
    write('special_blocks.md', head('Machines With Work of Their Own', [sid(n) for n, _, _ in at], 'index.md', at[2][0] and sid(at[2][0]), 32)
          + 'These are [Arcane single block machines](single_blocks.md) like the others: the same power, cores, tags and magic. What they do is their own.\n\n'
          'Some are told what to make. Their filter row is called **Make**: click it with an item, or drag one there from NEI. They then take only the parts for it.\n\n'
          + ''.join('## Arcane %s\n\n%s\n\n%s\n\n<RecipesFor id="%s" />\n\n' % (d, item(sid(n)), SPECIAL[i], sid(n)) for n, i, d in at))


# 2.22.0: the large machines: one size each, two places for a hatch
GRAND = ['Arcane Machine Casing', 'Reinforced Brass Frame', 'Arcane Sight Frame', 'Spindle Housing', 'Service Casing']
HATCH = ['item_input', 'item_output', 'fluid_input', 'fluid_output', 'essentia', 'energy', 'maintenance']


def gpart(k):
    return item('valiertweaks:grand_part:%d' % k)


def layouts():
    s = open(os.path.join(JAVA, 'GrandLayouts.java'), encoding='utf-8').read()
    return {i: [r.split('/') for r in l.split('|')] for i, l in re.findall(r'case "([a-z_]+)":\s+return "([^"]+)";', s)}


def bold(t):
    return re.sub(r'\*([^*]+)\*', r'**\1**', t)


def grands(out):
    src = open(os.path.join(JAVA, 'GrandKind.java'), encoding='utf-8').read()
    kinds_ = re.findall(r'^    [A-Z_]+\("([a-z_]+)", "([^"]+)", 0x[0-9A-F]+, \d+, \w+, (\d+), ([\d.]+), ([\d.]+)', src, re.M)
    lay = layouts()
    assert [k[0] for k in kinds_] == list(WORDS), 'grand_words.py and GrandKind differ'
    gid = lambda n: 'valiertweaks:grand_machine%s:%d' % ('' if n < 16 else '_%d' % (n // 16 + 1), n % 16)
    for n, (i, t, each, time, power) in enumerate(kinds_):
        c, l, w = gid(n), lay[i], WORDS[i]
        each = int(each)
        s = head(t, [c], 'grand.md', c, n) + scene(c).replace(' tier="3"', '')
        s += bold(w[2]) + '\n\nDrag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.\n\n'
        s += '## Running it\n\n' + ''.join('%d. %s\n' % (a + 1, bold(x)) for a, x in enumerate(w[3])) + '\n'
        if each:
            s += '| Core | ' + ' | '.join(['None, LV', 'MV', 'HV', 'EV', 'IV', 'LuV', 'ZPM', 'UV']) + ' |\n| --- |' + ' --- |' * 8 + '\n| At once |' + ''.join(' %d |' % (each * (a + 2)) for a in range(8))
            s += '\n\nOne recipe takes %d%% of the time and %d%% of the EU a tick that NEI shows.\n\n' % (round(float(time) * 100), round(float(power) * 100))
        s += '## When it stops\n\n' + ''.join('- %s\n' % bold(x) for x in w[4]) + '\n'
        letters, names = 'BFGKH', 'CFGSH'
        ks = [k for k in range(5) if any(letters[k] in r for h in l for r in h)]
        s += '## Blocks\n\n| Block | How many | What may replace it |\n| --- | --- | --- |\n'
        for k in ks:
            s += '| %s | %d | %s |\n' % (gpart(k), sum(r.count(letters[k]) for h in l for r in h), 'Any [hatch](grand_hatches.md)' if k == 4 else 'Nothing')
        s += '\nAnd one controller. It is %d wide, %d deep and %d high.\n\n## Layers\n\nSeen from above, bottom layer first, back row on top. **C** controller, ' % (len(l[0][0]), len(l[0]), len(l))
        s += ', '.join('**%s** %s' % ('ABGSH'[k], GRAND[k]) for k in ks) + '.\n\n'
        for h in range(0, len(l), 3):
            some = l[h:h + 3]
            s += '| |' + ''.join(' Layer %d |' % (h + a + 1) for a in range(len(some))) + '\n| --- |' + ' --- |' * len(some) + '\n'
            for d in range(len(l[0]) - 1, -1, -1):
                # from behind the front, as you stand before it: the model's west is on the right
                s += '| %s |' % {len(l[0]) - 1: 'Back', 0: 'Front'}.get(d, '') + ''.join(' %s |' % ' '.join({'C': 'C', '.': '-'}.get(q) or 'ABGSH'[letters.index(q)] for q in reversed(y[d])) for y in some) + '\n'
            s += '\n'
        s += BUILD.replace(' One projector in the stack shows it 3 long, five show it 7 long.', '').replace('You can make it longer later: **Make it longer** in its menu takes the blocks for one more row from your inventory and moves its back along.\n\n', '') + TAGS
        s += '## Recipe\n\n<RecipesFor id="%s" />\n' % c
        write('%s.md' % i, s)
    write('grand.md', head('Large Machines', [], 'index.md', gid(0), 21)
          + 'Multiblocks that run on EU, on magic, or on both. Each has one size, and they are all built of the same five blocks.\n\n'
          '- **One controller for every tier.** It is LV as crafted. Put in a [Voltage Core](voltage_cores.md) for MV and up. Each core makes it do more at once.\n'
          '- **16 A**, and 16 more for each energy hatch. Without EU it runs on magical charge, 32 EU for each.\n'
          '- **No hatch is needed.** Any block takes and gives everything. A [hatch](grand_hatches.md) is for when you want only one thing to go through.\n'
          '- There is no maintenance, no pollution and no muffler, and nothing explodes.\n\n'
          + OC % '| x2 | 2.5 times the EU | No extra EU, byproducts 1.5 times as likely |\n| x3 | Not possible | No extra EU, byproducts twice as likely |\n| x4 | Not possible | No extra EU, byproducts three times as likely |\n'
          + '## All of them\n\n' + ''.join('- %s\n' % item(gid(n)) for n in range(len(kinds_)))
          + '\n## The blocks\n\n' + ''.join('- %s\n' % gpart(k) for k in range(5)) + '- [Hatches](grand_hatches.md)\n')
    write('grand_blocks.md', head('Large Machine Blocks', ['valiertweaks:grand_part:%d' % k for k in range(5)], 'grand.md', 'valiertweaks:grand_part:0', 40)
          + 'The five blocks that every [large machine](grand.md) is built of. They can be taken down and used again.\n\n| Block | Where it goes |\n| --- | --- |\n'
          + '| %s | The floor under everything |\n| %s | Posts, arches and rails |\n| %s | Glass: where you see it work |\n| %s | Round the parts that move |\n| %s | Two at the back. Any [hatch](grand_hatches.md) may take their place |\n\n## Recipes\n\n'
          % tuple(gpart(k) for k in range(5)) + ''.join('<RecipesFor id="valiertweaks:grand_part:%d" />\n\n' % k for k in range(5)))
    h = lambda k: item('valiertweaks:grand_hatch:%d' % k)
    write('grand_hatches.md', head('Hatches', ['valiertweaks:grand_hatch:%d' % k for k in range(7)], 'grand.md', 'valiertweaks:grand_hatch:0', 41)
          + 'A large machine needs **none** of them. Every block of it takes and gives items, fluids, essentia and power.\n\n'
          'A hatch lets only its own kind through. That is useful when one pipe would take what is not meant for it. It goes in the place of a %s. Each page says how many places there are, and which hatches fit.\n\n| Hatch | What it is for |\n| --- | --- |\n' % gpart(4)
          + '| %s | Only takes items |\n| %s | Only gives items |\n| %s | Only takes fluids |\n| %s | Only gives fluids |\n| %s | Only essentia, for overclocking |\n| %s | EU and Ember. Each one adds 16 A |\n| %s | Gives a redstone signal while the machine has something to do and can\'t. There is no maintenance |\n\n'
          % tuple(h(k) for k in range(7)) + '## Recipes\n\n' + ''.join('<RecipesFor id="valiertweaks:grand_hatch:%d" />\n\n' % k for k in range(7)))
    return ''.join('- [%s](%s.md)\n' % (t, i) for i, t, *_ in kinds_)


def main():
    steam = kinds('SteamKind.java', r'^    [A-Z]+\("([a-z_]+)", "([^"]+)", "([^"]+)"')
    solo = kinds('SoloKind.java', r'^    [A-Z]+\("([a-z_]+)", "([^"]+)"')
    sid = lambda n: 'valiertweaks:arcane_machine%s:%d' % ('' if n < 16 else '_%d' % (n // 16 + 1), n % 16)
    write('index.md', head('Valier Machines', [], None, 'valiertweaks:arcane_boiler', 45)
          + 'Valier\'s own machines. They are faster than the ones they replace, they need no hatches, and they run very well on magic.\n\n'
          '## Multiblocks\n\n- [Arcane Boiler](arcane_boiler.md)\n' + ''.join('- [%s](%s.md)\n' % (t, i) for i, t, _ in steam)
          + '- [The blocks they are built of](blocks.md)\n\n## Large machines\n\nFor EU and magic. [How they all work](grand.md).\n\n' + grands(OUT) + '\n## One block\n\n- [Arcane single block machines](single_blocks.md)\n- [The ones with work of their own](special_blocks.md)\n- [Voltage Cores](voltage_cores.md)\n\n'
          '## Magic\n\n- [Magical fuel](magic.md)\n')
    b = lambda n: ' %s | %d million L |' % (format(540 * (n - 1), ','), 4 * (n - 1))
    write('arcane_boiler.md', head('Arcane Boiler', ['valiertweaks:arcane_boiler'], 'index.md', 'valiertweaks:arcane_boiler', 1) + scene('valiertweaks:arcane_boiler')
          + 'Makes steam from anything that burns: solid fuel, Railcraft\'s liquid fuels, and GregTech\'s diesel, gas and semifluid fuels. It is 3 wide and **3 to 7 long**. '
          'It never explodes. Without water it simply stops.\n\n' + HOW + '\n'
          + structure(boiler, (' Steam a tick | Holds |', b)) + SWAP + BUILD
          + OC % '| x2 | 2.5 times the fuel | No extra fuel |\n| x3, x4 | Not possible | No extra fuel |\n' + TAGS
          + '## Recipe\n\n<RecipesFor id="valiertweaks:arcane_boiler" />\n')
    for n, (i, t, does) in enumerate(steam):
        c = 'valiertweaks:steam_machine:%d' % n
        write('%s.md' % i, head(t, [c], 'index.md', c, 10 + n) + scene(c)
              + STEAM_WORDS[i] + ' It takes the place of GregTech\'s steam %s. It runs GregTech\'s own recipes up to LV, on steam alone, and it is 3 wide and **3 to 7 long**.\n\n' % does.lower()
              + HOW + '\n' + structure(long, (' Recipes at once |', lambda n: ' %d |' % (4 * (n - 1)))) + SWAP + BUILD
              + (OC % '| x2 | 2.5 times the steam | No extra steam, byproducts 1.5 times as likely |\n| x3 | Not possible | No extra steam, byproducts twice as likely |\n'
                 '| x4 | Not possible | No extra steam, byproducts three times as likely |\n') + TAGS + '## Recipe\n\n<RecipesFor id="%s" />\n' % c)
    write('blocks.md', head('Machine Blocks', ['valiertweaks:machine_part:%d' % k for k in range(5)], 'index.md', 'valiertweaks:machine_part:0', 20)
          + 'What our multiblocks are built of. They can be taken down and used again.\n\n| Block | Where it goes |\n| --- | --- |\n'
          + '| %s | Floors and walls of everything |\n| %s | The boiler\'s round body, and the sides of steam machines |\n| %s | The front of the boiler, two high |\n| %s | On top: the back of the boiler, and every second row of a steam machine |\n| %s | The middle of a steam machine, and in the recipe of every Arcane machine |\n\n'
          % tuple(part(k) for k in range(5)) + SWAP + '## Recipes\n\n' + ''.join('<RecipesFor id="valiertweaks:machine_part:%d" />\n\n' % k for k in range(5)))
    write('single_blocks.md', head('Arcane Single Block Machines', [sid(n) for n, (i, _) in enumerate(solo) if i not in SPECIAL], 'index.md', sid(12), 30)
          + 'Most of them run GregTech\'s own recipes, and you find those in the same NEI pages. [The rest](special_blocks.md) have work of their own.\n\n'
          '| Beside GregTech\'s machine of the same tier | |\n| --- | --- |\n| At once | 2 at LV, and one more each tier |\n| Time | 80% |\n| EU a tick | 80% |\n| Voltage too high | Refused. Nothing explodes |\n\n'
          '- **One block for every tier.** It is LV as crafted. Put in a [Voltage Core](voltage_cores.md) for MV and up.\n'
          '- **EU** comes by GregTech cable or the Valier Grid. Without EU it runs on magical charge, 32 EU for each.\n'
          '- **Any side** takes and gives items and fluids.\n- **Programmed circuit:** set the number in its menu, no item needed.\n'
          '- **Mixer, Electrolyzer and Centrifuge** take and give fluids by pipe, or in cells. A button in the menu chooses.\n'
          '- **Cleanroom and low gravity** recipes need the same things as in GregTech\'s machines.\n\n'
          + OC % '| x2 | 2.5 times the EU | No extra EU, byproducts 1.5 times as likely |\n| x3 | Not possible | No extra EU, byproducts twice as likely |\n| x4 | Not possible | No extra EU, byproducts three times as likely |\n'
          + TAGS + '## All of them\n\n| Machine | Does what |\n| --- | --- |\n' + ''.join('| %s | %s |\n' % (item(sid(n)), d) for n, (_, d) in enumerate(solo)))
    special(solo, sid)
    tiers = ['MV', 'HV', 'EV', 'IV', 'LuV', 'ZPM', 'UV', 'UHV', 'UEV', 'UIV', 'UMV', 'UXV']
    write('voltage_cores.md', head('Voltage Cores', ['valiertweaks:voltage_core:%d' % t for t in range(2, 14)], 'index.md', 'valiertweaks:voltage_core:2', 31)
          + 'Raises any Arcane single block machine to its tier. Right-click a machine with it, or put it in the menu\'s core place. The old core comes back to you.\n\n'
          '| Core | Voltage | At once |\n| --- | --- | --- |\n' + ''.join('| %s | %s | %d |\n' % (item('valiertweaks:voltage_core:%d' % (n + 2)), t, n + 3) for n, t in enumerate(tiers))
          + '\n## Recipes\n\n' + ''.join('<RecipesFor id="valiertweaks:voltage_core:%d" />\n\n' % t for t in range(2, 14)))
    write('magic.md', head('Magical Fuel', ['valiertweaks:magic_source:0', 'valiertweaks:magic_source:1'], 'index.md', 'valiertweaks:magic_source:0', 40)
          + 'Magic overclocks every Valier machine without costing any more fuel, steam or EU. The better the magic, the more ordinary fuel it saves too.\n\n'
          'Blaze powder is the easiest to begin with. Ember, Thaumcraft shards, the Ethereal Essence of wisps and essentia are all better. NEI shows what each one is worth on its tooltip.\n\n'
          '## Getting it without work\n\n- %s draws Ember out of the ground.\n- %s makes Thaumcraft shards out of the air, of the aspect you choose.\n\nBoth run on steam, and both can send what they make to a barrel by tag.\n\n'
          % (item('valiertweaks:magic_source:0'), item('valiertweaks:magic_source:1'))
          + '<RecipesFor id="valiertweaks:magic_source:0" />\n\n<RecipesFor id="valiertweaks:magic_source:1" />\n')
    c = [sum(x[3] == k for x in cells(boiler, 5)) for k in range(4)]
    assert c == [20, 24, 2, 3], c
    c = [[sum(x[3] == k for x in cells(long, n)) for k in range(5)] for n in (3, 5, 7)]
    assert c == [[22, 3, 0, 1, 1], [34, 7, 0, 2, 3], [46, 11, 0, 3, 5]], c
    print(sum(len(f) for _, _, f in os.walk(OUT)), 'pages')


if __name__ == '__main__':
    main()
