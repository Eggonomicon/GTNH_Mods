package com.valier.tweaks.machine;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.grid.GridEnergy;

import bartworks.common.loaders.ItemRegistry;
import bartworks.common.tileentities.multis.MTEManualTrafo;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.api.metatileentity.implementations.MTEHatchMaintenance;
import gregtech.common.blocks.ItemMachines;

/** Direct induction only. A physical stack links two real tiered sockets across two to eight windings. */
final class ManualWork extends SoloWork {
    private static final int ID = 12697;
    private static final String INPUT = "StepInput65", TAKEN = "StepAmps65",
        PAID = "StepBoost65", OUTPUT = "StepOutput65", CURSOR = "StepPort65";

    // No GT types on the controller, its state or these entry points.
    private static final class Parts {
        static Object machine() {
            if (MetaTileEntityIDs.ManualTrafo.ID != ID || ID >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity te = GregTechAPI.METATILEENTITIES[ID];
            return te != null && te.getClass() == MTEManualTrafo.class && ItemRegistry.BW_BLOCKS[2] != null
                && GregTechAPI.sBlockCasings1 != null ? te : null;
        }

        static ItemStack stack() {
            MTEManualTrafo te = (MTEManualTrafo) machine();
            if (te == null) return null;
            ItemStack s = te.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == ID
                && ItemMachines.getMetaTileEntity(s) == te ? s : null;
        }

        static int tier(ItemStack s, int i) {
            if (s == null || s.getItem() == null || s.stackSize <= 0 || s.stackSize > Math.min(64, s.getMaxStackSize())
                || s.hasTagCompound()) return -1;
            if (i == 0 || i == 1)
                return s.getItem() == Item.getItemFromBlock(ItemRegistry.BW_BLOCKS[2]) && s.getItemDamage() == 1 - i ? 0 : -1;
            if (i == 5)
                return s.getItem() == Item.getItemFromBlock(GregTechAPI.sBlockCasings1) && s.getItemDamage() == 2 ? 0 : -1;
            if (s.stackSize != 1 || i < 2 || i > 4) return -1;
            IMetaTileEntity raw = ItemMachines.getMetaTileEntity(s);
            if (raw == null) return -1;
            if (i == 2 && raw.getClass() == MTEHatchEnergy.class) return ((MTEHatchEnergy) raw).mTier;
            if (i == 3 && raw.getClass() == MTEHatchDynamo.class) return ((MTEHatchDynamo) raw).mTier;
            return i == 4 && raw.getClass() == MTEHatchMaintenance.class ? 0 : -1;
        }
    }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try {
            return Parts.stack();
        } catch (LinkageError | RuntimeException missing) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null;
    }

    private static boolean found;

    /** Once GregTech's own is there, it stays. */
    private static boolean supply() {
        if (found) return true;
        if (!MachineProfile.gregTech()) return false;
        try {
            return found = Parts.machine() != null;
        } catch (LinkageError | RuntimeException missing) {
            return false;
        }
    }

    static boolean slot(TileGrandMachine m, int i, ItemStack item) {
        if (!supply() || i < 0 || i >= 6) return false;
        int t = Parts.tier(item, i);
        return t >= 0 && t <= ItemVoltageCore.MAX;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        for (int i = 0; i < 6; i++) if (slot(null, i, s)) return true;
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    private static int tier(TileGrandMachine m, boolean input) {
        return input == (m.mode == 0) ? m.tier() - (m.length - 1) : m.tier();
    }

    private static boolean controls(TileGrandMachine m) {
        return m.mode >= 0 && m.mode <= 1 && m.length >= 3 && m.length <= 9 && m.tier() >= 3
            && m.tier() <= ItemVoltageCore.MAX && m.tier() >= m.length - 1 && m.facing >= 2 && m.facing <= 5
            && m.slots[TileSoloMachine.CORE] != null && m.slots[TileSoloMachine.CORE].stackSize == 1
            && m.slots[TileSoloMachine.CORE].getItemDamage() == m.tier();
    }

    private static int missing(TileGrandMachine m) {
        if (!(m.live instanceof Flow)) return lacks(m);
        Flow f = (Flow) m.live;
        boolean same = f.route == route(m);
        for (int i = 0; i < 6; i++) { // only new parts are looked at again
            ItemStack s = m.slots[i];
            int n = s == null ? 0 : s.stackSize;
            if (f.parts[i] == s && f.sizes[i] == n) continue;
            f.parts[i] = s;
            f.sizes[i] = n;
            same = false;
        }
        if (same) return f.lacks;
        f.route = route(m);
        return f.lacks = lacks(m);
    }

    private static int lacks(TileGrandMachine m) {
        int steps = m.length - 1;
        for (int i = 0; i < 6; i++) {
            ItemStack s = m.slots[i];
            int code = Parts.tier(s, i);
            int need = i == 0 ? 8 * steps : i == 1 ? steps : i == 5 ? 14 : 1;
            if (code < 0 || s.stackSize < need || (i == 2 || i == 3) && code != tier(m, i == 2)) return i;
        }
        return -1;
    }

    private static int route(TileGrandMachine m) {
        return (m.tier() << 12) | (m.length << 8) | (m.mode << 4) | m.facing;
    }

    static long capacity(TileGrandMachine m) {
        return controls(m) ? m.volts() + ItemVoltageCore.volts(m.tier() - m.length + 1) : 0;
    }

    private static boolean sameRoute(TileGrandMachine m) {
        return Double.isFinite(m.eu) && m.eu >= 0; // what it holds goes out at the new voltage after a change
    }

    @Override
    String note(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine) tile;
        if (!supply()) return "Manual transformer unavailable";
        if (!controls(m)) return "HV+ high core, one tier per ring";
        switch (missing(m)) {
            case 0: return "1: " + (8 * (m.length - 1)) + " transformer windings";
            case 1: return "2: " + (m.length - 1) + " ferrite cores";
            case 2: return "3: " + ItemVoltageCore.NAME[tier(m, true)] + " energy hatch";
            case 3: return "4: " + ItemVoltageCore.NAME[tier(m, false)] + " dynamo hatch";
            case 4: return "5: Maintenance hatch";
            case 5: return "6: 14 MV machine casings";
            default: return ItemVoltageCore.volts(tier(m, true)) + " V rear to "
                + ItemVoltageCore.volts(tier(m, false)) + " V up";
        }
    }

