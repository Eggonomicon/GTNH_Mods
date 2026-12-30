---
item_ids:
  - valiertweaks:grand_machine_8:10
navigation:
  title: "Astral Worldheart"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:10
  position: 164
---

# Astral Worldheart

<FloatingImage src="/pictures/astral_worldheart.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:10" />
</GameScene>

Mixes plasmas and forges with them. One small star for the work of GregTech's Transcendent Plasma Mixer and Dimensionally Transcendent Plasma Forge.

## Why build it

- A forge recipe takes **40% of the time and 80% of the EU**, and half its catalyst. Below the tier of its power it goes faster still, for no more EU. GregTech's forge must run for eight hours without a break before its catalyst is that cheap.
- **343 blocks of space**, where the forge alone is 33 wide and 33 deep.
- Twenty fluids fit in it at once, so the biggest mix needs no second machine.
- A batch is one job, whatever its size. It costs the server next to nothing.

## Running it

1. Fit a **UIV core** or better. The hottest recipes need **UMV** or **UXV**.
2. Set what it does:

| Setting | What it does | At once |
| --- | --- | --- |
| **Mix plasma** | The recipes of the Transcendent Plasma Mixer | 1,024 |
| **Forge** | The recipes of the Plasma Forge | 64 |
| **Converge** | The same, faster for more catalyst | 16 |

3. To forge, put **16 heating coils** in the left place of the middle tray. They stay. NEI shows the heat a recipe needs: Awakened Draconium coils do for 10,800 K, Infinity and Hypogen for more. A better core adds some heat too, and each 1,800 K to spare makes it four times as fast.
4. To converge, put a **Transdimensional Alignment Matrix** beside them.
5. Set the **circuit number** NEI shows.
6. Bring the fluids by pipe, or name their barrels in **Fluid from**. The smaller gauges are tanks 9 to 20.

## Where the EU comes from

It looks at your team's **wireless EU network** first. If that holds enough for one recipe, the whole batch is paid at once. If not, it draws from its **energy hatches** while it runs, and takes longer if they are too weak. The menu says which.

## Converge

Extra catalyst turns ordinary overclocks into perfect ones, by the same sum GregTech's forge uses, at half the price. The residue in **Dimensionally Transcendent Residue** grows with it. How many overclocks there are depends on your core and energy hatches.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed, and up to **half as much residue again**. It never takes more EU for that. Without fuel it goes on at x1.

## When it stops

- **Coils**: fewer than 16 lie in the middle tray.
- **Too cold**: the recipe needs hotter coils.
- **Better core**: the recipe needs a higher tier.
- **Something missing**: no alignment matrix for Converge.
- **Full**: name a barrel for each product in **Fluid to**, the residue too.

## Structure

7 wide, 7 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 45 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 60 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 11 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBFFFBB / BBFKFBB / BBFFFBB / BBBBBBB / BHBBBHB
- Floor 2 · F.GGG.F / .F...F. / G.....G / G..K..G / G.....G / .F...F. / F.GGG.F
- Floor 3 · F.....F / ....... / ....... / ...K... / ....... / ....... / F.....F
- Floor 4 · F.....F / ....... / ..K.K.. / ...K... / ..K.K.. / ....... / F.....F
- Floor 5 · F.....F / ....... / ....... / ...K... / ....... / ....... / F.....F
- Floor 6 · F.GGG.F / .F...F. / G.....G / G..K..G / G.....G / .F...F. / F.GGG.F
- Floor 7 · FFFFFFF / F.....F / F.BBB.F / F.BKB.F / F.BBB.F / F.....F / FFFFFFF

## Recipe

One Transcendent Plasma Mixer and one Dimensionally Transcendent Plasma Forge go into it.

<RecipesFor id="valiertweaks:grand_machine_8:10" />
