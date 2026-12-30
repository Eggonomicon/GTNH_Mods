---
item_ids:
  - valiertweaks:grand_machine_6:4
navigation:
  title: "Tempest Choir"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:4
  position: 126
---

# Tempest Choir

<FloatingImage src="/pictures/tempest_choir.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:4" />
</GameScene>

## Why build it

Use ordinary steam twice. The Tempest Choir drives a generator and sends distilled water back to the boiler. A stopped return line stops the generator too. Use the [Cascade](aether_cascade.md) below its superheated threshold or take ordinary steam from a boiler.

## Assemble the generator

1. Set an XL Steam Turbine between an EV fluid input hatch and an EV fluid output hatch. Across the middle place an EV dynamo, a maintenance hatch and an EV circuit. Put the Runic Brass Core between two brass plates in the bottom row.
2. Face the controller toward the energy receiver. Build the projection from the floor up. Fit an EV or better [Voltage Core](voltage_cores.md). Keep all nine levels loaded.
3. Put one real turbine rotor in each of the first nine positions and the first three positions of the next tray. Use twelve of one size and primary material. They wear while generating.
4. Finish the same tray with the six fittings below. Pack each large count into its own unlinked barrel. Keep all six in place.

| Tray two | Item | Amount |
| --- | --- | --- |
| 1 to 3 | Matching rotors | One per slot |
| 4 | Packed Reinforced Steam Turbine Casings | 440 |
| 5 | Packed Steel Pipe Casings | 100 |
| 6 | Registered HV or higher glass | 36 |
| 7 | Steel frames | 34 |
| 8 | MV Solenoid Superconductor Coils | 20 |
| 9 | Turbine shafts | 16 |

## Start in Tight

Use twelve Small Steel Turbine Rotors. Start with ordinary steam, an open distilled water return and a front receiver rated for the core. Give the shaft time to reach speed. Count the steam actually used. Every 160 mB returns 1 mB of distilled water. The turbine carries the fraction to the next tick.

On default steel stats, feed 9,600 mB per tick with an EV core. At full speed expect 60 mB of water and 4,488 EU per tick. Give the receiver room for three 1,496 EU packets per tick. Check the actual rotor stats if the pack changes the numbers.

A dense steam line has a different ratio. Use it on its own. A total of 1,601 mB of dense steam yields 10,000 mB of distilled water. Keep superheated steam off this machine.

## Follow the light

The blue centre and moving bearings show work. Loose favours throughput over efficiency. Switch back to Tight if steam runs low. No circuit selection is needed.

With enough charge and an EV receiver that accepts twelve packets per tick, the steel example reaches 17,952 EU per tick at x4. The violet rim means the extra output was accepted and paid for. A full boosted tick costs 32 magic. The same steam still gives the same water.

If the wheel stops, check output demand, the water drain, the two barrel counts and the wear on every rotor. Replace broken rotors with the same size and metal before restarting.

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

<RecipesFor id="valiertweaks:grand_machine_6:4" />
