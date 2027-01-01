package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;

/** Fixed collectors. No borrowed EU, generic electrical OC, item recipe or generator fuel. */
final class SolarWork extends SoloWork {
    static final int PERIOD = 80;
    private static final int STEP = 20, VOLTS = 8, PANEL_EU = 200, PANEL_AMPS = 2;
    private static final int SCALE_BEGIN = 1_080_000, SCALE_END = 1_800_000;
    private static final int RATIO = TileArcaneBoiler.STEAM_PER_WATER;
    private final boolean panel, steel;

    SolarWork(SoloKind kind) {
        panel = kind == SoloKind.SOLAR_PANEL;
        steel = kind == SoloKind.SOLAR_ADVANCED;
        if (!panel && !steel && kind != SoloKind.SOLAR_BOILER) throw new IllegalArgumentException("solar kind");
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
    boolean takes(Fluid fluid) {
        return !panel && fluid != null && TileArcaneBoiler.isWater(fluid);
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.status == TileRecipeMachine.IDLE) return "Needs clear daylight above";
        if (panel) return "8 V out of its front";
        if (m.status == TileSoloMachine.NO_WATER) return "Give it water";
        if (m.status == TileRecipeMachine.FULL) return "Its steam has nowhere to go";
        long worn = m.ledger == null ? 0 : m.ledger.milli;
        return steamRate(steel, worn) + " mB steam a second";
    }

    /** Two and a half times what GregTech's gives, in mB a second; it scales as theirs does. */
    static int steamRate(boolean steel, long ordinaryTicks) {
        int peak = steel ? 360 : 120;
        long ticks = Math.min(SCALE_END, Math.max(SCALE_BEGIN, ordinaryTicks));
        long rate = peak - peak * (ticks - SCALE_BEGIN) / SCALE_BEGIN;
        return (int) (5 * rate / 2);
    }

    static boolean sun(World w, int x, int y, int z) {
        if (w == null || w.isRemote || w.provider == null || w.provider.hasNoSky || y < 0 || y >= w.getActualHeight()
            || !w.isDaytime() || w.isThundering() || !w.blockExists(x, y, z)) return false;
        if (w.isRaining()) {
            BiomeGenBase biome = w.getBiomeGenForCoords(x, z);
            if (biome == null || biome.rainfall > 0) return false;
        }
        return w.canBlockSeeTheSky(x, y + 1, z);
    }

