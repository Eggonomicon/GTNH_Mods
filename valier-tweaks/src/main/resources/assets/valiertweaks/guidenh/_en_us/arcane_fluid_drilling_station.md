---
item_ids:
  - valiertweaks:grand_machine_2:2
navigation:
  title: "Arcane Fluid Drilling Station"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:2
  position: 18
---

# Arcane Fluid Drilling Station

<FloatingImage src="/pictures/arcane_fluid_drilling_station.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:2" />
</GameScene>

Oil, natural gas and the fluids of other worlds lie in fields under the ground. This station pumps them with no pipe to lower.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Find a field first. A seismic prospector or the **Astral Material Scanner** shows what lies under a chunk, and how much.
2. Build it there. It pumps 1 chunk at LV, 2 by 2 at MV, 4 by 4 at HV, 8 by 8 from EV on.
3. Name a fluid barrel in **Fluid to**, or lay a pipe from any block to your **Prismatic Fractionator**.

## When it stops

- **Dry**: there is nothing under this chunk, or it has run out. Fields run down as you pump, as they do under GregTech's.
- Fields are 8 by 8 chunks. A station in the middle of one is worth more.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 6 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 45 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 4 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | S S S S S - | S S S S S - |
|  | A A A A A A | S S S S S G | S S S S S G |
|  | A A A A A A | S S S S S G | S S S S S G |
| Front | A A C A A A | - - - - - - | - - - - - - |

| | Layer 4 |
| --- | --- |
| Back | S S S S S - |
|  | S S S S S G |
|  | S S S S S G |
| Front | - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:2" />
