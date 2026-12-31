---
item_ids:
  - valiertweaks:grand_machine_3:6
navigation:
  title: "Arcane Greenhouse"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:6
  position: 80
---

# Arcane Greenhouse

<FloatingImage src="/pictures/arcane_greenhouse.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:6" />
</GameScene>

For crops that ask for a special block, tier or climate, and for plain flowers and vegetables.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **EV** [Voltage Core](voltage_cores.md) or better.
2. **Crop sticks**: plant the 3x3 inside. It also helps them grow.
3. **Seed bed**: as in the [Farm](arcane_farm.md).
4. **Garden**: plain seeds, carrots, potatoes, nether wart, cactus, sugar cane or flowers of one kind, and a bucket of water for each. The plants stay, and each gives six harvests a round.
5. **Mixed garden**: start at IV. Put in two wheat seeds and two pumpkin seeds. Add four buckets of water and leave three output slots free.

The whole story, step by step: [Growing crops and trees](farms.md).

## When it stops

- **Lacks** in Garden: two kinds at once, or renamed items.
- No start in Seed bed: the bed or the core is below what the seed asks for.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 13 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 39 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 5 high.

## Inside

The **-** places are the field. In Seed bed, Garden and Mixed garden they can stay empty.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A H H A | B G S G B | B G G G B |
|  | A - - - A | G - - - G | G - - - G |
|  | A - - - A | G - - - G | G - - - G |
|  | A - - - A | G - - - G | G - - - G |
| Front | A A C A A | B G - G B | B S - S B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B G G G B | - B B B - |
|  | G - - - G | B G G G B |
|  | G - - - G | B G S G B |
|  | G - - - G | B G G G B |
| Front | B G G G B | - B B B - |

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

<RecipesFor id="valiertweaks:grand_machine_3:6" />
