# Valier machines: what comes after the Arcane Boiler

The user's criteria (29 Dec 2026), for every machine: fast on the server; better than what it replaces; fed by pipes or by
barrel tags in and out, with a filter; overclocking on magic, plainly visible; recipes on par; looks from the concept sheets in
`C:\Minecraft\ValierMagic\Art\MultiBlock`.

Shared by all of them, made for the boiler: `machine/MachineMesh` (models), `BlockMachinePart` and `TileMachineIO` (blocks that lead
to their controller), `MagicFuels`, `storage/ChannelAccess` and `pipe/PipeTags` (tags), `MachineMenu`.

## 1. The steam multiblocks (next, all of them)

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

First step: a common "machine that runs a GregTech recipe map" (parallels, steam, tags, magic overclock), then each machine is a
shape, a model and numbers.

## 2. One multiblock and one single block an era

| Era | Multiblock | Single block |
|---|---|---|
| LV | Arcane Blast Furnace (Electric Blast Furnace) | Arcane Macerator, small |
| MV | Alchemical Vat (Large Chemical Bath / washer) | Arcane Electrolyzer |
| HV | Distillation Tower | Arcane Assembler |
| EV | Alchemical Reactor (Large Chemical Reactor) | Autoclave |
| IV | Assembly Line | Arcane Cutter |
| LuV | Astral Fusion Reactor | Arcane Extruder |

A proposal: the user picks or changes the pairs before each era.
