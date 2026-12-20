package com.valier.tweaks.moon;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.8.0: Galacticraft's alien villagers trade. Right-clicking one opens the vanilla trade menu (vanilla packets, so the
 * client needs nothing of ours for it). Each villager is one of three kinds, picked the first time someone trades:
 * Outfitter (space gear), Prospector (Moon resources) or Gardener (living-Moon flora); it sells from that kind's pool in
 * {@code moonTrades} (valiertweaks.cfg) for raw meteoric iron or meteoric iron ingots. Its offers are kept in its own
 * saved data. Offers lock after their uses, as vanilla's do; trading its last offer unlocks the rest and adds a new one
 * (two seconds later, worked out when it is next opened, so nothing ticks).
 * <p>
 * Galacticraft's villager has no trading of its own (an unused list, no IMerchant), so a small IMerchant stands in for
 * it here rather than a mixin on Galacticraft's class.
 */
public final class AlienTrades {

    public static final String KIND = "ValierTradeKind", OFFERS = "ValierOffers", REFRESH = "ValierRefreshAt";
    /** 2.13.0: the price version a villager's saved offers were made at (missing: before 2.13.0, full price). */
    public static final String PRICES = "ValierPrices";
    static final int PRICE_VERSION = 2130;
    public static final String[] KINDS = { "outfitter", "prospector", "gardener", "mystic" }; // mystic: 2.9.0, Phobos and Deimos
    public static final String[] TITLES = { "Outfitter", "Prospector", "Gardener", "Mystic" };
    /** 2.9.0: which worlds an entry is sold on (a bit each), and the people who sell there. */
    public static final int MOON = 1, MARS = 2, PHOBOS = 4, DEIMOS = 8;
    /** 2.10.0: band I's worlds. */
    public static final int CERES = 16, EUROPA = 32, GANYMEDE = 64, CALLISTO = 128, ROSS128B = 256, ASTEROIDS = 512,
        BAND1 = CERES | EUROPA | GANYMEDE | CALLISTO | ROSS128B | ASTEROIDS;
    /** 2.11.0: band II's worlds. */
    public static final int IO = 1 << 10, MERCURY = 1 << 11, VENUS = 1 << 12, ENCELADUS = 1 << 13, TITAN = 1 << 14, OBERON = 1 << 15,
        MIRANDA = 1 << 16, ROSS128BA = 1 << 17, PROTEUS = 1 << 18, TRITON = 1 << 19,
        BAND2 = IO | MERCURY | VENUS | ENCELADUS | TITAN | OBERON | MIRANDA | ROSS128BA | PROTEUS | TRITON;
    /** 2.12.0: band III's worlds. */
    public static final int MAKEMAKE = 1 << 20, PLUTO = 1 << 21, HAUMEA = 1 << 22, ACENTAURI = 1 << 23, BARNARDA_E = 1 << 24, BARNARDA_F = 1 << 25,
        VEGA_B = 1 << 26, TCETI_E = 1 << 27, BAND3 = MAKEMAKE | PLUTO | HAUMEA | ACENTAURI | BARNARDA_E | BARNARDA_F | VEGA_B | TCETI_E;
    /** 2.13.0: Amun-Ra's worlds with our peoples (Anubis keeps Amun-Ra's villagers). SETH is the sign bit: only ever tested with &. */
    public static final int NEPER = 1 << 28, MAAHES = 1 << 29, HORUS = 1 << 30, SETH = 1 << 31, AMUNRA = NEPER | MAAHES | HORUS | SETH;
    static final String[] PEOPLES = { "Alien", "Verdani", "Kobold", "Goblin", "Saltdelver", "Merrow", "Lodekin", "Lodekin Elder", "Hearthkin",
        "Kobold", "Slagborn", "Duskling", "Emberkin", "Lanternfolk", "Lanternfolk", "Gloamfolk", "Gloamfolk", "Hearthkin", "Nixie", "Nixie",
        "Rimetroll", "Rimetroll", "Rimetroll", "Drakeling", "Mosskin", "Mosskin", "Prismfolk", "Selkie",
        "Thalwen", "Mireling", "Glasswright", "Coralkin" };
    /**
     * Kind weights per world (outfitter, prospector, gardener, mystic): kobolds lean to prospecting, goblins to magic;
     * Saltdelvers and Lodekin to prospecting, Merrow and Hearthkin to gardening, Callisto's elders to magic.
     */
    static final int[][] LEAN = { { 1, 1, 1, 0 }, { 2, 1, 2, 0 }, { 1, 3, 1, 1 }, { 1, 1, 1, 3 }, { 2, 3, 1, 0 }, { 1, 2, 3, 0 }, { 2, 3, 1, 0 },
        { 1, 1, 1, 3 }, { 3, 1, 3, 0 }, { 1, 3, 1, 0 },
        // 2.11.0: Slagborn and Emberkin outfit and prospect, Dusklings and Nixies garden and prospect, Lanternfolk and Gloamfolk garden and do magic
        { 3, 3, 1, 0 }, { 1, 2, 3, 0 }, { 3, 3, 1, 0 }, { 1, 1, 3, 2 }, { 1, 1, 3, 2 }, { 1, 1, 2, 3 }, { 1, 1, 2, 3 }, { 2, 3, 1, 0 }, { 1, 2, 3, 0 },
        { 1, 2, 3, 0 },
        // 2.12.0: Rimetrolls do magic and prospect, Drakelings prospect and outfit, Mosskin garden and do magic, Prismfolk do magic and garden,
        // Selkies garden and prospect
        { 1, 3, 1, 3 }, { 1, 3, 1, 3 }, { 1, 3, 1, 3 }, { 3, 3, 1, 0 }, { 1, 1, 3, 2 }, { 1, 1, 3, 2 }, { 1, 1, 2, 3 }, { 1, 2, 3, 0 },
        // 2.13.0: the Thalwen do magic and garden, Mirelings garden and prospect, Glasswrights outfit and garden (glass), Coralkin garden and do magic
        { 1, 1, 3, 3 }, { 1, 3, 3, 0 }, { 3, 1, 3, 0 }, { 1, 1, 3, 2 } };
    /** The world bits in PEOPLES' order (the Moon's aliens first). */
    public static final int[] WORLD_OF = { MOON, MARS, PHOBOS, DEIMOS, CERES, EUROPA, GANYMEDE, CALLISTO, ROSS128B, ASTEROIDS, IO, MERCURY, VENUS, ENCELADUS,
        TITAN, OBERON, MIRANDA, ROSS128BA, PROTEUS, TRITON, MAKEMAKE, PLUTO, HAUMEA, ACENTAURI, BARNARDA_E, BARNARDA_F, VEGA_B, TCETI_E,
        NEPER, MAAHES, HORUS, SETH };
    /** Offers a new villager starts with. */
    static final int START = 3;

