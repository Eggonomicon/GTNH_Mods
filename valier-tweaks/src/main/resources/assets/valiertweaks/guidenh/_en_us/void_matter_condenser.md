---
item_ids:
  - valiertweaks:grand_machine:15
navigation:
  title: "Void Matter Condenser"
  parent: grand.md
  icon: valiertweaks:grand_machine:15
  position: 15
---

# Void Matter Condenser

<FloatingImage src="/pictures/void_matter_condenser.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:15" />
</GameScene>

An iron singularity is 7,296 blocks of iron. You will need dozens of kinds, and more than one of each.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## A singularity

1. Build it, fit the voltage core NEI asks for, and choose **Condense**. Leave the circuit at **0** and the input slots empty.
2. Name the barrel with the blocks in **Items from**. Name another barrel, with room for the singularity, in **Items to**. One name each. Both barrels must belong to your team.
3. The machine takes the blocks straight out of the barrel, all **7,296** at once if they are there. If not, it takes what there is and waits for the rest.
4. The singularity lands in the second barrel, and the next one starts.

Right-click with an empty hand to see how many blocks it has. **Sneak and right-click** with an empty hand to cancel: the blocks go back to their barrel.

It makes everything NEI lists for one kind of block or item. What needs a **black hole** still needs GregTech's own machine.

## Compress, and small orders

**Compress** runs plain compressor recipes, by the stack. Small condenser recipes run from the input slots too. For both, clear at least one of the two barrel names.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 |

One recipe takes 18% of the time and 70% of the EU a tick that NEI shows.

## When it stops

- A barrel's name is spelled differently, or the barrel isn't your team's.
- Something lies in an input slot or tank, or the circuit isn't 0.
- The second barrel is full.
- The blocks are of another kind than those it began with.
- It was broken while the first barrel was full: put it back in the same place, make room and cancel once more. The blocks are kept until then.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 2 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 6 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | B - - - - B | B - - - - B |
|  | A A A A A A | B S S S S B | B S S S S B |
|  | A A A A A A | - S S S S - | - S S S S - |
| Front | A A C A A A | B - - - - B | B - - - - B |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | B - - - - B | B - - - - B | - - - - - - |
|  | B S S S S B | B S S S S B | - - G G - - |
|  | - S S S S - | - S S S S - | - - - - - - |
| Front | B - - - - B | B B B B B B | - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:15" />
