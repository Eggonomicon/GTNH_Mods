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

**Single blocks**, drawn 29 Dec (`2026-12-29_single_blocks_1..3.webp`, 18 of them; names read from the pictures): Bending Machine,
Extruder, Lathe, Wiremill, Cutting Machine, Forming Press; Thermal Centrifuge, Polarizer, Electromagnetic Separator, Chemical Reactor,
Plasma or Laser Cutter, Recycler; Assembler, Circuit Assembler, Laser Engraver, Canner or Bottler, Packager, Autoclave. All are one block, so
one shared base (recipe map, tags, filter, EU or magic, tiers by upgrade) and a model each covers them. They could all come in one or
two versions instead of one an era.

Quests come with every machine, in the way of the Valier Machines line: controller or block required, the parts as an optional
shopping list, a reason to want it, a choice of rewards.

Machines that differ only in their recipe map (the metalworking row) share a shape and the code, as the steam machines do.

New for these, beside what the steam machines have: EU in through any block, voltage tiers, coil heat. The sheets call them
essentia-powered. Planned: they run on EU or on magical charge by themselves, and on both overclock as now.