    @Override
    void tick(TileSoloMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote) return;
        PowerLedger l = m.ledger();
        if (m.status == TileRecipeMachine.STOPPED) {
            l.sampleIn = l.lastLevel = 0;
            l.lastState = TileRecipeMachine.IDLE;
        }
        m.used = 0;
        m.onMagic = false;
        m.level = l.lastLevel;
        m.status = l.lastState == 0 ? TileRecipeMachine.IDLE : l.lastState;
        // sampleIn is enabled time, never wall-clock time. Redstone and reload cannot trigger a free pulse.
        if (l.sampleIn < 0) l.sampleIn++;
        else {
            int elapsed = ++l.sampleIn;
            if ((elapsed == 1 && l.lastState != TileRecipeMachine.RUNNING) || elapsed % STEP == 0) {
                int why = blocked(m, l);
                if (why == 0 && !sun(w, m.xCoord, m.yCoord, m.zCoord)) why = TileRecipeMachine.IDLE;
                if (why != 0) sleep(m, l, why);
                else if (elapsed == PERIOD) {
                    int wanted = m.overclock;
                    if (wanted < 1 || wanted > 3 || !(m.charge >= cost(wanted)) || Double.isInfinite(m.charge)) wanted = 0;
                    if (panel) generate(m, l, wanted);
                    else boil(m, l, wanted);
                }
            }
        }
        if (panel) {
            // Stored light is still useful after sunset. Stop probing a blocked front every tick.
            boolean retry = l.sent > 0 || m.clock % STEP == 0 || l.sampleIn == 0;
            l.sent = retry && m.eu >= VOLTS && Double.isFinite(m.eu) ? push(m, w) : 0;
            if (l.sent > 0) {
                m.eu -= l.sent;
                m.saveSoon();
            }
        }
    }

    private int blocked(TileSoloMachine m, PowerLedger l) {
        if (panel) return m.eu >= 0 && m.euCap() - m.eu >= VOLTS ? 0 : TileRecipeMachine.FULL;
        if (l.steam == 0 && water(m) == 0) return TileSoloMachine.NO_WATER;
        // No allocation for a periodic sky check. The final fill uses VT's actual tank simulation.
        Fluid steam = TileArcaneBoiler.steam();
        if (steam != null) {
            boolean empty = false;
            for (FluidStack t : m.fluidOut) {
                if (t == null || t.amount == 0) empty = true;
                if (t != null && t.tag == null && t.getFluid() == steam)
                    return t.amount >= 0 && t.amount < m.fluidCap() ? 0 : TileRecipeMachine.FULL;
            }
            if (empty) return 0;
        }
        return TileRecipeMachine.FULL;
    }

    private static void sleep(TileSoloMachine m, PowerLedger l, int reason) {
        l.sampleIn = 1 - PERIOD;
        m.level = l.lastLevel = 0;
        m.status = l.lastState = reason;
    }

    private static int cost(int level) {
        return level == 0 ? 0 : (PERIOD / 2) << (level - 1);
    }

    private static void paid(TileSoloMachine m, PowerLedger l, int level) {
        if (level != 0) m.charge -= cost(level);
        m.level = l.lastLevel = level;
        m.status = l.lastState = TileRecipeMachine.RUNNING;
        l.sampleIn = 0;
        m.finished++;
        m.saveSoon();
    }

    private static void generate(TileSoloMachine m, PowerLedger l, int wanted) {
        long room = ((long) (m.euCap() - m.eu) / VOLTS) * VOLTS;
        int level = (int) Math.max(0L, Math.min(wanted, room / PANEL_EU - 1));
        long made = Math.min(room, (1L + level) * PANEL_EU);
        if (made <= 0) {
            sleep(m, l, TileRecipeMachine.FULL);
            return;
        }
        m.eu += made;
        paid(m, l, level);
    }

    private static long push(TileSoloMachine m, World w) {
        if (m.facing < 2 || m.facing > 5) return 0;
        ForgeDirection face = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + face.offsetX, y = m.yCoord, z = m.zCoord + face.offsetZ;
        if (!w.blockExists(x, y, z)) return 0;
        TileEntity neighbor = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (neighbor == null || neighbor == m || TileSoloMachine.of(neighbor) == m) return 0;
        return GridEnergy.pushRated(neighbor, face, (long) m.eu, VOLTS, PANEL_AMPS);
    }

    private boolean supply(FluidStack f) {
        return f != null && f.amount > 0 && f.tag == null && takes(f.getFluid());
    }

    private long water(TileSoloMachine m) {
        long n = 0;
        for (FluidStack f : m.fluidIn) if (supply(f)) n += f.amount;
        return n;
    }

    private void boil(TileSoloMachine m, PowerLedger l, int wanted) {
        // On a solar boiler only, the existing saved FuelMilli balance holds the elapsed hard-water
        // clock and Condensing stores up to 159 mB of steam already paid for with whole mB of water.
        int base = steamRate(steel, l.milli) * (PERIOD / 20);
        FluidStack steam = new FluidStack(TileArcaneBoiler.steam(), 1);
        int room = m.add(m.fluidOut, steam, base * (1 + wanted), false);
        int possible = (int) Math.min(room, water(m) * RATIO + l.steam);
        int level = Math.max(0, Math.min(wanted, possible / base - 1));
        int amount = Math.min(possible, base * (1 + level));
        if (amount <= 0) {
            sleep(m, l, room == 0 ? TileRecipeMachine.FULL : TileSoloMachine.NO_WATER);
            return;
        }
        // VT's private tanks only. No world or neighboring handler code between quote and commit.
        int made = m.add(m.fluidOut, steam, amount, true);
        if (made <= 0) {
            sleep(m, l, TileRecipeMachine.FULL);
            return;
        }
        int need = (made - l.steam + RATIO - 1) / RATIO;
        l.steam += RATIO * need - made;
        int ordinary = 0, debit = need;
        for (int i = 0; need > 0 && i < m.fluidIn.length; i++) {
            FluidStack f = m.fluidIn[i];
            if (!supply(f)) continue;
            int used = Math.min(f.amount, need);
            if (f.getFluid() == FluidRegistry.WATER) ordinary += used;
            f.amount -= used;
            if (f.amount == 0) m.fluidIn[i] = null;
            need -= used;
        }
        if (ordinary > 0) {
            // One operating interval for ordinary water. A mixed interval bills its ordinary fraction.
            l.milli = Math.min(SCALE_END, l.milli + (PERIOD * ordinary + debit - 1) / debit);
        }
        paid(m, l, level);
    }
}
