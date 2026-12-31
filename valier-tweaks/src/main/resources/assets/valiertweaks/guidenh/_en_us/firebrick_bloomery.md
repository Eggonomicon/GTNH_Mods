---
item_ids:
  - valiertweaks:grand_machine_2:9
navigation:
  title: "Firebrick Bloomery"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:9
  position: 25
---

# Firebrick Bloomery

<FloatingImage src="/pictures/firebrick_bloomery.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:9" />
</GameScene>

Steel before the first blast furnace. One does the work of eight bricked blast furnaces, with no power.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Give it iron and a carbon source, as in the bricked blast furnace's recipes in NEI.
2. It needs no EU. A [Voltage Core](voltage_cores.md) still lets it hold more batches.
3. Ashes come out too. Keep a slot free for them.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 4 | 6 | 8 | 10 | 12 | 14 | 16 | 18 |

One recipe takes 50% of the time.

## When it stops

- **Unfinished** with every brick in place: the shaft isn't clear.
- **Full** can be a single slot of ashes.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:6"/> <ItemLink id="valiertweaks:grand_part:6"/> | 30 | Nothing |
| <ItemImage id="valiertweaks:grand_part:7"/> <ItemLink id="valiertweaks:grand_part:7"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 3 wide, 3 deep and 4 high. The shaft in the middle stays **empty** all the way up, roof included.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **F** Bloomery Firebrick, **T** Kiln Tap.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | F T F | F T F | F F F |
|  | F F F | F - F | F - F |
| Front | F C F | F F F | F F F |

| | Layer 4 |
| --- | --- |
| Back | F F F |
|  | F - F |
| Front | F F F |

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

<RecipesFor id="valiertweaks:grand_machine_2:9" />
