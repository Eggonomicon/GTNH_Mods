package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.grid.GridEnergy;
import com.valier.tweaks.pipe.TeamScope;
import bartworks.API.BorosilicateGlass;
import gregtech.api.enums.ItemList;
import gregtech.api.metatileentity.implementations.MTEHatchDynamo;
import gregtech.api.metatileentity.implementations.MTEHatchEnergy;
import gregtech.common.blocks.ItemMachines;
import kekztech.common.Blocks;
import kekztech.common.TileEntities;
import kekztech.common.tileentities.MTELapotronicSuperCapacitor;

/** A local, hard-wired bank. No wireless access, item charging, drain from other controllers or EU conversion. */
final class LapotronicWork extends SoloWork {
    static final long MAX = 45L * 600_000_000_000L;
    /** GregTech's loses a part in 172,800,000 a tick. Ours half of that. */
    private static final long DAY_PERCENT = 345_600_000L;

    /** Loaded only with GT. Metadata is the real KekzTech block's capacitor index plus one. */
    private static final class Parts {
        static ItemStack donor() {
            MTELapotronicSuperCapacitor controller = TileEntities.lsc;
            if (controller == null || Blocks.lscLapotronicEnergyUnit == null) return null;
            ItemStack d = controller.getStackForm(1L);
            return d != null && d.getItemDamage() == 13106 && d.stackSize == 1 && !d.hasTagCompound()
                && ItemMachines.getMetaTileEntity(d) == controller ? d : null;
        }
        static int code(ItemStack s, int i) {
            if (s == null || s.getItem() == null || s.hasTagCompound() || s.stackSize < 1
                || s.stackSize > Math.min(64, s.getMaxStackSize())) return -1;
            int damage = s.getItemDamage();
            if (i == 0 || i == 3) {
                if (s.getItem() != Item.getItemFromBlock(Blocks.lscLapotronicEnergyUnit)) return -1;
                if (i == 0) return damage == 0 ? 0 : -1;
                return damage == 7 ? 4 : damage >= 1 && damage <= 4 ? damage + 4 : -1;
            }
            if (i == 1 || i == 2) {
                Block b = Block.getBlockFromItem(s.getItem());
                if (b == null || (b != BorosilicateGlass.getGlassBlock() && b != BorosilicateGlass.getGlassBlock2())
                    || damage < 0 || damage > 15) return -1;
                int tier = BorosilicateGlass.getTier(b, damage);
                return tier >= 3 ? tier : -1;
            }
            if (i < 4 || i > 5 || s.stackSize != 1) return -1;
            Object m = ItemMachines.getMetaTileEntity(s);
            int tier = -1;
            if (m != null && i == 4 && m.getClass() == MTEHatchEnergy.class) tier = ((MTEHatchEnergy)m).mTier;
            if (m != null && i == 5 && m.getClass() == MTEHatchDynamo.class) tier = ((MTEHatchDynamo)m).mTier;
            return tier >= 4 && tier <= 8 ? tier : -1;
        }
        static long unit(int tier) {
            int i = tier == 4 ? 6 : tier - 5;
            return MTELapotronicSuperCapacitor.Capacitor.VALUES[i].getProvidedCapacity().longValueExact();
        }
        static int glass(int tier) {
            return Math.max(3, MTELapotronicSuperCapacitor.Capacitor.VALUES[tier == 4 ? 6 : tier - 5].getMinimalGlassTier());
        }
    }

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try { return Parts.donor(); } catch (RuntimeException | LinkageError missing) { return null; }
    }
    static boolean available() {
        if (donor() == null) return false;
        try {
            return BorosilicateGlass.getGlassBlock() != null && ItemList.Hatch_Maintenance.hasBeenSet()
                && Parts.unit(4) == 60_000_000L && Parts.unit(8) == 600_000_000_000L;
        } catch (RuntimeException | LinkageError missing) { return false; }
    }
    static boolean slot(int i, ItemStack s) {
        if (!MachineProfile.gregTech() || i < 0 || i > 5) return false;
        try { return Parts.code(s, i) >= 0; } catch (RuntimeException | LinkageError missing) { return false; }
    }
    @Override boolean takes(ItemStack[] filter, int mode, ItemStack s) { return false; }
    @Override boolean ticks() { return true; }

    private static final class Bank {
        final Item[] item = new Item[6];
        final int[] meta = new int[6], count = new int[6];
        int grade, span, checked, missing = -1, retry;
        boolean known, busy;
        long capacity;
        boolean same(TileGrandMachine m) {
            if (!known || grade != m.tier() || span != m.length || m.clock < checked || m.clock - checked >= 20)
                return false;
            for (int i = 0; i < 6; i++) {
                ItemStack s = m.slots[i];
                if (s == null ? item[i] != null : s.getItem() != item[i] || s.getItemDamage() != meta[i]
                    || s.stackSize != count[i] || s.hasTagCompound()) return false;
            }
            return true;
        }
        void audit(TileGrandMachine m) {
            if (same(m)) return;
            grade = m.tier();
            span = m.length;
            checked = m.clock;
            known = true;
            capacity = 0;
            missing = -1;
            for (int i = 0; i < 6; ++i) {
                ItemStack s = m.slots[i];
                item[i] = s == null ? null : s.getItem();
                count[i] = s == null ? 0 : s.stackSize;
                meta[i] = s == null ? 0 : s.getItemDamage();
            }
            int n = span - 4;
            if (grade < 4 || grade > 8 || n < 1 || n > 5) return;
            try {
                missing = 0;
                if (Parts.code(m.slots[0], 0) < 0 || count[0] < 46) return;
                missing = 3;
                int tier = Parts.code(m.slots[3], 3);
                if (tier < 4 || count[3] < n * 9) return;
                missing = 1;
                int requiredGlass = 25 + n * 16;
                if (Parts.code(m.slots[1], 1) < Parts.glass(tier) || count[1] < Math.min(64, requiredGlass)) return;
                missing = 2;
                if (count[2] < requiredGlass - 64 || (item[2] != null && (item[1] != item[2]
                    || meta[1] != meta[2] || Parts.code(m.slots[2], 2) < Parts.glass(tier)))) return;
                for (int i = 4; i <= 5; ++i) {
                    missing = i;
                    if (Parts.code(m.slots[i], i) != grade) return;
                }
                long unit = Parts.unit(tier);
                if (unit <= 0 || unit > MAX / 45) return;
                capacity = unit * (n * 9L);
                missing = -1;
            } catch (RuntimeException | LinkageError missingParts) {
                capacity = 0;
            }
        }
    }

    static void formed(TileGrandMachine m) {
        if (!(m.live instanceof Bank)) m.live = new Bank();
    }
    private static boolean control(TileGrandMachine m) {
        ItemStack core = m.slots[TileSoloMachine.CORE];
        return m.live instanceof Bank && m.length >= 5 && m.length <= 9 && m.checkIn == 0
            && m.job == null && m.mode >= 0 && m.mode <= 2 && m.facing >= 2 && m.facing <= 5
            && ItemVoltageCore.is(core) && core.stackSize == 1 && m.tier() >= 4 && m.tier() <= 8
            && m.eu >= 0 && m.eu <= MAX && m.eu == (long)m.eu;
    }
    static long capacity(TileGrandMachine m) {
        if (!control(m)) return 0;
        Bank b = (Bank)m.live;
        b.audit(m);
        return b.capacity;
    }
    private static boolean loaded(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (w == null || w.isRemote || m.unloaded || m.isInvalid() || !MachineProfile.gregTech()
            || !MachineProfile.canRun(m) || !control(m) || m.owner == null || ((Bank)m.live).busy
            || m.redstone < 0 || m.redstone > 2 || m.yCoord < 0 || m.yCoord + m.length - 2 >= 256) return false;
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord - 2 * f.offsetX, z = m.zCoord - 2 * f.offsetZ, y = m.yCoord;
        return w.blockExists(x-2,y,z-2) && w.blockExists(x-2,y,z+2) && w.blockExists(x+2,y,z-2)
            && w.blockExists(x+2,y,z+2) && (m.redstone == 0 ||
                (w.blockExists(m.xCoord-2,y,m.zCoord-2) && w.blockExists(m.xCoord+2,y,m.zCoord-2)
                    && w.blockExists(m.xCoord-2,y,m.zCoord+2) && w.blockExists(m.xCoord+2,y,m.zCoord+2)))
            && w.getTileEntity(m.xCoord, y, m.zCoord) == m;
    }
    static boolean port(TileGrandMachine m, ForgeDirection d, boolean input) {
        return d != null && d.ordinal() < 6 && m.facing >= 2 && m.facing <= 5 && m.mode >= 0 && m.mode <= 2
            && (input ? d.ordinal() != m.facing && m.mode != 2 : d.ordinal() == m.facing && m.mode != 1);
    }
    static long requested(TileGrandMachine m, long v) {
        if (!loaded(m) || m.mode == 2 || v <= 0 || v > m.volts() || !m.allowed()) return 0;
        long now = m.getWorldObj().getTotalWorldTime();
        if (!BankPackets.valid(m.own, now)) return 0;
        long room = BankPackets.openingRoom(m.own, now, (long)m.eu, capacity(m));
        long amps = BankPackets.IN * (1L + BankPackets.affordable(m, now));
        return PowerRules.accept(v, amps, m.volts(), BankPackets.input(m.own, now), amps, room);
    }
    static long accept(TileGrandMachine m, ForgeDirection side, long v, long amps) {
        if (amps <= 0 || !port(m, side, true)) return 0;
        long accepted = Math.min(amps, requested(m, v));
        if (accepted <= 0) return 0;
        long now = m.getWorldObj().getTotalWorldTime();
        int level = BankPackets.required(BankPackets.input(m.own, now) + (int)accepted, BankPackets.IN);
        double price = BankPackets.price(m, now, level);
        if (price > 0 && (!(m.charge >= price) || !Double.isFinite(m.charge))) return 0;
        long received = accepted * v;
        m.charge -= price;
        m.eu += received;
        BankPackets.commit(m.own, now, (int)accepted, 0, received, 0, level, price);
        m.saveSoon();
        int was = m.status == TileRecipeMachine.RUNNING ? 1 + m.level : 0;
        show(m, now);
        // A cable may deliver after this controller's update. Publish the accepted level while it is still current.
        if (was != m.level + 1) m.sync();
        return accepted;
    }

    private static long push(TileGrandMachine m, Bank b, long tick) {
        long voltage = m.volts();
        long available = BankPackets.openingEnergy(m.own, tick, (long)m.eu);
        if (available < voltage || m.mode == 1 || BankPackets.output(m.own,tick) > 0
            || b.retry > m.clock && b.retry - m.clock <= 5) return 0;
        ForgeDirection front = ForgeDirection.getOrientation(m.facing);
        World world = m.getWorldObj();
        int x = m.xCoord + front.offsetX, y = m.yCoord, z = m.zCoord + front.offsetZ;
        b.retry = m.clock + 5;
        if (!world.blockExists(x, y, z) || !TeamScope.mayMine(m.owner, world, x, z)) return 0;
        TileEntity target = com.valier.tweaks.grid.PowerTag.front(m, world, x, y, z);
        if (target == null || target == m || target.isInvalid() || TileSoloMachine.of(target) == m) return 0;
        int max = BankPackets.OUT * (1 + BankPackets.affordable(m, tick));
        int offer = (int)Math.min(max, available / voltage);
        int reserveLevel = BankPackets.required(offer, BankPackets.OUT);
        double reserve = BankPackets.price(m, tick, reserveLevel);
        long budget = offer * voltage;
        double initialCharge = m.charge;
        if (reserve > 0 && (!(initialCharge >= reserve) || !Double.isFinite(initialCharge))) return 0;
        // Debit before calling the neighbor. A nested attempt cannot borrow the outgoing balance.
        b.busy = true;
        m.eu -= budget;
        m.charge -= reserve;
        long sent;
        try {
            sent = GridEnergy.pushRated(target, front, budget, voltage, offer);
        } finally {
            b.busy = false;
        }
        sent = Math.max(0L, Math.min(budget, sent));
        int sentAmps = (int)((sent + voltage - 1) / voltage);
        int level = BankPackets.required(sentAmps, BankPackets.OUT);
        double payable = BankPackets.price(m, tick, level);
        m.eu += budget - sent;
        m.charge += reserve - Math.min(reserve, payable);
        if (sentAmps > 0) {
            BankPackets.commit(m.own, tick, 0, sentAmps, 0, sent, level, Math.min(reserve, payable));
            b.retry = 0;
        }
        return sent;
    }

    private static void show(TileGrandMachine m, long now) {
        boolean flow = BankPackets.input(m.own, now) > 0 || BankPackets.output(m.own, now) > 0;
        m.level = flow ? BankPackets.boost(m.own, now) : 0;
        m.onMagic = m.level > 0;
        m.status = flow ? TileRecipeMachine.RUNNING : TileRecipeMachine.IDLE;
        m.used = 0;
    }
    @Override void tick(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine)tile;
        if (m.live instanceof Bank && ((Bank)m.live).busy) return;
        if (!m.changed && (m.eu == 0 && m.status == TileRecipeMachine.IDLE
            || m.status == TileSoloMachine.LACKS && m.clock % 20 != 0)) return;
        m.changed = false;
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.STOPPED;
        if (m.tier() < 4 || m.tier() > 8) { m.status = TileSoloMachine.BETTER_CORE; return; }
        if (!loaded(m) || !m.allowed()) return;
        long now = m.getWorldObj().getTotalWorldTime();
        if (!BankPackets.valid(m.own, now)) return;
        long cap = capacity(m);
        if (cap == 0) { m.status = TileSoloMachine.LACKS; return; }
        if (!BankPackets.ran(m.own, now) && m.eu > 0) {
            // Once a tick, independent opening balance and room, then the native fully maintained loss.
            BankPackets.finish(m.own, now);
            push(m, (Bank)m.live, now);
            long loss = Math.max(cap, (long)m.eu) / DAY_PERCENT;
            m.eu -= Math.min((long)m.eu, loss);
            m.saveSoon();
        }
        show(m, now);
    }

    @Override String note(TileSoloMachine tile) {
        TileGrandMachine m = (TileGrandMachine)tile;
        if (!control(m)) return "Fit an EV to UV core and matching hatches";
        long cap = capacity(m);
        switch (((Bank)m.live).missing) {
            case 0: return "1: 46 Lapotronic casings";
            case 1: case 2: return "2-3: " + (25 + 16 * (m.length - 4)) + " matching borosilicate glass, slot 2 first";
            case 3: return "4: " + (9 * (m.length - 4)) + " same-grade EV to UV cells";
            case 4: return "5: matching energy hatch";
            case 5: return "6: matching dynamo hatch";
            default:
                if (m.eu > cap) return "Excess retained. Supply to drain down";
                return "Front: " + m.volts() + " V  |  Loss: " + cap / DAY_PERCENT + " EU/t";
        }
    }
}
