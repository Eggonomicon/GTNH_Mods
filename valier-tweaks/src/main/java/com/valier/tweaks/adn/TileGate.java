package com.valier.tweaks.adn;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidBlock;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.pipe.TeamScope;

/**
 * The Astral Gate: between the network and the world before it. It breaks the block there, picks up what lies there, sets
 * blocks or drops items. It is called when something beside it changes, and now and then while it waits.
 */
public class TileGate extends TileAdn implements AdnNet.Works {

    public static final int BREAK = 0, PICK = 1, PLACE = 2, DROP = 3, MODES = 4, FILTER = 9;
    /** Redstone: it always works, only with a signal, only without. */
    public static final int ALWAYS = 0, WITH = 1, WITHOUT = 2;

    int mode = PICK, redstone;
    /** The filter names what it leaves alone (breaking and picking up only). */
    boolean except;
    final ItemStack[] filter = new ItemStack[FILTER];
    String why = "";

    @Override
    public int kind() {
        return BlockAdn.GATE;
    }

    void moved() {
        if (server()) AdnNets.wake(this, AdnNets.now() + 1);
    }

    @Override
    public void shown() {
        super.shown();
        moved();
    }

    void set(int m, int r, boolean e) {
        mode = Math.floorMod(m, MODES);
        redstone = Math.floorMod(r, 3);
        except = e;
        why = "";
        saveSoon();
        moved();
    }

