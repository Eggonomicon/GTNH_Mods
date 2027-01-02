---
title: Barrels and controllers
order: 2
text: 
lessons: logistics.barrels logistics.barrels.*
words: Valier Barrel, Valier Barrels, Barrel Controller, Fluid Controller, Essentia Controller, Essentia Barrel, fluid barrel, essentia barrel, essentia barrels
items: valiertweaks:barrel:0 valiertweaks:barrel:1 valiertweaks:barrel:2 valiertweaks:barrel:3 valiertweaks:barrel:4 valiertweaks:barrel:5 valiertweaks:barrel:6 valiertweaks:barrel:7 valiertweaks:barrel:8 valiertweaks:barrel:9 valiertweaks:barrel:10 valiertweaks:barrel:11 valiertweaks:barrel:12 valiertweaks:barrel:13 valiertweaks:barrel:14 valiertweaks:barrel:15 valiertweaks:barrel:16 valiertweaks:barrel:17 valiertweaks:barrel:18 valiertweaks:barrel:19 valiertweaks:barrel_upgrade:0 valiertweaks:barrel_upgrade:1 valiertweaks:barrel_upgrade:2 valiertweaks:barrel_upgrade:3 valiertweaks:barrel_upgrade:4 valiertweaks:barrel_upgrade:5 valiertweaks:barrel_upgrade:6 valiertweaks:barrel_upgrade:7 valiertweaks:barrel_upgrade:8 valiertweaks:barrel_upgrade:9 valiertweaks:barrel_upgrade:10 valiertweaks:barrel_upgrade:11 valiertweaks:barrel_upgrade:12 valiertweaks:barrel_upgrade:13 valiertweaks:barrel_upgrade:14 valiertweaks:barrel_upgrade:15 valiertweaks:barrel_upgrade:16 valiertweaks:barrel_upgrade:17 valiertweaks:barrel_upgrade:18 valiertweaks:barrel_upgrade:19 valiertweaks:barrel_controller:0 valiertweaks:barrel_controller:1 valiertweaks:barrel_controller:2 valiertweaks:barrel_controller:3 valiertweaks:barrel_controller:4 valiertweaks:barrel_controller:5 valiertweaks:barrel_controller:6 valiertweaks:barrel_controller:7 valiertweaks:barrel_controller:8 valiertweaks:barrel_controller:9 valiertweaks:barrel_controller:10 valiertweaks:barrel_controller:11 valiertweaks:barrel_controller:12 valiertweaks:barrel_controller:13 valiertweaks:barrel_controller:14 valiertweaks:barrel_controller:15 valiertweaks:barrel_controller:16 valiertweaks:barrel_controller:17 valiertweaks:barrel_controller:18 valiertweaks:barrel_controller:19 valiertweaks:fluid_barrel:0 valiertweaks:fluid_barrel:1 valiertweaks:fluid_barrel:2 valiertweaks:fluid_barrel:3 valiertweaks:fluid_barrel:4 valiertweaks:fluid_barrel:5 valiertweaks:fluid_barrel:6 valiertweaks:fluid_barrel:7 valiertweaks:fluid_barrel:8 valiertweaks:fluid_barrel:9 valiertweaks:fluid_barrel:10 valiertweaks:fluid_barrel:11 valiertweaks:fluid_barrel:12 valiertweaks:fluid_barrel:13 valiertweaks:fluid_barrel:14 valiertweaks:fluid_barrel:15 valiertweaks:fluid_barrel:16 valiertweaks:fluid_barrel:17 valiertweaks:fluid_barrel:18 valiertweaks:fluid_barrel:19 valiertweaks:fluid_controller:0 valiertweaks:fluid_controller:1 valiertweaks:fluid_controller:2 valiertweaks:fluid_controller:3 valiertweaks:fluid_controller:4 valiertweaks:fluid_controller:5 valiertweaks:fluid_controller:6 valiertweaks:fluid_controller:7 valiertweaks:fluid_controller:8 valiertweaks:fluid_controller:9 valiertweaks:fluid_controller:10 valiertweaks:fluid_controller:11 valiertweaks:fluid_controller:12 valiertweaks:fluid_controller:13 valiertweaks:fluid_controller:14 valiertweaks:fluid_controller:15 valiertweaks:fluid_controller:16 valiertweaks:fluid_controller:17 valiertweaks:fluid_controller:18 valiertweaks:fluid_controller:19 valiertweaks:essentia_barrel:0 valiertweaks:essentia_barrel:1 valiertweaks:essentia_barrel:2 valiertweaks:essentia_barrel:3 valiertweaks:essentia_barrel:4 valiertweaks:essentia_barrel:5 valiertweaks:essentia_barrel:6 valiertweaks:essentia_barrel:7 valiertweaks:essentia_barrel:8 valiertweaks:essentia_barrel:9 valiertweaks:essentia_barrel:10 valiertweaks:essentia_barrel:11 valiertweaks:essentia_barrel:12 valiertweaks:essentia_barrel:13 valiertweaks:essentia_barrel:14 valiertweaks:essentia_barrel:15 valiertweaks:essentia_barrel:16 valiertweaks:essentia_barrel:17 valiertweaks:essentia_barrel:18 valiertweaks:essentia_barrel:19 valiertweaks:essentia_controller:0 valiertweaks:essentia_controller:1 valiertweaks:essentia_controller:2 valiertweaks:essentia_controller:3 valiertweaks:essentia_controller:4 valiertweaks:essentia_controller:5 valiertweaks:essentia_controller:6 valiertweaks:essentia_controller:7 valiertweaks:essentia_controller:8 valiertweaks:essentia_controller:9 valiertweaks:essentia_controller:10 valiertweaks:essentia_controller:11 valiertweaks:essentia_controller:12 valiertweaks:essentia_controller:13 valiertweaks:essentia_controller:14 valiertweaks:essentia_controller:15 valiertweaks:essentia_controller:16 valiertweaks:essentia_controller:17 valiertweaks:essentia_controller:18 valiertweaks:essentia_controller:19
---
One item, fluid or essentia in each, a great deal of it, and readable from across the room.

