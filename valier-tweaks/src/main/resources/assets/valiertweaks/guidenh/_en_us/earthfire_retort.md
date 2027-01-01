---
item_ids:
  - valiertweaks:grand_machine_5:3
navigation:
  title: "Earthfire Retort"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:3
  position: 109
---

# Earthfire Retort

<FloatingImage src="/pictures/earthfire_retort.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:3" />
</GameScene>

One brittle charcoal per log, without fire, fuel or EU.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. It takes no voltage core and no power. Set no circuit.
2. Put in logs of any wood, mixed as you like, up to nine stacks. It starts with all that is in it.
3. Take the brittle charcoal out of any side.

The whole story, step by step: [Earthfire Retort](charcoal.md).

## When it stops

- Something in it isn't a log: planks, for example.
- There isn't room for one charcoal per log.
- A circuit is set, or redstone holds it.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 70 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A H H A | B A A A B | B A G A B |
|  | A A A A A | A S S S A | A S S S A |
|  | A A A A A | A S S S A | G S S S G |
|  | A A A A A | A S S S A | A S S S A |
| Front | A A C A A | B A A A B | B A G A B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B A A A B | A A B A A |
|  | A S S S A | A B A B A |
|  | A S S S A | B A S A B |
|  | A S S S A | A B A B A |
| Front | B A A A B | A A B A A |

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

<RecipesFor id="valiertweaks:grand_machine_5:3" />
