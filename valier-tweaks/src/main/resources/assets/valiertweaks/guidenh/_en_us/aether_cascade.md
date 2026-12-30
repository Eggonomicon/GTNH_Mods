---
item_ids:
  - valiertweaks:grand_machine_6:3
navigation:
  title: "Aether Cascade"
  parent: grand.md
  icon: valiertweaks:grand_machine_6:3
  position: 125
---

# Aether Cascade

<FloatingImage src="/pictures/aether_cascade.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_6:3" />
</GameScene>

The Cascade takes heat from a circulating coolant. Pipe the recovered coolant back to the [Aether Thorium Reactor](aether_thorium_reactor.md) or the [Aether Gas Reactor](aether_gas_reactor.md). The steam grade follows the amount of heat supplied in one pulse. Keep ordinary and superheated steam on different lines.

## Assemble the Cascade

1. Put the XL Heat Exchanger (Whakawhiti Wera XL) between two LuV fluid input hatches. Put a LuV circuit between two LuV output hatches. Finish with a brass plate, Runic Brass Core and maintenance hatch.
2. Place the controller at the front middle of the base. Project the 5 wide, 9 high and 5 deep vessel. Five positions can accept service hatches. Fit a LuV [Voltage Core](voltage_cores.md) or better. The heat input drives the process. No electrical feed is required. A pulse takes 10 ticks where the exchanger it replaces takes 20, and gives a tenth more steam.
3. Keep 64 reinforced XL casings in slot one, 26 more in slot two, 45 tungstensteel pipe casings in slot three and 16 Talonite frames in slot four.

## First steam

Set circuit 1. Keep at least **51,200 mB IC2 hot coolant** and **70,400 mB distilled water** available for each pulse. The first pulse returns cold coolant with no steam. Wait for the heat gauge to rise. Keep feeding continuously through 125 completed pulses. A dry or blocked interval costs heat. Meter the next pulse at full heat.

| Input | Output |
| --- | --- |
| 51,200 mB IC2 hot coolant | 51,200 mB IC2 coolant |
| 70,400 mB distilled water | 11,264,000 mB superheated steam |

Use a receiver that drains continuously. The internal tank limit is 32,768,000 mB. A third full pulse no longer fits an empty steam buffer. If you compare runs from cold, the first 126 maximum pulses should return 6,451,200 mB coolant and 709,632,000 mB superheated steam for 4,435,200 mB water.

## Choose a threshold

A pulse at or above the threshold produces superheated steam. Smaller pulses produce ordinary steam. You can change the circuit during a pulse. The chamber keeps its progress and checks the current feed, water and both receivers before spending the last charge. These figures apply to hot IC2 coolant only. Other coolants follow their own heat values.

| Circuit | Threshold in mB | Most accepted per pulse in mB |
| --- | --- | --- |
| 0 or 1 | 25,600 | 51,200 |
| 2 | 24,640 | 49,280 |
| 24 | 3,520 | 7,040 |

Each step above 1 costs 1.5 percentage points of steam yield. Higher settings suit smaller feeds. Water rounding carries forward. If the steam changes grade unexpectedly, check the feed when the pulse finishes.

## Paid acceleration

The moving collars and hot and cold windows indicate work. Violet bands and outlet lights mean a paid boost. A partial last step costs only the speed still needed. These costs assume a LuV core.

| Requested speed | Ticks per pulse | Total magic per pulse |
| --- | --- | --- |
| Normal | 10 | 0 |
| x2 | 5 | 60 |
| x3 | 4 | 72 |
| x4 | 3 | 108 |

At x4 the last step uses x2. The cold trial takes 378 ticks and 13,608 magic for 126 full pulses at that setting. At full heat drain at least 75,093,333 mB of steam per second on average. Check both drains before you raise the speed.

If the machine is cold or stopped, check both stocked inputs, all four hardware slots, and simultaneous free space for both products. Test again at normal speed before applying more magic.

## Structure

5 wide, 5 deep and 9 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 81 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 47 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 6 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 5 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · .FCF. / F...F / ..... / F...F / .F.F.
- Floor 2 · .F.F. / F...F / ..... / F...F / .F.F.
- Floor 3 · .HBH. / BGHGB / BGKGB / BGGGB / .BHB.
- Floors 4 through 8 · .BBB. / BGGGB / BGKGB / BGGGB / .BBB.
- Floor 9 · .BBB. / BFFFB / BFHFB / BFFFB / .BBB.

## Recipe

<RecipesFor id="valiertweaks:grand_machine_6:3" />
