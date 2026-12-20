package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenLakes;

/**
 * 2.9.0: what grows and stands in each biome of Mars, Phobos and Deimos, after the planet's own decoration (its ores,
 * eggs and dungeon). Trees, giant sporecaps, plants, vines and shelves on walls, bloodglass shards, levitation crystals
 * under the Skyrock islands, ruins of the First Ones, boulders, pools, monolith rings and the rare biomes' loot caches.
 * Everything is placed without block updates (flag 2), in the chunk's populate area, and only on open ground, so
 * nothing but air and our plants is overwritten.
 */
public final class PlanetFeatures {

    public enum Tree {
        EMBERWOOD,
        MARSGLOW,
        DUSKWILLOW,
        SPORECAP,
        // 2.10.0
        RIMEBARK,
        LODEWOOD,
        DIMROOT,
        COPPERLEAF,
        // 2.11.0
        SUNVINE,
        SCORCHWOOD,
        RINGFROST,
        TARWOOD,
        CINDERTHORN,
        RETROGRADE,
        // 2.12.0
        BRASS,
        PRISMWOOD,
        // 2.13.0
        SILVERBARK,
        MOONLIT
    }

    private static final int[] DX = { 1, -1, 0, 0 }, DZ = { 0, 0, 1, -1 };

    private PlanetFeatures() {}

