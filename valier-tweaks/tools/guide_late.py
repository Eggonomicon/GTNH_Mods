"""2.23.0: the hold-G pages of the two kilns and the three high heat machines, one each, built from their own layouts.

    python tools/guide_late.py

guide_pages.py writes the older pages; it would undo the hand edits made to them for 2.23.0, so don't run it for these.
"""
import os
import re

import guide_pages as g

NAMES = {'B': ('A', 0, 'Arcane Machine Casing'), 'F': ('B', 1, 'Reinforced Brass Frame'), 'G': ('G', 2, 'Arcane Sight Frame'), 'K': ('S', 3, 'Spindle Housing'),
         'H': ('H', 4, 'Service Casing'), 'W': ('L', 5, 'Coke Oven Lining'), 'R': ('F', 6, 'Bloomery Firebrick'), 'V': ('T', 7, 'Kiln Tap')}
COIL = 'Heating coils go **inside the menu**, not in the walls: one stack of %d, all of one kind, in one input slot. They are never used up. '
NO_EU = '| x2, x3, x4 | Not possible | That many times the speed |\n'
EU = '| x2 | 2.5 times the EU | No extra EU |\n| x3, x4 | Not possible | No extra EU |\n'
# id: controller, icon position, what for, steps, extra table, what goes wrong, overclock rows, what stays empty
PAGES = {
    'ember_cokery': (8, 'Coke and creosote from coal and wood, with no power at all. One does the work of eight coke ovens.',
                     ['Give it coal or logs. NEI shows them under the coke oven.', 'It needs no EU. A [Voltage Core](voltage_cores.md) still lets it hold more batches.',
                      'Take the creosote away by pipe, or name a fluid barrel in **Fluid to**.'],
                     ['**Full** is most often the creosote tank.', '**Unfinished** with every brick in place: something stands in the empty middle.'], NO_EU,
                     'The middle of the cube stays **empty**: only air. A torch or water in there stops it.'),
    'firebrick_bloomery': (9, 'Steel before the first blast furnace. One does the work of eight bricked blast furnaces, with no power.',
                           ['Give it iron and a carbon source, as in the bricked blast furnace\'s recipes in NEI.', 'It needs no EU. A [Voltage Core](voltage_cores.md) still lets it hold more batches.',
                            'Ashes come out too. Keep a slot free for them.'],
                           ['**Unfinished** with every brick in place: the shaft isn\'t clear.', '**Full** can be a single slot of ashes.'], NO_EU,
                           'The shaft in the middle stays **empty** all the way up, roof included.'),
    'infernal_furnace': (10, 'The electric blast furnace\'s recipes, a dozen at once and more.',
                         ['Fit an **MV** [Voltage Core](voltage_cores.md) or better.', COIL % 16 + 'The menu shows the heat they give.',
                          'Set the programmed circuit in the menu if the recipe has one, and pipe in its gas.', 'Send hot ingots on to a [Runic Cryogenic Condenser](runic_cryogenic_condenser.md).'],
                         ['**Too cold**: better coils, or a higher core. Each core above MV adds 100 K. Magic doesn\'t.', '**One stack of 16 coils needed**: half stacks and mixed kinds don\'t count.',
                          'Coils taken out in the middle of a job: it waits. Put them back and it goes on.'], EU, None),
    'arcane_coke_retort': (11, 'The industrial coke oven\'s recipes, 64 at once from the start.',
                           ['Fit an **HV** [Voltage Core](voltage_cores.md) or better.', COIL % 8 + 'Each better kind saves 2% EU.', 'Pipe the liquids away, or name fluid barrels in **Fluid to**.'],
                           ['**One stack of 8 coils needed**: half stacks and mixed kinds don\'t count.', '**Full** is most often a tank.'], EU, None),
    'crucible_of_alloys': (12, 'Molten alloys straight from dusts: the alloy blast smelter\'s recipes.',
                           ['Fit an **EV** [Voltage Core](voltage_cores.md) or better. Its containment coils are built in.', 'Give it the dusts and fluids, and set the programmed circuit.',
                            'Name a fluid barrel for each molten metal in **Fluid to**.'],
                           ['A full tank stops it. Molten metals don\'t share one.'], EU, None),
}
HOT = '''| Coil | Heat at MV | At HV | At EV | At IV |
| --- | --- | --- | --- | --- |
| Cupronickel | 1,801 K | 1,901 K | 2,001 K | 2,101 K |
| Kanthal | 2,701 K | 2,801 K | 2,901 K | 3,001 K |
| Nichrome | 3,601 K | 3,701 K | 3,801 K | 3,901 K |
| TPV-Alloy | 4,501 K | 4,601 K | 4,701 K | 4,801 K |
| HSS-G | 5,401 K | 5,501 K | 5,601 K | 5,701 K |

Heat to spare pays: 5% less EU for every 900 K, and one perfect overclock for every 1,800 K.

'''


