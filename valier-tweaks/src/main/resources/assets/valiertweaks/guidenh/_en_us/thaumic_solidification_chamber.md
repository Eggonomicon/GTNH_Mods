---
item_ids:
  - valiertweaks:grand_machine:8
navigation:
  title: "Thaumic Solidification Chamber"
  parent: grand.md
  icon: valiertweaks:grand_machine:8
  position: 8
---

# Thaumic Solidification Chamber

<FloatingImage src="/pictures/thaumic_solidification_chamber.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:8" />
</GameScene>

Plates, rods, gears and circuits parts poured straight from molten metal skip a bender, a lathe and a lot of waiting.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Put one **mold** in a slot. It stays.
2. Bring molten metal by pipe or from a fluid barrel in **Fluid from**.
3. It casts 100 at once at EV.
4. Pair it with a **Magical Fluid Shaper** on Melt, and scrap parts turn into the parts you need.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 40 | 60 | 80 | 100 | 120 | 140 | 160 | 180 |

One recipe takes 30% of the time and 75% of the EU a tick that NEI shows.

## When it stops

- Two metals in the tanks: it casts the first it can. Use one chamber for each metal you cast all day.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 18 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | B - - - B | B - - - B |
|  | A A A A A | B S S S B | B S S S B |
|  | A A A A A | - S S S - | - S S S - |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B - - - B | - - - - - |
|  | B S S S B | B B G B B |
|  | - S S S - | - - - - - |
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

<RecipesFor id="valiertweaks:grand_machine:8" />
