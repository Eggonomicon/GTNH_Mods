---
item_ids:
  - valiertweaks:grand_machine_4:6
navigation:
  title: "Brimstone Boiler"
  parent: grand.md
  icon: valiertweaks:grand_machine_4:6
  position: 96
---

# Brimstone Boiler

<FloatingImage src="/pictures/brimstone_boiler.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_4:6" />
</GameScene>

Turns lava, hot coolant or hot solar salt into steam. It needs no EU.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **EV** [Voltage Core](voltage_cores.md) or better.
2. Pipe in the hot fluid, and water or distilled water.
3. Give the steam and the cooled fluid a hatch each.
4. Put a Lava Filter in if you want the metals in the lava.

The whole story, step by step: [Geothermal power](geothermal.md).

## When it stops

- **Full**: the steam, the cooled fluid or the stones have nowhere to go. It takes nothing until all fit.
- Too little water: a load of lava needs 100 mB.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 41 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 7 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H H H A | B A A A B | B G G G B |
|  | H A A A H | A B G B A | G S S S G |
|  | A A A A A | A G S G A | G S S S G |
|  | H A A A H | A B G B A | G S S S G |
| Front | A A C A A | B A A A B | B G G G B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B G G G B | A A B A A |
|  | G S S S G | A G G G A |
|  | G S S S G | B G S G B |
|  | G S S S G | A G G G A |
| Front | B G G G B | A A B A A |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | That many times the steam, with as much more water, from the same hot fluid |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_4:6" />
