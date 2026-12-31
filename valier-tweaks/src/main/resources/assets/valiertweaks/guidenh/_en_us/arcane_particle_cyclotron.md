---
item_ids:
  - valiertweaks:grand_machine:13
navigation:
  title: "Arcane Particle Cyclotron"
  parent: grand.md
  icon: valiertweaks:grand_machine:13
  position: 13
---

# Arcane Particle Cyclotron

<FloatingImage src="/pictures/arcane_particle_cyclotron.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:13" />
</GameScene>

Ions and quantum anomalies sound like something other people make. They open neutronium, better plasma and the science of the last tiers.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. It runs GT++'s cyclotron recipes, 24 at once at IV.
2. An ion with a charge comes out as + or - by chance, as in GT++'s own.
3. Overclock it with magic: most outputs here are small chances, and magic makes them better.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 8 | 12 | 16 | 20 | 24 | 28 | 32 | 36 |

One recipe takes 40% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- One craft may give nothing at all. That is how the recipe is, not a fault.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 25 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 48 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 6 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 4 deep and 6 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A A H A | - - - - - - - | - - - - - - - |
|  | A A A A A A A | B B B B B - - | B B B B B - - |
|  | A A A A A A A | B B B B B - - | B B B B B - - |
| Front | A A A C A A A | - - - - - - - | - - - - - - - |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | - - - - - - - | - - - - - - - | - - - - - - - |
|  | B B B B S S S | B B B B B - - | B B B B B - - |
|  | B B B B S S S | B B B B B - - | B B B B B - - |
| Front | - - - - - - - | - - - - - - - | - - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:13" />
