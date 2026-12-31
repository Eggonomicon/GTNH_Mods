package com.valier.tweaks.adn;

import net.minecraft.item.Item;
import net.minecraft.util.EnumChatFormatting;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCraftResult;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.inventory.SlotCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeFaceMessage;
import com.valier.tweaks.pipe.ValierMenu;

/**
 * A Scrying Glass's menu: the network's items, a crafting grid that fills itself again from the network, and the player's
 * inventory. The whole list goes out once, 2,000 kinds a tick; after that only what changed.
 */
public class GlassMenu extends Container implements ValierMenu, AdnNet.Viewer {

    /** a = the kind's number; b = 0 a stack, 1 half of one, 2 a stack into the inventory, 3 one more onto the hand. */
    public static final int TAKE = 50;
    /** The stack in the hand goes in: b = 0 all of it, 1 one. */
    public static final int PUT = 51;
    /** The crafting grid is emptied into the network. */
    public static final int CLEAR = 52;
    /** Another network's name. */
    public static final int NAME = 53;
    /** The bucket, cell, tank or phial in the hand is filled with kind a, or emptied into the network: b = 0 all of the stack, 1 one. */
    public static final int POUR = 57;
    /** b of kind a are to be made: the plan is worked out and shown. */
    public static final int CRAFT = 58;
    /** The plan shown is carried out. */
    public static final int START = 59;
    /** The job of number a is stopped. */
    public static final int STOP = 60;
    /** b of kind a are kept in stock (0: no longer). */
    public static final int KEEP = 61;
    /** a = 1: the list of what is kept in stock is on the screen. */
    public static final int WATCH = 62;
    static final int RESULT = 0, MATRIX = 1, INV = 10, END = 46, A_TICK = 2000;

    /** A kind as the player's computer knows it. */
    public static final class Shown {

        public final int id;
        /** One of these three. */
        public final ItemStack item;
        public final FluidStack fluid;
        public final String aspect;
        public long count;
        /** An Envoy can make it. */
        public boolean made;
        private String name, mod;

        /** Something in a list of its own. */
        public static Shown of(NBTTagCompound t) {
            Object what = EnvoyMenu.thing(t);
            return what == null ? null : new Shown(t.getInteger("Id"), what);
        }

        Shown(int id, Object what) {
            this.id = id;
            item = what instanceof ItemStack ? (ItemStack) what : null;
            fluid = what instanceof FluidStack ? (FluidStack) what : null;
            aspect = what instanceof String ? (String) what : null;
        }

        public int kind() {
            return item != null ? AdnKey.ITEM : fluid != null ? AdnKey.FLUID : AdnKey.ESSENTIA;
        }

        /** Its name as players see it. */
        public String title() {
            return item != null ? item.getDisplayName() : fluid != null ? fluid.getLocalizedName() : AdnEssentia.name(aspect);
        }

        public String name() {
            if (name == null) try {
                name = EnumChatFormatting.getTextWithoutFormattingCodes(title())
                    .toLowerCase(Locale.ROOT);
            } catch (RuntimeException e) {
                name = "";
            }
            return name;
        }

        public String mod() {
            if (mod == null) {
                String s = item != null ? String.valueOf(Item.itemRegistry.getNameForObject(item.getItem()))
                    : fluid != null ? String.valueOf(FluidRegistry.getDefaultFluidName(fluid.getFluid())) : "Thaumcraft:";
                mod = s.substring(0, Math.max(0, s.indexOf(':')))
                    .toLowerCase(Locale.ROOT);
            }
            return mod;
        }
    }

    final TileGlass tile;
    final EntityPlayer player;
    final World world;
    public final int x, y, z;
    private AdnNet net;
    private final InventoryCrafting grid;
    private final InventoryCraftResult result = new InventoryCraftResult();
    // Server: what this player's computer knows
    private final Set<Integer> sent = new HashSet<>();
    private boolean fresh = true;
    private int sendAt;
    private String lastState;
    private int ticks;
    // Player's computer
    public final Map<Integer, Shown> shown = new HashMap<>();
    /** Counts what was heard, so the screen sorts again only then. */
    public int news;
    public NBTTagCompound state = new NBTTagCompound();
    private final ItemStack[] clientMatrix = new ItemStack[9];

