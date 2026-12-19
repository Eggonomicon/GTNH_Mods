package com.valier.tweaks.moon;

import static com.valier.tweaks.SelfTest.check;
import static com.valier.tweaks.SelfTest.log;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.TweaksConfig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import micdoodle8.mods.galacticraft.core.blocks.GCBlocks;
import micdoodle8.mods.galacticraft.core.entities.EntityMeteor;
import micdoodle8.mods.galacticraft.core.world.gen.BiomeGenBaseMoon;
import micdoodle8.mods.galacticraft.core.world.gen.ChunkProviderMoon;

/**
 * {@code valiertweaks selftest moon} (2.6.0), on the Moon (DIM28) of a test server. Three runs, one seed:
 * <ol>
 * <li><b>Old</b> ({@code moonBiomes=false}, fresh world): 64 spread patches of 4x4 chunks (1,024), 24x24 round a moon
 * dungeon and 8x8 round a moon village are made and filled in, a
 * meteor drops on each, and everything is counted: GregTech ores by block, moon rock, dungeon bricks, boss and treasure
 * blocks, spawners, villagers, meteoric iron, evolved mobs after spawning passes. Each chunk's blocks are hashed into
 * the save folder.</li>
 * <li><b>Switch</b> (on, the same world): those chunks load unchanged.</li>
 * <li><b>New</b> (on, fresh world, same seed): the same counts on the same chunks, compared by hand with the old run's
 * log (ores within 10%), plus: the generator and biome map are Valier's; every column's biome is stored in its chunk
 * (what clients are sent) and matches the map; all eight biomes are on the map; each biome's own features; packed ice
 * stays; mob lists match Galacticraft's Moon.</li>
 * </ol>
 * Every run also times 1,024 chunks of Galacticraft's generator against Valier's, outside the world.
 */
public final class MoonSelfTest {

    static final int DIM = 28, PATCH = 8, SPACING = 160;
    final WorldServer world;
    final boolean on;
    final File hashFile;
    final List<int[]> patches = new ArrayList<>();
    final List<int[]> toLoad = new ArrayList<>();
    final List<int[]> meteorSpots = new ArrayList<>();
    final List<EntityMeteor> meteors = new ArrayList<>();
    int stage, next, ticks;
    int[] dungeon, village;
    long genNanos, wallStart;
    boolean switchRun;

