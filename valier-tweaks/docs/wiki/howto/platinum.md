---
title: What does a whole platinum line look like?
order: 17
text: Platinum, palladium, rhodium, ruthenium, iridium and osmium, with a floor plan and every setting.
find: platline platinum palladium rhodium ruthenium iridium osmium layout sample line PGM aqua regia
---
Seventeen halls and five single blocks turn **Platinum Metallic Powder** into all six metals of the platinum group. You can build it in four stages. Each one adds metals to those before it.

{{chain platinum}}

## What it gives

| From 100 Platinum Metallic Powder | |
| --- | --- |
| Platinum | 71 |
| Ruthenium | 53 |
| Palladium | 46 |
| Iridium | 22 |
| Rhodium | 15 |
| Osmium | 2 |

It is more than you put in, because sifting and dissolving multiply. Best source of powder: raw nickel ore in a mercury bath, 3.6 powder an ore. See [the ore line](howto-ore-line.md).

## The floor plan

{{plan platinum}}

Barrels stand along the aisles. Give each thing below a barrel with a **channel** named after it, and write the names on the halls' **Tags** pages. There are no pipes but one.

## Stage 1: platinum

| Hall | Core | Circuit | Takes | Gives |
| --- | --- | --- | --- | --- |
| **1** [Astral Separatorium](astral_separatorium.md) on Mix | HV | 1 | 3 Hydrochloric Acid, 1 Nitric Acid | 4 Aqua Regia |
| **2** [Arcane Neutralization Basin](arcane_neutralization_basin.md) | HV | 9 | Platinum Metallic Powder, Aqua Regia | Platinum Concentrate, Platinum Residue |
| **3** Neutralization Basin | HV | 3 | Platinum Concentrate, Ammonium Chloride | Platinum Salt, Reprecipitated Platinum, Palladium Enriched Ammonia, Nitrogen Dioxide, Hydrochloric Acid |
| **4** [Arcane Vacuum Sifter](arcane_vacuum_sifter.md) | HV | | Platinum Salt | Refined Platinum Salt |
| **5** [Infernal Furnace](infernal_furnace.md) | HV | 1 | Refined Platinum Salt | Platinum Metallic Powder, back to hall 2 |
| **6** Neutralization Basin | HV | 24 | Nitrogen Dioxide, Oxygen, Water | Nitric Acid, back to hall 1 |
| **7** Neutralization Basin | HV | 1 | Hydrochloric Acid, Ammonia | Ammonium Chloride |
| **8** Neutralization Basin | HV | none | Reprecipitated Platinum, Calcium | **Platinum**, Calcium Chloride |
| **a** [Arcane Electrolyzer](arcane_electrolyzer.md) | MV | none | Calcium Chloride | Calcium, back to hall 8, and Chlorine |

- **The aqua regia is only lent.** Fill in 27 buckets of hydrochloric acid and 9 of nitric acid once for every 18 powder that go round. Hall 3 gives all of it back. After that the stage only drinks hydrochloric acid and ammonia for hall 7, and oxygen and water for hall 6.
- **The calcium goes round too.** A stack is enough for good.
- **Stage 1 alone** also makes Palladium Enriched Ammonia and Platinum Residue. Keep them in big barrels for later: hall 3 stops when the ammonia has no room.
- The Basins run on **React**. The furnaces need 16 heating coils in the menu, and Cupronickel does for all three.

## Stage 2: palladium

| Hall | Core | Circuit | Takes | Gives |
| --- | --- | --- | --- | --- |
| **9** Neutralization Basin | HV | 1 | Palladium Metallic Powder, Ammonia | Palladium Enriched Ammonia |
| **10** Neutralization Basin | HV | 9 | Palladium Metallic Powder, Palladium Enriched Ammonia | Palladium Salt, Reprecipitated Palladium |
| **11** Arcane Vacuum Sifter | HV | | Palladium Salt | Palladium Metallic Powder, back to 9 and 10 |
| **8** again | | | Reprecipitated Palladium, Formic Acid | **Palladium**, Ammonia, Ethylene |

> **Keep powder back for hall 10.** Hall 9 is fast and would dissolve all the palladium powder, and then hall 10 has none and both stand still. So don't name the powder in hall 9's tags. Put the powder barrel beside it with a pipe between them, and on the barrel's **Provide** face put the powder on the Allow list with **64** as amount. Only what is over that goes to hall 9.

**The first time** this loop needs powder to begin with, about 400. Palladium ore gives 5.4 each on the ore line. Or set hall 9 to circuit **2** for a while: that makes Palladium Salt straight out of the ammonia, and hall 11 turns it into powder.

{{flow Palladium powder barrel | @Provide, keep 64 | pipe | @Request | Arcane Neutralization Basin}}

## Stage 3: rhodium

