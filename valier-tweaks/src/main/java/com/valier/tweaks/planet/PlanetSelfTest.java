package com.valier.tweaks.planet;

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
import java.util.Properties;
import java.util.TreeMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * 2.9.0, {@code valiertweaks selftest planets}: Mars', Phobos' and Deimos' biome terrain, in two runs on fresh worlds:
 * the OLD run (marsBiomes, phobosBiomes and deimosBiomes off) counts the ores, Desh and generation time in 256 chunks
 * of each and writes them to valier-planet-old.txt in the server folder; the NEW run (all on) checks the generators and
 * maps are Valier's, all biomes are on the map at their rates, each biome's ground and features, the rock rule, the
 * stored biomes, mobs, villages and their peoples, the rare biomes' caches, Mars' dungeon and boss, eggs and caverns,
 * and the ores and time against the OLD run (ores within 10%, time within 1.5x).
 */
public final class PlanetSelfTest {

    static final int[] ORE_PATCHES = new int[32]; // 16 patches (x, z in chunks) of 4x4
    static {
        for (int i = 0; i < 16; i++) {
            ORE_PATCHES[i * 2] = 300 + (i % 4) * 160;
            ORE_PATCHES[i * 2 + 1] = -500 + (i / 4) * 160;
        }
    }

    private final List<Runnable> steps = new ArrayList<>();
    private final List<int[]> loads = new ArrayList<>();
    private final File oldFile = new File("valier-planet-old.txt");
    private final Properties old = new Properties(), now = new Properties();
    private boolean on;

    /** 2.11.0: -Dvaliertweaks.planetsOnly, e.g. "band2" or "io,venus", tests fewer worlds. */
    static boolean picked(Planet p) {
        String only = System.getProperty("valiertweaks.planetsOnly", "");
        return only.isEmpty() || (only.equals("band2") ? java.util.Arrays.asList(Planet.BAND2).contains(p)
            : only.equals("band3") ? java.util.Arrays.asList(Planet.BAND3).contains(p)
            : only.equals("amunra") ? java.util.Arrays.asList(Planet.AMUNRA).contains(p) : ("," + only + ",").contains("," + p.key + ","));
    }

    public void start() {
        on = false;
        for (Planet p : Planet.ALL) if (picked(p)) on |= p.active(); // 2.11.0: only the worlds under test
        if (on && oldFile.exists()) try {
            old.load(new java.io.StringReader(new String(Files.readAllBytes(oldFile.toPath()), StandardCharsets.UTF_8)));
        } catch (Exception e) {
            check(false, "the OLD run's numbers can be read: " + e);
        }
        StringBuilder act = new StringBuilder();
        for (Planet p : Planet.ALL) act.append(", ").append(p.title).append(' ').append(p.active());
        log("planets: " + (on ? "NEW" : "OLD") + " run" + act + (on ? ", OLD numbers " + (old.isEmpty() ? "missing" : "read") : ""));
        for (Planet p : Planet.ALL) {
            if (!picked(p)) continue;
            if (!p.made()) {
                check(false, p.title + "'s biomes are made (IDs free)");
                continue;
            }
            if (!DimensionManager.isDimensionRegistered(p.dim)) { // a world this pack doesn't have
                log("planets: " + p.title + " (DIM" + p.dim + ") is not in this pack; skipped");
                continue;
            }
            steps.add(() -> open(p));
            steps.add(() -> ores(p));
            if (p == Planet.CERES) steps.add(this::ceresDungeon);
            if (on && p.active()) {
                steps.add(() -> map(p));
                for (PlanetBiome b : p.all) steps.add(() -> biome(p, b));
                if (p != Planet.ANUBIS) steps.add(() -> village(p)); // 2.13.0: Anubis keeps Amun-Ra's villages
                if (cacheLife(p) != null) steps.add(() -> cache(p));
                if (p == Planet.MARS) steps.add(this::dungeon);
                steps.add(() -> bench(p));
            }
        }
        if (System.getProperty("valiertweaks.planetsOnly", "").isEmpty() && DimensionManager.isDimensionRegistered(30)) steps.add(this::asteroids);
        steps.add(this::finish);
        FMLCommonHandler.instance().bus().register(this);
    }

