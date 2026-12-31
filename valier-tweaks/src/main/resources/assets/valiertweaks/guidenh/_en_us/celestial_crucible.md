---
item_ids:
  - valiertweaks:grand_machine_4:14
navigation:
  title: "Celestial Crucible"
  parent: grand.md
  icon: valiertweaks:grand_machine_4:14
  position: 104
---

# Celestial Crucible

<FloatingImage src="/pictures/celestial_crucible.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_4:14" />
</GameScene>

EU by the million from liquid naquadah fuels.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **UV** [Voltage Core](voltage_cores.md) or better.
2. Pipe in a liquid naquadah fuel, and liquid air.
3. If you like, pipe in a coolant for more EU, and an exciter to burn more at once.
4. Take the EU from the **front** of the controller.
5. Take the spent fuel out of any side.

The whole story, step by step: [Celestial Crucible](large_reactor.md).

## When it stops

- Nothing takes the EU, or the cable is too thin.
- The spent fuel has no room.
- Liquid air or the exciter ran out.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 141 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 81 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 5 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 11 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | - - A A A - - | - - - A - - - | - - - B - - - |
|  | - H H H H H - | - - A B A - - | - - - - - - - |
|  | A A A A A A A | - A B A B A - | - - - A - - - |
|  | A A A A A A A | A B A - A B A | B - A - A - B |
|  | A A A A A A A | - A B A B A - | - - - A - - - |
|  | - A A A A A - | - - A B A - - | - - - - - - - |
| Front | - - A C A - - | - - - A - - - | - - - B - - - |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | - - - B - - - | - - - A - - - | - - A A A - - |
|  | - - - A - - - | - - S S S - - | - A S S S A - |
|  | - - S S S - - | - S S S S S - | A S S S S S A |
|  | B A S S S A B | A S S S S S A | A S S S S S A |
|  | - - S S S - - | - S S S S S - | A S S S S S A |
|  | - - - A - - - | - - S S S - - | - A S S S A - |
| Front | - - - B - - - | - - - A - - - | - - A A A - - |

| | Layer 7 | Layer 8 | Layer 9 |
| --- | --- | --- | --- |
| Back | - - - A - - - | - - - B - - - | - - - B - - - |
|  | - - S S S - - | - - - A - - - | - - - - - - - |
|  | - S S S S S - | - - S S S - - | - - - A - - - |
|  | A S S S S S A | B A S S S A B | B - A - A - B |
|  | - S S S S S - | - - S S S - - | - - - A - - - |
|  | - - S S S - - | - - - A - - - | - - - - - - - |
| Front | - - - A - - - | - - - B - - - | - - - B - - - |

| | Layer 10 | Layer 11 |
| --- | --- | --- |
| Back | - - - A - - - | - - A A A - - |
|  | - - A B A - - | - A A A A A - |
|  | - A B A B A - | A A A A A A A |
|  | A B A A A B A | A A A A A A A |
|  | - A B A B A - | A A A A A A A |
|  | - - A B A - - | - A A A A A - |
| Front | - - - A - - - | - - A A A - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | That many times the EU, from the same fuel |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_4:14" />
