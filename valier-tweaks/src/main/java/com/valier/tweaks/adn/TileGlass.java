package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** The Scrying Glass: where a player looks into the network, takes things out and crafts from it. */
public class TileGlass extends TileAdn {

    /** The crafting grid, shared by everyone at this Glass. */
    public final ItemStack[] matrix = new ItemStack[9];
    /** The menus open on it (server). */
    final List<GlassMenu> open = new ArrayList<>();

    @Override
    public int kind() {
        return BlockAdn.GLASS;
    }

    void matrixChanged() {
        saveSoon();
        for (GlassMenu m : open.toArray(new GlassMenu[0])) m.findRecipe();
    }

    NBTTagList grid() {
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < 9; i++) if (matrix[i] != null) {
            NBTTagCompound s = matrix[i].writeToNBT(new NBTTagCompound());
            s.setByte("Slot", (byte) i);
            l.appendTag(s);
        }
        return l;
    }

    void grid(NBTTagList l) {
        java.util.Arrays.fill(matrix, null);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound s = l.getCompoundTagAt(i);
            int at = s.getByte("Slot");
            if (at >= 0 && at < 9) matrix[at] = ItemStack.loadItemStackFromNBT(s);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setTag("Matrix", grid());
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        grid(t.getTagList("Matrix", 10));
    }
}
