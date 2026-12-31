---
item_ids:
  - valiertweaks:grand_machine_2:10
navigation:
  title: "Infernal Furnace"
  parent: grand.md
  icon: valiertweaks:grand_machine_2:10
  position: 26
---

# Infernal Furnace

<FloatingImage src="/pictures/infernal_furnace.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_2:10" />
</GameScene>

The electric blast furnace's recipes, a dozen at once and more.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fit an **MV** [Voltage Core](voltage_cores.md) or better.
2. Heating coils go **inside the menu**, not in the walls: one stack of 16, all of one kind, in one input slot. They are never used up. The menu shows the heat they give.
3. Set the programmed circuit in the menu if the recipe has one, and pipe in its gas.
4. Send hot ingots on to a [Runic Cryogenic Condenser](runic_cryogenic_condenser.md).

| Core | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 12 | 16 | 20 | 24 | 28 | 32 | 36 |

One recipe takes 40% of the time and 80% of the EU a tick that NEI shows.

| Coil | Heat at MV | At HV | At EV | At IV |
| --- | --- | --- | --- | --- |
| Cupronickel | 1,801 K | 1,901 K | 2,001 K | 2,101 K |
| Kanthal | 2,701 K | 2,801 K | 2,901 K | 3,001 K |
| Nichrome | 3,601 K | 3,701 K | 3,801 K | 3,901 K |
| TPV-Alloy | 4,501 K | 4,601 K | 4,701 K | 4,801 K |
| HSS-G | 5,401 K | 5,501 K | 5,601 K | 5,701 K |

Heat to spare pays: 5% less EU for every 900 K, and one perfect overclock for every 1,800 K.

## When it stops

- **Too cold**: better coils, or a higher core. Each core above MV adds 100 K. Magic doesn't.
- **One stack of 16 coils needed**: half stacks and mixed kinds don't count.
- Coils taken out in the middle of a job: it waits. Put them back and it goes on.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 50 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 5 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A A H H A | B G A G B | B G A G B |
|  | A A A A A | G S S S G | G S S S G |
|  | A A A A A | A S S S A | A S S S A |
|  | A A A A A | G S S S G | G S S S G |
| Front | A A C A A | B G A G B | B G A G B |

| | Layer 4 | Layer 5 |
| --- | --- | --- |
| Back | A A B A A | - - - - - |
|  | A B G B A | - A A A - |
|  | B G S G B | - A S A - |
|  | A B G B A | - A A A - |
| Front | A A B A A | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## Overclocking with magic

| Level | Without magic | With magical charge |
| --- | --- | --- |
| x2 | Runs at x1 | No more EU a tick |
| x3, x4 | Runs at x1 | No more EU a tick |

Put blaze powder, Ember, shards or wisp essence in the machine, name a barrel of them in **Magic from**, or bring Ember or essentia by its own pipes. See [Magical fuel](magic.md).

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_2:10" />
