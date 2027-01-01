package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCake;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.MoonshadeWork.Brew;

import cpw.mods.fml.common.Loader;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.mana.IManaPool;
import vazkii.botania.api.recipe.RecipeElvenTrade;
import vazkii.botania.api.recipe.RecipeManaInfusion;
import vazkii.botania.api.recipe.RecipePureDaisy;
import vazkii.botania.api.recipe.RecipeRuneAltar;
import vazkii.botania.common.block.ModBlocks;
import vazkii.botania.common.item.ModItems;

/**
 * 2.31.0, the Manaspring Grove: Botania's mana pool with and without its catalysts, runic altar, petal apothecary, Pure
 * Daisy, terrestrial plate and elven trades, by their own lists, for three quarters of the mana. It makes the mana itself
 * from what it is fed, and remembers its last eight meals: the more kinds among them, the fuller its bloom and the more mana
 * from each. What it holds can go to the pools that touch its controller instead.
 */
final class GroveWork extends DrawerWork {

    static final int MIN_TIER = 2, POUR = 1, MEALS = 8, BITE = 64, TRADE = 1000, TERRA = 500_000;
    private static final String MANA = "Mana", ATE = "Ate", PLAIN = "Plain";
    /** They burn, but nobody means to. */
    private static final java.util.regex.Pattern KEPT = java.util.regex.Pattern.compile("Diamond|Lithium|Caesium|^(plank|plate|crushed|dustImpure)");
    private static final int CYAN = 0x28B8FF;

    private Map<String, List<Brew>> byOut = Collections.emptyMap();
    private List<Brew> rows = Collections.emptyList();
    private Set<String> wild = Collections.emptySet();
    private int size = -1;

    static boolean available() {
        return MachineProfile.gregTech() && Loader.isModLoaded("Botania") && donor() != null && altar() != null;
    }

    static ItemStack donor() {
        return ModBlocks.pool == null ? null : new ItemStack(ModBlocks.pool);
    }

    static ItemStack altar() {
        return ModBlocks.runeAltar == null ? null : new ItemStack(ModBlocks.runeAltar);
    }

    // ---- what it makes --------------------------------------------------------------------------------------------------

    private void build() {
        int now = AlchemyLists.Flora.size() + BotaniaAPI.runeAltarRecipes.size() + BotaniaAPI.elvenTradeRecipes.size() + BotaniaAPI.pureDaisyRecipes.size();
        if (now == size) return;
        List<Brew> l = new ArrayList<>();
        read("infusions", () -> {
            for (Object o : BotaniaAPI.manaInfusionRecipes) {
                RecipeManaInfusion r = (RecipeManaInfusion) o;
                if (r.isAlchemy() || r.getInput() == null) continue;
                // More from a conjuration would be something for nothing
                for (List<ItemStack> in : AlchemyLists.Flora.ways(Collections.singletonList(r.getInput()))) row(l, r.isConjuration() ? "conjuration" : "pool", r.getManaToConsume(), r.isConjuration(), r.getOutput(), in);
            }
        });
        read("runes", () -> {
            for (Object o : BotaniaAPI.runeAltarRecipes) {
                RecipeRuneAltar r = (RecipeRuneAltar) o;
                if (r.getClass() != RecipeRuneAltar.class) continue; // heads, by the name on a tag
                for (List<ItemStack> in : AlchemyLists.Flora.ways(r.getInputs())) {
                    in.add(new ItemStack(ModBlocks.livingrock));
                    Brew b = row(l, "runes", r.getManaUsage(), false, r.getOutput(), in);
                    if (b != null) for (ItemStack s : in) if (s.getItem() == ModItems.rune) b.lent.add(learn(s)); // the altar gives them back
                }
            }
        });
        read("trades", () -> {
            for (Object o : BotaniaAPI.elvenTradeRecipes) {
                RecipeElvenTrade r = (RecipeElvenTrade) o;
                if (r.getClass() != RecipeElvenTrade.class || !MoonshadeWork.ok(r.getOutput())) continue;
                for (List<ItemStack> in : AlchemyLists.Flora.ways(r.getInputs())) {
                    boolean back = in.size() == 1 && TileMachine.same(in.get(0), r.getOutput()); // what the elves send back as it is
                    if (!back) row(l, "elves", TRADE, false, r.getOutput(), in);
                }
            }
        });
        read("Pure Daisy", () -> {
            for (Object o : BotaniaAPI.pureDaisyRecipes) {
                RecipePureDaisy r = (RecipePureDaisy) o;
                ItemStack out = new ItemStack(r.getOutput(), 1, r.getOutputMeta());
                Object in = r.getInput();
                if (in == Blocks.water || in == Blocks.flowing_water) {
                    Brew b = MoonshadeWork.brew("daisy", MIN_TIER, 200, out);
                    b.fluid.add(new FluidStack(FluidRegistry.WATER, 1000));
                    if (MoonshadeWork.ok(out)) l.add(b);
                } else for (List<ItemStack> s : AlchemyLists.Flora.ways(Collections.singletonList(in instanceof Block ? new ItemStack((Block) in) : in))) row(l, "daisy", 0, false, out, s);
            }
        });
        read("petals", () -> AlchemyLists.Flora.petals(l));
        read("exchanges", () -> AlchemyLists.Flora.exchanges(l));
        read("terrasteel", () -> row(l, "terra", TERRA, false, new ItemStack(ModItems.manaResource, 1, 4), Arrays.asList(new ItemStack(ModItems.manaResource, 1, 0), new ItemStack(ModItems.manaResource, 1, 1), new ItemStack(ModItems.manaResource, 1, 2))));
        wild = MoonshadeWork.any(l);
        Map<String, List<Brew>> by = new HashMap<>();
        for (Brew b : l) by.computeIfAbsent(name(b.out[0]), k -> new ArrayList<>()).add(b);
        rows = l;
        byOut = by;
        if (MachineProfile.loaded()) size = now;
    }