    /** One pool entry, resolved. */
    public static final class Entry {

        public final int kind;
        public final ItemStack sell;
        public final int price;
        /** 0 raw meteoric iron, 1 meteoric iron ingots, 2 compressed meteoric iron (2.9.0), 3 meteoric steel ingots, 4 meteoric steel blocks (2.11.0). */
        public final int currency;
        public final String spec;
        /** The worlds it is sold on (MOON, MARS, PHOBOS, DEIMOS bits). */
        public final int worlds;

        /** 2.13.0: the price its line gives (before tradePricePercent); only elite villagers sell it; a loot bag. */
        public final int base;
        public final boolean elite, bag;

        Entry(int kind, ItemStack sell, int price, int currency, String spec, int worlds) {
            this(kind, sell, price, price, currency, spec, worlds, false, false);
        }

        Entry(int kind, ItemStack sell, int price, int base, int currency, String spec, int worlds, boolean elite, boolean bag) {
            this.base = base;
            this.elite = elite;
            this.bag = bag;
            this.kind = kind;
            this.sell = sell;
            this.price = price;
            this.currency = currency;
            this.spec = spec;
            this.worlds = worlds;
        }
    }

    private static List<Entry> pool;
    private static ItemStack raw, ingot, compressed, steel, steelBlock, crystal, crystalBlock;
    public static final List<String> MISSING = new ArrayList<>();

    private AlienTrades() {}

    public static boolean isAlien(Entity e) {
        return e instanceof micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;
    }

    // ---- the pools ------------------------------------------------------------------------------------------------

