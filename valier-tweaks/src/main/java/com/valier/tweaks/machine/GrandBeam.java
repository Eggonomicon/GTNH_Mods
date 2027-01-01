package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import gregtech.api.util.GTRecipe;
import gtnhlanth.api.recipe.LanthanidesRecipeMaps;
import gtnhlanth.common.tileentity.recipe.beamline.TargetChamberMetadata;

/**
 * 2.22.0: a whole beam line (source, accelerator, synchrotron and target chamber) in one machine: it makes the beam a mask
 * needs by itself, with the 60 particles a pulse of GregTech's best source. GregTech's recipes are for all of a mask's uses
 * at once, more than fits in here, so it works wafer by wafer and remembers what is left of a mask.
 */
final class GrandBeam extends SoloWork {

    static final int RATE = 60;

    /** One use of a mask. */
    static final class Shot {

        ItemStack mask, wafer, out;
        int uses, eut;
        double ticks;
    }

    private List<Shot> all;

    List<Shot> all() {
        if (all == null || all.isEmpty()) {
            all = new ArrayList<>();
            for (GTRecipe r : LanthanidesRecipeMaps.targetChamberRecipes.getAllRecipes()) {
                TargetChamberMetadata d = r.getMetadata(LanthanidesRecipeMaps.TARGET_CHAMBER_METADATA);
                if (d == null || d.focusItem == null || r.mOutputs.length == 0 || r.mOutputs[0] == null) continue;
                for (ItemStack s : r.mInputs) if (s != null && s.getItem() != d.focusItem.getItem()) {
                    int n = gcd(s.stackSize, r.mOutputs[0].stackSize);
                    Shot q = new Shot();
                    q.mask = d.focusItem;
                    q.wafer = GrandWork.times(s, s.stackSize / n);
                    q.out = GrandWork.times(r.mOutputs[0], r.mOutputs[0].stackSize / n);
                    q.uses = n;
                    q.eut = r.mEUt;
                    q.ticks = (double) d.amount / n / RATE * 100;
                    all.add(q);
                }
            }
        }
        return all;
    }

    private static int gcd(int a, int b) {
        return b == 0 ? Math.max(1, a) : gcd(b, a % b);
    }

    private static String name(ItemStack mask) {
        return Item.itemRegistry.getNameForObject(mask.getItem()) + ":" + mask.getItemDamage();
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        for (Shot q : all()) if (TileMachine.same(q.mask, s) || TileMachine.same(q.wafer, s)) return true;
        return false;
    }

    @Override
    boolean draws() {
        return true;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        NBTTagCompound left = ((TileGrandMachine) m).own;
        boolean wafers = false;
        for (Shot q : all()) {
            int have = GrandWork.has(m, q.wafer) / q.wafer.stackSize;
            if (have == 0) continue;
            wafers = true;
            String k = name(q.mask);
            long may = left.getInteger(k) + (long) GrandWork.has(m, q.mask) * q.uses;
            if (may == 0) continue;
            if (q.eut > m.volts()) {
                m.why = TileSoloMachine.BETTER_CORE;
                continue;
            }
            int p = m.atOnce(q.eut, 1, (int) Math.min(m.parallel(), Math.min(have, may)));
            while (p > 0 && !m.fits(new ItemStack[] { q.out }, null, p)) p--;
            if (p <= 0) {
                m.why = TileRecipeMachine.FULL;
                continue;
            }
            int n = left.getInteger(k);
            while (n < p) {
                GrandWork.use(m, q.mask, 1);
                n += q.uses;
            }
            if (n > p) left.setInteger(k, n - p);
            else left.removeTag(k);
            GrandWork.use(m, q.wafer, p * q.wafer.stackSize);
            m.why = 0;
            return job(m, Collections.singletonList(GrandWork.times(q.out, q.out.stackSize * p)), p, q.eut, Math.max(1, (int) Math.round(q.ticks)));
        }
        if (wafers && m.why == 0) m.why = TileSoloMachine.LACKS;
        return null;
    }

    @Override
    String note(TileSoloMachine m) {
        NBTTagCompound left = ((TileGrandMachine) m).own;
        int n = 0;
        for (Object k : left.func_150296_c()) n += left.getInteger((String) k);
        return n > 0 ? "Masks in use: good for " + n + " more" : "Needs wafers and a mask to print";
    }

    @Override
    String[] pages() {
        return new String[] { LanthanidesRecipeMaps.targetChamberRecipes.unlocalizedName };
    }
}
