package com.valier.tweaks.planet;

import static com.valier.tweaks.SelfTest.check;
import static com.valier.tweaks.SelfTest.log;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.IMerchant;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.moon.AlienTrades;

/**
 * 2.9.0, {@code valiertweaks selftest planettrades}: the peoples of Mars, Phobos and Deimos trade. Each world's pools
 * resolve; a right-click on a Verdani, kobold or goblin opens the trade menu with its people's name, selling only from
 * its world's pool; kobolds lean to prospecting and goblins to magic (and nobody on Mars is a Mystic); the moons' dear
 * gear costs compressed meteoric iron; the ruin and cache tables fill chests. Then the magic tier rule, entry by entry:
 * every Mystic trade and cache item must have a way to make it at the moons' stage (a GregTech recipe at EV or below,
 * or a crafting, Thaumcraft, Botania or Blood Magic recipe with no circuit above EV and no endgame material in it),
 * or be a plain drop (shards, combs, pearls, flowers), and never be a research shortcut or from Avaritia or Draconic.
 */
public final class PlanetTradeSelfTest {

    IMerchant opened;
    String openedTitle;

    public void run() {
        List<AlienTrades.Entry> pool = AlienTrades.pool();
        Map<Integer, int[]> per = new HashMap<>(); // by world bit (2.12.0: 28 worlds)
        for (int w = 0; w < 28; w++) per.put(1 << w, new int[4]);
        for (AlienTrades.Entry e : pool) for (int w = 0; w < 28; w++) if ((e.worlds & 1 << w) != 0) per.get(1 << w)[e.kind]++;
        log("planettrades: pool " + pool.size() + "; Mars " + java.util.Arrays.toString(per.get(AlienTrades.MARS)) + ", Phobos "
            + java.util.Arrays.toString(per.get(AlienTrades.PHOBOS)) + ", Deimos " + java.util.Arrays.toString(per.get(AlienTrades.DEIMOS))
            + " (outfitter, prospector, gardener, mystic); left out: " + AlienTrades.MISSING);
        check(per.get(AlienTrades.MARS)[0] >= 5 && per.get(AlienTrades.MARS)[1] >= 5 && per.get(AlienTrades.MARS)[2] >= 5 && per.get(AlienTrades.MARS)[3] == 0,
            "Mars' pools resolve: outfitter, prospector and gardener, no mystic");
        check(per.get(AlienTrades.PHOBOS)[1] >= 5 && per.get(AlienTrades.DEIMOS)[1] >= 5 && per.get(AlienTrades.PHOBOS)[3] >= 20 && per.get(AlienTrades.DEIMOS)[3] >= 20,
            "the moons' pools resolve, with prospectors and at least 20 mystic trades each");
        // 2.10.0: band I
        String[] b1 = { "Ceres", "Europa", "Ganymede", "Callisto", "Ross 128 b", "Asteroids" };
        int[] bits = { AlienTrades.CERES, AlienTrades.EUROPA, AlienTrades.GANYMEDE, AlienTrades.CALLISTO, AlienTrades.ROSS128B, AlienTrades.ASTEROIDS };
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            int[] k = per.get(bits[i]);
            sb.append(b1[i]).append(' ').append(java.util.Arrays.toString(k)).append("; ");
            check(k[0] >= 5 && k[1] >= 5 && k[2] >= 4 && (bits[i] == AlienTrades.CALLISTO ? k[3] >= 20 : k[3] == 0), b1[i]
                + "'s pools resolve: outfitter, prospector and gardener" + (bits[i] == AlienTrades.CALLISTO ? ", and at least 20 mystic" : ", no mystic"));
        }
        log("planettrades: band I pools " + sb);
        // 2.11.0: band II (Mystics: the Lanternfolk and Gloamfolk)
        StringBuilder sb2 = new StringBuilder();
        int[] bits2 = { AlienTrades.IO, AlienTrades.MERCURY, AlienTrades.VENUS, AlienTrades.ENCELADUS, AlienTrades.TITAN, AlienTrades.OBERON,
            AlienTrades.MIRANDA, AlienTrades.ROSS128BA, AlienTrades.PROTEUS, AlienTrades.TRITON };
        for (int i = 0; i < 10; i++) {
            int[] k = per.get(bits2[i]);
            boolean mystic = i == 3 || i == 4 || i == 5 || i == 6;
            sb2.append(Planet.BAND2[i].title).append(' ').append(java.util.Arrays.toString(k)).append("; ");
            check(k[0] >= 5 && k[1] >= (i == 7 ? 1 : 5) && k[2] >= 4 && (mystic ? k[3] >= 20 : k[3] == 0), Planet.BAND2[i].title
                + "'s pools resolve: outfitter, prospector and gardener" + (mystic ? ", and at least 20 mystic" : ", no mystic"));
        }
        log("planettrades: band II pools " + sb2);
        // 2.12.0: band III (Mystics: the Rimetrolls, Mosskin and Prismfolk)
        StringBuilder sb3 = new StringBuilder();
        int[] bits3 = { AlienTrades.MAKEMAKE, AlienTrades.PLUTO, AlienTrades.HAUMEA, AlienTrades.ACENTAURI, AlienTrades.BARNARDA_E, AlienTrades.BARNARDA_F,
            AlienTrades.VEGA_B, AlienTrades.TCETI_E };
        for (int i = 0; i < 8; i++) {
            int[] k = per.get(bits3[i]);
            boolean mystic = i != 3 && i != 7;
            sb3.append(Planet.BAND3[i].title).append(' ').append(java.util.Arrays.toString(k)).append("; ");
            check(k[0] >= 5 && k[1] >= 5 && k[2] >= 4 && (mystic ? k[3] >= 15 : k[3] == 0), Planet.BAND3[i].title
                + "'s pools resolve: outfitter, prospector and gardener" + (mystic ? ", and at least 15 mystic" : ", no mystic"));
        }
        log("planettrades: band III pools " + sb3);
        check(AlienTrades.MISSING.isEmpty(), "every trade line names something in this pack (" + AlienTrades.MISSING.size() + " left out)");
        people(29, EntityVerdani.class, "Verdani", AlienTrades.MARS);
        people(38, EntityKobold.class, "Kobold", AlienTrades.PHOBOS);
        people(40, EntityGoblin.class, "Goblin", AlienTrades.DEIMOS);
        people(42, EntitySaltdelver.class, "Saltdelver", AlienTrades.CERES);
        people(35, EntityMerrow.class, "Merrow", AlienTrades.EUROPA);
        people(43, EntityLodekin.class, "Lodekin", AlienTrades.GANYMEDE);
        people(45, EntityLodekin.class, "Lodekin Elder", AlienTrades.CALLISTO);
        people(64, EntityHearthkin.class, "Hearthkin", AlienTrades.ROSS128B);
        people(30, EntityKobold.class, "Kobold", AlienTrades.ASTEROIDS);
        people(36, EntitySlagborn.class, "Slagborn", AlienTrades.IO); // 2.11.0: band II
        people(37, EntityDuskling.class, "Duskling", AlienTrades.MERCURY);
        people(39, EntityEmberkin.class, "Emberkin", AlienTrades.VENUS);
        people(41, EntityLanternfolk.class, "Lanternfolk", AlienTrades.ENCELADUS);
        people(44, EntityLanternfolk.class, "Lanternfolk", AlienTrades.TITAN);
        people(46, EntityGloamfolk.class, "Gloamfolk", AlienTrades.OBERON);
        people(86, EntityGloamfolk.class, "Gloamfolk", AlienTrades.MIRANDA);
        people(63, EntityHearthkin.class, "Hearthkin", AlienTrades.ROSS128BA);
        people(47, EntityNixie.class, "Nixie", AlienTrades.PROTEUS);
        people(48, EntityNixie.class, "Nixie", AlienTrades.TRITON);
        people(25, EntityRimetroll.class, "Rimetroll", AlienTrades.MAKEMAKE); // 2.12.0: band III
        people(49, EntityRimetroll.class, "Rimetroll", AlienTrades.PLUTO);
        people(83, EntityRimetroll.class, "Rimetroll", AlienTrades.HAUMEA);
        people(31, EntityDrakeling.class, "Drakeling", AlienTrades.ACENTAURI);
        people(81, EntityMosskin.class, "Mosskin", AlienTrades.BARNARDA_E);
        people(82, EntityMosskin.class, "Mosskin", AlienTrades.BARNARDA_F);
        people(84, EntityPrismfolk.class, "Prismfolk", AlienTrades.VEGA_B);
        people(85, EntitySelkie.class, "Selkie", AlienTrades.TCETI_E);
        loot();
        tiers(pool);
        if (!AlienTrades.MISSING.isEmpty() || !PlanetLoot.MISSING.isEmpty()) dump();
        SelfTest.summary();
    }

    private void people(int dim, Class<? extends Entity> cls, String name, int worldBit) {
        if (DimensionManager.getWorld(dim) == null) DimensionManager.initDimension(dim);
        WorldServer w = DimensionManager.getWorld(dim);
        if (w == null) {
            check(false, name + "'s world DIM" + dim + " loads");
            return;
        }
        int x = 4000, z = 4000;
        w.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        int y = w.getHeightValue(x, z) + 1;
        FakePlayer p = new FakePlayer(w, new GameProfile(UUID.fromString("00000000-0000-4000-8000-0000000000d5"), "PlanetTradeTester")) {

            @Override
            public void displayGUIMerchant(IMerchant m, String title) {
                opened = m;
                openedTitle = title;
            }

            @Override
            public void addChatMessage(net.minecraft.util.IChatComponent message) {}
        };
        p.setPosition(x + 0.5, y, z + 1.5);
        Entity v;
        try {
            v = cls.getConstructor(net.minecraft.world.World.class).newInstance(w);
        } catch (Exception e) {
            check(false, name + " can be made: " + e);
            return;
        }
        v.setPosition(x + 0.5, y, z + 0.5);
        w.spawnEntityInWorld(v);
        opened = null;
        EntityInteractEvent ev = new EntityInteractEvent(p, v);
        new AlienTrades.Events().onInteract(ev);
        check(opened != null && ev.isCanceled() && openedTitle != null && openedTitle.startsWith(name), "a right-click on a " + name
            + " opens its trades (" + openedTitle + ")");
        int[] kinds = new int[4];
        boolean fromPool = true, compressed = false;
        for (int i = 0; i < 600; i++) { // 600, so a 3:2 leaning shows past chance
            Entity u;
            try {
                u = cls.getConstructor(net.minecraft.world.World.class).newInstance(w);
            } catch (Exception e) {
                return;
            }
            u.setPosition(x + 0.5, y, z + 0.5);
            int k = AlienTrades.kind(u);
            kinds[k]++;
            for (Object o : AlienTrades.offers(u)) {
                MerchantRecipe r = (MerchantRecipe) o;
                boolean in = false;
                for (AlienTrades.Entry e : AlienTrades.pool()) in |= e.kind == k && (e.worlds & worldBit) != 0 && ItemStack.areItemStacksEqual(e.sell, r.getItemToSell());
                fromPool &= in;
                compressed |= r.getItemToBuy().getItemDamage() == 1 && r.getItemToBuy().getUnlocalizedName().toLowerCase().contains("meteor");
            }
        }
        log("planettrades: 600 " + name + ": " + java.util.Arrays.toString(kinds) + " (outfitter, prospector, gardener, mystic)");
        check(fromPool, "each " + name + " sells only from its world's pool for its kind");
        if (worldBit == AlienTrades.MARS) check(kinds[3] == 0 && kinds[0] > 0 && kinds[1] > 0 && kinds[2] > 0, "Verdani are outfitters, prospectors and gardeners, never mystics");
        if (worldBit == AlienTrades.PHOBOS) check(kinds[1] > kinds[0] && kinds[1] > kinds[2] && kinds[1] > kinds[3] && kinds[3] > 0,
            "kobolds lean to prospecting (and some are mystics)");
        if (worldBit == AlienTrades.DEIMOS) {
            check(kinds[3] > kinds[0] && kinds[3] > kinds[1] && kinds[3] > kinds[2], "goblins lean to magic (mystics)");
        }
        if (worldBit == AlienTrades.PHOBOS || worldBit == AlienTrades.DEIMOS) check(compressed, name + "s ask compressed meteoric iron for their dearest trades");
        if (worldBit == AlienTrades.CERES || worldBit == AlienTrades.GANYMEDE || worldBit == AlienTrades.ASTEROIDS)
            check(kinds[1] > kinds[0] && kinds[1] > kinds[2] && kinds[3] == 0, name + "s lean to prospecting");
        if (worldBit == AlienTrades.EUROPA) check(kinds[2] > kinds[0] && kinds[2] > kinds[1] && kinds[3] == 0, "Merrow lean to gardening");
        if (worldBit == AlienTrades.ROSS128B) check(kinds[2] > kinds[1] && kinds[0] > kinds[1] && kinds[3] == 0, "Hearthkin lean to gardening and outfitting");
        if (worldBit == AlienTrades.CALLISTO) check(kinds[3] > kinds[0] && kinds[3] > kinds[1] && kinds[3] > kinds[2], "Callisto's elders lean to magic");
        v.setDead();
    }

    private void loot() {
        Planet[] for_ = { null, Planet.PHOBOS, Planet.DEIMOS, Planet.CERES, Planet.EUROPA, Planet.GANYMEDE, Planet.CALLISTO, Planet.ROSS128B, Planet.IO,
            Planet.MERCURY, Planet.VENUS, Planet.ENCELADUS, Planet.TITAN, Planet.OBERON, Planet.MIRANDA, Planet.ROSS128BA, Planet.PROTEUS, Planet.TRITON,
            Planet.MAKEMAKE, Planet.PLUTO, Planet.HAUMEA, Planet.ACENTAURI, Planet.BARNARDA_E, Planet.BARNARDA_F, Planet.VEGA_B, Planet.TCETI_E };
        String[] table = new String[for_.length];
        java.util.Arrays.fill(table, PlanetLoot.CACHE);
        table[0] = PlanetLoot.RUINS;
        log("planettrades: loot tables: " + PlanetLoot.entries().size() + " entries; left out: " + PlanetLoot.MISSING);
        check(PlanetLoot.MISSING.isEmpty(), "every loot line names something in this pack (" + PlanetLoot.MISSING.size() + " left out)");
        for (int i = 0; i < for_.length; i++) {
            TileEntityChest c = new TileEntityChest();
            PlanetLoot.fill(c, table[i], for_[i], new java.util.Random(91 + i));
            int stacks = 0;
            boolean listed = true;
            for (int s = 0; s < c.getSizeInventory(); s++) {
                ItemStack st = c.getStackInSlot(s);
                if (st == null) continue;
                stacks++;
                boolean in = false;
                for (PlanetLoot.Entry e : PlanetLoot.table(table[i], for_[i])) in |= e.stack.isItemEqual(st);
                listed &= in;
            }
            String t = for_[i] == null ? "Mars' ruins" : for_[i].title + "'s cache";
            check(stacks > 0 && listed, t + ": a chest fills from its table (" + stacks + " stacks)");
        }
    }

    // ---- the magic tier rule ----------------------------------------------------------------------------------------

    static final String[] NEVER_MODS = { "Avaritia", "avaritiaddons", "DraconicEvolution", "eternalsingularity" };
    static final String[] NEVER_ITEMS = { "Thaumcraft:ItemResearchNotes", "Thaumcraft:ItemThaumonomicon", "Thaumcraft:ItemResource:9",
        "Thaumcraft:ItemSanitySoap", "Thaumcraft:ItemBathSalts" };
    static final String[] ENDGAME = { "iridium", "osmium", "naquadah", "neutronium", "ichor", "infinity", "draconium", "awakened", "cosmic",
        "void", "eldritch", "osmiridium", "europium", "americium", "terrasteel", "gaia", "elementium", "bloodmagic.orb.master", "archmage",
        "transcendent", "demonic", "crimson" };
    static final String[] HIGH_CIRCUITS = { "circuitElite", "circuitMaster", "circuitUltimate", "circuitSuperconductor", "circuitInfinite",
        "circuitBio", "circuitOptical", "circuitExotic", "circuitCosmic" };
    /** Plain drops and gathered things: shards, pearls, combs, drops, pollen, propolis, reagents, flowers. */
    static final String[] DROPS = { "Thaumcraft:ItemShard", "Thaumcraft:ItemEldritchObject:3", "MagicBees:", "ForbiddenMagic:NetherShard",
        "witchery:ingredient", "AWWayofTime:incendium", "AWWayofTime:aquasalus", "AWWayofTime:terrae", "AWWayofTime:sanctus",
        "Botania:specialFlower", "AWWayofTime:weakBloodShard",
        // 2.10.0: gathered on band I's worlds (their biomes grow them)
        "valiertweaks:salt_crystal", "valiertweaks:glyph_ice", "valiertweaks:lumen_frond", "valiertweaks:aurora_glass", "valiertweaks:starwell_stone",
        "valiertweaks:dimroot_sapling",
        // 2.11.0: band II's
        "valiertweaks:glowpipe_glass", "valiertweaks:mirror_flower", "valiertweaks:cinderbloom", "valiertweaks:ringfrost_sapling", "valiertweaks:gas_bladder",
        "valiertweaks:crown_crystal", "valiertweaks:veil_ice", "valiertweaks:red_glass", "valiertweaks:gel_block", "valiertweaks:glassheart_crystal",
        // 2.12.0: band III's
        "valiertweaks:ruby_ice", "valiertweaks:heartglass", "valiertweaks:prism_crystal", "valiertweaks:sunwell_glass", "valiertweaks:spiral_plant",
        "valiertweaks:radiant_crystal", "valiertweaks:lightfall_glass", "valiertweaks:coral_stone" };
    static final int EV = 2048;

    private final Map<Item, List<Object[]>> makes = new HashMap<>();

    private void tiers(List<AlienTrades.Entry> pool) {
        List<String[]> items = new ArrayList<>();
        for (AlienTrades.Entry e : pool) if (e.kind == 3) items.add(new String[] { e.spec, "trade" });
        for (PlanetLoot.Entry e : PlanetLoot.entries()) if (e.table.startsWith(PlanetLoot.CACHE)) items.add(new String[] { e.spec, e.table });
        index();
        int pass = 0;
        List<String> fails = new ArrayList<>();
        for (String[] it : items) {
            ItemStack s = PlanetLoot.stack(it[0], 1);
            if (s == null) continue; // left out above
            String why = rule(it[0], s);
            log("planettrades: tier " + it[1] + " " + it[0] + " (" + s.getDisplayName() + "): " + why);
            if (why.startsWith("ok")) pass++;
            else fails.add(it[0] + " " + why);
        }
        check(fails.isEmpty() && pass > 0, "every Mystic trade and cache item keeps the magic tier rule (" + pass + " ok; " + fails + ")");
    }

    private String rule(String spec, ItemStack s) {
        String reg = String.valueOf(Item.itemRegistry.getNameForObject(s.getItem()));
        for (String m : NEVER_MODS) if (reg.startsWith(m + ":")) return "NEVER (" + m + ")";
        for (String n : NEVER_ITEMS) if (spec.startsWith(n) || (reg + ":" + s.getItemDamage()).equals(n) || reg.equals(n)) return "NEVER (research shortcut)";
        String self = endgame(s);
        if (self != null) return "ABOVE TIER (itself " + self + ")";
        List<Object[]> ways = makes.getOrDefault(s.getItem(), new ArrayList<>());
        String last = null;
        int matching = 0;
        for (Object[] w : ways) {
            ItemStack out = (ItemStack) w[0];
            if (out.getItemDamage() != s.getItemDamage() && out.getItemDamage() != OreDictionary.WILDCARD_VALUE) continue;
            matching++;
            String bad = inputsTooHigh(w[2]);
            int eut = (Integer) w[3];
            if (eut > EV) bad = "needs " + eut + " EU/t";
            if (bad == null) return "ok (" + w[1] + (eut > 0 ? ", " + eut + " EU/t" : "") + ")";
            last = w[1] + ": " + bad;
        }
        if (matching == 0) {
            for (String d : DROPS) if (spec.startsWith(d)) return "ok (a drop or gathered: no recipe makes it)";
            return "NO RECIPE (not a known drop)";
        }
        return "ABOVE TIER (" + matching + " recipes; last " + last + ")";
    }

    private static String endgame(ItemStack s) {
        String n = (s.getUnlocalizedName() + " " + safeName(s)).toLowerCase();
        for (String e : ENDGAME) if (n.contains(e)) return e;
        for (int id : OreDictionary.getOreIDs(s)) {
            String o = OreDictionary.getOreName(id);
            for (String c : HIGH_CIRCUITS) if (o.equals(c)) return o;
            for (String e : ENDGAME) if (o.toLowerCase().contains(e)) return o;
        }
        return null;
    }

    private static String safeName(ItemStack s) {
        try {
            return s.getDisplayName();
        } catch (Throwable t) {
            return "";
        }
    }

    /** An input list's first endgame item, high circuit or high material, or null. */
    private String inputsTooHigh(Object inputs) {
        List<ItemStack> flat = new ArrayList<>();
        List<String> ores = new ArrayList<>();
        flatten(inputs, flat, ores, 0);
        for (String o : ores) {
            for (String c : HIGH_CIRCUITS) if (o.equals(c)) return o;
            for (String e : ENDGAME) if (o.toLowerCase().contains(e)) return o;
        }
        for (ItemStack i : flat) {
            String e = endgame(i);
            if (e != null) return safeName(i) + " (" + e + ")";
        }
        return null;
    }

    @SuppressWarnings("rawtypes")
    private static void flatten(Object o, List<ItemStack> out, List<String> ores, int depth) {
        if (o == null || depth > 4) return;
        if (o instanceof ItemStack) out.add((ItemStack) o);
        else if (o instanceof String) ores.add((String) o);
        else if (o instanceof Item) out.add(new ItemStack((Item) o));
        else if (o instanceof net.minecraft.block.Block) out.add(new ItemStack((net.minecraft.block.Block) o));
        else if (o instanceof Object[]) for (Object x : (Object[]) o) flatten(x, out, ores, depth + 1);
        else if (o instanceof Collection) {
            Collection c = (Collection) o; // an ore list: its first item stands for it
            if (!c.isEmpty()) flatten(c.iterator().next(), out, ores, depth + 1);
        } else if (o.getClass().getSimpleName().contains("RecipeItemInput") || o.getClass().getSimpleName().contains("AspectList")) {
            try {
                Method m = o.getClass().getMethod("getRepresentativeStack");
                flatten(m.invoke(o), out, ores, depth + 1);
            } catch (Exception ignored) {}
        }
    }

    private void way(ItemStack out, String kind, Object inputs, int eut) {
        if (out == null || out.getItem() == null) return;
        makes.computeIfAbsent(out.getItem(), k -> new ArrayList<>()).add(new Object[] { out, kind, inputs, eut });
    }

    /** Every recipe that makes something, from crafting, Thaumcraft, Botania, Blood Magic and GregTech. */
    @SuppressWarnings("unchecked")
    private void index() {
        for (Object o : CraftingManager.getInstance().getRecipeList()) {
            IRecipe r = (IRecipe) o;
            Object in = field(r, "recipeItems", "input", "recipeItems");
            way(r.getRecipeOutput(), "crafting", in, 0);
        }
        try {
            for (Object o : thaumcraft.api.ThaumcraftApi.getCraftingRecipes()) {
                if (o instanceof thaumcraft.api.crafting.InfusionRecipe) {
                    thaumcraft.api.crafting.InfusionRecipe r = (thaumcraft.api.crafting.InfusionRecipe) o;
                    if (r.getRecipeOutput() instanceof ItemStack) way((ItemStack) r.getRecipeOutput(), "Thaumcraft infusion", new Object[] { r.getRecipeInput(), r.getComponents() }, 0);
                } else if (o instanceof thaumcraft.api.crafting.CrucibleRecipe) {
                    thaumcraft.api.crafting.CrucibleRecipe r = (thaumcraft.api.crafting.CrucibleRecipe) o;
                    way(r.getRecipeOutput(), "Thaumcraft crucible", r.catalyst, 0);
                } else if (o instanceof thaumcraft.api.crafting.IArcaneRecipe) {
                    thaumcraft.api.crafting.IArcaneRecipe r = (thaumcraft.api.crafting.IArcaneRecipe) o;
                    way(r.getRecipeOutput(), "Thaumcraft arcane", field(r, "input", "recipeItems"), 0);
                }
            }
        } catch (Throwable t) {
            log("planettrades: Thaumcraft recipes not read: " + t);
        }
        reflectList("vazkii.botania.api.BotaniaAPI", "runeAltarRecipes", "Botania rune altar", "getOutput", "getInputs");
        reflectList("vazkii.botania.api.BotaniaAPI", "manaInfusionRecipes", "Botania mana pool", "getOutput", "getInput");
        reflectList("vazkii.botania.api.BotaniaAPI", "petalRecipes", "Botania apothecary", "getOutput", "getInputs");
        reflectList("vazkii.botania.api.BotaniaAPI", "elvenTradeRecipes", "Botania elven trade", "getOutput", "getInputs");
        reflectList("WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipeRegistry", "altarRecipes", "Blood Magic altar", "getResult", "getRequiredItem");
        reflectList("WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipeRegistry", "recipes", "Blood Magic alchemy", "getResult", "getRecipe");
        try {
            for (gregtech.api.recipe.RecipeMap<?> map : gregtech.api.recipe.RecipeMap.ALL_RECIPE_MAPS.values()) {
                for (gregtech.api.util.GTRecipe r : map.getAllRecipes()) {
                    if (r.mOutputs == null) continue;
                    for (ItemStack out : r.mOutputs) way(out, "GregTech " + map.unlocalizedName, r.mInputs, r.mEUt);
                }
            }
        } catch (Throwable t) {
            log("planettrades: GregTech recipes not read: " + t);
        }
        log("planettrades: recipes indexed for " + makes.size() + " items");
    }

    private void reflectList(String cls, String fieldName, String kind, String out, String in) {
        try {
            Object list = Class.forName(cls).getField(fieldName).get(null);
            for (Object r : (Collection<?>) list) {
                Object o = r.getClass().getMethod(out).invoke(r), i = r.getClass().getMethod(in).invoke(r);
                if (o instanceof ItemStack) way((ItemStack) o, kind, i, 0);
            }
        } catch (Throwable t) {
            log("planettrades: " + kind + " recipes not read: " + t);
        }
    }

    private static Object field(Object o, String... names) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) for (String n : names) try {
            Field f = c.getDeclaredField(n);
            f.setAccessible(true);
            return f.get(o);
        } catch (Exception ignored) {}
        return null;
    }

    /** The registry names and first metas of the magic mods' items, to fix lines that name nothing (planet-magic-items.txt). */
    private void dump() {
        Set<String> mods = new HashSet<>(java.util.Arrays.asList("Thaumcraft", "Botania", "AWWayofTime", "witchery", "MagicBees", "ForbiddenMagic",
            "TaintedMagic", "GalacticraftCore", "GalacticraftMars", "BloodArsenal", "ThaumicHorizons", "WitchingGadgets"));
        StringBuilder sb = new StringBuilder();
        for (Object k : Item.itemRegistry.getKeys()) {
            String n = String.valueOf(k);
            if (!mods.contains(n.substring(0, Math.max(0, n.indexOf(':'))))) continue;
            Item it = (Item) Item.itemRegistry.getObject(n);
            sb.append(n);
            if (it.getHasSubtypes()) {
                String prev = null;
                for (int m = 0; m < 120; m++) {
                    String u;
                    try {
                        u = it.getUnlocalizedName(new ItemStack(it, 1, m));
                    } catch (Throwable t) {
                        break;
                    }
                    if (u != null && !u.equals(prev)) sb.append(" | ").append(m).append('=').append(u);
                    prev = u;
                }
            }
            sb.append('\n');
        }
        try {
            File f = new File("planet-magic-items.txt");
            Files.write(f.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            log("planettrades: item names written to " + f.getAbsolutePath());
        } catch (Exception e) {
            log("planettrades: item names not written: " + e);
        }
    }
}
