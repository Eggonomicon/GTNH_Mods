---
item_ids:
  - valiertweaks:grand_machine:1
navigation:
  title: "Alchemical Dissection Apparatus"
  parent: grand.md
  icon: valiertweaks:grand_machine:1
  position: 1
---

# Alchemical Dissection Apparatus

<FloatingImage src="/pictures/alchemical_dissection_apparatus.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:1" />
</GameScene>

Rubber, resin, dyes, plant oils and what is locked in crates: taking things apart is dull, and you need thousands of them.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. The **Mode** button chooses. **Extract** runs GregTech's extractor recipes. **Unpack** opens crates, cell blocks, and takes the insulation off cables.
2. Extract: name your **Sticky Resin** barrel in **Items from** and your raw rubber barrel in **Items to**. That settles rubber for good.
3. It does 64 at once at HV.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 32 | 48 | 64 | 80 | 96 | 112 | 128 | 144 |

One recipe takes 30% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- **Nothing to do** with items in it: it is in the other mode.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **G** Arcane Sight Frame, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | - - G G - - | - - G G - - |
|  | A A A A A A | G G G G G G | G G G G G G |
|  | A A A A A A | - - G G - - | - - G G - - |
| Front | A A C A A A | - - - - - - | - - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | - - G G - - | - - G G - - |
|  | G G G G G G | - - G G - - |
|  | - - G G - - | - - G G - - |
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

<RecipesFor id="valiertweaks:grand_machine:1" />