    private static final class Flow {
        final ItemStack[] parts = new ItemStack[6];
        final int[] sizes = new int[6];
        int route = -1, lacks;
        long retry;
        boolean busy;
    }

    /** A saved length is not evidence that a tower is connected in the current world. */
    static void formed(TileGrandMachine m) {
        if (!(m.live instanceof Flow)) m.live = new Flow();
    }

    // At most four chunks, regardless of height. Check the whole footprint before touching a neighbour.
    private static boolean loaded(TileGrandMachine m, World w) {
        if (w == null || w.isRemote || m.unloaded || m.isInvalid() || m.yCoord < 0 || m.yCoord + m.length >= 256
            || !(m.live instanceof Flow) || m.checkIn != 0 || m.job != null || m.redstone < 0 || m.redstone > 2) return false;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord - f.offsetX, z = m.zCoord - f.offsetZ, y = m.yCoord;
        return w.blockExists(x-1,y,z-1) && w.blockExists(x+1,y,z-1) && w.blockExists(x-1,y,z+1)
            && w.blockExists(x+1,y,z+1) && w.getTileEntity(m.xCoord,y,m.zCoord) == m && m.allowed();
    }

    /** The two rear service blocks on the floor are the only inlets. Three roof blocks point straight up. */
    static boolean port(TileGrandMachine m, TileMachinePart p, ForgeDirection side, boolean input) {
        if (!MachineProfile.gregTech() || m == null || p == null || side == null || p.owner != m || p.isInvalid()
            || p.getWorldObj() != m.getWorldObj() || !(m.live instanceof Flow) || !controls(m)) return false;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int dx = p.xCoord - m.xCoord, dz = p.zCoord - m.zCoord;
        int d = -(dx * f.offsetX + dz * f.offsetZ), a = Math.abs(dz * f.offsetX - dx * f.offsetZ);
        return input ? p.lets(TileMachineIO.POWER) && side == f.getOpposite() && d == 2 && a == 1 && p.yCoord == m.yCoord
            : side == ForgeDirection.UP && d == 1 && a <= 1 && p.yCoord == m.yCoord + m.length;
    }

    private static int boost(TileGrandMachine m) {
        int level = m.overclock;
        return level >= 1 && level <= 3 && Double.isFinite(m.charge) && m.charge >= m.drain(level) ? level : 0;
    }
    private static boolean at(NBTTagCompound n, String k, long tick) {
        return n.hasKey(k, 4) && n.getLong(k) == tick;
    }

    static long accept(TileGrandMachine m, TileMachinePart p, ForgeDirection side, long v, long amps) {
        if (v <= 0 || amps <= 0 || !port(m, p, side, true)) return 0;
        long limit = ItemVoltageCore.volts(tier(m, true));
        // Accept native line loss, never accept an entire lower tier.
        if (v > limit || v <= limit / 4 || ((Flow) m.live).busy || !sameRoute(m)) return 0;
        World w = m.getWorldObj();
        if (!loaded(m, w) || w.getTileEntity(p.xCoord,p.yCoord,p.zCoord) != p || !supply() || missing(m) >= 0) return 0;
        NBTTagCompound n = m.own;
        long now = w.getTotalWorldTime();
        boolean again = at(n, INPUT, now);
        int used = again ? n.getInteger(TAKEN) : 0;
        int paid = again ? n.getInteger(PAID) : 0;
        if (used < 0 || used >= 8 || paid < 0 || paid > 3 || used > 2 && paid == 0) return 0;
        int level = m.mode == 0 ? (paid != 0 ? paid : boost(m)) : 0;
        long accepted = PowerRules.accept(v, amps, limit, used, 2L * (level + 1), capacity(m) - m.eu);
        if (accepted == 0) return 0;
        if (paid == 0 && used + accepted > 2) {
            m.charge -= m.drain(level);
            paid = level;
        }
        m.eu += accepted * v;
        n.setLong(INPUT, now);
        n.setInteger(TAKEN, used + (int) accepted);
        n.setInteger(PAID, paid);
        m.saveSoon();
        return accepted;
    }

