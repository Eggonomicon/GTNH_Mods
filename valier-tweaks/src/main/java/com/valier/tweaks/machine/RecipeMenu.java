package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

/** 2.20.0: the menu of a machine that runs recipes; taken out of 2.19.0's {@link SteamMenu}. */
public abstract class RecipeMenu extends MachineMenu {

    /** Where its slots are, with so many after the magical fuel's two. */
    static int[][] places(int... more) {
        int[][] at = new int[TileRecipeMachine.IN + TileRecipeMachine.OUT + TileRecipeMachine.MAGIC + more.length / 2][];
        for (int i = 0; i < 9; i++) {
            at[i] = new int[] { 80 + i % 3 * 18, 22 + i / 3 * 18 };
            at[TileRecipeMachine.IN + i] = new int[] { 162 + i % 3 * 18, 22 + i / 3 * 18 };
        }
        at[18] = new int[] { 219, 87 };
        at[19] = new int[] { 237, 87 };
        for (int i = 0; i < more.length / 2; i++) at[20 + i] = new int[] { more[2 * i], more[2 * i + 1] };
        return at;
    }

    final TileRecipeMachine b;

    RecipeMenu(EntityPlayer p, TileRecipeMachine b, World w, int x, int y, int z, int[][] at) {
        super(p, b, w, x, y, z, at, 49, 154);
        this.b = b;
    }

    /** Whether its recipes, in a mode, use an item. */
    abstract boolean takes(int mode, ItemStack st);

    /** Whether its filter may hold an item. */
    boolean filters(ItemStack st) {
        return takes(b.mode, st);
    }

    /** What powers it. */
    abstract void power(NBTTagCompound t);

    @Override
    boolean mayGo(int slot, ItemStack st) {
        if (slot >= TileRecipeMachine.IN + TileRecipeMachine.OUT) return MagicFuels.of(st) != null;
        return slot < TileRecipeMachine.IN && (MachineProfile.gregTech() || this instanceof SteamMenu) && takes(s.getInteger("Mode"), st);
    }

    static void usage(NBTTagCompound t, double amount) {
        long used = Math.max(0L, Math.round(amount));
        t.setInteger("Used", (int) Math.min(Integer.MAX_VALUE, used));
        t.setLong("UsedEU", used);
    }

    public static long usage(NBTTagCompound t) {
        return t.hasKey("UsedEU", 4) ? t.getLong("UsedEU") : t.getInteger("Used");
    }

    @Override
    NBTTagCompound state() {
        NBTTagCompound t = new NBTTagCompound();
        common(t, b);
        power(t);
        t.setInteger("Circuit", b.circuit);
        t.setInteger("Mode", b.mode);
        usage(t, b.used);
        t.setInteger("Max", b.parallel());
        t.setInteger("ChargeCap", b.chargeCap());
        t.setInteger("FluidCap", b.fluidCap());
        for (int i = 0; i < b.fluidIn.length; i++) fluid(t, "In" + i, b.fluidIn[i]);
        for (int i = 0; i < b.fluidOut.length; i++) fluid(t, "Out" + i, b.fluidOut[i]);
        TileRecipeMachine.Job j = b.job;
        if (j == null) return t;
        t.setInteger("At", j.shown(b.parallel()));
        t.setInteger("Done", (int) Math.min(1000, 1000 * j.done / j.total));
        t.setInteger("Ticks", (int) Math.ceil(j.total / TileRecipeMachine.MULT[b.level]));
        // The first output, then the rest with how likely each is now
        double bonus = TileRecipeMachine.BONUS[b.level > 0 && b.charge >= 1 ? b.level : 0];
        net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
        int nth = 0;
        for (int i = 0; i < j.out.length; i++) if (j.out[i] != null) {
            NBTTagCompound o = new NBTTagCompound();
            o.setString("Name", j.out[i].stackSize + " " + j.out[i].getDisplayName());
            o.setInteger("Chance", j.chance[i]);
            o.setInteger("Now", (int) Math.min(10_000, j.chance[i] * (nth++ == 0 ? 1 : bonus)));
            l.appendTag(o);
        }
        for (int i = 0; i < j.fluid.length && l.tagCount() < 16; i++) if (j.fluid[i] != null) {
            NBTTagCompound o = new NBTTagCompound();
            o.setString("Name", String.format("%,d mB %s", j.fluid[i].amount, j.fluid[i].getLocalizedName()));
            o.setInteger("Chance", j.fluidChance[i]);
            o.setInteger("Now", (int) Math.min(10_000, j.fluidChance[i] * (nth++ == 0 ? 1 : bonus)));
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
        if (action == CIRCUIT && a == 2) { // 2.32.1: that very one, out of all of them
            if (button < 0 || button > 24) return false;
            b.setCircuit(button);
        } else if (action == CIRCUIT && a > 0 && MachineProfile.gregTech() && SteamRecipes.circuit(p.inventory.getItemStack()) >= 0) b.setCircuit(SteamRecipes.circuit(p.inventory.getItemStack())); // 2.30.0: one in the hand
        else if (action == CIRCUIT) b.setCircuit(b.circuit + (a > 0 ? 1 : a < 0 ? -1 : -b.circuit));
        else if (action == MODE) b.setMode(b.mode + 1);
        else {
            b.changed = true;
            return common(b, p, action, a, button, stack, text, st -> (MachineProfile.gregTech() || this instanceof SteamMenu) && filters(st));
        }
        return true;
    }
}
