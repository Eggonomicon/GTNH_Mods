---
item_ids:
  - valiertweaks:arcane_machine:14
navigation:
  title: "Laser Engraver"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine:14
  position: 15
---

# Arcane Laser Engraver

<ItemImage id="valiertweaks:arcane_machine:14"/> <ItemLink id="valiertweaks:arcane_machine:14"/>

Burns chips into wafers through a gem lens. The lens decides which chip, and stays.

The **Arcane Laser Engraver** takes a **lens** that is not used up. The better chips need a **cleanroom**, and the machine works in GregTech's just as GregTech's own do.

## What to make in it

| Put in | Stays in it | You get | Core | One every |
| --- | --- | --- | --- | --- |
| Wafer | Emerald Lens | 2 ULPIC Wafer | LV | 12 s |
| Wafer | Topaz Lens | Simple SoC Wafer | MV | 4 s |
| Wafer | Ruby Lens | Logic IC (Wafer) | MV | 24 s |
| Wafer | Green Sapphire Lens | Random Access Memory Chip (Wafer) | MV | 24 s |
| Wafer | Diamond Lens | Central Processing Unit (Wafer) | MV | 24 s |
| 3 Flawed Ruby | Red Garnet Lens | Ruby | MV | 12 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Put the **lens** in. NEI shows its colour, and any lens of that colour works.
2. Feed wafers. Name the wafer barrel in **Items from**.
3. **Needs a cleanroom**? Build an **Arcane Cleanroom** near it, or put it in GregTech's own.

## The lens decides

The [Lathe](arcane_lathe.md) turns gem plates into lenses. The lens stays in the machine: give every chip an engraver of its own, or change the lens by hand. Cut the finished wafer in the [Cutting Machine](arcane_cutter.md).

## Your first run

1. Put in 1 **Emerald Lens**. It stays there and is never used up.
2. Put in 1 **Wafer**.

After 24 s you have 2 ULPIC Wafer. It does 2 at once in that time.

## When it stops

- **Needs a cleanroom**: the finer chips do. Build an [Arcane Cleanroom](arcane_cleanroom.md) near it: it needs no walls. GregTech's own works too.
- **Voltage too high**: most chips ask for an MV core.

## Goes with

- [Arcane Cutting Machine](arcane_cutter.md)
- [Arcane Lathe](arcane_lathe.md)
- [Arcane Circuit Assembler](arcane_circuit_assembler.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine:14" />
