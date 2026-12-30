---
item_ids:
  - valiertweaks:grand_machine_6:7
navigation:
  title: "Starfire Choir"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:7
  position: 129
---

# Starfire Choir

<FloatingImage src="/pictures/starfire_choir.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:7" />
</GameScene>

## Why build it

Power a line from surplus fuel gas. The Starfire Choir uses twelve rotors and four roof vents. It sends power forward without a steam or water return. Keep this line separate from the steam Choirs. Check the fuel value in NEI before choosing a gas.

## Assemble the controller

Load the following nine inputs into a LuV assembler. The run takes 60 seconds at 30,720 EU per tick before machine boosts.

- One XL Gas Turbine, one LuV fluid input hatch and four LuV mufflers
- One LuV dynamo, one maintenance hatch and seven Steel Gearbox Casings
- One LuV circuit, two brass plates and one Runic Brass Core

Build the projection with the front facing a LuV-rated receiver or better. Keep clear air directly above all four outlets. They sit two blocks left and right of the centre line, two and six blocks behind the controller. The four roof stacks glow amber during work.

## Fill the trays

Install a LuV or better [Voltage Core](voltage_cores.md). Place one healthy turbine rotor in each slot of the first tray and the first three slots of the second. Match size and primary metal on all twelve. Prepare four separate unlinked packed barrels.

| Second tray | Stock in place |
| --- | --- |
| 4 | Barrel with 346 Reinforced Gas Turbine Casings |
| 5 | Barrel with 76 Steel Pipe Casings |
| 6 | Barrel with 104 identical tiered glass blocks |
| 7 | Barrel with 80 Stainless Steel frames |
| 8 | 20 MV Superconducting Solenoid Coils |
| 9 | 16 turbine shafts |

## Try one gas

Select Tight and twelve Small Steel rotors. Feed hydrogen alone. With the default trial value of 20 EU per mB and full demand, look for 480 mB spent per tick and 8,976 EU delivered after spin-up. If the pack changes its fuel value, compare using the installed recipe. Benzene cannot run this turbine.

At x4, four accepted packets give 35,904 EU per tick for the same hydrogen and 48 magic with a LuV core. Violet rings appear when the receiver takes the extra power. Try Loose to compare fuel use. If the turbine falls silent, check blade wear, the four barrel counts, roof clearance and the receiving cable.

## Structure

9 wide, 9 deep and 9 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 370 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 116 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 122 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 118 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBHBBBHBB
- Floor 2 · FFBBKBBFF / FBBBKBBBF / FBBBKBBBF / FBBBKBBBF / FKKKKKKKF / FBBBKBBBF / FBBBKBBBF / FBBBKBBBF / FFBBKBBFF
- Floor 3 · FFGGKGGFF / FGBBKBBGF / FGBBKBBGF / FGBBKBBGF / GKKKKKKKG / FGBBKBBGF / FGBBKBBGF / FGBBKBBGF / FFGGKGGFF
- Floors 4 through 6 · FGGGKGGGF / GBBBKBBBG / GBBBKBBBG / GBBBKBBBG / GKKKKKKKG / GBBBKBBBG / GBBBKBBBG / GBBBKBBBG / FGGGKGGGF
- Floor 7 · FFGGKGGFF / FGBBKBBGF / FGBBKBBGF / FGBBKBBGF / GKKKKKKKG / FGBBKBBGF / FGBBKBBGF / FGBBKBBGF / FFGGKGGFF
- Floor 8 · FFBBKBBFF / FBBBKBBBF / FBBBKBBBF / FBBBKBBBF / FKKKKKKKF / FBBBKBBBF / FBBBKBBBF / FBBBKBBBF / FFBBKBBFF
- Floor 9 · FFBBBBBFF / FBBBKBBBF / FBBBKBBBF / FBBBKBBBF / BKKKKKKKB / FBBBKBBBF / FBBBKBBBF / FBBBKBBBF / FFBBBBBFF

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:7" />
