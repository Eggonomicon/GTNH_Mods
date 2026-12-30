package com.valier.tweaks.machine;

import java.lang.ref.WeakReference;
import java.util.WeakHashMap;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.common.blocks.ItemMachines;
import gtPlusPlus.core.material.MaterialMisc;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTESolarTower;
import gtPlusPlus.xmod.gregtech.common.tileentities.misc.MTESolarHeater;

/** Solar Salt converter. A 200-tick sample may use only complete, unshared, live rings. */
final class SolarTowerWork extends SoloWork {
    static final int CYCLE = 200, LIMIT = 100_000, IGNITE = 30_000;
    private static final String HEAT = "HelioHeat68", EFF = "HelioRamp68", AGE = "HelioAge68",
        LAST = "HelioLast68", COUNT = "HelioField68";
    private static final int[] TOTAL = { 0, 36, 88, 156, 240, 340 };
    private static final int[] DX = new int[340], DZ = new int[340];

    static {
        int p = 0;
        for (int i = 1; i <= 5; i++) {
            int r = 5 + 2 * i;
            for (int z = -r; z <= r; z++) for (int x = -r; x <= r; x++) {
                int a = Math.abs(x), b = Math.abs(z);
                if (a + b > 2*r - 5 || a < r && b < r && a + b < 2*r - 5) continue;
                DX[p] = x;
                DZ[p++] = z;
            }
            if (p != TOTAL[i]) throw new IllegalStateException("Solar ring " + i);
        }
    }

    /** Optional GT classes never enter a tile field, signature or static initializer. */
    private static final class Native {
        static ItemStack part(int which) {
            GregtechItemList e = which == 0 ? GregtechItemList.Industrial_Solar_Tower
                : which == 1 ? GregtechItemList.Solar_Tower_Reflector
                : which == 2 ? GregtechItemList.Casing_SolarTower_Structural
                : which == 3 ? GregtechItemList.Casing_SolarTower_SaltContainment
                : which == 4 ? GregtechItemList.Casing_SolarTower_HeatContainment
                : GregtechItemList.Casing_ThermalContainment;
            ItemStack s = e.hasBeenSet() ? e.get(1L) : null;
            if (!plain(s) || s.stackSize != 1) return null;
            if (which >= 2) return s;
            Object raw = ItemMachines.getMetaTileEntity(s);
            int id = which == 0 ? MetaTileEntityIDs.Industrial_Solar_Tower.ID : MetaTileEntityIDs.Solar_Tower_Reflector.ID;
            return raw != null && raw.getClass() == (which == 0 ? MTESolarTower.class : MTESolarHeater.class)
                && id == 863 + which && s.getItemDamage() == id ? s : null;
        }

        static ItemStack hatch(int which) {
            ItemList e = which == 0 ? ItemList.Hatch_Input_EV : which == 1 ? ItemList.Hatch_Output_EV : ItemList.Hatch_Maintenance;
            ItemStack s = e.hasBeenSet() ? e.get(1L) : null;
            if (!plain(s) || s.stackSize != 1) return null;
            Object raw = ItemMachines.getMetaTileEntity(s);
            if (which == 0) return raw != null && raw.getClass() == MTEHatchInput.class && ((MTEHatchInput) raw).mTier == 4 ? s : null;
            if (which == 1) return raw != null && raw.getClass() == MTEHatchOutput.class && ((MTEHatchOutput) raw).mTier == 4 ? s : null;
            return raw != null && s.getItemDamage() == MetaTileEntityIDs.MAINTENANCE_HATCH.ID ? s : null;
        }

        static Fluid fluid(boolean hot) {
            Fluid f = (hot ? MaterialMisc.SOLAR_SALT_HOT : MaterialMisc.SOLAR_SALT_COLD).getFluid();
            return f != null && FluidRegistry.getFluid(f.getName()) == f ? f : null;
        }

