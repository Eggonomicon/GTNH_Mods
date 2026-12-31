---
item_ids:
  - valiertweaks:arcane_machine:13
navigation:
  title: "Circuit Assembler"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine:13
  position: 14
---

# Arcane Circuit Assembler

<ItemImage id="valiertweaks:arcane_machine:13"/> <ItemLink id="valiertweaks:arcane_machine:13"/>

Boards, chips and solder into circuits. The better ones want a cleanroom.

The **Arcane Circuit Assembler** needs molten solder. Soldering alloy goes further than tin, and tin goes further than lead.

## What to make in it

| Put in | You get | Core | One every |
| --- | --- | --- | --- |
| Circuit Board, 2 Resistor, 2 1x Red Alloy Wire, 2 Vacuum Tube, 72 mB Molten Soldering Alloy | Electronic Circuit | LV | 4 s |
| Circuit Board, Logic IC, 2 Resistor, 2 Diode, 2 Fine Copper Wire, 2 Tin Bolt, 72 mB Molten Soldering Alloy | Integrated Logic Circuit | LV | 4 s |
| Good Circuit Board, 2 Electronic Circuit, 2 Diode, 2 1x Copper Wire, 72 mB Molten Soldering Alloy | Good Electronic Circuit | LV | 6 s |
| Better Circuit Board, Central Processing Unit, 2 Resistor, 2 Capacitor, 2 Transistor, 2 Fine Copper Wire, 72 mB Molten Soldering Alloy | 2 Microprocessor | MV | 2.7 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Give it **soldering alloy** in **Fluid from**. NEI shows how much less of it a circuit needs than of tin or lead.
2. Bring the board, the chips and the small parts by tag. There are six of them at most, and all fit.
3. Better circuits need a **cleanroom**. The menu tells you.

## Keep it fed

Soldering alloy is nine tin and one antimony, mixed and melted: [Mixer](arcane_blender.md), then [Extractor](arcane_extractor.md) on fluid extraction. A circuit takes 72 mB. For stocks by number, put a [Stock Regulator](arcane_stock_regulator.md) behind it.

## Your first run

1. Put in 1 **Circuit Board**, 2 **Resistor**, 2 **1x Red Alloy Wire** and 2 **Vacuum Tube**.
2. Pipe in 72 mB **Molten Soldering Alloy**, or name its barrel in **Fluid from**.

After 8 s you have 1 Electronic Circuit. It does 2 at once in that time.

## When it stops

- **Needs a cleanroom**: the finer chips do. Build an [Arcane Cleanroom](arcane_cleanroom.md) near it: it needs no walls. GregTech's own works too.
- **Nothing to do** with all parts inside: it has tin where the recipe wants soldering alloy, or too little of it.

## Goes with

- [Arcane Laser Engraver](arcane_laser_engraver.md)
- [Arcane Cutting Machine](arcane_cutter.md)
- [Arcane Chemical Reactor](arcane_chemical_reactor.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine:13" />
