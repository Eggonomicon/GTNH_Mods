package com.valier.tweaks.machine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;

import appeng.api.AEApi;
import appeng.api.config.SecurityPermissions;
import appeng.api.implementations.tiles.ICraftingMachine;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.networking.security.ISecurityGrid;
import appeng.api.networking.security.MachineSource;
import appeng.api.storage.data.IAEItemStack;
import appeng.container.ContainerNull;
import appeng.core.worlddata.WorldData;
import appeng.helpers.DualityInterface;
import appeng.helpers.PatternHelper;
import appeng.items.misc.ItemEncodedPattern;
import appeng.me.GridAccessException;
import appeng.me.GridNode;
import appeng.me.helpers.AENetworkProxy;
import appeng.tile.misc.TileInterface;
import appeng.util.Platform;
import appeng.util.inv.MEInventoryCrafting;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Direct ME Interface machine. The interface provides the pattern, channel and
 * grid endpoint. The CPU has extracted the input table and owns it until we
 * return true. Never mutate that table or simulate a second grid extraction.
 */
public final class TileMolecular extends TileGrandMachine implements ICraftingMachine {
    private static final String STORE = "MolecularQueue";
    private static final int MAX_ORDERS = 64, MAX_RETURNS = 10 * MAX_ORDERS, INSERT_BUDGET = 16;
    // The CPU creates a fresh MEInventoryCrafting per dispatch. Keep no strong
    // references to old worlds or tables. Reject a repeat even on another port.
    private static final Map<InventoryCrafting, Boolean> ACCEPTED = new WeakHashMap<>();
    private final List<Order> pending = new ArrayList<>();
    private final Deque<ItemStack> returns = new ArrayDeque<>();
    private boolean busy;
    private ForgeDirection port = ForgeDirection.UNKNOWN;
    private long securityKey;
    private boolean secured;
    private String customer = "";
    private int batchTier, paid, player = -1;

    public static void register() {
        GameRegistry.registerTileEntity(TileMolecular.class, "valiertweaks.molecular");
    }

    private static final class Order {
        final ItemStack[] raw = new ItemStack[9];
        ItemStack expected;
    }

    private static boolean sameCount(ItemStack a, ItemStack b) {
        return a != null && b != null && a.stackSize == b.stackSize && TileMachine.same(a, b);
    }

    private static boolean stack(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= Math.min(64, s.getMaxStackSize());
    }

    private boolean empty() {
        return pending.isEmpty() && returns.isEmpty();
    }

    private static final class Link {
        final TileInterface host;
        final AENetworkProxy proxy;
        final int player;
        final long key;
        final boolean secured;

        Link(TileInterface h, AENetworkProxy p, int id, long k, boolean sec) {
            host = h;
            proxy = p;
            player = id;
            key = k;
            secured = sec;
        }
    }

    private Link link(ForgeDirection side) throws GridAccessException {
        if (side == null || side == ForgeDirection.UNKNOWN || owner == null || !(worldObj instanceof WorldServer)
            || worldObj.isRemote || length <= 0 || !allowed() || isInvalid()) return null;
        if (!empty() && (side != port || !owner.toString().equals(customer))) return null;
        int x = xCoord + side.offsetX, y = yCoord + side.offsetY, z = zCoord + side.offsetZ;
        if (!worldObj.blockExists(x, y, z)) return null;
        TileEntity tile = worldObj.getTileEntity(x, y, z);
        if (tile == null || tile.getClass() != TileInterface.class || tile.isInvalid()) return null;
        TileInterface host = (TileInterface) tile;
        if (!host.getTargets().contains(side.getOpposite())) return null;
        AENetworkProxy proxy = host.getProxy();
        if (proxy == null || !proxy.isActive()) return null;
        IGridNode node = proxy.getNode();
        if (!(node instanceof GridNode) || !node.isActive() || node.getPlayerID() < 0) return null;
        // AE's player index is keyed by UUID. A non-empty profile name is
        // required for the lookup even when the player has logged out.
        int id = WorldData.instance().playerData().getPlayerID(new GameProfile(owner, owner.toString()));
        if (id < 0 || node.getPlayerID() != id) return null;
        ISecurityGrid auth = proxy.getSecurity();
        if (auth == null || (auth.isAvailable() && auth.getOwner() != id)
            || !auth.hasPermission(id, SecurityPermissions.EXTRACT)
            || !auth.hasPermission(id, SecurityPermissions.CRAFT)
            || !auth.hasPermission(id, SecurityPermissions.INJECT)) return null;
        long key = ((GridNode) node).getLastSecurityKey();
        if (!empty() && (key != securityKey || auth.isAvailable() != secured || id != player)) return null;
        return new Link(host, proxy, id, key, auth.isAvailable());
    }

