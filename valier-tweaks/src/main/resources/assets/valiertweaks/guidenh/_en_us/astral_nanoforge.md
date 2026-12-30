---
item_ids:
  - valiertweaks:grand_machine_7:12
navigation:
  title: "Astral Nanoforge"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:12
  position: 150
---

# Astral Nanoforge

<FloatingImage src="/pictures/astral_nanoforge.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:12" />
</GameScene>

## Obtain the first Carbon Nanite

Do the Crystal Mainframe scan at ZPM. Look up the UV assembly-line Carbon Nanite recipe. Each run gives two for 10,000 mB UU-Matter and 4,608 mB Indalloy plus the listed parts. Make enough for the Carbon scan, the sixteen used in the Nano Forge controller and one spare for the new socket.

## Upgrade and fit

Put a UV input bus, the original Nano Forge and a UV output bus across the top row. Put a UV circuit between a maintenance hatch and a UV fluid input hatch. Put a Runic Brass Core between two brass plates below. Project nine blocks in each direction. Keep the central seven spaces above the base empty.

Use a UEV or higher [Voltage Core](voltage_cores.md) with two ordinary energy hatches matching the core in squares 5 and 6 of the second tray. Connect up to four amps. Use slots 1 and 2 for packed Valier barrels of the exact casing and frame quantities below. Slot 3 is for Tungstensteel gearboxes and slot 4 holds one tier nanite. Keep the last three squares empty.

| Tier | Radiant Naquadah Alloy Casings | Stellar Alloy frames | Gearboxes | Socket |
| --- | --- | --- | --- | --- |
| 1 | 521 | 170 | None | Carbon |
| 2 | 669 | 170 | 16 | Neutronium |
| 3 | 897 | 254 | 32 | Transcendent Metal |

## Test the first socket

At tier 1 put a Mysterious Crystal Lens, eight advanced casings of metadata 31776 and 64 SoC chips in the first tray. Use the NEI recipe to identify the exact casing. Add 200,000 mB UU-Matter. Collect 64 Carbon Nanites. The lens, both packed barrels and tier nanite remain installed.

At UEV, budget 8,000,000 EU per tick over 4,000 ticks. The full run costs 32 billion EU. Keep the grid connected because the UEV buffer alone cannot finish this order. The bright beam marks active processing. With enough magic the violet focusing rings signal paid acceleration. At x4 expect 1,000 ticks with 80 extra charge each tick. Check the core, both energy hatches, barrel counts, tier and output room first if it stalls. Use the original machine for tier 4.

## Structure

9 wide, 9 deep and 9 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 286 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 112 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 192 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 129 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBHBBBHBB
- Floor 2 · BBBBBBBBB / BFFBBBFFB / BFKKKKKFB / BBKGGGKBB / BBKG.GKBB / BBKGGGKBB / BFKKKKKFB / BFFBBBFFB / BBBBBBBBB
- Floors 3 through 4 · FBGGGGGBF / BFFGGGFFB / GFKKKKKFG / GGKGGGKGG / GGKG.GKGG / GGKGGGKGG / GFKKKKKFG / BFFGGGFFB / FBGGGGGBF
- Floor 5 · BBBBBBBBB / BFFBBBFFB / BFKKKKKFB / BBKGGGKBB / BBKG.GKBB / BBKGGGKBB / BFKKKKKFB / BFFBBBFFB / BBBBBBBBB
- Floors 6 through 7 · FBGGGGGBF / BFFGGGFFB / GFKKKKKFG / GGKGGGKGG / GGKG.GKGG / GGKGGGKGG / GFKKKKKFG / BFFGGGFFB / FBGGGGGBF
- Floor 8 · BBBBBBBBB / BFFBBBFFB / BFKKKKKFB / BBKGGGKBB / BBKG.GKBB / BBKGGGKBB / BFKKKKKFB / BFFBBBFFB / BBBBBBBBB
- Floor 9 · BBBBBBBBB / BFFBBBFFB / BFKKKKKFB / BBKGGGKBB / BBKGKGKBB / BBKGGGKBB / BFKKKKKFB / BFFBBBFFB / BBBBBBBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:12" />
