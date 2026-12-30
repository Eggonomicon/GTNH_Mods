package com.valier.tweaks.pipe;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ValierTweaks;

/**
 * The menu of one pipe face (both sides). Its 18 filter slots are ghosts showing the list picked by the tabs (Allow,
 * Deny, Void): clicking one with an item sets a copy (the item stays on the cursor; a stack of more than one also sets
 * the amount), right-clicking clears it, and nothing can be taken out of them or collected from them. Everything else comes as {@link PipeActionMessage}s, checked here. The
 * server sends the face's settings to the player as one compound ({@link PipeFaceMessage}) whenever they change.
 * <p>
 * 2.5.0: a list has pages ({@link Pages}); the slots show one. The compound carries only the entries of the page shown
 * (and how many each list has), and the slots only ever hold that page, so a long list costs the network no more.
 */
public class ContainerPipeFace extends Container implements ValierMenu {

    /** Where the GUI draws things; the slots must match it. */
    public static final int FILTER_X = 8, FILTER_Y = 105, INV_Y = 159, HOTBAR_Y = 217;

    public final TilePipe pipe;
    public final int side;
    /** The face's settings: the pipe's own on the server, a copy kept up to date on the client. */
    public FaceConfig cfg;
    /** From the server, for the client's screen: the tier's most per transfer and shortest interval, the network. */
    public int max, minTicks;
    public String netState = "";
    /** Which list the filter slots show ({@link FaceConfig#ALLOW}, DENY, VOID): the server's say, sent with the settings. */
    public int list;
    /** 2.5.0: the page of that list the slots show (from 0), and how many it has (the client's from the server). */
    public int page, pages = 1;
    private String lastSent;
    final IInventory filterView;

    public ContainerPipeFace(InventoryPlayer inv, TilePipe pipe, int side, FaceConfig cfg) {
        this.pipe = pipe;
        this.side = side;
        this.cfg = cfg;
        this.max = PipeTier.max(pipe.kind(), pipe.tier());
        this.minTicks = PipeTier.interval(pipe.tier());
        filterView = new ListView(this::fl, () -> Pages.first(page));
        for (int i = 0; i < FaceConfig.FILTER; i++)
            addSlotToContainer(new Ghost(filterView, i, FILTER_X + (i % 9) * 18, FILTER_Y + (i / 9) * 18));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, 9 + r * 9 + c, 8 + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlotToContainer(new Slot(inv, c, 8 + c * 18, HOTBAR_Y));
    }

    public boolean fluid() {
        return pipe.kind() == PipeKind.FLUID;
    }

    /** 2.8.0: an Essentia Tube's face (amounts are essentia; entries name aspects). */
    public boolean essentia() {
        return pipe.kind() == PipeKind.ESSENTIA;
    }

    /** The list the filter slots show. */
    public FilterList fl() {
        return cfg.list(list);
    }

    /** Pages the list shown has. */
    int pagesNow() {
        return fl().pages();
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !pipe.isInvalid() && pipe.getWorldObj()
            .getTileEntity(pipe.xCoord, pipe.yCoord, pipe.zCoord) == pipe.host()
            && (side == TilePipe.SOURCE ? pipe.creative() : pipe.blockOn(side))
            && player.getDistanceSq(pipe.xCoord + 0.5, pipe.yCoord + 0.5, pipe.zCoord + 0.5) <= 64.0;
    }

    /**
     * Ghost filter slots: left-click with an item sets it, right-click clears; never take. (2.5.0 clients send these as
     * {@link PipeActionMessage#GHOST}, naming the entry; a click that still comes this way lands on the page shown.)
     */
    @Override
    public ItemStack slotClick(int slot, int button, int mode, EntityPlayer player) {
        if (slot >= 0 && slot < FaceConfig.FILTER) {
            if (mode == 0 && !pipe.getWorldObj().isRemote && PipeClicks.may(pipe, player)) ghost(Pages.first(page) + slot, button, player);
            return null;
        }
        if (mode == 6) return null; // double-click collect would reach into the ghosts
        return super.slotClick(slot, button, mode, player);
    }

    @Override
    public boolean func_94530_a(ItemStack stack, Slot slot) {
        return !(slot instanceof Ghost);
    }

    /** A click on entry {@code at} of the list shown: with an item, set it (a stack sets the amount too); right: clear. */
    void ghost(int at, int button, EntityPlayer player) {
        if (at < 0 || at >= pagesNow() * FilterList.PAGE) return;
        ItemStack cursor = player.inventory.getItemStack();
        if (button == 1) {
            fl().remove(at);
            changed();
        } else if (cursor != null) {
            setSlot(at, cursor, cursor.stackSize > 1 ? cursor.stackSize : -1);
            changed();
        }
    }

