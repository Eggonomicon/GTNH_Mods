package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.BlockTankBarrel;
import com.valier.tweaks.storage.ChannelRig;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;

/** Part of {@code selftest progression}: the Ember Cokery and the Firebrick Bloomery built and fired in a real world. */
final class KilnSelfTest {

    private static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-progression".getBytes());
    private static final String CH = "selftest-kiln-";
    private static final GrandKind[] KILNS = { GrandKind.COKERY, GrandKind.BLOOM };
    private static final int OUT = TileRecipeMachine.IN;
    private final WorldServer w;
    private final int x, y, z;

    private KilnSelfTest(WorldServer w, int x, int y, int z) {
        this.w = w;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    static void run(WorldServer w, int x, int y, int z) {
        KilnSelfTest t = new KilnSelfTest(w, x + 20, y, z + 20);
        for (GrandKind k : KILNS) for (Part p : new Part[] { t::fires, t::shaft, t::tap, t::boosts, t::outlets, t::kept, t::edge, t::cost }) {
            t.clear();
            ChannelRig.clear(CH);
            try {
                p.go(k);
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] kilns", e);
                check(false, k.title + " ran without an exception (" + e + ")");
            }
        }
        t.clear();
        ChannelRig.clear(CH);
    }

    private interface Part {

        void go(GrandKind k) throws Exception;
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private void clear() {
        for (int a = -8; a < 28; a++) for (int c = -8; c < 28; c++) for (int h = y - 2; h < y + 8; h++) if (!w.isAirBlock(x + a, h, z + c)) w.setBlock(x + a, h, z + c, Blocks.air, 0, 2);
    }

    private TileGrandMachine build(GrandKind k, int facing, int tier) {
        return build(k, x, z, facing, tier);
    }

    private TileGrandMachine build(GrandKind k, int cx, int cz, int facing, int tier) {
        MachineShots.grand(w, cx, y, cz, k, facing, true);
        TileGrandMachine b = (TileGrandMachine) w.getTileEntity(cx, y, cz);
        b.owner = OWNER;
        fresh(b, tier);
        b.check();
        return b;
    }

    private static void fresh(TileGrandMachine b, int tier) {
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.eu = 0;
    }

    /** The recipe that makes an item (its first output's ore name) from the fewest things. */
    private static GTRecipe recipe(GrandKind k) {
        GTRecipe best = null;
        for (GTRecipe r : map(k).getAllRecipes()) {
            if (!r.mEnabled || r.mFakeRecipe || r.mOutputs.length == 0 || r.mOutputs[0] == null) continue;
            boolean ok = false;
            for (ItemStack s : r.mInputs) ok |= s != null && (k == GrandKind.COKERY ? s.getItem() == Items.coal && s.getItemDamage() == 0 : s.getItem() == Items.iron_ingot);
            if (ok && (best == null || r.mInputs[0].stackSize < best.mInputs[0].stackSize || r.mInputs[0].stackSize == best.mInputs[0].stackSize && r.mDuration < best.mDuration)) best = r;
        }
        return best;
    }

    private static RecipeMap<?> map(GrandKind k) {
        return GrandRecipes.map(k, 0);
    }

    private static void feed(TileGrandMachine b, GTRecipe r, int n) {
        int i = 0;
        for (ItemStack s : r.mInputs) if (s != null) {
            int left = s.stackSize * n;
            while (left > 0) {
                ItemStack p = s.copy();
                p.stackSize = Math.min(left, s.getMaxStackSize());
                left -= p.stackSize;
                b.slots[i++] = p;
            }
        }
        b.changed = true;
    }

    /** Ticks until it has made n, without a single EU. */
    private static int fire(TileGrandMachine b, long n, int most) {
        int t = 0;
        while (t < most && b.finished < n) {
            b.updateEntity();
            t++;
        }
        return t;
    }

    private static int items(TileGrandMachine b, ItemStack what) {
        int n = 0;
        for (int i = OUT; i < OUT + TileRecipeMachine.OUT; i++) if (b.slots[i] != null && TileMachine.same(b.slots[i], what)) n += b.slots[i].stackSize;
        return n;
    }

