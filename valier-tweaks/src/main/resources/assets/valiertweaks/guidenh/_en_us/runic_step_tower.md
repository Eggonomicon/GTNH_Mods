---
item_ids:
  - valiertweaks:grand_machine_5:10
navigation:
  title: "Runic Step Tower"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:10
  position: 116
---

# Runic Step Tower

<FloatingImage src="/pictures/runic_step_tower.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:10" />
</GameScene>

Jump two to eight voltage tiers in one tower. Each winding floor buys one step. The [Voltage Core](voltage_cores.md) sets the high side. The number of floors sets the gap.

## First build

1. Craft the controller from a Manual Transformer, two HV emitters, two HV circuits, an HV hull, two brass plates and a Runic Brass Core. Use one projector for a two-step tower. Use up to seven for eight steps.
2. Put the controller at the bottom front. Both rear sockets accept EU on their outward back faces. Use service casings or Valier energy hatches. Connect a receiver on **top** of the middle row of the roof. All three taps share one output budget.
3. Fit an HV core and select **Direct up**. Keep these parts in the controller, separate from the shell. Use ordinary untagged parts.

| Slot | Two steps up | Two steps down |
| --- | --- | --- |
| 1 | 16 Transformer-Winding Blocks | Same |
| 2 | 2 Nickel-Zinc Ferrite Blocks | Same |
| 3 | LV Energy Hatch | HV Energy Hatch |
| 4 | HV Dynamo Hatch | LV Dynamo Hatch |
| 5 | Maintenance Hatch | Same |
| 6 | 14 MV Machine Casings | Same |

## Meter the transfer

Feed sixteen full 32 V packets. At two amps the intake fills in eight ticks and the roof delivers one 512 EU packet. For **Direct down**, swap both hatch grades. Send one 512 V packet to the rear. The roof now delivers sixteen 32 V packets, one per tick. Short or lossy lines leave a remainder. You may change core, direction, height or facing at any time: what it holds goes out at the new voltage, so check first that the line there can take it.

Add eight winding blocks and one ferrite block for every extra floor. Match ordinary hatches to both resulting voltages. If the low side would fall below ULV, raise the core or remove a floor. Lift the solid cap before extending, replace it on the new highest layer and keep every layer complete.

## Read the lights

The copper coil stays dark at rest. Violet windows and amber contacts show transfer. Turquoise hoops light on paid work. At x4, Direct up can accept eight amps per tick and Direct down can deliver four. On the two-step HV build the charge cost is 24 per boosted tick, only beyond two incoming amps up or one outgoing amp down. You get the same EU sooner. Check buffer space, cable rating and demand before adding charge.

## Blocks and layers

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 15 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 2 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | An energy [hatch](grand_hatches.md), no other |

**C** is the controller. Read from the floor up. Back row at the top, front row at the bottom.

| Row | Layer 1 | Layer 2 | Layer 3 | Layer 4 |
| --- | --- | --- | --- | --- |
| Back | H B H | F G F | F G F | B B B |
|  | B B B | G K G | G K G | B B B |
| Front | B C B | F G F | F G F | B B B |

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:10" />
