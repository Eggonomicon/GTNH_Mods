---
item_ids:
  - valiertweaks:grand_machine_7:1
navigation:
  title: "Aether Containment Press"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:1
  position: 139
---

# Aether Containment Press

<FloatingImage src="/pictures/aether_containment_press.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:1" />
</GameScene>

## Why build it

Use electric containment for high-density materials. This controller uses the electric implosion recipe list. Keep the ordinary press on its own ingredient line.

## Assemble the controller

Research and build the Electric Implosion Compressor first. Use a UV assembler with nine input positions. Supply 288 mB of molten brass for the joints. The upgrade takes 60 seconds at 491,520 EU per tick.

| Input | Quantity |
| --- | --- |
| Electric Implosion Compressor | 1 |
| PTFE pipe casings | 10 |
| Naquadah frames | 2 |
| Osmium Borosilicate Glass | 22 |
| UEV energy hatch | 1 |
| Maintenance hatch | 1 |
| UV input bus | 1 |
| UV output bus | 1 |
| Runic Brass Core | 1 |

## Load the containment bank

Build the projection from its front centre. Install a separate UEV or higher [Voltage Core](voltage_cores.md). Keep the first six slots for recipe materials.

- Slot 7 takes one ordinary unlinked barrel with 230 Naquadah Reinforced Blocks.
- Slot 8 takes 36 Robust Tungstensteel Machine Casings.
- Slot 9 takes 24 identical piston blocks. Use Neutronium to start.

Try a single operation first. Check the high-density thorium row in NEI. Five high-density thorium nuggets and 72 mB molten neutronium should give one high-density thorium. Test ten nuggets and 144 mB for two. Leave output space and keep power steady.

## Match pistons to the supply

The paired banks glow cyan during work. For a one-tick recipe the machine can use two operations per native lane at base speed, subject to input, output and power limits. Upgrade the whole matching stack together.

| Piston | Base operations at full supply |
| --- | --- |
| Neutronium | 2 |
| Infinity | 8 |
| Transcendent Metal | 32 |
| SpaceTime | 128 |
| Universium | 512 |

Check available packets before paying for more capacity. A UEV line at 16 amps has room for at most 18 ordinary operations of the example per tick. Smaller input stacks can limit it further. A violet ring shows a paid boost. If it stalls check that the barrel is local, all pistons match and both material and fluid have room to move.

## Structure

15 wide, 7 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 314 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 259 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 60 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 95 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 6 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBBBBCBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BBBBBBBBBBBBBBB / BHBHBBHBHBBHBHB
- Floor 2 · BFFFBFFBFFBFFFB / FBFBBFBKBFBBFBF / FBFBBFBKBFBBFBF / FBFBBFBKBFBBFBF / FBFBBFBKBFBBFBF / FBFBBFBKBFBBFBF / BFFFBFFBFFBFFFB
- Floors 3 through 5 · BFGFGFBGBFGFGFB / FGKFFBKKKBFFKGF / FGKFFBKKKBFFKGF / FGKFFBKKKBFFKGF / FGKFFBKKKBFFKGF / FGKFFBKKKBFFKGF / BFGFGFBGBFGFGFB
- Floor 6 · BFFFBFFBFFBFFFB / FBFBBFBKBFBBFBF / FBFBBFBKBFBBFBF / FBFBBFBKBFBBFBF / FBFBBFBKBFBBFBF / FBFBBFBKBFBBFBF / BFFFBFFBFFBFFFB
- Floor 7 · BBBBFFBBBFFBBBB / BFFBBBKFKBBBFFB / BFFBBBKFKBBBFFB / BFFBBBKFKBBBFFB / BFFBBBKFKBBBFFB / BFFBBBKFKBBBFFB / BBBBFFBBBFFBBBB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:1" />
