---
item_ids:
  - valiertweaks:grand_machine_5:7
navigation:
  title: "Alembic Court"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:7
  position: 113
---

# Alembic Court

<FloatingImage src="/pictures/alembic_court.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:7" />
</GameScene>

Chemical Plant recipes.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Place the upper layers by hand: the [Alembic Court](chemical.md) page draws them.
2. Fit an **MV** [Voltage Core](voltage_cores.md) or better.
3. Set the circuit the recipe asks for.
4. Put ingredients in the first eight slots, and a catalyst, if the recipe needs one, in the ninth.
5. Take the products out of any side.

The whole story, step by step: [Alembic Court](chemical.md).

## When it stops

- The catalyst is missing or used up.
- The circuit is another one.
- The metal casings are of too low a grade for this recipe.
- The machine casings are worse than the voltage core.
- Something stands in one of the empty places.
- A product has no room.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 19 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 7 wide, 7 deep and 7 high.

## Inside

The projector shows only the lowest layer's rim. All else you place by hand: 71 metal casings, 57 machine casings, 27 heating coils and 18 pipe casings, each kind all alike. The [Alembic Court](chemical.md) page draws every layer.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **H** Service Casing.

| | Layer 1 |
| --- | --- |
| Back | - H A A A H - |
|  | A - - - - - A |
|  | A - - - - - A |
|  | A - - - - - A |
|  | A - - - - - A |
|  | A - - - - - A |
| Front | A A A C A A A |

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

<RecipesFor id="valiertweaks:grand_machine_5:7" />
