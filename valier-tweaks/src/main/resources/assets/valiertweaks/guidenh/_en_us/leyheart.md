---
item_ids:
  - valiertweaks:grand_machine_9:3
navigation:
  title: "Leyheart"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:3
  position: 173
---

# Leyheart

<FloatingImage src="/pictures/leyheart.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:3" />
</GameScene>

A floating crystal heart that drinks essentia and beats out EU. It stands in for GregTech's **Magical Energy Absorber**.

## Why build it

- **Twice the EU** of every essentia.
- **Any essentia works.** The ones you never know what to do with are fuel.
- **16 A of its core's voltage**, 64 A on magic. GregTech's gives 1 A.
- **Nothing is wasted.** If nobody takes the EU, it uses nothing up.
- **Room for 1,000,000 essentia**, of all kinds together.

## Use it

1. Fit an **HV core** or better.
2. Bring essentia. Run Thaumcraft tubes to its hatches, or put the name of your essentia barrels in **Tags**, at **Magic from**.
3. Take the EU at its **front**, where the menu says **Front**. With a **LuV core** you can press that button for **Wireless**: the EU goes to your team's wireless network.

| Essentia | EU of one |
| --- | --- |
| Terra, Aer | 640 |
| Ignis | 2,560 |
| Potentia, Praecantatio, Auram | 10,240 |
| Electrum | 15,360 |

It takes from the kind it holds most of first. The heart, the runes and the lightning have the colour of what it drinks.

## On magic

Set **x2**, **x3** or **x4**. It gives that many times the EU for the same essentia. It fills its charge by itself from what it holds: Ignis, Potentia, Praecantatio, Ordo, Aer, Lux and Auram can do that. Solid magic fuel works too.

## When it stops

- **Bring it essentia, any kind**: it is empty.
- **Nothing at the front takes EU**: put a cable or a battery there.
- **Wireless: LuV core or higher**: fit a better core, or press the button for Front.

## Structure

7 wide, 7 deep and 6 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 45 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 21 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 9 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBBBBBB / BBBKBBB / BBBBBBB / BBBBBBB / BBHBHBB
- Floor 2 · F.....F / ....... / ...F... / ..FKF.. / ...F... / ....... / F.....F
- Floor 3 · F.....F / ....... / ....... / ...G... / ....... / ....... / F.....F
- Floor 4 · F.....F / ....... / ..GGG.. / ..GKG.. / ..GGG.. / ....... / F.....F
- Floor 5 · F.....F / ....... / ..GKG.. / ..KKK.. / ..GKG.. / ....... / F.....F
- Floor 6 · FF...FF / F.....F / ..GGG.. / ..GKG.. / ..GGG.. / F.....F / FF...FF

## Recipe

GregTech's Magical Energy Absorber goes into it.

<RecipesFor id="valiertweaks:grand_machine_9:3" />
