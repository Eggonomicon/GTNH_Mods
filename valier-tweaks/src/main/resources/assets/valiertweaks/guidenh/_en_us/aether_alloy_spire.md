---
item_ids:
  - valiertweaks:grand_machine_7:6
navigation:
  title: "Aether Alloy Spire"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:6
  position: 144
---

# Aether Alloy Spire

<FloatingImage src="/pictures/aether_alloy_spire.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:6" />
</GameScene>

## Solid alloys in two feeds

This tower works on the Alloy Smelter recipe list. Keep the Crucible of Alloys for the separate blast recipes. Make the Zyngen first. Its native assembly uses program 6.

## Upgrade in the EV assembler

Use one Zyngen, 12 Inconel Reinforced Casings, eight EV Integral Encasements, one EV input bus, one EV output bus, one EV energy hatch, one EV muffler, one maintenance hatch and one Runic Brass Core. Allow 60 seconds at 1,920 EU per tick.

Form the projection from the bottom. Keep the three middle cells empty. Leave air above the centre of the roof. Fit an EV or higher [Voltage Core](voltage_cores.md). Put 16 matching heating coils in slot 9. These stay inside.

## Two short trials

Start with Cupronickel coils. Put three copper ingots and a tin ingot in the first two slots. Check the Bronze recipe in NEI. A single set should give four bronze ingots. At EV, expect two ticks at 675 EU per tick. A paid x2 run takes one tick at the same draw plus eight magic.

Move the second recipe to slots 5 and 6. Put three copper ingots and a zinc ingot together for four brass ingots on the matching recipe. The first valid group wins. If the copper is in slot 1 and the tin in 5, neither group is complete.

## Upgrade and troubleshoot

Feed slots 1 to 4 with tags. Use direct slot access or load slots 5 to 8 by hand for the second group. Change all 16 coils together. Watch available power and output space before adding more feed. Amber light and turning coil bands indicate a job. The violet seals light only for extra progress bought with magic. A short order stops billing when the work is done.

## Structure

3 wide, 3 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 8 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 16 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 5 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BCB / HBH / BHB
- Floor 2 · KKK / K.K / KKK
- Floor 3 · GGG / G.G / GGG
- Floor 4 · KKK / K.K / KKK
- Floor 5 · BBB / BHB / BHB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:6" />
