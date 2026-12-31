---
item_ids:
  - valiertweaks:grand_machine:3
navigation:
  title: "Magical Fluid Shaper"
  parent: grand.md
  icon: valiertweaks:grand_machine:3
  position: 3
---

# Magical Fluid Shaper

<FloatingImage src="/pictures/magical_fluid_shaper.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:3" />
</GameScene>

Extruders make pipes, casings, rods and bolts out of plain ingots, and fluid extractors melt things down again. This tower does both by the hundred.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. **Extrude**: put one **extruder shape** in a slot. It stays. Then feed ingots.
2. One shape at a time makes a clean line. With tags, name only the barrel of the ingot you want pressed.
3. **Melt** gives molten metal, glass and more from items. Send it to a fluid barrel in **Fluid to**, or straight on to a **Thaumic Solidification Chamber**.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 |

One recipe takes 30% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- **Nothing to do** in Extrude: the shape is missing, or there are fewer ingots than the shape needs.
- Two shapes in it at once: it uses the first that fits.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 35 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | - - - - - | - - - - - |
|  | A A A A A | G G G G G | G G G G G |
|  | A A A A A | G G G G G | G G G G G |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | - - - - - | - - - - - |
|  | G G S G G | - G G G - |
|  | G G G G G | - G G G - |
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

<RecipesFor id="valiertweaks:grand_machine:3" />
