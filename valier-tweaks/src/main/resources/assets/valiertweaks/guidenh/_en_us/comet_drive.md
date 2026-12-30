---
item_ids:
  - valiertweaks:grand_machine_6:12
navigation:
  title: "Comet Drive"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:12
  position: 134
---

# Comet Drive

<FloatingImage src="/pictures/comet_drive.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:12" />
</GameScene>

## Why build it

Turn rocket fuel into electric power when you have propellant and carbon dioxide to spare. A steady load lets the chamber reach working speed. Test it on its own line first.

## Build an air corridor

Place a Rocketdyne F-1A Engine between two LuV circuits. In the second row place a maintenance hatch, an IV hull and an IV muffler. Finish with a Runic Brass Core between two brass plates.

Face the controller toward the receiver. Leave one clear block alongside each intake, one block above floor level and two through seven blocks behind the controller on both sides. Leave air directly behind the centre of the rear nozzle. Choose a dimension with breathable intake air. Avoid the Nether and Toxic Everglades.

Fit an IV or better [Voltage Core](voltage_cores.md) and leave the following fittings installed.

| Slot | Stock |
| --- | --- |
| 1 | 62 Turbodyne Casings |
| 2 | 8 Inconel Reinforced Casings |
| 3 | 12 ordinary Air Intake Hatches |
| 4 | 4 IV fluid input hatches |
| 5 | 1 standard or supported multi-amp dynamo matching the core |

## Measure one ignition

Fit an IV core and a 4 A IV dynamo. Give the front receiver enough free capacity. Start with 10 mB carbon dioxide and a metered feed of RP-1 Rocket Fuel. Leave liquid hydrogen disconnected. Hold the fuel at 100 mB for each ignition and observe the draw. Check for 90 mB of propellant used per interval and allow about 334 ticks for the first delivery from cold. The shaft keeps warming after that. At full speed this test targets 24,912 EU per tick.

Carbon dioxide is prepaid in small doses. A plain 1 mB dose covers 72 productive ticks at the original engine rate. Cooling uses 3 mB for that interval. Liquid hydrogen is drawn automatically if enough is present. Compare only with ample fuel. A 100 mB test uses 20 mB of coolant on the first cooled batch and gives the same warm output. Richer feeds benefit from cooling. Check the receiver capacity before connecting it.

The cyan side lamps and amber exhaust show work. The front igniter and rear collar rotate. If the motor stalls check the twelve breathing spaces, the exhaust, the carbon dioxide supply and the dynamo rating.

## Try a paid boost

Use a cable and receiver rated for the extra packets. At x4 with a charged IV core expect up to 99,648 EU per tick and 40 magic spent on each full boosted tick. Watch the violet ignition ring and six lit crowns. Keep optional liquid hydrogen separate when comparing ordinary and paid performance.

## Structure

3 wide, 9 deep and 3 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 41 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 15 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / BBB / BBB / BBB / BBB / BBB / BBB / BBB / HBH
- Floor 2 · BKB / FKF / GKG / GKG / GKG / GKG / GKG / GKG / BKB
- Floor 3 · BBB / FBF / FGF / BKB / FGF / BKB / FGF / BKB / BBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:12" />
