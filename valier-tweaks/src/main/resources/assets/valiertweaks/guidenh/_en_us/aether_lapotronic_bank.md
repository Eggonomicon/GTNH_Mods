---
item_ids:
  - valiertweaks:grand_machine_6:9
navigation:
  title: "Aether Lapotronic Bank"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:9
  position: 131
---

# Aether Lapotronic Bank

<FloatingImage src="/pictures/aether_lapotronic_bank.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:9" />
</GameScene>

## Why build it

Store an uneven generator supply and release it at a controlled rate. More cell layers buy capacity. The core and hatches set the voltage. The bank loses a little energy while enabled, half as much as the capacitor it replaces. Use a small chamber for short interruptions before investing in extra floors.

## Assemble and project

1. Upgrade a Lapotronic Supercapacitor. Put it between two LuV circuits above a row of brass plate, LuV hull and brass plate. Finish with a maintenance hatch, Runic Brass Core and brass plate.
2. Start with one projector for a 5 by 5 base and four floors. One to five projectors select one to five cell layers. Lift the glass roof, add a frame of 16 sights around nine spindles per new floor, then close the roof. The three service positions in the floor accept service casings or hatches.
3. Install an EV to UV [Voltage Core](voltage_cores.md) and matching standard energy and dynamo hatches. Feed from a non-front face. Keep the front for the power receiver.

## Fit a cell bank

- Slot 1 takes 46 Lapotronic Energy Unit casings.
- Fill slot 2 with matching borosilicate glass. Put any beyond 64 into slot 3.
- Put populated cells of one grade in slot 4. Their grade sets the capacity and glass minimum. It can differ from the core grade.
- Put a normal energy hatch in slot 5 and a normal dynamo in slot 6. Both must match the core. Keep all the parts installed.

| Cell layers | Height | Glass | Cells |
| --- | --- | --- | --- |
| 1 | 4 | 41 | 9 |
| 2 | 5 | 57 | 18 |
| 3 | 6 | 73 | 27 |
| 4 | 7 | 89 | 36 |
| 5 | 8 | 105 | 45 |

| Cell | Glass minimum | EU per layer |
| --- | --- | --- |
| EV | HV | 540,000,000 |
| IV | HV | 5,400,000,000 |
| LuV | HV | 54,000,000,000 |
| ZPM | EV | 540,000,000,000 |
| UV | IV | 5,400,000,000,000 |

## Test the reserve

Begin with an empty one-layer EV bank on Auto. Send four EV packets of 2,048 EU in one tick and stop the source. The first update leaves 8,191 EU. A receiver that accepts two EV packets on the next tick gets 4,096 EU. The bank has 4,094 left. The missing 2 EU paid for two ticks of passive loss. A larger bank costs more to keep charged.

Store blocks output. Supply blocks input. Incoming energy waits until the next tick before it can leave. The cyan glass marks an active transfer. Extra capacity alone does not increase throughput.

## Pay for extra current

With matching cables, the ordinary limit is sixteen packets in and sixteen out per tick. At x4 the limit rises to sixty-four each way. The one-layer EV example costs up to 32 magic per tick. The highest boost actually used in either direction sets one shared charge. Each extra floor raises the price by a quarter of the base cost. A violet flash means extra transfer was billed.

If the bank stalls, check your mode, core, glass and receiver. Downsizing keeps the existing EU and stops new input while over capacity. Use Supply to draw off the excess. **Discharge before breaking the controller.** Stored EU does not drop as an item. This bank uses wired local cells through UV. Keep wireless and higher tiers on the original machinery.

## Structure

5 wide, 5 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 37 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 41 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 3 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / HBBBH / BBBBB / BBHBB
- Floor 2 · BBBBB / BFFFB / BFKFB / BFFFB / BBBBB
- Floor 3 · GGGGG / GKKKG / GKKKG / GKKKG / GGGGG
- Floor 4 · GGGGG / GGGGG / GGGGG / GGGGG / GGGGG

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:9" />
