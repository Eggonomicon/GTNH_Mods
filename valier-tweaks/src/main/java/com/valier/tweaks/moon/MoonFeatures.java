package com.valier.tweaks.moon;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import com.valier.tweaks.ModBlocks;

import micdoodle8.mods.galacticraft.core.blocks.GCBlocks;

/**
 * What grows on the living Moon (2.6.0): Silverwood trees (tall, or short and bent on the peaks), giant glowcaps with
 * glow-vines under their rims, plants scattered on the ground, glow-vines down crater and trench walls, reeds by the
 * lakes and floating pads on them. Every method places blocks without updates (flag 2) and only on open ground, so
 * nothing is overwritten but air and plants.
 */
final class MoonFeatures {

    private static final int[] DX = { 1, -1, 0, 0 }, DZ = { 0, 0, 1, -1 };

    private MoonFeatures() {}

    /** Ground plants and trees take root in: alien grass, moss, mare soil, moon dirt and turf (and vanilla dirt). */
    static boolean ground(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b == ModBlocks.alienGrass || b == ModBlocks.lunarMoss || b == ModBlocks.mareSoil || b == Blocks.dirt || b == Blocks.grass) return true;
        if (b != GCBlocks.blockMoon) return false;
        int m = w.getBlockMetadata(x, y, z);
        return m == 3 || m == 5;
    }

    private static boolean free(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return b.isAir(w, x, y, z) || b instanceof BlockMoonDeco && ((BlockMoonDeco) b).plant();
    }

    /** A Silverwood tree on the ground below x,y,z (y: the first block above it). False if there's no room. */
    static boolean silverwood(World w, Random r, int x, int y, int z, boolean twisted) {
        if (y < 2 || !ground(w, x, y - 1, z)) return false;
        int h = twisted ? 4 + r.nextInt(3) : 7 + r.nextInt(6);
        if (y + h + 3 >= 255) return false;
        int bend = twisted ? 1 + r.nextInt(h - 2) : h, ox = r.nextInt(3) - 1, oz = ox == 0 ? (r.nextBoolean() ? 1 : -1) : 0;
        int tx = x, tz = z;
        for (int i = 0; i < h + 2; i++) {
            if (i == bend) {
                tx += ox;
                tz += oz;
            }
            if (!free(w, tx, y + i, tz)) return false;
        }
        tx = x;
        tz = z;
        for (int i = 0; i < h; i++) {
            if (i == bend) {
                tx += ox;
                tz += oz;
            }
            w.setBlock(tx, y + i, tz, ModBlocks.silverLog, 0, 2);
        }
        int[] rings = twisted ? new int[] { 1, 2, 2, 1 } : new int[] { 2, 3, 3, 2, 1 };
        int y0 = y + h - (twisted ? 2 : 3);
        for (int l = 0; l < rings.length; l++) {
            int rr = rings[l], ly = y0 + l;
            for (int ax = -rr; ax <= rr; ax++) for (int az = -rr; az <= rr; az++) {
                if (ax * ax + az * az > rr * rr + (rr > 1 ? 1 : 0)) continue;
                if (Math.abs(ax) == rr && Math.abs(az) == rr && r.nextBoolean()) continue;
                if (w.isAirBlock(tx + ax, ly, tz + az)) w.setBlock(tx + ax, ly, tz + az, ModBlocks.silverLeaves, 0, 2);
            }
        }
        return true;
    }

    /** A giant glowcap: a pale stem, a glowing domed cap with a skirt, and glow-vines hanging from the skirt. */
    static boolean glowcap(World w, Random r, int x, int y, int z) {
        if (y < 2 || !ground(w, x, y - 1, z)) return false;
        int h = 5 + r.nextInt(6), rad = 3 + r.nextInt(2);
        if (y + h + 3 >= 255) return false;
        for (int i = 0; i < h + 3; i++) if (!free(w, x, y + i, z)) return false;
        for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) if (!free(w, x + ax, y + h, z + az)) return false;
        for (int i = 0; i < h; i++) w.setBlock(x, y + i, z, ModBlocks.glowcapStem, 0, 2);
        for (int l = 0; l < 3; l++) {
            int rr = rad - l, ly = y + h + l;
            if (rr < 1) break;
            for (int ax = -rr; ax <= rr; ax++) for (int az = -rr; az <= rr; az++) {
                if (ax * ax + az * az <= rr * rr + 1 && w.isAirBlock(x + ax, ly, z + az)) w.setBlock(x + ax, ly, z + az, ModBlocks.glowcapCap, 0, 2);
            }
        }
        int ly = y + h - 1;
        for (int ax = -rad; ax <= rad; ax++) for (int az = -rad; az <= rad; az++) {
            int d = ax * ax + az * az;
            if (d > rad * rad + 1 || d < (rad - 1) * (rad - 1)) continue;
            if (w.isAirBlock(x + ax, ly, z + az)) w.setBlock(x + ax, ly, z + az, ModBlocks.glowcapCap, 0, 2);
            if (r.nextInt(3) != 0) continue;
            for (int k = 1, len = 1 + r.nextInt(3); k <= len && w.isAirBlock(x + ax, ly - k, z + az); k++) {
                w.setBlock(x + ax, ly - k, z + az, ModBlocks.glowVine, 0, 2);
            }
        }
        return true;
    }

    /** n tries at a plant on open ground in the 16x16 area from x0,z0. */
    static void plants(World w, Random r, int x0, int z0, int n, Block plant) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            if (y < 2 || y > 254 || !w.isAirBlock(x, y, z)) continue;
            if (ground(w, x, y - 1, z) || plant == ModBlocks.frostFern && w.getBlock(x, y - 1, z) == Blocks.packed_ice) w.setBlock(x, y, z, plant, 0, 2);
        }
    }

    /** n tries at glow-vines down a wall 3 or more blocks high (crater and trench walls), clinging to it. */
    static void wallVines(World w, Random r, int x0, int z0, int n) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), d = r.nextInt(4);
            int top = w.getHeightValue(x, z) - 1, nx = x + DX[d], nz = z + DZ[d], below = w.getHeightValue(nx, nz);
            if (top - below < 2 || top > 254) continue;
            for (int k = 0, len = Math.min(top - below + 1, 2 + r.nextInt(6)); k < len; k++) {
                int y = top - k;
                if (!w.isAirBlock(nx, y, nz) || !w.getBlock(x, y, z).isOpaqueCube()) break;
                w.setBlock(nx, y, nz, ModBlocks.glowVine, 0, 2);
            }
        }
    }

    /** n tries at reeds (one or two high) on the shore, next to water. */
    static void reeds(World w, Random r, int x0, int z0, int n) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            if (y < 2 || y > 253 || !w.isAirBlock(x, y, z) || !ground(w, x, y - 1, z)) continue;
            boolean water = false;
            for (int d = 0; d < 4 && !water; d++) water = w.getBlock(x + DX[d], y - 1, z + DZ[d]) == Blocks.water;
            if (!water) continue;
            w.setBlock(x, y, z, ModBlocks.moonReeds, 0, 2);
            if (r.nextBoolean() && w.isAirBlock(x, y + 1, z)) w.setBlock(x, y + 1, z, ModBlocks.moonReeds, 0, 2);
        }
    }

    /** n tries at a floating pad on still water with air above. */
    static void pads(World w, Random r, int x0, int z0, int n) {
        for (int i = 0; i < n; i++) {
            int x = x0 + r.nextInt(16), z = z0 + r.nextInt(16), y = w.getHeightValue(x, z);
            if (y > 1 && y < 255 && w.isAirBlock(x, y, z) && w.getBlock(x, y - 1, z) == Blocks.water && w.getBlockMetadata(x, y - 1, z) == 0) {
                w.setBlock(x, y, z, ModBlocks.floatingPad, 0, 2);
            }
        }
    }
}
