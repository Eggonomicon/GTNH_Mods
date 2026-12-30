package com.valier.tweaks.machine;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.Materials;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatch;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.util.GTUtility;
import tectech.TecTech;
import tectech.recipe.EyeOfHarmonyRecipe;
import tectech.thing.CustomItemList;
import tectech.thing.metaTileEntity.multi.MTEEyeOfHarmony;

/**
 * Single-planet gas metering only. The real Eye chooses the planet, checks
 * its own structure and research, bills the wireless network, runs the roll,
 * and controls its own animation. Only the native fill API receives gas.
 */
final class HarmonyWork extends SoloWork {
    static final int MIN_TIER = 8, DISTANCE = 7;

    static boolean available() {
        if (!Loader.isModLoaded("gregtech") || !Loader.isModLoaded("tectech")
            || !Loader.isModLoaded("structurelib") || !Loader.isModLoaded("gtneioreplugin")) return false;
        try {
            return Native.present();
        } catch (LinkageError missing) {
            return false;
        }
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && available() && Native.gas(f);
    }

    @Override
    boolean ticks() {
        return true;
    }

    private static final class Meter {
        long last = Long.MIN_VALUE;
        int sleep;
        String line = "UV+ | Feed hydrogen and helium to your Eye 7 blocks ahead";
    }

    @Override
    String note(TileSoloMachine machine) {
        Object monitor = ((TileGrandMachine) machine).live;
        return monitor instanceof Meter ? ((Meter) monitor).line : "UV+ | Face your Eye 7 blocks ahead";
    }

    private static void pause(TileGrandMachine m, Meter meter, int status, String reason) {
        m.status = status;
        meter.sleep = status == TileRecipeMachine.IDLE || status == TileRecipeMachine.FULL ? 4 : 19;
        meter.line = reason;
    }

    @Override
    void tick(TileSoloMachine machine) {
        TileGrandMachine m = (TileGrandMachine) machine;
        if (!(m.live instanceof Meter)) m.live = new Meter();
        Meter meter = (Meter) m.live;
        if (meter.last == m.clock) return;
        meter.last = m.clock;
        m.used = m.level = 0;
        m.onMagic = false;
        if (meter.sleep > 0) {
            meter.sleep--;
            return;
        }
        if (m.tier() < MIN_TIER) {
            pause(m, meter, TileSoloMachine.BETTER_CORE, "Install a UV or higher voltage core");
            return;
        }
        if (!available() || m.owner == null || m.getWorldObj() == null || m.getWorldObj().isRemote
            || m.length <= 0 || !m.allowed() || m.isInvalid() || m.facing < 2 || m.facing > 5) {
            pause(m, meter, TileRecipeMachine.STOPPED, "Check owner, shell and native Eye availability");
            return;
        }
        boolean stocked = false;
        for (FluidStack f : m.fluidIn) if (f != null && f.amount > 0) { stocked = true; break; }
        if (!stocked) {
            pause(m, meter, TileRecipeMachine.IDLE, "Supply plain hydrogen or helium, one tank per gas");
            meter.sleep = 19;
            return;
        }
        try {
            Native.tick(m, meter);
        } catch (IllegalAccessException incompatible) {
            pause(m, meter, TileRecipeMachine.STOPPED, "Cannot confirm the native Eye's state");
        }
    }

    private static final class Native {
        // There are no public getters for the stored totals or installed arrays
        // on this GTNH version. Resolve once, read only, fail closed on drift.
        private static final Field STORED = field(MTEEyeOfHarmony.class, "validFluidMap", Map.class);
        private static final Field ARRAYS = field(MTEEyeOfHarmony.class, "astralArrayAmount", long.class);
        private static final Field RUNNING = field(MTEEyeOfHarmony.class, "recipeRunning", boolean.class);
        private static final Field FIELD = field(MTEEyeOfHarmony.class, "spacetimeCompressionFieldMetadata", int.class);
        private static final Field WATCHERS = field(MTEHatch.class, "watchers", Collection.class);

        private static Field field(Class<?> type, String name, Class<?> expected) {
            try {
                Field f = type.getDeclaredField(name);
                if (!expected.isAssignableFrom(f.getType())) return null;
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException | RuntimeException incompatible) {
                return null;
            }
        }

