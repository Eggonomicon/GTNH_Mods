package com.valier.tweaks.machine;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;

/**
 * 2.22.0, opt-in: {@code selftest grandsave} leaves Basins and Fractionators in the world, each in the middle of a job,
 * and writes down what they hold; after a restart, with this or a newer jar, {@code selftest grandload} finds the same
 * and lets them finish. {@code selftest grandcost} times them idle and at work, to compare two jars.
 */
public final class GrandSaveTest {

    private static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-grand".getBytes());
    private static final GrandKind[] KINDS = { GrandKind.BASIN, GrandKind.FRACTIONATOR };
    static final int X = (SelfTest.CX + 110) << 4, Z = (SelfTest.CZ + 60) << 4, Y = 150, APART = 24;
    private final WorldServer world = DimensionManager.getWorld(0);
    private final String step;
    private int ticks;

    private GrandSaveTest(String step) {
        this.step = step;
    }

    public static boolean start(String step) {
        if (!"grandsave".equals(step) && !"grandload".equals(step) && !"grandcost".equals(step)) return false;
        GrandSaveTest t = new GrandSaveTest(step);
        t.keep();
        FMLCommonHandler.instance()
            .bus()
            .register(t);
        return true;
    }

    private void keep() {
        SelfTest.keepLoaded(world, (X >> 4) - 1, (Z >> 4) - 1, (X >> 4) + 13, (Z >> 4) + 4);
    }

