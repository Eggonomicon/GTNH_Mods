---
item_ids:
  - valiertweaks:grand_machine:2
navigation:
  title: "Enchanted Brewery"
  parent: grand.md
  icon: valiertweaks:grand_machine:2
  position: 2
---

# Enchanted Brewery

<FloatingImage src="/pictures/enchanted_brewery.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:2" />
</GameScene>

Brewing, fermenting and heating are the slow steps of oil, fertilizer and potion lines. One brewery does the work of 64 single blocks at HV.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Choose a **Mode**. **Brew** makes biomass, lubricant and seed oils out of an item and a fluid. **Ferment** turns biomass to fermented biomass. **Heat** warms a fluid with nothing added: steam, frying oil, and at IV superheated steam.
2. Give it the fluid by pipe or from a fluid barrel in **Fluid from**, and the item from a barrel in **Items from**.
3. Two breweries in a row, one on Brew and one on Ferment, make a whole biomass line out of plant balls and water.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 32 | 48 | 64 | 80 | 96 | 112 | 128 | 144 |

One recipe takes 40% of the time and 70% of the EU a tick that NEI shows.

## When it stops

- Several recipes use the same fluid. Set the **circuit number** in its menu if NEI shows one.
- Ferment is slow by nature. Overclock this one first.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 6 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | - - - - - - | - - - - - - |
|  | A A A A A A | G G G G G G | G G G G G G |
|  | A A A A A A | G G G G G G | G G G G G G |
| Front | A A C A A A | - - - - - - | - - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | - - - - - - | - - - - - - |
|  | G G G G G G | - - G G - - |
|  | B B B B B B | - - - - - - |
| Front | - - - - - - | - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:2" />