        static boolean present() {
            // TecTech builds eyeOfHarmonyRecipeStorage at load-complete, later
            // than controller recipe registration. Check that object on use.
            return STORED != null && ARRAYS != null && RUNNING != null && FIELD != null && WATCHERS != null
                && CustomItemList.Machine_Multi_EyeOfHarmony.hasBeenSet()
                && CustomItemList.TimeAccelerationFieldGeneratorTier0.hasBeenSet()
                && Materials.Hydrogen.mGas != null && Materials.Helium.mGas != null
                && Materials.Hydrogen.mGas != Materials.Helium.mGas && Materials.RawStarMatter.mFluid != null;
        }

        static boolean gas(Fluid f) {
            return f == Materials.Hydrogen.mGas || f == Materials.Helium.mGas;
        }

        private static TileEntity loaded(World w, int x, int y, int z) {
            if (y < 0 || y >= w.getHeight() || !w.getChunkProvider().chunkExists(x >> 4, z >> 4)) return null;
            TileEntity t = w.getTileEntity(x, y, z);
            return t != null && t.getWorldObj() == w && !t.isInvalid()
                && t.xCoord == x && t.yCoord == y && t.zCoord == z ? t : null;
        }

        private static BaseMetaTileEntity port(TileGrandMachine m, BaseMetaTileEntity base,
            MTEEyeOfHarmony eye, MTEHatch h, Class<?> type) throws IllegalAccessException {
            if (h == null || h.getClass() != type || !(h.getBaseMetaTileEntity() instanceof BaseMetaTileEntity)) return null;
            BaseMetaTileEntity b = (BaseMetaTileEntity) h.getBaseMetaTileEntity();
            if (b.getWorldObj() != m.getWorldObj() || b == base) return null;
            long dx = (long) b.xCoord - base.xCoord, dz = (long) b.zCoord - base.zCoord;
            long dy = Math.abs((long) b.yCoord - base.yCoord);
            ForgeDirection f = base.getFrontFacing();
            if (dx * f.offsetX + dz * f.offsetZ != 0) return null;
            long across = Math.abs(dx * f.offsetZ - dz * f.offsetX);
            long outer = Math.max(across, dy);
            // The 36 H positions occupy the front ring, omitting its four corners.
            if (outer < 2 || outer > 3 || Math.min(across, dy) > 2) return null;
            if (loaded(m.getWorldObj(), b.xCoord, b.yCoord, b.zCoord) != b
                || b.getMetaTileEntity() != h || !h.isValid() || !b.isAllowedToWork()
                || !m.owner.equals(b.getOwnerUuid())) return null;
            Collection<?> watchers = (Collection<?>) WATCHERS.get(h);
            if (watchers == null || watchers.isEmpty()) return null;
            for (Object who : watchers) if (who != eye) return null;
            return b;
        }

        private static long stored(Map<?, ?> counts, Fluid f) {
            Object value = counts == null ? null : counts.get(f);
            return value instanceof Long ? (Long) value : -1L;
        }

        private static boolean pure(FluidStack f) {
            return f != null && f.getClass() == FluidStack.class && f.amount > 0 && f.tag == null && gas(f.getFluid());
        }

        private static final class Feed {
            final Fluid gas;
            final long target, held;
            FluidStack tank;
            BaseMetaTileEntity input;
            int demand, sent;

            Feed(Fluid gas, long target, Map<?, ?> counts) {
                this.gas = gas;
                this.target = target;
                this.held = stored(counts, gas);
            }

            boolean source(TileGrandMachine m) {
                if (target <= 0 || held < 0 || held > target) return false;
                for (FluidStack s : m.fluidIn) if (s != null) {
                    if (!pure(s)) return false;
                    if (s.getFluid() != gas) continue;
                    if (tank != null) return false;
                    tank = s;
                }
                return true;
            }

            boolean connect(BaseMetaTileEntity b, int limit) {
                input = b;
                demand = 0;
                MTEHatchInput hatch = (MTEHatchInput) b.getMetaTileEntity();
                FluidStack buffer = hatch.getFluid();
                long missing = target - held;
                if (buffer != null && buffer.amount != 0) {
                    if (!pure(buffer) || buffer.getFluid() != gas || buffer.amount > missing) return false;
                    missing -= buffer.amount;
                }
                if (missing == 0) return true;
                ForgeDirection front = b.getFrontFacing();
                if (front == null || front == ForgeDirection.UNKNOWN || !b.canFill(front, gas)) return false;
                if (tank == null) return true;
                int request = (int) Math.min(missing, Math.min(tank.amount, limit));
                int possible = b.fill(front, new FluidStack(gas, request), false);
                if (possible < 0 || possible > request) return false;
                demand = possible;
                return true;
            }

