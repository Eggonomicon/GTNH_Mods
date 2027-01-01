package com.valier.tweaks.storage;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import com.valier.tweaks.LootSpawners;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;

/**
 * 2.14.0: what players do to fluid and essentia barrels (server side): fill and empty them with buckets, cells, tank
 * items and phials; upgrade them with the item barrels' Barrel Upgrades; open the menu; pick them up with a wrench
 * ({@link BarrelClicks.Events}).
 */
public final class TankBarrelClicks {

    /** The tag in a fluid or essentia barrel's item holding what it held and its channel. */
    public static final String ITEM_TAG = "ValierTank";

    private TankBarrelClicks() {}

    static void rightClick(EntityPlayer p, TileTankBarrel t) {
        ItemStack held = p.getHeldItem();
        if (held != null && held.getItem() instanceof ItemBarrelUpgrade) {
            upgrade(p, t, held);
            return;
        }
        if (held == null) {
            if (!p.isSneaking()) return;
            if (BarrelClicks.may(p, t.getWorldObj(), t.xCoord, t.yCoord, t.zCoord))
                p.openGui(ValierTweaks.instance, ValierGui.TANK_BARREL, t.getWorldObj(), t.xCoord, t.yCoord, t.zCoord);
            else BarrelClicks.tell(p, EnumChatFormatting.RED, "You can't change this barrel: it's protected.");
            return;
        }
        if (t instanceof TileFluidBarrel) useFluidItem(p, (TileFluidBarrel) t, held);
        else t.use(p, held);
        p.inventoryContainer.detectAndSendChanges();
    }

    /**
     * A fluid item in the hand: full, it empties into the barrel; empty (or with room, and holding the barrel's
     * fluid), it fills from it. Forge's registered containers (buckets, GregTech cells) and tank items
     * ({@link IFluidContainerItem}: large cells, portable tanks). One item of the held stack at a time.
     */
    static void useFluidItem(EntityPlayer p, TileFluidBarrel t, ItemStack held) {
        ItemStack one = held.copy();
        one.stackSize = 1;
        if (one.getItem() instanceof IFluidContainerItem) {
            IFluidContainerItem c = (IFluidContainerItem) one.getItem();
            FluidStack in = c.getFluid(one);
            if (in != null && in.amount > 0 && t.takes(in)) { // empty it into the barrel
                long n = t.insert(in, in.amount, true);
                if (n <= 0) return;
                FluidStack out = c.drain(one, (int) Math.min(n, in.amount), true);
                if (out != null && out.amount > 0) t.insert(out, out.amount, false);
                swapOne(p, held, one);
                return;
            }
            FluidStack offer = t.extract(Integer.MAX_VALUE, true); // fill it from the barrel
            if (offer == null) return;
            int took = c.fill(one, offer, true);
            if (took > 0) {
                t.extract(took, false);
                swapOne(p, held, one);
            }
            return;
        }
        FluidStack in = FluidContainerRegistry.getFluidForFilledItem(one);
        if (in != null) {
            if (!t.takes(in) || t.insert(in, in.amount, true) < in.amount) return;
            ItemStack empty = FluidContainerRegistry.drainFluidContainer(one);
            t.insert(in, in.amount, false);
            if (!p.capabilities.isCreativeMode) swapOne(p, held, empty);
            return;
        }
        if (FluidContainerRegistry.isEmptyContainer(one) && t.fluid() != null && t.amount() > 0) {
            ItemStack full = FluidContainerRegistry.fillFluidContainer(t.extract(Integer.MAX_VALUE, true), one);
            FluidStack got = full == null ? null : FluidContainerRegistry.getFluidForFilledItem(full);
            if (got == null || got.amount > t.amount()) return;
            t.extract(got.amount, false);
            swapOne(p, held, full);
        }
    }

    /** One of the held stack becomes another item (null: used up); it goes in the hand if it was the only one. */
    static void swapOne(EntityPlayer p, ItemStack held, ItemStack result) {
        int slot = p.inventory.currentItem;
        if (held.stackSize <= 1 && held == p.inventory.getItemStack()) { // on the mouse (2.32.4)
            p.inventory.setItemStack(result);
            return;
        }
        if (held.stackSize <= 1) {
            p.inventory.setInventorySlotContents(slot, result);
            return;
        }
        held.stackSize--;
        if (result != null && !p.inventory.addItemStackToInventory(result))
            LootSpawners.dropAt(p.worldObj, (int) Math.floor(p.posX), (int) Math.floor(p.posY), (int) Math.floor(p.posZ), result);
    }

