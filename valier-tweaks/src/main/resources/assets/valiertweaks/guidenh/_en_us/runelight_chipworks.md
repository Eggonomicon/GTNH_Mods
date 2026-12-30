---
item_ids:
  - valiertweaks:grand_machine_8:13
navigation:
  title: "Runelight Chipworks"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:13
  position: 167
---

# Runelight Chipworks

<FloatingImage src="/pictures/runelight_chipworks.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:13" />
</GameScene>

Builds the last circuits straight from their real parts. It does the work of GregTech's Nanochip Assembly Complex and all ten of its modules.

## Why build it

- **Half the EU** that GregTech's complex takes when it has every bonus at once: calibrated, best casings, best lasers and best water. So it is at least **twice as fast** on the same power.
- No modules, no vacuum conveyors, no colours to match, no splitters. The steps in between happen inside.
- **245 blocks of space**. GregTech's hall alone is over 60 blocks wide.
- A batch of 64 circuits is one job. It costs the server no more than a single one.

## Running it

1. Fit a **UHV core** for crystal circuits, **UEV** for the Crystal Mainframe and wetware, **UIV** for bioware and optical, **UXV** for pico and beyond. NEI says which.
2. Put **the circuit to make** under **Make** in the menu. One is best. With several it makes the first it has parts for.
3. Name the barrels with your parts in **Items from**, or bring them by pipe. It lets in only the parts of the circuits under Make.
4. Pipe in the fluids NEI shows, or name their barrels in **Fluid from**. The smaller gauges are tanks 9 to 20.
5. Name a barrel for the circuits in **Items to**.

Look at the **Runelight Chipworks** page in NEI for the whole list of parts. It is longer than GregTech's, as it counts every step: the biggest circuit takes 21 kinds.

## The drawers

Parts don't stay in its slots. A moment after they arrive they move to drawers inside, up to 4,096 of a kind, and make room for the next. The menu says what is still missing.

**To get them back**, take the circuit out of **Make**: the drawers empty into the output slots. If you break the machine, they drop.

## The strands of the last circuit

The **Lost Quantum Mainframe Rack** is a recipe of its own. It gives 4 Macrocosmic and 4 Pulsating strands with it, as the residue of the rack spins them. Finish all three in the machines GregTech has for that. Then they go into the Planck-Scale Circuit.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed for no more EU. At x4, one circuit in ten is **made twice** from the parts for one. Without fuel it goes on at x1.

## When it stops

- **Put the circuit under Make**: it doesn't know what to do yet.
- **Lacks** and a part: bring that. "And 3 more" means three other kinds are missing too.
- **Better core**: the circuit asks for a higher tier.
- **Full**: the circuits have nowhere to go.

## Structure

7 wide, 7 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 37 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 48 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 24 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 13 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBFFFBB / BBFKFBB / BBFFFBB / BBBBBBB / BHBBBHB
- Floor 2 · FGGGGGF / G.....G / G.KKK.G / G.KKK.G / G.KKK.G / G.....G / FGGGGGF
- Floor 3 · F.....F / ....... / ..FGF.. / ..GKG.. / ..FGF.. / ....... / F.....F
- Floor 4 · F.....F / ....... / ....... / ...K... / ....... / ....... / F.....F
- Floor 5 · FFFFFFF / F.....F / F.....F / F..K..F / F.....F / F.....F / FFFFFFF

## Recipe

One Nanochip Assembly Complex and one Nanochip Assembly Matrix module go into it.

<RecipesFor id="valiertweaks:grand_machine_8:13" />
