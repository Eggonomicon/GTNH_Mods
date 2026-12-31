---
item_ids:
  - valiertweaks:grand_machine_2:7
navigation:
  title: "Celestial Beam Line"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:7
  position: 23
---

# Celestial Beam Line

<FloatingImage src="/pictures/celestial_beam_line.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:7" />
</GameScene>

Masks and wafers of the last circuits are printed by particles. GregTech wants a source, accelerators, a synchrotron and a target chamber, in one straight line and all tuned to each other.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. This is all four. It makes the beam that the mask asks for by itself.
2. Put a **mask** in and feed the **wafers**. NEI shows them on the Target Chamber page.
3. A mask lasts as many wafers as in GregTech's. The machine remembers how many are left when you take the wafers away.
4. Print one kind of chip per machine.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 8 | 12 | 16 | 20 | 24 | 28 | 32 | 36 |

One recipe takes 50% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- The mask seems gone: it is in the beam. It is used up over many wafers, and the menu counts them.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 25 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 3 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 45 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 4 deep and 4 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A A H A | S S S - S S - | S S S - S S - |
|  | A A A A A A A | S S S - S S B | S S S - S S B |
|  | A A A A A A A | S S S - S S - | S S S - S S - |
| Front | A A A C A A A | - - - - - - - | - - - - - - - |

| | Layer 4 |
| --- | --- |
| Back | S S S - S S - |
|  | S S S - S S B |
|  | S S S - S S - |
| Front | - - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:7" />
