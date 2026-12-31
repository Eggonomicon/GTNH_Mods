---
item_ids:
  - valiertweaks:arcane_machine_6:2
navigation:
  title: "Recipe Sieve"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_6:2
  position: 83
---

# Arcane Recipe Sieve

<ItemImage id="valiertweaks:arcane_machine_6:2"/> <ItemLink id="valiertweaks:arcane_machine_6:2"/>

Lets through only what a GregTech machine's recipes use, or everything else.

Sort a mixed stream by what a machine can use, without listing a single item. New ores are sorted right from the first one.

## Its button

| Setting | What it does |
| --- | --- |
| **Allow** | Lets through what one of the machine's recipes uses. |
| **Deny** | Lets through everything else. |
| **Allow+ NBT** | As Allow, for named, enchanted and other special items too. |
| **Deny+ NBT** | As Deny, for those too. |

## Your first run

Hold a GregTech Macerator on the cursor and left-click the sample; you keep it. Leave the mode at Allow and send cobblestone in.

The cobblestone comes out in the output slots, for a pipe or an output tag. A saddle doesn't go in. Set Deny and it is the other way round.

## When it stops

Without a sample nothing passes. Named or enchanted items only pass in the + NBT modes. It knows an item is used by some recipe, not whether the rest of that recipe is there.

## Goes with

- [Arcane Stock Regulator](arcane_stock_regulator.md)
- [Item routing](routing.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_6:2" />
