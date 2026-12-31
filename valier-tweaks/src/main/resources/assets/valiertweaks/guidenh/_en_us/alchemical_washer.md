---
item_ids:
  - valiertweaks:steam_machine:2
navigation:
  title: "Alchemical Washer"
  parent: index.md
  icon: valiertweaks:steam_machine:2
  position: 12
---

# Alchemical Washer

<FloatingImage src="/pictures/alchemical_washer.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:steam_machine:2" tier="3" />
</GameScene>

Washes crushed ores. It switches between **ore washing** and **simple washing** in its menu, and needs water. It takes the place of GregTech's steam ore washing plant. It runs GregTech's own recipes up to LV, on steam alone, and it is 3 wide and **3 to 7 long**.

Drag the picture to turn it. Under it, the **Tier** slider changes the length: 1 is 3 long and 5 is 7 long. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Blocks

| Length | <ItemImage id="valiertweaks:machine_part:0"/> <ItemLink id="valiertweaks:machine_part:0"/> | <ItemImage id="valiertweaks:machine_part:1"/> <ItemLink id="valiertweaks:machine_part:1"/> | <ItemImage id="valiertweaks:machine_part:3"/> <ItemLink id="valiertweaks:machine_part:3"/> | <ItemImage id="valiertweaks:machine_part:4"/> <ItemLink id="valiertweaks:machine_part:4"/> | Recipes at once |
| --- | --- | --- | --- | --- | --- |
| 3 | 22 | 3 | 1 | 1 | 8 |
| 4 | 28 | 5 | 2 | 2 | 12 |
| 5 | 34 | 7 | 2 | 3 | 16 |
| 6 | 40 | 9 | 3 | 4 | 20 |
| 7 | 46 | 11 | 3 | 5 | 24 |

And one controller.

## Layers, 5 long

Seen from above, bottom layer first. **C** controller, **A** Arcane Brick Casing, **S** Brass-Bound Boiler Shell, **G** Ember Glass Tank, **R** Runic Brass Core.

| | Layer 1 | Layer 2 | Layer 3 | Layer 4 |
| --- | --- | --- | --- | --- |
| Back | A A A | A S A | A A A | - - - |
|  | A A A | S R S | A A A | - G - |
|  | A A A | S R S | A A A | - - - |
|  | A A A | S R S | A A A | - G - |
| Front | A A A | A C A | A A A | - - - |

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

You can make it longer later: **Make it longer** in its menu takes the blocks for one more row from your inventory and moves its back along.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2 | Runs at x1 | No more steam a tick, byproducts 1.5 times as likely |
| x3 | Runs at x1 | No more steam a tick, byproducts twice as likely |
| x4 | Runs at x1 | No more steam a tick, byproducts three times as likely |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:steam_machine:2" />
