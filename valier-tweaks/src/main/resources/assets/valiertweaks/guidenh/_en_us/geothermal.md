---
item_ids:
  - valiertweaks:arcane_machine_6:3
navigation:
  title: "Geothermal power"
  parent: index.md
  icon: valiertweaks:arcane_machine_6:3
  position: 48
---

# Lava and other heat

Lava is a fuel twice over: the Brimstone Boiler makes steam from it, and the Caldera makes EU from what is left.

## Caldera

EU from hot fluids and from pyrotheum or cryotheum dust. It needs an **EV** [Voltage Core](voltage_cores.md) or better.

1. Put a battery buffer or wire of its core's voltage on any side, or give it a [power tag](sides.md).
2. Pipe lava into any other side, or put the dust in an input slot.
3. 4 A leave it: 8,192 EU a tick with an EV core.

A Geothermal Engine gives 1 A and loses more of the fuel at each better voltage. The Caldera's part stays the same. When nothing takes the EU it burns nothing.

## [Brimstone Boiler](brimstone_boiler.md)

Steam from lava, hot coolant and hot solar salt. It needs an EV core and no EU at all.

| Core | Loads a second |
| --- | --- |
| EV | 4 |
| IV | 8 |
| LuV | 12 |
| each better one | 4 more |

A load of lava is 1,000 mB of it and 100 mB of water. It gives 17,600 mB of steam and 1,000 mB of pahoehoe lava, which the Caldera burns.

- **Give each fluid a hatch of its own**, and room for all that comes out. Without room it takes nothing.
- **A Lava Filter** in an input slot sorts metals out of the lava. It wears slowly. Without one only obsidian is left over.
- **x2, x3, x4**: that many times the steam, with as much more water, from the same lava.

## Magic

| | x1 | x2 | x3 | x4 |
| --- | --- | --- | --- | --- |
| Amps out | 4 | 8 | 12 | 16 |

The fuel lasts just as long at x4: the magic pays for the rest. Use wire that carries the amps.
