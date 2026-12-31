---
item_ids:
  - valiertweaks:grand_machine_3:11
navigation:
  title: "Astral Research Station"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:11
  position: 85
---

# Astral Research Station

<FloatingImage src="/pictures/astral_research_station.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:11" />
</GameScene>

Writes assembly line recipes to data sticks.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **UV** [Voltage Core](voltage_cores.md) or better.
2. Put the item to research in place one and a blank data stick in place two.
3. Your team's wireless computation does the work. It uses all there is.

The whole story, step by step: [Research and assembly](research.md).

## When it stops

- Work fades when the computation stops for long.
- Recipes a Scanner writes are not done here.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 74 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 72 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 60 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A A H H A A | B G A G A G B | B G G G G G B |
|  | A A A A A A A | G B S S S B G | G S S S S S G |
|  | A A A A A A A | A S G G G S A | G S S S S S G |
|  | A A A A A A A | G S G S G S G | G S S S S S G |
|  | A A A A A A A | A S G G G S A | G S S S S S G |
|  | A A A A A A A | G B S S S B G | G S S S S S G |
| Front | A A A C A A A | B G A G A G B | B G G G G G B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B G A G A G B | A A B B B A A |
|  | G B S S S B G | A B G G G B A |
|  | A S G G G S A | B G S S S G B |
|  | G S G S G S G | B G S S S G B |
|  | A S G G G S A | B G S S S G B |
|  | G B S S S B G | A B G G G B A |
| Front | B G A G A G B | A A B B B A A |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | Each unit of computation counts that many times |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_3:11" />
