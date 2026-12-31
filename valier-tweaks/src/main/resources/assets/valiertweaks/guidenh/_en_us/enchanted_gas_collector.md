---
item_ids:
  - valiertweaks:grand_machine_2:3
navigation:
  title: "Enchanted Gas Collector"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:3
  position: 19
---

# Enchanted Gas Collector

<FloatingImage src="/pictures/enchanted_gas_collector.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:3" />
</GameScene>

Nitrogen, oxygen, argon and the noble gases are all in the air. You only need a lot of air.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Give it EU. That is all it wants. It takes in 80,000 L a second at HV, and twice that with each tier.
2. It gives **air** in the Overworld, **nether air** in the Nether and **toxic air** in the Everglades.
3. A centrifuge splits air into **nitrogen** and **oxygen**. For the noble gases, make it **liquid air** in a **Runic Cryogenic Condenser** and send that to a **Prismatic Fractionator**.

## When it stops

- **Output full** means it is ahead of you. That is good. It uses no power while it waits.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 40 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **G** Arcane Sight Frame, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | - - - - - - | - - - - - - |
|  | A A A A A A | G G G G G G | G G G G G G |
|  | A A A A A A | G G G G G G | G G G G G G |
| Front | A A C A A A | - - - - - - | - - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | - - - - - - | - - - - - - |
|  | G G G G G G | - - G G - - |
|  | G G G G G G | - - G G - - |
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

<RecipesFor id="valiertweaks:grand_machine_2:3" />
