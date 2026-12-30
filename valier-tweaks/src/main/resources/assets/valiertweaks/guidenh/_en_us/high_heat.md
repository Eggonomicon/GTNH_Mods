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

Cupronickel gives 1801 K at MV. Kanthal gives 2701 K. Each core tier above MV adds 100 K. Compare the heat shown in the menu with the recipe temperature. Too cold means a hotter set of coils or a higher core is needed. Coils hotter than the recipe needs pay off, as in the original furnace: 5% less EU for every 900 K to spare, and one perfect overclock for every 1,800 K. Keep room for every byproduct. Send hot ingots through the matching cooling recipe.

## Arcane Coke Retort

Use an HV core or better and a stack of **8 identical GT heating coils**. Higher grades cut EU use by 2% per grade, compounded. Keep the same or a better bank installed until the batch finishes. Supply the selected industrial coke recipe. Leave outlets open for items and liquids. The Ember Cokery remains the early fuel-fired option.

## Crucible of Alloys

Make the controller in an EV assembler. It incorporates the original alloy blast smelter and 16 containment coils. No further input slot is needed for coils. Install at least an EV core and use the alloy blast recipe. Reserve a separate route for each molten product and follow the appropriate casting recipe.

## What they do better

| Machine | Recipes at once | Time | EU a tick for each |
| --- | --- | --- | --- |
| Infernal Furnace | 12 at MV, 4 more each tier | 40% | 80%, and less with hot coils |
| Arcane Coke Retort | 64 at HV, 16 more each tier | 40% | 75%, and less with better coils |
| Crucible of Alloys | 20 at EV, 4 more each tier | 40% | 80% |

They take up to 16 A, and 16 more for each energy hatch. With too few amps they run fewer at once.

## If work stops

Do not split the heating stack between slots or mix grades. Replace it as one stack between batches. If you remove a required coil or reduce the voltage below the tier used to plan a running batch, put the missing parts back to continue it. Fit enough power for all parallel operations. [Magic](magic.md) can pay for operation and boost speed. It never replaces heat, core tier, gas or materials.
