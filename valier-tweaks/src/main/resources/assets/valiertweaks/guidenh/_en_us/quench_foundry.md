---
item_ids:
  - valiertweaks:grand_machine_7:4
navigation:
  title: "Quench Foundry"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:4
  position: 142
---

# Quench Foundry

<FloatingImage src="/pictures/quench_foundry.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:4" />
</GameScene>

## Start a quarry line indoors

Keep the compact Rock Breaker for a simple setup with neighbouring liquids. This formed version runs the industrial recipe list. Both channels are sealed. Do not pour water or lava into the build.

## Form the machine

Make the Boldarnator in an EV assembler first. In the crafting grid place an EV energy hatch, the Boldarnator and an EV muffler across the top. Place a maintenance hatch between the EV input and output buses. Finish with a Runic Brass Core between two brass plates.

Follow the projection, leaving the block above the centre of the roof clear. Install an EV or better [Voltage Core](voltage_cores.md). Keep 54 Thermal Processing Casings in slot 7, 36 tungsten frames in slot 8 and 12 identical GT tiered glass blocks in slot 9. Use slots 1 to 6 for ingredients.

## Choose a program

Use the circuit control. No physical circuit is needed in an ingredient slot. The program can change between batches. Let an already reserved batch finish before counting the next output.

| Program | Add | Product |
| --- | --- | --- |
| 1 | Nothing | Cobblestone |
| 2 | Nothing | Stone |
| 3 | One redstone dust per block | Obsidian |
| 6 | One glowstone dust per block | Netherrack |

Start with 1 and a clear outlet. Then try 3 with eight redstone dust. Expect eight obsidian. Without the dust the machine waits. It will not make cobblestone instead. If NEI shows 4 or 5, install both listed catalysts and keep them in place. Other recipes on 6 and 7 depend on the pack. Use one ingredient set at a time. NEI shows base chances. Paid magic raises secondary chances up to 100 percent.

## Increase throughput

The blue and amber columns brighten during work and the die turns. Violet rings mean the machine paid magic for more progress on the same batch. Keep the output moving. A short batch or a nearly finished job may need no extra charge. Check the air above the vent, the core and stock before breaking the structure.

## Structure

7 wide, 5 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 75 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 26 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 34 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 3 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBBBBBB / BBBBBBB / BHBHBHB
- Floors 2 through 4 · BFGKGFB / FKBKBKF / GKGKGKG / FKBKBKF / BFGKGFB
- Floor 5 · BBBFBBB / BFFBFFB / BGFKFGB / BFFBFFB / BBBFBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:4" />
