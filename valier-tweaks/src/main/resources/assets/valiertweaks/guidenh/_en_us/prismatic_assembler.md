---
item_ids:
  - valiertweaks:grand_machine_5:2
navigation:
  title: "Prismatic Assembler"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:2
  position: 108
---

# Prismatic Assembler

<FloatingImage src="/pictures/prismatic_assembler.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:2" />
</GameScene>

Precise parts one by one, or ordinary assembler recipes by the hundred.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit the floor, the glass and the roof by hand: see **Inside** below.
2. Fit an **IV** [Voltage Core](voltage_cores.md) or better.
3. Choose Precision or Assembler on the menu.
4. Put the parts in the first nine slots and pipe in the fluids.
5. Take the finished parts out of any side.

The whole story, step by step: [Prismatic Assembler](precision.md).

## When it stops

- A block of the floor, glass or roof is missing or differs from the others.
- The roof's mark is too low for this recipe.
- Something stands between the glass.
- The floor or the core is too weak.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 34 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 3 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 7 | Any [hatch](grand_hatches.md) |

And one controller. It is 9 wide, 5 deep and 5 high.

## Inside

You place these yourself. Row 1 is the front row. Floor and glass fill the middle seven places of their rows, the roof all nine.

| Where | What | How many |
| --- | --- | --- |
| Layer 1, rows 2 to 4 | GregTech machine casings of one tier, IV or better | 21 |
| Layers 2 to 4, rows 2 and 4 | Glass of one kind, EV or better | 42 |
| Layer 5, everything around the three spindles | Electronic Unit Casings of one kind | 42 |

Everything else between the pillars stays empty.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing, **O** you place this by hand.

| | Layer 1 | Layer 2 |
| --- | --- | --- |
| Back | A H H H H H H H A | B - - - - - - - B |
|  | A O O O O O O O A | A O O O O O O O A |
|  | A O O O O O O O A | A - - - - - - - A |
|  | A O O O O O O O A | A O O O O O O O A |
| Front | A A A A C A A A A | B - - - - - - - B |

| | Layer 3 | Layer 4 |
| --- | --- | --- |
| Back | B - - - - - - - B | B - - - - - - - B |
|  | A O O O O O O O A | A O O O O O O O A |
|  | A - - - - - - - A | A - - - - - - - A |
|  | A O O O O O O O A | A O O O O O O O A |
| Front | B - - - - - - - B | B - - - - - - - B |

| | Layer 5 |
| --- | --- |
| Back | O O O O O O O O O |
|  | O O O O O O O O O |
|  | O O O S S S O O O |
|  | O O O O O O O O O |
| Front | O O O O O O O O O |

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

<RecipesFor id="valiertweaks:grand_machine_5:2" />
