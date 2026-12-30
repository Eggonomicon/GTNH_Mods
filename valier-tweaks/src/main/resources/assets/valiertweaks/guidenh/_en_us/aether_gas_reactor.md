---
item_ids:
  - valiertweaks:grand_machine_6:2
navigation:
  title: "Aether Gas Reactor"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:2
  position: 124
---

# Aether Gas Reactor

<FloatingImage src="/pictures/aether_gas_reactor.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:2" />
</GameScene>

Recover heat and steam together. Cooling with IC2 coolant, distilled water or both shortens the burn. Use one finished TRISO material per barrel. Keep mixed beds on the original High Temperature Gas-cooled Reactor.

## Build two separate circuits

1. Put the donor reactor between IV input and output fluid hatches. On the middle row put the IV input bus, IV energy hatch and maintenance hatch. On the last row put the IV circuit, Runic Brass Core and IV output bus.
2. Project from the front centre at ground level. Leave the 13 wide, 7 deep interior clear on floors two through nine. Fit an IV [Voltage Core](voltage_cores.md), select **Heat** and leave the dial at any setting.
3. Fill both trays left to right in row order. Use ordinary unlinked packed barrels for positions 1 to 4. Use plain stacks for 5 to 17. In the final slot install a separate packed fuel barrel. Do not connect any of these barrels to a storage link.

| Left tray | Contents | Right tray | Contents |
| --- | --- | --- | --- |
| 1 | 273 Beryllium Integrated Reactor Casings | 10 | 20 Refined Graphite Blocks |
| 2 | 272 Pressure Containment Casings | 11 | 17 steel pipe casings |
| 3 | 164 Tungsten Frames | 12 | 3 pump casings |
| 4 | 162 Graphite Moderator Casings | 13 | 2 motor casings |
| 5 | 45 tungstensteel pipe casings | 14 | 1 processor casing |
| 6 | 41 insulated fluid pipe casings | 15 | IV fluid input hatch |
| 7 | 30 titanium pipe casings | 16 | IV fluid input hatch |
| 8 | 24 cable casings | 17 | IV fluid output hatch |
| 9 | 23 IV machine casings | 18 | LV or higher barrel of 100 to 10,000 matching TRISO |

## First run

Meter exactly **512,000 mB helium** and turn off automatic refilling for this measurement. Start with **10,000 finished Glowstone TRISO** in the fuel barrel. Connect two input lines, one for ordinary IC2 coolant and the other for distilled water. Use two receivers and keep draining throughout the test. The steam will not fit in the machine.

| Input for the first cycle | What to collect |
| --- | --- |
| 801,132 mB IC2 coolant | 801,132 mB hot IC2 coolant |
| 160,186 mB distilled water | 25,629,760 mB steam |
| 512,000 mB helium | 511,744 mB left in the reservoir |
| 10,000 finished fuel | 9,985 whole pieces in the barrel and 14 spent pieces in the output |

The barrel keeps the unused fraction of the fifteenth piece, about 0.841, as prepaid fuel. Keep using this same barrel to spend that credit. A second cycle starts with a different fuel amount. Compare speeds with identical starting loads.

## Speed and power

Use a full helium charge for the lowest pump cost. With the trial above expect 1,459.2 EU per tick. The blue side vessels light under load. Violet rings mark paid extra work.

| Speed | Ticks with both lines full | Pump EU | Total magic at IV |
| --- | --- | --- | --- |
| Normal | 80 | 116,736 | 0 |
| x2 | 40 | 58,368 | 400 |
| x3 | 27 | 39,398.4 | 530 |
| x4 | 20 | 29,184 | 800 |

At x3 the last step needs only x2. If either return line falls behind, compare the same barrel load at normal speed with both drains open.

## Recover a pause

Check the steam outlet first. Drain the hot coolant separately. If the pump is short of power, top up the helium before adding energy hatches. Stop automatic input and select **Drain** to recover fluids and pause a paid order. Keep the sealed barrel for resuming that order. Check the chamber and both trays before switching back to Heat.

## Structure

15 wide, 9 deep and 10 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 309 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 120 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 180 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBBBBCBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBHBBBBBBBBBHBB
- Floors 2 through 3 · FGGFBGGFGGBFGGF / G.............G / G.............G / G.............G / G.............G / G.............G / G.............G / G.............G / FGGFBGGFGGBFGGF
- Floor 4 · FBBFBFFKFFBFBBF / F.............F / F.............F / F.............F / F.............F / F.............F / F.............F / F.............F / FBBFBFFKFFBFBBF
- Floors 5 through 6 · FGGFBGGFGGBFGGF / G.............G / G.............G / G.............G / G.............G / G.............G / G.............G / G.............G / FGGFBGGFGGBFGGF
- Floor 7 · FBBFBFFKFFBFBBF / F.............F / F.............F / F.............F / F.............F / F.............F / F.............F / F.............F / FBBFBFFKFFBFBBF
- Floors 8 through 9 · FGGFBGGFGGBFGGF / G.............G / G.............G / G.............G / G.............G / G.............G / G.............G / G.............G / FGGFBGGFGGBFGGF
- Floor 10 · BBKBBBBKBBBBKBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBKBBBBKBBBBKBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:2" />
