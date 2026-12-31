---
item_ids:
  - valiertweaks:grand_machine_9:8
navigation:
  title: "Everbloom Conservatory"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:8
  position: 178
---

# Everbloom Conservatory

<FloatingImage src="/pictures/everbloom_conservatory.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:8" />
</GameScene>

A glass house with six beds of CropsNH crops around a tree in blossom. It stands in for CropsNH's **Industrial Farm** with every unit fitted.

## Why build it

- **Six farms in one.** Each bed gives at least twice what the best fitted Industrial Farm of that tier gives. The whole hall gives 13 times as much.
- **Up to six crops at once**, each in the climate it likes best.
- **Less EU for each item** than the Industrial Farm.
- **No plants in the world.** Nothing to walk through, nothing to tick. Your own crops grow in the beds for you to see.

## Use it

1. Fit an **MV core** or better.
2. Put in **analyzed seeds**. A stack of 64 of one crop fills all six beds. Give it two crops and each gets three beds, and so on up to six.
3. Some crops want a **block under them**. Put one of that block in a free slot. It stays there.
4. Pipe in **water**.
5. Pipe in a **liquid fertilizer** too, if you have one. Crops grow faster on it.
6. Name barrels for the harvest in **Items to**, or take it out by pipe.

The seeds are never used up. Fewer than 64 fill less of their beds.

| Core | One bed, against a bare Industrial Farm |
| --- | --- |
| MV | 4.4 times |
| HV | 8.8 times |
| EV | 13 times |
| IV | 18 times |
| Each one above | 4.4 more |

**Better seeds count.** Growth makes a crop quicker and Gain makes it give more, as on crop sticks.

## On magic

Set **x2**, **x3** or **x4**. It grows that many times as fast for no more EU an item, and each harvest is larger: half as much again at x4.

## When it stops

- **… needs a core of …**: this crop asks for a better seed bed. Others go on growing.
- **… needs a block of its soil**: see step 3. NEI shows which block.
- **Its harvest has nowhere to go**: empty the outputs or name more barrels.
- **No water**: it needs some for every bed.

## Structure

9 wide, 9 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 100 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 52 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 123 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBHBHBBB
- Floor 2 · FGGG.GGGF / GBB...BBG / GBB...BBG / G...B...G / GBB.K.BBG / G...B...G / GBB...BBG / GBB...BBG / FGGGGGGGF
- Floor 3 · FGGG.GGGF / G.......G / G.......G / G.......G / G...K...G / G.......G / G.......G / G.......G / FGGGGGGGF
- Floor 4 · FGGGGGGGF / G.......G / G.......G / G.......G / G...K...G / G.......G / G.......G / G.......G / FGGGGGGGF
- Floor 5 · FFFFFFFFF / F.......F / F.......F / F.......F / F...K...F / F.......F / F.......F / F.......F / FFFFFFFFF
- Floor 6 · ......... / .FGGGGGF. / .G.....G. / .G.....G. / .G.....G. / .G.....G. / .G.....G. / .FGGGGGF. / .........
- Floor 7 · ......... / ......... / ..FGGGF.. / ..GGGGG.. / ..GGGGG.. / ..GGGGG.. / ..FGGGF.. / ......... / .........

## Recipe

CropsNH's Industrial Farm goes into it, and one MV unit of each kind: Growth Acceleration, Fertilizer, Advanced Harvesting and Environmental Enhancement. An assembler makes it.

<RecipesFor id="valiertweaks:grand_machine_9:8" />
