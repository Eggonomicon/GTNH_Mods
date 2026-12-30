package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.gtnhlib.capability.Capabilities;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.ICleanroom;
import gregtech.api.interfaces.ICleanroomReceiver;
import gregtech.api.registries.LHECoolantRegistry;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.api.util.GTRecipe;
import gregtech.common.WirelessDataStore;

/** 2.22.0: the large machines that help others or make no recipe. */
final class GrandAid {

    private GrandAid() {}

    // ---- clean air ------------------------------------------------------------------------------------------------------

    /**
     * A cleanroom with no walls: GregTech's single blocks, and Valier's machines, near it work as if in a clean one. GregTech
     * asks for a sealed room of plascrete, and starts dirty; this one is clean while it has power.
     */
    static final class Clean extends SoloWork {

        static final int EVERY = 20;

        static final class Room implements ICleanroom {

            boolean on;
            int radius;
            final List<ICleanroomReceiver> of = new ArrayList<>();

            @Override
            public int getCleanness() {
                return on ? 10_000 : 0;
            }

            @Override
            public boolean isValidCleanroom() {
                return on;
            }

            @Override
            public void pollute() {}
        }

        /** Blocks each way from the controller. */
        static int reach(TileSoloMachine m) {
            return Math.min(48, 8 + 4 * m.tier() + 4 * m.level);
        }

        @Override
        boolean ticks() {
            return true;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return false;
        }

        @Override
        void tick(TileSoloMachine m) {
            TileGrandMachine g = (TileGrandMachine) m;
            if (m.clock % EVERY != 0) {
                m.keep();
                return;
            }
            double need = 24.0 * m.tier();
            double fee = m.aidFee(EVERY, need * EVERY);
            m.level = fee > 0 ? m.overclock : 0;
            Room r = g.live instanceof Room ? (Room) g.live : null;
            if (!m.pay(need * EVERY, fee)) {
                m.level = 0;
                m.status = TileRecipeMachine.NO_POWER;
                if (r != null) r.on = false;
                return;
            }
            m.used = need;
            m.status = TileRecipeMachine.RUNNING;
            if (r == null) g.live = r = new Room();
            boolean changed = !r.on || r.radius != reach(m);
            r.on = true;
            r.radius = reach(m);
            if (changed || m.clock % 100 == 0 || r.of.isEmpty()) look(m, r);
            if (fee > 0 || m.onMagic) m.saveSoon();
        }

        private static void look(TileSoloMachine m, Room r) {
            World w = m.getWorldObj();
            int d = reach(m);
            List<ICleanroomReceiver> was = new ArrayList<>(r.of);
            r.of.clear();
            for (int cx = m.xCoord - d >> 4; cx <= m.xCoord + d >> 4; cx++) for (int cz = m.zCoord - d >> 4; cz <= m.zCoord + d >> 4; cz++) {
                if (!w.getChunkProvider()
                    .chunkExists(cx, cz)) continue;
                Chunk c = w.getChunkFromChunkCoords(cx, cz);
                for (Object o : c.chunkTileEntityMap.values()) {
                    TileEntity te = (TileEntity) o;
                    if (te.isInvalid() || Math.abs(te.xCoord - m.xCoord) > d || Math.abs(te.yCoord - m.yCoord) > d || Math.abs(te.zCoord - m.zCoord) > d) continue;
                    ICleanroomReceiver q = te instanceof ICleanroomReceiver ? (ICleanroomReceiver) te : Capabilities.getCapability(te, ICleanroomReceiver.class);
                    if (q == null) continue;
                    ICleanroom has = q.getCleanroom();
                    if (has != null && has != r && has.isValidCleanroom() && has.getCleanness() >= 10_000) continue; // it stands in a real one
                    if (has != r) q.setCleanroom(r);
                    r.of.add(q);
                }
            }
            for (ICleanroomReceiver q : was) if (!r.of.contains(q) && q.getCleanroom() == r) q.setCleanroom(null);
        }

