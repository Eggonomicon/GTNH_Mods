---
item_ids:
  - valiertweaks:grand_machine_5:13
navigation:
  title: "Aether Sparge Tower"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:13
  position: 119
---

# Aether Sparge Tower

<FloatingImage src="/pictures/aether_sparge_tower.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:13" />
</GameScene>

Use the sparging tower to separate gases from a salt stream. Unlike a distillation tower, outlet height does not choose the product. All service ports see the same fluid storage.

## Set up

1. Craft a Sparge Tower into the LuV controller. Surround the donor with two LuV circuits, two LuV pumps, a LuV hull, two brass plates and a Runic Brass Core.
2. Project the eight layers. Leave six air blocks above the floor centre. Keep 45 Sparge Tower Exterior Casings in slot 1 and one Maintenance Hatch in slot 2.
3. Install at least an IV [Voltage Core](voltage_cores.md). Connect two separate feeds. Filter seven drains for the processed salt, unused gas and five separated gases. Provide room for each before the first run.

## Balance a batch

Supply 1,000 mB helium and 50 mB LiFBeF2UF4FP. At IV, expect 200 ordinary ticks at 6,144 EU per tick, where a Sparge Tower takes 500 at 7,680. Watch the two moving bubble columns and the row of lit return taps. The violet rings signal a paid boost. At x4 the trial takes 50 ticks at the same EU rate plus 40 charge per tick.

Collect 50 mB sparged salt. Add the volumes of xenon, neon, argon, krypton and radon to the returning helium. Expect 1,000 mB total. Individual fractions vary. A reload must keep the original split. Store the salt separately from the gas returns.

## Next steps

For the other two routes supply 100 mB fluorine and 50 mB LiFThF4 or LiFBeF2ThF4. Check NEI for the exact salt. Accumulate the processed salt in a buffer before feeding [the Runic Salt Processor](salt_processing.md) on setting 7 or 8 respectively.

## If work stops

Clear the central column and check the retained casings, hatch and core. Empty each product including the returning gas. A clear outlet on the top floor alone cannot guarantee space for all products. A batch it has begun goes on where it stopped.

## Structure

3 wide, 3 deep and 8 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 7 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 18 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 11 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / HBH / BHH
- Floors 2 through 7 · FGF / G.G / FHF
- Floor 8 · FBF / BKB / FHF

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:13" />
