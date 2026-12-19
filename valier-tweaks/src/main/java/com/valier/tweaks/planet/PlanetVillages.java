package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import micdoodle8.mods.galacticraft.core.blocks.GCBlocks;
import micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager;
import micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * 2.9.0: villages on Mars, Phobos and Deimos. They are Galacticraft's Moon villages (its layout, spacing and pieces),
 * built in each planet's own materials: after a village part is placed, its tin walls, logs, planks and glass are
 * swapped for the planet's (ochre brick, Emberwood and rust glass on Mars; halo stone and Marsglow on Phobos;
 * Duskwillow and silver-fern thatch on Deimos). The villagers who join are each planet's own people.
 */
public final class PlanetVillages {

    private PlanetVillages() {}

    /** Galacticraft's Moon village generator, with the planet's palette applied as each part is placed. */
    public static final class Gen extends MapGenVillageMoon {

        private final Planet planet;

        public Gen(Planet planet) {
            this.planet = planet;
        }

        public void provide(IChunkProvider provider, World w, int cx, int cz, Block[] ids) {
            if (!micdoodle8.mods.galacticraft.core.util.ConfigManagerCore.disableMoonVillageGen) func_151539_a(provider, w, cx, cz, ids);
        }

        /** The village starts made so far (the self-test). */
        public java.util.Collection<?> starts() {
            return structureMap.values();
        }

        public boolean villageAt(int cx, int cz) {
            return canSpawnStructureAtCoords(cx, cz);
        }

        public void place(World w, Random r, int cx, int cz) {
            if (micdoodle8.mods.galacticraft.core.util.ConfigManagerCore.disableMoonVillageGen) return;
            generateStructuresInChunk(w, r, cx, cz);
            int x0 = (cx << 4) + 8, z0 = (cz << 4) + 8;
            StructureBoundingBox area = new StructureBoundingBox(x0, z0, x0 + 15, z0 + 15);
            for (Object o : structureMap.values()) {
                StructureStart s = (StructureStart) o;
                if (!s.isSizeableStructure() || !s.getBoundingBox().intersectsWith(area)) continue;
                for (Object c : s.getComponents()) {
                    if (((StructureComponent) c).getBoundingBox().intersectsWith(area)) { // paths and walls can sit outside their part's box
                        swap(w, new StructureBoundingBox(area.minX, 1, area.minZ, area.maxX, 254, area.maxZ), area, planet);
                        return;
                    }
                }
            }
        }
    }

    /** Swaps a village part's blocks inside the populate area for the planet's. */
    static void swap(World w, StructureBoundingBox b, StructureBoundingBox area, Planet p) {
        int xa = Math.max(b.minX, area.minX), xb = Math.min(b.maxX, area.maxX), za = Math.max(b.minZ, area.minZ), zb = Math.min(b.maxZ, area.maxZ);
        for (int x = xa; x <= xb; x++) for (int z = za; z <= zb; z++) for (int y = Math.max(1, b.minY); y <= Math.min(254, b.maxY); y++) {
            Block bl = w.getBlock(x, y, z);
            int m = w.getBlockMetadata(x, y, z);
            Block to = null;
            int tm = 0;
            if (bl == GCBlocks.basicBlock) to = p == Planet.MARS ? PlanetBlocks.ochreBrick : p == Planet.PHOBOS ? PlanetBlocks.haloStone : PlanetBlocks.duskPlanks;
            else if (bl == Blocks.log || bl == Blocks.log2) {
                to = p == Planet.MARS ? PlanetBlocks.emberLog : p == Planet.PHOBOS ? PlanetBlocks.marsglowLog : PlanetBlocks.duskLog;
                tm = m & 12; // keep its axis
            } else if (bl == Blocks.planks) to = p == Planet.MARS ? PlanetBlocks.emberPlanks : p == Planet.PHOBOS ? PlanetBlocks.marsglowPlanks : PlanetBlocks.fernThatch;
            else if ((bl == Blocks.glass || bl == Blocks.glass_pane) && p == Planet.MARS) to = PlanetBlocks.rustGlass;
            if (to != null) w.setBlock(x, y, z, to, tm, 2);
        }
    }

    /** The people a Galacticraft villager is replaced by on a planet, or null to leave it. */
    static Entity people(World w) {
        Planet p = Planet.of(w.provider.dimensionId);
        if (p == null || !p.active()) return null;
        return p == Planet.MARS ? new EntityVerdani(w) : p == Planet.PHOBOS ? new EntityKobold(w) : new EntityGoblin(w);
    }

    public static final class Events {

        /** A plain Galacticraft villager joining Mars, Phobos or Deimos (its villages, eggs) becomes that planet's people. */
        @SubscribeEvent
        public void onJoin(EntityJoinWorldEvent e) {
            if (e.world.isRemote || e.entity.getClass() != EntityAlienVillager.class) return;
            Entity n = people(e.world);
            if (n == null) return;
            EntityAlienVillager old = (EntityAlienVillager) e.entity;
            n.setLocationAndAngles(old.posX, old.posY, old.posZ, old.rotationYaw, old.rotationPitch);
            ((EntityAlienVillager) n).setGrowingAge(old.getGrowingAge());
            e.setCanceled(true);
            e.world.spawnEntityInWorld(n);
        }
    }
}
