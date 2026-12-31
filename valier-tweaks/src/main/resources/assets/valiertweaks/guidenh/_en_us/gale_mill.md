---
item_ids:
  - valiertweaks:grand_machine_5:1
navigation:
  title: "Gale Mill"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:1
  position: 107
---

# Gale Mill

<FloatingImage src="/pictures/gale_mill.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:1" />
</GameScene>

Dust from wind alone.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Place the Windmill's rotor block **seven blocks above the controller**, in the open spot, facing the same way.
2. Put a wind rotor in it and keep the space in front clear, nine blocks wide and high.
3. Put an ingredient of a dry LV macerator recipe in the first slot.
4. Take the dust out of any side.

The whole story, step by step: [Gale Mill](wind.md).

## When it stops

- The rotor is missing, worn out, or something stands before it.
- There is no wind, or more than 49.
- The ingredient needs a better macerator, or a fluid.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 61 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 60 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 44 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 52 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 9 high.

## Inside

The rotor block isn't part of the frame, so the picture leaves its place empty: the middle of layer 8, at the front.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A H H A | B A G A B | B G A G B |
|  | A A A A A | A S S S A | G B S B G |
|  | A A A A A | G S S S G | A S S S A |
|  | A A A A A | A S S S A | G B S B G |
| Front | A A C A A | B A G A B | B G A G B |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | B G A G B | B A S A B | B G A G B |
|  | G B S B G | G B S B G | G B S B G |
|  | A S S S A | S S S S S | A S S S A |
|  | G B S B G | G B S B G | G B S B G |
| Front | B G A G B | B A S A B | B G A G B |

| | Layer 7 | Layer 8 | Layer 9 |
| --- | --- | --- | --- |
| Back | B A S A B | B G A G B | - B B B - |
|  | A S S S A | G B S B G | B G A G B |
|  | G S S S G | A S S S A | B A S A B |
|  | A S S S A | G B S B G | B G A G B |
| Front | B A S A B | B S - S B | - B B B - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | That many times the speed, in the same wind |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:1" />
