"""2.28.0: a hold-G page of its own for every single block machine.

    python -X utf8 -I tools/guide_singles.py <folder of logs/recipes from "selftest recipedump">

What it is, how to use it and what stops it come from its quest lesson (quests/machines.json), so both always say the same.
The recipes in the tables are looked up in the dump: one that doesn't exist stops this script. The lesson pages (power.md,
farms.md and so on) stay, but the machines open their own page. Pages in OWN were written by hand and are left alone.
"""
import json, os, re, sys

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(HERE, 'src/main/resources/assets/valiertweaks/guidenh/_en_us')
DUMP = sys.argv[1]
OWN = {'skywell': 'arcane_skywell', 'foresters_bench': 'foresters_bench', 'splice_bench': 'splice_bench', 'soul_vessel': 'soul_vessel', 'veil_painter': 'veil_painter', 'lectern': 'arcane_lectern',
       'nightward': 'nightward', 'aegis_locker': 'locker', 'dewglass_lab': 'bio', 'echo_sounder': 'survey', 'lumen_bridge': 'transfer', 'caldera': 'geothermal'}
HOLDS = '262,144 EU with an LV core, 1 million at MV, 4.2 million at HV, four times that for each core above. It burns nothing once it is full.'
AMPS = '| | x1 | x2 | x3 | x4 |\n| --- | --- | --- | --- | --- |\n| Amps out | 4 | 8 | 12 | 16 |\n\nThe fuel lasts just as long at x4: the magic pays for the rest. Use wire that carries the amps.'
CELLS = [('Fluids by pipe', 'Fluids go in and out by pipe, tag or barrel. The one to begin with.'), ('Fluids in cells', 'For recipes with three fluids or more: the extra ones come in cells. Put empty cells in as NEI shows.')]
CLEAN = '**Needs a cleanroom**: the finer chips do. Build an [Arcane Cleanroom](arcane_cleanroom.md) near it: it needs no walls. GregTech\'s own works too.'
REACTOR = 'Put a battery buffer or wire of its voltage at the **front**. The wire has to carry 4 A.'
# id: r = recipes (what goes in > what comes out), m = buttons, x = more, s = what stops it, l = where to go on, f = facts
X = {
'bender': dict(r=['Iron Ingot > Iron Plate', 'Steel Ingot > Double Steel Plate', 'Steel Ingot > Dense Steel Plate', 'Tin Plate > Tin Foil', 'Tin Ingot > Tin Foil', 'Tin Plate > Empty Cell'],
    s=['**Nothing to do** with ingots inside: the circuit number is missing or belongs to another product.'], l=['wiremill', 'extruder', 'assembler']),
'extruder': dict(r=['Tin Ingot + Extruder Shape (Rod) > Tin Rod', 'Tin Ingot + Extruder Shape (Bolt) > Tin Bolt', 'Tin Ingot + Extruder Shape (Ring) > Tin Ring', 'Tin Ingot + Extruder Shape (Wire) > 1x Tin Wire', 'Glass Dust + Extruder Shape (Plate) > Glass Pane', 'Polyethylene Bar + Extruder Shape (Rod) > Polyethylene Rod'],
    x='## Rod by extruder or by lathe?\n\nThe extruder makes **two** rods from an ingot, the [lathe](arcane_lathe.md) one and some dust. The lathe does it at LV and needs no shape.',
    s=['**Voltage too high**: most metals ask for MV. Fit a [Voltage Core](voltage_cores.md).', '**Nothing to do**: no extruder shape in it, or two of them.'], l=['material_press', 'lathe', 'press']),
'lathe': dict(r=['Iron Ingot > Iron Rod', 'Steel Ingot > Steel Rod', 'Iron Bolt > Iron Screw', 'Glass Pane > Glass Lens', 'Diamond Plate > Diamond Lens', 'Oak Wood Planks > Stick'],
    s=['**Output full**: nearly always the small piles of dust. Give them a barrel of their own.'], l=['polarizer', 'cutter', 'laser_engraver']),
'wiremill': dict(r=['Copper Ingot > 1x Copper Wire', 'Copper Ingot > Fine Copper Wire', 'Gold Ingot > Fine Gold Wire', 'Red Alloy Rod > 1x Red Alloy Wire', 'Gold Rod > 4x Gold Wire'],
    s=['**Wrong thickness**: circuit 1 is single wire, 2 and 4 are double and fourfold, 3 is fine wire.'], l=['plating_machine', 'assembler', 'circuit_assembler']),
'cutter': dict(r=['Iron Rod + Water > Iron Bolt', 'Iron Rod + Lubricant > Iron Bolt', 'Oak Wood + Lubricant > Oak Wood Planks', 'Glass + Water > Glass Pane', 'Monocrystalline Silicon Boule + Lubricant > Wafer'],
    s=['**Nothing to do** with logs inside: it has no fluid. Every recipe needs a little.'], l=['brewer', 'lathe', 'laser_engraver']),
'press': dict(r=['Iron Plate + Mold (Coinage) > Industrial Credit', 'Glass Dust + Mold (Ball) > Glass Tube', 'Empty Shape Plate + Mold (Plate) > Mold (Plate)', 'Empty Shape Plate + Extruder Shape (Rod) > Extruder Shape (Rod)'],
    x='## Copy your molds here\n\nOne mold or extruder shape and an **empty shape plate** give a second one. The first is not used up. It takes HV, and it is how you give every machine a mold of its own.',
    s=['**Voltage too high**: copying a mold takes an HV core.', '**Nothing to do**: the mold is missing.'], l=['extruder', 'fluid_cooler', 'circuit_assembler']),
'thermal_centrifuge': dict(r=['Crushed Iron Ore > Centrifuged Iron Ore', 'Purified Iron Ore > Centrifuged Iron Ore', 'Purified Copper Ore > Centrifuged Copper Ore', 'Purified Uranium 238 Ore > Centrifuged Uranium 238 Ore'],
    s=['**Voltage too high**: it asks for 48 EU a tick, so it needs an **MV** core from the start.', '**Output full**: the byproduct or the stone dust has no barrel.'], l=['ore_washer', 'grinder', 'ore']),
'electromagnetic_separator': dict(r=['Purified Pile of Magnetite Dust > Magnetite Dust', 'Purified Pile of Monazite Dust > Monazite Dust', 'Purified Bauxite Ore > Bauxite Dust', 'Sluice Sand Dust > Iron Dust'],
    x='## What magic does here\n\nThe chances grow with the overclock: one and a half times at x2, twice at x3, three times at x4. The dust itself is certain at any speed.',
    s=['**Nothing to do** with dust inside: it wants the **purified** pile. Wash or centrifuge first.'], l=['centrifuge', 'ore', 'magic']),
'polarizer': dict(r=['Iron Rod > Magnetic Iron Rod', 'Steel Rod > Magnetic Steel Rod', 'Neodymium Rod > Magnetic Neodymium Rod', 'Samarium Rod > Magnetic Samarium Rod'],
    s=['**Voltage too high**: neodymium and samarium ask for a better core.'], l=['lathe', 'assembler']),
'chemical_reactor': dict(r=['Oxygen Cell + Ethylene > Molten Polyethylene', 'Compressed Air Cell + Ethylene > Molten Polyethylene', 'Raw Rubber Dust + Tiny Pile of Sulfur Dust > Molten Rubber', 'Chlorine Cell + Hydrogen > Hydrochloric Acid', 'Sulfur Dust + Oxygen > Sulfur Dioxide', 'Polytetrafluoroethylene Sheet + Copper Foil + Sulfuric Acid > Plastic Circuit Board', 'Nitrogen Cell + Hydrogen > Ammonia Cell'],
    s=['**Output full**: most often the empty cells, or a byproduct with no barrel.', '**Nothing to do**: the fluid that belongs in cells came by pipe. NEI shows which is which.'], l=['electrolyzer', 'distillery', 'oil']),
'arc_furnace': dict(r=['Copper Dust + Oxygen > Annealed Copper Ingot', 'Sand > Glass', 'Steel Plate > Steel Ingot', 'Bucket > Iron Ingot'],
    s=['**Voltage too high**: glass from sand asks for an MV core.', '**Output full**: the ash and the slag need a place too.'], l=['electrolyzer', 'recycler', 'wiremill']),
'recycler': dict(x='## What it eats\n\nNearly everything: cobblestone, dirt, sand, saplings, seeds. About one item in eight becomes scrap. Nine scrap make a scrap box in the [Packaging Unit](arcane_packaging_unit.md).',
    s=['**It runs and nothing comes out**: that is luck, one in eight. A few very cheap things never give any.'], l=['amplifabricator', 'mass_fabricator', 'packaging_unit']),
'assembler': dict(r=['Steel Plate > LV Machine Casing', '1x Tin Cable + LV Machine Casing + Molten Polyethylene > LV Machine Hull', 'Magnetic Iron Rod + Iron Rod + 1x Copper Wire + 1x Tin Cable > Electric Motor (LV)', 'Electric Motor (LV) + Silicone Rubber Ring + Tin Rotor > Electric Pump (LV)', 'Electric Motor (LV) + Silicone Rubber Sheet > Conveyor Module (LV)', 'Coal Dust + Fine Copper Wire + 1x Copper Wire + Glue > Resistor'],
    s=['**Needs more for a batch**, or nothing at all: compare every part with NEI, the fluid too.', '**It makes something else**: set the circuit number. Many recipes share their parts.'], l=['circuit_assembler', 'wiremill', 'polarizer']),
'circuit_assembler': dict(r=['Circuit Board + Resistor + 1x Red Alloy Wire + Vacuum Tube + Molten Soldering Alloy > Electronic Circuit', 'Circuit Board + Logic IC + Resistor + Diode + Molten Soldering Alloy > Integrated Logic Circuit', 'Good Circuit Board + Electronic Circuit + Diode + Molten Soldering Alloy > Good Electronic Circuit', 'Better Circuit Board + Central Processing Unit + Resistor + Capacitor + Transistor + Molten Soldering Alloy > Microprocessor'],
    x='## Keep it fed\n\nSoldering alloy is nine tin and one antimony, mixed and melted: [Mixer](arcane_blender.md), then [Extractor](arcane_extractor.md) on fluid extraction. A circuit takes 72 mB. For stocks by number, put a [Stock Regulator](arcane_stock_regulator.md) behind it.',
    s=[CLEAN, '**Nothing to do** with all parts inside: it has tin where the recipe wants soldering alloy, or too little of it.'], l=['laser_engraver', 'cutter', 'chemical_reactor']),
'laser_engraver': dict(r=['Wafer + Emerald Lens > ULPIC Wafer', 'Wafer + Topaz Lens > Simple SoC Wafer', 'Wafer + Ruby Lens > Logic IC (Wafer)', 'Wafer + Green Sapphire Lens > Random Access Memory Chip (Wafer)', 'Wafer + Diamond Lens > Central Processing Unit (Wafer)', 'Flawed Ruby + Red Garnet Lens > Ruby'],
    x='## The lens decides\n\nThe [Lathe](arcane_lathe.md) turns gem plates into lenses. The lens stays in the machine: give every chip an engraver of its own, or change the lens by hand. Cut the finished wafer in the [Cutting Machine](arcane_cutter.md).',
    s=[CLEAN, '**Voltage too high**: most chips ask for an MV core.'], l=['cutter', 'lathe', 'circuit_assembler']),
'canner': dict(r=['Empty Cell + Water > Water Cell', 'Water Cell > Water', 'Lithium Dust + Small Battery Hull > Small Lithium Battery', 'Small Battery Hull + Molten Redstone > RE-Battery', 'Fuel Rod (Empty) + Thorium Dust > Fuel Rod (Thorium)'],
    s=['**It fills what it should empty**: full and empty cells are in it together. Only one kind at a time.', '**Output full**: when it empties cells, the tank may be the thing that is full.'], l=['chemical_reactor', 'charger', 'packaging_unit']),
'packaging_unit': dict(r=['Tiny Pile of Salt + Schematic (Dusts) > Salt', 'Small Pile of Salt + Schematic (Dusts) > Salt', 'Iron Dust + Schematic (Small Dusts) > Small Pile of Iron Dust', 'Scrap + Schematic (3x3) > Scrap Box'],
    m=[('Pack', 'The packager\'s recipes in NEI. They want a schematic, which stays in the machine.'), ('2x2 crafting', 'Four of a thing into what they make on the crafting grid. No schematic.'), ('3x3 crafting', 'Nine of a thing: ingots to blocks, nuggets to ingots. No schematic.')],
    s=['**Nothing to do**: Pack wants its schematic, 2x2 four of a kind and 3x3 nine.'], l=['unpackager', 'compressor', 'centrifuge']),
'autoclave': dict(r=['Certus Quartz Seed + Distilled Water > Pure Certus Quartz Crystal', 'Quartzite Dust + Water > Quartzite', 'Carbon Dust + Molten Polyethylene > Raw Carbon Fibre', 'Petri Dish + Ethanol > Sterilized Petri Dish'],
    x='## Water or distilled water?\n\nThe chance to get anything is far better with [distilled water](arcane_distillery.md), and it is done sooner. NEI shows both.',
    s=['**It runs and gives nothing**: the chance failed. Use distilled water, or overclock: magic makes chances grow.'], l=['distillery', 'compressor', 'laser_engraver']),
'unpackager': dict(r=['1x Tin Cable > 1x Tin Wire', '4x Tin Cable > 4x Tin Wire', 'Bundled Cable > Red Alloy Wire'],
    s=['**Nothing to do** with a storage block inside: blocks go back to ingots on the crafting grid or in the [Worktable](arcane_worktable.md).'], l=['packaging_unit', 'plating_machine']),
'electric_furnace': dict(x='## What it is for\n\nOre dusts to ingots, sand to glass, clay to brick, logs to charcoal, and food. It smelts several at a time from LV on. Metals that need a blast furnace don\'t smelt here: for those there is the [Infernal Furnace](infernal_furnace.md).',
    s=['**Nothing to do**: nothing in it smelts, or the filter keeps it out.'], l=['grinder', 'alloy_smelter', 'ray_oven']),
'grinder': dict(r=['Iron Ore > Crushed Iron Ore', 'Raw Copper Ore > Crushed Copper Ore', 'Crushed Copper Ore > Impure Pile of Copper Dust', 'Cobblestone > Stone Dust', 'Glowstone > Glowstone Dust', 'Wheat > Flour'],
    s=['**Output full**: ores leave stone dust and a byproduct. Give both a barrel, or let a barrel void the stone dust.'], l=['ore_washer', 'thermal_centrifuge', 'ore']),
'compressor': dict(r=['Tin Ingot > Block of Tin', 'Raw Carbon Mesh > Carbon Plate', 'Snow > Ice', 'Coal Ball > Compressed Coal Ball', 'Clay Dust > Clay Plate'],
    s=['**It fills cells with air** when you want something else: keep empty cells out of it.'], l=['packaging_unit', 'void_compressor', 'grinder']),
'extractor': dict(r=['Sticky Resin > Raw Rubber Dust', 'Slimeball > Raw Rubber Dust', '1: Glass > Molten Glass', '1: Rubber Rod > Molten Rubber', '1: Seeds > Seed Oil', '1: Iron Rod > Molten Iron'],
    m=[('Extract', 'Items to items: resin to rubber dust, flowers to dye.'), ('Fluid extraction', 'Items to fluids: glass, metals, plastics, seeds.')],
    s=['**Nothing to do** with the right item inside: it is in the other mode.'], l=['fluid_cooler', 'plating_machine', 'chemical_reactor']),
'blender': dict(r=['Copper Dust + Tin Dust > Bronze Dust', 'Copper Dust + Redstone > Red Alloy Dust', 'Iron Dust + Nickel Dust > Invar Dust', 'Gold Dust + Silver Dust > Electrum Dust', 'Tin Dust + Antimony Dust > Soldering Alloy Dust', 'Iron Dust + Nickel Dust + Manganese Dust + Chrome Dust > Stainless Steel Dust', 'Iron Dust + Aluminium Dust + Chrome Dust > Kanthal Dust'],
    m=CELLS, s=['**It makes another alloy**: the circuit number tells mixtures of the same dusts apart.', '**Voltage too high**: stainless steel and kanthal ask for MV.'], l=['alloy_smelter', 'extractor', 'electrolyzer']),
'alloy_smelter': dict(w=('The **Arcane Alloy Smelter** keeps room for both. One', 'It keeps room for both metals: one'), r=['Copper Ingot + Tin Dust > Bronze Ingot', 'Copper Ingot + Redstone > Red Alloy Ingot', 'Raw Rubber Dust + Sulfur Dust > Rubber Bar', 'Tin Ingot + Antimony Dust > Soldering Alloy Ingot', 'Lead Ingot + Antimony Dust > Battery Alloy Ingot', 'Rubber Bar + Mold (Plate) > Rubber Sheet'],
    s=['**Nothing to do** with both metals inside: too little of one. Bronze takes three copper for each tin.'], l=['blender', 'extractor', 'wiremill']),
'chemical_bath': dict(r=['Wood Pulp + Water > Paper', 'Oak Wood + Creosote Oil > Creosote Wood Block', 'Crushed Gold Ore + Mercury > Purified Gold Ore', 'Crushed Copper Ore + Sodium Persulfate > Purified Copper Ore', 'Crushed Lead Ore + Mercury > Purified Lead Ore', 'Red Wool + Chlorine > Wool'],
    x='## Which bath for which ore\n\n| Fluid | Good for | You get besides |\n| --- | --- | --- |\n| Mercury | Gold, silver, lead | Gold or silver dust, 70 to 99 times in 100 |\n| Sodium persulfate | Copper, tin, zinc, iron | Copper, zinc or nickel dust, 70 times in 100 |',
    s=['**Nothing to do** with ore inside: the wrong fluid is in the tank. Shift-click the tank to empty it.'], l=['ore_washer', 'electrolyzer', 'ore']),
'distillery': dict(r=['Water > Distilled Water', 'Oil > Lubricant', 'Creosote Oil > Lubricant', 'Biomass > Biogas', 'Salt Water > Salt', 'Heavy Fuel > Toluene'],
    s=['**Nothing to do** with oil inside: no number is set, and oil has several products. NEI shows the number of each.'], l=['fermenter', 'brewer', 'prismatic_fractionator']),
'electrolyzer': dict(w=('The **Arcane Electrolyzer** pulls them apart. Set', 'Set'), r=['Water > Oxygen', 'Salt > Chlorine', 'Rock Salt > Chlorine', 'Clay Dust > Sodium Dust', 'Bauxite Dust > Aluminium Dust', 'Ruby Dust > Chrome Dust'],
    m=CELLS, s=['**Needs the cell setting**: the recipe gives more fluids than there are tanks.', '**Voltage too high**: bauxite, ruby and clay ask for an MV core.', '**Output full**: hydrogen or oxygen has nowhere to go. One full tank stops both.'], l=['chemical_reactor', 'skywell', 'centrifuge']),
'centrifuge': dict(r=['Sticky Resin > Raw Rubber Dust', 'Purified Pile of Redstone Dust > Redstone', 'Soul Sand > Oil', 'Air > Nitrogen', 'Glowstone Dust > Gold Dust', 'Uraninite Dust > Uranium 238 Dust'],
    m=CELLS, s=['**Needs the cell setting**: the recipe gives more fluids than there are tanks.', '**Output full**: up to six different things come out. A Barrel Controller sorts them all by one name.'], l=['electromagnetic_separator', 'electrolyzer', 'ore']),
'fluid_heater': dict(r=['Water > Steam', 'Water > Hotspring Water', 'Seed Oil > Hot Frying Oil', 'Sodium Dust > Liquid Sodium', 'Acetone > Ethenone'],
    x='## Not for a steam engine\n\nSteam from here costs EU. For power use a [boiler](arcane_boiler.md).', s=['**Nothing to do** with water inside: set 1 for steam or 20 for hot spring water.'], l=['distillery', 'chemical_reactor']),
'fluid_cooler': dict(r=['Molten Tin + Mold (Plate) > Tin Plate', 'Molten Polyethylene + Mold (Ingot) > Polyethylene Bar', 'Molten Rubber + Mold (Rod) > Rubber Rod', 'Water + Mold (Ball) > Snowball', 'Molten Iron + Mold (Nuggets) > Iron Nugget'],
    s=['**Nothing to do** with a full tank: the mold is missing, or there is less than one casting in it.', '**It casts the old shape**: take the old mold out first.'], l=['extractor', 'press', 'chemical_reactor']),
'sledgehammer': dict(w=('It makes plates, long rods and gravel, and crushes ore without a macerator.', 'It also makes long rods, and crushes ore without a macerator.'), r=['Iron Ore > Crushed Iron Ore', 'Cobblestone > Gravel', 'Gravel > Sand', 'Iron Ingot > Iron Plate', 'Glass > Glass Dust'],
    x='## Hammer or the real machine?\n\n| | Hammer | Better |\n| --- | --- | --- |\n| Ore | 1 crushed ore | [Macerator](arcane_grinder.md): 2, and byproducts |\n| Plates | 2 from 3 ingots | [Bending Machine](arcane_bender.md): 3 from 3 |\n| Gravel and sand | 1 from 1 | Nothing is simpler |',
    s=['**The stone goes on to sand** when you want gravel: use one hammer for each step and name its barrels.'], l=['grinder', 'bender', 'rock_breaker']),
'printer': dict(r=['Paper + Squid Ink > Printed Pages', 'Empty Map + Squid Ink > Map', 'Book + Squid Ink > Book', 'Paperboard + Squid Ink > Punch Card'],
    s=['**Nothing to do**: the data stick, the paper or the ink is missing.'], l=['analyzer', 'extractor', 'assembler']),
'fermenter': dict(r=['Biomass > Fermented Biomass', 'Honey > Short Mead', 'Mash > Wash', 'Wine > Vinegar'],
    s=['**Output full**: the tank below is full. It never stops for want of items: it takes none.'], l=['brewer', 'distillery']),
'brewer': dict(r=['Talc + Seed Oil > Lubricant', 'Redstone + Oil > Lubricant', 'Talc + Heavy Oil > Lubricant', 'Rye + Water > Biomass', 'Rye + Honey > Biomass', 'Nether Wart + Water > Awkward Brew'],
    s=['**Nothing to do**: oils want 500 or 750 mB for one batch. Wait for the tank.'], l=['cutter', 'fermenter', 'distillery']),
'void_freezer': dict(r=['Hot Aluminium Ingot > Aluminium Ingot', 'Hot Kanthal Ingot > Kanthal Ingot', 'Hot Titanium Ingot > Titanium Ingot', 'Hot Tungstensteel Ingot > Tungstensteel Ingot', 'Air > Liquid Air', 'Water > Crushed Ice'],
    x='## One block for a vacuum freezer\n\nNo frost proof casings, no hatches. For a whole blast furnace hall there is the large [Runic Cryogenic Condenser](runic_cryogenic_condenser.md).',
    s=['**Voltage too high**: the metal decides. Titanium wants HV, tungstensteel EV.'], l=['infernal_furnace', 'fluid_cooler']),
'void_compressor': dict(r=['Diamond Dust + TNT > Industrial Diamond', 'Emerald Dust + TNT > Emerald', 'Flawed Emerald + TNT > Emerald', 'Iridium Alloy Ingot + TNT > Iridium Reinforced Plate', 'Coal Chunk + TNT > Industrial Diamond'],
    x='## Which explosive?\n\nTNT, dynamite or powder barrels all work, in different numbers. NEI shows them side by side. Nothing blows up: the void takes the bang.',
    s=['**Output full**: the ash. Every blast leaves some.', '**Nothing to do**: too few explosives for one blast.'], l=['autoclave', 'compressor']),
'rolling_machine': dict(s=['**Choose what to make** isn\'t needed here: with an empty row it rolls what it has parts for.', '**Nothing to do**: a part is missing. The menu names it.'], l=['bender', 'assembler']),
'plating_machine': dict(r=['1x Tin Wire + Molten Rubber > 1x Tin Cable', '1x Copper Wire + Molten Rubber > 1x Copper Cable', '4x Tin Wire + Molten Rubber > 4x Tin Cable', '1x Copper Wire + Molten Silicone Rubber > 1x Copper Cable'],
    s=['**Nothing to do** with wire and rubber inside: the circuit isn\'t at 24, or the thicker wire wants more rubber.'], l=['wiremill', 'extractor', 'alloy_smelter']),
'material_press': dict(x='## Press or extruder?\n\nBoth run the same recipes. The [Extruder](arcane_extruder.md) needs a shape for each product and makes one thing until you change it. The press makes up to six, by name, from one barrel.',
    s=['**Choose what to make**: the Make row is empty.', '**Voltage too high**: most metals ask for an MV core, as in the extruder.'], l=['extruder', 'fluid_cooler']),
'worktable': dict(s=['**Choose what to make**: the Make row is empty.', '**Nothing to do**: a part or a tool is missing, or a tool has worn out.'], l=['assembler', 'arcane_molecular_assembler', 'stock_regulator']),
'bacterial_vat': dict(x='## The core is the glass\n\nThere is no glass to choose: its [Voltage Core](voltage_cores.md) counts as the glass of that tier. There is no half-full tank to keep either.',
    s=['**Needs magic: radiation**: some cultures want it. Any [magical fuel](magic.md) stands in for the radioactive rod.', '**Needs a better core**: the recipe asks for better glass.'], l=['dewglass_lab', 'fermenter', 'algae_reactor']),
'algae_reactor': dict(s=['**Output full**: it never runs out of anything else.'], l=['bacterial_vat', 'fermenter']),
'apiary': dict(m=[('Keep breeding', 'The new princess and one drone go back in. Honey and combs come out.'), ('Give all the bees', 'Everything comes out at the end of a queen\'s life: for breeding by hand.')],
    x='## What it does better\n\nClimate, rain, night and flowers don\'t matter. One queen\'s life is one job. A better core makes her work more, in less time. Mutations have the same chances as in an apiary.',
    s=['**Nothing to do**: a princess without a drone, or a drone without a princess.', '**Output full**: combs, honey and drones all want room.'], l=['centrifuge', 'analyzer']),
'temperature_regulator': dict(x='## How much\n\n| | x1 | x2 | x3 | x4 |\n| --- | --- | --- | --- | --- |\n| Every machine touching it works faster by | 20% | 30% | 40% | 50% |\n\nLarge machines count by any of their blocks.',
    s=['**Needs EU or magic**: without power it helps nobody.'], l=['autoclave', 'fermenter']),
'essentia_transposer': dict(x='## Good to know\n\n- Nothing is lost: every aspect NEI shows comes out.\n- **Essentia to** names the barrels. Jars and essentia barrels touching it are filled too, and essentia tubes may draw from any side.\n- It holds 4,096 and stops when it is full.\n- For whole loads there is the [Essentia Smeltery](thaumic_essentia_smeltery.md).',
    s=['**Output full**: one aspect has no barrel. An empty one with the right name takes it.', '**Nothing to do**: the item has no aspects.'], l=['infuser', 'thaumic_essentia_smeltery']),
'infuser': dict(x='## Unstable infusions\n\nNothing goes wrong here, but the wild ones ask for a better core:\n\n| Instability | Core |\n| --- | --- |\n| 0 to 2 | None, LV |\n| 3 to 5 | MV |\n| 6 to 8 | HV |\n| 9 to 11 | EV |\n| 12 and up | IV |',
    s=['**Not researched yet**: whoever placed it has to know the infusion.', '**Needs essentia**: a barrel for one of the aspects is empty, or not named in **Essentia from**.', '**Needs a better core**: see the table.'], l=['essentia_transposer', 'thaumic_essentia_smeltery']),
'analyzer': dict(x='## What goes with what\n\n| You want | Put in |\n| --- | --- |\n| An element on a data orb | An empty data orb and a dust or cell of the element |\n| A second orb or stick | A full one and an empty one |\n| A bee, tree or plant read | The creature, and honey in the tank |\n| Ore maps, prospecting data | The map or the data stick |',
    s=['**Nothing to do** with a bee inside: it wants honey. So do trees and plants.'], l=['replicator', 'arcane_copier', 'gene_stylus']),
'replicator': dict(x='## From scrap to platinum\n\n[Recycler](arcane_recycler.md) to scrap, [Amplifabricator](arcane_amplifabricator.md) to amplifier, [Mass Fabricator](arcane_mass_fabricator.md) to UU-Matter, then this. The [Arcane Copier](arcane_copier.md) does it in bulk.',
    s=['**Nothing to do**: the orb is blank, or there is too little UU-Matter. Heavy elements take more.'], l=['analyzer', 'mass_fabricator', 'arcane_copier']),
'charger': dict(x='## What it charges\n\nBatteries, drills, jetpacks, powered suits, and things that run on RF. **Wands** and staves get vis out of magical charge, not out of EU.',
    s=['**It takes the item and does nothing**: the item is of a higher voltage than the core.'], l=['battery_buffer', 'maintenance_station', 'locker']),
'maintenance_station': dict(f=[('Repair', '200 EU a point'), ('Reach for what you wear', '8 blocks at LV, 2 more each core'), ('Leaves alone', 'Tinkers\' tools, powered tools and turbine rotors')],
    s=['**Nothing to do**: nothing in it or near it is worn.'], l=['charger', 'locker']),
'siphon': dict(f=[('Takes', '1,000 mB a stroke, whole source blocks'), ('Reach', 'Straight down, one block for each mining pipe in it, 16 at most'), ('Never', 'Digs, or draws from the side')],
    s=['**Nothing to do**: a solid floor, a tank or flowing liquid is below it. It wants a still source.', 'Claimed land of another team: it doesn\'t draw there.'], l=['arcane_water_pump', 'canner']),
'rock_breaker': dict(x='## What makes what\n\n| Circuit | Beside it | Put in | Gives |\n| --- | --- | --- | --- |\n| None | Water and lava at the sides | | Cobblestone |\n| None | Water at a side, lava above | | Stone |\n| 1 | Water at a side, lava on any face | 1 redstone each | Obsidian |\n| 6 | Water at a side, lava on any face | 1 glowstone dust each | Netherrack |\n| 1 | Lava at a side, soul sand below | Blue ice, stays | Basalt |\n| 1 | Lava at a side, soul sand below | Magma block, stays | Cobbled deepslate |\n\nThe water and the lava are never used up.',
    s=['**Nothing to do**: the water or the lava isn\'t a still source, or stands on the wrong side.', '**Stone in place of cobblestone**: there is lava above it.'], l=['sledgehammer', 'grinder']),
'sifter': dict(r=['Purified Diamond Ore > Diamond', 'Purified Emerald Ore > Emerald', 'Purified Ruby Ore > Ruby'],
    x='## Six grades at once\n\nA purified gem ore can give an exquisite, flawless, plain, flawed and chipped gem and some dust, each by its own chance. On magic every chance grows, so this is a machine to overclock.',
    s=['**Output full**: it wants room for all six grades before it starts.', '**Nothing to do**: the ore isn\'t washed yet. It wants **purified** ore.'], l=['ore_washer', 'arcane_vacuum_sifter', 'void_compressor']),
'ore_washer': dict(r=['Crushed Iron Ore + Water > Purified Iron Ore', 'Crushed Copper Ore + Water > Purified Copper Ore', '1: Impure Pile of Copper Dust + Water > Copper Dust', '1: Crushed Copper Ore + Water > Purified Copper Ore'],
    m=[('Ore washing', '1,000 mB for each ore. Gives the byproduct as well.'), ('Simple washing', '100 mB and a hundred times as quick, with no byproduct. It also turns impure and purified piles into clean dust.')],
    s=['**Nothing to do**: water is missing, or the piles want the other mode.', '**Output full**: the stone dust.'], l=['grinder', 'thermal_centrifuge', 'chemical_bath']),
'steam_turbine': dict(f=[('Burns', 'Ordinary steam, 160 mB for 80 EU'), ('Gives', '4 A of its core\'s voltage, and 1 mB distilled water for each 160 mB of steam'), ('Holds', HOLDS)], x='## On magic\n\n' + AMPS, s=['**Output full**: the distilled water has nowhere to go. Send it back to the boiler.', '**Power full**: nothing takes the EU. Put a cable, buffer or Grid Plug of its voltage on any side, or write a [power tag](sides.md).'], l=['arcane_boiler', 'tempest_steam_turbine', 'power']),
'combustion_generator': dict(f=[('Burns', 'Everything on NEI\'s diesel generator page, for all the EU listed'), ('Gives', '4 A of its core\'s voltage'), ('Holds', HOLDS)], x='## On magic\n\n' + AMPS, l=['distillery', 'gas_turbine', 'power']),
'gas_turbine': dict(f=[('Burns', 'Everything on NEI\'s gas turbine page, for all the EU listed'), ('Gives', '4 A of its core\'s voltage'), ('Holds', HOLDS)], x='## On magic\n\n' + AMPS, l=['starfire_gas_turbine', 'distillery', 'power']),
'semifluid_generator': dict(f=[('Burns', 'Creosote, seed oil, biomass: NEI\'s semifluid generator page, for all the EU listed'), ('Gives', '4 A of its core\'s voltage'), ('Holds', HOLDS)], x='## On magic\n\n' + AMPS, l=['brewer', 'arcane_boiler', 'power']),
'transformer': dict(m=[('Step down', 'High voltage in at five sides, 4 A. Low voltage out of the front, 16 A.'), ('Step up', 'Low voltage in, 16 A. High voltage out of the front, 4 A.'), ('Half down', '2 A of high voltage to 8 A of low, out of the front.'), ('Half up', '8 A of low voltage to 2 A of high, out of the front.'), ('Front in', 'High voltage in at the **front**, 4 A. Low voltage out of the other sides, 16 A together.'), ('Half front in', 'The same with 2 A in and 8 A out.')],
    x='## Which voltages\n\nThe [Voltage Core](voltage_cores.md) is the high side, the tier below it the low side. As crafted that is 32 V and 8 V.', l=['tide_transformer', 'prism_buck', 'battery_buffer']),
'battery_buffer': dict(m=[('Auto', 'Charges its cells when it is over three quarters full, and draws on them when it runs low.'), ('Store', 'Nothing leaves the front.'), ('Supply', 'Nothing comes in from the grid.')],
    f=[('Moves', '16 A in, 16 A out of the front'), ('Holds by itself', '1 million EU with an LV core, 4.2 million at MV, 16.8 million at HV, four times that for each core above'), ('Cells', 'Up to nine, of its core\'s tier or lower'), ('Comparator', 'How full it is')], l=['transformer', 'charger', 'power']),
'pollution_detector': dict(m=[('15k', 'A comparator step for each 1,000'), ('150k', 'A step for each 10,000'), ('1.5M', 'A step for each 100,000'), ('15M', 'A step for each 1,000,000')], l=['pollution_scrubber', 'power']),
'pollution_scrubber': dict(x='## How much it cleans\n\n| Core | LV | MV | HV | EV | IV |\n| --- | --- | --- | --- | --- | --- |\n| Pollution a second | 4,500 | 18,000 | 40,500 | 72,000 | 112,500 |\n\n2 EU for every 15, and one use of the filter each time. It rests while there is too little to be worth a filter.',
    s=['**Needs an air filter**: the old one has worn out.', '**Pollution disabled**: this server has pollution switched off.'], l=['pollution_detector', 'power']),
'dehydrator': dict(r=['Lithium Hydroxide > Lithium Hydroxide Dust', 'Lithium Hydroperoxide Dust > Lithium Peroxide Dust', 'Elven Comb > Pixie Dust'],
    s=['**Needs a better core**: it starts at MV.', '**Output full**: it wants its nine output slots free.'], l=['chemical_reactor', 'salt_processor', 'oil']),
'prospector': dict(f=[('Reach', '12 blocks each way at LV, 8 more each core, 40 at most'), ('Order', 'Straight down first, then ring by ring')],
    s=['**Looking for ore**: that is work, not trouble.', '**Nothing left below**: move it, or give it a better core for a wider reach.', 'Land of another team or spawn: it leaves that ore alone.'], l=['echo_sounder', 'grinder', 'ore']),
'crop_manager': dict(f=[('Reach', '5 blocks each way at LV, 2 more each core'), ('Does', 'Waters, feeds, weeds and harvests CropsNH sticks'), ('Place it', 'At the height of the sticks, in the middle of the field')],
    s=['Nothing is harvested: the field is at another height, or on land you may not build on.', '**Needs EU or magic**, or its water has run out.'], l=['seed_press', 'farms', 'arcane_farm']),
'amplifabricator': dict(x='## What it takes\n\nNine **scrap** or one **scrap box** make 1 mB of UU-Amplifier. The [Recycler](arcane_recycler.md) makes the scrap.', s=['**Nothing to do**: fewer than nine scrap.', '**Output full**: pipe the amplifier on to the Mass Fabricator.'], l=['recycler', 'mass_fabricator', 'mass']),
'mass_fabricator': dict(x='## With amplifier or without\n\n| Circuit | It does |\n| --- | --- |\n| None | Uses amplifier while there is some, and goes on slowly without |\n| 1 | Waits until there is amplifier: a quarter of the time |\n\nIt draws up to 8 A. Give it a cable of its own.', s=['**Nothing to do** at circuit 1: no amplifier.', '**Output full**: the UU-Matter.'], l=['amplifabricator', 'replicator', 'arcane_copier']),
'sun_boiler': dict(f=[('Gives', '1,200 mB of steam every 4 seconds'), ('Uses', '1 mB of water for 160 mB of steam'), ('Beside the bronze solar boiler', 'Two and a half times as much')],
    x='## On magic\n\n| | x2 | x3 | x4 |\n| --- | --- | --- | --- |\n| Charge every 4 seconds | 40 | 80 | 160 |\n\nThat many times the steam. Without charge it goes on as before.', l=['high_sun_boiler', 'steam_turbine', 'solar']),
'high_sun_boiler': dict(f=[('Gives', '3,600 mB of steam every 4 seconds'), ('Uses', '1 mB of water for 160 mB of steam')],
    x='## On magic\n\n| | x2 | x3 | x4 |\n| --- | --- | --- | --- |\n| Charge every 4 seconds | 40 | 80 | 160 |\n\nThat many times the steam.', l=['sun_boiler', 'steam_turbine', 'solar']),
'dawn_panel': dict(f=[('Gives', '200 EU every 4 seconds of daylight'), ('Out of the front', '8 V, 2 A at most'), ('Holds', '4,096 EU, which still leave after sunset')], l=['sun_boiler', 'battery_buffer', 'solar']),
'ray_oven': dict(x='## Beside the microwave\n\n| | Microwave | Ray Oven |\n| --- | --- | --- |\n| One piece | 32 ticks, 128 EU | 13 ticks, 112 EU |\n| Eight pieces | 256 ticks | 104 ticks, 26 at x4 |\n| At once | 1 | 8 at LV, 16 at MV, 32 at HV, 64 from EV on |', l=['electric_furnace', 'culinary']),
'frost_parlour': dict(f=[('An order', 'Two Greg gold credits, 200 ticks, no EU'), ('Flavour', 'Luck'), ('A day', 'One to eight portions, a day of 24,000 ticks')],
    x='## It asks for a repair\n\nThe status line names the part: duct tape, an iron or steel screw, a small iron gear, fine copper wire or an LV motor. Put it beside the coins.', l=['ray_oven', 'culinary']),
'seed_press': dict(f=[('Fertilizer', '36 mB for each stat point: 216 mB for a 1/2/3 seed'), ('Stays', 'The seed you put in')], l=['crossing_basin', 'gene_stylus', 'genetics']),
'crossing_basin': dict(x='## The odds\n\n| Core | LV | MV | HV | EV | IV | LuV | ZPM |\n| --- | --- | --- | --- | --- | --- | --- | --- |\n| Succeeds | 40% | 50% | 60% | 70% | 80% | 90% | 100% |\n\nA failed try uses up the parents too, so cross copies from the [Seed Press](arcane_seed_press.md). Magic changes the time, not the odds.', l=['seed_press', 'genetics']),
'gene_stylus': dict(x='## The circuit picks the reading\n\n| Circuit | Writes on the orb |\n| --- | --- |\n| 1 | Species |\n| 2 | Growth |\n| 3 | Gain |\n| 4 | Resistance |', l=['seed_loom', 'analyzer', 'genetics']),
'seed_loom': dict(f=[('UU-Matter', '750 mB for each tier of the crop and 100 mB for each stat point'), ('Stays', 'All four orbs'), ('Power', 'EV core, 3 A')], l=['gene_stylus', 'mass_fabricator', 'genetics']),
'prism_buck': dict(x='## Set the voltage with the circuit\n\n| Circuit | 0 | 1 | 2 | 3 | 4 |\n| --- | --- | --- | --- | --- | --- |\n| Out | Off | ULV, 8 V | LV, 32 V | MV, 128 V | HV, 512 V |\n\nThe mode button is the amps for all four sides together, from **1 A** to **64 A**. Power goes in at the **back**.', l=['transformer', 'current_seal', 'grid']),
'current_seal': dict(m=[('ULV', 'For 8 V lines. It needs no core for that.'), ('Core', 'For a line of just its core\'s voltage.')], x='The circuit is the amps it lets through, **1** to **16**. At **0** it is shut.', l=['prism_buck', 'battery_buffer', 'grid']),
'tide_transformer': dict(m=[('Step down', '16 A of high voltage in at the front, 64 A of a quarter of it out of the other sides.'), ('Step up', '64 A in at the sides, 16 A of four times the voltage out of the front.'), ('Half down', '8 A in, 32 A out.'), ('Half up', '32 A in, 8 A out.')], l=['transformer', 'prism_buck', 'grid']),
'stock_regulator': dict(x='## The nine samples\n\n| Click a sample | Does |\n| --- | --- |\n| Left, with an item | This kind goes into this slot |\n| Scroll | How many to keep there |\n| Shift-click | Which slot of the machine, 1 to 9 |\n| Right | Clears it |\n\nA sample is only a picture. The item stays on your cursor.', l=['recipe_sieve', 'circuit_assembler', 'routing']),
'recipe_sieve': dict(m=[('Allow', 'Lets through what one of the machine\'s recipes uses.'), ('Deny', 'Lets through everything else.'), ('Allow+ NBT', 'As Allow, for named, enchanted and other special items too.'), ('Deny+ NBT', 'As Deny, for those too.')], l=['stock_regulator', 'routing']),
'vitriol_cell': dict(f=[('Burns', 'Sulfuric acid and every other on NEI\'s acid generator page, all of the EU'), ('Lowest core', 'MV'), ('Pollutes', 'No'), ('Holds', HOLDS)], x='## On magic\n\n' + AMPS, l=['chemical_reactor', 'fuels']),
'comet_engine': dict(f=[('Burns', 'Liquid rocket fuels, for all the EU listed'), ('Lowest core', 'EV'), ('Pollutes', 'Yes, while it runs'), ('Holds', HOLDS)], x='## On magic\n\n' + AMPS, l=['combustion_generator', 'pollution_scrubber', 'fuels']),
'plasma_orb': dict(f=[('Burns', 'Plasmas, all of the EU.'), ('Lowest core', 'EV'), ('Pollutes', 'No'), ('Holds', HOLDS)], x='## On magic\n\n' + AMPS, l=['fuels', 'power']),
'glyph_carver': dict(f=[('At once', '2 at LV, one more each core'), ('Circuit', 'Leave it at 0')], s=['**Two samples, or one of another block**: it makes nothing. One ghost, of the same family.'], l=['inlay_bench', 'finishing']),
'inlay_bench': dict(x='## Every slot has its part\n\n| Slot | Part |\n| --- | --- |\n| 1 | An empty custom drawer |\n| 2 | A solid block for the sides |\n| 3 | A block for the trim, if you like |\n| 4 | A block for the front, if you like |', l=['glyph_carver', 'stock_regulator', 'finishing']),
'afterglow_cell': dict(x='## The pellet sets the voltage\n\n| Pellet | Volts |\n| --- | --- |\n| Polonium-210 | 480 |\n| Plutonium-238 | 60 |\n| Strontium-90 | 30 |\n| Americium-241 | 15 |\n| IC2\'s RTG pellet | 7 |\n\n## On magic\n\n' + AMPS, l=['resonance_reactor', 'isotopes']),
'name_eraser': dict(x='## Its settings\n\n| Setting | Takes off |\n| --- | --- |\n| 0 | A name given on an anvil |\n| 3 | The colour that keeps Railcraft items apart |\n| 5 | The dye on leather armour |\n| 6 | The paint on a GregTech machine |\n\nClick with an empty hand for the next one, sneak for the one before.', l=['aegis_bench', 'engraving']),
'aegis_bench': dict(x='## Its settings\n\n| Setting | Does |\n| --- | --- |\n| 0 | Puts the part in |\n| 1 | Takes the frame out |\n| 2 | Takes the core out, with its charge |\n| 3 to 7 | Takes a protection augment out |\n| 8 to 12 | Takes a movement augment out |\n| 13 to 17 | Takes a utility augment out |\n| 18 to 22 | Takes a prismatic augment out |', l=['aegis_locker', 'charger', 'engraving']),
'rune_siphon': dict(x='## What an enchantment is worth\n\n| At its highest level | From a book | From gear |\n| --- | --- | --- |\n| Common, like Sharpness | 110,000 EU | 99,000 EU |\n| Rarer, like Fortune | 550,000 EU | 495,000 EU |\n\nA lower level gives its share. It sends 2 A of LV, and 4, 6 or 8 on magic.', l=['vesper_font', 'storm']),
'storm_spire': dict(x='## What reaches you of one strike\n\n| | EU |\n| --- | --- |\n| Storm Spire | 36 million |\n| Storm Spire at x4 | 47 million |\n\nThe higher the mast, the more often it is struck.', l=['battery_buffer', 'storm']),
'oath_beacon': dict(x='## Click it with an empty hand\n\n| Click | Signal |\n| --- | --- |\n| Once | While you are in this dimension |\n| Again | While you are on the server |\n| Once more, or sneaking | Off |', l=['signal_lantern']),
'signal_lantern': dict(f=[('Light', 'As strong as the redstone beside it, 0 to 15'), ('Needs', 'No EU, no magic, no core')], l=['oath_beacon']),
'vesper_font': dict(f=[('Made from', 'The LV Magic Energy Converter'), ('Gives', '4 A of 32 V'), ('A reinforced slate', '418,000 EU')], x='## On magic\n\n' + AMPS, l=['vesper_prism', 'rune_siphon', 'conversion']),
'vesper_prism': dict(f=[('Made from', 'The MV Magic Energy Converter'), ('Gives', '4 A of 128 V'), ('A reinforced slate', '396,000 EU')], x='## On magic\n\n' + AMPS, l=['vesper_font', 'vesper_crown', 'conversion']),
'vesper_crown': dict(f=[('Made from', 'The HV Magic Energy Converter'), ('Gives', '4 A of 512 V'), ('A reinforced slate', '374,000 EU')], x='## On magic\n\n' + AMPS, l=['vesper_prism', 'conversion']),
'fold_anchor': dict(x='## What it costs\n\n| | GregTech\'s Tesseract | Fold Anchor |\n| --- | --- | --- |\n| Each mirror in use | 512 EU/t | 164 EU/t |\n| To another dimension | 2,048 EU/t | 655 EU/t |\n| At x4, on magic | | A quarter of that |\n| At rest | The same as in use | 0 |', l=['fold_mirror', 'tesseract']),
'fold_mirror': dict(x='## Which side you use matters\n\nEach side of the mirror stands for the same side of the far block. A furnace takes ore from above and fuel from the side, here as there. Nothing is ever held on the way, so nothing is lost when you take the mirror down.',
    s=['**No loaded anchor has this name**: compare the two names, and see whether the anchor\'s land is loaded.', '**The anchor needs power.**', '**Nothing behind the anchor**: turn the anchor round.', '**Another anchor has this name**: rename one.'], l=['fold_anchor', 'tesseract']),
'salt_processor': dict(l=['cold_trap', 'dehydrator', 'salt_processing']),
'cold_trap': dict(l=['salt_processor', 'salt_processing']),
}
for n, (fuel, left, volt, eu) in {'resonance_reactor_i': ('A bolt of enriched naquadah', 'A naquadah bolt', 'EV', '44 million'), 'resonance_reactor_ii': ('A rod of enriched naquadah', 'A naquadah rod', 'IV', '275 million'),
        'resonance_reactor_iii': ('A long rod of enriched naquadah', 'A long naquadah rod', 'LuV', '825 million'), 'resonance_reactor': ('A naquadria bolt', 'A naquadah bolt', 'ZPM', None),
        'resonance_reactor_v': ('A naquadria rod', 'A naquadah rod', 'UV', '2.75 billion')}.items():
    X[n] = dict(f=[('Burns', fuel), ('Leaves', left), ('Gives', '4 A of %s, 16 A at x4' % volt)] + ([('One piece holds', eu + ' EU')] if eu else []) + [('Core', 'None. The fuel sets the pace.')],
                x='## Tiberium burns too\n\n**%s** of tiberium give a quarter of the EU or less, and leave nothing behind.' % ('Bolts' if n.endswith('_i') else 'Long rods' if n.endswith(('_iii', '_v')) else 'Rods'), l=['reactor_grades', 'battery_buffer'])

