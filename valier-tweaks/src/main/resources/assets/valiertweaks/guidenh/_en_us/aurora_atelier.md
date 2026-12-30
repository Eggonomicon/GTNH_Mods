---
item_ids:
  - valiertweaks:grand_machine_8:1
navigation:
  title: "Aurora Atelier"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:1
  position: 155
---

# Aurora Atelier

<FloatingImage src="/pictures/aurora_atelier.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:1" />
</GameScene>

## Manufacture solar components

The Atelier is a factory. It consumes power to make solar parts. It can work indoors and at night.

In an HV assembler combine a Solar Factory controller, a maintenance hatch, one HV input bus, three HV fluid input hatches, one HV output bus, an EV circuit and a Runic Brass Core. Project nine wide, ten high and seven deep. Fit an HV or better [Voltage Core](voltage_cores.md).

## Choose a hardware mark

Load the first three positions of the second tray with one plain local barrel each. The order is casing, frame and tiered glass. Match a complete row. In positions four and five insert loose stacks where listed. Leave unused sockets empty.

- Mark I uses 33 Stainless Steel casings, 20 Damascus Steel frames and 24 glass. No precision or pipe parts.
- Mark II uses 93 Robust Tungstensteel casings, 75 Tungsten frames and 74 glass. Add 20 matching precision unit casings.
- Mark III uses 132 Advanced Iridium casings, 24 Tungsten frames and 67 glass. Add 26 matching precision unit casings and six Black Plutonium Pipe Casings.

Fit two standard two-amp hatches matching the core in positions six and seven. Leave the final two spaces clear.

## Try one plate

Start at HV with Mark I and Pooled. Add one Reinforced Aluminium Iron Plate, one Vibrant Crystal, one Industrial Diamond, two Red Alloy Plates and four Red Alloy Screws. Supply 144 mB molten soldering alloy. Expect one Irradiant Reinforced Aluminium Plate in 60 ticks. The lens turns gold and the etching heads move. Paid acceleration lights the violet tips.

Banks separates the first five slots from the last four. Keep a recipe together. Use Pooled when you need more slots. Try Batch on repeat orders after the first plate succeeds. For wafer recipes follow the displayed solar recipe and include the actual wafers. If it stalls, confirm the hardware mark, precision units, wafer identity and output space.

## Structure

9 wide, 7 deep and 10 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 122 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 44 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 100 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 73 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBHBBBHBB
- Floors 2 through 3 · FBBBBBBBF / BKKKKKKKB / BGBGBGBGB / BKKKKKKKB / BGBGBGBGB / BKKKKKKKB / FBBBBBBBF
- Floors 4 through 5 · FG.....GF / GK.....KG / ...GGG... / FKGGKGGKF / ...GGG... / GK.....KG / FG.....GF
- Floor 6 · ......... / ......... / ..FGGGF.. / .KKGGGKK. / ..FGGGF.. / ......... / .........
- Floors 7 through 8 · ......... / ......... / .FGGGGGF. / FKGGKGGKF / .FGGGGGF. / ......... / .........
- Floor 9 · ......... / ......... / ..FGGGF.. / .KKGGGKK. / ..FGGGF.. / ......... / .........
- Floor 10 · ......... / ......... / ...FGF... / ..BKKKB.. / ...FGF... / ......... / .........

## Recipe

<RecipesFor id="valiertweaks:grand_machine_8:1" />
