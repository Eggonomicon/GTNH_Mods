package com.valier.tweaks.storage;

import net.minecraft.item.ItemStack;

import appeng.api.AEApi;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.IStorageMonitorable;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IItemList;

/**
 * 2.18.0: a Satchel Dock as a storage bus sees it (only loaded with AE2): all of each item in the docked Satchel (less what
 * it is set to keep), where its slots show one stack each. A docked Flask is seen by a fluid storage bus.
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
final class DockAe extends PolledAe<IAEItemStack> implements IStorageMonitorable {

    private final TileSatchelDock dock;
    private final FluidAe tanks;

    DockAe(TileSatchelDock dock) {
        this.dock = dock;
        tanks = new FluidAe(dock);
    }

    @Override
    public IMEMonitor<IAEItemStack> getItemInventory() {
        return this;
    }

    @Override
    public IMEMonitor<IAEFluidStack> getFluidInventory() {
        return tanks;
    }

    @Override
    IItemList<IAEItemStack> list() {
        return AEApi.instance()
            .storage()
            .createItemList();
    }

    @Override
    long put(IAEItemStack s, boolean simulate) {
        return dock.put(s.getItemStack(), s.getStackSize(), simulate);
    }

    @Override
    long take(IAEItemStack s, boolean simulate) {
        return dock.take(s.getItemStack(), s.getStackSize(), simulate);
    }

    @Override
    public IItemList getAvailableItems(IItemList out) {
        SatchelInventory i = dock.items();
        if (i != null) for (int k = 0; k < i.size; k++) {
            int n = i.items[k] == null ? 0 : i.available(k, true);
            IAEItemStack s = n <= 0 ? null
                : AEApi.instance()
                    .storage()
                    .createItemStack(i.items[k]);
            if (s != null) out.add(sized(s, n));
        }
        return out;
    }

    @Override
    public StorageChannel getChannel() {
        return StorageChannel.ITEMS;
    }
}
