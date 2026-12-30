---
item_ids:
  - valiertweaks:grand_machine_6:14
navigation:
  title: "Aether Ember Hearth"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:14
  position: 136
---

# Aether Ember Hearth

<FloatingImage src="/pictures/aether_ember_hearth.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:14" />
</GameScene>

## Why build it

Use this furnace for large batches from the Blast Furnace recipe list. It runs the recipe itself. Coil heat is a prerequisite. Sustained heat increases the number of simultaneous operations. Pyrotheum and the magic supply do different jobs.

## Craft the controller

Research and build an Exothermic Hearth. Run a ZPM assembler for 60 seconds at 122,880 EU per tick with these nine inputs.

- The Exothermic Hearth and 56 Prismatic Naquadah frames.
- A ZPM energy hatch, a maintenance hatch and a ZPM muffler.
- A ZPM input bus and a ZPM output bus.
- A ZPM circuit and a Runic Brass Core.

Build the nine-block cube from the front centre. Leave the air directly above its roof centre clear. Install a ZPM or higher [Voltage Core](voltage_cores.md) and an appropriate power line.

## Fit the secondary tray

Pack each row into a separate ordinary unlinked barrel. Use one material and grade per barrel. Keep all nine barrels installed. Use the main tray for the recipe.

| Slot | Count | Stock |
| --- | --- | --- |
| 1 | 1,800 | Hearth casings |
| 2 | 937 | Heatproof casings |
| 3 | 864 | Identical heating coils |
| 4 | 780 | Thermal containment casings |
| 5 | 428 | Radiant Naquadah alloy casings |
| 6 | 332 | Matching borosilicate glass rated at least as high as the core |
| 7 | 308 | Black Plutonium pipe casings |
| 8 | 280 | Blast smelter heat containment coils |
| 9 | 131 | Tungstensteel pipe casings |

## First dry run

At UV with Osmium Borosilicate Glass in barrel 6 and Trinium coils in barrel 3, check for 9,801 K. The 9,000 K Neutronium Borosilicate Glass recipe fits. Start in Dry mode at x1.

Feed 16 Neutronium Borosilicate Glass and 64,000 mB of hydrofluoric acid. Leave room for 16 transparent glass. This test needs 7,077,888 EU per tick for 50 ticks, or 353,894,400 EU total. Check the input names against NEI before filling.

## Increase the rate

The dry ramp takes 30 minutes of work to reach full parallel capacity. The optional Pyrotheum setting can reach it in five minutes. Allow 250 to 500 mB per working second as the bank warms. The roof rotates and the amber runnels show work.

For the same UV trial try x4 with full magic. Expect 13 ticks, 92,012,544 EU and 784 magic. The violet seals light for paid acceleration. The faster setting buys extra progress with magic. It must never multiply the process inputs or Pyrotheum charge.

If it stops, check the vent, barrel counts, core and glass pairing, recipe heat, power supply and output space. Test Dry first to separate the heat requirement from the optional fluid feed.

## Structure

9 wide, 9 deep and 9 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 365 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 106 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 60 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 189 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 8 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BHBBCBBHB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / HBHHBHHBH
- Floors 2 through 3 · BFFBBBFFB / FBBBBBBBF / FBKKKKKBF / FBKKKKKBF / FBKKKKKBF / FBKKKKKBF / FBKKKKKBF / FBBBBBBBF / BFFBBBFFB
- Floors 4 through 6 · BFGGGGGFB / FBKKBKKBF / GBKKBKKBG / GBKKBKKBG / GBKKBKKBG / GBKKBKKBG / GBKKBKKBG / FBKKBKKBF / BFGGGGGFB
- Floors 7 through 8 · BBBBFBBBB / BFFBBBFFB / BBKKKKKBB / BBKKKKKBB / BBKKKKKBB / BBKKKKKBB / BBKKKKKBB / BFFBBBFFB / BBBBFBBBB
- Floor 9 · BBBBBBBBB / BFFBBBFFB / BFBBKBBFB / BFBBKBBFB / BFBBKBBFB / BFBBKBBFB / BFBBKBBFB / BFFBBBFFB / BBBBBBBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:14" />
