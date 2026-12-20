package com.valier.tweaks.planet;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.world.World;

import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.moon.AlienTrades;

/**
 * 2.9.0: the loot of Mars' ruins and of the moons' caches, from {@code planetLoot} ("table|item|min|max|weight"). Each
 * chest is filled once, when it is made (vanilla's own loot then lives in the chest), so nothing ticks. A cache has a
 * spawner of evolved skeletons two blocks under it.
 */
public final class PlanetLoot {

    public static final String RUINS = "ruins", CACHE = "cache";

    public static final class Entry {

        public final String table, spec;
        public final ItemStack stack;
        public final int min, max, weight;

        Entry(String table, String spec, ItemStack stack, int min, int max, int weight) {
            this.table = table;
            this.spec = spec;
            this.stack = stack;
            this.min = min;
            this.max = max;
            this.weight = weight;
        }
    }

    private static List<Entry> entries;
    public static final List<String> MISSING = new ArrayList<>();

    private PlanetLoot() {}

    public static synchronized List<Entry> entries() {
        if (entries != null) return entries;
        List<Entry> out = new ArrayList<>();
        MISSING.clear();
        List<String> lines = new ArrayList<>(java.util.Arrays.asList(TweaksConfig.planetLoot));
        lines.addAll(java.util.Arrays.asList(TweaksConfig.band1Loot)); // 2.10.0
        lines.addAll(java.util.Arrays.asList(TweaksConfig.band1BossLoot));
        lines.addAll(java.util.Arrays.asList(TweaksConfig.band2Loot)); // 2.11.0
        lines.addAll(java.util.Arrays.asList(TweaksConfig.band2BossLoot));
        lines.addAll(java.util.Arrays.asList(TweaksConfig.band3Loot)); // 2.12.0
        lines.addAll(java.util.Arrays.asList(TweaksConfig.band3BossLoot));
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftAmunRa")) { // 2.13.0
            lines.addAll(java.util.Arrays.asList(TweaksConfig.amunraLoot));
            lines.addAll(java.util.Arrays.asList(TweaksConfig.amunraBossLoot));
        }
        for (String line : lines) {
            String[] p = line.trim().split("\\|");
            if (p.length < 5) continue;
            try {
                int min = Integer.parseInt(p[2].trim()), max = Integer.parseInt(p[3].trim()), w = Integer.parseInt(p[4].trim());
                ItemStack s = stack(p[1].trim(), 1);
                if (s == null || w <= 0 || max < min || min < 1) {
                    MISSING.add(line);
                    continue;
                }
                out.add(new Entry(p[0].trim().toLowerCase(), p[1].trim(), s, min, Math.min(64, max), w));
            } catch (NumberFormatException e) {
                MISSING.add(line + " (not numbers)");
            }
        }
        if (!MISSING.isEmpty()) ValierTweaks.LOG.warn("Planet loot: these planetLoot lines name nothing in this pack and are left out: " + MISSING);
        return entries = out;
    }

    /** "modid:name", "modid:name:meta", "ore:name", any of them followed by an {nbt} compound. */
    public static ItemStack stack(String spec, int n) {
        String nbt = null;
        int brace = spec.indexOf('{');
        if (brace > 0) {
            nbt = spec.substring(brace);
            spec = spec.substring(0, brace);
            if (spec.endsWith(":")) spec = spec.substring(0, spec.length() - 1);
        }
        ItemStack s = AlienTrades.stack(spec, n);
        if (s == null || nbt == null) return s;
        try {
            s.setTagCompound((NBTTagCompound) JsonToNBT.func_150315_a(nbt));
        } catch (Exception e) {
            return null;
        }
        return s;
    }

    /** The entries of a table: "ruins", or the cache of a planet ("cache:phobos"). */
    public static List<Entry> table(String table, Planet p) {
        String key = CACHE.equals(table) && p != null ? CACHE + ":" + p.key : table;
        List<Entry> out = new ArrayList<>();
        for (Entry e : entries()) if (e.table.equals(key)) out.add(e);
        return out;
    }

    static void fill(TileEntityChest chest, String table, Planet p, Random r) {
        List<Entry> list = table(table, p);
        if (list.isEmpty()) return;
        int total = 0;
        for (Entry e : list) total += e.weight;
        int rolls = CACHE.equals(table) ? 4 + r.nextInt(4) : 2 + r.nextInt(3);
        for (int i = 0; i < rolls; i++) {
            int roll = r.nextInt(total);
            Entry pick = list.get(0);
            for (Entry e : list) {
                if (roll < e.weight) {
                    pick = e;
                    break;
                }
                roll -= e.weight;
            }
            ItemStack s = pick.stack.copy();
            s.stackSize = pick.min + r.nextInt(pick.max - pick.min + 1);
            chest.setInventorySlotContents(r.nextInt(chest.getSizeInventory()), s);
        }
        LootChests.register(chest); // 2.13.0: a per-player Valier Loot chest
    }

    /** 2.10.0: rolls a table into stacks (bosses' drops). */
    static List<ItemStack> roll(String table, Random r, int rolls) {
        List<ItemStack> out = new ArrayList<>();
        List<Entry> list = table(table, null);
        if (list.isEmpty()) return out;
        int total = 0;
        for (Entry e : list) total += e.weight;
        for (int i = 0; i < rolls; i++) {
            int roll = r.nextInt(total);
            Entry pick = list.get(0);
            for (Entry e : list) {
                if (roll < e.weight) {
                    pick = e;
                    break;
                }
                roll -= e.weight;
            }
            ItemStack s = pick.stack.copy();
            s.stackSize = pick.min + r.nextInt(pick.max - pick.min + 1);
            out.add(s);
        }
        return out;
    }

    /** A spawner of evolved skeletons under a cache (Galacticraft's mob, as its dungeons use). */
    static void guard(World w, int x, int y, int z) {
        if (y < 2) return;
        String mob = "Skeleton";
        try {
            Entity e = new micdoodle8.mods.galacticraft.core.entities.EntityEvolvedSkeleton(w);
            String s = EntityList.getEntityString(e);
            if (s != null) mob = s;
        } catch (Throwable ignored) {}
        w.setBlock(x, y, z, Blocks.mob_spawner, 0, 2);
        if (w.getTileEntity(x, y, z) instanceof TileEntityMobSpawner) {
            ((TileEntityMobSpawner) w.getTileEntity(x, y, z)).func_145881_a().setEntityName(mob);
        }
    }
}
