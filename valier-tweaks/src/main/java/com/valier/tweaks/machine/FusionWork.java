package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import goodgenerator.util.ItemRefer;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.objects.overclockdescriber.FusionOverclockDescriber;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.AdvancedFusionOverclockDescriber;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.OverclockCalculator;
import gtPlusPlus.core.block.ModBlocks;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;

/** A continuously fired fusion ring. Real EU ignites and sustains it. Only speed takes magic. */
final class FusionWork extends SoloWork {
    private static final long[] IGNITION = {
        0L, 160_000_000L, 320_000_000L, 640_000_000L, 5_120_000_000L, 20_480_000_000L
    };
    private static final String BANK = "FusionCapacitor";
    /** Its time and so its EU beside GregTech's. */
    private static final double FASTER = .75;
    private static final ItemStack[] EMPTY = new ItemStack[0];
    private static final int[][] SOCKETS = sockets();

    /** 2.25.0: with a Compact Fusion Computer in it: fusions at once for each step its start energy lies below its mark's.
     *  GregTech's does 64, in the time and for the EU {@link #FASTER} counts from. */
    static final int COMPACT = 96;

    @Override boolean ticks() { return true; }
    @Override String[] pages() { return new String[] { RecipeMaps.fusionRecipes.unlocalizedName }; }
    @Override boolean takes(Fluid f) { return f != null && RecipeMaps.fusionRecipes.containsInput(f); }
    @Override boolean takes(ItemStack[] make, int mode, ItemStack s) { return slot(0, s); }

    static boolean slot(int index, ItemStack s) {
        return index == 0 && s != null && s.stackSize == 1 && (mark(s) > 1 || compact(s));
    }

    // The MK I computer was consumed in construction. Higher marks keep their actual computer installed.
    private static int mark(ItemStack s) {
        if (s == null) return 1;
        if (s.stackSize != 1) return 0;
        if (compact(s)) for (int i = 1; i <= 5; i++) if (TileMachine.same(s, large(i))) return i;
        if (ItemList.FusionComputer_ZPMV.hasBeenSet() && TileMachine.same(s, ItemList.FusionComputer_ZPMV.get(1))) return 2;
        if (ItemList.FusionComputer_UV.hasBeenSet() && TileMachine.same(s, ItemList.FusionComputer_UV.get(1))) return 3;
        if (GregtechItemList.FusionComputer_UV2.hasBeenSet()
            && TileMachine.same(s, GregtechItemList.FusionComputer_UV2.get(1))) return 4;
        if (GregtechItemList.FusionComputer_UV3.hasBeenSet()
            && TileMachine.same(s, GregtechItemList.FusionComputer_UV3.get(1))) return 5;
        return 0;
    }

    static ItemStack large(int mk) {
        ItemRefer r = mk == 1 ? ItemRefer.Compact_Fusion_MK1 : mk == 2 ? ItemRefer.Compact_Fusion_MK2 : mk == 3 ? ItemRefer.Compact_Fusion_MK3
            : mk == 4 ? ItemRefer.Compact_Fusion_MK4 : ItemRefer.Compact_Fusion_MK5;
        return r.get(1);
    }

    static boolean compact(ItemStack s) {
        if (s == null || !Loader.isModLoaded("GoodGenerator")) return false;
        for (int i = 1; i <= 5; i++) if (TileMachine.same(s, large(i))) return true;
        return false;
    }

    /** How many fusions a compact computer of that mark does at once. */
    static int lanes(int mk, long start) {
        int low = 1;
        while (low < mk && start >= IGNITION[low]) low++;
        return COMPACT * (mk - low + 1);
    }

    private static long limit(int mk, int hatches) {
        long room = mk < 4 ? 3000L * mk : mk == 4 ? 80_000L : 320_000L;
        return (IGNITION[mk] + room) * hatches / 16;
    }

