package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.config.StorageFilter;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.ticking.TickRateModulation;
import appeng.api.storage.IMEMonitorHandlerReceiver;
import appeng.api.storage.IStorageBusMonitor;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IItemList;

/**
 * 2.18.0: a store as an ME Storage Bus sees it (only loaded with AE2): its whole amounts, as longs. One is made for each
 * bus. It costs nothing by itself: the bus looks at it on its own timer (slower while nothing changes) and passes on what
 * changed. Fluids: {@link FluidAe}; a docked Satchel: {@link DockAe}.
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
abstract class PolledAe<T extends IAEStack> implements IStorageBusMonitor<T> {

    private final Map<IMEMonitorHandlerReceiver, Object> listeners = new HashMap<>();
    private BaseActionSource source = new BaseActionSource();
    /** What the bus was last told. */
    private IItemList<T> told;

    /** An empty list of its kind. */
    abstract IItemList<T> list();

    /** Puts up to its size of s in; returns how much. */
    abstract long put(T s, boolean simulate);

    /** Takes up to its size of s out; returns how much. */
    abstract long take(T s, boolean simulate);

    private IItemList<T> now() {
        return getAvailableItems(list());
    }

    // ---- in and out ---------------------------------------------------------------------------------------------------

    @Override
    public T injectItems(T input, Actionable mode, BaseActionSource src) {
        if (input == null) return null;
        long took = put(input, mode == Actionable.SIMULATE);
        if (mode == Actionable.MODULATE && took > 0) onTick();
        return took >= input.getStackSize() ? null : sized(input, input.getStackSize() - took);
    }

    @Override
    public T extractItems(T request, Actionable mode, BaseActionSource src) {
        if (request == null) return null;
        long got = take(request, mode == Actionable.SIMULATE);
        if (got <= 0) return null;
        if (mode == Actionable.MODULATE) onTick();
        return sized(request, got);
    }

    @Override
    public IItemList<T> getStorageList() {
        return now();
    }

    // ---- changes --------------------------------------------------------------------------------------------------------

    @Override
    public TickRateModulation onTick() {
        IItemList<T> now = now();
        List<T> changes = new ArrayList<>();
        for (T s : now) {
            T was = told == null ? null : (T) told.findPrecise(s);
            long d = s.getStackSize() - (was == null ? 0 : was.getStackSize());
            if (d != 0) changes.add(sized(s, d));
        }
        if (told != null) for (T s : told) if (now.findPrecise(s) == null && s.getStackSize() != 0) changes.add(sized(s, -s.getStackSize()));
        boolean first = told == null;
        told = now;
        if (first || changes.isEmpty()) return TickRateModulation.SLOWER;
        for (Iterator<Map.Entry<IMEMonitorHandlerReceiver, Object>> it = listeners.entrySet()
            .iterator(); it.hasNext();) {
            Map.Entry<IMEMonitorHandlerReceiver, Object> e = it.next();
            if (e.getKey()
                .isValid(e.getValue())) e.getKey()
                    .postChange(this, changes, source);
            else it.remove();
        }
        return TickRateModulation.URGENT;
    }

    static <T extends IAEStack> T sized(T s, long n) {
        T c = (T) s.copy();
        c.setStackSize(n);
        return c;
    }

    @Override
    public void addListener(IMEMonitorHandlerReceiver l, Object token) {
        if (told == null) told = now(); // the bus reads the list itself when it starts listening
        listeners.put(l, token);
    }

    @Override
    public void removeListener(IMEMonitorHandlerReceiver l) {
        listeners.remove(l);
    }

    @Override
    public void setMode(StorageFilter mode) {}

    @Override
    public void setActionSource(BaseActionSource src) {
        source = src;
    }

    // ---- the rest of a handler -------------------------------------------------------------------------------------------

    @Override
    public AccessRestriction getAccess() {
        return AccessRestriction.READ_WRITE;
    }

    @Override
    public boolean isPrioritized(T input) {
        return false;
    }

    @Override
    public boolean canAccept(T input) {
        return true;
    }

    @Override
    public int getPriority() {
        return 0;
    }

    @Override
    public int getSlot() {
        return 0;
    }

    @Override
    public boolean validForPass(int pass) {
        return true;
    }
}
