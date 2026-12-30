---
item_ids:
  - valiertweaks:grand_machine_6:13
navigation:
  title: "Aether Caustic Engine"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:13
  position: 135
---

# Aether Caustic Engine

<FloatingImage src="/pictures/aether_caustic_engine.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:13" />
</GameScene>

## Why build it

Burn an acid surplus for grid power. Draw from an overflow tank so this engine cannot empty your chemical line. The two illuminated vessels show conversion. The violet rings light when magic buys extra work.

## Make and fit the controller

Put an EV fluid input hatch, the Large Neutralization Engine and a maintenance hatch across the top. Place an EV hull between two EV circuits. Finish with a Runic Brass Core between two brass plates. Follow the projection below. Keep the two three-block columns inside the casing empty.

Install an EV to UV [Voltage Core](voltage_cores.md). Point the controller at a compatible power receiver. Keep the following stacks in place.

| Slot | Fit |
| --- | --- |
| 1 | 43 casings of one grade. Strengthened Inanimate, Precise Stationary or Ultimately Static |
| 2 | 34 plain PTFE frames |
| 3 | 15 PTFE pipe casings |
| 4 | 1 to 8 identical dynamos matching your core. Standard or supported multi-amp |

## Check the first batch

Use two standard IV dynamos and an IV core. Select 200 mB. Start at x1 with slots 5 through 9 empty. Feed exactly 400 mB sulfuric acid with no refill. Each mB is worth 28 EU before the 10 percent bonus. Two passes burn the 400 mB and make 12,320 EU. A receiver takes one whole IV packet of 8,192 EU. The remaining 4,128 EU joins the next batch.

## Control residue and dose

A stronger casing increases both the limit and recovery. The three caps are 375,000, 1,000,000 and 2,500,000. If the next burn would foul the vessel it waits instead. Reduce the feed setting and leave the machine loaded to recover. Up to 16 robot arms of one type in slot 5 improve recovery and can wear out.

A hydroxide dust buys a limited number of passes. Keep just one kind installed for your first test. The remaining dose survives interruption.

| Slot | Dust | Passes | Energy factor |
| --- | --- | --- | --- |
| 6 | Sodium hydroxide | 20 | x1.5 |
| 7 | Potassium hydroxide | 50 | x1.9 |
| 8 | Caesium hydroxide | 200 | x2.5 |
| 9 | Francium hydroxide | 240 | x5 |

## Raise throughput

With a loaded receiver, eight ordinary IV dynamos and a charged IV core at x4, the 200 mB setting spends 40 magic a burn after output begins. With no additive, the same 400 mB sulfuric acid then makes 49,280 EU in place of 12,320. Magic never burns more acid and leaves no extra residue. Confirm the cable and receiver can take the current. If output stalls check packet capacity, the residue meter and the fitted grade before increasing the feed.

## Structure

7 wide, 3 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 40 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 23 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 7 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 4 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / HBHBHBH
- Floors 2 through 4 · BGGFGGB / F.KFK.F / BGGFGGB
- Floor 5 · BBBFBBB / FFFKFFF / BBBFBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:13" />
