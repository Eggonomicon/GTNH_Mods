---
item_ids:
  - valiertweaks:arcane_machine_4:14
navigation:
  title: "Pollution Detector"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_4:14
  position: 63
---

# Arcane Pollution Detector

<ItemImage id="valiertweaks:arcane_machine_4:14"/> <ItemLink id="valiertweaks:arcane_machine_4:14"/>

Reads pollution. A comparator shows how much.

Read the air in one chunk before deciding where to put a Scrubber. A comparator can turn a high reading into a redstone signal.

## Its button

| Setting | What it does |
| --- | --- |
| **15k** | A comparator step for each 1,000 |
| **150k** | A step for each 10,000 |
| **1.5M** | A step for each 100,000 |
| **15M** | A step for each 1,000,000 |

## Your first run

Set a Detector beside a working workshop in the same chunk. Attach a comparator and select 15k. At normal speed it samples once a second without EU.

Compare the panel and signal. A signal of 15 may mean the scale is full. Switch to 150k, 1.5M or 15M. A charged boost samples faster.

## When it stops

A zero reading is fine. This pack has pollution switched off, so zero is all you will see. Nothing else needs this lesson.

At 420,000 pollution the four ranges read 15, 15, 5 and 1.

## Goes with

- [Arcane Pollution Scrubber](arcane_pollution_scrubber.md)
- [Power and clean air](power.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_4:14" />
