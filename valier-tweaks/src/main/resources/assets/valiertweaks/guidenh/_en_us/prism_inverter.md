---
item_ids:
  - valiertweaks:grand_machine_5:4
navigation:
  title: "Prism Inverter"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:4
  position: 110
---

# Prism Inverter

<FloatingImage src="/pictures/prism_inverter.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:4" />
</GameScene>

Turns one thing into another, by the Molecular Transformer's recipes.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Put up the six columns of glass by hand: see **Inside** below.
2. Fit an **LuV** [Voltage Core](voltage_cores.md) or better.
3. Leave the circuit at 0 and put in what you want turned.
4. Take the result out of any side.

The whole story, step by step: [Prism Inverter](transform.md).

## When it stops

- A block of glass is missing.
- Something stands above the right hatch at the back.
- The core is too weak for this recipe.
- The result has no room.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 103 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 14 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 35 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 6 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 9 high.

## Inside

Thirty blocks of glass, in six columns through layers 3 to 7. The layers show their places as **O**. Any glass GregTech knows will do, mixed too.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing, **O** you place this by hand.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | - - H H H - - | - - - A - - - | - - - - - - - |
|  | - A H H H A - | - - A A A - - | - - - O - - - |
|  | A A A A A A A | - A A S A A - | - - O S O - - |
|  | A A A A A A A | A B S S S B A | - B S S S B - |
|  | A A A A A A A | - A A S A A - | - - O S O - - |
|  | - A A A A A - | - - A A A - - | - - - O - - - |
| Front | - - A C A - - | - - - A - - - | - - - - - - - |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | - - - - - - - | - - - - - - - | - - - - - - - |
|  | - - - O - - - | - - - O - - - | - - - O - - - |
|  | - - O S O - - | - - O S O - - | - - O S O - - |
|  | - B S S S B - | - B S S S B - | - B S S S B - |
|  | - - O S O - - | - - O S O - - | - - O S O - - |
|  | - - - O - - - | - - - O - - - | - - - O - - - |
| Front | - - - - - - - | - - - - - - - | - - - - - - - |

| | Layer 7 | Layer 8 | Layer 9 |
| --- | --- | --- | --- |
| Back | - - - - - - - | - - - A - - - | - - A A A - - |
|  | - - - O - - - | - - A A A - - | - A A A A A - |
|  | - - O S O - - | - A A S A A - | A A A A A A A |
|  | - B S S S B - | A B S S S B A | A A A A A A A |
|  | - - O S O - - | - A A S A A - | A A A A A A A |
|  | - - - O - - - | - - A A A - - | - A A A A A - |
| Front | - - - - - - - | - - - A - - - | - - A A A - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | That many times the speed, for no more EU, steam or fuel |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:4" />
