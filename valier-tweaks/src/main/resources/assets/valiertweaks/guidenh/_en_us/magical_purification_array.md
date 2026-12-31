---
item_ids:
  - valiertweaks:grand_machine_2:6
navigation:
  title: "Magical Purification Array"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:6
  position: 22
---

# Magical Purification Array

<FloatingImage src="/pictures/magical_purification_array.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:6" />
</GameScene>

The best wafers are washed with water purer than anything in nature. GregTech's plant has eight units, and each asks you a riddle every two minutes. Get it wrong and the batch is gone.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. One machine makes one **grade**, chosen by its mode, from the grade before. Grade 1 begins with plain water.
2. Each batch takes one dose, however big it is: a **filter mesh** for grade 1, **ozone** for 2, **polyaluminium chloride** for 3, **sodium hydroxide** and **hydrochloric acid** for 4, **helium plasma** and **super coolant** for 5, **lenses** for 6, **helium**, **super coolant** and **molten neutronium** for 7, **quark catalysts** and **molten infinity** for 8.
3. So let it fill up first. 10,000 L for one dose is a tenth of the cost.
4. Build one array for each grade and join them by tag. 1,000 L gives 900 L of the next.

## When it stops

- A batch **never fails**. If it doesn't start, it is missing its dose.
- Grade 6 uses its lenses again and again. Only the first set costs you.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 29 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 26 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 8 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **G** Arcane Sight Frame, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A A A H A | - - - - - - - - | - - - - - - - - |
|  | A A A A A A A A | G G G G G G G G | G G G G G G G G |
|  | A A A A A A A A | - - - - - - - - | - - - - - - - - |
| Front | A A A C A A A A | - - - - - - - - | - - - - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | - - - - - - - - | - - - - - - - - |
|  | G G G G G G G G | - - - G G - - - |
|  | - - - - - - - - | - - - - - - - - |
| Front | - - - - - - - - | - - - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:6" />
