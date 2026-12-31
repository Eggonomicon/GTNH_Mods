---
item_ids:
  - valiertweaks:grand_machine_3:12
navigation:
  title: "Arcane Assembly Line"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:12
  position: 86
---

# Arcane Assembly Line

<FloatingImage src="/pictures/arcane_assembly_line.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:12" />
</GameScene>

The assembly line's recipes, up to sixteen parts, in one block of space.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **IV** [Voltage Core](voltage_cores.md) or better.
2. Put the written data stick in its own place, after the parts. It stays.
3. Put the parts in NEI's order, from the top left.
4. With a stick and the barrels of the parts named in **Items from**, it fills itself.
5. Without a stick it uses your team's wireless data bank.

The whole story, step by step: [Research and assembly](research.md).

## When it stops

- **Lacks**: a part in the wrong place, or too few of it.
- A stick from an old version must be written again.
- A UXV core admits up to 536,870,912 V. Check research and the exact input order as well as voltage. Higher voltages still require native hardware.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 74 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 40 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 70 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 58 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A A H H A A | B A A A A A B | B G G G G G B |
|  | A A A A A A A | G S B G B S G | G S S S S S G |
|  | A A A A A A A | G S B G B S G | G S S S S S G |
|  | A A A A A A A | G S B G B S G | G S S S S S G |
|  | A A A A A A A | G S B G B S G | G S S S S S G |
|  | A A A A A A A | G S B G B S G | G S S S S S G |
| Front | A A A C A A A | B A A A A A B | B G G G G G B |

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
| x2, x3, x4 | Not possible | That many times the speed, for no more EU, steam or fuel |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_3:12" />
