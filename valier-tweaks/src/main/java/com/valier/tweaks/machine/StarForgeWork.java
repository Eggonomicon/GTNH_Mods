package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.Materials;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import tectech.thing.CustomItemList;
import tectech.thing.metaTileEntity.multi.godforge.MTEBaseModule;
import tectech.thing.metaTileEntity.multi.godforge.MTEForgeOfGods;
import tectech.thing.metaTileEntity.multi.godforge.upgrade.ForgeOfGodsUpgrade;
import tectech.thing.metaTileEntity.multi.godforge.util.ForgeOfGodsData;
import tectech.thing.metaTileEntity.multi.godforge.util.GodforgeMath;

/**
 * A demand-metered feeder. Only the Forge ignites, pays for its modules and produces goods.
 * It may consume a partial fill even when the burn fails, so only stage complete burns.
 * The only external write is a sided fluid fill on an ordinary, owner-matched input hatch.
 */
final class StarForgeWork extends SoloWork {
    static final int PERIOD = 80, EU_PER_MB = 8;
    private static final int DISPLAY = 20;
    private final FluidStack[] fuels = { fuel(0), fuel(1), fuel(2) };

    static boolean available() {
        try {
            return installed(CustomItemList.Godforge_GuidanceCasing)
                && installed(CustomItemList.Godforge_StellarEnergySiphonCasing)
                && valid(fuel(0)) && valid(fuel(1)) && valid(fuel(2));
        } catch (LinkageError | RuntimeException missing) {
            return false;
        }
    }

    private static boolean installed(CustomItemList item) {
        if (!item.hasBeenSet()) return false;
        ItemStack stack = item.get(1L);
        return stack != null && stack.getItem() != null && stack.stackSize == 1;
    }

    // Order is the one used by MTEForgeOfGods.drainFuel().
    private static FluidStack fuel(int id) {
        switch (id) {
            case 0: return Materials.DTR == null ? null : Materials.DTR.getFluid(1);
            case 1: return Materials.RawStarMatter == null ? null : Materials.RawStarMatter.getFluid(1);
            case 2: return Materials.MHDCSM == null ? null : Materials.MHDCSM.getMolten(1);
            default: return null;
        }
    }

    private static boolean valid(FluidStack fluid) {
        return fluid != null && fluid.getFluid() != null && fluid.amount > 0;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack item) {
        return false;
    }

    @Override
    boolean takes(Fluid fluid) {
        if (fluid != null) for (FluidStack fuel : fuels) if (valid(fuel) && fuel.getFluid() == fluid) return true;
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine base) {
        switch (base.status) {
            case TileSoloMachine.SEEKING: return "Forge +9, same facing and owner";
            case TileSoloMachine.LACKS: return "Check battery and active module";
            case TileSoloMachine.DRY: return "Supply one selected full burn";
            case TileSoloMachine.FULL: return "Check hatch, cover and reserve";
            case TileSoloMachine.BETTER_CORE: return "Requires an UMV core";
            default: return "Forge fuel | 1-4 burns per pulse";
        }
    }

    private static final class Flash {
        final int clock, level;
        final double average;

        Flash(TileGrandMachine m) {
            clock = m.clock;
            level = m.level;
            average = m.used;
        }
    }

    @Override
    void tick(TileSoloMachine base) {
        if (base.clock % 5 != 0) return;
        TileGrandMachine m = (TileGrandMachine) base;
        if (m.clock % PERIOD != 0) {
            // TileSoloMachine clears its display values every five ticks.
            if (m.live instanceof Flash) {
                Flash pulse = (Flash) m.live;
                if (m.status == TileSoloMachine.RUNNING && m.clock - pulse.clock < DISPLAY) {
                    m.level = pulse.level;
                    m.used = pulse.average;
                } else {
                    m.live = null;
                    if (m.status == TileSoloMachine.RUNNING) m.status = TileSoloMachine.IDLE;
                }
            }
            return;
        }
        m.live = null;
        m.level = 0;
        m.used = 0;
        m.onMagic = false;
        m.status = transfer(m);
        if (m.status == TileSoloMachine.RUNNING) m.live = new Flash(m);
    }

