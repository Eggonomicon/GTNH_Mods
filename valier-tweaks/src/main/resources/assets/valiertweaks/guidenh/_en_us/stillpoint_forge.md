---
item_ids:
  - valiertweaks:grand_machine_8:14
navigation:
  title: "Stillpoint Forge"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:14
  position: 168
---

# Stillpoint Forge

<FloatingImage src="/pictures/stillpoint_forge.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:14" />
</GameScene>

Builds the parts of the last machines from molten fluids that are held perfectly still. It does the work of GregTech's five Bose-Einstein machines: the Entanglement Apparatus, the Containment Field, the Observation Array, the Teleportation Node and the Maxwell Gate.

## Why build it

- **Twice as fast** as GregTech's with the same nanites, for **half the EU**.
- **No condensate to store or guide.** The molten fluids go in as they are, and nothing clogs.
- **Better nanites are never slower.** In GregTech's, each grade above what a step asks for halves the speed.
- **567 blocks of space**. GregTech's Observation Array alone is 61 blocks wide.

## Nanites are its speed

Every recipe asks for nanites of a grade. NEI shows the best one it needs. They live in the machine and are **not used up**.

1. Put one nanite of that grade or better in, and it can work.
2. Put more in, and it gets faster: twice as many, twice as fast. It holds **30,720** of each kind.
3. Add them at any time. A job that is running speeds up at once.

Every nanite that is good enough for a step works on it. So a few of the best are worth more than many of the lowest.

A recipe that has nanites as a **part** gets its fill first. What you put in after that joins the others.

## Running it

1. Fit a **UMV core**, or a **UXV core** for what NEI shows at UXV.
2. Put **the item to make** under **Make** in the menu.
3. Pipe in the **molten fluids**. NEI shows them as entangled condensate: bring the plain fluid of the same name, the same amount. The Entanglement page in NEI lists both side by side.
4. Name the barrels with the parts in **Items from**, or bring them by pipe. Any circuit of the right tier will do.
5. Put the nanites in, by hand or by barrel.
6. Name a barrel in **Items to**.
7. With many nanites, power becomes the limit. It draws up to **256 A**, and **256 A more** for each **Energy Hatch** in an H place. For so much, use the Valier grid.

## The drawers

Parts wait in drawers inside, enough for two or more of what you make. **Barrels fill them directly**: 33 million chips take a moment, not hours. By pipe or by hand they go through its slots.

**To get everything back**, take the item out of **Make**. If a barrel is named in Items to that takes them, they go there at once. The nanites come back too.

If you break the machine, all of it drops. More than 64 stacks of a kind drop inside a barrel.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed for no more EU. At x4, one in ten is **made twice** from the parts for one. Without fuel it goes on at x1.

## When it stops

- **Put the item to make under Make**: it doesn't know what to do yet.
- **Lacks** and a part or fluid: bring that. "And 3 more" means three other things are missing too.
- **Lacks** a nanite **or better**: none of its nanites is good enough.
- **Better core**: the recipe asks for UXV.
- **Full**: what it makes has nowhere to go.

## Structure

9 wide, 9 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 57 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 88 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 23 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBFFFBBB / BBFFFFFBB / BBFFKFFBB / BBFFFFFBB / BBBFFFBBB / BBBBBBBBB / BBHBBBHBB
- Floor 2 · F.......F / .G.....G. / ..FFFFF.. / ..FKKKF.. / ..FKKKF.. / ..FKKKF.. / ..FFFFF.. / .G.....G. / F.......F
- Floor 3 · F.......F / ......... / ......... / ...GGG... / ...GKG... / ...GGG... / ......... / ......... / F.......F
- Floor 4 · F.......F / ......... / ....G.... / ...KKK... / ..GKKKG.. / ...KKK... / ....G.... / ......... / F.......F
- Floor 5 · F.......F / ......... / ......... / ...GGG... / ...GKG... / ...GGG... / ......... / ......... / F.......F
- Floor 6 · F.......F / ......... / ......... / ......... / ....K.... / ......... / ......... / ......... / F.......F
- Floor 7 · FFFFFFFFF / F.......F / F.......F / F.......F / F...K...F / F.......F / F.......F / F.......F / FFFFFFFFF

## Recipe

One Bose-Einstein Condensate Entanglement Apparatus and one Observation Array go into it.

<RecipesFor id="valiertweaks:grand_machine_8:14" />
