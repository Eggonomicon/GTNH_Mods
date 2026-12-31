---
item_ids:
  - valiertweaks:grand_machine_3:13
navigation:
  title: "Lumen Component Line"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:13
  position: 87
---

# Lumen Component Line

<FloatingImage src="/pictures/lumen_component_line.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:13" />
</GameScene>

Motors, pumps, robot arms and the rest, 64 in one go.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fill the inside before you close the roof. See below.
2. Fit the [Voltage Core](voltage_cores.md) the recipe asks for.
3. Give it the parts NEI lists. From IV on a circuit picks the kind: 1 motor, 2 piston, 3 pump, 4 robot arm, 5 conveyor, 6 emitter, 7 sensor, 8 field generator.
4. With more parts it makes several batches at once.

The whole story, step by step: [Components and patterns](components.md).

## When it stops

- **Better casings** are needed for a higher tier. Each tier above the recipe's halves the time.
- It checks the inside every two seconds.
- Set the program first. Count parts in the left and middle trays together (18 slots) and check all eight fluid inlets. Leave the right tray clear for output.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 68 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 38 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 51 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 5 high.

## Inside

The **-** places are three layers of 5x5. Left and right column: UV or better glass, 30 in all, one kind. The rest: **component assembly line casings** of one tier, 43 in all. On the top one of the three, the two beside the middle of the back row are **iridium casings**.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A A H H A A | B A G G G A B | B A G G G A B |
|  | A A A A A A A | G - - - - - G | G - - - - - G |
|  | A A A A A A A | B - - - - - B | B - - - - - B |
|  | A A A A A A A | G - - - - - G | G - - - - - G |
|  | A A A A A A A | B - - - - - B | B - - - - - B |
|  | A A A A A A A | G - - - - - G | G - - - - - G |
| Front | A A A C A A A | B A G G G A B | B A G G G A B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B A G G G A B | B A A A A A B |
|  | G - - - - - G | G S B G B S G |
|  | B - - - - - B | G S B G B S G |
|  | G - - - - - G | G S B G B S G |
|  | B - - - - - B | G S B G B S G |
|  | G - - - - - G | G S B G B S G |
| Front | B A G G G A B | B A A A A A B |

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

<RecipesFor id="valiertweaks:grand_machine_3:13" />