    /** Ground that plants and trees take root in: our turf, the planets' own turf and dirt, sand and dirt. */
    static boolean ground(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b == PlanetBlocks.rustGrass || b == PlanetBlocks.redMoss || b == PlanetBlocks.phobosGrass || b == PlanetBlocks.deimosGrass
            || b == PlanetBlocks.marsFrost || b == PlanetBlocks.volcanicCrust || b == Blocks.sand || b == Blocks.dirt || b == Blocks.grass) return true;
        if (b instanceof BlockPlanetDeco) { // 2.10.0: band I's turf, soils and salt
            BlockPlanetDeco d = (BlockPlanetDeco) b;
            if (d.shape == BlockPlanetDeco.Shape.TURF || d.shape == BlockPlanetDeco.Shape.SOIL) return true;
        }
        if (b == Blocks.hardened_clay || b == Blocks.snow || b == Blocks.packed_ice) return true;
        for (Planet p : Planet.ALL) {
            if (p.turf == null) continue;
            int m = w.getBlockMetadata(x, y, z);
            if (b == p.turf && m == p.turfMeta || b == p.dirt && m == p.dirtMeta) return true;
        }
        return b == Blocks.stained_hardened_clay;
    }

    private static boolean free(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return b.isAir(w, x, y, z) || b instanceof BlockPlanetDeco && ((BlockPlanetDeco) b).plant();
    }

    static boolean grow(Tree t, World w, Random r, int x, int y, int z) {
        switch (t) {
            case EMBERWOOD:
                return tree(w, r, x, y, z, PlanetBlocks.emberLog, PlanetBlocks.emberLeaves, 5 + r.nextInt(4), false);
            case MARSGLOW:
                return tree(w, r, x, y, z, PlanetBlocks.marsglowLog, PlanetBlocks.marsglowLeaves, 3 + r.nextInt(2), false);
            case DUSKWILLOW:
                return tree(w, r, x, y, z, PlanetBlocks.duskLog, PlanetBlocks.duskLeaves, 5 + r.nextInt(3), true);
            case RIMEBARK:
                return tree(w, r, x, y, z, PlanetBlocks.rimebarkLog, PlanetBlocks.rimeglassLeaves, 6 + r.nextInt(3), false);
            case LODEWOOD:
                return tree(w, r, x, y, z, PlanetBlocks.lodewoodLog, PlanetBlocks.lodewoodLeaves, 5 + r.nextInt(3), false);
            case DIMROOT:
                return tree(w, r, x, y, z, PlanetBlocks.dimrootLog, PlanetBlocks.dimrootLeaves, 8 + r.nextInt(4), true);
            case COPPERLEAF:
                return tree(w, r, x, y, z, Blocks.log, PlanetBlocks.copperLeaves, 4 + r.nextInt(3), false);
            case SUNVINE: // low, wide-crowned, drooping (Mercury's Twilight Belt)
                return tree(w, r, x, y, z, BandTwoBlocks.sunvineLog, BandTwoBlocks.sunvineLeaves, 3 + r.nextInt(2), true);
            case SCORCHWOOD:
                return tree(w, r, x, y, z, BandTwoBlocks.scorchwoodLog, BandTwoBlocks.scorchwoodLeaves, 5 + r.nextInt(3), false);
            case RINGFROST:
                return tree(w, r, x, y, z, BandTwoBlocks.ringfrostLog, BandTwoBlocks.ringfrostLeaves, 6 + r.nextInt(4), false);
            case TARWOOD:
                return tree(w, r, x, y, z, BandTwoBlocks.tarwoodLog, BandTwoBlocks.tarwoodLeaves, 4 + r.nextInt(3), true);
            case CINDERTHORN:
                return tree(w, r, x, y, z, BandTwoBlocks.cinderthornLog, BandTwoBlocks.cinderthornLeaves, 3 + r.nextInt(3), false);
            case RETROGRADE:
                return tree(w, r, x, y, z, BandTwoBlocks.retrogradeLog, BandTwoBlocks.retrogradeLeaves, 7 + r.nextInt(4), true);
            case BRASS:
                return tree(w, r, x, y, z, BandThreeBlocks.brassLog, BandThreeBlocks.brassLeaves, 5 + r.nextInt(3), false);
            case PRISMWOOD:
                return tree(w, r, x, y, z, BandThreeBlocks.prismwoodLog, BandThreeBlocks.prismwoodLeaves, 6 + r.nextInt(4), true);
            case SILVERBARK:
                return tree(w, r, x, y, z, BandFourBlocks.silverbarkLog, BandFourBlocks.silverbarkLeaves, 5 + r.nextInt(3), false);
            case MOONLIT:
                return tree(w, r, x, y, z, BandFourBlocks.silverbarkLog, BandFourBlocks.moonlitLeaves, 8 + r.nextInt(5), true);
            default:
                return sporecap(w, r, x, y, z);
        }
    }

    /** 2.10.0: n tries at a tree of a kind, on open ground in the 16x16 area. */
    static void trees(World w, Random r, int x0, int z0, int n, Tree t) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
            grow(t, w, r, x, w.getHeightValue(x, z), z);
        }
    }

    /** 2.10.0: a petrified Stillwood tree: a bare grey trunk with a few stubby branches, glowing rune stone at its roots. */
    static void stillTree(World w, Random r, int x, int z) {
        int y = w.getHeightValue(x, z), h = 5 + r.nextInt(5);
        if (y < 2 || y + h + 3 >= 250 || !ground(w, x, y - 1, z)) return;
        for (int i = 0; i < h; i++) w.setBlock(x, y + i, z, PlanetBlocks.stillwoodLog, 0, 2);
        for (int d = 0; d < 4; d++) {
            if (r.nextInt(3) == 0) continue;
            int by = y + h / 2 + r.nextInt(Math.max(1, h / 2)), len = 1 + r.nextInt(3);
            for (int k = 1; k <= len; k++) {
                int bx = x + DX[d] * k, bz = z + DZ[d] * k, yy = by + k / 2;
                if (w.isAirBlock(bx, yy, bz)) w.setBlock(bx, yy, bz, PlanetBlocks.stillwoodLog, DX[d] != 0 ? 4 : 8, 2);
            }
        }
        if (r.nextBoolean()) {
            int d = r.nextInt(4);
            if (ground(w, x + DX[d], y - 1, z + DZ[d])) w.setBlock(x + DX[d], y - 1, z + DZ[d], PlanetBlocks.runeCairn, 0, 2);
        }
    }

    /** 2.10.0: a cairn: a rough cone of a stone, sitting on the ground (r 1 to 3). */
    static int cairn(World w, Random r, int x, int z, int rad, Block stone) {
        int y = w.getHeightValue(x, z);
        if (y < 2 || y + rad * 2 > 245) return y;
        for (int ay = 0; ay <= rad * 2; ay++) {
            int rr = rad - ay / 2;
            for (int ax = -rr; ax <= rr; ax++) for (int az = -rr; az <= rr; az++) {
                if (ax * ax + az * az > rr * rr + (r.nextInt(3) == 0 ? 1 : 0)) continue;
                if (w.isAirBlock(x + ax, y + ay, z + az)) w.setBlock(x + ax, y + ay, z + az, stone, 0, 2);
            }
        }
        return y;
    }

    /** 2.10.0: a spike or cone of a block (frost pinnacles, frost cones, ice rafts), base r 0 to 2. */
    static void spike(World w, Random r, int x, int z, int tall, int rad, Block b) {
        int y = w.getHeightValue(x, z);
        if (y < 2 || y + tall >= 250 || !w.getBlock(x, y - 1, z).isOpaqueCube()) return;
        for (int i = 0; i < tall; i++) {
            int rr = rad * (tall - i) / tall;
            for (int ax = -rr; ax <= rr; ax++) for (int az = -rr; az <= rr; az++) {
                if (ax * ax + az * az > rr * rr) continue;
                if (w.isAirBlock(x + ax, y + i, z + az)) w.setBlock(x + ax, y + i, z + az, b, 0, 2);
            }
        }
    }

    /** 2.10.0: speckles a glowing or bright block into the top of the ground. */
    static void speckle(World w, Random r, int x0, int z0, int n, Block b) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z) - 1;
            if (y < 2 || !ground(w, x, y, z) || !w.isAirBlock(x, y + 1, z)) continue;
            w.setBlock(x, y, z, b, 0, 2);
        }
    }

    /** 2.10.0: a guarded cache in a ring of a block (crystal walls, cairn stones, glowing stones). */
    static void ringCache(World w, Random r, int cx, int cz, Planet p, Block ring, int height) {
        int mx = (cx << 4) + 16, mz = (cz << 4) + 16, y = w.getHeightValue(mx, mz);
        if (y < 4 || y > 240) return;
        for (int ax = -2; ax <= 2; ax++) for (int az = -2; az <= 2; az++) {
            if (Math.abs(ax) < 2 && Math.abs(az) < 2) continue;
            for (int k = 0; k < height; k++) w.setBlock(mx + ax, y + k, mz + az, ring, 0, 2);
        }
        chest(w, r, mx, y, mz, PlanetLoot.CACHE, p);
    }

    /** A round-crowned tree; a willow's crown droops its leaves down the sides. */
    static boolean tree(World w, Random r, int x, int y, int z, Block log, Block leaves, int h, boolean droop) {
        if (y < 2 || y + h + 3 >= 255 || !ground(w, x, y - 1, z)) return false;
        for (int i = 0; i < h + 2; i++) if (!free(w, x, y + i, z)) return false;
        for (int i = 0; i < h; i++) w.setBlock(x, y + i, z, log, 0, 2);
        int[] rings = h <= 4 ? new int[] { 2, 2, 1 } : new int[] { 2, 3, 3, 2, 1 };
        int y0 = y + h - rings.length + 2;
        for (int l = 0; l < rings.length; l++) {
            int rr = rings[l], ly = y0 + l;
            for (int ax = -rr; ax <= rr; ax++) for (int az = -rr; az <= rr; az++) {
                if (ax * ax + az * az > rr * rr + (rr > 1 ? 1 : 0)) continue;
                if (Math.abs(ax) == rr && Math.abs(az) == rr && r.nextBoolean()) continue;
                if (w.isAirBlock(x + ax, ly, z + az)) w.setBlock(x + ax, ly, z + az, leaves, 0, 2);
            }
        }
        if (droop) for (int ax = -3; ax <= 3; ax++) for (int az = -3; az <= 3; az++) {
            int d = ax * ax + az * az;
            if (d < 7 || d > 10 || r.nextInt(3) == 0) continue;
            for (int k = 0, len = 1 + r.nextInt(4); k < len && w.isAirBlock(x + ax, y0 + 1 - k, z + az); k++) {
                w.setBlock(x + ax, y0 + 1 - k, z + az, leaves, 0, 2);
            }
        }
        return true;
    }

    /** A giant sporecap: a tall pale stem, a wide glowing cap, and tendrils hanging from its rim. */
    static boolean sporecap(World w, Random r, int x, int y, int z) {
        if (y < 2 || !ground(w, x, y - 1, z)) return false;
        int h = 8 + r.nextInt(8), rad = 4 + r.nextInt(3);
        if (y + h + 3 >= 255) return false;
        for (int i = 0; i < h + 2; i++) if (!free(w, x, y + i, z)) return false;
        for (int i = 0; i < h; i++) {
            w.setBlock(x, y + i, z, PlanetBlocks.sporecapStem, 0, 2);
            if (h > 10 && i < h - 2) for (int d = 0; d < 4 && i < 3; d++) w.setBlock(x + DX[d], y + i, z + DZ[d], PlanetBlocks.sporecapStem, 0, 2);
        }
        for (int l = 0; l < 3; l++) {
            int rr = rad - l, ly = y + h + l;
            for (int ax = -rr; ax <= rr; ax++) for (int az = -rr; az <= rr; az++) {
                if (ax * ax + az * az <= rr * rr + 1 && w.isAirBlock(x + ax, ly, z + az)) w.setBlock(x + ax, ly, z + az, PlanetBlocks.sporecap, 0, 2);
            }
        }
        int ly = y + h - 1;
        for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) {
            int d = ax * ax + az * az;
            if (d > rad * rad + 1 || d < (rad - 1) * (rad - 1)) continue;
            if (w.isAirBlock(x + ax, ly, z + az)) w.setBlock(x + ax, ly, z + az, PlanetBlocks.sporecap, 0, 2);
            if (r.nextInt(2) != 0) continue;
            for (int k = 1, len = 2 + r.nextInt(5); k <= len && w.isAirBlock(x + ax, ly - k, z + az); k++) {
                w.setBlock(x + ax, ly - k, z + az, PlanetBlocks.tendrilVine, 0, 2);
            }
        }
        return true;
    }

    /** n tries at a plant on open ground in the 16x16 area from x0,z0. */
    static void plants(World w, Random r, int x0, int z0, int n, Block plant) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            if (y < 2 || y > 253 || !w.isAirBlock(x, y, z) || !ground(w, x, y - 1, z)) continue;
            w.setBlock(x, y, z, plant, 0, 2);
        }
    }

    /** n tries at a wall plant or vine down a wall 3 or more blocks high, clinging to it. */
    static void wallPlants(World w, Random r, int x0, int z0, int n, Block plant, int maxLen) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), d = r.nextInt(4);
            int top = w.getHeightValue(x, z) - 1, nx = x + DX[d], nz = z + DZ[d], below = w.getHeightValue(nx, nz);
            if (top - below < 2 || top > 254) continue;
            int start = plant == PlanetBlocks.fungalShelf ? top - 1 - r.nextInt(Math.max(1, top - below - 1)) : top;
            for (int k = 0, len = Math.min(start - below + 1, 1 + r.nextInt(maxLen)); k < len; k++) {
                int y = start - k;
                if (!w.isAirBlock(nx, y, nz) || !w.getBlock(x, y, z).isOpaqueCube()) break;
                w.setBlock(nx, y, nz, plant, 0, 2);
            }
        }
    }

    /** A crystal shard: a column of glowing glass with shorter ones beside it, on solid ground. */
    static void shard(World w, Random r, int x, int z, int tall, Block glass) {
        int y = w.getHeightValue(x, z);
        if (y <= 1 || y + tall >= 255 || !w.getBlock(x, y - 1, z).isOpaqueCube()) return;
        for (int i = 0; i < tall; i++) w.setBlock(x, y + i, z, glass, 0, 2);
        for (int s = 0; s < 4 && tall > 3; s++) {
            if (r.nextInt(3) == 0) continue;
            int sx = x + DX[s], sz = z + DZ[s], sy = w.getHeightValue(sx, sz), st = 1 + r.nextInt(Math.max(1, tall / 2));
            if (sy <= 1 || sy + st >= 255 || !w.getBlock(sx, sy - 1, sz).isOpaqueCube()) continue;
            for (int i = 0; i < st; i++) w.setBlock(sx, sy + i, sz, glass, 0, 2);
        }
    }

    /** A boulder of the planet's rock (2 to 3 across), sitting on the ground. */
    static void boulder(World w, Random r, Planet p, int x, int z) {
        int y = w.getHeightValue(x, z), rad = 1 + r.nextInt(2);
        if (y < 2 || y > 250) return;
        for (int ax = -rad; ax <= rad; ax++) for (int ay = -1; ay <= rad; ay++) for (int az = -rad; az <= rad; az++) {
            if (ax * ax + ay * ay + az * az > rad * rad + r.nextInt(2)) continue;
            if (w.isAirBlock(x + ax, y + ay, z + az)) w.setBlock(x + ax, y + ay, z + az, p.rock, p.rockMeta, 2);
        }
    }

    /** A small pool, as vanilla's lakes (still water, sunk into the ground). */
    static void pool(World w, Random r, int x0, int z0) {
        int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
        if (y > 8 && y < 240) new WorldGenLakes(Blocks.water).generate(w, r, x, y + 2, z);
    }

    /** Reeds (one or two high) on the shore, next to water. */
    static void reeds(World w, Random r, int x0, int z0, int n, Block reed) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            if (y < 2 || y > 253 || !w.isAirBlock(x, y, z) || !ground(w, x, y - 1, z)) continue;
            boolean water = false;
            for (int d = 0; d < 4 && !water; d++) water = w.getBlock(x + DX[d], y - 1, z + DZ[d]) == Blocks.water;
            if (!water) continue;
            w.setBlock(x, y, z, reed, 0, 2);
            if (r.nextBoolean() && w.isAirBlock(x, y + 1, z)) w.setBlock(x, y + 1, z, reed, 0, 2);
        }
    }

    /** Levitation crystals under the Skyrock islands: hanging from an island's lowest blocks. */
    static void levitation(World w, Random r, int x0, int z0, int n) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
            int ground = groundBelowIslands(w, x, z);
            for (int y = ground + 12; y < 200; y++) {
                if (w.isAirBlock(x, y, z) || !w.isAirBlock(x, y - 1, z)) continue;
                for (int k = 1, len = 1 + r.nextInt(3); k <= len; k++) w.setBlock(x, y - k, z, PlanetBlocks.levitationCrystal, 0, 2);
                break;
            }
        }
    }

    /** The real ground under any island: the highest solid block with 8 air blocks above it, from the bottom up. */
    private static int groundBelowIslands(World w, int x, int z) {
        int air = 0, last = 0;
        for (int y = 1; y < 250; y++) {
            if (w.isAirBlock(x, y, z)) {
                if (++air >= 8) return last;
            } else {
                air = 0;
                last = y;
            }
        }
        return last;
    }

    /** A rock spire rising from the chasm, 1 to 2 blocks thick. */
    static void spire(World w, Random r, Planet p, int x, int z) {
        int y = w.getHeightValue(x, z), tall = 18 + r.nextInt(26);
        if (y < 2 || y + tall > 240) return;
        for (int i = 0; i < tall; i++) {
            int rad = i < tall / 2 ? 1 : 0;
            for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) {
                if (w.isAirBlock(x + ax, y + i, z + az)) w.setBlock(x + ax, y + i, z + az, p.rock, p.rockMeta, 2);
            }
        }
        w.setBlock(x, y + tall, z, PlanetBlocks.levitationCrystal, 0, 2);
    }

    /** Ruins of the First Ones: a broken hall of ancient brick with glyphs and pillars, sometimes a small chest. */
    static void ruin(World w, Random r, int cx, int cz) {
        int x0 = (cx << 4) + 8 + 2 + r.nextInt(4), z0 = (cz << 4) + 8 + 2 + r.nextInt(4);
        int lx = 5 + r.nextInt(4), lz = 5 + r.nextInt(4), y = w.getHeightValue(x0 + lx / 2, z0 + lz / 2) - 1 - r.nextInt(2);
        if (y < 4 || y > 230) return;
        for (int x = 0; x <= lx; x++) for (int z = 0; z <= lz; z++) {
            boolean wall = x == 0 || z == 0 || x == lx || z == lz;
            w.setBlock(x0 + x, y, z0 + z, PlanetBlocks.ancientBrick, 0, 2); // floor
            for (int k = 1; k <= 4; k++) {
                if (wall) {
                    double broken = r.nextDouble();
                    if (k > 1 && broken < 0.25 * k) break;
                    boolean corner = (x == 0 || x == lx) && (z == 0 || z == lz);
                    Block b = corner ? PlanetBlocks.ancientPillar : k == 2 && r.nextInt(5) == 0 ? PlanetBlocks.glyphStone : PlanetBlocks.ancientBrick;
                    w.setBlock(x0 + x, y + k, z0 + z, b, 0, 2);
                } else if (w.getBlock(x0 + x, y + k, z0 + z).isOpaqueCube()) w.setBlock(x0 + x, y + k, z0 + z, Blocks.air, 0, 2);
            }
        }
        if (r.nextInt(5) < 2) chest(w, r, x0 + 1 + r.nextInt(lx - 1), y + 1, z0 + 1 + r.nextInt(lz - 1), PlanetLoot.RUINS, null);
        for (int n = r.nextInt(3), i = 0; i < n; i++) { // loose pillars round it
            int px = x0 - 2 + r.nextInt(lx + 5), pz = z0 - 2 + r.nextInt(lz + 5), py = w.getHeightValue(px, pz);
            if (py < 2 || py > 240) continue;
            for (int k = 0, t = 2 + r.nextInt(5); k < t; k++) w.setBlock(px, py + k, pz, PlanetBlocks.ancientPillar, 0, 2);
        }
    }

    /** A ring of glowing glyph monoliths round a cache, in the chunk's populate area (radius 7). */
    static void monoliths(World w, Random r, int cx, int cz, Planet p) {
        int mx = (cx << 4) + 16, mz = (cz << 4) + 16, n = 7 + r.nextInt(3);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n + r.nextDouble() * 0.2;
            int x = mx + (int) Math.round(Math.cos(a) * 6.5), z = mz + (int) Math.round(Math.sin(a) * 6.5), y = w.getHeightValue(x, z);
            if (y < 2 || y > 240) continue;
            for (int k = 0, t = 3 + r.nextInt(4); k < t; k++) w.setBlock(x, y + k, z, PlanetBlocks.glyphMonolith, 0, 2);
        }
        int y = w.getHeightValue(mx, mz);
        if (y > 2 && y < 250) chest(w, r, mx, y, mz, PlanetLoot.CACHE, p);
    }

    /** A chest filled from a loot table (and a guarding spawner under a cache). */
    static void chest(World w, Random r, int x, int y, int z, String table, Planet p) {
        w.setBlock(x, y, z, Blocks.chest, 0, 2);
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileEntityChest) PlanetLoot.fill((TileEntityChest) te, table, p, r);
        if (PlanetLoot.CACHE.equals(table)) PlanetLoot.guard(w, x, y - 2, z);
    }

    // ---- by biome ---------------------------------------------------------------------------------------------------

    static void populate(World w, PlanetTerrain terrain, Planet p, PlanetBiome b, int cx, int cz, Random r) {
        int x0 = (cx << 4) + 8, z0 = (cz << 4) + 8;
        if (BandTwo.features(w, terrain, p, b, cx, cz, r)) return; // 2.11.0: band II
        if (BandThree.features(w, terrain, p, b, cx, cz, r)) return; // 2.12.0: band III
        if (BandFour.features(w, terrain, p, b, cx, cz, r)) return; // 2.13.0: Amun-Ra
        switch (b.life) {
            case RUST_DUNES:
                plants(w, r, x0, z0, 3, PlanetBlocks.rustbrush);
                break;
            case OCHRE_MESAS:
                plants(w, r, x0, z0, 2, PlanetBlocks.rustbrush);
                break;
            case CRIMSON_SCRUB:
                plants(w, r, x0, z0, 14, PlanetBlocks.rustbrush);
                for (int n = r.nextInt(3), i = 0; i < n; i++) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                    tree(w, r, x, w.getHeightValue(x, z), z, PlanetBlocks.emberLog, PlanetBlocks.emberLeaves, 1 + r.nextInt(2), false);
                }
                break;
            case VALLES_CANYONS:
                wallPlants(w, r, x0, z0, 30, PlanetBlocks.tendrilVine, 7);
                plants(w, r, x0, z0, 3, PlanetBlocks.rustbrush);
                break;
            case DUST_BASINS:
                plants(w, r, x0, z0, 2, PlanetBlocks.rustbrush);
                break;
            case EMBERWOOD:
                for (int n = 3 + r.nextInt(4), i = 0; i < n; i++) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                    grow(Tree.EMBERWOOD, w, r, x, w.getHeightValue(x, z), z);
                }
                plants(w, r, x0, z0, 6, PlanetBlocks.rustbrush);
                plants(w, r, x0, z0, 2, PlanetBlocks.tealLichen);
                break;
            case OLYMPUS:
                plants(w, r, x0, z0, 1, PlanetBlocks.rustbrush);
                break;
            case LICHEN_HOLLOWS:
                plants(w, r, x0, z0, 20, PlanetBlocks.tealLichen);
                wallPlants(w, r, x0, z0, 24, PlanetBlocks.fungalShelf, 2);
                break;
            case RIVERBEDS:
                if (r.nextInt(10) == 0) pool(w, r, x0, z0); // a rare oasis
                plants(w, r, x0, z0, 4, PlanetBlocks.rustbrush);
                break;
            case BLOODGLASS:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 4 + r.nextInt(7), PlanetBlocks.bloodglass);
                for (int n = 3 + r.nextInt(4), i = 0; i < n; i++) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 1 + r.nextInt(2), PlanetBlocks.bloodglass);
                break;
            case SPOREHEART:
                for (int n = 1 + r.nextInt(2), i = 0; i < n; i++) for (int t = 0; t < 4; t++) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                    if (sporecap(w, r, x, w.getHeightValue(x, z), z)) break;
                }
                plants(w, r, x0, z0, 10, PlanetBlocks.tealLichen);
                plants(w, r, x0, z0, 4, PlanetBlocks.violetFungus);
                wallPlants(w, r, x0, z0, 10, PlanetBlocks.tendrilVine, 5);
                break;
            case SKYROCK:
                levitation(w, r, x0, z0, 24);
                if (r.nextInt(3) == 0) spire(w, r, p, x0 + 4 + r.nextInt(8), z0 + 4 + r.nextInt(8));
                break;
            case RUINS:
                if (r.nextInt(3) == 0) ruin(w, r, cx, cz);
                plants(w, r, x0, z0, 2, PlanetBlocks.rustbrush);
                break;
            case GROOVE_PLAINS:
                plants(w, r, x0, z0, 8, PlanetBlocks.phobosTuft);
                break;
            case STICKNEY:
                plants(w, r, x0, z0, 6, PlanetBlocks.phobosTuft);
                if (r.nextInt(10) == 0) pool(w, r, x0, z0);
                break;
            case RUBBLE:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                plants(w, r, x0, z0, 10, PlanetBlocks.phobosTuft);
                break;
            case MARSGLOW:
                for (int n = 3 + r.nextInt(3), i = 0; i < n; i++) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                    grow(Tree.MARSGLOW, w, r, x, w.getHeightValue(x, z), z);
                }
                plants(w, r, x0, z0, 6, PlanetBlocks.phobosTuft);
                break;
            case SHATTERED_HALO:
                plants(w, r, x0, z0, 3, PlanetBlocks.mistFlower);
                if (cacheChunk(terrain, p, cx, cz, PlanetBiome.Life.SHATTERED_HALO)) {
                    int x = (cx + 1) << 4, z = (cz + 1) << 4, y = w.getHeightValue(x, z);
                    if (y > 2 && y < 250) chest(w, r, x, y, z, PlanetLoot.CACHE, p);
                }
                break;
            case DREAMING_HOLLOW:
                plants(w, r, x0, z0, 16, PlanetBlocks.violetFungus);
                plants(w, r, x0, z0, 10, PlanetBlocks.mistFlower);
                if (r.nextInt(6) == 0) pool(w, r, x0, z0);
                break;
            case DUST_MANTLE:
                plants(w, r, x0, z0, 3, PlanetBlocks.silverFern);
                break;
            case SHALLOW_BOWLS:
                if (r.nextInt(3) == 0) pool(w, r, x0, z0);
                plants(w, r, x0, z0, 4, PlanetBlocks.silverFern);
                break;
            case PALE_FERNLANDS:
                plants(w, r, x0, z0, 24, PlanetBlocks.silverFern);
                break;
            case DUSKWILLOW:
                if (r.nextInt(4) == 0) pool(w, r, x0, z0);
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16);
                    grow(Tree.DUSKWILLOW, w, r, x, w.getHeightValue(x, z), z);
                }
                plants(w, r, x0, z0, 8, PlanetBlocks.silverFern);
                break;
            case MIRROR_POOLS:
                reeds(w, r, x0, z0, 24, PlanetBlocks.crystalReed);
                break;
            case MONOLITHS:
                plants(w, r, x0, z0, 6, PlanetBlocks.silverFern);
                if (cacheChunk(terrain, p, cx, cz, PlanetBiome.Life.MONOLITHS)) monoliths(w, r, cx, cz, p);
                else if (r.nextInt(4) == 0) { // a lone standing stone
                    int x = x0 + 2 + r.nextInt(12), z = z0 + 2 + r.nextInt(12), y = w.getHeightValue(x, z);
                    for (int k = 0, t = 3 + r.nextInt(4); y > 2 && y < 240 && k < t; k++) w.setBlock(x, y + k, z, PlanetBlocks.glyphMonolith, 0, 2);
                }
                break;
            // ---- 2.10.0: Ceres ----
            case REGOLITH_PLAINS:
                plants(w, r, x0, z0, 4, PlanetBlocks.phobosTuft);
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                break;
            case CERES_HIGHLANDS:
                for (int n = r.nextInt(3), i = 0; i < n; i++) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                break;
            case LANDSLIDE_LOBES:
                plants(w, r, x0, z0, 3, PlanetBlocks.phobosTuft);
                speckle(w, r, x0, z0, 6, PlanetBlocks.iceMud);
                break;
            case SALTGLOW:
                speckle(w, r, x0, z0, 14, PlanetBlocks.glowSalt);
                for (int n = r.nextInt(3), i = 0; i < n; i++) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 1 + r.nextInt(3), PlanetBlocks.saltCrystal);
                break;
            case MUDFROST:
                plants(w, r, x0, z0, 14, PlanetBlocks.brineReed);
                break;
            case SALTSPIRE:
                speckle(w, r, x0, z0, 10, PlanetBlocks.glowSalt);
                if (r.nextInt(4) == 0) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 2 + r.nextInt(3), PlanetBlocks.saltCrystal);
                break;
            case GEODE_HOLLOW:
                for (int n = 3 + r.nextInt(4), i = 0; i < n; i++) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 2 + r.nextInt(6), PlanetBlocks.saltCrystal);
                speckle(w, r, x0, z0, 8, PlanetBlocks.glowSalt);
                if (cacheChunk(terrain, w, p, cx, cz, PlanetBiome.Life.GEODE_HOLLOW)) ringCache(w, r, cx, cz, p, PlanetBlocks.saltCrystal, 3);
                break;
            // ---- Europa (the crust's shapes are drawn in ValierEuropaChunkProvider) ----
            case LINEAE:
                plants(w, r, x0, z0, 2, PlanetBlocks.rimeLily);
                break;
            case CHAOS:
                for (int n = 1 + r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 2 + r.nextInt(3), 2, Blocks.packed_ice);
                break;
            case GEYSER_FIELDS:
                for (int n = r.nextInt(3), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 3 + r.nextInt(3), 1, Blocks.packed_ice);
                break;
            case RIMEGLASS:
                trees(w, r, x0, z0, 3 + r.nextInt(3), Tree.RIMEBARK);
                plants(w, r, x0, z0, 4, PlanetBlocks.rimeLily);
                break;
            case BRINE_POOLS:
                plants(w, r, x0, z0, 10, PlanetBlocks.rimeLily);
                break;
            case ABYSSAL_WINDOWS:
                plants(w, r, x0, z0, 6, PlanetBlocks.lumenFrond);
                break;
            case DROWNED_SPIRES:
                if (cacheChunk(terrain, w, p, cx, cz, PlanetBiome.Life.DROWNED_SPIRES)) {
                    int x = (cx + 1) << 4, z = (cz + 1) << 4, y = w.getHeightValue(x, z);
                    spike(w, r, x, z, 34, 3, Blocks.packed_ice);
                    if (y > 4 && y < 200) {
                        for (int k = 4; k < 30; k += 5) w.setBlock(x, y + k, z + 3 - k / 10, PlanetBlocks.glyphIce, 0, 2);
                        w.setBlock(x, y + 6, z, Blocks.air, 0, 2);
                        w.setBlock(x, y + 7, z, Blocks.air, 0, 2);
                        chest(w, r, x, y + 5, z, PlanetLoot.CACHE, p);
                    }
                } else if (r.nextInt(3) == 0) {
                    int x = x0 + 2 + r.nextInt(12), z = z0 + 2 + r.nextInt(12), y = w.getHeightValue(x, z), tall = 12 + r.nextInt(16);
                    spike(w, r, x, z, tall, 2, Blocks.packed_ice);
                    for (int k = 3; k < tall - 2; k += 4) if (y + k < 250) w.setBlock(x, y + k, z, PlanetBlocks.glyphIce, 0, 2);
                }
                break;
            // ---- Ganymede ----
            case GROOVE_TERRAIN:
                plants(w, r, x0, z0, 3, PlanetBlocks.phobosTuft);
                break;
            case DARK_REGIO:
                if (r.nextInt(3) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                break;
            case RAY_CRATERS:
                speckle(w, r, x0, z0, 10, Blocks.snow);
                break;
            case AURORA_STEPPE:
                plants(w, r, x0, z0, 16, PlanetBlocks.auroraGrass);
                break;
            case LODESTONE_THICKET:
                trees(w, r, x0, z0, 3 + r.nextInt(4), Tree.LODEWOOD);
                for (int n = r.nextInt(2), i = 0; i < n; i++) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                break;
            case PALIMPSEST:
                plants(w, r, x0, z0, 2, PlanetBlocks.phobosTuft);
                break;
            case FLOATING_LODESTONES:
                plants(w, r, x0, z0, 4, PlanetBlocks.auroraGrass);
                if (cacheChunk(terrain, w, p, cx, cz, PlanetBiome.Life.FLOATING_LODESTONES)) {
                    int x = (cx + 1) << 4, z = (cz + 1) << 4, y = w.getHeightValue(x, z);
                    if (y > 2 && y < 250) chest(w, r, x, y, z, PlanetLoot.CACHE, p);
                }
                break;
            case HALL_OF_CURRENTS:
                for (int n = 2 + r.nextInt(3), i = 0; i < n; i++) shard(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16), 3 + r.nextInt(8), PlanetBlocks.auroraGlass);
                plants(w, r, x0, z0, 6, PlanetBlocks.auroraGrass);
                if (cacheChunk(terrain, w, p, cx, cz, PlanetBiome.Life.HALL_OF_CURRENTS)) ringCache(w, r, cx, cz, p, PlanetBlocks.auroraGlass, 2);
                break;
            // ---- Callisto ----
            case CRATERFIELD:
                if (r.nextInt(4) == 0) boulder(w, r, p, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12));
                break;
            case DUST_SLUMP:
                for (int n = r.nextInt(4), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 1 + r.nextInt(2), 1, Blocks.packed_ice);
                break;
            case RING_BASIN:
                plants(w, r, x0, z0, 2, PlanetBlocks.phobosTuft);
                break;
            case FROST_PINNACLES:
                for (int n = 2 + r.nextInt(4), i = 0; i < n; i++) spike(w, r, x0 + 2 + r.nextInt(12), z0 + 2 + r.nextInt(12), 5 + r.nextInt(10), r.nextInt(2), PlanetBlocks.frostPinnacle);
                break;
            case OLD_MOSS:
                plants(w, r, x0, z0, 8, PlanetBlocks.silverFern);
                break;
            case STILLWOOD:
                for (int n = 2 + r.nextInt(4), i = 0; i < n; i++) stillTree(w, r, x0 + r.nextInt(16), z0 + r.nextInt(16));
                break;
            case ELDER_CAIRNS:
                if (cacheChunk(terrain, w, p, cx, cz, PlanetBiome.Life.ELDER_CAIRNS)) {
                    int x = (cx + 1) << 4, z = (cz + 1) << 4;
                    int y = cairn(w, r, x, z, 3, PlanetBlocks.runeCairn);
                    if (y > 4 && y < 240) chest(w, r, x, y - 1, z, PlanetLoot.CACHE, p); // under the largest cairn
                } else if (r.nextInt(3) == 0) cairn(w, r, x0 + 3 + r.nextInt(10), z0 + 3 + r.nextInt(10), 1 + r.nextInt(2), PlanetBlocks.runeCairn);
                plants(w, r, x0, z0, 4, PlanetBlocks.silverFern);
                break;
            // ---- Ross 128 b (called from its biomes' decorate) ----
            case REDLIGHT:
                plants(w, r, x0, z0, 10, PlanetBlocks.redlightFlower);
                plants(w, r, x0, z0, 6, PlanetBlocks.thornbush);
                if (r.nextInt(6) == 0) trees(w, r, x0, z0, 1, Tree.COPPERLEAF);
                break;
            case COPPERLEAF:
                trees(w, r, x0, z0, 4 + r.nextInt(4), Tree.COPPERLEAF);
                plants(w, r, x0, z0, 3, PlanetBlocks.redlightFlower);
                break;
            case EMBER_STEPPE:
                plants(w, r, x0, z0, 10, PlanetBlocks.thornbush);
                break;
            case DIMROOT:
                trees(w, r, x0, z0, 5 + r.nextInt(4), Tree.DIMROOT);
                plants(w, r, x0, z0, 3, PlanetBlocks.redlightFlower);
                break;
            case FLARESCAR:
                for (int n = 2 + r.nextInt(4), i = 0; i < n; i++) {
                    int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z) - 1;
                    if (y > 2 && w.getBlock(x, y, z) == Blocks.hardened_clay) w.setBlock(x, y, z, PlanetBlocks.flareGlass, 0, 2);
                }
                plants(w, r, x0, z0, 2, PlanetBlocks.thornbush);
                break;
            case STARWELL:
                plants(w, r, x0, z0, 6, PlanetBlocks.redlightFlower);
                if (cacheChunk(terrain, w, p, cx, cz, PlanetBiome.Life.STARWELL)) starwell(w, r, cx, cz, p);
                break;
            default: // Frost Caps: bare frost and frozen lakes
        }
    }

    /** 2.10.0: a Starwell: a round pool of glowing water ringed by pale stones, its cache under the pool. */
    static void starwell(World w, Random r, int cx, int cz, Planet p) {
        int mx = (cx << 4) + 16, mz = (cz << 4) + 16, y = w.getHeightValue(mx, mz) - 1;
        if (y < 6 || y > 240) return;
        for (int ax = -6; ax <= 6; ax++) for (int az = -6; az <= 6; az++) {
            int d = ax * ax + az * az;
            if (d <= 12) {
                w.setBlock(mx + ax, y, mz + az, Blocks.water, 0, 2);
                w.setBlock(mx + ax, y - 1, mz + az, d <= 2 ? Blocks.water : PlanetBlocks.starwellStone, 0, 2);
                for (int k = 1; k < 4; k++) if (!w.isAirBlock(mx + ax, y + k, mz + az)) w.setBlock(mx + ax, y + k, mz + az, Blocks.air, 0, 2);
            } else if (d >= 30 && d <= 36 && (ax + az & 1) == 0) {
                int sy = w.getHeightValue(mx + ax, mz + az);
                for (int k = 0, t = 2 + r.nextInt(2); k < t && sy + k < 250; k++) w.setBlock(mx + ax, sy + k, mz + az, PlanetBlocks.starwellStone, 0, 2);
            }
        }
        w.setBlock(mx, y - 2, mz, PlanetBlocks.starwellStone, 0, 2);
        chest(w, r, mx, y - 3, mz, PlanetLoot.CACHE, p);
    }

    /**
     * A rare biome's one cache per patch: at the middle of the biome map's first cell (a patch), if that is this biome.
     * The chunk whose populate area holds that middle (its south-east corner) places it.
     */
    public static boolean cacheChunk(PlanetTerrain t, Planet p, int cx, int cz, PlanetBiome.Life life) {
        return cacheChunk(t, null, p, cx, cz, life);
    }

    /** 2.10.0: as above; with no terrain helper (Europa, Ross 128 b), the world's own biome map. */
    public static boolean cacheChunk(PlanetTerrain t, World w, Planet p, int cx, int cz, PlanetBiome.Life life) {
        int x = (cx + 1) << 4, z = (cz + 1) << 4, cell = 4 << Math.max(1, p.size);
        if (Math.floorMod(x, cell) != cell / 2 || Math.floorMod(z, cell) != cell / 2) return false;
        net.minecraft.world.biome.BiomeGenBase g = t != null ? t.manager().getBiomeGenAt(x, z) : w.getWorldChunkManager().getBiomeGenAt(x, z);
        return g instanceof PlanetBiome && ((PlanetBiome) g).life == life;
    }
}
