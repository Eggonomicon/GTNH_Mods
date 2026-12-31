---
item_ids:
  - valiertweaks:grand_machine:9
navigation:
  title: "Arcane Molecular Assembler"
  parent: grand.md
  icon: valiertweaks:grand_machine:9
  position: 9
---

# Arcane Molecular Assembler

<FloatingImage src="/pictures/arcane_molecular_assembler.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:9" />
</GameScene>

Some things are crafted at a table, thousands of times: tubes, casings, cables, hulls. An ME network can do it, one molecular assembler at a time.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Put up to six things to make in the **Make** row, by hand or dragged from NEI.
2. Feed the parts, or name their barrels in **Items from**. It only takes what those recipes need.
3. It makes the first thing it has the parts for. Put parts before what is made of them, and it does the whole chain by itself.
4. At EV it crafts 160 at a time.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 64 | 96 | 128 | 160 | 192 | 224 | 256 | 288 |

One recipe takes 50% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- Tools such as hammers and files stay in it and wear down. Send a spare with them.
- **Lacks** names the first part it is missing.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 6 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | - - - - - | - - - - - |
|  | A A A A A | B - S - B | B - S - B |
|  | A A A A A | - - S - - | - - S - - |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | - - - - - | - - - - - |
|  | B - S - B | B B B B B |
|  | - - S - - | B B B B B |
| Front | - - - - - | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:9" />
