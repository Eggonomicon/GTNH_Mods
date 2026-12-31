---
item_ids:
  - valiertweaks:grand_machine:4
navigation:
  title: "Runic Polarizer"
  parent: grand.md
  icon: valiertweaks:grand_machine:4
  position: 4
---

# Runic Polarizer

<FloatingImage src="/pictures/runic_polarizer.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:4" />
</GameScene>

Every motor in the game starts with a magnetic rod, and every rare earth line ends at a magnetic separator. Here both are one machine.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. **Polarize** makes rods, ingots and dusts magnetic. At EV it does 120 at once.
2. **Separate** pulls iron and neodymium out of purified ore dust and sluice sand. Those are chances, so overclock it with magic.
3. For motors: name the steel rod barrel in **Items from** and send the magnetic rods to the barrel that feeds your assembler.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 48 | 72 | 96 | 120 | 144 | 168 | 192 | 216 |

One recipe takes 40% of the time and 60% of the EU a tick that NEI shows.

## When it stops

- Neodymium rods want HV and samarium rods EV. Give it the **Voltage Core** to match.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 12 | Nothing |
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
|  | B S S S B | - - G - - |
|  | - S S S - | - - - - - |
| Front | - - - - - | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## The Field settings

With GregTech's Magnetic Flux Exhibitor built in, it does more at once. It needs an EV core. Put the parts into the lower input places, and leave them there:

| Place | Part |
| --- | --- |
| 6 | Twelve glass blocks of one kind |
| 7 | One electromagnet housing |
| 8 | One electromagnet: iron adds 8 jobs at once, steel 24, neodymium 48, samarium 96, tengam 256 |
| 9 | The Magnetic Flux Exhibitor |

**Field Polarize** and **Field Separate** do what Polarize and Separate do. Stock goes into places 1 to 5; pipes and tags fill only those. The parts are never used up.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:4" />
