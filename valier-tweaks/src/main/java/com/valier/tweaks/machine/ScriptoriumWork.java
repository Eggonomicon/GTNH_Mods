package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.ItemList;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.common.blocks.ItemJarNode;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.config.ConfigItems;

/**
 * 2.25.0, the Sable Scriptorium: GregTech's Research Completer with the nodes in jars, not in the world. It takes a tenth
 * less vis for a note, and magic saves more: what a boosted note didn't need is kept for the next ones. A note comes back
 * unfinished when the machine is broken.
 */
final class ScriptoriumWork extends GrandWork {

    /** Slots for notes; those after them are for jars. */
    static final int NOTES = 4;
    static final int EUT = 120, TICKS = 1200;
    static final double VIS = .9;
    private static final String NOTE = "Note", DUE = "Vis", SAVED = "VisSaved";

    static ItemStack donor() {
        return stock(-1);
    }

    static ItemStack stock(int i) {
        return MachineProfile.gregTech() && Loader.isModLoaded("Thaumcraft") ? Ink.stock(i) : null;
    }

    static boolean available() {
        for (int i = -1; i <= 5; i++) if (stock(i) == null) return false;
        return true;
    }

    static boolean slot(int i, ItemStack s) {
        return s != null && MachineProfile.gregTech() && Loader.isModLoaded("Thaumcraft") && (i < NOTES ? Ink.cost(s) >= 0 : Ink.vis(s) > 0);
    }

    /** The first free place for a note or a jar. */
    static int wants(TileGrandMachine m, ItemStack s) {
        int from = slot(0, s) ? 0 : slot(NOTES, s) ? NOTES : TileRecipeMachine.IN;
        for (int i = from; i < (from == 0 ? NOTES : TileRecipeMachine.IN); i++) if (m.slots[i] == null) return 1 << i;
        return 0;
    }

    /** The machine is broken: its note, as it went in. */
    static ItemStack broken(TileGrandMachine m) {
        return m.job == null || m.job.extra == null || !m.job.extra.hasKey(NOTE, 10) ? null
            : ItemStack.loadItemStackFromNBT(m.job.extra.getCompoundTag(NOTE));
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return slot(0, s) || slot(NOTES, s);
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        int vis = 0, wait = 0;
        for (int i = NOTES; i < TileRecipeMachine.IN; i++) vis += Ink.vis(m.slots[i]);
        NBTTagCompound own = ((TileGrandMachine) m).own;
        double saved = own.getDouble(SAVED);
        for (int i = 0; i < NOTES; i++) {
            int cost = Ink.cost(m.slots[i]);
            if (cost < 0) continue;
            double due = cost * VIS;
            int take = (int) Math.ceil(Math.max(0, due - saved) - 1e-6);
            if (m.volts() < EUT || take > vis) { // a cheaper note may still go
                wait = m.volts() < EUT ? TileSoloMachine.BETTER_CORE : TileSoloMachine.LACKS;
                continue;
            }
            List<ItemStack> out = new ArrayList<>();
            ItemStack note = m.slots[i].copy(), done = note.copy();
            note.stackSize = done.stackSize = 1;
            done.getTagCompound().setBoolean("complete", true);
            done.setItemDamage(64);
            out.add(done);
            for (int k = NOTES, left = take; k < TileRecipeMachine.IN && left >= Ink.vis(m.slots[k]); k++) if (m.slots[k] != null) {
                left -= Ink.vis(m.slots[k]);
                out.add(Ink.empty());
            }
            if (!m.fits(out.toArray(new ItemStack[0]), new FluidStack[0], 1)) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            TileRecipeMachine.Job j = job(m, out, 1, EUT, TICKS);
            j.extra = new NBTTagCompound();
            j.extra.setTag(NOTE, note.writeToNBT(new NBTTagCompound()));
            j.extra.setDouble(DUE, due);
            own.setDouble(SAVED, Math.max(0, saved + take - due));
            for (int k = NOTES; k < TileRecipeMachine.IN && take > 0; k++) if (m.slots[k] != null) {
                int n = Math.min(take, Ink.vis(m.slots[k]));
                m.slots[k] = Ink.drain(m.slots[k], n);
                take -= n;
            }
            if (--m.slots[i].stackSize <= 0) m.slots[i] = null;
            m.why = 0;
            m.saveSoon();
            return j;
        }
        m.why = wait;
        return null;
    }

    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        if (j.extra == null || j.done <= 0 || j.bonus <= j.done) return;
        NBTTagCompound own = ((TileGrandMachine) m).own;
        own.setDouble(SAVED, own.getDouble(SAVED) + j.extra.getDouble(DUE) * (1 - j.done / j.bonus));
    }

    @Override
    String note(TileSoloMachine m) {
        double saved = ((TileGrandMachine) m).own.getDouble(SAVED);
        return m.job != null && m.job.extra != null ? String.format("%.0f vis for this note, %.0f saved", m.job.extra.getDouble(DUE), saved)
            : m.why == TileSoloMachine.LACKS ? "The node jars hold too little vis" : String.format("Notes left, node jars right, %.0f vis saved", saved);
    }

    /** What only loads with Thaumcraft there. */
    private static final class Ink {

        static ItemStack stock(int i) {
            switch (i) {
                case -1:
                    return ItemList.ResearchCompleter.hasBeenSet() ? ItemList.ResearchCompleter.get(1L) : null;
                case 0:
                    return ItemList.Casing_Magical.get(1L);
                case 1:
                    return new ItemStack(ConfigBlocks.blockCosmeticOpaque, 1, 2);
                case 2:
                    return ItemList.Hatch_Input_Bus_MV.get(1L);
                case 3:
                    return ItemList.Hatch_Output_Bus_MV.get(1L);
                case 4:
                    return ItemList.Hatch_Energy_MV.get(1L);
                default:
                    return ItemList.Hatch_Maintenance.get(1L);
            }
        }

        /** The vis GregTech takes to finish it; -1: no unfinished note. */
        static int cost(ItemStack s) {
            if (s == null || s.getItem() != ConfigItems.itemResearchNotes || !s.hasTagCompound() || s.getTagCompound().getBoolean("complete") || s.getItemDamage() >= 64) return -1;
            ResearchItem r = ResearchCategories.getResearch(s.getTagCompound().getString("key"));
            return r == null || r.tags == null ? -1 : r.tags.visSize();
        }

        static int vis(ItemStack s) {
            AspectList a = s != null && s.stackSize == 1 && s.getItem() instanceof ItemJarNode ? ((ItemJarNode) s.getItem()).getAspects(s) : null;
            return a == null ? 0 : Math.max(0, a.visSize());
        }

        static ItemStack empty() {
            return new ItemStack(ConfigBlocks.blockJar);
        }

        /** The jar with so much less in it; null: its node is used up. */
        static ItemStack drain(ItemStack s, int n) {
            AspectList a = ((ItemJarNode) s.getItem()).getAspects(s);
            for (Aspect k : a.getAspects()) {
                int d = Math.min(n, a.getAmount(k));
                if (d > 0) a.remove(k, d);
                n -= d;
            }
            if (a.visSize() <= 0) return null;
            s.getTagCompound().removeTag("Aspects");
            ((ItemJarNode) s.getItem()).setAspects(s, a);
            return s;
        }
    }
}
