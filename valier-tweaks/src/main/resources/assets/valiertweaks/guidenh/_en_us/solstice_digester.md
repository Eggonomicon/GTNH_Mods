---
item_ids:
  - valiertweaks:grand_machine_5:6
navigation:
  title: "Solstice Digester"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:6
  position: 112
---

# Solstice Digester

<FloatingImage src="/pictures/solstice_digester.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:6" />
</GameScene>

Ore and acid into the rare earths' first solution.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Place the coils by hand: see **Inside** below.
2. Fit an **IV** [Voltage Core](voltage_cores.md) or better.
3. Leave the circuit at 0. Put in the ore and pipe in the acid.
4. Take the dust and the solution out of any side.

The whole story, step by step: [Solstice Digester](digester.md).

## When it stops

- A coil is missing or of another kind.
- The coils aren't hot enough for this recipe.
- Something stands inside, or above the right hatch at the back.
- The dust or the solution has no room.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 51 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 9 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 8 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 4 high.

## Inside

Sixteen heating coils of one kind in layer 2. The layer shows their places as **O**. The rest of the middle stays empty.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing, **O** you place this by hand.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | - H H A H H - | - H O O O H - | - - A A A - - |
|  | A B B B B B A | A O - - - O A | - A - - - A - |
|  | A B S S S B A | O - - - - - O | A - - - - - A |
|  | A B S S S B A | O - - - - - O | A - - - - - A |
|  | A B S S S B A | O - - - - - O | A - - - - - A |
|  | A B B B B B A | A O - - - O A | - A - - - A - |
| Front | - A A C A A - | - H O O O H - | - - A A A - - |

| | Layer 4 |
| --- | --- |
| Back | - - - - - - - |
|  | - A A A A A - |
|  | - A - - - A - |
|  | - A - - - A - |
|  | - A - - - A - |
|  | - A A A A A - |
| Front | - - - - - - - |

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

<RecipesFor id="valiertweaks:grand_machine_5:6" />
