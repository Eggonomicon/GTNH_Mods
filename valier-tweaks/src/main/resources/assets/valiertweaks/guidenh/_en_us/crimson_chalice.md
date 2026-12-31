---
item_ids:
  - valiertweaks:grand_machine_9:11
navigation:
  title: "Crimson Chalice"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:11
  position: 181
---

# Crimson Chalice

<FloatingImage src="/pictures/crimson_chalice.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:11" />
</GameScene>

A great bowl of blood under four bent horns. It makes everything Blood Magic's **Blood Altar** makes, of every tier, and does the **Ritual of the Binding**.

## Why build it

- **No runes, no ritual stones, no standing by.** Say what you want and put the parts in.
- **Sparing** with life essence: it takes half of what NEI shows for the altar.
- **Up to 64 at once.**
- **It fills your soul network** by itself.

## Use it

1. Fit an **MV core** or better.
2. Put what you want under **Make**, such as a Blank Slate. You can drag it from NEI.
3. Put in the parts, or name their barrel in **Items from**.
4. Give it **life essence**: by pipe, or a fluid barrel named in **Fluid from**. With an empty tank it takes it from your own soul network.

| Core | MV | HV | EV | IV | LuV |
| --- | --- | --- | --- | --- | --- |
| Recipes of altar tier | 1 and 2 | 3, and binding | 4 | 5 | 6 |

## Where life essence comes from

- A [Duskbell Arena](duskbell_arena.md) within 8 blocks spills into it by itself, half as much again as into an altar.
- An altar of your own, by pipe.
- Your soul network, when the tank is empty.

## Fill network

Set the mode to **Fill network**. It pours the life essence in its tank into the network of whoever placed it: 25,000 a second at MV, twice that with each tier. It stops when the network holds what the best blood orb that player has used allows.

A blood orb needs no charging then: it draws on the same network.

## On magic

Set **x2**, **x3** or **x4**. It works that many times as fast for no more EU, and now and then gives one more.

## When it stops

- **Put the item under Make**: it has no order.
- **Lacks … life essence**: pipe some in, or fill your network.
- **Core too low**: see the table above.
- **Its owner has never used a blood orb**: right-click one once.

The blood in the bowl stands as high as its tank is full.


## Structure

7 wide, 7 deep and 6 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 37 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 28 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBCBBB / BBBBBBB / BBFFFBB / BBFKFBB / BBFFFBB / BBBBBBB / BBHBHBB
- Floor 2 · F.....F / ....... / ....... / ...K... / ....... / ....... / F.....F
- Floor 3 · F.....F / ....... / ..GGG.. / ..GKG.. / ..GGG.. / ....... / F.....F
- Floor 4 · ....... / .FGGGF. / .G...G. / .G...G. / .G...G. / .FGGGF. / .......
- Floor 5 · ....... / .F...F. / ....... / ....... / ....... / .F...F. / .......
- Floor 6 · ....... / ....... / ..F.F.. / ...K... / ..F.F.. / ....... / .......

## Recipe

A Blood Altar and an MV pump go into it.

<RecipesFor id="valiertweaks:grand_machine_9:11" />
