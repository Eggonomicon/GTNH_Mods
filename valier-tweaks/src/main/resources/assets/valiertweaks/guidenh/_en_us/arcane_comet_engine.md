---
item_ids:
  - valiertweaks:arcane_machine_6:5
navigation:
  title: "Comet Engine"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_6:5
  position: 86
---

# Arcane Comet Engine

<ItemImage id="valiertweaks:arcane_machine_6:5"/> <ItemLink id="valiertweaks:arcane_machine_6:5"/>

EU from liquid rocket fuels. EV core or better.

Rocket fuel holds a lot of power for its size. This engine gets all of it, where a Rocket Engine loses a fifth or more.

| | |
| --- | --- |
| **Burns** | Liquid rocket fuels, for all the EU listed |
| **Lowest core** | EV |
| **Pollutes** | Yes, while it runs |
| **Holds** | 262,144 EU with an LV core, 1 million at MV, 4.2 million at HV, four times that for each core above. It burns nothing once it is full. |

## On magic

| | x1 | x2 | x3 | x4 |
| --- | --- | --- | --- | --- |
| Amps out | 4 | 8 | 12 | 16 |

The fuel lasts just as long at x4: the magic pays for the rest. Use wire that carries the amps.

## Your first run

Fit an EV core. Put a battery buffer or EV wire on any side and pipe in one of the rocket fuels NEI lists.

The plume lights and 8,192 EU a tick leave it, as 4 A of 2,048 V. A bucket lasts for minutes.

## When it stops

It pollutes while it runs; a Scrubber nearby takes care of that. When nothing takes the EU it stops, and so does the smoke. On magic it sends up to 16 A, from the same fuel.

## Goes with

- [Arcane Combustion Generator](arcane_combustion_generator.md)
- [Arcane Pollution Scrubber](arcane_pollution_scrubber.md)
- [Liquid generators](fuels.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_6:5" />
