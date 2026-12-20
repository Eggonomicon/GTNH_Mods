package com.valier.tweaks.moon;

import java.io.File;
import java.io.FileInputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraftforge.common.DimensionManager;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;
import micdoodle8.mods.galacticraft.core.blocks.GCBlocks;
import micdoodle8.mods.galacticraft.core.world.gen.ChunkProviderMoon;

/**
 * Puts the player-built parts of the oxygen-machine chunks back on the new Moon terrain (2.6.0), once, after
 * {@code tools/moon_prune.py} recorded those chunks into {@code DIM28/valier-moon-merge/} and dropped the Moon.
 * <p>
 * For each recorded chunk: Galacticraft's own terrain for it (same seed, before any decoration) says which blocks were
 * natural. A recorded block is player-placed when it differs from that terrain and is not natural there (moon rock,
 * bedrock, ores, meteors, dungeon pieces, Thaumcraft nodes), or when it is moon rock, dirt or turf standing where the
 * old terrain had open air (walls and floors of moon blocks). Touching player blocks make one build; each build's box
 * (one block lower, for the floor) is copied back whole from the recording, natural blocks and air inside it included,
 * so rooms stay as they were and no new hill fills them. Under each box, air down to the new ground is filled with moon
 * rock; new ground over a box's columns is cleared. Tile entities, scheduled ticks and non-living entities in the boxes
 * come back from their saved data. The four chunks whose decoration reaches into the chunk are made and decorated first,
 * so nothing spills into the build later; new trees, glowcaps and plants within 2 blocks of a build are removed. A report goes to {@code DIM28/valier-moon-merge-report.txt}, and the folder is
 * renamed so it runs only once.
 */
public final class MoonMerge {

    private MoonMerge() {}

    /**
     * A world the merge can run in (2.9.0: Mars too). Its recordings are {@code DIM<dim>/valier-moon-merge/}, as
     * {@code tools/moon_prune.py --dim} writes them; everything else about a world is here.
     */
    public abstract static class Site {

        public final int dim;
        public final String name;

        protected Site(int dim, String name) {
            this.dim = dim;
            this.name = name;
        }

        /** Whether the new terrain is on (the merge waits otherwise). */
        public abstract boolean active();

        /** The world's old generator, for the old terrain (no decoration). */
        public abstract IChunkProvider pristine(WorldServer w);

        /** The world's own ground (rock, dirt, turf): player-placed when it stands where the old terrain had open air. */
        public abstract boolean ground(Block b);

        /** Natural in the old terrain besides the ground and what every world shares. */
        public abstract boolean naturalHere(Block b);

        public abstract Block fill();

        public abstract int fillMeta();

        /** New tree parts (they go whole within 2 blocks of a build). */
        public abstract boolean tree(Block b);

        /** New plants (removed next to a build; room to fill under one). */
        public abstract boolean plant(Block b);

        /** What else the new terrain grows over a build's columns (cut away). */
        public abstract boolean newGrowth(Block b);

        /** Room to fill under a build besides air, liquids and plants. */
        public boolean openHere(Block b) {
            return false;
        }

        File folder() {
            return new File(new File(DimensionManager.getCurrentSaveRootDirectory(), "DIM" + dim), "valier-moon-merge");
        }
    }

    /** The Moon (2.6.0). */
    public static final Site MOON = new Site(28, "Moon") {

        @Override
        public boolean active() {
            return MoonBiomes.active();
        }

        @Override
        public IChunkProvider pristine(WorldServer w) {
            return new ChunkProviderMoon(w, w.getSeed(), false);
        }

        @Override
        public boolean ground(Block b) {
            return b == GCBlocks.blockMoon;
        }

        @Override
        public boolean naturalHere(Block b) {
            return b == GCBlocks.fallenMeteor;
        }

        @Override
        public Block fill() {
            return GCBlocks.blockMoon;
        }

        @Override
        public int fillMeta() {
            return 4;
        }

        @Override
        public boolean tree(Block b) {
            return b instanceof BlockSilverwoodLog || b == com.valier.tweaks.ModBlocks.silverLeaves || b == com.valier.tweaks.ModBlocks.glowcapStem
                || b == com.valier.tweaks.ModBlocks.glowcapCap || b == com.valier.tweaks.ModBlocks.glowVine;
        }

        @Override
        public boolean plant(Block b) {
            return b instanceof BlockMoonDeco && ((BlockMoonDeco) b).plant();
        }

        @Override
        public boolean newGrowth(Block b) {
            return b instanceof BlockMoonDeco || b instanceof BlockSilverwoodLog || b == Blocks.packed_ice;
        }

        @Override
        public boolean openHere(Block b) {
            return b instanceof BlockFloatingPad;
        }
    };