        @Override
        void stopped(TileSoloMachine m) {
            Object l = ((TileGrandMachine) m).live;
            if (!(l instanceof Room)) return;
            ((Room) l).on = false;
            for (ICleanroomReceiver q : ((Room) l).of) if (q.getCleanroom() == l) q.setCleanroom(null);
            ((Room) l).of.clear();
        }

        @Override
        String note(TileSoloMachine m) {
            Object l = ((TileGrandMachine) m).live;
            int d = reach(m);
            return "Clean for " + d + " blocks each way: " + (l instanceof Room && ((Room) l).on ? ((Room) l).of.size() : 0) + " machines";
        }
    }

    // ---- air --------------------------------------------------------------------------------------------------------------

    /** GregTech's air intakes take 5,000 L a second each and need a machine to sit in; this is four of them, more each tier. */
    static final class Collector extends SoloWork {

        static final int EACH = 5_000;

        static Fluid air(World w) {
            int id = w.provider.dimensionId;
            Fluid f = id == -1 ? Materials.NetherAir.mFluid : id == toxiceverglades.dimension.DimensionEverglades.DIMID ? Materials.ToxicAir.mGas : null;
            return f != null ? f
                : Materials.Air.getGas(1)
                    .getFluid();
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return false;
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            int p = 4 << Math.min(8, m.tier() - 1);
            List<FluidStack> l = new ArrayList<>();
            Fluid f = air(m.getWorldObj());
            l.add(new FluidStack(f, EACH));
            boolean plain = f == Materials.Air.getGas(1)
                .getFluid();
            if (plain) { // a little of it comes apart; more on magic
                l.add(Materials.Nitrogen.getGas(390));
                l.add(Materials.Oxygen.getGas(100));
                l.add(Materials.Argon.getGas(5));
            }
            FluidStack[] all = l.toArray(new FluidStack[0]);
            while (p > 0 && !m.fits(null, all, p)) p /= 2;
            if (p == 0) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            return GrandWork.parts(m, GrandWork.none(), new int[0], l, plain ? new int[] { 10_000, 1_000, 1_000, 1_000 } : GrandWork.sure(1), p, 1, (int) (m.volts() / 2), 20);
        }

        @Override
        String note(TileSoloMachine m) {
            return String.format("%,d L of air a second", 4 * EACH << Math.min(8, m.tier() - 1));
        }
    }

    // ---- heat ---------------------------------------------------------------------------------------------------------------

    /**
     * Hot coolants to cold ones and steam, by GregTech's own list of them. Its Large Heat Exchanger takes 2,000 L of lava a
     * second at most, its XL one 64,000; it explodes when dry. This one starts at the first, reaches the second at LuV, gives a
     * tenth more steam (more on magic), and just stops when dry. It uses no EU.
     */
    static final class Exchanger extends SoloWork {

        static final int EVERY = 5;
        static final double[] MORE = { 1.1, 1.2, 1.35, 1.5 };
        static final int WATER = 160;

        private static LHECoolantRegistry.LHECoolantInfo hot(Fluid f) {
            return f == null ? null : LHECoolantRegistry.getCoolant(f);
        }

        private static Fluid distilled() {
            return FluidRegistry.getFluid("ic2distilledwater");
        }

        @Override
        boolean ticks() {
            return true;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return false;
        }

        @Override
        boolean takes(Fluid f) {
            return f == distilled() || hot(f) != null;
        }

        /** Of a coolant, each second. */
        static int rate(TileSoloMachine m, LHECoolantRegistry.LHECoolantInfo c) {
            return (int) (8_000 * c.superheatedThreshold) << Math.min(8, m.tier() - 1);
        }

