---
item_ids:
  - valiertweaks:grand_machine:5
navigation:
  title: "Runic Laser Engraver"
  parent: grand.md
  icon: valiertweaks:grand_machine:5
  position: 5
---

# Runic Laser Engraver

<FloatingImage src="/pictures/runic_laser_engraver.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:5" />
</GameScene>

Wafers are what every circuit after HV waits for. An engraver line that keeps up with them would fill a hall of single blocks.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Put the **lens** of the right colour in one slot. It is never used up.
2. Feed the wafers, and **purified water** too if the recipe asks for it.
3. Better wafers need a **cleanroom**. Put the machine near an **Arcane Cleanroom**, or in GregTech's own.
4. Build one engraver for each lens you use a lot. A machine that never changes its lens never waits.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 |

One recipe takes 28% of the time and 75% of the EU a tick that NEI shows.

## When it stops

- **Needs a cleanroom**: the recipe does, and there is none round it.
- **Nothing to do**: NEI shows the colour of the lens. Any lens of that colour does.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 14 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | B - - - B | B - - - B |
|  | A A A A A | - S S S - | - - - - - |
|  | A A A A A | B S S S B | B - - - B |
| Front | A A C A A | - S S S - | - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B - - - B | - - - - - |
|  | - - - - - | - - - - - |
|  | B B S B B | - - G - - |
| Front | - - - - - | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Focus, its second setting

With GregTech's best engraver built in, it does more at once. It needs an EV core. Put the parts into the lower input places, and leave them there:

| Place | Part |
| --- | --- |
| 6 | One laser plate |
| 7 | Three glass blocks, at least as good as the laser source |
| 8 | One laser source hatch, IV or better. A 256 A one adds 12 jobs at once, a stronger one more |
| 9 | The Hyper-Intensity Laser Engraver |

Then choose **Focus** in its menu. Stock and lens go into places 1 to 5; pipes and tags fill only those. The machine never uses the parts up. If you take one out during a job, the job waits until it is back.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:5" />
