package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** 2.20.0: the single block machines' menu. */
public class SoloMenu extends RecipeMenu {

    private static final int[][] AT = places(237, 128);

    private final TileSoloMachine m;
    public final MachineKind kind;

    SoloMenu(EntityPlayer p, TileSoloMachine b, World w, int x, int y, int z) {
        super(p, b, w, x, y, z, AT);
        m = b;
        kind = w.getBlock(x, y, z) instanceof BlockGrandMachine ? BlockGrandMachine.kind(w, x, y, z) : BlockSoloMachine.kind(w, x, y, z);
    }

    public static int at(int slot, int xy) {
        return AT[slot][xy];
    }

    @Override
    boolean takes(int mode, ItemStack st) {
        return SoloRecipes.takes(kind, m != null ? m.filter : make(), mode, st);
    }

    /** On the player's side: what it was told to make. */
    private ItemStack[] make() {
        ItemStack[] a = new ItemStack[TileRecipeMachine.FILTERS];
        for (int i = 0; i < a.length; i++) if (s.hasKey("Filter" + i)) a[i] = ItemStack.loadItemStackFromNBT(s.getCompoundTag("Filter" + i));
        return a;
    }

    @Override
    boolean filters(ItemStack st) {
        SoloWork w = kind.makes() ? SoloWork.of(kind) : null;
        return kind.makes() ? w != null && w.makes(st) : super.filters(st);
    }

    @Override
    void power(NBTTagCompound t) {
        t.setLong("Volts", m.volts());
        t.setInteger("Amps", m.amps());
        t.setBoolean("ArcaneProcess", kind == GrandKind.RAIN);
        if (kind == GrandKind.RAIN) t.setBoolean("PowerFlow", true);
        if (PowerRules.managed(kind)) {
            t.setBoolean("PowerFlow", true);
            t.setLong("SentEU", m.ledger == null ? 0 : m.ledger.sent);
            t.setLong("OutV", PowerRules.voltage(kind, m.mode, m.volts(), false));
            t.setLong("InV", PowerRules.voltage(kind, m.mode, m.volts(), true));
        }
        t.setDouble("EU", m.eu);
        t.setDouble("Cap", m.euCap());
        t.setInteger("Tier", m.tier());
        t.setBoolean("OnMagic", m.onMagic);
        SoloWork w = SoloWork.of(kind);
        String note = w == null || m.length <= 0 ? null : w.note(m);
        if (note != null) t.setString("Note", note);
        if (m.essentia.isEmpty()) return;
        NBTTagCompound e = new NBTTagCompound();
        for (java.util.Map.Entry<String, Integer> a : m.essentia.entrySet()) e.setInteger(a.getKey(), a.getValue());
        t.setTag("Essentia", e);
    }

    @Override
    boolean mayGo(int slot, ItemStack st) {
        return slot == TileSoloMachine.CORE ? ItemVoltageCore.is(st) : super.mayGo(slot, st);
    }

    @Override
    boolean fits(int slot, ItemStack st) {
        return slot == TileSoloMachine.CORE ? ItemVoltageCore.is(st) : super.fits(slot, st);
    }

    public static Object server(EntityPlayer p, World w, int x, int y, int z) {
        TileEntity te = w.getTileEntity(x, y, z);
        return te instanceof TileSoloMachine ? new SoloMenu(p, (TileSoloMachine) te, w, x, y, z) : null;
    }

    public static SoloMenu client(EntityPlayer p, World w, int x, int y, int z) {
        return new SoloMenu(p, null, w, x, y, z);
    }
}
