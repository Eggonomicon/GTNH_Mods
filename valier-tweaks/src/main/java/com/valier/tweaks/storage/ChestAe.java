package com.valier.tweaks.storage;

import appeng.api.AEApi;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.IStorageMonitorable;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IItemList;

/** 2.28.0: an Arcane Compressed Chest as a storage bus sees it (only loaded with AE2). While nothing changed, a look at it is one comparison. */
@SuppressWarnings({ "rawtypes", "unchecked" })
final class ChestAe extends PolledAe<IAEItemStack> implements IStorageMonitorable {

    private final TileArcaneChest chest;
    private int seen;
    private boolean looked;

    ChestAe(TileArcaneChest chest) {
        this.chest = chest;
    }

    @Override
    public TickRateModulation onTick() {
        if (looked && seen == chest.version) return TickRateModulation.SLOWER;
        looked = true;
        seen = chest.version;
        return super.onTick();
    }

    @Override
    public IMEMonitor<IAEItemStack> getItemInventory() {
        return this;
    }

    @Override
    public IMEMonitor<IAEFluidStack> getFluidInventory() {
        return null;
    }

    @Override
    IItemList<IAEItemStack> list() {
        return AEApi.instance()
            .storage()
            .createItemList();
    }

    @Override
    long put(IAEItemStack s, boolean simulate) {
        return chest.put(s.getItemStack(), (int) Math.min(Integer.MAX_VALUE, s.getStackSize()), simulate);
    }

    @Override
    long take(IAEItemStack s, boolean simulate) {
        int k = chest.find(s.getItemStack());
        if (k < 0) return 0;
        int n = (int) Math.min(chest.cells[k].count, s.getStackSize());
        return simulate ? n : chest.take(k, n);
    }

    @Override
    public IItemList getAvailableItems(IItemList out) {
        chest.kinds(); // what it was placed with is in it now
        for (TileArcaneChest.Cell c : chest.cells) {
            IAEItemStack s = c == null ? null
                : AEApi.instance()
                    .storage()
                    .createItemStack(c.one);
            if (s != null) out.add(sized(s, c.count));
        }
        return out;
    }

    @Override
    public StorageChannel getChannel() {
        return StorageChannel.ITEMS;
    }
}
