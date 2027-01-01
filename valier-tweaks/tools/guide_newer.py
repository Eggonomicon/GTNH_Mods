"""2.24.0: one hold-G page for each of the 23 multiblocks from the Tempest turbine on, built from their own layouts.

    python tools/guide_newer.py

The themed pages (power.md, ore.md, farms.md and so on) stay as lessons; their controllers open these pages instead.
"""
import os
import re

import guide_pages as g

NAMES = {'B': ('A', 0, 'Arcane Machine Casing'), 'F': ('B', 1, 'Reinforced Brass Frame'), 'G': ('G', 2, 'Arcane Sight Frame'), 'K': ('S', 3, 'Spindle Housing'), 'H': ('H', 4, 'Service Casing')}
CORES = ['LV', 'MV', 'HV', 'EV', 'IV', 'LuV', 'ZPM', 'UV']
CORE = 'Fit an **%s** [Voltage Core](voltage_cores.md) or better.'
COIL = 'Put one stack of **%d** heating coils of one kind in an input slot. They stay there and are never used up.'
EMPTY = 'The **-** places inside stay **empty**.'
GLASS = 'any tiered glass block, all of one kind'
# id: (lesson page, lowest core for the table or None, what for, steps, what goes wrong, what goes inside)
PAGES = {
    'tempest_steam_turbine': ('power', None, 'EU for a whole row of boilers, from one turbine.',
        [CORE % 'HV', 'Put a turbine rotor in. Spare ones wait in the other slots and take over when it breaks.', 'Pipe in ordinary steam. Pipe distilled water out: 1 mB for every 160 mB of steam.', 'Take the EU from the **front** of the controller.'],
        ['**Full**: the distilled water has nowhere to go, or nothing takes the EU.', 'No rotor, no power. It wears one point a second at work.'], None),
    'starfire_gas_turbine': ('power', None, 'The gas turbine\'s fuels, with twice the power for the same rotor.',
        [CORE % 'HV', 'Put a turbine rotor in, and spare ones beside it.', 'Pipe in any fuel on the gas turbine\'s list in NEI.', 'Take the EU from the **front** of the controller.'],
        ['**Full**: nothing takes the EU.', 'Liquid fuels for the diesel generator don\'t burn here.'], None),
    'duskwood_pyrolyser': ('oil', 'MV', 'Charcoal, wood tar and wood gas from logs.',
        [CORE % 'MV', COIL % 12 + ' Hotter ones are faster.', 'Set a circuit in the menu. Circuit 5 turns 16 logs into 20 charcoal and 1,500 mB of wood gas.', 'Pipe the liquids away, or name fluid barrels in **Fluid to**.'],
        ['**Full** is most often a tank.', 'Half stacks and mixed kinds of coil don\'t count.'], None),
    'aether_oil_cracker': ('oil', 'HV', 'Cracks fuels with steam or hydrogen, for far more ethylene from the same oil.',
        [CORE % 'HV', COIL % 16 + ' Each better kind saves 10% EU, up to 50%.', 'Pipe in the fuel, and steam or hydrogen. Set the circuit NEI shows.', 'Send the cracked fuel to a [Prismatic Fractionator](prismatic_fractionator.md).'],
        ['Fuel and steam each need a tank of their own.', '**Full**: the fractionator behind it can\'t keep up.'], None),
    'rainspire_coolant_tower': ('oil', None, 'Turns steam back into distilled water, with no power at all.',
        [CORE % 'HV', 'Pipe in steam: up to 8,000 mB a tick for each tier of the core.', 'Pipe the distilled water out: 1 mB for every 160 mB of steam.'],
        ['**Full**: the water has nowhere to go.', 'It takes the steam that turbines could use. Give it only what is left over.'], None),
    'lapidary_works': ('ore', 'EV', 'A whole ore line in one machine: crushed, washed, heated, spun and sifted.',
        [CORE % 'EV', 'Choose the route on the menu. [Ore and byproducts](ore.md) says what each one does.', 'Give it ore, and the wash fluid if the route has one.', 'Leave room for the byproducts.'],
        ['What does not fit outside is held back, and it waits. Nothing is lost.', 'A route with a step that ore has no recipe for does not start.'], None),
    'moonfall_mill': ('ore', None, 'Milled ore for flotation, many batches for one use of the ball.',
        [CORE % 'EV', 'Put in the grinding ball NEI shows. A batch uses one point of it, however many recipes it does.', 'Set the circuit and give it crushed ore.', 'Send the milled ore to a [Foamglass Cell](foamglass_cell.md).'],
        ['It wants exactly one ball, of the right kind.'], None),
    'foamglass_cell': ('ore', None, 'Flotation: froth from milled ore, and rare metals from the froth.',
        [CORE % 'EV', 'Give it milled ore, the reagent and the fluid NEI lists.', 'Pipe the froth out.'],
        ['It keeps to the **first** milled ore it is given. Use one Cell for each ore.', '**Full**: the froth has nowhere to go.'], None),
    'arcane_farm': ('farms', None, 'Crops in two ways: on sticks inside it, or straight from seeds.',
        [CORE % 'MV', '**Crop sticks**: plant the 5x5 inside, one block above the floor under it. It waters and harvests them.',
         '**Seed bed**: put in a CropsNH seed bed, analyzed seeds of one kind and water. Each seed plants four places.', 'A crop that needs a block under it wants one of that block for every four plants.'],
        ['**Lacks**: seeds of two kinds, a bed of too low a tier, or no block for a crop that needs one.', 'Parts of an item are kept for the next round, so a rare crop gives nothing at first.'],
        'The **-** places are the field. In Seed bed mode they can stay empty.'),
    'arcane_greenhouse': ('farms', None, 'For crops that ask for a special block, tier or climate, and for plain flowers and vegetables.',
        [CORE % 'EV', '**Crop sticks**: plant the 3x3 inside. It also helps them grow.', '**Seed bed**: as in the [Farm](arcane_farm.md).',
         '**Garden**: plain seeds, carrots, potatoes, nether wart, cactus, sugar cane or flowers of one kind, and a bucket of water for each. The plants stay, and each gives six harvests a round.',
         '**Mixed garden**: start at IV. Put in two wheat seeds and two pumpkin seeds. Add four buckets of water and leave three output slots free.'],
        ['**Lacks** in Garden: two kinds at once, or renamed items.', 'No start in Seed bed: the bed or the core is below what the seed asks for.'],
        'The **-** places are the field. In Seed bed, Garden and Mixed garden they can stay empty.'),
    'verdant_arboretum': ('farms', None, 'Logs, leaves and fruit without end from one sapling.',
        [CORE % 'EV', 'Put in one plain sapling, bone meal and water. The sapling stays.', 'It needs no saw or axe.', '**With saplings** gives saplings too.'],
        ['A tree bred in Forestry does not count as a plain sapling.', '**Full**: leaves and fruit want slots of their own.'], EMPTY),
    'arcane_copier': ('mass', 'EV', 'Copies elements out of UU-Matter, and carves blocks.',
        [CORE % 'EV', '**Element replication**: put in a data orb with an elemental scan and pipe in UU-Matter. The orb stays.', '**Carving**: give it blocks and put the wanted variant in the first filter place, or set a circuit from 1 to 24.'],
        ['A blank orb does nothing. Scan the element first.', 'Take the orb out before you carve.'], None),
    'runic_pcb_factory': ('circuits', None, 'Circuit boards, at least two and a half times as fast as GregTech\'s factory for a third of the EU.',
        ['Fill the tray inside before you close the shell. See below.', 'Fit the [Voltage Core](voltage_cores.md) the recipe asks for, and set circuit 1.', 'Give it plastic, foils and both fluids from NEI.', '**Fine traces** makes twice the boards from the same parts, in four times the time.'],
        ['The shell is whole but it doesn\'t run: look at the tray.', 'Start on circuit 1. For 2 use Silver Nanites in rear annex II or III. For 3 fit Gold Nanites in III. See the Boards and imprints guide for the layers.', 'Some boards need a cleanroom.'],
        'The **-** places are the tray: three equal rows, side to side. Each row is glass, three **Basic Photolithographic Frameworks**, glass. The glass is ' + GLASS + '.'),
    'arcane_circuit_line': ('circuits', None, 'One kind of circuit, by the dozen, from the parts of a few.',
        ['Fill the tray inside before you close the shell. See below.', 'Put the parts in NEI\'s order in places one to six, and the circuit\'s imprint in place nine.', 'Pipe in the solder.', 'Name the barrels of its parts in **Items from**, and each part finds its own place.'],
        ['The first imprint sets this line for good. Build another line for another circuit.', 'The programmed circuit in the menu must be cleared.', 'It needs a cleanroom where the recipe does.'],
        'The **-** places are the tray: three equal rows, side to side. Each row is glass, Assembly Line Casing, Grate Machine Casing, Assembly Line Casing, glass. The glass is EV or better.'),
    'astral_research_station': ('research', None, 'Writes assembly line recipes to data sticks.',
        [CORE % 'UV', 'Put the item to research in place one and a blank data stick in place two.', 'Your team\'s wireless computation does the work. It uses all there is.'],
        ['Work fades when the computation stops for long.', 'Recipes a Scanner writes are not done here.'], None),
    'arcane_assembly_line': ('research', None, 'The assembly line\'s recipes, up to sixteen parts, in one block of space.',
        [CORE % 'IV', 'Put the written data stick in its own place, after the parts. It stays.', 'Put the parts in NEI\'s order, from the top left.', 'With a stick and the barrels of the parts named in **Items from**, it fills itself.', 'Without a stick it uses your team\'s wireless data bank.'],
        ['**Lacks**: a part in the wrong place, or too few of it.', 'A stick from an old version must be written again.', 'A UXV core admits up to 536,870,912 V. Check research and the exact input order as well as voltage. Higher voltages still require native hardware.'], None),
    'lumen_component_line': ('components', None, 'Motors, pumps, robot arms and the rest, 64 in one go.',
        ['Fill the inside before you close the roof. See below.', 'Fit the [Voltage Core](voltage_cores.md) the recipe asks for.', 'Give it the parts NEI lists. From IV on a circuit picks the kind: 1 motor, 2 piston, 3 pump, 4 robot arm, 5 conveyor, 6 emitter, 7 sensor, 8 field generator.', 'With more parts it makes several batches at once.'],
        ['**Better casings** are needed for a higher tier. Each tier above the recipe\'s halves the time.', 'It checks the inside every two seconds.', 'Set the program first. Count parts in the left and middle trays together (18 slots) and check all eight fluid inlets. Leave the right tray clear for output.'],
        'The **-** places are three layers of 5x5. Left and right column: UV or better glass, 30 in all, one kind. The rest: **component assembly line casings** of one tier, 43 in all. On the top one of the three, the two beside the middle of the back row are **iridium casings**.'),
    'astral_pattern_loom': ('components', None, 'Does your AE2 network\'s crafting patterns, up to 64 at a time.',
        [CORE % 'MV', 'Put a full-block **ME Interface** against the controller, facing it. It must be yours, as the Loom is.', 'Put crafting patterns in the interface. Processing patterns are not for it.', 'Order from a terminal as always.'],
        ['The network needs room for what comes out.', 'Finished items wait in the Loom until the network takes them.'], None),
    'astral_gas_siphon': ('orbit', None, 'Gas from Jupiter, Saturn, Uranus and Neptune.',
        ['Build it on a **space station** over the planet.', 'Fill the inside before you close the roof. See below.', CORE % 'EV', 'Put in 64 mining pipes for depth 1, 128 for 2, 192 for 3 and 256 for 4. They stay.', 'Set the circuit to the depth. NEI lists which gas is where.'],
        ['**Full**: the tank has no room for a whole stroke.', 'Stopped halfway: set the depth and the core back to what they were.'],
        'The **-** places are a core of 3x3. In the two lowest layers each row is **heating coil, rhodium-plated palladium anchor, heating coil**, with twelve equal coils in all. The three layers above are 27 **gas siphon casings**.'),
    'aether_elevator_relay': ('elevator', None, 'Fills the modules of your space elevator with EU.',
        [CORE % 'IV', 'Place its controller **24 blocks** straight out of the front of the elevator\'s controller, at the same height, facing it.', 'Elevator, modules and Relay must belong to the same player.', 'Bring EU to it.'],
        ['Nothing moves: count the 24 blocks again, and see that the elevator is switched on.', 'A module that is full needs nothing.'], None),
    'aether_fusion_ring': ('fusion', None, 'Fusion, from Mark I to Mark V, in one shell. With a Compact Fusion Computer in it, it does the work of that one as well.',
        ['Fill the inside before you close the roof. See below.', CORE % 'LuV' + ' Mark II needs ZPM, III UV, IV UHV and V UEV.', 'Put 1 to 16 **energy** [hatches](grand_hatches.md) in the floor.', 'Mark II and up want their fusion computer in place one. It stays.', 'Pipe in both fuels and pipe the plasma out.', 'It fills its EU store first, then lights.'],
        ['The store stops short: more energy hatches, or a better core.', 'If power or fuel runs out it goes cold, and must store the EU again.'],
        'The **-** places take **fusion casings** and **fusion coils** of the mark: a full 7x7 of casings, then a layer with one square ring of coils along the outside and one round the middle, then another 7x7 of casings. That is 98 casings and 32 coils. The rest of the coil layer stays empty.\n\n## Large scale\n\n'
        'Put a **Compact Fusion Computer** in place one instead of the plain one, of the same mark as the casings and coils inside. It stays.\n\n'
        '- It runs at least **96 fusions at once**. GregTech\'s own does 64. Both do more of those that light far below their mark: up to 480 in here.\n'
        '- Each takes the time and the EU of a single one, so it is at least twice as fast as GregTech\'s compact computer for 75% of the EU.\n'
        '- It draws that many times the power. All its energy hatches feed it, at the voltage of the core. With less than it needs, it runs fewer at once.\n'
        '- The menu shows how many are running.'),
    'stellar_fuel_chalice': ('starforge', None, 'Keeps the Forge of the Gods in fuel.',
        [CORE % 'UMV', 'Place its controller **9 blocks** in front of the Forge\'s, at the same height, facing the same way.', 'Pipe in the fuel chosen on the Forge.', 'It fills the Forge\'s input hatch, a whole burn at a time.'],
        ['It cannot light a cold Forge.', 'The wrong fuel, or a hatch with something else in it.'], None),
    'aether_harmony_feeder': ('harmony', None, 'Brings the Eye of Harmony its hydrogen and helium.',
        [CORE % 'UV', 'Place its controller **7 blocks** in front of the Eye\'s, at the same height, facing it.', 'Give the Eye two plain input hatches, one for each gas.', 'Pipe hydrogen and helium into the Feeder.'],
        ['It waits while the Eye runs, and stops when the Eye has enough.', 'ME hatches and hatches for several fluids don\'t work with it.'], None),
    'rime_condenser': ('thermal', None, 'Cools a working Runic PCB Factory: up to twice the speed.',
        [CORE % 'UV', 'Build it so that its controller and the factory\'s look at each other, at the same height, with **7 blocks** between them.', 'Pipe in distilled water or, better, Super Coolant. It uses 10 mB a second.'],
        ['It only runs while the factory works.', 'Another owner\'s factory, another height or another distance: nothing happens.'], None),
    'emberfall_exchanger': ('thermal', None, 'Turns the heat of coolant, lava or plasma into steam for the big turbines.',
        [CORE % 'UV', 'Pipe in the hot fluid and distilled water. NEI shows both under the extreme heat exchanger.', 'Give the steam and the cold fluid a hatch each.', 'Set no circuit for the most steam.'],
        ['**Full**: the steam or the cold fluid has nowhere to go. It takes nothing until both fit.', 'Too little distilled water: it waits for a whole load.'], None),
    'brimstone_boiler': ('geothermal', None, 'Turns lava, hot coolant or hot solar salt into steam. It needs no EU.',
        [CORE % 'EV', 'Pipe in the hot fluid, and water or distilled water.', 'Give the steam and the cooled fluid a hatch each.', 'Put a Lava Filter in if you want the metals in the lava.'],
        ['**Full**: the steam, the cooled fluid or the stones have nowhere to go. It takes nothing until all fit.', 'Too little water: a load of lava needs 100 mB.'], None),
    'zephyr_sanctum': ('air', None, 'Takes the pollution out of the chunks around it: 9 of them, and up to 49.',
        [CORE % 'LV', 'Put a turbine rotor and up to eight muffler hatches in its slots. Better ones clean more.', 'Put in a few Adsorption Filters: each doubles its work for five minutes.', 'Leave the two blocks in the middle of the tower empty.'],
        ['Less than 10,000 pollution in all its chunks: it rests, and costs nothing.', 'The used filter has nowhere to go.', 'Something stands in the shaft.'], None),
    'gale_turbine': ('turbines', None, 'EU from superheated steam, and ordinary steam for the next turbine.',
        [CORE % 'IV', 'Put a turbine rotor in, and spare ones beside it.', 'Pipe superheated steam in, and the ordinary steam out to a Tempest.', 'Put the cable at the **front** of the controller. The eight blocks around the cable stay empty.'],
        ['The steam or the EU has nowhere to go.', 'Something stands before its front.', 'It takes about half a minute to reach full speed.'], None),
    'sunspire_turbine': ('turbines', None, 'EU from supercritical steam, and superheated steam for a Gale.',
        [CORE % 'IV', 'Put a turbine rotor in, and spare ones beside it.', 'Pipe supercritical steam in, and the superheated steam out to a Gale.', 'Put the cable at the **front** of the controller. The eight blocks around the cable stay empty.'],
        ['The steam or the EU has nowhere to go.', 'Something stands before its front.', 'It takes about half a minute to reach full speed.'], None),
    'astral_turbine': ('turbines', None, 'EU from plasma, and the cooled fluid back.',
        [CORE % 'UV', 'Put a turbine rotor in, and spare ones beside it.', 'Pipe plasma in, and the cooled fluid out.', 'Put the cable at the **front** of the controller. The eight blocks around the cable stay empty.'],
        ['The cooled fluid or the EU has nowhere to go.', 'Something stands before its front.', 'It takes about half a minute to reach full speed.'], None),
    'cinderheart_engine': ('engines', None, 'EU from the diesel generator\'s fuels, by the ten thousand.',
        [CORE % 'EV', 'Pipe in a fuel of the diesel generator, and lubricant.', 'If you like, pipe in oxygen gas: three times the EU for twice the fuel.', 'Take the EU from the **front** of the controller.', 'Leave the block over its chimney empty. That is in the middle, in the second row from the back.'],
        ['No lubricant, or something on the chimney.', 'Nothing takes the EU.', 'It warms up for half a minute before it gives full power.'], None),
    'wyrmheart_engine': ('engines', None, 'The largest engine: five times the Cinderheart, for the best fuels.',
        [CORE % 'IV', 'Pipe in a fuel of the diesel generator, and lubricant.', 'If you like, pipe in **liquid** oxygen: three times the EU for twice the fuel.', 'Take the EU from the **front** of the controller.', 'Leave the block over its chimney empty. That is in the middle, in the second row from the back.'],
        ['No lubricant, or something on the chimney.', 'Oxygen gas doesn\'t help it: it has to be liquid.', 'It warms up for 25 seconds before it gives full power.'], None),
    'pitchfire_burner': ('engines', None, 'EU from creosote, biomass and other thick fuels.',
        [CORE % 'EV', 'Pipe in a fuel of the semifluid generator, and lubricant.', 'If you like, pipe in oxygen gas: three times the EU for twice the fuel.', 'Take the EU from the **front** of the controller.', 'Leave the block over its chimney empty. That is in the middle, in the second row from the back.'],
        ['No lubricant, or something on the chimney.', 'Nothing takes the EU.', 'It warms up for half a minute before it gives full power.'], None),
    'celestial_crucible': ('large_reactor', None, 'EU by the million from liquid naquadah fuels, twice as fast as GregTech\'s large reactor.',
        [CORE % 'UV', 'Pipe in a liquid naquadah fuel, and liquid air.', 'If you like, pipe in a coolant for more EU, and an exciter to burn more at once.', 'Take the EU from the **front** of the controller.', 'Take the spent fuel out of any side.'],
        ['Nothing takes the EU, or the cable is too thin.', 'The spent fuel has no room.', 'Liquid air or the exciter ran out.'], None),
    'astral_fractionator': ('refinery', None, 'Liquid naquadah fuels, Mk III to Mk VI, in half the time for half the EU.',
        [CORE % 'UHV', 'Put 64 field restriction coils in slot 8 and 8 of the same grade in slot 9.', 'Put the ingredients in the first seven slots and pipe in the fuels.', 'Take the finished fuel out of any side.'],
        ['The coils are missing, mixed, or of too low a grade.', 'It needs a better core for this fuel.', 'The finished fuel has no room.'], None),
    'bloom_chamber': ('bio', None, 'The living half of wetware boards. It helps the Runic PCB Factory beside it.',
        ['Stand before your Runic PCB Factory. This controller goes **eight blocks to the left** of the factory\'s, at the same height, facing the same way.', 'Try circuit 1 at the factory first. Later, match circuit 2 or 3 to the rear annex and nanites. Supply parts, power and magic at the factory. The chamber takes nothing.', 'The columns light up while a board is made.'],
        ['It stands on the wrong side, or faces another way.', 'It has another owner than the factory.', 'It is switched off by redstone, or not loaded.'], None),
    'gale_mill': ('wind', None, 'Dust from wind alone, twice as fast as GregTech\'s Windmill.',
        ['Place the Windmill\'s rotor block **seven blocks above the controller**, in the open spot, facing the same way.', 'Put a wind rotor in it and keep the space in front clear, nine blocks wide and high.', 'Put an ingredient of a dry LV macerator recipe in the first slot.', 'Take the dust out of any side.'],
        ['The rotor is missing, worn out, or something stands before it.', 'There is no wind, or more than 49.', 'The ingredient needs a better macerator, or a fluid.'], 'The rotor block isn\'t part of the frame, so the picture leaves its place empty: the middle of layer 8, at the front.'),
    'prismatic_assembler': ('precision', None, 'Precise parts one by one, or ordinary assembler recipes by the hundred.',
        ['Fit the floor, the glass and the roof by hand: see **Inside** below.', CORE % 'IV', 'Choose Precision or Assembler on the menu.', 'Put the parts in the first nine slots and pipe in the fluids.', 'Take the finished parts out of any side.'],
        ['A block of the floor, glass or roof is missing or differs from the others.', 'The roof\'s mark is too low for this recipe.', 'Something stands between the glass.', 'The floor or the core is too weak.'], 'You place these yourself. Row 1 is the front row. Floor and glass fill the middle seven places of their rows, the roof all nine.\n\n| Where | What | How many |\n| --- | --- | --- |\n| Layer 1, rows 2 to 4 | GregTech machine casings of one tier, IV or better | 21 |\n| Layers 2 to 4, rows 2 and 4 | Glass of one kind, EV or better | 42 |\n| Layer 5, everything around the three spindles | Electronic Unit Casings of one kind | 42 |\n\nEverything else between the pillars stays empty.'),
    'earthfire_retort': ('charcoal', None, 'One brittle charcoal per log, without fire, fuel or EU.',
        ['It takes no voltage core and no power. Set no circuit.', 'Put in logs of any wood, mixed as you like, up to nine stacks. It starts with all that is in it.', 'Take the brittle charcoal out of any side.'],
        ['Something in it isn\'t a log: planks, for example.', 'There isn\'t room for one charcoal per log.', 'A circuit is set, or redstone holds it.'], None),
    'prism_inverter': ('transform', None, 'One thing into another, two and a half times as fast as GregTech\'s Molecular Transformer.',
        ['Put up the six columns of glass by hand: see **Inside** below.', CORE % 'LuV', 'Set no circuit and put in what you want turned.', 'Take the result out of any side.'],
        ['A block of glass is missing.', 'Something stands above the right hatch at the back.', 'The core is too weak for this recipe.', 'The result has no room.'], 'Thirty blocks of glass, in six columns through layers 3 to 7. The layers show their places as **O**. Any glass GregTech knows will do, mixed too.'),
    'tideglass_fishery': ('fishing', None, 'Fish, junk and treasure, without rod or bait.',
        ['Pour the water by hand: see **Inside** below.', CORE % 'LV', 'Set the circuit: 14 for fish, 15 for junk, 16 for treasure.', 'Take the catch out of any side.'],
        ['A block of the ring isn\'t still water.', 'Something stands above the middle hatch at the back.', 'Something lies in the input slots.', 'The catch has no room.'], 'Forty blocks of still water in layer 2. The layer shows their places as **O**.'),
    'solstice_digester': ('digester', None, 'Ore and acid into the rare earths\' first solution.',
        ['Place the coils by hand: see **Inside** below.', CORE % 'IV', 'Set no circuit. Put in the ore and pipe in the acid.', 'Take the dust and the solution out of any side.'],
        ['A coil is missing or of another kind.', 'The coils aren\'t hot enough for this recipe.', 'Something stands inside, or above the right hatch at the back.', 'The dust or the solution has no room.'], 'Sixteen heating coils of one kind in layer 2. The layer shows their places as **O**. The rest of the middle stays empty.'),
    'alembic_court': ('chemical', None, 'Chemical Plant recipes, more than twice as fast for a third of the EU.',
        ['Place the upper layers by hand: the [Alembic Court](chemical.md) page draws them.', CORE % 'MV', 'Set the circuit the recipe asks for.', 'Put ingredients in the first eight slots, and a catalyst, if the recipe needs one, in the ninth.', 'Take the products out of any side.'],
        ['The catalyst is missing or used up.', 'The circuit is another one.', 'The metal casings are of too low a grade for this recipe.', 'The machine casings are worse than the voltage core.', 'Something stands in one of the empty places.', 'A product has no room.'], 'The projector shows only the lowest layer\'s rim. All else you place by hand: 71 metal casings, 57 machine casings, 27 heating coils and 18 pipe casings, each kind all alike. The [Alembic Court](chemical.md) page draws every layer.'),
    'grout_spire': ('backfill', None, 'It fills the holes below it with concrete, 16 blocks each way at MV and 64 from EV on.',
        [CORE % 'MV', 'Set the circuit to the reach you want, before it gets concrete. 0 is as far as it can.', 'Pipe in molten concrete, 144 mB a block.', 'It fills from the floor up, and stops under its own foot.'],
        ['It has no molten concrete.', 'The core is below MV.', 'All in reach is filled. Turn the circuit to have it look again.', 'The land is not your team\'s, or not loaded.'], None),
    'mantle_well': ('thermal_well', None, 'Superheated steam from distilled water, with the heat of the bedrock.',
        [CORE % 'HV', 'Put in a mining pipe for each block of its height. They stay.', 'Pipe in distilled water, or IC2 coolant on the other setting.', 'Lead the steam away with wide pipes.'],
        ['Too few mining pipes: its screen counts them.', 'There is no bedrock below it.', 'It has no distilled water.', 'The steam has nowhere to go.'], None),
}
OC = '| x2, x3, x4 | Not possible | That many times the speed, for no more EU, steam or fuel |\n'
MORE = {'astral_research_station': 'Each unit of computation counts that many times', 'aether_elevator_relay': 'Sends that many times as much. The extra EU is made of magic: one charge for every 32 EU',
        'stellar_fuel_chalice': 'Brings that many burns at a time', 'aether_harmony_feeder': 'Sends that many times as much',
        'rime_condenser': 'That many times the help', 'emberfall_exchanger': 'That many times the speed, and 10% more steam for each level',
        **{i: 'That many times the EU, from the same fuel' for i in ('gale_turbine', 'sunspire_turbine', 'astral_turbine', 'cinderheart_engine', 'wyrmheart_engine', 'pitchfire_burner', 'celestial_crucible')},
        'bloom_chamber': 'As the factory runs, which pays for it', 'gale_mill': 'That many times the speed, in the same wind',
        'zephyr_sanctum': 'Cleans that many times as much, for no more EU',
        'brimstone_boiler': 'That many times the steam, with as much more water, from the same hot fluid'}


