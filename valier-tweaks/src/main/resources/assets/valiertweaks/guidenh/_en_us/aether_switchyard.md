---
item_ids:
  - valiertweaks:grand_machine_6:10
navigation:
  title: "Aether Switchyard"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:10
  position: 132
---

# Aether Switchyard

<FloatingImage src="/pictures/aether_switchyard.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:10" />
</GameScene>

## Why build it

Run two voltage grades from one inlet. A separate dynamo sets each output, so you can feed a lower-tier line without changing the other. The switchyard loses half as much in conversion as the transformer it replaces. An [Aether Lapotronic Bank](aether_lapotronic_bank.md) can hold the reserve upstream.

## Assemble and face it

Place an Active Transformer between two LuV circuits in the top row. Use a superconducting coil, a LuV hull and a brass plate in the middle. Finish with the Runic Brass Core between two brass plates.

Build the three-block cube. Stand in front of the controller and look at the display. The input sits at the back of the floor. Outputs sit on the left and right of that floor, one block behind the front. Use service casings or energy hatches in the three marked positions. Only the outward faces connect.

## Fit four slots

Insert a LuV, ZPM or UV [Voltage Core](voltage_cores.md). Leave all four positions filled even if you run only one side.

| Slot | Hardware | Example |
| --- | --- | --- |
| 1 | Power Casings | 22 |
| 2 | Energy hatch for rear input | LuV |
| 3 | Dynamo for the left side | EV |
| 4 | Dynamo for the right side | IV |

Each hatch must be LV or higher and no higher than the core. Choose ordinary hatches or supported 4, 16 or 64 amp fittings. Check voltage and current ratings on both sides before attaching cables. The two output voltages can differ.

## Test the two outputs

Choose Both, with one ordinary hatch per slot as shown. The reserve holds 262,144 EU. Fill **past** 131,072 EU before testing. Send five 32,768 EU packets over several ticks, then stop the input. If the buffer begins a tick at 163,840 EU, both sides can deliver 2,048 left and 8,192 right. Conversion takes two EU. The meter should read 153,598.

Left and Right limit service to that one side. A blocked line lets the other line keep working. If both refuse a packet, allow five ticks after clearing the obstruction. A dark switchyard may simply need its reserve refilled.

## Add real current capacity

Stack up to four identical fittings in each hatch slot. All of them carry current, and they raise the startup reserve. They do not create energy. Use four of each in the trial above. Precharge past 524,288 EU, check cable throughput and shut off the input. Each side sends four packets a tick, and the buffer drops by 40,964 EU including the loss.

Magic multiplies what the fittings carry. At x4 each side can send sixteen packets, and the buffer drops by 163,856 EU a tick. The LuV core uses 48 magic for it.

The two windings move under load. The violet crown appears when extra packets are paid for. If the receiver takes only an ordinary packet there is no charge for that delivery. Discharge before dismantling.

## Structure

3 wide, 3 deep and 3 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 3 | An energy [hatch](grand_hatches.md), no other |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / HBH / BHB
- Floor 2 · BGB / GKG / BGB
- Floor 3 · BBB / BFB / BBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:10" />