    private static boolean installed(Link link, ICraftingPatternDetails plan) {
        if (plan == null || plan.getClass() != PatternHelper.class || !plan.isCraftable()) return false;
        DualityInterface face = link.host.getInterfaceDuality();
        if (face == null || face.isFakeCraftingMode() || face.craftingList == null || !face.craftingList.contains(plan)) return false;
        ItemStack pattern = plan.getPattern();
        if (pattern == null || pattern.getItem() == null || pattern.getItem().getClass() != ItemEncodedPattern.class) return false;
        IInventory slots = face.getPatterns();
        for (int i = 0; i < slots.getSizeInventory(); i++) {
            ItemStack real = slots.getStackInSlot(i);
            if (stack(real) && TileMachine.same(real, pattern)) return true;
        }
        return false;
    }

    private boolean recipe(Order order) {
        InventoryCrafting copy = new InventoryCrafting(new ContainerNull(), 3, 3);
        boolean any = false;
        for (int i = 0; i < 9; i++) if (order.raw[i] != null) {
            if (!stack(order.raw[i]) || order.raw[i].stackSize != 1) return false;
            copy.setInventorySlotContents(i, order.raw[i].copy());
            any = true;
        }
        if (!any || !stack(order.expected)) return false;
        IRecipe actual = Platform.findMatchingRecipe(copy, worldObj);
        return actual != null && actual.matches(copy, worldObj) && sameCount(actual.getCraftingResult(copy), order.expected);
    }

    private Order accept(Link link, ICraftingPatternDetails plan, MEInventoryCrafting table) throws GridAccessException {
        if (!installed(link, plan) || table.getSizeInventory() != 9) return null;
        IAEItemStack[] in = plan.getInputs(), out = plan.getOutputs();
        if (in == null || in.length != 9 || out == null || out.length != 1 || out[0] == null
            || !link.proxy.getCrafting().isRequesting(out[0])) return null;
        Order order = new Order();
        for (int i = 0; i < 9; i++) {
            ItemStack s = table.getStackInSlot(i);
            if (in[i] == null) {
                if (s != null || table.getAEStackInSlot(i) != null) return null;
                continue;
            }
            if (!stack(s) || s.stackSize != 1 || in[i].getStackSize() != 1
                || !(table.getAEStackInSlot(i) instanceof IAEItemStack)) return null;
            IAEItemStack taken = (IAEItemStack) table.getAEStackInSlot(i);
            if (taken.getStackSize() != 1 || !sameCount(s, taken.getItemStack())
                || (!plan.canSubstitute() && !sameCount(s, in[i].getItemStack()))
                || !plan.isValidItemForSlot(i, s, worldObj)) return null;
            order.raw[i] = s.copy();
        }
        ItemStack expected = plan.getOutput(table, worldObj);
        if (!stack(expected) || expected.stackSize != out[0].getStackSize() || !sameCount(expected, out[0].getItemStack())) return null;
        order.expected = expected.copy();
        return recipe(order) ? order : null;
    }

    @Override
    public boolean acceptsPlans() {
        // DualityInterface falls back to inserting ordinary items when false.
        // Always handle the request here, including a clean false while busy.
        return true;
    }

