---
item_ids:
  - valiertweaks:grand_machine_8:2
navigation:
  title: "Aether Wyrm Spire"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:2
  position: 156
---

# Aether Wyrm Spire

<FloatingImage src="/pictures/aether_wyrm_spire.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:2" />
</GameScene>

## Build the Spire

Research and make a Draconic Evolution Fusion Crafter first. Combine the actual controller in a UEV assembler with 43 DEFC Base Casings, UV energy hatch, UV input and output buses, UV fluid input and output hatches, a maintenance hatch and a Runic Brass Core. Allow 60 seconds at UEV recipe power.

Project five wide, ten high and five deep. The eight central floors have a spine with four braces. Two glass rings surround it. Fit a UV or higher [Voltage Core](voltage_cores.md).

## Fit the second tray

1. 32 DEFC Casings of one tier from one to five.
2. 32 Fusion Casings of one grade. Use grade two for tier four or five.
3. Eight Fusion Coil blocks.
4. Leave this empty at UV. Above UV install one standard energy hatch matching the core.

Keep the other five positions empty. Higher casing tiers help with overclocking. They do not unlock research.

## Make a Draconic Core

At UV use four Osmiridium Plates, one Ichorium Plate, one Quantum Eye and a Draconic schematic. Put them in the first tray. Supply 1,440 mB molten Sunnarium. Check for one Draconic Core after 200 ticks and retrieve the same schematic. The egg burns orange while working. Violet horns light when magic pays for more speed.

## Make Dragonblood

Use tier two and UHV. Set circuit 1, install a dragon egg and add 64 Awakened Draconium Dust. Supply 144 mB radon plasma. Expect 288 mB molten Dragonblood in 2,100 ticks without losing the egg. For the comb route clear the circuit, add one Dragonblood comb and replace the plasma charge with 216 mB radon plasma. The recipe consumes the comb and returns 432 mB molten Dragonblood in 1,400 ticks.

If it stops, check both casing grades, the selector, the retained item and the output tanks. Keep spare capacity for the result before you start.

## Structure

5 wide, 5 deep and 10 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 38 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 40 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 9 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BBBBB / BBBBB / BHBHB
- Floors 2 through 3 · ..... / ..F.. / .FKF. / ..F.. / .....
- Floor 4 · GGGGG / G.F.G / GFKFG / G.F.G / GGGGG
- Floors 5 through 6 · ..... / ..F.. / .FKF. / ..F.. / .....
- Floor 7 · GGGGG / G.F.G / GFKFG / G.F.G / GGGGG
- Floors 8 through 9 · ..... / ..F.. / .FKF. / ..F.. / .....
- Floor 10 · BBBBB / BGGGB / BGKGB / BGGGB / BBBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_8:2" />
