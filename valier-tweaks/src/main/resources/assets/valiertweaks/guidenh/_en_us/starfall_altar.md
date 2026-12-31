---
item_ids:
  - valiertweaks:grand_machine_9:7
navigation:
  title: "Starfall Altar"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:7
  position: 177
---

# Starfall Altar

<FloatingImage src="/pictures/starfall_altar.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:7" />
</GameScene>

An altar that calls stars down out of the sky and takes them apart in its bowl. It stands in for Blood Magic's meteor ritual, the **Mark of the Falling Tower**.

## Why build it

- **All of it is ore.** A ritual's meteor is a ball with stone in it. Here every block is what you wanted.
- **Two and a half times as much** as the ritual's best meteor with every reagent. No Fortune pick, no reagents.
- **Half the life essence.**
- **Nothing lands in your world.** No crater, no mountain to dig, no lag. You see the star fall, and its ore goes to your barrels.
- **It runs by itself.** Every 20 seconds, or every 5 on magic.

## Use it

1. Build it where its middle sees the open sky. Fit an **IV core** or better.
2. Put in the **focus** of a meteor: the same item you would throw into the ritual. NEI shows them. Or name a barrel of them in **Tags**, at **Items from**.
3. Give it **life essence**. It takes it from its tank first: pipe it in, or name its barrel at **Fluid from**. After that it takes from your own **network**, as the ritual does.
4. Name barrels for the ore in **Items to**. A star brings thousands of blocks, more than chests can take quickly.

| Core | Stars at once |
| --- | --- |
| IV | 1 |
| LuV | 2 |
| ZPM | 4 |
| UV | 8 |
| Each one above | Twice as many |

It keeps up to 4,096 of each focus and takes turns between kinds. The light has the colour of the star's main ore.

## On magic

Set **x2**, **x3** or **x4**. The stars fall that many times as fast, for that much less EU each, and there is more in them: half as much again at x4.

## When it stops

- **Put in the focus of a meteor**: it has none.
- **Lacks … LP**: neither its tank nor your network holds enough life essence for that star.
- **It sees no sky**: something solid is above its middle.
- **Its ore has nowhere to go**: empty the outputs or name more barrels.

## Structure

9 wide, 9 deep and 6 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 57 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 44 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 11 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBFFFBBB / BBFKKKFBB / BBFKKKFBB / BBFKKKFBB / BBBFFFBBB / BBBBBBBBB / BBBHBHBBB
- Floor 2 · F.......F / ..F...F.. / .F.....F. / ...GGG... / ...GKG... / ...GGG... / .F.....F. / ..F...F.. / F.......F
- Floor 3 · F.......F / ..F...F.. / .F.....F. / ......... / ....K.... / ......... / .F.....F. / ..F...F.. / F.......F
- Floor 4 · F.......F / ..G...G.. / .G.....G. / ......... / ......... / ......... / .G.....G. / ..G...G.. / F.......F
- Floor 5 · F.......F / ......... / ......... / ......... / ......... / ......... / ......... / ......... / F.......F
- Floor 6 · G.......G / ......... / ......... / ......... / ......... / ......... / ......... / ......... / G.......G

## Recipe

Blood Magic's Master Ritual Stone and an awakened Activation Crystal go into it.

<RecipesFor id="valiertweaks:grand_machine_9:7" />
