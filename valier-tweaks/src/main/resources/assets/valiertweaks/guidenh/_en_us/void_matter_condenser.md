---
item_ids:
  - valiertweaks:grand_machine:15
navigation:
  title: "Void Matter Condenser"
  parent: grand.md
  icon: valiertweaks:grand_machine:15
  position: 15
---

# Void Matter Condenser

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:15" />
</GameScene>

Neutronium and singularities take thousands of blocks each. A compressor that does one item an hour is a poor thing to hang the endgame on.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. **Condense** runs neutronium compressor recipes: singularities and eternal matter.
2. **Compress** runs plain compressor recipes, by the stack.
3. Name the block barrel in **Items from**. A singularity needs far more than one slot holds, and the machine draws from the barrel until it has enough.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Recipes at once | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 |

One recipe takes 18% of the time and 70% of the EU a tick that GregTech lists.

## When it stops

- It keeps what it has so far and waits. Nothing is lost when the barrel runs dry.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 2 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 6 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | B - - - - B | B - - - - B |
|  | A A A A A A | B S S S S B | B S S S S B |
|  | A A A A A A | - S S S S - | - S S S S - |
| Front | A A C A A A | B - - - - B | B - - - - B |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | B - - - - B | B - - - - B | - - - - - - |
|  | B S S S S B | B S S S S B | - - G G - - |
|  | - S S S S - | - S S S S - | - - - - - - |
| Front | B - - - - B | B B B B B B | - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:15" />
