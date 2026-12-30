---
item_ids:
  - valiertweaks:arcane_machine_4:4
  - valiertweaks:arcane_machine_4:5
  - valiertweaks:arcane_machine_4:6
  - valiertweaks:arcane_machine_4:7
navigation:
  title: "Compact fluid and ore processing"
  parent: index.md
  icon: valiertweaks:arcane_machine_4:7
  position: 22
---

# Compact fluid and ore processing

Start with LV power or a supply of [magical fuel](magic.md). Set your output pipe or barrel tag first. Magic can boost these machines to 2x, 3x or 4x. With an empty charge buffer the boosted setting falls back to 2x on extra EU. With neither source of power the current job waits.

## <ItemImage id="valiertweaks:arcane_machine_4:4"/> Arcane Siphon

Set it directly over a real fluid source. One powered stroke lifts the first drainable source of at most 1,000 mB into the output tank. A mining pipe in an input slot extends the vertical reach by one block per pipe, up to 16 blocks in total. The stack stays in the machine. Air and flowing water or lava let the intake pass. A solid floor or a tank stops it. It never digs sideways.

If the column runs dry, move the intake. If it stalls, check the outlet and whether protection allows the Siphon to draw here. If a source changes during a stroke, that stroke can cost power without producing fluid. Use the [steam pump](arcane_water_pump.md) for a renewable boiler supply.

## <ItemImage id="valiertweaks:arcane_machine:15"/> Arcane Canner

Use the existing Canner to fill or empty compatible containers. Pipe in water and insert an empty cell. Move the filled cell to a second empty Canner and extract the recovered water and empty cell. Keep the return route separate from the feed. A full outlet stops the next job.

## <ItemImage id="valiertweaks:arcane_machine_4:5"/> Arcane Rock Breaker

Use still water and lava next to the machine. The machine leaves those neighbours in place. Leave the circuit blank for plain stone products. Set the virtual circuit for the other routes.

| Circuit | Neighbours | Feed | Product |
| --- | --- | --- | --- |
| None | Water and lava at the sides | None | Cobblestone |
| None | Water at the side, lava above | None | Stone |
| 1 | Water at the side, lava on any face | One redstone dust each | Obsidian |
| 6 | Water at the side, lava on any face | One glowstone dust each | Netherrack |
| 1 | Lava at the side, soul sand underneath | Blue ice, retained | Basalt |
| 1 | Lava at the side, soul sand underneath | Magma block, retained | Cobbled deepslate |

The last two routes require the corresponding materials in the pack. Upper lava wins when both plain recipes fit. Unsupported circuits leave the machine idle.

## <ItemImage id="valiertweaks:arcane_machine_4:7"/> Arcane Ore Washer

Use **Ore** for regular washing or **Simple** for the simple washer recipes. Check the selected recipe in NEI for the correct feed and fluid. Feed crushed ore from a macerator and route compatible washed fractions to the Sifter. Leave room for all secondary products.

## <ItemImage id="valiertweaks:arcane_machine_4:6"/> Arcane Sifter

Check NEI for the specific purified ore that yields the gem you want. Several grades can come out of a single run. Give the output inventory enough room for every possible grade. Branch the lower grades back to processing. The large Vacuum Sifter takes over when throughput matters.
