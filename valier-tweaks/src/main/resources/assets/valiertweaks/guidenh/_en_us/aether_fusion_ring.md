---
item_ids:
  - valiertweaks:grand_machine_4:1
navigation:
  title: "Aether Fusion Ring"
  parent: grand.md
  icon: valiertweaks:grand_machine_4:1
  position: 91
---

# Aether Fusion Ring

<FloatingImage src="/pictures/aether_fusion_ring.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_4:1" />
</GameScene>

Fusion, from Mark I to Mark V, in one shell. With a Compact Fusion Computer in it, it does the work of that one as well.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Fill the inside before you close the roof. See below.
2. Fit an **LuV** [Voltage Core](voltage_cores.md) or better. Mark II needs ZPM, III UV, IV UHV and V UEV.
3. Put 1 to 16 **energy** [hatches](grand_hatches.md) in the floor.
4. Mark II and up want their fusion computer in place one. It stays.
5. Pipe in both fuels and pipe the plasma out.
6. It fills its EU store first, then lights.

The whole story, step by step: [Igniting the fusion ring](fusion.md).

## When it stops

- The store stops short: more energy hatches, or a better core.
- If power or fuel runs out it goes cold, and must store the EU again.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 103 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 44 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 72 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 21 | Any [hatch](grand_hatches.md) |

And one controller. It is 9 wide, 9 deep and 5 high.

## Inside

The **-** places take **fusion casings** and **fusion coils** of the mark: a full 7x7 of casings, then a layer with one square ring of coils along the outside and one round the middle, then another 7x7 of casings. That is 98 casings and 32 coils. The rest of the coil layer stays empty.

## Large scale

Put a **Compact Fusion Computer** in place one instead of the plain one, of the same mark as the casings and coils inside. It stays.

- It runs at least **96 fusions at once**. GregTech's own does 64. Both do more of those that light far below their mark: up to 480 in here.
- Each takes the time and the EU of a single one, so it is at least twice as fast as GregTech's compact computer for 75% of the EU.
- It draws that many times the power. All its energy hatches feed it, at the voltage of the core. With less than it needs, it runs fewer at once.
- The menu shows how many are running.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 |
| --- | --- | --- |
| Back | A H H H H H H H A | B G A G G G A G B |
|  | H A A A A A A A H | G - - - - - - - G |
|  | H A A A A A A A H | A - - - - - - - A |
|  | H A A A A A A A H | G - - - - - - - G |
|  | H A A A A A A A H | G - - - - - - - G |
|  | H A A A A A A A H | G - - - - - - - G |
|  | H A A A A A A A H | A - - - - - - - A |
|  | H A A A A A A A H | G - - - - - - - G |
| Front | A A A A C A A A A | B G A G G G A G B |

| | Layer 3 | Layer 4 |
| --- | --- | --- |
| Back | A B B A A A B B A | B G A G G G A G B |
|  | B - - - - - - - B | G - - - - - - - G |
|  | B - - - - - - - B | A - - - - - - - A |
|  | A - - - - - - - A | G - - - - - - - G |
|  | A - - - - - - - A | G - - - - - - - G |
|  | A - - - - - - - A | G - - - - - - - G |
|  | B - - - - - - - B | A - - - - - - - A |
|  | B - - - - - - - B | G - - - - - - - G |
| Front | A B B A A A B B A | B G A G G G A G B |

| | Layer 5 |
| --- | --- |
| Back | A A B B G B B A A |
|  | A B G G G G G B A |
|  | B G S S S S S G B |
|  | B G S G G G S G B |
|  | G G S G S G S G G |
|  | B G S G G G S G B |
|  | B G S S S S S G B |
|  | A B G G G G G B A |
| Front | A A B B G B B A A |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry.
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

<RecipesFor id="valiertweaks:grand_machine_4:1" />
