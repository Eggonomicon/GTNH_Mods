---
item_ids:
  - valiertweaks:grand_machine_7:0
navigation:
  title: "Aether Implosion Press"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:0
  position: 138
---

# Aether Implosion Press

<FloatingImage src="/pictures/aether_implosion_press.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:0" />
</GameScene>

## Why build it

Use the formed press for bulk compression. Keep the Void Compressor if you want a compact machine on another line. The press uses the actual implosion recipe list and consumes the second ingredient each time.

## Form the chamber

Use an LV input bus, LV muffler and maintenance hatch in the top row. Put the Implosion Compressor between an LV energy hatch and an LV output bus. Finish with a Runic Brass Core between two brass plates.

Project a three-block cube. Keep the middle space empty. Leave the block above the roof centre clear. Seat the [Voltage Core](voltage_cores.md) and put 20 Solid Steel Machine Casings in slot 9. Keep the service stack installed. Reserve the other eight inputs for the recipe.

## Try one cycle

Find the industrial diamond recipe in NEI. Use the row that takes a compressed coal chunk and eight TNT. Feed one set through the tray. Leave space for both a diamond and four tiny piles of dark ashes.

Try an LV core at x1 first. The target for this recipe is ten ticks at 27 EU per tick. Check the output count before adding a second set. The hammer and orange supports indicate work.

## Clear a stoppage

Keep the exhaust free and both products moving. Check the centre air block if the projection will not form. Recheck the explosives count in NEI when changing recipes. A violet halo marks paid acceleration. For one LV recipe compare 270 EU over ten ordinary ticks with 81 EU and 18 magic over three paid x4 ticks. The last tick buys just the remaining work.

## Structure

3 wide, 3 deep and 3 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 5 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / HBH / HBH
- Floor 2 · BBB / B.B / BBB
- Floor 3 · BBB / BHB / BBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:0" />