    @Override
    void stopped(TileSoloMachine base) {
        ((TileGrandMachine) base).live = null;
    }

    private int transfer(TileGrandMachine m) {
        World world = m.getWorldObj();
        if (world == null || world.isRemote || m.length != 7 || m.facing < 2 || m.facing > 5
            || m.owner == null || (m.owner.getLeastSignificantBits() | m.owner.getMostSignificantBits()) == 0L)
            return TileSoloMachine.SEEKING;
        if (m.tier() < 12) return TileSoloMachine.BETTER_CORE;
        if (!(m.eu >= EU_PER_MB) || Double.isInfinite(m.eu)) return TileSoloMachine.NO_POWER;
        int mask = 0;
        for (FluidStack source : m.fluidIn) {
            if (!valid(source)) continue;
            for (int i = 0; i < fuels.length; i++) {
                if (valid(fuels[i]) && fuels[i].isFluidEqual(source)) mask |= 1 << i;
            }
        }
        if (mask == 0) return TileSoloMachine.DRY;

        // The Forge shaft projects forwards one block. Leave a service aisle before that plane.
        int[] pos = Shape.offset(m.facing, 0, 1, m.length + 2);
        int x = m.xCoord + pos[0], z = m.zCoord + pos[2];
        if (!world.blockExists(x, m.yCoord, z)) return TileSoloMachine.SEEKING;
        TileEntity tile = world.getTileEntity(x, m.yCoord, z);
        if (!(tile instanceof IGregTechTileEntity)) return TileSoloMachine.SEEKING;
        IGregTechTileEntity gt = (IGregTechTileEntity) tile;
        if (gt.isDead() || gt.getWorld() != world || gt.getFrontFacing() != ForgeDirection.getOrientation(m.facing)
            || !m.owner.equals(gt.getOwnerUuid()) || !gt.isAllowedToWork()
            || !(gt.getMetaTileEntity() instanceof MTEForgeOfGods)) return TileSoloMachine.SEEKING;
        MTEForgeOfGods forge = (MTEForgeOfGods) gt.getMetaTileEntity();
        if (!forge.mMachine || forge.getBaseMetaTileEntity() != gt || forge.mInputHatches.size() != 1)
            return TileSoloMachine.SEEKING;
        ForgeOfGodsData data = forge.getData();
        if (data == null || data.getInternalBattery() <= 0 || data.getFuelConsumptionFactor() <= 0)
            return TileSoloMachine.LACKS;
        int choice = data.getSelectedFuelType();
        if (choice < 0 || choice >= fuels.length || (mask & (1 << choice)) == 0) return TileSoloMachine.DRY;
        FluidStack fuel = fuels[choice];

        // Mirror the native minimum and integer truncation. Refuse an unprocessed change of factor,
        // discount, fuel or battery mode until GT has published the resulting demand.
        long burn = (long) Math.max(GodforgeMath.calculateFuelConsumption(data) * 5
            * (data.isBatteryCharging() ? 2 : 1), 1);
        if (burn < 1 || burn >= Integer.MAX_VALUE || burn != data.getFuelConsumption())
            return TileSoloMachine.LACKS;
        MTEHatchInput hatch = forge.mInputHatches.get(0);
        if (hatch == null || hatch.getClass() != MTEHatchInput.class) return TileSoloMachine.FULL;
        IGregTechTileEntity port = hatch.getBaseMetaTileEntity();
        if (!verified(m, port, hatch)) return TileSoloMachine.SEEKING;
        ForgeDirection side = port.getFrontFacing();
        if (side == null || side == ForgeDirection.UNKNOWN) return TileSoloMachine.FULL;
        FluidStack old = hatch.getFluid();
        if (old != null && (!fuel.isFluidEqual(old) || old.amount < 0)) return TileSoloMachine.FULL;
        int held = old == null ? 0 : old.amount;
        if (held >= burn) return TileSoloMachine.IDLE;
        if (burn > hatch.getCapacity()) return TileSoloMachine.FULL;
        long supply = 0;
        for (FluidStack tank : m.fluidIn) {
            if (valid(tank) && fuel.isFluidEqual(tank)) supply += tank.amount;
        }
        long maxBurns = Math.min(hatch.getCapacity(), held + supply) / burn;
        if (maxBurns == 0) return TileSoloMachine.DRY;
        if (!working(m, forge, data)) return TileSoloMachine.LACKS;
        int boost = m.overclock > 0 && m.overclock <= 3 && m.charge >= m.drain(m.overclock) * PERIOD
            && !Double.isInfinite(m.charge) ? (int) Math.min(m.overclock, maxBurns - 1) : 0;
        int amount = (int) ((boost + 1L) * burn - held);
        long cost = (burn - held) * EU_PER_MB;
        if (m.eu < cost) return TileSoloMachine.NO_POWER;
        FluidStack offer = new FluidStack(fuel, amount);
        if (port.fill(side, offer, false) != amount) return TileSoloMachine.FULL;

        // Ordinary MTEHatchInput and the server thread make this a single synchronous transfer.
        // Account for the real response of the destination, including a last-moment partial fill.
        int accepted = port.fill(side, new FluidStack(fuel, amount), true);
        if (accepted <= 0) return TileSoloMachine.FULL;
        accepted = Math.min(accepted, amount);
        int left = accepted;
        for (int i = 0; left > 0 && i < m.fluidIn.length; i++) {
            FluidStack tank = m.fluidIn[i];
            if (!valid(tank) || !fuel.isFluidEqual(tank)) continue;
            int moved = Math.min(left, tank.amount);
            left -= moved;
            tank.amount -= moved;
            if (tank.amount == 0) m.fluidIn[i] = null;
        }
        int actual = Math.max(0, (int) ((held + (long) accepted - 1) / burn));
        long spent = Math.min(burn - held, accepted) * EU_PER_MB;
        m.eu -= spent;
        if (actual > 0) m.charge -= m.drain(actual) * PERIOD;
        m.used = spent / (double) PERIOD;
        m.level = actual;
        m.finished++;
        m.changed = true;
        m.saveSoon();
        return TileSoloMachine.RUNNING;
    }