    static File folder() {
        return MOON.folder();
    }

    /** At server start: if chunks are waiting (Moon, and Mars from 2.9.0), merge them on the first tick (new terrain on). */
    public static void serverStarting() {
        List<Site> sites = new ArrayList<>();
        sites.add(MOON);
        if (cpw.mods.fml.common.Loader.isModLoaded("GalacticraftMars")) sites.add(com.valier.tweaks.planet.PlanetMerge.MARS);
        for (Site site : sites) {
            File f = site.folder();
            if (!f.isDirectory()) continue;
            if (!site.active()) {
                ValierTweaks.LOG.warn(site.name + " merge: " + f + " is waiting, but the " + site.name + " biomes are off; nothing is merged");
                continue;
            }
            ValierTweaks.LOG.info(site.name + " merge: " + f + " is waiting; it runs on the first server tick");
            FMLCommonHandler.instance().bus().register(new FirstTick(site, f));
        }
    }

    /** Runs the merge once, at the end of the first server tick. */
    public static final class FirstTick {

        private final Site site;
        private final File f;
        private boolean ran;

        FirstTick(Site site, File f) {
            this.site = site;
            this.f = f;
        }

        @SubscribeEvent
        public void tick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || ran) return;
            ran = true;
            try {
                run(site, f);
            } catch (Throwable t) {
                ValierTweaks.LOG.error(site.name + " merge failed; the recordings stay in " + f, t);
            }
        }
    }

    static void run(File f) throws Exception {
        run(MOON, f);
    }

    static void run(Site site, File f) throws Exception {
        if (DimensionManager.getWorld(site.dim) == null) DimensionManager.initDimension(site.dim);
        WorldServer w = DimensionManager.getWorld(site.dim);
        File[] files = f.listFiles((d, n) -> n.startsWith("c.") && n.endsWith(".nbt"));
        StringBuilder report = new StringBuilder(site.name + " merge, " + new java.util.Date() + "\n");
        for (File file : files == null ? new File[0] : files) {
            String[] p = file.getName().split("\\.");
            report.append(merge(site, w, Integer.parseInt(p[1]), Integer.parseInt(p[2]), file));
        }
        File out = new File(f.getParentFile(), "valier-moon-merge-report.txt");
        try (PrintWriter pw = new PrintWriter(out, StandardCharsets.UTF_8.name())) {
            pw.print(report);
        }
        File done = new File(f.getParentFile(), "valier-moon-merge.done-" + System.currentTimeMillis());
        if (!f.renameTo(done)) ValierTweaks.LOG.error(site.name + " merge: could not rename " + f + "; it will run again");
        w.theChunkProviderServer.saveChunks(true, null);
        for (String line : report.toString().split("\n")) ValierTweaks.LOG.info("[" + site.name + " merge] " + line);
    }

    // ---- one chunk ----

    private static final class Box {

        int x0 = 99, y0 = 999, z0 = 99, x1 = -1, y1 = -1, z1 = -1, blocks;

        void add(int x, int y, int z) {
            x0 = Math.min(x0, x);
            y0 = Math.min(y0, y);
            z0 = Math.min(z0, z);
            x1 = Math.max(x1, x);
            y1 = Math.max(y1, y);
            z1 = Math.max(z1, z);
            blocks++;
        }

        boolean near(Box o) {
            return x0 <= o.x1 + 2 && o.x0 <= x1 + 2 && y0 <= o.y1 + 2 && o.y0 <= y1 + 2 && z0 <= o.z1 + 2 && o.z0 <= z1 + 2;
        }

        void join(Box o) {
            x0 = Math.min(x0, o.x0);
            y0 = Math.min(y0, o.y0);
            z0 = Math.min(z0, o.z0);
            x1 = Math.max(x1, o.x1);
            y1 = Math.max(y1, o.y1);
            z1 = Math.max(z1, o.z1);
            blocks += o.blocks;
        }

        boolean in(int x, int y, int z) {
            return x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1;
        }
    }

    private static boolean natural(Site site, Block b) {
        if (site.ground(b) || site.naturalHere(b) || b == Blocks.bedrock || b == Blocks.mob_spawner || b == Blocks.web
            || b == Blocks.lava || b == Blocks.flowing_lava) return true;
        Object n = Block.blockRegistry.getNameForObject(b);
        String s = n == null ? "" : n.toString();
        return s.startsWith("gregtech:gt.blockores") || s.equals("Thaumcraft:blockAiry");
    }

    private static boolean air(Block b) {
        return b == Blocks.air;
    }

    static String merge(Site site, WorldServer w, int cx, int cz, File file) throws Exception {
        NBTTagCompound root;
        try (FileInputStream in = new FileInputStream(file)) {
            root = CompressedStreamTools.readCompressed(in);
        }
        NBTTagCompound level = root.getCompoundTag("Level");
        NBTTagCompound blocksOnly = (NBTTagCompound) level.copy();
        blocksOnly.removeTag("Entities");
        blocksOnly.removeTag("TileEntities");
        blocksOnly.removeTag("TileTicks");
        AnvilChunkLoader loader = new AnvilChunkLoader(file.getParentFile());
        java.lang.reflect.Method read = ReflectionHelper.findMethod(AnvilChunkLoader.class, loader,
            new String[] { "readChunkFromNBT", "func_75823_a" }, World.class, NBTTagCompound.class);
        Chunk old = (Chunk) read.invoke(loader, w, blocksOnly);
        Chunk pristine = site.pristine(w).provideChunk(cx, cz);
        int bx = cx << 4, bz = cz << 4;
        StringBuilder r = new StringBuilder("chunk " + cx + "," + cz + " (blocks x " + bx + ".." + (bx + 15) + ", z " + bz + ".." + (bz + 15) + "):\n");

        // 1. Which recorded blocks a player placed.
        boolean[] player = new boolean[16 * 16 * 256];
        int byKind = 0, byOpenAir = 0, dug = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 1; y < 256; y++) {
            Block b = old.getBlock(x, y, z), g = pristine.getBlock(x, y, z);
            if (air(b)) {
                if (!air(g) && g != Blocks.bedrock) dug++;
                continue;
            }
            if (b == g && old.getBlockMetadata(x, y, z) == pristine.getBlockMetadata(x, y, z)) continue;
            boolean placed = false;
            if (!natural(site, b)) {
                placed = true;
                byKind++;
            } else if (site.ground(b) && air(g)) {
                placed = true;
                byOpenAir++;
            }
            if (placed) player[(x * 16 + z) * 256 + y] = true;
        }
        r.append("  player blocks: ").append(byKind).append(" not natural ").append(site.name).append(" blocks, ").append(byOpenAir)
            .append(" ground blocks where the old terrain had open air; ").append(dug).append(" old-terrain blocks dug out\n");

        // 2. Builds: touching player blocks, each in a box one block lower (its floor).
        List<Box> boxes = new ArrayList<>();
        boolean[] seen = new boolean[player.length];
        for (int i = 0; i < player.length; i++) {
            if (!player[i] || seen[i]) continue;
            Box box = new Box();
            ArrayDeque<Integer> q = new ArrayDeque<>();
            q.add(i);
            seen[i] = true;
            while (!q.isEmpty()) {
                int c = q.poll(), x = c / 4096, z = c / 256 % 16, y = c % 256;
                box.add(x, y, z);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++) {
                    int nx = x + dx, nz = z + dz, ny = y + dy;
                    if (nx < 0 || nx > 15 || nz < 0 || nz > 15 || ny < 1 || ny > 255) continue;
                    int n = (nx * 16 + nz) * 256 + ny;
                    if (player[n] && !seen[n]) {
                        seen[n] = true;
                        q.add(n);
                    }
                }
            }
            boxes.add(box);
        }
        for (boolean joined = true; joined;) {
            joined = false;
            for (int a = 0; a < boxes.size() && !joined; a++) for (int b = a + 1; b < boxes.size() && !joined; b++) {
                if (boxes.get(a).near(boxes.get(b))) {
                    boxes.get(a).join(boxes.remove(b));
                    joined = true;
                }
            }
        }
        for (Box box : boxes) box.y0 = Math.max(1, box.y0 - 1);
        for (Box box : boxes) {
            r.append("  build: blocks x ").append(bx + box.x0).append("..").append(bx + box.x1).append(", y ").append(box.y0).append("..")
                .append(box.y1).append(", z ").append(bz + box.z0).append("..").append(bz + box.z1).append(" (").append(box.blocks)
                .append(" player blocks)\n");
            List<String> regenerated = new ArrayList<>(), merged = new ArrayList<>();
            int[][] side = { { box.x0 == 0 ? -1 : 0, 0 }, { box.x1 == 15 ? 1 : 0, 0 }, { 0, box.z0 == 0 ? -1 : 0 }, { 0, box.z1 == 15 ? 1 : 0 } };
            String[] names = { "west", "east", "north", "south" };
            for (int s = 0; s < 4; s++) {
                if (side[s][0] == 0 && side[s][1] == 0) continue;
                int nx = cx + side[s][0], nz = cz + side[s][1];
                String e = names[s] + " (chunk " + nx + "," + nz + ")";
                if (new File(file.getParentFile(), "c." + nx + "." + nz + ".nbt").isFile()) merged.add(e);
                else regenerated.add(e);
            }
            if (!merged.isEmpty()) r.append("    it reaches the chunk's ").append(String.join(", ", merged)).append(" edge; that chunk is merged too\n");
            if (!regenerated.isEmpty()) r.append("    NOTE: it reaches the chunk's ").append(String.join(", ", regenerated))
                .append(" edge; what is past the edge was regenerated, not merged\n");
        }

        // 3. The new chunk, with the four chunks whose decoration reaches into it made and decorated.
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) w.theChunkProviderServer.loadChunk(cx + i, cz + k);
        int notDecorated = 0;
        for (int i = -1; i <= 0; i++) for (int k = -1; k <= 0; k++) if (!w.getChunkFromChunkCoords(cx + i, cz + k).isTerrainPopulated) notDecorated++;
        for (int i = -2; notDecorated > 0 && i <= 2; i++) for (int k = -2; k <= 2; k++) w.theChunkProviderServer.loadChunk(cx + i, cz + k);
        Chunk now = w.getChunkFromChunkCoords(cx, cz);
        r.append("  new chunk: biome ").append(w.getBiomeGenForCoords(bx + 8, bz + 8).biomeName).append(", decorated ")
            .append(now.isTerrainPopulated).append('\n');

        // 4. The boxes back, whole; ground filled under them, new ground over them cleared.
        int copied = 0, filled = 0, cleared = 0, deepest = 0, highest = 0;
        for (Box box : boxes) {
            for (int x = box.x0; x <= box.x1; x++) for (int z = box.z0; z <= box.z1; z++) {
                for (int y = box.y0; y <= box.y1; y++) {
                    Block b = old.getBlock(x, y, z);
                    int m = old.getBlockMetadata(x, y, z);
                    if (now.getBlock(x, y, z) != b || now.getBlockMetadata(x, y, z) != m) {
                        w.removeTileEntity(bx + x, y, bz + z);
                        w.setBlock(bx + x, y, bz + z, b, m, 2);
                    }
                    copied++;
                }
                int depth = 0;
                for (int y = box.y0 - 1; y > 0 && open(site, w.getBlock(bx + x, y, bz + z)); y--, depth++) {
                    w.setBlock(bx + x, y, bz + z, site.fill(), site.fillMeta(), 2);
                    filled++;
                }
                deepest = Math.max(deepest, depth);
                int over = 0;
                for (int y = box.y1 + 1; y < 256 && !air(w.getBlock(bx + x, y, bz + z)) && newGround(site, w.getBlock(bx + x, y, bz + z)); y++, over++) {
                    w.setBlockToAir(bx + x, y, bz + z);
                    cleared++;
                }
                highest = Math.max(highest, over);
            }
        }
        // New trees and glowcaps within 2 blocks of a build go whole (no half trees), and plants on that strip.
        int trees = 0, plants = 0;
        ArrayDeque<int[]> q = new ArrayDeque<>();
        Set<Long> gone = new HashSet<>();
        for (Box box : boxes) {
            for (int x = box.x0 - 2; x <= box.x1 + 2; x++) for (int z = box.z0 - 2; z <= box.z1 + 2; z++) {
                for (int y = box.y0; y < 256; y++) {
                    if (box.in(x, y, z)) continue;
                    Block b = w.getBlock(bx + x, y, bz + z);
                    if (site.tree(b)) q.add(new int[] { bx + x, y, bz + z });
                    else if (site.plant(b)) {
                        w.setBlockToAir(bx + x, y, bz + z);
                        plants++;
                    }
                }
            }
        }
        while (!q.isEmpty()) {
            int[] p = q.poll();
            if (Math.abs(p[0] - bx - 8) > 24 || Math.abs(p[2] - bz - 8) > 24 || inAny(boxes, p[0] - bx, p[1], p[2] - bz)) continue;
            if (!gone.add(((long) p[0] << 40) ^ ((long) p[1] << 20) ^ (p[2] & 0xFFFFFL)) || !site.tree(w.getBlock(p[0], p[1], p[2]))) continue;
            w.setBlockToAir(p[0], p[1], p[2]);
            trees++;
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++)
                if (p[1] + dy > 0 && p[1] + dy < 256) q.add(new int[] { p[0] + dx, p[1] + dy, p[2] + dz });
        }
        if (trees + plants > 0) r.append("  removed new growth next to the builds: ").append(trees).append(" blocks of trees, ")
            .append(plants).append(" plants\n");
        r.append("  copied ").append(copied).append(" places; filled ").append(filled).append(" with ").append(site.name).append(" rock under the builds (deepest ")
            .append(deepest).append("); cleared ").append(cleared).append(" new-ground blocks over them (highest ").append(highest).append(")\n");
        if (deepest > 6) r.append("    LOOK: a build stands up to ").append(deepest).append(" blocks over the new ground, now on a rock plinth\n");
        if (highest > 6) r.append("    LOOK: the new ground rose up to ").append(highest).append(" blocks over a build; it was cut away round it\n");

        // 5. Tile entities, scheduled ticks and non-living entities in the boxes.
        int tes = 0, same = 0, outside = 0;
        List<String> differ = new ArrayList<>();
        NBTTagList list = level.getTagList("TileEntities", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            int x = t.getInteger("x") - bx, y = t.getInteger("y"), z = t.getInteger("z") - bz;
            if (!inAny(boxes, x, y, z)) {
                outside++;
                continue;
            }
            TileEntity te = TileEntity.createAndLoadEntity(t);
            if (te == null) {
                differ.add(t.getString("id") + " at " + (bx + x) + " " + y + " " + (bz + z) + " (could not be made)");
                continue;
            }
            w.setTileEntity(bx + x, y, bz + z, te);
            tes++;
            NBTTagCompound back = new NBTTagCompound();
            w.getTileEntity(bx + x, y, bz + z).writeToNBT(back);
            if (back.equals(t)) same++;
            else differ.add(t.getString("id") + " at " + (bx + x) + " " + y + " " + (bz + z) + ": " + diff(t, back));
        }
        r.append("  tile entities: ").append(tes).append(" put back, ").append(same).append(" with exactly the recorded data; ")
            .append(outside).append(" outside the builds (natural, not merged)\n");
        for (String d : differ) r.append("    differs: ").append(d).append('\n');
        int ticks = 0;
        NBTTagList tl = level.getTagList("TileTicks", 10);
        for (int i = 0; i < tl.tagCount(); i++) {
            NBTTagCompound t = tl.getCompoundTagAt(i);
            int x = t.getInteger("x") - bx, y = t.getInteger("y"), z = t.getInteger("z") - bz;
            if (!inAny(boxes, x, y, z)) continue;
            w.func_147446_b(bx + x, y, bz + z, Block.getBlockById(t.getInteger("i")), t.getInteger("t"), t.getInteger("p"));
            ticks++;
        }
        int ents = 0;
        NBTTagList el = level.getTagList("Entities", 10);
        for (int i = 0; i < el.tagCount(); i++) {
            NBTTagCompound t = el.getCompoundTagAt(i);
            Entity en = EntityList.createEntityFromNBT(t, w);
            if (en == null || en instanceof EntityLivingBase) continue;
            if (!inAny(boxes, (int) Math.floor(en.posX) - bx, (int) Math.floor(en.posY), (int) Math.floor(en.posZ) - bz)) continue;
            w.spawnEntityInWorld(en);
            ents++;
        }
        r.append("  scheduled ticks: ").append(ticks).append("; entities (not mobs): ").append(ents).append('\n');
        now.setChunkModified();
        return r.toString();
    }

    private static boolean inAny(List<Box> boxes, int x, int y, int z) {
        for (Box b : boxes) if (b.in(x, y, z)) return true;
        return false;
    }

    /** Room under a build to fill: air, water and plants. */
    private static boolean open(Site site, Block b) {
        return b == Blocks.air || b.getMaterial().isLiquid() || site.plant(b) || site.openHere(b);
    }

    /** What the new terrain grew over a build's columns: ground, trees, plants, crystal. */
    private static boolean newGround(Site site, Block b) {
        return site.ground(b) || site.newGrowth(b) || site.tree(b) || b.getMaterial().isLiquid() || natural(site, b);
    }

    private static String diff(NBTTagCompound a, NBTTagCompound b) {
        Set<String> keys = new HashSet<>();
        for (Object k : a.func_150296_c()) keys.add((String) k);
        for (Object k : b.func_150296_c()) keys.add((String) k);
        List<String> out = new ArrayList<>();
        for (String k : keys) {
            Object x = a.getTag(k), y = b.getTag(k);
            if (x == null ? y != null : !x.equals(y)) out.add(k + " " + x + " -> " + y);
        }
        return String.join("; ", out);
    }
}
