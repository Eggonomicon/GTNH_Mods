---
item_ids:
  - valiertweaks:grand_machine_8:8
navigation:
  title: "Duskbell Arena"
  parent: grand.md
  icon: valiertweaks:grand_machine_8:8
  position: 162
---

# Duskbell Arena

<FloatingImage src="/pictures/duskbell_arena.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_8:8" />
</GameScene>

The drops and experience of the mobs in your Powered Spawners, whole rounds at a time. It stands in for GregTech's Extreme Entity Crusher.

## Why build it

- **No mob is ever in the world.** A mob farm costs the server for every mob it moves. The bell costs it next to nothing, for one kill or a thousand.
- At least twice the crusher's kills for less EU, on the same power, up to a **UV core**. Above that a round is as big as it gets, and the crusher can catch up.
- The weapon doesn't wear, and up to eight spawners take turns.

## Running it

1. Fit an **EV core** or better.
2. Put **Powered Spawners** (EnderIO) in the first eight places. Each must hold a mob: join it to a broken spawner of that mob in an anvil. The Soul Binder changes a broken spawner's mob.
3. Put a **weapon** in the last place if you like. Its damage makes mobs with much health faster. **Looting** counts up to level 4.
4. Set what it does:

| Setting | What it gives |
| --- | --- |
| **All drops** | Everything the mob drops |
| **No gear** | The same without worn or enchanted things |
| **Infernal** | Infernal ones among them too, with their loot. Those cost 8 times the EU and take longer |
| **Altar** | All drops, and 600 LP a kill into a Blood Altar within 8 blocks. Takes half as long again |

| Core | EV | IV | LuV | ZPM | UV | UHV |
| --- | --- | --- | --- | --- | --- | --- |
| Kills at once, at most | 21 | 85 | 341 | 1,365 | 4,096 | 4,096 |

One round takes 40% of the time and 80% of the EU a tick that one kill takes in the crusher. A round never makes more than its places can hold, so mobs that drop much die fewer at once and faster. Armour takes a place each: from **UV** on, **No gear** is the quicker setting for mobs that wear it.

NEI's mob page shows what each mob drops and how often. Every kill also gives 120 mB of **liquid experience**. What finds no room in the tank is let go.

**Items to** and **Fluid to** empty it into barrels you tag. **Items from** brings spawners and weapons. Pipes, hoppers and ME interfaces work too.

## On magic

Put magical fuel in and set **x2**, **x3** or **x4** in the menu: that many times the speed. Whatever isn't certain to drop does so up to **3 times as often**: skulls, rods, rare gear. It never takes more EU for that. Without fuel it goes on at x1.

## When it stops

- **Nothing to do**: no spawner holds a mob, or that mob drops nothing.
- **Better core**: mobs that are always infernal need an IV core.
- **Full**: the drops of the last round are still inside. Give **Items to** a tag, or use **No gear** if armour fills your barrels.

## Structure

5 wide, 5 deep and 6 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 22 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 32 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 12 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 7 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · BBCBB / BBBBB / BBKBB / BBBBB / BHBHB
- Floor 2 · FGGGF / G...G / G.K.G / G...G / FGGGF
- Floors 3 through 4 · F...F / ..... / ..... / ..... / F...F
- Floor 5 · FFFFF / F.K.F / FKKKF / F.K.F / FFFFF
- Floor 6 · ..... / ..F.. / .FBF. / ..F.. / .....

## Recipe

<RecipesFor id="valiertweaks:grand_machine_8:8" />