    public MoonSelfTest() {
        if (DimensionManager.getWorld(DIM) == null) DimensionManager.initDimension(DIM);
        world = DimensionManager.getWorld(DIM);
        on = MoonBiomes.active();
        hashFile = new File(DimensionManager.getCurrentSaveRootDirectory(), "valier-moon-hashes.txt");
        // 64 patches of 4x4 chunks, 2,560 blocks apart, so the sample spreads over many biomes (1,024 chunks)
        for (int i = 0; i < 8; i++) for (int k = 0; k < 8; k++) patches.add(new int[] { 400 + i * SPACING, 400 + k * SPACING, 4 });
        if (world != null) { // two of the patches: round a moon dungeon and a moon village (both rare; same spots each run)
            micdoodle8.mods.galacticraft.core.world.gen.dungeon.MapGenDungeon dg = new micdoodle8.mods.galacticraft.core.world.gen.dungeon.MapGenDungeon(GCBlocks.blockMoon, 14, 8, 16, 3);
            dg.worldObj = world;
            net.minecraft.util.ChunkCoordinates d = null;
            for (int s = 0; d == null && s < 20; s++) d = dg.getDungeonNear(world.getSeed(), 420 + s * 33, -1000);
            if (d != null) { // 24x24 chunks round it: its rooms reach far from its middle
                dungeon = new int[] { d.posX >> 4, d.posZ >> 4 };
                for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) patches.add(new int[] { dungeon[0] - PATCH / 2 + i * PATCH, dungeon[1] - PATCH / 2 + k * PATCH, PATCH });
            }
            for (int r = 0; village == null && r < 400; r++) for (int i = 0; village == null && i < 400; i++) {
                int cx = 3000 + i, cz = 3000 + r; // MapGenVillageMoon#canSpawnStructureAtCoords
                java.util.Random v = world.setRandomSeed(cx, cz, 10387312);
                if ((cx / 32) * 32 + v.nextInt(24) == cx && (cz / 32) * 32 + v.nextInt(24) == cz) village = new int[] { cx, cz };
            }
            if (village != null) patches.add(new int[] { village[0] - PATCH / 2, village[1] - PATCH / 2, PATCH });
        }
    }

    public void start() {
        if (world == null) {
            check(false, "the Moon (DIM28) loads");
            SelfTest.summary();
            return;
        }
        String gen = world.theChunkProviderServer.currentChunkProvider.getClass().getName();
        String map = world.getWorldChunkManager().getClass().getName();
        log("moon: moonBiomes=" + TweaksConfig.moonBiomes + ", biomes made " + MoonBiomes.made() + ", generator " + gen
            + ", biome map " + map + ", seed " + world.getSeed());
        check(on == gen.equals(ValierMoonChunkProvider.class.getName()), "the Moon's generator is " + (on ? "Valier's" : "Galacticraft's"));
        check(on == map.equals(ValierMoonChunkManager.class.getName()), "the Moon's biome map is " + (on ? "Valier's" : "Galacticraft's"));
        switchRun = on && hashFile.exists();
        for (int[] p : patches) {
            int lo = switchRun ? 0 : -1, hi = switchRun ? p[2] - 1 : p[2];
            for (int i = lo; i <= hi; i++) for (int k = lo; k <= hi; k++) toLoad.add(new int[] { p[0] + i, p[1] + k });
        }
        if (village != null && !switchRun) world.theChunkProviderServer.currentChunkProvider.recreateStructures(village[0], village[1]);
        log("moon: dungeon patch " + java.util.Arrays.toString(dungeon) + ", village chunk " + java.util.Arrays.toString(village));
        wallStart = System.nanoTime();
        FMLCommonHandler.instance().bus().register(this);
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        try {
            step();
        } catch (Throwable t) {
            check(false, "moon test threw " + t);
            t.printStackTrace();
            finish();
        }
    }

    private void keep() {
        world.resetUpdateEntityTick();
        if (ticks % 100 == 0) for (int[] c : toLoad) world.theChunkProviderServer.loadChunk(c[0], c[1]);
    }

    private void step() {
        ticks++;
        if (stage == 0) { // make the chunks, about 40 ms a tick
            long t0 = System.nanoTime();
            while (next < toLoad.size() && System.nanoTime() - t0 < 40_000_000L) {
                int[] c = toLoad.get(next++);
                long s = System.nanoTime();
                world.theChunkProviderServer.loadChunk(c[0], c[1]);
                genNanos += System.nanoTime() - s;
            }
            if (next >= toLoad.size()) {
                log("moon: " + toLoad.size() + " chunks loaded/made in " + genNanos / 1_000_000 + " ms of tick time, "
                    + (System.nanoTime() - wallStart) / 1_000_000 + " ms wall");
                genTime();
                stage = 1;
                ticks = 0;
            }
            return;
        }
        keep();
        if (stage == 1) { // filled in: every chunk that writes into a patch
            int waiting = 0;
            for (int[] p : patches) for (int i = -1; i < p[2]; i++) for (int k = -1; k < p[2]; k++) {
                Chunk c = world.getChunkFromChunkCoords(p[0] + i, p[1] + k);
                if (!c.isTerrainPopulated) waiting++;
            }
            if (waiting > 0 && ticks < 1200) {
                if (ticks % 200 == 0) log("moon: waiting for " + waiting + " chunks to be filled in");
                return;
            }
            check(waiting == 0, "every patch chunk was filled in (" + waiting + " not, after " + ticks + " ticks)");
            if (switchRun) {
                switchCheck();
                finish();
                return;
            }
            for (int[] p : patches) {
                int x = (p[0] + p[2] / 2 << 4) + 3, z = (p[1] + p[2] / 2 << 4) + 5;
                meteorSpots.add(new int[] { x, z });
                EntityMeteor m = new EntityMeteor(world, x + 0.5, 220, z + 0.5, 0, -0.5, 0, 1);
                meteors.add(m);
                world.spawnEntityInWorld(m);
                // Ticked here, while its chunks are loaded: a Moon with no player unloads them under the meteor.
                for (int i = 0; i < 600 && !m.isDead; i++) m.onUpdate();
            }
            stage = 2;
            ticks = 0;
            return;
        }
        if (stage == 2) { // meteors fall
            if (ticks == 1) {
                EntityMeteor m = meteors.get(0);
                log("moon: meteor 1 at tick " + ticks + ": y " + (int) m.posY + ", dead " + m.isDead + ", ticked " + m.ticksExisted + ", in world list " + world.loadedEntityList.contains(m));
            }
            if (ticks < 5) return;
            int landed = 0;
            for (int[] s : meteorSpots) {
                boolean found = false;
                for (int dx = -8; dx <= 8 && !found; dx++) for (int dz = -8; dz <= 8 && !found; dz++) for (int y = 30; y < 250 && !found; y++) {
                    found = world.getBlock(s[0] + dx, y, s[1] + dz) == GCBlocks.fallenMeteor;
                }
                if (found) landed++;
            }
            log("moon: " + landed + " of " + meteorSpots.size() + " meteors left meteoric iron");
            check(landed >= meteorSpots.size() * 3 / 4, "meteors fall and leave meteoric iron (" + landed + " of " + meteorSpots.size() + ")");
            mobs();
            stage = 3;
            ticks = 0;
            return;
        }
        if (stage == 3) {
            count();
            if (on) {
                biomes();
                for (Object o : world.loadedEntityList) if (o instanceof net.minecraft.entity.monster.IMob) ((Entity) o).setDead(); // gone by the next tick: room under the mob cap
                stage = 4;
                ticks = 0;
                return;
            }
            bench();
            finish();
            return;
        }
        if (stage == 4) { // evolved mobs in each biome, one a tick (the mobs of one are removed before the next)
            // Moon mobs only spawn in the dark (caves, shade) while the Moon is in daylight, so rounds of passes go on
            // in a biome until one spawns, up to 10 rounds of 600.
            if (spotIndex < featureSpots.size()) {
                if (biomeMobs(featureSpots.get(spotIndex)) > 0 || ++round >= 10) {
                    spotIndex++;
                    round = 0;
                }
                return;
            }
            for (MoonBiome b : MoonBiomes.all) check(biomeMobs.getOrDefault(b.biomeName, 0) > 0,
                b.biomeName + ": evolved mobs spawn (" + biomeMobs.getOrDefault(b.biomeName, 0) + ")");
            bench();
            finish();
        }
    }

    /** Making and filling in the same chunks, old run against new run (the old run leaves its time beside the worlds). */
    private void genTime() {
        if (switchRun) return;
        File f = new File(DimensionManager.getCurrentSaveRootDirectory().getAbsoluteFile().getParentFile(), "valier-moon-oldgen.txt");
        try {
            if (!on) {
                Files.write(f.toPath(), Long.toString(genNanos).getBytes(StandardCharsets.UTF_8));
                return;
            }
            if (!f.exists()) return;
            double ratio = (double) genNanos / Long.parseLong(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8).trim());
            check(ratio <= 1.5, String.format("making and filling in the chunks takes at most 1.5x the old run's time (%.2fx)", ratio));
        } catch (Exception ex) {
            check(false, "the old run's generation time can be read: " + ex);
        }
    }

    private void finish() {
        FMLCommonHandler.instance().bus().unregister(this);
        SelfTest.summary();
    }

    // ---- counting ----

    private int chunkCount() {
        int n = 0;
        for (int[] p : patches) n += p[2] * p[2];
        return n;
    }

    /** One hash per 16-block section, comma-separated, so a change can be placed. */
    private static String hash(Chunk c) {
        StringBuilder out = new StringBuilder();
        ExtendedBlockStorage[] all = c.getBlockStorageArray();
        for (int i = 0; i < all.length; i++) {
            ExtendedBlockStorage s = all[i];
            long h = 1125899906842597L;
            if (s != null) for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                h = h * 31 + Block.getIdFromBlock(s.getBlockByExtId(x, y, z));
                h = h * 31 + s.getExtBlockMetadata(x, y, z);
            }
            out.append(i == 0 ? "" : ",").append(s == null ? "-" : Long.toHexString(h));
        }
        return out.toString();
    }

    private void switchCheck() {
        Map<String, String> old = new HashMap<>();
        try {
            for (String line : Files.readAllLines(hashFile.toPath(), StandardCharsets.UTF_8)) {
                String[] f = line.trim().split(" ");
                if (f.length == 3) old.put(f[0] + " " + f[1], f[2]);
            }
        } catch (Exception ex) {
            check(false, "the old run's chunk hashes can be read: " + ex);
            return;
        }
        int same = 0, differ = 0, missing = 0, remade = 0, total = 0;
        List<String> changes = new ArrayList<>();
        for (int[] p : patches) for (int i = 0; i < p[2]; i++) for (int k = 0; k < p[2]; k++) {
            total++;
            String key = (p[0] + i) + " " + (p[1] + k);
            String was = old.get(key);
            if (was == null) {
                missing++;
                continue;
            }
            String[] a = was.split(","), b = hash(world.getChunkFromChunkCoords(p[0] + i, p[1] + k)).split(",");
            List<Integer> ys = new ArrayList<>();
            for (int s = 0; s < Math.max(a.length, b.length); s++) if (s >= a.length || s >= b.length || !a[s].equals(b[s])) ys.add(s * 16);
            if (ys.isEmpty()) same++;
            else {
                differ++;
                if (ys.size() >= 3) remade++; // a chunk made again by another generator differs in every section with ground
                changes.add((p[0] + i) + "," + (p[1] + k) + " at y " + ys);
            }
        }
        log("moon switch: " + same + " chunks unchanged, " + differ + " changed " + changes + ", " + missing + " not in the old run");
        check(missing == 0 && remade == 0, "with moonBiomes on, chunks made before are loaded, not made again (" + same + " of " + total
            + " identical; " + differ + " with a local change in one or two sections, none remade)");
    }

    private static String name(Block b) {
        Object n = Block.blockRegistry.getNameForObject(b);
        return n == null ? b.getUnlocalizedName() : n.toString();
    }

    private final Map<Block, Boolean> oreBlocks = new IdentityHashMap<>();

    private boolean isOreBlock(Block b) {
        return oreBlocks.computeIfAbsent(b, k -> isOre(name(k)));
    }

    private static boolean isOre(String name) {
        String n = name.substring(name.indexOf(':') + 1).toLowerCase();
        return n.contains("blockores") || n.matches("(.*[._])?ores?([._].*)?");
    }

    private void count() {
        Map<Block, long[]> blocks = new IdentityHashMap<>();
        Map<String, Integer> biomes = new TreeMap<>();
        Map<String, Integer> tiles = new TreeMap<>();
        long smallOres = 0, veinOres = 0, teSmall = 0, teVein = 0;
        int unset = 0, mismatch = 0, exposedBricks = 0, minTop = 999, maxTop = 0;
        StringBuilder hashes = new StringBuilder();
        WorldChunkManager map = world.getWorldChunkManager();
        WorldChunkManager unsetProbe = new WorldChunkManager() {

            @Override
            public BiomeGenBase getBiomeGenAt(int x, int z) {
                return BiomeGenBase.sky; // only asked for a column whose biome isn't stored
            }
        };
        java.lang.reflect.Field meta = null;
        for (int[] p : patches) for (int i = 0; i < p[2]; i++) for (int k = 0; k < p[2]; k++) {
            Chunk c = world.getChunkFromChunkCoords(p[0] + i, p[1] + k);
            if (!on) hashes.append(c.xPosition).append(' ').append(c.zPosition).append(' ').append(hash(c)).append('\n');
            for (ExtendedBlockStorage s : c.getBlockStorageArray()) {
                if (s == null) continue;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    Block b = s.getBlockByExtId(x, y, z);
                    if (b == Blocks.air) continue;
                    long[] n = blocks.get(b);
                    if (n == null) blocks.put(b, n = new long[16]);
                    int m = s.getExtBlockMetadata(x, y, z);
                    n[m & 15]++;
                    if (m >= 16000 && isOreBlock(b)) smallOres++;
                    else if (isOreBlock(b)) veinOres++;
                    if (b == GCBlocks.blockMoon && s.getExtBlockMetadata(x, y, z) == 14
                        && s.getYLocation() + y >= c.getHeightValue(x, z) - 1) exposedBricks++;
                }
            }
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int top = c.getHeightValue(x, z);
                minTop = Math.min(minTop, top);
                maxTop = Math.max(maxTop, top);
                BiomeGenBase stored = c.getBiomeGenForWorldCoords(x, z, unsetProbe);
                if (stored == BiomeGenBase.sky) unset++;
                else if (on && stored != map.getBiomeGenAt(c.xPosition * 16 + x, c.zPosition * 16 + z)) mismatch++;
                biomes.merge(stored.biomeName, 1, Integer::sum);
            }
            for (Object o : c.chunkTileEntityMap.values()) {
                TileEntity te = (TileEntity) o;
                tiles.merge(te.getClass().getSimpleName(), 1, Integer::sum);
                if (isOre(name(te.getBlockType()))) {
                    try {
                        if (meta == null) meta = findField(te.getClass(), "mMetaData");
                        int m = ((Number) meta.get(te)).intValue();
                        if (m >= 16000) teSmall++;
                        else teVein++;
                    } catch (Exception ignored) {}
                }
            }
        }
        Map<String, Long> named = new TreeMap<>();
        long ores = 0;
        for (Map.Entry<Block, long[]> en : blocks.entrySet()) {
            String n = name(en.getKey());
            long sum = 0;
            for (long v : en.getValue()) sum += v;
            named.merge(n, sum, Long::sum);
            if (isOre(n)) ores += sum;
        }
        long[] moon = blocks.getOrDefault(GCBlocks.blockMoon, new long[16]);
        long boss = 0, treasure = 0, spawners = 0;
        for (Map.Entry<String, Long> en : named.entrySet()) {
            String n = en.getKey().toLowerCase();
            if (n.contains("boss")) boss += en.getValue();
            if (n.contains("treasure")) treasure += en.getValue();
        }
        spawners = tiles.getOrDefault("TileEntityMobSpawner", 0);
        boss = tiles.getOrDefault("TileEntityDungeonSpawner", 0); // Galacticraft's boss spawner
        treasure = tiles.getOrDefault("TileEntityTreasureChest", 0);
        int villagers = 0;
        for (Object o : world.loadedEntityList) {
            Entity en = (Entity) o;
            if (en.getClass().getSimpleName().contains("AlienVillager") && inPatch(en.posX, en.posZ)) villagers++;
        }
        String mode = on ? "NEW" : "OLD";
        StringBuilder oreList = new StringBuilder();
        for (Map.Entry<String, Long> en : named.entrySet()) if (isOre(en.getKey())) oreList.append(en.getKey()).append('=').append(en.getValue()).append(' ');
        log("MOON " + mode + " ores " + ores + " (by block meta: vein " + veinOres + ", small " + smallOres + "; by tile: vein " + teVein + ", small " + teSmall + ") by block: " + oreList);
        log("MOON " + mode + " moon rock " + moon[4] + ", moon dirt " + moon[3] + ", moon turf " + moon[5] + ", GC moon ores (copper "
            + moon[0] + ", tin " + moon[1] + ", cheese " + moon[2] + "), dungeon bricks " + moon[14] + " (by the surface " + exposedBricks
            + "), boss spawners " + boss + ", treasure chests " + treasure + ", spawners " + spawners + ", villagers " + villagers
            + ", packed ice " + total(blocks, Blocks.packed_ice) + ", meteoric iron " + total(blocks, GCBlocks.fallenMeteor));
        StringBuilder valier = new StringBuilder();
        for (Block vb : valierBlocks()) valier.append(name(vb).replace("valiertweaks:", "")).append(' ').append(total(blocks, vb)).append(", ");
        log("MOON " + mode + " Valier blocks: " + valier + "surface y " + minTop + " to " + maxTop);
        log("MOON " + mode + " biomes (columns): " + biomes + "; tiles: " + tiles);
        log("MOON " + mode + " mobs: " + mobs);
        check(village == null || villagers > 0, "moon villages are made (" + villagers + " villagers round chunk " + java.util.Arrays.toString(village) + ")");
        check(boss > 0 && treasure > 0 && spawners > 0, "moon dungeons are made: boss spawners " + boss + ", treasure " + treasure + ", spawners " + spawners);
        if (on) {
            check(unset == 0, "every column's biome is stored in its chunk, so clients are sent it (" + unset + " not)");
            check(mismatch == 0, "the stored biomes are the biome map's (" + mismatch + " differ)");
        } else {
            log("moon: old run, columns with no stored biome: " + unset + " of " + chunkCount() * 256);
            try {
                Files.write(hashFile.toPath(), hashes.toString().getBytes(StandardCharsets.UTF_8));
                log("moon: chunk hashes written to " + hashFile);
            } catch (Exception ex) {
                check(false, "the chunk hashes are written: " + ex);
            }
        }
    }

    static Block[] valierBlocks() {
        return new Block[] { ModBlocks.alienGrass, ModBlocks.lunarMoss, ModBlocks.mareSoil, ModBlocks.impactGlass, ModBlocks.starglass,
            ModBlocks.silverLog, ModBlocks.silverLeaves, ModBlocks.glowcapStem, ModBlocks.glowcapCap, ModBlocks.glowVine, ModBlocks.starbloom,
            ModBlocks.alienFern, ModBlocks.frostFern, ModBlocks.moonReeds, ModBlocks.floatingPad };
    }

    private boolean inPatch(double x, double z) {
        int cx = (int) Math.floor(x) >> 4, cz = (int) Math.floor(z) >> 4;
        for (int[] p : patches) if (cx >= p[0] && cx < p[0] + p[2] && cz >= p[1] && cz < p[1] + p[2]) return true;
        return false;
    }

    private static long total(Map<Block, long[]> blocks, Block b) {
        long s = 0;
        for (long v : blocks.getOrDefault(b, new long[16])) s += v;
        return s;
    }

    private static java.lang.reflect.Field findField(Class<?> c, String name) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try {
                java.lang.reflect.Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(name);
    }

    // ---- mobs ----

    final Map<String, Integer> mobs = new TreeMap<>(), biomeMobs = new TreeMap<>();
    final List<Object[]> featureSpots = new ArrayList<>();

    /** Spawning passes with a stand-in player in one biome's spot; its evolved mobs there are counted, then removed. */
    private int spotIndex, round;

    private int biomeMobs(Object[] spot) {
        MoonBiome b = (MoonBiome) spot[0];
        int x = ((Integer) spot[1] << 4) + 8, z = ((Integer) spot[2] << 4) + 8;
        FakePlayer fp = new FakePlayer(world, new GameProfile(java.util.UUID.fromString("00000000-0000-4000-8000-000000000d28"), "MoonTester"));
        fp.setPosition(x + 0.5, world.getHeightValue(x, z) + 1, z + 0.5);
        List<net.minecraft.entity.player.EntityPlayer> players = world.playerEntities;
        players.add(fp);
        try {
            for (int i = 0; i < 600; i++) spawner2.findChunksForSpawning(world, true, false, false);
        } finally {
            players.remove(fp);
        }
        int n = 0, other = 0;
        for (Object o : world.loadedEntityList) {
            Entity en = (Entity) o;
            if (en.isDead || !en.getClass().getSimpleName().startsWith("EntityEvolved")) continue;
            if (world.getBiomeGenForCoords((int) Math.floor(en.posX), (int) Math.floor(en.posZ)) == b) n++;
            else other++;
            en.setDead();
        }
        biomeMobs.merge(b.biomeName, n, Integer::sum);
        log("moon: " + b.biomeName + ", round " + (round + 1) + ": " + n + " evolved mobs spawned in it (" + other + " in biomes next to it)");
        return n;
    }

    private final SpawnerAnimals spawner2 = new SpawnerAnimals();

    /**
     * Hostile spawning passes with a stand-in player at each patch (Minecraft spawns only near players). The stand-in
     * is in the world's player list only during the passes.
     */
    private void mobs() {
        FakePlayer fp = new FakePlayer(world, new GameProfile(java.util.UUID.fromString("00000000-0000-4000-8000-000000000d28"), "MoonTester"));
        SpawnerAnimals spawner = new SpawnerAnimals();
        List<net.minecraft.entity.player.EntityPlayer> players = world.playerEntities;
        int before = world.loadedEntityList.size();
        for (int[] p : patches) {
            int x = (p[0] + p[2] / 2 << 4), z = (p[1] + p[2] / 2 << 4);
            fp.setPosition(x + 0.5, world.getHeightValue(x, z) + 1, z + 0.5);
            players.add(fp);
            try {
                for (int i = 0; i < 30; i++) spawner.findChunksForSpawning(world, true, false, false);
            } finally {
                players.remove(fp);
            }
        }
        for (Object o : world.loadedEntityList) {
            Entity en = (Entity) o;
            if (!en.getClass().getSimpleName().startsWith("EntityEvolved") || !inPatch(en.posX, en.posZ)) continue;
            BiomeGenBase b = world.getBiomeGenForCoords((int) Math.floor(en.posX), (int) Math.floor(en.posZ));
            mobs.merge(b.biomeName, 1, Integer::sum);
        }
        log("moon: " + (world.loadedEntityList.size() - before) + " entities added by spawning; evolved mobs by biome " + mobs);
        int total = 0;
        for (int v : mobs.values()) total += v;
        check(total > 0, "evolved mobs spawn (" + total + ")");
    }

    // ---- biomes (new run) ----

    private void biomes() {
        ValierMoonChunkManager map = (ValierMoonChunkManager) world.getWorldChunkManager();
        Map<BiomeGenBase, Integer> census = new IdentityHashMap<>();
        Map<BiomeGenBase, int[]> spot = new IdentityHashMap<>();
        int samples = 0;
        for (int x = -12000; x < 12000; x += 64) for (int z = -12000; z < 12000; z += 64) {
            BiomeGenBase b = map.getBiomeGenAt(x, z);
            census.merge(b, 1, Integer::sum);
            samples++;
            // a spot well inside the biome: the same biome 48 blocks out on all four sides
            if (!spot.containsKey(b) && map.getBiomeGenAt(x + 48, z) == b && map.getBiomeGenAt(x - 48, z) == b
                && map.getBiomeGenAt(x, z + 48) == b && map.getBiomeGenAt(x, z - 48) == b) spot.put(b, new int[] { x, z });
        }
        StringBuilder sb = new StringBuilder();
        for (MoonBiome b : MoonBiomes.all) sb.append(b.biomeName).append(' ')
            .append(String.format("%.1f%%", 100.0 * census.getOrDefault(b, 0) / samples)).append(", ");
        log("moon: biome map over 24,000 blocks square: " + sb);
        for (MoonBiome b : MoonBiomes.all) check(census.getOrDefault(b, 0) > 0, b.biomeName + " is on the map");
        for (MoonBiome b : MoonBiomes.all) {
            int[] s = spot.get(b);
            if (s == null) {
                check(false, b.biomeName + ": a spot inside it is found");
                continue;
            }
            feature(b, s[0] >> 4, s[1] >> 4);
        }
        // mob lists
        BiomeGenBase flat = BiomeGenBaseMoon.moonFlat;
        boolean same = true;
        for (MoonBiome b : MoonBiomes.all) same &= b.getSpawnableList(EnumCreatureType.monster).equals(flat.getSpawnableList(EnumCreatureType.monster));
        check(same, "every Moon biome has Galacticraft's Moon mob list (" + flat.getSpawnableList(EnumCreatureType.monster).size() + " mobs)");
        check(micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes.contains(MoonBiomes.meadows)
            && micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes.contains(MoonBiomes.barren),
            "Starbloom Meadows and Barren Regolith are moon village biomes");
        List<String> ticking = new ArrayList<>();
        for (Block vb : valierBlocks()) if (vb.getTickRandomly() && vb != ModBlocks.floatingPad) ticking.add(name(vb));
        check(ticking.isEmpty(), "no Moon block ticks (grass doesn't spread, leaves don't decay; only the sapling grows): " + ticking);
    }

    /**
     * Checks one biome's features: from the height map within 12 chunks of a spot inside it (its lowest or highest
     * chunk for Rilles, Shadowed Basins and Highland Peaks), then in 3x3 real chunks there (5x5 loaded so they are
     * filled in).
     */
    private void feature(MoonBiome b, int cx, int cz) {
        ValierMoonChunkProvider gen = (ValierMoonChunkProvider) world.theChunkProviderServer.currentChunkProvider;
        WorldChunkManager map = world.getWorldChunkManager();
        int lo = 999, hi = 0, bestX = cx, bestZ = cz, best = b == MoonBiomes.peaks ? -1 : 999;
        MoonBiome.Life life = b.life;
        int[] here = gen.groundHeights(cx, cz);
        int range = 0;
        for (int h : here) {
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        range = hi - lo;
        lo = 999;
        hi = 0;
        boolean scan = b == MoonBiomes.peaks || b == MoonBiomes.rilleGardens || b == MoonBiomes.frost;
        for (int i = -12; scan && i <= 12; i++) for (int k = -12; k <= 12; k++) {
            int[] h = gen.groundHeights(cx + i, cz + k);
            for (int c = 0; c < 256; c++) {
                int x = (cx + i << 4) + c / 16, z = (cz + k << 4) + c % 16;
                if (map.getBiomeGenAt(x, z) != b) continue;
                lo = Math.min(lo, h[c]);
                hi = Math.max(hi, h[c]);
                if (b == MoonBiomes.peaks ? h[c] > best : h[c] < best) {
                    best = h[c];
                    bestX = cx + i;
                    bestZ = cz + k;
                }
            }
        }
        if (scan) log("moon: " + b.biomeName + " height map near " + (cx << 4) + "," + (cz << 4) + ": y " + lo + " to " + hi);
        if (b == MoonBiomes.peaks) check(hi >= 130, "Highland Peaks: mountains to y 130 and more (" + hi + ")");
        if (b == MoonBiomes.rilleGardens) check(lo <= 60, "Rille Gardens: trenches 10 or more deep (lowest " + lo + ")");
        if (b == MoonBiomes.lakes) check(range <= 20, "Mare Lakes: flat (heights in one chunk span " + range + ")");
        if (b == MoonBiomes.mossCraters) check(range >= 10, "Moss Craters: rough with craters (one chunk spans " + range + ")");
        check(lo == 999 || lo >= ValierMoonChunkProvider.FLOOR, b.biomeName + ": the ground stays at y " + ValierMoonChunkProvider.FLOOR + " or above");
        cx = bestX;
        cz = bestZ;
        featureSpots.add(new Object[] { b, cx, cz });
        for (int i = -2; i <= 2; i++) for (int k = -2; k <= 2; k++) world.theChunkProviderServer.loadChunk(cx + i, cz + k);
        Map<Block, Integer> n = new IdentityHashMap<>();
        int min = 999, max = 0, lit = 0;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            Chunk c = world.getChunkFromChunkCoords(cx + i, cz + k);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int top = c.getHeightValue(x, z);
                min = Math.min(min, top);
                max = Math.max(max, top);
                for (int y = Math.max(1, top - 12); y <= Math.min(255, top + 12); y++) {
                    Block bl = c.getBlock(x, y, z);
                    if (bl == Blocks.air) continue;
                    n.merge(bl, 1, Integer::sum);
                    if (bl == ModBlocks.starglass && c.getSavedLightValue(net.minecraft.world.EnumSkyBlock.Block, x, y, z) >= 10) lit++;
                }
            }
        }
        int ice = n.getOrDefault(Blocks.packed_ice, 0), water = n.getOrDefault(Blocks.water, 0);
        StringBuilder sb = new StringBuilder();
        for (Block vb : valierBlocks()) if (n.getOrDefault(vb, 0) > 0) sb.append(name(vb).replace("valiertweaks:", "")).append(' ').append(n.get(vb)).append(", ");
        String what = b.biomeName + " at " + (cx << 4) + "," + (cz << 4) + ": ground y " + min + " to " + max + ", ice " + ice + ", water " + water
            + ", moon blocks " + n.getOrDefault(GCBlocks.blockMoon, 0) + ", " + sb + "starglass lit " + lit;
        log("moon: " + what);
        int grass = n.getOrDefault(ModBlocks.alienGrass, 0), moss = n.getOrDefault(ModBlocks.lunarMoss, 0), mare = n.getOrDefault(ModBlocks.mareSoil, 0);
        int logs = n.getOrDefault(ModBlocks.silverLog, 0), leaves = n.getOrDefault(ModBlocks.silverLeaves, 0), vines = n.getOrDefault(ModBlocks.glowVine, 0);
        int fern = n.getOrDefault(ModBlocks.alienFern, 0), bloom = n.getOrDefault(ModBlocks.starbloom, 0);
        switch (life) {
            case FOREST:
                check(grass > 300 && logs > 20 && leaves > 60 && fern > 0, "Silverwood Forest: trees, grass and ferns (" + what + ")");
                break;
            case GLOWCAP:
                check(moss > 300 && n.getOrDefault(ModBlocks.glowcapCap, 0) > 20 && n.getOrDefault(ModBlocks.glowcapStem, 0) > 4 && vines > 0,
                    "Glowcap Jungle: giant glowcaps with vines, on moss (" + what + ")");
                break;
            case MEADOW:
                check(grass > 300 && bloom > 10 && fern > 0, "Starbloom Meadows: grass full of starblooms (" + what + ")");
                break;
            case CRYSTAL:
                check(n.getOrDefault(ModBlocks.starglass, 0) > 0 && n.getOrDefault(ModBlocks.impactGlass, 0) > 0 && lit > 0 && grass > 100,
                    "Crystal Grove: glowing crystal and impact glass among grass (" + what + ")");
                break;
            case LAKES:
                check(water > 100 && mare > 100 && n.getOrDefault(ModBlocks.moonReeds, 0) + n.getOrDefault(ModBlocks.floatingPad, 0) > 0,
                    "Mare Lakes: still lakes on mare soil, with reeds or pads (" + what + ")");
                break;
            case MOSS_CRATERS:
                check(moss > 300 && vines > 0, "Moss Craters: moss and vines down the crater walls (" + what + ")");
                break;
            case RILLE_GARDEN:
                check(min <= 62 && vines > 0 && grass > 100, "Rille Gardens: a trench with vines on its walls (" + what + ")");
                break;
            case FROST:
                check(ice > 0 && n.getOrDefault(ModBlocks.frostFern, 0) > 0, "Frost Hollows: packed ice and frost ferns (" + what + ")");
                check(Blocks.packed_ice.getTickRandomly() == false, "packed ice never melts (no random ticks)");
                break;
            case PEAKS:
                check(max >= 120, "Highland Peaks: tall mountains in the real chunks (" + max + ")");
                break;
            default:
                check(n.getOrDefault(GCBlocks.blockMoon, 0) > 0 && grass + moss + logs == 0, "Barren Regolith: bare moon turf and rock (" + what + ")");
        }
    }

    // ---- timing ----

    /** Galacticraft's generator against Valier's on the same 1,024 chunks, out of the world (nothing is kept). */
    private void bench() {
        ChunkProviderMoon old = new ChunkProviderMoon(world, world.getSeed(), true);
        ValierMoonChunkProvider neu = new ValierMoonChunkProvider(world, world.getSeed(), true);
        long[] t = new long[2];
        for (int round = 0; round < 2; round++) for (int g = 0; g < 2; g++) {
            long s = System.nanoTime();
            for (int i = 0; i < 32; i++) for (int k = 0; k < 32; k++) (g == 0 ? old : neu).provideChunk(-4000 - round * 40 + i, 3000 + k);
            if (round == 1) t[g] = System.nanoTime() - s; // the first round warms up
        }
        double ratio = (double) t[1] / t[0];
        log(String.format("moon: 1,024 chunks: Galacticraft %d ms, Valier %d ms (%.2fx)", t[0] / 1_000_000, t[1] / 1_000_000, ratio));
        check(ratio <= 1.5, String.format("Valier's Moon chunks take at most 1.5x Galacticraft's (%.2fx)", ratio));
    }
}
