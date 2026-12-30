---
navigation:
  title: "Cooling and heat recovery"
  parent: index.md
  icon: valiertweaks:grand_machine_4:4
  position: 47
---

# Cooling and heat recovery

Two towers of 5 x 7 x 5 for the end of the game. Both need a UV core and neither uses any EU. The controller is in the middle of the front, at the bottom.

## [Rime Condenser](rime_condenser.md)

It makes your Runic PCB Factory work faster. Build it so that the two controllers look at each other, at the same height, with seven blocks between them.

| Coolant | x1 | x2 | x3 | x4 |
| --- | --- | --- | --- | --- |
| Distilled water | +15% | +30% | +45% | +60% |
| Super Coolant | +25% | +50% | +75% | +100% |

It uses 10 mB a second, and only while the factory works. The factory uses no more EU a tick, so each board costs less. With both coolants in, it uses the Super Coolant. A Temperature Regulator doesn't add to it: the stronger one counts.

## [Emberfall Exchanger](emberfall_exchanger.md)

It takes everything GregTech's Extreme Heat Exchanger does, in half the time and with a tenth more steam.

| | x1 | x2 | x3 | x4 |
| --- | --- | --- | --- | --- |
| Ticks a conversion | 10 | 5 | 3.3 | 2.5 |
| Steam | 110% | 120% | 130% | 140% |

At circuit 0, 128,000 mB of hot coolant and 160,000 mB of distilled water give 128,000 mB of coolant and 28,160,000 mB of supercritical steam.

- **Give the steam and the cold fluid a hatch each**, and room for both. Without it, or without enough water, it takes nothing.
- **A full load gives the better steam.** Below a limit, shown in NEI, it is a lower grade. Circuits 2 to 24 each lower that limit by 150 mB, for 1.5% less steam.
