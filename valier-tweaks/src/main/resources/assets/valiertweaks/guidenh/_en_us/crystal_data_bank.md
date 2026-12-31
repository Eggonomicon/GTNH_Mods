---
item_ids:
  - valiertweaks:grand_machine_2:5
navigation:
  title: "Crystal Data Bank"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:5
  position: 21
---

# Crystal Data Bank

<FloatingImage src="/pictures/crystal_data_bank.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:5" />
</GameScene>

Each assembly line needs the data stick of what it makes. With three lines and forty recipes that is a lot of walking about with sticks.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. **Store**: put data sticks in. It reads each and gives it back.
2. Put a **Wireless Data Reception Hatch** on your assembly lines. They can now make everything the bank knows, wherever they stand.
3. It holds 32 recipes for each tier of its **Voltage Core**.
4. **Forget**: the same stick again takes its recipe out.

## When it stops

- Without EU it sends nothing, and the lines stop. Give it a cable of its own.
- It is for the one who placed it and their team.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 6 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | B - - - B | B - - - B |
|  | A A A A A | B S S S B | B S S S B |
|  | A A A A A | - S S S - | - S S S - |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | B - - - B | B - - - B | - - - - - |
|  | B S S S B | B S S S B | - - G - - |
|  | - S S S - | - S S S - | - - - - - |
| Front | - - - - - | - - - - - | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:5" />
