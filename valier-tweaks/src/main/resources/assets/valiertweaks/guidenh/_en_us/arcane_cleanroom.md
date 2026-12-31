---
item_ids:
  - valiertweaks:grand_machine_2:0
navigation:
  title: "Arcane Cleanroom"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:0
  position: 16
---

# Arcane Cleanroom

<FloatingImage src="/pictures/arcane_cleanroom.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:0" />
</GameScene>

GregTech's cleanroom is a sealed hall of plascrete, filters, one door and an hour of looking for the leak. This one is a machine.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Build it, give it EU, and every GregTech single block and every Valier machine near it counts as being in a **clean room**.
2. It reaches 12 blocks each way at LV and 4 more with each **Voltage Core**, up to 48. Magic adds to it.
3. There are no walls. Pipes, cables and players may come and go.
4. The menu says how many machines it keeps clean.

## When it stops

- The power goes, and so does the clean air. Give it a buffer.
- It doesn't make low gravity. Some wafers still want a space station.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 5 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | B - - - B | B - - - B |
|  | A A A A A | - - - - - | - - - - - |
|  | A A A A A | - - - - - | - - - - - |
| Front | A A C A A | B G - G B | B G - G B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B B B B B | - - S - - |
|  | - - B - - | - - G - - |
|  | - - B - - | - - - - - |
| Front | B B B B B | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:0" />
