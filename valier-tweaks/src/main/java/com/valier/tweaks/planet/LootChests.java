package com.valier.tweaks.planet;

import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;

import com.valier.loot.LootData;

import cpw.mods.fml.common.Loader;

/**
 * 2.13.0: every chest our planet and moon generation fills (ruins, caches, vault rooms, treasure) is a Valier Loot
 * chest: each player gets their own copy of its loot. Uses Valier Loot's own registry; nothing when it isn't loaded.
 */
public final class LootChests {

    private static Boolean on;

    private LootChests() {}

    public static boolean on() {
        if (on == null) on = Loader.isModLoaded("valierloot");
        return on;
    }

    /** Registers a filled chest with Valier Loot; it locks the loot away the first time a player opens it. */
    static void register(TileEntityChest chest) {
        World w = chest.getWorldObj();
        if (w == null || w.isRemote || !on()) return;
        Hook.add(w, chest.xCoord, chest.yCoord, chest.zCoord);
    }

    /** Whether Valier Loot knows the chest at x, y, z as loot (pending or opened). */
    public static boolean isLoot(World w, int x, int y, int z) {
        return on() && Hook.isLoot(w, x, y, z);
    }

    /** The stacks a chest holds, or its loot template once Valier Loot has locked it away. */
    public static int stacks(World w, int x, int y, int z) {
        int n = 0;
        if (w.getTileEntity(x, y, z) instanceof TileEntityChest) {
            TileEntityChest c = (TileEntityChest) w.getTileEntity(x, y, z);
            for (int s = 0; s < c.getSizeInventory(); s++) if (c.getStackInSlot(s) != null) n++;
        }
        return on() ? n + Hook.template(w, x, y, z) : n;
    }

    /** Kept apart so nothing of Valier Loot's loads when it is not installed. */
    private static final class Hook {

        static void add(World w, int x, int y, int z) {
            LootData.get(w)
                .addPending(LootData.pack(x, y, z));
        }

        static boolean isLoot(World w, int x, int y, int z) {
            return LootData.get(w)
                .isLoot(LootData.pack(x, y, z));
        }

        static int template(World w, int x, int y, int z) {
            LootData.LootChest c = LootData.get(w)
                .getOpened(LootData.pack(x, y, z));
            return c == null ? 0 : c.templateStacks();
        }
    }
}
