---
item_ids:
  - valiertweaks:grand_machine:12
navigation:
  title: "Arcane Neutralization Basin"
  parent: grand.md
  icon: valiertweaks:grand_machine:12
  position: 12
---

# Arcane Neutralization Basin

<FloatingImage src="/pictures/arcane_neutralization_basin.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:12" />
</GameScene>

Plastics, acids, epoxy, fuel: from HV on, everything is chemistry. The large chemical reactor does it with no coils to heat here.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. **React** runs GregTech's large chemical reactor recipes, 32 at once at HV. It has six tanks to take in, enough for the longest of them.
2. Set the **circuit number** in the menu. Nearly every reactor recipe uses one.
3. Build one basin for each product and name its barrels in the tags. Reactors that change recipes get stuck. Reactors that don't never do.
4. **Balance pH** makes grade 4 purified water out of grade 3, much later on.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 16 | 24 | 32 | 40 | 48 | 56 | 64 | 72 |

One recipe takes 40% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- Wrong product: another circuit number.
- **Output full**: chemistry nearly always makes something you didn't ask for. Give it a barrel too.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 22 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | 6 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 9 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 5 wide, 5 deep and 4 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **B** Reinforced Brass Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A H A | - B - B - | - B - B - |
|  | A A A A A | - S S S - | - - - - - |
|  | A A A A A | - S S S - | - - - - - |
|  | A A A A A | - S S S - | - - - - - |
| Front | A A C A A | - - - - - | - - - - - |

| | Layer 4 |
| --- | --- |
| Back | - B - B - |
|  | - - - - - |
|  | - - - - - |
|  | - - - - - |
| Front | - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:12" />

## Optional rear bank

Keep the original controller, both service positions and every base block. Use one projector for the base, two for one extra section and three for both. A partial section gives no bonus.

~~~text
BBBBB
FGKGF
FGKGF
~~~

B is casing, F frame, G sight glass and K spindle. Stand facing the controller. Each row above is one level, starting at the floor, across the back. Add one layer of depth per bank, behind the original service ports. Use side or bottom pipe access or tags if a port is covered. At HV the caps are 32, 40 and 48.

Each section adds one quarter of base parallel capacity and one quarter to magical overclock charge drain. Supply enough amps, ingredients and output space. The voltage gate and product set stay the same. The new limit applies when the next job starts.