def page(i, lay, kind):
    n, why, steps, wrong, oc, empty = PAGES[i]
    title, each, time, power = kind
    c = 'valiertweaks:grand_machine_2:%d' % n
    kiln, first = power == 0, {'infernal_furnace': 1, 'arcane_coke_retort': 2, 'crucible_of_alloys': 3}.get(i, 0)
    s = g.head(title, [c], 'grand.md', c, 16 + n) + g.scene(c).replace(' tier="3"', '') + why
    s += '\n\nDrag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.\n\n## Running it\n\n'
    s += ''.join('%d. %s\n' % (a + 1, x) for a, x in enumerate(steps)) + '\n'
    cores = ['None, LV', 'MV', 'HV', 'EV', 'IV', 'LuV', 'ZPM', 'UV'][first:]
    s += '| Core | ' + ' | '.join(cores) + ' |\n| --- |' + ' --- |' * len(cores) + '\n| At once |' + ''.join(' %d |' % (each * (a + 2)) for a in range(first, 8))
    s += '\n\nOne recipe takes %d%% of the time' % round(time * 100) + ('.\n\n' if kiln else ' and %d%% of the EU a tick that GregTech lists.\n\n' % round(power * 100))
    if i == 'infernal_furnace':
        s += HOT
    s += '## When it stops\n\n' + ''.join('- %s\n' % x for x in wrong) + '\n'
    used = [k for k in 'BFGKHWRV' if any(k in r for h in lay for r in h)]
    s += '## Blocks\n\n| Block | How many | What may replace it |\n| --- | --- | --- |\n'
    for k in used:
        s += '| %s | %d | %s |\n' % (g.gpart(NAMES[k][1]), sum(r.count(k) for h in lay for r in h), 'Any [hatch](grand_hatches.md)' if k in 'HV' else 'Nothing')
    s += '\nAnd one controller. It is %d wide, %d deep and %d high. %s\n\n## Layers\n\nSeen from above, bottom layer first, back row on top. **C** controller, ' % (
        len(lay[0][0]), len(lay[0]), len(lay), empty or '')
    s = s.replace('high. \n', 'high.\n')
    s += ', '.join('**%s** %s' % (NAMES[k][0], NAMES[k][2]) for k in used) + '.\n\n'
    for h in range(0, len(lay), 3):
        some = lay[h:h + 3]
        s += '| |' + ''.join(' Layer %d |' % (h + a + 1) for a in range(len(some))) + '\n| --- |' + ' --- |' * len(some) + '\n'
        for d in range(len(lay[0]) - 1, -1, -1):
            s += '| %s |' % {len(lay[0]) - 1: 'Back', 0: 'Front'}.get(d, '')
            s += ''.join(' %s |' % ' '.join({'C': 'C', '.': '-'}.get(q) or NAMES[q][0] for q in reversed(y[d])) for y in some) + '\n'
        s += '\n'
    s += g.BUILD.replace(' One projector in the stack shows it 3 long, five show it 7 long.', '').replace('You can make it longer later: **Make it longer** in its menu takes the blocks for one more row from your inventory and moves its back along.\n\n', '')
    s += g.OC % oc + g.TAGS + '## Recipe\n\n<RecipesFor id="%s" />\n' % c
    g.write(i + '.md', s)


src = open(os.path.join(g.JAVA, 'GrandKind.java'), encoding='utf-8').read()
kinds = {i: (t, int(e), float(m), float(p)) for i, t, e, m, p in re.findall(r'\("([a-z_]+)", "([^"]+)", 0x[0-9A-F]+, \d+, \w+, (\d+), ([\d.]+), ([\d.]+)', src)}
lay = g.layouts()
for f in ('GrandKilns.java', 'GrandThermal.java', 'GrandHeat.java'):  # these five have theirs in classes of their own
    p = os.path.join(g.JAVA, f)
    if os.path.exists(p):
        for i, l in re.findall(r'"([a-z_]+)"\.equals\(id\)\) return\s+"([^"]+)"', open(p, encoding='utf-8').read()):
            lay[i] = [r.split('/') for r in l.split('|')]
for i in PAGES:
    assert sum(r.count('H') + r.count('V') for h in lay[i] for r in h) == 2, i
    page(i, lay[i], kinds[i])
# hold G on a controller opens its own page now, and the two shared pages link there
for f, ids in (('kilns.md', ('ember_cokery', 'firebrick_bloomery')), ('high_heat.md', ('infernal_furnace', 'arcane_coke_retort', 'crucible_of_alloys'))):
    p = os.path.join(g.OUT, f)
    s = open(p, encoding='utf-8').read()
    top, body = s[:s.index('navigation:')], s[s.index('navigation:'):]
    for i in ids:
        top = top.replace('  - valiertweaks:grand_machine_2:%d\n' % PAGES[i][0], '')
        body = body.replace('## %s\n' % kinds[i][0], '## [%s](%s.md)\n' % (kinds[i][0], i))
    if top.strip() == '---\nitem_ids:':
        top = '---\n'
    open(p, 'w', encoding='utf-8', newline='\n').write(top + body)
