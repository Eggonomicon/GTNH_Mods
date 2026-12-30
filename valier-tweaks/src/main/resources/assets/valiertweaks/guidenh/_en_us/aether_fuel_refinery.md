---
item_ids:
  - valiertweaks:grand_machine_5:15
navigation:
  title: "Aether Fuel Refinery"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:15
  position: 121
---

# Aether Fuel Refinery

<FloatingImage src="/pictures/aether_fuel_refinery.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:15" />
</GameScene>

Mix one reactor fuel at a time. This still uses fluids directly. It does not crack salt or take solid cells. Match the exact formula on the fission fuel page in NEI.

## Make the still

1. Put the Reactor Fuel Processing Plant between two EV fluid input hatches. Below it put a LuV machine hull between a LuV circuit on the left and an EV fluid output hatch on the right. Centre a Runic Brass Core between two brass plates on the bottom row.
2. Project from the front centre. Keep the block just behind the rear centre of the second floor clear. There must be air there even with pollution off.
3. Fit an EV [Voltage Core](voltage_cores.md) for the first trial. Keep the following hardware installed.

| Slot | Contents |
| --- | --- |
| 1 | 17 Hastelloy-N sealant blocks |
| 2 | 7 Hastelloy-X structural blocks |
| 3 | 5 Incoloy-DS fluid containment blocks |
| 4 | 4 Reactor II shields |
| 5 | Maintenance hatch |
| 6 | LuV muffler |
| 7 | One ordinary EV or higher energy hatch |
| 8 | EV fluid input hatch for a third input |
| 9 | A second EV fluid input hatch for a fourth input |

## First fuel

Use four dedicated feeds. Both extra input hatches must be in place. Meter exactly one batch first.

| Feed | mB |
| --- | --- |
| Lithium fluoride | 550 |
| Beryllium fluoride | 150 |
| Zirconium tetrafluoride | 60 |
| Molten uranium-235 | 240 |

Check the receiving tank for **1,000 mB LiFBeF2ZrF4U235**. This is the U-235 blend. Keep it separate from the uranium tetrafluoride blend. Do not substitute an isotope or the wrong fluid form.

With EV hardware and no upgrades, expect 14,400 ticks at 1,536 EU per tick, where the plant it replaces takes 36,000 at 1,920. The sight glass lights and the steel wheel turns. At charged x4, expect 3,600 ticks and 32 magic per tick. Supply the whole run, 115,200 magic in total. The violet orbit disappears when payment stops.

## Change formula

Clear stray fluids and start with only the ingredients shown in NEI. Two different inputs fit with no extensions. Fit the extra hatches before connecting more. Raise both the energy hatch and core to IV for IV blends. Empty the receiver before introducing a third output type. If it stops, check back pressure, the muffler, rear air and power before taking hardware out.

## Structure

3 wide, 3 deep and 8 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 5 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 7 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 7 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / HBH / HHH
- Floor 2 · FHF / KBK / FHF
- Floors 3 through 4 · .G. / GKG / .G.
- Floor 5 · .F. / FKF / .F.
- Floors 6 through 7 · .G. / GKG / .G.
- Floor 8 · ... / .B. / ...

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:15" />
