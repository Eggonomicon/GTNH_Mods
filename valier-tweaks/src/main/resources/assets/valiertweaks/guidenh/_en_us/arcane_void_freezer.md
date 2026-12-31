---
item_ids:
  - valiertweaks:arcane_machine_3:3
navigation:
  title: "Void Freezer"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_3:3
  position: 36
---

# Arcane Void Freezer

<ItemImage id="valiertweaks:arcane_machine_3:3"/> <ItemLink id="valiertweaks:arcane_machine_3:3"/>

Cools hot ingots and gases: a vacuum freezer in one block.

The **Arcane Void Freezer** cools hot ingots and turns gases to liquid. Its recipe takes a real Vacuum Freezer controller, because the cold has to come from somewhere.

Most of its recipes want MV or more. Give it a Voltage Core.

## What to make in it

| Put in | You get | Core | One every |
| --- | --- | --- | --- |
| Hot Aluminium Ingot | Aluminium Ingot | MV | 1.6 s |
| Hot Kanthal Ingot | Kanthal Ingot | MV | 2.6 s |
| Hot Titanium Ingot | Titanium Ingot | HV | 2.9 s |
| Hot Tungstensteel Ingot | Tungstensteel Ingot | EV | 7.1 s |
| 2,000 mB Air | 1,000 mB Liquid Air | HV | 0.6 s |
| 1,000 mB Water | 1,000 mB Crushed Ice | MV | 1 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Hot ingots in from your blast furnace, cold ones out. Name both barrels.
2. Air to **liquid air** and oxygen to **liquid oxygen** happen here as well, at HV.
3. For a whole hall of blast furnaces, build the **Runic Cryogenic Condenser**.

## One block for a vacuum freezer

No frost proof casings, no hatches. For a whole blast furnace hall there is the large [Runic Cryogenic Condenser](runic_cryogenic_condenser.md).

## Your first run

1. Fit an **MV** [Voltage Core](voltage_cores.md): this one needs it.
2. Put in 1 **Hot Aluminium Ingot**.

After 3.1 s you have 1 Aluminium Ingot. It does 2 at once in that time.

## When it stops

- **Voltage too high**: the metal decides. Titanium wants HV, tungstensteel EV.

## Goes with

- [Infernal Furnace](infernal_furnace.md)
- [Arcane Fluid Cooler](arcane_fluid_cooler.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_3:3" />
