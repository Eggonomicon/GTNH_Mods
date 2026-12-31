---
item_ids:
  - valiertweaks:grand_machine_3:5
navigation:
  title: "Arcane Farm"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:5
  position: 79
---

# Arcane Farm

<FloatingImage src="/pictures/arcane_farm.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:5" />
</GameScene>

Crops in two ways: on sticks inside it, or straight from seeds.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **MV** [Voltage Core](voltage_cores.md) or better.
2. **Crop sticks**: plant the 5x5 inside, one block above the floor under it. It waters and harvests them.
3. **Seed bed**: put in a CropsNH seed bed, analyzed seeds of one kind and water. Each seed plants four places.
4. A crop that needs a block under it wants one of that block for every four plants.

The whole story, step by step: [Growing crops and trees](farms.md).

## When it stops

- **Lacks**: seeds of two kinds, a bed of too low a tier, or no block for a crop that needs one.
- Parts of an item are kept for the next round, so a rare crop gives nothing at first.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 11 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 3 high.

## Inside

The **-** places are the field. In Seed bed mode they can stay empty.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A A H H A A | B G S G S G B | B - - - - - B |
|  | A - - - - - A | G - - - - - G | - - - - - - - |
|  | A - - - - - A | S - - - - - S | - - - - - - - |
|  | A - - - - - A | G - - - - - G | S - - - - - S |
|  | A - - - - - A | S - - - - - S | - - - - - - - |
|  | A - - - - - A | G - - - - - G | - - - - - - - |
| Front | A A A C A A A | B G S - S G B | B - - - - - B |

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

<RecipesFor id="valiertweaks:grand_machine_3:5" />
