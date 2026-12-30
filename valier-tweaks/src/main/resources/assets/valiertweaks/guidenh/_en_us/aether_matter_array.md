---
item_ids:
  - valiertweaks:grand_machine_7:10
navigation:
  title: "Aether Matter Array"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:10
  position: 148
---

# Aether Matter Array

<FloatingImage src="/pictures/aether_matter_array.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:10" />
</GameScene>

## Close the scrap loop

Keep valuable items away from Recycle. It consumes an item even when the scrap roll misses. Try one eligible untagged disposable stack in slots 1 through 6. Set a matching filter for tagged pulls. At IV the first scrap roll has a 62.5 percent chance. Send the scrap through the Amplifabricator or use the in-vessel scrap programs below. Route the UU-Matter to the Arcane Copier.

## Upgrade the CPU

Assemble the Matter Fabrication CPU, an IV energy hatch, a maintenance hatch, an IV muffler, IV item input and output buses, IV fluid input and output hatches and a Runic Brass Core. Allow 60 seconds at 491,520 EU per tick in a UV assembler.

Project five wide and deep, four high. Leave the two three by three cavities empty and keep the centre flue open above the roof. Place 41 Matter Fabricator Casings in slot 7, 24 Containment Casings in slot 8 and nine Matter Generation Coils in slot 9. Keep them fitted.

## Compare two ways to make matter

Fit an IV [Voltage Core](voltage_cores.md) and supply two IV amps. Disconnect magic for this comparison. Choose Fabricate with circuit 1. With clear tanks and five lanes the run takes 1,600 ticks at 13,824 EU per tick. Collect 80 mB of UU-Matter. Set circuit 2, add 80 mB of UU-Amplifier and repeat. The same output should arrive in 400 ticks.

For larger orders check the ZPM programs 3 and 4 in NEI. Program 9 turns nine scrap into 1 mB of amplifier. Program 19 takes one scrap box instead. Programs 10 and 20 also take 1 mB of UU-Matter per operation and give 10 mB of amplifier. Use the recipe page to check the amount of feed before switching programs. Drain both tanks when changing fluids.

## Check the array

The centre pearl brightens and the copper gates turn while a job runs. Violet arcs show speed paid for with magic. For a cold vessel, check the stock, clear the flue, check the selected recipe tier and leave room for the whole result.

## Structure

5 wide, 5 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 41 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 9 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 6 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BKKKB / BKKKB / BKKKB / BBBBB
- Floors 2 through 3 · BGGGB / G...G / G...G / G...G / BGGGB
- Floor 4 · BBBBB / BHBHB / HBFBH / BHBHB / BBBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:10" />
