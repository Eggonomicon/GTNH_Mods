---
item_ids:
  - valiertweaks:arcane_machine_4:13
navigation:
  title: "Battery Buffer"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_4:13
  position: 62
---

# Arcane Battery Buffer

<ItemImage id="valiertweaks:arcane_machine_4:13"/> <ItemLink id="valiertweaks:arcane_machine_4:13"/>

Stores EU, more with cells: Auto, Store or Supply.

Generators are steady, machines are not. A buffer between them carries a heavy job that the generators alone could not.

| | |
| --- | --- |
| **Moves** | 16 A in, 16 A out of the front |
| **Holds by itself** | 1 million EU with an LV core, 4.2 million at MV, 16.8 million at HV, four times that for each core above |
| **Cells** | Up to nine, of its core's tier or lower |
| **Comparator** | How full it is |

## Its button

| Setting | What it does |
| --- | --- |
| **Auto** | Charges its cells when it is over three quarters full, and draws on them when it runs low. |
| **Store** | Nothing leaves the front. |
| **Supply** | Nothing comes in from the grid. |

## Your first run

Insert a rechargeable cell at or below the core tier. Feed a non-front face, use Store to charge and watch the comparator.

Switch to Supply with a load at the front. Stored energy now falls. Auto handles charging and discharge as the reserve changes.

## When it stops

Store disables the front and Supply disables grid input. Check the mode before replacing a cable.

## Goes with

- [Arcane Transformer](arcane_transformer.md)
- [Arcane Charger](arcane_charger.md)
- [Power and clean air](power.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_4:13" />
