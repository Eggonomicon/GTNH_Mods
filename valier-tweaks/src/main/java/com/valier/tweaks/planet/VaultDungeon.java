package com.valier.tweaks.planet;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityDispenser;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.util.ForgeDirection;

import micdoodle8.mods.galacticraft.api.vector.Vector3;
import micdoodle8.mods.galacticraft.core.world.gen.dungeon.DungeonBoundingBox;
import micdoodle8.mods.galacticraft.core.world.gen.dungeon.DungeonRoom;
import micdoodle8.mods.galacticraft.core.world.gen.dungeon.MapGenDungeon;

/**
 * 2.10.0: band I's new dungeons, on Galacticraft's dungeon generator (as the Moon's): the Sunken Reliquary (Europa), the
 * Lodestone Vault (Ganymede), the Barrow of Stillness (Callisto) and the Flare Bunker (Ross 128 b), one per 32 x 32
 * chunks, carved after the chunk is made (so each world's own generator is untouched) and filled in population. Rooms:
 * empty halls, spawner rooms (Galacticraft's evolved skeletons, which act only with a player near), chest rooms with a
 * vanilla pressure-plate arrow trap, the guardian's room and the treasure room. The Asteroids' Hollow Vault, with no
 * ground for corridors, is a small fixed rock ({@link #hollowVault}).
 */
public class VaultDungeon extends MapGenDungeon {

    static final String[] WORLDS = { "europa", "ganymede", "callisto", "ross128b", "asteroids",
        // 2.11.0: band II's (Io, Enceladus and Proteus keep GalaxySpace's dungeons)
        "mercury", "venus", "titan", "oberon", "miranda", "ross128ba", "triton",
        // 2.12.0: band III's (Pluto keeps GalaxySpace's dungeon)
        "makemake", "haumea", "acentauri", "barnardae", "barnardaf", "vegab", "tcetie",
        // 2.13.0: Amun-Ra's (Horus keeps its pyramids)
        "neper", "maahes", "anubis", "seth" };
    final int index, y;

    public VaultDungeon(int index, int y) {
        super(VaultBlocks.brick(index), index & 15, 8, 16, 3);
        this.index = index;
        this.y = y;
        for (int i = 0; i < 2; i++) otherRooms.add(new Room(null, 0, 0, 0, ForgeDirection.UNKNOWN, Room.EMPTY));
        for (int i = 0; i < 5; i++) otherRooms.add(new Room(null, 0, 0, 0, ForgeDirection.UNKNOWN, Room.SPAWNER));
        for (int i = 0; i < 3; i++) otherRooms.add(new Room(null, 0, 0, 0, ForgeDirection.UNKNOWN, Room.CHESTS));
        bossRooms.add(new Room(null, 0, 0, 0, ForgeDirection.UNKNOWN, Room.BOSS));
        treasureRooms.add(new Room(null, 0, 0, 0, ForgeDirection.UNKNOWN, Room.TREASURE));
    }

    /** 2.11.0: the dungeon of a world, or null if it has none of ours. */
    public static VaultDungeon of(String world) {
        for (int i = 0; i < WORLDS.length; i++) if (WORLDS[i].equals(world) && !world.equals("asteroids"))
            return new VaultDungeon(i, world.equals("titan") || world.equals("tcetie") || world.equals("seth") ? 10 : 25); // Titan's, T Ceti E's and Seth's seas lie low: their vaults go deeper
        return null;
    }

    /** One per 32 x 32 chunks (Galacticraft's Moon: 44), by the seed and this dungeon. */
    @Override
    protected boolean canGenDungeonAtCoords(long seed, int i, int j) {
        int n = 32, gx = Math.floorDiv(i, n), gz = Math.floorDiv(j, n);
        Random r = new Random(gx * 341873128712L + gz * 132897987541L + seed + 4291754 + index * 77L + worldObj.provider.dimensionId);
        return i == gx * n + 8 + r.nextInt(16) && j == gz * n + 8 + r.nextInt(16); // at least 17 chunks apart
    }

