---
item_ids:
  - valiertweaks:grand_machine_3:9
navigation:
  title: "Runic PCB Factory"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:9
  position: 83
---

# Runic PCB Factory

<FloatingImage src="/pictures/runic_pcb_factory.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:9" />
</GameScene>

It makes circuit boards by the PCB Factory's recipes.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fill the tray inside before you close the shell. See below.
2. Fit the [Voltage Core](voltage_cores.md) the recipe asks for, and set circuit 1.
3. Give it plastic, foils and both fluids from NEI.
4. **Fine traces** makes twice the boards from the same parts, in four times the time.

The whole story, step by step: [Boards and imprints](circuits.md).

## When it stops

- The shell is whole but it doesn't run: look at the tray.
- Start on circuit 1. For 2 use Silver Nanites in rear annex II or III. For 3 fit Gold Nanites in III. See the Boards and imprints guide for the layers.
- Some boards need a cleanroom.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 72 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 66 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 57 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 5 high.

## Inside

The **-** places are the tray: three equal rows, side to side. Each row is glass, three **Basic Photolithographic Frameworks**, glass. The glass is any tiered glass block, all of one kind.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A A H H A A | B G A A A G B | B G G G G G B |
|  | A A A A A A A | G S S S S S G | G S S S S S G |
|  | A A A A A A A | G - - - - - G | G S S S S S G |
|  | A A A A A A A | G - - - - - G | G S S S S S G |
|  | A A A A A A A | G - - - - - G | G S S S S S G |
|  | A A A A A A A | G S S S S S G | G S S S S S G |
| Front | A A A C A A A | B G A A A G B | B G G G G G B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B G A G A G B | A A B B B A A |
|  | G B S S S B G | A B G G G B A |
|  | A S G G G S A | B G S S S G B |
|  | G S G S G S G | B G S S S G B |
|  | A S G G G S A | B G S S S G B |
|  | G B S S S B G | A B G G G B A |
| Front | B G A G A G B | A A B B B A A |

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

<RecipesFor id="valiertweaks:grand_machine_3:9" />
