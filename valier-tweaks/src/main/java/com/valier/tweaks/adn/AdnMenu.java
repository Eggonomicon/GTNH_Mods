package com.valier.tweaks.adn;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.tweaks.storage.OuterStore;
import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/** The menu of an Astral Loom (how its network is) or a Folio Vault (its eight folios). */
public class AdnMenu extends Container implements ValierMenu {

    /** a = a socket: that folio's contents go into the network's others. */
    public static final int EMPTY = 54;
    /** text = a channel's id: it joins the network, or leaves it. */
    public static final int CHANNEL = 55;
    /** All of the team's channels are in the network, also new ones, or only those chosen. */
    public static final int EVERY = 56;
    /** An Astral Bridge: a = which of its four things to switch; a = how much to add to its priority. */
    public static final int SWITCH = 63, PRIORITY = 64;

    /** A Sentinel's thing: what is in the hand (b = 1: a bucket as itself, not its fluid); the amount (text); its mode; its signal's name (text). */
    public static final int THING = 65, LEVEL = 66, MODE = 67, SIGNAL = 68;
    /** A Gate: a = its mode, b = redstone, and 4 more for all but what is shown to it; a = a place of the filter that gets what is in the hand. */
    public static final int GATE = 69, FILTER = 70;
    /** A Vault's folio a takes only what it holds from now on, or anything again. */
    public static final int SEAL = 71;
    /** A Larder's shelf a is for what is in the hand (b = 1: a bucket as itself; b = 2: for nothing); it keeps so many (text). */
    public static final int SHELF = 72, KEEP = 73;

    final TileAdn tile;
    final World world;
    public final int x, y, z, kind;
    public NBTTagCompound state = new NBTTagCompound();
    private String last;
    private int ticks;

