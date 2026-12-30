---
item_ids:
  - valiertweaks:grand_machine_6:0
navigation:
  title: "Aether Salt Reactor"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:0
  position: 122
---

# Aether Salt Reactor

<FloatingImage src="/pictures/aether_salt_reactor.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:0" />
</GameScene>

Use the [Aether Fuel Refinery](aether_fuel_refinery.md) to prepare fuel. This generator puts EU out through the controller face. Give each fluid product a way out too. The controller consumes its reactor charge once per burn.

## Build the shield

1. Put a Liquid Fluoride Thorium Reactor between two IV fluid input hatches. Centre an IV circuit between two IV fluid output hatches. Put a Runic Brass Core between two more IV outputs on the bottom row.
2. Use the projector from the centre of the front edge. Leave a five by five air chamber on floors two and three. The roof is solid. Leave air above all four vents, one block either side of centre at depths two and four from the front.
3. Put a receiver directly in front. For the first test use an EV [Voltage Core](voltage_cores.md) and four identical EV dynamo hatches. Fit plain hardware. Leave these items installed.

| Slot | Component |
| --- | --- |
| 1 and 2 | 64 and 18 Reactor I casings |
| 3 | 48 Reactor II shields |
| 4 through 7 | One matching ordinary dynamo hatch per slot |
| 8 | Four IV mufflers together |
| 9 | Maintenance hatch |

## First burn

1. From the first U-235 blend, send **100 mB LFTR Fuel 1**. Keep the rest out until the test finishes. Pipe in **200 mB Lithium Tetrafluoroberyllate** separately.
2. Leave space for U Salt, T Salt, uranium hexafluoride and the possible trace of uranium-233. Do not wait for a trace to prove completion. Route the salt into the processing line.
3. Wait **2,500 ticks** for the initial warm-up. The first accepted packet commits the fluids. A receiver that takes 32 A of EV has all 72,089,600 EU after 1,100 more ticks: twice the power of the reactor it replaces, and a tenth more from the same fuel. The side windows glow and the copper rotor turns. The paid violet rings appear when a wider line actually takes boosted output.
4. Repeat using powered x4 and a line rated to carry 128 A at EV. Full discharge takes 275 ticks after warm-up. Compare **the same total EU** before and after. A restricted receiver slows discharge. Do not raise the packet voltage to compensate.

## Change fuel

The fuel sets the packet voltage. A higher [core](voltage_cores.md) does not raise the rating of a low-tier fuel. Raise both the core and the four matching dynamos to at least the fuel tier.

| 100 mB fuel | Output | Energy per burn | Main returns in mB |
| --- | --- | --- | --- |
| Fuel 1 | EV | 72,089,600 | 25 U Salt, 50 T Salt, 6 uranium hexafluoride |
| Fuel 2 | IV | 288,358,400 | 50 U Salt, 100 TB Salt, 15 uranium hexafluoride |
| Fuel 3 | LuV | 1,153,433,600 | 100 U Salt, 200 TB Salt, 30 uranium hexafluoride |

Use 200 mB of the same carrier each time. Empty the receiver and process spent fluids before changing grade. Review the exact registered routes in NEI. If output pauses, clear the flues, load the receiver, restore the matching fittings and drain any blocked product. Let a paid burn finish before dismantling.

## Structure

7 wide, 7 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 73 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BKBBBKB / BBFBFBB / BBBKBBB / BBFBFBB / BKBBBKB / BHBBBHB
- Floors 2 through 3 · FGGFGGF / G.....G / G.....G / F.....F / G.....G / G.....G / FGGFGGF
- Floor 4 · FBBBBBF / BKBBBKB / BBFBFBB / BBBKBBB / BBFBFBB / BKBBBKB / FBBBBBF

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:0" />