    @Override
    public boolean pushPattern(ICraftingPatternDetails plan, InventoryCrafting table, ForgeDirection side) {
        if (busy || table == null || table.getClass() != MEInventoryCrafting.class || ACCEPTED.containsKey(table)
            || !returns.isEmpty() || paid != 0 || tier() < MolecularBridge.MIN_TIER
            || pending.size() >= MolecularBridge.parallel(tier()) || (batchTier > 0 && batchTier != tier())) return false;
        busy = true;
        try {
            Link link = link(side);
            if (link == null) return false;
            Order order = accept(link, plan, (MEInventoryCrafting) table);
            if (order == null) return false;
            if (empty()) {
                batchTier = tier();
                port = side;
                securityKey = link.key;
                secured = link.secured;
                player = link.player;
                customer = owner.toString();
            }
            pending.add(order);
            ACCEPTED.put(table, Boolean.TRUE);
            saveSoon();
            return true;
        } catch (GridAccessException unavailable) {
            return false;
        } finally {
            busy = false;
        }
    }

    private void resetPort() {
        batchTier = paid = 0;
        player = -1;
        securityKey = 0;
        secured = false;
        port = ForgeDirection.UNKNOWN;
        customer = "";
    }

    private void flush(Link link) throws GridAccessException {
        MachineSource source = new MachineSource(link.host);
        for (int n = 0; n < INSERT_BUDGET && !returns.isEmpty(); n++) {
            ItemStack s = returns.peekFirst();
            IAEItemStack put = AEApi.instance().storage().createItemStack(s.copy());
            if (put == null || put.getStackSize() != s.stackSize) {
                status = FULL;
                return;
            }
            IAEItemStack rest = Platform.poweredInsert(link.proxy.getEnergy(),
                link.proxy.getStorage().getItemInventory(), put, source);
            if (rest == null || rest.getStackSize() == 0) {
                returns.removeFirst();
                saveSoon();
            } else {
                long left = rest.getStackSize();
                if (left > 0 && left < s.stackSize) {
                    s.stackSize = (int) left;
                    saveSoon();
                }
                status = FULL;
                return;
            }
        }
        if (empty()) resetPort();
    }

    private boolean products(Order order, List<ItemStack> out) {
        // Re-resolve after a reload or recipe change. A serialized result is
        // only an expectation, never authority to produce an arbitrary stack.
        if (!recipe(order)) return false;
        out.add(order.expected.copy());
        for (ItemStack s : order.raw) if (s != null) {
            ItemStack back = Platform.getContainerItem(s.copy());
            if (back != null) {
                if (!stack(back)) return false;
                out.add(back.copy());
            }
        }
        return true;
    }

    private void complete() {
        for (Order order : pending) {
            List<ItemStack> finishedOrder = new ArrayList<>(10);
            if (products(order, finishedOrder)) {
                returns.addAll(finishedOrder);
                finished++;
            } else {
                // The pattern no longer maps to this recipe. Refund exactly
                // what the network handed us, never a stale cached output.
                for (ItemStack s : order.raw) if (s != null) returns.addLast(s);
            }
        }
        pending.clear();
        paid = 0;
        saveSoon();
    }

    /** Ticks until it tries again after it could not go on. */
    private int wait;

    void step() {
        if (busy || wait-- > 0) return;
        wait = 0;
        level = 0;
        used = 0;
        status = IDLE;
        if (empty()) return;
        busy = true;
        try {
            Link link = link(port);
            if (link == null) {
                status = STOPPED;
                return;
            }
            if (!returns.isEmpty()) {
                flush(link);
                return;
            }
            if (batchTier < MolecularBridge.MIN_TIER || tier() < batchTier
                || pending.size() > MolecularBridge.parallel(batchTier)) {
                status = BETTER_CORE;
                return;
            }
            int rise = Math.min(8, batchTier) - MolecularBridge.MIN_TIER;
            int ticks = 8 >> Math.min(2, rise);
            double need = 100.0 * pending.size() / ticks * power(); // the same for a craft on every core
            int boost = overclock > 0 && overclock <= 3 && stoked() && paid + 1 < ticks ? overclock : 0;
            if (boost > 0 && eu < need && charge < need / EU_PER_CHARGE + drain(boost)) boost = 0;
            if (!(need > 0) || !pay(need, boost == 0 ? 0 : drain(boost))) {
                status = NO_POWER;
                return;
            }
            level = boost;
            status = RUNNING;
            paid += MULT[boost];
            if (paid >= ticks) {
                complete();
                flush(link);
            } else saveSoon();
        } catch (GridAccessException disconnected) {
            status = STOPPED;
        } finally {
            if (status == STOPPED || status == FULL) wait = 10;
            busy = false;
        }
    }