    private static void read(String what, Runnable list) {
        try {
            list.run();
        } catch (LinkageError | RuntimeException e) {
            ValierTweaks.LOG.error("The Manaspring Grove can't read Botania's " + what, e);
        }
    }

    /** The core for that much mana. */
    static int core(String from, int mana) {
        return from.equals("elves") || from.equals("terra") ? 4 : from.equals("runes") && mana > 10_000 ? 3 : MIN_TIER;
    }

    private static Brew row(List<Brew> l, String from, int mana, boolean plain, ItemStack out, List<ItemStack> in) {
        if (!MoonshadeWork.ok(out)) return null;
        Brew b = MoonshadeWork.brew(from, core(from, mana), 400 + mana / 16.0, out);
        b.mana = (int) Math.ceil(mana * MoonshadeWork.SHARE);
        b.plain = plain;
        if (!MoonshadeWork.need(b, in.toArray(new ItemStack[0]))) return null;
        l.add(b);
        return b;
    }

    @Override
    List<Brew> of(ItemStack out) {
        if (out == null || out.getItem() == null) return Collections.emptyList();
        build();
        List<Brew> all = byOut.getOrDefault(name(out), Collections.emptyList());
        for (Brew b : all) if (b.out[0].hasTagCompound()) { // flowers, which only their tag tells apart
            List<Brew> l = new ArrayList<>();
            for (Brew q : all) if (ItemStack.areItemStackTagsEqual(q.out[0], out)) l.add(q);
            return l;
        }
        return all;
    }

    @Override
    List<Brew> all() {
        build();
        return rows;
    }

    @Override
    String part(String name) {
        int at = name.indexOf('@');
        return at > 0 && name.indexOf('#') < 0 && wild.contains(name.substring(0, at)) ? name.substring(0, at) + "@0" : name;
    }

    @Override
    boolean takes(Fluid f) {
        return f == FluidRegistry.WATER;
    }

    // ---- what it eats ---------------------------------------------------------------------------------------------------

    /** Mana from one of these without any bloom: as Botania's flowers give for food, cake, fuel and leaves. 0: it doesn't eat that. */
    static int feeds(ItemStack s) {
        if (s == null || s.getItem() == null) return 0;
        Item i = s.getItem();
        if (i instanceof ItemFood) {
            int heal = ((ItemFood) i).func_150905_g(s);
            return Math.max(0, heal * heal * 64);
        }
        Block b = i instanceof ItemBlock ? Block.getBlockFromItem(i) : null;
        if (i == Items.cake || b instanceof BlockCake) return 6 * 1800;
        if (b != null && b.getMaterial() == Material.leaves) return 160;
        if (b instanceof BlockFlower) return 200;
        if (i.hasContainerItem(s)) return 0;
        int burn = TileEntityFurnace.getItemBurnTime(s);
        if (burn >= 1600) for (int id : OreDictionary.getOreIDs(s)) if (KEPT.matcher(OreDictionary.getOreName(id)).find()) return 0;
        return burn < 1600 ? 0 : Math.min(32_000, burn) * 3 / 4; // coal and better: no planks or tools by mistake
    }

    /** The most it holds: sixteen pools with an MV core, and twice that with each better one. */
    static long cap(int tier) {
        return 16_000_000L << Math.max(0, Math.min(10, tier - MIN_TIER));
    }

    static long own(TileGrandMachine m) {
        return m.own.getLong(MANA);
    }

    /** Its own and what is in the pools that touch its controller. */
    static long mana(TileGrandMachine m) {
        return own(m) + AlchemyLists.Flora.mana(m);
    }

    private static String[] ate(TileGrandMachine m) {
        String s = m.own.getString(ATE);
        return s.isEmpty() ? new String[0] : s.split("\n");
    }

    /** How many kinds are among its last eight meals. */
    static int bloom(TileGrandMachine m) {
        return new HashSet<>(Arrays.asList(ate(m))).size();
    }

    /** What each meal is worth in that bloom: .8 for always the same, 2.2 in full bloom. */
    static double worth(int bloom) {
        return .6 + .2 * bloom;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return super.takes(make, mode, s) || s != null && !s.hasTagCompound() && feeds(s) > 0;
    }

