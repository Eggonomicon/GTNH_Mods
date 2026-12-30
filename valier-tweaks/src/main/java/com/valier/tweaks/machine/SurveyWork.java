package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.enums.ItemList;
import gregtech.api.util.GTUtility;
import gregtech.common.UndergroundOil;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;

/** 2.24.0: one survey of the Echo Sounder: reads loaded chunks its owner may mine in, a little each tick, and changes nothing. */
final class SurveyWork {
    static final int TICKS = 640, RADIUS = 88;
    private static final int SIDE = 12, HOLES = 64, CHUNKS = SIDE * SIDE, FIELDS = 9;
    private static final int LIMIT = 128, BLOCKS = 768, VISITS = 12;
    private static final Map<World, Budget> BUDGETS = new WeakHashMap<>();

    private static final class Budget {
        long now;
        int left;
    }

    /** Server-thread gate shared by all sensors in a world. No world retained by the value. */
    static int grant(World w, int request) {
        Budget b = BUDGETS.get(w);
        long time = w.getTotalWorldTime();
        if (b == null || b.now != time) {
            if (b == null) BUDGETS.put(w, b = new Budget());
            b.now = time;
            b.left = 16;
        }
        if (b.left <= 0) return 0;
        int n = b.left < request ? 1 : request;
        b.left -= n;
        return n;
    }

    static boolean available() {
        try {
            return MachineProfile.gregTech() && ItemList.Seismic_Prospector_Adv_EV.hasBeenSet()
                && ItemList.Tool_DataStick.hasBeenSet() && ItemList.Seismic_Prospector_Adv_EV.get(1L) != null
                && ItemList.Tool_DataStick.get(1L) != null;
        } catch (LinkageError | RuntimeException unavailable) {
            return false;
        }
    }

    static boolean blank(ItemStack held) {
        return held != null && held.stackSize == 1 && (!held.hasTagCompound() || held.getTagCompound().hasNoTags())
            && held.isItemEqual(ItemList.Tool_DataStick.get(1L));
    }

    static boolean claim(UUID owner, World w, int x, int z) {
        return owner != null && TeamScope.mayMine(owner, w, x, z);
    }

    final int x, y, z, dim;
    final UUID owner;
    private final TreeMap<Integer, TreeSet<String>> ore = new TreeMap<>();
    private final String[] fluid = new String[FIELDS];
    private final int[] low = new int[FIELDS], high = new int[FIELDS], lowAt = new int[FIELDS], highAt = new int[FIELDS];
    private int units, at, hole, level, lines;

    SurveyWork(TileSurvey t) {
        x = t.xCoord;
        y = level = t.yCoord;
        z = t.zCoord;
        owner = t.owner;
        dim = t.getWorldObj().provider.dimensionId;
        Arrays.fill(lowAt, -1);
        Arrays.fill(highAt, -1);
    }

    boolean matches(TileSurvey t) {
        return x == t.xCoord && z == t.zCoord && y == t.yCoord && y >= 1 && y < 256
            && owner != null && owner.equals(t.owner) && dim == t.getWorldObj().provider.dimensionId;
    }

    boolean ready() { return units == TICKS && at == CHUNKS; }
    int remaining() { return Math.max(1, TICKS - units); }
    int progress() { return Math.min(99, units * 100 / TICKS); }

    /** Access the provider's existing entries only. Never call provideChunk, even after an availability check. */
    private Chunk permitted(WorldServer w, EntityPlayer p, int cx, int cz) {
        Object value = w.theChunkProviderServer.loadedChunkHashMap.getValueByKey(ChunkCoordIntPair.chunkXZ2Int(cx, cz));
        if (!(value instanceof Chunk)) return null;
        Chunk c = (Chunk)value;
        if (!c.isChunkLoaded || c.worldObj != w || c.xPosition != cx || c.zPosition != cz) return null;
        int bx = cx << 4, bz = cz << 4;
        if (!claim(owner, w, bx, bz) || !w.canMineBlock(p, bx + 8, y, bz + 8)
            || !w.canMineBlock(p, bx, y, bz) || !w.canMineBlock(p, bx + 15, y, bz)
            || !w.canMineBlock(p, bx, y, bz + 15) || !w.canMineBlock(p, bx + 15, y, bz + 15)) return null;
        return c;
    }

