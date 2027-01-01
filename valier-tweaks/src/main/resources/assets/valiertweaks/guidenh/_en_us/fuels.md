---
navigation:
  title: "Liquid generators"
  parent: index.md
  icon: valiertweaks:arcane_machine_6:4
  position: 49
---

# Acid, rocket fuel and plasma

Three generators, each for its own fuels. They need a [Voltage Core](voltage_cores.md) and give 4 A at its voltage.

| | Burns | Lowest core |
| --- | --- | --- |
| **Vitriol Cell** | Sulfuric and other acids | MV |
| **Comet Engine** | Rocket fuels | EV |
| **Plasma Orb** | Plasmas | EV |

They give all the EU of a fuel. NEI lists every fuel, and the EU in it.

## Running one

1. Fit the core.
2. Put a battery buffer, a Grid Plug or wire of that voltage on any side, or give it a [power tag](sides.md).
3. Pipe the fuel into another side, one kind at a time.

## When it stops

- **Power full**: nothing takes the EU, so it burns nothing.
- The core is too low for it.
- The tank holds another fuel: let it run empty first.

The Comet Engine pollutes while it runs. The other two don't.

## Magic

| | x1 | x2 | x3 | x4 |
| --- | --- | --- | --- | --- |
| Amps out | 4 | 8 | 12 | 16 |

The fuel lasts just as long at x4: the magic pays for the rest. Use wire that carries the amps.