        static boolean mirror(TileGrandMachine m, World w, TileEntity te, int x, int y, int z) {
            if (!(te instanceof IGregTechTileEntity) || te.isInvalid() || te.getWorldObj() != w
                || te.xCoord != x || te.yCoord != y || te.zCoord != z) return false;
            IGregTechTileEntity gt = (IGregTechTileEntity) te;
            if (gt.getMetaTileID() != 864 || gt.isDead() || gt.getWorld() != w || !m.owner.equals(gt.getOwnerUuid())) return false;
            Object raw = gt.getMetaTileEntity();
            if (raw == null || raw.getClass() != MTESolarHeater.class) return false;
            MTESolarHeater mirror = (MTESolarHeater) raw;
            return mirror.getBaseMetaTileEntity() == gt && !mirror.hasSolarTower() && mirror.canSeeSky();
        }
    }

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize > 0
            && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private static ItemStack get(int i) {
        if (!MachineProfile.gregTech()) return null;
        try {
            return i < 6 ? Native.part(i) : Native.hatch(i - 6);
        } catch (LinkageError | RuntimeException missing) {
            return null;
        }
    }

    static ItemStack donor() { return get(0); }
    static ItemStack reflector() { return get(1); }
    static ItemStack input() { return get(6); }
    static ItemStack output() { return get(7); }

