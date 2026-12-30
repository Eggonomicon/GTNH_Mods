---
item_ids:
  - valiertweaks:grand_machine_6:8
navigation:
  title: "Astral Choir"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:8
  position: 130
---

# Astral Choir

<FloatingImage src="/pictures/astral_choir.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:8" />
</GameScene>

## Why build it

Recover EU and cooled material from plasma. Each mB of helium plasma used gives one mB of helium back. Keep a return line open before feeding the next batch. This stage takes a registered plasma fuel. Use the [Starfire Choir](starfire_choir.md) for ordinary turbine gases.

## Assemble the controller

Combine nine inputs in the ZPM assembler. Allow 60 seconds at 122,880 EU per tick before assembler boosts.

- One XL Plasma Turbine and one each of the ZPM fluid input and output hatches
- One ZPM dynamo, one maintenance hatch and seven Steel Gearbox Casings
- One ZPM circuit, two brass plates and one Runic Brass Core

Build the projection with the front facing a ZPM-rated receiver or better. Fit a ZPM or higher [Voltage Core](voltage_cores.md). No exhaust stack is needed above the two high rings.

## Prepare the turbine

Fit twelve healthy turbine rotors with a single size and primary material. Fill the first tray and the first three slots in the second tray. Pack the following three barrels separately. Use ordinary unlinked barrels and keep the exact counts in place.

| Second tray | Contents |
| --- | --- |
| 4 | 352 Reinforced Plasma Turbine Casings in a barrel |
| 5 | 72 Tungstensteel Pipe Casings in a barrel |
| 6 | 100 Naquadah coils in a barrel |
| 7 | 36 matching tiered glass blocks |
| 8 | 32 Tungstensteel frames |
| 9 | 16 turbine shafts |

## Follow the helium

Select Tight. With twelve Small Steel turbine rotors, fill the inlet with helium plasma and connect the cooled helium outlet to a separate tank. Watch the two hoops light as power flows. The shaft needs time to reach its best speed.

For helium plasma worth 81,920 EU per mB, the full-speed trial uses about 98 mB over 20 ticks. Watch a full interval because the rotor speeds up in steps. Expect three packets of 125,105 EU per tick, for 375,315 EU in all. At x4 a receiver that accepts twelve packets can take 1,501,260 EU per tick for 56 magic with the ZPM core. The plasma cost stays the same. Measure actual packet acceptance and the retained fraction before comparing two runs.

Check the inlet grade if the turbine will not start. A blocked helium receiver or a power sink below the required voltage can stop useful work. Check rotor wear before increasing speed. The violet outer rings appear only when magic pays for extra output accepted by the receiver.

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

<RecipesFor id="valiertweaks:grand_machine_6:8" />
