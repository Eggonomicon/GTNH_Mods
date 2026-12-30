---
item_ids:
  - valiertweaks:grand_machine_7:3
navigation:
  title: "Lumen Cistern"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:3
  position: 141
---

# Lumen Cistern

<FloatingImage src="/pictures/lumen_cistern.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:3" />
</GameScene>

## Why build it

GregTech's Bacterial Vat only works at full rate while you keep its outlet half full. The Cistern always works at that full rate, so you can drain it as fast as it fills. The compact Bacterial Vat stays convenient for a small line.

## Upgrade and form

Put an HV fluid input hatch, a Bacterial Vat and a maintenance hatch across the top row. Put one EV circuit between the HV input and output buses. Finish with a Runic Brass Core between two brass plates.

Follow the projection. Leave the two inner 3 by 3 spaces empty and close the roof. Fit an HV or better [Voltage Core](voltage_cores.md). Set up the tray as follows.

- Slots 1 to 4 are for recipe ingredients.
- Slot 5 holds the special item exactly as shown by NEI. It stays in place.
- Slot 6 holds 43 Clean Stainless Steel Machine Casings.
- Slot 7 holds 32 identical registered tiered glass blocks. Match the core and recipe requirements.
- Slot 8 holds one ordinary fluid output hatch. Its capacity limits one batch.
- Slot 9 holds a standard energy hatch of the same tier as the core.

## Try the wine recipe

With an HV core, HV glass and an HV output hatch, disable automatic extraction. Select the wine row in NEI. Use its exact dish and no extra circuit. Start with 100 mB grape juice. The outlet should receive 12 mB wine. The hatch and glass remain installed.

Now give it 100,100 mB grape juice at once. The same batch time makes 12,012 mB wine for the same EU, because one batch takes up to 1,001 portions with the normal pack limit. A standard HV outlet holds 64,000 mB. Leave room for the whole batch. The larger batch applies to the liquid pair. Item results stay as listed.

## If it stops

Check for a different fluid in the outlet. Leave room for the result. Look at the recipe in NEI before adding a program or a special hatch. If the recipe requires a radiation rating, use your own powered GT radiation hatch just outside the rear centre, one block above the base, facing away from the machine. The starter recipe does not need it.

The return columns glow pink while the lid turns. Violet crystals light when magic pays for extra progress. Empty magic returns the machine to ordinary speed.

## Structure

5 wide, 5 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 46 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 1 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BBBBB / BBBBB / BHBHB
- Floors 2 through 3 · BFFFB / F...F / F...F / F...F / BFFFB
- Floor 4 · BBBBB / BFGFB / BGKGB / BFGFB / BBBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:3" />
