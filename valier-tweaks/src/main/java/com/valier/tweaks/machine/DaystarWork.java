package com.valier.tweaks.machine;

import java.math.BigInteger;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.grid.GridEnergy;

import gregtech.api.enums.ItemList;
import gregtech.common.misc.WirelessNetworkManager;
import gtnhintergalactic.config.IGConfig;

/**
 * 2.25.0, the Daystar Array: instead of the Dyson Swarm Ground Unit. Twice the EU a module, no computer, half the modules lost and
 * half the coolant, and a world with little sun is as good as the Overworld. What nobody takes is not made, and then nothing is
 * used up. A tick is one push of EU; to the wireless network one entry a second. Modules, coolant and losses are counted by the minute.
 */
final class DaystarWork extends GrandWork {

    static final int MIN_TIER = 10, MINUTE = 1200, FRONT = 0, WIRELESS = 1, RECALL = 2, AMPS = 4096;
    static final double MORE = 2, LESS = .5;
    /** Computation a second that GregTech's takes at most. Ours loses modules as if it had it, and then half of that. */
    static final double COMPUTER = 100_000;
    static final String SWARM = "Swarm", COOL = "Cool", WORN = "Worn";

    static boolean available() {
        return MachineProfile.gregTech() && cpw.mods.fml.common.Loader.isModLoaded("gtnhintergalactic") && ItemList.DysonSwarmModule.hasBeenSet() && donor() != null;
    }

    static ItemStack donor() {
        return MachineProfile.gregTech() && ItemList.DysonSwarmController.hasBeenSet() ? ItemList.DysonSwarmController.get(1) : null;
    }

    static boolean module(ItemStack s) {
        ItemStack m = s == null || s.getItem() == null ? null : ItemList.DysonSwarmModule.get(1);
        return m != null && s.getItem() == m.getItem() && s.getItemDamage() == m.getItemDamage();
    }

    static int most() {
        return IGConfig.dysonSwarm.maxModules;
    }

    static int swarm(TileGrandMachine m) {
        return m.own.getInteger(SWARM);
    }

    /** Coolant a minute. */
    static FluidStack coolant() {
        FluidStack f = IGConfig.dysonSwarm.getCoolantStack();
        return f == null ? null : new FluidStack(f, Math.max(1, (int) (f.amount * LESS / 60)));
    }

    /** Modules lost in an hour. */
    static double lost(int n) {
        IGConfig.DysonSwarm c = IGConfig.dysonSwarm;
        return c.destroyModuleA <= 0 ? 0 : LESS * n * 2 * c.destroyModuleChance / (Math.exp(-c.destroyModuleA * (n - 1)) + Math.exp(c.destroyModuleB * COMPUTER));
    }

    /** As GregTech's: how much sun there is. Never less than in the Overworld. */
    static double sun(World w) {
        WorldProvider p = w.provider;
        String at = p instanceof micdoodle8.mods.galacticraft.api.world.IOrbitDimension ? ((micdoodle8.mods.galacticraft.api.world.IOrbitDimension) p).getPlanetToOrbit() : String.valueOf(p.dimensionId);
        return Math.max(1, IGConfig.dysonSwarm.getPowerFactor(at));
    }

    static long power(int n, double sun) {
        return (long) (n * (double) IGConfig.dysonSwarm.euPerModule * MORE * sun);
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return mode != RECALL && module(s);
    }

    @Override
    boolean takes(Fluid f) {
        FluidStack c = coolant();
        return c != null && f == c.getFluid();
    }

    @Override
    String[] pages() {
        return new String[0];
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        int n = swarm(m);
        if (m.status == TileSoloMachine.BETTER_CORE) return "UEV core or higher";
        if (m.mode == RECALL) return n == 0 ? "All modules are back" : String.format("Recalling, %,d modules left", n);
        if (n == 0) return "Put in Dyson Swarm Modules";
        if (m.status == TileSoloMachine.LACKS) return String.format("Lacks %,d mB of %s", coolant().amount, coolant().getLocalizedName());
        if (m.status == TileRecipeMachine.FULL) return m.mode == WIRELESS ? "No wireless network" : "Nothing at the front takes EU";
        return String.format("%,d modules, %.1f lost/h", n, lost(n));
    }

