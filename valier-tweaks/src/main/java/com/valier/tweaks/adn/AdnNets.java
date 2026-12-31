package com.valier.tweaks.adn;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.world.WorldEvent;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * All networks of this world: which there are, where their Loom and Vaults stand and which folios are in them (saved with
 * the overworld). The one tick handler of the whole system is here, and with nothing changed it looks at two empty lists.
 */
public final class AdnNets {

    /** Networks with changes to tell. */
    static final Set<AdnNet> ACTIVE = new LinkedHashSet<>();
    private static final List<TileAdn> LOADED = new ArrayList<>();
    private static final ConcurrentLinkedQueue<Runnable> LATER = new ConcurrentLinkedQueue<>();
    /** Blocks of networks now in loaded chunks, to light or darken them when their Loom comes or goes. */
    static final Set<TileAdn> HERE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<String, AdnNet> NETS = new LinkedHashMap<>();
    private static Data data;
    private static int tick;
    /** For the tests. */
    static long lastTickNanos;

    /** The saved part. */
    public static final class Data extends WorldSavedData {

        public static final String NAME = "valiertweaks_adn";

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound t) {
            NETS.clear();
            NBTTagList nets = t.getTagList("Nets", 10);
            for (int i = 0; i < nets.tagCount(); i++) {
                NBTTagCompound n = nets.getCompoundTagAt(i);
                AdnNet net = new AdnNet(n.getString("Scope"), n.getString("Name"));
                if (n.hasKey("Loom")) net.loom = place(n.getIntArray("Loom"));
                NBTTagList vs = n.getTagList("Vaults", 10);
                for (int k = 0; k < vs.tagCount(); k++) {
                    NBTTagCompound v = vs.getCompoundTagAt(k);
                    AdnNet.Place p = place(v.getIntArray("At"));
                    if (p == null) continue;
                    List<UUID> ids = new ArrayList<>();
                    NBTTagList l = v.getTagList("Folios", 8);
                    for (int m = 0; m < l.tagCount(); m++) ids.add(UUID.fromString(l.getStringTagAt(m)));
                    net.vaults.put(p, ids);
                }
                NETS.put(key(net.scope, net.name), net);
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound t) {
            NBTTagList nets = new NBTTagList();
            for (AdnNet net : NETS.values()) {
                if (net.loom == null && net.vaults.isEmpty()) continue;
                NBTTagCompound n = new NBTTagCompound();
                n.setString("Scope", net.scope);
                n.setString("Name", net.name);
                if (net.loom != null) n.setIntArray("Loom", ints(net.loom));
                NBTTagList vs = new NBTTagList();
                for (Map.Entry<AdnNet.Place, List<UUID>> e : net.vaults.entrySet()) {
                    NBTTagCompound v = new NBTTagCompound();
                    v.setIntArray("At", ints(e.getKey()));
                    NBTTagList l = new NBTTagList();
                    for (UUID id : e.getValue()) l.appendTag(new NBTTagString(id.toString()));
                    v.setTag("Folios", l);
                    vs.appendTag(v);
                }
                n.setTag("Vaults", vs);
                nets.appendTag(n);
            }
            t.setTag("Nets", nets);
        }

        private static int[] ints(AdnNet.Place p) {
            return new int[] { p.dim, p.x, p.y, p.z };
        }

        private static AdnNet.Place place(int[] a) {
            return a.length < 4 ? null : new AdnNet.Place(a[0], a[1], a[2], a[3]);
        }
    }

    private static String key(String scope, String name) {
        return scope + "|" + name.toLowerCase(java.util.Locale.ROOT);
    }

    /** Reads the networks when the world is there; their folios are opened then too. */
    private static boolean ready() {
        if (data != null) return true;
        World w = DimensionManager.getWorld(0);
        if (w == null || w.isRemote) return false;
        data = (Data) w.mapStorage.loadData(Data.class, Data.NAME);
        if (data == null) {
            data = new Data(Data.NAME);
            w.mapStorage.setData(Data.NAME, data);
        }
        for (AdnNet net : NETS.values()) for (List<UUID> ids : net.vaults.values()) for (UUID id : ids) net.mount(Folios.open(id, 0));
        return true;
    }

    static void changed() {
        if (data != null) data.markDirty();
    }

    public static Collection<AdnNet> all() {
        return ready() ? NETS.values() : Collections.emptyList();
    }

    /** The network of that name in that team, made when there is none. */
    static AdnNet of(String scope, String name) {
        ready();
        return NETS.computeIfAbsent(key(scope, name), k -> new AdnNet(scope, name));
    }

