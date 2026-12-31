---
item_ids:
  - valiertweaks:grand_machine_3:2
navigation:
  title: "Lapidary Works"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:2
  position: 76
---

# Lapidary Works

<FloatingImage src="/pictures/lapidary_works.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:2" />
</GameScene>

A whole ore line in one machine: crushed, washed, heated, spun and sifted.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **EV** [Voltage Core](voltage_cores.md) or better.
2. Choose the route on the menu. [Ore and byproducts](ore.md) says what each one does.
3. Give it ore, and the wash fluid if the route has one.
4. Leave room for the byproducts.

The whole story, step by step: [Ore and byproducts](ore.md).

| Core | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- |
| At once | 320 | 384 | 448 | 512 | 576 |

One recipe takes 20% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- What does not fit outside is held back, and it waits. Nothing is lost.
- A route with a step that ore has no recipe for does not start.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 58 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 26 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 27 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 26 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 7 deep and 4 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A H H A | B G A G B | B G A G B |
|  | A A A A A | G S S S G | G B S B G |
|  | A A A A A | A S S S A | A S S S A |
|  | A A A A A | G S S S G | G B S B G |
|  | A A A A A | A S S S A | A S S S A |
|  | A A A A A | G S S S G | G B S B G |
| Front | A A C A A | B G A G B | B G A G B |

| | Layer 4 |
| --- | --- |
| Back | A A B A A |
|  | A B G B A |
|  | B G S G B |
|  | A B G B A |
|  | B G S G B |
|  | A B G B A |
| Front | A A B A A |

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

<RecipesFor id="valiertweaks:grand_machine_3:2" />