    @Override String note(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        int mk = mark(m.slots[0]);
        int h = m.amps() / TileGrandMachine.AMPS - 1;
        if (mk == 0) return "Put a fusion computer in slot 1";
        if (h < 1 || h > 16) return "Fit 1 to 16 energy hatches";
        Live state = m.live instanceof Live ? (Live) m.live : null;
        long target = state != null && state.pulse != null ? state.pulse.start : limit(mk, h);
        return (compact(m.slots[0]) ? "Compact mark " : "Mark ") + mk + (state != null && state.pulse != null && state.pulse.lanes > 1 ? ", " + state.pulse.lanes + " at once" : "") + ", " + m.own.getLong(BANK) / 1_000_000 + " of " + target / 1_000_000 + "M EU";
    }

    /** Two complete decks and two concentric square windings. Shape heights are one-based. */
    private static int[][] sockets() {
        int[][] result = new int[130][];
        int i = 0;
        for (int h = 2; h <= 4; h++) for (int d = 1; d <= 7; d++) for (int a = -3; a <= 3; a++) {
            int radius = Math.max(Math.abs(a), Math.abs(d - 4));
            if (h != 3 || radius == 1 || radius == 3) result[i++] = new int[] { a, h, d };
        }
        if (i != result.length) throw new AssertionError("Fusion ring");
        return result;
    }

    private static final class Live {
        int mk, facing, checked, state;
        Pulse pulse;
        boolean hot;
        int finishedAt;
        TileRecipeMachine.Job verified;

        // 0 is a real fault, -1 a missing chunk. Never force a load or pay into an unchecked ring.
        int socket(TileGrandMachine m, int i) {
            int[] s = SOCKETS[i];
            int[] o = Shape.offset(m.facing, s[0], s[1], s[2]);
            World w = m.getWorldObj();
            int x = m.xCoord + o[0], y = m.yCoord + o[1], z = m.zCoord + o[2];
            if (!w.blockExists(x, y, z)) return -1;
            Block b = w.getBlock(x, y, z);
            if (b == null) return 0;
            int meta = w.getBlockMetadata(x, y, z);
            boolean coil = s[1] == 3;
            boolean match;
            switch (mk) {
                case 1: match = b == GregTechAPI.sBlockCasings1 && meta == (coil ? 15 : 6); break;
                case 2: match = b == GregTechAPI.sBlockCasings4 && meta == (coil ? 7 : 6); break;
                case 3: match = b == GregTechAPI.sBlockCasings4 && meta == (coil ? 7 : 8); break;
                case 4: match = b == ModBlocks.blockCasings3Misc && meta == (coil ? 13 : 12); break;
                case 5: match = b == ModBlocks.blockCasings6Misc && meta == (coil ? 1 : 0); break;
                default: return 0;
            }
            return match ? 1 : 0;
        }

        int ring(TileGrandMachine m, int tier, boolean full) {
            int age = m.clock - checked;
            if (tier == mk && m.facing == facing && age >= 0 && (age == 0 || !full && age < (state == 1 ? 40 : 10))) return state;
            checked = m.clock;
            facing = m.facing;
            mk = tier;
            for (int i = 0; i < SOCKETS.length; i++) {
                state = socket(m, i);
                if (state != 1) break;
            }
            return state;
        }
    }

    private static boolean same(FluidStack a, FluidStack b) {
        return a != null && b != null && a.amount == b.amount && a.isFluidEqual(b);
    }

    private static final class Pulse {
        final int mk, times, lanes;
        final double perTick;
        final double ticks;
        final long start;
        final GTRecipe row;
        final FluidStack a, b, product;

        Pulse(int mk, GTRecipe r, long start, double draw, double ticks, int times, int lanes) {
            this.mk = mk;
            this.start = start;
            this.row = r;
            this.perTick = draw * lanes;
            this.lanes = lanes;
            this.ticks = ticks * times;
            this.times = times;
            a = r.mFluidInputs[0].copy();
            b = r.mFluidInputs[1].copy();
            product = r.mFluidOutputs[0].copy();
            a.amount *= times * lanes;
            b.amount *= times * lanes;
            product.amount *= times * lanes;
        }

