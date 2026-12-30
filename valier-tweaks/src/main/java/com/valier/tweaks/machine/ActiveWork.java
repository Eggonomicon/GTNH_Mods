package com.valier.tweaks.machine;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.grid.GridEnergy;
import com.valier.tweaks.pipe.TeamScope;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.common.blocks.ItemMachines;
import tectech.thing.CustomItemList;
import tectech.thing.metaTileEntity.hatch.MTEHatchDynamoMulti;
import tectech.thing.metaTileEntity.hatch.MTEHatchEnergyMulti;
import tectech.thing.metaTileEntity.multi.MTEActiveTransformer;

/** Two independent hard-wired EU outputs. All stored EU lives in the ordinary machine buffer. */
final class ActiveWork extends SoloWork {
    private static final long MAX = 8L * 2 * 524288 * 64 * 4;
    private static final String T = "PassAt83", I = "PassIn83", V = "PassV83", A = "PassA83";
    private static final String O = "PassOut83", L = "PassBoost83", PAID = "PassCost83";
    private static final String ADD = "PassAdded83", SENT = "PassTaken83", DONE = "PassRan83";
    private static final String FIRST = "PassRight83";

    private static final class Parts {
        static ItemStack donor() {
            if (!CustomItemList.Machine_Multi_Transformer.hasBeenSet()) return null;
            ItemStack s = CustomItemList.Machine_Multi_Transformer.get(1L);
            return exact(s, 15300) && ItemMachines.getMetaTileEntity(s) instanceof MTEActiveTransformer ? s : null;
        }
        static boolean exact(ItemStack s, int d) {
            return s != null && s.getItem() != null && s.stackSize == 1 && !s.hasTagCompound() && s.getItemDamage() == d;
        }
        static ItemStack coil() {
            if (!ItemList.Casing_Coil_Superconductor.hasBeenSet()) return null;
            ItemStack s = ItemList.Casing_Coil_Superconductor.get(1L);
            return exact(s, 15) ? s : null;
        }
        static Item casing() {
            if (!CustomItemList.eM_Power.hasBeenSet()) return null;
            ItemStack s = CustomItemList.eM_Power.get(1L);
            return exact(s, 0) ? s.getItem() : null;
        }

