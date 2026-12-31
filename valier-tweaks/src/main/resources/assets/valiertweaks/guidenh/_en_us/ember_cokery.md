---
item_ids:
  - valiertweaks:grand_machine_2:8
navigation:
  title: "Ember Cokery"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:8
  position: 24
---

# Ember Cokery

<FloatingImage src="/pictures/ember_cokery.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:8" />
</GameScene>

Coke and creosote from coal and wood, with no power at all. One does the work of eight coke ovens.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Give it coal or logs. NEI shows them under the coke oven.
2. It needs no EU. A [Voltage Core](voltage_cores.md) still lets it hold more batches.
3. Take the creosote away by pipe, or name a fluid barrel in **Fluid to**.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 4 | 6 | 8 | 10 | 12 | 14 | 16 | 18 |

One recipe takes 50% of the time.

## When it stops

- **Full** is most often the creosote tank.
- **Unfinished** with every brick in place: something stands in the empty middle.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:5"/> <ItemLink id="valiertweaks:grand_part:5"/> | 23 | Nothing |
| <ItemImage id="valiertweaks:grand_part:7"/> <ItemLink id="valiertweaks:grand_part:7"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 3 wide, 3 deep and 3 high. The middle of the cube stays **empty**: only air. A torch or water in there stops it.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **L** Coke Oven Lining, **T** Kiln Tap.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | L T L | L T L | L L L |
|  | L L L | L - L | L L L |
| Front | L C L | L L L | L L L |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | That many times the speed |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:8" />