    public static synchronized List<Entry> pool() {
        if (pool != null) return pool;
        List<Entry> out = new ArrayList<>();
        MISSING.clear();
        raw = stack("GalacticraftCore:item.meteoricIronRaw", 1);
        if (raw == null) raw = stack("GalacticraftCore:meteoricIronRaw", 1);
        ingot = raw == null ? null : FurnaceRecipes.smelting()
            .getSmeltingResult(raw);
        if (ingot != null) ingot = ingot.copy();
        else ingot = stack("ore:ingotMeteoricIron", 1);
        if (ingot != null) ingot.stackSize = 1;
        compressed = stack("GalacticraftCore:item.meteoricIronIngot:1", 1);
        steel = stack("ore:ingotMeteoricSteel", 1); // 2.11.0: band II pays in meteoric steel
        steelBlock = stack("ore:blockMeteoricSteel", 1);
        crystal = stack("ore:gemMysteriousCrystal", 1); // 2.13.0: Amun-Ra's peoples pay in mysterious crystal
        crystalBlock = stack("ore:blockMysteriousCrystal", 1);
        List<String> lines = new ArrayList<>(java.util.Arrays.asList(TweaksConfig.moonTrades));
        if (TweaksConfig.planetTradesOn && cpw.mods.fml.common.Loader.isModLoaded("GalacticraftMars")) {
            lines.addAll(java.util.Arrays.asList(TweaksConfig.planetTrades));
            lines.addAll(java.util.Arrays.asList(TweaksConfig.band1Trades)); // 2.10.0
            lines.addAll(java.util.Arrays.asList(TweaksConfig.band2Trades)); // 2.11.0
            lines.addAll(java.util.Arrays.asList(TweaksConfig.band3Trades)); // 2.12.0
            lines.addAll(java.util.Arrays.asList(TweaksConfig.amunraTrades)); // 2.13.0
        }
        for (String line : lines) {
            String[] p = line.trim()
                .split("\\|");
            if (p.length < 4) continue;
            String k = p[0].trim();
            int worlds = MOON, colon = k.indexOf(':');
            if (colon > 0) {
                String w = k.substring(0, colon);
                k = k.substring(colon + 1);
                worlds = 0;
                for (String one : w.split(",")) worlds |= bit(one.trim());
            }
            int kind = worlds == 0 ? -1 : java.util.Arrays.asList(KINDS)
                .indexOf(k);
            ItemStack s;
            int count, price;
            try {
                count = Integer.parseInt(p[2].trim());
                price = Integer.parseInt(p[3].trim());
            } catch (NumberFormatException e) {
                MISSING.add(line + " (not numbers)");
                continue;
            }
            s = stack(p[1].trim(), Math.max(1, Math.min(64, count)));
            if (kind < 0 || s == null || price < 1) {
                MISSING.add(line);
                continue;
            }
            String cur = p.length > 4 ? p[4].trim().toLowerCase() : "raw";
            int currency = "ingot".equals(cur) ? 1 : "compressed".equals(cur) ? 2 : "steel".equals(cur) ? 3 : "steelblock".equals(cur) ? 4
                : "crystal".equals(cur) ? 5 : "crystalblock".equals(cur) ? 6 : 0;
            if (currency == 3 && steel == null || currency == 4 && steelBlock == null) {
                MISSING.add(line + " (no meteoric steel)");
                continue;
            }
            if (currency == 5 && crystal == null || currency == 6 && crystalBlock == null) {
                MISSING.add(line + " (no mysterious crystal)");
                continue;
            }
            // 2.13.0: prices are tradePricePercent of the line's (rounded up, at least 1); the dear-currency trades and lines
            // marked elite are sold by elite villagers only
            int cost = Math.max(1, (int) Math.ceil(price * (double) TweaksConfig.tradePricePercent / 100));
            boolean elite = currency == 2 || currency == 4 || currency == 6 || p.length > 5 && "elite".equalsIgnoreCase(p[5].trim());
            out.add(new Entry(kind, s, Math.min(128, cost), price, currency, p[1].trim(), worlds, elite, false));
        }
        bags(out);
        if (!MISSING.isEmpty()) ValierTweaks.LOG.warn("Alien villager trades: these moonTrades lines name nothing in this pack and are left out: " + MISSING);
        if (raw == null || ingot == null) ValierTweaks.LOG.warn("Alien villager trades: no meteoric iron found; aliens won't trade");
        return pool = out;
    }

