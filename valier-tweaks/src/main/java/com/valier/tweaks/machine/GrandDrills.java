package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.world.WorldServer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;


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
     * Scan loaded, authorized chunks only. Retry deferred positions without claiming chunk tickets.
     */
    static final class Ore extends SoloWork {

        static final int FLUID = 2_000, CHARGE = 8, LAYERS = 16, AT_ONCE = 4;
        private static final Map<Long, Boolean> ORES = new HashMap<>();

        /** Chunks each way. */
        static int range(int tier) {
            return tier >= 5 ? 9 : tier == 4 ? 6 : tier == 3 ? 4 : 3;
        }

        private static final String LATER = "OreDeferred97";
        private static final class Look {
            final OreAccess access;
            int at=-1,cx,cz,y,retry;
            boolean busy,later;
            java.lang.ref.WeakReference<Chunk> target;
            // id << 32 | metadata << 16 | y << 8 | z << 4 | x. One 16-layer slice at most.
            final java.util.ArrayDeque<Long> found = new java.util.ArrayDeque<>();

            Look(OreAccess a) { access=a; }
            void done(TileGrandMachine m,boolean defer) {
                int n=chunks(m),size=(n+31)/32;
                int[] bits=m.own.getIntArray(LATER);
                if (bits.length==size || defer) {
                    int[] b=java.util.Arrays.copyOf(bits,size);
                    if (defer) b[at>>>5]|=1<<(at&31);
                    else b[at>>>5]&=~(1<<(at&31));
                    if (!java.util.Arrays.equals(b,bits)) {
                        m.own.setIntArray(LATER,b);
                        m.saveSoon();
                    }
                }
                if (m.own.getInteger("At")==at) {
                    m.own.setInteger("At",at+1);
                    m.saveSoon();
                    m.changed=true;
                }
                found.clear();
                at=-1;
                target=null;
                later=false;
            }
        }

        private static int pending(TileGrandMachine g,int from) {
            int[] retry=g.own.getIntArray(LATER);
            if (retry.length==0) return -1;
            int n=chunks(g);
            for(int j=0;j<n;j++) {
                int i=(from+j)%n;
                if ((i>>>5)<retry.length && (retry[i>>>5]&(1<<(i&31)))!=0) return i;
            }
            return -1;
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
            if (!(m instanceof TileGrandMachine) || !(m.getWorldObj() instanceof WorldServer)) return null;
            TileGrandMachine g=(TileGrandMachine)m;
            Look l=g.live instanceof Look ? (Look)g.live : null;
            if (l!=null && l.busy) return null;
            if (l==null) l=new Look(new OreAccess(g,(WorldServer)m.getWorldObj()));
            if (!l.access.ready(g)) {
                leave(m);
                m.why=SEEKING;
                return null;
            }
            g.live=l;
            l.busy=true;
            try {
                return next(g,l);
            } finally {
                l.busy=false;
            }
        }

        private TileRecipeMachine.Job next(TileGrandMachine m,Look l) {
            WorldServer w=l.access.world;
            NBTTagCompound own=m.own;
            int r=range(m.tier()), nChunks=chunks(m);
            if (own.getInteger("Range")!=r || own.getInteger("At")<0 || own.getInteger("At")>nChunks) {
                own.setInteger("Range",r);
                own.setInteger("At",0);
                own.removeTag(LATER);
                l.at=-1;
                l.target=null;
                l.found.clear();
                l.later=false;
                m.saveSoon();
            }
            m.why=SEEKING;
            if (l.at!=-1 && l.y<=0 && l.found.isEmpty()) {
                l.done(m,l.later);
                return null;
            }
            if (l.at<0) {
                int at=own.getInteger("At");
                if (at==nChunks) {
                    at=pending(m,l.retry);
                    if (at<0) {
                        m.why=TileSoloMachine.DRY;
                        return null;
                    }
                    l.retry=(at+1)%nChunks;
                }
                l.at=at;
                l.cx=(m.xCoord>>4)-r+at%(2*r);
                l.cz=(m.zCoord>>4)-r+at/(2*r);
                l.y=m.yCoord-1;
            }
            Chunk chunk=l.access.permitted(l.cx,l.cz);
            if (chunk==null || l.target!=null && l.target.get()!=chunk) {
                l.done(m,true);
                return null;
            }
            if (l.target==null) l.target=new java.lang.ref.WeakReference<>(chunk);
            if (l.found.isEmpty()) {
                look(chunk,l);
                if (l.found.isEmpty()) {
                    m.changed=true;
                    return null;
                }
            }
            int have=GrandWork.has(m,fluid()),free=Math.min(AT_ONCE,l.found.size());
            int n=Math.min(free,have/FLUID);
            boolean magic=n==0;
            if (magic) n=(int)Math.min(free,m.charge/CHARGE);
            if (n<=0) {
                m.why=TileSoloMachine.NO_MUD;
                return null;
            }
            List<ItemStack> out=new ArrayList<>();
            List<Integer> chance=new ArrayList<>();
            int did=0;
            for(int tries=0; tries<AT_ONCE && did<n && !l.found.isEmpty();tries++) {
                if (m.live!=l) break;
                long raw=l.found.peek();
                int q=(int)raw, x=(l.cx<<4)+(q&15), z=(l.cz<<4)+(q>>4&15), y=q>>8&255;
                Block b=Block.getBlockById((int)(raw>>>32));
                int meta=q>>>16;
                if (b==null || !l.access.current(m,chunk,x,y,z,b,meta)) {
                    l.found.poll();
                    l.later=true;
                    continue;
                }
                List<ItemStack> now=new ArrayList<>(out.size()+2);
                for (ItemStack prior:out) now.add(prior.copy());
                List<Integer> how=new ArrayList<>(chance);
                boolean drops=false;
                for (Object d:OreManager.mineBlock(w.rand,w,x,y,z,true,m.tier()+4,true,true)) {
                    if (!(d instanceof ItemStack) || ((ItemStack)d).stackSize<=0) continue;
                    crush(m,(ItemStack)d,now,how);
                    drops=true;
                }
                if (!drops || now.isEmpty()) {
                    l.found.poll();
                    l.later=true;
                    continue;
                }
                ItemStack[] plan=now.toArray(new ItemStack[0]);
                if (plan.length>9 || !m.fits(plan,null,1)) {
                    m.why=TileRecipeMachine.FULL;
                    break;
                }
                ImmutableBlockMeta fill=l.access.approve(m,chunk,x,y,z,b,meta);
                if (fill==null) {
                    l.found.poll();
                    l.later=true;
                    continue;
                }
                // Veto listeners may have altered the rig, its stock, output or the claim.
                if (m.live!=l || !l.access.current(m,chunk,x,y,z,b,meta)) break;
                if (!m.fits(plan,null,1)) {
                    m.why=TileRecipeMachine.FULL;
                    break;
                }
                if (!(magic ? m.charge>=CHARGE : GrandWork.has(m,fluid())>=FLUID)) {
                    m.why=TileSoloMachine.NO_MUD;
                    break;
                }
                // Native mineBlock(...,false,true) ignores failed replacements. Use its exact fill and check success.
                l.found.poll();
                if (!w.setBlock(x,y,z,fill.getBlock(),fill.getBlockMeta(),3)
                    || chunk.getBlock(x&15,y,z&15)!=fill.getBlock() || chunk.getBlockMetadata(x&15,y,z&15)!=fill.getBlockMeta()) {
                    l.later=true;
                    continue;
                }
                if (magic) m.charge-=CHARGE;
                else GrandWork.use(m,fluid(),FLUID);
                out=now;
                chance=how;
                did++;
            }
            if (did==0) {
                if (m.why==SEEKING) m.changed=true;
                return null;
            }
            m.why=0;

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

        static boolean ore(Block b, int meta) {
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

        private static void look(Chunk c,Look l) {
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
                    if (was) l.found.add((long)Block.getIdFromBlock(b)<<32 | (long)meta<<16 | i | l.y<<8);
                }
            }
        }

        private static void leave(TileSoloMachine m) {
            ((TileGrandMachine)m).live=null;
        }

        @Override
        void stopped(TileSoloMachine m) {
            leave(m);
        }

        @Override
        String note(TileSoloMachine m) {
            int n = chunks(m), at = Math.min(n, ((TileGrandMachine) m).own.getInteger("At"));
            Object l = ((TileGrandMachine) m).live;
            if (at>=n && pending((TileGrandMachine)m,0)>=0)
                return "Waiting on loaded, authorized ore chunks";
            return at >= n ? "All " + n + " chunks are done" : "Chunk " + (at + 1) + " of " + n + (l instanceof Look ? ", " + ((Look) l).found.size() + " ores found" : "");
        }

        private static final int SEEKING = TileSoloMachine.SEEKING;
    }
}
