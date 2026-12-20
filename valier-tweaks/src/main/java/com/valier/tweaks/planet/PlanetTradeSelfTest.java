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
import net.minecraft.init.Items;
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
        Map<Integer, int[]> per = new HashMap<>(); // by world bit (2.13.0: 32 worlds)
        for (int w = 0; w < 32; w++) per.put(1 << w, new int[4]);
        for (AlienTrades.Entry e : pool) for (int w = 0; w < 32; w++) if ((e.worlds & 1 << w) != 0) per.get(1 << w)[e.kind]++;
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
        // 2.13.0: Amun-Ra (Mystics: the Thalwen and the Coralkin; Anubis keeps Amun-Ra's villagers)
        StringBuilder sb4 = new StringBuilder();
        int[] bits4 = { AlienTrades.NEPER, AlienTrades.MAAHES, AlienTrades.HORUS, AlienTrades.SETH };
        Planet[] w4 = { Planet.NEPER, Planet.MAAHES, Planet.HORUS, Planet.SETH };
        for (int i = 0; i < 4; i++) {
            int[] k = per.get(bits4[i]);
            boolean mystic = i == 0 || i == 3;
            sb4.append(w4[i].title).append(' ').append(java.util.Arrays.toString(k)).append("; ");
            check(k[0] >= 5 && k[1] >= 5 && k[2] >= 4 && (mystic ? k[3] >= 15 : k[3] == 0), w4[i].title
                + "'s pools resolve: outfitter, prospector and gardener" + (mystic ? ", and at least 15 mystic" : ", no mystic"));
        }
        log("planettrades: Amun-Ra pools " + sb4);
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
        people(90, EntityThalwen.class, "Thalwen", AlienTrades.NEPER); // 2.13.0: Amun-Ra
        people(91, EntityMireling.class, "Mireling", AlienTrades.MAAHES);
        people(93, EntityGlasswright.class, "Glasswright", AlienTrades.HORUS);
        people(94, EntityCoralkin.class, "Coralkin", AlienTrades.SETH);
        prices(pool);
        bags(pool);
        bagRecipes();
        loot();
        tiers(pool);
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftAmunRa")) anubis(); // 2.13.0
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
        int elites = 0, eliteTop = 0, normalTop = 0, bagsSeen = 0;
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
            boolean elite = AlienTrades.elite(u), top = false;
            if (elite) elites++;
            for (Object o : AlienTrades.offers(u)) {
                MerchantRecipe r = (MerchantRecipe) o;
                boolean in = false;
                for (AlienTrades.Entry e : AlienTrades.pool()) if (e.kind == k && (e.worlds & worldBit) != 0 && ItemStack.areItemStacksEqual(e.sell, r.getItemToSell())) {
                    in = true;
                    top |= e.elite;
                    if (e.bag) bagsSeen++;
                }
                fromPool &= in;
                compressed |= r.getItemToBuy().getItemDamage() == 1 && r.getItemToBuy().getUnlocalizedName().toLowerCase().contains("meteor");
            }
            if (top && elite) eliteTop++;
            if (top && !elite) normalTop++;
        }
        if (worldBit == AlienTrades.MARS) reprice(w, cls, x, y, z);
        log("planettrades: 600 " + name + ": " + java.util.Arrays.toString(kinds) + " (outfitter, prospector, gardener, mystic), elites " + elites
            + " (" + eliteTop + " with a top-end trade), bags offered " + bagsSeen);
        check(elites >= 30 && elites <= 160 && eliteTop * 10 >= elites * 9 && normalTop == 0 && bagsSeen > 0, name + "s: about 1 in 7 is an elite, "
            + "elites sell the top end and the others never do; loot bags are on offer (" + elites + " elites, " + eliteTop + " with top-end trades, "
            + normalTop + " others with them, " + bagsSeen + " bags)");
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
            Planet.MAKEMAKE, Planet.PLUTO, Planet.HAUMEA, Planet.ACENTAURI, Planet.BARNARDA_E, Planet.BARNARDA_F, Planet.VEGA_B, Planet.TCETI_E,
            Planet.NEPER, Planet.MAAHES, Planet.ANUBIS, Planet.HORUS, Planet.SETH };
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
        "valiertweaks:radiant_crystal", "valiertweaks:lightfall_glass", "valiertweaks:coral_stone",
        // 2.13.0: Amun-Ra's
        "valiertweaks:starseed", "valiertweaks:glowpod", "valiertweaks:cold_light", "valiertweaks:ember_glass", "valiertweaks:lantern_jelly" };
    static final int EV = 2048;

    private final Map<Item, List<Object[]>> makes = new HashMap<>();

    /** 2.13.0: a villager's offers saved before 2.13.0 (at full price) are made again at half price, keeping their uses. */
    private void reprice(WorldServer w, Class<? extends Entity> cls, int x, int y, int z) {
        Entity u;
        try {
            u = cls.getConstructor(net.minecraft.world.World.class).newInstance(w);
        } catch (Exception e) {
            return;
        }
        u.setPosition(x + 0.5, y, z + 0.5);
        net.minecraft.village.MerchantRecipeList fresh = AlienTrades.offers(u);
        int checked = 0, ok = 0;
        // as a 2.12.0 save: the same offers at twice the price (the old full price), used twice, and no price version
        net.minecraft.village.MerchantRecipeList old = new net.minecraft.village.MerchantRecipeList();
        int[] want = new int[fresh.size()];
        for (int i = 0; i < fresh.size(); i++) {
            MerchantRecipe r = (MerchantRecipe) fresh.get(i);
            want[i] = paid(r);
            net.minecraft.nbt.NBTTagCompound t = r.writeToTags();
            ItemStack buy = ItemStack.loadItemStackFromNBT(t.getCompoundTag("buy"));
            int full = Math.min(128, want[i] * 2);
            buy.stackSize = Math.min(64, full);
            t.setTag("buy", buy.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
            if (full > 64) {
                ItemStack b2 = buy.copy();
                b2.stackSize = full - 64;
                t.setTag("buyB", b2.writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
            } else t.removeTag("buyB");
            t.setInteger("uses", 2);
            old.add(new MerchantRecipe(t));
        }
        u.getEntityData()
            .setTag(AlienTrades.OFFERS, old.getRecipiesAsTags());
        u.getEntityData()
            .removeTag(AlienTrades.PRICES);
        net.minecraft.village.MerchantRecipeList again = AlienTrades.offers(u);
        for (int i = 0; i < Math.min(again.size(), want.length); i++) {
            MerchantRecipe r = (MerchantRecipe) again.get(i);
            checked++;
            int uses = r.writeToTags()
                .getInteger("uses");
            if (paid(r) == want[i] && uses == 2) ok++;
            else log("planettrades: repriced " + r.getItemToSell() + " pays " + paid(r) + ", want " + want[i] + ", uses " + uses);
        }
        check(checked > 0 && ok == checked && old.size() > 0, "a villager's offers saved before 2.13.0 are made again at half price, keeping their "
            + "uses (" + ok + " of " + checked + ")");
    }

    private static int paid(MerchantRecipe r) {
        return r.getItemToBuy().stackSize + (r.getSecondItemToBuy() == null ? 0 : r.getSecondItemToBuy().stackSize);
    }

    /** 2.13.0: every trade costs tradePricePercent (50) of its line's price, rounded up, at least 1. */
    private void prices(List<AlienTrades.Entry> pool) {
        int n = 0, bad = 0;
        String eg = "";
        for (AlienTrades.Entry e : pool) {
            if (e.bag) continue;
            n++;
            int want = Math.min(128, Math.max(1, (e.base * com.valier.tweaks.TweaksConfig.tradePricePercent + 99) / 100));
            if (e.price != want) bad++;
            if (eg.isEmpty() && e.base >= 3) eg = e.spec + " " + e.base + " -> " + e.price;
        }
        check(com.valier.tweaks.TweaksConfig.tradePricePercent == 50 && n > 0 && bad == 0, "every planet and moon trade costs half its line's price, "
            + "rounded up (" + n + " trades, " + bad + " off; e.g. " + eg + ")");
    }

    /** 2.13.0: each world's kinds sell the tier bags of its GregTech range: the low end's to everyone, the top end's to elites. */
    private void bags(List<AlienTrades.Entry> pool) {
        if (!cpw.mods.fml.common.Loader.isModLoaded("enhancedlootbags")) {
            check(false, "Enhanced Loot Bags is loaded (for the loot bag trades)");
            return;
        }
        int worlds = 0;
        List<String> bad = new ArrayList<>();
        for (int w : AlienTrades.WORLD_OF) {
            int[] r = AlienTrades.range(w);
            for (int k = 0; k < 4; k++) {
                boolean sold = false, low = false, high = false, other = false;
                for (AlienTrades.Entry e : pool) {
                    if (e.kind != k || (e.worlds & w) == 0) continue;
                    if (!e.bag) sold = true;
                    else if (e.sell.getItemDamage() == AlienTrades.bagMeta(r[0]) && !e.elite) low = true;
                    else if (e.sell.getItemDamage() == AlienTrades.bagMeta(r[1]) && e.elite) high = true;
                    else other = true;
                }
                if (sold && (!low || !high || other)) bad.add(Integer.toBinaryString(w).length() - 1 + "/" + AlienTrades.KINDS[k]);
            }
            worlds++;
        }
        int[] mars = AlienTrades.range(AlienTrades.MARS), moon = AlienTrades.range(AlienTrades.MOON), neper = AlienTrades.range(AlienTrades.NEPER);
        log("planettrades: loot bag ranges: Moon " + AlienTrades.TIER_NAMES[moon[0]] + "-" + AlienTrades.TIER_NAMES[moon[1]] + ", Mars "
            + AlienTrades.TIER_NAMES[mars[0]] + "-" + AlienTrades.TIER_NAMES[mars[1]] + ", Neper " + AlienTrades.TIER_NAMES[neper[0]] + "-"
            + AlienTrades.TIER_NAMES[neper[1]]);
        check(bad.isEmpty() && worlds == 32, "on all " + worlds + " worlds every kind sells its range's loot bags: the low end's to all, the top end's "
            + "to elites, nothing else (" + bad + ")");
        check(mars[0] == 4 && mars[1] == 5 && moon[0] == 3 && moon[1] == 4 && neper[1] == 9, "Mars' bags are EV-IV, the Moon's HV-EV, Amun-Ra's up to UHV");
    }

    /** 2.13.0: every loot bag upgrades with only itself and a Fortune III book, to the same enchanted bag as before. */
    private void bagRecipes() {
        if (!com.valier.tweaks.TweaksConfig.lootBagFortuneOnly || com.valier.tweaks.LootBagRecipes.bag() == null) return;
        java.util.Set<Integer> ids = com.valier.tweaks.LootBagRecipes.REMOVED;
        check(ids.size() >= 15 && ids.containsAll(java.util.Arrays.asList(4, 5, 6, 7, 8)), "the core mod's enchanted loot bag recipes are found and "
            + "taken out (" + ids.size() + " bags: " + ids + ")");
        int recipes = 0, two = 0;
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList()) {
            net.minecraft.item.crafting.IRecipe r = (net.minecraft.item.crafting.IRecipe) o;
            if (!com.valier.tweaks.LootBagRecipes.enchantedBag(r.getRecipeOutput())) continue;
            recipes++;
            if (r.getRecipeSize() == 2) two++;
        }
        check(recipes == ids.size() && two == recipes, "each bag has one upgrade recipe left, of two items (" + recipes + " recipes, " + two
            + " of two items)");
        net.minecraft.world.World w = DimensionManager.getWorld(0);
        List<String> bad = new ArrayList<>();
        int crafted = 0, assembled = 0;
        for (ItemStack want : com.valier.tweaks.LootBagRecipes.MADE) {
            ItemStack bag = new ItemStack(want.getItem(), 1, want.getItemDamage());
            ItemStack got = craft(w, bag, com.valier.tweaks.LootBagRecipes.fortuneBook());
            ItemStack plain = craft(w, bag, Items.enchanted_book.getEnchantedItemStack(new net.minecraft.enchantment.EnchantmentData(
                net.minecraft.enchantment.Enchantment.efficiency, 3)));
            if (got != null && ItemStack.areItemStacksEqual(got, want) && plain == null) crafted++;
            else bad.add(want.getItemDamage() + (got == null ? " no match" : plain != null ? " any book works" : " differs: " + got.getTagCompound()));
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes())
                if (r.mOutputs.length == 1 && ItemStack.areItemStacksEqual(r.mOutputs[0], want) && r.mInputs.length == 2 && r.mEUt <= 30) {
                    assembled++;
                    break;
                }
        }
        check(bad.isEmpty() && crafted == ids.size(), "bag + Fortune III crafts each bag's enchanted bag, the same as before; other books don't ("
            + crafted + " ok; " + bad + ")");
        check(assembled == ids.size(), "each enchanted bag also has an LV assembler recipe of the bag and the book (" + assembled + ")");
    }

    private static ItemStack craft(net.minecraft.world.World w, ItemStack a, ItemStack b) {
        net.minecraft.inventory.InventoryCrafting inv = new net.minecraft.inventory.InventoryCrafting(new net.minecraft.inventory.Container() {

            @Override
            public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
                return true;
            }
        }, 3, 3);
        inv.setInventorySlotContents(0, a.copy());
        inv.setInventorySlotContents(4, b.copy());
        return net.minecraft.item.crafting.CraftingManager.getInstance()
            .findMatchingRecipe(inv, w);
    }

    private void tiers(List<AlienTrades.Entry> pool) {
        List<String[]> items = new ArrayList<>();
        for (AlienTrades.Entry e : pool) if (e.kind == 3 && !e.bag) items.add(new String[] { e.spec, "trade" });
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

    /**
     * 2.13.0: Anubis keeps Amun-Ra's villagers. Their robot villagers' trades (every profession) are checked against the tier rule and any that
     * break it are logged for the user, not changed; Amun-Ra's own villagers don't trade.
     */
    private void anubis() {
        List<String> flagged = new ArrayList<>();
        int n = 0;
        for (int i = 0; i < 64; i++) {
            de.katzenpapst.amunra.mob.RobotVillagerProfession pr;
            try {
                pr = de.katzenpapst.amunra.mob.RobotVillagerProfession.getProfession(i);
            } catch (RuntimeException e) {
                break;
            }
            if (pr == null) break;
            for (Object o : pr.getRecipeList()) {
                ItemStack out = ((net.minecraft.village.MerchantRecipe) o).getItemToSell();
                if (out == null) continue;
                n++;
                String spec = Item.itemRegistry.getNameForObject(out.getItem()) + ":" + out.getItemDamage();
                String why = rule(spec, out);
                log("planettrades: anubis " + pr.getName() + " sells " + out.stackSize + " " + spec + " (" + safeName(out) + "): " + why);
                if (!why.startsWith("ok") && !why.startsWith("NO RECIPE")) flagged.add(pr.getName() + ": " + safeName(out) + " " + why);
            }
        }
        log("planettrades: anubis robot villager trades " + n + "; FLAGGED for the user: " + flagged);
        check(n > 0, "Anubis: Amun-Ra's robot villagers' trades were read (" + n + "; " + flagged.size() + " flagged)");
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