    private static boolean verified(TileGrandMachine m, IGregTechTileEntity gt, Object meta) {
        if (gt == null || gt.isDead() || gt.getWorld() != m.getWorldObj() || !m.owner.equals(gt.getOwnerUuid())
            || gt.getMetaTileEntity() != meta || !gt.isAllowedToWork()) return false;
        World world = m.getWorldObj();
        int x = gt.getXCoord(), y = gt.getYCoord(), z = gt.getZCoord();
        return world.blockExists(x, y, z) && world.getTileEntity(x, y, z) == gt;
    }

    private static boolean working(TileGrandMachine m, MTEForgeOfGods forge, ForgeOfGodsData data) {
        int count = forge.moduleHatches.size();
        int limit = 8 + (data.isUpgradeActive(ForgeOfGodsUpgrade.CD) ? 4 : 0)
            + (data.isUpgradeActive(ForgeOfGodsUpgrade.END) ? 4 : 0);
        if (count < 1 || count > limit) return false;
        for (int i = 0; i < count; i++) {
            MTEBaseModule module = forge.moduleHatches.get(i);
            if (module == null || !module.mMachine || !module.isConnected() || module.mMaxProgresstime <= 0
                || module.mProgresstime < 0 || module.mProgresstime >= module.mMaxProgresstime) continue;
            IGregTechTileEntity gt = module.getBaseMetaTileEntity();
            if (verified(m, gt, module) && gt.isActive() && GodforgeMath.allowModuleConnection(module, data))
                return true;
        }
        return false;
    }
}
