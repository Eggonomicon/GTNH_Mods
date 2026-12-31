---
item_ids:
  - valiertweaks:grand_machine_4:0
navigation:
  title: "Aether Elevator Relay"
  parent: grand.md
  icon: valiertweaks:grand_machine_4:0
  position: 90
---

# Aether Elevator Relay

<FloatingImage src="/pictures/aether_elevator_relay.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_4:0" />
</GameScene>

Fills the modules of your space elevator with EU.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **IV** [Voltage Core](voltage_cores.md) or better.
2. Place its controller **24 blocks** straight out of the front of the elevator's controller, at the same height, facing it.
3. Elevator, modules and Relay must belong to the same player.
4. Bring EU to it.

The whole story, step by step: [Supplying the space elevator](elevator.md).

## When it stops

- Nothing moves: count the 24 blocks again, and see that the elevator is switched on.
- A module that is full needs nothing.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 55 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 51 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 38 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 7 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | S A A A S | B G G G B |
|  | A A A A A | A B G B A | G S S S G |
|  | A A A A A | A G S G A | G S G S G |
|  | A A A A A | A B G B A | G S S S G |
| Front | A A C A A | S A A A S | B G G G B |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | B G G G B | S A A A S | B G G G B |
|  | G S S S G | A B G B A | G S S S G |
|  | G S G S G | A G S G A | G S G S G |
|  | G S S S G | A B G B A | G S S S G |
| Front | B G G G B | S A A A S | B G G G B |

| | Layer 7 |
| --- | --- |
| Back | A B S B A |
|  | B G A G B |
|  | S A A A S |
|  | B G A G B |
| Front | A B S B A |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2, x3, x4 | Not possible | Sends that many times as much. The extra EU is made of magic: one charge for every 32 EU |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_4:0" />