    /**
     * Shift-click from the inventory: into the first empty filter slot, as a ghost (2.5.0: from the page shown on,
     * going round the pages; the menu turns to where it went).
     */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || slot instanceof Ghost || !slot.getHasStack() || pipe.getWorldObj().isRemote) return null;
        if (!PipeClicks.may(pipe, player)) return null;
        ItemStack s = slot.getStack();
        FilterList l = fl();
        if (l.listed(s)) return null;
        int free = l.firstFree(Pages.first(page));
        if (free >= 0) {
            setSlot(free, s, -1);
            page = free / FilterList.PAGE;
            changed();
        }
        return null;
    }

    public static ItemStack one(ItemStack s) {
        ItemStack c = s.copy();
        c.stackSize = 1;
        return c;
    }

    /** Sets a filter slot to a ghost of s; amount -1 keeps the slot's amount (fluids: amount buckets' worth). */
    void setSlot(int i, ItemStack s, int amount) {
        FilterList l = fl();
        l.set(i, one(s));
        if (amount >= 0 && FaceConfig.base(list) != FaceConfig.DENY && !source()) {
            FluidStack f = fluid() ? Fluids.of(s) : null;
            l.setCount(i, f != null ? f.amount * Math.max(1, amount) : amount);
        }
    }

    /** A creative pipe's source menu: what it makes (the Allow list), Pull, Provide or Off. */
    public boolean source() {
        return side == TilePipe.SOURCE;
    }

    /** One action from the menu (server side; every value checked). */
    @Override
    public void apply(EntityPlayer player, int action, int a, int b, ItemStack stack, String text) {
        if (!PipeClicks.may(pipe, player)) return;
        if (source()) {
            switch (action) { // nothing here takes things in, has a block, or keeps amounts
                case PipeActionMessage.OVERFLOW:
                case PipeActionMessage.SNAPSHOT:
                case PipeActionMessage.COUNT:
                    return;
                case PipeActionMessage.LIST:
                    if (a != FaceConfig.ALLOW) return;
                    break;
                case PipeActionMessage.KIND:
                    if (a != FaceConfig.Kind.ITEMS.ordinal()) return;
                    break;
                default:
            }
        }
        switch (action) {
            case PipeActionMessage.MODE:
                do cfg.mode = cfg.mode.next(a < 0 ? -1 : 1);
                while (source() && cfg.mode != FaceMode.PROVIDE && cfg.mode != FaceMode.EXTRACT && cfg.mode != FaceMode.OFF);
                if (!cfg.splitNow()) pick(FaceConfig.base(list)); // In lists only show on a split Push/Pull face
                break;
            case PipeActionMessage.REDSTONE:
                cfg.redstone = Math.floorMod(cfg.redstone + (a < 0 ? -1 : 1), 3);
                break;
            case PipeActionMessage.AMOUNT: {
                int now = cfg.amount <= 0 ? max : cfg.amount;
                int next = (int) Math.max(1L, Math.min((long) max, (long) now + Math.max(-max, Math.min(max, a))));
                cfg.amount = next >= max ? 0 : next; // 0: the tier's most
                break;
            }
            case PipeActionMessage.TICKS: {
                int now = cfg.interval(pipe.tier());
                int next = Math.max(minTicks, Math.min(1200, now + clampStep(a)));
                cfg.ticks = next <= minTicks ? 0 : next;
                break;
            }
            case PipeActionMessage.PRIORITY:
                cfg.priority = Math.max(-99, Math.min(99, cfg.priority + Math.max(-10, Math.min(10, a))));
                break;
            case PipeActionMessage.OVERFLOW:
                cfg.acceptOverflow = !cfg.acceptOverflow;
                break;
            case PipeActionMessage.KIND:
                if (a < 0 || a >= FaceConfig.Kind.values().length) return;
                if (a == FaceConfig.Kind.EXISTING.ordinal() && FaceConfig.base(list) == FaceConfig.VOID) return; // never "void everything"
                fl().kind = FaceConfig.Kind.values()[a];
                break;
            case PipeActionMessage.BLACKLIST: // 2.0's button: the Deny list does it now
                return;
            case PipeActionMessage.DAMAGE: {
                FaceConfig.Damage[] all = FaceConfig.Damage.values();
                fl().damage = all[Math.floorMod(fl().damage.ordinal() + (a < 0 ? -1 : 1), all.length)];
                break;
            }
            case PipeActionMessage.NBT:
                fl().matchNbt = !fl().matchNbt;
                break;
            case PipeActionMessage.ORE:
                fl().oreDict = !fl().oreDict;
                break;
            case PipeActionMessage.SNAPSHOT:
                snapshot();
                page = 0;
                break;
            case PipeActionMessage.CLEAR:
                fl().clear();
                page = 0;
                break;
            case PipeActionMessage.COUNT: // a: the entry (any page)
                if (a < 0 || a >= fl().slots() || fl().get(a) == null || FaceConfig.base(list) == FaceConfig.DENY) return;
                fl().setCount(a, Math.max(0, Math.min(fluid() ? 10_000_000 : 1_000_000, fl().count(a) + clampStep(b))));
                break;
            case PipeActionMessage.LIST:
                if (a < 0 || a >= cfg.lists.length || a >= FaceConfig.IN && !cfg.splitNow()) return;
                pick(a);
                detectAndSendChanges(); // only what the menu shows changed, not the face
                return;
            case PipeActionMessage.PAGE: // 2.5.0
                page = Pages.turn(0, pagesNow(), a);
                detectAndSendChanges(); // only what the menu shows
                return;
            case PipeActionMessage.GHOST: // 2.5.0: a click on a ghost slot, naming the entry (its page included)
                ghost(a, b, player);
                return;
            case PipeActionMessage.SPLIT: // 2.4.2: separate In and Out lists, Push/Pull faces only
                if (cfg.mode != FaceMode.PUSH_PULL) return;
                cfg.split = a != 0;
                if (!cfg.split) pick(FaceConfig.base(list));
                break;
            case PipeActionMessage.SPREAD: {
                FaceConfig.Spread[] all = FaceConfig.Spread.values();
                cfg.spread = all[Math.floorMod(cfg.spread.ordinal() + (a < 0 ? -1 : 1), all.length)];
                break;
            }
            case PipeActionMessage.SET_SLOT: // a: the entry (any page)
                if (a < 0 || a >= pagesNow() * FilterList.PAGE || stack == null || stack.getItem() == null) return;
                setSlot(a, stack, -1);
                break;
            case PipeActionMessage.TAG:
                cfg.tag = FaceConfig.cleanTag(text);
                // 2.16.0: a conduit's face has one tag for all its lanes (a Universal Pipe pair is one tag, not three)
                if (pipe.conduit() != null && side >= 0 && side < 6) for (TilePipe l : pipe.conduit()
                    .lanes()) if (l != pipe && l.blockOn(side)) {
                        l.face(side).tag = cfg.tag;
                        l.faceChanged();
                    }
                break;
            case PipeActionMessage.FACE:
                if (a >= 0 && a < 6 && a != side && pipe.blockOn(a)) PipeGui.open(player, pipe, a);
                else if (a >= 0 && a < 6 && a != side && pipe.conduit() != null && pipe.conduit() // 2.16.0: another lane there
                    .laneOn(a)
                    .blockOn(a)) PipeGui.open(player, pipe.conduit()
                        .laneOn(a), a);
                return;
            case PipeActionMessage.LANE: { // 2.16.0: a conduit's other lane, on this side if it touches a block there
                TileConduit c = pipe.conduit();
                if (c == null || a < 0 || a >= TileConduit.LANES.length) return;
                TilePipe l = c.lane(TileConduit.LANES[a]);
                if (l == pipe) return;
                int s = l.blockOn(side) ? side : -1;
                for (int k = 0; k < 6 && s < 0; k++) if (l.blockOn(k)) s = k;
                if (s >= 0) PipeGui.open(player, l, s);
                return;
            }
            default:
                return;
        }
        changed();
    }

    /** Shows another list, from its first page. */
    void pick(int l) {
        if (l != list) page = 0;
        list = l;
    }

    static int clampStep(int step) {
        return Math.max(-100_000, Math.min(100_000, step));
    }

    /** The filter becomes a list of what the block on this face holds now (each item once, up to the list's room). */
    void snapshot() {
        if (source()) return;
        int room = FilterList.MAX;
        List<ItemStack> found = new ArrayList<>();
        ForgeDirection d = ForgeDirection.getOrientation(side);
        int x = pipe.xCoord + d.offsetX, y = pipe.yCoord + d.offsetY, z = pipe.zCoord + d.offsetZ;
        if (essentia()) { // 2.8.0: a crystal of each aspect the block holds
            if (EssentiaMover.TC) {
                EssentiaMover.Tank t = EssentiaMover.tank(pipe.getWorldObj(), x, y, z, d.getOpposite());
                if (t != null) for (String a : t.contents().keySet()) if (found.size() < room) found.add(EssentiaMover.sample(a).copy());
            }
        } else if (fluid()) {
            net.minecraftforge.fluids.IFluidHandler t = FluidMover.tank(pipe.getWorldObj(), x, y, z);
            if (t != null) for (FluidStack f : FluidMover.contents(t, d.getOpposite())) {
                ItemStack filled = net.minecraftforge.fluids.FluidContainerRegistry.fillFluidContainer(f.copy(),
                    new ItemStack(net.minecraft.init.Items.bucket));
                if (filled != null && found.size() < room) found.add(filled);
            }
        } else {
            IInventory inv = ItemMover.inventory(pipe.getWorldObj(), x, y, z);
            if (inv != null) {
                for (int i = 0; i < inv.getSizeInventory() && found.size() < room; i++) {
                    ItemStack s = inv.getStackInSlot(i);
                    if (s == null) continue;
                    boolean seen = false;
                    for (ItemStack f : found) seen |= ItemMover.stackable(f, s);
                    if (!seen) found.add(one(s));
                }
            }
        }
        FilterList l = fl();
        l.clear();
        for (int i = 0; i < found.size(); i++) l.set(i, found.get(i));
        l.kind = FaceConfig.Kind.ITEMS;
    }

    void changed() {
        if (pipe.getWorldObj().isRemote) return;
        pipe.faceChanged();
        detectAndSendChanges();
    }

    /**
     * 2.4.5: a creative source's menu says why it moves nothing, when that is plain from its own network (a tagged
     * source may have takers elsewhere, so it says nothing then).
     */
    String sourceHint(PipeNetwork net) {
        return source() ? sourceHint(cfg, net) : null;
    }

    public static String sourceHint(FaceConfig cfg, PipeNetwork net) {
        if (!cfg.allow.hasEntries()) return "Allow list empty: it makes nothing";
        if (cfg.tag != null && !cfg.tag.isEmpty()) return null;
        boolean request = false, taker = false;
        for (PipeNetwork.Face f : net.all) {
            if (f.side == TilePipe.SOURCE) continue;
            FaceMode m = f.cfg.mode;
            if (m == FaceMode.REQUEST) request = true;
            if (m == FaceMode.INSERT || m == FaceMode.PUSH_PULL || m == FaceMode.REQUEST
                || m == FaceMode.PROVIDE && f.cfg.acceptOverflow) taker = true;
        }
        if (cfg.mode == FaceMode.PROVIDE && !request) return "Provide: only Request faces take it (none here)";
        if (cfg.mode == FaceMode.EXTRACT && !taker) return "Pull: no Push face here takes it";
        return null;
    }

    /**
     * Sends the settings (as one compound) to the player when they changed: 2.5.0, only the entries of the page shown
     * ({@link FaceConfig#view}); the slots hold that page too.
     */
    @Override
    public void detectAndSendChanges() {
        boolean server = !pipe.getWorldObj().isRemote;
        if (server) {
            pages = pagesNow();
            page = Math.max(0, Math.min(pages - 1, page));
        }
        super.detectAndSendChanges();
        if (!server) return;
        NBTTagCompound t = state();
        String s = t.toString();
        if (s.equals(lastSent)) return;
        lastSent = s;
        for (Object o : crafters) {
            if (o instanceof EntityPlayerMP) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), (EntityPlayerMP) o);
        }
    }

    /** What the player's screen is sent (server side; public for the self-tests). */
    public NBTTagCompound state() {
        NBTTagCompound t = cfg.view(list, Pages.first(page), Pages.first(page) + FilterList.PAGE);
        t.setInteger("Max", max);
        t.setInteger("MinTicks", minTicks);
        t.setByte("List", (byte) list);
        t.setByte("Page", (byte) page);
        t.setByte("Pages", (byte) pages);
        PipeNetwork net = PipeNetworks.networkAt(pipe.getWorldObj(), pipe.xCoord, pipe.yCoord, pipe.zCoord, pipe.kind());
        t.setString("Net", net == null ? "" : net.tooBig ? "network too big: it does nothing" : sourceHint(net) != null ? sourceHint(net)
            : net.pipes.size() + " pipes, " + net.all.size() + " faces on this network");
        return t;
    }

    @Override
    public void addCraftingToCrafters(ICrafting c) {
        super.addCraftingToCrafters(c);
        lastSent = null;
        detectAndSendChanges();
    }

    /** The client's copy, from the server. */
    @Override
    public void receive(NBTTagCompound t) {
        cfg = FaceConfig.read(t);
        max = t.getInteger("Max");
        minTicks = t.getInteger("MinTicks");
        list = Math.max(0, Math.min(cfg.lists.length - 1, t.getByte("List")));
        pages = Math.max(1, t.getByte("Pages"));
        page = Math.max(0, Math.min(pages - 1, t.getByte("Page")));
        netState = t.getString("Net");
    }

    /** A ghost slot: shows the filter item, takes nothing, gives nothing. */
    public static final class Ghost extends Slot {

        public Ghost(IInventory inv, int i, int x, int y) {
            super(inv, i, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack s) {
            return false;
        }

        @Override
        public boolean canTakeStack(EntityPlayer p) {
            return false;
        }
    }
}
