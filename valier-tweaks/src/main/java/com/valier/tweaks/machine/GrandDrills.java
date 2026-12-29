package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.common.UndergroundOil;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;

/** 2.22.0: what the two drills do, by GregTech's own ores and underground fluids. */
final class GrandDrills {

    private GrandDrills() {}

    // ---- fluids -----------------------------------------------------------------------------------------------------------

    /**
     * GregTech's fluid drilling rigs, one tier early: 2x2 chunks at MV, 4x4 at HV, 8x8 from EV, on 7 EU/t times 4 for each
     * tier, less a fifth. A second of drilling at a time; its veins run down as they do under GregTech's.
     */
    static final class Well extends SoloWork {

        static int range(int tier) {
            return 1 << Math.min(3, tier - 1);
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return false;
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            World w = m.getWorldObj();
            int t = m.tier(), r = range(t), x0 = Math.floorDiv(m.xCoord >> 4, r) * r, z0 = Math.floorDiv(m.zCoord >> 4, r) * r;
            FluidStack at = UndergroundOil.undergroundOil(w, m.xCoord >> 4, m.zCoord >> 4, -1);
            if (at == null || at.getFluid() == null) {
                m.why = TileSoloMachine.DRY;
                return null;
            }
            // GregTech drills 2.5 times a second at the rig's own tier, twice as often each tier over it, and half as much again
            int over = Math.max(0, t - 4);
            float part = (.5F + .25F * over) * 2.5F * (1 << Math.min(6, over));
            Fluid f = at.getFluid();
            long n = under(w, x0, z0, r, f, -part);
            if (n <= 0) {
                m.why = TileSoloMachine.DRY;
                return null;
            }
            FluidStack all = new FluidStack(f, (int) Math.min(n, Integer.MAX_VALUE));
            if (!m.fits(null, new FluidStack[] { all }, 1)) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            under(w, x0, z0, r, f, part);
            List<FluidStack> l = new ArrayList<>();
            l.add(all);
            return GrandWork.parts(m, GrandWork.none(), new int[0], l, GrandWork.sure(1), 1, 1, 7 << 2 * Math.min(12, t), 20);
        }

        /** What a second gives of it, from every chunk it reaches; only looked up when part is negative. */
        private static long under(World w, int x0, int z0, int r, Fluid f, float part) {
            long n = 0;
            for (int i = 0; i < r * r; i++) {
                FluidStack s = UndergroundOil.undergroundOil(w, x0 + i % r, z0 + i / r, -1);
                if (s == null || s.getFluid() != f) continue; // another vein's
                s = UndergroundOil.undergroundOil(w, x0 + i % r, z0 + i / r, part);
                if (s != null) n += s.amount;
            }
            return n;
        }

        @Override
        String note(TileSoloMachine m) {
            int r = range(m.tier());
            FluidStack at = m.length <= 0 ? null : UndergroundOil.undergroundOil(m.getWorldObj(), m.xCoord >> 4, m.zCoord >> 4, -1);
            return at == null || at.getFluid() == null ? "No fluid under this chunk" : at.getLocalizedName() + " under " + r + "x" + r + " chunks";
        }
    }

    // ---- ore ----------------------------------------------------------------------------------------------------------------

    /**
     * GregTech's ore drilling plants, one tier early and with no pipe to lower: every ore below it, in 3 chunks each way at LV,
     * 4 at HV, 6 at EV and 9 from IV on. Each ore comes out crushed, three times, with what its grinding gives beside it (likelier
     * on magic), and cobblestone goes where it was. 2,000 L of drilling fluid an ore, or 8 charge.
     * <p>
     * One chunk at a time is looked through, a few layers a tick; a chunk that isn't loaded is, and let go afterwards. Chunks
     * another team claimed are left alone.
     */
    static final class Ore extends SoloWork {

        static final int FLUID = 2_000, CHARGE = 8, LAYERS = 16, AT_ONCE = 4;
        private static final Map<Long, Boolean> ORES = new HashMap<>();

        /** Chunks each way. */
        static int range(int tier) {
            return tier >= 5 ? 9 : tier == 4 ? 6 : tier == 3 ? 4 : 3;
        }

        /** What it has found and where it looks. */
        private static final class Look {

            int cx, cz, y = -1;
            boolean open, loaded;
            /** x | z << 4 | y << 8 */
            final java.util.ArrayDeque<Integer> found = new java.util.ArrayDeque<>();
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return false;
        }

