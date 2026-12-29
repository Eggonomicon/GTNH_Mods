---
item_ids:
  - valiertweaks:grand_machine:6
navigation:
  title: "Prismatic Fractionator"
  parent: grand.md
  icon: valiertweaks:grand_machine:6
  position: 6
---

# Prismatic Fractionator

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:6" />
</GameScene>

Oil is no use raw. A distillation tower splits it into everything at once, and GregTech's needs an output hatch on the right floor for each. This one has no floors.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. **Tower** runs distillation tower recipes: charcoal byproducts, crude oil, fermented biomass, liquid air. **Distillery** makes only one product at a time and picks it by circuit number.
2. Name one fluid barrel for each product in **Fluid to**. It has twelve tanks for them.
3. At HV it runs 80 at once.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Recipes at once | 40 | 60 | 80 | 100 | 120 | 140 | 160 | 180 |

One recipe takes 33% of the time and 80% of the EU a tick that GregTech lists.

## When it stops

- **Output full**: one product has nowhere to go. All of them stop for it. Send what you don't need to a fluid barrel set to **Void overflow**.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 50 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 7 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **G** Arcane Sight Frame, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | - G G G - | - G G G - |
|  | A A A A A | - G G G G | - G G G G |
|  | A A A A A | - G G G - | - G G G - |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | - G G G - | - G G G - | - G G G - |
|  | - G G G G | - G G G - | - G G G - |
|  | - G G G - | - G G G - | - G G G - |
| Front | - - - - - | - - - - - | - - - - - |

| | Layer 7 |
| --- | --- |
| Back | - - G - - |
|  | - - G - - |
|  | - - - - - |
| Front | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:6" />
