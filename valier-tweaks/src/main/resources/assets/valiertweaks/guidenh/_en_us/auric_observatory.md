---
item_ids:
  - valiertweaks:grand_machine_9:13
navigation:
  title: "Auric Observatory"
  parent: grand.md
  icon: valiertweaks:grand_machine_9:13
  position: 183
---

# Auric Observatory

<FloatingImage src="/pictures/auric_observatory.png" displayWidth="300" wrap="inline" alt="Finished" />

Finished. Below are the blocks it is built from: place the last one and it turns into this.

<GameScene width="380" height="160" interactive={true}>
  <ImportStructureLib controller="valiertweaks:grand_machine_9:13" />
</GameScene>

A brass orrery under an open dome. Thaumcraft's aura nodes hang in it as living stars. They give **vis** all day, they **grow**, and two of them **join** into a better one.

## Why build it

- **Your nodes in one safe place.** Nobody has to walk to them, and no hungry node eats your base.
- **Vis is stored.** An energized node gives only while something draws from it. This hall fills a store for each of the six aspects.
- **Vis without relays.** Your machines take it by name, however far off they stand.
- **No luck.** Every pair of stars always makes the same third. You see it before you join them.

## Use it

1. Fit an **HV core** or better.
2. Put an aura node into a jar, Thaumcraft's own way: a cube of glass round it, wooden slabs on top, and a click with a wand that holds 70 vis of each.
3. Put the jar into one of its slots. The node rises into the dome. Jarring often makes it duller. Food makes it bright again.
4. Put a **wand** into a slot. It fills, and comes out when it is full.
5. Open **Sky** to see your stars.

| Core | Stars | Largest in one aspect | Stores of each vis |
| --- | --- | --- | --- |
| HV | 4 | 100 | 500 |
| EV | 6 | 150 | 1,000 |
| IV | 8 | 250 | 2,000 |
| LuV | 10 | 400 | 4,000 |
| ZPM | 12 | 600 | 8,000 |
| UV | 12 | 800 | 16,000 |
| UHV and better | 12 | 1,000 | 32,000, and twice that with each tier |

A node that is larger than this when you put it in keeps its size. It doesn't grow further.

## Where the vis goes

- **Wands**, staffs and sceptres in its slots.
- **Vis relays** within 8 blocks that see its main block. They take it as they take it from an energized node, so an Arcane Workbench with a vis relay works on it.
- **Your machines, by name.** Write a name in **Vis to** on the Tags page, and the same name in a machine's **Magic from**. 1 vis is 10 charge for its overclock. It works for your team only.

## Feed them

Put in shards, or name their barrel in **Items from**. Essentia barrels of the six aspects go in **Essentia from**.

| Food | Worth |
| --- | --- |
| A shard of air, fire, water, earth, order or entropy | 4 of that aspect |
| A balanced shard | 2 of each aspect |
| Essentia of the six | 1 |

It stores 1,024 of each. The smallest star eats first. Choose another in **Sky** with **Feed**.

- A star grows in the aspect it has least of. One point costs 1 food up to 20, 2 up to 40, 3 up to 60, and so on.
- It eats only the six aspects. Others that a node came with stay as they are, and give vis too.
- Food also makes it **brighter**: fading to pale takes 50 food, pale to plain 100, plain to bright 200.

| Brightness | Fading | Pale | Plain | Bright |
| --- | --- | --- | --- | --- |
| Vis | 0.5 x | 0.8 x | 1 x | 1.2 x |

## The six kinds

| Kind | What it is good at |
| --- | --- |
| Normal | Nothing special. Joined with any other kind, it becomes that kind |
| Unstable | 1.2 x of every vis. Growing costs double |
| Sinister | 1.5 x terra and perditio |
| Tainted | 1.5 x ignis and aqua |
| Hungry | Growing costs half |
| Pure | 1.5 x aer and ordo |

In here a tainted star spreads no taint and a hungry one eats nothing but its food.

**Keep many kinds.** Each kind after the first makes all your stars give 6% more, so all six together give 30% more.

## Join two stars

In **Sky**, click one star and right-click another. You see what they become. Press **Join**. Both stay whole until it is done.

- Each aspect: the larger of the two, and half of the smaller. It never goes over your core's limit.
- The **brighter** of the two stays.
- The kind comes from this table, whichever you choose first:

