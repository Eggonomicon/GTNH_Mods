package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** 2.19.0: the steam machines' menu. */
public class SteamMenu extends RecipeMenu {

    private static final int[][] AT = places();

    private final TileSteamMachine m;
    public final SteamKind kind;

    SteamMenu(EntityPlayer p, TileSteamMachine b, World w, int x, int y, int z) {
        super(p, b, w, x, y, z, AT);
        m = b;
        kind = SteamKind.of(w.getBlockMetadata(x, y, z));
    }

    public static int at(int slot, int xy) {
        return AT[slot][xy];
    }

    @Override
    boolean takes(int mode, ItemStack st) {
        return MachineProfile.gregTech() ? SteamRecipes.takes(kind, mode, st)
            : MachineProfile.supported(kind) && MachineProfile.result(st) != null;
    }

    @Override
    void power(NBTTagCompound t) {
        t.setInteger("Steam", m.steam);
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileSteamMachine ? new SteamMenu(p, (TileSteamMachine) te, w, x, y, z) : null;
    }

    public static SteamMenu client(EntityPlayer p, World w, int x, int y, int z) {
        return new SteamMenu(p, null, w, x, y, z);
    }
}
