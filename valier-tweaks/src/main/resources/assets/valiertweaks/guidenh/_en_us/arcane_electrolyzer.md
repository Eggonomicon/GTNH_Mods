---
item_ids:
  - valiertweaks:arcane_machine_2:11
navigation:
  title: "Electrolyzer"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_2:11
  position: 28
---

# Arcane Electrolyzer

<ItemImage id="valiertweaks:arcane_machine_2:11"/> <ItemLink id="valiertweaks:arcane_machine_2:11"/>

Water to hydrogen and oxygen, salt to chlorine, bauxite to aluminium.

Set to **Fluids by pipe**, the gases come straight out by pipe or tag, and you don't need a stack of empty cells. A few recipes give three gases or more. Those want the **Fluids in cells** setting.

## What to make in it

| Put in | Circuit | You get | Core | One every |
| --- | --- | --- | --- | --- |
| 1,000 mB Water | 1 | 1,000 mB Oxygen, 2,000 mB Hydrogen | LV | 40 s |
| 2 Salt |  | Sodium Dust, 1,000 mB Chlorine | LV | 6.4 s |
| 2 Rock Salt |  | Potassium Dust, 1,000 mB Chlorine | LV | 1.4 s |
| 16 Clay Dust |  | 2 Sodium Dust, Lithium Dust, 5 Alumina Dust, 6 Silicon Dioxide Dust, 2,000 mB Water | MV | 3.2 s |
| 39 Bauxite Dust |  | 2 Rutile Dust, 16 Aluminium Dust, 11,000 mB Oxygen, 10,000 mB Hydrogen | MV | 9.4 s |
| 6 Ruby Dust |  | Chrome Dust, 5 Alumina Dust | MV | 1.9 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Water with number **1** gives hydrogen and oxygen. Name a fluid barrel for each in **Fluid to**.
2. Clay dust, bauxite and salts give metals you can't smelt.
3. Set **Fluids by pipe** for one or two gases and **Fluids in cells** for three or more.
4. It is hungry. Give it a cable of its own.

## Its button

| Setting | What it does |
| --- | --- |
| **Fluids by pipe** | Fluids go in and out by pipe, tag or barrel. The one to begin with. |
| **Fluids in cells** | For recipes with three fluids or more: the extra ones come in cells. Put empty cells in as NEI shows. |

## Your first run

1. Leave the button at **Fluids by pipe**.
2. Set the circuit number in its menu to **1**.
3. Pipe in 1,000 mB **Water**, or name its barrel in **Fluid from**.

After 80 s you have 1,000 mB Oxygen and 2,000 mB Hydrogen. It does 2 at once in that time.

## When it stops

- **Needs the cell setting**: the recipe gives more fluids than there are tanks.
- **Voltage too high**: bauxite, ruby and clay ask for an MV core.
- **Output full**: hydrogen or oxygen has nowhere to go. One full tank stops both.

## Goes with

- [Arcane Chemical Reactor](arcane_chemical_reactor.md)
- [Arcane Skywell](arcane_skywell.md)
- [Arcane Centrifuge](arcane_centrifuge.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_2:11" />
