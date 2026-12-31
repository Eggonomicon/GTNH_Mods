---
item_ids:
  - valiertweaks:grand_machine:14
navigation:
  title: "Stellar Neutron Activator"
  parent: grand.md
  icon: valiertweaks:grand_machine:14
  position: 14
---

# Stellar Neutron Activator

<FloatingImage src="/pictures/stellar_neutron_activator.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:14" />
</GameScene>

Naquadah fuel, thorium and plutonium 241 need neutrons of just the right energy. GregTech's activator has you tune a tower of pipes to hit it.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. This one tunes itself. Give it the items and fluids that NEI shows, and it makes neutrons of the energy the recipe asks for.
2. Neutrons cost EU: 16 EU a tick for each MeV, 1,920 at least.
3. It works on 24 at once at IV.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 8 | 12 | 16 | 20 | 24 | 28 | 32 | 36 |

One recipe takes 50% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- **Needs EU**: high energies are expensive. Look at the voltage first, then at the cable.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 18 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 6 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | B - - - - B | B - - - - B |
|  | A A A A A A | B - S S - B | B - S S - B |
|  | A A A A A A | - - S S - - | - - S S - - |
| Front | A A C A A A | - - - - - - | - - - - - - |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | B - - - - B | B - - - - B | - - - - - - |
|  | B - S S - B | B B S S B B | - - S S - - |
|  | - - S S - - | - - S S - - | - - S S - - |
| Front | - - - - - - | - - - - - - | - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:14" />
