---
item_ids:
  - valiertweaks:grand_machine_8:6
navigation:
  title: "Astral Separatorium"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:6
  position: 160
---

# Astral Separatorium

<FloatingImage src="/pictures/astral_separatorium.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:6" />
</GameScene>

Takes things apart and puts them together: spins, electrolyzes, mixes, bathes, washes and grows crystals. One tower for the work of seven of GregTech's industrial machines.

## Why build it

- It does what the Industrial Centrifuge, Electrolyzer, Mixing Machine, Chemical Bath, Ore Washing Plant and Autoclave and the Large Thermal Refinery do, at more than twice their speed and for less EU.
- No spin-up, no item pipe casings, no coils.
- **Six fluids in and twelve out**, by pipe: Trona, Topaz and the other recipes with three gases need no cells here.

## Running it

1. Set what it does: **Centrifuge**, **Electrolyze**, **Mix**, **Bathe**, **Wash**, **Simple wash**, **Autoclave** or **Thermal spin**.
2. Many mixtures need a **circuit number**. NEI shows it.
3. Bring the fluids by pipe or name their barrels in **Fluid from**.
4. Give every product a way out. **Fluid to** takes several names: each fluid goes to the barrel that holds it.

| Core | None, LV | MV | HV | EV | IV | LuV | ZPM | UV |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| At once | 48 | 72 | 96 | 120 | 144 | 168 | 192 | 216 |

One recipe takes 12% of the time and 80% of the EU a tick that GregTech lists.

**Centrifuge** is better still: 65% of the EU, and from a **ZPM core** up three times as many at once. A UIV core doubles the speed as well, and a UMV core makes it eight times. That is more than twice what a Spinmatron-2737 does with the best rotors there are. It needs no rotors, no spin fluid and no coils, and it does the Spinmatron's heavy recipes as well. At that size send its goods to tagged barrels: its nine slots alone pass on 576 items a tick.

**Items from** and **Fluid from** fill it from barrels you tag, **Items to** and **Fluid to** empty it. The filter says what it may take. Pipes, hoppers and ME interfaces work too.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed, and more of every chance product. It never takes more EU for that. Without fuel it goes on at x1.

## When it stops

- **Nothing to do**: the circuit number or a fluid is missing, or it is set to other work.
- **Full**: one product has no room, and the others wait for it. Look at the outlets for the one that is full.
- Wash and Simple wash are different: the first washes crushed ore, the second cleans impure dust.

## Structure

5 wide, 5 deep and 6 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 42 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 37 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BBBBB / BBBBB / BHBHB
- Floors 2 through 3 · FGGGF / GKKKG / GKBKG / GKKKG / FGGGF
- Floor 4 · BFFFB / FKKKF / FKBKF / FKKKF / BFFFB
- Floor 5 · .GGG. / GKKKG / GKBKG / GKKKG / .GGG.
- Floor 6 · .BFB. / BBKBB / FKKKF / BBKBB / .BFB.

## Recipe

It is made of our own single machines, which go into it.

<RecipesFor id="valiertweaks:grand_machine_8:6" />
