---
item_ids:
  - valiertweaks:grand_machine_8:12
navigation:
  title: "Celestial Collider"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:12
  position: 166
---

# Celestial Collider

<FloatingImage src="/pictures/celestial_collider.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:12" />
</GameScene>

Makes things out of particles. It does the work of GregTech's Beam Crafter **and** of the Large Hadron Collider that feeds it.

## Why build it

- **40% of the EU** for the same item, and so about two and a half times as many on the same power.
- GregTech's collider throws dice for every particle, and lets go the ones you didn't want. This one makes only the kinds the recipe names.
- No beam pipes, no focus and no energy to tune. You give it the items and it finds the particles.
- **245 blocks of space**, where GregTech's collider alone fills a stadium.

## Running it

1. Fit a **UV core** or better. NEI shows the EU a recipe needs: some want **UHV**, **UEV**, **UIV** or **UMV**.
2. Put its **detectors** in the middle tray. They are 64 casings of one kind each. They stay there and are never used up.

| 64 of these | Opens |
| --- | --- |
| none | Electrons, protons, neutrons, alpha particles and omega baryons |
| **CMS casings** | What the electromagnetic detector sees |
| **ATLAS casings** | What the weak detector sees |
| **ALICE casings** | What the strong detector sees |
| **LHCb casings** | What the gravity detector sees |

3. Put in the items and fluids NEI shows on the **Beam Crafter** page. Give one recipe at a time, or split them with filters.
4. Name a barrel for the product in **Items to**, or let a pipe take it.

You need no detector to start with. The menu names the one a recipe lacks.

## How fast

A core makes twelve particles a tick at UV, and four times as many with each tier above. For the heavy ones, power sets the pace: add **energy hatches** at the H places. Up to 1,024 recipes run as one job, so a big order costs the server no more than a small one.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed for no more EU. A product that comes by chance comes **up to three times as often**. Without fuel it goes on at x1.

## When it stops

- **Needs 64 ... casings**: put a stack of that detector in the middle tray.
- **Better core**: the recipe asks for a higher tier.
- **Full**: the product has nowhere to go.

## Structure

7 wide, 7 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 38 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 44 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBFFFBB / BBFKFBB / BBFFFBB / BBBBBBB / BHBBBHB
- Floor 2 · ..FGF.. / .F...F. / F.....F / G..K..G / F.....F / .F...F. / ..FGF..
- Floor 3 · .FKGKF. / F.....F / K.....K / G..K..G / K.....K / F.....F / .FKGKF.
- Floor 4 · ..FGF.. / .F...F. / F.....F / G..K..G / F.....F / .F...F. / ..FGF..
- Floor 5 · ....... / ....... / ...F... / ..FBF.. / ...F... / ....... / .......

## Recipe

One Beam Crafter goes into it.

<RecipesFor id="valiertweaks:grand_machine_8:12" />
