package com.valier.tweaks.storage;

import appeng.api.AEApi;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.IStorageMonitorable;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IItemList;

/**
 * 2.18.0: a Fluid Barrel, Fluid Controller or docked Flask as an ME Fluid Storage Bus sees it (only loaded with AE2). Read
 * as a Forge tank a barrel said 2,147,483,647 mB at most, and an LuV barrel holds eight times that.
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
final class FluidAe extends PolledAe<IAEFluidStack> implements IStorageMonitorable {

    private final LongTank tank;

    FluidAe(LongTank tank) {
        this.tank = tank;
    }

    @Override
    public IMEMonitor<IAEItemStack> getItemInventory() {
        return null;
    }

    @Override
    public IMEMonitor<IAEFluidStack> getFluidInventory() {
        return this;
    }

    @Override
    IItemList<IAEFluidStack> list() {
        return AEApi.instance()
            .storage()
            .createFluidList();
    }

    @Override
    long put(IAEFluidStack s, boolean simulate) {
        return tank.aePut(s.getFluidStack(), s.getStackSize(), simulate);
    }

    @Override
    long take(IAEFluidStack s, boolean simulate) {
        return tank.aeTake(s.getFluidStack(), s.getStackSize(), simulate);
    }

    @Override
    public IItemList getAvailableItems(IItemList out) {
        tank.aeEach((f, n) -> {
            IAEFluidStack s = n <= 0 ? null
                : AEApi.instance()
                    .storage()
                    .createFluidStack(f);
            if (s != null) out.add(sized(s, n));
        });
        return out;
    }

    @Override
    public StorageChannel getChannel() {
        return StorageChannel.FLUIDS;
    }
}