    static void upgrade(EntityPlayer p, TileTankBarrel t, ItemStack held) {
        int to = held.getItemDamage();
        if (to != BarrelTier.next(t.tier)) {
            BarrelClicks.tell(p, EnumChatFormatting.RED, "This is " + BarrelClicks.an(BarrelTier.NAMES[t.tier]) + " barrel: it takes "
                + (BarrelTier.next(t.tier) > 0 ? BarrelClicks.an(BarrelTier.NAMES[BarrelTier.next(t.tier)]) + " upgrade." : "no more upgrades."));
            return;
        }
        if (!BarrelClicks.may(p, t.getWorldObj(), t.xCoord, t.yCoord, t.zCoord)) {
            BarrelClicks.tell(p, EnumChatFormatting.RED, "You can't change this barrel: it's protected.");
            return;
        }
        t.getWorldObj()
            .setBlockMetadataWithNotify(t.xCoord, t.yCoord, t.zCoord, to, 3);
        t.tier = to;
        TankChannels d = t.channel()
            .isEmpty() ? null : TankChannels.get();
        if (d != null) d.retier(t);
        else t.store()
            .changed();
        if (!p.capabilities.isCreativeMode) {
            held.stackSize--;
            if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        }
        ValierTweaks.LOG.info("{} upgraded the {} barrel at {} {} {} to {}", p.getCommandSenderName(), BlockTankBarrel.KINDS[t.kind()],
            t.xCoord, t.yCoord, t.zCoord, BarrelTier.NAMES[to]);
        BarrelClicks.tell(p, EnumChatFormatting.GREEN, "It is " + BarrelClicks.an(BarrelTier.NAMES[to]) + " barrel now: it holds "
            + amountText(t.kind(), t.capacity()) + ".");
    }

    /** "64,000 mB" or "512 essentia". */
    public static String amountText(int kind, long n) {
        return String.format("%,d", n) + (kind == BlockTankBarrel.FLUID ? " mB" : " essentia");
    }

    /** Sneak + right-click with a wrench: the barrel comes off as an item holding what it held, in its skin. */
    static void pickUp(EntityPlayer p, TileTankBarrel t, ItemStack wrench) {
        if (!BarrelClicks.may(p, t.getWorldObj(), t.xCoord, t.yCoord, t.zCoord)) {
            BarrelClicks.tell(p, EnumChatFormatting.RED, "You can't change this barrel: it's protected.");
            return;
        }
        World w = t.getWorldObj();
        int x = t.xCoord, y = t.yCoord, z = t.zCoord;
        Block b = w.getBlock(x, y, z);
        ItemStack item = toItem(t);
        t.pickedUp = true;
        w.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(b) + (t.tier << 12));
        w.setBlockToAir(x, y, z);
        LootSpawners.give(p, item);
        LootSpawners.wrenchUsed(wrench, p, x, y, z);
    }

    /**
     * The barrel as an item: it leaves its channel first (keeping what the others can't hold) and the item remembers the
     * channel, so placed again it joins it again, and its skin. The tile is emptied.
     */
    static ItemStack toItem(TileTankBarrel t) {
        Block b = t.getWorldObj() == null ? null : t.getWorldObj()
            .getBlock(t.xCoord, t.yCoord, t.zCoord);
        if (!(b instanceof BlockTankBarrel)) b = t.kind() == BlockTankBarrel.FLUID ? com.valier.tweaks.ModBlocks.fluidBarrel
            : com.valier.tweaks.ModBlocks.essentiaBarrel;
        ItemStack s = new ItemStack(b, 1, t.tier);
        String scope = t.scope, channel = t.channel();
        if (!channel.isEmpty()) {
            TankChannels d = TankChannels.get();
            if (d != null) d.leave(t);
        }
        NBTTagCompound tag = t.own.write(new NBTTagCompound());
        if (!channel.isEmpty()) {
            tag.setString("Scope", scope);
            tag.setString("Channel", channel);
        }
        if (!tag.hasNoTags()) {
            NBTTagCompound root = new NBTTagCompound();
            root.setTag(ITEM_TAG, tag);
            s.setTagCompound(root);
        }
        BarrelSkin.set(s, t.skin);
        t.own.clear();
        return s;
    }
}
