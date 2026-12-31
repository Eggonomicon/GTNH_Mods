---
item_ids:
  - valiertweaks:grand_machine_4:3
navigation:
  title: "Aether Harmony Feeder"
  parent: grand.md
  icon: valiertweaks:grand_machine_4:3
  position: 93
---

# Aether Harmony Feeder

<FloatingImage src="/pictures/aether_harmony_feeder.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_4:3" />
</GameScene>

Brings the Eye of Harmony its hydrogen and helium.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **UV** [Voltage Core](voltage_cores.md) or better.
2. Place its controller **7 blocks** in front of the Eye's, at the same height, facing it.
3. Give the Eye two plain input hatches, one for each gas.
4. Pipe hydrogen and helium into the Feeder.

The whole story, step by step: [Aether Harmony Feeder](harmony.md).

## When it stops

- It waits while the Eye runs, and stops when the Eye has enough.
- ME hatches and hatches for several fluids don't work with it.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 72 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 34 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 75 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 61 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A A H H A A | B G A G A G B | B G G G G G B |
|  | A A A A A A A | G B S S S B G | G S S S S S G |
|  | A A A A A A A | A S G G G S A | G S S S S S G |
|  | A A A A A A A | G S G S G S G | G S S S S S G |
|  | A A A A A A A | A S G G G S A | G S S S S S G |
|  | A A A A A A A | G B S S S B G | G S S S S S G |
| Front | A A A C A A A | B G A G A G B | B G G G G G B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B A A A A A B | B G A G A G B |
|  | G S B G B S G | G B S S S B G |
|  | G S B G B S G | A S G G G S A |
|  | G S B G B S G | G S G S G S G |
|  | G S B G B S G | A S G G G S A |
|  | G S B G B S G | G B S S S B G |
| Front | B A A A A A B | B G A G A G B |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | Sends that many times as much |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_4:3" />
