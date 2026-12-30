---
item_ids:
  - valiertweaks:grand_machine_7:5
navigation:
  title: "Arcane Parcel Loom"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:5
  position: 143
---

# Arcane Parcel Loom

<FloatingImage src="/pictures/parcel_loom.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:5" />
</GameScene>

## Build a packing line

Make the Amazon Warehousing Depot first. In the top row of a crafting grid place an IV input bus, the Depot and an IV output bus. Put an IV circuit between a maintenance hatch and an IV muffler. Finish with a Runic Brass Core between two brass plates.

Form the projection. Keep one air space above the middle of the roof. Seat an IV or higher [Voltage Core](voltage_cores.md). Keep the following fittings installed in exact stacks.

- Slot 5 holds 15 Supply Depot Casings.
- Slot 6 holds three identical registered tiered glass blocks.
- Slot 7 holds two iron frames.
- Slot 8 holds three identical item pipe casings. Better grades speed up long orders.
- Slot 9 holds one ordinary GT energy hatch matching the core tier.

## Make a matchbox

Set Pack, clear the program and use no schematic. Place 16 GT Matches in slot 1 and one Double Paper Plate in slot 2. With an IV core and the first pipe grade, expect one Full Matchbox in one tick for 115.2 EU. Try four sets at once. Leave room to collect all four.

## Change jobs

The Loom looks for an industrial Pack recipe first. For a uniform square grid, put the matching physical 1 by 1, 2 by 2 or 3 by 3 schematic and the ingredient in slots 1 to 4. Keep the schematic. Try the recipe in a crafting grid first so you know the expected result.

Finish the current batch before changing modes. Choose Unpack for an item with an unpackaging recipe in NEI. The two lists are independent. Clear the tray before opening a random box. The machine handles those one at a time.

Turning drums and amber light mean work. The violet rim shows that extra progress was paid for with magic. One-tick jobs cannot get shorter and spend no magic on speed. Check your mode, exact stack counts and exhaust if a reel stops.

## Structure

5 wide, 3 deep and 3 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 22 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BHBHB
- Floor 2 · FGKGF / FBKBF / FGKGF
- Floor 3 · BFBFB / BFKFB / BFBFB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:5" />
