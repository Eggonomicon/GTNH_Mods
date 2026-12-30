---
item_ids:
  - valiertweaks:grand_machine_6:5
navigation:
  title: "Gale Choir"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:5
  position: 127
---

# Gale Choir

<FloatingImage src="/pictures/gale_choir.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:5" />
</GameScene>

## Why build it

Recover power before ordinary steam reaches the Tempest Choir. The Gale Choir takes high-pressure steam and gives you a second chance to drive a turbine with its exhaust. Connect the exhaust to the [Tempest Choir](tempest_choir.md).

## Fit the pressure stage

1. Place the XL HP Steam Turbine between IV fluid input and output hatches. Set the IV dynamo, maintenance hatch and IV circuit across the middle. Put the Runic Brass Core between two brass plates at the bottom.
2. Build the projection. Fit an IV or better [Voltage Core](voltage_cores.md). Connect the front to a rated receiver. Keep the entire shell loaded.
3. Install twelve healthy turbine rotors of identical size and primary material. Complete both trays as shown below. The barrels must be packed separately and unlinked.

| Position | Contents |
| --- | --- |
| First tray | Nine rotors |
| Second tray, first three | Three more rotors |
| Second tray, slot 4 | A barrel containing 440 Reinforced HP Steam Turbine Casings |
| Second tray, slot 5 | A barrel containing 100 Titanium Pipe Casings |
| Second tray, slot 6 | 36 matching tiered glass blocks |
| Second tray, slot 7 | 34 Titanium frames |
| Second tray, slot 8 | 20 MV Superconducting Solenoid Coils |
| Second tray, slot 9 | 16 turbine shafts |

## Follow a bucket

Choose Tight and feed IC2 superheated steam. Each 1,000 mB spent gives 1,000 mB of ordinary steam. This stage does not condense water. For a dense supply use a separate line. Each 1,000 mB of dense superheated steam returns 1,000 mB of dense steam.

With default Small Steel rotors and enough demand, let the shaft reach speed. In Tight, 9,600 mB of IC2 superheated steam per tick should return 9,600 mB of ordinary steam and deliver two 4,488 EU packets per tick. If power is low, check the receiver, the steam grade and wear on all twelve rotors. Loose changes the balance between throughput and efficiency.

## Try a paid boost

Fit a receiver that can take eight full packets each tick. At x4 expect 35,904 EU per tick for 40 magic with the same steam and an IV core. The moving wheel indicates work. The violet outer rim appears only when an extra packet was accepted and billed. An empty charge reserve leaves ordinary generation available.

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

<RecipesFor id="valiertweaks:grand_machine_6:5" />