    /** For its menu. */
    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Mode", mode);
        t.setInteger("Redstone", redstone);
        t.setBoolean("Except", except);
        t.setString("Why", why);
        NBTTagList l = new NBTTagList();
        for (ItemStack s : filter) l.appendTag(s == null ? new NBTTagCompound() : s.writeToNBT(new NBTTagCompound()));
        t.setTag("Filter", l);
        return t;
    }

    void filter(int i, ItemStack s) {
        if (i < 0 || i >= FILTER) return;
        filter[i] = s == null ? null : s.copy();
        if (s != null) filter[i].stackSize = 1;
        saveSoon();
        moved();
    }

    private boolean empty() {
        for (ItemStack s : filter) if (s != null) return false;
        return true;
    }

    private boolean takes(ItemStack s) {
        boolean named = false;
        for (ItemStack f : filter) if (f != null && f.getItem() == s.getItem() && (f.getItemDamage() == s.getItemDamage() || f.isItemStackDamageable())) named = true;
        return empty() || named != except;
    }

    @Override
    public long work(long tick) {
        AdnNet n = isInvalid() || worldObj == null ? null : network();
        if (n == null || !n.on()) return Long.MAX_VALUE; // it is called when the Loom is there
        why = "";
        if (redstone != ALWAYS && worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord) != (redstone == WITH)) return Long.MAX_VALUE;
        ForgeDirection d = ForgeDirection.getOrientation(facing);
        int x = xCoord + d.offsetX, z = zCoord + d.offsetZ;
        if (!worldObj.blockExists(x, yCoord, z)) return tick + 100;
        if (mode == PICK ? !lies(d) : mode == BREAK && worldObj.isAirBlock(x, yCoord, z)) return tick + (mode == PICK ? 20 : 100); // nothing to do: no more is asked
        if (!TeamScope.mayMine(owner, worldObj, x, z)) {
            why = "The land before it is someone else's.";
            return tick + 200;
        }
        switch (mode) {
            case BREAK:
                return tick + dig(n, x, yCoord, z);
            case PICK:
                return tick + pick(n, d);
            case PLACE:
                return tick + place(n, x, yCoord, z, d);
            default:
                return tick + drop(n, x, yCoord, z);
        }
    }

    private int dig(AdnNet n, int x, int y, int z) {
        Block b = worldObj.getBlock(x, y, z);
        int meta = worldObj.getBlockMetadata(x, y, z);
        if (b.isAir(worldObj, x, y, z)) return 100;
        Fluid f = FluidRegistry.lookupFluidForBlock(b);
        if (f != null || b instanceof BlockLiquid) return meta != 0 && !(b instanceof IFluidBlock) ? 20 : pump(n, b, f, x, y, z);
        if (b.getBlockHardness(worldObj, x, y, z) < 0 || worldObj.getTileEntity(x, y, z) != null) {
            why = "It doesn't break that: it holds something, or can't be broken.";
            return 100;
        }
        List<ItemStack> out = b.getDrops(worldObj, x, y, z, meta, 0);
        for (ItemStack s : out) if (s != null && !takes(s)) return 100;
        if (out.isEmpty() && !empty()) return 100;
        for (ItemStack s : out) if (s != null && n.insert(s, s.stackSize, true) < s.stackSize) {
            why = "The network has no room for it.";
            return 100;
        }
        if (!worldObj.setBlockToAir(x, y, z)) return 100;
        worldObj.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(b) + (meta << 12));
        for (ItemStack s : out) if (s != null) {
            int left = s.stackSize - (int) n.insert(s, s.stackSize, false);
            if (left > 0) spawn(s, left, x, y, z);
        }
        return 4;
    }

    private int pump(AdnNet n, Block b, Fluid f, int x, int y, int z) {
        FluidStack s = null;
        if (b instanceof IFluidBlock) {
            if (((IFluidBlock) b).canDrain(worldObj, x, y, z)) s = ((IFluidBlock) b).drain(worldObj, x, y, z, false);
        } else {
            if (f == null) f = b.getMaterial() == Material.lava ? FluidRegistry.LAVA : FluidRegistry.WATER;
            s = new FluidStack(f, 1000);
        }
        if (s == null || s.amount <= 0 || !empty()) return 20; // a filter of items names no fluid
        if (n.insert(s, s.amount, true) < s.amount) {
            why = "The network has no room for it.";
            return 100;
        }
        if (b instanceof IFluidBlock) s = ((IFluidBlock) b).drain(worldObj, x, y, z, true);
        else worldObj.setBlockToAir(x, y, z);
        n.insert(s, s.amount, false);
        return 10;
    }

    /** Any item it would pick up: looked for in the chunks' own lists before anyone asks whose land it is, which costs more. */
    private boolean lies(ForgeDirection d) {
        int x = xCoord + 3 * d.offsetX, z = zCoord + 3 * d.offsetZ;
        AxisAlignedBB in = AxisAlignedBB.getBoundingBox(x - 2, yCoord - 2, z - 2, x + 3, yCoord + 3, z + 3);
        for (int cx = x - 2 >> 4; cx <= x + 2 >> 4; cx++) for (int cz = z - 2 >> 4; cz <= z + 2 >> 4; cz++) {
            if (!worldObj.blockExists(cx << 4, 64, cz << 4)) continue;
            List<?>[] l = worldObj.getChunkFromChunkCoords(cx, cz).entityLists;
            for (int s = Math.max(0, yCoord - 3 >> 4); s <= yCoord + 3 >> 4 && s < l.length; s++) for (Object o : l[s]) if (o instanceof EntityItem && !((EntityItem) o).isDead && ((EntityItem) o).boundingBox.intersectsWith(in)) {
                ItemStack i = ((EntityItem) o).getEntityItem();
                if (i != null && i.getItem() != null && takes(i)) return true;
            }
        }
        return false;
    }

    /** What lies in the 5 x 5 x 5 blocks before it. */
    private int pick(AdnNet n, ForgeDirection d) {
        double x = xCoord + .5 + 3 * d.offsetX, y = yCoord + .5, z = zCoord + .5 + 3 * d.offsetZ;
        List<?> l = worldObj.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(x - 2.5, y - 2.5, z - 2.5, x + 2.5, y + 2.5, z + 2.5));
        boolean any = false;
        for (Object o : l) {
            EntityItem e = (EntityItem) o;
            ItemStack s = e.getEntityItem();
            if (e.isDead || e.delayBeforeCanPickup > 0 || s == null || s.getItem() == null || s.stackSize <= 0 || !takes(s)) continue;
            int got = (int) n.insert(s, s.stackSize, false);
            if (got <= 0) {
                why = "The network has no room for it.";
                continue;
            }
            any = true;
            if (got >= s.stackSize) e.setDead();
            else {
                ItemStack left = s.copy();
                left.stackSize -= got;
                e.setEntityItemStack(left);
            }
        }
        return any ? 5 : 20;
    }

    private int place(AdnNet n, int x, int y, int z, ForgeDirection d) {
        Block at = worldObj.getBlock(x, y, z);
        if (!at.isAir(worldObj, x, y, z) && !at.isReplaceable(worldObj, x, y, z)) return 100;
        if (empty()) {
            why = "Show it what to set down.";
            return 200;
        }
        for (ItemStack f : filter) {
            if (f == null || !(f.getItem() instanceof ItemBlock)) continue;
            AdnKey k = AdnKey.of(f);
            if (n.take(k, 1, true) < 1) continue;
            ItemBlock it = (ItemBlock) f.getItem();
            if (!worldObj.canPlaceEntityOnSide(it.field_150939_a, x, y, z, false, facing, null, f) || n.take(k, 1, false) < 1) continue;
            EntityPlayer p = FakePlayerFactory.get((WorldServer) worldObj, new GameProfile(owner == null ? new java.util.UUID(0, 0) : owner, "[Astral Gate]"));
            p.setPosition(xCoord + .5, yCoord, zCoord + .5);
            p.rotationYaw = new float[] { 0, 0, 180, 0, 90, 270 }[facing];
            ItemStack s = k.stack(1);
            int meta = it.field_150939_a.onBlockPlaced(worldObj, x, y, z, facing, .5F, .5F, .5F, it.getMetadata(s.getItemDamage()));
            boolean done = it.placeBlockAt(s, p, worldObj, x, y, z, facing, .5F, .5F, .5F, meta);
            if (!done) {
                n.insert(k, 1, false);
                continue;
            }
            worldObj.playSoundEffect(x + .5, y + .5, z + .5, it.field_150939_a.stepSound.func_150496_b(), 1, .8F);
            return 4;
        }
        why = "The network has none of it.";
        return 40;
    }

    private int drop(AdnNet n, int x, int y, int z) {
        if (empty()) {
            why = "Show it what to drop.";
            return 200;
        }
        if (worldObj.getBlock(x, y, z)
            .getMaterial()
            .isSolid()) {
            why = "There is a block before it.";
            return 40;
        }
        if (worldObj.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(x - 1, y - 2, z - 1, x + 2, y + 1, z + 2))
            .size() >= 8) {
            why = "Enough lies there already.";
            return 40;
        }
        for (ItemStack f : filter) if (f != null) {
            int got = (int) n.take(AdnKey.of(f), f.getMaxStackSize(), false);
            if (got <= 0) continue;
            spawn(f, got, x, y, z);
            return 20;
        }
        why = "The network has none of it.";
        return 40;
    }

    private void spawn(ItemStack s, int n, int x, int y, int z) {
        ItemStack k = s.copy();
        k.stackSize = n;
        EntityItem e = new EntityItem(worldObj, x + .5, y + .3, z + .5, k);
        e.motionX = e.motionY = e.motionZ = 0;
        e.delayBeforeCanPickup = 10;
        worldObj.spawnEntityInWorld(e);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (!server()) return;
        AdnNets.asleep(this);
        AdnNets.HERE.remove(this);
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setByte("Mode", (byte) mode);
        t.setByte("Redstone", (byte) redstone);
        t.setBoolean("Except", except);
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < FILTER; i++) if (filter[i] != null) {
            NBTTagCompound s = filter[i].writeToNBT(new NBTTagCompound());
            s.setByte("Slot", (byte) i);
            l.appendTag(s);
        }
        t.setTag("Filter", l);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        mode = Math.max(0, Math.min(MODES - 1, t.getByte("Mode")));
        redstone = Math.max(0, Math.min(2, t.getByte("Redstone")));
        except = t.getBoolean("Except");
        java.util.Arrays.fill(filter, null);
        NBTTagList l = t.getTagList("Filter", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            int at = l.getCompoundTagAt(i)
                .getByte("Slot");
            if (at >= 0 && at < FILTER) filter[at] = ItemStack.loadItemStackFromNBT(l.getCompoundTagAt(i));
        }
    }
}
