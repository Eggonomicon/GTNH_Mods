package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import appeng.api.AEApi;
import appeng.api.config.AccessRestriction;
import appeng.api.config.Actionable;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.IMEMonitorHandlerReceiver;
import appeng.api.storage.IStorageMonitorable;
import appeng.api.storage.StorageChannel;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IItemList;

/**
 * A network as an ME Storage Bus on its Loom sees it (only loaded with AE2). AE2 reads the list once; from then on it is
 * told what changed, a few times a second at most, and asks for single kinds, which are one lookup each. With no bus
 * listening this does nothing.
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
final class AdnAe implements IStorageMonitorable, IMEMonitor<IAEItemStack>, AdnNet.Viewer {

    private final TileLoom loom;
    /** The network it tells of, while someone listens. */
    private AdnNet told;
    private final Map<IMEMonitorHandlerReceiver<IAEItemStack>, Object> listeners = new HashMap<>();
    private final BaseActionSource source = new BaseActionSource();

    private AdnAe(TileLoom loom) {
        this.loom = loom;
        loom.follow = this::follow;
    }

    static AdnAe of(TileLoom t) {
        if (t.ae == null) t.ae = new AdnAe(t);
        return (AdnAe) t.ae;
    }

    private static IAEItemStack stack(AdnNet.Entry e, long n) {
        if (e.ae == null) {
            e.ae = AEApi.instance()
                .storage()
                .createItemStack(e.proto);
            if (e.ae == null) return null;
        }
        IAEItemStack a = ((IAEItemStack) e.ae).copy();
        a.setStackSize(n);
        return a;
    }

    // ---- telling AE2 -------------------------------------------------------------------------------------------------------

    @Override
    public void changed(List<AdnNet.Entry> now) {
        List<IAEItemStack> ch = new ArrayList<>(now.size());
        for (AdnNet.Entry e : now) if (e.total != e.told) add(ch, e, e.total - e.told);
        post(ch);
    }

    private static void add(List<IAEItemStack> ch, AdnNet.Entry e, long n) {
        IAEItemStack a = n == 0 ? null : stack(e, n);
        if (a != null) ch.add(a);
    }

    private void post(List<IAEItemStack> ch) {
        if (ch.isEmpty()) return;
        for (Map.Entry<IMEMonitorHandlerReceiver<IAEItemStack>, Object> l : new ArrayList<>(listeners.entrySet())) { // a copy: they may leave as they hear
            if (l.getKey()
                .isValid(l.getValue())) l.getKey()
                    .postChange(this, ch, source);
            else listeners.remove(l.getKey());
        }
        if (listeners.isEmpty()) watch(null);
    }

    @Override
    public void reset() {
        follow();
    }

    /** The Loom holds another network now, or none: AE2 believes only changes, so it is told what went and what came. */
    private void follow() {
        AdnNet was = told, now = listeners.isEmpty() ? null : loom.net();
        if (was == now) return;
        List<IAEItemStack> ch = new ArrayList<>();
        if (was != null) for (AdnNet.Entry e : was.entries) add(ch, e, -e.told);
        watch(now);
        if (now != null) for (AdnNet.Entry e : now.entries) add(ch, e, e.total);
        post(ch);
    }

    private void watch(AdnNet n) {
        if (told != null) told.viewers.remove(this);
        told = n;
        if (n == null) return;
        n.flush();
        for (AdnNet.Entry e : n.entries) e.told = e.total;
        n.viewers.add(this);
    }

    @Override
    public void addListener(IMEMonitorHandlerReceiver l, Object token) {
        listeners.put(l, token);
        if (told == null) watch(loom.net());
    }

    @Override
    public void removeListener(IMEMonitorHandlerReceiver l) {
        listeners.remove(l);
        if (listeners.isEmpty()) watch(null);
    }

    // ---- in and out --------------------------------------------------------------------------------------------------------

    @Override
    public IAEItemStack injectItems(IAEItemStack input, Actionable mode, BaseActionSource src) {
        if (input == null) return null;
        AdnNet net = loom.net();
        if (net == null) return input;
        long took = net.insert(input.getItemStack(), input.getStackSize(), mode == Actionable.SIMULATE);
        if (took <= 0) return input;
        if (took >= input.getStackSize()) return null;
        IAEItemStack left = input.copy();
        left.setStackSize(input.getStackSize() - took);
        return left;
    }

    @Override
    public IAEItemStack extractItems(IAEItemStack request, Actionable mode, BaseActionSource src) {
        AdnNet net = loom.net();
        if (request == null || net == null) return null;
        long k = net.take(request.getItemStack(), request.getStackSize(), mode == Actionable.SIMULATE);
        if (k <= 0) return null;
        IAEItemStack out = request.copy();
        out.setStackSize(k);
        return out;
    }

    @Override
    public IItemList getAvailableItems(IItemList out) {
        AdnNet net = loom.net();
        if (net != null) for (AdnNet.Entry e : net.entries) {
            IAEItemStack a = stack(e, e.total);
            if (a != null) out.add(a);
        }
        return out;
    }

    /** One kind's amount, from the lookup (AE2's own default would list everything to find it). */
    public IAEItemStack getAvailableItem(IAEItemStack request, int iteration) {
        AdnNet net = loom.net();
        if (request == null || net == null) return null;
        long n = net.amount(request.getItemStack());
        if (n <= 0) return null;
        IAEItemStack a = request.copy();
        a.setStackSize(n);
        return a;
    }

    @Override
    public IItemList<IAEItemStack> getStorageList() {
        return getAvailableItems(AEApi.instance()
            .storage()
            .createItemList());
    }

    @Override
    public boolean isPrioritized(IAEItemStack s) {
        AdnNet net = loom.net();
        return s != null && net != null && net.amount(s.getItemStack()) > 0;
    }

    @Override
    public boolean canAccept(IAEItemStack s) {
        AdnNet net = loom.net();
        return s != null && net != null && net.insert(s.getItemStack(), 1, true) > 0;
    }

    // ---- the rest of a handler ---------------------------------------------------------------------------------------------

    @Override
    public IMEMonitor<IAEItemStack> getItemInventory() {
        return this;
    }

    @Override
    public IMEMonitor<IAEFluidStack> getFluidInventory() {
        return null;
    }

    @Override
    public StorageChannel getChannel() {
        return StorageChannel.ITEMS;
    }

    @Override
    public AccessRestriction getAccess() {
        return AccessRestriction.READ_WRITE;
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
