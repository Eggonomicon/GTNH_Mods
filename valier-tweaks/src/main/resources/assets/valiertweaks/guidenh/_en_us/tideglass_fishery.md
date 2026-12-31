---
item_ids:
  - valiertweaks:grand_machine_5:5
navigation:
  title: "Tideglass Fishery"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:5
  position: 111
---

# Tideglass Fishery

<FloatingImage src="/pictures/tideglass_fishery.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:5" />
</GameScene>

Fish, junk and treasure, without rod or bait.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Pour the water by hand: see **Inside** below.
2. Fit an **LV** [Voltage Core](voltage_cores.md) or better.
3. Set the circuit: 14 for fish, 15 for junk, 16 for treasure.
4. Take the catch out of any side.

The whole story, step by step: [Tideglass Fishery](fishing.md).

## When it stops

- A block of the ring isn't still water.
- Something stands above the middle hatch at the back.
- Something lies in the input slots.
- The catch has no room.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 166 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 5 | Any [hatch](grand_hatches.md) |

And one controller. It is 9 wide, 9 deep and 4 high.

## Inside

Forty blocks of still water in layer 2. The layer shows their places as **O**.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing, **O** you place this by hand.

| | Layer 1 | Layer 2 |
| --- | --- | --- |
| Back | A A A A A A A A A | A A A A A A A A A |
|  | A A A A A A A A A | A O O O O O O O A |
|  | A A A A A A A A A | A O O O O O O O A |
|  | A A A A A A A A A | A O O A A A O O A |
|  | A A A A A A A A A | A O O A A A O O A |
|  | A A A A A A A A A | A O O A A A O O A |
|  | A A A A A A A A A | A O O O O O O O A |
|  | A A A A A A A A A | A O O O O O O O A |
| Front | A A A A C A A A A | A A A A A A A A A |

| | Layer 3 | Layer 4 |
| --- | --- | --- |
| Back | A A H H H H H A A | - - - - - - - - - |
|  | A - - - - - - - A | - - - - - - - - - |
|  | A - - B B B - - A | - - - S S S - - - |
|  | A - B A A A B - A | - - S A A A S - - |
|  | A - B A A A B - A | - - S A A A S - - |
|  | A - B A A A B - A | - - S A A A S - - |
|  | A - - B B B - - A | - - - S S S - - - |
|  | A - - - - - - - A | - - - - - - - - - |
| Front | A A A A A A A A A | - - - - - - - - - |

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

<RecipesFor id="valiertweaks:grand_machine_5:5" />
