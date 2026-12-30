---
item_ids:
  - valiertweaks:arcane_machine_6:9
  - valiertweaks:arcane_machine_6:10
navigation:
  title: "Solid generators"
  parent: index.md
  icon: valiertweaks:arcane_machine_6:9
  position: 51
---

# Pellets and bolts

Two generators that burn items. They need **no core**: the fuel sets the voltage. Both give 4 A where GregTech's give 1 A, and get a tenth more EU out of each item.

## Afterglow Cell

Power for days from one radioactive pellet, for a place without pipes.

| Pellet | Voltage |
| --- | --- |
| Polonium-210 | 480 |
| Plutonium-238 | 60 |
| Strontium-90 | 30 |
| Americium-241 | 15 |
| IC2's RTG pellet | 7 |

Use wire that is safe for the strongest pellet you own. Another kind waits until the last one is used up.

## Resonance Reactor IV

Naquadria bolts and tiberium sticks, at 131,072 V: 524,288 EU a tick. A naquadria bolt leaves a naquadah bolt. It starts none without room for that.

## Running one

1. Put a battery buffer or wire of the right voltage at the **front**.
2. Put the fuel in an input slot, or send it by pipe or tag.

An item is used up when the first of its EU leaves. What is left of it stays in the generator, also when you stop it or leave.

## Magic

| | x1 | x2 | x3 | x4 |
| --- | --- | --- | --- | --- |
| Amps out of the front | 4 | 8 | 12 | 16 |

The fuel lasts just as long at x4: the magic pays for the rest. Use wire that carries the amps.