    /** What lies in it joins the swarm, or comes back from it. */
    private static void move(TileGrandMachine m) {
        int n = swarm(m), was = n;
        if (m.mode == RECALL) {
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT && n > 0; i++) {
                if (m.slots[i] != null && (!module(m.slots[i]) || m.slots[i].stackSize >= 64)) continue;
                int give = Math.min(n, 64 - (m.slots[i] == null ? 0 : m.slots[i].stackSize));
                if (m.slots[i] == null) m.slots[i] = ItemList.DysonSwarmModule.get(give);
                else m.slots[i].stackSize += give;
                n -= give;
            }
        } else for (int i = 0; i < TileRecipeMachine.IN && n < most(); i++) if (module(m.slots[i])) {
            int take = Math.min(m.slots[i].stackSize, most() - n);
            m.slots[i].stackSize -= take;
            if (m.slots[i].stackSize <= 0) m.slots[i] = null;
            n += take;
        }
        if (n == was) return;
        m.own.setInteger(SWARM, n);
        m.changed = true;
        m.saveSoon();
    }

    @Override
    void tick(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        World w = m.getWorldObj();
        if (w == null || w.isRemote) return;
        PowerLedger l = m.ledger();
        boolean second = m.clock % 20 == 0, running = m.status == TileRecipeMachine.RUNNING;
        if (!second && (m.mode == WIRELESS || !running && !m.changed)) return; // the last second's stands
        m.changed = false;
        m.used = 0;
        m.level = 0;
        m.onMagic = false;
        l.sent = 0;
        if (m.tier() < MIN_TIER) {
            m.status = TileSoloMachine.BETTER_CORE;
            return;
        }
        if (second) move(m);
        int n = swarm(m);
        m.status = TileRecipeMachine.IDLE;
        if (n == 0 || m.mode == RECALL) return;
        if (!m.allowed()) {
            m.status = TileRecipeMachine.STOPPED;
            return;
        }
        NBTTagCompound own = m.own;
        int cool = own.getInteger(COOL), ticks = m.mode == WIRELESS ? 20 : 1;
        FluidStack need = coolant();
        if (cool <= 0 && need != null && has(m, need.getFluid()) < need.amount) {
            m.status = TileSoloMachine.LACKS;
            return;
        }
        int level = PowerRules.boost(m.overclock, m.charge, m.drain(m.overclock) * ticks);
        if (!(m.live instanceof Double)) m.live = sun(w);
        long base = power(n, (Double) m.live), sent;
        if (m.mode == WIRELESS) sent = beam(m, base * (1 + level) * ticks);
        else sent = push(m, w, base * (1 + level));
        if (sent <= 0) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        if (cool <= 0) { // the next minute is paid
            if (need != null) use(m, need.getFluid(), need.amount);
            cool += MINUTE;
            double worn = own.getDouble(WORN) + lost(n) / 60;
            if (worn >= 1) own.setInteger(SWARM, Math.max(0, n - (int) worn));
            own.setDouble(WORN, worn - (int) worn);
        }
        own.setInteger(COOL, cool - ticks);
        int paid = (int) Math.min(level, (sent - 1) / (base * ticks)); // magic only for what more was taken
        if (paid > 0) m.charge = Math.max(0, m.charge - m.drain(paid) * ticks);
        m.level = paid;
        m.onMagic = paid > 0;
        m.status = TileRecipeMachine.RUNNING;
        l.sent = sent / ticks;
        m.saveSoon();
    }

    private static long beam(TileGrandMachine m, long eu) {
        if (m.owner == null) return 0;
        WirelessNetworkManager.strongCheckOrAddUser(m.owner);
        return WirelessNetworkManager.addEUToGlobalEnergyMap(m.owner, BigInteger.valueOf(eu)) ? eu : 0;
    }

    private static long push(TileGrandMachine m, World w, long eu) {
        ForgeDirection d = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord + d.offsetX, y = m.yCoord, z = m.zCoord + d.offsetZ;
        if (!w.blockExists(x, y, z)) return 0;
        TileEntity te = com.valier.tweaks.grid.PowerTag.front(m, w, x, y, z);
        if (te == null || te == m || te.isInvalid() || TileSoloMachine.of(te) == m) return 0;
        long amps = Math.min(AMPS, 1 + (eu - 1) / m.volts()), volts = Math.min(m.volts(), eu / amps); // whole packets, a little under the voltage
        return Math.max(0, GridEnergy.pushRated(te, d, volts * amps, volts, amps));
    }

    /** All modules come out with it. */
    static void broken(TileGrandMachine m) {
        int n = swarm(m);
        m.own.removeTag(SWARM);
        if (n > 512) DrawerWork.drop(m, com.valier.tweaks.storage.BarrelClicks.filled(ItemList.DysonSwarmModule.get(1), n)); // in a barrel
        else for (; n > 0; n -= 64) DrawerWork.drop(m, ItemList.DysonSwarmModule.get(Math.min(64, n)));
    }
}
