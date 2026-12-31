---
item_ids:
  - valiertweaks:grand_machine_9:1
navigation:
  title: "Eclipse Matrix"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:1
  position: 171
---

# Eclipse Matrix

<FloatingImage src="/pictures/eclipse_matrix.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:1" />
</GameScene>

Grows **Semi-Stable Antimatter** and turns it into EU for your team's wireless network. It stands in for both of GregTech's antimatter machines: the Stabilization Sequencer that makes it and the Annihilation Matrix that burns it.

## Why build it

- **A reserve that never shrinks.** In GregTech's the sixteen hatches gain and lose by chance, and an error costs a tenth of it. This one grows by the average every second, and loses nothing when something runs out.
- **Twice the antimatter** each second from as much in store, for the same protomatter.
- **Half the EU, half the stabilizers, half the matter.**
- **A quarter more EU** from what it burns, with nothing to balance.
- **567 blocks of space** instead of two halls of 53 and 35 blocks.

## Use it

1. Fit a **UIV core** or better.
2. Set **Grow**. Pipe in **Protomatter**, or name its barrel in **Fluids from**. The first antimatter makes itself.
3. Let the reserve grow. The more there is, the faster it goes.
4. Set **Power** and pipe in matter to burn. Now the reserve stays as it is, and all that grows becomes EU.

| Mode | What it does |
| --- | --- |
| **Grow** | Adds what it gains to the reserve, up to 2 billion mB |
| **Power** | Burns what it gains, and sends the EU to your team's wireless network |
| **Empty** | Gives the reserve back as antimatter, by its hatches or to **Fluids to** |

It pays from its cables first, and then from your team's wireless EU network. Antimatter that you already have joins the reserve when you pipe it in.

## What steadies it

Every one is optional. Pipe one of each row in, the better one if you can. The menu shows what a second brings and costs.

| For | Fluids, worst first |
| --- | --- |
| Less EU to hold it | Molten Purified Tengam, Tachyon Rich Temporal Fluid, Molten Magmatter |
| Less EU to work | Molten SpaceTime, Spatially Enlarged Fluid, Molten Eternity |
| Faster growth | Molten Shirabon, Molten Magnetohydrodynamically Constrained Star Matter |
| Better luck | Naquadah Based Liquid Fuel MkV (Depleted), MkVI (Depleted) |

## What it burns

As much matter as protomatter. **Molten Copper** will do. **Molten Superconductor Base UIV** gives more and **UMV** the most: a fifth to nearly half more, the bigger the reserve.

## How much to keep

With the best stabilizers and matter:

| Reserve | Protomatter a second | EU a tick | On magic at x4 |
| --- | --- | --- | --- |
| 10,000 mB | 84 mB | 13 trillion | 59 trillion |
| 1 million mB | 1,200 mB | 200 trillion | 910 trillion |
| 30 million mB | 9,200 mB | 1,500 trillion | 7,400 trillion |

**Bigger is not always better.** What it costs to hold grows faster than what it brings. Without stabilizers it costs more than it makes from about a million mB on. If the menu shows a minus in Power, stop growing.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the antimatter from the same protomatter, matter and EU, and a tenth more on top at x4. Without fuel it goes on at x1.

## When it stops

- **Lacks** and a fluid: bring a second's worth.
- **Needs** and an amount: neither its cables nor your team's network hold a second's EU.
- **UIV core or higher**: fit a better core.

Nothing is lost while it rests. Broken, it drops its reserve in a fluid barrel.

## Structure

9 wide, 9 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 69 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 41 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 17 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBFFFBBB / BBBFKFBBB / BBBFFFBBB / BBBBBBBBB / BBBBBBBBB / BBBHBHBBB
- Floor 2 · F.......F / ......... / ...GGG... / ..GKKKG.. / ..GKFKG.. / ..GKKKG.. / ...GGG... / ......... / F.......F
- Floor 3 · F.......F / ......... / ......... / ......... / ....K.... / ......... / ......... / ......... / F.......F
- Floor 4 · F.......F / .F.....F. / ......... / ....G.... / ...GKG... / ....G.... / ......... / .F.....F. / F.......F
- Floor 5 · ......... / .F.....F. / ..F.G.F.. / ...GKG... / ..GKKKG.. / ...GKG... / ..F.G.F.. / .F.....F. / .........
- Floor 6 · ......... / .F.....F. / ......... / ....G.... / ...GKG... / ....G.... / ......... / .F.....F. / .........
- Floor 7 · ......... / .F.....F. / ......... / ......... / ......... / ......... / ......... / .F.....F. / .........

## Recipe

Both of GregTech's antimatter machines go into it.

<RecipesFor id="valiertweaks:grand_machine_9:1" />
