---
item_ids:
  - valiertweaks:grand_machine:0
navigation:
  title: "Arcane Vacuum Sifter"
  parent: grand.md
  icon: valiertweaks:grand_machine:0
  position: 0
---

# Arcane Vacuum Sifter

<FloatingImage src="/pictures/arcane_vacuum_sifter.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:0" />
</GameScene>

Purified ore holds gems that a macerator grinds to dust. A sifter shakes them out whole, exquisite ones included. The recipes are long, so it does many at once.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Send **purified crushed ore** in: by pipe, by hopper, or from the barrel your **Arcane Alchemical Washer** fills. It takes any sifting recipe, no circuit needed.
2. At HV it sifts 32 at once, in a sixth of the time.
3. Name a barrel for every gem grade in **Items to**. The gems have a chance each, so sift stacks, not pieces.
4. Overclock it with magic. x2 makes each chance 1.5 times as good, x3 twice, x4 three times. This is the machine where that pays most.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 |

One recipe takes 16% of the time and 70% of the EU a tick that NEI shows.

## When it stops

- **Output full**: a sifter gives up to nine different things. Every one of them needs a place to go.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 18 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 4 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | B - - - B | B - - - B |
|  | A A A A A | B S S S B | B S S S B |
|  | A A A A A | - S S S - | - S S S - |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 |
| --- | --- |
| Back | B - - - B |
|  | B S S S B |
|  | - S S S - |
| Front | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:0" />