    String summary() {
        if (!returns.isEmpty()) return "Returning " + returns.size() + " stacks to the original ME Interface";
        if (pending.isEmpty()) return "MV+ | Point an owned full ME Interface at this controller";
        return pending.size() + " of " + MolecularBridge.parallel(batchTier) + " crafts via " + port.name();
    }

    @Override
    boolean pulls() {
        return false;
    }

    @Override
    boolean valid(int slot, ItemStack stack) {
        return slot >= IN + OUT && super.valid(slot, stack);
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        if (empty()) {
            t.removeTag(STORE);
            return;
        }
        NBTTagCompound q = new NBTTagCompound();
        q.setString("Owner", customer);
        q.setInteger("Player", player);
        q.setInteger("Face", port.ordinal());
        q.setLong("Key", securityKey);
        q.setBoolean("Secured", secured);
        q.setInteger("Tier", batchTier);
        q.setInteger("Paid", paid);
        NBTTagList list = new NBTTagList();
        for (Order order : pending) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setTag("Table", stacks(order.raw));
            entry.setTag("Expected", order.expected.copy().writeToNBT(new NBTTagCompound()));
            list.appendTag(entry);
        }
        q.setTag("Orders", list);
        NBTTagList back = new NBTTagList();
        for (ItemStack s : returns) back.appendTag(s.copy().writeToNBT(new NBTTagCompound()));
        q.setTag("Return", back);
        t.setTag(STORE, q);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        pending.clear();
        returns.clear();
        resetPort();
        if (!t.hasKey(STORE)) return;
        NBTTagCompound q = t.getCompoundTag(STORE);
        NBTTagList list = q.getTagList("Orders", 10), back = q.getTagList("Return", 10);
        // Only one ownership phase may exist. Never replay both raw items and products.
        if ((list.tagCount() > 0 && back.tagCount() > 0)
            || list.tagCount() > MAX_ORDERS || back.tagCount() > MAX_RETURNS) return;
        List<Order> restored = new ArrayList<>();
        List<ItemStack> buffer = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            Order order = new Order();
            NBTTagList raw = entry.getTagList("Table", 10);
            if (raw.tagCount() < 1 || raw.tagCount() > 9) return;
            stacks(raw, order.raw);
            int seen = 0;
            for (ItemStack s : order.raw) if (s != null) {
                if (!stack(s) || s.stackSize != 1) return;
                seen++;
            }
            if (seen != raw.tagCount()) return;
            order.expected = ItemStack.loadItemStackFromNBT(entry.getCompoundTag("Expected"));
            if (!stack(order.expected)) return;
            restored.add(order);
        }
        for (int i = 0; i < back.tagCount(); i++) {
            ItemStack s = ItemStack.loadItemStackFromNBT(back.getCompoundTagAt(i));
            if (!stack(s)) return;
            buffer.add(s);
        }
        pending.addAll(restored);
        returns.addAll(buffer);
        if (empty()) return;
        customer = q.getString("Owner");
        player = q.getInteger("Player");
        port = ForgeDirection.getOrientation(q.getInteger("Face"));
        securityKey = q.getLong("Key");
        secured = q.getBoolean("Secured");
        batchTier = q.getInteger("Tier");
        int ticks = 8 >> Math.max(0, Math.min(2, batchTier - MolecularBridge.MIN_TIER));
        paid = Math.max(0, Math.min(ticks - 1, q.getInteger("Paid")));
    }

    private void drop(ItemStack s) {
        if (s != null) worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + .5, yCoord + .5, zCoord + .5, s));
    }

    @Override
    void dropAll() {
        super.dropAll();
        for (Order order : pending) for (ItemStack s : order.raw) drop(s);
        pending.clear();
        while (!returns.isEmpty()) drop(returns.removeFirst());
        resetPort();
    }
}