    /** The slot of the player's inventory with what is looked into from the hand, or -1: a block. */
    final int held;

    public GlassMenu(TileGlass tile, EntityPlayer player, World world, int x, int y, int z) {
        this(tile, player, world, x, y, z, -1);
    }

    /** On the player's computer: what lies in that slot is looked into. */
    public static GlassMenu hand(EntityPlayer p, int at) {
        return new GlassMenu(null, p, p.worldObj, 0, -1, 0, at);
    }

    /** A Far Glass, not a folio or a block. */
    public boolean far() {
        return held >= 0 && !state.getBoolean("Folio");
    }

    /** The same on the server, or null. */
    public static GlassMenu open(EntityPlayer p, int at) {
        return HandGlass.open(p, at);
    }

    private boolean may(EntityPlayer p) {
        return held >= 0 || LootSpawners.mayChange(p, world, x, y, z);
    }

    GlassMenu(TileGlass tile, EntityPlayer player, World world, int x, int y, int z, int held) {
        this.held = held;
        this.tile = tile;
        this.player = player;
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        grid = new Matrix();
        addSlotToContainer(new Result(player));
        for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(grid, i, 0, 0));
        for (int i = 0; i < 27; i++) addSlotToContainer(slot(9 + i));
        for (int i = 0; i < 9; i++) addSlotToContainer(slot(i));
        layout(6);
        if (server()) {
            tile.open.add(this);
            look();
        }
        findRecipe();
    }

    /** What is looked into stays where it is while its menu is open. */
    private Slot slot(int i) {
        return i != held ? new Slot(player.inventory, i, 0, 0) : new Slot(player.inventory, i, 0, 0) {

            @Override
            public boolean canTakeStack(EntityPlayer p) {
                return false;
            }

            @Override
            public boolean isItemValid(ItemStack s) {
                return false;
            }
        };
    }

    private boolean held(int slot) {
        return held >= 0 && slot == (held < 9 ? INV + 27 + held : INV + held - 9);
    }

    @Override
    public ItemStack slotClick(int slot, int button, int mode, EntityPlayer p) {
        return held(slot) || mode == 2 && button == held && held >= 0 ? null : super.slotClick(slot, button, mode, p);
    }

    /** Where the slots are with that many rows of the network shown (the player's computer picks what fits). */
    public void layout(int rows) {
        int top = craftY(rows);
        place(RESULT, 120, top + 18);
        for (int i = 0; i < 9; i++) place(MATRIX + i, 26 + i % 3 * 18, top + i / 3 * 18);
        for (int i = 0; i < 27; i++) place(INV + i, 8 + i % 9 * 18, top + 70 + i / 9 * 18);
        for (int i = 0; i < 9; i++) place(INV + 27 + i, 8 + i * 18, top + 128);
    }

    /** Where the network's items begin. */
    public static final int TOP = 22;

    public static int craftY(int rows) {
        return TOP + rows * 18 + 6;
    }

    private void place(int slot, int sx, int sy) {
        Slot s = (Slot) inventorySlots.get(slot);
        s.xDisplayPosition = sx;
        s.yDisplayPosition = sy;
    }

    /** Whose computer is told, or null (a machine's player). */
    private EntityPlayerMP client() {
        return player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null ? (EntityPlayerMP) player : null;
    }

    boolean server() {
        return tile != null && !world.isRemote;
    }

    // ---- the network -------------------------------------------------------------------------------------------------------

    private void look() {
        if (net != null) net.viewers.remove(this);
        net = tile.network();
        if (net != null) {
            net.flush();
            net.viewers.add(this);
        }
        reset();
    }

    @Override
    public void reset() {
        fresh = true;
        sendAt = 0;
        sent.clear();
        lastState = lastLevels = null;
        levelsSeen = -1;
    }

    @Override
    public void changed(List<AdnNet.Entry> now) {
        if (fresh || client() == null) return; // it is all still to come
        AdnMessage m = new AdnMessage(windowId, false, now.size());
        for (AdnNet.Entry e : now) add(m, e);
        ValierTweaks.NET.sendTo(m, client());
    }

    private void add(AdnMessage m, AdnNet.Entry e) {
        if (e.total <= 0 && !e.made) {
            if (sent.remove(e.id)) m.add(e.id, 0, null);
        } else m.add(e.id, Math.max(0, e.total), e.made, sent.add(e.id) ? e.proto() : null);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!server() || client() == null) return;
        if (net != null && net != tile.network()) look(); // another player gave it another network
        if (fresh || sendAt > 0) {
            // Items first, then fluids, then essentia
            boolean on = net != null && net.on();
            int items = on ? net.entries.size() : 0, fluids = on ? net.fluids.size() : 0, size = on ? net.listed() : 0, to = Math.min(size, sendAt + A_TICK);
            AdnMessage m = new AdnMessage(windowId, fresh, to - Math.min(to, sendAt));
            for (int i = sendAt; i < to; i++) {
                AdnNet.Entry e = i < items ? net.entries.get(i) : i < items + fluids ? net.fluids.get(i - items) : net.aspects.get(i - items - fluids);
                if (!sent.contains(e.id)) add(m, e);
            }
            fresh = false;
            // Kinds that move down the list as others go are told as they change; a last look finds any that were passed over
            sendAt = to < size ? to : 0;
            if (sendAt == 0 && on && sent.size() < size) {
                int missing = 0;
                for (List<AdnNet.Entry> l : net.lists) for (AdnNet.Entry e : l) if ((e.total > 0 || e.made) && !sent.contains(e.id)) missing++;
                if (missing > 0) {
                    ValierTweaks.NET.sendTo(m, client());
                    m = new AdnMessage(windowId, false, missing);
                    for (List<AdnNet.Entry> l : net.lists) for (AdnNet.Entry e : l) if ((e.total > 0 || e.made) && !sent.contains(e.id)) add(m, e);
                }
            }
            ValierTweaks.NET.sendTo(m, client());
        }
        if (ticks++ % 10 != 0) return;
        levels();
        NBTTagCompound t = AdnMenu.describe(tile, net);
        if (net != null && !net.jobs.isEmpty()) t.setTag("JobList", jobs());
        if (held >= 0 && ((HandGlass) tile).folio()) t.setBoolean("Folio", true);
        String s = t.toString();
        if (s.equals(lastState)) return;
        lastState = s;
        ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), client());
    }

    /** The player's computer hears what is in the network. */
    void heard(AdnMessage m) {
        if (m.fresh) shown.clear();
        for (int i = 0; i < m.n; i++) {
            if (m.counts[i] <= 0 && !m.made[i]) {
                shown.remove(m.ids[i]);
                continue;
            }
            Shown s = shown.get(m.ids[i]);
            if (m.items[i] != null) shown.put(m.ids[i], s = new Shown(m.ids[i], m.items[i]));
            if (s == null) continue;
            s.count = m.counts[i];
            s.made = m.made[i];
        }
        news++;
    }

    @Override
    public void receive(NBTTagCompound t) {
        if (t.hasKey("Levels")) levels = t.getTagList("Levels", 10);
        else if (t.hasKey("Plan")) plan = t.getCompoundTag("Plan");
        else state = t;
    }

    /** For the dev client's pictures: so many are kept in stock in that block's network. */
    public static void keep(TileEntity block, ItemStack s, long n) {
        AdnNets.of((TileAdn) block)
            .keep(AdnKey.of(s), n);
    }

    // ---- crafting by the network ---------------------------------------------------------------------------------------------

    /** Player's computer: the plan last worked out, until it is started or put away. */
    public NBTTagCompound plan;
    private Plan planned;

    private NBTTagList jobs() {
        NBTTagList l = new NBTTagList();
        for (Job j : net.jobs) {
            if (l.tagCount() >= 50) break;
            NBTTagCompound k = j.what.write(j.count);
            k.setInteger("Id", j.id);
            k.setLong("Done", j.done);
            long left = 0;
            for (Job.Task q : j.tasks) left += q.left;
            k.setLong("Left", left);
            k.setString("Why", (j.home != null ? "For the ME network. " : j.level() != null ? "For the stock. " : "") + j.why());
            l.appendTag(k);
        }
        return l;
    }

    /** Player's computer: what is kept in stock. */
    public NBTTagList levels = new NBTTagList();
    // Server
    private String lastLevels;
    private int levelsSeen = -1;
    private boolean watching;

    /** What is kept in stock goes out when it was changed, and twice a second while someone looks at the list. */
    private void levels() {
        int now = net == null ? 0 : net.levelsVersion;
        if (levelsSeen == now && !watching) return;
        levelsSeen = now;
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList l = new NBTTagList();
        if (net != null) for (Level v : net.levels.values()) {
            NBTTagCompound k = v.key.write(v.keep);
            AdnNet.Entry e = net.entry(v.key);
            k.setInteger("Id", e.id);
            k.setLong("Have", e.total);
            k.setString("Why", v.state());
            l.appendTag(k);
        }
        t.setTag("Levels", l);
        String s = t.toString();
        if (s.equals(lastLevels)) return;
        lastLevels = s;
        ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, t), client());
    }

    private void plan(AdnNet.Entry e, int n) {
        long t0 = System.nanoTime();
        planned = new Plan(net, e.key, n);
        show(planned, System.nanoTime() - t0, "");
    }

    private void start(EntityPlayer p) {
        if (planned == null) return;
        Plan q = planned.possible() ? new Plan(net, planned.what, planned.count) : planned; // things may have gone since
        planned = null;
        if (net.jobs.size() >= 256) show(q, 0, "256 jobs are running: that is the most.");
        else if (!q.possible() || Job.start(net, q, p.getUniqueID()) == null) show(planned = q, 0, "Something it needs is gone now.");
        else ticks = 0;
    }

    /** What is missing first, then what is taken, then what is made. */
    private void show(Plan q, long nanos, String said) {
        NBTTagCompound t = q.what.write(q.count);
        t.setBoolean("Possible", q.possible());
        t.setString("Said", q.tooLong ? "This is too long a chain to work out." : said);
        t.setInteger("Micros", (int) (nanos / 1000));
        NBTTagList l = new NBTTagList();
        for (int part = 0; part < 4; part++) {
            Map<AdnKey, Long> m = part == 0 ? q.missing : part == 3 ? q.orders : q.used;
            if (part == 2) {
                m = new java.util.LinkedHashMap<>();
                for (Map.Entry<Rite, Long> e : q.crafts.entrySet()) m.merge(e.getKey()
                    .makes(), e.getValue() * e.getKey().make[0], Long::sum);
            }
            for (Map.Entry<AdnKey, Long> e : m.entrySet()) if (l.tagCount() < 200) {
                NBTTagCompound k = e.getKey()
                    .write(e.getValue());
                k.setByte("Part", (byte) part);
                l.appendTag(k);
            }
        }
        t.setTag("Lines", l);
        NBTTagCompound all = new NBTTagCompound();
        all.setTag("Plan", t);
        if (client() != null) ValierTweaks.NET.sendTo(new PipeFaceMessage(windowId, all), client());
        else plan = t;
    }

    // ---- actions -----------------------------------------------------------------------------------------------------------

    @Override
    public boolean canInteractWith(EntityPlayer p) {
        if (held >= 0) return tile == null || ((HandGlass) tile).still();
        if (p.getDistanceSq(x + .5, y + .5, z + .5) > 64) return false;
        return tile == null || !tile.isInvalid() && world.getTileEntity(x, y, z) == tile;
    }

    @Override
    public void apply(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        if (!server() || !canInteractWith(p) || !may(p)) return;
        if (action == NAME) {
            tile.rename(text);
            look();
        } else if (action == CLEAR) clear(p);
        else if (net != null && net.on() && action == CRAFT) {
            AdnNet.Entry e = byId(a);
            if (e != null && e.made && b > 0) plan(e, b);
        } else if (net != null && net.on() && action == START) start(p);
        else if (net != null && action == STOP) {
            for (Job j : net.jobs.toArray(new Job[0])) if (j.id == a) {
                if (j.level() != null) j.level().paused = true; // or it would begin again
                j.cancel();
            }
            ticks = 0;
        }
        else if (net != null && action == KEEP) {
            AdnNet.Entry e = byId(a);
            if (e != null && (b <= 0 || e.made || e.level != null) && !net.keep(e.key, b))
                BlockAdn.tell(p, EnumChatFormatting.RED, Level.MOST + " kinds are kept in stock: that is the most.");
            ticks = 0;
        } else if (action == WATCH) {
            watching = a == 1;
            ticks = 0;
        }
        else if (net != null && action == PUT) put(p, b == 1);
        else if (net != null && action == POUR) pour(p, byId(a), b == 1);
        else if (net != null && action == TAKE) {
            AdnNet.Entry e = byId(a);
            if (e != null && e.key.kind == AdnKey.ITEM) take(p, e, b);
        }
        if (net != null) net.flush();
        if (client() != null) client().updateHeldItem();
        detectAndSendChanges();
    }

    private AdnNet.Entry byId(int id) {
        for (List<AdnNet.Entry> l : net.lists) for (AdnNet.Entry e : l) if (e.id == id) return e;
        return null;
    }

    /** Fills what is in the hand from the network, or empties it into it, one of the stack or as many as it goes. */
    private void pour(EntityPlayer p, AdnNet.Entry want, boolean one) {
        ItemStack held = p.inventory.getItemStack();
        if (held == null) return;
        ItemStack done = null;
        for (int left = one ? 1 : held.stackSize; left > 0; left--) {
            ItemStack single = held.copy();
            single.stackSize = 1;
            ItemStack now = Pouring.use(net, single, want == null ? null : want.key);
            if (now == null) break;
            held.stackSize--;
            if (now.stackSize <= 0 || now.getItem() == null) continue;
            if (done != null && done.isItemEqual(now) && ItemStack.areItemStackTagsEqual(done, now) && done.stackSize < done.getMaxStackSize()) done.stackSize++;
            else {
                if (done != null) give(p, done);
                done = now;
            }
        }
        if (held.stackSize <= 0) {
            p.inventory.setItemStack(done);
            done = null;
        }
        if (done != null) give(p, done);
    }

    private static void give(EntityPlayer p, ItemStack s) {
        if (!p.inventory.addItemStackToInventory(s) || s.stackSize > 0) if (s.stackSize > 0) p.dropPlayerItemWithRandomChoice(s, false);
    }

    private void put(EntityPlayer p, boolean one) {
        ItemStack held = p.inventory.getItemStack();
        if (held == null) return;
        held.stackSize -= (int) net.insert(held, one ? 1 : held.stackSize, false);
        if (held.stackSize <= 0) p.inventory.setItemStack(null);
    }

    private void take(EntityPlayer p, AdnNet.Entry e, int how) {
        ItemStack held = p.inventory.getItemStack();
        int most = Math.max(1, e.proto.getMaxStackSize()), n = (int) Math.min(most, e.total);
        if (how == 2) {
            int fits = Math.min(n, room(p.inventory, e.proto));
            int got = (int) net.take(e, fits, false);
            if (got <= 0) return;
            ItemStack s = e.key.stack(got);
            if (!mergeItemStack(s, INV, END, true) || s.stackSize > 0) if (s.stackSize > 0) s.stackSize -= (int) net.insert(s, s.stackSize, false);
            if (s.stackSize > 0) p.dropPlayerItemWithRandomChoice(s, false);
            return;
        }
        if (how == 3) {
            if (held == null) n = 1;
            else if (AdnKey.of(held)
                .equals(e.key) && held.stackSize < most) n = 1;
            else return;
        } else if (held != null) return;
        else if (how == 1) n = (n + 1) / 2;
        int got = (int) net.take(e, n, false);
        if (got <= 0) return;
        if (held == null) p.inventory.setItemStack(e.key.stack(got));
        else held.stackSize += got;
    }

    /** How many of s fit into a player's inventory. */
    private static int room(InventoryPlayer inv, ItemStack s) {
        int n = 0, most = Math.min(s.getMaxStackSize(), inv.getInventoryStackLimit());
        for (ItemStack o : inv.mainInventory) {
            if (o == null) n += most;
            else if (o.isStackable() && o.isItemEqual(s) && ItemStack.areItemStackTagsEqual(o, s)) n += Math.max(0, most - o.stackSize);
        }
        return n;
    }

    /** The crafting grid's items go into the network, or to the player when it has no room. */
    private void clear(EntityPlayer p) {
        for (int i = 0; i < 9; i++) back(p, i);
        tile.matrixChanged();
    }

    private void back(EntityPlayer p, int i) {
        ItemStack s = tile.matrix[i];
        if (s == null) return;
        if (net != null) s.stackSize -= (int) net.insert(s, s.stackSize, false);
        if (s.stackSize > 0) p.inventory.addItemStackToInventory(s);
        tile.matrix[i] = s.stackSize > 0 ? s : null;
    }

    /** A recipe from NEI: each slot gets the first of its items that the network or the player has. */
    void lay(EntityPlayer p, ItemStack[][] slots) {
        if (!server() || !may(p)) return;
        clear(p);
        for (int i = 0; i < 9; i++) {
            if (tile.matrix[i] != null || slots[i] == null) continue;
            for (int pass = 0; pass < 2 && tile.matrix[i] == null; pass++) for (ItemStack s : slots[i]) {
                if (s == null || s.getItem() == null) continue;
                ItemStack got = pass == 0 ? exact(p, s) : like(p, s);
                if (got == null) continue;
                tile.matrix[i] = got;
                break;
            }
        }
        tile.matrixChanged();
        if (net != null) net.flush();
        detectAndSendChanges();
    }

    private ItemStack exact(EntityPlayer p, ItemStack s) {
        if (s.getItemDamage() == Short.MAX_VALUE) return null;
        AdnNet.Entry e = net == null ? null : net.entry(s);
        if (e != null && net.take(e, 1, false) == 1) return e.key.stack(1);
        for (int i = 0; i < 36; i++) {
            ItemStack o = i == held ? null : p.inventory.mainInventory[i];
            if (o != null && o.isItemEqual(s) && ItemStack.areItemStackTagsEqual(o, s)) return p.inventory.decrStackSize(i, 1);
        }
        return null;
    }

    /** The same item with other NBT (a tool part worn), or of any damage where the recipe takes any. */
    private ItemStack like(EntityPlayer p, ItemStack s) {
        boolean any = s.getItemDamage() == Short.MAX_VALUE;
        if (net != null && !any) for (AdnNet.Entry e : net.anyNbt(s)) if (net.take(e, 1, true) == 1) {
            net.take(e, 1, false);
            return e.key.stack(1);
        }
        if (net != null && any) for (int i = 0; i < 64; i++) {
            List<AdnNet.Entry> l = net.anyNbt(new ItemStack(s.getItem(), 1, i));
            if (l.isEmpty()) continue;
            AdnNet.Entry e = l.get(0);
            if (net.take(e, 1, false) == 1) return e.key.stack(1);
        }
        for (int i = 0; i < 36; i++) {
            ItemStack o = i == held ? null : p.inventory.mainInventory[i];
            if (o != null && o.getItem() == s.getItem() && (any || o.getItemDamage() == s.getItemDamage())) return p.inventory.decrStackSize(i, 1);
        }
        return null;
    }

    // ---- crafting ----------------------------------------------------------------------------------------------------------

    /** The nine slots are the Glass's own, so two players at it see the same ones. */
    private final class Matrix extends InventoryCrafting {

        Matrix() {
            super(GlassMenu.this, 3, 3);
        }

        private ItemStack[] in() {
            return tile == null ? clientMatrix : tile.matrix;
        }

        @Override
        public ItemStack getStackInSlot(int i) {
            return i < 0 || i >= 9 ? null : in()[i];
        }

        @Override
        public ItemStack getStackInRowAndColumn(int r, int c) {
            return r < 0 || r > 2 || c < 0 || c > 2 ? null : in()[r + c * 3];
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int i) {
            return null;
        }

        @Override
        public ItemStack decrStackSize(int i, int n) {
            ItemStack s = in()[i];
            if (s == null) return null;
            ItemStack out = s.stackSize <= n ? s : s.splitStack(n);
            if (out == s || s.stackSize == 0) in()[i] = null;
            changed();
            return out;
        }

        @Override
        public void setInventorySlotContents(int i, ItemStack s) {
            in()[i] = s;
            changed();
        }

        @Override
        public void markDirty() {
            changed();
        }

        private void changed() {
            if (server()) tile.matrixChanged();
            else findRecipe();
        }
    }

    void findRecipe() {
        result.setInventorySlotContents(0, CraftingManager.getInstance()
            .findMatchingRecipe(grid, world));
    }

    /** What the grid makes. Taking it fills each slot again with the same item from the network. */
    private final class Result extends SlotCrafting {

        Result(EntityPlayer p) {
            super(p, grid, result, 0, 0, 0);
        }

        @Override
        public void onPickupFromSlot(EntityPlayer p, ItemStack s) {
            ItemStack[] was = new ItemStack[9];
            if (server()) for (int i = 0; i < 9; i++) if (tile.matrix[i] != null) {
                was[i] = tile.matrix[i].copy();
                was[i].stackSize = 1;
            }
            super.onPickupFromSlot(p, s);
            if (!server() || net == null) return;
            boolean filled = false;
            for (int i = 0; i < 9; i++) if (was[i] != null && tile.matrix[i] == null) {
                AdnNet.Entry e = net.entry(was[i]);
                if (e == null || net.take(e, 1, false) != 1) continue;
                tile.matrix[i] = e.key.stack(1);
                filled = true;
            }
            if (filled) tile.matrixChanged();
        }
    }

    @Override
    public boolean func_94530_a(ItemStack s, Slot slot) {
        return slot.inventory != result && super.func_94530_a(s, slot);
    }

    /** Shift-click: the player's things into the network, the grid's into the inventory, and up to a stack of what it makes. */
    @Override
    public ItemStack transferStackInSlot(EntityPlayer p, int index) {
        Slot slot = (Slot) inventorySlots.get(index);
        if (slot == null || !slot.getHasStack() || held(index)) return null;
        if (index == RESULT) {
            if (!server()) return null;
            ItemStack first = slot.getStack()
                .copy();
            for (int made = 0; made + first.stackSize <= Math.max(first.stackSize, first.getMaxStackSize()); made += first.stackSize) {
                ItemStack now = slot.getStack();
                if (now == null || !ItemStack.areItemStacksEqual(now, first) || room(p.inventory, now) < now.stackSize) break;
                ItemStack out = now.copy();
                out.getItem()
                    .onCreated(out, world, p);
                slot.onPickupFromSlot(p, out.copy());
                mergeItemStack(out, INV, END, true);
                if (out.stackSize > 0) p.dropPlayerItemWithRandomChoice(out, false);
            }
            if (net != null) net.flush();
            detectAndSendChanges();
            return null;
        }
        if (!server()) return null;
        ItemStack s = slot.getStack();
        if (index < INV) mergeItemStack(s, INV, END, true);
        else if (net != null) s.stackSize -= (int) net.insert(s, s.stackSize, false);
        if (s.stackSize <= 0) slot.putStack(null);
        else slot.onSlotChanged();
        if (net != null) net.flush();
        detectAndSendChanges();
        return null;
    }

    @Override
    public void onContainerClosed(EntityPlayer p) {
        super.onContainerClosed(p);
        if (!server()) return;
        tile.open.remove(this);
        if (net != null) net.viewers.remove(this);
        if (held >= 0) ((HandGlass) tile).close();
    }
}
