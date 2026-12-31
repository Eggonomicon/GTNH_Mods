---
item_ids:
  - valiertweaks:grand_machine_8:11
navigation:
  title: "Thaumic Essentia Smeltery"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:11
  position: 165
---

# Thaumic Essentia Smeltery

<FloatingImage src="/pictures/thaumic_essentia_smeltery.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:11" />
</GameScene>

Turns whole loads of items and fluids into the essentia in them. It stands in for GregTech's Large Essentia Smeltery.

## Why build it

- **No aura node.** The Large Essentia Smeltery stops when the node beside it runs low.
- **500 EU a point**, where that one takes 15,360. At least twice its speed with the same core, even if it had 64 amps.
- **All of it, and no more.** No flux, no pollution, nothing lost. Nothing is doubled either, on magic too.
- Nine kinds of item at once: it takes them as they come.

The single block [Essentia Transposer](arcane_essentia_transposer.md) does the same for a handful of items. Build this when an infusion altar or a crop farm keeps you waiting.

## Running it

1. Fit an **HV core** or better.
2. Name an essentia barrel for each aspect in **Essentia to**, with commas between them. Each aspect goes to the barrel that has it, or to an empty one.
3. Put items in, or name their barrel in **Items from**. Fluids work too: a bucket of water is worth as much as a water block.
4. Essentia tubes can take from any [hatch](grand_hatches.md) as well, but slowly.

| Core | HV | EV | IV | LuV | ZPM and up |
| --- | --- | --- | --- | --- | --- |
| Essentia a second | 240 | 960 | 3,840 | 15,360 | 4 times more each |

A load is up to 576 items or buckets. It never takes less than two ticks.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed for the same EU. Essentia is no fuel here: it would burn what it makes. Embers, shards, blaze powder and wisp essence are.

## When it stops

- **Nothing to do**: what is in it holds no essentia. Hold Shift over an item to see its aspects.
- **Better core**: it needs HV.
- **Full**: it holds 1,048,576. Give **Essentia to** a barrel for every aspect, or set the barrels you have to void their overflow.

## Structure

5 wide, 5 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 30 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 19 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 11 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BBKBB / BBBBB / BHBHB
- Floor 2 · FBGBF / B...B / G.K.G / B...B / FBBBF
- Floor 3 · FGGGF / G.K.G / GK.KG / G.K.G / FGGGF
- Floor 4 · FFFFF / F.K.F / FK.KF / F.K.F / FFFFF
- Floor 5 · ..... / .FGF. / .GKG. / .FGF. / .....

## Recipe

A Large Essentia Smeltery goes into it.

<RecipesFor id="valiertweaks:grand_machine_8:11" />
