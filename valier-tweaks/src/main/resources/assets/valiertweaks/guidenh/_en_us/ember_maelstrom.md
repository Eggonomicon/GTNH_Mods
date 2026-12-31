---
item_ids:
  - valiertweaks:grand_machine_9:5
navigation:
  title: "Ember Maelstrom"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:5
  position: 175
---

# Ember Maelstrom

<FloatingImage src="/pictures/ember_maelstrom.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:5" />
</GameScene>

A whirl of fire in a black ring. It burns magical things for EU, and stands in for GregTech's **Magic Energy Converter**.

## Why build it

- **Twice the EU when it is hot.** Cold, it gets as much from a fuel as GregTech's converter. After five minutes of fire it gets twice that.
- **It burns more.** Every solid magic fuel of GregTech's, and also embers, wisp essence and blaze powder.
- **16 A of its core's voltage**, 64 A on magic. GregTech's gives 1 A.
- **Nothing is wasted.** If nobody takes the EU, it burns nothing.

## Use it

1. Fit an **HV core** or better.
2. Put fuel in, by hand, by pipe, or with the name of a barrel in **Tags**, at **Items from**.
3. Take the EU at its **front**, or with a **LuV core** press **Front** for **Wireless**.
4. Keep the fire going. The menu shows its heat. It cools in a little over a minute when it runs out.

| Fuel | EU cold | EU hot |
| --- | --- | --- |
| Blaze Powder | 10,000 | 20,000 |
| Ember Shard | 20,000 | 40,000 |
| Wisp Essence | 60,000 | 120,000 |
| Ember Crystal | 120,000 | 240,000 |
| Shard of an element | 320,000 | 640,000 |
| Balanced Shard | 720,000 | 1,440,000 |

An Aetheric Condenser makes a shard every 30 seconds for almost nothing. That is about 1,000 EU a tick for each one, in a hot Maelstrom.

## On magic

Put fuel in its **Magic** slots too and set **x2**, **x3** or **x4**. It gives that many times the EU for the same fuel.

## When it stops

- **Put in embers, shards or wisp essence**: it is out of fuel.
- **Nothing at the front takes EU**: put a cable or a battery there.
- **Wireless: LuV core or higher**: fit a better core, or press the button for Front.

## Structure

7 wide, 7 deep and 6 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 37 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 36 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 10 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBKKKBB / BBKKKBB / BBKKKBB / BBBBBBB / BBHBHBB
- Floor 2 · F.....F / ..FFF.. / .FGGGF. / .FGKGF. / .FGGGF. / ..FFF.. / F.....F
- Floor 3 · F.....F / ....... / ....... / ....... / ....... / ....... / F.....F
- Floor 4 · F.....F / ....... / ....... / ....... / ....... / ....... / F.....F
- Floor 5 · FF...FF / F.....F / ....... / ....... / ....... / F.....F / FF...FF
- Floor 6 · G.....G / ....... / ....... / ....... / ....... / ....... / G.....G

## Recipe

GregTech's Magic Energy Converter goes into it.

<RecipesFor id="valiertweaks:grand_machine_9:5" />
