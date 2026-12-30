package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.18.0: what supercharges a Valier machine. Every magical fuel gives <b>charge</b> (one charge is one of Valier Magic's
 * ember) and a <b>saving</b>: the share of ordinary fuel it spares while it burns. Items, essentia by aspect, and ember
 * itself.
 */
public final class MagicFuels {

    /** Charge and saving (0 to 0.5) of one item, or one essentia. */
    public static final class Fuel {

        public final int charge;
        public final double saving;

        Fuel(int charge, double saving) {
            this.charge = charge;
            this.saving = saving;
        }
    }

    /** Ember straight from an ember receptor. */
    public static final double EMBER_SAVING = 0.20;

    private static final Map<Item, Map<Integer, Fuel>> ITEMS = new HashMap<>();
    private static final Map<String, Fuel> ESSENTIA = new HashMap<>();
    /** For tooltips and tests: every item fuel. */
    public static final List<ItemStack> LIST = new ArrayList<>();

    private MagicFuels() {}

    /** damage -1: any. */
    public static void add(ItemStack s, int damage, int charge, double saving) {
        if (s == null || s.getItem() == null) return;
        ITEMS.computeIfAbsent(s.getItem(), k -> new HashMap<>())
            .put(damage, new Fuel(charge, saving));
        ItemStack one = s.copy();
        one.stackSize = 1;
        if (damage >= 0) one.setItemDamage(damage);
        LIST.add(one);
    }

    public static Fuel of(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        Map<Integer, Fuel> m = ITEMS.get(s.getItem());
        if (m == null) return null;
        Fuel f = m.get(s.getItemDamage());
        return f != null ? f : m.get(-1);
    }

    public static Fuel ofAspect(String tag) {
        return tag == null ? null : ESSENTIA.get(tag);
    }

    /** At postInit: the other mods' items are there. */
    public static void register() {
        MachineProfile.finishLoading();
        add(new ItemStack(Items.blaze_powder), -1, 200, 0.05);
        ember("dust_ember", 100, 0.10);
        ember("shard_ember", 400, 0.20);
        ember("crystal_ember", 2400, 0.25);
        if (Loader.isModLoaded("Thaumcraft")) {
            try {
                Tc.register();
            } catch (Throwable e) {
                ValierTweaks.LOG.warn("Thaumcraft's magical fuels aren't available", e);
            }
        }
        ESSENTIA.put("ignis", new Fuel(20, 0.25));
        ESSENTIA.put("potentia", new Fuel(30, 0.25));
        ESSENTIA.put("praecantatio", new Fuel(40, 0.35));
        ESSENTIA.put("ordo", new Fuel(15, 0.40));
        ESSENTIA.put("aer", new Fuel(15, 0.20));
        ESSENTIA.put("lux", new Fuel(20, 0.20));
        ESSENTIA.put("auram", new Fuel(50, 0.40));
        ValierTweaks.LOG.info("Valier machines: {} magical fuel items, {} aspects", LIST.size(), ESSENTIA.size());
    }

    private static void ember(String name, int charge, double saving) {
        Item i = GameRegistry.findItem("valiermagic", name);
        if (i != null) add(new ItemStack(i), -1, charge, saving);
    }

    /** One of an ember item, or null without Valier Magic. */
    public static ItemStack emberShard() {
        Item i = GameRegistry.findItem("valiermagic", "shard_ember");
        return i == null ? null : new ItemStack(i);
    }

    /** The primal shards an Aetheric Condenser makes, in Thaumcraft's order; null without Thaumcraft. */
    public static ItemStack aspectShard(int n) {
        return Loader.isModLoaded("Thaumcraft") ? Tc.shard(n) : null;
    }

    public static final String[] SHARDS = { "Air", "Fire", "Water", "Earth", "Order", "Entropy" };

    private static final class Tc {

        static ItemStack shard(int n) {
            return new ItemStack(thaumcraft.common.config.ConfigItems.itemShard, 1, Math.max(0, Math.min(5, n)));
        }

        static void register() {
            Item shard = thaumcraft.common.config.ConfigItems.itemShard;
            int[] charge = { 600, 800, 400, 400, 600, 500 };
            double[] saving = { 0.20, 0.25, 0.15, 0.15, 0.40, 0.15 };
            for (int i = 0; i < 6; i++) add(new ItemStack(shard, 1, i), i, charge[i], saving[i]);
            add(new ItemStack(shard, 1, 6), 6, 2000, 0.40); // balanced
            add(new ItemStack(thaumcraft.common.config.ConfigItems.itemWispEssence), -1, 1200, 0.30);
        }
    }
}
