---
item_ids:
  - valiertweaks:arcane_machine:0
navigation:
  title: "Bending Machine"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine:0
  position: 1
---

# Arcane Bending Machine

<ItemImage id="valiertweaks:arcane_machine:0"/> <ItemLink id="valiertweaks:arcane_machine:0"/>

Bends ingots into plates, foil, cells and dense plates. The circuit number says which.

The **Arcane Bending Machine** makes one plate from one ingot, two sheets at a time. The circuit number decides the shape: plates, double plates, foils and more.

## What to make in it

| Put in | Circuit | You get | Core | One every |
| --- | --- | --- | --- | --- |
| Iron Ingot | 1 | Iron Plate | LV | 1.1 s |
| 2 Steel Ingot | 2 | Double Steel Plate | MV | 1.5 s |
| 9 Steel Ingot | 9 | Dense Steel Plate | MV | 6.7 s |
| Tin Plate | 1 | 4 Tin Foil | LV | 2.4 s |
| Tin Ingot | 10 | 4 Tin Foil | LV | 4.7 s |
| 2 Tin Plate | 12 | Empty Cell | LV | 4 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Click the **circuit button** and set **1** for plates. NEI shows the number for everything else, foil and dense plates for example.
2. Put ingots in by hand, hopper or pipe, or name your ingot barrel in **Items from**.
3. Name a plate barrel in **Items to**. Now plates make themselves.
4. Stuck? With no number set, or the wrong one, the same ingots make nothing or something else.

## Your first run

1. Set the circuit number in its menu to **1**.
2. Put in 1 **Iron Ingot**.

After 2.2 s you have 1 Iron Plate. It does 2 at once in that time.

## When it stops

- **Nothing to do** with ingots inside: the circuit number is missing or belongs to another product.

## Goes with

- [Arcane Wiremill](arcane_wiremill.md)
- [Arcane Extruder](arcane_extruder.md)
- [Arcane Assembler](arcane_assembler.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine:0" />
