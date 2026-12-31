package com.valier.tweaks;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.MobSpawnerBaseLogic;
import net.minecraft.tileentity.TileEntityMobSpawner;

/**
 * A loot spawner as players' computers have it: a plain spawner tile, so vanilla's renderer draws its mob spinning in
 * the cage, plus the Looting and Speed levels the server sends for the name players see. Never saved; the server's
 * tile is {@link LootSpawnerTile}.
 */
public class LootSpawnerClientTile extends TileEntityMobSpawner {

    int looting, speed;
    /** What makes its mob a kind of its own, if anything does. */
    private NBTTagCompound kind = new NBTTagCompound();

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        looting = nbt.getInteger("ValierLooting");
        speed = nbt.getInteger("ValierSpeed");
        kind = nbt.getCompoundTag("SpawnData");
    }

    String mob() {
        return SoulVials.words(func_145881_a().getEntityNameToSpawn(), kind);
    }

    /** 2.28.0: the mob turns as vanilla's would, faster as the next batch comes up, without the smoke and flames. */
    @Override
    public void updateEntity() {
        MobSpawnerBaseLogic l = func_145881_a();
        if (l.spawnDelay > 0) l.spawnDelay--;
        l.field_98284_d = l.field_98287_c;
        l.field_98287_c = (l.field_98287_c + 1000F / (l.spawnDelay + 200F)) % 360.0;
    }
}