| Hall | Core | Circuit | Takes | Gives |
| --- | --- | --- | --- | --- |
| **b** [Arcane Extractor](arcane_extractor.md) on Fluid extraction | none | none | Potassium Disulfate | Molten Potassium Disulfate |
| **12** Infernal Furnace | HV | 11 | Platinum Residue, Molten Potassium Disulfate | Leach Residue, Rhodium Sulfate |
| **3** again | | | Rhodium Sulfate, Water | Rhodium Sulfate Solution, Leach Residue, Molten Potassium |
| **13** Neutralization Basin | HV | none | Rhodium Sulfate Solution, Zinc | Crude Rhodium Metal, Zinc Sulfate |
| **14** Infernal Furnace | HV | none | Crude Rhodium Metal, Salt, Chlorine | Rhodium Salt |
| **c** [Arcane Mixer](arcane_blender.md) on Fluids by pipe | none | none | Rhodium Salt, Water | Rhodium Salt Solution |
| **9** again | | | Rhodium Salt Solution, Sodium Nitrate | Rhodium Nitrate, Salt |
| **11** again | | | Rhodium Nitrate | Rhodium Filter Cake |
| **c** again | | | Rhodium Filter Cake, Water | Rhodium Filter Cake Solution |
| **13** again | | | Rhodium Filter Cake Solution | Reprecipitated Rhodium |
| **13** again | | | Reprecipitated Rhodium, Hydrochloric Acid | **Rhodium**, Chlorine, Ammonia |

## Stage 4: ruthenium, osmium, iridium

| Hall | Core | Circuit | Takes | Gives |
| --- | --- | --- | --- | --- |
| **14** again | | | Leach Residue, Saltpeter, Salt Water | Sodium Ruthenate, Rarest Metal Residue, Steam |
| **15** Neutralization Basin | HV | none | Sodium Ruthenate, Chlorine | Ruthenium Tetroxide Solution |
| **d** [Arcane Fluid Heater](arcane_fluid_heater.md) | HV | none | Ruthenium Tetroxide Solution | twice as much Hot Ruthenium Tetroxide Solution |
| **16** [Prismatic Fractionator](prismatic_fractionator.md) on Tower | IV | none | Hot Ruthenium Tetroxide Solution | Ruthenium Tetroxide, Salt, Water |
| **e** [Arcane Fluid Cooler](arcane_fluid_cooler.md) | MV | 1 | Ruthenium Tetroxide | Ruthenium Tetroxide Dust |
| **15** again | | | Ruthenium Tetroxide Dust, Hydrochloric Acid | **Ruthenium**, Chlorine, Water |
| **12** again | | | Rarest Metal Residue, Hydrochloric Acid | Iridium Metal Residue, Acidic Osmium Solution |
| **16** again | | | Acidic Osmium Solution | Osmium Solution, Water |
| **15** again | | | Osmium Solution, Hydrochloric Acid | **Osmium**, Chlorine, Water |
| **5** again | | | Iridium Metal Residue | Iridium Dioxide, Sludge |
| **17** Neutralization Basin | EV | none | Iridium Dioxide, Hydrochloric Acid | Acidic Iridium Solution |
| **17** again | | | Acidic Iridium Solution, Ammonium Chloride | Iridium Chloride, Ammonia |
| **17** again | | | Iridium Chloride, Calcium | **Iridium**, Calcium Chloride, Sludge |

Only the osmium needs the IV core. With an HV core hall 16 does the ruthenium already.

## What to bring

For every 100 powder, once the whole line stands and its acids go round:

| | | | |
| --- | --- | --- | --- |
| Hydrochloric Acid | 576 buckets | Potassium Disulfate | 179 |
| Ammonia | 307 buckets | Sodium Nitrate | 77 |
| Oxygen | 161 buckets | Saltpeter | 74 |
| Formic Acid | 92 buckets | Zinc | 26 |
| Water | 47 buckets | Salt Water | 7 buckets |

Stage 1 alone wants only 129 buckets each of hydrochloric acid and ammonia, and 161 each of oxygen and water.

476 buckets of chlorine are left over. Make them into hydrochloric acid again with hydrogen, and you hardly need any from outside.

## So that it never stops

- Set **Void overflow** on what you don't use: Ethylene, Steam, Zinc Sulfate, the sludges, Molten Potassium, and Chlorine if you don't make acid of it. A hall whose product has no room stops, and all its other steps with it.
- Bring fresh acid and ammonia with a **Request** face set to an amount. The line gives acid and ammonia back and needs room for it.
- The slowest part is block **b**: without a core it melts about 10 Potassium Disulfate a minute, enough for 5 powder. For more use a [Magical Fluid Shaper](magical_fluid_shaper.md) on Melt.
- Stage 1 goes at the pace of hall 3. In our test one pass, worth 2.8 fresh powder, took 14 seconds. It does several passes at once when its barrel holds more than 36 buckets of Platinum Concentrate, so use big barrels there.

Every hall and block of this plan ran in our test world with these cores and circuits, each with all its ingredients in it at once. The amounts per 100 powder are worked out from the recipes.
