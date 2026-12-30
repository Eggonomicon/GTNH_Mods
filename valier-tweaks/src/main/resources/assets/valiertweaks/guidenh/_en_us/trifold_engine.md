---
item_ids:
  - valiertweaks:grand_machine_6:11
navigation:
  title: "Trifold Engine"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:11
  position: 133
---

# Trifold Engine

<FloatingImage src="/pictures/trifold_engine.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:11" />
</GameScene>

## Why build it

The Trifold Engine runs on a choice of diesel, gas or rocket fuel. Combustion promoter raises the energy recovered from a measured fuel batch. Start with two small tanks so you can see what it spent. Only feed one fuel at a time. Check that it has a valid entry in the diesel, gas turbine or rocket fuel list.

## Assemble the fuel line

Place the Universal Chemical Fuel Engine between two LuV fluid input hatches. Put a LuV circuit between a maintenance hatch and a LuV muffler in the middle row. Finish with a Runic Brass Core between two brass plates.

Build the projection from the floor. The controller faces the power receiver. Leave clear air directly over the rear flue, seven blocks behind the front and seven above the controller. Fit a LuV or better [Voltage Core](voltage_cores.md).

| Slot | Permanent fitting |
| --- | --- |
| 1 | Unlinked barrel packed with 114 Stable Titanium Casings |
| 2 | Separate barrel packed with 72 PTFE frames |
| 3 | 39 Chemically Inert Casings |
| 4 | 20 Engine Intake Casings |
| 5 | 12 Titanium Pipe Casings |
| 6 | 10 Titanium Firebox Casings |
| 7 | One standard or supported multi-amp dynamo matching the core |

Leave slots 8 and 9 empty. Keep the seven fittings installed. The second fluid input is for combustion promoter. Look for **combustionpromotor** in the fluid registry.

## Measure one run

Start with a standard LuV dynamo and LuV core. Put 10,000 mB hydrogen in one line and 1,000 mB promoter in the other. Disable both refills. Give the front receiver room to take the whole batch. The trial uses hydrogen at 20 EU per mB.

At normal speed look for ten ticks of 22,118 EU, or 221,180 EU in total. The three amber retorts and front wheel show work. A blocked receiver delays ignition. If it stops after ignition, restore the receiver and let the engine finish. Already purchased energy survives a change of feed.

## Try a paid increase

Start a fresh trial. With x4, space for four packets and a charged LuV core, expect 88,472 EU per tick and 48 magic spent on each full boosted tick. Violet seals appear when extra power reaches the receiver. Check cable voltage and amperage first.

If the engine idles, check all seven slots, the open flue and the two inputs. An oversized feed can be split across runs to fit the installed dynamo. Change one quantity at a time. Too little promoter wastes fuel efficiency.

## Structure

7 wide, 9 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 153 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 48 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 58 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 100 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBBBBBB / BBBBBBB / BBBBBBB / BBBBBBB / BBBBBBB / BBBBBBB / BHBBBHB
- Floor 2 · FBBBBBF / FBBKBBF / .BBKBB. / FBBKBBF / .BBKBB. / FBBKBBF / .BBKBB. / FBBKBBF / FBBBBBF
- Floor 3 · FGBKBGF / GKFKFKG / .KKKKK. / GKFKFKG / .KKKKK. / GKFKFKG / .KKKKK. / GKFKFKG / FGBKBGF
- Floor 4 · FGBKBGF / GKKKKKG / .GK.KG. / GKKKKKG / .GK.KG. / GKKKKKG / .GK.KG. / GKKKKKG / FGBKBGF
- Floor 5 · FBBKBBF / FKBBBKF / .GK.KG. / FKBBBKF / .GK.KG. / FKBBBKF / .GK.KG. / FKBBBKF / FBBKBBF
- Floor 6 · .BGKGB. / FKGGGKF / .GK.KG. / FKGGGKF / .GK.KG. / FKGGGKF / .GK.KG. / FKGGGKF / .BGKGB.
- Floor 7 · ....... / .BBKBB. / ..BBB.. / .BBKBB. / ..BBB.. / .BBKBB. / ..BBB.. / ..BKB.. / .......

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:11" />
