---
item_ids:
  - valiertweaks:arcane_machine:10
navigation:
  title: "Arc Furnace"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine:10
  position: 11
---

# Arcane Arc Furnace

<ItemImage id="valiertweaks:arcane_machine:10"/> <ItemLink id="valiertweaks:arcane_machine:10"/>

Melts old machines, pipes and tools back to metal, and makes annealed copper with oxygen.

The **Arcane Arc Furnace** melts hulls, pipes and tools back to metal, and with a little oxygen it makes **annealed copper** in seconds.

## What to make in it

| Put in | Circuit | You get | Core | One every |
| --- | --- | --- | --- | --- |
| Copper Dust, 63 mB Oxygen | 11 | Annealed Copper Ingot | LV | 1.3 s |
| Sand | 1 | 2 Glass | MV | 0.5 s |
| Steel Plate | 1 | Steel Ingot | LV | 1.4 s |
| Bucket | 1 | 3 Iron Ingot | LV | 4.2 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. For the oxygen recipes, bring **oxygen** by pipe. An electrolyzer on water makes it. Check the exact fluid on each recipe. Some take plasma instead.
2. Read the selector in NEI. For example, **1** melts them as they are. **11** burns oxygen with it and turns copper into **annealed copper**, which later cables and circuits want.
3. Throw in old machines, pipes and armour. Name a scrap barrel in **Items from** and put everything you don't need there.
4. Out come ingots, ash and slag. Give all of them a place.

## Your first run

1. Set the circuit number in its menu to **11**.
2. Put in 1 **Copper Dust**.
3. Pipe in 63 mB **Oxygen**, or name its barrel in **Fluid from**.

After 2.5 s you have 1 Annealed Copper Ingot. It does 2 at once in that time.

## Try a plasma recipe

Stay with this furnace. Look for an Arc Furnace recipe in NEI that lists nitrogen plasma or argon plasma. Check its core voltage, feed and circuit. Use 11 only when shown. Drain the old fluid, supply the listed plasma and leave output space for the returned gas. Run a single order before connecting your scrap barrel.

## When it stops

- **Voltage too high**: glass from sand asks for an MV core.
- **Output full**: the ash and the slag need a place too.

## Goes with

- [Arcane Electrolyzer](arcane_electrolyzer.md)
- [Arcane Recycler](arcane_recycler.md)
- [Arcane Wiremill](arcane_wiremill.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine:10" />
