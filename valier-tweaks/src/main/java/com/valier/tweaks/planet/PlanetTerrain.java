package com.valier.tweaks.planet;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;

import com.valier.tweaks.moon.MoonNoise;

/**
 * 2.9.0: a planet's ground, made into the chunk arrays as the living Moon's is (see
 * {@link com.valier.tweaks.moon.ValierMoonChunkProvider}): the planet's rock up to a height map blended between the
 * biomes (hills, ridged and shield mountains, dunes, grooves, canyons, basins, mesa terraces and craters with rims),
 * then the biome's top block over three blocks of the planet's dirt. Everything under the top 4 blocks stays the
 * planet's rock, the only rock GregTech's ores there replace. A wet biome's low ground fills with packed ice (Mars) or
 * still water (Deimos) up to the planet's water line. Skyrock islands (Mars) and Shattered Halo rings (Phobos) are
 * drawn here too, each chunk its own part, from seeds of fixed cells, so they join across chunk edges.
 */
public final class PlanetTerrain {

    private final Planet planet;
    private final World world;
    final long seed;
    private final WorldChunkManager manager;
    private final MoonNoise rolling, ridge, canyonNoise, canyonDepth, warp, basinNoise, patches, domes;
    private final Random rand = new Random();

    private int hx = Integer.MIN_VALUE, hz = Integer.MIN_VALUE;
    final int[] height = new int[256];
    private final double[] craterDelta = new double[256], field = new double[256], wet = new double[256], groove = new double[256];
    final double[] canyonCut = new double[256];
    BiomeGenBase[] columns = new BiomeGenBase[256];
    private BiomeGenBase[] coarse = new BiomeGenBase[81];
    private static final int PARAMS = 12;
    private final double[][] node = new double[PARAMS][25];
    private final double[] v = new double[PARAMS];

    PlanetTerrain(World world, long seed, Planet planet) {
        this.world = world;
        this.seed = seed;
        this.planet = planet;
        WorldChunkManager m = world.getWorldChunkManager();
        this.manager = m instanceof PlanetBiomeMap && ((PlanetBiomeMap) m).planet == planet ? m : PlanetBiomes.map(world, planet);
        Random r = new Random(seed ^ planet.salt ^ 0x504C414E4554L);
        rolling = new MoonNoise(r.nextLong());
        ridge = new MoonNoise(r.nextLong());
        canyonNoise = new MoonNoise(r.nextLong());
        canyonDepth = new MoonNoise(r.nextLong());
        warp = new MoonNoise(r.nextLong());
        basinNoise = new MoonNoise(r.nextLong());
        patches = new MoonNoise(r.nextLong());
        domes = new MoonNoise(r.nextLong());
    }

    WorldChunkManager manager() {
        return manager;
    }

    private static int index(int x, int y, int z) {
        return (x * 16 + z) * 256 + y;
    }

    PlanetBiome biomeAt(int c) {
        BiomeGenBase g = columns[(c % 16) * 16 + c / 16]; // columns are z * 16 + x; c is x * 16 + z
        return g instanceof PlanetBiome ? (PlanetBiome) g : planet.fallback;
    }

