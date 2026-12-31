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
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IItemList;

/**
 * A network as an ME Storage Bus on its Loom sees it (only loaded with AE2). AE2 reads the list once; from then on it is
 * told what changed, a few times a second at most, and asks for single kinds, which are one lookup each. With no bus
 * listening this does nothing.
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
final class AdnAe implements IMEMonitor<IAEStack>, AdnNet.Viewer {

    private final TileLoom loom;
    /** The network it tells of, while someone listens. */
    private AdnNet told;
    private final Map<IMEMonitorHandlerReceiver<IAEStack>, Object> listeners = new HashMap<>();
    private final BaseActionSource source = new BaseActionSource();

    /** {@link AdnKey#ITEM} or FLUID. */
    private final int kind;

    private AdnAe(TileLoom loom, int kind) {
        this.loom = loom;
        this.kind = kind;
    }

    /** A Loom's two sides: its items and its fluids. */
    private static final class Both implements IStorageMonitorable {

        final AdnAe items, fluids;

        Both(TileLoom t) {
            items = new AdnAe(t, AdnKey.ITEM);
            fluids = new AdnAe(t, AdnKey.FLUID);
            t.follow = () -> {
                items.follow();
                fluids.follow();
            };
        }

        @Override
        public IMEMonitor<IAEItemStack> getItemInventory() {
            return (IMEMonitor) items;
        }

        @Override
        public IMEMonitor<IAEFluidStack> getFluidInventory() {
            return (IMEMonitor) fluids;
        }
    }

    static IStorageMonitorable of(TileLoom t) {
        if (t.ae == null) t.ae = new Both(t);
        return (Both) t.ae;
    }

    private List<AdnNet.Entry> entries(AdnNet n) {
        return n.lists[kind];
    }

    private static AdnKey key(IAEStack s) {
        if (s instanceof IAEItemStack) return AdnKey.of(((IAEItemStack) s).getItemStack());
        return AdnKey.of(((IAEFluidStack) s).getFluidStack());
    }

    private static IAEStack stack(AdnNet.Entry e, long n) {
        if (e.ae == null) {
            e.ae = e.proto != null ? AEApi.instance()
                .storage()
                .createItemStack(e.proto)
                : AEApi.instance()
                    .storage()
                    .createFluidStack(e.fluid);
            if (e.ae == null) return null;
        }
        IAEStack a = ((IAEStack) e.ae).copy();
        a.setStackSize(n);
        return a;
    }

    // ---- telling AE2 -------------------------------------------------------------------------------------------------------

    @Override
    public void changed(List<AdnNet.Entry> now) {
        List<IAEStack> ch = new ArrayList<>(now.size());
        for (AdnNet.Entry e : now) if (e.key.kind == kind && e.total != e.told) add(ch, e, e.total - e.told);
        post(ch);
    }

    private static void add(List<IAEStack> ch, AdnNet.Entry e, long n) {
        IAEStack a = n == 0 ? null : stack(e, n);
        if (a != null) ch.add(a);
    }

    private void post(List<IAEStack> ch) {
        if (ch.isEmpty()) return;
        for (Map.Entry<IMEMonitorHandlerReceiver<IAEStack>, Object> l : new ArrayList<>(listeners.entrySet())) { // a copy: they may leave as they hear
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
        List<IAEStack> ch = new ArrayList<>();
        if (was != null) for (AdnNet.Entry e : entries(was)) add(ch, e, -e.told);
        watch(now);
        if (now != null) for (AdnNet.Entry e : entries(now)) add(ch, e, e.total);
        post(ch);
    }

    private void watch(AdnNet n) {
        if (told != null) told.viewers.remove(this);
        told = n;
        if (n == null) return;
        n.flush();
        for (AdnNet.Entry e : entries(n)) e.told = e.total;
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
    public IAEStack injectItems(IAEStack input, Actionable mode, BaseActionSource src) {
        if (input == null) return null;
        AdnNet net = loom.net();
        if (net == null) return input;
        long took = net.insert(key(input), input.getStackSize(), mode == Actionable.SIMULATE);
        if (took <= 0) return input;
        if (took >= input.getStackSize()) return null;
        IAEStack left = input.copy();
        left.setStackSize(input.getStackSize() - took);
        return left;
    }

    @Override
    public IAEStack extractItems(IAEStack request, Actionable mode, BaseActionSource src) {
        AdnNet net = loom.net();
        if (request == null || net == null) return null;
        long k = net.take(key(request), request.getStackSize(), mode == Actionable.SIMULATE);
        if (k <= 0) return null;
        IAEStack out = request.copy();
        out.setStackSize(k);
        return out;
    }

    @Override
    public IItemList getAvailableItems(IItemList out) {
        AdnNet net = loom.net();
        if (net != null) for (AdnNet.Entry e : entries(net)) {
            IAEStack a = e.total <= 0 ? null : stack(e, e.total);
            if (a != null) out.add(a);
        }
        return out;
    }

    /** One kind's amount, from the lookup (AE2's own default would list everything to find it). */
    public IAEStack getAvailableItem(IAEStack request, int iteration) {
        AdnNet net = loom.net();
        if (request == null || net == null) return null;
        long n = net.amount(key(request));
        if (n <= 0) return null;
        IAEStack a = request.copy();
        a.setStackSize(n);
        return a;
    }

    @Override
    public IItemList<IAEStack> getStorageList() {
        return getAvailableItems(kind == AdnKey.ITEM ? AEApi.instance()
            .storage()
            .createItemList()
            : AEApi.instance()
                .storage()
                .createFluidList());
    }

    @Override
    public boolean isPrioritized(IAEStack s) {
        AdnNet net = loom.net();
        return s != null && net != null && net.amount(key(s)) > 0;
    }

    @Override
    public boolean canAccept(IAEStack s) {
        AdnNet net = loom.net();
        return s != null && net != null && net.insert(key(s), 1, true) > 0;
    }

    // ---- the rest of a handler ---------------------------------------------------------------------------------------------

    @Override
    public StorageChannel getChannel() {
        return kind == AdnKey.ITEM ? StorageChannel.ITEMS : StorageChannel.FLUIDS;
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
