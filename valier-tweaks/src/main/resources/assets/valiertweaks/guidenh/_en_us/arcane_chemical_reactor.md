---
item_ids:
  - valiertweaks:arcane_machine:9
navigation:
  title: "Chemical Reactor"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine:9
  position: 10
---

# Arcane Chemical Reactor

<ItemImage id="valiertweaks:arcane_machine:9"/> <ItemLink id="valiertweaks:arcane_machine:9"/>

Plastics, acids, rubber and circuit boards. One fluid by pipe, a second one in cells.

The **Arcane Chemical Reactor** makes plastics, acids and everything else that is on fire. One fluid comes by pipe. If a recipe wants a second one, bring it in **cells**, and the empty cells come back out.

## What to make in it

| Put in | Circuit | You get | Core | One every |
| --- | --- | --- | --- | --- |
| Oxygen Cell, 144 mB Ethylene | 1 | Empty Cell, 216 mB Molten Polyethylene | LV | 3.2 s |
| Compressed Air Cell, 144 mB Ethylene | 1 | Empty Cell, 144 mB Molten Polyethylene | LV | 3.2 s |
| Raw Rubber Dust, Tiny Pile of Sulfur Dust |  | 144 mB Molten Rubber | LV | 2 s |
| Chlorine Cell, 1,000 mB Hydrogen | 1 | Empty Cell, 1,000 mB Hydrochloric Acid | LV | 1.2 s |
| Sulfur Dust, 2,000 mB Oxygen | 3 | 1,000 mB Sulfur Dioxide | LV | 1.2 s |
| Polytetrafluoroethylene Sheet, 4 Copper Foil, 500 mB Sulfuric Acid |  | 4 Plastic Circuit Board | LV | 10 s |
| Nitrogen Cell, 3,000 mB Hydrogen | 11 | Ammonia Cell | HV | 4.3 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Look the recipe up in NEI and set its number on the **circuit button**.
2. Bring the first fluid by pipe or from **Fluid from**, the second in cells.
3. Use one reactor for each product. A reactor that makes one thing never gets stuck.
4. Stuck? Look for a byproduct with no barrel to go to.

## Your first run

1. Set the circuit number in its menu to **1**.
2. Put in 1 **Oxygen Cell**.
3. Pipe in 144 mB **Ethylene**, or name its barrel in **Fluid from**.

After 6.4 s you have 1 Empty Cell and 216 mB Molten Polyethylene. It does 2 at once in that time.

## When it stops

- **Output full**: most often the empty cells, or a byproduct with no barrel.
- **Nothing to do**: the fluid that belongs in cells came by pipe. NEI shows which is which.

## Goes with

- [Arcane Electrolyzer](arcane_electrolyzer.md)
- [Arcane Distillery](arcane_distillery.md)
- [Oil, wood gas and plastics](oil.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine:9" />
