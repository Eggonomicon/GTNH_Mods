# Valier Tweaks

Gameplay additions for the Valier server. **Since 2.0.0 it is needed on the server and on every player's computer**
(it has its own blocks), and it includes what the old Valier Client mod did: players delete `valierclient-*.jar`.

The newest version is always at https://github.com/Eggonomicon/GTNH_Mods/releases/latest/download/valiertweaks.jar
(the same jar, named `valiertweaks.jar`; keep only one Valier Tweaks jar in `mods`).

## 2.21.0: 14 more machines in one block (every player needs 2.21.0)

The rest of the single block catalogue. Same power, Voltage Cores, tags, filter and magic as those of 2.20.0, with work of their own (`SoloWork`):

| Machine | What it does |
|---|---|
| Rolling Machine | Railcraft's rolling recipes, set or whatever it has the parts for |
| Plating Machine | GregTech's cable recipes |
| Material Press | GregTech's extruder recipes with no shapes; told what to make |
| Worktable | crafts up to six things it is told to; tools stay in it, buckets come out |
| Bacterial Vat | GregTech's vat recipes, up to 100 times at once; the culture stays, the core counts as the glass, magic stands in for radiation |
| Algae Reactor | GT++'s algae pond recipes by core tier; compost gives those of the next tier |
| Apiary | Forestry's bees by the sums of GregTech's industrial apiary; a queen's life is one job; can keep breeding |
| Temperature Regulator | Valier machines touching it are 20% faster, 30 to 50% overclocked |
| Essentia Transposer | items into all their essentia, to barrels by tag, jars beside it or tubes |
| Infuser | Thaumcraft's infusions by the owner's research; exact essentia by tag or from jars beside it, parts from its slots or straight from tagged barrels; a better core for unstable ones |
| Analyzer | GregTech's scanner |
| Replicator | GregTech's replicator: data orb and UU-Matter |
| Charger | batteries, tools and armour (EU and RF), and wands out of magical charge |
| Maintenance Station | repairs tools and armour (GregTech's too, no turbine rotors) for 200 EU a point: put in it, or worn or on the hotbar of players within 6 + 2 blocks a tier. Does GregTech maintenance where a pack has it on; GTNH 2.9.2 as we run it has it off |

`selftest soloworks` has each of them do its work. 14 more quests, and a guide page for them (hold G).

## 2.20.0: 37 machines in one block, Voltage Cores and the guide (every player needs 2.20.0)

Valier's versions of GregTech's single block machines. They run GregTech's own recipes and have its rules for cleanrooms and low gravity.

| Row | Machines |
|---|---|
| Metal | Bending Machine, Extruder, Lathe, Wiremill, Cutting Machine, Forming Press, Sledgehammer, Compressor |
| Ore and heat | Macerator, Thermal Centrifuge, Electromagnetic Separator, Furnace, Alloy Smelter, Arc Furnace, Polarizer, Recycler |
| Chemistry and fluids | Mixer, Chemical Reactor, Electrolyzer, Centrifuge, Extractor, Chemical Bath, Autoclave, Distillery, Brewer, Fermenter, Fluid Heater, Fluid Cooler, Canner |
| Making | Assembler, Circuit Assembler, Laser Engraver, 3D Printer, Packaging Unit, Unpackager |
| From HV multiblocks | Void Freezer (vacuum freezer), Void Compressor (implosion) |

* **One block for every tier.** LV as crafted. A **Voltage Core** (MV to UMV; right-click, or its place in the menu) raises it. The old
  core comes back.
* **At once**: 2 recipes at LV and one more each tier. It never takes over 2 A.
* **Power**: GregTech cable on any side, the Valier Grid, or magical charge alone (32 EU each). Too high a voltage is refused.
* **Overclock**: x2 to x4 on magical charge, for no more EU a tick; without charge it runs at x1. Byproducts 1.5, 2 or 3 times as likely.
* **In and out**: every side, for pipes, Conduits, hoppers and AE2 buses; tags for items, fluids and magic; six filter slots; redstone.
* **Programmed circuit** by number in the menu. Mixer, Electrolyzer and Centrifuge take fluids by pipe or in cells; the Extractor
  switches to fluid extraction and the Packaging Unit to 2x2 or 3x3 crafting.
* The body is part of the chunk's mesh; only moving parts and rune circles are drawn each frame, within 48 blocks.

**The guide** (GuideNH, hold G): pages for the Arcane Boiler, the eight steam machines, their blocks, the single blocks, Voltage Cores
and magical fuel. The multiblocks' pages show the structure, layer by layer and at each length, with what goes where. The hologram
projector builds them too (1 to 5 in the stack: 3 to 7 long). `tools/guide_pages.py` writes the pages, `machine/StructurePreview`
gives the structures, and `client/GuideLengths` the length slider, which GuideNH 1.3.60 can't work out with BlockRenderer6343 1.4.25.

**Quests**: 48 more in Valier Machines: one for each machine, the Voltage Cores up to LuV, power, circuits, cleanrooms and the guide.

Dev client: `runClient -PvalierDevClient=solo` (pictures of all machines) and `=guide` (the guide's pages).

## 2.19.0: eight steam machines and a quest line (every player needs 2.19.0)

Valier's versions of GregTech's steam multiblocks. They run GregTech's own recipes, up to 32 EU/t, on steam.

| Machine | Takes the place of | |
|---|---|---|
| Runic Squasher | Steam Squasher (compressor) | |
| Arcane Macerator | Steam Grinder (macerator) | every byproduct |
| Alchemical Washer | Steam Purifier | ore washing or simple washing |
| Arcane Separator | Steam Separator (centrifuge) | fluids out too |
| Runic Forge Hammer | Steam Presser (forge hammer) | |
| Arcane Alloy Fuser | Steam Fuser (alloy smelter) | |
| Arcane Furnace | Steam Oven | smelting, smoking or blasting |
| Arcane Mixer | Steam Blender | programmed circuit chosen in its menu |

| Macerating the same ore | GregTech, bronze | GregTech, steel | Ours, 5 long |
|---|---|---|---|
| Recipes a second | 0.24 | 0.49 | 1.23 |
| Steam a recipe | 1,667 mB | 1,622 mB | 1,304 mB |
| Byproducts | none | none | all of them |

(Measured by `selftest steammachines`, which runs GregTech's and ours side by side.)

* **Building**: 3 wide, 3 to 7 long, all of the same blocks (casings, boiler shells, tanks and the new Runic Brass Core); only the
  controller differs. Four recipes at once for each block behind the front: 8 to 24.
* **In and out**: any block of it, for pipes, Conduits, hoppers and AE2 buses
  (`selftest aestorage` runs one on each). Tags for items, fluids, steam and magic, in and out; six
  filter slots; a redstone setting; it holds 1,000,000 mB of steam.
* **Overclock**: x2 costs 25% more steam a recipe, or runs on magic. x3 and x4 need magic and fall back to x2 without it. On magic
  a recipe costs no more steam, less the magical fuel's saving.
* **Byproducts on magic**: the second, third and later outputs of a recipe are 1.5, 2 or 3 times as likely at x2, x3 and x4, up to
  100%. A recipe never gives more than it lists, and its first output stays as it is. The menu's arrow shows each chance.
* With no room for everything a recipe could give, it waits and uses nothing.
* NEI shows them beside GregTech's machines on the recipe pages.

A machine costs the server about a microsecond a tick. Pictures: `docs/screenshots-2190`.

**Quests**: a new line, **Valier Machines**, after Valier Logistics: 28 quests, built like GTNH's Mass Processing
ones: the controller is required, its blocks are an optional shopping list, and the reward is a choice plus 50 coins. They cover the
Arcane Boiler, magical fuel, the Ember Well, the Aetheric Condenser, the eight steam machines, ore processing, byproducts, tags and
AE2. Nobody loses progress.

## 2.18.0: the Arcane Boiler, the Ember Well and the Aetheric Condenser (every player needs 2.18.0)

The first Valier machine: a multiblock that takes the place of Railcraft's boilers.

| | Railcraft's largest (9 fireboxes, 36 high pressure tanks) | Arcane Boiler, 5 long (50 blocks) |
|---|---|---|
| Steam, hot | 1,440 mB/t | 2,160 mB/t |
| Fuel | 19.8 burn ticks/t (73 mB of steam each) | 23.8 burn ticks/t (91 mB each) |
| Cold to full heat | hours | 4 minutes |
| Steam it holds | 1,152,000 mB | 16,000,000 mB (4,000,000 for each block behind the front) |
| Steam tank full | keeps burning | burns nothing, stays hot a while |
| Hot and out of water | explodes | stops |

(Railcraft's numbers were measured in this pack by `selftest machines`, which runs both side by side.)

* **Building**: 3 wide, 3 high, 3 to 7 long, 540 mB/t for each block behind the front. Place the controller and right-click it:
  its menu lists the missing blocks for the length you choose, outlines them in the world, and **Build it** places what you carry.
* **In and out**: pipes, hoppers and essentia tubes may use any block of it. Steam goes into whatever touches its upper rows.
* **Tags** (its menu's second page): names of your team's barrel channels, commas between several. Fuel from item barrels (or
  fluid barrels of a boiler fuel), water from fluid barrels, magic from item or essentia barrels; steam to fluid barrels and to
  Wireless fluid pipe faces on Push with that tag. No pipes needed.
* **Burn only**: six filter slots, for pipes, hoppers and tags alike. Any furnace fuel burns.
* **Liquid and gas fuels**: Railcraft's boiler fuels, and every fuel of GregTech's diesel, gas turbine and semifluid generators,
  worth as much steam as GregTech gives it EU (2 mB for 1 EU); a fluid on both lists has the better value. No plasma, naquadah or
  rocket fuel.
* **Overclock**: x2 costs 2.5 times the fuel, or runs on magic. x3 and x4 need magic, and fall back to x2 without it. On magic
  the fuel grows only as the steam does, less the magical fuel's saving, and the fire turns violet with circles of runes.

| Magical fuel | Charge | Saves |
|---|---|---|
| Blaze powder | 200 | 5% |
| Ember Grit, Shard, Crystal | 100, 400, 2,400 | 10%, 20%, 25% |
| Shards: Air, Fire, Water, Earth, Order, Entropy | 600, 800, 400, 400, 600, 500 | 20%, 25%, 15%, 15%, 40%, 15% |
| Balanced Shard | 2,000 | 40% |
| Ethereal Essence (wisps) | 1,200 | 30% |
| Essentia: Ignis, Potentia, Praecantatio, Ordo, Aer, Lux, Auram | 20, 30, 40, 15, 15, 20, 50 | 25%, 25%, 35%, 40%, 20%, 20%, 40% |
| Ember from a receptor on any block | as much as it holds | 20% |

It holds 20,000 charge; a 5 long one uses 2, 4 or 8 a tick at x2, x3 and x4 (longer ones more).

**Ember Well** and **Aetheric Condenser**: single blocks that make magical fuel from nothing, at any height, with no fuel and no
chance in it: an Ember Shard every 20 seconds, or the primal shard you choose every 30. On 32 mB of steam a tick, four times as
fast. Both have a steam tag and an output tag, so a Well can live off the boiler's steam barrel and fill the barrel it burns from.
Two Wells on steam keep a 5 long boiler at x4.

Recipes: `machine/MachineRecipes.java`, on par with Railcraft's boiler tanks and fireboxes in this pack. A boiler costs the server
about a microsecond a tick. Pictures: `docs/screenshots-2180`. Next machines: `docs/valier-machines-roadmap.md`.

**Fluid pipes and conduits are tanks**: whatever moves fluid by itself can use them: GregTech fluid regulators, pumps, automatic
output and connected GregTech pipes, ME Fluid Export Buses.

* **Into a pipe**: through a face on Provide (the default), Pull or Push + Pull; it goes on to the network's Push and Request
  faces. **Out of a pipe**: through a face on Provide, Push or Request, from the network's Provide faces. Lists, tags, redstone
  and the tier's speed count as always. A block that shows no tank on that side can still push in through a pipe's default faces.
* A pipe now joins a machine side with a regulator, pump or limiter on it (such a side shows no tank, so it did not).
* GregTech fluid pipes that only stand beside a Valier pipe, unconnected, work as before.

**AE2**: tried in real ME networks (`selftest aestorage`): storage, import and export buses on item, fluid and essentia barrels
and on their three controllers, each controller as external storage; a second network's storage bus on an ME Interface or ME Dual
Interface with a controller behind it; an interface kept stocked from one; docks and the machines above.

* A fluid storage bus shows a Fluid Barrel's or Fluid Controller's whole amount (it stopped at 2,147,483,647 mB).
* A storage bus on a Satchel Dock shows all of each item, less what is kept (it showed a stack of each).

## 2.17.0: Channels for Fluid and Essentia Barrels (every player needs 2.17.0)

- **Linked Fluid and Essentia Barrels**, as item barrels: in the menu (sneak + right-click, empty hand) type a channel
  name, or click one of your team's, and Link. Every barrel on a channel shares one store, in any place or dimension,
  loaded or not, and the channel holds the sum of its barrels' capacities. Lock and void overflow are the channel's.
  - A barrel holding something joins only an empty channel or one holding the same fluid or aspect; leaving (Unlink,
    broken, picked up) it takes along what the rest can't hold. Its item remembers the channel and rejoins when placed.
  - Fluid, essentia and item barrels each have their own channels: the same name on two kinds is two channels.
  - A Fluid or Essentia Controller touching several barrels of one channel counts it once.
  - A linked barrel's amount on its face is violet. The gauge in the menu moved beside the buttons.
- **WAILA** says what a Fluid or Essentia Barrel holds, its tier, channel, lock and void overflow (option "Valier
  barrels").
- A linked barrel's menu now opens with its channel's name in the box, for item barrels too (it was empty, so the button
  said Link instead of Unlink).

## 2.16.1: Valier Conduits and the Universal Pipe (every player needs 2.16.1: a new block)

- **Valier Conduit**: one pipe with three **lanes**: items, fluids (gases too: GregTech's gases are fluids) and
  essentia. Each lane is a whole Valier pipe of its kind: it touches the blocks of its kind (inventories, tanks, jars
  and other essentia blocks), joins Valier pipes and tubes of its kind and the same lane of other conduits, and has its
  own faces: modes, redstone, priority, spread, amount, interval and Allow/Deny/Void lists. So one face on a GregTech
  machine can push items in, push water in and pull steam out at once. Speeds and recipes' tiers are the pipes'
  (Basic, Advanced, Elite, Superior, Ultimate).
  - **Its look**: a bundle of slim dark gunmetal tubes side by side in the block, one per lane in use, each with a
    glowing strip along it (a dashed line, one lamp a block): items cyan-teal, fluid blue (or the liquid's own colour),
    gas pale yellow-white (or the gas's own colour), essentia purple. Only the lanes whose networks touch something
    show (a gas tube once a gas went through). A slim dark collar at each join, a dark core at corners and joins
    (with the tier's colour; the Universal Pipe's teal), a dark plate on a machine face with a lit icon per lane and a
    ring in the faces' mode colour. The strips are full-bright and pulse slowly (`conduitGlowPulse = false` in the
    config: steady). It costs nothing a frame: it is drawn into the chunk once and again only when what it carries
    changes; the pulse is one shared animated texture.
  - **Its menu** is a pipe face's menu with three tabs down the right, one per lane (grey bar: that lane touches
    nothing there). A tag typed on a face goes on every lane touching that block (one tag per face).
    Sneak-right-click an arm with an empty hand: every lane there takes the next mode.
  - **To other mods** it is what the pipes of each kind are: GregTech item pipes deliver into its items lane (placing a
    conduit connects the GT item pipes beside it), GregTech fluid pipes fill and drain through its fluids lane, TC tubes
    and jars draw from its essentia lane's Provide faces, and the infusion matrix draws essentia through it as from a
    warded jar (from the jars, alembics and barrels on its network).
  - **Cost**: what three pipes cost. It never ticks; idle lanes cost nothing; the lanes run on the pipes' one timer
    queue and time budget.
- **Universal Pipe**: the conduit's Wireless tier. Its tagged faces link, lane by lane, to your team's Universal Pipes
  and Wireless pipes and tubes with the same tag, anywhere (other dimensions too with `pipeWirelessCrossDimension`), no
  pipe between. Two Universal Pipes tagged "Base" carry items, fluids and essentia between two machines. MV, as
  Wireless pipes.
- **Recipes** (shapeless): an item pipe, a fluid pipe and an Essentia Tube of one tier make one conduit of that tier;
  three Wireless ones make a Universal Pipe. Also a Universal Pipe from an Elite conduit, an ender pearl, an MV emitter
  and an MV sensor (as Wireless pipes are made). Without Thaumcraft, no tube.
- Self-tests `conduits` and `conduitperf`. Test fix: `pdimterrain` allows RWG2 river columns near the arrival (it failed
  whenever a river came within about 40 blocks, by the seed's luck) and still asks for 90% Jungle Canyon of the rest.

## 2.15.0: Valier Fluid Controller and Essentia Controller (every player needs 2.15.0: two new blocks)

What the Valier Barrel Controller is for item barrels, for fluid and essentia barrels.

- **Valier Fluid Controller**: one Forge tank on every side in front of every Valier Fluid Barrel touching it, or
  touching one that does (chained; the Barrel Controller's limits: `barrelControllerMax` barrels, 2,048 by default,
  within `barrelControllerRange` blocks, 64; only loaded barrels, it never loads chunks). GregTech pipes, covers and
  machines, AE2 fluid storage buses and interfaces, EnderIO conduits and Valier fluid pipes fill and drain the whole
  network through it. A fluid goes to the barrels holding it (or locked to it), spilling from a full one into the next;
  a fluid no barrel holds goes into an empty barrel only with **Fill empty barrels** on (its menu; off by default). A
  fluid asked for comes out of every barrel holding it. To other mods it lists one tank per fluid (its barrels summed)
  and one for the empty barrels' room. Right-click with a bucket, cell or tank item: in or out, as at a barrel.
- **Valier Essentia Controller** (with Thaumcraft): the same for Valier Essentia Barrels, as a jar: TC tubes,
  alembics beside it and Valier Essentia Tubes fill the network through it, labelled jars draw out of it through
  tubes, and one Thaumic Energistics essentia storage bus on it sees and uses every barrel. Its suction is an
  unlabelled jar's (32). It is not an aspect source: the infusion matrix already draws from each barrel round an altar.
  Right-click with a phial: in, or 8 out of what it holds most of.
- **Menu** (right-click with an empty hand): barrels reached, fluids or aspects held, how full they are in all (a bar
  filled with the fluid held most of), the eight held most of, Fill empty barrels and Look (the six barrel skins;
  sneak + mouse wheel in the hand too). Wrench (sneaking) picks it up in its skin.
- **Cheap**: it never ticks. It finds its barrels once, and again only when a fluid or essentia barrel near it is
  placed, broken, loaded or unloaded; filling is one lookup. An essentia controller draws from a TC tube or alembic
  beside it every 5 ticks, only while one is there.
- **Recipes**: as the Barrel Controller with its own barrel in the middle: 5 stone, 2 comparators, a Basic Fluid (or
  Essentia) Barrel and a diamond (assembler: 2 stone, a comparator, the barrel, a diamond; LV).

## 2.14.0: Valier Fluid Barrels and Essentia Barrels (every player needs 2.14.0: two new blocks)

- **Valier Fluid Barrel**: one fluid, gases too (GregTech's gases are fluids). A Basic one holds 64,000 mB; the same
  Barrel Upgrades as item barrels make it LV to LuV, 8 times more each (LuV: 16,777,216,000 mB). To other mods it is a
  Forge tank on every side: GregTech pipes, covers and machines, AE2 fluid storage buses and interfaces, EnderIO
  conduits, Valier fluid pipes. Past 2,147,483,647 mB it tells them that much (a Forge tank's number is an int) and
  holds the rest. Right-click with a bucket, cell or tank item to empty it in; with an empty one to fill it.
- **Valier Essentia Barrel** (with Thaumcraft): one aspect; a Basic one holds 512 essentia (eight warded jars), the
  upgrades as above. To Thaumcraft it is a jar on every side: TC tubes, alembics and the Thaumatorium fill and drain
  it (suction 32, or 64 when locked, as a labelled jar), the infusion matrix draws from it as from the jars round an
  altar, Valier Essentia Tubes join it, and Thaumic Energistics' essentia storage buses and interfaces use the whole
  barrel. Right-click with a phial to fill or empty it (8 at a time).
- **The same skins and menu**: Classic, Dark oak, Machine hull, Gilded, Sci-fi, Arcane (2.28.0), picked with the menu's Look button or
  sneak + mouse wheel in the hand. The front's label panel is a window (blue glass for fluid, violet for essentia)
  filled from the bottom as far as the barrel is full, with the fluid's or aspect's name over it and the amount on
  it. The menu shows the fluid or aspect, the amount, a fill bar and a big gauge, and has Lock, Void overflow and Look.
  Comparators read how full it is. Wrench (sneaking) picks it up with what it holds.
- **Cheap**: like item barrels they never tick. An essentia barrel draws from a TC tube or alembic beside it every 5
  ticks (as a jar draws from the tube over it), and only while one is there; faces update at most every 10 ticks.
- **Recipes**: Fluid Barrel: 4 wood slabs, 4 planks and a bucket (assembler: 2, 2, the bucket). Essentia Barrel: 4
  wood slabs, 4 greatwood planks and a warded jar (assembler: 2, 2, the jar).

## 2.9.0: Mars, Phobos and Deimos come alive (every player needs 2.9.0: forty new blocks and three new peoples)

- **Mars biomes** (config `planets/marsBiomes`, off until the server turns it on): fourteen, as on the Moon. Common:
  Rust Dunes, Ochre Mesas (banded clay), Crimson Scrublands, Valles Canyons, Dust Basins, Frost Caps. Uncommon:
  Emberwood Forest, Olympus Highlands (shield volcanoes), Lichen Hollows, Ancient Riverbeds (fossils in the banks).
  Rare: **Bloodglass Wastes** (glowing red glass shards), **Sporeheart Jungle** (giant glowing sporecaps),
  **Skyrock Spires** (floating islands, levitation crystals) and the **Ruins of the First Ones** (glyph-stone ruins with
  low-tier chests, `planets/planetLoot`).
- **Phobos** (`phobosBiomes`): Groove Plains, Stickney Basin, Rubble Fields, Marsglow Thicket and, rare, the
  **Shattered Halo** (rock rings in the sky) and the **Dreaming Hollow** (violet fungus, mist-flowers). **Deimos**
  (`deimosBiomes`): Dust Mantle, Shallow Bowls, Pale Fernlands, Duskwillow Glades and, rare, **Mirror Pools** and the
  **Whispering Monoliths**. Each patch of Shattered Halo or Whispering Monoliths holds one guarded cache of magic items.
- **Kept:** under the top 4 blocks it is still each world's own rock, with the same GregTech and Galacticraft ores,
  Desh, meteors, caverns, Slimeling eggs, Mars' dungeon and the Creeper Boss. Biomes are coloured as the Moon's.
- **Peoples:** villages on Mars are **Verdani** (tall, green, in red-ochre robes), on Phobos **kobolds** and on
  Deimos **goblins**, each in a village built of its world's own blocks. Peaceful, as alien villagers are.
- **They trade** (`planets/planetTrades`): Mars has outfitters, prospectors and gardeners; kobolds lean to
  prospecting and goblins to magic. The moons have **Mystics** too, selling Thaumcraft, Botania, Blood Magic,
  Witchery and Magic Bees items no higher than the tier 3 rocket stage: no research shortcuts, nothing from Avaritia
  or Draconic Evolution. Their dearest offers cost compressed meteoric iron.
- **Biome IDs** 2900 to 2935 (EndlessIDs), in config.
- **Regenerating an old Mars** keeps its builds as the Moon's merge does: with the server stopped,
  `python -I tools/moon_prune.py --world <World> --dim DIM29 --merge x,z ... --apply --backup <folder>` records the
  chunks named and drops Mars. On the next start with marsBiomes on, their player-placed blocks, tile entities and
  entities go back on the new terrain, on Mars rock, and `DIM29/valier-moon-merge-report.txt` says what was done.

## 2.8.0: Essentia Tubes, the Aspect Prism, Moon trades and Moon colours (every player needs 2.8.0: new blocks and an item)

- **Valier Essentia Tubes** move Thaumcraft essentia the way Valier pipes move items and fluids: instantly, by aspect,
  with the same menus, face modes (Provide, Push, Pull, Push/Pull, Request, Off), priorities, spread, Allow/Deny/Void
  lists and tags. Seven tiers as the pipes (Basic 8, Advanced 32, Elite 64, Superior 160, Ultimate 320, Wireless 64,
  Creative 4096 essentia a transfer); config `pipes/pipeEssentia`.
- **They join Thaumcraft's blocks:** jars (a labelled jar only takes its label's aspect; a void jar takes all), alembics,
  the centrifuge (in below, out above), the Thaumatorium, essentia mirrors and reservoirs, TC tubes and buffers at the
  edge, and addon blocks that hold essentia. Never the infusion matrix itself: it draws from them.
- **Thaumcraft can draw from them.** The Thaumatorium, TC tubes and the infusion matrix (and anything else using TC's
  essentia sources) take what the tube network's Provide faces offer.
- **Lists name aspects** with anything that holds one: a phial, a crystal, a filled jar. A
  Request face keeps 64 of each aspect it names unless an amount is set.
- **Wireless tubes** link by tag across dimensions for your team, as Wireless pipes do. The **Pipe Configurator**
  copies and pastes tube faces too (modes, priority, lists, tag); tube settings only paste onto tubes.
- Recipes: Basic is thaumium plates around a Thaumcraft essentia tube with glass panes; the next tiers take LV to EV
  pumps; Wireless an Elite tube, an ender pearl, an MV emitter and an MV sensor. Assembler versions as for pipes.
- **Alien villagers on the Moon trade.** Right-click one for the vanilla trade menu. Each is an **Outfitter** (oxygen
  masks, gear and tanks, tier-1 thermal padding, parachutes, sensor glasses, frequency modules, fuel canisters), a
  **Prospector** (moon rock, turf and dirt, cheese, sapphire, Moon ores as crushed ore and dust, helium-3 cells) or a
  **Gardener** (Silverwood, glowcap, starbloom, moss, ferns, glow vines, starglass, impact glass). They take raw meteoric
  iron or meteoric iron ingots. No schematics and nothing above the Moon's tier. Offers lock after 7 trades and unlock
  when the villager's last offer is traded, as vanilla's do. The lists and prices are in config (`moon/moonTrades`).
- **Moon biome colours.** Each Moon biome tints our grass, moss, leaves and plants, and colours its water (silver-blue
  Silverwood, violet Glowcap Jungle, gold-green Starbloom Meadows, ink-dark Mare Lakes, pale cyan Frost Hollows...),
  blended across biome edges like vanilla. Client side.
- **Aspect Prism** (admin and creative only, no recipe): holds 1 of every aspect in the pack (69 with the addons). Smelt
  it in an empty Alchemical Furnace for 1 essentia of each, or scan it to learn them all.

## 2.7.0: Space infusions (every player needs 2.7.0: new research)

- Three Thaumic Horizons self-infusions, made in its Vat, protect a player on planets **alongside** suits (masks, tanks,
  padding and space suits still work, and combine with them):
  - **Self: Void Lungs I to III**: breathing with no air (Galacticraft's suffocation is called off).
  - **Self: Thermal Hide I to III**: heat and cold, as Galacticraft's thermal padding; from II it also counts as
    GalaxySpace's tier-2 padding.
  - **Self: Star Skin II and III**: GalaxySpace's crushing atmospheric pressure, as a full space suit; III also stops
    solar radiation.
- **Tiers follow the planets.** A tier protects on planets of its band and below. Band I is rocket tier 1 to 3 (Moon,
  Mars, asteroids, Phobos, Deimos, Ceres, Europa, Ganymede, Callisto), band II is 4 to 6 (Mercury, Venus, Io, Saturn's,
  Uranus' and Neptune's moons), band III is 7 and up (Pluto, Kuiper Belt, Makemake, Haumea, the far stars). The full
  list, from each planet's own rocket tier and hazards, is in `docs/space-bands.md`. Star Skin has no tier I; a pressure
  world needs at least Star Skin II. `spaceBands` (section `space`) can set a dimension's band by hand.
- **Getting them:** research in Thaumic Horizons' tab, right of its self-infusions. Void Lungs I and Thermal Hide I
  need Amphibious Breath and the Vat; Star Skin II needs Thermal Hide I; each higher tier needs the one below (concealed,
  warp 2 or 4). Vat recipes use GregTech parts of the matching tier: oxygen tanks, thermal padding and cloth, HV, IV
  and ZPM circuits, titanium, tungstensteel, naquadah alloy, iridium and dense lead plates (instability 6, 9 or 12). A
  higher tier takes the lower one's slot.
- **Death:** they are lost on death, the same as Thaumic Horizons' own self-infusions (checked: its death handler
  clears them all; a Soul Beacon keeps them as it keeps its own).
- Hooks: Galacticraft's cancelable `GCCoreOxygenSuffocationEvent.Pre`; mixins on Galacticraft's
  `GCPlayerHandler.checkThermalStatus`, GalaxySpace's `GSEventHandler` (pressure suit count, tier-2 padding at the
  radiation and Mercury checks) and, on players' computers, Thaumic Horizons' Vat menu (the icons). Infusion IDs are
  Thaumic Horizons' own player data (`spaceInfusionIdBase` + 1 to 9, 9101 to 9109). No new ticks: a check costs about
  40 ns, inside checks Galacticraft and GalaxySpace already make.
- Original art (`tools/gen_space_textures.py`, `docs/space-infusions-preview.png`).
- Self-test `valiertweaks selftest space` (`SpaceSelfTest`), 19 Dec 2026, 43 of 43 passed (full suite: 28 of 28 steps, 789 checks): the 8 recipes with all their
  parts found, research in free spots with real parents; planets in all three bands; with a player on real planets:
  suffocation goes ahead without Void Lungs and stops with it on the Moon (I), Mercury (II) and Haumea (III), a lower
  tier does not help on a higher band, a higher tier takes the lower one's slot; Mars' cold moves the thermal level
  without padding and not with Thermal Hide I; Venus' pressure blinds without a suit or Star Skin, not with a GalaxySpace
  space suit alone nor with Star Skin II; Ceres' radiation reaches the player without Star Skin III, also with II, not
  with III; the Vat refuses a recipe without its research, without the tier below or twice; on death they are lost as
  Thaumic Horizons' own are; a check costs 36 ns.

## 2.6.0: Moon biomes, a living alien Moon (every player needs 2.6.0: seventeen new blocks)

- With `moonBiomes=true` (section `moon` of `valiertweaks.cfg`, **off by default**), Galacticraft's Moon makes new
  chunks with ten living alien biomes instead of one bare one: **Silverwood Forest** (pale silverwood trees with glowing
  blue leaves), **Glowcap Jungle** (giant glowing fungi on lunar moss, glow vines), **Starbloom Meadows** (alien grass,
  glowing starblooms, ferns, lone trees), **Crystal Grove** (lit starglass spires, impact glass), **Mare Lakes** (still
  lakes on dark mare soil, reeds, floating pads), **Moss Craters**, **Rille Gardens** (trenches with vines on their
  walls), **Frost Hollows** (packed ice, frost ferns), **Highland Peaks** (mountains to about y 136, twisted trees,
  bare tops) and the rare **Barren Regolith** (the old grey Moon). Low ground fills with still water up to y 56, the
  Moon's one water table. Biomes are about 500 to 1,500 blocks across (`moonBiomeSize`); their IDs are `moonBiomeIds`
  (145 to 148, 150, 152 to 154, 159, 139, free in GTNH 2.9.2; a taken one turns the biomes off and the log lists free
  ones).
- Still no air: the Moon's oxygen, gravity, sky, rockets and meteors are Galacticraft's, untouched. The plants grow
  without air and have no tick cost: only the silverwood sapling ticks, at random, as any sapling does.
- Only the terrain and its decoration change. Galacticraft still makes each chunk in its own order, so its caves, moon
  dungeons (with bosses and treasure) and moon villages run as before. The surface and three blocks of moon dirt sit on
  moon rock, so GregTech's Moon ores (which only replace moon rock) form as before. The ground never goes below y 44, so
  dungeons (y 25 to about 36) stay buried. Every biome has the Moon's evolved mobs; Starbloom Meadows and Barren
  Regolith can hold villages.
- Chunks already made are not changed. Chunks are sent to players with their real biomes (F3 shows them).
- New blocks (original art, `tools/gen_moon_textures.py`; `docs/moon-textures-preview.png`): Alien Grass, Lunar Moss,
  Mare Soil, Impact Glass, Starglass, Silverwood Log, Planks (one log makes two) and Leaves (drop saplings), Silverwood
  Sapling (grows with bone meal), Glowcap Stem and Cap, Starbloom, Alien Fern, Frost Fern, Moon Reeds, Glow Vine
  (climbable) and Floating Pad. Silverwood counts as wood (`logWood`, `plankWood`, `treeLeaves`, `treeSapling`).
- Hook: a mixin on Galacticraft's `WorldProviderMoon` returns `ValierMoonChunkProvider` (a `ChunkProviderMoon`
  subclass) and `ValierMoonChunkManager`. Cost only when a chunk is made; no new tile entities.
- Self-test `valiertweaks selftest moon` (`MoonSelfTest`), three runs on seed 8675309, 19 Dec 2026, all passed:
  - Old Galacticraft terrain, fresh world (8 checks): 1,664 chunks (64 spread patches of 4x4, 24x24 round a dungeon,
    8x8 round a village): GregTech ores 600,415 (vein 462,026, small 138,389); 1 boss spawner, 1 treasure chest, 18
    spawners; 20 villagers; meteors leave meteoric iron.
  - The same world with `moonBiomes=true` (4 checks): all 1,664 old chunks load, none made again (16 have a local
    change in one or two sections: meteor fire and dungeon lava since the first run).
  - New terrain, fresh world, same chunks (59 checks): ores 600,282 (-0.02%; vein -0.9%, small +2.8%); the same
    dungeon (boss, treasure, 18 spawners, 10,706 bricks, as many by the surface as before) and village (20 villagers);
    meteors leave meteoric iron; every column's biome stored in its chunk and the same as the biome map; all ten
    biomes on the map (Meadows 17.5%, Forest 15.8%, Mare Lakes 11.6%, Moss Craters 11.4%, Glowcap 10.1%, Peaks 8.8%,
    Rille Gardens 8.4%, Frost 6.4%, Crystal 6.0%, Barren 3.9%); each biome's own blocks and features; no Moon block
    ticks but the sapling; evolved mobs spawn in every biome; the ground never below y 44; making and filling in the
    chunks 1.03x the old run's time.
  - Chunk generation, 1,024 chunks out of the world: Galacticraft 1,080 ms, Valier 873 ms (0.82x).
- `tools/moon_prune.py`: offline, server stopped: records every chunk holding an oxygen machine (and any `--merge x,z`) into
  `DIM28/valier-moon-merge/`, then drops the whole Moon (backup first), so it generates again with the biomes; dry run
  unless `--apply --backup <folder>`. On the next start Valier Tweaks puts the player-built parts of the recorded
  chunks back on the new terrain (`MoonMerge`: blocks, tile entities with their data, moon rock filled under the builds),
  once, and writes `DIM28/valier-moon-merge-report.txt`.

## 2.5.1: Essence barrels show their aspect (2.5.0 players can still join; update to see it)

- A barrel holding Thaumcraft **Ethereal Essence, Crystallized Essence** or any other item that holds aspects now shows
  its name with the aspect at the top of its front, e.g. "Ethereal Essence (Ignis)", and the aspect's icon, small, on
  the item's upper left. Other items' labels are unchanged.
- The barrel's menu, its WAILA lines and the Barrel Controller's "Holds most of" tips name the aspect too.
- Cost: the name and icon are worked out once per label update (at most every 10 ticks, only when its item changes),
  not per frame. Nothing changes on the server; without Thaumcraft nothing changes at all.
- Dev client: `gradlew runClient -PvalierDevClient=essence` (DevEssence) runs with Thaumcraft and Baubles and shoots
  essence barrels in three looks and a barrel's menu.

## 2.5.0: Filter lists in pages, 54 entries each (every player needs 2.5.0)

Every filter list now holds **54 entries in three pages of 18**: a pipe face's Allow, Deny and Void lists (and the In
lists of a split Push/Pull face), a creative pipe's source list, and a loot spawner's Allow and Void lists. The menus
keep their size: the 18 ghost slots show one page at a time.

**Players must update.** The menus and the server now talk about pages (new menu messages), so a 2.4.x jar can't
join a 2.5 server: put `valiertweaks.jar` from the link above in your `mods` folder, in place of the old one.

- **Turning pages:** the arrows and the "Page 2/3" label right under the slots, or the mouse wheel over the slots.
  - A list opens on page 1; another tab starts on its page 1 too.
  - Shift-clicking an item in your inventory puts it in the first free slot from the page shown on, and the menu turns
    to where it went. A snapshot fills as many pages as the block's items need.
- **Amounts on every page.** Pipe faces' amounts (keep, void over, Request counts) work on all 54 entries.
  - The wheel changes an amount only over the slot you clicked last (it is framed); anywhere else over the slots it
    turns the page, so scrolling a list never changes an amount by accident.
  - The amount row under the slots is now one number with - and + (shift: by 16, or 1,000 mB for fluids), as the
    other numbers in the menu. It used to be four buttons, which the page arrows needed room for.
- **Old saves load unchanged.** A 2.4 list's 18 entries are page 1 and pages 2 and 3 are free. The save format is the
  same (each entry keeps its slot number), so a list of 18 or fewer is saved exactly as 2.4.5 saved it, and an older
  jar reading a longer list keeps its page 1. An entry with a broken or doubled slot number goes into the first free
  slot rather than being lost.
- **The Pipe Configurator** copies and pastes whole lists, all three pages and their amounts. A loot spawner picked up
  with a wrench keeps both lists in full.
- **No slower with full lists.** Matching no longer walks the list:
  - Each list keeps a look-up by item and damage (and by NBT, ore name, mod and fluid when those are on). It is rebuilt
    only when the list or its settings change. Only entries of the same item get an NBT check.
  - Fluid entries are looked up once per change, not on every transfer.
  - A Request face with more than 18 entries looks at 18 a transfer while things are moving and goes on from there
    next time. One with nothing to do still looks at all of them before it sleeps.
  - A menu is sent only the page it shows (and how many entries each list has, for the tabs), never every entry.
  - New self-test steps, in `selftest all`: `filterpages` (paging, saving, old saves, matching on page 3,
    the configurator, pipes and a loot spawner end to end) and `filterperf` (lists of 54 against 2.4.5's 18; see
    Build and test).

## 2.4.5: Fixes from live play (2.4.x players can still join; update for the client-side parts)

- **Pipe Configurator copies again.** A sneak-right-click on a face copied its settings and cleared them in the same
  click: the click's second packet (use item) reached "sneak-right-click the air: clear". Now it clears only when
  you look at no block. That part is on the server, so it works for 2.4.4 clients too. With 2.4.5 the client no
  longer sends the second packet at all.
- **Creative pipes supply out of the box.** A new creative pipe's source starts on Pull and its faces on Push, so
  setting the source's Allow list is all it takes. Before, both started on Provide, which only answers Request faces,
  so a fresh creative pipe beside a chest moved nothing.
  - Creative pipes placed before keep their saved modes. Set the source to Pull and the face to Push.
  - The source menu now says why nothing moves: an empty Allow list, Provide with no Request face, or Pull with no
    Push face.
- **A pipe menu keeps a typed tag** when you leave the box with Esc or close the menu with Esc or the inventory key.
  Before, the menu closed on the server first and the tag was dropped. This part is client-side.
- **Wisp spawners give Wisp Essence.** A Thaumcraft wisp picks its aspect on its first tick, and a loot spawner's mob
  never ticks, so it dropped nothing. The spawner now picks the aspect as the wisp would. Spawn data naming one, such
  as `{Type:"ignis"}`, keeps it.
- **Valier Grid, checked against a source** (live: "1 LV machine drained reserves quickly", "plugs didn't send power
  to cables"). The new `gridbalance` step measures where every EU goes over 60 s.
  - **Normal:** an idle LV machine fills its internal buffer once (an LV hull 2,112 EU, an electric furnace 2,048) and
    then takes nothing. A working LV furnace takes exactly its 4 EU/t. Plugs with nothing to send to fill their own
    4-tick buffer and stop.
  - **Normal, but it looks like a drain:** with a Cell on the network, Plugs keep taking their full rate until the
    Cell is full. An LV Cell holds 1,000,000 EU, so a battery bank behind a Plug empties into the Cell. Nothing is
    lost: it is stored there.
  - **Fixed: an energy loop.** A Point whose GregTech cable led back into a Plug of the same network handed energy
    round and round, losing the cable's loss on every lap: about 1 EU a tick from a full Cell with nothing running
    (1,201 EU in 60 s on the test). A network's own Plugs now refuse what its Points are sending out. Another
    network's Plugs still take it.
  - **Fixed: a limit under one packet.** A Plug or Point limited below its tier's voltage (the menu went down to
    1 EU/t) took or sent nothing to GregTech blocks, which move whole packets. It now never goes below one packet a
    tick (32 EU/t at LV), and saved limits below that read as one packet.
  - **Roles shown:** the tooltip and WAILA say "Plug: takes power IN from cables, generators and batteries" and
    "Point: sends power OUT to cables and machines". WAILA and the menu warn "Nothing on this network sends power
    out: add a Grid Point" when a network has Plugs and no Point. The menu already shows in, out and stored.
- **Recipe clashes fixed** (found by Valier Magic 1.7.3's `recipes.conflicts` scan). Grid Plugs, Points and Cells and
  Satchel and Flask Upgrades are made from only a few common parts, which are also inside bigger GregTech recipes.
  So an assembler holding, say, Super Tank IV's parts also matched the EV Flask Upgrade. Their assembler recipes now
  take a programmed circuit: Plugs 21, Points 22, Cells 23, Upgrades 19.
- **`valiertweaks selftest all`** runs all 25 steps one after another (each 5 s after the last one's SUMMARY, with a
  10-minute watchdog) and ends with a `RUN DONE` line. `selftest all:a,b` runs just those steps the same way.
  - It keeps the order of the 2.4.4 run, where the steps were sent one at a time.
  - It starts each step at the start of a tick, as a typed command runs. Started at a tick's end, gridperf's Grid blocks
    joined a tick late, and the machines it had just given its points were wiped.
  - It leaves 5 s between steps. Started on the very next tick, satchels' Railcraft tank didn't form.

## 2.4.4: Barrel skins (2.4.x players can still join; they see every barrel in Classic)

Valier Barrels and the Barrel Controller come in five looks: **Classic** (as before), **Dark oak**, **Machine hull**,
**Gilded** and **Sci-fi** (32x32, drawn by Codex). Only the look changes: a barrel's tier still shows in its frame
and bands, and the count still reads. Sci-fi's front has no label panel: the item is drawn a little larger and the
count sits on its dark strip.

- **Picking a look before placing:** hold the barrel or controller and **sneak + turn the mouse wheel**. The whole
  stack in the hand changes; "Look: ..." shows beside the hotbar for two seconds.
- **Changing a placed one:** the **Look** button in its menu (a barrel: sneak + right-click with an empty hand; the
  controller: right-click with an empty hand). Click for the next look, right-click (or the mouse wheel) for the one
  before. Free; it needs the right to change the block (claims).
- **Marks:** a locked barrel shows a small iron door, and a voiding one a lava bucket, in the bottom corners of its
  front, beside the count.
- **It stays with the block:** picked up with a wrench or broken, the item keeps the look and shows it, and the block
  placed again has it. Upgrades and channel links leave it alone (each linked barrel keeps its own look). Empty
  barrels of one look stack.
- **The controller** can now be picked up with a wrench too (sneak + right-click), like a barrel.
- **Cost:** none while the game runs. Nothing ticks. A block's faces pick their textures when its chunk is drawn, as
  they already did for the facing; the item only draws differently when it has a look. The marks are drawn only on
  locked or voiding barrels whose label is drawn (within 16 blocks, from the front).

## 2.4.3: Grid blocks and Valier pipes connect to GregTech cables and pipes (server side; 2.4.x players can still join)

GTNH uses GT6-style cables and pipes (`gt6Cable`, `gt6Pipe`). A GregTech cable or pipe only connects on the sides a
player connects it, so a block placed next to an existing one isn't connected.

### Valier pipes and GregTech pipes
- **Item pipes:** placing a Valier item pipe now connects the GregTech item pipes next to it on the side facing it, as
  a wrench would. It only connects pipes you may change (claims).
  - A Push face sends items into the GregTech pipe, which carries them on.
  - A GregTech item pipe delivers into the Valier pipe through a **Provide** or **Push/Pull** face, on to the network's
    Push faces.
  - Only GregTech item pipes push into Valier pipes this way. Machines that push their output into item ducts can't, so
    a face left on Provide doesn't start taking a machine's output.
  - **For a GregTech item pipe placed before 2.4.3:** use a wrench on its side facing the Valier pipe. Before 2.4.3 it
    couldn't connect at all.
- **Fluid pipes** needed no change. A GregTech fluid pipe lets fluid in and out on a side with no tank, so Valier fluid
  pipe faces fill it (Push) and drain it (Pull) whether or not it's connected. It just doesn't draw a connection.

### Grid Plugs and Points and GregTech cables
- **Placing a Grid Plug or Point** now connects the GregTech cables next to it on the side facing it, as wire cutters
  would. It only connects cables you may change (claims).
- **For one placed before 2.4.3:** use wire cutters on the cable's side facing the Grid block. Placing a cable by
  clicking on the Grid block also connects it.
- **WAILA** on a Plug or Point says when a cable next to it isn't connected.
- **Arms** are drawn only to connected cables. This needs the 2.4.3 jar on your computer; older jars still draw them.
- **Unconnected cables:** a point no longer asks its network for power for a cable that isn't connected to it.

## 2.4.2: separate In and Out lists on Push/Pull faces (an advanced option)

For a machine you both feed and empty through one face. A Push/Pull face's menu has a small button beside the list
tabs:
- **Both** (as before): Allow, Deny and Void filter both what the face pulls out of the block and what other faces
  send into it.
- **Click it** to split the lists. There are then two sets, and the button shows which one the tabs edit:
  - **Out:** what this face pulls out of the block. An Allow amount leaves that many in; Void destroys in the block.
  - **In:** what other faces send into the block. An Allow amount fills up to it; Void destroys what doesn't fit.
- **Example:** a machine makes steam and takes water. With Allow steam on Out and Deny steam on In, the face pulls
  the steam out, and no steam pulled from elsewhere is ever pushed back into the machine. Water still goes in.
- **Right-click** the button for one set of lists again. The In lists are kept (unused) in case you split again.
- **Other places:** the Valier Configurator copies the split and both sets. WAILA shows "Out lists" and "In lists".
  Other modes ignore the split.
- **Older jars:** a 2.4.0 or 2.4.1 client still joins and sees the face as it was. Only 2.4.2 menus show the button.

## 2.4.1: the Valier Logistics quest line (server side; 2.4.0 players can still join)

A new BetterQuesting tab, **Valier Logistics**, right after GTNH's "Handle Logistics with Pipes". It has 36 quests that
teach Valier pipes, Valier Barrels and the Barrel Controller, and the Valier Grid, by GregTech tier:

- **Start:** "Valier Logistics", open from the beginning.
- **Pipes (Steam on):** Basic pipes, the six face modes, keeping a machine stocked with a Request face, the Allow, Deny
  and Void lists, priority and spread, fluid pipes and the Valier Configurator. Then Advanced (LV), Elite and Wireless
  with tags (MV), Superior (HV) and Ultimate (EV).
- **Barrels (from the start):** the barrel and its clicks, lock, keep and void, linked barrels on channels, the Barrel
  Controller, and controllers with pipes and AE2. Then Barrel Upgrades LV to LuV, each at its tier.
- **The Valier Grid (LV on):** Plug and Point, networks, Points on GregTech cables, Grid Cells, the Grid Controller
  (MV), and Plugs or Points MV to UV.

**Barrel Upgrades without circuits:** each tier is now 4 of its plates in the corners, 3 pistons, a chest in the middle
and a rod of the same metal, with no circuits and no tools (the assembler: 2 plates, 2 pistons, the chest and the
rod). That follows GTNH's own Storage Drawers upgrades, which take no circuits either (4 plates, a rod, a plate in the
middle and 3 Upgrade Templates), a little dearer because the metals are GregTech's tier metals (steel at LV up to
chrome at LuV) and each tier holds 8 times more. Players on 2.4.0 can still join, but their NEI shows the old recipe
until they update.

Each age's first quest needs GTNH's milestone quest for that tier. Rewards are GTNH's own loot bags and coins for the
tier. Crafting and retrieval tasks never take your items.

**How it gets there:** the mod adds the tab to the server's live quest database by itself, when BetterQuesting loads
it (server start) and after `/bq_admin default load` (as after a pack update), only when it is missing or out of date.
- It only adds or updates its own quests (fixed ids) and keeps everyone's progress, even through a pack update.
- It backs up the whole quest database first, to `World/betterquesting/backup/valiertweaks-<time>/` (the newest 10 are
  kept).
- It never touches GTNH's DefaultQuests files.
- `questsAutoInstall` (category `quests`, on) turns it off.
- `/valiertweaks quests` (ops) shows the last run; `quests check` counts what it would do; `quests install` runs it.

The quests are written in `quests/make_specs.py`, then `tools/build_quests.py` (from Valier Magic's) checks them against
GTNH's own quests and writes `assets/valiertweaks/quests/bundle.json`.

## 2.4.0: the Valier Barrel Controller (every player needs 2.4.0)

A new block, so every player needs Valier Tweaks 2.4.0 (a 2.3 jar can't join a 2.4 server).

- **Valier Barrel Controller:** one block in front of every Valier Barrel touching it, or touching a barrel that does.
  Whatever goes in (hoppers, pipes, conveyors, a right-click, AE2) goes to the barrel holding that item. See
  [Valier Barrel Controller](#valier-barrel-controller-240).
- **Valier pipes and the controller:** Push, Pull, Request and Provide faces all work on it, Wireless ones too. A
  Request face on a machine asking for charcoal gets charcoal from whichever barrel holds it; the controller finds it
  with one lookup, not by looking through slots.
- **AE2:** one storage bus on the controller sees every barrel behind it.


Players don't need a new jar for these: a 2.3 jar on their computer still joins.

- **Endless wands (2.3.5):** the server console's `/valier wand <player>` makes a Thaumcraft wand named "Endless Wand"
  (the pack's biggest plain rod with its cheapest caps) that belongs to that player.
  - While it is in its owner's inventory, or in a menu they have open (an Arcane Worktable's wand slot, a chest), the
    server keeps its six primal vis full (it looks every 4 ticks).
  - In anyone else's hands it's a plain wand that runs dry.
  - A wand made for a player who is offline waits for their next login.
  - Only the console can run it; players can't, ops included.
  - It only ever fills to the wand's own capacity: Thaumcraft draws the vis bars at their real height, so an over-full
    wand would paint them across the screen.
  - Config `thaumcraft` / `endlessWands`.
- **Op lock (2.3.4):** `permissions` / `opLock`: only the server console can op anyone. `opQuiet`: the console's `/op`
  and `/deop` tell nobody in game.
- **WorldEdit by rank (2.3.4):** `permissions` / `worldEditRanks`: a ServerUtilities rank with `worldedit: true` gets
  WorldEdit without op.
- **Wireless pipes (2.3.4):** a Wireless pipe joined into other pipes counts for the whole network (see Tags under
  Valier pipes).

## 2.3.3: Satchels on chests, refill and hotbar restock, send home to a barrel channel, ore dictionary on barrels, /valier cost

- **Sneak + right-click a container with a Satchel** (a chest, a double chest as one, a barrel, a machine, anything with
  an inventory). What it does is the Satchel's new container mode (the chest button in its menu; click for the next
  mode, right-click for the one before):
  - **put the selected item in** (the default),
  - **put everything in**,
  - **take out** what the Satchel holds (with "new items" on, anything; nothing it takes is ever destroyed by void
    overflow, which is only for things picked up off the ground),
  - **off** (the click places the selected item, as before).

  Every slot leaves its keep amount. A sided container is filled by the face clicked (a furnace's top is its input). A
  Valier barrel moves any count in one click. Claims are respected. A chat line says why when nothing moved.
- **Refill (per slot):** keep this many of the slot's item in your inventory, topped up from the Satchel twice a
  second (64 is a stack of blocks; shift-click the + for steps of 64). It waits while a chest or other menu is open,
  so what you put away doesn't come straight back. A blue mark (bottom right) shows a refilling slot.
- **Hotbar restock (for the whole Satchel, on by default):** when the stack in your hand runs out (the last block
  placed, the last pearl thrown, the last food eaten, a tool broken), a stack of it from the Satchel takes its place.
  Moving a stack away doesn't count as running out.
- **Send home (per slot):** link the slot to one of your team's barrel channels (the barrel button: click for the
  next channel that takes the slot's item, right-click for off). Picked-up items fill the slot to its keep amount, and
  the rest go straight into the channel, wherever its barrels are, loaded or not. A full slot empties into the channel
  before anything would be destroyed. What the channel can't take stays in the Satchel. Only your team can send: a
  Satchel given to someone else sends nothing. A green mark (top middle) shows a slot sending home. With refill on the
  same slot, give it a keep amount, or send home leaves nothing to refill from.
- **The Satchel's settings are in a panel on the right of its menu.** The new buttons made the menu too tall for a LuV
  Satchel at GUI scale 4.
- **Ore dictionary on barrels:** a new button in a barrel's menu. When on, items sharing an ore name with the barrel's
  item go in as its item, so one barrel takes every mod's copper ingots. This works by hand, with hoppers and with
  pipes. AE2 still sees each item apart and only offers the barrel's own item. It belongs to the channel, as lock and
  void overflow do.
- **Small safety fixes:**
  - A Satchel is never put into another Satchel (or Flask).
  - A barrel no longer swallows a Satchel or Flask right-clicked on it.
- **`/valier cost` (ops and the console):** how much server time Valier's own blocks and tweaks take, so lag can be
  pinned on them or ruled out without a profiler. `/valier` is now another name for `/valiertweaks`. For each part, costliest
  first: ms a tick over the last 10 seconds, over the last minute, the worst tick of the minute, and what is loaded.
  The parts are pipes, the Grid, barrels, Satchels, loot spawners, XP crafters, tree felling and peaceful dimensions.
  The last line is the total against the server's own tick time and TPS. On the test server, just after its self-tests:

  ```
  Valier cost, ms of server time a tick: last 10 s, last 34 s, worst tick.
   Tree felling: 0.101, 0.145, worst 2.020
   Pipes: 0.014, 0.018, worst 3.107 (0 pipes in 0 networks)
   Grid: 0.009, 0.017, worst 2.357 (0 blocks in 1 networks)
   ...
  In all: 0.127 ms a tick, 0.194 over the minute, worst tick 5.113, 7.1% of the server's 1.8 ms tick (20.0 TPS).
  ```

  Worst ticks of a few ms right after a start are one-off loads of saved data.

  It is measured all the time: two clock reads around each Valier tick handler (about 50 ns each), kept for a minute.
  Not counted: time other mods spend calling into Valier blocks. A hopper or AE2 filling a barrel is in their own
  time; Valier pipes filling one is in the pipes' time.
- **Needs 2.3.3 on players' computers** (the new menu and buttons). With an older jar the server still does the clicks,
  refill and restock.

## 2.3.2: shift-click into the Satchel, selecting from your inventory, Flasks on tanks, the selected slot framed

- **Fixed: shift-clicking a stack in your inventory into a Satchel or Flask looked like it did nothing** until the next
  click. The server put it in, but the game never told your screen (it expects the screen to have guessed the result,
  and it can't guess what a Satchel takes). The server now sends your inventory after such a shift-click.
- **Selecting:** ctrl-click or middle-click a slot, as before, or ctrl-click or middle-click an item in your own
  inventory below to select the Satchel slot holding it (a Flask: the tank holding the fluid in that bucket or cell).
- **The selected slot or tank has an orange frame**, drawn over its item or fluid (a fluid covered the old blue
  background completely, so the Flask's selected tank never showed).
- **Flasks on tanks:** right-click a tank or machine holding fluid to take it into the Flask; right-click an empty one
  to put the selected fluid in; sneak-right-click always puts in. It now comes before the block's own right-click, so
  Railcraft's iron and steel tanks (any wall, gauge or valve), GregTech's tanks and machines and other tanks with a menu
  work too. A Flask never pours its fluid out on top of a tank. When the selected tank is empty, the tank that just took
  fluid (from a tank, a source block or a bucket) becomes the selected one, so the next click puts it in again. A short
  chat line says why when nothing moved (no room, nothing selected, the tank doesn't take it).
- All of it is on the server except the frame and selecting from your inventory, which need 2.3.2 on players'
  computers.

## 2.3.1: Satchel menus stay open, barrels in WAILA and Holo Glasses, small Grid Plugs and Points, loot spawners push into pipes, a Creative barrel

- **Fixed: a Satchel's or Flask's menu closed again as soon as it opened** (right-click in the air). After every
  right-click the game swaps the held item for an equal copy of it, and the menu took that for the Satchel leaving the
  hand. It stays open now until it is closed (a different item in that slot still closes it).
- **Barrels in WAILA**, as JABBA's: what one holds ("640 of 32,768 Iron Ingot"), its tier and size in stacks, its
  channel, lock and void overflow. WAILA option "Valier barrels".
- **Holo Glasses (HoloInventory) show a barrel's whole count**, not the one stack its output slot gives automation.
- **Grid Plugs and Points are small nodes**, as Flux Networks' are: a core half a block wide (the face, small, with the
  network's ring of light) and an arm with a plate out to each energy block beside it (GregTech, IC2 or RF). Their
  collision follows the core and arms. Cells and the Controller stay full blocks.
- **Loot spawners push into Valier pipes.** A pipe face left on Provide (the default) or set to Push/Pull on a loot
  spawner takes each batch as it is made and sends it on to the network's Push faces (then Request faces short of it),
  with that face's Deny, Allow and Void lists. No Pull face is needed. A Pull face on a spawner still pulls from its
  store on its own timer, as before.
- **Loot spawner menu: upgrade buttons.** Under the status: Looting and Speed with - and + (one Looting or Speed item
  in from anywhere in your inventory, or one back out), and XP bottles and Damaged as Yes/No buttons (Yes on XP bottles
  and No on Damaged take their gold or emerald block from your inventory, and switching back gives it back). The
  tooltips say the level, how many are in it, how many more the next level takes, and what each costs. Sneak-clicks
  with the blocks still work.
- **Creative barrel** (creative tab and NEI only: no recipe, no upgrade): right-click it with an item and it gives that
  item without end (the stack stays in your hand; right-click with another item to change it). Left-click, hoppers,
  pipes and AE2 take as much as they like. It takes nothing in, unless its void overflow is on: then its item goes in
  and is destroyed. It can't be linked. WAILA and its label say "Endless".
- The Satchel fix, the Holo Glasses count and the spawner pushing into pipes need only the server's jar; the small
  nodes, the WAILA lines, the spawner menu's buttons and the Creative barrel need 2.3.1 on players' computers. 2.3.0
  players can still join a 2.3.1 server.

## 2.3.0: Valier Barrels (linked), Satchels and Flasks, the Valier Grid

- **Valier Barrels** hold lots of one item, in 7 tiers (Basic to LuV, 64 to 16,777,216 stacks). Barrels on the same
  **channel** share one store, anywhere, in any dimension, loaded or not: take one of 640 iron ingots out of any of
  them and every one shows 639. Lock, keep (automation leaves that many), void overflow, comparators, AE2 storage buses
  see the whole count. See [Valier Barrels](#valier-barrels-230).
- **Valier Satchels (items) and Flasks (fluids)**, LV to LuV and Creative: picked-up items go into a Satchel first;
  place blocks from it; a Flask picks up and places fluids and fills and drains tanks. The **Satchel Dock** lets pipes,
  hoppers and AE2 reach what a docked one holds. See [Satchels and Flasks](#valier-satchels-flasks-and-the-dock-230).
- **The Valier Grid**: wireless EU and RF, LV to UV. Plugs take power in, points send it out (GregTech machines at their
  own voltage, so nothing explodes), cells store it, the controller charges players' items. See
  [the Valier Grid](#the-valier-grid-230).
- **Every Valier recipe has a cheaper GregTech assembler version** (since 2.2.0).
- **The Pipe Configurator is the Valier Configurator** now: it copies and pastes Grid settings too.
- Players need 2.3.x to join a 2.3 server.

## 2.2.0: the loot spawner menu and loot filter, assembler recipes

2.2 was never released on its own: it ships in 2.3.0.

- **A loot spawner's menu**: right-click it (players who may change it). Its store (take the loot it is keeping), and
  its **loot filter**: an **Allow** list (only what it names comes out) and a **Void** list (what it names is destroyed
  as it is made; wins over Allow). Each list matches items or whole mods, by damage, **NBT** (one enchanted book, not
  another) and ore dictionary, as pipe lists do. XP bottles are filtered too. See [the loot spawner menu](#loot-spawner-menu-and-loot-filter-220).
- **Every Valier recipe has a GregTech assembler recipe** that costs less: about half the metal or bulk and no tools,
  the GT parts (circuits, conveyors, pumps, emitters) still one each. E.g. 8 Advanced pipes from 6 Basic ones (8 by
  hand).
- Players need 2.2.x to join a 2.2 server.

## 2.1.0: faster pipes, three filter lists, void, spread, WAILA, pick-up, copy settings, creative pipes

- **Two faster tiers:** Superior (HV) and Ultimate (EV). An Ultimate fluid face moves 640,000 L/s, against GregTech's
  Huge Dark Steel pipe's 111,360 L/s and Huge Potin's 24,000 L/s.
- **Three filter lists on every face at once:** Allow, Deny and Void, for items and fluids. Deny wins over the other
  two.
- **Void:**
  - a pulling face destroys what its Void list names in its block (keeping any amount you set);
  - a pushing face destroys what is sent to it and doesn't fit (overflow trash).
- **Priority is strict now**, and each pulling face picks how equal priorities share: in order, round robin or even
  split. In 2.0, the turn-taking could send things to a lower priority while a higher one still had room.
- **WAILA shows what each face does and what is flowing through the network.**
- **The wrench** picks a pipe up (sneak-right-click its centre).
- **The Pipe Configurator** copies a face's settings onto other faces.
- **Creative item and fluid pipes** make endless items or fluid for ops and creative players.
- **Joining:** a 2.1 server asks players for 2.1.x, so everyone updates from the link above. A 2.0 jar can't join a 2.1
  server, and a 2.1 jar can't join a 2.0 server.
- **2.0 faces keep working.** A whitelist becomes the Allow list, and a blacklist becomes the Deny list.

## 2.0.0: one jar, its own blocks, and pipes

- **One jar for everyone.** Put the jar in the server's and every player's `mods` folder, and delete
  `valierclient-*.jar`. If it is left in, Forge stops at start-up with a "duplicate mods" screen naming both files.
- **Joining:** a server with Valier Tweaks asks a joining player for the same major.minor version (any 2.1.x for 2.1).
  Fixes that only change the server don't need a new download. A player with it can still join servers without it.
- **Loot spawners and XP crafters are real blocks now** (Valier Loot Spawner, Valier XP Crafter).
  - Existing ones become the new blocks where they stand, the first time their chunk loads with 2.0.0.
  - They keep everything. A loot spawner keeps its mob, settings, upgrades, paid blocks and loot held. A crafter keeps
    its recipe, XP held, tank, slots and store.
  - Old items place the new blocks: a wrench's vanilla spawner item, or a crafter that was a GregTech tank item.
  - All clicks and recipes are as before.
- **Valier pipes:** item and fluid pipes, see below.
- **Removing the mod later** deletes its blocks from the world. Run `/valiertweaks revertblocks confirm` (ops, console)
  first: it turns loot spawners and XP crafters back into marked vanilla spawners and GregTech tanks.
  - Crafters' stores drop on top.
  - Loot spawners are only reverted in loaded chunks.
  - Pipes can't be kept.

## Valier pipes (2.0.0; 2.1.0 added tiers, the three lists, void, spread, WAILA, pick-up, the configurator, creative pipes)

Item pipes and fluid pipes move things straight from block to block. Nothing travels along the pipe, so a pipe holds
nothing in transit. They are built to cost the server as little as possible:

- **Pipes never tick.** Placing, breaking or changing one only marks it; the pipes joined to it are worked out again at
  the end of that tick. Idle pipes cost nothing at all.
- **Only pulling and Request faces work.** Each runs on its tier's interval, from one queue ordered by when each is due.
  - A face that finds nothing to do waits twice as long each time, up to `pipeMaxSleepTicks` (5 s).
  - A change inside the block it touches wakes it at its next interval.
  - All pipe work is capped at `pipeBudgetMicros` a tick; anything still due waits for the next tick.
  - Faster tiers move bigger batches at the same interval rather than running more often, so they cost about the same.
- **Never loads a chunk.** A face whose block is in an unloaded chunk waits for that chunk.
- `/valiertweaks pipes` (ops) shows the networks, the working and sleeping faces, transfers and the time spent.
  `/valier cost` (2.3.3) shows their time per tick next to everything else Valier does.

**Laying them:**
- A pipe joins pipes of its kind (any tier) and any block beside it with an inventory (item pipes) or a tank (fluid
  pipes).
- A pipe never joins a block in a chunk claimed by a team its owner (whoever placed it) isn't in or allied with.
- **The wrench (sneak-right-click):** on an arm, it shuts that side or opens it again. On the pipe's **centre**, it picks
  the pipe up into your inventory, with anything its faces were holding back (2.1.0).
- Pickaxes break pipes as before.

**Faces.** Where a pipe touches a block, a coloured plate shows that face's mode:

| Mode | Colour | What it does |
|---|---|---|
| Provide (new faces) | green | Passive. Request faces may take what they ask for from this block. With "Overflow" on, it also takes what pulling faces can't put anywhere else (a barrel as the network's buffer). |
| Push | blue | Passive. Pulling faces put things into this block. |
| Pull | orange | Every interval, takes up to its amount out of this block and sends it to Push faces, then Request faces short of it, then overflow Provide faces. |
| Push/Pull | teal | Both: pulls out of its block, and takes in what other faces send (a buffer). Its lists can be split into In and Out sets (2.4.2). |
| Request | purple | Keeps what its Allow list names stocked in this block, taking only what's missing from Provide faces. Each entry keeps its own amount; without one, a stack (fluids: 1,000 mB). |
| Off | grey | Leaves the block alone. |

Nothing moves until some face pulls or requests. For example, a chest on a Provide face (no setup) and a machine on a
Request face asking for iron: the machine is kept stocked from the chest.

**A face's menu:** right-click the arm touching a block. Sneak-right-click it with an empty hand to cycle the mode
instead. The menu has:
- the mode;
- redstone: always, only with a signal, or only without one;
- on pulling faces, the **spread** (see below); on Provide faces, overflow;
- the priority (higher first);
- the amount per transfer (up to the tier's most) and the interval (never faster than the tier);
- the **tag**;
- the three **filter lists**.

**Filter lists (2.1.0).** Each face has three lists, picked by the tabs over the filter. All three work at once.
- **What each list has:** 54 entries in three pages of 18 ghost slots (2.5.0; 18 before). The arrows and "Page 2/3"
  under the slots, or the mouse wheel over them, turn the page.
  - Click a slot with an item to set it (a stack sets an amount too); right-click to clear it.
  - The mouse wheel over the slot clicked last changes its amount; so does the number under the slots.
  - Items dragged from NEI work too, so nobody needs to own the item.
- **Each list is a whole filter of its own:**
  - what it matches: the listed items, anything from their mods, or (Allow and Deny) anything the block already holds;
  - damage: same, any, or only undamaged or damaged tools and armour (also 25, 50 or 75% worn or more);
  - NBT: same or any;
  - ore dictionary: on or off;
  - a snapshot button (the block's items become the list) and a clear button.
- **Deny:** what it names is never moved or destroyed by this face. It wins over the other two lists.
- **Void:**
  - On a Pull or Push/Pull face, what it names is destroyed in the face's block, within the face's amount per transfer.
    No destination is needed.
  - On a Void entry, an amount means "keep this many". For example, "Cobblestone, 1,000" destroys only the cobblestone
    over 1,000.
  - On a Push or Push/Pull face, what it names that is sent to this face and doesn't fit in the block is destroyed.
    The block is filled first, so with priority this is overflow trash: a priority-10 chest fills, then the rest is
    voided.
  - Void isn't used on Provide and Request faces.
- **Allow:** only what it names passes; an empty Allow list lets everything through. Its amounts are how much to keep in
  this block:
  - pulling and providing faces only give what is over the amount;
  - pushing faces fill up to it;
  - Request faces keep it stocked.
- **Fluids:** fluid faces use the same lists. An entry holding a fluid (a bucket, a cell, NEI's fluid) names it, and
  amounts are in mB.

**Priority and spread (2.1.0).**
- Destinations always fill strictly by priority (higher first): a lower priority only gets what the higher ones can't
  take.
- Push faces come first, then Request faces short of it, then overflow Provide faces.
- How equal priorities share is the pulling face's **spread** setting:
  - **In order:** the first fills first, then the next, and so on. Equal priorities always go in the same order (by
    place). To get "1, 2, 3", give them priorities 3, 2, 1.
  - **Round robin** (default): they take turns, one transfer each.
  - **Even split:** each transfer is shared equally, so 64 into three chests is 22, 21, 21. What one can't take goes to
    the others, then to the next priority.

**Tags:** a face only trades with faces carrying the same tag (no tag with no tag).
- On ordinary pipes that means channels within the pipes joined together.
- On **Wireless** (and creative) pipes it means links: a tagged face trades with every Wireless face of the same tag,
  anywhere, as long as both are in loaded chunks. "001 in, 001 out". Wireless pipes don't need to be joined by pipes.
- Since 2.3.4 a Wireless pipe joined into other pipes counts for the whole network. Every tagged face on that network
  links too, even one on a Basic or Elite pipe. Example: a Wireless pipe joined to an Elite pipe whose face on a machine
  is Push, tag Steam1, gets steam from your Steam1 Pull faces anywhere. Before, only the Wireless pipe's own faces
  linked. Items and fluids work the same way.
- Links work in any dimension (`pipeWirelessCrossDimension`).
- Tags are private to the pipe owner's ServerUtilities team (or to the owner alone without a team), so nobody else can
  send to or take from yours.

**Exact transfers:**
- It takes out first, and what really came out is what counts (some barrels and machines give a little more or less
  than they show).
- Then it puts in as a vanilla hopper does: stacks first, never past the block's stack limit.
- What nothing took goes back. If it can't, the face holds it and hands it on first next time. It holds a few stacks at
  most (`pipeHeldStacks`), and they drop if the pipe breaks.
- A double chest is one inventory, and a face never moves things into the block it takes them from.
- Slots and tanks follow the block's own rules for the side the pipe touches.

**Tiers and recipes.** Amounts and intervals are in the config, `pipes` section. The "per second" figures are for one
pulling or Request face.

| Tier | Per transfer | Every | Per second (items / fluid) | Recipe |
|---|---|---|---|---|
| Basic | 8 items / 1,000 mB | 20 ticks | 8 / 1,000 L | 6 bronze plates, 2 glass panes, a hopper (item) or bucket (fluid): 8 pipes |
| Advanced | 32 / 4,000 mB | 10 ticks | 64 / 8,000 L | 8 Basic around an LV conveyor (item) or LV pump (fluid): 8 |
| Elite | 64 / 16,000 mB | 5 ticks | 256 / 64,000 L | 8 Advanced around an MV conveyor or MV pump: 8 |
| Superior (2.1.0) | 160 / 40,000 mB | 5 ticks | 640 / 160,000 L | 8 Elite around an HV conveyor or HV pump: 8 |
| Ultimate (2.1.0) | 320 / 160,000 mB | 5 ticks | 1,280 / 640,000 L | 8 Superior around an EV conveyor or EV pump: 8 |
| Astral (2.25.0) | 1,280 / 1,280,000 mB | 5 ticks | 5,120 / 5,120,000 L | 8 Ultimate around a LuV conveyor or pump: 8 |
| Celestial (2.25.0) | 5,120 / 10,240,000 mB | 5 ticks | 20,480 / 40,960,000 L | 8 Astral around a UV conveyor or pump: 8 |
| Cosmic (2.25.0) | 20,480 / 81,920,000 mB | 5 ticks | 81,920 / 327,680,000 L | 8 Celestial around a UEV conveyor or pump: 8 |
| Eternal (2.25.0) | 81,920 / 655,360,000 mB | 5 ticks | 327,680 / 2,621,440,000 L | 8 Cosmic around a UMV conveyor or pump: 8 |
| Wireless | 256 / 64,000 mB (64 / 16,000 before 2.25.0) | 5 ticks | 1,024 / 256,000 L | an Elite pipe, an ender pearl, an MV emitter and an MV sensor: 1 |
| Astral to Eternal Wireless (2.25.0) | as the wired pipe | 5 ticks | as the wired pipe | that pipe, an ender pearl, an emitter and a sensor of its part's tier: 1 |
| Creative (2.1.0) | 4,096 / 1,000,000 mB | 5 ticks | endless | none: creative tab and NEI only |

For comparison, GregTech's fluid pipes (GTNH 2.9.0) carry a whole line's worth:

| GregTech pipe | Per second |
|---|---|
| Huge Potin | 24,000 L |
| Huge Dark Steel | 111,360 L |

**Creative pipes (2.1.0).** A creative item or fluid pipe makes endless items or fluid.
- **The source menu:** right-click the pipe's **centre**. It has:
  - an Allow list of what to make (items; or buckets, cells or NEI fluids);
  - a mode: Pull (pushes into Push and Request faces, by priority and spread), Provide (only Request faces take from
    it) or Off;
  - the amount, interval, spread and tag.
- **Where it reaches:**
  - Its sides work as ordinary faces too.
  - With a tag it links wirelessly like a Wireless pipe (same team), so it needs no block beside it.
  - What nobody takes simply isn't made.
- **Who can use it:**
  - Only ops and players in creative mode can place one, change its menus or wrench it up.
  - It can't be broken in survival, and explosions can't break it.

**Pipe Configurator (2.1.0)** copies settings, as EnderIO's conduit probe does.
- **Recipe:** shapeless: a Basic item pipe, a Basic fluid pipe, redstone and paper.
- **Copy:** sneak-right-click a pipe's arm. It copies that face's mode, amount, interval, priority, redstone, tag,
  overflow, spread and all three lists, but never what the face holds.
- **Paste:** right-click another face on the same kind of pipe (item to item, fluid to fluid). Claims are respected.
  Amount and interval still keep to the target tier's limits.
- **Creative pipes:** a creative pipe's centre copies and pastes its source settings, only onto another creative pipe's
  centre.
- **Clear:** sneak-right-click the air.
- **Tooltip:** shows what the configurator holds.

**WAILA (2.1.0, WAILA option "Valier pipes").**
- **Looking at an arm where it touches a block:**
  - that face's mode, tag, priority and spread;
  - how many entries each list has;
  - what it moved and voided over the last minute;
  - the last thing it moved and when;
  - anything it is holding back.
- **Looking at the centre:**
  - the network: pipes, working faces, and those waiting;
  - **what is flowing through it**: the things its working faces moved most over the last minute;
  - what was voided;
  - a creative pipe's source.

Pipes hold nothing in transit, so the flow is what's "in" the pipe system. The server sends the data only for pipes
someone is looking at, every quarter second.

Loot spawners and XP crafters work with pipes: pipes can take from both. One with only a Valier pipe pulling from it
(Pull or Provide) works; before 2.0, with nothing to push into, it would wait for "no output". From 2.3.1 a loot spawner
also pushes into the pipe: a face on it left on Provide or set to Push/Pull carries each batch straight to the
network's Push faces (then Request faces short of it), by that face's lists, with no Pull face anywhere. A Pull face
pulls from the spawner's store on its timer, as before (so it keeps the pipe tier's rate).

## Loot spawner menu and loot filter (2.2.0)

- **Opening it:** right-click a loot spawner (sneak-clicks still do what they did). Players who may change it (its
  claim's members) get the menu; anyone else gets its status, as a sneak-right-click with an empty hand gives.
- **Top:** the mob and how many a batch, what it is doing (hover for the full status).
- **Upgrades (2.3.1):** Looting and Speed with - and + (one item in from anywhere in your inventory, or one back out;
  one put in in creative just goes when taken out), and XP bottles and Damaged as Yes/No. XP bottles Yes and Damaged
  No take the config's item (a gold block, an emerald block) from your inventory; switching back gives it back. With
  the config's item missing or empty, the button can't switch it.
- **Store tab:** the 27 slots of loot nothing touching it took yet. Take from them; nothing goes in. The line under it
  says how much the filter destroyed in the last hour.
- **Keep and Void tabs** (Keep was called Allow before 2.25.0), the loot filter, each a full filter like a pipe face's list: 54 entries in three pages of 18 ghost slots (2.5.0; click with an
  item, drag one from NEI, or shift-click one in your inventory; right-click clears), items or mods, damage (exact, any,
  only damaged, only undamaged, worn 25/50/75%), NBT, ore dictionary, snapshot (the list becomes what the store holds),
  clear.
  - **Void** names what is destroyed as it is made. It wins over Allow.
  - **Allow**, when it names anything, is all that comes out; everything else is destroyed.
  - XP bottles go through the filter too.
  - Stored loot the filter now destroys goes at once, and the menu says how much.
- **Saved** with the spawner (in its mark, keys `Allow` and `Void`), also through a wrench pick-up; the item's lore says
  it filters. The emerald block's damaged-items filter still works and still refunds.

## Valier Barrels (2.3.0)

One kind of item, lots of it, with the item and its count on the front.

| Tier | Stacks | Iron ingots |
|---|---|---|
| Basic | 64 | 4,096 |
| LV | 512 | 32,768 |
| MV | 4,096 | 262,144 |
| HV | 32,768 | 2,097,152 |
| EV | 262,144 | 16,777,216 |
| IV | 2,097,152 | 134,217,728 |
| LuV | 16,777,216 | 1,073,741,824 |
| ZPM to UXV (2.25.0) | 8 times more each | UXV: 2,251,799,813,685,248 |
| Creative (2.3.1) | endless | endless |

- **Clicks:** right-click puts the held stack in, a quick second right-click every matching item you carry; left-click
  takes a stack, sneaking one item. Creative players take a stack too, and break a barrel holding something only
  sneaking.
- **Menu** (sneak + right-click with an empty hand): lock (it keeps its item at 0), void overflow (full, it still takes
  its item and destroys it: a cobblestone sink), ore dictionary (2.3.3: items sharing an ore name with its item go in
  as its item; AE2 still offered only its own), keep (hoppers, pipes and the like leave that many), its channel.
- **Upgrade in place:** right-click a barrel with the Barrel Upgrade of the next tier; it keeps what it holds.
- **A wrench** (sneaking) picks it up with what it holds; broken any way, it drops as an item holding it all. Placed
  again it holds it again.
- **Linked barrels:** type a channel name in the menu (or click one of your team's) and Link. Every barrel on a channel
  shares one store, anywhere, in any dimension, loaded or not: take one out of any of them and it is gone from all. A
  channel holds the sum of its barrels' capacities. A channel is your team's (or yours alone, without a team; the
  same rule as wireless pipe tags).
  - Joining: a barrel holding something joins only an empty channel or one holding the same item; what it holds goes in.
  - Leaving (Unlink, broken, picked up): the barrel takes away what the rest can't hold, as its own; nothing is lost.
    Its item remembers the channel and joins it again when placed (the channel of that name in the placer's team).
- **Automation:** two slots, as barrels usually have: one always looks empty and takes what is put in, the other shows
  up to a stack to take. Valier pipes move their whole amount at once (an Ultimate pipe's 320). AE2 storage buses see
  the whole count. Comparators: 0 empty, 1 to 15 by how full.
- **WAILA and Holo Glasses (2.3.1):** WAILA shows what a barrel holds ("640 of 32,768 Iron Ingot"), its tier and size in
  stacks ("10 stacks + 0 of 512 stacks"), its channel and how many barrels share it, lock and void overflow (from what
  its label already shows: it asks the server for nothing). HoloInventory's Holo Glasses show the whole count.
- **Cost:** barrels never tick. A store changing a thousand times between updates costs one label update per loaded
  barrel showing it, at most every 10 ticks, sent only to players watching that chunk; labels are drawn within 16 blocks,
  facing the player.
- **Creative barrel (2.3.1):** from the creative tab or NEI. Right-click it with an item to set what it gives (the
  stack stays in your hand); right-click with another item to change it. It never runs out: left-click, hoppers, pipes
  and AE2 storage buses (which see 2,147,483,647) take what they like and its count stays. It takes nothing in, unless
  its void overflow is on, then its item goes in and is destroyed (a sink for that item). No upgrades, no channel;
  comparators read 15. A wrench or a break drops it as a Creative barrel still set to its item.

## Valier Barrel Controller (2.4.0)

Like a Storage Drawers controller, for Valier Barrels.

- **Which barrels:** every Valier Barrel touching it, or touching a barrel that does, in a chain, up to 2,048 barrels
  within 64 blocks along each axis (config). Only loaded barrels count; it never loads a chunk. Barrels linked on one
  channel count once, as they share one store.
- **In:** whatever goes in goes to the barrel holding that item, or locked to it. Ore dictionary barrels take what they
  would take by hand. Barrels' own void overflow and keep settings apply.
  - An item no barrel holds is refused and stays where it came from (a hopper keeps it, a pipe leaves it in its block).
  - Its menu's **Fill empty barrels** switch (off by default) sends such an item into an empty, unlocked barrel
    instead.
  - NBT counts: an enchanted book goes to the barrel holding that same book.
- **Clicks:** right-click with an item puts the stack in. A quick second right-click puts in everything you carry that a
  barrel already holds; it never starts an empty barrel. Right-click with an empty hand opens its menu (only for
  players who may change it, as for barrels).
- **Menu:** how many barrels it reaches, how many kinds of item they hold, the empty ones, the eight items held most,
  and Fill empty barrels. It says so when it reached its most.
- **Valier pipes:** a face on the controller works on the whole network.
  - **Request** (on a machine, from a Provide face on the controller, Wireless pipes too): the controller is asked for
    exactly the item on the Request list. A machine asking for 32 charcoal gets charcoal, never coal.
  - **Pull** with items on its Allow list takes those items out, found the same way. A Pull with no list (or a list by
    mod, wear or ore name) takes everything out, looking at 64 kinds a transfer and going round all of them.
  - **Push** into the controller: each item goes to its barrel. What no barrel holds stays in the block it came from.
  - Amounts are whole counts, not stacks: an Ultimate pipe moves its 320 at once.
- **Other automation:** one input slot, and one output slot per barrel (each the barrel's own output), so hoppers,
  GregTech conveyors and other mods can put in and take out.
- **AE2:** one storage bus on it sees every barrel's whole count, puts items in where they belong (exactly that item:
  AE2 keeps items apart, so no ore dictionary) and takes them out.
- **Cost:** it never ticks.
  - It finds its barrels once, and again only after a barrel within its reach appeared, went or changed channel.
  - Putting an item in is one lookup and the barrel's own insert. An item it doesn't know gets one look over the
    barrels, at most once a second per item (a barrel can be given a new item by hand).
  - A storage bus costs nothing while nobody watches; while one does, each barrel tells it of changes at most every 10
    ticks.
  - Measured on the test server with 1,024 barrels, each holding a different item: finding them all 6 ms (only after
    a change near it), putting an item in 0.7 microseconds, a pipe asking for an item 0.8 microseconds.
- **Recipe:** laid out like Storage Drawers' controller: 5 stone, 2 comparators, a Basic Valier Barrel in the middle
  and a diamond. Assembler: 2 stone, 1 comparator, the barrel and the diamond (LV, 10 s).

## Valier Satchels, Flasks and the Dock (2.3.0)

| Tier | Satchel slots × items each | Flask tanks × mB each |
|---|---|---|
| LV | 9 × 1,024 | 9 × 64,000 |
| MV | 18 × 4,096 | 9 × 256,000 |
| HV | 27 × 16,384 | 18 × 1,024,000 |
| EV | 36 × 65,536 | 18 × 4,096,000 |
| IV | 45 × 262,144 | 27 × 16,384,000 |
| LuV | 54 × 2,147,483,647 | 27 × 2,147,483,647 |
| Creative | 54, endless | 27, endless |

- **Satchel:**
  - **Pickup:** items you pick up that it holds go into it first, from anywhere in your inventory; with "new items"
    on, ones it doesn't hold take empty slots. Items you threw don't come straight back. Finding an item's slot is
    one lookup, however many slots it has.
  - **In hand:** right-click a block to place (or use) the selected item (a tool used this way wears, and the worn one
    goes to your inventory); right-click the air for its menu; sneak + mouse wheel picks the slot (shown beside the
    hotbar for 3 seconds).
  - **Menu:** click a slot for a stack (with one on the cursor: puts it in), right-click for one, shift-click for a
    stack into your inventory; shift-click in your inventory puts that stack in. Ctrl-click or middle-click selects
    the slot (an orange frame, 2.3.2), and so does a ctrl-click or middle-click on that item in your inventory below.
    The selected slot's settings (in a panel on the right since 2.3.3): keep (what shift-clicks,
    placing, chests, refills and automation leave), refill (2.3.3: keep that many in your inventory), ore dictionary (a
    picked-up item sharing an ore name is stored as this one), void overflow (full, picked-up matches are destroyed; on
    by default), lock (keeps its item at 0), send home (2.3.3: picked-up items over the keep amount go to a team barrel
    channel). For the whole Satchel: pickup on or off, new items too or not, hotbar restock (2.3.3), and what a
    sneak + right-click on a container does (2.3.3: put the selected item in, everything, take out, or off).
- **Flask:** right-click a fluid source to pick it up, a block to place the selected fluid. **On a tank or machine
  (2.3.2):** one holding fluid gives it to the Flask; an empty one gets the selected fluid; sneaking always puts the
  selected fluid in. This comes before the block's own right-click, so it works on tanks that open a menu: Railcraft's
  iron and steel tanks (any block of them, not just a valve), GregTech's tanks and machines, and anything else with
  tanks (a machine with no tanks still opens its menu). In its menu, click a tank to select it (an orange frame), with
  a bucket or cell to fill or empty it.
- **Upgrades** (MV to LuV): craft a Satchel (or Flask) with the next tier's upgrade; it keeps everything it holds.
- **Satchel Dock:** right-click with a Satchel or Flask to dock it, with an empty hand to take it back; broken, it drops
  it. Docked, pipes, hoppers, GregTech and AE2 reach what it holds: a Satchel's slots (keep amounts respected) plus an
  always-empty slot that takes anything it takes; a Flask's tanks.

## The Valier Grid (2.3.0)

Wireless EU and RF, in GregTech's tiers LV to UXV (UHV and up since 2.25.0).

- **Grid Plug:** power goes in. GregTech generators and cables push EU into it up to its tier's voltage (more is
  refused; nothing explodes), 16 amps a tick at LV to EV, 64 at IV to UV, 256 from UHV (`gridAmps`; 4 at every tier before 2.25.0); IC2 generators and cables through IC2's energy net; RF
  generators RF.
- **Grid Point:** power goes out. GregTech machines get EU at **their own input voltage** (at most the point's), so
  nothing explodes; GregTech cables (they connect to a point as to a generator) at the voltage set in its menu, never
  over the cable's own, so it doesn't burn; IC2 machines in their tier's packets; RF machines RF,
  from RF that came in or EU at 3.6 RF per EU (GregTech's own rate).
- **Plugs and Points are small (2.3.1):** a core half a block wide and an arm with a plate out to each GregTech, IC2
  or RF block beside them, as Flux Networks' nodes; drawn into the chunk's mesh (redrawn when a neighbour changes).
- **Grid Cell:** stores EU, 1,000,000 at LV and 4 times more each tier (UV: 16,384,000,000), then 8 times (UXV: 536,870,912,000,000). Broken or picked up, it
  keeps its energy.
- **Grid Controller:** charges its team's online players' items (armour, inventory, baubles: GregTech, IC2 and RF
  items) every half second, in any dimension. Each player can say "not me" in its menu.
- **Networks:** a name in your team, chosen in any block's menu. Blocks on a network share power anywhere, in any
  dimension, while their chunks are loaded. Each network has a colour, shown as a ring of light just inside its
  blocks' rims: one from its name until someone picks one of the 16 dye colours in a block's menu (saved with the
  world). The menu's **Blocks** page lists the network's blocks (up to 60): what each is, where (in another
  dimension: marked `*`), what it moved last second, and whether redstone has it off; plus the network's last minute in
  and out.
- **Who goes first:** points by priority (Surge before all); equal points share by what they want; what plugs give
  that no point takes charges the cells; points draw on cells when plugs don't give enough. Each block has a limit
  (EU a tick) and a redstone setting.
- **RF to EU** is off (`gridRfToEu`), as GregTech itself has it in this pack: RF that comes in only goes out as RF.
- **Loss:** none by default. With `gridLossPercent` set, what arrives costs the network that much more (at 10, 100 EU
  delivered takes 110); the menu and WAILA show what was lost.
- **The Valier Configurator** copies a block's settings (sneak-right-click) and pastes them (right-click); a network
  is pasted by name, in the pasted block's own team. A wrench picks a block up keeping its settings and network (placed
  by someone else, it joins that name in their team). WAILA shows a block's network, what it moved and a cell's energy.
- **Cost:** one loop a tick over each network's loaded blocks; neighbours are looked up again only when they change; a
  network with nothing to give is skipped.

## Recipes (by hand and in the assembler, 2.2.0 and 2.3.0)

Every Valier item has both. The assembler takes about half the metal or bulk and no tools; GregTech parts (circuits,
conveyors, pumps, emitters, sensors, hulls) stay one each.

| Item | By hand | Assembler |
|---|---|---|
| Basic pipes ×8 | 6 bronze plates, 2 glass panes, hopper/bucket | 3 plates, 1 pane, hopper/bucket |
| Advanced/Elite/Superior/Ultimate ×8 | 8 of the tier below + LV/MV/HV/EV conveyor or pump | 6 of the tier below + the part |
| Astral/Celestial/Cosmic/Eternal ×8 (2.25.0) | 8 of the tier below + LuV/UV/UEV/UMV conveyor or pump | 6 of the tier below + the part |
| Wireless pipe | Elite pipe, ender pearl, MV emitter, MV sensor | ×2 from 2 Elite, 1 pearl, the emitter, the sensor |
| Valier Configurator | Basic item pipe, Basic fluid pipe, redstone, paper | ×2 from the same |
| XP Crafter | 3 tanks, 2 LV pumps, LV conveyor, LV robot arm, crafting table, LV circuit | 1 tank, 1 pump, the rest |
| Basic barrel | 4 wood slabs, 4 planks, chest | 2 slabs, 2 planks, chest |
| Barrel Upgrade (2.4.1) | 4 plates of its tier, 3 pistons, a chest, a rod of its tier's metal (no circuits, no tools) | 2 plates, 2 pistons, the chest, the rod |
| Barrel Controller (2.4.0) | 5 stone, 2 comparators, Basic barrel, diamond | 2 stone, 1 comparator, the barrel, the diamond |
| Satchel / Flask (LV) | 4 steel plates, 2 LV circuits, LV conveyor/pump, chest/large steel fluid cell, hammer | 2 plates, 1 circuit, the rest |
| Satchel / Flask Upgrade | 4 plates, 2 circuits, conveyor/pump, hammer, wrench | 2 plates, 1 circuit, conveyor/pump |
| Satchel Dock | LV hull, 2 LV circuits, chest | hull, 1 circuit, chest |
| Grid Plug / Point | hull, emitter / sensor, 2 circuits, 2 cables (of its tier) | hull, emitter / sensor, 1 circuit |
| Grid Cell | hull, battery, 2 circuits | hull, battery, 1 circuit |
| Grid Controller | MV hull, 2 MV emitters, MV field generator | hull, field generator, 1 emitter |

Plates by tier: steel (LV), aluminium (MV), stainless steel (HV), titanium (EV), tungstensteel (IV), chrome (LuV), iridium (ZPM), osmium (UV), neutronium
(UHV), infinity (UEV), transcendent metal (UIV), spacetime (UMV), magmatter (UXV).

## Lumber axes fell the whole tree

A Tinkers' Construct **lumber axe** fells a tree one log at a time and stops the moment the axe breaks, or the player
switches items. The rest of the tree is left floating. Tinkers has no setting for this.

With this mod, once a lumber axe chop stops early, the rest of the tree comes down too:

- **Same tree shape:** it walks the tree the way Tinkers does (each log, then the 3x3 around it on its own layer and
  the one above), starting from the logs Tinkers already broke.
- **Like breaking by hand:** the extra logs drop normally and the axe takes no more wear (it's broken, or not in
  hand).
- **Protection respected:** each extra log fires the normal block-break event, so claims and other protection mods
  still apply. A log they protect stays, and the rest of the tree still comes down.
- **Only real tree chops:** only chops Tinkers itself treated as a tree are finished (enough leaves at the top, player
  not sneaking). Breaking a single log, or a log wall without leaves, works as before.
- **A cap:** at most `maxExtraLogs` (1024) extra logs per tree. A lumber axe also fells logs that touch the tree, such as
  a log wall built against it.

The server log says when it finishes a tree: `Finished a tree for <player> at x y z: N more log(s), after the lumber
axe broke`.

Tinkers' Construct is optional: without it, the mod does nothing. It finds Tinkers' classes by name and has no hard
dependency.

## Peaceful personal dimensions (1.1.0)

Minecraft 1.7.10 has one difficulty for the whole server. This lets a player make just their own Personal Space
dimension peaceful:

| Command | What it does |
|---|---|
| `/pdim peaceful` | Shows whether the personal dimension you're in is peaceful. |
| `/pdim peaceful on` / `off` | Switches it for the personal dimension you're in. |
| `/pdim peaceful on\|off <dimension>` | Ops and the console: switch any loaded personal dimension. |
| `/pdim list` | Lists the peaceful dimensions. |

- **While on:** no hostile mob (anything Minecraft counts as a monster) can spawn there, whatever spawns it: natural
  spawning, spawners, eggs, commands or other mods. Hostile mobs already there, such as ones saved in chunks, are
  removed within a quarter of a second and drop nothing. Animals are left alone. As with peaceful difficulty, that
  includes bosses such as the Wither, so switch it off for a boss fight.
- **Who may switch it:** anyone who could break blocks where they stand, the same rule Personal Space uses for its
  portal settings. Claim your dimension's chunks to keep visitors from changing it. Ops always may.
- **Only personal dimensions:** it refuses everywhere else (the overworld, the Nether, planets).
- **Saved** with the world (`data/valiertweaks_peaceful.dat`).

**No wild animals** (2.24.1): in every personal dimension, farm animals, squid and other water creatures, and bats don't
spawn by themselves, and new land comes without them. Bred animals, spawn eggs, spawners and animals you bring work as
ever, and animals already there stay. Setting: `pdimNoAnimals` (default true).

Personal Space is optional: without it, `/pdim peaceful` simply finds no personal dimensions.

## Arcane Dimensional Network (2.25.0)

![The network](docs/screenshots-2250/arcane-dimensional-network.png)

One store for a whole team's items, fluids and essentia, which also crafts on demand. No cables, channels, power or crafting CPUs. Seven blocks, nine folios and a glass for the hand, from HV on. It joins an ME network, which keeps working as it is.

- **Astral Loom**: holds a network together. One for each network name. Valier pipes, hoppers and an ME Storage Bus work on it and reach everything.
- **Folio Vault**: holds 8 folios. Anywhere, in any dimension, also while its chunk is not loaded.
- **Scrying Glass**: shows everything, searches by name and `@mod`, sorts by amount, name or mod. Its tabs show everything, only items, fluids or essentia, what can be made, or the jobs under way. Its crafting grid fills itself again from the network, and NEI's `+` lays recipes in it.
- **Arcane Envoy**: knows up to 90 recipes and hands their ingredients to the machines against it.
- **Astral Bridge**: joins an ME network and this one, both ways.
- **Astral Sentinel**: shows an amount and how fast it changes, and gives or heeds redstone.
- **Astral Gate**: breaks and sets blocks, picks up and drops items, pumps springs, all straight from and into the network.
- **Far Glass**: a Scrying Glass for the hand, from any place and dimension. No power, no access point.
- **Astral Thread**: ties up to 16 far machines to an Envoy, in any dimension. It stands in for P2P tunnels.
- Blocks of one team with the same network name belong together. The name is `Main` until changed in a block's menu. A Loom taken away leaves the network dark; nothing is lost.

![The Scrying Glass: everything, fluids, what can be made](docs/screenshots-2250/scrying-glass-tabs.png)

| Folio | Items | Kinds |
|---|---|---|
| Linen (HV) | 1,048,576 | 512 |
| Silverleaf (EV) | 16,777,216 | 1,024 |
| Runed (IV) | 268,435,456 | 2,048 |
| Astral (LuV) | 4.29 billion | 4,096 |
| Celestial (ZPM) | 68.7 billion | 8,192 |
| Cosmic (UV) | 1.1 trillion | 16,384 |
| Infinite (UHV) | 17.6 trillion | 32,768 |
| Transcendent (UEV) | 1,126 trillion | 65,536 |
| Eternal (UMV) | 288,230 trillion | 262,144 |

A folio also holds as many buckets of fluid as items, and eight times as much essentia, beside its items. The kinds are shared.

**Valier barrels.** Item, fluid and essentia barrels can be part of a network: by channel, chosen in the Loom's menu, or by a Barrel Controller against the Loom. What comes in goes to its barrel first. Locks, kept amounts and void overflow still hold.

**Crafting on demand**

![An Envoy with three machines](docs/screenshots-2250/arcane-envoy.png)

![Its recipes, a plan, a job](docs/screenshots-2250/arcane-envoy-menus.png)

- NEI's `+` with an Envoy open writes any recipe into it. An encoded ME pattern clicked onto its list is read too.
- Crafting table recipes need no machine. Tools come from the network, wear and go back.
- In the Glass, things that can be made are listed even with none in stock. Click one in the Crafting tab (middle-click elsewhere), give an amount, look at the plan, press Start. The Jobs tab lists what is under way and what each job waits for.
- **GregTech**: single machines on any side, multiblocks through their controller. The programmed circuit is set for each recipe. Moulds and lenses stay in the machine: the player puts them in. ME hatches and buses are left out.
- **Ours**: any block of the machine, large or small.
- Furnaces and other blocks with an inventory or a tank work too.
- Products are fetched from the machine, or caught when they come into the network by any other way.
- Two recipes in one machine do not mix: the second waits until the first one's things are used up.
- A job takes all it needs at the start and is saved with the world. Stopped, it gives back what it still holds.
- Only products that are certain are planned with. Chance products are stored when they come.

**Kept in stock**

![What is kept in stock](docs/screenshots-2250/scrying-glass-stock.png)

- In the Glass, choose something that can be made, give an amount and press Keep. When there are fewer, the missing ones are made by themselves, and no more.
- The Stock tab lists them all, with what each is doing or what is missing. Up to 256 kinds in one network, fluids too.
- With too few ingredients it makes what it can, then waits for more. It is looked at again only after something in the network changed, ten seconds apart or more.
- A stock job stopped by hand stays stopped until Keep is pressed again.
- Nothing is made that a barrel with void overflow would destroy.

**From the hand**

- A Far Glass (EV) opens the network of the team of whoever holds it. Right-clicking a block of another of the team's networks turns it to that one. A key of its own (Options, Controls) opens it from the inventory.
- What lies in its crafting grid is kept in the item.
- A folio right-clicked in the hand opens by itself, without a network. A folio is never open in two places: put into a Vault, it closes in the hand.

- Its magnet (2.26.0): what lies within 16 blocks goes into the network, the bag, or both. A filter picks what, sneaking rests it, and it has a key of its own. Sneak and right-click, or the tab in its menu, sets it.
- Fill up my hand (2.26.0): set blocks or eat, and the stack in the hand is made full again from the network.

**For other mods' machines: the Astral Larder (2.26.0)**

![An Astral Larder and its menu](docs/screenshots-2260/astral-larder.png)

- Nine shelves the network keeps full, each of an item (up to a stack) or a fluid (up to 64 buckets). Hoppers, pipes and machines of any mod take from it as from a chest or tank.
- What is put into it goes to the network.
- What lies on a shelf has left the network, so nothing is counted or taken twice. Broken, it gives it back.

**What goes where**

- Each Vault has a priority. Things go to the highest first and are taken from the lowest first. Barrels of the network come before all Vaults.
- A sealed folio takes only the kinds it has, and keeps the place of one that ran out.

**Redstone and amounts: the Astral Sentinel**

![An Astral Sentinel and its menu](docs/screenshots-2250/astral-sentinel.png)

- Signal at so many or more, below so many, or while a job makes the thing. A comparator reads how near the amount is.
- Order on a signal: each time redstone comes on, so many are made.
- Send a signal and listen for one, by name, through the network and across dimensions.
- Its front shows the thing, the amount and the change a minute. A click takes a stack, a right-click with the same item stores it.

**The world before it: the Astral Gate**

![An Astral Gate and its menu](docs/screenshots-2250/astral-gate.png)

- Breaks blocks (never one that holds something), pumps springs, picks up items in 5 x 5 x 5 blocks, sets blocks down, drops items. With a filter of nine, or all but those, and redstone.
- It never works on land another team has claimed.

**Other things of the same ore.** A recipe learnt from NEI remembers which of its ingredients stand for an ore dictionary name. Click it in the Envoy and others of that name are taken when the listed ones run out. Off at first.

**Thaumcraft** (it needs the research of the player who placed the Envoy)

- Arcane worktable recipes are made by the Envoy itself. One essentia of the network stands for 2 vis, rounded up for each aspect.
- Infusions: an Envoy against an Infuser hands it items and essentia, and tells it what to make.
- An infusion altar within 12 blocks draws essentia from an Envoy or Loom as from jars.
- Essentia of a recipe also goes into jars and other blocks that take it.

**Astral Bridge: an ME network and this one**

![The Astral Bridge and its menu](docs/screenshots-2250/astral-bridge.png)

- Any ME cable to it is enough. No channel, 4 AE a tick. AE2 and all its add-ons stay as they are.
- Items, fluids and essentia of either side are seen, taken and stored from the other, and count once.
- The Glass takes from folios and barrels first, then from ME. What no folio has room for goes into ME.
- ME orders from Envoys as if their recipes were patterns. What only ME can make is listed in the Glass, can be ordered there, and can be kept in stock. A job may use both.
- Four switches turn off single directions. Its priority is the one of an ME drive.
- An ME order is taken on only if the ME network has every part. Kept amounts are never used up for others.
- Broken in mid-job, both sides keep what they hold. Over a restart both go on.
- One bridge joins two networks; a second stays idle. Several of our networks can share one ME network. A storage bus on the Loom is noticed and not counted twice.
- A barrel that belongs to this network and also has its own ME Storage Bus counts twice in ME terminals. Use one of the two.
- What AE2 and its add-ons can do and this can't yet: [docs/adn-parity.md](docs/adn-parity.md).

**Server time.** No block ticks, so more devices don't make it slower. `selftest adnperf` holds the same 5,040 kinds in an ME network of 8 drives and 80 cells and in one Vault, on the same server:

| | ME network | Arcane Dimensional Network |
|---|---|---|
| Standing idle, a tick | 1.1 to 1.8 µs | 0.02 to 0.04 µs |
| One stack in or out | 10 to 13 µs | 0.07 to 0.1 µs |
| 64 stacks a tick, one player looking | 745 to 970 µs | 14 to 25 µs |
| Saving, held up in the tick | 4.7 to 5.9 ms | 0.4 to 0.7 ms |
| 196 interfaces, or Envoys, idle, a tick | 5.6 µs | 0.05 µs (0.045 with none) |
| One craft on demand | 8.2 µs | 0.5 µs |

100 Sentinels and 100 Gates together take 8 µs a tick with nothing to do, and 36 µs when what they show changes every tick (`selftest adnmore`).

56 Larders with full shelves take 0.04 µs a tick, 56 ME interfaces 5.5 µs. A stack taken from each of them every tick: 19 µs and 104 µs. The magnet costs 0.05 µs a tick while nothing lies there (`selftest adnlarder`).

256 amounts kept in stock add nothing measurable to an idle tick (`selftest adnstock`). 256 that can't be made for lack of something cost 2 to 4 µs a tick in a network that changes every tick.

An Astral Bridge adds nothing measurable to an idle tick on either side. A stack in and out costs 0.15 to 0.17 µs here (0.11 to 0.13 without a bridge) and 17 to 20 µs in the ME network (16 to 17 without). With 200 kinds changing in the ME network every tick, following them takes 0.05 ms a tick, which is also its limit: a thousandth of the server's time. What it can't look at in one tick waits for a later one (`selftest adnlinkperf`).

With 100,000 kinds, which would take 1,588 ME cells: 0.3 to 0.5 µs a stack, and 17 to 18 ms in the tick to save all of them. The first four lines are of an ME network with drives only. The last two lines (`selftest adncraftperf`) time each network's own update: the middle of seven rounds of 1,024 crafts.

**Where things are kept.** In `<world>/valier_folios/<number>.dat`, with the version before it as `.old`. The folio item only carries its number, so a full one is as small as an empty one. Changed folios are copied when the world saves and written on another thread. If a file can't be read, the one before it is used; if neither can, the folio stays shut and its files are left alone. Kinds from a mod that is missing are kept in the file.

**Commands** (operators): `/valiertweaks folios` lists every folio, `/valiertweaks folios give <start of its number>` makes a lost one's item again.

What AE2 and its add-ons have and this hasn't: [the whole list](docs/adn-parity.md). Hoppers and other mods' pipes take from an Astral Larder; everywhere else they can only put in.

## More water, bigger tanks (2.25.0)

- **Arcane Water Pump**: water for the boilers, driven by steam. 500 mB a tick at 3 long, 1,500 at 7, and 6,000 on magic at x4 (60 buckets an operation). Its tank holds 32,768 buckets.

| Tank | Before | Now |
|---|---|---|
| Steam machines | 64 buckets | 4,096 |
| Single block machines | 128 to 4,096 by core | 4,096 (UMV core and up: 1,024,000) |
| Large machines | 4,000 | 32,768 (those that held more: as before) |
| Arcane Boiler, water and liquid fuel | 32 and 16 | 1,024 each |
| Ember Well, Aetheric Condenser, steam | 16 | 1,024 |

By tag a machine still brings only what it can use soon, so it doesn't empty your barrels into itself. Pipes fill a tank to the top.

**Boiler and pump (2.26.0).** By tag the Arcane Boiler fills its whole water tank, a quarter of the barrel at a time so that several share it. Its water gauge says what it uses. A 5 long boiler at x4 uses 54 mB of water a tick for 8,640 mB of steam, so one 7 long pump at x4 (6,000 mB a tick) waters over a hundred of them. A boiler whose steam has nowhere to go stops and takes no water.

## The arcane look for menus (2.29.0: only for players who want it; the server needs nothing)

![Four menus in the arcane look](docs/screenshots-2290/menus.png)

- **Every Valier menu has two looks**: Light, the game's grey, and Arcane, violet stone in a gold rim with teal light. The small star at a menu's lower left corner turns all of them, for that player only.
- Kept in the player's `config/valier-ui.cfg` (`uiTheme`: `light` or `dark`, which is Arcane), the file Valier Magic's fairy menus read too, so both mods change together. The start is Light. The Arcane Compressed Chest is always Arcane.
- `client/MenuLook.java` has the setting, the colours and the panel. Menus draw with `panel`, `slot`, `rect`, `write` and `field` of `ValierScreen`, given the light look's colours; the arcane ones follow from them. A new menu that does so has both looks.
- Both looks take nearly the same time to draw (30 menus measured: 0.74 ms light, 0.83 ms arcane on average with a shader pack; the same without). Pictures of every menu in both: `-PvalierDevClient=menus`.
- Two lines that ran out of their panels are shorter: the Barrel Controller's reach, and the amount in a big Fluid Barrel.

## The arcane look, soul vials and the Arcane Compressed Chest (2.28.0: every player needs it)

![Pipes, conduits, the Grid and barrels](docs/screenshots-2280/look.png)

- **A new look** for Item, Fluid and Essentia Pipes, Conduits, the Valier Grid, Loot Spawners and XP Crafters: dark brick, gold, and runes that glow in the colour of what they carry. Teal for items, blue for fluids, violet for essentia; a pipe with one fluid takes that fluid's colour. They glow with shaders too (tried with Complementary Unbound).
- Only the look changed. Everything already built keeps its place, settings and contents. It is part of the chunk's mesh, so 4,096 conduits in view cost no measurable frame time, and the server knows nothing of it.
- **The Arcane look for barrels**, the sixth, for item, fluid and essentia barrels and their controllers. Pick it with **Look** in the menu, or sneak + mouse wheel with one in the hand.

![The Loot Spawner and the XP Crafter](docs/screenshots-2280/spawner.png)

- **Soul vials reset a Loot Spawner.** Catch a mob in EnderIO's Soul Vial and right-click the spawner with it, or press **Soul** in its menu to use one from your inventory. It makes that mob's loot from now on. Upgrades, filters, settings and loot in store stay, and the empty vial comes back. A wither skeleton or a wisp of one aspect stays just that. Mobs in `lootSpawnerBlockedMobs` are refused, and claims apply.
- **The Arcane Soul Vessel does it too**: a Loot Spawner as an item and a filled vial in, the spawner with the new mob and the empty vial out.

![The Arcane Compressed Chest](docs/screenshots-2280/chest.png)

- **Arcane Compressed Chest**: 243 kinds of item, 16,384 of each. Avaritiaddons' Compressed Chest holds 243 stacks. Search, sort, and **Fill** for all you carry of what is in it. Broken, it is one item with everything in it.
- To AE2 it is a storage bus's dream: every kind at its full number. Valier pipes and hoppers work on every side.
- It has no tick. An item in and out takes 0.48 µs, and players near by are sent 22 bytes. A Compressed Chest with 243 stacks ticks (0.61 µs each) and sends 13,462 bytes.
- By hand: 2 nichrome rods, an HV piston, 2 thaumium plates, an Obsidian and a Dark Steel Chest, wrench and screwdriver. Assembler: one rod and one plate, 15 s at HV.
- **The guide has a page for every single block** (hold G): recipes to begin with and their circuit numbers, a first run step by step, what its button does and why it stops. `tools/guide_singles.py` writes them from the lessons and looks every recipe up in the game's own lists. The tooltips say what each machine does.

## Side tabs: pull in and push out (2.33.0: every player needs it)

![A barrel that fetches from the chest on it and fills the one below](docs/screenshots-2330/tabs.png)

- **Six small tabs** down the left of the menu, one a side, in every machine with a Sides page and in item barrels, fluid barrels,
  compressed chests, Barrel Controllers and Fluid Controllers. Each shows the block there and arrows for what moves (gold items, blue
  fluids). A click opens the side: **Pull in**, **Push out**, or neither.
- **Machines** had this on the Sides page (2.30.0), which stays; the tabs set the same. For the storage blocks it is new
  (`StoreSides`): items to and from any inventory on that side, fluids to and from any tank. No cover item is needed.
- **How much:** all that fits, at most 4,096 items a side and round; a round is half a second. Keep amounts are kept, locks hold.
- **Nothing goes in circles:** a controller and its barrels, and barrels of one channel, hand each other nothing.
- **Cost:** a block with no side set is never looked at. Nothing moved: the next look comes later, up to every two seconds. Measured:
  256 barrels each handing over 4,096 items a round 82 us a tick, the same with nothing to move 3.5 us.
- A barrel picked up forgets its sides. Pipes and hoppers work on every side as before.
- **Tested**: `selftest barrels`, GregTech's furnace included, and `-PvalierDevClient=sidetabs`, a survival player's clicks.

## A barrel's channel named by its item (2.32.4: every player needs it)

![A barrel's menu after iron blocks were dropped on its square](docs/screenshots-2324/square.png)

- **Click the square** in a barrel's menu with something on the mouse: it goes in (right-click: one) and the channel's name fills itself
  in, Iron Dust as `Iron_Dust`. Link is still the player's to press.
- **Drag from NEI** onto the square: only the name. An empty hand: the name of what the barrel holds.
- **Fluid and essentia barrels** take buckets, cells and phials the same way.
- `BarrelChannels.tag`: letters, digits, `-` and `.` stay, all else becomes one `_` (a comma would part two names in a machine's
  tags), at most 32 letters.
- A typed name, and that of a linked barrel, stay when something is put in. Nothing is voided from the menu.
- **Tested**: `selftest barrels` and `tankbarrels`, and `-PvalierDevClient=square`, a survival player's clicks and NEI's own drags.

## Crafting stations see barrels and controllers (2.32.3: every player needs it)

![A crafting station beside a Barrel Controller](docs/screenshots-2323/station.png)

- **A Tinkers' Crafting Station beside a Barrel Controller** shows what all its barrels hold, each kind in one slot with the sum of
  them (`BarrelHand`); beside one barrel, that barrel. Linked barrels count once, as everywhere.
- **Only when no chest stands beside it**: what a station used before, it uses still. Then a controller comes before a barrel. To
  other mods a barrel still says that a player can't use it as a chest.
- **A player's hands**: the keep amount is theirs to take, and a shift-click finds locked and ore dictionary barrels. An empty barrel
  takes a new kind only with Fill empty barrels on. Nothing is voided from here: what doesn't fit stays with the player.
- **The screen** can't know that a barrel is full or locked, so after such a click it is told everything once.
- **Cost**: an open station looks at its storage's slots only when something in it changed: 2 µs a tick at 40 barrels, 5 µs at 1,040
  (230 µs before that). A closed one costs nothing.
- **One code for all three** (`StationHand`): chest, barrel and controller only say what they hold.
- **Tested** with `selftest arcanechest`: 20,000 random clicks at a controller with pipes, locks and sorts between them and every item
  counted after each; and 3,200 on a real client (`-PvalierDevClient=stationbarrels`), its screen never wrong.

### Lines that stay in their menu (2.32.3)

A barrel's channel line ran out of its menu when the name was long. Every line in every menu now ends inside it: a little smaller
where that is enough, else cut with "..". How many barrels share a channel always shows. `-PvalierDevClient=menus` opens all
37 menus and fails on any line that crosses an edge.

## Crafting stations see the Arcane Compressed Chest (2.32.2: every player needs it)

![A crafting station beside the chest](docs/screenshots-2322/station.png)

- **A Tinkers' Crafting Station beside the chest** shows all of it: each kind in one slot at its full number. It asked the chest
  whether a player may use it, and the chest always said no. Now it asks the claim, as the chest's own menu does.
- **Slots of its own** (`TileArcaneChest.STATION` and up), so hoppers and pipes see what they always saw. What the station writes
  is exact, and a kind has one place. It is told so through Tinkers' `IExtendedStackLimitProvider`.
- **Clicks** (`MixinCraftingStationContainer`): a shift-click takes one stack, not all 16,384. A drag fills every slot it went
  over; Tinkers' own leaves one out beside storage with big stacks.
- **Pipes at work meanwhile**: a click made while something else changes the chest is followed by everything the menu holds, so the
  screen can't stay behind.
- **The pack's sorter** (`MixinSortHandler`, `MixinShortcutHandler`) would write the slots anew in stacks of 64 and throw the rest
  out. The chest puts its kinds in order itself, and "drop all" drops one stack.
- **Tested**: 30,000 random clicks, sorts, hoppers and pipes with every item counted after each (`selftest arcanechest`), and 3,200
  on a real client, its screen compared with the server (`-PvalierDevClient=station`). An open station costs 5 µs a tick, a closed one nothing.

## The circuit slot, every log, and lines that fit (2.32.1)

- **The circuit slot** of every machine's menu works as GregTech's: with no circuit it shows only the outline of one, and a
  **shift-click** opens all 24 to choose from (`GuiRecipeMachine.picking`). The chosen one clicked again is none; a shift-click
  picks and closes. A circuit can also be dragged onto it from NEI. Action `CIRCUIT` with `a = 2` sets exactly number `b`, 0 to
  24, anything else is refused. The wheel over buttons works in these menus now: it never reached them before.
- **The Earthfire Retort takes every log**: all that is `logWood`, each block that is a log by its class, and two logs no
  dictionary knows (`PileWork.log`). Forestry's and Extra Trees' were refused before, as they keep their wood in NBT.
- **The line over the inventory** goes onto a second row where it is long, and never under "Core ..." beside it. What is longer
  still ends in dots and is whole in its tip.

## The Auric Observatory (2.32.0)

![The Auric Observatory](docs/screenshots-2320/observatory.png)

- **Auric Observatory** (11 x 11 x 8, HV+): aura nodes in jars become living stars under an open dome, 4 with an HV core and 12 from ZPM. They fill a store of all six vis, 500 of each at HV. 1.5 µs a tick with twelve stars.
- **They grow** on shards and essentia, up to 100 in an aspect at HV and 1,000 at UHV, and get brighter from fading to bright.
- **They join** two into one by a fixed table that the guide prints. The menu shows the result first. Both stay until it is done.
- **Its vis** fills wands, feeds Thaumcraft's vis relays, and drives the overclock of your machines by name: 1 vis is 10 charge.
- **Nothing is lost**: taken out or broken, a star is Thaumcraft's own jar again with all it had.

## The Manaspring Grove (2.31.0)

![The Manaspring Grove](docs/screenshots-2310/grove.png)

- **Manaspring Grove** (9 x 9 x 7, MV+): Botania in one hall. Mana Pool with and without catalysts, Runic Altar, Petal Apothecary, Pure Daisy, Terrasteel and the elven trades, up to 64 at once, sparing with mana.
- **It makes its own mana** from food, cake, fuel from coal up, leaves and flowers, and holds 16 million at MV. Diamonds, planks and rare dusts it leaves alone. 10 to 22 µs a tick at work.
- **A garden that remembers**: its last eight meals count. Each kind among them opens a blossom round the spring and makes the next meal worth more, from 0.8 to 2.2 times.
- **Runes are lent**: one set serves for a whole batch and comes back.
- **Fill pools** pours its mana into the pools that touch its main block. Under Make it drinks from them when its own runs out.

## The Librarium, the Chalice and the Lectern (2.30.0)

![The Arcane Librarium and the Crimson Chalice](docs/screenshots-2300/halls.png)

- **Arcane Librarium** (9 x 9 x 7, HV+): all the pack's enchanting. Read a book into it once and it writes that enchantment on anything, with mana, life essence, essentia or liquid experience, half of what each mod's own enchanter takes. **Bind**, **Exalt** (past the highest level: 1 with EV, 2 with LuV, 3 with UV), **Write**, **Unbind** and **Enchant**. Books fly round it, a great book turns its pages, and the room shines in the colour of its ink. 8.5 µs a tick at work.
- **Crimson Chalice** (7 x 7 x 6, MV+): Blood Magic's altar at all six tiers and the Ritual of the Binding, sparing with life essence, up to 64 at once. It also fills its owner's soul network, and a Duskbell Arena near it fills the Chalice. 13 µs a tick at work.
- **Arcane Lectern** (one block): EnderIO's Enchanter, a level 30 table and an anvil in one, on liquid experience. It also takes enchantments off, and keeps both. 3.4 µs a tick at work.

![The Arcane Lectern and the Satchel Dock](docs/screenshots-2300/small.png)

![The menu and its Sides page](docs/screenshots-2300/menus.png)

- **Sides**: every machine has a Sides page. Each side, for items and for fluids: in and out, only in, only out, pull in, push out or closed. Chests, barrels, tanks and other machines work side by side with no pipe. A machine with no side set does nothing for it.
- **Power tags**: write a Grid network's name in a generator's and a machine's Tags page, and the power goes from one to the other with no plug, point or cable. Battery Buffer and Lapotronic Bank give on Supply and fill else.
- **Generators** keep millions of EU (262,144 at LV, four times that for each better core), say **Power full**, and the small ones feed any of their six sides.
- **Turning**: a wrench or the menu's **Turn** button turns a machine. The tooltip says which side one looks at.
- **Light**: every multiblock on magic has a light of its own: wind, fire, water, frost, sparks, stars, life, runes, dust or darkness. x4 raises a beam and lightning.

![Every multiblock has a light of its own](docs/screenshots-2300/light.jpg)

- **Programmed circuits**: the button shows the real circuit with its number, and copies one from your hand.
- **Tags**: several barrels in one box, with commas. A barrel that holds the product comes before an empty one.
- **Tagged barrels keep up**: a recipe machine starts a whole batch straight from the barrel, a turbine fills its tank in one visit and looks again at half. An IV steam turbine on x4 went from 12,800 to 131,072 EU/t. A look at half costs 14 to 28% less server time than a look every half second (`selftest intake`: 1,326 cases, and 414 recipes counted to the last item).
- **Satchel Dock**: an altar with the Satchel or Flask floating over it.
- **Build it** swaps a wrong casing for the right one, hands the wrong one back, and says what else is in the way and where.
- No **Make it longer** button on single blocks any more.

## Two halls for farmers and witches, and four benches (2.27.0)

![The Everbloom Conservatory and the Moonshade Distillery](docs/screenshots-2270/halls.png)

- **Everbloom Conservatory** (9 x 9 x 7, MV+): six beds of crops with every farm unit, under one glass roof. Each bed gives 2.2 to 2.4 times what the best fitted farm of its tier gives, for 58 to 75% of the EU an item. Up to six strains at once, each in the climate it likes best. All 185 crops grow in it. Your own crops stand in the beds, drawn by each player's own game: nothing stands in the world. 1.6 µs a tick at rest, 8 to 13 µs at full output.
- **Moonshade Distillery** (7 x 7 x 6, MV+): Thaumcraft's crucible and Thaumatorium, and Witchery's kettle, cauldron, distillery, oven and spinning wheel, Blood Magic's chemistry set, Botania's brewery, petal apothecary and alchemy catalyst, every potion straight from glass bottles, and Valier Magic's Exchange Tablet. Say what you want under Make; 1,175 of their recipes, all tested. Three quarters of the essentia, life essence and mana, no altar, no hat, no flux, up to 64 at once. Mana comes from a pool beside it, life essence by pipe or from its owner's soul network. Crucible recipes still ask for its owner's research, the chemistry set's for a blood orb its owner has used. The pot warms while it keeps making one thing: up to 15% more, 30% under a full moon. 2.6 µs a tick.

![The four benches](docs/screenshots-2270/benches.png)

- **Arcane Forester's Bench**: Forestry's Carpenter, Thermionic Fabricator, Squeezer, Still, Fermenter and Moistener. Sand melts in it by itself, the Fermenter needs no fertilizer, the Moistener no darkness.
- **Arcane Splice Bench**: EnderIO's Slice'N'Splice, Alloy Smelter, SAG Mill and Vat. No axe, no shears and no grinding balls. The mill gives 1.8 times the main product and twice the chance of the others.
- **Arcane Soul Vessel**: the Soul Binder on half the liquid experience. The empty vials come back.
- **Arcane Veil Painter**: the Painter, a stack at a time. The look in its last slot is never used up.
- All four do every recipe of what they replace, up to 64 at once. 2 to 5 µs a tick measured.

## The halls of light (2.26.0)

![The five halls](docs/screenshots-2260/halls-of-light.png)

Five halls with light of their own: beams, rune circles, lightning, fire and falling stars, drawn by each player's own game. The server only sends when it starts. They are made for shader packs and work without.

- **Leyheart** (7 x 7 x 6, HV+): instead of GregTech's Magical Energy Absorber. Drinks essentia of any kind for EU, up to 16 A of its core's voltage.
- **Starwell** (7 x 7 x 6, HV+): EU from starlight, for nothing. 4 A of its core's voltage at night and in space, half by day, half again in rain. It needs the open sky.
- **Ember Maelstrom** (7 x 7 x 6, HV+): instead of GregTech's Magic Energy Converter. Burns embers, shards, wisp essence, blaze powder and every solid magic fuel. It makes twice the EU after five minutes of fire.
- All three give four times as much on magic, use nothing up while nobody takes their EU, and reach the wireless network with a LuV core. 1 to 15 µs a tick measured.
- **Ascendant Pillar** (7 x 7 x 6, UV+): instead of the Space Elevator, for people. Step into the light: it carries you up and opens the map of worlds. UV and UHV cores reach what the elevator's first motors do, UEV every world. It takes EU only for a trip. Under 1 µs a tick while nobody is in it.
- **Starfall Altar** (9 x 9 x 6, IV+): instead of Blood Magic's meteor ritual. The same focus items call the same 57 meteors for life essence, from its tank or your own network. All of it is ore, and nothing lands in the world. Each core above IV doubles how many fall at once. 2 to 9 µs a tick measured.

## Empyrean Crown (2.26.0)

![The Empyrean Crown](docs/screenshots-2260/empyrean-crown.png)

- **Empyrean Crown** (9 x 9 x 7): instead of the Forge of the Gods and its four modules. What lies under Make decides: a metal is smelted, a cell of a molten metal, a plasma, Quark Gluon Plasma or Magmatter is made as a fluid. Up to six take turns.
- It ascends seven times by the forge's own upgrade list. The offerings stay in it, and drop when it is broken. No star to feed, no shards, no milestones.
- At each ascension it does more at once. The self test compares them with GregTech's own sums.
- It pays for a whole batch from the team's wireless network, or from its cables. On magic up to x4 for no more EU, and a tenth more of everything at x4.
- One sum a batch: 5 to 21 µs a tick measured with 100,000 sets in work.

## Eclipse Matrix (2.25.0)

![The Eclipse Matrix](docs/screenshots-2250/eclipse-matrix.png)

- **Eclipse Matrix** (9 x 9 x 7): instead of the Semi-Stable Antimatter Stabilization Sequencer and the Shielded Lagrangian Annihilation Matrix. It grows antimatter from protomatter and burns what it grows.
- Its reserve never shrinks, whatever runs out.
- On magic up to 4.4 times the antimatter from the same fluids and EU. The EU goes to the team's wireless network.
- One sum a second: 0.5 to 8 µs a tick measured.

## Daystar Array (2.25.0)

![The Daystar Array](docs/screenshots-2250/daystar-array.png)

- **Daystar Array** (9 x 9 x 5): instead of the Dyson Swarm Ground Unit. Up to 200 billion a tick from 10,000 of them.
- No computer: it needs no computation, and loses few modules. Half the coolant. At least full sun in any dimension, also in a personal one.
- Its power leaves by the front, up to 4,096 A, or goes to the team's wireless EU network. While nobody takes it nothing is used up.
- On magic up to x4 from the same modules and coolant. It takes 0.5 to 2 µs a tick.

## Starward Dock (2.25.0)

![The Starward Dock and its menu](docs/screenshots-2250/starward-dock.png)

- **Starward Dock** (7 x 7 x 7): the Space Elevator's Assembler, Pumping and Mining modules in one, without an elevator, a computer or needed plasma. What lies under Make decides: a space part, a cell of a fluid, or an ore. Up to six take turns.
- All 41 recipes of the Space Assembler, all 40 fluids of the pumps, and every asteroid with every drone. A better core flies more at once.
- Drones fly to the asteroid that brings the most of the wanted ore. A flight uses half the drill heads and rods. Its load goes to barrels at once, hundreds of stacks at a time.
- On magic up to x4 for no more EU: one part or load of fluid in ten comes twice, and the drones bring twice as much of every ore but the first.

## Stillpoint Forge (2.25.0)

- **Stillpoint Forge** (9 x 9 x 7): GregTech's five Bose-Einstein machines in one. Every recipe straight from molten fluids and parts.
- Its nanites are its speed and are not used up, up to 30,720 of each kind. More of them speed up a running job. Better ones do every step without a penalty.
- It draws up to 256 A, and 256 more for each energy hatch.
- Parts wait in drawers. Barrels fill the drawers directly, here and in the Runelight Chipworks: 40 million in three seconds.
- On magic up to x4 for no more EU, and one in ten is made twice.

## Runelight Chipworks (2.25.0)

- **Runelight Chipworks** (7 x 7 x 5): GregTech's Nanochip Assembly Complex and its ten modules in one. All 25 circuits straight from their real parts, with every step between added up from GregTech's own recipes. It needs no calibrating, special casings, lasers or water. Up to 64 at once in one job.
- Put the circuit under Make. It lets in only that circuit's parts, up to 21 kinds, and keeps them in drawers inside. An empty Make row gives them back.
- On magic up to x4 for no more EU, and one circuit in ten is made twice. It has its own NEI page.

## Celestial Collider (2.25.0)

- **Celestial Collider** (7 x 7 x 5): GregTech's Beam Crafter and Large Hadron Collider in one. All 25 recipes, up to 1,024 at once in one job.
- 64 CMS, ATLAS, ALICE or LHCb casings in the middle tray open the particles of that detector. Electrons, protons, neutrons, alpha particles and omega baryons need none.

## Nightward, Essentia Smeltery and a faster Grid Controller (2.25.0)

- **Arcane Nightward**: no monsters or bats spawn around it. It can be told to reach less. It costs 0.3 us a tick.
- **Thaumic Essentia Smeltery** (5 x 5 x 5): 576 items or buckets at once into all the essentia in them, for 500 EU a point where the Large Essentia Smeltery takes 15,360 and an aura node.
- **Grid Controller**: charges each player of the team with 4 amps at the best voltage of its network, at least 8,192 EU a tick. When everyone is full it looks four times less often.

## Longer machines and guide pictures (2.25.0)

- **Make it longer**: a button on a finished Arcane Boiler or steam machine. One block a press, up to 7, from the player's inventory; its back moves along and it keeps what it holds.
- With Angelica, every machine could lose its fire, runes, glass and circles until the game was restarted (`MachineMesh` kept a `Tessellator` that was only for recording a display list). Test client: `-PvalierDevClient=boiler -PvalierAngelica`.
- With a shader pack, the boiler and steam machines are lit side by side like blocks (their surfaces had no direction, so all of a machine was dark or bright at once).
- A boiler whose steam tank is full keeps a low fire and slow circles while it is hot; it burns nothing extra.
- A finished boiler or steam machine no longer shows its plain controller block in front of its model (the chunk was never redrawn).
- Every multiblock's guide page begins with a picture of the finished machine (`tools/guide_pictures.py`, run after the other guide tools).

## Loot spawners keep what you name (2.25.0)

The Allow list of a loot spawner is now called **Keep**. As before, everything it doesn't name is voided; new is that a short list makes its batches come faster: 2x for one item, 1.5x for two, 1.33x for three (`lootSpawnerFocus`). It has a guide page and a lesson.

## Flying without hitches (2.25.0)

On a dedicated server with Hodgepodge, each border a flying player crossed made the server wait for a strip of saved
land to come from disk, in the middle of its tick. That land now loads in the background; only chunks within two of a
player are still waited for. Measured over real land: 23.6 ms a crossing before, 0.6 ms now, and the land is there as
soon. Setting: `chunkStream` (default true). Clients need nothing for it.

## Resetting a personal dimension (2.3.6)

Personal Space locks a dimension's layers and biome once it exists. `/pdim reset` starts one over:

| Command | What it does |
|---|---|
| `/pdim reset` | Next to the portal of a personal dimension (within 4 blocks, outside it): says what will be wiped and waits. |
| `/pdim reset confirm` | Within 30 seconds of that: resets it. |
| `/pdim reset <dimension>` then `/pdim reset <dimension> confirm` | Ops and the console: any personal dimension. |

- **What happens:** the dimension is unloaded and everything in its folder (chunks, chunk loaders' tickets, its data)
  moves to `pdim-reset-backups/<folder>-<time>/` next to the world. Only Personal Space's own settings file stays.
  Its layers and biome may then be changed once more in the portal's settings (sneak + right-click). The next trip in
  generates it fresh, and you land on the new ground with a new return portal: Personal Space alone would keep the old
  arrival height and build no return portal, so the mod moves every portal leading there to the new ground level + 1
  when the dimension loads again, and builds the return portal the tick after.
- **Who may:** anyone who could break the portal block, the same rule Personal Space uses for its settings, so claim
  the portal's chunk. Ops always may.
- **Only while nobody is in it:** checked when asked, when confirmed, and again at the start of the tick that unloads
  it (Forge would otherwise unload a world with a player in it).
- **Undo:** stop the server, move the files from the backup folder back into the dimension's folder.
- **Settings first (2.3.7):** until the new settings are saved (Done in the portal's settings, even without changes), a
  plain right-click on the portal sends nobody in and says why, since a trip in would generate the area with the old
  settings.
- `/pdim peaceful` stays as it was. Settings: `pdimReset` (default true), `pdimResetConfirmSeconds` (default 30).
  Saved: `data/valiertweaks_pdimreset.dat`.

## Real terrain for a personal dimension (2.3.7)

Personal Space only makes flat, layered worlds. `/pdim terrain realistic` gives a personal dimension Realistic World
Gen 2's own terrain for its biome instead, everywhere and without end: for Jungle Canyon, its canyons, cliffs of banded
hardened clay, jungle, rivers and river junctions, like the overworld's, but with nothing else (no oceans, coasts, other
biomes, volcanoes or lava caves).

| Command | What it does |
|---|---|
| `/pdim terrain` | Next to the portal: says whether the dimension has flat layers or real terrain, and its biome. |
| `/pdim terrain realistic` / `flat` | Next to the portal, before the dimension has generated anything (right after `/pdim reset`): sets it. |
| `/pdim terrain realistic\|flat <dimension>` | Ops and the console. |
| `/pdim rivers` (2.3.8) | Inside such a dimension: the nearest river (middle of its channel) and river junction, with coordinates, distance and direction, from RWG2's own river noise (right even where nothing has generated yet). |

- **Order:** `/pdim reset` and confirm; pick the biome (Jungle Canyon) in the portal's settings and press Done;
  `/pdim terrain realistic`; go in. The biome must have RWG2 terrain (in Valier's Personal Space list that's Jungle
  Canyon); the layers then only set the sky's horizon.
- **Arriving:** the click that starts the first trip points the portal up in the air (Personal Space's teleporter reads
  where to land at the click, before the dimension loads; 2.3.7 set it too late and landed a player inside a hill); at
  the end of that tick everyone who arrived there, at any height, is moved onto dry ground near the portal's spot (not
  water or leaves, room for the return portal and a player), where the return portal is built (2.3.8).
- **Rivers:** RWG2's rivers run along the borders of noise cells about 1,250 blocks across, so the nearest can be a few
  hundred blocks away; `/pdim rivers` finds it (the self-test checks there is water where it points).
- **How:** a server-side mixin in Personal Space's world provider gives such a dimension RWG2's chunk generator and a
  one-biome copy of RWG2's biome picker that answers "this biome, far inland, no volcano" everywhere; rivers and
  junctions are RWG2's own noise. The seed is the world's mixed with the dimension number. Players' clients are
  unchanged (they get chunks); portals, reset and peaceful work as for any personal dimension.
- **Not there:** GregTech ore veins (only RWG2's vanilla emerald and redstone showed up in the test).
- Setting `pdimRealisticTerrain` (default true; off: those dimensions generate flat again). Needs Personal Space and
  RWG2. Saved: `data/valiertweaks_pdimterrain.dat`.

## Moving a return portal (2.3.9)

`/pdim moveportal <x> <y> <z>`, standing next to the return portal inside a personal dimension (for anyone who could
break it), moves that return portal to another spot in the dimension and points the portal it leads back to at the new
spot, so trips in arrive there. Ops and the console: `/pdim moveportal <dimension> <x> <y> <z>`. The new spot, and the
arrival spot just in front of it (the portal's facing, north by default) with two blocks of room, must be clear. After a
move, the reset code no longer re-aims that dimension's portals (it only ever re-aims portals still pointing where they
did before a reset).

## Spectator mode (2.3.9)

Minecraft 1.7.10 has none. `/spectate` toggles one: fly everywhere, **through blocks**, unseen (ServerUtilities'
vanish) and untouchable, with night vision to see inside rock, and hands off the world (no breaking, placing, using,
attacking or picking up; mobs drop you as a target). `/spectate` again puts flying, damage and vanish back as they were;
stopping inside a block lifts you to the first spot above where you can stand. It survives logging out.

- **Who:** ops, the console, and players with the ServerUtilities permission `valiertweaks.spectate`. Ops and the
  console can switch others: `/spectate <player> [on|off]`.
- **Through blocks** needs this jar (2.3.9 or newer) on the player's own computer too: 1.7.10's own movement code
  already lets an entity with `noClip` through blocks (client movement, the client's push-out, and the server's "moved
  wrongly" check all honour it), so the server sets it every tick and the player's Valier Tweaks does on their side, and
  hides the "inside a block" overlay. Their game says it can, on joining a world, only to a server with 2.3.9 or newer
  (FML disconnects a player whose message a server doesn't know); the server only answers games that said so. With an
  older jar, `/spectate` still flies, hides and protects, but stops at walls.
- Settings: `spectatorMode`, `spectatorVanish`, `spectatorNightVision` (all default true). Saved in the player's
  persisted data (`ValierSpectator`).

## No ash from boilers (1.2.0)

GregTech's solid fuel boilers put ash or dark ash into their output slot as they burn coal, charcoal, coke and so on.
With this mod they don't:

- **Which boilers:** the small coal boiler and the high pressure coal boiler, and GT++'s LV, MV and HV advanced
  boilers. GregTech's other boilers (large boilers, lava, solar) never made ash.
- **Fuel works as before:** the same items count as fuel, last as long and make as much steam. Only the ash is gone.
- **Ash already in a boiler** stays until someone takes it out.
- **Not changed:** coke ovens make no ash anyway. Machines whose recipes list ash, such as the Bricked Blast Furnace,
  the Pyrolyse Oven and the Industrial Coke Oven, still make it.

It patches two GregTech methods at load time (mixins, loaded through UniMixins' late mixin loader, only when GregTech
is installed):

- **Small and high pressure coal boilers:** `MTEBoilerBronze.combustFuel`, which picks how much ash a burned item
  leaves, returns none.
- **Advanced boilers:** in `MTEAdvancedBoilerBase.consumeFuel`, the two calls that add tiny ash to the output slot add
  nothing.

## Railcraft boilers don't explode (1.13.0)

Railcraft blows a steam boiler up when water reaches it while it is **superheated** (300 or more) and its water tank
is **empty**: typically the water supply ran out while the firebox kept burning, and then the water came back. Its
explosion has no entity behind it, so `mobGriefing false` doesn't stop it, and neither do GregTech's machine
explosion settings; Railcraft itself has no setting for it.

With this mod (`noRailcraftBoilerExplosions`, on by default) it doesn't explode:

- **What happens instead:** the boiler hisses and puffs smoke, takes the water and cools to 299 (as Railcraft has it
  just before its explosion), and keeps working. Nothing breaks. The server log gets a line with where it was.
- **Only Railcraft boilers:** it cancels an explosion (Forge's `ExplosionEvent.Start`) only when it starts exactly at a
  Railcraft boiler block (a firebox or tank) and has no entity behind it. Every other explosion is untouched.
- **Without Railcraft** it does nothing. Clients need nothing.

## Loot spawners (1.3.0)

A mob farm spawns real mobs, which then have to be killed and their drops picked up: lag, and on a peaceful server
hostile spawners do nothing at all. A loot spawner skips the mobs and makes just their loot:

- **Making one:** sneak-right-click a mob spawner with a **block of diamond** (used up; not in creative). Any spawner
  works: one found in a dungeon or fortress, or one moved with JABBA's diamond dolly. The diamond block isn't placed.
- **What it does:** it stops spawning mobs. Every spawner cycle (its own timing; for a vanilla spawner, up to 4 mobs
  every 10 to 40 seconds) it makes the loot those mobs would have dropped and puts it into the inventories touching
  it, on any side: chests (double chests too), barrels, drawers, hoppers, machines, AE2 interfaces, GregTech item
  pipes, EnderIO item conduits and BuildCraft pipes.
- **Every side:** each stack is offered to all six neighbours in turn (below, above, north, south, west, east), and
  what doesn't fit in one goes on to the next. So with the chest below full, the loot goes into the chest beside it.
  From 1.14.0 storage (chests, barrels, drawers, machines) is offered everything first, and pipes and conduits only get
  what storage won't take.
- **When everything is full** it keeps that batch itself (up to 27 stacks) and makes no more until the loot has gone.
  Nothing is ever dropped on the ground. Hoppers under it, EnderIO conduits set to extract and AE2 import buses can
  also pull from what it keeps. With nothing touching it, it makes nothing.
- **The loot:** the mob is made in memory only (never added to the world, so no AI, pathfinding or ticking), then put
  through what a player kill runs: the mob's normal drops, its equipment, the 2.5% rare drop (a wither skull, say), and
  the drop event other mods add loot through. So drops only a player kill gives (blaze rods) come too. There's no
  Looting and no XP. Big slimes split into small ones and those drop slimeballs, as when killed. A spawner that dresses
  its mobs (a skeleton's bow, Nether skeletons that are wither skeletons) does so here too.
- **No damaged items (1.4.0):** sneak-right-click a loot spawner with a **block of emerald** and it throws damaged
  items away: the worn swords, bows and armour mobs drop never come out, only undamaged loot. Anything damaged it was
  keeping goes too. The emerald block is kept in the spawner (not in creative): do it again to switch it off and get
  the block back, and it drops if the spawner is broken. Gear a mob picked up drops undamaged, so that still comes
  out.
- **Looting from lapis blocks (1.7.0):** sneak-right-click a loot spawner with a **block of lapis lazuli** to put
  one in. Its mobs' loot is then rolled with Looting, as if killed with a Looting sword: 1 block gives Looting I, 3
  give Looting II, 6 give Looting III (`lootSpawnerLootingBlocks`; more numbers allow higher levels). One goes in per
  click; the message says how many more the next level takes. The level shows in its status, in players' hover
  ("Valier Loot Spawner: Zombie, Looting II") and in the wrench's item. The blocks stay in it and drop when it is
  broken. Claims apply.
- **XP as bottles o' enchanting (1.7.0):** sneak-right-click a loot spawner with a **block of gold** and the XP its
  mobs would have given a player comes out as bottles o' enchanting with the loot, one per 7 XP
  (`lootSpawnerXpPerBottle`; a thrown bottle gives 3 to 11, 7 on average). What is left over waits for the next batch.
  The gold block is kept in it: do it again to switch it off and get it back; it drops if the spawner is broken.
- **Infernal Mobs (1.7.0):** a loot spawner's mobs can be Infernal Mobs elites, as real spawned mobs are (1 in 20 on
  a GTNH server, by Infernal Mobs' own settings). An elite's extra loot comes out too: the enchanted chainmail, iron,
  gold and diamond armour witches were known for in mob farms, tools, books, potions and the rest of Infernal Mobs'
  lists, all undamaged, and its extra XP counts for bottles. `lootSpawnerInfernalMobs` switches it off.
- **Special Mobs (1.7.0):** a loot spawner's mobs are swapped for Special Mobs variants as real spawned mobs are (by
  its own weights; on a GTNH server every blaze, and some zombies, creepers, skeletons and others), and the variants'
  own loot comes out. `lootSpawnerSpecialMobs` switches it off.
- **Speed from cursed earth (1.8.0):** sneak-right-click a loot spawner with Extra Utilities' **cursed earth** to put
  one in. Its batches then come faster: 1 gives Speed I (twice as often), 3 give Speed II (3 times), 6 give Speed III
  (4 times) (`lootSpawnerSpeedBlocks`; more numbers allow higher levels, each one more time as fast). The batch
  already counting down speeds up too. Cursed earth placed right under a loot spawner counts as one put in
  (`lootSpawnerSpeedBelow`), the way it speeds up a vanilla spawner. One goes in per click; the level shows in its
  status, players' hover and the wrench's item; the blocks stay in it and drop when it is broken. However fast, a
  loot spawner makes at most one batch a second. Claims apply.
- **Cursed earth makes no real mobs (1.8.0):** Extra Utilities runs the vanilla countdown of any spawner standing on
  cursed earth and, when it reaches 0, spawns the spawner's mobs itself (persistent ones, no player needed). A loot
  spawner never used that countdown, so cursed earth didn't speed it up, but one left idle on cursed earth for about
  half an hour could start spawning real mobs. Its countdown is now kept full every tick, so it never gets there.
- **Taking the blocks back (1.7.0):** sneak and hit (left-click) a loot spawner with an empty hand: every lapis,
  cursed earth, gold and emerald block in it comes back to you, and Looting, Speed, bottles and the damaged-items
  filter switch off. The gold and emerald blocks can also be switched off on their own by sneak-right-clicking with
  that block again.
- **Existing loot spawners** get all of this as soon as the new version runs: every batch is rolled fresh.
- **Picking one up (1.5.0):** sneak-right-click a loot spawner with a **wrench** (GregTech's, EnderIO's Yeta wrench,
  AE2's quartz wrenches, BuildCraft's) and it comes off as an item called **Valier Loot Spawner** with its mob, say
  "Valier Loot Spawner (Zombie)". The item keeps its mob, its settings and its emerald block. The loot it was keeping
  drops. Place the item anywhere and it is a loot spawner again. Claims apply, as when making one. Placing works by
  hand (and by anything that places blocks the way a player does).
- **Changing its mob with a spawn egg (1.6.0, off by default):** with `lootSpawnerSpawnEggs` on, sneak-right-click
  a loot spawner with a spawn egg and it makes that mob's loot from now on, the mobs dressed as a vanilla spawner
  dresses them. The egg is used up (not in creative). Claims apply and blocked mobs are refused. What it was keeping,
  its timer and its emerald block stay. Plain spawners are left alone. (Botania's tooltip tip about spawn eggs is its
  own creative-only feature, and it doesn't change a loot spawner.)
- **What players see (2.0.0):** the Valier Loot Spawner block (a gold-framed cage; from 2.28.0 an arcane one) with its mob spinning inside
  (faster as the next batch comes up), and WAILA's name "Valier Loot Spawner (Zombie, Looting II)". 1.5.0 to 1.14.0
  showed a vanilla spawner with an empty cage instead (`lootSpawnerHoverName`, gone in 2.0.0).
- **Status:** sneak-right-click it with an empty hand to see its mob, its timing, whether it is working or waiting
  (and why) and when the next batch comes. On an ordinary spawner the same click says how to make one.
- **Protection:** it only works where the player could break the spawner, so claims keep others from converting
  yours. Ops always may.
- **No surprise mobs (fixed in 1.5.0):** EnderIO runs a spawner up to 6 times when a player breaks it, to spawn a last
  few mobs. The protection check above looks like a break to it. So a player who isn't an op could get a burst of real
  mobs when making a loot spawner, switching the emerald filter or picking one up, and breaking one did it for anyone.
  Now a loot spawner's own spawner part never runs: it needs a player within 0 blocks, and its real range is kept in
  the save. A plain spawner is held the same way for the moment it is being converted.
- **Breaking it (2.0.0):** players can't (in survival), and explosions and the Wither can't either: move it with a
  wrench. Creative players, a Matter Manipulator or another mod removing it: what it was keeping and the blocks paid
  into it drop. Before 2.0.0 a pickaxe broke it into EnderIO's broken spawner.
- **Blocked mobs:** the Wither and the Ender Dragon (`lootSpawnerBlockedMobs`).

How it is stored: since 2.0.0 it is its own block and tile (`valiertweaks.LootSpawner`), its state still in a small
compound (`ValierLootSpawner`) inside its spawn data. Before 2.0.0 it was an ordinary spawner marked that way; such a
spawner (an old save, or one a dolly moved) becomes the block as its chunk loads, or within 2 seconds if it turns up
some other way. Players' computers get a plain spawner tile for it, so vanilla draws the mob.

## XP crafters (1.9.0, menu and store 1.11.0, essence berries 1.12.0, cost settings 1.14.0)

GTNH has crafting recipes made only of XP buckets: a tiny pile of gallium dust from 8, a tiny pile of arsenic from 7,
a small pile of brick dust from 4, iron dust from 2, and so on (27 of them). An XP crafter makes them from liquid XP.

- **Making one (1.11.0):** a shaped recipe (mirrored works too; `xpCrafterTank` sets the tank):

  | | | |
  |---|---|---|
  | ULV fluid tank | LV pump | LV conveyor |
  | ULV fluid tank | crafting table | any LV circuit |
  | ULV fluid tank | LV pump | LV robot arm |

  The tanks are GT++'s **Ultra Low Voltage Fluid Tank**, empty (one holding fluid doesn't fit, so none is lost) and not
  crafters already. The result is a "Valier XP Crafter": one of the tanks, renamed, with a tooltip saying what it makes.
  1.9.0 and 1.10.0 made it from one tank and a block of diamond; crafters made that way keep working.
- **Placed, it is the Valier XP Crafter block (2.0.0; before, it stayed a ULV fluid tank).** Its tank holds 32,000
  mB and takes only liquid XP, from pipes, buckets and its menu (EnderIO and OpenBlocks call it `xpjuice`). Its input
  slot takes only liquid XP containers (emptied into the tank each second, the empties kept for pipes to take) and
  essence berries; pipes and hoppers can take its empties and its store. A crafter that was a GregTech tank becomes
  this block within a second of its chunk loading, keeping its fluid (whatever it was, however much), slots and
  record; its covers drop.
- **Its menu (1.11.0):** right-click it, with an empty hand or holding anything except a GregTech tool (wrench,
  screwdriver, mallet, hammer, crowbar, wire cutter, soldering iron, jackhammer) or a cover, which go to the tank as
  GregTech has them (1.11.0 needed an empty hand). It is a chest window the server fills, so every player sees it
  without a mod:
  - **Top row:** liquid XP (click it holding a bucket or cell of liquid XP to pour it in; shift-click pours the whole
    stack), a gauge of its tank, and its status (green working, yellow waiting, red stuck).
  - **The next three rows:** everything it can make (27), cheapest first, with the liquid XP each takes and what full
    dust would make. Click one to make it (it shines, "Making this now"); click it again to stop.
  - **The fifth row is its store:** what it made that nothing touching it took yet, up to 9 stacks. These are real
    items: take them (click, shift-click, a number key). Nothing can be put in.
  - **Bottom row:** full dust (click it holding a block of emerald to switch it on; click again to get the block back),
    pages if there are ever more than 27 things it can make, how many it has made, and how it works.
  - Clicks on the icons are buttons: nothing can be taken out of them, and the window is sent again after every click,
    so what the client guessed is put right. Where claims stop a player breaking it, they can look but not change it or
    take from its store.
- **Choosing what it makes** also works without the menu: sneak-right-click it with that item, such as a tiny pile of
  gallium dust. The item isn't used up. A dust no XP recipe makes is refused, with the list of what it can make.
  Claims apply.
- **What it does:** once a second it hands its store to the chests, inventories and pipes touching it (the same way
  loot spawners do: storage first, pipes only what storage won't take, from 1.14.0, so a pipe bringing it berries
  doesn't carry its output off into other crafters' tanks), takes the liquid XP it needs from its tank and makes the item, as many as it has XP for (at most
  64 a second) and room in its store, and hands those over too. A recipe's cost is the liquid XP in its buckets: 1,000
  mB a bucket, so a tiny pile of gallium dust takes 8,000 mB. It takes XP only as it needs it, so with nothing to make,
  or its store full, the XP stays in the tank. Before 1.11.0 it had no store and made nothing with nowhere to put it.
- **Solid XP (1.12.0):** when its tank hasn't enough liquid XP (or holds another fluid), it takes **essence berries**
  (Tinkers' Concentrated Essence Berry, what CropsNH's essence berry crop drops) from the chests and inventories
  touching it, as few as it needs, 250 mB each (`xpCrafterSolidXp`): the same as GTNH's fluid extractor makes from
  one, and what eating one gives on average (6 to 19 XP, at the 20 mB a point EnderIO and OpenBlocks count). Pipe a
  berry farm straight into the crafter (a GregTech tank takes items into its input slot; from 1.13.1 the crafter uses
  berries there, first), or into a chest next to it. From 1.14.0 a crafter's tank takes only liquid XP containers and
  essence berries from pipes, hoppers and other crafters, so nothing else can block its input slot (plain tanks still
  take anything, as GregTech has it). In its menu, click liquid XP holding berries to put one in
  (shift: the stack).
- **Bigger than the tank:** XP it has taken towards the next craft is held by the crafter itself, so a craft can cost
  more than the tank holds (72,000 mB for full gallium dust).
- **Full dust:** sneak-right-click it with a **block of emerald** (`xpCrafterFullItem`, kept in it; not in creative)
  and it makes the whole dust instead of a tiny or small pile, for 9 or 4 times the liquid XP: gallium dust from
  72,000 mB, arsenic dust from 63,000, brick dust from 16,000 (`xpCrafterTinyTimes`, `xpCrafterSmallTimes`; GregTech
  makes a dust from 9 tiny or 4 small piles). Recipes that already make a whole item don't change.
- **Cheaper (or dearer) crafts (1.14.0):** `xpCrafterCostPercent` scales every recipe's cost (25: a quarter, so a tiny
  pile of gallium dust takes 2,000 mB), and `xpCrafterCosts` sets single items, by ore dictionary name or item name,
  e.g. `dustTinyGallium=2000`. Full dust still takes 9 or 4 times the cost. The menu, the item's tooltip and WAILA show
  the cost the server uses. Changed in the config, they take effect at the next restart. Sneak-right-click
  with the emerald block again, or sneak and hit it with an empty hand, to switch it off and get the block back.
- **Status:** sneak-right-click it with an empty hand: what it makes, the XP each takes, whether it is working or
  waiting and why, its tank and the XP it holds, how many it has made and what its store holds.
- **Breaking it** (however: a player, an explosion, a Matter Manipulator) drops the XP crafter item with its recipe,
  emerald block, the XP it held and the liquid XP in its tank (2.0.0), and its store and slots as items; placed again,
  it carries on.
- **What players see:** the crafter block, NEI's recipe and listing (also under "@Valier"), the Valier creative tab,
  and WAILA's lines: what it makes, the cost, the status, its tank, the XP held, the count and its store (the server
  keeps each crafter's info ready, refreshed every second and whenever it changes, since WAILA asks on its network
  thread). WAILA option "Valier XP crafters" turns the lines off.

Stored in each world's `data/valiertweaks_xpcrafters.dat`, by position (the block holds the tank and slots).

## Whole steel dust from chain armour (1.9.0)

GregTech macerates a chain helmet into 5 small piles of steel dust and chain leggings into 7. With
`chainArmourFullDust` the helmet gives 1 steel dust and the leggings 2 (boots 1 and chestplates 2, as before), so a
full set still gives 6. Every GregTech macerator uses these recipes; they are changed at server start. Clients' NEI
still shows the small piles. The arc furnace (nuggets) is unchanged.

## Config (`config/valiertweaks.cfg`)

| Setting | Default | Meaning |
|---|---|---|
| `finishLumberAxeTrees` | `true` | Fell the rest of a tree when a lumber axe chop stops early. |
| `maxExtraLogs` | `1024` | At most this many extra logs per tree. |
| `logsPerTick` | `128` | Extra logs broken per tick (Tinkers' own rate). |
| `pdim` / `peacefulDimensions` | `true` | The `/pdim peaceful` switch. Off: no dimension is kept peaceful. |
| `boilers` / `noBoilerAsh` | `true` | Solid fuel boilers make no ash. Off: GregTech's normal ash. |
| `noRailcraftBoilerExplosions` | `true` | Railcraft boilers vent steam instead of exploding when water reaches them hot and dry. Off: Railcraft's explosion. |
| `lootspawner` / `lootSpawners` | `true` | Loot spawners work. Off: none can be made, and existing ones become ordinary spawners of the same mob again within 2 seconds of loading, dropping what they kept. |
| `lootSpawnerItem` | `minecraft:diamond_block` | What it takes to make one (`mod:item` or `mod:item:meta`). Empty: free, with an empty hand. A name that isn't an item: none can be made (a warning is logged). |
| `lootSpawnerItemCount` | `1` | How many of that item. |
| `lootSpawnerSpeed` | `1.0` | 1 = as fast as the spawner would spawn mobs; 2 = twice as often. |
| `lootSpawnerNeedsPlayer` | `false` | Only work with a player within 16 blocks, like a vanilla spawner. Off: whenever its chunk is loaded. |
| `lootSpawnerBlockedMobs` | `WitherBoss`, `EnderDragon` | Mobs whose spawners can't become loot spawners. |
| `lootSpawnerFilterItem` | `minecraft:emerald_block` | What makes a loot spawner throw damaged items away (kept in it, given back when switched off). Empty or not an item: it can't be switched (ones already set stay set). |
| `lootSpawnerFilterItemCount` | `1` | How many of that item. |
| `lootSpawnerLootingItem` | `minecraft:lapis_block` | What gives a loot spawner Looting, one per click. Empty or not an item: none can be put in. |
| `lootSpawnerLootingBlocks` | `1, 3, 6` | How many it needs for Looting I, II, III (rising; more numbers, higher levels). |
| `lootSpawnerSpeedItem` | `ExtraUtilities:cursedearthside:0` | What gives a loot spawner Speed, one per click. Empty or not an item: none can be put in. |
| `lootSpawnerSpeedBlocks` | `1, 3, 6` | How many it needs for Speed I, II, III: 2, 3 and 4 times as often (rising; more numbers, higher levels). |
| `lootSpawnerSpeedBelow` | `true` | That item as a block right under a loot spawner counts as one put in. |
| `lootSpawnerXpItem` | `minecraft:gold_block` | What switches bottles o' enchanting on (kept in it, given back when switched off). Empty or not an item: it can't be switched. |
| `lootSpawnerXpItemCount` | `1` | How many of that item. |
| `lootSpawnerXpPerBottle` | `7` | XP per bottle o' enchanting. |
| `lootSpawnerInfernalMobs` | `true` | Infernal Mobs elites and their loot, as with real spawned mobs. |
| `lootSpawnerSpecialMobs` | `true` | Special Mobs variants and their loot, as with real spawned mobs. |
| `lootSpawnerWrench` | `true` | Sneak-right-click with a wrench picks a loot spawner up as a Valier Loot Spawner item. |
| `lootSpawnerSpawnEggs` | `false` | Sneak-right-click with a spawn egg changes a loot spawner's mob (egg used up). |
| `xpcrafter` / `xpCrafter` | `true` | XP crafters can be made and work. Off: none can be made, and existing ones stop (keeping what they know). |
| `xpCrafterTank` | `gregtech:gt.blockmachines:817` | The GregTech tank three of which (with two LV pumps, an LV conveyor, an LV robot arm, a crafting table and an LV circuit) craft one (GT++'s ULV fluid tank). Any GregTech tank works. Not an item: none can be made. (1.11.0 removed `xpCrafterItem`, the diamond block of the old recipe.) |
| `xpCrafterFluids` | `xpjuice` | Fluids that count as liquid XP. Recipes made only of containers of these are what it can make. |
| `xpCrafterSolidXp` | `TConstruct:oreBerries:5=250` | Items it takes as liquid XP (`mod:item:meta=mB`), from inventories touching it or its menu. By default Tinkers' Concentrated Essence Berry, 250 mB. |
| `xpCrafterFullItem` | `minecraft:emerald_block` | Switches full dust on (sneak-right-click, or its menu; kept in it, given back when switched off). |
| `xpCrafterTinyTimes` | `9` | Times the XP for a whole dust instead of a tiny pile. |
| `xpCrafterSmallTimes` | `4` | Times the XP for a whole dust instead of a small pile. |
| `xpCrafterCostPercent` | `100` | Every XP recipe's liquid XP, in percent of GTNH's XP bucket recipe (1 to 1000). |
| `xpCrafterCosts` | (empty) | Items whose craft costs a set amount instead, as `item=mB`: an ore dictionary name (`dustTinyGallium=2000`) or `mod:item[:meta]`. Entries that set nothing are named in the server log. |
| `macerator` / `chainArmourFullDust` | `true` | Chain helmets macerate into 1 steel dust, chain leggings into 2. |
| `pipes` / `pipeItems` | `8, 32, 64, 256, 160, 320, 4096, 1280, 5120, 20480, 81920`, the last four again | Items one pulling or Request face moves per transfer at most, per tier in metadata order (Basic, Advanced, Elite, Wireless, Superior, Ultimate, Creative, Astral, Celestial, Cosmic, Eternal, then those four as Wireless). An older, shorter list gets the new tiers' defaults added, and Wireless its new amount if it still had the old one. |
| `pipeFluids` | `1000, 4000, 16000, 64000, 40000, 160000, 1000000, 1280000, 10240000, 81920000, 655360000`, the last four again | The same for fluid (mB). |
| `pipeTicks` | `20, 10`, then `5` for all the others | Ticks between a working face's transfers, per tier. |
| `pipeMaxSleepTicks` | `100` | Longest wait of a face that keeps finding nothing to do (20 to 1200). |
| `pipeBudgetMicros` | `2000` | Most time a tick spent on pipes, in microseconds; the rest waits a tick. |
| `pipeNetworkMax` | `4096` | A network of more pipes than this does nothing (a safety limit). |
| `pipeWirelessCrossDimension` | `true` | Wireless pipes link across dimensions. |
| `pipeHeldStacks` | `4` | Stacks a face may hold back before the oldest drops. |
| `barrels` / `barrelStacks` | `64, 512, 4096, 32768, 262144, 2097152, 16777216` | Stacks of its item a barrel of each tier holds (Basic, LV to LuV; ZPM to UXV hold 8 times more each). (2.3.0) |
| `barrels` / `barrelControllerMax` | `2048` | Barrels one Barrel Controller reaches at most. (2.4.0) |
| `barrels` / `barrelControllerRange` | `64` | How far (blocks, along each axis) a Barrel Controller reaches barrels. (2.4.0) |
| `quests` / `questsAutoInstall` | `true` | Add the Valier Logistics quest tab to BetterQuesting by itself at server start and after `/bq_admin default load`, when missing or out of date (its own quests only, progress kept, backup first). (2.4.1) |
| `satchels` / `satchelSlots` | `9, 18, 27, 36, 45, 54, 54` | Slots of each Satchel tier (LV to LuV, Creative), 1 to 54. |
| `satchelPerSlot` | `1024, 4096, 16384, 65536, 262144, 2147483647, …` | Items one Satchel slot holds, per tier. |
| `flaskTanks` | `9, 9, 18, 18, 27, 27, 27` | Tanks of each Flask tier. |
| `flaskPerTank` | `64000, 256000, 1024000, 4096000, 16384000, 2147483647, …` | mB one Flask tank holds, per tier. |
| `grid` / `gridAmps` | `4` | A quarter of the amps a Grid plug takes and a point sends a tick at LV to EV, at its tier's voltage; IV to UV take 4 times EV's, UHV to UXV 16 times (4: 16, 64, 256). |
| `gridCellEu` | `1e6, 4e6, … 1.6384e10` | EU each Grid Cell tier (LV to UXV) holds. |
| `gridRfToEu` | `false` | RF that comes in may go out as EU. Off, as GregTech has it in this pack. |
| `gridRfPerEu` | `3.6` | RF per EU, both ways (GregTech's own rate). |
| `gridControllerCrossDimension` | `true` | Controllers charge players in any dimension. |
| `gridLossPercent` | `0` | EU and RF lost on the way, as a percentage of what arrives (0 to 90). |
| `permissions` / `opLock` | `false` | Only the server console can op anyone. `/op` from a player (whatever their op level or rank), a command block or RCON is refused and logged. `/deop` and every other command work as before. (2.3.4) |
| `opQuiet` | `false` | The console's `/op` and `/deop` tell nobody in game: vanilla shows every op online, the newly opped player too, a grey "[Server: Opped X]" line. Only the console sees it. (2.3.4) |
| `worldEditRanks` | `true` | WorldEdit also asks the player's ServerUtilities rank, so a rank with `worldedit: true` (or single `worldedit.*` nodes, the more exact one winning) gets WorldEdit without op. Ops keep it either way. (2.3.4) |
| `thaumcraft` / `endlessWands` | `true` | Wands made with the server console's `/valier wand <player>` keep their vis full while their owner carries them (or has them in an open menu, such as an Arcane Worktable); in anyone else's hands they are plain wands. Off: every endless wand is a plain wand and `/valier wand` refuses. (2.3.5) |

## Build and test

- **Build:** `gradlew --offline assemble` (JDK 25). It compiles against a GTNH 2.9 server's Tinkers' Construct,
  UniMixins, GregTech, GTNHLib, ModularUI 2, AE2 and WAILA jars (see `dependencies.gradle`). Point it at your server folder with
  `-PgtnhInstance=<folder>`; by default it is `../../GTNH_Instance`.
- **Self-test:** on a test server started with `-Dvaliertweaks.selftest=true`, run `valiertweaks selftest trees`. It
  builds four trees and a log wall, and fake players chop them with real Tinkers lumber axes:
  - A, with an axe that has 3 uses left: the whole tree falls, every log drops, and the axe broke.
  - B, with a fresh axe: Tinkers fells it all, and this mod does nothing.
  - C, a log wall without leaves: no more than Tinkers' own 3x3 goes.
  - D, a sneaking player: only the clicked log goes.
  - E, with one log protected by a cancelled break event: everything but that log falls.

  The results are checked 3 seconds later, and the area is cleared afterwards.
- **Peaceful self-test:** `valiertweaks selftest peaceful` (same flag). The test world's overworld stands in for a
  personal dimension.
  - **Command:** it refuses outside a personal dimension and refuses a non-op naming a dimension. A player may switch
    it only where a break would be allowed.
  - **Spawning:** with peaceful on, a new zombie can't spawn, natural spawning is denied and a cow is unaffected. A
    zombie that was already there is gone 10 ticks later.
  - **Saving:** the list saves and loads.
- **Boiler self-test:** `valiertweaks selftest boilers` (same flag). It places a small coal boiler, a high pressure coal
  boiler and an LV advanced boiler as a player would, then runs coal through each boiler's own fuel step.
  - **Ash off (the setting):** 60 coal burn and each heats the boiler, and the ash slot stays empty. 4 coal blocks
    (normally a full dust of dark ash each) leave none either.
  - **Ash back on**, to show the test reaches GregTech's ash code: the same 60 coal leave ash, and a coal block leaves
    one dust of dark ash.
  - The setting is put back and the boilers are removed.
- **Railcraft boiler self-test:** `valiertweaks selftest railboiler` (same flag), in an empty chunk of the test world.
  It builds Railcraft's smallest boiler (a solid firebox with a low pressure tank on it) as a player would, waits for
  it to form, puts dirt two blocks from it, then sets it off through Railcraft's own code: the boiler is made
  superheated with an empty water tank, water is poured into the firebox, and the firebox ticks.
  - **On (the setting):** Railcraft cooled it to 299 (its explosion code ran), the explosion is stopped, and the
    boiler, its water, the dirt and the formed boiler are all still there.
  - **Other explosions:** an explosion with no entity behind it a few blocks away still breaks its dirt.
  - **Off**, to show the test reaches Railcraft's real explosion: the same steps blow the dirt away.
  - The setting is put back and the area cleared.
- **Loot spawner self-test:** `valiertweaks selftest lootspawner` (same flag), in an empty chunk of the test world.
  - **Clicks:** a sneaking fake player with diamond blocks makes one (one block used, none placed). Not sneaking does
    nothing, an empty hand shows the status or a hint, and a protected spawner or a Wither spawner is refused.
  - **Loot:** zombies, blazes (blaze rods), spiders, slimes (splitting) and wither skeletons from spawn data (the rare
    skull, no arrows). Nothing for a blocked mob or an arrow, and nothing joins the world.
  - **Output:** into a chest; kept when the chest is full and handed over later; nothing with nothing touching it;
    into a hopper beside it; pulled by a hopper under it; nothing can be put into it; a GregTech item pipe connects
    to it and takes its loot.
  - **Damaged items:** an emerald block switches it to throwing damaged items away (one block kept in it, a worn
    sword it was keeping gone, the status says so, it survives a save) and switches it back, giving the block back.
    A protected one can't be switched, and a plain spawner only says how. Zombies with swords that drop worn give
    worn swords, none once it throws damaged items away, and swords that drop undamaged still come out.
  - **Wrench:** a real GregTech steel wrench counts (its hammer and a pickaxe don't). A sneaking fake player picks a
    loot spawner up as a "Valier Loot Spawner (Zombie)" item with the zombie's id, the loot it kept dropping. Not
    without sneaking, not where protected, not a plain spawner, not with `lootSpawnerWrench` off. Placed through
    Forge's own placement, the item is the same loot spawner (mob, its own settings, emerald block, a fresh wait), and
    NEI naming another mob for it changes nothing. A claim that stops placing keeps the item, and with loot spawners off
    it places a plain zombie spawner, dropping the emerald block. The hover packet names it and carries no spawn data;
    with `lootSpawnerHoverName` off it carries the mob and its spawn data.
  - **Spawn eggs:** with `lootSpawnerSpawnEggs` off (the default) an egg changes nothing. On, a skeleton egg makes a
    zombie loot spawner a skeleton one (one egg used, its loot and emerald block kept, saved as a skeleton spawner,
    the hover renamed). The same mob again, an egg with no mob, a blocked mob and a protected spawner use nothing, and
    a plain spawner is left alone.
  - **Every side:** with the chest below full, a batch goes into the chest beside it.
  - **Gold block:** XP is counted as for a player kill (10 blazes give 100, cows 1 to 3 each). Without a gold block
    no bottles; with one (kept in it), 4 blazes (40 XP) give 5 bottles with 5 XP kept, the next 4 give 6 more with
    3 kept. The status says so, it survives a save, a protected one can't be switched, switching it off gives the
    block back, and on a plain spawner it only says how.
  - **Lapis blocks:** 1, 3 and 6 give Looting I, II and III (the setting changes that), and zombies rolled with
    Looting III drop far more rotten flesh. One block per click, none where protected, none past the most. The
    status, the hover and the wrench's item say Looting III, a placed one keeps it, and breaking it drops its 6
    blocks.
  - **Infernal Mobs:** with its rarity set to 1 for the test, every witch is an elite: armour comes out, none of it
    damaged, the elites' extra XP counts, and none stay in its list. With `lootSpawnerInfernalMobs` off, no elites.
    (It is off for the rest of the test, so counts stay exact.)
  - **Special Mobs:** every blaze and some zombies come as its variants, killed for loot and never in the world or
    in its replacement queue. With `lootSpawnerSpecialMobs` off, plain blazes. (Off for the rest of the test too.)
  - **Taking back:** a sneaking hit with an empty hand gives back 3 lapis, the gold and the emerald block and switches
    those off. Not without sneaking, not where protected, and an empty one says so.
  - **Cursed earth:** 1, 3 and 6 give Speed I, II and III; batches of a 400-tick spawner come every 200 then 100
    ticks, and the one counting down speeds up too. One per click, none where protected, none past the most. The
    status, the hover, the wrench's item and a save keep Speed III; a sneaking hit gives the 6 back and its normal
    speed. One under it counts as one (not with `lootSpawnerSpeedBelow` off). On a plain spawner, only a hint. Extra Utilities
    counts a plain spawner on cursed earth down 100 at a time (300 to 200); a loot spawner's count is full again after
    each of its own ticks, so it never reaches 0 and no real mob comes out.
  - **No surprise mobs:** with a player beside them, a plain spawner counts as active and a loot spawner doesn't. Run
    6 times the way EnderIO does on a break, the loot spawner spawns nothing. A plain spawner isn't active while its
    conversion is being asked about. The real player range (16) is still saved and sent to clients.
  - **Saving:** it saves as a plain spawner with its loot inside and would load as one without the mod. It comes back
    after a dolly-style move and as its chunk loads, and clients get a plain spawner packet without the loot data.
  - **Settings:** a misspelled conversion item makes none (not free ones); blown up, what it kept (and its emerald
    block) drops; switched off, it is a plain spawner again (dressed as before, ready to spawn) and what it kept drops
    on top, emerald block included. A real chicken
    nearby is never taken as a baby zombie's mount during 2000 zombie rolls.
  - **Over 70 ticks:** a broken one drops what it kept and its emerald block (a permission check alone doesn't). Its chunk unloads and loads
    again with it still working, and one left running fills its chest on its own.
- **XP crafter self-test:** `valiertweaks selftest xpcrafter` (same flag), in an empty chunk of the test world.
  - **Recipes:** GTNH's XP bucket recipes are found with their costs (tiny gallium 8,000 mB, tiny arsenic 7,000, small
    brick 4,000, iron dust 2,000, charcoal 1,000). Full dust: 9 times for a tiny pile (gallium dust), 4 times for a
    small one (brick dust), none for iron dust. Cost settings (1.14.0): with `dustTinyGallium=2000` and charcoal at 300
    set, and the rest at 50%, tiny gallium takes 2,000 (full gallium dust 18,000), charcoal 300, tiny arsenic 3,500 and
    iron dust 1,000; entries that set nothing are ignored, and with the settings put back the costs are GTNH's again.
  - **Crafting:** LV circuits are in the ore dictionary; three ULV fluid tanks, two LV pumps, an LV conveyor, an LV
    robot arm, a crafting table and an LV circuit make the crafter item (name and tooltip), mirrored too. Not with a
    conveyor for the arm, an LV tank, a crafter or a tank holding fluid among the tanks, nor the old tank and diamond
    block. In a crafting table it is in the output slot, the one the server sends to players. With Valier Client
    loaded, its copy of the recipe (for NEI) takes the same grid and not the wrong one.
  - **Working:** placed as a player places it, it is a crafter. An empty hand shows its status; a tiny pile of gallium
    chooses that (not without sneaking, not where protected); titanium dust is refused. 5,000 mB makes nothing yet,
    3,000 more make one into the chest, 20,000 make two more and keep 4,000. An emerald block switches to gallium dust
    from 72,000 mB, taken a tank at a time.
  - **Item and edge cases:** broken, it drops as the item with its recipe, emerald block and 4,000 mB, and placed again
    it carries on. A sneaking empty-hand hit gives the emerald block back. With nothing touching it what it makes waits
    in its store; with its store full no XP is taken (and it says why); with the chest full too it waits; with room in
    the chest a stack of its store goes in and it makes another. Its record saves, store too; removed without drops,
    it is forgotten and its 513 stored items drop where it was. A plain ULV tank only gets a hint.
  - **Menu (1.11.0), on a crafter of its own:** a right-click opens it with an empty hand or holding dirt (1.11.1),
    not holding a GregTech wrench or a cover (an LV pump). It
    shows the 27 things it can make, cheapest first, with costs, its empty tank and its status, and no pages.
    Clicking tiny gallium dust chooses it (it shines), again stops it, a shift-click chooses too. Icons can't be taken
    (click, number key, Q) or covered. A liquid XP bucket poured in fills the tank, the gauge shows it and the empty
    bucket stays on the cursor; dirt is refused. The 2 it makes from 16,000 mB wait in its store and show in the menu;
    with its store full it takes no XP and says why in red. Its store can be taken from (shift-click, click, number
    key) but not filled. Full dust from emerald blocks on the cursor (the gallium icon becomes gallium dust at 72,000
    mB) and back. Where protected it can be looked at but not changed or taken from. Further than 8 blocks it closes.
    Broken, its store drops with the crafter item.
  - **Essence berries (1.12.0):** a Concentrated Essence Berry counts as 250 mB, another ore berry doesn't. From a chest
    of 40 berries a crafter takes 32 for a tiny pile of gallium dust (which goes into the same chest), then the other 8
    towards the next, leaving the dirt in it. The tank's liquid XP goes first, then berries. With water in its tank it
    still crafts from berries, then says its tank holds something else. Clicking the menu's liquid XP holding berries
    puts one in, a shift-click the rest. The test also logs what GTNH's fluid extractor, centrifuge and macerator make
    of a berry (17 Nov: the fluid extractor 250 mB of liquid XP, the others nothing).
    From 1.13.1: the tank accepts berries from below as a pipe offers them, and 40 berries in the crafter's own tank
    are used, 21 to finish a tiny pile it held 2,750 mB towards, the other 19 towards the next.
  - **WAILA (1.10.0):** the data WAILA's server sends for the crafter (every provider registered for the tank, as
    WAILA asks them) says what it makes and the cost as soon as it is chosen; working, the 4,000 mB held and 3 made;
    gallium dust at 72,000 mB with full dust on; with its store full and nothing touching it, why, the 8,000 mB in its
    tank and the 576 stored items; nothing
    once it is forgotten, and nothing for a plain tank. With `valierclient` in the test server's `mods` too, Valier
    Client's name and line providers are run on that data, and the lines a player reads are checked (see its README).
  - **Chain armour:** the macerator recipes give 1, 2, 1 and 2 steel dust for helmet, leggings, boots and chestplate,
    also as a macerator looks them up.
- **2.0.0 self-tests** (same flag): `valiertweaks selftest mod` (one jar: the stub `valierclient` mod id, language
  file, server proxy), `valiertweaks selftest pipes` (in an empty chunk, after loading the chunks around it so nothing
  is generated over the rigs) and `valiertweaks selftest pipeperf`.
  - **Pipes:** joining chests and pipes but not stone, a wrench shutting a side, new faces being Provide, Pull to Push
    moving every item with none lost, an iron whitelist, a Request face keeping 10 iron stocked, a double chest counted
    as one inventory, liquid XP between two crafters, Wireless tags linking one owner's pipes and not another's, a loot
    spawner working with only a Valier pipe pulling from it, idle faces sleeping longer, keep amounts on Pull and Push
    faces, existing-item filters, Push/Pull faces, damage and mod filters, and `/valiertweaks pipes`.
  - **Speed:** 512 chest-pipe-pipe-chest rigs (1,024 working faces: moving, idle and Request) cost 0.195 ms a tick
    (limit 1 ms).
  - **19 Nov 2026, Valier Tweaks 2.0.0 (as 2.0.0-pre2):** all nine steps on the test server, 276 checks, none failed
    (mod 6, lootspawner 123, xpcrafter 70, pipes 18, pipeperf 2, railboiler 12, boilers 18, trees 12, peaceful 15).
    Converting a copy of the Valier world (3 loot spawners, 27 XP crafters) kept every setting, upgrade, paid block,
    crafter record and slot.
- **2.1.0 pipe self-tests** (in `valiertweaks selftest pipes`, two and four blocks above the 2.0 rigs):
  - **Priority and spread:** priority 10 before 0, in 4-item transfers, where 2.0 sent every other one to 0.
    Round robin between two equal chests (12 / 8). Even split of one 64 transfer (22 / 21 / 21). In order (the first
    takes all 30).
  - **Lists and void:** three lists at once (allowed cobblestone moved, denied dirt neither moved nor voided, sticks
    voided). A Pull face's Void list keeping 40 of 100 cobblestone, with nowhere to send anything. A Push face's Void
    list filling its chest and destroying the 54 that don't fit. Liquid XP voided down to 4,000 mB, and Deny winning over
    Void for fluids too.
  - **Creative pipes:** Pull filling a chest, Provide keeping a Request face at 100, a tagged creative pipe reaching a
    far Wireless pipe, and a creative fluid pipe filling an XP crafter. Only creative players and ops may change one,
    and it can't be broken in survival.
  - **Wrench, configurator, filters:** the wrench on a centre picking up the pipe and what it held back. The Pipe
    Configurator copying a face onto another (which keeps what it holds). 2.0 whitelists and blacklists read as Allow
    and Deny lists.
  - **Tiers, recipes, WAILA:** the new tiers' amounts, the recipes (none for creative), and the WAILA lines for a face
    and for the centre.
  - **20 Nov 2026, Valier Tweaks 2.1.0 (as 2.1.0-pre1):** all nine steps, 300 checks, none failed (mod 6, lootspawner
    123, xpcrafter 70, pipes 42, pipeperf 2, railboiler 12, boilers 18, trees 12, peaceful 15). Speed: 0.203 ms a tick
    for 1,024 working faces, the same as 2.0.
- **2.2.0 self-tests:**
  - **Loot filter** (in `valiertweaks selftest lootspawner`): Void lists by item, by NBT (one enchanted book destroyed,
    another kept; without NBT matching the entry names every book), by ore dictionary and by mod; an Allow list; Void
    winning over Allow; XP bottles filtered; stored loot the filter now destroys removed and counted. The menu: it opens
    for a player who may change the spawner and not where a claim keeps them out; list buttons, slots, right-click
    clearing; both lists kept through saving, loading and a wrench pick-up; the item's lore.
  - **Recipes** (in `valiertweaks selftest mod`): every craftable Valier item has a crafting recipe and an assembler
    recipe, and the assembler makes 8 Advanced item pipes from 6 Basic ones.
- **2.3.0 self-tests** (same flag), each in an empty chunk of the test world:
  - **`valiertweaks selftest barrels`:** putting in and taking out (one, a stack, everything carried), lock, keep, void
    overflow, hoppers and Valier pipes in and out, upgrading in place and wrench pick-up keeping what it holds, two
    barrels in different chunks linked to one channel sharing one count (640, take one, 639 in both), the channel holding
    the sum of its barrels, a barrel leaving with what the rest can't hold, a joining barrel holding another item
    refused, one barrel's chunk unloaded, another player's channel kept apart, saving and loading, the menu (and not where
    a claim keeps a player out), and an AE2 storage bus seeing, adding and taking the whole count. Also: a full hopper
    under it that can't pass items on adding nothing, a placement Forge undoes (another mod cancelled it) dropping and
    keeping nothing, and a barrel leaving a locked channel keeping its lock and item. 2.3.1: Holo Glasses seeing a linked
    barrel's whole count (639), not its output slot's stack; the Creative barrel set by a right-click (the stack staying
    in the hand), giving stacks, a hopper and a Valier pipe taking from it without end, taking nothing in, destroying its
    item with void overflow on (and still refusing others), no upgrade, no channel, and kept through a wrench pick-up.
  - **`valiertweaks selftest barrelperf`:** 1,024 linked barrels with 1,536 hopper calls a tick, under 1 ms a tick, and
    the shared count exact afterwards.
  - **`valiertweaks selftest satchels`:** pickup into the slot holding the item, new items into empty slots, void
    overflow on and off, the ore dictionary setting, thrown items not coming straight back, pickup off, keep amounts
    when placing, sneak + wheel, upgrades (only the next tier, only the right kind) keeping what it holds, the menu's
    clicks and settings, the menu closing when the Satchel leaves the hand, the Dock as an inventory and a tank with
    Valier pipes, and Flask pick-up, place, fill and drain. Also: a full voiding slot refusing what is put in by hand
    (only pickups are destroyed), flint and steel used from a Satchel wearing, a Satchel item nobody holds being let go,
    an item's slot found by lookup as slots empty and fill, and a full hopper under a dock adding nothing. 2.3.1: the
    menu staying open (and working on it) when the game swaps the held Satchel for an equal copy, as after the
    right-click that opened it, and closing for a different Satchel.
  - **`valiertweaks selftest grid`:** plugs fed by GregTech LV generators, points feeding GregTech LV hulls at their
    voltage, an over-voltage refused at the plug with nothing exploding, equal points sharing, priority 10 taking
    everything, a cell filling from what no point takes and powering a point when plugs stop, EU out as RF at 3.6 per EU,
    RF not turned into EU by default, another player's network kept apart, the menu, and a controller charging a
    GregTech battery in a player's inventory. Also: a point feeding a hull through a GregTech tin cable, a cell
    placement Forge undoes dropping nothing, the configurator pasting a network into the block's own team, a network's
    colour (from its name, then picked, saved and sent to its blocks), and 10% loss (32 EU in delivers 29).
  - **`valiertweaks selftest gridperf`:** a 200-block network moving power every tick, under 1 ms a tick, its points
    powered the whole time.
- **2.3.1 additions:** in `valiertweaks selftest pipes`, a loot spawner whose only pipe face on it is left on Provide
  pushing its batch through to a Push face's chest, with that face's Deny list keeping leather back; in
  `valiertweaks selftest lootspawner`, the menu's XP bottles and Damaged buttons paid from anywhere in the inventory and
  refunded, refused without the item, Looting + and - from and to the inventory, and the screen getting the levels.
  - **21 Nov 2026, as 2.3.1-pre2:** all 14 steps on the test server, 441 checks, none failed (mod 8, barrels 48,
    satchels 36, grid 20, lootspawner 153, xpcrafter 70, pipes 43, pipeperf 0.272 ms, barrelperf 0.288 ms, gridperf
    0.036 ms, railboiler 12, boilers 18, trees 12, peaceful 15; the perf numbers with Valier busy beside it).
- **`valiertweaks selftest barrelcontroller`** (`BarrelControllerSelfTest`, 2.4.0):
  - **Routing:** it reaches the 3 barrels chained to it, not one a block apart. Iron and gold go to their barrels.
    Dirt is refused with fill empty barrels off and starts the empty barrel with it on. A barrel emptied and given
    emeralds by hand is found for emeralds. NBT tells two enchanted books apart. Two linked barrels count as one store.
  - **Changes:** a barrel placed onto the chain joins (the network found again once). One placed 80 blocks away costs
    nothing. A broken one leaves.
  - **Slots, clicks, menu:** one output slot per barrel, a hopper under it pulling, a stack changed in place followed.
    Right-click and a quick second right-click (never into an empty barrel). The menu's switch and what it shows.
  - **AE2:** a storage bus seeing both barrels, putting in, refusing what no barrel holds, taking out, one item's amount
    from the lookup. A listening bus told of a barrel joining and of items put in by hand. Nobody listening: no watching.
  - **Valier pipes** (100 ticks later): a Request face keeping 32 charcoal stocked from a controller holding charcoal and
    coal (no coal taken); the same over Wireless pipes; a filtered Pull; a Push into it (dirt staying in the chest); a
    Pull with no list taking everything; a Request for white wool ignoring damage getting orange wool.
  - **Cost** (1,024 barrels, each holding a different item): checks on finding them again (under 25 ms), putting an
    item in (under 10 us), a pipe's lookup (under 10 us), an item no barrel holds (under 5 us) and the pipes' list of
    everything (under 10 ms).
  - **27 Nov 2026, as 2.4.0:** barrelcontroller 40, barrels 48, pipes 47, mod 8 (59 craftable items with both recipes),
    143 checks, none failed. With 1,024 barrels: found in 6.0 ms, put in 0.67 us, a pipe's lookup 0.81 us, an unknown
    item 0.17 us, the pipes' list 1.77 ms, a hopper's look over all 1,025 slots 1.19 ms.
- **`valiertweaks selftest barrelskins`** (`BarrelSkinSelfTest`, 2.4.4): barrel and Barrel Controller looks.
  - **Saving:** a barrel's and a controller's look come back from their saved tags and go out in the block's packet.
    Classic writes nothing, so older saves read the same; an unknown look reads as Classic.
  - **Menus:** Look steps on and back round the list; the screen gets it; nothing changes where a claim protects it.
  - **In the hand:** sneak + wheel steps a stack of 5 on and back (Classic takes the tag off again). A barrel item
    keeps the channel it remembers; a controller changes too; iron ingots don't.
  - **A GregTech wrench** through the click event: a linked barrel comes off in its look with its channel and goes
    back on both; one holding 300 diamonds keeps them and its look. Empty barrels of one look stack, not with Classic.
  - **Upgrades and breaking:** an LV upgrade keeps the look. Broken with an axe, a barrel drops in its look. A
    controller picked up with a wrench, broken with a pickaxe, its drops and middle-click all keep its look.
- **New land in a fresh test world (2.4.4, from the main session):** Hodgepodge's `throttleChunkGeneration` (on in
  GTNH) keeps freshly generated chunks loaded while they or a neighbour wait for population, up to 600 ticks. The grid,
  barrels and lootspawner steps unload a chunk, so they now start through `SelfTest.whenUnloadable`: at once on older
  land, otherwise once Hodgepodge lets go (about 30 s in a brand-new world).
- **2.5.0 filter pages (6 Dec 2026):** `valiertweaks selftest filterpages` and `valiertweaks selftest filterperf`, both
  in `selftest all` (after `pipes` and `pipeperf`).
  - **filterpages** (34 checks, an empty corner of its own): pages, arrows, the wheel and the "Page 2/3" label; the
    pipe and loot spawner menus turning pages, clicks, NEI drops, amounts and shift-clicks landing on the entry shown,
    and only the page shown sent; saving and loading past 18 entries (faces, pipes, loot spawners, a wrench's item);
    a 2.4.5 list loading as page 1 and written back unchanged, a 2.5.0 list read as 2.4.5 reads it, broken slots never
    lost; matching on page 3 (items, NBT, wildcard and ignored damage, ore dictionary, mods, fluids); the index against
    walking the list for every setting (3,600 look-ups, none different); the Pipe Configurator copying a 3-page face;
    a Pull face, a Request face and a loot spawner working on page-3 entries end to end.
  - **filterperf** (5 checks): one look-up, 18 entries the 2.4.5 way against 54 through the index: plain items 102 ns
    against 25 ns, NBT 670 against 99, ore dictionary 2,267 against 73, a loot spawner's filter 122 against 29. Pipes
    (256 Pull faces each looking past 18 other items a transfer, with full Allow, Deny and Void lists and a Push face
    with full lists, and 64 stocked Request faces; the four runs three times round, the best of each): 0.398 ms a tick
    with 2.4.5's 18 entries, 0.331 ms with 54 through the index; 54 the 2.4.5 way would have cost 0.590 ms.
  - `pipeperf` on the same world, three runs each: 2.4.5 0.426, 0.431, 0.379 ms; 2.5.0 0.377, 0.281, 0.320 ms.
  - **All 27 steps** in fresh worlds with Valier Magic 1.7.3 beside it: `RUN DONE: 27 steps, 746 checks, 0 failed
    steps` (VT250Fresh1). With the committed jar (VT250Fresh3): 746 checks, only `pdimterrain` failed, there and again
    alone in that world: a river runs through its sample of Jungle Canyon in that seed (137 and 57 of 256 columns).
    Alone in a new world (VT250Fresh4) it passed (255 of 256), as in the other worlds (256 of 256). Earlier
    runs had `barrelcontroller`'s listing timing at 10.67 ms once under load (5.02 and 1.68 ms alone).
- **30 Nov 2026, as 2.4.4:** all 24 steps, one at a time (each sent after the last one's summary), on the test server
  matching live (Valier Magic 1.5.1), in a brand-new world: 692 checks, none failed. grid 21, lootspawner 153,
  gtpipes 9, pipes 51, pipeperf, mod 9, barrels 48, barrelperf, barrelcontroller 40, barrelskins 26, satchels 67,
  quests 16, xpcrafter 70, gridperf, cost 11, railboiler 12, boilers 18, trees 12, peaceful 15, oplock 10, wand 10,
  pdimreset 44, pdimterrain 30, spectate 14.
- **`valiertweaks selftest pipebench`** (`PipeBench`, after 2.3.3; a benchmark, not part of a release's checks): Valier
  pipes against GregTech pipes and EnderIO conduits on the same rigs, each at its starting tier with default settings.
  It times the overworld's tick and the server's tick handlers with each case built, against the same empty corner
  before and after. Results on 22 Nov 2026 (gregtech 5.09.54.265, EnderIO 2.10.51):

  | Case | Valier | GregTech | EnderIO |
  |---|---|---|---|
  | Items, 256 chest-pipe-pipe-chest rigs | 0.19 ms, 2,051 items/s | 0.20 ms, 819 items/s (LV conveyor) | 0.53 ms, 2,048 items/s |
  | Fluids, 128 tank-pipe-pipe-tank rigs | 0.42 ms, 128,267 mB/s | 0.90 ms, 81,920 mB/s (LV pump) | 1.31 ms, 25,600 mB/s |
  | Idle, 2,048 item pipe blocks | 0.00 ms | 0.11 ms | 0.79 ms |

  Against AE2 (each rig its own small network: glass cable, an import bus on the source and a storage bus on the sink,
  ae2fc's fluid buses for fluids, a creative energy cell, no cards), two passes the second in reverse order, with the
  chests and tanks alone measured too (0.03 and 0.17 ms) and taken off:

  | Case | Valier | AE2 |
  |---|---|---|
  | Items, 256 rigs, the pipes' own cost | 0.15 ms, 2,051 items/s | 1.10 ms, 1,007 items/s |
  | Fluids, 128 rigs, the pipes' own cost | 0.31 ms, 128,267 mB/s | 0.88 ms, 507,733 mB/s |

  AE2's fluid import bus moves four times what a Basic fluid pipe does, so per mB moved it costs less than Basic.
  The tanks' own cost varied between runs (0.05 to 0.30 ms), so the fluid figures are the less certain ones.

  Valier's faster fluid tiers against the same AE2 rigs (two passes, tanks tended every 5 ticks, the tanks alone,
  0.20 ms, taken off; the busier tanks' extra work at higher rates stays in):

  | Fluid rigs, 128 | Cost a tick | mB a second | Cost per 10,000 mB/s |
  |---|---|---|---|
  | Valier Basic | 0.30 ms | 128,133 | 0.023 ms |
  | Valier Advanced | 0.47 ms | 1,025,067 | 0.005 ms |
  | Valier Elite | 0.73 ms | 8,200,533 | 0.001 ms |
  | AE2 fluid buses, no cards | 0.87 ms | 507,733 | 0.017 ms |

  The same results as charts. Per item or mB moved, Valier takes 60–95% less server time than the others; the one
  exception is Basic fluid pipes against AE2's fluid bus (38% more). `tools/bench_charts.py` draws them, and a PDF.

  ![Valier pipes: server time for the same amount moved, against GregTech, EnderIO and AE2](docs/pipe-benchmark-per-amount.svg)

  ![Valier pipes: cost per tick, flat out, against GregTech, EnderIO and AE2](docs/pipe-benchmark-per-tick.svg)

  Costs are ms a tick and vary by about 0.1 ms between runs. The chests (items) and EnderIO tanks (fluids) are in
  every column alike. Gotchas found while building it: chests side by side join into double chests (the rigs are 5
  apart); EnderIO conduits extract only with a redstone signal unless set to always; timing the whole server tick is
  too noisy (other dimensions), and the first case after the warm-up can drift.
- **`valiertweaks selftest cost`** (`CostSelfTest`, 2.3.3):
  - Timing a piece of work costs under 200 ns (a million timings).
  - A known load: 2 ms timed as tree felling on each of 50 ticks shows as 50 x 2 ms spread over the ticks of the last
    10 seconds and of the last minute (within 20%), and the worst tick is at least 2 ms.
  - Real work lands on the right part: 4 pipe rigs moving cobblestone show as pipe time, and the 8 pipes and a barrel
    are counted.
  - `/valier cost`, run by its alias: a header, a line for every part (the costliest first) and the total against the
    server's tick and TPS.
  - **Results (pre7, 22 Nov):** cost 11 passed, 0 failed (a timing costs 45 ns; 50 x 2 ms show as 0.501 ms a tick over
    200 ticks). With the wrapped handlers: grid 20, lootspawner 153, satchels 67, pipes 43, xpcrafter 70, mod 8, all
    passed (pre6 and pre7).
  - **Test order:** an empty server stops ticking blocks in a world 60 seconds (1,200 ticks) after the last player
    left. Steps that need blocks to tick (`grid`: GregTech hulls take no EU; `lootspawner`: the spawner left running)
    fail if they start later than that, so run them first in a `test_boot.py` batch.
- **`valiertweaks selftest wand`** (`EndlessWandSelfTest`, 2.3.5):
  - The wand is a Thaumcraft wand, not a staff or sceptre, named, owned, and full: exactly its capacity, never more.
  - Drained in its owner's inventory, it's full again. In another player's inventory it stays empty, and so does a
    plain wand in the owner's inventory.
  - In a chest its owner has open (standing in for the Arcane Worktable's wand slot), it fills too.
  - With `endlessWands` off nothing fills and the console's `/valier wand` refuses.
  - A player's `/valier wand` is refused and makes no wand. The console's, for a player who is offline, keeps the wand
    for them; their login hands it over, full, once.
  - **24 Nov 2026, as 2.3.5-pre1:** wand 10 passed, 0 failed (the pack's pick: an Ichorcloth rod with Orichalcum caps,
    1,000 vis of each); oplock 10 and mod 8 passed again.
- **2.3.3 additions,** in `valiertweaks selftest satchels` (`SatchelStockSelfTest`):
  - **Containers:**
    - The selected cobblestone (190 of 200, keeping 10) goes past a full chest half into the double chest's other half.
    - Put everything in: 100 dirt goes in.
    - Take out: the cobblestone comes back, and stone and dirt it doesn't hold stay. With new items on, a stone slot
      fills to 1,024 and the rest stays, clicked twice, though the slot voids pickups.
    - Off, or not sneaking: the click isn't taken.
    - A furnace's top: 64 into its input slot, none into its fuel slot.
    - A barrel: 3,000 in with one click and out with one.
    - An empty barrel right-clicked with a Satchel doesn't take it. A Satchel isn't put into a Satchel.
  - **Refill:** 64 out into the inventory; 20 there tops up by 44; leaves the keep amount; waits while a menu is open.
  - **Restock:** the last cobblestone placed brings 64 the next tick; a stack moved away isn't replaced; off, nothing.
  - **Send home:**
    - 100 picked up: the slot fills to its keep (16) and 94 go into the channel.
    - A full, voiding slot empties into the channel first; none destroyed.
    - Another team's link sends nothing.
    - The button goes to off after the last channel.
  - **Barrel ore dictionary:** acacia logs stay out of an oak log barrel with it off and go in as oak with it on; AE2
    is still offered only oak; it is saved.
  - **Saving:** the new settings are saved with the Satchel.
  - **Real GTNH client (`DevClient`):** after the 2.3.2 checks, it sneak-right-clicks a chest over the player's head
    with the Satchel (its torch slot selected). Pass: the 500 torches are in the server's chest and none placed under it.
  - **22 Nov 2026, as 2.3.3-pre3** (the steps 2.3.3 touches): mod 8, barrels 48, pipes 43, barrelperf 0.259 ms a tick
    for 1,024 linked barrels. Satchels: 66 passed, 1 failed. The failure was the test's own arithmetic: the refill
    before it had already taken 44 more. **As pre4,** with that fixed: satchels 67 passed, 0 failed (the Railcraft
    tank formed in 2 ticks).
  - **Real GTNH client, as pre5** (pre4 with only the dev client's sneak changed): "sneak + right-click on a chest with
    the Satchel: PASS (torches 500 -> 0 in the Satchel, 500 in the chest, a block placed under it: false)". The 2.3.2
    shift-click and select checks passed again. A first try on pre4 didn't sneak at all: a sneak key pressed from code
    doesn't hold while the window isn't focused. The dev client now gives the player a movement input that sneaks.
- **2.3.2 additions,** in `valiertweaks selftest satchels`: shift-clicking 20 iron ingots in the inventory puts them in
  the Satchel's iron slot, and apples with no slot free stay; a Flask in hand on a tank (a docked Flask), answered
  before the block's own use: a click takes its 3,000 mB (selecting the Flask's tank that took it, its selected one
  being empty), a click on the emptied tank puts it back, a sneak-click puts 1,000 more in where there is fluid; an air
  click aimed at a tank not pouring fluid on top of it; a Flask full of lava taking no water; a voiding Flask tank
  1,000 mB short of full taking just 1,000 and destroying none; picking up a water source selecting the tank it went
  into. Then a real Railcraft iron tank built from Railcraft's own pattern (5×4×5 with its border), waited for until it
  forms: its wall isn't a fluid handler but the Flask finds the tank through it, a click takes its 8,000 mB, a second
  click puts it back.
  - **22 Nov 2026, as 2.3.2-pre1:** all 14 steps on the test server; everything passed but the new Railcraft tank,
    which Railcraft's `placeIronTank` never let form (it leaves the master and top positions empty). The pipe, barrel
    and Grid costs: 0.243, 0.246 and 0.038 ms a tick. The Railcraft boiler took 179 ticks to form (Railcraft tests a
    new structure when a block's clock reaches 256), so its summary came in after the next step had started; none of
    its checks failed.
  - **As 2.3.2-pre4** (the tank built from the pattern, the voiding check added): `mod` 8 and `satchels` 45, none
    failed; the tank formed and both clicks on its wall worked.