            void deliver(int amount) {
                if (amount <= 0) return;
                int accepted = input.fill(input.getFrontFacing(), new FluidStack(gas, amount), true);
                if (accepted <= 0) return;
                // Exact normal MTEHatchInput only. Its fill result is the native
                // committed volume, including any partial acceptance.
                sent = accepted;
                tank.amount -= accepted;
                input.markDirty();
            }
        }

        static void tick(TileGrandMachine m, Meter meter) throws IllegalAccessException {
            World world = m.getWorldObj();
            ForgeDirection face = ForgeDirection.getOrientation(m.facing);
            TileEntity t = loaded(world, m.xCoord + DISTANCE * face.offsetX, m.yCoord, m.zCoord + DISTANCE * face.offsetZ);
            if (!(t instanceof BaseMetaTileEntity) || loaded(world, m.xCoord, m.yCoord, m.zCoord) != m) {
                pause(m, meter, TileRecipeMachine.STOPPED, "Need a loaded Eye exactly seven blocks ahead");
                return;
            }
            BaseMetaTileEntity base = (BaseMetaTileEntity) t;
            if (base.getFrontFacing() != face.getOpposite() || !m.owner.equals(base.getOwnerUuid())
                || !base.isAllowedToWork() || !(base.getMetaTileEntity() instanceof MTEEyeOfHarmony)) {
                pause(m, meter, TileRecipeMachine.STOPPED, "Check owner, facing and Eye run switch");
                return;
            }
            MTEEyeOfHarmony eye = (MTEEyeOfHarmony) base.getMetaTileEntity();
            if (!eye.mMachine || !eye.isValid() || eye.getBaseMetaTileEntity() != base || eye.mInputHatches.size() != 2
                || eye.mInputBusses.size() != 1 || TecTech.eyeOfHarmonyRecipeStorage == null) {
                pause(m, meter, TileRecipeMachine.STOPPED, "Form the native Eye and its inputs");
                return;
            }
            if (base.isActive() || RUNNING.getBoolean(eye)) {
                pause(m, meter, TileRecipeMachine.IDLE, "Native Eye running, both feeds closed");
                meter.sleep = 19;
                return;
            }
            Map<?, ?> counts = (Map<?, ?>) STORED.get(eye);
            if (ARRAYS.getLong(eye) != 0 || stored(counts, Materials.RawStarMatter.mFluid) != 0) {
                pause(m, meter, TileRecipeMachine.STOPPED, "Single-planet gas cycles only, no arrays or plasma");
                return;
            }
            ItemStack planet = eye.getControllerSlot();
            EyeOfHarmonyRecipe r = planet == null || planet.stackSize <= 0 ? null
                : TecTech.eyeOfHarmonyRecipeStorage.recipeLookUp(planet);
            if (r == null || r.getRecipeTriggerItem() == null || !TileMachine.same(r.getRecipeTriggerItem(), planet)
                || r.getSpacetimeCasingTierRequired() < 0 || FIELD.getInt(eye) < r.getSpacetimeCasingTierRequired()) {
                pause(m, meter, TileSoloMachine.LACKS, "Check the Eye's planet and spacetime field tier");
                return;
            }
            MTEHatchInputBus bus = eye.mInputBusses.get(0);
            MTEHatchInput a = eye.mInputHatches.get(0), b = eye.mInputHatches.get(1);
            BaseMetaTileEntity p = port(m, base, eye, a, MTEHatchInput.class);
            BaseMetaTileEntity q = port(m, base, eye, b, MTEHatchInput.class);
            if (p == null || q == null || p == q || port(m, base, eye, bus, MTEHatchInputBus.class) == null) {
                pause(m, meter, TileRecipeMachine.STOPPED, "Need two dedicated standard input hatches and one bus");
                return;
            }
            if (a.getRealInventory() == null || a.getRealInventory().length == 0
                || b.getRealInventory() == null || b.getRealInventory().length == 0 || bus.getRealInventory() == null
                || a.getRealInventory()[0] != null || b.getRealInventory()[0] != null) {
                pause(m, meter, TileRecipeMachine.STOPPED, "Clear fluid containers from the Eye's hatches");
                return;
            }
            for (ItemStack s : bus.getRealInventory()) if (s != null && s.stackSize > 0 && !GTUtility.isAnyIntegratedCircuit(s)) {
                pause(m, meter, TileRecipeMachine.STOPPED, "Remove arrays or other items from the Eye's bus");
                return;
            }

            // Each line is a UV+ pump with 12.5% extra throughput. Bound arithmetic
            // even on hypothetical cores above UMV. Native buffers still cap delivery.
            int normal = (int) (9L * Math.min(134_217_728L, Math.max(0L, m.volts())) / 8);
            int level = m.overclock >= 1 && m.overclock <= 3 ? m.overclock : 0;
            if (level > 0 && m.charge < m.drain(level)) level = 0;
            int limit = normal * TileRecipeMachine.MULT[level];
            Feed h = new Feed(Materials.Hydrogen.mGas, r.getHydrogenRequirement(), counts);
            Feed he = new Feed(Materials.Helium.mGas, r.getHeliumRequirement(), counts);
            if (!h.source(m) || !he.source(m)
                || !(h.connect(p, limit) && he.connect(q, limit) || h.connect(q, limit) && he.connect(p, limit))) {
                pause(m, meter, TileRecipeMachine.STOPPED, "Check gas purity, surplus and hatch filters");
                return;
            }
            if (h.demand == 0 && he.demand == 0) {
                pause(m, meter, TileRecipeMachine.IDLE, "Check gas supply or wait for the Eye to drain its hatches");
                return;
            }
            deliver(m, meter, h, he, level, normal);
        }

