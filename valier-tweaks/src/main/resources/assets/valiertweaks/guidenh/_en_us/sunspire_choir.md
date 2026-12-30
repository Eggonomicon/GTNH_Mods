---
item_ids:
  - valiertweaks:grand_machine_6:6
navigation:
  title: "Sunspire Choir"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:6
  position: 128
---

# Sunspire Choir

<FloatingImage src="/pictures/sunspire_choir.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:6" />
</GameScene>

## Why build it

Make one steam supply work in three stages. The Sunspire Choir turns supercritical steam into superheated steam for the Gale Choir. The Gale feeds the Tempest, which returns distilled water. Connect the exhaust to the [Gale Choir](gale_choir.md).

## Fit the pressure stage

1. Place the XL SC Steam Turbine between ZPM fluid input and output hatches. Set the ZPM dynamo, maintenance hatch and ZPM circuit across the middle. Put the Runic Brass Core between two brass plates at the bottom.
2. Build the projection. Fit a ZPM or better [Voltage Core](voltage_cores.md). Connect the front to a rated receiver. Keep the entire shell loaded.
3. Install twelve healthy turbine rotors of identical size and primary material. Complete both trays as shown below. The barrels must be packed separately and unlinked.

| Position | Contents |
| --- | --- |
| First tray | Nine rotors |
| Second tray, first three | Three more rotors |
| Second tray, slot 4 | A barrel containing 440 Reinforced SC Steam Turbine Casings |
| Second tray, slot 5 | A barrel containing 100 Black Plutonium Item Pipe Casings |
| Second tray, slot 6 | 36 matching tiered glass blocks |
| Second tray, slot 7 | 34 Naquadah frames |
| Second tray, slot 8 | 20 MV Superconducting Solenoid Coils |
| Second tray, slot 9 | 16 turbine shafts |

## Follow a bucket

Choose Tight and feed supercritical steam. Each 1,000 mB spent gives 1,000 mB of IC2 superheated steam. This stage does not condense water. For a dense supply use a separate line. Each 1,000 mB of dense supercritical steam returns 1,000 mB of dense superheated steam.

With default Small Steel rotors and enough demand, let the shaft reach speed. In Tight, 9,600 mB of supercritical steam per tick should return 9,600 mB of IC2 superheated steam and deliver one 8,976 EU packet per tick. If power is low, check the receiver, the steam grade and wear on all twelve rotors. Loose changes the balance between throughput and efficiency.

## Try a paid boost

Fit a receiver that can take four full packets each tick. At x4 expect 35,904 EU per tick for 56 magic with the same steam and a ZPM core. The moving wheel indicates work. The violet outer rim appears only when an extra packet was accepted and billed. An empty charge reserve leaves ordinary generation available.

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

<RecipesFor id="valiertweaks:grand_machine_6:6" />