    // ---- 2.13.0: loot bags and elite villagers -------------------------------------------------------------------

    /** Each world's rocket tier, in WORLD_OF's order (from Galacticraft and GalaxySpace; docs/space-bands.md). */
    static final int[] ROCKET = { 1, 2, 2, 2, 3, 3, 3, 3, 3, 3, 4, 4, 4, 5, 5, 5, 5, 5, 6, 6, 7, 7, 7, 8, 8, 8, 8, 8, 9, 9, 9, 9 };
    /** The GregTech tier (HV 3 to UHV 9) of the low end of a rocket tier's range (index: rocket tier); the top end is one up. */
    static final int[] LOW_TIER = { 3, 3, 4, 5, 5, 6, 6, 7, 8, 8 };
    /** Enhanced Loot Bags' tier bags (their metadata), by GregTech tier: HV, EV, IV, LuV, ZPM, UV, UHV. */
    static final int[] BAG_META = { 0, 0, 0, 6, 7, 8, 41, 42, 43, 44 };
    public static final String[] TIER_NAMES = { "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV" };

    /** A world's GregTech range, low and high (the world's bit). */
    public static int[] range(int worldBit) {
        for (int i = 0; i < WORLD_OF.length; i++) if (WORLD_OF[i] == worldBit) {
            int low = LOW_TIER[ROCKET[i]];
            return new int[] { low, Math.min(9, low + 1) };
        }
        return new int[] { 3, 4 };
    }

    public static int bagMeta(int gtTier) {
        return BAG_META[Math.max(3, Math.min(9, gtTier))];
    }

    /**
     * Every kind a world sells also sells Enhanced Loot Bags' tier bags for the world's range: the low end's bag from
     * everyone, the top end's from elites only, priced by band (lootBagPrices).
     */
    static void bags(List<Entry> out) {
        if (!TweaksConfig.lootBagTrades) return;
        net.minecraft.item.Item bag = (net.minecraft.item.Item) net.minecraft.item.Item.itemRegistry.getObject("enhancedlootbags:lootbag");
        if (bag == null) return;
        for (int i = 0; i < WORLD_OF.length; i++) {
            int w = WORLD_OF[i], band = ROCKET[i] <= 3 ? 1 : ROCKET[i] <= 6 ? 2 : 3;
            String[] price = bagPrice(band);
            if (price == null) continue;
            int[] r = range(w);
            for (int k = 0; k < KINDS.length; k++) {
                boolean sold = false;
                for (Entry e : out) sold |= e.kind == k && (e.worlds & w) != 0 && !e.bag;
                if (!sold) continue;
                for (int end = 0; end < 2; end++) {
                    int meta = bagMeta(r[end]), cost = Integer.parseInt(price[end * 2 + 1].trim());
                    String cur = price[end * 2 + 2].trim().toLowerCase();
                    int currency = "ingot".equals(cur) ? 1 : "compressed".equals(cur) ? 2 : "steel".equals(cur) ? 3 : "steelblock".equals(cur) ? 4
                        : "crystal".equals(cur) ? 5 : "crystalblock".equals(cur) ? 6 : 0;
                    if (currency == 2 && compressed == null || currency >= 3 && currency <= 4 && steel == null || currency >= 5 && crystal == null) continue;
                    out.add(new Entry(k, new ItemStack(bag, 1, meta), Math.max(1, Math.min(128, cost)), cost, currency,
                        "enhancedlootbags:lootbag:" + meta, w, end == 1, true));
                }
            }
        }
    }

    /** The band's line of lootBagPrices: band|low price|low currency|top price|top currency. */
    static String[] bagPrice(int band) {
        for (String line : TweaksConfig.lootBagPrices) {
            String[] p = line.trim()
                .split("\\|");
            try {
                if (p.length >= 5 && Integer.parseInt(p[0].trim()) == band) {
                    Integer.parseInt(p[1].trim());
                    Integer.parseInt(p[3].trim());
                    return p;
                }
            } catch (NumberFormatException e) {
                MISSING.add(line + " (lootBagPrices: not numbers)");
            }
        }
        return null;
    }

    static final String ELITE = "ValierElite";

