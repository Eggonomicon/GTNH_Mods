package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/**
 * 2.25.0, the Thaumic Essentia Smeltery: whole loads of items and fluids into essentia, whatever they are, in one go. It
 * stands in for the Large Essentia Smeltery, which takes 15,360 EU for each point and draws on an aura node besides. What
 * comes out is exactly what was in them, on magic too: more would make essentia out of nothing.
 */
final class SmelteryWork extends GrandWork {

    static final int MIN_TIER = 3, EU = 500, LOAD = 576, CAP = 1_048_576, LONG = 200;
    private final Map<Fluid, AspectList> wet = new HashMap<>();

    static ItemStack donor() {
        return MachineProfile.gregTech() && Loader.isModLoaded("Thaumcraft") ? goodgenerator.loader.Loaders.LES : null;
    }

    static boolean available() {
        return donor() != null;
    }

    /** Essentia a tick. */
    static double rate(int tier) {
        return 12 * Math.pow(4, tier - MIN_TIER);
    }

    /** What a bucket of it holds: its block's. */
    private AspectList of(Fluid f) {
        AspectList l = wet.get(f);
        if (l != null) return l;
        Block b = f == null ? null : f.getBlock();
        if (b != null && Item.getItemFromBlock(b) != null) l = SoloThaum.Transposer.of(new ItemStack(b));
        if (l == null) l = new AspectList();
        wet.put(f, l);
        return l;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && s.getItem() != null && SoloThaum.Transposer.sum(SoloThaum.Transposer.aspects(s)) > 0;
    }

    @Override
    boolean takes(Fluid f) {
        return SoloThaum.Transposer.sum(of(f)) > 0;
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) return "Core: HV or higher";
        return String.format("Up to %,.0f essentia a second. Holds %,d", rate(m.tier()) * 20, m.essentiaHeld());
    }

    private static int add(Map<String, Integer> all, AspectList l, int n) {
        for (Aspect a : l.getAspects()) if (a != null) all.merge(a.getTag(), l.getAmount(a) * n, Integer::sum);
        return n;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        double rate = rate(m.tier());
        int room = CAP - m.essentiaHeld(), most = (int) Math.min(room, rate * LONG), sum = 0, load = 0;
        boolean full = false;
        Map<String, Integer> all = new HashMap<>();
        for (int i = 0; i < TileRecipeMachine.IN && load < LOAD; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            AspectList l = SoloThaum.Transposer.aspects(s);
            int each = SoloThaum.Transposer.sum(l);
            if (each <= 0) continue;
            int n = Math.min(Math.min(s.stackSize, LOAD - load), (most - sum) / each);
            if (n < 1 && load == 0 && each <= room) n = 1; // one that takes longer
            if (n < 1) {
                full |= each > room;
                continue;
            }
            load += add(all, l, n);
            sum += n * each;
            s.stackSize -= n;
        }
        for (int i = 0; i < m.fluidIn.length && load < LOAD; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null) continue;
            AspectList l = of(f.getFluid());
            int each = SoloThaum.Transposer.sum(l);
            if (each <= 0) continue;
            int n = Math.min(Math.min(f.amount / 1000, LOAD - load), (most - sum) / each);
            if (n < 1) {
                full |= each > room;
                continue;
            }
            load += add(all, l, n);
            sum += n * each;
            f.amount -= n * 1000;
        }
        if (load == 0) {
            if (full) m.why = TileRecipeMachine.FULL;
            return null;
        }
        tidy(m);
        m.why = 0;
        TileRecipeMachine.Job j = job(m, new ArrayList<>(), load, 1, 1);
        j.total = Math.max(2, Math.ceil(sum / rate));
        j.power = (double) EU * sum / j.total;
        j.eut = (int) Math.max(1, Math.ceil(j.power / load));
        j.extra = new NBTTagCompound();
        for (Map.Entry<String, Integer> e : all.entrySet()) j.extra.setInteger(e.getKey(), e.getValue());
        return j;
    }

    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        if (j.extra == null) return;
        for (Object o : j.extra.func_150296_c()) m.essentia.merge((String) o, j.extra.getInteger((String) o), Integer::sum);
    }
}