src = open(os.path.join(HERE, 'src/main/java/com/valier/tweaks/machine/SoloKind.java'), encoding='utf8').read()
KINDS = re.findall(r'^    ([A-Z_0-9]+)\("(\w+)", "([^"]+)", \w+, \d+, \w+((?:,\s*"[^"]*")*)\)[,;]', src, re.M)
ORD = {k[1]: n for n, k in enumerate(KINDS)}
TIPS = {}
for m in re.finditer(r'((?:            case [A-Z_0-9]+:\n)+)                return "((?:[^"\\]|\\.)*)";', src[src.index('public String tip()'):]):
    for c in re.findall(r'case (\w+):', m[1]):
        TIPS[c] = m[2].replace('\\"', '"')
LESSONS = {}
for q in json.load(open(os.path.join(HERE, 'quests/machines.json'), encoding='utf8'))['quests']:
    m = re.match(r'valiertweaks:arcane_machine(?:_(\d+))?$', q['icon']['id'])
    if m and q['key'] not in ('machines.solo', 'machines.solo_power', 'machines.solo_number', 'machines.solo_all') and q['key'].startswith('machines.solo_'):
        LESSONS.setdefault((int(m[1] or 1) - 1) * 16 + q['icon'].get('damage', 0), []).append(q)


def item(n):
    return 'valiertweaks:arcane_machine%s:%d' % ('_%d' % (n // 16 + 1) if n >= 16 else '', n % 16)


def filename(i):
    return OWN.get(i, 'arcane_' + i if i in ORD else i)


def clean(s):
    s = re.sub(r'\[note\](.*?)\[/note\]', lambda m: '' if m[1].startswith('Start at x1') else m[1], s, flags=re.S)
    s = re.sub(r'§6(.*?)§r', r'**\1**', s)
    s = re.sub(r'§.', '', s)
    s = re.sub(r'(\d) L\b', r'\1 mB', s)
    return re.sub(r'\n{3,}', '\n\n', s).strip()


def lesson(q):
    """{'': text before the first heading, heading: text}"""
    parts, last = {'': ''}, ''
    for p in re.split(r'(§e[^§]+§r\n)', q['desc'] + '\n'):
        m = re.match(r'§e([^§]+)§r\n$', p)
        if m:
            last = m[1].strip(' :')
            parts[last] = ''
        else:
            parts[last] += p
    return {k: clean(v) for k, v in parts.items()}


RECIPES = {}


def recipes(i, mode):
    k = 'arcane_' + i + ('_%d' % mode if mode else '')
    if k not in RECIPES:
        RECIPES[k] = []
        for l in open(os.path.join(DUMP, k + '.txt'), encoding='utf8'):
            m = re.match(r'(.*)=> (.*)\| (\d+) EU/t (\d+) ticks', l)
            if m:
                side = lambda s: [re.match(r'(\d+) (L )?(.*?)(?: ([\d.]+)%)?$', x).groups() for x in s.strip('; ').split('; ') if x]
                RECIPES[k].append((side(m[1]), side(m[2]), int(m[3]), int(m[4])))
    return RECIPES[k]


TIER = ['ULV', 'LV', 'MV', 'HV', 'EV', 'IV', 'LuV', 'ZPM', 'UV']


def name(x):
    return ('{:,} mB '.format(int(x[0])) if x[1] else x[0] + ' ' if x[0] != '1' else '') + x[2] + (' (%s%%)' % x[3].removesuffix('.0') if x[3] else '')


def secs(sec):
    return ('%.1f' % sec if sec < 10 else '%.0f' % sec).removesuffix('.0') if sec >= .1 else '0.1'


def find(i, w):
    """(recipe, core tier, how many at once, circuit, what stays in it)"""
    if True:
        mode = 0
        if w[1:3] == ': ':
            mode, w = int(w[0]), w[3:]
        a, b = w.split(' > ')
        a = a.split(' + ')
        fit = [r for r in recipes(i, mode) if all(x in [y[2] for y in r[0]] for x in a) and b in [y[2] for y in r[1]]]
        assert fit, (i, w)
        r = min(fit, key=lambda r: (len(r[0]), r[2] * r[3]))
        tier = next(t for t in range(1, 15) if r[2] <= 8 << 2 * t)
        n = max(1, min(tier + 1, int(2 * (8 << 2 * tier) / (r[2] * .8))))
        circuit = [x[2][8:] for x in r[0] if x[2].startswith('circuit ')]
        return r, tier, n, circuit[0] if circuit else '', [x[2] for x in r[0] if x[0] == '0' and not x[2].startswith('circuit ')]


def rows(i, want):
    t = [('Put in', 'Stays in it', 'Circuit', 'You get', 'Core', 'One every')]
    for w in want:
        r, tier, n, circuit, stays = find(i, w)
        t.append((', '.join(name(x) for x in r[0] if x[0] != '0'), ', '.join(stays), circuit, ', '.join(name(x) for x in r[1]), TIER[tier], secs(r[3] * .8 / n / 20) + ' s'))
    keep = [k for k in range(6) if any(x[k] for x in t[1:])]  # no empty columns: the window is narrow
    t = ['| ' + ' | '.join(x[k] for k in keep) + ' |' for x in t]
    s = '\n'.join([t[0], '|' + ' --- |' * len(keep)] + t[1:]) + '\n'
    return s


def both(l):
    return l[0] if len(l) == 1 else ', '.join(l[:-1]) + ' and ' + l[-1]


def first(i, w, modes):
    """The first recipe of its table, step by step."""
    r, tier, n, circuit, stays = find(i, w)
    steps = []
    if tier > 1:
        steps.append('Fit %s **%s** [Voltage Core](voltage_cores.md): this one needs it.' % ('an' if tier < 6 else 'a', TIER[tier]))
    if modes:
        steps.append('Leave the button at **%s**.' % modes[0])
    if stays:
        steps.append('Put in 1 **%s**. It stays there and is never used up.' % both(stays))
    if circuit:
        steps.append('Set the circuit number in its menu to **%s**.' % circuit)
    solid = ['%s **%s**' % (x[0], x[2]) for x in r[0] if x[0] != '0' and not x[1]]
    wet = ['{:,} mB **{}**'.format(int(x[0]), x[2]) for x in r[0] if x[0] != '0' and x[1]]
    if solid:
        steps.append('Put in %s.' % both(solid))
    if wet:
        steps.append('Pipe in %s, or name its barrel in **Fluid from**.' % both(wet))
    out = [x for x in r[1] if not x[3]]
    luck = [x for x in r[1] if x[3]]
    one = lambda x: name(x) if x[1] or x[0] != '1' else '1 ' + name(x)
    end = 'After %s s ' % secs(r[3] * .8 / 20) + ('you have ' + both([one(x) for x in out]) if out else 'you may have ' + both([one(x) for x in luck]))
    if out and luck:
        end += ', and with luck ' + both([one(x) for x in luck])
    return ''.join('%d. %s\n' % (k + 1, t) for k, t in enumerate(steps)) + '\n' + end + '.' + (' It does %d at once in that time.' % n if n > 1 else '')


def title(page):
    if page in ORD:
        return 'Arcane ' + KINDS[ORD[page]][2]
    return re.search(r'title: "([^"]+)"', open(os.path.join(OUT, page + '.md'), encoding='utf8').read())[1]


def page(n):
    const, i, does, modes = KINDS[n]
    modes = re.findall(r'"([^"]*)"', modes)
    x, q = X[i], lesson(LESSONS[n][0])
    s = '---\nitem_ids:\n  - %s\nnavigation:\n  title: "%s"\n  parent: single_blocks.md\n  icon: %s\n  position: %d\n---\n\n# Arcane %s\n\n' % (item(n), does, item(n), n + 1, does)
    s += '<ItemImage id="%s"/> <ItemLink id="%s"/>\n\n' % (item(n), item(n))
    intro = q.pop('')
    if intro:
        s += TIPS[const] + '\n\n'
        ps = intro.split('\n\n')
        s += '\n\n'.join(ps[1:] if len(ps) > 1 else ps) + '\n\n'
    else:
        s += TIPS[const] + '\n\n'
    s = s.replace(*x['w']) if x.get('w') else s
    if 'Why' in q:
        s += q.pop('Why') + '\n\n'
    if x.get('f'):
        s += '| | |\n| --- | --- |\n' + ''.join('| **%s** | %s |\n' % f for f in x['f']) + '\n'
    if x.get('r'):
        s += '## What to make in it\n\n' + rows(i, x['r']) + '\nThe times are at x1 with the core named, which is the lowest that does it. NEI has the rest.\n\n'
    for h in ('How to use it', 'Use it'):
        if h in q:
            s += '## How to use it\n\n' + q.pop(h) + '\n\n'
    if x.get('m'):
        assert [m[0] for m in x['m']] == modes, (i, modes)
        s += '## Its button\n\n| Setting | What it does |\n| --- | --- |\n' + ''.join('| **%s** | %s |\n' % m for m in x['m']) + '\n'
    else:
        assert not modes or i in ('prism_buck',), (i, modes)
    if x.get('x'):
        s += x['x'] + '\n\n'
    tries, stalls = q.pop('Try it') + '\n\n' + q.pop('Check the result'), q.pop('If it stalls')
    if x.get('r'):
        tries, stalls = first(i, x['r'][0], modes), '' if x.get('s') else stalls
    s += '## Your first run\n\n' + tries + '\n\n'
    for h, t in q.items():
        s += '## %s\n\n%s\n\n' % (h, t)
    s += '## When it stops\n\n' + ''.join('- %s\n' % t for t in x.get('s', [])) + ('\n' if x.get('s') else '') + (stalls + '\n\n' if stalls else '')
    s += '## Goes with\n\n' + ''.join('- [%s](%s.md)\n' % (title(l), filename(l)) for l in x['l'])
    s += '\nPower, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).\n\n<RecipesFor id="%s" />\n' % item(n)
    return s


GROUPS = [('Metal and parts', 'bender lathe wiremill extruder material_press press cutter rolling_machine plating_machine unpackager packaging_unit sledgehammer'),
          ('Ore and heat', 'grinder ore_washer thermal_centrifuge electromagnetic_separator sifter electric_furnace alloy_smelter arc_furnace blender compressor polarizer recycler ray_oven void_freezer void_compressor'),
          ('Fluids and chemistry', 'chemical_reactor electrolyzer centrifuge distillery extractor chemical_bath autoclave brewer fermenter fluid_heater fluid_cooler canner dehydrator skywell siphon salt_processor cold_trap'),
          ('Making things', 'assembler circuit_assembler laser_engraver worktable printer foresters_bench splice_bench soul_vessel veil_painter lectern glyph_carver inlay_bench frost_parlour'),
          ('Magic', 'essentia_transposer infuser rune_siphon'),
          ('Bees, crops and algae', 'apiary crop_manager seed_press crossing_basin gene_stylus seed_loom bacterial_vat dewglass_lab algae_reactor'),
          ('Scanning and matter', 'analyzer replicator amplifabricator mass_fabricator prospector echo_sounder rock_breaker'),
          ('Making power', 'steam_turbine combustion_generator gas_turbine semifluid_generator sun_boiler high_sun_boiler dawn_panel caldera vitriol_cell comet_engine plasma_orb afterglow_cell resonance_reactor_i resonance_reactor_ii resonance_reactor_iii resonance_reactor resonance_reactor_v storm_spire vesper_font vesper_prism vesper_crown'),
          ('Moving power', 'transformer tide_transformer prism_buck current_seal battery_buffer lumen_bridge'),
          ('Helpers', 'temperature_regulator charger maintenance_station aegis_locker aegis_bench name_eraser stock_regulator recipe_sieve fold_anchor fold_mirror nightward oath_beacon signal_lantern pollution_detector pollution_scrubber')]


LESSON_PAGES = '''## Lessons about several of them

- [Power and clean air](power.md)
- [Ore and byproducts](ore.md), [oil and wood gas](oil.md), [compact fluid and ore processing](early_processing.md)
- [Growing crops and trees](farms.md) and [seed genetics](genetics.md)
- [Making your first copy](mass.md): scrap, amplifier and UU-Matter
- [Harnessing daylight](solar.md), [liquid fuels](fuels.md), [pellets](isotopes.md), [reactor fuels](reactor_grades.md), [storms and enchantments](storm.md), [magic to EU](conversion.md)
- [Controlled power](grid.md), [item routing](routing.md), [signals](signals.md) and [work far away](tesseract.md)
- [A hot plate and a cold counter](culinary.md), [finishing blocks](finishing.md), [personal workbenches](engraving.md)
- [Salt processing](salt_processing.md)
'''


def directory():
    names = [i for _, g in GROUPS for i in g.split()]
    assert sorted(names) == sorted(ORD), set(names) ^ set(ORD)
    s = '## All of them\n\nHold G on any of them for its own page: what to make in it, how to set it up and why it stops.\n\n'
    for t, g in GROUPS:
        s += '### %s\n\n%s\n\n' % (t, ' · '.join('[%s](%s.md)' % (KINDS[ORD[i]][2], filename(i)) for i in g.split()))
    return s


def main():
    assert set(X) | set(OWN) == set(ORD) and not set(X) & set(OWN), (set(ORD) - set(X) - set(OWN), set(X) - set(ORD), set(X) & set(OWN), set(OWN) - set(ORD))
    made = {}
    for n, k in enumerate(KINDS):
        if k[1] not in OWN:
            made[filename(k[1])] = page(n)
    for f, s in made.items():
        for l in re.findall(r'\]\(([\w]+)\.md', s):
            assert l in made or os.path.exists(os.path.join(OUT, l + '.md')), (f, l)
        open(os.path.join(OUT, f + '.md'), 'w', encoding='utf8', newline='\n').write(s)
    p = os.path.join(OUT, 'single_blocks.md')
    t = open(p, encoding='utf8').read()
    t = t[:t.index('## All of them')]
    open(p, 'w', encoding='utf8', newline='\n').write(t + directory() + LESSON_PAGES)
    # the shared pages no longer claim these machines
    mine = {item(n) for n, k in enumerate(KINDS) if k[1] not in OWN}
    for f in os.listdir(OUT):
        p = os.path.join(OUT, f)
        if f[:-3] in made or not f.endswith('.md'):
            continue
        t = open(p, encoding='utf8').read()
        u = re.sub(r'  - (valiertweaks:arcane_machine\S*)\n', lambda m: '' if m[1] in mine else m[0], t)
        u = u.replace('item_ids:\nnavigation', 'navigation')
        if u != t:
            open(p, 'w', encoding='utf8', newline='\n').write(u)
            print('shared page', f)
    print(len(made), 'pages,', sum(map(len, made.values())), 'characters')


main()
