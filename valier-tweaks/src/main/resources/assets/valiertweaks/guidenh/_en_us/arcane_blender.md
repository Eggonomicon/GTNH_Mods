---
item_ids:
  - valiertweaks:arcane_machine_2:7
navigation:
  title: "Mixer"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_2:7
  position: 24
---

# Arcane Mixer

<ItemImage id="valiertweaks:arcane_machine_2:7"/> <ItemLink id="valiertweaks:arcane_machine_2:7"/>

Stirs dusts and fluids into alloys, solder and concrete. The circuit tells twins apart.

The **Arcane Mixer** in one block stirs dusts and fluids together. When two recipes use the same things, the circuit number tells them apart.

## What to make in it

| Put in | Circuit | You get | Core | One every |
| --- | --- | --- | --- | --- |
| 3 Copper Dust, Tin Dust | 1 | 4 Bronze Dust | LV | 0.8 s |
| Copper Dust, 4 Redstone | 2 | Red Alloy Dust | LV | 2 s |
| 2 Iron Dust, Nickel Dust | 1 | 3 Invar Dust | LV | 6 s |
| Gold Dust, Silver Dust | 1 | 2 Electrum Dust | LV | 4 s |
| 9 Tin Dust, Antimony Dust | 1 | 10 Soldering Alloy Dust | LV | 2 s |
| 6 Iron Dust, Nickel Dust, Manganese Dust, Chrome Dust | 2 | 9 Stainless Steel Dust | MV | 18 s |
| Iron Dust, Aluminium Dust, Chrome Dust | 1 | 3 Kanthal Dust | MV | 6 s |

The times are at x1 with the core named, which is the lowest that does it. NEI has the rest.

## How to use it

1. Bring dusts by tag and fluid by pipe, or choose **Fluids in cells** and bring those.
2. Name each dust's barrel in **Items from**. It takes only what one recipe needs.
3. Making the wrong thing? Set the number that NEI shows on the **circuit button**.

## Its button

| Setting | What it does |
| --- | --- |
| **Fluids by pipe** | Fluids go in and out by pipe, tag or barrel. The one to begin with. |
| **Fluids in cells** | For recipes with three fluids or more: the extra ones come in cells. Put empty cells in as NEI shows. |

## Your first run

1. Leave the button at **Fluids by pipe**.
2. Set the circuit number in its menu to **1**.
3. Put in 3 **Copper Dust** and 1 **Tin Dust**.

After 1.6 s you have 4 Bronze Dust. It does 2 at once in that time.

## When it stops

- **It makes another alloy**: the circuit number tells mixtures of the same dusts apart.
- **Voltage too high**: stainless steel and kanthal ask for MV.

## Goes with

- [Arcane Alloy Smelter](arcane_alloy_smelter.md)
- [Arcane Extractor](arcane_extractor.md)
- [Arcane Electrolyzer](arcane_electrolyzer.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_2:7" />