    /** Whether the villager is an elite (picked once, eliteVillagerChance percent of them). */
    public static boolean elite(Entity v) {
        NBTTagCompound d = v.getEntityData();
        if (!d.hasKey(ELITE)) d.setBoolean(ELITE, new Random(v.getUniqueID()
            .getMostSignificantBits() * 31 + 7).nextInt(100) < TweaksConfig.eliteVillagerChance);
        return d.getBoolean(ELITE);
    }

    /** A world's bit by its name in a trade line ("moons": Phobos and Deimos; "band1": every band I world), or 0. */
    static int bit(String w) {
        switch (w) {
            case "moon":
                return MOON;
            case "mars":
                return MARS;
            case "phobos":
                return PHOBOS;
            case "deimos":
                return DEIMOS;
            case "moons":
                return PHOBOS | DEIMOS;
            case "ceres":
                return CERES;
            case "europa":
                return EUROPA;
            case "ganymede":
                return GANYMEDE;
            case "callisto":
                return CALLISTO;
            case "ross128b":
                return ROSS128B;
            case "asteroids":
                return ASTEROIDS;
            case "band1":
                return BAND1;
            case "io":
                return IO;
            case "mercury":
                return MERCURY;
            case "venus":
                return VENUS;
            case "enceladus":
                return ENCELADUS;
            case "titan":
                return TITAN;
            case "oberon":
                return OBERON;
            case "miranda":
                return MIRANDA;
            case "ross128ba":
                return ROSS128BA;
            case "proteus":
                return PROTEUS;
            case "triton":
                return TRITON;
            case "band2":
                return BAND2;
            case "makemake":
                return MAKEMAKE;
            case "pluto":
                return PLUTO;
            case "haumea":
                return HAUMEA;
            case "acentauri":
                return ACENTAURI;
            case "barnardae":
                return BARNARDA_E;
            case "barnardaf":
                return BARNARDA_F;
            case "vegab":
                return VEGA_B;
            case "tcetie":
                return TCETI_E;
            case "band3":
                return BAND3;
            case "neper":
                return NEPER;
            case "maahes":
                return MAAHES;
            case "horus":
                return HORUS;
            case "seth":
                return SETH;
            case "amunra":
                return AMUNRA;
            default:
                return 0;
        }
    }

    /** "modid:name", "modid:name:meta" or "ore:name" (its first entry). */
    public static ItemStack stack(String spec, int n) {
        if (spec.startsWith("ore:")) {
            List<ItemStack> l = OreDictionary.getOres(spec.substring(4));
            if (l.isEmpty()) return null;
            ItemStack s = l.get(0)
                .copy();
            if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
            s.stackSize = n;
            return s;
        }
        String[] p = spec.split(":");
        if (p.length < 2) return null;
        int meta = 0;
        if (p.length > 2) try {
            meta = Integer.parseInt(p[2]);
        } catch (NumberFormatException e) {
            return null;
        }
        Item it = GameRegistry.findItem(p[0], p[1]);
        if (it == null) {
            net.minecraft.block.Block b = GameRegistry.findBlock(p[0], p[1]);
            if (b != null) it = Item.getItemFromBlock(b);
        }
        return it == null ? null : new ItemStack(it, n, meta);
    }

