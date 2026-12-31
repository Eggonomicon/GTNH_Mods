---
item_ids:
  - valiertweaks:grand_machine_3:8
navigation:
  title: "Arcane Copier"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:8
  position: 82
---

# Arcane Copier

<FloatingImage src="/pictures/arcane_copier.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:8" />
</GameScene>

Copies elements out of UU-Matter, and carves blocks.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **EV** [Voltage Core](voltage_cores.md) or better.
2. **Element replication**: put in a data orb with an elemental scan and pipe in UU-Matter. The orb stays.
3. **Carving**: give it blocks and put the wanted variant in the first filter place, or set a circuit from 1 to 24.

The whole story, step by step: [Making your first copy](mass.md).

| Core | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- |
| At once | 20 | 24 | 28 | 32 | 36 |

One recipe takes 40% of the time and 70% of the EU a tick that NEI shows.

## When it stops

- A blank orb does nothing. Scan the element first.
- Take the orb out before you carve.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 42 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A H H A | B G A G B | B G G G B |
|  | A A A A A | G S S S G | G B S B G |
|  | A A A A A | A S S S A | G S S S G |
|  | A A A A A | G S S S G | G B S B G |
| Front | A A C A A | B G A G B | B G G G B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | B G A G B | A A B A A |
|  | G B S B G | A B G B A |
|  | A S S S A | B G S G B |
|  | G B S B G | A B G B A |
| Front | B G A G B | A A B A A |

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

<RecipesFor id="valiertweaks:grand_machine_3:8" />
