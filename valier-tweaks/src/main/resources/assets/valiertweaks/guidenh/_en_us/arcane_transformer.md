---
item_ids:
  - valiertweaks:arcane_machine_4:12
navigation:
  title: "Transformer"
  parent: single_blocks.md
  icon: valiertweaks:arcane_machine_4:12
  position: 61
---

# Arcane Transformer

<ItemImage id="valiertweaks:arcane_machine_4:12"/> <ItemLink id="valiertweaks:arcane_machine_4:12"/>

Step down or up at 4:16 A or 2:8 A. Front in puts the high input on its front.

Machines refuse a voltage above their core, and long cables lose less at a high one. Transform up for the trip and down at the machines.

## Its button

| Setting | What it does |
| --- | --- |
| **Step down** | High voltage in at five sides, 4 A. Low voltage out of the front, 16 A. |
| **Step up** | Low voltage in, 16 A. High voltage out of the front, 4 A. |
| **Half down** | 2 A of high voltage to 8 A of low, out of the front. |
| **Half up** | 8 A of low voltage to 2 A of high, out of the front. |
| **Front in** | High voltage in at the **front**, 4 A. Low voltage out of the other sides, 16 A together. |
| **Half front in** | The same with 2 A in and 8 A out. |

## Which voltages

The [Voltage Core](voltage_cores.md) is the high side, the tier below it the low side. As crafted that is 32 V and 8 V.

## Your first run

Select Step down before connecting the network. Feed the higher voltage on a non-front face and use the front for lower-voltage output.

One high packet splits into four lower packets. Disconnect power and choose Step up to reverse that ratio. The front remains the output for these two settings.

## Half-rate wiring

Disconnect the input and fit an HV core. Turn the front toward an MV receiver. In Half down, feed two 512 V packets on another side. Expect eight 128 V packets at the front. Half up takes up to eight low packets for two high packets out the front.

For a high-voltage input on the front, select Front in or Half front in before supplying power. The low sides share the 16 or 8 amp output. Match your cables to the full boosted current. Start without magic.

You may change the setting at any time. What it holds goes out at the new voltage, so check that the cables and receivers there can take it first.

## When it stops

Check the selected direction, both voltage limits and the cable amp rating before enabling a boost.

## Goes with

- [Arcane Tide Transformer](arcane_tide_transformer.md)
- [Arcane Prism Buck](arcane_prism_buck.md)
- [Arcane Battery Buffer](arcane_battery_buffer.md)

Power, [cores](voltage_cores.md), tags and [magic](magic.md) work as on every [single block](single_blocks.md).

<RecipesFor id="valiertweaks:arcane_machine_4:12" />