        @Override
        boolean takes(Fluid f) {
            return f == fluid();
        }

        private static Fluid fluid;

        static Fluid fluid() {
            if (fluid == null) fluid = net.minecraftforge.fluids.FluidRegistry.getFluid("liquid_drillingfluid");
            return fluid;
        }

        private static int chunks(TileSoloMachine m) {
            int r = range(m.tier());
            return 4 * r * r;
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            TileGrandMachine g = (TileGrandMachine) m;
            World w = m.getWorldObj();
            NBTTagCompound own = g.own;
            if (own.getInteger("Range") != range(m.tier())) {
                own.setInteger("Range", range(m.tier()));
                own.setInteger("At", 0);
                leave(m);
            }
            Look l = g.live instanceof Look ? (Look) g.live : null;
            if (l == null) g.live = l = new Look();
            if (l.found.isEmpty()) {
                if (l.open && l.y <= 0) { // this chunk is done
                    leave(m);
                    g.live = l = new Look();
                    own.setInteger("At", own.getInteger("At") + 1);
                }
                if (own.getInteger("At") >= chunks(m)) {
                    m.why = TileSoloMachine.DRY;
                    return null;
                }
                look(m, l, own.getInteger("At"));
                m.changed = true; // on with it next tick
                if (l.found.isEmpty()) {
                    m.why = SEEKING;
                    return null;
                }
            }
            int have = GrandWork.has(m, fluid()), free = Math.min(AT_ONCE, l.found.size());
            int n = Math.min(free, have / FLUID);
            boolean magic = n == 0;
            if (magic) n = Math.min(free, (int) (m.charge / CHARGE));
            if (n == 0) {
                m.why = TileSoloMachine.NO_MUD;
                return null;
            }
            List<ItemStack> out = new ArrayList<>();
            List<Integer> chance = new ArrayList<>();
            int did = 0;
            while (did < n && !l.found.isEmpty()) {
                int q = l.found.peek(), x = (l.cx << 4) + (q & 15), z = (l.cz << 4) + (q >> 4 & 15), y = q >> 8;
                if (!ore(w.getBlock(x, y, z), w.getBlockMetadata(x, y, z))) { // someone was here first
                    l.found.poll();
                    continue;
                }
                List<ItemStack> now = new ArrayList<>(out);
                List<Integer> how = new ArrayList<>(chance);
                for (Object d : OreManager.mineBlock(w.rand, w, x, y, z, true, m.tier() + 4, true, true)) crush(m, (ItemStack) d, now, how);
                if (now.size() > 9 && did > 0 || !m.fits(now.toArray(new ItemStack[0]), null, 1)) {
                    if (did == 0) m.why = TileRecipeMachine.FULL;
                    break;
                }
                OreManager.mineBlock(w.rand, w, x, y, z, true, m.tier() + 4, false, true);
                l.found.poll();
                out = now;
                chance = how;
                did++;
            }
            if (did == 0) {
                m.changed = true;
                if (m.why == 0) m.why = SEEKING;
                return null;
            }
            if (magic) m.charge -= did * CHARGE;
            else GrandWork.use(m, fluid(), did * FLUID);
            m.why = 0;
            int[] c = new int[chance.size()];
            for (int i = 0; i < c.length; i++) c[i] = chance.get(i);
            int t = m.tier();
            return GrandWork.parts(m, out, c, new ArrayList<>(), new int[0], 1, did, 3 << 2 * Math.min(12, t), Math.max(1, 480.0 / (1 << t)) * did);
        }

        /** What an ore gives, as its grinding would. */
        private static void crush(TileSoloMachine m, ItemStack s, List<ItemStack> out, List<Integer> chance) {
            GTRecipe r = grinds(s) ? RecipeMaps.maceratorRecipes.findRecipeQuery()
                .items(s)
                .voltage(m.volts())
                .find() : null;
            if (r == null) {
                add(out, chance, GrandWork.times(s, s.stackSize * 3), 10_000);
                return;
            }
            for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null && r.mOutputs[i].getItem() != null)
                add(out, chance, GrandWork.times(r.mOutputs[i], r.mOutputs[i].stackSize * (i == 0 ? 3 : 2)), r.getOutputChance(i));
        }

        private static void add(List<ItemStack> out, List<Integer> chance, ItemStack s, int c) {
            for (int i = 0; i < out.size(); i++) if (chance.get(i) == c && TileMachine.same(out.get(i), s) && out.get(i).stackSize + s.stackSize <= 64) {
                out.get(i).stackSize += s.stackSize;
                return;
            }
            out.add(s);
            chance.add(c);
        }