    public static List<Entry> of(int kind, int world) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : pool()) if (e.kind == kind && (e.worlds & world) != 0) out.add(e);
        return out;
    }

    /** 2.9.0: the world bit of where a villager lives (anywhere else trades as the Moon). 2.10.0: and band I's. */
    public static int world(Entity v) {
        return worldOf(v.worldObj.provider.dimensionId);
    }

    public static int worldOf(int dim) {
        switch (dim) {
            case 29:
                return MARS;
            case 38:
                return PHOBOS;
            case 40:
                return DEIMOS;
            case 42:
                return CERES;
            case 35:
                return EUROPA;
            case 43:
                return GANYMEDE;
            case 45:
                return CALLISTO;
            case 64:
                return ROSS128B;
            case 30:
                return ASTEROIDS;
            case 36:
                return IO;
            case 37:
                return MERCURY;
            case 39:
                return VENUS;
            case 41:
                return ENCELADUS;
            case 44:
                return TITAN;
            case 46:
                return OBERON;
            case 86:
                return MIRANDA;
            case 63:
                return ROSS128BA;
            case 47:
                return PROTEUS;
            case 48:
                return TRITON;
            case 25:
                return MAKEMAKE;
            case 49:
                return PLUTO;
            case 83:
                return HAUMEA;
            case 31:
                return ACENTAURI;
            case 81:
                return BARNARDA_E;
            case 82:
                return BARNARDA_F;
            case 84:
                return VEGA_B;
            case 85:
                return TCETI_E;
            case 90:
                return NEPER;
            case 91:
                return MAAHES;
            case 93:
                return HORUS;
            case 94:
                return SETH;
            default:
                return MOON;
        }
    }

    static int people(Entity v) {
        int w = world(v);
        for (int i = 0; i < WORLD_OF.length; i++) if (WORLD_OF[i] == w) return i;
        return 0;
    }

    public static String title(Entity v) {
        return PEOPLES[people(v)] + " " + (elite(v) ? "Elite " : "") + TITLES[kind(v)];
    }

    static MerchantRecipe recipe(Entry e) {
        ItemStack pay = (e.currency == 6 ? crystalBlock : e.currency == 5 ? crystal : e.currency == 4 ? steelBlock : e.currency == 3 ? steel : e.currency == 2 && compressed != null ? compressed : e.currency >= 1 ? ingot : raw)
            .copy();
        pay.stackSize = Math.min(64, e.price);
        ItemStack pay2 = null;
        if (e.price > 64) {
            pay2 = pay.copy();
            pay2.stackSize = e.price - 64;
        }
        return new MerchantRecipe(pay, pay2, e.sell.copy()); // 7 uses before it locks, as vanilla
    }

    // ---- one villager -------------------------------------------------------------------------------------------

    /** The villager's kind, picked now if it has none (by its people's leaning; 2.9.0). */
    public static int kind(Entity v) {
        NBTTagCompound d = v.getEntityData();
        if (!d.hasKey(KIND)) {
            int[] lean = LEAN[people(v)];
            int total = 0;
            for (int x : lean) total += x;
            int roll = new Random(v.getUniqueID()
                .getLeastSignificantBits() ^ v.worldObj.getTotalWorldTime()).nextInt(total), k = 0;
            while (roll >= lean[k]) roll -= lean[k++];
            d.setInteger(KIND, k);
        }
        return Math.floorMod(d.getInteger(KIND), KINDS.length);
    }

    /** Its offers: made the first time, and unlocked and added to when a refresh is due. */
    public static MerchantRecipeList offers(Entity v) {
        NBTTagCompound d = v.getEntityData();
        MerchantRecipeList list = new MerchantRecipeList();
        if (d.hasKey(OFFERS, 10)) list.readRecipiesFromTags(d.getCompoundTag(OFFERS));
        int kind = kind(v);
        boolean changed = false;
        if (!list.isEmpty() && d.getInteger(PRICES) != PRICE_VERSION) changed |= reprice(v, list, kind);
        d.setInteger(PRICES, PRICE_VERSION);
        if (list.isEmpty()) {
            for (int i = 0; i < START; i++) changed |= addNew(v, list, kind);
        }
        long due = d.getLong(REFRESH);
        if (due > 0 && v.worldObj.getTotalWorldTime() >= due) {
            Random r = new Random(v.getUniqueID()
                .getMostSignificantBits() ^ due);
            for (Object o : list) {
                MerchantRecipe m = (MerchantRecipe) o;
                if (m.isRecipeDisabled()) m.func_82783_a(r.nextInt(6) + r.nextInt(6) + 2); // as vanilla
            }
            addNew(v, list, kind);
            d.removeTag(REFRESH);
            changed = true;
        }
        if (changed) save(v, list);
        return list;
    }

    /**
     * 2.13.0: offers saved before 2.13.0 are made again at today's prices (tradePricePercent), keeping how often each was
     * used; an offer no longer in the pool is kept as it is.
     */
    static boolean reprice(Entity v, MerchantRecipeList list, int kind) {
        if (raw == null || ingot == null) return false;
        boolean changed = false;
        List<Entry> pool = of(kind, world(v));
        for (int i = 0; i < list.size(); i++) {
            MerchantRecipe old = (MerchantRecipe) list.get(i);
            for (Entry e : pool) {
                if (!ItemStack.areItemStacksEqual(old.getItemToSell(), e.sell)) continue;
                NBTTagCompound was = old.writeToTags(), now = recipe(e).writeToTags();
                now.setInteger("uses", was.getInteger("uses"));
                if (was.hasKey("maxUses")) now.setInteger("maxUses", was.getInteger("maxUses"));
                list.set(i, new MerchantRecipe(now));
                changed = true;
                break;
            }
        }
        return changed;
    }

    /** Adds one offer from its kind's pool it doesn't have yet; false when it has them all. */
    static boolean addNew(Entity v, MerchantRecipeList list, int kind) {
        List<Entry> pool = of(kind, world(v));
        boolean elite = elite(v), normals = false;
        for (Entry e : pool) normals |= !e.elite;
        List<Entry> left = new ArrayList<>(), top = new ArrayList<>();
        for (Entry e : pool) {
            boolean have = false;
            for (Object o : list) have |= ItemStack.areItemStacksEqual(((MerchantRecipe) o).getItemToSell(), e.sell);
            if (have || !elite && e.elite && normals) continue; // 2.13.0: the top end is for elites
            left.add(e);
            if (e.elite) top.add(e);
        }
        if (left.isEmpty() || raw == null || ingot == null) return false;
        // 2.13.0: an elite's first two offers are from the top end, then half of its new ones
        if (elite && !top.isEmpty() && (list.size() < 2 || v.worldObj.rand.nextBoolean())) left = top;
        Entry e = left.get(v.worldObj.rand.nextInt(left.size()));
        list.add(recipe(e));
        return true;
    }

    static void save(Entity v, MerchantRecipeList list) {
        v.getEntityData()
            .setTag(OFFERS, list.getRecipiesAsTags());
    }

    // ---- the menu -------------------------------------------------------------------------------------------------

    /** Stands in for the villager in the vanilla trade menu. */
    public static final class Merchant implements net.minecraft.entity.IMerchant {

        public final Entity villager;
        EntityPlayer customer;
        MerchantRecipeList list;

        public Merchant(Entity villager) {
            this.villager = villager;
        }

        @Override
        public void setCustomer(EntityPlayer p) {
            customer = p;
            if (p == null && list != null) save(villager, list);
        }

        @Override
        public EntityPlayer getCustomer() {
            if (customer != null && (villager.isDead || customer.getDistanceSqToEntity(villager) > 64)) return null;
            return customer;
        }

        @Override
        public MerchantRecipeList getRecipes(EntityPlayer p) {
            if (list == null) list = offers(villager);
            return list;
        }

        @Override
        @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
        public void setRecipes(MerchantRecipeList l) {}

        @Override
        public void useRecipe(MerchantRecipe r) {
            r.incrementToolUses();
            villager.playSound("mob.villager.yes", 1F, 1F);
            MerchantRecipeList l = getRecipes(customer);
            if (!l.isEmpty() && r.hasSameIDsAs((MerchantRecipe) l.get(l.size() - 1)))
                villager.getEntityData().setLong(REFRESH, villager.worldObj.getTotalWorldTime() + 40);
            save(villager, l);
        }

        @Override
        public void func_110297_a_(ItemStack s) {}
    }

    /** Opens the villager's trades for a player (server side); false when it has nothing to sell. */
    public static boolean open(EntityPlayer p, Entity v) {
        if (v.worldObj.isRemote || v.isDead) return false;
        if (pool().isEmpty() || raw == null || ingot == null) return false;
        Merchant m = new Merchant(v);
        if (m.getRecipes(p).isEmpty()) return false;
        m.setCustomer(p);
        p.displayGUIMerchant(m, title(v));
        return true;
    }

    public static final class Events {

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void onInteract(EntityInteractEvent e) {
            if (!TweaksConfig.moonTradesOn || !isAlien(e.target) || e.entityPlayer == null) return;
            if (world(e.target) != MOON && !TweaksConfig.planetTradesOn) return;
            ItemStack held = e.entityPlayer.getHeldItem();
            if (held != null && held.getItem() == net.minecraft.init.Items.name_tag) return;
            if (open(e.entityPlayer, e.target)) e.setCanceled(true);
        }
    }

}
