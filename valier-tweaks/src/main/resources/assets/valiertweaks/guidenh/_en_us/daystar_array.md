---
item_ids:
  - valiertweaks:grand_machine_9:0
navigation:
  title: "Daystar Array"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:0
  position: 170
---

# Daystar Array

<FloatingImage src="/pictures/daystar_array.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:0" />
</GameScene>

Holds a swarm of **Dyson Swarm Modules** in the light of the nearest star and sends their power home. It stands in for the Dyson Swarm Ground Unit.

## Why build it

- **Twice the EU** of every module: 20 million a tick.
- **No computer.** It loses half the modules that GregTech's loses with 100,000 computation a second.
- **Half the coolant**: 30,000 mB of Gelid Cryotheum a minute.
- **Full sun anywhere.** In your own dimension GregTech's makes one hundredth. This one makes at least what it would in the Overworld, and more where the sun is stronger.
- **405 blocks of space** instead of 16 x 16 x 20.

## Use it

1. Fit a **UEV core** or better.
2. Put in Dyson Swarm Modules, by hand, by pipe or from a barrel named in **Items from**. They join the swarm at once, up to 10,000.
3. Pipe in Gelid Cryotheum, or name its barrel in **Fluids from**.
4. Set how the power leaves.

| Mode | What it does |
| --- | --- |
| **Front** | Sends EU out of the front at the core's voltage, up to 4,096 A |
| **Wireless** | Adds it to your team's wireless EU network. The core makes no difference |
| **Recall** | Gives the modules back, by the machine's slots or to **Items to** |

## What it makes

| Modules | EU a tick | Lost an hour |
| --- | --- | --- |
| 100 | 2 billion | 0.3 |
| 1,000 | 20 billion | 3.1 |
| 10,000 | 200 billion | 32 |

Keep a barrel of modules on it, and the lost ones are replaced at once.

**What nobody takes is not made, and then nothing is used up**: no coolant, no module.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the EU from the same modules and the same coolant. Magic is only used for what is taken. Without fuel it goes on at x1.

## When it stops

- **Put in Dyson Swarm Modules**: the swarm is empty.
- **Lacks** and the coolant: bring a minute's worth.
- **Nothing at the front takes EU**: join a cable or a Valier pipe, or set Wireless.
- **UEV core or higher**: fit a better core.

Broken, it drops its modules, many of them in one barrel.

## Structure

9 wide, 9 deep and 5 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 69 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 13 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBFFFBBB / BBBFKFBBB / BBBFFFBBB / BBBBBBBBB / BBBBBBBBB / BBBHBHBBB
- Floor 2 · ......... / ..F...F.. / .F.....F. / ...GGG... / ...GKG... / ...GGG... / .F.....F. / ..F...F.. / .........
- Floor 3 · ..F...F.. / ......... / F.......F / ......... / ....K.... / ......... / F.......F / ......... / ..F...F..
- Floor 4 · ..F...F.. / ......... / F.......F / ......... / ....G.... / ......... / F.......F / ......... / ..F...F..
- Floor 5 · ......... / ......... / ......... / ....G.... / ...GKG... / ....G.... / ......... / ......... / .........

## Recipe

A Dyson Swarm Command Center goes into it.

<RecipesFor id="valiertweaks:grand_machine_9:0" />