    private static int inside(TileGrandMachine b) {
        int n = 0;
        for (int i = 0; i < OUT; i++) if (b.slots[i] != null) n += b.slots[i].stackSize;
        return n;
    }

    /** Everything a recipe lists, n times, once. */
    private static boolean made(TileGrandMachine b, GTRecipe r, int n) {
        boolean ok = b.finished == n;
        for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null) {
            int got = items(b, r.mOutputs[i]), most = n * r.mOutputs[i].stackSize;
            ok &= r.getOutputChance(i) >= 10_000 ? got == most : got <= most;
        }
        for (FluidStack f : r.mFluidOutputs) ok &= f == null || GrandSaveTest.held(b, f) == n * GrandSaveTest.total(r, f);
        return ok;
    }

    private static String name(GTRecipe r) {
        StringBuilder s = new StringBuilder();
        for (ItemStack i : r.mInputs) if (i != null) s.append(i.stackSize)
            .append(' ')
            .append(i.getDisplayName())
            .append(", ");
        s.append("to ");
        for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null) s.append(r.mOutputs[i].stackSize)
            .append(' ')
            .append(r.mOutputs[i].getDisplayName())
            .append(r.getOutputChance(i) < 10_000 ? " (" + r.getOutputChance(i) / 100.0 + "%)" : "")
            .append(", ");
        for (FluidStack f : r.mFluidOutputs) if (f != null) s.append(f.amount)
            .append(" mB ")
            .append(f.getLocalizedName())
            .append(", ");
        return s + "in " + r.mDuration + " ticks";
    }

    // -------------------------------------------------------------------------------------------------------------------------

    private void fires(GrandKind k) {
        GTRecipe r = recipe(k);
        if (r == null) {
            check(false, k.title + ": GregTech has the recipe for its first job");
            return;
        }
        int all = 0, on = 0;
        for (GTRecipe q : map(k).getAllRecipes()) if (q.mEnabled && !q.mFakeRecipe) all++;
        String s = "", said = "";
        for (int f = 2; f <= 5; f++) {
            clear();
            TileGrandMachine b = build(k, f, 1);
            if (b.length != 3) {
                s += "facing " + f + " doesn't form; ";
                continue;
            }
            int n = 2 * k.each;
            feed(b, r, n);
            int t = fire(b, n, 200_000);
            if (!made(b, r, n) || inside(b) != 0 || b.eu != 0 || Math.abs(t - r.mDuration * k.time) > 2) s += "facing " + f + ": " + b.finished + " in " + t + "; ";
            on++;
            said = t + " ticks for " + n;
        }
        SelfTest.log(k.title + ": " + all + " recipes; " + name(r) + "; " + said + ", " + String.format("%.1f", 2 * k.each / k.time) + " times one of GregTech's");
        check(on == 4 && s.isEmpty(), k.title + ": " + 2 * k.each + " at once at LV in " + Math.round(100 * k.time) + "% of the time, all of it from the recipe's own fuel and no EU, each way round (" + s + ")");
        // without its fuel, and with EU offered from every side
        clear();
        TileGrandMachine b = build(k, 2, 1);
        long took = 0;
        List<int[]> ports = ports(b);
        w.setBlock(ports.get(0)[0], ports.get(0)[1], ports.get(0)[2], ModBlocks.grandHatch, BlockGrandPart.ENERGY, 3);
        b.check();
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            took += b.injectEnergyUnits(d, 32, 4);
            took += ((gregtech.api.interfaces.tileentity.IEnergyConnected) w.getTileEntity(ports.get(0)[0], ports.get(0)[1], ports.get(0)[2])).injectEnergyUnits(d, 32, 4);
        }
        s = "";
        for (int i = 0; i < r.mInputs.length; i++) if (r.mInputs[i] != null && r.mInputs.length > 1) {
            fresh(b, 1);
            feed(b, r, 2);
            int had = inside(b), kinds = 0;
            for (int q = 0; q < OUT; q++) if (b.slots[q] != null && TileMachine.same(b.slots[q], r.mInputs[i])) b.slots[q] = null;
            for (int q = 0; q < OUT; q++) if (b.slots[q] != null) kinds++;
            had = inside(b);
            b.charge = 10_000;
            b.overclock = 3;
            fire(b, 1, 400);
            if (kinds > 0 && (b.job != null || b.finished > 0 || inside(b) != had || b.charge != 10_000)) s += "without " + r.mInputs[i].getDisplayName() + "; ";
        }
        check(b.length == 3 && took == 0 && b.eu == 0 && s.isEmpty(), k.title + ": it takes no EU from any side or an energy hatch, and without one of the ingredients neither magic nor waiting starts it (" + took + " A " + s + ")");
        // more tiers
        s = "";
        for (int t = 2; t <= 5; t++) {
            fresh(b, t);
            int most = k.each * (1 + t);
            feed(b, r, most);
            b.updateEntity();
            if (b.job == null || b.job.parallel != most) s += "tier " + t + ": " + (b.job == null ? 0 : b.job.parallel) + "; ";
            b.job = null;
        }
        check(s.isEmpty(), k.title + ": " + k.each + " more at once for each better core (" + s + ")");
    }

    private List<int[]> ports(TileGrandMachine b) {
        List<int[]> l = new ArrayList<>();
        b.each((a, h, c) -> {
            if (GrandShape.port(w.getBlockMetadata(a, h, c) & 7) && w.getBlock(a, h, c) == ModBlocks.grandPart) l.add(new int[] { a, h, c });
        });
        return l;
    }

    /** Something in the shaft in the middle of a job. */
    private void shaft(GrandKind k) {
        GTRecipe r = recipe(k);
        String s = "";
        int top = k == GrandKind.COKERY ? 1 : 3;
        for (int f = 2; f <= 5; f++) for (int h = 1; h <= top; h++) for (Block in : new Block[] { Blocks.stone, Blocks.water, Blocks.torch, Blocks.fire }) {
            clear();
            TileGrandMachine b = build(k, f, 1);
            feed(b, r, 2);
            for (int i = 0; i < 50; i++) b.updateEntity();
            boolean ran = b.job != null && b.length == 3;
            int[] o = Shape.offset(f, 0, 0, 1);
            int px = b.xCoord + o[0], pz = b.zCoord + o[2];
            w.setBlock(px, y + h, pz, in, 0, 2); // no one is told
            if (w.getBlock(px, y + h, pz) != in) continue; // fire over nothing goes out at once
            for (int i = 0; i < 25; i++) b.updateEntity();
            double at = b.job == null ? -1 : b.job.done;
            for (int i = 0; i < 100; i++) b.updateEntity();
            boolean still = b.length == 0 && b.job != null && b.job.done == at;
            w.setBlock(px, y + h, pz, Blocks.air, 0, 2);
            for (int i = 0; i < 45; i++) b.updateEntity();
            boolean again = b.length == 3 && b.job != null && b.job.done > at;
            fire(b, 2, 200_000);
            if (!ran || !still || !again || !made(b, r, 2)) s += in.getUnlocalizedName() + " at " + h + " facing " + f + ": " + ran + still + again + b.finished + "; ";
        }
        check(s.isEmpty(), k.title + ": stone, water, a torch or fire anywhere in its shaft stops it within a second; cleared, it goes on within two and gives everything once (" + (s.length() > 500 ? s.substring(0, 500) : s) + ")");
    }

    private void tap(GrandKind k) {
        GTRecipe r = recipe(k);
        TileGrandMachine b = build(k, 3, 1);
        List<int[]> at = ports(b);
        String s = at.size() == 2 ? "" : at.size() + " ports; ";
        for (int[] p : at) {
            fresh(b, 1);
            feed(b, r, 2);
            for (int i = 0; i < 40; i++) b.updateEntity();
            boolean ran = b.job != null;
            w.setBlockToAir(p[0], p[1], p[2]);
            for (int i = 0; i < 60; i++) b.updateEntity();
            double done = b.job == null ? -1 : b.job.done;
            for (int i = 0; i < 60; i++) b.updateEntity();
            boolean still = b.length == 0 && b.job != null && b.job.done == done;
            w.setBlock(p[0], p[1], p[2], ModBlocks.grandHatch, BlockGrandPart.ITEM_OUT, 3); // a hatch instead
            for (int i = 0; i < 60; i++) b.updateEntity();
            boolean hatch = b.length == 3 && b.job != null && b.job.done > done;
            fire(b, 2, 200_000);
            if (!ran || !still || !hatch || !made(b, r, 2)) s += ran + " " + still + " " + hatch + " " + b.finished + "; ";
            w.setBlock(p[0], p[1], p[2], ModBlocks.grandPart, GrandShape.TAP, 3);
            b.check();
        }
        // the alarm of a maintenance hatch, when nothing more fits
        int[] p = at.get(0);
        w.setBlock(p[0], p[1], p[2], ModBlocks.grandHatch, BlockGrandPart.MAINTENANCE, 3);
        b.check();
        fresh(b, 1);
        for (int i = OUT; i < OUT + TileRecipeMachine.OUT; i++) b.slots[i] = new ItemStack(Items.stick, 64);
        feed(b, r, 2);
        for (int i = 0; i < 130; i++) b.updateEntity();
        int on = w.getBlock(p[0], p[1], p[2])
            .isProvidingWeakPower(w, p[0], p[1], p[2], 1);
        boolean waits = b.job == null && b.status == TileRecipeMachine.FULL && inside(b) == total(r, 2);
        for (int i = OUT; i < OUT + TileRecipeMachine.OUT; i++) b.slots[i] = null;
        b.changed = true;
        for (int i = 0; i < 30; i++) b.updateEntity();
        int off = w.getBlock(p[0], p[1], p[2])
            .isProvidingWeakPower(w, p[0], p[1], p[2], 1);
        check(s.isEmpty() && waits && on == 15 && off == 0, k.title + ": a rear tap taken off mid-job stops it, a hatch or the tap put back goes on with the same job; full, it uses nothing and a maintenance hatch signals (" + s + waits + on + "," + off + ")");
    }

    private static int total(GTRecipe r, int n) {
        int t = 0;
        for (ItemStack s : r.mInputs) if (s != null) t += n * s.stackSize;
        return t;
    }

    private void boosts(GrandKind k) {
        GTRecipe r = recipe(k);
        TileGrandMachine b = build(k, 2, 2);
        String s = "", said = "";
        int plain = 0;
        for (int o = 0; o < 4; o++) {
            fresh(b, 2);
            b.overclock = o;
            b.charge = o == 0 ? 0 : 150_000;
            feed(b, r, 3);
            int t = fire(b, 3, 200_000);
            if (o == 0) plain = t;
            double paid = o == 0 ? 0 : 150_000 - b.charge, want = TileGrandMachine.DRAIN[o] * 2 * t;
            said += String.format("x%d: %d ticks, %.0f charge; ", o == 0 ? 1 : TileRecipeMachine.MULT[o], t, paid);
            if (!made(b, r, 3) || o > 0 && (Math.abs(t - (double) plain / TileRecipeMachine.MULT[o]) > 2 || Math.abs(paid - want) > want * .02 + 20)) s += "x" + (o + 1) + "; ";
        }
        SelfTest.log(k.title + " at MV: " + said);
        // charge for just ten ticks, less than one tick, and more later
        fresh(b, 2);
        b.overclock = 2;
        double each = b.drain(2);
        b.charge = each * 10;
        feed(b, r, 1);
        for (int i = 0; i < 10; i++) b.updateEntity();
        double ten = b.job.done;
        boolean spent = b.charge < 1e-6;
        for (int i = 0; i < 10; i++) b.updateEntity();
        boolean slow = Math.abs(b.job.done - ten - 10) < 1e-6 && b.overclock == 2;
        b.charge = each - .5;
        for (int i = 0; i < 10; i++) b.updateEntity();
        boolean kept = b.charge == each - .5;
        b.charge = each * 5;
        double from = b.job.done;
        for (int i = 0; i < 5; i++) b.updateEntity();
        boolean fast = Math.abs(b.job.done - from - 15) < 1e-6 && b.charge < 1e-6;
        // stopped by redstone
        b.charge = 1000;
        b.redstone = 1;
        from = b.job.done;
        for (int i = 0; i < 100; i++) b.updateEntity();
        boolean held = b.charge == 1000 && b.job.done == from && b.status == TileRecipeMachine.STOPPED;
        b.redstone = 0;
        check(s.isEmpty() && Math.abs(ten - 30) < 1e-6 && spent && slow && kept && fast && held, k.title + ": x2, x3 and x4 for 2, 4 and 8 charge a tick and tier; without enough it burns on at x1 and keeps the setting, a refill speeds it up again, and stopped by redstone it spends none ("
            + s + ten + spent + slow + kept + fast + held + ")");
    }

    private void outlets(GrandKind k) {
        GTRecipe r = recipe(k);
        TileGrandMachine b = build(k, 2, 1);
        String s = "";
        if (r.mFluidOutputs.length > 0 && r.mFluidOutputs[0] != null) { // no room for its creosote
            FluidStack f = r.mFluidOutputs[0].copy();
            for (int i = 0; i < b.fluidOut.length; i++) {
                b.fluidOut[i] = i == 0 ? f.copy() : new FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, 1);
                if (i > 0) b.fluidOut[i].tag = tag(i);
            }
            b.fluidOut[0].amount = b.fluidCap() - f.amount + 1;
            feed(b, r, 2);
            for (int i = 0; i < 210; i++) b.updateEntity();
            if (b.job != null || inside(b) != total(r, 2) || b.status != TileRecipeMachine.FULL) s += "it starts without room for the fluid; ";
        }
        // all by tag: ten jobs' worth in, everything out
        fresh(b, 1);
        String sc = String.valueOf(TeamScope.of(OWNER)), in = "", out = "";
        int n = 0;
        for (ItemStack i : r.mInputs) if (i != null) {
            ChannelRig.items(w, x + 10 + n, y, z + 10, OWNER, CH + "in" + n, i.copy(), 20 * i.stackSize);
            in += (in.isEmpty() ? "" : ", ") + CH + "in" + n++;
        }
        int outs = 0;
        for (ItemStack i : r.mOutputs) if (i != null) {
            ChannelRig.items(w, x + 10 + outs, y, z + 13, OWNER, CH + "out" + outs, i.copy(), 1);
            out += (out.isEmpty() ? "" : ", ") + CH + "out" + outs++;
        }
        FluidStack f = r.mFluidOutputs.length == 0 ? null : r.mFluidOutputs[0];
        if (f != null) {
            FluidStack one = f.copy();
            one.amount = 1;
            ChannelRig.fluid(w, x + 10, y, z + 16, OWNER, CH + "fluid", one);
            b.setTag(TileRecipeMachine.TAG_FLUID_OUT, CH + "fluid");
        }
        b.setTag(TileRecipeMachine.TAG_IN, in);
        b.setTag(TileRecipeMachine.TAG_OUT, out);
        b.changed = true;
        fire(b, 20, 1_000_000);
        for (int i = 0; i < 40; i++) b.updateEntity();
        long got = ChannelRig.items(sc, CH + "out0"), wet = f == null ? 0 : ChannelRig.tank(BlockTankBarrel.FLUID, sc, CH + "fluid");
        if (b.finished != 20 || got != 1 + 20L * r.mOutputs[0].stackSize || f != null && wet != 1 + 20L * f.amount || inside(b) != 0) s += b.finished + " by tag, " + got + " and " + wet + " mB came out; ";
        check(s.isEmpty(), k.title + ": full it waits; twenty jobs fed from tagged barrels, everything sent to the barrels that hold it (" + s + ")");
        // hoppers and pipes at any of its blocks
        fresh(b, 1);
        b.setTag(TileRecipeMachine.TAG_IN, "");
        b.setTag(TileRecipeMachine.TAG_OUT, "");
        b.setTag(TileRecipeMachine.TAG_FLUID_OUT, "");
        int[] at = ports(b).get(0);
        TileMachineIO io = (TileMachineIO) w.getTileEntity(at[0], at[1], at[2]);
        ItemStack first = null;
        for (ItemStack i : r.mInputs) if (i != null && first == null) first = i.copy();
        boolean takes = io.canInsertItem(0, first, 1) && !io.canInsertItem(0, new ItemStack(Items.bone), 1);
        feed(b, r, 1);
        fire(b, 1, 200_000);
        boolean gives = b.slots[OUT] != null && io.canExtractItem(OUT, b.slots[OUT], 1) && (f == null || io.drain(ForgeDirection.UP, f.amount, false) != null && io.drain(ForgeDirection.UP, f.amount, false).amount == f.amount);
        check(takes && gives, k.title + ": pipes and hoppers feed and empty it through its blocks (" + takes + gives + ")");
    }

    private static NBTTagCompound tag(int i) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("n", i);
        return t;
    }

    private void kept(GrandKind k) {
        GTRecipe r = recipe(k);
        TileGrandMachine b = build(k, 2, 1);
        feed(b, r, 2);
        b.overclock = 1;
        b.charge = 77;
        for (int i = 0; i < 60; i++) b.updateEntity();
        NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound();
        b.writeToNBT(t);
        fresh(b, 1);
        b.readFromNBT(t);
        b.writeToNBT(u);
        fire(b, 2, 200_000);
        check(t.equals(u) && made(b, r, 2), k.title + ": saved and loaded at work it is the same, and gives everything once");
    }

    /** Its back in the next chunk, which goes away. */
    private void edge(GrandKind k) {
        GTRecipe r = recipe(k);
        String s = "";
        int tried = 0;
        for (int f = 2; f <= 5; f++) for (int far = 1; far <= 2; far++) {
            clear();
            ForgeDirection d = ForgeDirection.getOrientation(f);
            // the controller placed so that its middle (1) or its back (2) is the first row of another chunk
            int cx = x + 4, cz = z + 4, bx = (x + 12 >> 4) << 4, bz = (z + 12 >> 4) << 4;
            if (d.offsetX > 0) cx = bx + far - 1;
            if (d.offsetX < 0) cx = bx - far;
            if (d.offsetZ > 0) cz = bz + far - 1;
            if (d.offsetZ < 0) cz = bz - far;
            TileGrandMachine b = build(k, cx, cz, f, 1);
            int qx = cx - far * d.offsetX >> 4, qz = cz - far * d.offsetZ >> 4;
            feed(b, r, 2);
            for (int i = 0; i < 30; i++) b.updateEntity();
            boolean ran = b.length == 3 && b.job != null;
            if (qx == cx >> 4 && qz == cz >> 4 || !PumpSelfTest.unload(w, qx, qz)) {
                SelfTest.log("SKIPPED " + k.title + " facing " + f + " with row " + far + " over the edge: the server kept that chunk");
                continue;
            }
            tried++;
            b.checkIn = 1;
            boolean lit = true;
            for (int i = 0; i < 100; i++) {
                b.updateEntity();
                lit &= b.status == TileRecipeMachine.RUNNING;
            }
            boolean kept = b.length == 3 && !w.theChunkProviderServer.chunkExists(qx, qz);
            w.theChunkProviderServer.loadChunk(qx, qz);
            for (int i = 0; i < 60; i++) b.updateEntity();
            boolean back = b.length == 3;
            fire(b, 2, 200_000);
            if (!ran || !lit || !kept || !back || !made(b, r, 2)) s += "facing " + f + " row " + far + ": " + ran + lit + kept + back + b.finished + "; ";
        }
        if (tried > 0) check(s.isEmpty(), k.title + " over a chunk's edge, " + tried + " ways: with the other chunk gone it burns on without loading it, and gives everything once (" + s + ")");
    }

    private void cost(GrandKind k) {
        GTRecipe r = recipe(k);
        TileGrandMachine b = build(k, 2, 1);
        double[] us = new double[2];
        for (int busy = 0; busy < 2; busy++) {
            double[] t = new double[7];
            for (int n = -2; n < 7; n++) {
                fresh(b, 1);
                long t0 = 0;
                for (int i = -300; i < 10_000; i++) {
                    if (i == 0) t0 = System.nanoTime();
                    if (busy > 0 && b.job == null) {
                        for (int q = OUT; q < OUT + TileRecipeMachine.OUT; q++) b.slots[q] = null;
                        Arrays.fill(b.fluidOut, null);
                        feed(b, r, 2);
                    }
                    b.updateEntity();
                }
                if (n >= 0) t[n] = (System.nanoTime() - t0) / 1.0e7;
            }
            Arrays.sort(t);
            us[busy] = t[3];
        }
        SelfTest.log(String.format("COST %s: %.2f microseconds a tick idle, %.2f at work", k.title, us[0], us[1]));
        check(us[0] < 20 && us[1] < 20, k.title + ": under 20 microseconds a tick");
    }
}
