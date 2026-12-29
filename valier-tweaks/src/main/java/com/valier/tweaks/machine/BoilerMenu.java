package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.World;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.PipeActionMessage;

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
        t.setInteger("Length", b.length);
        t.setInteger("Status", b.status);
        t.setInteger("Heat", (int) b.heat);
        t.setInteger("Water", b.water);
        t.setInteger("Steam", b.steam);
        t.setInteger("SteamCap", b.steamCap());
        t.setInteger("Liquid", b.liquid);
        t.setString("LiquidName", b.liquidName);
        t.setInteger("Charge", (int) b.charge);
        t.setInteger("Saving", (int) Math.round(b.saving * 100));
        t.setInteger("Overclock", b.overclock);
        t.setInteger("Level", b.level);
        t.setInteger("Redstone", b.redstone);
        t.setDouble("Made", Math.round(b.made * 10) / 10.0);
        double[] r = b.rates(b.level, b.level > 0 && b.charge >= 1);
        t.setInteger("Rate", (int) r[1]);
        t.setInteger("Fuel", (int) Math.round(r[0] * 100));
        for (int i = 0; i < TileArcaneBoiler.TAGS; i++) t.setString("Tag" + i, b.tags[i]);
        for (int i = 0; i < TileArcaneBoiler.FILTERS; i++)
            if (b.filter[i] != null) t.setTag("Filter" + i, b.filter[i].writeToNBT(new NBTTagCompound()));
        if (b.length <= 0) for (int l = BoilerShape.MIN; l <= BoilerShape.MAX; l++) {
            int[][] m = new int[BoilerShape.MAX * 15][];
            int n = BoilerShape.missing(world, x, y, z, b.facing, l, m);
            int[] by = new int[BlockMachinePart.NAMES.length];
            for (int i = 0; i < n && i < m.length; i++) by[m[i][3]]++;
            t.setIntArray("Missing" + l, by);
        }
        return t;
    }

    @Override
    boolean act(EntityPlayer p, int action, int a, int button, ItemStack stack, String text) {
        switch (action) {
            case OVERCLOCK:
                b.overclock = Math.max(0, Math.min(TileArcaneBoiler.LEVELS - 1, a));
                ValierTweaks.LOG.info("{} set the Arcane Boiler at {} {} {} to overclock {}", p.getCommandSenderName(), x, y, z, b.overclock);
                return true;
            case REDSTONE:
                b.redstone = (b.redstone + 1) % 3;
                return true;
            case FILTER:
            case PipeActionMessage.SET_SLOT: {
                if (a < 0 || a >= TileArcaneBoiler.FILTERS) return false;
                ItemStack st = action == FILTER ? button == 1 ? null : p.inventory.getItemStack() : stack;
                if (st != null) {
                    if (TileEntityFurnace.getItemBurnTime(st) <= 0) return false;
                    st = st.copy();
                    st.stackSize = 1;
                }
                b.filter[a] = st;
                return true;
            }
            case TAG:
                b.setTag(a, text);
                return true;
            case BUILD:
                if (b.length > 0 || a < BoilerShape.MIN || a > BoilerShape.MAX) return false;
                b.build(p, a);
                return true;
            default:
                return false;
        }
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileArcaneBoiler ? new BoilerMenu(p, (TileArcaneBoiler) te, w, x, y, z) : null;
    }

    public static BoilerMenu client(EntityPlayer p, World w, int x, int y, int z) {
        return new BoilerMenu(p, null, w, x, y, z);
    }
}
