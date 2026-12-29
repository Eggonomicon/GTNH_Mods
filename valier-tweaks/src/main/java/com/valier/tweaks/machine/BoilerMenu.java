package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.World;


/** 2.18.0: the Arcane Boiler's menu. */
public class BoilerMenu extends MachineMenu {

    static final int[][] AT = { { 116, 22 }, { 134, 22 }, { 116, 40 }, { 134, 40 }, { 160, 22 }, { 160, 40 } };
    final TileArcaneBoiler b;

    BoilerMenu(EntityPlayer p, TileArcaneBoiler b, World w, int x, int y, int z) {
        super(p, b, w, x, y, z, AT, 26, 154);
        this.b = b;
    }

    @Override
    boolean mayGo(int slot, ItemStack st) {
        return slot < TileArcaneBoiler.FUEL_SLOTS ? TileEntityFurnace.getItemBurnTime(st) > 0 : MagicFuels.of(st) != null;
    }

    @Override
    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        common(t, b);
        t.setInteger("Heat", (int) b.heat);
        t.setInteger("Water", b.water);
        t.setInteger("Steam", b.steam);
        t.setInteger("SteamCap", b.steamCap());
        t.setInteger("Liquid", b.liquid);
        t.setString("LiquidName", b.liquidName);
        t.setDouble("Made", Math.round(b.made * 10) / 10.0);
        double[] r = b.rates(b.level, b.level > 0 && b.charge >= 1);
        t.setInteger("Rate", (int) r[1]);
        t.setInteger("Fuel", (int) Math.round(r[0] * 100));
        return t;
    }

    @Override
    boolean act(EntityPlayer p, int action, int a, int button, ItemStack stack, String text) {
        return common(b, p, action, a, button, stack, text, st -> TileEntityFurnace.getItemBurnTime(st) > 0);
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileArcaneBoiler ? new BoilerMenu(p, (TileArcaneBoiler) te, w, x, y, z) : null;
    }

    public static BoilerMenu client(EntityPlayer p, World w, int x, int y, int z) {
        return new BoilerMenu(p, null, w, x, y, z);
    }
}