    @Override
    int room(TileGrandMachine m, ItemStack s) {
        String k = label(s);
        if (k == null) return 0;
        if (keeps(m.filter, part(k)) > 0) return room(m, k); // it is a part first
        int each = feeds(s);
        if (each <= 0) return 0;
        long left = (long) ((cap(m.tier()) - own(m)) / (each * worth(MEALS)));
        return (int) Math.max(0, Math.min(BITE, left));
    }

    /** A part goes into its drawer, a meal is eaten at once. */
    @Override
    void put(TileGrandMachine m, String name, int n) {
        ItemStack s = n <= 0 || keeps(m.filter, part(name)) > 0 ? null : stack(name, 1);
        int each = s == null ? 0 : feeds(s);
        if (each <= 0) {
            super.put(m, name, n);
            return;
        }
        List<String> l = new ArrayList<>(Arrays.asList(ate(m)));
        l.add(name);
        while (l.size() > MEALS) l.remove(0);
        m.own.setString(ATE, String.join("\n", l));
        gain(m, (long) (each * worth(new LinkedHashSet<>(l).size()) * n));
        shine(m, m.tint == 0 ? CYAN : m.tint);
    }

    static void gain(TileGrandMachine m, long mana) {
        long now = Math.max(0, own(m) + mana);
        if (now == 0) m.own.removeTag(MANA);
        else m.own.setLong(MANA, now);
        m.changed = true;
    }

    private static void pay(TileGrandMachine m, long mana) {
        long mine = Math.min(mana, own(m));
        gain(m, -mine);
        if (mana > mine) AlchemyLists.Flora.pay(m, mana - mine);
    }

    // ---- its work -------------------------------------------------------------------------------------------------------

    @Override
    String lacks(TileGrandMachine m, Row r) {
        long left = ((Brew) r).mana - mana(m);
        return left > 0 ? String.format("Lacks %,d mana: feed it", left) : null;
    }

    @Override
    int most(TileGrandMachine m, Row r, int have) {
        int mana = ((Brew) r).mana;
        return mana > 0 ? (int) Math.min(have, mana(m) / mana) : have;
    }

    @Override
    void begun(TileGrandMachine m, Row r, TileRecipeMachine.Job j) {
        Brew b = (Brew) r;
        pay(m, (long) b.mana * j.parallel);
        m.own.setBoolean(PLAIN, b.plain);
        shine(m, colour(b.from));
    }

    private static int colour(String from) {
        switch (from) {
            case "runes":
                return 0x8A3CFF;
            case "elves":
            case "terra":
                return 0x38E860;
            case "petals":
                return 0xFF5CB0;
            case "daisy":
                return 0xFFE08A;
            default:
                return CYAN;
        }
    }

    /** What it gives a pool in a second. */
    static long rate(int tier) {
        return 200_000L << Math.max(0, Math.min(10, tier - MIN_TIER));
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.mode != POUR) return super.start(o);
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        m.why = 0;
        long left = Math.min(own(m), rate(m.tier())), gone = 0;
        for (IManaPool p : AlchemyLists.Flora.pools(m)) {
            if (left <= gone || p.isFull()) continue;
            int was = p.getCurrentMana();
            p.recieveMana((int) Math.min(1_000_000, left - gone));
            gone += Math.max(0, p.getCurrentMana() - was); // only what the pool really took
        }
        if (gone <= 0) return null;
        gain(m, -gone);
        shine(m, CYAN);
        return Enchanting.job(m, new ArrayList<>(), 20 * 32, 20);
    }

    /** Its light: how full it is, and how much it blooms. */
    private static void shine(TileGrandMachine m, int colour) {
        int level = own(m) <= 0 ? 1 : (int) Math.max(1, Math.min(15, 2 * Math.log10(own(m)) - 1)), look = bloom(m) * 16 + level;
        if (m.tint == colour && m.many == look) return;
        m.tint = colour;
        m.many = look;
        m.sync();
    }

    private static String state(TileGrandMachine m) {
        return String.format("Mana %,d of %,d, bloom %d of %d", own(m), cap(m.tier()), bloom(m), MEALS);
    }

    @Override
    String busy(TileGrandMachine m) {
        return state(m);
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.mode != POUR) {
            String s = super.note(o);
            return s == null ? state(m) : s;
        }
        return AlchemyLists.Flora.pools(m).isEmpty() ? "Put a mana pool against its controller" : state(m);
    }

    /** Something is done: it shows, at most every two seconds. */
    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (j.out.length == 0) return; // it filled a pool
        super.done(o, j);
        if (m.own.getBoolean(PLAIN)) j.chance[j.chance.length - 1] = 0;
        long now = m.getWorldObj().getTotalWorldTime();
        if (now - m.star < 40) return;
        m.star = now;
        m.sync();
    }

    @Override
    String thing() {
        return "item";
    }

    @Override
    String[] pages() {
        return new String[] { "botania.manaPool", "botania.runicAltar", "botania.petalApothecary", "botania.pureDaisy", "botania.elvenTrade" };
    }
}
