---
item_ids:
  - valiertweaks:grand_machine_5:12
navigation:
  title: "Heliostat Spire"
  parent: grand.md
  icon: valiertweaks:grand_machine_5:12
  position: 118
---

# Heliostat Spire

<FloatingImage src="/pictures/heliostat_spire.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_5:12" />
</GameScene>

Convert cold solar salt to hot salt in daylight. Your reflectors collect the heat. Keep the roof and mirrors open to the sky.

## Build the tower

Craft a Solar Tower into the controller between two EV circuits. Put an EV fluid input hatch, hull and output hatch across the middle, then brass plate, Runic Brass Core and brass plate. Build the five by five base and ten layers. Fit an EV [Voltage Core](voltage_cores.md) or higher. The core sets the grade. There is no EU feed.

Keep these parts in the input slots. The shell blocks go outside.

| Slots | Parts | Split |
| --- | --- | --- |
| 1 to 4 | 250 Structural Solar Casings | 64, 64, 64, 58 |
| 5 and 6 | 66 Salt Containment Casings | 64, 2 |
| 7 | Thermally Insulated Casings | 60 |
| 8 | Thermal Containment Casings | 60 |
| 9 | Maintenance Hatch | 1 |

## Place the mirrors

Stand at controller height. The centre lies two blocks behind the controller. Place your own Solar Reflectors around that centre. Start seven blocks out in each compass direction. On each side place five mirrors in a straight line, centred on the midpoint. From the end step one block along **and** one inward, five times to meet the next side. Include both endpoints only once. This first octagon needs 36 mirrors.

| Radius | On this ring | All rings |
| --- | --- | --- |
| 7 | 36 | 36 |
| 9 | 52 | 88 |
| 11 | 68 | 156 |
| 13 | 84 | 240 |
| 15 | 100 | 340 |

Each larger radius adds four mirrors to each straight run. Keep the diagonal cuts the same. Finish the inner ring before expanding. A gap, sleeping chunk, blocked sky, denied land or mirror already bound elsewhere can stop a ring counting.

## Heat and flow

Supply plain cold solar salt and drain hot solar salt separately. Each mB in gives one mB out. Watch the heat and ring count every 200 ticks. Expect 50 valid cycles to reach full efficiency and at least 30,000 heat for hot salt. Rain in a wet biome halves collection. Check the sun and outlet before adding charge.

Every mirror gives a tenth more heat than on a Solar Tower, and warm-up takes half as long. On magic each cycle counts two, three or four times, for heat, salt and warm-up alike; the violet corona shows it. At EV, x2 costs 1,600 charge, x3 costs 3,200 and x4 costs 6,400 per boosted cycle. Leave spare cold salt and room for the extra hot salt. A dry tower gives no free hot salt.

## Layers

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 45 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 56 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each layer is five rows from front to back. C marks the controller. Dots must stay clear. H can take hatches.

- Floor 1 · BBCBB / BBBBB / BBKBB / BBBBB / BHBHB
- Floor 2 · FGGGF / GBBBG / GBKBG / GBBBG / FGGGF
- Floor 8 · FBBBF / BGGGB / BGKGB / BGGGB / FBBBF
- Floor 9 · FGGGF / G...G / G.K.G / G...G / FGGGF
- Floor 10 · ..F.. / .BGB. / FGKGF / .BGB. / ..F..
- Floors 3 through 7 · ..... / .FGF. / .GKG. / .FGF. / .....

## Recipe

<RecipesFor id="valiertweaks:grand_machine_5:12" />