        @Override
        void tick(TileSoloMachine m) {
            if (m.clock % EVERY != 0) {
                m.keep();
                return;
            }
            m.status = TileRecipeMachine.IDLE;
            boolean superheated = m.mode == 1;
            Fluid steam = FluidRegistry.getFluid(superheated ? "ic2superheatedsteam" : "steam");
            m.level = 0;
            m.onMagic = false;
            m.used = 0;
            // pay(0,d) alone clamps to zero even without d. Fund all five ticks or run at base rate.
            int requested = m.overclock;
            double cost = requested > 0 && requested < MORE.length ? m.drain(requested) * EVERY : 0;
            boolean magic = cost > 0 && Double.isFinite(cost) && Double.isFinite(m.charge)
                && m.charge >= cost && m.stoked();
            int lvl = magic ? requested : 0;
            for (FluidStack f : m.fluidIn) {
                LHECoolantRegistry.LHECoolantInfo c = f == null ? null : hot(f.getFluid());
                if (c == null || f.amount <= 0 || steam == null || c.getColdFluid() == null) continue;
                double each = c.steamMultiplier * 800 * MORE[lvl]; // steam for each L
                long n = Math.min(f.amount, (long) rate(m, c) * TileRecipeMachine.MULT[lvl] * EVERY / 20);
                n = Math.min(n, (long) (GrandWork.has(m, distilled()) * (double) WATER / each));
                if (n <= 0) {
                    m.status = TileSoloMachine.NO_WATER;
                    continue;
                }
                double out = superheated ? each / 2 : each;
                n = Math.min(n, (long) (room(m, steam) / out));
                n = Math.min(n, room(m, c.getColdFluid()));
                if (n <= 0) {
                    m.status = TileRecipeMachine.FULL;
                    continue;
                }
                int water = (int) Math.ceil(n * each / WATER);
                Fluid hot = f.getFluid();
                FluidStack[] results = { new FluidStack(steam, (int) (n * out)),
                    new FluidStack(c.getColdFluid(), (int) n) };
                // Independent room() probes can promise the very same final socket twice.
                if (water <= 0 || results[0].amount <= 0 || hot == distilled()
                    || GrandWork.has(m, distilled()) < water || !m.fits(null, results, 1)) {
                    m.status = TileRecipeMachine.FULL;
                    continue;
                }
                if (magic) {
                    double before = m.charge;
                    if (!(before >= cost) || !m.pay(0d, cost) || m.charge != before - cost
                        || GrandWork.has(m, distilled()) < water || GrandWork.has(m, hot) < n
                        || !m.fits(null, results, 1)) {
                        m.charge = before;
                        m.used = 0;
                        m.onMagic = false;
                        m.status = TileRecipeMachine.IDLE;
                        return;
                    }
                }
                // No external calls between the final joint simulation and these owner-local mutations.
                for (FluidStack result : results) m.add(m.fluidOut, result, result.amount, true);
                GrandWork.use(m, distilled(), water);
                GrandWork.use(m, hot, (int) n);
                m.saveSoon();
                m.onMagic = magic;
                m.level = lvl;
                m.finished += n;
                m.status = TileRecipeMachine.RUNNING;
                return;
            }
        }

        private static int room(TileSoloMachine m, Fluid f) {
            return m.add(m.fluidOut, new FluidStack(f, 1), Integer.MAX_VALUE, false);
        }

        @Override
        String note(TileSoloMachine m) {
            LHECoolantRegistry.LHECoolantInfo lava = LHECoolantRegistry.getCoolant("lava");
            return lava == null ? null : String.format("Up to %,d L of lava a second, no EU", rate(m, lava));
        }
    }

    // ---- data --------------------------------------------------------------------------------------------------------------

    /**
     * Reads assembly line data sticks and gives the sticks back; what it knows goes to its owner's GregTech wireless data
     * network, so every assembly line with a Wireless Data Reception Hatch can use it. GregTech's holds the sticks themselves,
     * 16 to a hatch.
     */
    static final class Bank extends SoloWork {

        private static final String KNOWS = "Knows";