    private int cx(int i) { return ((x - RADIUS) >> 4) + i % SIDE; }
    private int cz(int i) { return ((z - RADIUS) >> 4) + i / SIDE; }
    private int ox(int i) { return ((x >> 7) << 3) + ((i / 64) % 3 - 1) * 8 + i % 8; }
    private int oz(int i) { return ((z >> 7) << 3) + (i / 192 - 1) * 8 + (i / 8) % 8; }

    private static String clean(String s) {
        if (s == null) return "";
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < s.length() && i < 40; i++) {
            char c = s.charAt(i);
            if (c >= 32 && c < 127 && c != ',' && c != '|') r.append(c);
        }
        return r.toString().trim();
    }

    private void add(int index, String name) {
        if (lines >= LIMIT || name.isEmpty()) return;
        TreeSet<String> set = ore.get(index);
        if (set == null) ore.put(index, set = new TreeSet<>());
        if (set.add(name)) ++lines;
    }

    private void sampleOil(WorldServer world, EntityPlayer p) {
        if (units >= FIELDS * 64) return;
        int field = units / 64;
        Chunk c = permitted(world, p, ox(units), oz(units));
        if (c == null) return;
        FluidStack s = UndergroundOil.undergroundOilReadInformation(c);
        if (s == null || s.amount <= 0 || s.getFluid() == null) return;
        String name = clean(s.getFluid().getName());
        if (name.isEmpty() || fluid[field] != null && !name.equals(fluid[field])) return;
        fluid[field] = name;
        if (lowAt[field] < 0 || s.amount < low[field]) {
            low[field] = s.amount;
            lowAt[field] = units;
        }
        if (highAt[field] < 0 || s.amount > high[field]) {
            high[field] = s.amount;
            highAt[field] = units;
        }
    }

    private void nextChunk() {
        ++at;
        level = y;
        hole = 0;
    }

    private void sampleOre(WorldServer world, EntityPlayer p) {
        int left = BLOCKS;
        for (int visit = 0; at < CHUNKS && visit < VISITS && left > 0; ++visit) {
            int cx = cx(at), cz = cz(at);
            if (Math.abs(cx % 3) != 1 || Math.abs(cz % 3) != 1) {
                nextChunk();
                continue;
            }
            Chunk c = permitted(world, p, cx, cz);
            if (c == null) {
                nextChunk();
                continue;
            }
            ExtendedBlockStorage[] slices = c.getBlockStorageArray();
            while (hole < HOLES && left > 0) {
                int dx = (hole % 8) * 2 + (x & 1), dz = (hole / 8) * 2 + (z & 1);
                if (Math.abs((cx << 4) + dx - x) <= RADIUS && Math.abs((cz << 4) + dz - z) <= RADIUS) {
                    while (level > 0 && left > 0) {
                        int h = level--;
                        --left;
                        ExtendedBlockStorage sub = h >> 4 < slices.length ? slices[h >> 4] : null;
                        if (sub == null) {
                            level = (h & ~15) - 1;
                            continue;
                        }
                        Block b = sub.getBlockByExtId(dx, h & 15, dz);
                        if (b == null || b == Blocks.air || lines >= LIMIT) continue;
                        int meta = sub.getExtBlockMetadata(dx, h & 15, dz);
                        try (OreInfo<?> info = OreManager.getOreInfo(b, meta)) {
                            if (info != null && info.isNatural && info.material != null)
                                add(at, clean(info.material.getDefaultLocalName()));
                        }
                    }
                    if (level > 0) break;
                }
                ++hole;
                level = y;
            }
            if (hole == HOLES) nextChunk();
        }
    }

    void advance(WorldServer world, EntityPlayer p, int count) {
        for (int i = 0; i < count && !ready(); i++) {
            sampleOil(world, p);
            sampleOre(world, p);
            if (units < TICKS) ++units;
        }
    }

    /** Revalidate all contributing ore chunks and the actual extrema of every emitted range at collection. */
    ItemStack report(WorldServer world, EntityPlayer p, ItemStack original) {
        if (!ready() || !blank(original)) return null;
        ArrayList<String> minerals = new ArrayList<>(), oils = new ArrayList<>();
        minerals.add("Only loaded chunks that you may mine in.");
        for (Map.Entry<Integer, TreeSet<String>> e : ore.entrySet()) {
            int i = e.getKey();
            if (permitted(world, p, cx(i), cz(i)) == null) continue;
            String column = ((cx(i) << 4) + 8) + "," + ((cz(i) << 4) + 8) + " has ";
            for (String name : e.getValue()) minerals.add(column + name);
        }
        for (int i = 0; i < FIELDS; i++) {
            int a = lowAt[i], b = highAt[i];
            if (a < 0 || b < 0 || permitted(world, p, ox(a), oz(a)) == null
                || permitted(world, p, ox(b), oz(b)) == null) continue;
            oils.add((i + 1) + "," + low[i] + "-" + high[i] + "," + fluid[i]);
        }
        ItemStack copy = original.copy();
        GTUtility.ItemNBT.setAdvancedProspectionData((byte)4, copy, x, (short)y, z, dim, oils, minerals, RADIUS);
        NBTTagCompound t = copy.getTagCompound();
        return t != null && t.getByte("prospection_tier") == 4 && "88".equals(t.getString("prospection_radius"))
            && !t.getString("title").isEmpty() && !t.getString("prospection_pos").isEmpty()
            && t.hasKey("prospection_oils_pos", 8) && t.hasKey("prospection_ores", 8) && t.hasKey("prospection_oils", 8)
            && copy.isItemEqual(original) && copy.stackSize == 1 ? copy : null;
    }

    NBTTagCompound write() {
        NBTTagCompound n = new NBTTagCompound();
        n.setString("Owner", owner.toString());
        n.setInteger("Dimension", dim);
        n.setInteger("X", x); n.setInteger("Y", y); n.setInteger("Z", z);
        n.setInteger("Units", units); n.setInteger("Chunk", at);
        n.setInteger("Hole", hole); n.setInteger("Level", level);
        for (Map.Entry<Integer, TreeSet<String>> e : ore.entrySet())
            n.setString("Ore" + e.getKey(), String.join("|", e.getValue()));
        for (int i = 0; i < FIELDS; i++) if (lowAt[i] >= 0) {
            String k = "Oil" + i;
            n.setString(k, fluid[i]);
            n.setInteger(k + "Min", low[i]); n.setInteger(k + "Max", high[i]);
            n.setInteger(k + "LowAt", lowAt[i]); n.setInteger(k + "HighAt", highAt[i]);
        }
        return n;
    }

    static SurveyWork read(TileSurvey t, NBTTagCompound n) {
        SurveyWork s = new SurveyWork(t);
        if (s.owner == null || !s.owner.toString().equals(n.getString("Owner")) || s.dim != n.getInteger("Dimension")
            || s.x != n.getInteger("X") || s.y != n.getInteger("Y") || s.z != n.getInteger("Z")) return null;
        s.units = n.getInteger("Units"); s.at = n.getInteger("Chunk");
        s.hole = n.getInteger("Hole"); s.level = n.getInteger("Level");
        if (s.units < 0 || s.units > TICKS || s.at < 0 || s.at > CHUNKS || s.hole < 0 || s.hole >= HOLES
            || s.level < 1 || s.level > s.y || !s.matches(t)) return null;
        for (int i = 0; i < CHUNKS; i++) {
            String value = n.getString("Ore" + i);
            if (value.length() > 5250) return null;
            if (!value.isEmpty()) for (String name : value.split("\\|", LIMIT + 1)) s.add(i, clean(name));
        }
        for (int i = 0; i < FIELDS; i++) {
            String k = "Oil" + i;
            if (!n.hasKey(k)) continue;
            int a = n.getInteger(k + "LowAt"), b = n.getInteger(k + "HighAt");
            int lo = n.getInteger(k + "Min"), hi = n.getInteger(k + "Max");
            String name = clean(n.getString(k));
            if (a < i * 64 || a >= (i + 1) * 64 || b < i * 64 || b >= (i + 1) * 64
                || lo <= 0 || hi < lo || name.isEmpty()) return null;
            s.lowAt[i] = a; s.highAt[i] = b; s.low[i] = lo; s.high[i] = hi; s.fluid[i] = name;
        }
        return s;
    }
}