## Lessons

{{lessons *}}

## The details

{{readme Valier Barrels}}

## Barrel Controller

{{readme Valier Barrel Controller}}

## Pull in and push out

The small tabs down the left of the menu are the block's six sides (from 2.33.0). Barrels, fluid barrels, compressed chests, Barrel Controllers and Fluid Controllers have them, and so do the machines.

1. Click the tab of a side. It shows what stands there.
2. Press **Pull in** to fetch from that block, or **Push out** to fill it. Press it again to stop.

It works as a GregTech conveyor or pump set to import or export does, and you need no cover.

- It moves all that fits, up to 4,096 items a side, twice a second.
- **Keep** still counts: a barrel leaves that many behind.
- A locked barrel fetches only its own item. An empty, unlocked one takes the first it finds.
- Pipes and hoppers still work on every side.
- A barrel and its own controller move nothing between them, and neither do two barrels of one channel.
- Essentia barrels have no tabs.

**A furnace line with no pipes:** put a barrel of ore on a GregTech furnace and set its bottom to **Push out**. Put a second barrel beside the furnace and set the side towards it to **Pull in**.

## A name from the item

Click the square at the top left of a barrel's menu with an item in hand (from 2.32.4). The item goes in, and the channel name fills itself in: Iron Dust gives `Iron_Dust`. Then press **Link**.

- **Right-click** puts in one.
- **Drag an item from NEI** onto the square to fill in the name alone. You don't need to own it.
- **An empty hand** on the square names the channel after what the barrel holds.
- **Fluid and essentia barrels** do the same with a bucket, a cell or a phial.

A name you typed yourself stays when you put something in, and so does the name of a barrel that is linked already. What doesn't fit stays in your hand.

## Crafting from barrels

Set a Tinkers' Crafting Station right beside a Barrel Controller (from 2.32.3). It shows what all the barrels hold, each kind in one slot with its full number. Beside a single barrel it shows that barrel.

- **NEI's ? button** fills a recipe from the barrels.
- **Click** for a stack, right-click for half, shift-click for a stack straight to you.
- **Shift-click in your inventory** puts things into the barrels that hold them, locked empty ones too. What no barrel holds stays with you, unless **Fill empty barrels** is on in the controller's menu.
- **A full barrel** takes what fits and you keep the rest, even with void overflow on.
- **The keep amount** is for pipes and machines. At a crafting station you can take that too, as with a click on the barrel.

Only one of its neighbours is used: an ordinary chest or [Arcane Compressed Chest](compressed-chest.md) first, then a controller, then a barrel. Close the station and open it again to see kinds that are new.