def gid(n):
    return 'valiertweaks:grand_machine%s:%d' % ('' if n < 16 else '_%d' % (n // 16 + 1), n % 16)


BY_HAND = {'prismatic_assembler', 'prism_inverter', 'tideglass_fishery', 'solstice_digester'}


def page(n, i, lay, kind):
    lesson, first, why, steps, wrong, inside = PAGES[i]
    title, each, time, power = kind
    c = gid(n)
    s = g.head(title, [c], 'grand.md', c, 42 + n) + g.scene(c).replace(' tier="3"', '') + why
    s += '\n\nDrag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.\n\n## Running it\n\n'
    s += ''.join('%d. %s\n' % (a + 1, x) for a, x in enumerate(steps))
    s += '\nThe whole story, step by step: [%s](%s.md).\n\n' % (LESSON[lesson], lesson)
    if first:
        k = CORES.index(first)
        s += '| Core | ' + ' | '.join(CORES[k:]) + ' |\n| --- |' + ' --- |' * (8 - k) + '\n| At once |' + ''.join(' %d |' % (each * (a + 2)) for a in range(k, 8))
        s += '\n\nOne recipe takes %d%% of the time and %d%% of the EU a tick that NEI shows.\n\n' % (round(time * 100), round(power * 100))
    s += '## When it stops\n\n' + ''.join('- %s\n' % x for x in wrong) + '\n'
    used = [k for k in 'BFGKH' if any(k in r for h in lay for r in h)]
    s += '## Blocks\n\n| Block | How many | What may replace it |\n| --- | --- | --- |\n'
    for k in used:
        s += '| %s | %d | %s |\n' % (g.gpart(NAMES[k][1]), sum(r.count(k) for h in lay for r in h), 'Any [hatch](grand_hatches.md)' if k == 'H' else 'Nothing')
    s += '\nAnd one controller. It is %d wide, %d deep and %d high.\n\n' % (len(lay[0][0]), len(lay[0]), len(lay))
    if inside:
        s += '## Inside\n\n%s\n\n' % inside
    s += '## Layers\n\nSeen from above, bottom layer first, back row on top. **C** controller, ' + ', '.join('**%s** %s' % (NAMES[k][0], NAMES[k][2]) for k in used) + (', **O** you place this by hand' if i in BY_HAND else '') + '.\n\n'
    step = 2 if len(lay[0][0]) > 7 else 3
    shown = max(h for h in range(len(lay)) if any(q not in '.-' for r in lay[h] for q in r)) + 1 if i == 'alembic_court' else len(lay)
    for h in range(0, shown, step):
        some = lay[h:min(h + step, shown)]
        s += '| |' + ''.join(' Layer %d |' % (h + a + 1) for a in range(len(some))) + '\n| --- |' + ' --- |' * len(some) + '\n'
        for d in range(len(lay[0]) - 1, -1, -1):
            s += '| %s |' % {len(lay[0]) - 1: 'Back', 0: 'Front'}.get(d, '')
            s += ''.join(' %s |' % ' '.join({'C': 'C', '.': '-', '-': 'O' if i in BY_HAND else '-'}.get(q) or NAMES[q][0] for q in reversed(y[d])) for y in some) + '\n'
        s += '\n'
    s += g.BUILD.replace(' One projector in the stack shows it 3 long, five show it 7 long.', '').replace('You can make it longer later: **Make it longer** in its menu takes the blocks for one more row from your inventory and moves its back along.\n\n', '')
    s += g.OC % OC.replace('That many times the speed, for no more EU, steam or fuel', MORE.get(i, 'That many times the speed, for no more EU, steam or fuel')) + g.TAGS + '## Recipe\n\n<RecipesFor id="%s" />\n' % c
    g.write(i + '.md', s)


src = open(os.path.join(g.JAVA, 'GrandKind.java'), encoding='utf-8').read()
kinds = [(i, (t, int(e), float(m), float(p))) for i, t, e, m, p in re.findall(r'^    [A-Z_]+\("([a-z_]+)", "([^"]+)", 0x[0-9A-F]+, \d+, \w+, (\d+), ([\d.]+), ([\d.]+)', src, re.M)]
lay = {}
for i, l in re.findall(r'"([a-z_]+)"\.equals\(id\)\) return\s+"([^"]+)"', open(os.path.join(g.JAVA, 'GrandKilns.java'), encoding='utf-8').read()):
    lay[i] = [r.split('/') for r in l.split('|')]
LESSON = {l: re.search(r'title: "([^"]+)"', open(os.path.join(g.OUT, l + '.md'), encoding='utf-8').read()).group(1) for l in {p[0] for p in PAGES.values()}}
late = [i for i, _ in kinds][[i for i, _ in kinds].index('tempest_steam_turbine'):]
# These dedicated pages teach nonstandard energy and service ports.
CURATED = ['auric_observatory', 'manaspring_grove', 'arcane_librarium', 'crimson_chalice', 'runic_step_tower', 'aether_oxide_cell', 'heliostat_spire', 'aether_sparge_tower', 'prismatic_salt_works', 'aether_fuel_refinery', 'aether_salt_reactor', 'aether_thorium_reactor', 'aether_gas_reactor', 'aether_cascade', 'tempest_choir', 'gale_choir', 'sunspire_choir', 'starfire_choir', 'astral_choir', 'aether_lapotronic_bank', 'aether_switchyard', 'trifold_engine', 'comet_drive', 'aether_caustic_engine', 'aether_ember_hearth', 'aether_ray_vault', 'aether_implosion_press', 'aether_containment_press', 'bloom_basin', 'lumen_cistern', 'quench_foundry', 'parcel_loom', 'aether_alloy_spire', 'astral_vein_loom', 'aether_eternal_well', 'aether_retort', 'aether_matter_array', 'aether_orrery', 'astral_nanoforge', 'aether_cracking_cathedral', 'skyfire_foundry', 'astral_procession', 'astral_prism', 'aurora_atelier', 'aether_wyrm_spire', 'sable_scriptorium', 'astral_mnemonic_engine', 'runic_metalworks', 'astral_separatorium', 'cinder_manufactory', 'duskbell_arena', 'waning_vault', 'astral_worldheart', 'thaumic_essentia_smeltery', 'celestial_collider', 'runelight_chipworks', 'stillpoint_forge', 'starward_dock', 'daystar_array', 'eclipse_matrix', 'empyrean_crown', 'leyheart', 'starwell', 'ember_maelstrom', 'ascendant_pillar', 'starfall_altar', 'everbloom_conservatory', 'moonshade_distillery']
assert late == list(PAGES) + CURATED, 'PAGES and GrandKind differ'
for i in CURATED:
    path = os.path.join(g.OUT, i + '.md')
    with open(path, encoding='utf-8') as page_file:
        text = page_file.read()
    assert '  - ' + gid([x for x, _ in kinds].index(i)) + '\n' in text, path
for n, (i, k) in enumerate(kinds):
    if i in PAGES:
        page(n, i, lay[i], k)
        p = os.path.join(g.OUT, PAGES[i][0] + '.md')
        s = open(p, encoding='utf-8').read()
        top, body = s[:s.index('navigation:')], s[s.index('navigation:'):]
        top = top.replace('  - %s\n' % gid(n), '')
        if top.strip() == '---\nitem_ids:':
            top = '---\n'
        nav, text = body.split('\n---\n', 1)
        if '](%s.md)' % i not in text:  # the first time the lesson names it, it links to the page
            text = re.sub(r'(?<!\[)(\*\*)?(?:(?:Arcane|Aether|Astral) )?%s(\*\*)?' % re.escape(re.sub(r'^(Arcane|Aether|Astral) ', '', k[0])), lambda m: '[%s](%s.md)' % (k[0], i), text, count=1)
        open(p, 'w', encoding='utf-8', newline='\n').write(top + nav + '\n---\n' + text)
print(len(PAGES), 'pages')
