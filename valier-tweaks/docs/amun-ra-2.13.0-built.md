# Valier Tweaks 2.13.0: as built

Amun-Ra's worlds (Neper, Maahes, Anubis, Horus, Seth), from `custom-mods/valier-tweaks/docs/planets/amun-ra-system-biomes-design.md`,
plus the loot changes asked for on 20 Dec. Green on the test server on 20 Dec 2026:
- planettrades: 177 checks, trades: 9;
- planets: 1888 checks, all bands old and new;
- bosses: 797 checks;
- the full suite: 999 of 1000 checks. `pdimterrain`'s biome-mix check fails as it did in earlier full runs.

## Loot and vendors (every planet and moon)

- **Loot chests:** every chest our generation fills is registered with Valier Loot (`LootData.addPending`), so each player gets their own copy (`planet/LootChests.java`). That covers ruins, caches, vault rooms and the treasure a key opens. Other mods' own chests are not covered: GC and GS dungeon treasure chests, and Amun-Ra's.
- **Prices:** each trade costs `tradePricePercent` (default 50) of its line's price, rounded up, at least 1. The Moon is included. Villagers that already exist have their saved offers made again at the new price once, keeping their uses.
- **Loot bags:** every kind on every world sells Enhanced Loot Bags' tier bags for its world's GregTech range, which comes from the rocket tier:

  | Rocket tier | Range |
  |---|---|
  | 1 | HV-EV |
  | 2 | EV-IV |
  | 3-4 | IV-LuV |
  | 5-6 | LuV-ZPM |
  | 7 | ZPM-UV |
  | 8-9 | UV-UHV |

  The low end's bag is sold by everyone, the top end's by elites only. Prices come from `lootBagPrices` (by band).
- **Elite villagers:** `eliteVillagerChance` (15%) of villagers are elites. They sell the top end too: the dear-currency trades (compressed meteoric iron, meteoric steel blocks), lines ending in `|elite`, and the top bag. Their menu title reads "<People> Elite <Kind>".
- **Loot bag upgrade:** the GTNH core mod's bag + Fortune III + part recipes are taken out (`LootBagRecipes.java`, `lootBagFortuneOnly`). The bag plus a Fortune III book makes the same enchanted bag, on a crafting table (the core mod's book matcher) or in an LV assembler (5 s, exact book NBT).

## Deviations from the design

- **Currency:** mysterious crystal is a metal in GTNH (its ingot needs a 7200 K blast furnace), not a gem. Amun-Ra's peoples therefore pay in meteoric steel, like the rest of band III, and loot gives its dust.
- **Seth's crust:**
  - Packed ice from y 60 to 120 over a sea, as Amun-Ra makes it. The sea floor was lowered by 26 to match.
  - Snow blocks on top, with glints of ice. Snow layers can't stand on ice: one breaking broke the next across the sheet, a stack overflow that stopped GregTech's ore generation. The planets test now checks that no world has snow layers on ice.
- **Kept from Amun-Ra:**
  - Anubis keeps Amun-Ra's villages, villagers and trades; their tier flags are logged, not changed.
  - Seth keeps no mobs.
  - Amun-Ra's own villages and pyramids stay where Amun-Ra puts them.
- **Smaller builds than designed:**
  - Coralkin villages stand on the ice.
  - Dungeons use the standard vault kit, with no riddle rooms.
  - No Starseed sapling: the Heartseed makes the lamp and starseeds.
  - The Orchard Stag has no heal at half health.
  - Lairs use the standard lair builds.