        private static boolean grinds(ItemStack s) {
            ItemData d = GTOreDictUnificator.getItemData(s);
            if (d == null || d.mPrefix == null) return true;
            OrePrefixes p = d.mPrefix;
            return p != OrePrefixes.crushed && p != OrePrefixes.dustImpure && p != OrePrefixes.dust && p != OrePrefixes.gem && p != OrePrefixes.gemChipped && p != OrePrefixes.gemExquisite
                && p != OrePrefixes.gemFlawed && p != OrePrefixes.gemFlawless && !(d.mMaterial != null && d.mMaterial.mMaterial == Materials.Oilsands);
        }

        private static boolean ore(Block b, int meta) {
            if (b == Blocks.air || b == Blocks.stone || b == Blocks.dirt || b == Blocks.bedrock || b == Blocks.netherrack || b == Blocks.end_stone) return false;
            long k = (long) Block.getIdFromBlock(b) << 32 | meta;
            Boolean is = ORES.get(k);
            if (is == null) {
                OreInfo<?> i = OreManager.getOreInfo(b, meta);
                is = i != null && i.isNatural;
                if (i != null) i.close();
                if (ORES.size() > 50_000) ORES.clear();
                ORES.put(k, is);
            }
            return is;
        }

        /** Some layers of the n-th chunk. */
        private static void look(TileSoloMachine m, Look l, int n) {
            World w = m.getWorldObj();
            if (!l.open) {
                int r = range(m.tier());
                l.cx = (m.xCoord >> 4) - r + n % (2 * r);
                l.cz = (m.zCoord >> 4) - r + n / (2 * r);
                l.open = true;
                l.y = m.yCoord - 1;
                if (!TeamScope.mayUse(m.owner, w, l.cx << 4, l.cz << 4)) {
                    l.y = 0;
                    return;
                }
                if (!w.getChunkProvider()
                    .chunkExists(l.cx, l.cz)) {
                    if (w.getChunkProvider() instanceof ChunkProviderServer) ((ChunkProviderServer) w.getChunkProvider()).loadChunk(l.cx, l.cz);
                    l.loaded = true;
                    return;
                }
            }
            Chunk c = w.getChunkFromChunkCoords(l.cx, l.cz);
            Block last = null;
            int lastMeta = -1;
            boolean was = false;
            for (int k = 0; k < LAYERS && l.y > 0; k++, l.y--) {
                if (c.getBlockStorageArray()[l.y >> 4] == null) continue;
                for (int i = 0; i < 256; i++) {
                    Block b = c.getBlock(i & 15, l.y, i >> 4);
                    if (b == Blocks.stone || b == Blocks.air) continue;
                    int meta = c.getBlockMetadata(i & 15, l.y, i >> 4);
                    if (b != last || meta != lastMeta) {
                        was = ore(b, meta);
                        last = b;
                        lastMeta = meta;
                    }
                    if (was) l.found.add(i | l.y << 8);
                }
            }
        }

        /** Lets the chunk it loaded go again, unless someone is near. */
        private static void leave(TileSoloMachine m) {
            TileGrandMachine g = (TileGrandMachine) m;
            Look l = g.live instanceof Look ? (Look) g.live : null;
            g.live = null;
            if (l == null || !l.loaded) return;
            World w = m.getWorldObj();
            if (!(w.getChunkProvider() instanceof ChunkProviderServer)) return;
            for (Object o : w.playerEntities) {
                EntityPlayer p = (EntityPlayer) o;
                if (Math.abs((int) p.posX - (l.cx << 4)) < 288 && Math.abs((int) p.posZ - (l.cz << 4)) < 288) return;
            }
            ((ChunkProviderServer) w.getChunkProvider()).unloadChunksIfNotNearSpawn(l.cx, l.cz);
        }

        @Override
        void stopped(TileSoloMachine m) {
            leave(m);
        }

        @Override
        String note(TileSoloMachine m) {
            int n = chunks(m), at = Math.min(n, ((TileGrandMachine) m).own.getInteger("At"));
            Object l = ((TileGrandMachine) m).live;
            return at >= n ? "All " + n + " chunks are done" : "Chunk " + (at + 1) + " of " + n + (l instanceof Look ? ", " + ((Look) l).found.size() + " ores found" : "");
        }

        private static final int SEEKING = TileSoloMachine.SEEKING;
    }
}
