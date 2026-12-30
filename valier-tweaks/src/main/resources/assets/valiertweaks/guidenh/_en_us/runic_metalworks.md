---
item_ids:
  - valiertweaks:grand_machine_8:5
navigation:
  title: "Runic Metalworks"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:5
  position: 159
---

# Runic Metalworks

<FloatingImage src="/pictures/runic_metalworks.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:5" />
</GameScene>

Bends, turns, draws, cuts, presses, hammers and grinds metal, by the hundred. One hall for the work of seven of GregTech's industrial machines.

## Why build it

- It does what the Industrial Bending Machine, Precision Lathe, Wire Factory, Cutting Factory, Forming Press, Sledgehammer and Maceration Stack do, at more than twice their speed and for less EU.
- No item pipe casings, saw blades, solenoids or upgrade chips to find: it is as good as it gets from the first day, and a better core makes it better.
- Up to six fluids of four million litres each, for what the single machines have no room for.

## Running it

1. Set what it does: **Bend**, **Lathe**, **Draw wire**, **Cut**, **Press**, **Hammer** or **Macerate**.
2. Bend, Draw wire and Hammer need a **circuit number** for most things. NEI shows it. Set it on the circuit button.
3. Press needs its **mould** in one of the places. It stays there.
4. Cut needs **water**, distilled water or lubricant, by pipe or tag.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 64 | 96 | 128 | 160 | 192 | 224 | 256 | 288 |

One recipe takes 16% of the time and 80% of the EU a tick that GregTech lists.

**Items from** and **Fluid from** fill it from barrels you tag, **Items to** and **Fluid to** empty it. The filter says what it may take. Pipes, hoppers and ME interfaces work too.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed, and more of every chance product. It never takes more EU for that. Without fuel it goes on at x1.

## When it stops

- **Nothing to do**: the circuit number is another one, the mould is missing, or it is set to other work.
- Two jobs in one hall: build a second one. One set to Bend and one to Draw wire never wait for each other.
- **Full**: an output has no room. Give it a tag or a pipe.

## Structure

7 wide, 5 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 46 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 22 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 19 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBBBBBB / BBBBBBB / BHBBBHB
- Floor 2 · FGGGGGF / GKKBKKG / BKKBKKB / GKKBKKG / FGGGGGF
- Floor 3 · FG...GF / G.KBK.G / B.KBK.B / G.KBK.G / FG...GF
- Floor 4 · BFFFFFB / F.....F / F..K..F / F.....F / BFFFFFB

## Recipe

It is made of our own single machines, which go into it.

<RecipesFor id="valiertweaks:grand_machine_8:5" />
