---
title: What does a whole ore line look like?
order: 16
text: A sample hall for every ore, with a floor plan and what each ore gives.
find: ore processing layout sample line byproducts lapidary mercury persulfate gems floor plan
---
A hall for all your ore, from **EV** on. The [Lapidary Works](lapidary_works.md) does a whole line in one machine, so the plan is five of them on five routes, and three machines that feed and finish. Before EV build the [steam workshop](tutorial-ore.md): three machines and the same idea.

{{plan ore}}

## Who does what

| Hall | Core | Set it to | Takes | Gives |
| --- | --- | --- | --- | --- |
| **1** [Lapidary Works](lapidary_works.md) | EV | Bath + spin | Ore of the first table, Mercury | Dusts |
| **2** Lapidary Works | EV | Bath + spin | Ore of the second table, Sodium Persulfate | Dusts |
| **3** Lapidary Works | EV | Wash + sift | Gem ore, Water | Gems and dusts |
| **4** Lapidary Works | EV | Wash + spin | All other ore, Water | Dusts |
| **5** Lapidary Works | EV | Dry spin | Redstone ore | Redstone, Cinnabar |
| **6** [Astral Separatorium](astral_separatorium.md) | MV | Centrifuge | Cinnabar | Mercury, Sulfur |
| **7** [Infernal Furnace](infernal_furnace.md) | HV | The circuit NEI shows | Dusts too hard for a plain furnace | Hot ingots |
| **8** [Runic Cryogenic Condenser](runic_cryogenic_condenser.md) | HV | | Hot ingots | Ingots |

## Join them

1. Give each ore a barrel and a **channel** named after it: `nickel ore`, `tin ore`. Your miners fill them.
2. On each hall's **Tags** page write the ores it does in **Items from**, and its bath in **Fluid from**.
3. Write the dust channels in **Items to**. Several names go in one box, and each dust finds the barrel that holds it.
4. Set the Stone Dust barrel to **Void overflow**. Every hall makes it, and a hall with nowhere to put it stops.

There is no pipe in this plan, so you may put the halls where you like. More about it: [machines without pipes](howto-tags.md).

> Give a hall only ores that are in its table. It works on the first ore in its slots, and one that has no recipe on its route holds up all the others.

## Hall 1: a bath in mercury

| Raw ore | One ore gives |
| --- | --- |
| Nickel | 3.6 Platinum Metallic Powder, 2 Nickel, 0.05 Cobalt |
| Sheldonite | 3.4 Sheldonite, 0.42 Nickel, 0.10 Palladium Metallic Powder |
| Silver | 4 Silver, 0.42 Sulfur, 0.05 Lead |
| Gold | 3.4 Gold, 0.42 Nickel, 0.05 Copper |
| Galena | 2.4 Silver, 2 Galena, 0.05 Sulfur |
| Lead | 2 Silver, 2 Lead, 0.42 Sulfur |
| Copper | 2 Copper, 1.8 Gold, 0.05 Cobalt |
| Magnetite | 2 Magnetite, 1.8 Gold, 0.05 Iron |
| Chalcopyrite | 2 Chalcopyrite, 1.4 Gold, 0.42 Cobalt, 0.05 Pyrite |
| Tungstate | 4.8 Silver, 4 Tungstate, 0.05 Manganese |

Each ore takes 2,000 mB of mercury, Tungstate 4,000. The platinum powder of nickel ore is the best way into the [platinum line](howto-platinum.md).

**Where the mercury comes from:** hall 5. One Redstone ore gives 10 Redstone and 2.2 Cinnabar, and hall 6 makes 1,000 mB of mercury from 2 Cinnabar. So two Redstone ores wash one nickel ore.

## Hall 2: a bath in sodium persulfate

