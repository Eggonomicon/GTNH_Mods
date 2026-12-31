---
item_ids:
  - valiertweaks:arcane_machine_2:13
navigation:
  title: "Fluid Heater"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_2:13
  position: 30
---

# Arcane Fluid Heater

<ItemImage id="valiertweaks:arcane_machine_2:13"/> <ItemLink id="valiertweaks:arcane_machine_2:13"/>

Heats a fluid: circuit 1 makes steam of water, 20 hot spring water. Frying oil too.

The **Arcane Fluid Heater** warms fluids for the recipes that ask for them. Set the circuit number when a fluid can become two different things.

## What to make in it

| Put in | Circuit | You get | Core | One every |
| --- | --- | --- | --- | --- |
| 6 mB Water | 1 | 960 mB Steam | LV | 0.6 s |
| 1,000 mB Water | 20 | 1,000 mB Hotspring Water | LV | 0.6 s |
| 16 mB Seed Oil |  | 16 mB Hot Frying Oil | LV | 0.3 s |
| Sodium Dust |  | 1,000 mB Liquid Sodium | MV | 4 s |
| 1,000 mB Acetone |  | 1,000 mB Ethenone | HV | 1.6 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Number **1** turns water into steam, **20** into hot spring water. NEI shows the rest, frying oil among them.
2. Put it right beside the machine that wants the fluid and join them with one pipe.

## Not for a steam engine

Steam from here costs EU. For power use a [boiler](arcane_boiler.md).

## Your first run

1. Set the circuit number in its menu to **1**.
2. Pipe in 6 mB **Water**, or name its barrel in **Fluid from**.

After 1.2 s you have 960 mB Steam. It does 2 at once in that time.

## When it stops

- **Nothing to do** with water inside: set 1 for steam or 20 for hot spring water.

## Goes with

- [Arcane Distillery](arcane_distillery.md)
- [Arcane Chemical Reactor](arcane_chemical_reactor.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_2:13" />
