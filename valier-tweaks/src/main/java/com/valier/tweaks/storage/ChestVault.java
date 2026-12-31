package com.valier.tweaks.storage;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.DimensionManager;

/**
 * 2.28.0: what Arcane Compressed Chests hold while they are items. The item only carries a number, so a full chest in a bag
 * is as light as an empty one, and what it held can be taken out once: a copied item is an empty chest.
 */
public final class ChestVault extends WorldSavedData {

    private static final String NAME = "valiertweaks_chests";
    private final Map<UUID, NBTTagCompound> held = new HashMap<>();

    public ChestVault(String name) {
        super(name);
    }

    static ChestVault get() {
        World w = DimensionManager.getWorld(0);
        if (w == null) return null;
        ChestVault v = (ChestVault) w.mapStorage.loadData(ChestVault.class, NAME);
        if (v == null) w.mapStorage.setData(NAME, v = new ChestVault(NAME));
        return v;
    }

    void keep(UUID id, NBTTagCompound t) {
        held.put(id, t);
        markDirty();
    }

    NBTTagCompound take(UUID id) {
        NBTTagCompound t = held.remove(id);
        if (t != null) markDirty();
        return t;
    }

    int size() {
        return held.size();
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        held.clear();
        NBTTagList l = t.getTagList("Chests", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            UUID id = ItemBlockArcaneChest.id(l.getCompoundTagAt(i)
                .getString("Id"));
            if (id != null) held.put(id, l.getCompoundTagAt(i)
                .getCompoundTag("Chest"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<UUID, NBTTagCompound> e : held.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            c.setString("Id", e.getKey()
                .toString());
            c.setTag("Chest", e.getValue());
            l.appendTag(c);
        }
        t.setTag("Chests", l);
    }
}