    static AdnNet of(TileAdn t) {
        return of(t.scope, t.net);
    }

    // ---- blocks ------------------------------------------------------------------------------------------------------------

    static AdnNet.Place place(TileEntity t) {
        return new AdnNet.Place(t.getWorldObj().provider.dimensionId, t.xCoord, t.yCoord, t.zCoord);
    }

    /** A block of a network has loaded (its chunk is still loading: it is looked at in the next tick). */
    static void loaded(TileAdn t) {
        LOADED.add(t);
    }

    static void later(Runnable r) {
        LATER.add(r);
    }

    /** A block stands in its network: as its Loom, or with a Vault's folios. */
    static void join(TileAdn t) {
        if (t.isInvalid() || t.getWorldObj() == null || t.scope.isEmpty() || !ready()) return;
        HERE.add(t);
        AdnNet net = of(t);
        AdnNet.Place at = place(t);
        if (t instanceof TileLoom) {
            if (net.loom != null && !net.loom.equals(at) && ghost(net.loom, TileLoom.class, net)) net.loom = null;
            if (net.loom == null) {
                net.loom = at;
                changed();
                net.reset();
                shown(net);
            }
            if (((TileLoom) t).follow != null) ((TileLoom) t).follow.run();
        } else if (t instanceof TileVault) vault((TileVault) t);
        t.shown();
    }

    /** A place whose block is gone without saying so (its chunk was put back from a copy, say). */
    private static boolean ghost(AdnNet.Place p, Class<? extends TileAdn> kind, AdnNet net) {
        World w = DimensionManager.getWorld(p.dim);
        if (w == null || !w.blockExists(p.x, p.y, p.z)) return false;
        TileEntity te = w.getTileEntity(p.x, p.y, p.z);
        return !kind.isInstance(te) || of((TileAdn) te) != net;
    }

    /** The folios in a Vault are what they are now. One already open elsewhere stays shut here. */
    static void vault(TileVault v) {
        if (!ready() || v.scope.isEmpty()) return;
        AdnNet net = of(v);
        AdnNet.Place at = place(v);
        List<UUID> now = new ArrayList<>(TileVault.SIZE);
        Set<UUID> had = new HashSet<>(net.vaults.getOrDefault(at, Collections.emptyList()));
        for (int i = 0; i < TileVault.SIZE; i++) {
            v.shut[i] = false;
            UUID id = ItemFolio.id(v.slots[i], true);
            if (id == null) continue;
            AdnNet.Place other = where(id);
            if (other != null && !other.equals(at) && !lost(other, id) || now.contains(id)) {
                v.shut[i] = true;
                continue;
            }
            Folio f = Folios.open(id, v.slots[i].getItemDamage());
            if (f.tier != FolioTier.clamp(v.slots[i].getItemDamage())) {
                f.tier = FolioTier.clamp(v.slots[i].getItemDamage());
                f.changed();
            }
            if (f.broken) v.shut[i] = true;
            else {
                now.add(id);
                had.remove(id);
                if (f.net != net) {
                    if (f.net != null) f.net.unmount(f);
                    net.mount(f);
                }
            }
        }
        for (UUID id : had) unmount(net, id);
        if (now.equals(net.vaults.get(at))) return;
        if (now.isEmpty()) net.vaults.remove(at);
        else net.vaults.put(at, now);
        changed();
    }

    private static void unmount(AdnNet net, UUID id) {
        Folio f = Folios.ALL.get(id);
        if (f != null) net.unmount(f);
    }

    /** The Vault a folio is written down in, or null. */
    private static AdnNet.Place where(UUID id) {
        for (AdnNet n : NETS.values()) for (Map.Entry<AdnNet.Place, List<UUID>> e : n.vaults.entrySet()) if (e.getValue()
            .contains(id)) return e.getKey();
        return null;
    }

    /** True when that Vault's chunk is here and the folio isn't in it: it is struck off there. */
    private static boolean lost(AdnNet.Place p, UUID id) {
        World w = DimensionManager.getWorld(p.dim);
        if (w == null || !w.blockExists(p.x, p.y, p.z)) return false;
        TileEntity te = w.getTileEntity(p.x, p.y, p.z);
        if (te instanceof TileVault) for (ItemStack s : ((TileVault) te).slots) if (id.equals(ItemFolio.id(s, false))) return false;
        for (AdnNet n : NETS.values()) {
            List<UUID> l = n.vaults.get(p);
            if (l == null || !l.remove(id)) continue;
            unmount(n, id);
            if (l.isEmpty()) n.vaults.remove(p);
        }
        changed();
        return true;
    }

