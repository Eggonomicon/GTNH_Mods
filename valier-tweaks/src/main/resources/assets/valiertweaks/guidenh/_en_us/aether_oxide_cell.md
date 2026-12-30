---
item_ids:
  - valiertweaks:grand_machine_5:11
navigation:
  title: "Aether Oxide Cell"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:11
  position: 117
---

# Aether Oxide Cell

<FloatingImage src="/pictures/aether_oxide_cell.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:11" />
</GameScene>

Turn fuel gas and oxygen into electricity. Hot ceramics also produce steam. The three lamps show an active stack. The amber outlet on the front sends EU.

## First firing

1. Upgrade a Solid-Oxide Fuel Cell Mk I with two EV pumps, two EV circuits, an EV hull, two brass plates and a Runic Brass Core.
2. Fit an EV [Voltage Core](voltage_cores.md). In the controller place a Maintenance Hatch in slot 1, one YSZ unit each in slots 2, 3 and 4 and nothing in slots 5 to 9.
3. Attach a correctly rated receiver at the controller front. Use separate fluid inputs for gaseous oxygen and a fuel from the gas turbine list. Choose an enabled fuel with a filled cell and a positive dose. Pipe the gas itself. Air and liquid oxygen cannot substitute.
4. Reserve an outlet for steam. With uninterrupted demand, 250 ten-tick batches warm the stack. The next batch produces 20,000 mB. Budget 25,100 mB oxygen and 251 fuel doses through the first steam cycle.
5. To upgrade, let the paid burn finish. Fit IV or better, change all three YSZ units to GDC, and place a Mk II controller in slot 5. Change the steam line too. The first superheated batch takes 51 doses including warm-up and 102,000 mB oxygen.

## Check the meters

| Rating | Mk I | Mk II |
| --- | --- | --- |
| Oxygen per batch | 100 mB | 2,000 mB |
| Hot EU at x1 per batch | 45,056 | 540,672 |
| Hot exhaust | 20,000 mB steam | 96,000 mB superheated steam |
| Peak at minimum core, x1 | 3 A EV | 7 A IV |
| Peak at minimum core, x4 | 12 A EV | 28 A IV |

Each batch takes ten ticks. Size cables for the installed core and receiver, including stored EU. Violet halos mean magic paid for extra EU accepted by the receiver. Gas, oxygen, heat and steam do not multiply. Without charge the cell returns to ordinary output.

## If it stalls

Check both gas feeds, a full batch of free exhaust space and the front load. Changing the grade gives up the batch it had begun, ten ticks of gas at most, and warm-up starts over. The four service positions can accept [hatches](grand_hatches.md).

## Blocks and layers

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 22 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 6 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 4 | Any [hatch](grand_hatches.md) |

**C** is the controller. Read from the floor up. Back row at the top, front row at the bottom.

| Row | Layer 1 | Layer 2 | Layer 3 |
| --- | --- | --- | --- |
| Back | H B H | F B F | B B B |
|  | B B B | G K G | F B F |
|  | B B B | G K G | B K B |
|  | H B H | G K G | F B F |
| Front | B C B | F B F | B B B |

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:11" />