        static int holds(TileSoloMachine m) {
            return 32 * m.tier();
        }

        private static List<GTRecipe.RecipeAssemblyLine> knows(TileSoloMachine m) {
            TileGrandMachine g = (TileGrandMachine) m;
            if (g.live instanceof List) {
                @SuppressWarnings("unchecked")
                List<GTRecipe.RecipeAssemblyLine> l = (List<GTRecipe.RecipeAssemblyLine>) g.live;
                return l;
            }
            List<GTRecipe.RecipeAssemblyLine> l = new ArrayList<>();
            java.util.Set<Integer> ids = new java.util.HashSet<>();
            for (int i : g.own.getIntArray(KNOWS)) ids.add(i);
            if (!ids.isEmpty()) for (GTRecipe.RecipeAssemblyLine r : GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes) if (ids.contains(r.getPersistentHash())) l.add(r);
            g.live = l;
            return l;
        }

        private static void save(TileSoloMachine m, List<GTRecipe.RecipeAssemblyLine> l) {
            int[] a = new int[l.size()];
            for (int i = 0; i < a.length; i++) a[i] = l.get(i)
                .getPersistentHash();
            ((TileGrandMachine) m).own.setIntArray(KNOWS, a);
            m.markDirty();
        }

        @Override
        boolean ticks() {
            return true;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return s != null && AssemblyLineUtils.isItemDataStick(s) && AssemblyLineUtils.doesDataStickHaveOutput(s);
        }

        @Override
        void tick(TileSoloMachine m) {
            int now = MinecraftServer.getServer()
                .getTickCounter();
            boolean send = now % (int) WirelessDataStore.IO_TICK_RATE == 0; // the tick GregTech's own senders send on
            if (send && m.owner != null && m.status == TileRecipeMachine.RUNNING) {
                List<GTRecipe.RecipeAssemblyLine> l = knows(m);
                WirelessDataStore.getWirelessDataSticks(m.owner)
                    .uploadData(l.size() > holds(m) ? l.subList(0, holds(m)) : l, now);
            }
            if (m.clock % 10 != 0) {
                if (m.status == TileRecipeMachine.STOPPED) m.status = TileRecipeMachine.IDLE;
                return;
            }
            List<GTRecipe.RecipeAssemblyLine> l = knows(m);
            boolean full = false;
            for (int i = 0; i < TileSoloMachine.IN; i++) if (m.slots[i] != null) {
                Collection<GTRecipe.RecipeAssemblyLine> c = AssemblyLineUtils.findALRecipeFromDataStick(m.slots[i]);
                if (c == null || c.isEmpty()) continue;
                if (m.mode == 0 && !l.containsAll(c) && l.size() >= holds(m)) {
                    full = true;
                    continue;
                }
                int to = -1;
                for (int k = TileSoloMachine.IN; k < TileSoloMachine.IN + TileSoloMachine.OUT && to < 0; k++) if (m.slots[k] == null) to = k;
                if (to < 0) {
                    full = true;
                    break;
                }
                if (m.mode == 0) for (GTRecipe.RecipeAssemblyLine r : c) {
                    if (!l.contains(r)) l.add(r);
                } else l.removeAll(c);
                m.slots[to] = m.slots[i];
                m.slots[i] = null;
                m.finished++;
                save(m, l);
            }
            double need = m.volts() / 2.0;
            if (l.isEmpty()) {
                m.status = full ? TileRecipeMachine.FULL : TileRecipeMachine.IDLE;
                return;
            }
            if (!m.pay(need * 10, 0)) {
                m.status = TileRecipeMachine.NO_POWER;
                return;
            }
            m.used = need;
            m.status = full ? TileRecipeMachine.FULL : TileRecipeMachine.RUNNING;
        }

        @Override
        String note(TileSoloMachine m) {
            return "Knows " + knows(m).size() + " of " + holds(m) + " recipes, sent wirelessly";
        }
    }
}
