---
item_ids:
  - valiertweaks:grand_machine_9:10
navigation:
  title: "Arcane Librarium"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:10
  position: 180
---

# Arcane Librarium

<FloatingImage src="/pictures/arcane_librarium.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:10" />
</GameScene>

A round reading room under a brass dome. It does the work of every way to enchant in the pack: EnderIO's **Enchanter**, Thaumic Tinkerer's **Osmotic Enchanter**, Botania's **Mana Enchanter**, the **enchanting table** and the **anvil**.

## Why build it

- **It remembers.** Read a book into it once, and it can write that enchantment on as many things as you like.
- **You choose** the enchantment. No chance, no bookshelves, no "too expensive".
- **Any ink will do:** mana, life essence, essentia or liquid experience.
- **It goes further.** With better cores it writes levels past the highest.

## Use it

1. Fit an **HV core** or better.
2. Put in one **enchanted book** of each enchantment you want it to know. It reads the book and keeps what is in it. The book is used up.
3. Put a book of what you want under **Make**. That one is only a picture: you can drag it from NEI.
4. Give it ink (below).
5. Put in your sword, or name a barrel of swords in **Items from**. Up to nine pieces are done together.

## The five modes

| Mode | What it does |
| --- | --- |
| **Bind** | Writes everything under Make on each piece that can have it. What can't have it passes through |
| **Exalt** | The same, but past the highest level (below) |
| **Write** | Turns plain books into enchanted books, in turn, one of each under Make |
| **Unbind** | Takes enchantments off, each into a plain book you put in. The piece is kept, and the hall learns them |
| **Enchant** | Like an enchanting table at level 30, by chance |

## Ink

It uses whichever of these it has enough of, half of what NEI and the other enchanters show.

| Ink | How it comes in |
| --- | --- |
| **Mana** | A full Mana Pool right beside the main block |
| **Life essence** | By pipe, or a fluid barrel named in **Fluid from** |
| **Essentia** | By tube, from jars beside it, or essentia barrels in **Fluid from**. Thaumcraft has no aspects for some enchantments: use another ink there |
| **Liquid experience** | By pipe or by name. The **Enchant** mode always takes this |

The room lights up in the colour of its ink: blue, red, violet or green.

## Past the highest level

Choose **Exalt**. The hall must know the enchantment at its highest level first.

| Core | HV | EV, IV | LuV, ZPM | UV and up |
| --- | --- | --- | --- | --- |
| Levels past the highest | None | 1 | 2 | 3 |

So a Sharpness V book gives Sharpness VI with an EV core. Each step further takes much more ink. Enchantments with only one level stay as they are.

## On magic

Set **x2**, **x3** or **x4**. It writes that many times as fast for no more EU, and saves some of the ink: a quarter at x4. What it saved pays for later pieces.

## When it stops

- **Put enchanted books under Make**: it has no order.
- **Has not read … yet**: put in a book with that enchantment.
- **Lacks ink**: it says how much of each it would take. One is enough.
- **A plain book for each enchantment that comes off**: Unbind needs books to put them in.
- **Core: EV or higher**: Exalt needs it.

Break it, and it drops the **Tome of the Librarium** with all it knew. Read that into the next one.

For one block's worth of enchanting, there is the [Arcane Lectern](arcane_lectern.md).


## Structure

9 wide, 9 deep and 7 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 107 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 48 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 15 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 4 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBBBCBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBBKBBBB / BBBBBBBBB / BBBBBBBBB / BBBBBBBBB / BBBHBHBBB
- Floor 2 · ......... / .F.....F. / B.......B / B.......B / B...K...B / B.......B / B.......B / .F.....F. / ..BBBBB..
- Floor 3 · ......... / .F.....F. / B.......B / B.......B / B.......B / B.......B / B.......B / .F.....F. / ..BBBBB..
- Floor 4 · ......... / .F.....F. / G.......G / G.......G / G.......G / G.......G / G.......G / .F.....F. / ..GGGGG..
- Floor 5 · ..FFFFF.. / .F.....F. / F.......F / F.......F / F.......F / F.......F / F.......F / .F.....F. / ..FFFFF..
- Floor 6 · ......... / ......... / ..F...F.. / ......... / ....K.... / ......... / ..F...F.. / ......... / .........
- Floor 7 · ......... / ......... / ......... / ...FFF... / ...FKF... / ...FFF... / ......... / ......... / .........

## Recipe

Two of EnderIO's Enchanters, Thaumic Tinkerer's Osmotic Enchanter and an [Arcane Lectern](arcane_lectern.md) go into it.

<RecipesFor id="valiertweaks:grand_machine_9:10" />