    /** Carves the dungeon's part of a chunk the world's own generator has just made. */
    public void carve(World w, Chunk c) {
        worldObj = w;
        // every dungeon in range (GC's getDungeonNear gives only the first, so a chunk between two got only one)
        List<int[]> near = new ArrayList<>();
        for (int i = c.xPosition - RANGE * 2; i <= c.xPosition + RANGE * 2; i++) for (int j = c.zPosition - RANGE * 2; j <= c.zPosition + RANGE * 2; j++)
            if (canGenDungeonAtCoords(w.getSeed(), i, j)) near.add(new int[] { i * 16 + 8, j * 16 + 8 });
        if (near.isEmpty()) return;
        Block[] ids = new Block[65536];
        byte[] meta = new byte[65536];
        ExtendedBlockStorage[] st = c.getBlockStorageArray();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int yy = 0; yy < 256; yy++) {
            ExtendedBlockStorage s = st[yy >> 4];
            int i = (x * 16 + z) * 256 + yy;
            ids[i] = s == null ? Blocks.air : s.getBlockByExtId(x, yy & 15, z);
            meta[i] = s == null ? 0 : (byte) s.getExtBlockMetadata(x, yy & 15, z);
        }
        Block[] before = ids.clone();
        byte[] metaBefore = meta.clone();
        for (int[] d : near) // as generateUsingArrays does for the first
            generate(w, new Random(w.getSeed() * d[0] * d[1] * 24789L), d[0], y, d[1], c.xPosition, c.zPosition, ids, meta, true);
        boolean changed = false;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int yy = 0; yy < 256; yy++) {
            int i = (x * 16 + z) * 256 + yy;
            if (ids[i] == before[i] && meta[i] == metaBefore[i]) continue;
            ExtendedBlockStorage s = st[yy >> 4];
            if (s == null) s = st[yy >> 4] = new ExtendedBlockStorage(yy >> 4 << 4, !w.provider.hasNoSky);
            s.func_150818_a(x, yy & 15, z, ids[i] == null ? Blocks.air : ids[i]);
            s.setExtBlockMetadata(x, yy & 15, z, meta[i] & 15);
            changed = true;
        }
        if (changed) c.generateSkylightMap();
        if (DEBUG) com.valier.tweaks.ValierTweaks.LOG.info("[vault] " + WORLDS[index] + " chunk " + c.xPosition + "," + c.zPosition + " carved: " + changed
            + ", useArrays " + MapGenDungeon.useArrays);
    }

    static final boolean DEBUG = Boolean.getBoolean("valiertweaks.vaultdebug");

    /** A room of the kit, of one kind. */
    public static class Room extends DungeonRoom {

        static final int EMPTY = 0, SPAWNER = 1, CHESTS = 2, BOSS = 3, TREASURE = 4;
        final int kind;
        int sx, sy, sz;
        final List<int[]> todo = new ArrayList<>(); // (what, x, y, z) inside the chunk carved

        public Room(MapGenDungeon d, int x, int y, int z, ForgeDirection dir, int kind) {
            super(d, x, y, z, dir);
            this.kind = kind;
            Random r = worldObj == null ? new Random(kind) : new Random(worldObj.getSeed() * x * y * 57 * z + kind);
            switch (kind) {
                case BOSS: sx = 14 + r.nextInt(6); sy = 8 + r.nextInt(2); sz = 14 + r.nextInt(6); break;
                case TREASURE: sx = 7; sy = 5; sz = 7; break;
                case CHESTS: sx = 7 + r.nextInt(3); sy = 5; sz = 7 + r.nextInt(3); break;
                case SPAWNER: sx = 6 + r.nextInt(4); sy = 5; sz = 6 + r.nextInt(4); break;
                default: sx = 8 + r.nextInt(5); sy = 5 + r.nextInt(2); sz = 8 + r.nextInt(5);
            }
        }

        @Override
        public void generate(Block[] ids, byte[] meta, int cx, int cz) {
            Block wall = dungeonInstance.DUNGEON_WALL_ID;
            int wm = dungeonInstance.DUNGEON_WALL_META;
            for (int i = posX - 1; i <= posX + sx; i++) for (int k = posZ - 1; k <= posZ + sz; k++) for (int j = posY - 1; j <= posY + sy; j++) {
                boolean shell = i == posX - 1 || i == posX + sx || j == posY - 1 || j == posY + sy || k == posZ - 1 || k == posZ + sz;
                boolean corner = (i == posX || i == posX + sx - 1) && (k == posZ || k == posZ + sz - 1);
                Block b = shell ? wall : corner && kind != SPAWNER ? Blocks.glowstone : Blocks.air;
                placeBlock(ids, meta, i, j, k, cx, cz, b, shell ? wm : 0);
            }
            int hx = posX + sx / 2, hz = posZ + sz / 2;
            switch (kind) {
                case BOSS:
                    if (placeBlock(ids, meta, hx, posY - 1, hz, cx, cz, VaultBlocks.spawner(idx()), wm)) todo.add(new int[] { BOSS, hx, posY - 1, hz });
                    break;
                case TREASURE:
                    if (placeBlock(ids, meta, hx, posY, hz, cx, cz, VaultBlocks.treasure(idx()), wm)) todo.add(new int[] { TREASURE, hx, posY, hz });
                    break;
                case SPAWNER:
                    if (placeBlock(ids, meta, hx, posY, hz, cx, cz, Blocks.mob_spawner, 0)) todo.add(new int[] { SPAWNER, hx, posY, hz });
                    break;
                case CHESTS: // a chest in a corner, a plate before it, a dispenser in the wall over the plate
                    if (placeBlock(ids, meta, posX, posY, posZ, cx, cz, Blocks.chest, 0)) todo.add(new int[] { CHESTS, posX, posY, posZ });
                    placeBlock(ids, meta, posX + 1, posY, posZ, cx, cz, Blocks.stone_pressure_plate, 0);
                    if (placeBlock(ids, meta, posX + 1, posY, posZ - 1, cx, cz, Blocks.dispenser, 3)) todo.add(new int[] { 9, posX + 1, posY, posZ - 1 });
                    if (placeBlock(ids, meta, posX + sx - 1, posY, posZ + sz - 1, cx, cz, Blocks.chest, 0))
                        todo.add(new int[] { CHESTS, posX + sx - 1, posY, posZ + sz - 1 });
                    break;
                default:
            }
        }

        int idx() {
            return ((VaultDungeon) dungeonInstance).index;
        }

        @Override
        public DungeonBoundingBox getBoundingBox() {
            return new DungeonBoundingBox(posX, posZ, posX + sx, posZ + sz);
        }

        @Override
        protected DungeonRoom makeRoom(MapGenDungeon d, int x, int y, int z, ForgeDirection dir) {
            return new Room(d, x, y, z, dir, kind);
        }

        @Override
        protected void handleTileEntities(Random r) {
            int idx = ((VaultDungeon) dungeonInstance).index;
            for (int[] t : todo) {
                int x = t[1], y = t[2], z = t[3];
                switch (t[0]) {
                    case BOSS:
                        worldObj.setBlock(x, y, z, VaultBlocks.spawner(idx), idx & 15, 3);
                        TileEntity te = worldObj.getTileEntity(x, y, z);
                        if (te instanceof VaultBlocks.TileGuardianSpawner) ((VaultBlocks.TileGuardianSpawner) te).setRoom(new Vector3(posX, posY, posZ),
                            new Vector3(sx, sy, sz));
                        break;
                    case TREASURE: worldObj.setBlock(x, y, z, VaultBlocks.treasure(idx), idx & 15, 3); break;
                    case SPAWNER: PlanetLoot.guard(worldObj, x, y, z); break;
                    case CHESTS:
                        worldObj.setBlock(x, y, z, Blocks.chest, 0, 2);
                        if (worldObj.getTileEntity(x, y, z) instanceof TileEntityChest)
                            PlanetLoot.fill((TileEntityChest) worldObj.getTileEntity(x, y, z), "dungeon:" + WORLDS[idx], null, r);
                        break;
                    case 9:
                        worldObj.setBlock(x, y, z, Blocks.dispenser, 3, 2);
                        if (worldObj.getTileEntity(x, y, z) instanceof TileEntityDispenser)
                            ((TileEntityDispenser) worldObj.getTileEntity(x, y, z)).setInventorySlotContents(4, new ItemStack(Items.arrow, 8));
                        break;
                    default:
                }
            }
            todo.clear();
        }
    }

    // ---- the Asteroids' Hollow Vault ---------------------------------------------------------------------------------

    /** One chunk per 32 x 32 chunks (apart from the drift-camps') holds a Hollow Vault. */
    public static boolean hollowVaultAt(long seed, int cx, int cz) {
        int gx = Math.floorDiv(cx, 32), gz = Math.floorDiv(cz, 32);
        Random r = new Random(seed ^ gx * 0x484F4C4CL ^ gz * 0x5641554CL);
        return Math.floorMod(cx, 32) == 2 + r.nextInt(28) && Math.floorMod(cz, 32) == 2 + r.nextInt(28);
    }

    /**
     * A small rock round a spiral hall: the guardian's chamber of vault brick with its spawner, a spawner nook, a chest
     * and the treasure niche, and a tunnel out. Built in population, inside the 2 x 2 chunks population may touch.
     */
    public static void hollowVault(World w, int x, int y, int z, Random r) {
        Block rock = micdoodle8.mods.galacticraft.planets.asteroids.blocks.AsteroidBlocks.blockBasic;
        int R = 7;
        for (int dx = -R; dx <= R; dx++) for (int dy = -R; dy <= R; dy++) for (int dz = -R; dz <= R; dz++) {
            double d = Math.sqrt(dx * dx + dy * dy * 1.3 + dz * dz) + r.nextDouble() * 0.6;
            if (d > R) continue;
            boolean inner = Math.abs(dx) <= 4 && Math.abs(dz) <= 4 && dy >= -2 && dy <= 3;
            boolean lining = Math.abs(dx) <= 5 && Math.abs(dz) <= 5 && dy >= -3 && dy <= 4;
            w.setBlock(x + dx, y + dy, z + dz, inner ? Blocks.air : lining ? VaultBlocks.brick : rock, lining && !inner ? 4 : 0, 2);
        }
        for (int k = 5; k <= R + 1; k++) for (int dy = -2; dy <= -1; dy++) w.setBlock(x + k, y + dy, z, Blocks.air, 0, 2); // the tunnel out
        for (int a = 0; a < 4; a++) w.setBlock(x + (a < 2 ? -4 : 4), y + 3, z + (a % 2 == 0 ? -4 : 4), Blocks.glowstone, 0, 2);
        w.setBlock(x, y - 3, z, VaultBlocks.spawner, 4, 3);
        TileEntity te = w.getTileEntity(x, y - 3, z);
        if (te instanceof VaultBlocks.TileGuardianSpawner)
            ((VaultBlocks.TileGuardianSpawner) te).setRoom(new Vector3(x - 4, y - 2, z - 4), new Vector3(9, 6, 9));
        PlanetLoot.guard(w, x - 4, y - 2, z - 4);
        w.setBlock(x - 4, y - 2, z + 4, Blocks.chest, 0, 2);
        if (w.getTileEntity(x - 4, y - 2, z + 4) instanceof TileEntityChest)
            PlanetLoot.fill((TileEntityChest) w.getTileEntity(x - 4, y - 2, z + 4), "dungeon:asteroids", null, r);
        w.setBlock(x + 4, y - 2, z - 4, VaultBlocks.treasure, 4, 2);
    }

    static ChunkCoordinates centre(int cx, int cz) {
        return new ChunkCoordinates((cx << 4) + 16, 0, (cz << 4) + 16);
    }
}
