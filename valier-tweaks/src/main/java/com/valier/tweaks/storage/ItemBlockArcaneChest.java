package com.valier.tweaks.storage;

import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

/** An Arcane Compressed Chest as an item: the number of what it holds ({@link ChestVault}) and, for its text, a little of it. */
public class ItemBlockArcaneChest extends ItemBlock {

    public ItemBlockArcaneChest(Block block) {
        super(block);
    }

    static UUID id(String s) {
        try {
            return s == null || s.isEmpty() ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static UUID id(ItemStack s) {
        return s == null || !s.hasTagCompound() ? null : id(s.getTagCompound()
            .getString("Chest"));
    }

    /** Writes on its item what it holds (t null: only its number). */
    static ItemStack sum(ItemStack s, UUID id, TileArcaneChest t) {
        NBTTagCompound n = new NBTTagCompound();
        n.setString("Chest", id.toString());
        if (t != null) {
            n.setInteger("Kinds", t.kinds());
            n.setLong("Items", t.items());
            NBTTagList l = new NBTTagList();
            java.util.Arrays.stream(t.cells)
                .filter(c -> c != null)
                .sorted((a, b) -> Integer.compare(b.count, a.count))
                .limit(5)
                .forEach(c -> {
                    NBTTagCompound e = new NBTTagCompound();
                    new ItemStack(c.one.getItem(), 1, c.one.getItemDamage()).writeToNBT(e);
                    e.setInteger("N", c.count);
                    l.appendTag(e);
                });
            n.setTag("Most", l);
        }
        s.setTagCompound(n);
        return s;
    }

    @Override
    public int getItemStackLimit(ItemStack s) {
        return id(s) != null ? 1 : 64;
    }

    @Override
    public boolean placeBlockAt(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy, float hz, int meta) {
        if (!super.placeBlockAt(s, p, w, x, y, z, side, hx, hy, hz, meta)) return false;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileArcaneChest && !w.isRemote) ((TileArcaneChest) te).placedFrom(s);
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List tip, boolean more) {
        tip.add(EnumChatFormatting.GRAY + String.format("%,d kinds of item, up to %,d of each.", TileArcaneChest.KINDS, TileArcaneChest.EACH));
        NBTTagCompound t = id(s) == null ? null : s.getTagCompound();
        if (t == null) {
            tip.add(EnumChatFormatting.DARK_GRAY + "Keeps what it holds when it is broken or picked up.");
            return;
        }
        tip.add(EnumChatFormatting.AQUA + String.format("Holds %,d items of %,d kinds", t.getLong("Items"), t.getInteger("Kinds")));
        NBTTagList l = t.getTagList("Most", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            ItemStack o = ItemStack.loadItemStackFromNBT(l.getCompoundTagAt(i));
            if (o != null && o.getItem() != null) tip.add(EnumChatFormatting.GRAY + String.format("  %,d × ", l.getCompoundTagAt(i)
                .getInteger("N")) + o.getDisplayName());
        }
        if (t.getInteger("Kinds") > l.tagCount()) tip.add(EnumChatFormatting.DARK_GRAY + "  and more");
    }
}