        private static void deliver(TileGrandMachine m, Meter meter, Feed h, Feed he, int level, int normal) {
            long volts = m.volts();
            if (!(m.eu >= 0) || !(m.charge >= 0) || Double.isInfinite(m.eu) || Double.isInfinite(m.charge)
                || volts <= 0 || volts > Integer.MAX_VALUE || m.amps() < 1) {
                pause(m, meter, TileRecipeMachine.NO_POWER, "Check energy supply");
                return;
            }
            // Establish the ordinary energy ceiling first. Paid OC increases
            // mB per EU only, and only if it moves additional gas this tick.
            long funds = (long) Math.max(m.eu, m.charge * TileSoloMachine.EU_PER_CHARGE);
            int ceiling = (int) Math.min(Math.min(funds, volts * m.amps()),
                Math.min(h.demand, normal) + Math.min(he.demand, normal));
            int volume = 0, chosen = 0, a = 0, b = 0, reserved = 0;
            double premium = 0;
            for (int i = 0; i <= level; i++) {
                double cost = i == 0 ? 0 : m.drain(i);
                if (!(cost >= 0 && m.charge >= cost) || (i > 0 && cost == 0)) continue;
                int factor = TileRecipeMachine.MULT[i], cap = normal * factor;
                long power = (long) Math.max(m.eu, (m.charge - cost) * TileSoloMachine.EU_PER_CHARGE);
                int da = Math.min(h.demand, cap), db = Math.min(he.demand, cap);
                int budget = (int) Math.min(da + db, Math.min(power, ceiling) * factor);
                if (budget <= volume) continue;
                // Divide a limited supply equally first, then give unused
                // bandwidth to the other gas. Prefer the least costly tie.
                volume = budget;
                chosen = i;
                premium = cost;
                reserved = (volume + factor - 1) / factor;
                a = Math.min(da, (budget + 1) / 2);
                b = Math.min(db, budget - a);
                a = Math.min(da, budget - b);
            }
            if (reserved <= 0 || !m.pay((double) reserved, premium)) {
                pause(m, meter, TileRecipeMachine.NO_POWER, "Need EU or magical charge");
                return;
            }
            h.deliver(a);
            he.deliver(b);
            int sent = h.sent + he.sent;
            // Real commits may accept less than the simulations. Refund every
            // unspent EU and the magical fee if x1 could serve this result.
            int used = sent > reserved || Math.max(h.sent, he.sent) > normal ? chosen : 0;
            int factor = TileRecipeMachine.MULT[used];
            int billed = (sent + factor - 1) / factor;
            if (m.onMagic && m.eu >= billed) {
                m.charge += reserved / TileSoloMachine.EU_PER_CHARGE;
                m.eu -= billed;
                m.onMagic = false;
            } else if (m.onMagic) m.charge += (reserved - billed) / TileSoloMachine.EU_PER_CHARGE;
            else m.eu += reserved - billed;
            m.charge += premium - (used == 0 ? 0 : m.drain(used));
            m.used = billed;
            if (sent <= 0) {
                pause(m, meter, TileRecipeMachine.FULL, "Waiting for the native gas hatches");
                return;
            }
            tidy(m);
            m.level = used;
            m.status = TileRecipeMachine.RUNNING;
            m.finished++;
            m.saveSoon();
            meter.line = "Delivered " + h.sent + " mB hydrogen and " + he.sent + " mB helium";
        }
    }
}
