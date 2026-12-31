---
item_ids:
  - valiertweaks:grand_machine_5:0
navigation:
  title: "Bloom Chamber"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:0
  position: 106
---

# Bloom Chamber

<FloatingImage src="/pictures/bloom_chamber.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:0" />
</GameScene>

The living half of wetware boards. It helps the Runic PCB Factory beside it.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Stand before your Runic PCB Factory. This controller goes **eight blocks to the left** of the factory's, at the same height, facing the same way.
2. Try circuit 1 at the factory first. Later, match circuit 2 or 3 to the rear annex and nanites. Supply parts, power and magic at the factory. The chamber takes nothing.
3. The columns light up while a board is made.

The whole story, step by step: [Dewglass Lab and Bloom Chamber](bio.md).

## When it stops

- It stands on the wrong side, or faces another way.
- It has another owner than the factory.
- It is switched off by redstone, or not loaded.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 117 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 40 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 70 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 27 | Nothing |

And one controller. It is 5 wide, 9 deep and 7 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A A A A | B A G A B | B A G A B |
|  | A A A A A | G - - - G | G - - - G |
|  | A A A A A | B G S G B | B G S G B |
|  | A A A A A | G - - - G | G - - - G |
|  | A A A A A | A S S S A | A S S S A |
|  | A A A A A | G - - - G | G - - - G |
|  | A A A A A | B G S G B | B G S G B |
|  | A A A A A | G - - - G | G - - - G |
| Front | A A C A A | B A G A B | B A G A B |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | B A G A B | B A G A B | B A G A B |
|  | G - - - G | G - - - G | G - - - G |
|  | B G S G B | B G S G B | B G S G B |
|  | G - - - G | G - - - G | G - - - G |
|  | A S S S A | A S S S A | A S S S A |
|  | G - - - G | G - - - G | G - - - G |
|  | B G S G B | B G S G B | B G S G B |
|  | G - - - G | G - - - G | G - - - G |
| Front | B A G A B | B A G A B | B A G A B |

| | Layer 7 |
| --- | --- |
| Back | A A A A A |
|  | A A A A A |
|  | A A S A A |
|  | A A A A A |
|  | A A A A A |
|  | A A A A A |
|  | A A S A A |
|  | A A A A A |
| Front | A A A A A |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | As the factory runs, which pays for it |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:0" />
