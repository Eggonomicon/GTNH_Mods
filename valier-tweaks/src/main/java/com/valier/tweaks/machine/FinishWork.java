package com.valier.tweaks.machine;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import cpw.mods.fml.common.Loader;

/** Low-voltage stock finishing. Optional APIs are linked independently, once and only after their mod loads. */
final class FinishWork extends SoloWork {
    private final MachineKind kind;

    FinishWork(MachineKind kind) {
        this.kind = kind;
    }

    private static final class API {
        final Object carver;
        final Method operation;
        final Class<?> drawerBlock, drawerItem;

        API(boolean chisel) throws ReflectiveOperationException {
            if (chisel) {
                carver = Class.forName("team.chisel.carving.Carving").getField("chisel").get(null);
                operation = carver.getClass().getMethod("getItemsForChiseling", ItemStack.class);
                drawerBlock = drawerItem = null;
            } else {
                carver = null;
                drawerBlock = Class.forName("com.jaquadro.minecraft.storagedrawers.block.BlockDrawersCustom");
                drawerItem = Class.forName("com.jaquadro.minecraft.storagedrawers.item.ItemCustomDrawers");
                operation = drawerItem.getMethod("makeItemStack", Block.class, int.class,
                    ItemStack.class, ItemStack.class, ItemStack.class);
            }
        }
    }

    private static API link(boolean chisel) {
        try {
            return new API(chisel);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return null;
        }
    }

    private static final class Chisel {
        static final API API = link(true);
    }

    private static final class Drawers {
        static final API API = link(false);
    }

    static boolean available(MachineKind k) {
        if (!MachineProfile.gregTech()) return false;
        if (k == SoloKind.AUTO_CHISEL) return Loader.isModLoaded("chisel") && Chisel.API != null;
        return k == SoloKind.DRAWER_FRAMER && Loader.isModLoaded("StorageDrawers") && Drawers.API != null;
    }

    private static Block plain(ItemStack s) {
        if (s == null || s.getItem() == null || s.stackSize < 1 || s.stackSize > Math.min(64, s.getMaxStackSize())
            || s.hasTagCompound() || s.getItemDamage() < 0 || s.getItemDamage() > 15 || s.getItem().hasContainerItem(s)) return null;
        Block block = Block.getBlockFromItem(s.getItem());
        return block == null || block == Blocks.air || Item.getItemFromBlock(block) != s.getItem() ? null : block;
    }

    private static boolean surface(ItemStack s) {
        Block block = plain(s);
        return block != null && !block.hasTileEntity(s.getItemDamage());
    }

    /** One shared rule for menu, pipes, router and final commit. Indices are zero-based. */
    static boolean slot(int index, ItemStack s) {
        if (index < 0 || index > 3 || !available(SoloKind.DRAWER_FRAMER)) return false;
        Block b = plain(s);
        if (b == null) return false;
        API a = Drawers.API;
        if (index == 0) return s.getItemDamage() == 0 && a.drawerBlock.isInstance(b) && a.drawerItem.isInstance(s.getItem());
        return !a.drawerBlock.isInstance(b) && b.isOpaqueCube() && !b.hasTileEntity(s.getItemDamage());
    }

    private static ItemStack one(ItemStack s) {
        if (s == null) return null;
        ItemStack copy = s.copy();
        copy.stackSize = 1;
        return copy;
    }

    /** Every look a block can be carved into. */
    static List<?> group(ItemStack input) throws ReflectiveOperationException {
        Object options = Chisel.API.operation.invoke(Chisel.API.carver, one(input));
        return options instanceof List<?> ? (List<?>) options : Collections.emptyList();
    }

