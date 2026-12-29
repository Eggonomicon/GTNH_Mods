package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

/** 2.19.0: the steam machines' menu. */
public class SteamMenu extends MachineMenu {

    static final int[][] AT = new int[TileSteamMachine.SLOTS][];

    static {
        for (int i = 0; i < 9; i++) {
            AT[i] = new int[] { 80 + i % 3 * 18, 22 + i / 3 * 18 };
            AT[TileSteamMachine.IN + i] = new int[] { 162 + i % 3 * 18, 22 + i / 3 * 18 };
        }
        AT[18] = new int[] { 219, 86 };
        AT[19] = new int[] { 237, 86 };
    }

    final TileSteamMachine b;
    public final SteamKind kind;

    SteamMenu(EntityPlayer p, TileSteamMachine b, World w, int x, int y, int z) {
        super(p, b, w, x, y, z, AT, 49, 154);
        this.b = b;
        kind = SteamKind.of(w.getBlockMetadata(x, y, z));
    }

    public static int at(int slot, int xy) {
        return AT[slot][xy];
    }

    @Override
    boolean mayGo(int slot, ItemStack st) {
        if (slot >= TileSteamMachine.IN + TileSteamMachine.OUT) return MagicFuels.of(st) != null;
        return slot < TileSteamMachine.IN && SteamRecipes.ON && SteamRecipes.takes(kind, s.getInteger("Mode"), st);
    }

    @Override
    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        common(t, b);
        t.setInteger("Steam", b.steam);
        t.setInteger("Circuit", b.circuit);
        t.setInteger("Mode", b.mode);
        t.setInteger("Used", (int) Math.round(b.used));
        t.setInteger("Max", b.parallel());
        for (int i = 0; i < 2; i++) {
            fluid(t, "In" + i, b.fluidIn[i]);
            fluid(t, "Out" + i, b.fluidOut[i]);
        }
        TileSteamMachine.Job j = b.job;
        if (j == null) return t;
        t.setInteger("At", j.parallel);
        t.setInteger("Done", (int) Math.min(1000, 1000 * j.done / j.total));
        t.setInteger("Ticks", (int) Math.ceil(j.total / TileSteamMachine.MULT[b.level]));
        // The first output, then the rest with how likely each is now
        double bonus = TileSteamMachine.BONUS[b.level > 0 && b.charge >= 1 ? b.level : 0];
        net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
        int nth = 0;
        for (int i = 0; i < j.out.length; i++) if (j.out[i] != null) {
            NBTTagCompound o = new NBTTagCompound();
            o.setString("Name", j.out[i].stackSize + " " + j.out[i].getDisplayName());
            o.setInteger("Chance", j.chance[i]);
            o.setInteger("Now", (int) Math.min(10_000, j.chance[i] * (nth++ == 0 ? 1 : bonus)));
            l.appendTag(o);
        }
        t.setTag("Making", l);
        return t;
    }

    private static void fluid(NBTTagCompound t, String key, FluidStack f) {
        if (f != null) t.setTag(key, f.writeToNBT(new NBTTagCompound()));
    }

    @Override
    boolean act(EntityPlayer p, int action, int a, int button, ItemStack stack, String text) {
        if (action == CIRCUIT) b.setCircuit(b.circuit + (a > 0 ? 1 : a < 0 ? -1 : -b.circuit));
        else if (action == MODE) b.setMode(b.mode + 1);
        else {
            b.changed = true;
            return common(b, p, action, a, button, stack, text, st -> SteamRecipes.ON && SteamRecipes.takes(kind, b.mode, st));
        }
        return true;
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileSteamMachine ? new SteamMenu(p, (TileSteamMachine) te, w, x, y, z) : null;
    }

    public static SteamMenu client(EntityPlayer p, World w, int x, int y, int z) {
        return new SteamMenu(p, null, w, x, y, z);
    }
}
