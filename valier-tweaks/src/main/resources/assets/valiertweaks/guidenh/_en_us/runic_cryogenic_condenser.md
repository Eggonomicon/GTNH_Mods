---
item_ids:
  - valiertweaks:grand_machine:7
navigation:
  title: "Runic Cryogenic Condenser"
  parent: grand.md
  icon: valiertweaks:grand_machine:7
  position: 7
---

# Runic Cryogenic Condenser

<FloatingImage src="/pictures/runic_cryogenic_condenser.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine:7" />
</GameScene>

Titanium, tungstensteel and everything after them leave the blast furnace too hot to hold. A vacuum freezer cools one ingot at a time, for minutes.

Drag the picture to turn it. The **Layer** slider takes it apart layer by layer. Point at a block to see what goes there.

## Running it

1. Send **hot ingots** in from the blast furnace by pipe or tag.
2. It cools 80 at once at HV, and it makes liquid oxygen, liquid nitrogen and super coolant as well.
3. Keep hot ingots and the coolant recipes in two machines, so neither waits for the other.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 40 | 60 | 80 | 100 | 120 | 140 | 160 | 180 |

One recipe takes 40% of the time and 80% of the EU a tick that NEI shows.

## When it stops

- Hot ingots burn you when you carry them. Tags don't have hands.
- Some recipes want a fluid with the ingot, molten helium for example. NEI shows it.

## Blocks

| Block | How many | What may replace it |
| --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | 2 | Any [hatch](grand_hatches.md) |

And one controller. It is 6 wide, 4 deep and 6 high.

## Layers

Seen from above, bottom layer first, back row on top. **C** controller, **A** Arcane Machine Casing, **G** Arcane Sight Frame, **S** Spindle Housing, **H** Service Casing.

| | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | A H A A H A | - - - - - - | - - - - - - |
|  | A A A A A A | G G G G G G | G G G G G G |
|  | A A A A A A | G G G G G G | G G G G G G |
| Front | A A C A A A | - - - - - - | - - - - - - |

| | Layer 4 | Layer 5 | Layer 6 |
| --- | --- | --- | --- |
| Back | - - - - - - | - - - - - - | - - - - - - |
|  | G G G G G G | - - S S - - | - - S S - - |
|  | G G G G G G | - - S S - - | - - S S - - |
| Front | - - - - - - | - - - - - - | - - - - - - |

## Building it

1. Place the controller, with its front towards you. The rest goes behind it.
2. Right-click it. The menu lists the missing blocks and outlines them in the world, and **Build it** places the ones you carry. It swaps a wrong casing too, and says what else is in the way.
3. Or use the <ItemImage id="structurelib:item.structurelib.constructableTrigger"/> <ItemLink id="structurelib:item.structurelib.constructableTrigger"/> on the controller. Sneak and right-click to build from your inventory.

## In and out

- **Pipes, hoppers, AE2:** use any block of it.
- **Tags:** write the name of a linked Valier Barrel or fluid barrel on the menu's **Tags** page. It takes from that barrel and gives to it, with no pipes. Several names go in one box with commas between them. Wireless pipe faces with the tag work too.
- **Filter:** the six filter places limit what it takes. Empty means everything it can use.

## Recipe

<RecipesFor id="valiertweaks:grand_machine:7" />