    AdnMenu(TileAdn tile, int kind, EntityPlayer p, World world, int x, int y, int z) {
        this.tile = tile;
        this.kind = kind;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        if (kind != BlockAdn.VAULT && kind != BlockAdn.SENTINEL && kind != BlockAdn.GATE && kind != BlockAdn.LARDER) return;
        IInventory v = kind != BlockAdn.VAULT ? null : tile != null ? ((TileVault) tile).inventory : new InventoryBasic("", false, TileVault.SIZE);
        if (v != null) for (int i = 0; i < TileVault.SIZE; i++) addSlotToContainer(new Slot(v, i, 8 + i % 2 * 84, 48 + i / 2 * 22) {

            @Override
            public boolean isItemValid(ItemStack s) {
                return s != null && s.getItem() instanceof ItemFolio;
            }

            @Override
            public int getSlotStackLimit() {
                return 1;
            }
        });
        for (int i = 0; i < 27; i++) addSlotToContainer(new Slot(p.inventory, 9 + i, 8 + i % 9 * 18, 142 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(p.inventory, i, 8 + i * 18, 200));
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileAdn) || !LootSpawners.mayChange(p, w, x, y, z)) return null;
        if (te instanceof TileGlass) return new GlassMenu((TileGlass) te, p, w, x, y, z);
        if (te instanceof TileEnvoy) return new EnvoyMenu((TileEnvoy) te, p, w, x, y, z);
        return new AdnMenu((TileAdn) te, ((TileAdn) te).kind(), p, w, x, y, z);
    }

    public static Container client(EntityPlayer p, World w, int x, int y, int z) {
        int kind = w.getBlockMetadata(x, y, z);
        return kind == BlockAdn.ENVOY ? new EnvoyMenu(null, p, w, x, y, z) : kind == BlockAdn.GLASS ? new GlassMenu(null, p, w, x, y, z) : new AdnMenu(null, kind, p, w, x, y, z);
    }

    private boolean server() {
        return tile != null && !world.isRemote;
    }

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (p.getDistanceSq(x + .5, y + .5, z + .5) > 64) return false;
        return tile == null || !tile.isInvalid() && world.getTileEntity(x, y, z) == tile;
    }

    @Override
    public void apply(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        if (!server() || !canInteractWith(p) || !LootSpawners.mayChange(p, world, x, y, z)) return;
        if (action == GlassMenu.NAME) tile.rename(text);
        else if (action == EMPTY && tile instanceof TileVault && a >= 0 && a < TileVault.SIZE) {
            Folio f = ((TileVault) tile).folio(a);
            AdnNet n = tile.network();
            if (f != null && n != null) n.empty(f);
        } else if ((action == CHANNEL || action == EVERY) && tile instanceof TileLoom && ((TileLoom) tile).net() != null) {
            AdnNet n = tile.network();
            if (action == EVERY) n.everyChannel = !n.everyChannel;
            else if (text != null && text.length() < 64 && !n.channels.remove(text) && n.channels.size() < 1024) n.channels.add(text);
            AdnNets.changed();
            AdnNets.barrels(n);
        } else if (action == SWITCH && tile instanceof TileBridge && a > 0 && a < 16) ((TileBridge) tile).set(((TileBridge) tile).does ^ a, ((TileBridge) tile).priority);
        else if (action == PRIORITY && tile instanceof TileBridge) ((TileBridge) tile).set(((TileBridge) tile).does, Math.max(-9999, Math.min(9999, ((TileBridge) tile).priority + a)));
        else if (action == PRIORITY && tile instanceof TileVault && tile.network() != null) {
            AdnNet n = tile.network();
            AdnNet.Place at = AdnNets.place(tile);
            n.priority(at, Math.max(-9999, Math.min(9999, n.priorities.getOrDefault(at, 0) + a)));
        } else if (action == SEAL && tile instanceof TileVault && a >= 0 && a < TileVault.SIZE) {
            Folio f = ((TileVault) tile).folio(a);
            AdnNet n = tile.network();
            if (f != null && n != null) n.seal(f, !f.sealed);
        } else if (tile instanceof TileSentinel) {
            TileSentinel s = (TileSentinel) tile;
            if (action == THING) s.pick(thing(p.inventory.getItemStack(), b == 1));
            else if (action == LEVEL) s.level(number(text));
            else if (action == MODE) s.mode(s.mode + a);
            else if (action == SIGNAL) s.signal(text);
            else return;
        } else if (tile instanceof TileGate) {
            if (action == GATE) ((TileGate) tile).set(a, b & 3, (b & 4) != 0);
            else if (action == FILTER) ((TileGate) tile).filter(a, p.inventory.getItemStack());
            else return;
        } else if (tile instanceof TileLarder) {
            AdnKey k = b == 2 ? null : thing(p.inventory.getItemStack(), b == 1);
            if (action == SHELF && (k != null || b == 2)) ((TileLarder) tile).pick(a, k);
            else if (action == KEEP) ((TileLarder) tile).keep(a, number(text));
            else return;
        }
        else return;
        ticks = 0;
        detectAndSendChanges();
    }

    /** The item, or the fluid or essentia in it. */
    static AdnKey thing(ItemStack s, boolean itself) {
        if (s == null) return null;
        if (!itself) {
            String a = com.valier.tweaks.storage.Essence.tag(s);
            if (AdnEssentia.phial(s) && a != null && AdnEssentia.known(a)) return AdnKey.aspect(a);
            net.minecraftforge.fluids.FluidStack f = s.getItem() instanceof net.minecraftforge.fluids.IFluidContainerItem ? ((net.minecraftforge.fluids.IFluidContainerItem) s.getItem()).getFluid(s)
                : net.minecraftforge.fluids.FluidContainerRegistry.getFluidForFilledItem(s);
            if (f != null && f.getFluid() != null) return AdnKey.of(f);
        }
        return AdnKey.of(s);
    }

    /** For the dev client's pictures. */
    public static void show(TileEntity t, Object thing, long level, int mode) {
        if (t instanceof TileSentinel) {
            TileSentinel s = (TileSentinel) t;
            s.pick(AdnKey.any(thing));
            s.level(level);
            s.mode(mode);
        } else if (t instanceof TileGate) {
            ((TileGate) t).filter(0, (ItemStack) thing);
            ((TileGate) t).set(mode, 0, false);
        } else if (t instanceof TileLarder) {
            ((TileLarder) t).pick(mode, AdnKey.any(thing));
            if (level > 0) ((TileLarder) t).keep(mode, level);
        }
    }

    /** 64, 5k, 2m, 1g. */
    static long number(String t) {
        t = t == null ? "" : t.trim()
            .toLowerCase(java.util.Locale.ROOT);
        long by = t.endsWith("k") ? 1000 : t.endsWith("m") ? 1_000_000 : t.endsWith("g") ? 1_000_000_000 : 1;
        try {
            long n = Long.parseLong(by > 1 ? t.substring(0, t.length() - 1) : t);
            return n <= 0 ? 0 : n > Plan.MOST / by ? Plan.MOST : n * by;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** What every menu of a network shows of it. */
    static NBTTagCompound describe(TileAdn tile, AdnNet n) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Net", tile.net);
        if (n == null) return t;
        t.setBoolean("On", n.on());
        if (n.loom != null) {
            t.setString("Loom", n.loom.toString());
            t.setBoolean("Mine", n.loom.equals(AdnNets.place(tile)));
        }
        long[] a = n.amounts();
        t.setLong("Items", a[0]);
        t.setLong("Most", a[1]);
        t.setInteger("Kinds", n.kinds());
        t.setInteger("KindsMost", n.kindsMost());
        for (int k = 1; k < AdnKey.KINDS; k++) {
            a = n.amounts(k);
            t.setLong(k == AdnKey.FLUID ? "Fluid" : "Essentia", a[0]);
            t.setLong(k == AdnKey.FLUID ? "FluidMost" : "EssentiaMost", a[1]);
        }
        t.setInteger("Barrels", n.links.size());
        t.setInteger("Vaults", n.vaults.size());
        t.setInteger("Folios", n.folios.size());
        t.setInteger("Jobs", n.jobs.size());
        return t;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!server() || ticks++ % 10 != 0) return;
        NBTTagCompound t = describe(tile, tile.network());
        if (t.getBoolean("Mine")) {
            AdnNet n = tile.network();
            NBTTagList l = new NBTTagList();
            for (Object[] c : OuterStore.list(n.scope)) {
                if (l.tagCount() >= 200) break;
                NBTTagCompound s = new NBTTagCompound();
                s.setString("Id", (String) c[0]);
                s.setString("Name", (String) c[1]);
                s.setString("Holds", (String) c[2]);
                s.setInteger("Barrels", (Integer) c[3]);
                s.setBoolean("In", n.everyChannel || n.channels.contains(c[0]));
                l.appendTag(s);
            }
            t.setTag("Channels", l);
            t.setBoolean("Every", n.everyChannel);
        }
        if (tile instanceof TileBridge) {
            TileBridge b = (TileBridge) tile;
            NBTTagCompound s = b.link == null ? new NBTTagCompound() : ((AeLink) b.link).describe();
            if (b.link == null) s.setString("State", TileBridge.AE ? "Joining.." : "It needs Applied Energistics 2.");
            s.setInteger("Does", b.does);
            s.setInteger("Priority", b.priority);
            t.setTag("Bridge", s);
        }
        if (tile instanceof TileSentinel) t.setTag("Sentinel", ((TileSentinel) tile).state());
        if (tile instanceof TileGate) t.setTag("Gate", ((TileGate) tile).state());
        if (tile instanceof TileLarder) t.setTag("Larder", ((TileLarder) tile).state());
        if (tile instanceof TileVault) {
            if (tile.network() != null) t.setInteger("Priority", tile.network().priorities.getOrDefault(AdnNets.place(tile), 0));
            NBTTagList l = new NBTTagList();
            for (int i = 0; i < TileVault.SIZE; i++) {
                NBTTagCompound s = new NBTTagCompound();
                Folio f = ((TileVault) tile).folio(i);
                if (((TileVault) tile).shut[i]) s.setBoolean("Shut", true);
                else if (f != null) {
                    s.setLong("Items", f.used[AdnKey.ITEM]);
                    if (f.used[AdnKey.FLUID] > 0) s.setLong("Fluid", f.used[AdnKey.FLUID]);
                    if (f.used[AdnKey.ESSENTIA] > 0) s.setLong("Essentia", f.used[AdnKey.ESSENTIA]);
                    s.setLong("Most", FolioTier.items(f.tier));
                    if (f.sealed) s.setBoolean("Sealed", true);
                    s.setInteger("Kinds", f.kinds());
                    s.setInteger("KindsMost", FolioTier.kinds(f.tier));
                }
                l.appendTag(s);
            }
            t.setTag("Sockets", l);
        }
        String now = t.toString();
        if (now.equals(last)) return;
        last = now;
        for (Object o : crafters) if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        last = null;
        ticks = 0;
        detectAndSendChanges();
    }

    @Override
    public void receive(NBTTagCompound t) {
        state = t;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (kind != BlockAdn.VAULT || slot == null || !slot.getHasStack()) return null;
        ItemStack s = slot.getStack();
        if (index < TileVault.SIZE) {
            if (p.inventory.getFirstEmptyStack() < 0) return null;
            slot.putStack(null); // out first, so how full it is stands on it
            p.inventory.addItemStackToInventory(s);
            return null;
        }
        if (!(s.getItem() instanceof ItemFolio)) return null;
        for (int i = 0; i < TileVault.SIZE; i++) {
            Slot to = (Slot) inventorySlots.get(i);
            if (to.getHasStack()) continue;
            to.putStack(s.splitStack(1));
            if (s.stackSize <= 0) slot.putStack(null);
            else slot.onSlotChanged();
            break;
        }
        return null;
    }
}