    private int waitTicks;

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        try {
            if (waitTicks > 0) {
                waitTicks--;
                return;
            }
            if (!loads.isEmpty()) { // chunk loads spread over ticks (populating needs the neighbours)
                for (int n = 0; n < 12 && !loads.isEmpty(); n++) {
                    int[] c = loads.remove(loads.size() - 1);
                    world(c[0]).theChunkProviderServer.loadChunk(c[1], c[2]);
                }
                return;
            }
            if (steps.isEmpty()) return;
            steps.remove(0).run();
        } catch (Throwable t) {
            check(false, "planets test threw " + t);
            t.printStackTrace();
            steps.clear();
            finish();
        }
    }

    private static WorldServer world(int dim) {
        if (DimensionManager.getWorld(dim) == null) DimensionManager.initDimension(dim);
        return DimensionManager.getWorld(dim);
    }

    /** Queues chunk loads: the square cx0..cx1, cz0..cz1 plus a ring, so every chunk in it is populated. */
    private void load(Planet p, int cx0, int cz0, int cx1, int cz1) {
        for (int x = cx0 - 1; x <= cx1 + 1; x++) for (int z = cz0 - 1; z <= cz1 + 1; z++) loads.add(new int[] { p.dim, x, z });
    }

    private void open(Planet p) {
        WorldServer w = world(p.dim);
        if (w == null) {
            check(false, p.title + " (DIM" + p.dim + ") loads");
            return;
        }
        String gen = w.theChunkProviderServer.currentChunkProvider.getClass().getSimpleName(), map = w.getWorldChunkManager().getClass().getName();
        log("planets: " + p.title + " generator " + gen + ", biome map " + map + ", seed " + w.getSeed());
        boolean ourGen = w.theChunkProviderServer.currentChunkProvider.getClass().getName().startsWith("com.valier"), ourMap = map.startsWith("com.valier");
        check(p.active() == ourGen, p.title + "'s generator is " + (p.active() ? "Valier's" : "its own") + " (" + gen + ")");
        check(p.active() == ourMap, p.title + "'s biome map is " + (p.active() ? "Valier's" : "its own"));
        for (int i = 0; i < 16; i++) load(p, ORE_PATCHES[i * 2], ORE_PATCHES[i * 2 + 1], ORE_PATCHES[i * 2] + 3, ORE_PATCHES[i * 2 + 1] + 3);
        genStart = System.nanoTime();
    }

    private long genStart;

    static String name(Block b) {
        Object n = Block.blockRegistry.getNameForObject(b);
        return n == null ? String.valueOf(b) : n.toString();
    }

    static boolean isOre(Block b) {
        String n = name(b), s = n.substring(n.indexOf(':') + 1).toLowerCase();
        return s.contains("blockores") || s.matches("(.*[._])?ores?([._].*)?");
    }

    private void ores(Planet p) {
        long genMs = (System.nanoTime() - genStart) / 1_000_000;
        WorldServer w = world(p.dim);
        long ores = 0, desh = 0, rock = 0, snowOnIce = 0;
        Map<String, Long> byName = new TreeMap<>();
        long[] byY = new long[16], rockY = new long[16], solidY = new long[16]; // 2.13.0: ores by height, 16 blocks a bucket
        Map<String, Long> host = new TreeMap<>(); // and the blocks next to them
        for (int i = 0; i < 16; i++) for (int a = 0; a < 4; a++) for (int b = 0; b < 4; b++) {
            Chunk c = w.getChunkFromChunkCoords(ORE_PATCHES[i * 2] + a, ORE_PATCHES[i * 2 + 1] + b);
            for (ExtendedBlockStorage s : c.getBlockStorageArray()) {
                if (s == null) continue;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    Block bl = s.getBlockByExtId(x, y, z);
                    if (bl == Blocks.air) continue;
                    if (bl.isOpaqueCube()) solidY[s.getYLocation() >> 4]++;
                    if (bl == Blocks.snow_layer) {
                        Block under = w.getBlock((c.xPosition << 4) + x, s.getYLocation() + y - 1, (c.zPosition << 4) + z);
                        if (under == Blocks.ice || under == Blocks.packed_ice) snowOnIce++;
                    }
                    if (bl == p.rock && s.getExtBlockMetadata(x, y, z) == p.rockMeta) {
                        rock++;
                        rockY[s.getYLocation() >> 4]++;
                    }
                    else if (isOre(bl)) {
                        ores++;
                        byY[Math.min(15, s.getYLocation() >> 4)]++;
                        if (x < 15 && !isOre(s.getBlockByExtId(x + 1, y, z))) host.merge(name(s.getBlockByExtId(x + 1, y, z)), 1L, Long::sum);
                        byName.merge(name(bl), 1L, Long::sum);
                        if (bl instanceof gregtech.common.blocks.GTBlockOre
                            && ((gregtech.common.blocks.GTBlockOre) bl).getMaterial(s.getExtBlockMetadata(x, y, z)) == gregtech.api.enums.Materials.Desh) desh++;
                    }
                }
            }
        }
        String k = p.key;
        log("PLANET " + (on ? "NEW " : "OLD ") + p.title + ": ores " + ores + " " + byName + ", Desh ore " + desh + ", rock " + rock + ", 256 chunks made in "
            + genMs + " ms; ores by 16 y " + java.util.Arrays.toString(byY) + ", rock by 16 y " + java.util.Arrays.toString(rockY)
            + ", solid by 16 y " + java.util.Arrays.toString(solidY) + ", beside " + host);
        now.setProperty(k + ".ores", String.valueOf(ores));
        // 2.13.0: a snow layer can't stand on ice; one breaking breaks the next across a sheet (a stack overflow in worldgen)
        if (on) check(snowOnIce == 0, p.title + ": no snow layers on ice (" + snowOnIce + ")");
        now.setProperty(k + ".desh", String.valueOf(desh));
        now.setProperty(k + ".ms", String.valueOf(genMs));
        if (!on) return;
        if (old.getProperty(k + ".ores") == null) {
            check(false, p.title + ": the OLD run's ore count is there");
            return;
        }
        long was = Long.parseLong(old.getProperty(k + ".ores")), wasDesh = Long.parseLong(old.getProperty(k + ".desh"));
        double ratio = was == 0 ? 0 : (double) ores / was;
        check(ratio >= 0.9 && ratio <= 1.1, String.format("%s: GregTech and %s ores within 10%% of before (%d, was %d: %.2fx)", p.title,
            p == Planet.MARS ? "Galacticraft" : p == Planet.ROSS128B || p == Planet.ROSS128BA ? "BartWorks" : "GalaxySpace", ores, was, ratio));
        if (p == Planet.MARS) check(desh > 0 && desh >= wasDesh * 0.8, "Mars: Desh still generates (" + desh + ", was " + wasDesh + ")");
    }

    // ---- the NEW run ------------------------------------------------------------------------------------------------

    private final Map<PlanetBiome, int[]> spots = new HashMap<>();

    /** Biome census at the middles of 80 x 80 first cells (each 4 x 2^size blocks): all biomes are there, the rare ones at their rates. */
    private void map(Planet p) {
        WorldChunkManager m = world(p.dim).getWorldChunkManager();
        Map<BiomeGenBase, Integer> census = new IdentityHashMap<>();
        int total = 0, cell = 4 << Math.max(1, p.size);
        for (int gx = -40; gx < 40; gx++) for (int gz = -40; gz < 40; gz++) {
            int x = gx * cell + cell / 2, z = gz * cell + cell / 2;
            BiomeGenBase b = m.getBiomesForGeneration(null, x >> 2, z >> 2, 1, 1)[0];
            census.merge(b, 1, Integer::sum);
            total++;
            if (b instanceof PlanetBiome && !spots.containsKey(b)) {
                BiomeGenBase[] g = m.getBiomesForGeneration(null, (x >> 2) - 8, (z >> 2) - 8, 17, 17);
                boolean inside = true;
                for (BiomeGenBase o : g) inside &= o == b;
                if (inside) spots.put((PlanetBiome) b, new int[] { x, z });
            }
        }
        StringBuilder sb = new StringBuilder();
        int weights = 0;
        for (PlanetBiome b : p.all) weights += b.weight;
        if (p == Planet.ROSS128B) { // its biomes take a share of the land only: rates among the six, and the share of all
            int ours = 0;
            for (PlanetBiome b : p.all) ours += census.getOrDefault(b, 0);
            log(String.format("planets: Ross 128 b: the six new biomes are %.1f%% of the map", 100.0 * ours / total));
            check(ours > total * 0.08 && ours < total * 0.45, String.format("Ross 128 b: the new biomes take a share of the map (%.1f%%)", 100.0 * ours / total));
            total = Math.max(1, ours);
        }
        for (PlanetBiome b : p.all) {
            double share = 100.0 * census.getOrDefault(b, 0) / total, meant = 100.0 * b.weight / weights;
            sb.append(b.biomeName).append(String.format(" %.1f%% (meant %.1f%%), ", share, meant));
            check(share > 0, p.title + ": " + b.biomeName + " is on the map");
            if (b.weight <= 5) check(share >= meant * 0.4 && share <= meant * 2.2, String.format("%s: rare %s at about its rate (%.1f%%, meant %.1f%%)",
                p.title, b.biomeName, share, meant));
        }
        log("planets: " + p.title + " map: " + sb);
        List<BiomeGenBase> villages = micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes;
        int vb = 0;
        for (PlanetBiome b : p.all) if (villages.contains(b)) vb++;
        if (p == Planet.ANUBIS) check(vb == 0, "Anubis: only Amun-Ra's own villages (ours in " + vb + " of its biomes)"); // 2.13.0
        else check(vb >= 2, p.title + ": villages may spawn in " + vb + " of its biomes");
    }

    private final Map<PlanetBiome, int[]> loaded = new HashMap<>();

    /** One biome: its ground from the height map, then (one step later) its blocks in 3x3 real chunks. */
    private void biome(Planet p, PlanetBiome b) {
        int[] s = spots.get(b);
        if (s == null) {
            check(false, p.title + ": " + b.biomeName + ": a spot well inside it is found");
            return;
        }
        int cx = s[0] >> 4, cz = s[1] >> 4;
        load(p, cx - 1, cz - 1, cx + 1, cz + 1);
        steps.add(0, () -> biomeBlocks(p, b, cx, cz));
    }

    private void biomeBlocks(Planet p, PlanetBiome b, int cx, int cz) {
        WorldServer w = world(p.dim);
        IChunkProvider gen = w.theChunkProviderServer.currentChunkProvider;
        PlanetTerrain t = p == Planet.EUROPA || p == Planet.ROSS128B ? null : terrainOf(gen); // Europa's crust and Ross' land are their mods'
        int lo = 999, hi = 0;
        for (int i = -8; t != null && i <= 8; i++) for (int k = -8; k <= 8; k++) {
            int[] h = t.groundHeights(cx + i, cz + k);
            for (int c = 0; c < 256; c++) {
                if (w.getWorldChunkManager().getBiomeGenAt(((cx + i) << 4) + c / 16, ((cz + k) << 4) + c % 16) != b) continue;
                lo = Math.min(lo, h[c]);
                hi = Math.max(hi, h[c]);
            }
        }
        Map<Block, Integer> n = new IdentityHashMap<>();
        Map<String, Integer> under = new TreeMap<>();
        int rockRule = 0, unset = 0, mismatch = 0, min = 999, max = 0, lit = 0, high = 0;
        WorldChunkManager unsetProbe = new WorldChunkManager() {

            @Override
            public BiomeGenBase getBiomeGenAt(int x, int z) {
                return BiomeGenBase.sky;
            }
        };
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            Chunk c = w.getChunkFromChunkCoords(cx + i, cz + k);
            int[] ground = t != null ? t.groundHeights(cx + i, cz + k) : null;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int top = c.getHeightValue(x, z), real = top;
                while (real > 1 && !solidGround(c.getBlock(x, real, z), p)) real--; // under trees, plants and water
                int g = ground != null ? ground[x * 16 + z] : real;
                if (ground == null) {
                    lo = Math.min(lo, real);
                    hi = Math.max(hi, real);
                }
                int surface = real > g + 6 ? g : real; // the real ground, unless something floats over it
                min = Math.min(min, top);
                max = Math.max(max, top);
                BiomeGenBase stored = c.getBiomeGenForWorldCoords(x, z, unsetProbe);
                if (stored == BiomeGenBase.sky) unset++;
                else if (stored != w.getWorldChunkManager().getBiomeGenAt(c.xPosition * 16 + x, c.zPosition * 16 + z)) mismatch++;
                for (int y = 1; y < 256; y++) {
                    Block bl = c.getBlock(x, y, z);
                    if (bl == Blocks.air) continue;
                    if (y >= g - 12) n.merge(bl, 1, Integer::sum);
                    if (y > 110 && y > g + 10 && bl != Blocks.air) high++;
                    if (y < surface - 5 && y > 5 && surfaceBlock(bl)) {
                        rockRule++;
                        under.merge(name(bl).replace("valiertweaks:", "") + "@" + (surface - y), 1, Integer::sum);
                    }
                    if ((bl == PlanetBlocks.bloodglass || bl == PlanetBlocks.glyphMonolith) && c.getSavedLightValue(net.minecraft.world.EnumSkyBlock.Block, x, y, z) >= 8) lit++;
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Block, Integer> en : n.entrySet()) if (en.getKey() instanceof BlockPlanetDeco || en.getKey() instanceof BlockPlanetLog
            || en.getKey() == Blocks.water || en.getKey() == Blocks.packed_ice || en.getKey() == Blocks.sand || en.getKey() == Blocks.stained_hardened_clay
            || en.getKey() == Blocks.ice || en.getKey() == Blocks.snow || en.getKey() == Blocks.hardened_clay)
            sb.append(name(en.getKey()).replace("valiertweaks:", "").replace("minecraft:", "")).append(' ').append(en.getValue()).append(", ");
        String what = b.biomeName + " at " + (cx << 4) + "," + (cz << 4) + ": height map y " + lo + " to " + hi + ", real y " + min + " to " + max
            + ", above-ground blocks over y 110: " + high + ", " + sb + "lit " + lit;
        log("planets: " + p.title + " " + what);
        check(t == null || lo == 999 || lo >= p.floor, p.title + ": " + b.biomeName + ": the ground stays at y " + p.floor + " or above (" + lo + ")");
        // 2.11.0: a village's houses stand over its ground (their floors count as overhangs): its chunks are left out of the rule
        PlanetVillages.Gen vg = villages(w);
        boolean village = false;
        for (int i = -4; vg != null && i <= 4; i++) for (int k = -4; k <= 4; k++) village |= vg.villageAt(cx + i, cz + k);
        if (village && rockRule > 4) log("planets: " + p.title + " " + b.biomeName + ": a village is near; the rock rule is left out (" + under + ")");
        else check(rockRule <= 4, p.title + ": " + b.biomeName + ": everything under the top 4 blocks is its rock (" + rockRule + " not: " + under
            + "; up to 4 under an overhang allowed)");
        check(unset == 0 && mismatch == 0, p.title + ": " + b.biomeName + ": every column's biome is stored for clients (" + unset + " unset, "
            + mismatch + " differ)");
        if (p != Planet.ROSS128B && p != Planet.SETH) check((p != Planet.MARS || !b.getSpawnableList(EnumCreatureType.monster).isEmpty()) // GalaxySpace lists them in its generator
            && gen.getPossibleCreatures(EnumCreatureType.monster, cx << 4, 80, cz << 4) != null
            && !gen.getPossibleCreatures(EnumCreatureType.monster, cx << 4, 80, cz << 4).isEmpty(), p.title + ": " + b.biomeName + ": evolved mobs spawn there");
        // (BartWorks spawns no mobs on Ross 128 b: its generator lists none, and so does Valier's but for the Flare Hound)
        int top = n.getOrDefault(b.top != null ? b.top : p.turf, 0);
        boolean ok;
        switch (b.life) {
            case RUST_DUNES: ok = n.getOrDefault(Blocks.sand, 0) > 300 && hi - lo >= 4; break;
            case OCHRE_MESAS: ok = n.getOrDefault(Blocks.stained_hardened_clay, 0) > 300 && hi - lo >= 14; break;
            case CRIMSON_SCRUB: ok = top > 300 && has(n, PlanetBlocks.rustbrush); break;
            case VALLES_CANYONS: ok = hi - lo >= 25; break; // vines grow on walls the 3x3 chunks may not hold
            case DUST_BASINS: case RUINS: case OLYMPUS: case STICKNEY: case DUST_MANTLE: case SHALLOW_BOWLS: ok = top > 100; break;
            case FROST_CAPS: ok = n.getOrDefault(PlanetBlocks.marsFrost, 0) > 100 && has(n, Blocks.packed_ice); break;
            case EMBERWOOD: ok = n.getOrDefault(PlanetBlocks.emberLog, 0) > 10 && n.getOrDefault(PlanetBlocks.emberLeaves, 0) > 30; break;
            case LICHEN_HOLLOWS: ok = top > 300 && has(n, PlanetBlocks.tealLichen); break;
            case RIVERBEDS: ok = top > 100 && hi - lo >= 5; break;
            case BLOODGLASS: ok = n.getOrDefault(PlanetBlocks.bloodglass, 0) > 10 && lit > 0; break;
            case SPOREHEART: ok = n.getOrDefault(PlanetBlocks.sporecap, 0) > 20 && has(n, PlanetBlocks.sporecapStem); break;
            case SKYROCK: ok = lo <= 70 && (high > 0 || has(n, PlanetBlocks.levitationCrystal)); break;
            case GROOVE_PLAINS: ok = n.getOrDefault(PlanetBlocks.phobosGrass, 0) > 50; break;
            case RUBBLE: ok = has(n, PlanetBlocks.phobosTuft); break;
            case MARSGLOW: ok = n.getOrDefault(PlanetBlocks.marsglowLog, 0) > 5; break;
            case SHATTERED_HALO: ok = high > 0 || has(n, PlanetBlocks.haloStone); break;
            case DREAMING_HOLLOW: ok = has(n, PlanetBlocks.violetFungus) && has(n, PlanetBlocks.mistFlower); break;
            case PALE_FERNLANDS: ok = n.getOrDefault(PlanetBlocks.silverFern, 0) > 10; break;
            case DUSKWILLOW: ok = n.getOrDefault(PlanetBlocks.duskLog, 0) > 5; break;
            case MIRROR_POOLS: ok = n.getOrDefault(Blocks.water, 0) > 100; break;
            case MONOLITHS: ok = top > 100; break;
            // 2.10.0: band I
            case REGOLITH_PLAINS: case LANDSLIDE_LOBES: ok = n.getOrDefault(PlanetBlocks.dustGrass, 0) > 100; break;
            case CERES_HIGHLANDS: ok = hi - lo >= 6; break;
            case SALTGLOW: ok = n.getOrDefault(PlanetBlocks.saltCrust, 0) > 100 && has(n, PlanetBlocks.glowSalt); break;
            case MUDFROST: ok = has(n, PlanetBlocks.iceMud) && has(n, PlanetBlocks.brineReed); break;
            case SALTSPIRE: ok = hi - lo >= 10 && has(n, PlanetBlocks.saltCrust); break;
            case GEODE_HOLLOW: ok = n.getOrDefault(PlanetBlocks.saltCrystal, 0) > 10; break;
            case LINEAE: ok = has(n, PlanetBlocks.frostMoss); break;
            case CHAOS: case DOUBLE_RIDGES: ok = n.getOrDefault(Blocks.packed_ice, 0) > 50; break;
            case RIME_DUNES: ok = n.getOrDefault(Blocks.snow, 0) > 100; break;
            case RIMEGLASS: ok = n.getOrDefault(PlanetBlocks.rimebarkLog, 0) > 5 && has(n, PlanetBlocks.rimeglassLeaves); break;
            case BRINE_POOLS: case DROWNED_SPIRES: ok = n.getOrDefault(Blocks.water, 0) > 100; break;
            case ABYSSAL_WINDOWS: ok = n.getOrDefault(Blocks.ice, 0) > 200; break;
            case GROOVE_TERRAIN: case RAY_CRATERS: case PALIMPSEST: ok = n.getOrDefault(PlanetBlocks.ganymedeTurf, 0) > 100; break;
            case AURORA_STEPPE: ok = n.getOrDefault(PlanetBlocks.auroraGrass, 0) > 10; break;
            case LODESTONE_THICKET: ok = n.getOrDefault(PlanetBlocks.lodewoodLog, 0) > 5; break;
            case FLOATING_LODESTONES: ok = high > 0 || has(n, PlanetBlocks.lodestone); break;
            case HALL_OF_CURRENTS: ok = n.getOrDefault(PlanetBlocks.auroraGlass, 0) > 10; break;
            case CRATERFIELD: case RING_BASIN: ok = n.getOrDefault(PlanetBlocks.callistoTurf, 0) > 100; break;
            case FROST_PINNACLES: ok = n.getOrDefault(PlanetBlocks.frostPinnacle, 0) > 10; break;
            case OLD_MOSS: case ELDER_CAIRNS: ok = n.getOrDefault(PlanetBlocks.oldMoss, 0) > 100; break;
            case STILLWOOD: ok = n.getOrDefault(PlanetBlocks.stillwoodLog, 0) > 10; break;
            case REDLIGHT: ok = n.getOrDefault(PlanetBlocks.redGrass, 0) > 100 && has(n, PlanetBlocks.redlightFlower); break;
            case COPPERLEAF: ok = n.getOrDefault(PlanetBlocks.copperLeaves, 0) > 30; break;
            case EMBER_STEPPE: ok = has(n, PlanetBlocks.thornbush); break;
            case DIMROOT: ok = n.getOrDefault(PlanetBlocks.dimrootLog, 0) > 10; break;
            case FLARESCAR: ok = n.getOrDefault(Blocks.hardened_clay, 0) > 100; break;
            default: ok = BandTwo.looksRight(b, n, top, lo, hi, high) && BandThree.looksRight(b, n, top, lo, hi, high)
                && BandFour.looksRight(b, n, top, lo, hi, high); // 2.11.0, 2.12.0, 2.13.0
        }
        check(ok, p.title + ": " + b.biomeName + " has its ground and features (" + what + ")");
        if (b.life == PlanetBiome.Life.BLOODGLASS || b.life == PlanetBiome.Life.SPOREHEART) {
            int ticking = 0;
            for (Block bl : PlanetBlocks.all) if (bl.getTickRandomly() && !(bl instanceof BlockPlanetDeco && ((BlockPlanetDeco) bl).shape == BlockPlanetDeco.Shape.SAPLING)) ticking++;
            check(ticking == 0, "no planet block ticks but the saplings (" + ticking + ")");
        }
    }

    /** Ground: the planet's own rock, dirt and turf blocks and its surface blocks, not what grows, stands or freezes on it. */
    static boolean solidGround(Block b, Planet p) {
        if (b == p.wetBlock) return false; // the planet's water: ice on Ceres, packed ice on Mars
        if (b != null && b == BandTwoBlocks.floatingMat) return false; // 2.11.0: Titan's mats float on its methane
        return b == p.rock || b == p.dirt || b == p.turf || surfaceBlock(b) || b == PlanetBlocks.fossilStone || b == PlanetBlocks.bloodglass
            || b == Blocks.stone || b == Blocks.dirt || b == Blocks.grass || b == Blocks.hardened_clay || b == Blocks.snow || b == Blocks.ice
            || b == Blocks.packed_ice || b == PlanetBlocks.glowSalt || b == PlanetBlocks.flareGlass || BandTwo.groundBlock(b) || BandThree.groundBlock(b)
            || BandFour.groundBlock(b);
    }

    /** What may only lie in the top 4 blocks (the rock rule): turf, soils, sand, banded clay, frost and volcanic crust. */
    static boolean surfaceBlock(Block b) {
        if (b == Blocks.sand || b == Blocks.stained_hardened_clay || b == PlanetBlocks.marsFrost || b == PlanetBlocks.volcanicCrust) return true;
        if (!(b instanceof BlockPlanetDeco)) return false;
        BlockPlanetDeco.Shape s = ((BlockPlanetDeco) b).shape;
        return s == BlockPlanetDeco.Shape.TURF || s == BlockPlanetDeco.Shape.SOIL;
    }

    private static boolean has(Map<Block, Integer> n, Block b) {
        return n.getOrDefault(b, 0) > 0;
    }

    // ---- villages, caches, the dungeon ------------------------------------------------------------------------------

    private int[] villageChunk;

    private static PlanetVillages.Gen villages(WorldServer w) {
        IChunkProvider g = w.theChunkProviderServer.currentChunkProvider;
        try {
            java.lang.reflect.Field f = g.getClass().getDeclaredField("villages");
            f.setAccessible(true);
            return (PlanetVillages.Gen) f.get(g);
        } catch (Exception e) {
            return null;
        }
    }

    /** A village chunk by Galacticraft's own rule (its generator's canSpawnStructureAtCoords), in a village biome. */
    private void village(Planet p) {
        WorldServer w = world(p.dim);
        PlanetVillages.Gen gen = villages(w);
        List<BiomeGenBase> allowed = micdoodle8.mods.galacticraft.core.world.gen.MapGenVillageMoon.villageSpawnBiomes;
        villageChunk = null;
        if (gen == null) {
            check(false, p.title + ": its generator makes villages");
            return;
        }
        for (int cz = 3200; villageChunk == null && cz < 3200 + 40 * 32; cz++) for (int cx = 3200; villageChunk == null && cx < 3200 + 40 * 32; cx++) {
            if (!gen.villageAt(cx, cz)) continue;
            if (w.getWorldChunkManager().areBiomesViable(cx * 16 + 8, cz * 16 + 8, 0, allowed)) villageChunk = new int[] { cx, cz };
            cx += 23; // one spot per 32-chunk cell
        }
        if (villageChunk == null) {
            check(false, p.title + ": a village spot is found");
            return;
        }
        load(p, villageChunk[0] - 5, villageChunk[1] - 5, villageChunk[0] + 5, villageChunk[1] + 5);
        steps.add(0, () -> villageCheck(p));
    }

    private void villageCheck(Planet p) {
        WorldServer w = world(p.dim);
        PlanetVillages.Gen gen = villages(w);
        net.minecraft.world.gen.structure.StructureBoundingBox box = null;
        int starts = 0, parts = 0;
        for (Object o : gen.starts()) {
            net.minecraft.world.gen.structure.StructureStart st = (net.minecraft.world.gen.structure.StructureStart) o;
            if (st.func_143019_e() != villageChunk[0] || st.func_143018_f() != villageChunk[1]) continue;
            starts++;
            parts = st.getComponents().size();
            box = st.getBoundingBox();
        }
        if (p.people == null) {
            check(false, p.title + ": it has a people of its own");
            return;
        }
        Class<?> want = p.people.make(w).getClass();
        int people = 0, plain = 0, near = 0, palette = 0, tin = 0;
        for (Object o : w.loadedEntityList) {
            Entity e = (Entity) o;
            boolean in = box != null && e.posX >= box.minX - 16 && e.posX <= box.maxX + 16 && e.posZ >= box.minZ - 16 && e.posZ <= box.maxZ + 16;
            if (e.getClass() == want) {
                people++;
                if (in) near++;
                else if (people - near <= 12) log("planets: " + p.title + " a " + want.getSimpleName() + " away from the village at " + (int) e.posX + ","
                    + (int) e.posY + "," + (int) e.posZ + (e.isDead ? " (dead)" : ""));
            } else if (e.getClass() == micdoodle8.mods.galacticraft.core.entities.EntityAlienVillager.class) plain++;
        }
        Block wall = p.wall;
        for (int i = -4; i <= 4; i++) for (int k = -4; k <= 4; k++) {
            Chunk c = w.getChunkFromChunkCoords(villageChunk[0] + i, villageChunk[1] + k);
            for (int bx = 0; bx < 16; bx++) for (int bz = 0; bz < 16; bz++) for (int y = 1; y < 255; y++) {
                Block b = c.getBlock(bx, y, bz);
                if (b == wall) palette++;
                if (b == micdoodle8.mods.galacticraft.core.blocks.GCBlocks.basicBlock) tin++;
            }
        }
        log("planets: " + p.title + " village at chunk " + villageChunk[0] + "," + villageChunk[1] + ": " + starts + " start, " + parts + " parts, box "
            + (box == null ? "none" : box.toString()) + "; " + people + " " + want.getSimpleName() + " in the world (" + near + " at the village), " + plain
            + " plain alien villagers, " + palette + " " + name(wall) + ", " + tin + " tin blocks left");
        check(starts == 1 && parts > 2, p.title + ": a village is made (" + parts + " parts)");
        // 2.11.0: a village whose houses spawned no one (Galacticraft rolls its pieces) still counts if every villager in the world is its own people
        check((near > 0 || people > 0) && plain == 0, p.title + ": its villagers are its own people (" + near + " " + want.getSimpleName() + " at the village, "
            + people + " in the world, " + plain + " plain aliens)");
        check(palette > 20 && tin == 0, p.title + ": its village is built of " + name(wall) + " (" + palette + "), no Galacticraft tin (" + tin + ")");
    }

    private int[] cacheAt;

    /** A rare biome's cache: the first patch middle of Shattered Halo or Whispering Monoliths near the origin. */
    private void cache(Planet p) {
        WorldServer w = world(p.dim);
        PlanetBiome.Life life = cacheLife(p);
        int cell = 4 << Math.max(1, p.size);
        cacheAt = null;
        for (int r = 0; cacheAt == null && r < 40; r++) for (int i = -r; cacheAt == null && i <= r; i++) for (int k = -r; cacheAt == null && k <= r; k++) {
            if (Math.max(Math.abs(i), Math.abs(k)) != r) continue;
            int x = i * cell + cell / 2, z = k * cell + cell / 2;
            BiomeGenBase g = w.getWorldChunkManager().getBiomeGenAt(x, z);
            if (g instanceof PlanetBiome && ((PlanetBiome) g).life == life) cacheAt = new int[] { x, z };
        }
        if (cacheAt == null) {
            check(false, p.title + ": a patch of its rare cache biome is found");
            return;
        }
        load(p, (cacheAt[0] >> 4) - 2, (cacheAt[1] >> 4) - 2, (cacheAt[0] >> 4) + 1, (cacheAt[1] >> 4) + 1);
        steps.add(0, () -> cacheCheck(p));
    }

    private void cacheCheck(Planet p) {
        WorldServer w = world(p.dim);
        int x = cacheAt[0], z = cacheAt[1], chests = 0, items = 0, spawners = 0, stones = 0, lootChests = 0;
        StringBuilder loot = new StringBuilder();
        for (int dx = -9; dx <= 9; dx++) for (int dz = -9; dz <= 9; dz++) for (int y = 2; y < 250; y++) {
            Block b = w.getBlock(x + dx, y, z + dz);
            if (b == Blocks.mob_spawner) spawners++;
            if (b == PlanetBlocks.glyphMonolith) stones++;
            if (b != Blocks.chest) continue;
            chests++;
            if (LootChests.on()) lootChests += LootChests.isLoot(w, x + dx, y, z + dz) ? 1 : 0;
            if (LootChests.on() && items == 0) items = LootChests.stacks(w, x + dx, y, z + dz) > 0 ? -1 : 0; // already locked away
            TileEntity te = w.getTileEntity(x + dx, y, z + dz);
            if (te instanceof TileEntityChest) for (int s = 0; s < ((TileEntityChest) te).getSizeInventory(); s++) {
                net.minecraft.item.ItemStack st = ((TileEntityChest) te).getStackInSlot(s);
                if (st == null) continue;
                items = Math.max(items, 0) + 1;
                loot.append(st.stackSize).append(' ').append(st.getDisplayName()).append(", ");
            }
        }
        log("planets: " + p.title + " cache at " + x + "," + z + ": chests " + chests + ", spawners " + spawners + ", monoliths " + stones + ", loot: " + loot);
        check(chests == 1 && items != 0 && spawners == 1, p.title + ": the rare biome's patch has one guarded cache, filled (" + chests + " chests, "
            + items + " stacks, " + spawners + " spawners)");
        if (LootChests.on()) check(lootChests == chests && chests > 0, p.title + ": the cache is a per-player Valier Loot chest (" + lootChests + " of " + chests + ")");
        if (p == Planet.DEIMOS) check(stones >= 14, "Deimos: a ring of glyph monoliths stands round the cache (" + stones + " blocks)");
    }

    /** The rare biome whose patches hold a cache, or null. */
    static PlanetBiome.Life cacheLife(Planet p) {
        if (p == Planet.PHOBOS) return PlanetBiome.Life.SHATTERED_HALO;
        if (p == Planet.DEIMOS) return PlanetBiome.Life.MONOLITHS;
        if (p == Planet.CERES) return PlanetBiome.Life.GEODE_HOLLOW;
        if (p == Planet.EUROPA) return PlanetBiome.Life.DROWNED_SPIRES;
        if (p == Planet.GANYMEDE) return PlanetBiome.Life.HALL_OF_CURRENTS;
        if (p == Planet.CALLISTO) return PlanetBiome.Life.ELDER_CAIRNS;
        if (p == Planet.ROSS128B) return PlanetBiome.Life.STARWELL;
        PlanetBiome.Life l = BandTwo.cacheLife(p); // 2.11.0
        if (l == null) l = BandThree.cacheLife(p); // 2.12.0
        return l != null ? l : BandFour.cacheLife(p); // 2.13.0
    }

    static PlanetTerrain terrainOf(IChunkProvider gen) {
        try {
            return (PlanetTerrain) gen.getClass().getMethod("terrain").invoke(gen);
        } catch (Exception e) {
            return null;
        }
    }

    /** 2.10.0: Ceres' GalaxySpace dungeon (Blaze Boss, Tier 4 key) is kept: its rooms' tile entities near the origin, OLD against NEW. */
    private void ceresDungeon() {
        load(Planet.CERES, -16, -16, 16, 16);
        steps.add(0, () -> {
            WorldServer w = world(Planet.CERES.dim);
            Map<String, Integer> tiles = new TreeMap<>();
            for (int i = -16; i <= 16; i++) for (int k = -16; k <= 16; k++) {
                for (Object o : w.getChunkFromChunkCoords(i, k).chunkTileEntityMap.values()) {
                    String n = ((TileEntity) o).getClass().getSimpleName();
                    if (n.contains("Dungeon") || n.contains("Treasure") || n.contains("Boss")) tiles.merge(n, 1, Integer::sum);
                }
            }
            int sum = 0;
            for (int v : tiles.values()) sum += v;
            log("planets: Ceres dungeon tiles round the origin (33 x 33 chunks): " + tiles);
            now.setProperty("ceres.dungeon", String.valueOf(sum));
            if (on && old.getProperty("ceres.dungeon") != null) check(sum == Integer.parseInt(old.getProperty("ceres.dungeon")) && sum > 0,
                "Ceres: its dungeon is kept, boss spawner and treasure (" + tiles + ", was " + old.getProperty("ceres.dungeon") + " tiles)");
        });
    }

    /** 2.10.0: the Asteroids: GC's and GT's ores against the OLD run, and with asteroidKinds the kinds' blocks and a drift-camp. */
    private void asteroids() {
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) loads.add(new int[] { 30, x, z });
        WorldServer w0 = world(30);
        IChunkProvider g0 = w0 == null ? null : w0.theChunkProviderServer.currentChunkProvider;
        int[] camp = null;
        if (g0 instanceof ValierAsteroidsChunkProvider) for (int cx = 0; camp == null && cx < 64; cx++) for (int cz = 0; camp == null && cz < 64; cz++) {
            if (((ValierAsteroidsChunkProvider) g0).camp(cx, cz)) camp = new int[] { cx, cz };
        }
        if (camp != null) for (int x = camp[0] - 2; x <= camp[0] + 2; x++) for (int z = camp[1] - 2; z <= camp[1] + 2; z++) loads.add(new int[] { 30, x, z });
        final int[] campAt = camp;
        steps.add(0, () -> {
            WorldServer w = world(30);
            boolean kinds = w.theChunkProviderServer.currentChunkProvider instanceof ValierAsteroidsChunkProvider;
            check(kinds == com.valier.tweaks.TweaksConfig.asteroidKinds, "the Asteroids' generator is " + (kinds ? "Valier's" : "Galacticraft's"));
            Block basic = micdoodle8.mods.galacticraft.planets.asteroids.blocks.AsteroidBlocks.blockBasic,
                ice = micdoodle8.mods.galacticraft.planets.asteroids.blocks.AsteroidBlocks.blockDenseIce;
            long gcOres = 0, gt = 0, rock = 0, frost = 0, moss = 0, studs = 0, trees = 0;
            for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) {
                Chunk c = w.getChunkFromChunkCoords(x, z);
                for (ExtendedBlockStorage st : c.getBlockStorageArray()) {
                    if (st == null) continue;
                    for (int y = 0; y < 16; y++) for (int bz = 0; bz < 16; bz++) for (int bx = 0; bx < 16; bx++) {
                        Block b = st.getBlockByExtId(bx, y, bz);
                        if (b == Blocks.air) continue;
                        int m = st.getExtBlockMetadata(bx, y, bz);
                        if (b == basic) {
                            if (m > 2) gcOres++;
                            else rock++;
                        } else if (b == ice) frost++;
                        else if (b == com.valier.tweaks.ModBlocks.lunarMoss) moss++;
                        else if (b == com.valier.tweaks.ModBlocks.starglass) studs++;
                        else if (b == com.valier.tweaks.ModBlocks.silverLog) trees++;
                        else if (isOre(b)) gt++;
                    }
                }
            }
            log("planets: Asteroids 441 chunks: GC ores " + gcOres + ", GT ores " + gt + ", rock " + rock + ", dense ice " + frost + ", moss " + moss
                + ", starglass " + studs + ", silverwood " + trees);
            now.setProperty("asteroids.gc", String.valueOf(gcOres));
            now.setProperty("asteroids.gt", String.valueOf(gt));
            if (!on || old.getProperty("asteroids.gc") == null) return;
            long wasGc = Long.parseLong(old.getProperty("asteroids.gc")), wasGt = Long.parseLong(old.getProperty("asteroids.gt"));
            check(Math.abs(gcOres - wasGc) <= Math.max(2, wasGc / 200), "Asteroids: Galacticraft's asteroid ores are untouched, within 0.5% for "
                + "population order (" + gcOres + ", was " + wasGc + ")");
            check(wasGt == 0 ? gt == 0 : gt >= wasGt * 0.9 && gt <= wasGt * 1.25, "Asteroids: GregTech's asteroid ores not fewer (90% to 125%: "
                + "GT's ore asteroids vary with chunk load order) (" + gt + ", was " + wasGt + ")");
            if (!kinds) return;
            check(frost > 500 && moss > 100 && studs > 20, "Asteroids: frost-shells, moss caps and crystal studs are made (" + frost + ", " + moss + ", " + studs + ")");
            int kobolds = 0;
            for (Object o : w.loadedEntityList) if (o instanceof EntityKobold) kobolds++;
            check(campAt != null && kobolds > 0, "Asteroids: a Kobold drift-camp is made, with its miners (" + kobolds + " kobolds near chunk "
                + (campAt == null ? "none" : campAt[0] + "," + campAt[1]) + ")");
        });
    }

    private int[] dungeonChunk;

    /** Mars' dungeon and Creeper Boss: Galacticraft's own placement, kept under the new ground. */
    private void dungeon() {
        WorldServer w = world(Planet.MARS.dim);
        micdoodle8.mods.galacticraft.core.world.gen.dungeon.MapGenDungeon dg = new micdoodle8.mods.galacticraft.core.world.gen.dungeon.MapGenDungeon(
            micdoodle8.mods.galacticraft.planets.mars.blocks.MarsBlocks.marsBlock, 7, 8, 16, 6);
        dg.worldObj = w;
        net.minecraft.util.ChunkCoordinates d = null;
        for (int s = 0; d == null && s < 20; s++) d = dg.getDungeonNear(w.getSeed(), 420 + s * 33, -1000);
        if (d == null) {
            check(false, "Mars: a dungeon spot is found");
            return;
        }
        dungeonChunk = new int[] { d.posX >> 4, d.posZ >> 4 };
        load(Planet.MARS, dungeonChunk[0] - 10, dungeonChunk[1] - 10, dungeonChunk[0] + 10, dungeonChunk[1] + 10);
        steps.add(0, this::dungeonCheck);
    }

    private void dungeonCheck() {
        WorldServer w = world(Planet.MARS.dim);
        Map<String, Integer> tiles = new TreeMap<>();
        int eggs = 0, caveAir = 0;
        Block egg = GameRegistry.findBlock("GalacticraftMars", "tile.rockEgg");
        if (egg == null) egg = GameRegistry.findBlock("GalacticraftMars", "tile.slimelingEgg");
        for (int i = -10; i <= 10; i++) for (int k = -10; k <= 10; k++) {
            Chunk c = w.getChunkFromChunkCoords(dungeonChunk[0] + i, dungeonChunk[1] + k);
            for (Object o : c.chunkTileEntityMap.values()) tiles.merge(((TileEntity) o).getClass().getSimpleName(), 1, Integer::sum);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 6; y < 120; y++) {
                Block b = c.getBlock(x, y, z);
                if (b == egg && egg != null) eggs++;
                if (b == Blocks.air && y < c.getHeightValue(x, z) - 8) caveAir++;
            }
        }
        log("planets: Mars dungeon round chunk " + dungeonChunk[0] + "," + dungeonChunk[1] + ": tiles " + tiles + ", eggs " + eggs + ", air under the ground "
            + caveAir);
        check(tiles.keySet().stream().anyMatch(t -> t.contains("DungeonSpawner")) && tiles.getOrDefault("TileEntityTreasureChestMars", 0)
            + tiles.getOrDefault("TileEntityTreasureChest", 0) > 0, "Mars: its dungeon is made, with the Creeper Boss spawner and treasure (" + tiles + ")");
        check(eggs > 0, "Mars: Slimeling eggs are in the caves (" + eggs + ")");
        check(caveAir > 20000, "Mars: caves and caverns under the ground (" + caveAir + " air blocks)");
    }

    /** Valier's chunks against the planet's own on the same 256 chunks, out of the world. */
    private void bench(Planet p) {
        WorldServer w = world(p.dim);
        long sd = w.getSeed();
        IChunkProvider own, neu;
        if (p == Planet.MARS) {
            own = new micdoodle8.mods.galacticraft.planets.mars.world.gen.ChunkProviderMars(w, sd, true);
            neu = new ValierMarsChunkProvider(w, sd, true);
        } else if (p == Planet.PHOBOS) {
            own = new galaxyspace.SolarSystem.moons.phobos.dimension.ChunkProviderPhobos(w, sd, true);
            neu = new ValierPhobosChunkProvider(w, sd, true);
        } else if (p == Planet.DEIMOS) {
            own = new galaxyspace.SolarSystem.moons.deimos.dimension.ChunkProviderDeimos(w, sd, true);
            neu = new ValierDeimosChunkProvider(w, sd, true);
        } else if (p == Planet.CERES) {
            own = new galaxyspace.SolarSystem.planets.ceres.dimension.ChunkProviderCeres(w, sd, true);
            neu = new ValierCeresChunkProvider(w, sd, true);
        } else if (p == Planet.EUROPA) {
            own = new galaxyspace.SolarSystem.moons.europa.dimension.ChunkProviderEuropa(w, sd, true);
            neu = new ValierEuropaChunkProvider(w, sd, true);
        } else if (p == Planet.GANYMEDE) {
            own = new galaxyspace.SolarSystem.moons.ganymede.dimension.ChunkProviderGanymede(w, sd, true);
            neu = new ValierGanymedeChunkProvider(w, sd, true);
        } else if (p == Planet.CALLISTO) {
            own = new galaxyspace.SolarSystem.moons.callisto.dimension.ChunkProviderCallisto(w, sd, true);
            neu = new ValierCallistoChunkProvider(w, sd, true);
        } else if (java.util.Arrays.asList(Planet.BAND2).contains(p)) { // 2.11.0
            own = BandTwo.ownGenerator(p, w, sd);
            neu = BandTwo.ourGenerator(p, w, sd);
        } else if (java.util.Arrays.asList(Planet.BAND3).contains(p)) { // 2.12.0
            own = BandThree.ownGenerator(p, w, sd);
            neu = BandThree.ourGenerator(p, w, sd);
        } else if (java.util.Arrays.asList(Planet.AMUNRA).contains(p)) { // 2.13.0
            own = BandFour.ownGenerator(p, w, sd);
            neu = BandFour.ourGenerator(p, w, sd);
        } else {
            own = new bwcrossmod.galacticraft.planets.ross128b.ChunkProviderRoss128b(w, sd, true);
            neu = new PlanetRoss.Provider(w, sd, true);
        }
        long[] t = new long[2];
        WorldChunkManager ours = w.provider.worldChunkMgr, theirs = p == Planet.MARS ? ours
            : p == Planet.ROSS128B ? new WorldChunkManager(w)
                : p == Planet.ROSS128BA ? new micdoodle8.mods.galacticraft.core.world.gen.WorldChunkManagerMoon()
                : p == Planet.PLUTO ? new galaxyspace.SolarSystem.planets.pluto.dimension.WorldChunkManagerPluto(w)
                : java.util.Arrays.asList(Planet.AMUNRA).contains(p) ? new de.katzenpapst.amunra.world.AmunraWorldChunkManager()
                : new galaxyspace.core.dimension.WorldChunkManagerSpaceGS();
        try {
            for (int round = 0; round < 2; round++) for (int g = 0; g < 2; g++) {
                w.provider.worldChunkMgr = g == 0 ? theirs : ours; // GalaxySpace's own generator needs its own one-biome map
                long s = System.nanoTime();
                for (int i = 0; i < 16; i++) for (int k = 0; k < 16; k++) (g == 0 ? own : neu).provideChunk(-4000 - round * 40 + i, 3000 + k);
                if (round == 1) t[g] = System.nanoTime() - s;
            }
        } finally {
            w.provider.worldChunkMgr = ours;
        }
        double ratio = (double) t[1] / t[0];
        log(String.format("planets: %s 256 chunks: its own %d ms, Valier %d ms (%.2fx)", p.title, t[0] / 1_000_000, t[1] / 1_000_000, ratio));
        check(ratio <= 1.5, String.format("%s: Valier's chunks take at most 1.5x its own generator's (%.2fx)", p.title, ratio));
        if (old.getProperty(p.key + ".ms") != null) log("planets: " + p.title + " real chunks with population: OLD run " + old.getProperty(p.key + ".ms")
            + " ms, NEW " + now.getProperty(p.key + ".ms") + " ms");
    }

    private void finish() {
        FMLCommonHandler.instance().bus().unregister(this);
        if (!on) try {
            StringBuilder sb = new StringBuilder();
            for (String k : new TreeMap<>(now).keySet().stream().map(Object::toString).toArray(String[]::new)) sb.append(k).append('=').append(now.getProperty(k)).append('\n');
            Files.write(oldFile.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            log("planets: OLD numbers written to " + oldFile.getAbsolutePath());
        } catch (Exception e) {
            check(false, "the OLD numbers are written: " + e);
        }
        SelfTest.summary();
    }
}
