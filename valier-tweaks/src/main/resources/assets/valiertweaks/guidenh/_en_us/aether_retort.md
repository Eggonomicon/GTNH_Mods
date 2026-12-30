---
item_ids:
  - valiertweaks:grand_machine_7:9
navigation:
  title: "Aether Retort"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:9
  position: 147
---

# Aether Retort

<FloatingImage src="/pictures/aether_retort.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:9" />
</GameScene>

## Two jobs in one vessel

Upgrade the Utupu-Tanuri. Use Vacuum furnace for hot reactions and Dehydrate for chemical dehydration without cells. Keep the compact Dehydrator for its own recipes.

## Build and fit

In the top row put a LuV input bus, the Utupu-Tanuri and a LuV output bus. Put a maintenance hatch between the LuV fluid input and output hatches. In the bottom row use a LuV muffler, a Runic Brass Core and one brass plate.

Build the three by three projection five high. Keep the middle of each of the three rings hollow and the space above the middle of the roof open. Fit a LuV or better [Voltage Core](voltage_cores.md). In slots 1 to 3 of the second tray keep ten Vacuum Casings, 24 identical heating coils and one ordinary energy hatch of the same tier as the core. The first tray stays free for reagents.

## Make a gas sample

Start with a LuV core and hatch and Naquadah coils. The coils supply 7,201 K for a 7,200 K recipe. Select Vacuum furnace and clear any program. Check the recipe in NEI, then add one Prismatic Crystal and 100 mB of Boron Plasma. Use an empty output tank. With no magic assist the single reaction takes 320 ticks at 27,648 EU per tick. Collect 1,000 mB of Prismatic Gas.

Let the job finish. Drain the return and change to Dehydrate. Use the non-cell recipe page and start with one set. Check its temperature before increasing the feed. The Retort works on up to eight sets at once, twice as many as the Utupu-Tanuri, and draws up to 4 A.

## Read the still

A cold bell and still collars mean idle. Amber in the bell and cyan in the return tubes show a running reaction. Violet crystal tips light when the machine spends magic for faster work. A stronger core cannot replace missing fittings. Keep the vent clear and leave space for every product.

## Structure

3 wide, 3 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 14 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / BBB / HBH
- Floors 2 through 4 · KKK / K.K / KKK
- Floor 5 · BBB / BFB / BBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:9" />
