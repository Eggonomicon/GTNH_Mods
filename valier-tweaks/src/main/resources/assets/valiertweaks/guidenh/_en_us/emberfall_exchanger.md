---
item_ids:
  - valiertweaks:grand_machine_4:5
navigation:
  title: "Emberfall Exchanger"
  parent: grand.md
  icon: valiertweaks:grand_machine_4:5
  position: 95
---

# Emberfall Exchanger

<FloatingImage src="/pictures/emberfall_exchanger.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_4:5" />
</GameScene>

Turns the heat of coolant, lava or plasma into steam for the big turbines.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **UV** [Voltage Core](voltage_cores.md) or better.
2. Pipe in the hot fluid and distilled water. NEI shows both under the extreme heat exchanger.
3. Give the steam and the cold fluid a hatch each.
4. Leave the circuit at 0 for the most steam.

The whole story, step by step: [Cooling and heat recovery](thermal.md).

## When it stops

- **Full**: the steam or the cold fluid has nowhere to go. It takes nothing until both fit.
- Too little distilled water: it waits for a whole load.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 61 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 44 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 38 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 26 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 5 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 7 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H H H A | B A G A B | B G A G B |
|  | H A A A H | G B S B G | A B S B A |
|  | A A A A A | A S S S A | G S S S G |
|  | A A A A A | G B S B G | A B S B A |
| Front | A A C A A | B A G A B | B G A G B |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | B A A A B | B G G G B | B G A G B |
|  | A B G B A | G S S S G | A B S B A |
|  | A G S G A | G S S S G | G S S S G |
|  | A B G B A | G S S S G | A B S B A |
| Front | B A A A B | B G G G B | B G A G B |

| | Layer 7 |
| --- | --- |
| Back | B A A A B |
|  | A B G B A |
|  | A G S G A |
|  | A B G B A |
| Front | B A A A B |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | That many times the speed, and 10% more steam for each level |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_4:5" />
