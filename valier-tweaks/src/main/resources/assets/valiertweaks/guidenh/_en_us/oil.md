---
item_ids:
  - valiertweaks:grand_machine_2:15
  - valiertweaks:grand_machine_3:0
  - valiertweaks:arcane_machine_5:0
  - valiertweaks:grand_machine_3:1
navigation:
  title: "Oil, wood gas and plastics"
  parent: index.md
  icon: valiertweaks:grand_machine_2:15
  position: 26
---

# Oil, wood gas and plastics

## Start with wood

Build the **Duskwood Pyrolyser** with the projector. Fit an MV or higher [core](voltage_cores.md) and one stack of 12 identical heating coils. Try circuit 5 and 16 accepted logs. Set up space for 20 charcoal and 1,500 mB of wood gas for every operation. A hotter coil bank shortens the cycle. Leave it installed.

Send wood gas to the **Prismatic Fractionator** in Tower mode. Look for the 1,000 mB wood gas recipe. Each run gives 120 mB ethylene plus carbon dioxide, methane, carbon monoxide and hydrogen. Keep a separate destination for every product. The same tower can fractionate cracked fuels. Raise its core tier to match the recipe.

## Move to oil

1. Tower circuit 9 splits 1,000 mB ordinary oil. Collect the 400 mB sulfuric naphtha along with heavy and light sulfuric fuels, naphthenic acid and sulfuric gas.
2. In chemical processing use circuit 4 and hydrogen to desulfurise. The single-block route takes two hydrogen cells per 12,000 mB sulfuric naphtha. Collect the returned cell and the hydrogen sulfide cell.
3. Build the **Aether Oil Cracker** with an HV or higher core and 16 identical heating coils. Keep feedstock and reagent in separate tanks. Circuit 1 with 1,000 mB naphtha and 1,000 mB steam gives 1,200 mB lightly steam-cracked naphtha. Higher coil grades lower the EU bill. The hydrogen routes use different reagents and products.
4. Return the cracked fluid to the tower. Every 1,000 mB lightly steam-cracked naphtha gives 200 mB ethylene, ten other fluids and a tiny carbon dust. Keep all eleven fluid lanes and the item outlet clear.

## Both routes meet here

Use the **Arcane Chemical Reactor** with circuit 1, an air cell and 144 mB ethylene. Recover the empty cell and 144 mB molten polyethylene. Cast it with a suitable mould. Check NEI for the exact installed recipes, circuits and voltage requirements.

## Reagents and water

- The **Arcane Dehydrator** starts at MV. Look up the single-block Chemical Dehydrator list. Feed the selected items and fluid and reserve up to nine item outputs and the fluid outlet. Use it for recipes that actually call for dehydration.
- The **Rainspire Coolant Tower** starts at HV. It uses ordinary steam and no EU. Return one distilled water per 160 steam. Partial lots stay in the tank. A full outlet stops intake processing. It competes with the [steam turbines](power.md) for steam. Use it when you want water recovery without electricity generation.

## Rates

| Machine | At once | Time | EU a tick for each |
| --- | --- | --- | --- |
| Duskwood Pyrolyser | 12 at MV, 4 more a tier | 40%, and faster with better coils | 80% |
| Aether Oil Cracker | 16 at HV, 4 more a tier | 40% | 80%, 10% less for each coil grade, up to 50% |
| Rainspire Coolant Tower | 8,000 mB of steam a tick for each tier | | none |

[Magic](magic.md) overclocks all of them to x2, x3 or x4. Coils stay in the machine and are never used up.