    /** Never use the ghost as an output. Select one independently verified entry from the real group. */
    private static ItemStack variant(ItemStack input, ItemStack target) {
        if (!surface(input) || target != null && (!surface(target) || target.isItemEqual(input))) return null;
        try {
            List<?> group = group(input);
            if (group.size() > 4096) return null;
            boolean member = false;
            ItemStack selected = null;
            for (Object option : group) {
                if (!(option instanceof ItemStack)) continue;
                ItemStack candidate = (ItemStack) option;
                if (!surface(candidate)) continue;
                if (candidate.isItemEqual(input)) member = true;
                else if (selected == null && (target == null || target.isItemEqual(candidate))) selected = candidate;
                if (member && selected != null) return one(selected);
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            return null;
        }
        return null;
    }

    @Override
    boolean makes(ItemStack s) {
        return kind == SoloKind.AUTO_CHISEL && available(kind) && surface(s);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (!available(kind) || mode != 0) return false;
        if (kind == SoloKind.DRAWER_FRAMER) return slot(0, s) || slot(1, s);
        ItemStack target = null;
        if (make != null) for (ItemStack key : make) if (key != null) {
            if (target != null || key.stackSize != 1) return false;
            target = key;
        }
        return variant(s, target) != null;
    }

    @Override
    String note(TileSoloMachine m) {
        return kind == SoloKind.AUTO_CHISEL ? "One ghost target, no circuit" : "Drawer / side / trim / front";
    }

    private static void material(NBTTagCompound expected, String key, ItemStack s) {
        if (s != null) expected.setTag(key, one(s).writeToNBT(new NBTTagCompound()));
    }

    /** Feed the API copies. Verify that the result is the original blank plus exactly the paid skins. */
    private static ItemStack frame(ItemStack[] in) {
        for (int i = 0; i < 4; ++i) if ((i < 2 || in[i] != null) && !slot(i, in[i])) return null;
        for (int i = 4; i < TileRecipeMachine.IN; ++i) if (in[i] != null) return null;
        try {
            NBTTagCompound expected = new NBTTagCompound();
            material(expected, "MatS", in[1]);
            material(expected, "MatT", in[2]);
            material(expected, "MatF", in[3]);
            Object made = Drawers.API.operation.invoke(null, Block.getBlockFromItem(in[0].getItem()), 1,
                one(in[1]), one(in[2]), one(in[3]));
            if (!(made instanceof ItemStack)) return null;
            ItemStack output = (ItemStack) made;
            if (output.stackSize != 1 || !output.isItemEqual(in[0]) || !expected.equals(output.getTagCompound())) return null;
            return output.copy();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            return null;
        }
    }

    private static boolean unique(TileSoloMachine m) {
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            for (int j = i + 1; j < m.slots.length; j++) if (m.slots[j] == s) return false;
            for (ItemStack key : m.filter) if (key == s) return false;
        }
        return true;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        m.why = TileSoloMachine.PICK;
        if (m.kind() != kind || !available(kind) || m.job != null || m.mode != 0 || m.circuit != 0
            || m.tier() < 1 || m.tier() > ItemVoltageCore.MAX || !unique(m)) return null;
        boolean chisel = kind == SoloKind.AUTO_CHISEL;
        ItemStack target = null;
        if (chisel) for (ItemStack s : m.filter) if (s != null) {
            if (target != null || s.stackSize != 1 || !surface(s)) return null;
            target = s;
        }
        ItemStack result = null;
        int first = 0, end = 4;
        if (chisel) {
            for (; first < TileRecipeMachine.IN; ++first) {
                if (m.slots[first] == null) continue;
                result = variant(m.slots[first], target);
                if (result != null) break;
            }
            end = first + 1;
        } else result = frame(m.slots);
        if (result == null) return null;

        // One 16-tick group per wave, at most four waves. The final sparse wave pays only for real items.
        int lanes = Math.min(13, m.parallel());
        int n = Math.min(4 * lanes, result.getMaxStackSize());
        for (int i = first; i < end; ++i) if (m.slots[i] != null) n = Math.min(n, m.slots[i].stackSize);
        if (n <= 0) return null;
        result.stackSize = n;
        TileRecipeMachine.Job job = job(m, Collections.singletonList(result), n, chisel ? 16 : 30, 20);
        if (!m.fits(job.out, job.fluid, 1)) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        job.total = 16 * ((n + lanes - 1) / lanes);
        job.power = (chisel ? 256.0 : 480.0) * n / job.total;
        if (job.power > 2 * m.volts()) return null;
        for (int i = first; i < end; ++i) {
            ItemStack s = m.slots[i];
            if (s != null) {
                s.stackSize -= n;
                if (s.stackSize == 0) m.slots[i] = null;
            }
        }
        m.changed = true;
        m.why = 0;
        m.saveSoon();
        return job;
    }
}
