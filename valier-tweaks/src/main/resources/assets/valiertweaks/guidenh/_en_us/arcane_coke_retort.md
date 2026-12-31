---
item_ids:
  - valiertweaks:grand_machine_2:11
navigation:
  title: "Arcane Coke Retort"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:11
  position: 27
---

# Arcane Coke Retort

<FloatingImage src="/pictures/arcane_coke_retort.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:11" />
</GameScene>

The industrial coke oven's recipes, 64 at once from the start.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **HV** [Voltage Core](voltage_cores.md) or better.
2. Heating coils go **inside the menu**, not in the walls: one stack of 8, all of one kind, in one input slot. They are never used up. Each better kind saves 2% EU.
3. Pipe the liquids away, or name fluid barrels in **Fluid to**.

| Core | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- |
| At once | 64 | 80 | 96 | 112 | 128 | 144 |

One recipe takes 40% of the time and 75% of the EU a tick that NEI shows.

## When it stops

- **One stack of 8 coils needed**: half stacks and mixed kinds don't count.
- **Full** is most often a tank.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 37 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 14 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 14 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 4 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A H H A | B A G A B | B A G A B |
|  | A A A A A | G S S S G | G S S S G |
|  | A A A A A | G S S S G | G S S S G |
| Front | A A C A A | B G A G B | B G A G B |

| | Layer 4 |
| --- | --- |
| Back | A A A A A |
|  | A B S B A |
|  | A B S B A |
| Front | A A A A A |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2 | Runs at x1 | No more EU a tick |
| x3, x4 | Runs at x1 | No more EU a tick |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:11" />
