package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** 2.18.0: the Ember Well's and Aetheric Condenser's menu. */
public class SourceMenu extends MachineMenu {

    static final int[][] AT = { { 98, 22 }, { 116, 22 }, { 134, 22 }, { 152, 22 } };
    final TileMagicSource m;

    SourceMenu(EntityPlayer p, TileMagicSource m, World w, int x, int y, int z) {
        super(p, m, w, x, y, z, AT, 8, 116);
        this.m = m;
    }

    @Override
    boolean mayGo(int slot, ItemStack st) {
        return false;
    }

    @Override
    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Kind", m.kind());
        t.setInteger("Steam", m.steam);
        t.setInteger("Aspect", m.aspect);
        t.setInteger("Progress", (int) (100 * m.progress / TileMagicSource.PERIOD[m.kind()]));
        t.setBoolean("Fast", m.fast);
        t.setBoolean("Blocked", m.blocked);
        t.setLong("Total", m.total);
        for (int i = 0; i < TileMagicSource.TAGS; i++) t.setString("Tag" + i, m.tags[i]);
        return t;
    }

    @Override
    boolean act(EntityPlayer p, int action, int a, int b, ItemStack stack, String text) {
        if (action == TAG) m.setTag(a, text);
        else if (action == ASPECT && m.kind() == TileMagicSource.CONDENSER) {
            m.aspect = Math.floorMod(m.aspect + (a < 0 ? -1 : 1), 6);
            m.progress = Math.min(m.progress, TileMagicSource.PERIOD[1] / 2.0); // a new shard starts over, half way at most
        } else return false;
        return true;
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileMagicSource ? new SourceMenu(p, (TileMagicSource) te, w, x, y, z) : null;
    }

    public static SourceMenu client(EntityPlayer p, World w, int x, int y, int z) {
        return new SourceMenu(p, null, w, x, y, z);
    }
}
