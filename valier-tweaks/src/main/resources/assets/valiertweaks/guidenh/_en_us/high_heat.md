---
item_ids:
  - valiertweaks:grand_machine_2:10
  - valiertweaks:grand_machine_2:11
  - valiertweaks:grand_machine_2:12
navigation:
  title: "Heat, coke and liquid alloys"
  parent: index.md
  icon: valiertweaks:grand_machine_2:10
  position: 24
---

# Heat, coke and liquid alloys

Begin with [Fire and first steel](kilns.md). For these three machines build the frame in the projector and supply the right [Voltage Core](voltage_cores.md). Look up each controller in NEI. Each uses its own recipe list. Check the required circuit, voltage and gas before starting.

## Infernal Furnace

The furnace needs MV or better. Put **16 identical GT heating coils together in one input stack**. Leave them in the machine. They are reusable. Keep its other inputs free for ore, additives and the selected circuit. No stack of fuel can stand in for a coil.

Cupronickel gives 1801 K at MV. Kanthal gives 2701 K. Each core tier above MV adds 100 K. Compare the heat shown in the menu with the recipe temperature. Too cold means a hotter set of coils or a higher core is needed. Keep room for every byproduct. Send hot ingots through the matching cooling recipe.

## Arcane Coke Retort

Use an HV core or better and a stack of **8 identical GT heating coils**. Higher grades cut EU use by 2% per grade, compounded. Keep the same or a better bank installed until the batch finishes. Supply the selected industrial coke recipe. Leave outlets open for items and liquids. The Ember Cokery remains the early fuel-fired option.

## Crucible of Alloys

Make the controller in an EV assembler. It incorporates the original alloy blast smelter and 16 containment coils. No further input slot is needed for coils. Install at least an EV core and use the alloy blast recipe. Reserve a separate route for each molten product and follow the appropriate casting recipe.

## If work stops

Do not split the heating stack between slots or mix grades. Replace it as one stack between batches. If you remove a required coil or reduce the voltage below the tier used to plan a running batch, put the missing parts back to continue it. Fit enough power for all parallel operations. [Magic](magic.md) can pay for operation and boost speed. It never replaces heat, core tier, gas or materials.
