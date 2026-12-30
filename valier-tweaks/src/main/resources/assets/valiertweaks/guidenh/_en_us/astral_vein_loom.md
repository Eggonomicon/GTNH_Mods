---
item_ids:
  - valiertweaks:grand_machine_7:7
navigation:
  title: "Astral Vein Loom"
  parent: grand.md
  icon: valiertweaks:grand_machine_7:7
  position: 145
---

# Astral Vein Loom

<FloatingImage src="/pictures/astral_vein_loom.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_7:7" />
</GameScene>

## Collect from the current dimension

Use the Void Miner I research and LuV assembly chain first. The Loom uses the same dimension rules and local ore weights. It never places a drill or removes ore blocks. A better core cannot turn this Mk I into a higher mining tier.

## Form and furnish

Place a LuV input bus, the Void Miner I and a LuV output bus across the top row. Put a LuV circuit between a maintenance hatch and a LuV input hatch. Finish the grid with a Runic Brass Core between two brass plates.

Follow the projection from the front. Install a LuV or better [Voltage Core](voltage_cores.md). Keep these stacks in place.

- Slot 5 takes 15 Mining Osmiridium Casings.
- Slot 6 takes 42 Osmiridium frames.
- Slot 7 takes six Bolted Osmiridium Casings.
- Slot 8 takes six Rebolted Osmiridium Casings.
- Slot 9 takes one ordinary LuV energy hatch.

## Learn the filters

Start without gas. Choose Block and leave the first four slots empty. Check the output of one ordinary cycle. Which ore you get depends on this dimension. There is no single guaranteed first ore.

Place a sample in the first slot to discard that ore in Block mode. Change to Allow to keep the listed ores instead. Filters discard rolls, so they can spend a cycle with nothing to collect. Remove the filters and return to Block when diagnosing a quiet machine. Try Batch only after the first single draw succeeds.

## Size the output

The two Batch modes group 16 independent draws. One draw takes 1 mB of optional gas. Batch needs 16 mB together. A short dose stays in the tank and the draw runs dry. Use one gas at a time. Neon gives four pieces per accepted draw, krypton eight, xenon 16 and oganesson 64. Rejected rolls still use that dose.

Keep one visible output slot empty. Let the overflow tray drain before the next cycle. The power fitting only accepts LuV or lower packets, even with a better core. Keep the entire footprint loaded and authorized for mining. Check the power and output meters separately. A lit spindle and moving gimbals show production. Violet seals mark progress paid for with magic.

If it stops, confirm void mining is allowed here and that the local table contains ores. Check your fittings, filters and outlet before changing the core.

## Structure

7 wide, 7 deep and 9 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 190 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 104 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 72 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 72 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBBBBBB / BBBBBBB / BBBBBBB / BBBBBBB / BHBBBHB
- Floor 2 · BBBBBBB / BFFBFFB / BFKKKFB / BBKKKBB / BFKKKFB / BFFBFFB / BBBBBBB
- Floors 3 through 4 · FFBBBFF / FGGBGGF / BGKKKGB / BBKKKBB / BGKKKGB / FGGBGGF / FFBBBFF
- Floor 5 · BFGGGFB / FGFGFGF / GFKKKFG / GGKKKGG / GFKKKFG / FGFGFGF / BFGGGFB
- Floors 6 through 7 · FFBBBFF / FGGBGGF / BGKKKGB / BBKKKBB / BGKKKGB / FGGBGGF / FFBBBFF
- Floor 8 · BBBBBBB / BFFBFFB / BFKKKFB / BBKKKBB / BFKKKFB / BFFBFFB / BBBBBBB
- Floor 9 · BFFBFFB / FBBGBBF / FBKKKBF / BGKKKGB / FBKKKBF / FBBGBBF / BFFBFFB

## Recipe

<RecipesFor id="valiertweaks:grand_machine_7:7" />