    /** The planet's rock up to the ground. */
    void rock(int cx, int cz, Block[] ids, byte[] meta) {
        heights(cx, cz);
        byte m = (byte) planet.rockMeta;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int h = height[x * 16 + z];
            for (int y = 0; y <= h; y++) {
                ids[index(x, y, z)] = planet.rock;
                meta[index(x, y, z)] = m;
            }
        }
    }

    private static final int[] BANDS = { 1, 14, 1, 12, 4, 1, 0, 14, 12, 1, 4, 8 };

    /** Bedrock, the biome's top block over three of dirt, ice or water in wet low ground, then islands and rings. */
    void surface(int cx, int cz, Block[] ids, byte[] meta) {
        heights(cx, cz);
        rand.setSeed(cx * 341873128712L + cz * 132897987541L ^ seed);
        int x0 = cx << 4, z0 = cz << 4;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int c = x * 16 + z, top = height[c];
            PlanetBiome b = biomeAt(c);
            Block topBlock = b.top != null ? b.top : planet.turf, fill = planet.dirt;
            int topMeta = b.top != null ? b.topMeta : planet.turfMeta, fillMeta = planet.dirtMeta;
            double patch = patches.fbm((x0 + x) / 24.0, (z0 + z) / 24.0, 2);
            switch (b.life) {
                case RUST_DUNES:
                    topBlock = fill = Blocks.sand;
                    topMeta = fillMeta = 1; // red sand
                    break;
                case OCHRE_MESAS:
                    topBlock = fill = Blocks.stained_hardened_clay;
                    topMeta = -1; // banded by height, below
                    break;
                case OLYMPUS:
                    if (top >= 140 || top >= 120 && patch > 0.1) {
                        topBlock = PlanetBlocks.volcanicCrust;
                        topMeta = 0;
                    }
                    break;
                case BLOODGLASS:
                    if (patch > 0.15) {
                        topBlock = PlanetBlocks.volcanicCrust;
                        topMeta = 0;
                    } else {
                        topBlock = planet.dirt;
                        topMeta = planet.dirtMeta;
                    }
                    break;
                case DUST_BASINS:
                    if (canyonCut[c] > 0.2) { // dry riverbeds: bare dust
                        topBlock = planet.dirt;
                        topMeta = planet.dirtMeta;
                    }
                    break;
                case GROOVE_PLAINS:
                    if (groove[c] < 0.35) { // rust-grass only in the furrows
                        topBlock = planet.turf;
                        topMeta = planet.turfMeta;
                    }
                    break;
                case RUBBLE:
                    if (patch > 0.25) {
                        topBlock = planet.turf;
                        topMeta = planet.turfMeta;
                    }
                    break;
                default:
            }
            for (int y = top; y >= top - 3 && y > 0; y--) {
                boolean isTop = y == top;
                Block bl = isTop ? topBlock : fill;
                int m = isTop ? topMeta : fillMeta;
                if (topMeta == -1) m = BANDS[Math.floorMod(y / 3 + (int) (patch * 3), BANDS.length)];
                if (b.life == PlanetBiome.Life.RIVERBEDS && !isTop && canyonCut[c] > 0.05 && patch > 0.3) {
                    bl = PlanetBlocks.fossilStone; // fossils in the banks
                    m = 0;
                }
                ids[index(x, y, z)] = bl;
                meta[index(x, y, z)] = (byte) m;
            }
            int bedrock = rand.nextInt(5);
            for (int y = 0; y <= bedrock; y++) {
                ids[index(x, y, z)] = Blocks.bedrock;
                meta[index(x, y, z)] = 0;
            }
            if (wet[c] >= 0.5 && top < planet.waterTop) {
                Block w = planet.wetBlock;
                for (int y = top + 1; y <= planet.waterTop; y++) {
                    ids[index(x, y, z)] = w;
                    meta[index(x, y, z)] = 0;
                }
            }
        }
        if (planet.islands != null) islands(cx, cz, ids, meta);
        if (planet == Planet.PHOBOS) halos(cx, cz, ids, meta);
    }

    // ---- floating things --------------------------------------------------------------------------------------------

    private boolean cellIs(int px, int pz, PlanetBiome.Life life) {
        BiomeGenBase g = manager.getBiomeGenAt(px, pz);
        return g instanceof PlanetBiome && ((PlanetBiome) g).life == life;
    }

    /** Skyrock Spires (Mars), Floating Lodestones (Ganymede, 2.10.0): rock islands over the chasm, one chance per 32-block cell. */
    private void islands(int cx, int cz, Block[] ids, byte[] meta) {
        int x0 = cx << 4, z0 = cz << 4, gx0 = Math.floorDiv(x0, 32), gz0 = Math.floorDiv(z0, 32);
        Random r = new Random();
        for (int gx = gx0 - 1; gx <= gx0 + 1; gx++) for (int gz = gz0 - 1; gz <= gz0 + 1; gz++) {
            r.setSeed(gx * 341873128712L + gz * 132897987541L ^ seed ^ 0x534B59L);
            if (r.nextInt(10) >= 7) continue;
            double px = gx * 32 + 4 + r.nextDouble() * 24, pz = gz * 32 + 4 + r.nextDouble() * 24;
            if (!cellIs((int) px, (int) pz, planet.islands)) continue;
            double rad = 5 + r.nextDouble() * 7;
            int py = 112 + r.nextInt(40);
            long s = r.nextLong();
            island(x0, z0, px, py, pz, rad, s, ids, meta);
        }
    }

    private void island(int x0, int z0, double px, int py, double pz, double rad, long s, Block[] ids, byte[] meta) {
        if (px + rad < x0 || px - rad > x0 + 16 || pz + rad < z0 || pz - rad > z0 + 16) return;
        MoonNoise n = new MoonNoise(s);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            double dx = x0 + x - px, dz = z0 + z - pz;
            double d = Math.sqrt(dx * dx + dz * dz) / (rad * (0.85 + 0.25 * n.noise(dx / 6, dz / 6)));
            if (d >= 1) continue;
            int top = py + (int) Math.round((1 - d * d) * 2 + n.noise(dx / 4 + 9, dz / 4) * 1.5);
            int bottom = py - (int) Math.round((1 - d) * rad * 1.3 * (0.8 + 0.4 * Math.abs(n.noise(dx / 3, dz / 3 + 5))));
            for (int y = Math.max(1, bottom); y <= Math.min(250, top); y++) {
                int i = index(x, y, z);
                if (ids[i] != null && ids[i] != Blocks.air) continue;
                Block body = planet.islandBody != null ? planet.islandBody : planet.rock;
                ids[i] = y == top ? planet.islandTop : y >= top - 2 && planet.islandBody == null ? planet.dirt : body;
                meta[i] = (byte) (y == top ? planet.islandTopMeta : y >= top - 2 && planet.islandBody == null ? planet.dirtMeta
                    : planet.islandBody != null ? planet.islandBodyMeta : planet.rockMeta);
            }
        }
    }

    /** Shattered Halo: broken, tilted rings of halo stone over the crater, one set per 64-block cell. */
    private void halos(int cx, int cz, Block[] ids, byte[] meta) {
        int x0 = cx << 4, z0 = cz << 4, gx0 = Math.floorDiv(x0, 64), gz0 = Math.floorDiv(z0, 64);
        Random r = new Random();
        for (int gx = gx0 - 1; gx <= gx0 + 1; gx++) for (int gz = gz0 - 1; gz <= gz0 + 1; gz++) {
            int[] m = haloMiddle(gx, gz, r);
            if (m == null) continue;
            int rings = 2 + r.nextInt(2);
            for (int k = 0; k < rings; k++) {
                double rad = 9 + k * 5 + r.nextDouble() * 3, tilt = (r.nextDouble() - 0.5) * 0.9, dir = r.nextDouble() * Math.PI * 2;
                int cy = m[1] + 4 + k * 3;
                ring(x0, z0, m[0], cy, m[2], rad, tilt, dir, r.nextLong(), ids, meta);
            }
        }
    }

    /** A halo set's middle (x, y, z) in a 64-block cell, or null if the cell has none; r is left seeded for its rings. */
    int[] haloMiddle(int gx, int gz, Random r) {
        r.setSeed(gx * 341873128712L + gz * 132897987541L ^ seed ^ 0x48414C4FL);
        int px = gx * 64 + 20 + r.nextInt(24), pz = gz * 64 + 20 + r.nextInt(24);
        if (!cellIs(px, pz, PlanetBiome.Life.SHATTERED_HALO)) return null;
        return new int[] { px, 104 + r.nextInt(16), pz };
    }

    private void ring(int x0, int z0, int px, int cy, int pz, double rad, double tilt, double dir, long s, Block[] ids, byte[] meta) {
        if (px + rad + 2 < x0 || px - rad - 2 > x0 + 16 || pz + rad + 2 < z0 || pz - rad - 2 > z0 + 16) return;
        MoonNoise n = new MoonNoise(s);
        double cd = Math.cos(dir), sd = Math.sin(dir);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            double dx = x0 + x - px, dz = z0 + z - pz, d = Math.sqrt(dx * dx + dz * dz);
            if (Math.abs(d - rad) > 1.1) continue;
            double a = Math.atan2(dz, dx);
            if (n.noise(Math.cos(a) * 2.5, Math.sin(a) * 2.5) > 0.22) continue; // broken gaps
            int y = cy + (int) Math.round(tilt * (dx * cd + dz * sd));
            for (int t = 0; t < 2; t++) {
                int i = index(x, y + t, z);
                if (y + t < 1 || y + t > 250 || ids[i] != null && ids[i] != Blocks.air) continue;
                if (t == 1 && n.noise(dx / 3, dz / 3) < 0) continue;
                ids[i] = PlanetBlocks.haloStone;
                meta[i] = 0;
            }
        }
    }

    // ---- the height map ---------------------------------------------------------------------------------------------

    /** The chunk's ground heights (index x * 16 + z), before caves; for the self-test. */
    public int[] groundHeights(int cx, int cz) {
        hx = Integer.MIN_VALUE;
        heights(cx, cz);
        int[] out = height.clone();
        hx = Integer.MIN_VALUE;
        return out;
    }

    void heights(int cx, int cz) {
        if (cx == hx && cz == hz) return;
        hx = cx;
        hz = cz;
        int x0 = cx << 4, z0 = cz << 4;
        columns = manager.loadBlockGeneratorData(columns, x0, z0, 16, 16);
        coarse = manager.getBiomesForGeneration(coarse, (cx << 2) - 2, (cz << 2) - 2, 9, 9);
        for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
            double wsum = 0;
            java.util.Arrays.fill(v, 0);
            for (int di = -2; di <= 2; di++) for (int dj = -2; dj <= 2; dj++) {
                BiomeGenBase g = coarse[(i + 2 + di) + (j + 2 + dj) * 9];
                PlanetBiome b = g instanceof PlanetBiome ? (PlanetBiome) g : planet.fallback;
                double w = 10 / Math.sqrt(di * di + dj * dj + 0.2);
                wsum += w;
                v[0] += b.base * w;
                v[1] += b.hills * w;
                v[2] += b.peaks * w;
                v[3] += b.dome * w;
                v[4] += b.dunes * w;
                v[5] += b.grooves * w;
                v[6] += b.canyon * w;
                v[7] += b.canyonWidth * w;
                v[8] += b.basin * w;
                v[9] += (b.terrace > 0 ? 1 : 0) * w;
                v[10] += b.wet * w;
                v[11] += 0;
            }
            for (int p = 0; p < PARAMS; p++) node[p][i * 5 + j] = v[p] / wsum;
        }
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            double fx = x / 4.0, fz = z / 4.0;
            int ix = Math.min(3, (int) fx), iz = Math.min(3, (int) fz);
            double tx = fx - ix, tz = fz - iz;
            double base = lerp(0, ix, iz, tx, tz), hills = lerp(1, ix, iz, tx, tz), peaks = lerp(2, ix, iz, tx, tz);
            double dome = lerp(3, ix, iz, tx, tz), dunes = lerp(4, ix, iz, tx, tz), grooves = lerp(5, ix, iz, tx, tz);
            double canyon = lerp(6, ix, iz, tx, tz), width = lerp(7, ix, iz, tx, tz), basin = lerp(8, ix, iz, tx, tz);
            double terrace = lerp(9, ix, iz, tx, tz);
            int c = x * 16 + z;
            wet[c] = lerp(10, ix, iz, tx, tz);
            double X = x0 + x, Z = z0 + z;
            double h = base + hills * rolling.fbm(X / 160, Z / 160, 3);
            if (peaks > 0.5) {
                double r = Math.max(0, (ridge.ridged(X / 240, Z / 240, 3) - 0.3) / 0.7);
                h += peaks * Math.pow(r, 1.6);
            }
            if (dome > 0.5) { // broad shield volcanoes
                double d = Math.max(0, Math.min(1, (domes.fbm(X / 560, Z / 560, 2) + 0.2) / 0.75));
                h += dome * d * d * (3 - 2 * d);
            }
            if (dunes > 0.1) {
                double u = (X * 0.83 + Z * 0.55) / 9 + 2.2 * warp.noise(X / 90, Z / 90), s = 1 - Math.abs(Math.sin(u));
                h += dunes * s * s * (0.6 + 0.4 * rolling.noise(X / 200 + 7, Z / 200));
            }
            groove[c] = 0;
            if (grooves > 0.1) {
                double u = (X * 0.31 - Z * 0.95) / 5 + 1.2 * warp.noise(X / 140 + 20, Z / 140), g = Math.pow(Math.max(0, Math.cos(u)), 6);
                groove[c] = g;
                h -= grooves * g;
            }
            canyonCut[c] = 0;
            if (canyon > 0.5) {
                double wx = X + 40 * warp.noise(X / 120, Z / 120), wz = Z + 40 * warp.noise(Z / 120 + 50, X / 120 + 50);
                double a = Math.abs(canyonNoise.noise(wx / 420, wz / 420)), w = Math.max(0.01, width);
                if (a < w) {
                    double t = Math.min(1, (1 - a / w) * 1.8);
                    t = t * t * (3 - 2 * t);
                    canyonCut[c] = t;
                    h -= canyon * (0.7 + 0.3 * (0.5 + 0.5 * canyonDepth.noise(X / 600, Z / 600))) * t;
                }
            }
            if (basin > 0.5) {
                double t = Math.min(1, Math.max(0, (basinNoise.fbm(X / 180, Z / 180, 2) + 0.1) / 0.5));
                h -= basin * t * t * (3 - 2 * t);
            }
            if (terrace > 0.05) { // mesa steps: flat tops, steep risers
                double q = h / 7, f = q - Math.floor(q), s = Math.max(0, Math.min(1, (f - 0.7) / 0.3));
                h = h + terrace * ((Math.floor(q) + s * s * (3 - 2 * s)) * 7 - h);
            }
            field[c] = h;
            craterDelta[c] = 0;
        }
        craters(cx, cz);
        for (int c = 0; c < 256; c++) height[c] = (int) Math.max(planet.floor, Math.min(230, field[c] + craterDelta[c]));
    }

    private double lerp(int p, int ix, int iz, double tx, double tz) {
        double[] a = node[p];
        double u = a[ix * 5 + iz] + (a[(ix + 1) * 5 + iz] - a[ix * 5 + iz]) * tx;
        double w = a[ix * 5 + iz + 1] + (a[(ix + 1) * 5 + iz + 1] - a[ix * 5 + iz + 1]) * tx;
        return u + (w - u) * tz;
    }

    /** Craters from every chunk cell within 3 chunks, as the Moon's: a parabolic bowl with a raised rim. */
    private void craters(int cx, int cz) {
        int x0 = cx << 4, z0 = cz << 4;
        Random r = new Random();
        for (int gx = cx - 3; gx <= cx + 3; gx++) for (int gz = cz - 3; gz <= cz + 3; gz++) {
            r.setSeed(gx * 341873128712L + gz * 132897987541L ^ seed ^ planet.salt ^ 0x6372617465724CL);
            BiomeGenBase g = manager.getBiomeGenAt((gx << 4) + 8, (gz << 4) + 8);
            PlanetBiome b = g instanceof PlanetBiome ? (PlanetBiome) g : planet.fallback;
            double expect = 0.35 * b.craters;
            int count = (int) expect + (r.nextDouble() < expect - (int) expect ? 1 : 0);
            for (int k = 0; k < count; k++) {
                double px = (gx << 4) + r.nextDouble() * 16, pz = (gz << 4) + r.nextDouble() * 16, u = r.nextDouble();
                double radius = u < 0.75 ? 3 + r.nextDouble() * 6 : u < 0.95 ? 9 + r.nextDouble() * 10 : 20 + r.nextDouble() * 22;
                radius = Math.min(46, radius * b.craterSize);
                double depth = Math.max(2, radius * 0.32 * b.craterDepth), rim = depth * 0.3 * b.rim, reach = radius * 1.45;
                if (px + reach < x0 || px - reach > x0 + 16 || pz + reach < z0 || pz - reach > z0 + 16) continue;
                for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                    double dx = x0 + x - px, dz = z0 + z - pz, d = Math.sqrt(dx * dx + dz * dz) / radius;
                    if (d >= 1.45) continue;
                    double e = (d - 1) / 0.2;
                    craterDelta[x * 16 + z] += (d < 1 ? -depth * (1 - d * d) : 0) + rim * Math.exp(-e * e);
                }
            }
        }
    }
}
