---
item_ids:
  - valiertweaks:grand_machine_4:15
navigation:
  title: "Astral Fractionator"
  parent: grand.md
  icon: valiertweaks:grand_machine_4:15
  position: 105
---

# Astral Fractionator

<FloatingImage src="/pictures/astral_fractionator.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_4:15" />
</GameScene>

Liquid naquadah fuels, Mk III to Mk VI, in half the time for half the EU.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **UHV** [Voltage Core](voltage_cores.md) or better.
2. Put 64 field restriction coils in slot 8 and 8 of the same grade in slot 9.
3. Put the ingredients in the first seven slots and pipe in the fuels.
4. Take the finished fuel out of any side.

The whole story, step by step: [Astral Fractionator](refinery.md).

## When it stops

- The coils are missing, mixed, or of too low a grade.
- It needs a better core for this fuel.
- The finished fuel has no room.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 172 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 126 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 72 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 6 | Any [hatch](grand_hatches.md) |

And one controller. It is 9 wide, 9 deep and 9 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 |
| --- | --- | --- |
| Back | A H H H A H H H A | B G G G G G G G B |
|  | A A A A A A A A A | G S S S S S S S G |
|  | A A A A A A A A A | G S - - - - - S G |
|  | A A A A A A A A A | G S - - - - - S G |
|  | A A A A A A A A A | G S - - A - - S G |
|  | A A A A A A A A A | G S - - - - - S G |
|  | A A A A A A A A A | G S - - - - - S G |
|  | A A A A A A A A A | G S S S S S S S G |
| Front | A A A A C A A A A | B G G G G G G G B |

| | Layer 3 | Layer 4 |
| --- | --- | --- |
| Back | B - - - A - - - B | B - - - G - - - B |
|  | - - - - A - - - - | - - - - - - - - - |
|  | - - - - A - - - - | - - - - - - - - - |
|  | - - - - A - - - - | - - - A A A - - - |
|  | A A A A A A A A A | G - - A G A - - G |
|  | - - - - A - - - - | - - - A A A - - - |
|  | - - - - A - - - - | - - - - - - - - - |
|  | - - - - A - - - - | - - - - - - - - - |
| Front | B - - - A - - - B | B - - - G - - - B |

| | Layer 5 | Layer 6 |
| --- | --- | --- |
| Back | B G G G G G G G B | B - - - G - - - B |
|  | G S S S S S S S G | - - - - - - - - - |
|  | G S - - - - - S G | - - - - - - - - - |
|  | G S - - - - - S G | - - - A A A - - - |
|  | G S - - A - - S G | G - - A G A - - G |
|  | G S - - - - - S G | - - - A A A - - - |
|  | G S - - - - - S G | - - - - - - - - - |
|  | G S S S S S S S G | - - - - - - - - - |
| Front | B G G G G G G G B | B - - - G - - - B |

| | Layer 7 | Layer 8 |
| --- | --- | --- |
| Back | B - - - A - - - B | B G G G G G G G B |
|  | - - - - A - - - - | G S S S S S S S G |
|  | - - - - A - - - - | G S - - - - - S G |
|  | - - - - A - - - - | G S - - - - - S G |
|  | A A A A A A A A A | G S - - A - - S G |
|  | - - - - A - - - - | G S - - - - - S G |
|  | - - - - A - - - - | G S - - - - - S G |
|  | - - - - A - - - - | G S S S S S S S G |
| Front | B - - - A - - - B | B G G G G G G G B |

| | Layer 9 |
| --- | --- |
| Back | B A A A A A A A B |
|  | A G G G G G G G A |
|  | A G A A A A A G A |
|  | A G A G G G A G A |
|  | A G A G A G A G A |
|  | A G A G G G A G A |
|  | A G A A A A A G A |
|  | A G G G G G G G A |
| Front | B A A A A A A A B |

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

<RecipesFor id="valiertweaks:grand_machine_4:15" />