    /** A block leaves its network for good: broken, or given another name. */
    static void leave(TileAdn t) {
        HERE.remove(t);
        if (t.getWorldObj() == null || t.scope.isEmpty() || !ready()) return;
        AdnNet net = of(t);
        AdnNet.Place at = place(t);
        if (t instanceof TileLoom && at.equals(net.loom)) {
            net.loom = null;
            changed();
            net.reset();
            // Another Loom of the same name that stood idle takes over
            for (TileAdn o : HERE.toArray(new TileAdn[0])) if (o instanceof TileLoom && o != t && !o.isInvalid() && of(o) == net) {
                join(o);
                break;
            }
            shown(net);
        }
        List<UUID> ids = net.vaults.remove(at);
        if (ids != null) {
            for (UUID id : ids) unmount(net, id);
            changed();
        }
    }

    private static void shown(AdnNet net) {
        for (TileAdn o : HERE.toArray(new TileAdn[0])) if (!o.isInvalid() && of(o) == net) o.shown();
    }

    /** {@code /valiertweaks folios}: every folio there is; {@code folios give <the start of its number>}: a lost one's item back. */
    public static List<String> command(ICommandSender who, String[] args) {
        List<String> out = new ArrayList<>();
        java.io.File dir = Folios.folder();
        Set<UUID> ids = new java.util.TreeSet<>(Folios.ALL.keySet());
        String[] files = dir == null ? null : dir.list();
        if (files != null) for (String f : files) if (f.endsWith(".dat")) try {
            ids.add(UUID.fromString(f.substring(0, f.length() - 4)));
        } catch (IllegalArgumentException e) {}
        boolean give = args.length >= 3 && "give".equals(args[1]) && who instanceof EntityPlayer;
        for (UUID id : ids) {
            if (args.length >= 3 && !id.toString()
                .startsWith(args[2].toLowerCase(java.util.Locale.ROOT))) continue;
            Folio f = Folios.open(id, 0);
            AdnNet.Place at = where(id);
            out.add(id + ": " + FolioTier.KEYS[f.tier] + ", " + String.format("%,d items of %,d kinds", f.used, f.kinds()) + (f.broken ? ", its file can't be read"
                : at == null ? ", in no Vault" : ", in the Vault at " + at));
            if (!give) continue;
            if (at != null && !lost(at, id)) {
                out.add("It is in that Vault: no second item for it.");
                return out;
            }
            ItemStack s = ItemFolio.stack(f.tier, id);
            ItemFolio.sum(s);
            com.valier.tweaks.LootSpawners.give((EntityPlayer) who, s);
            ValierTweaks.LOG.info("{} took a new item for folio {}", who.getCommandSenderName(), id);
            out.add("Its item is in your inventory.");
            return out;
        }
        if (out.isEmpty()) out.add("No folios" + (args.length >= 3 ? " with that number." : " yet."));
        return out;
    }

    // ---- events ------------------------------------------------------------------------------------------------------------

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        tick++;
        if (LOADED.isEmpty() && ACTIVE.isEmpty() && LATER.isEmpty()) return;
        long t0 = System.nanoTime();
        for (Runnable r; (r = LATER.poll()) != null;) r.run();
        if (!LOADED.isEmpty()) {
            TileAdn[] now = LOADED.toArray(new TileAdn[0]);
            LOADED.clear();
            for (TileAdn t : now) join(t);
        }
        if (tick % 4 == 0 && !ACTIVE.isEmpty()) {
            AdnNet[] now = ACTIVE.toArray(new AdnNet[0]);
            ACTIVE.clear();
            for (AdnNet n : now) n.flush();
        }
        lastTickNanos = System.nanoTime() - t0;
        com.valier.tweaks.ValierCost.add(com.valier.tweaks.ValierCost.Part.BARRELS, t0);
    }

    @SubscribeEvent
    public void onSave(WorldEvent.Save e) {
        if (!e.world.isRemote && e.world.provider.dimensionId == 0) Folios.save();
    }

    /** The server is up: networks are read now, not when the first player opens a Glass. */
    public static void started() {
        ready();
        int kinds = 0;
        for (AdnNet n : NETS.values()) kinds += n.kinds();
        if (!NETS.isEmpty()) ValierTweaks.LOG.info("Arcane Dimensional Network: {} networks, {} folios, {} kinds of item", NETS.size(), Folios.ALL.size(), kinds);
    }

    /** The server stopped: the last changes are written, and nothing stays for another world. */
    public static void stopped() {
        Folios.stop();
        NETS.clear();
        ACTIVE.clear();
        LOADED.clear();
        LATER.clear();
        HERE.clear();
        data = null;
    }
}
