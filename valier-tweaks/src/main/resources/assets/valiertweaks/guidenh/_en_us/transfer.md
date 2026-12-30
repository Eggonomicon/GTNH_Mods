---
item_ids:
  - valiertweaks:arcane_machine_7:11
navigation:
  title: "Lumen Bridge"
  parent: index.md
  icon: valiertweaks:arcane_machine_7:11
  position: 73
---

# Lumen Bridge

GregTech's Microwave Energy Transmitters, rebuilt: **one block for HV to UV**, **four times the power** and **half the loss**. It sends EU to one block, however far away, without a cable.

1. Build GregTech's HV Microwave Energy Transmitter. It goes into the recipe.
2. Look at the block you want to power and press **F3**. Note its x, y and z.
3. Write them in the bridge's **Tags**, under **Send EU to**: `120, 64, -300`.
4. Bring HV power to any side of the bridge. It sends at once, in the voltage the receiver wants.

The receiver may be any GregTech machine, energy hatch or battery buffer that takes EU, or one of our own machines.

## What it sends

| | Packets a tick | Lost at 100 blocks |
| --- | --- | --- |
| GregTech's | 1 | 10% |
| Lumen Bridge | 4 | 5% |
| At x4, on magic | 16 | 1.25% |

The loss grows with the distance. A **voltage core** lets it take EV and more. The receiver still takes no more amps than it can.

## Another dimension

Put a **block of osmiridium** right under the bridge and write the dimension as a fourth number: `120, 64, -300, -1`. It counts as a hundred times the distance.

## When it doesn't send

Its screen says why:

- **The receiver's land isn't loaded.** The bridge loads no land. Somebody has to be near, or a chunk loader.
- **Nothing there takes EU.** A digit is wrong, or the block takes none.
- **The receiver is on another team's land.**
- **The receiver is full**, or takes nothing now.