    private static File file() {
        return new File("logs/grandsave.txt");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        keep();
        if (++ticks < 40) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            if ("grandsave".equals(step)) save();
            else if ("grandload".equals(step)) load();
            else cost();
        } catch (Throwable t) {
            com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] " + step + " threw", t);
            SelfTest.check(false, step + " ran without an exception (" + t + ")");
        }
        SelfTest.summary();
    }

    private void clear() {
        for (int x = X - 10; x < X + 200; x++) for (int z = Z - 10; z < Z + 40; z++) for (int h = Y - 2; h < Y + 12; h++) if (!world.isAirBlock(x, h, z)) world.setBlock(x, h, z, Blocks.air, 0, 2);
    }

    /** A recipe with nothing left to luck, cheap enough for all of them at HV, and long enough to be caught at it. */
    static GTRecipe sure(GrandKind k) {
        RecipeMap<?> map = k == GrandKind.BASIN ? gregtech.api.recipe.RecipeMaps.multiblockChemicalReactorRecipes : GrandRecipes.map(k, 0);
        for (GTRecipe r : map.getAllRecipes()) {
            boolean ok = r.mEnabled && !r.mFakeRecipe && r.mEUt > 0 && r.mEUt <= 120 && r.mDuration >= 60 && r.mDuration <= 2000 && r.mSpecialItems == null && r.mInputs.length <= 1
                && r.mFluidInputs.length >= 1 && r.mFluidInputs.length <= 4 && r.mFluidOutputs.length >= 1 && r.mFluidOutputs.length <= TileGrandMachine.TANKS_OUT && r.mOutputs.length == 0
                && r.mSpecialValue > -100;
            for (ItemStack s : r.mInputs) ok &= s != null && SoloSelfTest.circuit(s);
            for (FluidStack f : r.mFluidInputs) ok &= f != null && f.amount > 0 && f.amount <= 8000;
            for (int i = 0; ok && i < r.mFluidOutputs.length; i++) ok &= r.mFluidOutputs[i] != null && r.getFluidOutputChance(i) >= 10_000;
            if (ok) return r;
        }
        return null;
    }

    static void feed(TileGrandMachine b, GTRecipe r, int n) {
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, 3);
        for (ItemStack s : r.mInputs) b.circuit = s.getItemDamage();
        for (int i = 0; i < r.mFluidInputs.length; i++) {
            b.fluidIn[i] = r.mFluidInputs[i].copy();
            b.fluidIn[i].amount *= n;
        }
        b.changed = true;
    }

    private TileGrandMachine build(int n, GrandKind k, int facing, boolean hatches) {
        int x = X + n % 8 * APART, z = Z + n / 8 * APART;
        MachineShots.grand(world, x, Y, z, k, facing, true);
        TileGrandMachine b = (TileGrandMachine) world.getTileEntity(x, Y, z);
        b.owner = OWNER;
        b.check();
        if (hatches) {
            List<int[]> at = new ArrayList<>();
            b.each((a, h, c) -> {
                if (world.getBlock(a, h, c) == ModBlocks.grandPart && (world.getBlockMetadata(a, h, c) & 7) == GrandShape.SERVICE) at.add(new int[] { a, h, c });
            });
            world.setBlock(at.get(0)[0], at.get(0)[1], at.get(0)[2], ModBlocks.grandHatch, BlockGrandPart.ENERGY, 3);
            world.setBlock(at.get(1)[0], at.get(1)[1], at.get(1)[2], ModBlocks.grandHatch, BlockGrandPart.FLUID_OUT, 3);
            b.check();
        }
        return b;
    }

    private void save() throws Exception {
        clear();
        List<String> lines = new ArrayList<>();
        int n = 0, ok = 0;
        for (GrandKind k : KINDS) {
            GTRecipe r = sure(k);
            SelfTest.log(k.title + ": " + (r == null ? "no recipe" : r.mFluidInputs[0].amount + " mB of " + r.mFluidInputs[0].getLocalizedName() + ", " + r.mEUt + " EU/t, " + r.mDuration + " ticks"));
            for (int f = 2; f <= 5; f++) for (int h = 0; h < 2; h++, n++) {
                TileGrandMachine b = build(n, k, f, h > 0);
                feed(b, r, 20);
                for (int i = 0; i < 9; i++) b.updateEntity();
                b.redstone = 1; // it stands still until it is let go
                b.updateEntity();
                boolean good = b.length == k.shape.min() && b.job != null && b.job.parallel == 20 && b.job.done > 0;
                if (good) ok++;
                else SelfTest.log("not at work: " + k + " facing " + f + " hatches " + h + " length " + b.length + " status " + b.status + " job " + (b.job == null ? "none" : b.job.parallel));
                NBTTagCompound t = new NBTTagCompound();
                b.writeToNBT(t);
                lines.add(b.xCoord + " " + b.zCoord + " " + t);
            }
        }
        Files.write(file().toPath(), lines, StandardCharsets.UTF_8);
        SelfTest.check(ok == 16, "16 machines (2 kinds, 4 facings, with and without hatches) left at work in the world (" + ok + ")");
    }

    private void load() throws Exception {
        int same = 0, done = 0, whole = 0;
        String bad = "";
        for (String l : Files.readAllLines(file().toPath(), StandardCharsets.UTF_8)) {
            String[] p = l.split(" ", 3);
            TileEntity te = world.getTileEntity(Integer.parseInt(p[0]), Y, Integer.parseInt(p[1]));
            if (!(te instanceof TileGrandMachine)) {
                bad += "nothing at " + p[0] + " " + p[1] + "; ";
                continue;
            }
            TileGrandMachine b = (TileGrandMachine) te;
            NBTTagCompound t = new NBTTagCompound();
            b.writeToNBT(t);
            if (t.toString()
                .equals(p[2])) same++;
            else bad += "was " + p[2] + " is " + t + "; ";
            b.check();
            if (b.length == b.kind().shape.min() && b.parallel() == b.kind().each * 4) whole++;
            GTRecipe r = sure(b.kind());
            b.redstone = 0;
            for (int i = 0; i < 20_000 && b.job != null; i++) {
                b.eu = b.euCap();
                b.updateEntity();
            }
            boolean ok = b.finished == 20 && b.job == null;
            for (FluidStack f : b.fluidIn) ok &= f == null;
            for (FluidStack f : r.mFluidOutputs) ok &= held(b, f) == 20 * total(r, f);
            if (ok) done++;
            else bad += b.kind() + " made " + b.finished + "; ";
        }
        SelfTest.check(same == 16, "all 16 hold just what they held before the restart (" + same + ") (" + (bad.length() > 900 ? bad.substring(0, 900) : bad) + ")");
        SelfTest.check(whole == 16, "each is still whole, at its first size and 32 or 80 at once at HV (" + whole + ")");
        SelfTest.check(done == 16, "each finishes its job: 20 recipes, every output once, nothing left over (" + done + ")");
        clear();
    }

    static int held(TileGrandMachine b, FluidStack f) {
        int n = 0;
        for (FluidStack q : b.fluidOut) if (q != null && q.isFluidEqual(f)) n += q.amount;
        return n;
    }

    static int total(GTRecipe r, FluidStack f) {
        int n = 0;
        for (FluidStack q : r.mFluidOutputs) if (q.isFluidEqual(f)) n += q.amount;
        return n;
    }

    /** {idle, at work} microseconds a tick: the middle of seven runs. */
    static double[] time(TileGrandMachine b, GTRecipe r) {
        double[][] all = new double[2][7];
        for (int run = -2; run < 7; run++) for (int busy = 0; busy < 2; busy++) {
            SoloSelfTest.fresh(b);
            SoloSelfTest.tier(b, 3);
            long t0 = 0;
            for (int i = -200; i < 8000; i++) {
                if (i == 0) t0 = System.nanoTime();
                b.eu = b.euCap();
                if (busy > 0 && b.job == null) {
                    feed(b, r, b.parallel());
                    b.fluidOut[0] = null;
                }
                b.updateEntity();
            }
            if (run >= 0) all[busy][run] = (System.nanoTime() - t0) / 8.0e6;
        }
        java.util.Arrays.sort(all[0]);
        java.util.Arrays.sort(all[1]);
        return new double[] { all[0][3], all[1][3] };
    }

    private void cost() {
        clear();
        for (GrandKind k : KINDS) {
            TileGrandMachine b = build(0, k, 2, false);
            double[] t = time(b, sure(k));
            SelfTest.log(String.format("COST %s: %.2f microseconds a tick idle, %.2f at work", k.title, t[0], t[1]));
            SelfTest.check(t[0] < 50 && t[1] < 200, k.title + " was timed");
            clear();
        }
    }
}
