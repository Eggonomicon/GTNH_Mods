---
item_ids:
  - valiertweaks:arcane_boiler
navigation:
  title: "Arcane Boiler"
  parent: index.md
  icon: valiertweaks:arcane_boiler
  position: 1
---

# Arcane Boiler

<FloatingImage src="/pictures/arcane_boiler.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:arcane_boiler" tier="3" />
</GameScene>

Makes steam from anything that burns: solid fuel, Railcraft's liquid fuels, and GregTech's diesel, gas and semifluid fuels. It is 3 wide and **3 to 7 long**. It never explodes. Without water it simply stops.

Drag the picture to turn it. Under it, the **Tier** slider changes the length: 1 is 3 long and 5 is 7 long. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Blocks

| Length | <ItemImage id="valiertweaks:machine_part:0"/> <ItemLink id="valiertweaks:machine_part:0"/> | <ItemImage id="valiertweaks:machine_part:1"/> <ItemLink id="valiertweaks:machine_part:1"/> | <ItemImage id="valiertweaks:machine_part:2"/> <ItemLink id="valiertweaks:machine_part:2"/> | <ItemImage id="valiertweaks:machine_part:3"/> <ItemLink id="valiertweaks:machine_part:3"/> | Steam a tick | Holds |
| --- | --- | --- | --- | --- | --- | --- |
| 3 | 14 | 12 | 2 | 3 | 1,080 | 8 million L |
| 4 | 17 | 18 | 2 | 3 | 1,620 | 12 million L |
| 5 | 20 | 24 | 2 | 3 | 2,160 | 16 million L |
| 6 | 23 | 30 | 2 | 3 | 2,700 | 20 million L |
| 7 | 26 | 36 | 2 | 3 | 3,240 | 24 million L |

And one controller.

## Layers, 5 long

Seen from above, bottom layer first. **C** controller, **A** Arcane Brick Casing, **S** Brass-Bound Boiler Shell, **H** Arcane Chimney, **G** Ember Glass Tank.

| | Layer 1 | Layer 2 | Layer 3 | Layer 4 | Layer 5 |
| --- | --- | --- | --- | --- | --- |
| Back | A A A | S S S | S S S | G G G | - - - |
|  | A A A | S S S | S S S | - - - | - - - |
|  | A A A | S S S | S S S | - - - | - - - |
|  | A A A | S S S | S S S | - - - | - - - |
| Front | A A A | A C A | A A A | - H - | - H - |

## What can go where

There is nothing to swap, and nothing to get wrong. Every place takes the one block shown, in any finished machine of any length.

| You may be used to | Here |
| --- | --- |
| Input and output buses | Not needed. Any block of the machine takes items from pipes, hoppers and AE2 |
| Input and output hatches | Not needed. Any block takes and gives fluids |
| Energy or steam hatch | Not needed |
| Maintenance hatch | Not needed |
| Muffler hatch | Not needed |
| Swapping casings for hatches | Never. A foreign block leaves the machine unfinished |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. One projector in the stack shows it 3 long, five show it 7 long. Sneak and right-click to build from your inventory.

The menu starts at 5 long: **-** and **+** beside it choose 3 to 7.

To make a finished one longer, carry 3 Arcane Brick Casings and 6 Brass-Bound Boiler Shells for each step and press **Make it longer** in its menu. The tanks move back by themselves and it keeps its steam.

## Water

One bucket of water makes 160 buckets of steam. The water gauge says what the boiler uses.

| Length | Water a tick | On magic at x4 | How many a 7 long [Arcane Water Pump](arcane_water_pump.md) at x4 can water, at x4 |
| --- | --- | --- | --- |
| 3 | 7 mB | 27 mB | 222 |
| 5 | 14 mB | 54 mB | 111 |
| 7 | 20 mB | 81 mB | 74 |

By tag it fills its whole tank, a quarter of the barrel at a time, so that several boilers share one barrel.

**Steam tank full** means that nothing takes its steam: the barrel it goes to is full too. Then the boiler stops and takes no water. Use the steam, or give it a bigger barrel.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2 | Runs at x1 | No more fuel a tick |
| x3, x4 | Runs at x1 | No more fuel a tick |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:arcane_boiler" />