        boolean fuels(TileGrandMachine m) {
            long x = 0, y = 0;
            for (int i = 0; i < m.fluidIn.length; i++) {
                FluidStack t = m.fluidIn[i];
                if (t == null) continue;
                if (t.amount <= 0) return false;
                for (int k = 0; k < i; k++) if (m.fluidIn[k] == t) return false;
                if (a.isFluidEqual(t)) x += t.amount;
                else if (b.isFluidEqual(t)) y += t.amount;
            }
            return x >= a.amount && y >= b.amount;
        }

        boolean fits(TileGrandMachine m) {
            return m.add(m.fluidOut, product, product.amount, false) == product.amount;
        }

        TileRecipeMachine.Job begin() {
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = EMPTY;
            j.chance = new int[0];
            j.fluid = new FluidStack[] { product.copy() };
            j.fluidChance = new int[] { 10000 };
            j.parallel = 1;
            j.eut = eut();
            j.power = perTick;
            j.total = ticks;
            j.extra = new NBTTagCompound();
            j.extra.setInteger("FusionMark", mk);
            j.extra.setLong("FusionStart", start);
            j.extra.setInteger("Pulses", times);
            if (lanes > 1) j.extra.setInteger("Lanes", lanes);
            j.extra.setTag("FuelA", a.writeToNBT(new NBTTagCompound()));
            j.extra.setTag("FuelB", b.writeToNBT(new NBTTagCompound()));
            return j;
        }

        int eut() {
            return (int) Math.min(Integer.MAX_VALUE, perTick);
        }

        boolean resumes(TileRecipeMachine.Job j) {
            NBTTagCompound n = j.extra;
            return n != null && n.getInteger("FusionMark") == mk && n.getLong("FusionStart") == start
                && j.eut == eut() && Math.max(1, n.getInteger("Lanes")) == lanes && j.power == perTick && j.total == ticks && j.done > 0 && j.done < j.total
                && j.parallel == 1 && j.out.length == 0 && j.fluid.length == 1 && same(product, j.fluid[0])
                && j.fluidChance.length == 1 && j.fluidChance[0] == 10000
                && same(a, FluidStack.loadFluidStackFromNBT(n.getCompoundTag("FuelA")))
                && same(b, FluidStack.loadFluidStackFromNBT(n.getCompoundTag("FuelB")));
        }
    }

