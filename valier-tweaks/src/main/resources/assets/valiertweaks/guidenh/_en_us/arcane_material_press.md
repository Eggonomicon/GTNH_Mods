---
item_ids:
  - valiertweaks:arcane_machine_3:7
navigation:
  title: "Material Press"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_3:7
  position: 40
---

# Arcane Material Press

<ItemImage id="valiertweaks:arcane_machine_3:7"/> <ItemLink id="valiertweaks:arcane_machine_3:7"/>

GregTech's extruder recipes with no shapes: set what to make.

The **Arcane Material Press** runs the extruder's recipes with **no shape at all**. Put the thing you want in its **Make** row. It takes only the metal for that, so it can share a barrel with everything else.

## How to use it

1. Put up to six products in the **Make** row.
2. Name an ingot barrel in **Items from**. It takes what the products need and nothing else.
3. It makes the first in the row that it can. Order them by what you miss most.

## Press or extruder?

Both run the same recipes. The [Extruder](arcane_extruder.md) needs a shape for each product and makes one thing until you change it. The press makes up to six, by name, from one barrel.

## Your first run

Place only one supported product in Make and feed its specified ingots.

The press forms that product. Add a second target only after the first lot clears.

## When it stops

- **Choose what to make**: the Make row is empty.
- **Voltage too high**: most metals ask for an MV core, as in the extruder.

If a different part appears, clear the other targets and retry.

## Goes with

- [Arcane Extruder](arcane_extruder.md)
- [Arcane Fluid Cooler](arcane_fluid_cooler.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_3:7" />