| | Normal | Unstable | Sinister | Tainted | Hungry | Pure |
| --- | --- | --- | --- | --- | --- | --- |
| **Normal** | Normal | Unstable | Sinister | Tainted | Hungry | Pure |
| **Unstable** | Unstable | Unstable | Hungry | Sinister | Pure | Pure |
| **Sinister** | Sinister | Hungry | Sinister | Unstable | Tainted | Normal |
| **Tainted** | Tainted | Sinister | Unstable | Tainted | Sinister | Normal |
| **Hungry** | Hungry | Pure | Tainted | Sinister | Hungry | Normal |
| **Pure** | Pure | Pure | Normal | Normal | Normal | Pure |

With an unstable and a sinister star you can reach all the others: together they make a hungry one, hungry with unstable a pure one, and sinister with hungry a tainted one.

A good way: feed a star up to your core's limit, join a second of another kind to it, and feed that on.

## Take one out

Choose it in **Sky** and press **Take out**. It comes back in its jar, grown as it is, and can stand in the world again. If the hall is broken, every star drops in its jar.

## On magic

Set **x2**, **x3** or **x4**. Stars eat and join that many times as fast for no more EU, and now and then grow a point more than they ate for. The vis they give stays the same.

## When it stops

- **Core: HV or higher**: no star shines without it.
- **Put in an aura node in a jar**: it has no stars yet.
- **A jar stays in its slot**: every place is taken. Fit a better core, or join two.
- **Stars don't grow**: they are at your core's limit, or the food for what they lack is missing. Look at the gauge on the left.
- **A relay finds no vis**: it must see the main block, 8 blocks away at most.


## Structure

11 wide, 11 deep and 8 high. Use one controller at C. Assemble from the floor up.

| Block | Letter | How many | What may replace it |
| --- | --- | --- | --- |
| <ItemImage id="valiertweaks:grand_part:0"/> <ItemLink id="valiertweaks:grand_part:0"/> | **B** | 89 | Nothing |
| <ItemImage id="valiertweaks:grand_part:1"/> <ItemLink id="valiertweaks:grand_part:1"/> | **F** | 64 | Nothing |
| <ItemImage id="valiertweaks:grand_part:2"/> <ItemLink id="valiertweaks:grand_part:2"/> | **G** | 20 | Nothing |
| <ItemImage id="valiertweaks:grand_part:3"/> <ItemLink id="valiertweaks:grand_part:3"/> | **K** | 5 | Nothing |
| <ItemImage id="valiertweaks:grand_part:4"/> <ItemLink id="valiertweaks:grand_part:4"/> | **H** | 2 | Any [hatch](grand_hatches.md) |

Each line reads front to back. Separate rows at each slash. Dots are empty. H marks the service positions.

- Floor 1 · ...BBCBB... / ..BBBBBBB.. / .BBBBBBBBB. / BBBBBBBBBBB / BBBBBFBBBBB / BBBBFKFBBBB / BBBBBFBBBBB / BBBBBBBBBBB / .BBBBBBBBB. / ..BBBBBBB.. / ...BHBHB...
- Floor 2 · ........... / ...F...F... / ........... / .F.......F. / ........... / .....K..... / ........... / .F.......F. / ........... / ...F...F... / ...........
- Floor 3 · ........... / ...F...F... / ........... / .F.......F. / ........... / .....K..... / ........... / .F.......F. / ........... / ...F...F... / ...........
- Floor 4 · ........... / ...F...F... / ........... / .F.......F. / .....G..... / ....GKG.... / .....G..... / .F.......F. / ........... / ...F...F... / ...........
- Floor 5 · ........... / ...F...F... / ........... / .F.......F. / ........... / .....K..... / ........... / .F.......F. / ........... / ...F...F... / ...........
- Floor 6 · ........... / ...FGGGF... / ..G.....G.. / .F.......F. / .G.......G. / .G.......G. / .G.......G. / .F.......F. / ..G.....G.. / ...FGGGF... / ...........
- Floor 7 · ........... / ........... / ....F.F.... / ........... / ..F.....F.. / ........... / ..F.....F.. / ........... / ....F.F.... / ........... / ...........
- Floor 8 · ........... / ........... / ........... / ....FFF.... / ...F...F... / ...F...F... / ...F...F... / ....FFF.... / ........... / ........... / ...........

## Recipe

A Node Stabilizer and a Node Transducer go into it.

<RecipesFor id="valiertweaks:grand_machine_9:13" />
