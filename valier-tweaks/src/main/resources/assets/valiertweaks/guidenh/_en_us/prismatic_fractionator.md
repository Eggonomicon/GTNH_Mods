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

<FloatingImage src="/pictures/prismatic_fractionator.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:6" />
</GameScene>

Oil is no use raw. A distillation tower splits it into everything at once, and GregTech's needs an output hatch on the right floor for each. This one routes products through shared ports.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. **Tower** runs distillation tower recipes: charcoal byproducts, coal tar, oils, liquid air. **Distillery** makes only one product at a time and picks it by circuit number.
2. Name one fluid barrel for each product in **Fluid to**. It has twelve tanks for them.
3. At HV it runs 80 at once.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 40 | 60 | 80 | 100 | 120 | 140 | 160 | 180 |

One recipe takes 33% of the time and 80% of the EU a tick that NEI shows.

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
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:6" />

## Optional crown tray

Keep the original controller, both service positions and every base block. Use one projector for the base, two for one extra section and three for both. A partial section gives no bonus.

~~~text
FGF
GKG
FGF
~~~

B is casing, F frame, G sight glass and K spindle. Look down at the roof with the controller at the near edge. Centre each 3 by 3 tray on the column, one block back from the front. Stack a second tray directly on the first. At HV the caps are 80, 100 and 120.

Each section adds one quarter of base parallel capacity and one quarter to magical overclock charge drain. Supply enough amps, ingredients and output space. The voltage gate and product set stay the same. The new limit applies when the next job starts.
