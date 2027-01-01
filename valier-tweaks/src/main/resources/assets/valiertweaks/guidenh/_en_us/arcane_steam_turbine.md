---
item_ids:
  - valiertweaks:arcane_machine_4:8
navigation:
  title: "Steam Turbine"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_4:8
  position: 57
---

# Arcane Steam Turbine

<ItemImage id="valiertweaks:arcane_machine_4:8"/> <ItemLink id="valiertweaks:arcane_machine_4:8"/>

Steam to EU. Needs a way out for its water.

The first power from steam. It turns steam into EU and gives back distilled water for the boiler.

| | |
| --- | --- |
| **Burns** | Ordinary steam, 160 mB for 80 EU |
| **Gives** | 4 A of its core's voltage, and 1 mB distilled water for each 160 mB of steam |
| **Holds** | 262,144 EU with an LV core, 1 million at MV, 4.2 million at HV, four times that for each core above. It burns nothing once it is full. |

## On magic

| | x1 | x2 | x3 | x4 |
| --- | --- | --- | --- | --- |
| Amps out | 4 | 8 | 12 | 16 |

The fuel lasts just as long at x4: the magic pays for the rest. Use wire that carries the amps.

## Your first run

Put a correctly rated battery, cable or Grid Plug on any side. Supply ordinary steam from the boiler and attach a separate distilled-water receiver.

The electrical reserve rises under steam and condensate collects. Try a charged 2x setting with a consumer drawing power.

## When it stops

- **Output full**: the distilled water has nowhere to go. Send it back to the boiler.
- **Power full**: nothing takes the EU. Put a cable, buffer or Grid Plug of its voltage on any side, or write a [power tag](sides.md).

Check condensate space and electrical demand. **Power full** means that nobody takes the EU: its store is full and it burns no more steam.

## Goes with

- [Arcane Boiler](arcane_boiler.md)
- [Tempest Steam Turbine](tempest_steam_turbine.md)
- [Power and clean air](power.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_4:8" />
