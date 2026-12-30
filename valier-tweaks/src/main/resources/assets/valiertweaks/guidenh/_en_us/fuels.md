---
item_ids:
  - valiertweaks:arcane_machine_6:4
  - valiertweaks:arcane_machine_6:5
  - valiertweaks:arcane_machine_6:6
navigation:
  title: "Liquid generators"
  parent: index.md
  icon: valiertweaks:arcane_machine_6:4
  position: 49
---

# Acid, rocket fuel and plasma

Three generators, each for its own fuels. They need a [Voltage Core](voltage_cores.md) and give 4 A at its voltage, where GregTech's give 1 A.

| | Burns | Lowest core | GregTech's loses |
| --- | --- | --- | --- |
| **Vitriol Cell** | Sulfuric and other acids | MV | 6% or more |
| **Comet Engine** | Rocket fuels | EV | 20% or more |
| **Plasma Orb** | Plasmas | EV | 50% at EV |

Ours lose nothing. NEI lists every fuel, and the EU in it.

## Running one

1. Fit the core.
2. Put a battery buffer or wire of that voltage at the **front**.
3. Pipe the fuel into any other side, one kind at a time.

## When it stops

- Nothing takes the EU: it burns nothing.
- The core is too low for it.
- The tank holds another fuel: let it run empty first.

The Comet Engine pollutes while it runs. The other two don't.

## Magic

| | x1 | x2 | x3 | x4 |
| --- | --- | --- | --- | --- |
| Amps out of the front | 4 | 8 | 12 | 16 |

The fuel lasts just as long at x4: the magic pays for the rest. Use wire that carries the amps.