| Raw ore | One ore gives |
| --- | --- |
| Tin | 2 Tin, 1.8 Zinc, 0.05 Iron |
| Zinc | 3.4 Zinc, 0.42 Gallium, 0.05 Tin |
| Tetrahedrite | 3.4 Tetrahedrite, 0.42 Zinc, 0.05 Antimony |
| Cobalt | 3.4 Cobalt, 0.47 Cobaltite |
| Iron | 2 Iron, 1.4 Nickel, 0.42 Tin |
| Garnierite | 2 Garnierite, 1.9 Nickel |
| Pentlandite | 2 Pentlandite, 1.4 Cobalt, 0.42 Sulfur, 0.05 Iron |
| Sphalerite | 2 Sphalerite, 1.4 Zinc, 0.42 Cadmium, 0.05 Yellow Garnet |
| Bauxite | 2 Bauxite, 1.4 Rutile, 0.05 Grossular |
| Pyrolusite | 2 Pyrolusite, 1.4 Manganese, 0.42 Tantalite |
| Certus Quartz | 4 Certus Quartz, 2.8 Barium, 0.84 Barite, 0.05 Quartzite |

Each ore takes only 200 mB, Certus Quartz 400. Sodium persulfate comes from Sodium Bisulfate in an electrolyzer.

## Hall 3: gems

| Raw ore | One ore gives |
| --- | --- |
| Diamond | 0.90 Diamond, 0.70 Diamond, 0.56 Chipped Diamond, 0.28 Flawed Diamond, 0.27 Graphite, 0.24 Flawless Diamond, 0.06 Exquisite Diamond |
| Emerald | 0.90 Emerald, 0.70 Emerald, 0.56 Chipped Emerald, 0.28 Flawed Emerald, 0.27 Beryllium, 0.24 Flawless Emerald, 0.06 Exquisite Emerald |
| Ruby | 0.90 Ruby, 0.70 Ruby, 0.56 Chipped Ruby, 0.28 Flawed Ruby, 0.27 Chrome, 0.24 Flawless Ruby, 0.06 Exquisite Ruby |
| Sapphire | 0.90 Sapphire, 0.70 Sapphire, 0.56 Chipped Sapphire, 0.28 Flawed Sapphire, 0.27 Alumina, 0.24 Flawless Sapphire, 0.06 Exquisite Sapphire |

Nearly all of it is chance, so this is the hall to put on [magic](howto-overclock.md) first: at x4 the chances are up to three times as good.

## Hall 4: the rest

| Raw ore | One ore gives |
| --- | --- |
| Cassiterite | 4 Cassiterite, 1.3 Tin |
| Scheelite | 4 Scheelite, 0.84 Molybdenum, 0.49 Manganese |
| Naquadah | 4 Naquadah Oxide Mixture, 1.4 Enriched-Naquadah Oxide Mixture |
| Uraninite | 2 Uraninite, 0.42 Thorium, 0.27 Uranium 238 |
| Molybdenite | 2 Molybdenite, 0.69 Molybdenum |
| Ilmenite | 2 Ilmenite, 0.42 Rutile, 0.27 Iron |
| Bastnasite | 2 Bastnasite, 0.42 Rare Earth, 0.27 Neodymium |

Each ore takes 2,000 mB of water, the first two 4,000.

## Ores of the platinum group

They need heat instead of the last spin. Give them a hall of their own on **Bath + heat** with mercury.

| Raw ore | One ore gives |
| --- | --- |
| Platinum | 6.8 Platinum Metallic Powder, 0.84 Iridium Metal Residue, 0.05 Nickel |
| Iridium | 4 Iridium Metal Residue, 2.9 Platinum Metallic Powder, 0.84 Rarest Metal Residue |
| Osmium | 6.8 Rarest Metal Residue, 0.94 Iridium Metal Residue |

Palladium ore only runs on **Wash + heat**, and gives 5.4 Palladium Metallic Powder.

These numbers are what our own hall gave in a test, without magic. Shares below one are chances: 0.42 means 42 in a hundred ores.

## Later

From EV on some ores are worth a second way: the [Moonfall Mill](moonfall_mill.md) and the [Foamglass Cell](foamglass_cell.md) wash them out in froth. See [Ore and byproducts](ore.md).
