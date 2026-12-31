---
item_ids:
  - valiertweaks:grand_machine_3:0
navigation:
  title: "Aether Oil Cracker"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:0
  position: 74
---

# Aether Oil Cracker

<FloatingImage src="/pictures/aether_oil_cracker.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:0" />
</GameScene>

Cracks fuels with steam or hydrogen, for far more ethylene from the same oil.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **HV** [Voltage Core](voltage_cores.md) or better.
2. Put one stack of **16** heating coils of one kind in an input slot. They stay there and are never used up. Each better kind saves 10% EU, up to 50%.
3. Pipe in the fuel, and steam or hydrogen. Set the circuit NEI shows.
4. Send the cracked fuel to a [Prismatic Fractionator](prismatic_fractionator.md).

The whole story, step by step: [Oil, wood gas and plastics](oil.md).

| Core | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- |
| At once | 16 | 20 | 24 | 28 | 32 | 36 |

One recipe takes 40% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- Fuel and steam each need a tank of their own.
- **Full**: the fractionator behind it can't keep up.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 58 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 23 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 19 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 6 deep and 4 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A H H A | B G A G B | B G A G B |
|  | A A A A A | G S S S G | G S A S G |
|  | A A A A A | B A S A B | B A G A B |
|  | A A A A A | B A S A B | G S A S G |
|  | A A A A A | G S S S G | G S A S G |
| Front | A A C A A | B G A G B | B G A G B |

| | Layer 4 |
| --- | --- |
| Back | A A B A A |
|  | A B S B A |
|  | A A B A A |
|  | A B S B A |
|  | A B S B A |
| Front | A A B A A |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | That many times the speed, for no more EU, steam or fuel |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_3:0" />
