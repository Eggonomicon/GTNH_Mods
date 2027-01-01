---
title: Arcane Compressed Chest
order: 4
text: 
lessons: logistics.arcane_chest
words: Arcane Compressed Chest, Compressed Chest
items: valiertweaks:arcane_chest:0
---
243 kinds of item, 16,384 of each, in one chest that never ticks. It comes with 2.28.0.

{{lessons *}}

## Crafting from it

Set a Tinkers' Crafting Station right beside the chest (from 2.32.2). Everything in the chest shows next to the grid, every kind in one slot with its full number.

- **NEI's ? button** fills a recipe from the chest.
- **Click** for a stack, right-click for half, shift-click for a stack straight to you. Shift-click in your inventory puts things in.
- **A shift-click on the result** puts it into the chest if the chest has that kind already, else into your inventory.
- **The sort button** puts the kinds in order.

The station looks at one chest only. If another stands beside it too, move one of them away. It works beside a [Barrel Controller or a barrel](barrels.md#crafting-from-barrels) too, when no chest touches it.

## Beside the Compressed Chest

| | Compressed Chest | Arcane Compressed Chest |
| --- | --- | --- |
| Holds | 243 stacks | 243 kinds, 16,384 of each |
| Each tick | 0.61 µs | Nothing |
| Told to players near by when it changes | 13,462 bytes | 22 bytes |
| On an ME storage bus | Stack by stack | Every kind at its full number |

Measured on the test server with both full of kinds.
