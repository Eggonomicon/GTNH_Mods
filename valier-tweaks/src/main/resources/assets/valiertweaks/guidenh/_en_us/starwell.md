---
item_ids:
  - valiertweaks:grand_machine_9:4
navigation:
  title: "Starwell"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:4
  position: 174
---

# Starwell

<FloatingImage src="/pictures/starwell.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:4" />
</GameScene>

A well that draws starlight down into a bowl of lenses. It makes EU from the sky, and takes nothing.

## Why build it

- **Free.** No fuel, no fluid, no upkeep.
- **It works at night.** GregTech's solar panels give 1 A by day and nothing at night or in rain. This gives **4 A** at night, 2 A by day, and still half of that in rain.
- **Space is always night.** In space and in the End it gives all it has, all the time.
- **Four times as much on magic.**

## Use it

1. Build it where its middle sees the open sky. Glass above it is fine.
2. Fit an **HV core** or better. A better core gives more EU: it is always amperes of the core's own voltage.
3. Take the EU at its **front**, or with a **LuV core** press **Front** for **Wireless**.

| Sky | Starlight | HV core | On x4 |
| --- | --- | --- | --- |
| Night, space, the End | 100% | 2,048 EU/t | 8,192 EU/t |
| Day | 50% | 1,024 EU/t | 4,096 EU/t |
| Night, rain | 50% | 1,024 EU/t | 4,096 EU/t |
| Day, rain | 25% | 512 EU/t | 2,048 EU/t |

## On magic

Put magical fuel in and set **x2**, **x3** or **x4**. It uses charge only for the extra EU that something takes.

## When it stops

- **It sees no sky**: something solid is above its middle, or the world has no sky.
- **Nothing at the front takes EU**: put a cable or a battery there.
- **Wireless: LuV core or higher**: fit a better core, or press the button for Front.

## Structure

7 wide, 7 deep and 6 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 45 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 5 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBBBBBB / BBBKBBB / BBBBBBB / BBBBBBB / BBHBHBB
- Floor 2 · F.....F / ....... / ..FFF.. / ..FKF.. / ..FFF.. / ....... / F.....F
- Floor 3 · F.....F / ....... / ....... / ...K... / ....... / ....... / F.....F
- Floor 4 · F.....F / ....... / ....... / ...K... / ....... / ....... / F.....F
- Floor 5 · F.....F / ....... / ..GGG.. / ..GKG.. / ..GGG.. / ....... / F.....F
- Floor 6 · FFGGGFF / F.....F / G.....G / G.....G / G.....G / F.....F / FFGGGFF

## Recipe

A GregTech solar panel goes into it.

<RecipesFor id="valiertweaks:grand_machine_9:4" />
