---
item_ids:
  - valiertweaks:grand_machine:11
navigation:
  title: "Alchemical Dissolution Tank"
  parent: grand.md
  icon: valiertweaks:grand_machine:11
  position: 11
---

# Alchemical Dissolution Tank

<FloatingImage src="/pictures/alchemical_dissolution_tank.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:11" />
</GameScene>

Lanthanides are what stand between you and the better circuits. Their line thins rare earth mud with water, saltpeter and acid, in just the right amounts.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. GregTech's tank watches the ratio of two fluids and voids the batch if it is off. This one measures by itself.
2. Bring both fluids, and the saltpeter where it is asked for. NEI shows them on GregTech's Dissolution Tank page. Set its circuit number.
3. Send the solution on to your **Prismatic Fractionator** or an **Arcane Reactor**.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 |

One recipe takes 40% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- It keeps what it can't use yet. If it stops, look which of the two fluids ran out.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 27 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 4 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | B G G G B | B G G G B |
|  | A A A A A | B G G G B | B G G G B |
|  | A A A A A | - G G G - | - G G G - |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 |
| --- | --- |
| Back | B G G G B |
|  | B G G G B |
|  | - G G G - |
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

<RecipesFor id="valiertweaks:grand_machine:11" />
