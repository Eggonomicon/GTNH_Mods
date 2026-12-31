---
item_ids:
  - valiertweaks:grand_machine_2:1
navigation:
  title: "Thaumic Ore Drilling Rig"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:1
  position: 17
---

# Thaumic Ore Drilling Rig

<FloatingImage src="/pictures/thaumic_ore_drilling_rig.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:1" />
</GameScene>

A stationary rig scans natural ore below the controller in loaded chunks. It never loads terrain for you.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Prospect a vein. Set up above it, with mining rights at both the rig and the ore. Keep the field loaded.
2. Bring **drilling fluid**, 2,000 mB per ore. With no fluid, budget 8 charge per ore. Leave space for the full result.
3. It mines 6 by 6 chunks at LV, 8 by 8 at HV, 12 by 12 at EV and 18 by 18 from IV on. Each ore comes out crushed, **three times**, with its byproducts.
4. It leaves cobblestone where the ore was, so nothing caves in.
5. Name an ore barrel in **Items to**, or send it all to your **Alchemical Washer**.

## When it stops

- An unloaded chunk waits for a later pass. For ore at a border, load the adjacent chunks too. Check team mining rights and spawn protection if a target is skipped.
- **All chunks are done**: take it down and carry on somewhere else. All its blocks can be used again.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 13 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 27 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 3 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 5 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 7 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | - - - - - | - - - - - |
|  | A - - - A | - B - B - | - B - B - |
|  | A - - - A | - - S - - | - - S - - |
|  | A - - - A | B B B B B | B B - B B |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | - - - - - | - - - - - | - - - - - |
|  | - B - B - | - B - B - | - B G B - |
|  | - - S - - | - - S - - | - - S - - |
|  | - B B B - | - B B B - | - B - B - |
| Front | - - - - - | - - - - - | - - - - - |

| | Layer 7 |
| --- | --- |
| Back | - - - - - |
|  | - - G - - |
|  | - - G - - |
|  | - - - - - |
| Front | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:1" />
