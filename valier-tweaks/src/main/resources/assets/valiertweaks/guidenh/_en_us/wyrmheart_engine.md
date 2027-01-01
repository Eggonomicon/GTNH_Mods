---
item_ids:
  - valiertweaks:grand_machine_4:12
navigation:
  title: "Wyrmheart Engine"
  parent: grand.md
  icon: valiertweaks:grand_machine_4:12
  position: 102
---

# Wyrmheart Engine

<FloatingImage src="/pictures/wyrmheart_engine.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_4:12" />
</GameScene>

The largest engine: five times the Cinderheart, for the best fuels.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **IV** [Voltage Core](voltage_cores.md) or better.
2. Pipe in a fuel of the diesel generator, and lubricant.
3. If you like, pipe in **liquid** oxygen: three times the EU for twice the fuel.
4. Take the EU from the **front** of the controller.
5. Leave the block over its chimney empty. That is in the middle, in the second row from the back.

**It keeps what nobody takes:** 268 million EU with an IV core, four times that for each core above. Once full it says **Power full** and burns nothing.

The whole story, step by step: [Large engines](engines.md).

## When it stops

- No lubricant, or something on the chimney.
- Oxygen gas doesn't help it: it has to be liquid.
- It warms up for 25 seconds before it gives full power.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 144 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 46 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 31 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 4 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 10 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | H A A A H | B A S A B | B A S A B |
|  | A A A A A | B A S A B | B A S A B |
|  | A A A A A | G A S A G | G A S A G |
|  | A A A A A | B A S A B | B A S A B |
|  | A A A A A | G A S A G | G A S A G |
|  | A A A A A | B A S A B | B A S A B |
|  | A A A A A | G A S A G | G A S A G |
|  | A A A A A | B A S A B | B A S A B |
|  | H A A A H | G A S A G | G A S A G |
| Front | A A C A A | B A S A B | B A S A B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B A S A B | B A A A B |
|  | B A S A B | A A S A A |
|  | G A S A G | B A A A B |
|  | B A S A B | A A A A A |
|  | G A S A G | B A A A B |
|  | B A S A B | A A A A A |
|  | G A S A G | B A A A B |
|  | B A S A B | A A A A A |
|  | G A S A G | B A A A B |
| Front | B A S A B | A A A A A |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | That many times the EU, from the same fuel |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_4:12" />