    private static void clear(TileGrandMachine m, int status) {
        m.used = 0;
        m.onMagic = false;
        m.level = 0;
        m.status = status;
        if (m.ledger != null) m.ledger.sent = 0;
    }

    @Override
    void stopped(TileSoloMachine tile) {
        clear((TileGrandMachine) tile, TileRecipeMachine.STOPPED);
    }

    @Override
    void tick(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine) tile;
        if (!(m.live instanceof Flow)) {
            clear(m, TileRecipeMachine.STOPPED);
            return;
        }
        Flow f = (Flow) m.live;
        if (f.busy) return;
        World w = m.getWorldObj();
        if (w == null || w.isRemote) return;
        NBTTagCompound n = m.own;
        long now = w.getTotalWorldTime();
        if (at(n, OUTPUT, now)) return;
        clear(m, TileRecipeMachine.IDLE);
        if (m.eu == 0) return;
        if (!controls(m) || !sameRoute(m) || !supply() || missing(m) >= 0) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        long v = ItemVoltageCore.volts(tier(m, false));
        boolean recent = at(n, INPUT, now) || at(n, INPUT, now - 1);
        if (recent) {
            m.status = TileRecipeMachine.RUNNING;
            int paid = n.getInteger(PAID);
            if (paid > 0 && paid <= 3 && m.mode == 0) m.level = paid;
            m.onMagic = m.level > 0;
        }
        if (m.eu < v || f.retry > now && f.retry - now <= 20) return;
        if (!loaded(m, w)) {
            m.status = TileRecipeMachine.STOPPED;
            m.level = 0;
            m.onMagic = false;
            return;
        }
        f.busy = true;
        n.setLong(OUTPUT, now);
        try {
            int level = m.mode == 1 ? boost(m) : 0;
            long feeRoute = route(m);
            long available = (long) m.eu;
            int limit = (int) Math.min(1L + level, available / v);
            int sent = 0;
            int start = Math.floorMod(n.getInteger(CURSOR), 3);
            for (int i = 0; i < 3 && sent < limit; i++) {
                if (i > 0 && (m.live != f || !controls(m) || route(m) != feeRoute || !loaded(m, w)
                    || !sameRoute(m) || missing(m) >= 0 || sent == 1 && boost(m) != level)) break;
                int index = (start + i) % 3;
                ForgeDirection front = ForgeDirection.getOrientation(m.facing);
                int x = m.xCoord - front.offsetX - (index - 1) * front.offsetZ;
                int z = m.zCoord - front.offsetZ + (index - 1) * front.offsetX;
                int y = m.yCoord + m.length;
                if (y >= 255 || !w.blockExists(x, y + 1, z)) continue;
                TileEntity cap = w.getTileEntity(x,y,z);
                if (!(cap instanceof TileMachinePart) || !port(m, (TileMachinePart) cap, ForgeDirection.UP, false)) continue;
                TileEntity te = w.getTileEntity(x, y + 1, z);
                if (te == null || te.isInvalid() || te == m || te.getWorldObj() != w || te.xCoord != x
                    || te.yCoord != y + 1 || te.zCoord != z || te instanceof TileMachinePart && ((TileMachinePart) te).owner == m) continue;
                int offer = limit - sent;
                // pushRated clamps the cable and receiver ratings and returns accepted whole-packet EU.
                long got = GridEnergy.pushRated(te, ForgeDirection.UP, v * offer, v, offer);
                if (got <= 0) continue;
                long debit = Math.min(got, v * offer);
                int count = (int) ((debit + v - 1) / v);
                m.eu -= debit;
                m.used += debit;
                if (sent <= 1 && sent + count > 1) {
                    m.charge = Math.max(0, m.charge - m.drain(level));
                    m.level = level;
                    m.onMagic = true;
                }
                sent += count;
                n.setInteger(CURSOR, (index + 1) % 3);
                m.ledger().sent = (long) m.used;
                m.status = TileRecipeMachine.RUNNING;
                m.saveSoon();
            }
            f.retry = sent == 0 ? now + 20 : 0;
        } finally {
            f.busy = false;
        }
    }
}