        /** Tier in the upper bits, rated working amperage below. No wireless, debug or programmable subclasses. */
        static int rating(int slot, ItemStack s) {
            if (s == null || s.getItem() == null || s.stackSize < 1 || s.hasTagCompound()
                || s.stackSize > s.getMaxStackSize() || slot < 0 || slot > 3) return -1;
            if (slot == 0)
                return s.getItemDamage() == 0 && s.getItem() == casing() && s.stackSize <= 64 ? 0 : -1;
            if (s.stackSize > 4 || !(s.getItem() instanceof ItemMachines)) return -1;
            Object h = ItemMachines.getMetaTileEntity(s);
            if (h == null) return -1;
            int tier, amps;
            if (slot == 1 && h.getClass() == MTEHatchEnergy.class) {
                tier = ((MTEHatchEnergy)h).mTier;
                amps = 2;
            } else if (slot >= 2 && h.getClass() == MTEHatchDynamo.class) {
                tier = ((MTEHatchDynamo)h).mTier;
                amps = 1;
            } else if (slot == 1 && h.getClass() == MTEHatchEnergyMulti.class) {
                MTEHatchEnergyMulti e = (MTEHatchEnergyMulti)h;
                tier = e.mTier;
                amps = e.maxAmperes;
                if (!multi(amps) || e.getAmperes() != amps) return -1;
            } else if (slot >= 2 && h.getClass() == MTEHatchDynamoMulti.class) {
                MTEHatchDynamoMulti d = (MTEHatchDynamoMulti)h;
                tier = d.mTier;
                amps = d.maxAmperes;
                if (!multi(amps) || d.getAmperes() != amps) return -1;
            } else return -1;
            return tier >= 1 && tier <= 8 ? tier * 256 + amps : -1;
        }
        private static boolean multi(int amps) { return amps == 4 || amps == 16 || amps == 64; }
    }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try { return Parts.donor(); } catch (RuntimeException | LinkageError missing) { return null; }
    }
    static ItemStack coil() {
        if (!MachineProfile.gregTech()) return null;
        try { return Parts.coil(); } catch (RuntimeException | LinkageError missing) { return null; }
    }
    static boolean available() {
        if (!MachineProfile.gregTech()) return false;
        try { return Parts.casing() != null && Parts.coil() != null && Parts.donor() != null; }
        catch (RuntimeException | LinkageError missing) { return false; }
    }
    static boolean slot(int slot, ItemStack s) {
        if (!MachineProfile.gregTech()) return false;
        try { return Parts.rating(slot, s) >= 0; } catch (RuntimeException | LinkageError missing) { return false; }
    }
    @Override boolean takes(ItemStack[] filter, int mode, ItemStack s) { return false; }
    @Override boolean ticks() { return true; }

    private static final class Bus {
        final Item[] item = new Item[4];
        final int[] meta = new int[4], count = new int[4], amps = new int[4];
        final long[] volts = new long[4];
        int grade, checked, missing = -1;
        boolean known, busy;
        long cap, retry;
        /** What its hatches there carry together. Magic multiplies it. */
        int base(int i) {
            return amps[i] * count[i];
        }
        boolean same(TileGrandMachine m) {
            if (!known || grade != m.tier() || m.clock < checked || m.clock - checked >= 20) return false;
            for (int i = 0; i < 4; i++) {
                ItemStack s = m.slots[i];
                if (s == null ? item[i] != null : s.getItem() == null || s.getItem() != item[i]
                    || s.stackSize != count[i] || s.getItemDamage() != meta[i] || s.hasTagCompound()) return false;
            }
            return true;
        }
        void audit(TileGrandMachine m) {
            if (same(m)) return;
            checked = m.clock;
            grade = m.tier();
            known = true;
            cap = 0;
            missing = -1;
            for (int i = 0; i < 4; i++) {
                ItemStack s = m.slots[i];
                item[i] = s == null ? null : s.getItem();
                meta[i] = s == null ? 0 : s.getItemDamage();
                count[i] = s == null ? 0 : s.stackSize;
                // Invalid tagged fittings must be checked again after the tag is removed.
                if (s != null && s.hasTagCompound()) known = false;
            }
            try {
                if (!available()) return;
                for (int i = 0; i < 4; ++i) {
                    missing = i;
                    int r = Parts.rating(i, m.slots[i]);
                    if (r < 0 || (i == 0 && count[i] < 22) || (r >> 8) > grade) return;
                    amps[i] = r & 255;
                    volts[i] = ItemVoltageCore.volts(r >> 8);
                }
                // TT nominal input rating is 1 A for regular hatches, even though they physically accept 2 A.
                long input = volts[1] * count[1] * (amps[1] == 2 ? 1 : amps[1]);
                long output = volts[2] * amps[2] * count[2] + volts[3] * amps[3] * count[3];
                cap = 8L * Math.max(input, output);
                missing = -1;
            } catch (RuntimeException | LinkageError missingParts) { cap = 0; }
        }
    }

    static void formed(TileGrandMachine m) {
        if (!(m.live instanceof Bus)) m.live = new Bus();
    }
    private static boolean controls(TileGrandMachine m) {
        ItemStack core = m.slots[TileSoloMachine.CORE];
        return m.live instanceof Bus && m.checkIn == 0 && m.length == 3 && m.job == null
            && m.mode >= 0 && m.mode <= 2 && m.facing >= 2 && m.facing <= 5
            && ItemVoltageCore.is(core) && !core.hasTagCompound() && core.stackSize == 1 && m.tier() >= 6 && m.tier() <= 8
            && m.eu >= 0 && m.eu <= MAX && m.eu == (long)m.eu;
    }
    static long capacity(TileGrandMachine m) {
        if (!controls(m)) return 0;
        Bus b = (Bus)m.live;
        b.audit(m);
        return b.cap;
    }
    static int inputAmps(TileGrandMachine m) {
        return capacity(m) > 0 ? ((Bus)m.live).base(1) : 0;
    }
    private static boolean loaded(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.unloaded || m.isInvalid() || !MachineProfile.gregTech()
            || !MachineProfile.canRun(m) || !controls(m) || m.owner == null || ((Bus)m.live).busy
            || m.redstone < 0 || m.redstone > 2 || m.yCoord < 0 || m.yCoord > 253) return false;
        int x = m.xCoord, y = m.yCoord, z = m.zCoord;
        return w.blockExists(x-2,y,z-2) && w.blockExists(x-2,y,z+2)
            && w.blockExists(x+2,y,z-2) && w.blockExists(x+2,y,z+2)
            && w.getTileEntity(x,y,z) == m && m.allowed();
    }

    private static ForgeDirection face(ForgeDirection f, int slot) {
        if (slot == 1) return f.getOpposite();
        int sign = slot == 2 ? 1 : -1;
        if (f.offsetZ != 0) return -f.offsetZ * sign > 0 ? ForgeDirection.EAST : ForgeDirection.WEST;
        return f.offsetX * sign > 0 ? ForgeDirection.SOUTH : ForgeDirection.NORTH;
    }
    static boolean port(TileGrandMachine m, TileMachinePart p, ForgeDirection side, boolean input) {
        if (!MachineProfile.gregTech() || m == null || p == null || side == null || p.owner != m
            || p.isInvalid() || p.getWorldObj() != m.getWorldObj() || !controls(m) || !p.lets(TileMachineIO.POWER))
            return false;
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        int i = input ? 1 : side == face(front, 2) ? 2 : 3;
        return side == face(front, i) && (input || m.mode == 0 || m.mode == i-1)
            && p.xCoord == m.xCoord-front.offsetX+side.offsetX && p.yCoord == m.yCoord
            && p.zCoord == m.zCoord-front.offsetZ+side.offsetZ;
    }

    private static boolean now(NBTTagCompound n, long tick) {
        return n.hasKey(T, 4) && n.getLong(T) == tick;
    }
    private static boolean valid(NBTTagCompound n, long t) {
        if (!now(n,t)) return true;
        int a = n.getInteger(A), in = n.getInteger(I), out = n.getInteger(O), level = n.getInteger(L);
        long add = n.getLong(ADD), sent = n.getLong(SENT), v = n.getLong(V);
        double cost = n.getDouble(PAID);
        return a >= 2 && a <= 256 && v >= 32 && v <= 524288
            && in >= 0 && out >= 0 && level >= 0 && level <= 3 && in <= a * (1 + level) && out <= 512 * (1 + level)
            && add >= in && add <= v * in && sent >= out && sent <= 524310L * out
            && cost >= 0 && cost <= 64 && (level == 0 ? cost == 0 : cost >= 12);
    }
    private static void record(TileGrandMachine m, Bus b, long tick, int in, int out, long add, long sent, int level, double charge) {
        NBTTagCompound n = m.own;
        if (!now(n,tick)) {
            n.setLong(T,tick);
            n.setInteger(I,0);
            n.setInteger(O,0);
            n.setInteger(L,0);
            n.setLong(V,b.volts[1]);
            n.setInteger(A,b.base(1));
            n.setLong(ADD,0);
            n.setLong(SENT,0);
            n.setDouble(PAID,0);
        }
        n.setInteger(I,n.getInteger(I)+in);
        n.setInteger(O,n.getInteger(O)+out);
        n.setInteger(L,Math.max(n.getInteger(L),level));
        n.setLong(ADD,n.getLong(ADD)+add);
        n.setLong(SENT,n.getLong(SENT)+sent);
        n.setDouble(PAID,n.getDouble(PAID)+charge);
        m.saveSoon();
    }
    private static double price(TileGrandMachine m, long t, int level) {
        if (level == 0) return 0;
        return Math.max(0, m.drain(level) - (now(m.own,t) ? m.own.getDouble(PAID) : 0));
    }
    private static int copies(TileGrandMachine m, Bus b, long t, int i) {
        int k = m.overclock;
        if (k < 1 || k > 3 || !Double.isFinite(m.charge) || m.charge < 0) return 1;
        while (k > 0) {
            if (m.drain(k) > 0 && m.drain(k) <= 64 && m.charge >= price(m,t,k)) return k + 1;
            --k;
        }
        return 1;
    }

    static long accept(TileGrandMachine m, TileMachinePart p, ForgeDirection side, long v, long amps) {
        if (v <= 0 || amps <= 0 || !port(m,p,side,true) || !loaded(m)) return 0;
        Bus b = (Bus)m.live;
        World w = m.getWorldObj();
        long tick = w.getTotalWorldTime(), cap = capacity(m);
        if (cap == 0 || v > b.volts[1] || !valid(m.own,tick)
            || w.getTileEntity(p.xCoord,p.yCoord,p.zCoord) != p
            || !TeamScope.mayMine(m.owner,w,p.xCoord,p.zCoord)) return 0;
        boolean active = now(m.own,tick);
        if (active && (m.own.getLong(V) != b.volts[1] || m.own.getInteger(A) != b.base(1))) return 0;
        long room = cap - (long)m.eu - (active ? m.own.getLong(SENT) : 0L);
        int used = active ? m.own.getInteger(I) : 0;
        long limit = b.base(1) * copies(m,b,tick,1);
        int take = (int)PowerRules.accept(v, amps, b.volts[1], used, limit, room);
        if (take <= 0) return 0;
        int level = (used + take - 1) / b.base(1);
        double fee = price(m,tick,level);
        if (fee > 0 && !(m.charge >= fee)) return 0;
        m.eu += v * take;
        m.charge -= fee;
        record(m,b,tick,take,0,v*take,0,level,fee);
        int prev = m.status == TileRecipeMachine.RUNNING ? 1 + m.level : 0;
        show(m,tick);
        if (1 + m.level != prev) m.sync();
        return take;
    }

    /** Half of TecTech's loss, on accepted packets, not the entire offered tranche. */
    static long cost(long v, int amps) {
        long eu = v * amps;
        return eu + Math.max(eu / 49152L, (amps + 1) / 2);
    }
    private static long push(TileGrandMachine m, Bus b, long tick, int i) {
        if (m.live != b || !loaded(m) || !b.same(m) || b.cap <= 0 || (m.mode != 0 && m.mode != i-1)) return 0;
        World w = m.getWorldObj();
        ForgeDirection front = ForgeDirection.getOrientation(m.facing), side = face(front,i);
        int x = m.xCoord-front.offsetX+side.offsetX, y = m.yCoord, z = m.zCoord-front.offsetZ+side.offsetZ;
        TileEntity p = w.getTileEntity(x,y,z);
        if (!(p instanceof TileMachinePart) || !port(m,(TileMachinePart)p,side,false)) return 0;
        x += side.offsetX;
        z += side.offsetZ;
        if (!w.blockExists(x,y,z) || !TeamScope.mayMine(m.owner,w,x,z)) return 0;
        TileEntity sink = w.getTileEntity(x,y,z);
        if (sink == null || sink.isInvalid() || sink.getWorldObj() != w || sink.xCoord != x || sink.yCoord != y
            || sink.zCoord != z || sink == m || sink instanceof TileMachinePart && ((TileMachinePart)sink).owner == m) return 0;
        long available = (long)m.eu - (now(m.own,tick) ? m.own.getLong(ADD) : 0);
        long v = b.volts[i];
        int base = b.base(i), max = base * copies(m,b,tick,i);
        // Find the largest payable whole offer in <=9 steps, including the integer native loss.
        int low = 0, high = max;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (cost(v,mid) <= available) low = mid;
            else high = mid - 1;
        }
        if (low == 0) return 0;
        long debit = cost(v,low);
        double reserve = price(m,tick,(low - 1) / base);
        if (reserve > 0 && !(m.charge >= reserve)) return 0;
        // Reserve before calling a foreign endpoint. On an exceptional return retain the reservation:
        // a neighbour may already have consumed it. No second pass can run this tick.
        b.busy = true;
        m.eu -= debit;
        m.charge -= reserve;
        long accepted;
        try {
            accepted = GridEnergy.pushRated(sink, side, v * low, v, low);
        } finally {
            b.busy = false;
        }
        accepted = Math.max(0,Math.min(v * low,accepted));
        int delivered = (int)((accepted + v - 1) / v);
        int level = delivered == 0 ? 0 : (delivered-1) / base;
        long paidEU = cost(v,delivered);
        double actual = Math.min(reserve,price(m,tick,level));
        m.eu += debit - paidEU;
        m.charge += reserve - actual;
        if (delivered > 0) record(m,b,tick,0,delivered,0,paidEU,level,actual);
        return accepted;
    }

    private static void show(TileGrandMachine m, long t) {
        boolean flow = now(m.own,t) && (m.own.getInteger(I) > 0 || m.own.getInteger(O) > 0);
        m.status = flow ? TileRecipeMachine.RUNNING : TileRecipeMachine.IDLE;
        m.used = 0;
        m.level = flow ? m.own.getInteger(L) : 0;
        m.onMagic = m.level > 0;
    }
    @Override void tick(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine)tile;
        if (m.live instanceof Bus && ((Bus)m.live).busy) return;
        if (!m.changed && m.status != TileRecipeMachine.RUNNING &&
            (m.eu == 0 && m.status == TileRecipeMachine.IDLE || m.clock % 20 != 0 &&
             (m.status != TileRecipeMachine.IDLE || m.live instanceof Bus && m.eu <= ((Bus)m.live).cap / 2))) return;
        m.changed = false;
        m.used = m.level = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.STOPPED;
        if (m.tier() < 6 || m.tier() > 8) { m.status = TileSoloMachine.BETTER_CORE; return; }
        if (!loaded(m)) return;
        Bus b = (Bus)m.live;
        World w = m.getWorldObj();
        long t = w.getTotalWorldTime();
        if (!valid(m.own,t)) return;
        long cap = capacity(m);
        if (cap == 0) { m.status = TileSoloMachine.LACKS; return; }
        long opening = (long)m.eu - (now(m.own,t) ? m.own.getLong(ADD) : 0);
        if (opening > cap / 2 && (!m.own.hasKey(DONE,4) || m.own.getLong(DONE) != t)
            && (t >= b.retry || b.retry - t > 5)) {
            m.own.setLong(DONE,t);
            int first = m.own.getInteger(FIRST) == 0 ? 2 : 3;
            long out = push(m,b,t,first);
            out += push(m,b,t,5-first);
            if (out > 0) {
                m.own.setInteger(FIRST,first == 2 ? 1 : 0);
                b.retry = 0;
            } else b.retry = t + 5;
        }
        show(m,t);
    }

    @Override String note(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine)tile;
        if (!controls(m)) return "Fit a LuV, ZPM or UV core";
        Bus b = (Bus)m.live;
        long cap = capacity(m);
        switch (b.missing) {
            case 0: return "1: fit 22 power casings";
            case 1: return "2: rear energy hatch, LV to core";
            case 2: return "3: left dynamo, LV to core";
            case 3: return "4: right dynamo, LV to core";
            default:
                if (cap == 0) return "Native components unavailable";
                if (m.eu <= cap / 2) return "Prime above " + cap / 2 + " EU";
                return "In " + b.volts[1] + " V | L " + b.volts[2] + " V | R " + b.volts[3] + " V";
        }
    }
}