    /** @param times how many pulses in one job, 0 for as many as make it a longer one */
    private static Pulse lookup(TileGrandMachine m, int mk, int times, int lanes) {
        FluidStack[] tanks = SteamRecipes.fluids(m);
        if (tanks.length < 2) return null;
        long voltage = ItemVoltageCore.volts(mk + 5);
        GTRecipe r = RecipeMaps.fusionRecipes.findRecipeQuery().items(EMPTY).fluids(tanks).voltage(voltage).find();
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mNeedsEmptyOutput || r.mSpecialItems != null
            || r.mInputs.length != 0 || r.mOutputs.length != 0 || r.mFluidInputs.length != 2
            || r.mFluidOutputs.length != 1 || r.mDuration < 1 || r.mEUt < 1 || r.mEUt > voltage
            || r.getFluidInputChance(0) != 10000 || r.getFluidInputChance(1) != 10000
            || r.getFluidOutputChance(0) != 10000) return null;
        FluidStack a = r.mFluidInputs[0], b = r.mFluidInputs[1], out = r.mFluidOutputs[0];
        if (a == null || b == null || out == null || a.amount <= 0 || b.amount <= 0 || out.amount <= 0
            || a.getFluid() == null || b.getFluid() == null || out.getFluid() == null || a.isFluidEqual(b)
            || !(r.maxParallelCalculatedByInputs(1, tanks, EMPTY) >= 1.0)) return null;
        if (r.getMetadata(GTRecipeConstants.RESEARCH_ITEM) != null || r.getMetadata(GTRecipeConstants.SCANNING) != null
            || r.getMetadata(GTRecipeConstants.RESEARCH_STATION_DATA) != null
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.LOW_GRAVITY))
            || Boolean.TRUE.equals(r.getMetadata(GTRecipeConstants.CLEANROOM))
            || SoloRecipes.refuses(m, r) != 0) return null;
        long start = r.getMetadataOrDefault(GTRecipeConstants.FUSION_THRESHOLD, 0L);
        if (start <= 0 || start > IGNITION[mk]) return null;
        FusionOverclockDescriber desc = mk <= 3 ? new FusionOverclockDescriber((byte) (mk + 5), IGNITION[mk])
            : new AdvancedFusionOverclockDescriber((byte) (mk + 5), IGNITION[mk]);
        if (!desc.canHandle(r)) return null;
        OverclockCalculator oc = desc.createCalculator(new OverclockCalculator().setRecipeEUt(r.mEUt)
            .setDuration(r.mDuration).setEUt(voltage).setAmperage(1).setAmperageOC(false).setUnlimitedTierSkips(), r)
            .calculate();
        long draw = oc.getConsumption();
        if (draw < 1 || draw > voltage || oc.getDuration() < 1) return null;
        double time = FASTER * oc.getDuration();
        if (times <= 0) {
            lanes = 1;
            if (compact(m.slots[0])) {
                lanes = (int) Math.max(1, Math.min(lanes(mk, start), m.amps() * (double) m.volts() / draw));
                lanes = (int) Math.max(1, Math.min(lanes, r.maxParallelCalculatedByInputs(lanes, tanks, EMPTY)));
                while (lanes > 1 && m.add(m.fluidOut, out, out.amount * lanes, false) != out.amount * lanes) lanes = lanes * 3 / 4;
            }
            times = (int) Math.max(1, Math.min(Math.ceil(TileSoloMachine.BATCH / time), r.maxParallelCalculatedByInputs(1_000 * lanes, tanks, EMPTY) / lanes));
            while (times > 1 && m.add(m.fluidOut, out, out.amount * times * lanes, false) != out.amount * times * lanes) times--;
        }
        return new Pulse(mk, r, start, draw, time, times, Math.max(1, lanes));
    }

    /** A cold restart costs full ignition. Unspent capacitor EU and real unconverted fuel remain. */
    static void quench(TileGrandMachine m) {
        Live f = m.live instanceof Live ? (Live) m.live : null;
        if (f != null) {
            f.hot = false;
            f.verified = null;
            f.pulse = null;
        }
        m.used = m.level = 0;
        if (m.job != null) {
            m.job = null;
            m.changed = true;
            m.saveSoon();
        }
    }

    private static void fail(TileGrandMachine m, int status) {
        quench(m);
        m.status = status;
    }

    private static void drain(TileGrandMachine m, FluidStack cost) {
        int left = cost.amount;
        for (int i = 0; i < m.fluidIn.length && left > 0; i++) {
            FluidStack t = m.fluidIn[i];
            if (t == null || !cost.isFluidEqual(t)) continue;
            int n = Math.min(t.amount, left);
            t.amount -= n;
            left -= n;
            if (t.amount == 0) m.fluidIn[i] = null;
        }
    }

    @Override void tick(TileSoloMachine base) {
        TileGrandMachine m = (TileGrandMachine) base;
        m.level = 0;
        m.used = 0;
        if (m.kind() != GrandKind.FUSION || m.getWorldObj() == null || m.getWorldObj().isRemote) return;
        if (!m.allowed() || m.length != 9 || m.mode != 0 || m.circuit != 0 || m.parallel() != 1) {
            fail(m, TileRecipeMachine.STOPPED);
            return;
        }
        Live f = m.live instanceof Live ? (Live) m.live : new Live();
        m.live = f;
        if (f.pulse == null && m.job == null && !m.changed && m.clock % 20 != 0) return;
        m.changed = false;
        int mk = mark(m.slots[0]);
        int h = m.amps() / TileGrandMachine.AMPS - 1;
        if (mk == 0 || h < 1 || h > 16) {
            fail(m, TileSoloMachine.LACKS);
            return;
        }
        if (m.tier() < mk + 5) {
            fail(m, TileSoloMachine.BETTER_CORE);
            return;
        }

        boolean continuous = f.hot && m.clock == f.finishedAt + 1 && f.pulse != null && f.pulse.mk == mk;
        // tanks and room: at the start, every second and near the end
        boolean look = m.job == null || f.verified != m.job || m.clock % 20 == 0 || m.job.total - m.job.done <= 5;
        if (f.hot || f.pulse == null || f.pulse.mk != mk || look && !f.pulse.fuels(m)) {
            if (m.job != null && f.verified != null) {
                fail(m, TileSoloMachine.LACKS);
                return;
            }
            GTRecipe before = f.pulse == null ? null : f.pulse.row;
            f.pulse = lookup(m, mk, m.job != null && m.job.extra != null ? Math.max(1, m.job.extra.getInteger("Pulses")) : 0,
                m.job != null && m.job.extra != null ? m.job.extra.getInteger("Lanes") : 1);
            continuous &= f.pulse != null && f.pulse.row == before;
        }
        f.hot = false;
        Pulse p = f.pulse;
        if (p == null || !p.row.mEnabled || look && !p.fuels(m)) {
            fail(m, TileRecipeMachine.IDLE);
            return;
        }
        long cap = limit(mk, h), bank = m.own.getLong(BANK);
        if (p.start > cap || bank < 0 || bank > limit(5, 16) + (1L << 46)) {
            fail(m, TileSoloMachine.LACKS);
            return;
        }
        if (m.job != null && f.verified != m.job) {
            if (!p.resumes(m.job)) {
                fail(m, TileRecipeMachine.STOPPED);
                return;
            }
            f.verified = m.job;
        }
        if (look && !p.fits(m)) {
            fail(m, TileRecipeMachine.FULL);
            return;
        }

        long perTick = ItemVoltageCore.volts(mk + 5) / 16 * h;
        if (p.lanes > 1) { // a compact one is fed by all its cables, and holds four ticks of what it draws
            perTick = m.volts() * m.amps();
            cap += (long) (4 * p.perTick);
        }
        long transfer = Math.max(0, Math.min((long) m.eu, Math.min(perTick, cap - bank)));
        boolean cold = m.job == null && !continuous;
        long running = (long) Math.ceil(p.perTick), need = cold ? Math.max(p.start, running) : running;
        int level = m.stoked() ? m.overclock : 0;
        double remaining = m.job == null ? p.ticks : m.job.total - m.job.done;
        if (remaining <= 1) level = 0;
        int work = TileRecipeMachine.MULT[level];
        int verified = f.ring(m, mk, bank + transfer >= need && (cold || remaining <= work));
        if (verified < 0) {
            m.status = TileRecipeMachine.UNFINISHED;
            return;
        }
        if (verified == 0) {
            fail(m, TileSoloMachine.COILS);
            return;
        }
        if (transfer > 0) {
            m.eu -= transfer;
            bank += transfer;
            m.own.setLong(BANK, bank);
            m.saveSoon();
        }
        if (bank < need) {
            if (!cold) quench(m);
            m.status = TileRecipeMachine.NO_POWER;
            return;
        }

        // The cold threshold includes the first working tick. A continuation pays only the running draw.
        if (m.job == null) f.verified = m.job = p.begin();
        m.own.setLong(BANK, bank - need);
        if (level != 0) m.charge -= m.drain(level);
        m.used = need;
        m.level = level;
        m.status = TileRecipeMachine.RUNNING;
        m.job.done += work;
        if (m.job.done >= m.job.total) {
            // Both exact tagged fluids and output capacity were verified on this same server tick.
            drain(m, p.a);
            drain(m, p.b);
            m.add(m.fluidOut, p.product, p.product.amount, true);
            m.job = null;
            f.verified = null;
            m.finished += p.times * p.lanes;
            m.changed = true;
            f.hot = true;
            f.finishedAt = m.clock;
        }
        m.saveSoon();
    }
}
