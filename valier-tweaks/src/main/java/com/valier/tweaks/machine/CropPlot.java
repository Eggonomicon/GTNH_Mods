package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.cropsnh.api.ICropStickTile;
import com.gtnewhorizon.cropsnh.api.IPotencyData;
import com.gtnewhorizon.cropsnh.farming.registries.FertilizerRegistry;
import com.gtnewhorizon.cropsnh.farming.registries.WeedEXRegistry;
import com.gtnewhorizon.cropsnh.handler.ConfigurationHandler;
import com.mojang.authlib.GameProfile;
import com.valier.tweaks.pipe.TeamScope;

/**
 * CropsNH sticks in the world (loaded only with it). One round tends the whole field: it harvests, waters, feeds and weeds, once in the 256
 * ticks a crop takes to grow a step; CropsNH's manager goes over all of its sticks every 50. Where the sticks are is looked up once a
 * minute from the chunks' own lists. What a round brings in is given out when it is paid.
 */
final class CropPlot {

    static final int ROUND = 256;
    private static final int LOOK = 1200, LOOK_EMPTY = 200, FULL_AT = 200, LOW = 180, FEED = 200, WEED_LOW = 75, WEED_DOSE = 10;

    /** The sticks it tends: x, y, z of each; when they were looked up. */
    private static final class Field {

        int[] at = new int[0];
        long when;
        int tier, facing;
    }

    private CropPlot() {}

    /** The Crop Manager's reach each way, the same as CropsNH's: 5 at LV and 2 more a tier. */
    static int reach(int tier) {
        return 3 + 2 * tier;
    }

    static int sticks(TileSoloMachine m) {
        return m.farm instanceof Field ? ((Field) m.farm).at.length / 3 : 0;
    }

    private static boolean may(TileSoloMachine m, WorldServer w, FakePlayer p, int x, int y, int z) {
        return !MinecraftServer.getServer()
            .isBlockProtected(w, x, y, z, p) && w.canMineBlock(p, x, y, z);
    }

    private static FakePlayer farmer(WorldServer w) {
        // Forge 1.7.10 keeps these for good: one a dimension
        return FakePlayerFactory
            .get(w, new GameProfile(new UUID(0xcbd834b0ac654066L, 0x9a03435700000000L | w.provider.dimensionId & 0xffffffffL), "[ValierFarm]"));
    }

