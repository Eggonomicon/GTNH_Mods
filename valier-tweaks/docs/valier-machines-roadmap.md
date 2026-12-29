# Valier machines: what comes after the Arcane Boiler

The user's criteria (29 Dec 2026), for every machine: fast on the server; better than what it replaces; fed by pipes or by
barrel tags in and out, with a filter; overclocking on magic, plainly visible; recipes on par; looks from the concept sheets in
`C:\Minecraft\ValierMagic\Art\MultiBlock`.

Shared by all of them, made for the boiler: `machine/MachineMesh` (models), `BlockMachinePart` and `TileMachineIO` (blocks that lead
to their controller), `MagicFuels`, `storage/ChannelAccess` and `pipe/PipeTags` (tags), `MachineMenu`.

## 1. The steam multiblocks (2.19.0: eight of nine; the Water Pump is left)

They use GregTech's own recipe maps, so every recipe works as it is. Order, by how much they are used:

| Valier machine | Takes the place of (GregTech's class) |
|---|---|
| Runic Squasher | steam compressor (MTESteamCompressor) |
| Arcane Macerator | steam macerator (MTESteamMacerator) |
| Alchemical Washer | steam ore washer (MTESteamWasher) |
| Arcane Separator | steam centrifuge (MTESteamCentrifuge) |
| Arcane Mixer | steam mixer (MTESteamMixer) |
| Runic Forge Hammer | steam forge hammer (MTESteamForgeHammer) |
| Alloy Fuser | steam alloy smelter (MTESteamAlloySmelter) |
| Arcane Furnace | steam furnace (MTESteamFurnaceMulti) |
| Arcane Water Pump | steam water pump (MTESteamWaterPump) |

Built on `machine/TileMachine` (any controller: tags, magic, overclock, saving), `machine/LongShape` (the shared 3 x 3 x 3-7 shape),
`machine/SteamKind` (one line a machine; the order is the block's metadata, so only add at the end) and `machine/SteamRecipes` (GregTech's
recipe maps). A machine that runs a recipe map is a line in SteamKind, a model in `client/RenderSteamMachine` and a recipe.
`selftest steammachines` measures GregTech's own beside ours: set numbers from that, not from its code.

## 2. By era (proposal of 29 Dec 2026, not yet approved)

Drawn by the user: the sheets in the art folder, with "Arcane GTNH Multiblock Machine Library (Part 2)" (30 named machines) and four endgame
platforms added 29 Dec; more are coming. One multiblock and one single block machine an era first, then the rest of the era. Eras are
to be checked against the pack's quests and recipes before each one is built.

| Era | First | Then |
|---|---|---|
| Steam, left over | Arcane Water Pump | |
| LV | Infernal Furnace (Electric Blast Furnace) + Arcane Assembler, single block | Bending Machine, Forming Press, Material Press, Precision Lathe, Cutting Factory, Wire Factory |
| MV | Pyrolysis Oven + Arcane Extruder, single block | Chemical Bath, Fluid Extractor, Arcane Sifter, Fermentation Vat |
| HV | Alchemical Distillation Tower + Arcane Electrolyzer, single block | Cryogenic Freezer, Implosion Compressor, Autoclave, Essentia Cracking Unit, Industrial Greenhouse, Alveary / Apiary |
| EV | Large Chemical Reactor | Ore Processing Plant, Large Heat Exchanger, Coolant Tower, Algae Farm, Bacterial Vat |
| IV | Arcane Assembly Line | Flotation Cell, IsaMill, Clarifier / Purification Unit |
| LuV and later | Astral Fusion Reactor | Circuit and Component Assembly Lines, Industrial 3D Copying Machine |
| Endgame | the four platforms: star forge bowl, portal ring, sky altar, crystal cube | |

**The single block catalogue** (`2026-12-29_single_block_catalog.webp`, 48 machines, the user's names). 37 machines are in 2.20.0: all of
the first drawing's 18 and every one that runs a GregTech recipe map. The drawing with the violet blade became the Arc Furnace.

| | Machines |
|---|---|
| In 2.20.0 | Furnace, Macerator, Compressor, Extractor (and fluid extractor), Cutter, Mixer, Alloy Smelter, Wiremill, Chemical Reactor, Chemical Bath, Distillery, Electrolyzer, Centrifuge, Fluid Heater, Fluid Cooler (fluid solidifier), Bending Machine, Forming Press, Extruder, Lathe, Sledgehammer, Assembler, Circuit Assembler, Laser Engraver, Packaging Unit, Unpackager, 3D Printer, Fermenter, Brewer, Recycler, Void Freezer, Void Compressor, Thermal Centrifuge, Electromagnetic Separator, Polarizer, Arc Furnace, Canner, Autoclave |
| Already there | Fluid Tank (Fluid Barrel), Essentia Tank (Essentia Barrel) |
| In 2.21.0, each with work of its own (`SoloWork`) | Apiary, Infuser, Essentia Transposer, Replicator, Analyzer, Arcane Charger, Maintenance Station, Worktable, Bacterial Vat, Algae Reactor, Rolling Machine, Plating Machine, Material Press, Temperature Regulator |

**Every multiblock from now on gets a guide page** (hold G): a `StructurePreview` for its shape, and a page from `tools/guide_pages.py` with the
layered structure, block counts for each length and what may go where. The user asked for it on 29 Dec.

**Art by Codex**: the prompt is `C:\Minecraft\GTNH_Server\tools\codex-art-prompt.md`; it writes to `C:\Minecraft\ValierMagic\Art\Codex\out`. Its single
blocks were rebuilt in our own mesh code for 2.21.0 (`client/SoloMesh`), so there is no loader for its `model.json`.
By 29 Dec 14:08 it had 251 entries in `catalog.json`: 15 single block machines (the ones for the next version), the 24 multiblocks, the
equipment and a set of casings and hatches. Seen only as its catalogue picture; each is to be checked in the game when its machine is built.

**24 more multiblocks**, named by the user on 29 Dec, in the order of their sheets (left to right, top row first). "Stands for" is a
first guess, to be checked against the pack before building:

| Sheet | Machine | Stands for |
|---|---|---|
| `utility_production` | Arcane Cleanroom | Cleanroom |
| | Runic Laser Engraver | Hyper-Intensity Laser Engraver (the single block's big version) |
| | Thaumic Ore Drilling Rig | Ore Drilling Plant |
| | Arcane Fluid Drilling Station | Fluid Drilling Rig |
| | Alchemical Dissection Apparatus | Dissection Apparatus |
| | Enchanted Brewery | Big Barrel Brewery |
| `specialized_processing` | Arcane Vacuum Sifter | Large Sifter |
| | Thaumic Solidification Chamber | Fluid Shaper (solidifier) |
| | Runic Polarizer | Magnetic Flux Exhibitor (the single block's big version) |
| | Arcane Molecular Assembler | Molecular Assembler; to be asked: AE2's or a replicator |
| | Magical Fluid Shaper | Fluid Shaper; to be asked: how it differs from the Solidification Chamber |
| | Astral Material Scanner | Scanner |
| `advanced_alchemy` | Alchemical Dissolution Tank | Dissolution Tank |
| | Thaumic Heat Exchanger | Large Heat Exchanger |
| | Arcane Neutralization Basin | Neutralization / pH purification |
| | Runic Cryogenic Condenser | Vacuum Freezer |
| | Enchanted Gas Collector | Gas Collector |
| | Prismatic Fractionator | Distillation Tower |
| `high_tier_arcane` | Stellar Neutron Activator | Neutron Activator |
| | Arcane Particle Cyclotron | COMET cyclotron |
| | Crystal Data Bank | Data Bank |
| | Celestial Beam Line | Beamline |
| | Magical Purification Array | Water Purification Plant |
| | Void Matter Condenser | Black hole or matter machine; to be asked |

Quests come with every machine, in the way of the Valier Machines line: controller or block required, the parts as an optional
shopping list, a reason to want it, a choice of rewards.

Machines that differ only in their recipe map (the metalworking row) share a shape and the code, as the steam machines do.

New for these, beside what the steam machines have: EU in through any block, voltage tiers, coil heat. The sheets call them
essentia-powered. Planned: they run on EU or on magical charge by themselves, and on both overclock as now.

## Arcane Equipment, volumes 01 to 03 (its own project, not machines)

The user's sheets of 29 Dec 2026 are in `C:\Minecraft\ValierMagic\Art\Equipment`. Nothing is built or decided yet.

- **Armour, five sets of four:** Mage Robes, Enchanted Leather, Arcane Metal, Thaumium, Resonant Arcane Suit.
- **Tool parts, 50:** ten each of tool heads, handles, bindings, blades and guards, and magic components.
- **Finished:** Arcane Sword, Runic Warhammer, Enchanted Pickaxe, Thaumic Battle Axe, Sylvan Bow, Essentia Staff, Runic Wand, Spellblade.

Volume 02 (same day, `2026-12-29_v2_*.webp`):

- **Armour, five more sets:** Battlemage Regalia, Alchemist Vestments, Warden Plate, Voidweaver Armor, Celestial Raiment.
- **Parts, 25:** five each of magical blades, ranged parts, staff and wand parts, armour components and advanced modifiers.
- **Finished:** Flamebrand Greatsword, Frostbite Spear, Void Reaper, Arcane Crossbow, Golem Gauntlet, Alchemist Scepter, Stormcaller Staff, Astral Shield.

Volume 03 (same day, `2026-12-29_v3_*.webp`):

- **Armour, five more sets:** Druidic Wildbark, Chronomancer Vestments, Blood Rune Knight, Stormwarden Mail, Eldritch Astral.
- **Parts, 25:** five each of elemental cores, weapon fittings, magical grips, armour infusions and rare catalysts.
- **Finished:** Verdant Glaive, Chrono Saber, Bloodrune Flail, Thunder Maul, Moonlit Daggers, Phoenix Longbow, Eldritch Grimoire, Primal Totem.

To be asked: parts added to the pack's own Tinkers' Construct, or a crafting system of our own; which mod it goes in (Valier Magic fits better than
Valier Tweaks); how the Thaumium set stands beside Thaumcraft's own.

## What GTNH has and we don't (Codex's gap report, 29 Dec 2026)

`C:\Minecraft\ValierMagic\Art\Codex\out\gap` (`index.html`, `comparison.csv`: 565 rows, 137 single block families and 227 multiblocks). Its
verdicts are first guesses from GregTech's registry; each is to be checked before building.

- **Single blocks with nothing of ours yet, worth a machine:** Sifter and Ore Washing Plant (we have only multiblocks or drawings), Rock Breaker,
  Mass Fabricator and Amplifabricator (go with the Replicator), Fluid Canner (check ours covers it), Dehydrator, Crop machines (Crops++), Pump,
  Miner, World Accelerator, Pollution Scrubber.
- **Generators, a set of its own:** combustion, gas, semifluid, steam, plasma, naquadah, solar, RTG; with transformers, battery buffers and
  chargers. The magic mod's Ember power is only near to them.
- **Multiblocks with a drawing** already: 24, the sheets above. **Proposed** with a name but no drawing: 14, the eras above.
- **Multiblocks with neither**, 133: mostly power (turbines, reactors, supercapacitor), space, beamline, nanochip and purification parts, and
  the late game ones (Forge of the Gods, Eye of Harmony). Coke Oven, Bricked Blast Furnace, Alloy Blast Smelter and Industrial Coke Oven belong
  to the early eras and should come with them.
