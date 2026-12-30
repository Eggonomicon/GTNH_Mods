---
item_ids:
  - valiertweaks:grand_machine_7:8
navigation:
  title: "Aether Eternal Well"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:8
  position: 146
---

# Aether Eternal Well

<FloatingImage src="/pictures/aether_eternal_well.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:8" />
</GameScene>

## Survey a fluid field

Look for underground fluid in the chunk that will hold the controller. A nearby deposit alone will not start a well. Survey before spending the donor.

## Assemble at UHV

Use the Infinite Fluid Drilling Rig, a UHV energy hatch and UHV output hatch, a UV input bus, a maintenance hatch, 38 mining neutronium casings, 38 Neutronium frames, eight Infinity sheets and a Runic Brass Core. Allow 60 seconds at 1,966,080 EU per tick. See NEI for the exact grades.

Build the nine by nine projection fourteen blocks tall with four hatches. Keep its footprint loaded and authorized for mining. Fit a UHV or better [Voltage Core](voltage_cores.md). Keep another 64 mining neutronium casings in slot 1. Fill slots 2 through 5 with 20 tiered glass, 12 iridium plated casings, 12 advanced computer casings and nine PBI pipes respectively. These parts stay installed. Leave slots 6 to 9 empty.

## Try one chunk

Select 1x1 and leave the magic supply disconnected. Supply 33,030,144 EU for a normal 20 tick pulse. For example, a reading of 500,000 raw units should yield 7,000 mB in that pulse. Route the first fluid to a matching tank. Switch to 2x2, 4x4 or 8x8 when you have storage. The well samples a field aligned to the underground deposit. It leaves the shared deposit intact.

Only matching loaded cells with mining permission count. A larger setting cannot force chunks to load. Check rights under the controller first if the aqua head goes dark. Check fittings and output room next. The violet rings show paid acceleration. Budget 360 magic for a doubled pulse or 1,440 for a quadrupled pulse.

## Structure

9 wide, 9 deep and 14 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 432 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 300 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 224 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 173 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 4 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BHBHBHBHB
- Floor 2 · BBBBBBBBB / BFFBBBFFB / BFKKKKKFB / BBKGGGKBB / BBKGKGKBB / BBKGGGKBB / BFKKKKKFB / BFFBBBFFB / BBBBBBBBB
- Floors 3 through 6 · FFBBBBBFF / FFGGGGGFF / BGFFKFFGB / BGFKKKFGB / BGKKKKKGB / BGFKKKFGB / BGFFKFFGB / FFGGGGGFF / FFBBBBBFF
- Floor 7 · BBBBBBBBB / BFFBBBFFB / BFKKKKKFB / BBKGGGKBB / BBKGKGKBB / BBKGGGKBB / BFKKKKKFB / BFFBBBFFB / BBBBBBBBB
- Floors 8 through 11 · FFBBBBBFF / FFGGGGGFF / BGFFKFFGB / BGFKKKFGB / BGKKKKKGB / BGFKKKFGB / BGFFKFFGB / FFGGGGGFF / FFBBBBBFF
- Floor 12 · BBBBBBBBB / BFFBBBFFB / BFKKKKKFB / BBKGGGKBB / BBKGKGKBB / BBKGGGKBB / BFKKKKKFB / BFFBBBFFB / BBBBBBBBB
- Floors 13 through 14 · BBBBBBBBB / BFFFGFFFB / BFGGGGGFB / BFGKKKGFB / BGGKKKGGB / BFGKKKGFB / BFGGGGGFB / BFFFGFFFB / BBBBBBBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:8" />
