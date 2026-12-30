---
item_ids:
  - valiertweaks:grand_machine_8:7
navigation:
  title: "Cinder Manufactory"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:7
  position: 161
---

# Cinder Manufactory

<FloatingImage src="/pictures/cinder_manufactory.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:7" />
</GameScene>

Assembles, cans, smelts, alloys and insulates by the hundred. One hall for GregTech's Large Scale Auto-Assembler, TurboCan Pro, Industrial Arc Furnace, Multi Smelter and L.A.T.E.X.

## Why build it

- More than twice the speed of those machines, for less EU.
- The arc furnace needs no electrodes, the smelter no coils.
- In **Smelt** it takes whatever a furnace smelts, all kinds at once.

## Running it

1. Set what it does: **Assemble**, **Can**, **Arc smelt**, **Smelt**, **Alloy** or **Insulate**.
2. Assemble and Insulate need a **circuit number** for most things. NEI shows it. Set it on the circuit button.
3. Alloy needs its **mould** in one of the places when the recipe has one. It stays there.
4. Arc smelt needs **oxygen**, Insulate **molten rubber**, by pipe or tag.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 64 | 96 | 128 | 160 | 192 | 224 | 256 | 288 |

One recipe takes 16% of the time and 80% of the EU a tick that GregTech lists.

**Items from** and **Fluid from** fill it from barrels you tag, **Items to** and **Fluid to** empty it. The filter says what it may take. Pipes, hoppers and ME interfaces work too.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed, and more of every chance product. It never takes more EU for that. Without fuel it goes on at x1.

## When it stops

- **Nothing to do**: the circuit number is another one, a fluid is missing, or it is set to other work.
- Keep one hall for one product when you assemble: parts for two recipes at once can fill every place.
- **Full**: an output has no room. Give it a tag or a pipe.

## Structure

7 wide, 5 deep and 4 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 55 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBBBBBB / BBBBBBB / BHBBBHB
- Floor 2 · FGFBFGF / GKKBKKG / BKKBKKB / GKKBKKG / FGFBFGF
- Floor 3 · FGF.FGF / GKG.GKG / BKB.BKB / GKG.GKG / FGF.FGF
- Floor 4 · BFB.BFB / FKF.FKF / BKB.BKB / FKF.FKF / BFB.BFB

## Recipe

It is made of our own single machines, which go into it.

<RecipesFor id="valiertweaks:grand_machine_8:7" />
