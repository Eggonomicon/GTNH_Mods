---
item_ids:
  - valiertweaks:grand_machine:10
navigation:
  title: "Astral Material Scanner"
  parent: grand.md
  icon: valiertweaks:grand_machine:10
  position: 10
---

# Astral Material Scanner

<FloatingImage src="/pictures/astral_material_scanner.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:10" />
</GameScene>

Replication wants elements on data orbs. Bees and crops want scanning. So do the ore samples of your drills. One scanner does them in stacks.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. An element in, with an empty **data orb**: out comes an orb that a **Replicator** can use.
2. An assembly line item in, with an empty **data stick**: its research. Copies are made the same way.
3. Bees, saplings and seeds need a little **honey** in the tank.
4. Send copies to a **Crystal Data Bank** and every assembly line of yours can read them.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 |

One recipe takes 30% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- Assembly line research needs the voltage of the item. Give it a better **Voltage Core**.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 6 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 4 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | - - - - - | - - - - - |
|  | A A A A A | B S S S B | B S S S B |
|  | A A A A A | - S S S - | - S S S - |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | - - - - - | - - - - - |
|  | B S S S B | - S S S - |
|  | - S S S - | - S S S - |
| Front | - - - - - | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:10" />
