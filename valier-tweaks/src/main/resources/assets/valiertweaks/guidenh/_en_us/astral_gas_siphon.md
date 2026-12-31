---
item_ids:
  - valiertweaks:grand_machine_3:15
navigation:
  title: "Astral Gas Siphon"
  parent: grand.md
  icon: valiertweaks:grand_machine_3:15
  position: 89
---

# Astral Gas Siphon

<FloatingImage src="/pictures/astral_gas_siphon.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_3:15" />
</GameScene>

Gas from Jupiter, Saturn, Uranus and Neptune.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Build it on a **space station** over the planet.
2. Fill the inside before you close the roof. See below.
3. Fit an **EV** [Voltage Core](voltage_cores.md) or better.
4. Put in 64 mining pipes for depth 1, 128 for 2, 192 for 3 and 256 for 4. They stay.
5. Set the circuit to the depth. NEI lists which gas is where.

The whole story, step by step: [Harvesting a gas giant](orbit.md).

## When it stops

- **Full**: the tank has no room for a whole stroke.
- Stopped halfway: set the depth and the core back to what they were.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 56 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 39 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 7 high.

## Inside

The **-** places are a core of 3x3. In the two lowest layers each row is **heating coil, rhodium-plated palladium anchor, heating coil**, with twelve equal coils in all. The three layers above are 27 **gas siphon casings**.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | S A A A S | B G G G B |
|  | A A A A A | A - - - A | G - - - G |
|  | A A A A A | G - - - G | A - - - A |
|  | A A A A A | A - - - A | G - - - G |
| Front | A A C A A | S A A A S | B G G G B |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | S A A A S | B G G G B | B G G G B |
|  | A - - - A | G - - - G | G - - - G |
|  | G - - - G | A - - - A | A - - - A |
|  | A - - - A | G - - - G | G - - - G |
| Front | S A A A S | B G G G B | B G G G B |

| | Layer 7 |
| --- | --- |
| Back | B A G A B |
|  | A S S S A |
|  | G S G S G |
|  | A S S S A |
| Front | B A G A B |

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

<RecipesFor id="valiertweaks:grand_machine_3:15" />