    static Fluid salt(boolean hot) {
        if (!MachineProfile.gregTech()) return null;
        try {
            return Native.fluid(hot);
        } catch (LinkageError | RuntimeException missing) {
            return null;
        }
    }

    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        for (int i = 0; i < 9; i++) if (get(i) == null) return false;
        return salt(false) != null && salt(true) != null && salt(true) != salt(false);
    }

    static ItemStack stock(int i) {
        return i < 0 || i > 8 ? null : get(i < 4 ? 2 : i < 6 ? 3 : i == 6 ? 4 : i == 7 ? 5 : 8);
    }

    static boolean slot(TileGrandMachine m, int i, ItemStack s) {
        if (!plain(s)) return false;
        ItemStack expected = stock(i);
        return expected != null && s.isItemEqual(expected) && (i != 8 || s.stackSize == 1);
    }

    private final ItemStack[] pattern = { stock(0), stock(1), stock(2), stock(3), stock(4), stock(5), stock(6), stock(7), stock(8) };
    private final Fluid cold = salt(false), hot = salt(true);

    private boolean armed(TileGrandMachine m) {
        if (m.tier() < 4 || m.tier() > ItemVoltageCore.MAX || m.slots[TileSoloMachine.CORE] == null
            || m.slots[TileSoloMachine.CORE].stackSize != 1 || m.slots[TileSoloMachine.CORE].getItemDamage() != m.tier()) return false;
        int steel = 0, salt = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack s = m.slots[i];
            if (!plain(s) || pattern[i] == null || !s.isItemEqual(pattern[i])) return false;
            if (i < 4) steel += s.stackSize;
            else if (i < 6) salt += s.stackSize;
            else if (i == 8 ? s.stackSize != 1 : s.stackSize < 60) return false;
        }
        return steel >= 250 && salt >= 66;
    }

    @Override
    boolean ticks() { return true; }

    @Override
    boolean takes(Fluid f) { return f != null && f == cold; }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (mode != 0 || !plain(s)) return false;
        for (ItemStack required : pattern) if (required != null && required.isItemEqual(s)) return true;
        return false;
    }

    @Override
    String note(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine) tile;
        if (m.tier() < 4) return "EV core or higher";
        if (!armed(m)) return "Fit the solar casings and maintenance";
        if (m.status == TileRecipeMachine.FULL) return "Drain hot salt";
        if (m.status == TileSoloMachine.DRY) return "Supply untagged cold solar salt";
        return m.own.getInteger(HEAT) + " heat, " + m.own.getInteger(EFF) + "%, "
            + m.own.getInteger(COUNT) + " rings";
    }

    /** One non-owning server-side lease per real GT tile. Never call GT's set/clearSolarTower. */
    private static final WeakHashMap<TileEntity, Lease> BOOK = new WeakHashMap<>();
    private static final class Lease {
        final long at;
        final WeakReference<Bank> owner;
        Lease(long time, Bank b) { at = time; owner = new WeakReference<>(b); }
    }

    private static final class Bank {
        int age, display, shown;
        long last = Long.MIN_VALUE;
        final TileEntity[] field = new TileEntity[340];
    }

    static void formed(TileGrandMachine m) {
        if (m.live instanceof Bank) return;
        Bank b = new Bank();
        b.age = Math.max(0, Math.min(CYCLE - 1, m.own.getInteger(AGE)));
        if (m.own.hasKey(LAST, 4)) b.last = m.own.getLong(LAST);
        m.live = b;
    }

    static void save(TileGrandMachine m) {
        if (m.live instanceof Bank) {
            Bank b = (Bank) m.live;
            m.own.setInteger(AGE, b.age);
            m.own.setLong(LAST, b.last);
        }
    }

    @Override
    void stopped(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine) tile;
        save(m);
        m.level = 0;
        m.onMagic = false;
        m.used = 0;
    }

    /** All checks are on the same server tick. Unavailable rings never add heat. */
    private static int field(TileGrandMachine m, Bank bank, World w, int cx, int cz, long now) {
        int ok = 0, allowed = 0, p = 0;
        try {
            rings: for (int r = 1; r <= 5; r++) {
                for (; p < TOTAL[r]; p++) {
                    int x = cx + DX[p], z = cz + DZ[p], y = m.yCoord;
                    if (!w.blockExists(x, y, z)) break rings;
                    TileEntity te = w.getTileEntity(x, y, z);
                    if (!Native.mirror(m,w,te,x,y,z)) break rings;
                    int bit = 1 << (4 + (x >> 4) - (cx >> 4) + 3 * ((z >> 4) - (cz >> 4)));
                    if ((allowed & bit) == 0) {
                        if (!TeamScope.mayMine(m.owner,w,x,z)) break rings;
                        allowed |= bit;
                    }
                    Lease taken = BOOK.get(te);
                    if (taken != null && taken.owner.get() != bank && taken.at <= now && now - taken.at < CYCLE)
                        break rings;
                    bank.field[p] = te;
                }
                ok = r;
            }
            if (ok > 0) {
                Lease reservation = new Lease(now, bank);
                for (int i = 0; i < TOTAL[ok]; i++) BOOK.put(bank.field[i], reservation);
            }
            return ok;
        } catch (RuntimeException | LinkageError unavailable) {
            return 0;
        } finally {
            java.util.Arrays.fill(bank.field, 0, p, null);
        }
    }

    /** Where its nth mirror belongs. */
    static int[] mirror(TileGrandMachine m, int n) {
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        return new int[] { m.xCoord - 2 * f.offsetX + DX[n], m.yCoord, m.zCoord - 2 * f.offsetZ + DZ[n] };
    }

    static int nextHeat(int heat, int rings, boolean rain) {
        if (rings <= 0 || rings > 5) return Math.max(0, heat - 10);
        double efficiency = (7000.0 - Math.pow(Math.abs(heat - 50000), .8)) / 7000.0;
        int mirrors = TOTAL[rings] / (rain ? 2 : 1);
        int q = heat + (int) (mirrors * efficiency * (10 + (1 << (rings - 1))) * 1.1); // a tenth more than GregTech's
        return q > LIMIT ? LIMIT : Math.max(0, q - 10);
    }

    private int source(TileGrandMachine m) {
        if (cold != null) for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack f = m.fluidIn[i];
            if (f != null && f.tag == null && f.amount > 0 && f.amount <= m.fluidCap() && f.getFluid() == cold) return i;
        }
        return -1;
    }

    private int sink(TileGrandMachine m) {
        int free = -1;
        if (hot != null) for (int i = 0; i < m.fluidOut.length; i++) {
            FluidStack f = m.fluidOut[i];
            if (f == null) {
                if (free < 0) free = i;
            } else if (f.getFluid() == hot && f.tag == null && f.amount > 0 && f.amount < m.fluidCap()) return i;
        }
        return free;
    }

    private static int heat(TileGrandMachine m) {
        return Math.max(0, Math.min(LIMIT, m.own.getInteger(HEAT)));
    }

    private static int ramp(TileGrandMachine m) {
        return Math.max(0, Math.min(100, m.own.getInteger(EFF)));
    }

    private static void miss(TileGrandMachine m, Bank b, int status) {
        b.display = status;
        b.shown = 0;
        m.own.setInteger(COUNT, 0);
        m.own.setInteger(HEAT, nextHeat(heat(m),0,false));
    }

    private void pulse(TileGrandMachine m, Bank b, World w, long now) {
        if (m.facing < 2 || m.facing > 5 || m.length != 5 || m.checkIn != 0 || m.job != null || m.mode != 0
            || m.owner == null || m.yCoord < 0 || w.provider == null || w.provider.hasNoSky
            || m.yCoord + 10 >= w.getActualHeight() || !w.isDaytime()) {
            miss(m,b,TileRecipeMachine.IDLE);
            return;
        }
        if (!armed(m)) {
            miss(m,b,m.tier() < 4 ? TileSoloMachine.BETTER_CORE : TileSoloMachine.LACKS);
            return;
        }
        int src = source(m), dst = sink(m);
        if (src < 0 || dst < 0) {
            miss(m,b,src < 0 ? TileSoloMachine.DRY : TileRecipeMachine.FULL);
            return;
        }
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord - 2 * front.offsetX, z = m.zCoord - 2 * front.offsetZ, y = m.yCoord;
        if (!w.blockExists(x-2,y,z-2) || !w.blockExists(x+2,y,z-2) || !w.blockExists(x-2,y,z+2)
            || !w.blockExists(x+2,y,z+2) || w.getTileEntity(m.xCoord,y,m.zCoord) != m
            || !w.canBlockSeeTheSky(x,y+10,z) || !TeamScope.mayMine(m.owner,w,m.xCoord,m.zCoord)) {
            miss(m,b,TileSoloMachine.SEEKING);
            return;
        }
        BiomeGenBase biome = w.getBiomeGenForCoords(x,z);
        int rings = biome == null ? 0 : field(m,b,w,x,z,now);
        if (rings == 0) {
            miss(m,b,TileSoloMachine.SEEKING);
            return;
        }
        boolean rain = w.isRaining() && biome.rainfall > 0;
        int eff = ramp(m), from = heat(m);
        FluidStack in = m.fluidIn[src], out = m.fluidOut[dst];
        int stock = Math.min(in.amount, m.fluidCap() - (out == null ? 0 : out.amount));
        int amount = 0, heat = from, level = 0;
        b.shown = 0;
        for (int i = 0;; i++) { // each step on magic is a whole pulse more
            heat = nextHeat(heat, rings, rain);
            if (eff >= 100 && heat >= IGNITE) {
                int n = Math.min(stock - amount, heat);
                amount += n;
                heat -= n;
            }
            if (i >= level) {
                if (i > 0) break;
                level = m.overclock;
                double fee = level >= 1 && level <= 3 && heat < LIMIT ? CYCLE * m.drain(level) : 0;
                if (!(fee > 0) || !(m.charge >= fee)) {
                    level = 0;
                    break;
                }
                m.charge -= fee;
                b.shown = level;
            }
        }
        if (amount > 0) {
            if (out == null) m.fluidOut[dst] = new FluidStack(hot, amount);
            else out.amount += amount;
            in.amount -= amount;
            if (in.amount == 0) m.fluidIn[src] = null;
            m.changed = true;
        }
        m.own.setInteger(COUNT,rings);
        m.own.setInteger(HEAT,heat);
        m.own.setInteger(EFF, Math.min(100, eff + 2 * (1 + level))); // twice as quick as GregTech's
        b.display = TileRecipeMachine.RUNNING;
    }

    static boolean enabled(TileGrandMachine m) {
        if (m.redstone == 0) return true;
        World w = m.getWorldObj();
        int x = m.xCoord, y = m.yCoord, z = m.zCoord;
        // A power query can reach through a neighbouring conductor.
        return m.redstone >= 1 && m.redstone <= 2 && w != null
            && w.blockExists(x-2,y,z-2) && w.blockExists(x-2,y,z+2)
            && w.blockExists(x+2,y,z-2) && w.blockExists(x+2,y,z+2) && m.allowed();
    }

    @Override
    void tick(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine) tile;
        World w = m.getWorldObj();
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.STOPPED;
        if (w == null || w.isRemote || !(m.live instanceof Bank) || m.isInvalid() || m.unloaded
            || m.job != null || !MachineProfile.gregTech() || !enabled(m)) return;
        Bank b = (Bank) m.live;
        long now = w.getTotalWorldTime();
        if (b.last != now) {
            b.last = now;
            if (++b.age >= CYCLE) {
                b.age = 0;
                pulse(m,b,w,now);
                save(m);
                m.saveSoon();
            }
        }
        if (b.display == TileRecipeMachine.RUNNING && (w.provider == null || w.provider.hasNoSky || !w.isDaytime())) {
            b.display = TileRecipeMachine.IDLE;
            b.shown = 0;
        }
        m.status = b.display == 0 ? TileRecipeMachine.IDLE : b.display;
        m.level = b.shown;
        m.onMagic = m.level > 0;
    }
}
