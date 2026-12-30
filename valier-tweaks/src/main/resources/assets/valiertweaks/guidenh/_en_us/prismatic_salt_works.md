---
item_ids:
  - valiertweaks:grand_machine_5:14
navigation:
  title: "Prismatic Salt Works"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:14
  position: 120
---

# Prismatic Salt Works

<FloatingImage src="/pictures/prismatic_salt_works.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:14" />
</GameScene>

Process salt directly from tanks. The Works draws from the cell-free recipe list. Fluid identities and the circuit dial select the recipe. Start with one order before attaching a continuous supply.

## Build both flues

1. In the crafting grid put an IV fluid input hatch, the Nuclear Salt Processing Plant and an IV fluid output hatch across the top. Put an IV input bus and an IV output bus either side of an IV circuit. Underneath put a Runic Brass Core between two brass plates.
2. Project the Works with the controller in the middle of the front edge. Leave both roof vents open. Looking down, the clear spaces are one block above the top, on the centre depth row, three blocks left and right of centre. Do this even where pollution is disabled.
3. Install an IV or better [Voltage Core](voltage_cores.md). Keep these parts in the controller throughout the batch.

| Slots | Parts |
| --- | --- |
| 1 | 58 IV machine casings |
| 2 | 30 thermally insulated casings |
| 3 and 4 | One ordinary IV or higher energy hatch each, both the same tier |
| 5 and 6 | One IV muffler each |
| 7 | One Maintenance Hatch |
| 8 and 9 | Empty |

## First separation

Select circuit **1** in the menu. In NEI find the route using unsparged LiFBeF2UF4FP. Feed exactly **1,000 mB** of this fluid and **1,000 mB** of fluorine. Provide separate drains for 1,000 mB impure molten salt base and 1,000 mB UF6F2FP. Leave room for both. No cells go in the tray. Repeat once if you want 2,000 mB UF6F2FP for the alternate [cold trap](salt_processing.md) route.

At IV one order takes 1,800 ticks at 6,144 EU per tick, half the time of the plant it replaces. Look for lit columns, a turning dial and a moving assay crystal. At paid x4 the same trial takes 450 ticks and 40 magic per tick, and products that come by chance come more often. The violet light appears only on paid work. Keep the same number of orders when comparing rates.

## Extend the line

Choose 7 or 8 for the corresponding output from the [Aether Sparge Tower](aether_sparge_tower.md). Check the exact recipe before switching feeds. The other available settings are 17 and 18. The lower of the core and the matched hatch tier sets the working grade. Up to twice the grade can run in parallel within the four-amp budget. Check storage and valve filters for every output.

## Recover a paused order

Open both vents and put back the core and hatches it began with. Check the supply and empty the outputs. Leave an interrupted batch in place while you correct the cause.

## Structure

9 wide, 3 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 41 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 38 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 38 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 15 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BKBBKBBKB / BHBBBBBHB
- Floors 2 through 4 · FGFGBGFGF / GKGFKFGKG / FGFGBGFGF
- Floor 5 · FBFBBBFBF / BKBGKGBKB / FBFBBBFBF

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:14" />
