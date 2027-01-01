package com.valier.tweaks.storage;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;

/** 2.18.0: barrels on a channel, for other packages' self-tests. */
public final class ChannelRig {

    private ChannelRig() {}

    /** Removes channels whose name starts so (left by a run that was stopped). */
    public static void clear(String start) {
        BarrelChannels.get().channels.values()
            .removeIf(c -> c.name.startsWith(start));
        TankChannels.get().channels.values()
            .removeIf(c -> c.name.startsWith(start));
    }

    public static String items(World w, int x, int y, int z, java.util.UUID owner, String name, ItemStack what, int n) {
        w.setBlock(x, y, z, ModBlocks.barrel, 3, 3);
        TileBarrel t = (TileBarrel) w.getTileEntity(x, y, z);
        t.owner = owner;
        String scope = t.scopeOf(owner), err = BarrelChannels.get()
            .join(t, scope, name);
        if (err == null && what != null) BarrelChannels.get()
            .find(scope, name).store.insert(what, n, false);
        return err;
    }

    public static String fluid(World w, int x, int y, int z, java.util.UUID owner, String name, FluidStack f) {
        w.setBlock(x, y, z, ModBlocks.fluidBarrel, 3, 3);
        TileTankBarrel t = (TileTankBarrel) w.getTileEntity(x, y, z);
        t.owner = owner;
        String scope = t.scopeOf(owner), err = TankChannels.get()
            .join(t, scope, name);
        if (err == null && f != null) ((TileFluidBarrel) t).fill(ForgeDirection.UP, f, true);
        return err;
    }

    public static String essentia(World w, int x, int y, int z, java.util.UUID owner, String name, String aspect, int n) {
        return Essentia.put(w, x, y, z, owner, name, aspect, n);
    }

    /** By itself, so the rest works without Thaumcraft too (2.22.0). */
    private static final class Essentia {

        static String put(World w, int x, int y, int z, java.util.UUID owner, String name, String aspect, int n) {
            w.setBlock(x, y, z, ModBlocks.essentiaBarrel, 3, 3);
            TileEssentiaBarrel t = (TileEssentiaBarrel) w.getTileEntity(x, y, z);
            t.owner = owner;
            String err = TankChannels.get()
                .join(t, t.scopeOf(owner), name);
            if (err == null) t.addToContainer(thaumcraft.api.aspects.Aspect.getAspect(aspect), n);
            return err;
        }
    }

    /** 2.30.0: so much in a channel, whatever its barrels hold (what it has must be known); 0 empties it. */
    public static void set(String scope, String name, boolean fluid, long n) {
        BarrelChannels.Channel b = fluid ? null : BarrelChannels.get()
            .find(scope, name);
        TankChannels.Channel t = fluid ? TankChannels.get()
            .find(BlockTankBarrel.FLUID, scope, name) : null;
        if (b != null) {
            b.store.count = b.store.item == null ? 0 : n;
            if (n == 0) b.store.item = null;
        }
        if (t != null) {
            t.store.amount = t.store.what == null ? 0 : n;
            if (n == 0) t.store.what = null;
        }
    }

    public static long items(String scope, String name) {
        BarrelChannels.Channel c = BarrelChannels.get()
            .find(scope, name);
        return c == null ? -1 : c.store.count;
    }

    public static long tank(int kind, String scope, String name) {
        TankChannels.Channel c = TankChannels.get()
            .find(kind, scope, name);
        return c == null ? -1 : c.store.amount;
    }
}
