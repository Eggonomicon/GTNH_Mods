---
item_ids:
  - valiertweaks:grand_machine_9:12
navigation:
  title: "Manaspring Grove"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:12
  position: 182
---

# Manaspring Grove

<FloatingImage src="/pictures/manaspring_grove.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:12" />
</GameScene>

An island that floats over a well of light, with a spring of mana on it and a gate of leaves. It does Botania's work in one hall: the **Mana Pool**, with and without a catalyst under it, the **Runic Altar**, the **Petal Apothecary**, the **Pure Daisy**, **Terrasteel** and the **elven trades**.

## Why build it

- **It makes its own mana.** Feed it: no flowers to plant, no spreaders to aim.
- **Say what you want** and put the parts in. No throwing, no wand, no standing by.
- **Sparing** with mana: it takes three quarters of what NEI shows.
- **Up to 64 at once.**

## Use it

1. Fit an **MV core** or better.
2. Put what you want under **Make**, such as a Manasteel Ingot. You can drag it from NEI.
3. Put in the parts (Steel or Thaumium Ingots for Manasteel), or name their barrel in **Items from**.
4. **Feed it**: put food or fuel into the same slots, or name a barrel of it in **Items from** too. It eats at once, and the menu shows the mana.

| Core | MV | HV | EV and better |
| --- | --- | --- | --- |
| Makes | Mana Pool, petals, Pure Daisy, runes up to 10,000 mana | every rune | Terrasteel and elven trades |
| Holds | 16 million mana | 32 million | 64 million, and twice that with each tier |

## What it eats

| Food | Mana for one, before bloom |
| --- | --- |
| Bread | 1,600 |
| Steak | 4,096 |
| Any other food | 64 times its hunger points, times its hunger points again |
| Cake | 10,800 |
| Coal | 1,200 |
| Blaze Rod | 1,800 |
| Any other fuel that burns 1,600 ticks or longer | three quarters of its burn time, 24,000 at most |
| Leaves | 160 |
| Flowers of the field | 200 |

It leaves planks, tools, buckets, diamonds and rare dusts alone. It goes on eating until it is full of mana, so give it a barrel of its own, not your pantry. What is a part of something under **Make** is used for that and not eaten.

## The garden remembers

It remembers its **last eight meals**. The more kinds among them, the fuller its **bloom**, and the more mana each meal gives:

| Kinds | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Mana | 0.8 x | 1 x | 1.2 x | 1.4 x | 1.6 x | 1.8 x | 2 x | 2.2 x |

So give it a mixed table: several foods, coal and some leaves. A blossom opens round the spring for each kind. Up to 64 of one thing are one meal.

A good way: put each food in a slot of its own, or name several barrels in **Items from** with commas between them.

## Runes, elves and water

- **Runes are lent.** One set of runes serves for a whole batch. They stay in its drawers, and come out when you ask for something else.
- A rune takes **one Livingrock** besides its parts, as at the altar.
- **Elven trades** need no portal. The gate opens when they come. Each takes 750 mana.
- **Petals** take a bucket of water for each thing, and so does **snow** from the Pure Daisy. Pipe it in, or name a fluid barrel in **Fluid from**.
- **Brews** are made in the [Moonshade Distillery](moonshade_distillery.md).

## Fill pools

Set a **Mana Pool** right beside the main block and the mode to **Fill pools**. The Grove pours its mana into it: 200,000 a second at MV, twice that with each tier. It stops when the pool is full. That mana serves your spreaders, the [Moonshade Distillery](moonshade_distillery.md) and the [Arcane Librarium](arcane_librarium.md).

Under **Make** it works the other way: when its own mana runs out, the Grove takes from pools that touch the main block.

## On magic

Set **x2**, **x3** or **x4**. It works that many times as fast for no more EU, and now and then gives one more. Things the Conjuration Catalyst doubles never come with an extra one.

## When it stops

- **Put the item under Make**: it has no order.
- **Lacks … mana**: feed it, or set a full Mana Pool beside the main block.
- **Lacks** a part: the menu names it. Runes count as parts.
- **Core too low**: see the table above.
- **Food stays in its slot**: it is full of mana, or the food is a part of something under Make.


## Structure

9 wide, 9 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 78 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 45 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 22 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 3 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBHBHBBB
- Floor 2 · F.......F / ......... / ......... / .G.....G. / ....K.... / ......... / ......... / ......... / F.......F
- Floor 3 · F.......F / ......... / ......... / ...FFF... / ...FKF... / ...FFF... / ......... / ......... / F.......F
- Floor 4 · F.......F / ...FFF... / ..FGGGF.. / .FGGGGGF. / .FGGKGGF. / .FGGGGGF. / ..FGGGF.. / ...FFF... / F.......F
- Floor 5 · ......... / ......... / ......... / ......... / ......... / ......... / ..F...F.. / ......... / .........
- Floor 6 · ......... / ......... / ......... / ......... / ......... / ......... / ..F...F.. / ......... / .........
- Floor 7 · ......... / ......... / ......... / ......... / ......... / ......... / ..FFFFF.. / ......... / .........

## Recipe

A Mana Pool and a Runic Altar go into it.

<RecipesFor id="valiertweaks:grand_machine_9:12" />