    private static int[] look(TileSoloMachine m, WorldServer w, int width) {
        List<int[]> l = new ArrayList<>();
        FakePlayer p = farmer(w);
        if (width > 0) {
            for (int i = 0; i < width * width; i++) {
                int[] o = Shape.offset(m.facing, i % width - width / 2, 1, 1 + i / width);
                int x = m.xCoord + o[0], z = m.zCoord + o[2];
                if (w.blockExists(x, m.yCoord, z) && TeamScope.mayMine(m.owner, w, x, z) && w.getTileEntity(x, m.yCoord, z) instanceof ICropStickTile
                    && may(m, w, p, x, m.yCoord, z)) l.add(new int[] { x, m.yCoord, z });
            }
        } else {
            int r = reach(m.tier()), x0 = m.xCoord - r, x1 = m.xCoord + r, z0 = m.zCoord - r, z1 = m.zCoord + r;
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
                if (!w.blockExists(cx << 4, 64, cz << 4) || !TeamScope.mayMine(m.owner, w, cx << 4, cz << 4)) continue;
                Chunk c = w.getChunkFromChunkCoords(cx, cz);
                for (Object v : c.chunkTileEntityMap.values()) {
                    if (!(v instanceof ICropStickTile)) continue;
                    TileEntity t = (TileEntity) v;
                    if (t.xCoord >= x0 && t.xCoord <= x1 && t.zCoord >= z0 && t.zCoord <= z1 && Math.abs(t.yCoord - m.yCoord) <= 2
                        && may(m, w, p, t.xCoord, t.yCoord, t.zCoord)) l.add(new int[] { t.xCoord, t.yCoord, t.zCoord });
                }
            }
        }
        int[] at = new int[l.size() * 3];
        for (int i = 0; i < at.length; i++) at[i] = l.get(i / 3)[i % 3];
        return at;
    }

    private static int[] field(TileSoloMachine m, WorldServer w, int width) {
        Field f = m.farm instanceof Field ? (Field) m.farm : null;
        long now = w.getTotalWorldTime();
        if (f == null || f.tier != m.tier() || f.facing != m.facing || now < f.when || now - f.when >= (f.at.length == 0 ? LOOK_EMPTY : LOOK)) {
            f = new Field();
            f.at = look(m, w, width);
            f.when = now;
            f.tier = m.tier();
            f.facing = m.facing;
            m.farm = f;
        }
        return f.at;
    }

    /** Takes up to so much of what a fluid is good for from the tanks: how much it got. {@code kind}: 0 water, 1 fertilizer, 2 Weed-EX. */
    private static int draw(TileSoloMachine m, int kind, int want) {
        int got = 0;
        for (int i = 0; i < m.fluidIn.length && got < want; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null || f.tag != null || f.amount <= 0) continue;
            int units = 1, worth = 1;
            if (kind == 0) {
                if (f.getFluid() != FluidRegistry.WATER) continue;
            } else {
                IPotencyData d = (kind == 1 ? FertilizerRegistry.instance : WeedEXRegistry.instance).getPotency(f.getFluid());
                if (d == null || d.getUnitsConsumedPerApplication() <= 0 || d.getPotency() <= 0) continue;
                units = d.getUnitsConsumedPerApplication();
                worth = d.getPotency();
            }
            int doses = Math.min(f.amount / units, (want - got + worth - 1) / worth);
            got += doses * worth;
            f.amount -= doses * units;
            if (f.amount <= 0) m.fluidIn[i] = null;
        }
        return got;
    }

    private static boolean room(TileSoloMachine m, List<ItemStack> out, ICropStickTile crop) {
        int free = 0, need = crop.getSeed()
            .getCrop()
            .getDropTable()
            .size() + 1;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (m.slots[i] == null) free++;
        for (ItemStack s : out) need += (s.stackSize + s.getMaxStackSize() - 1) / s.getMaxStackSize();
        if (need <= free || free > 0 && !m.holding && need <= free + TileRecipeMachine.HOLD) return true;
        List<ItemStack> all = new ArrayList<>(out);
        for (ItemStack s : crop.getSeed()
            .getCrop()
            .getDropTable()
            .keySet()) {
            ItemStack q = s.copy();
            q.stackSize = 16 * Math.max(1, s.stackSize);
            all.add(q);
        }
        return m.fits(all.toArray(new ItemStack[0]), null, 1);
    }

    /** {@code width}: of the bed inside a multiblock, or 0 for the field round a Crop Manager. */
    static TileRecipeMachine.Job start(TileSoloMachine m, int width, boolean growth) {
        World world = m.getWorldObj();
        if (!(world instanceof WorldServer) || m.owner == null || m.eu <= 0) return null;
        WorldServer w = (WorldServer) world;
        int[] at = field(m, w, width);
        boolean magic = m.overclock > 0 && m.charge >= Math.max(1, m.drain(m.overclock));
        int steps = (growth ? 1 : 0) + (magic ? 1 : 0), harvests = 0, cares = 0;
        double bonus = 1.15 + .05 * m.tier() + (magic ? .25 * m.overclock : 0);
        boolean full = false, dry = false;
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < at.length; i += 3) {
            if (!w.blockExists(at[i], at[i + 1], at[i + 2])) continue;
            TileEntity t = w.getTileEntity(at[i], at[i + 1], at[i + 2]);
            if (!(t instanceof ICropStickTile) || t.isInvalid()) continue;
            ICropStickTile crop = (ICropStickTile) t;
            boolean did = false;
            if (crop.getWaterStorage() <= LOW) {
                int n = draw(m, 0, FULL_AT - crop.getWaterStorage());
                if (n > 0) did = crop.addWater(n, LOW, FULL_AT, false);
                else dry = true;
            }
            if (crop.getFertilizerStorage() <= LOW) {
                int n = draw(m, 1, FEED - crop.getFertilizerStorage());
                if (n > 0) did |= crop.addFertilizer(n, LOW, FEED, false);
            }
            if (crop.getWeedExStorage() <= WEED_LOW && draw(m, 2, WEED_DOSE) > 0) did |= crop.addWeedEx(75, WEED_LOW, 150, false);
            if (did) cares++;
            if (!crop.hasCrop() || crop.getSeed() == null) continue;
            if (crop.canHarvest()) {
                if (!room(m, out, crop)) full = true;
                else {
                    List<ItemStack> l = crop.harvest(bonus);
                    if (l != null) for (ItemStack s : l) if (s != null && s.getItem() != null && s.stackSize > 0) SoloWork.merge(out, s);
                    harvests++;
                    did = true;
                }
            } else if (steps > 0 && !crop.isMature() && crop.canGrow()) {
                int all = crop.getSeed()
                    .getCrop()
                    .getGrowthDuration(), more = (int) (crop.calcGrowthRate() * ConfigurationHandler.growthMultiplier) * steps;
                if (more > 0) {
                    crop.setGrowthProgress(Math.min(all, crop.getGrowthProgress() + more));
                    if (growth) cares++; // on magic alone it costs no EU
                    did = true;
                }
            }
            if (did) {
                crop.updateState();
                t.markDirty();
            }
        }
        if (harvests + cares == 0) {
            m.why = full ? TileRecipeMachine.FULL : dry ? TileSoloMachine.NO_WATER : 0;
            return null;
        }
        TileRecipeMachine.Job j = SoloWork.job(m, out, 1, 1, 1);
        j.total = ROUND;
        j.power = (3 * harvests + .75 * cares) / ROUND; // CropsNH's takes 4 and 1 EU at LV, and four times that a tier
        m.saveSoon();
        return j;
    }
}
