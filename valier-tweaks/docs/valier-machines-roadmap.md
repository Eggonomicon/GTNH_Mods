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

## 2. One multiblock and one single block an era (proposal of 29 Dec 2026, not yet approved)

Every one of these has a drawing in the art folder. Order: what an era needs most comes first.

| Era | Multiblock (takes the place of) | Single block |
|---|---|---|
| Steam, left over | Arcane Water Pump (steam water pump) | |
| LV | Infernal Furnace (Electric Blast Furnace) | Arcane Assembler |
| MV | Alchemical Bath (chemical bath, ore washing plant); Arcane Pyrolyser (Pyrolyse Oven) | Arcane Lathe and Cutter |
| HV | Alchemical Distillation Tower; Frost Spire (Vacuum Freezer) | Arcane Extruder |
| EV | Alchemical Reactor (Large Chemical Reactor); Implosion Chamber | Arcane Electrolyzer |
| IV | Arcane Assembly Line; Essentia Cracking Unit | Arcane Autoclave |
| LuV | Astral Fusion Reactor | Rune Engraver (laser engraver) |

Also drawn, for later: a brewery and a bacterial vat, two greenhouses, a sifter, a circuit works, a portal and three endgame platforms.

New for these, beside what the steam machines have: EU in (energy hatches or cables on any block), voltage tiers and coil heat. To
decide with the user: whether magic only overclocks them, as now, or can also power them by itself, as the drawings show.
