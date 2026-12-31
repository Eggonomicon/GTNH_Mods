---
item_ids:
  - valiertweaks:grand_machine_2:4
navigation:
  title: "Thaumic Heat Exchanger"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:4
  position: 20
---

# Thaumic Heat Exchanger

<FloatingImage src="/pictures/thaumic_heat_exchanger.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:4" />
</GameScene>

Reactors, plasma and lava make heat. Turbines want steam. GregTech's heat exchanger joins the two, and explodes if the water stops.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Bring a hot fluid: **lava**, hot coolant, molten salt. And **distilled water**, 1 L for each 160 L of steam.
2. **Steam** gives steam. **Superheated** gives superheated steam, for the turbines that take it.
3. It uses no EU. Magic makes up to half more steam of the same heat.
4. The cooled fluid comes out too. Send coolant back to the reactor. Lava comes out as pahoehoe lava.

## When it stops

- **No water**: it waits. It **never** explodes.
- Distilled water, not plain water.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | - - - - - - | - - - - - - |
|  | A A A A A A | B S S S S B | B S S S S B |
|  | A A A A A A | - S S S S - | - S S S S - |
| Front | A A C A A A | - - - - - - | - - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | - - - - - - | - - - - - - |
|  | B S S S S B | B B B B B B |
|  | - S S S S - | - - - - - - |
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

<RecipesFor id="valiertweaks:grand_machine_2:4" />
