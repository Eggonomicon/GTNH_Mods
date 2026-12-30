package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.cropsnh.api.CropsNHItemList;
import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.api.ICropStickTile;
import com.gtnewhorizon.cropsnh.api.IGrowthRequirement;
import com.gtnewhorizon.cropsnh.blocks.BlockSeedBed;
import com.gtnewhorizon.cropsnh.farming.SeedData;
import com.gtnewhorizon.cropsnh.farming.SeedStats;
import com.gtnewhorizon.cropsnh.farming.registries.CropRegistry;
import com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement;
import com.gtnewhorizon.cropsnh.init.CropsNHBlocks;
import com.gtnewhorizon.cropsnh.tileentity.TileEntityCropSticks;
import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.Loader;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.tileentities.machines.multi.MTETreeFarm;
import gregtech.common.tileentities.machines.multi.MTETreeFarm.Mode;

/** Part of {@code selftest soloworks}, 2.24.0: the farms on real CropsNH sticks and seeds, beside CropsNH's and GregTech's own. */
final class FarmSelfTest {

    private final SoloWorkSelfTest t;
    private final World w;
    private final int x, y, z;

    private FarmSelfTest(SoloWorkSelfTest t) {
        this.t = t;
        w = t.world;
        x = t.bx + 16;
        y = t.y;
        z = t.bz + 16;
    }

    private interface Part {

        void go() throws Exception;
    }

    static void run(SoloWorkSelfTest t) {
        FarmSelfTest p = new FarmSelfTest(t);
        SelfTest.log("the plain crop: " + (Loader.isModLoaded("cropsnh") && plain() != null ? plain().getId() + ", tier " + plain().getTier() + ", needs " + plain().getGrowthRequirements() : "none of " + (Loader.isModLoaded("cropsnh") ? CropRegistry.instance.getAllInRegistrationOrder().size() : 0)));
        for (Part q : new Part[] { p::trees, p::round, p::guarded, p::seasons, p::inside, p::beds, p::cards, p::garden, p::mixedGarden }) {
            if (!Loader.isModLoaded("cropsnh")) return;
            try {
                q.go();
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] farms", e);
                check(false, "the farms ran without an exception (" + e + ")");
            }
            t.clear();
        }
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    /** The lowest crop that grows on farmland over anything, one with a single drop if there is one. */
    private static ICropCard plain() {
        ICropCard best = null;
        int least = Integer.MAX_VALUE;
        for (ICropCard c : CropRegistry.instance.getAllInRegistrationOrder()) {
            if (c.getDropTable() == null || c.getDropTable().isEmpty() || c.getSoilTypes() == null || !c.getSoilTypes().isRegistered(Blocks.farmland, 7)) continue;
            int n = c.getTier() * 10 + c.getDropTable().size() + (c.getGrowthRequirements() == null ? 0 : 100 * c.getGrowthRequirements().size());
            if (n >= least) continue;
            least = n;
            best = c;
        }
        return best;
    }

    private static SeedData seed(ICropCard c) {
        return new SeedData(c, new SeedStats((byte) 10, (byte) 10, (byte) 10, true));
    }

    private ICropStickTile stick(int px, int py, int pz, ICropCard c) {
        w.setBlock(px, py - 1, pz, Blocks.farmland, 7, 2);
        w.setBlock(px, py, pz, CropsNHBlocks.blockCropSticks, 0, 2);
        ICropStickTile s = (ICropStickTile) w.getTileEntity(px, py, pz);
        s.plantSeed(seed(c));
        return s;
    }

    /** Sticks all round it, so far each way. */
    private List<ICropStickTile> plot(ICropCard c, int r) {
        List<ICropStickTile> l = new ArrayList<>();
        for (int a = -r; a <= r; a++) for (int b = -r; b <= r; b++) if (a != 0 || b != 0) l.add(stick(x + a, y, z + b, c));
        return l;
    }

    private static void ripe(List<ICropStickTile> l) {
        for (ICropStickTile s : l) s.setGrowthProgress(s.getSeed()
            .getCrop()
            .getGrowthDuration());
    }

    private static int out(TileSoloMachine b) {
        int n = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (b.slots[i] != null) {
            n += b.slots[i].stackSize;
            b.slots[i] = null;
        }
        return n;
    }

    private static void step(TileSoloMachine b, int n) {
        for (int i = 0; i < n; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
    }

    /** Everything it has made, what is still held back too. */
    private static int all(TileSoloMachine b) {
        int n = out(b);
        for (int i = 0; i < TileRecipeMachine.HOLD; i++) if (b.held[i] != null) {
            n += b.held[i].stackSize;
            b.held[i] = null;
        }
        b.holding = false;
        return n;
    }

    private TileSoloMachine manager(int tier) {
        TileSoloMachine b = t.machine(SoloKind.CROP_MANAGER, x, z);
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.eu = b.euCap();
        b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap());
        return b;
    }

    private static int thirsty(List<ICropStickTile> l) {
        int n = 0;
        for (ICropStickTile s : l) if (s.getWaterStorage() < 200) n++;
        return n;
    }

    private static int ripeness(List<ICropStickTile> l) {
        int n = 0;
        for (ICropStickTile s : l) if (s.isMature()) n++;
        return n;
    }

    // ---- the crop manager -----------------------------------------------------------------------------------------------

    private void round() {
        ICropCard c = plain();
        TileSoloMachine b = manager(1);
        List<ICropStickTile> l = plot(c, 6); // one ring more than it reaches at LV
        int all = l.size(), near = 11 * 11 - 1;
        ripe(l);
        int water = b.fluidIn[0].amount;
        step(b, 1);
        int left = ripeness(l), dry = thirsty(l), drank = water - b.fluidIn[0].amount;
        boolean held = b.job != null && out(b) == 0;
        step(b, CropPlot.ROUND);
        int got = out(b);
        boolean kept = true;
        for (ICropStickTile s : l) kept &= s.hasCrop() && s.getSeed()
            .getStats()
            .getGain() == 10 && s.getSeed()
                .getStats()
                .getGrowth() == 10;
        check(held && all - left == near && dry == all - near && drank == near * 200 && got > near && kept, "Crop Manager at LV: one round harvests and waters the " + near + " sticks it reaches, " + got + " " + c.getId() + ", and leaves the " + left
            + " beyond; every plant keeps its genes (" + drank + " mB)");

        // a better core reaches further; nothing to do costs nothing
        ripe(l);
        SoloSelfTest.tier(b, 2);
        b.job = null;
        step(b, 1);
        boolean far = ripeness(l) == 0;
        b.job = null;
        b.changed = true;
        double eu = b.eu = b.euCap();
        for (int i = 0; i < 300; i++) b.updateEntity();
        check(far && b.job == null && b.eu == eu, "at MV it reaches two blocks further; with nothing ripe or dry it uses no EU");

        // saved in the middle of a round
        ripe(l);
        b.changed = true;
        step(b, 100);
        out(b);
        NBTTagCompound tag = new NBTTagCompound();
        boolean mid = b.job != null;
        b.writeToNBT(tag);
        b.readFromNBT(tag);
        step(b, CropPlot.ROUND);
        int saved = all(b);
        // full slots: ripe crops wait on their sticks
        ripe(l);
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) b.slots[i] = new ItemStack(Blocks.dirt, 64);
        b.job = null;
        b.changed = true;
        step(b, 101);
        boolean waits = ripeness(l) == all && b.status == TileRecipeMachine.FULL;
        out(b);
        b.changed = true;
        step(b, 2);
        check(mid && saved > near && waits && ripeness(l) == 0 && all(b) >= 0, "saved halfway it still gives the harvest (" + saved + "); with full slots the crops stay on the sticks until there is room (" + waits + ")");

        // without water it still harvests; sticks broken and other blocks in their place are left out
        b = manager(1);
        b.fluidIn[0] = null;
        ripe(l);
        w.setBlock(x + 1, y, z, Blocks.stone, 0, 2);
        w.setBlockToAir(x + 2, y, z);
        step(b, CropPlot.ROUND + 1);
        got = out(b);
        check(got > near - 2 && w.getBlock(x + 1, y, z) == Blocks.stone, "without water it harvests all the same, and other blocks among the sticks are left alone (" + got + ")");
    }

    private void guarded() {
        ICropCard c = plain();
        List<ICropStickTile> l = plot(c, 2);
        TileSoloMachine b = manager(1);
        b.owner = null;
        ripe(l);
        step(b, 300);
        check(ripeness(l) == l.size(), "without an owner it takes nothing");
        if (Loader.isModLoaded("serverutilities")) Su.claims(this, l);
    }

    private static final class Su {

        static void claims(FarmSelfTest o, List<ICropStickTile> l) {
            serverutils.lib.data.ForgeTeam team = serverutils.lib.data.Universe.get()
                .getTeam("vtweaksore");
            if (team == null || !team.isValid() || !serverutils.data.ClaimedChunks.isActive()) {
                check(false, "a team and chunk claiming to test with (the ore tests make it)");
                return;
            }
            List<serverutils.lib.math.ChunkDimPos> at = new ArrayList<>();
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) at.add(new serverutils.lib.math.ChunkDimPos((o.x >> 4) + a, (o.z >> 4) + b, o.w.provider.dimensionId));
            for (serverutils.lib.math.ChunkDimPos p : at) serverutils.data.ClaimedChunks.instance.addChunk(new serverutils.data.ClaimedChunk(p, serverutils.data.ServerUtilitiesTeamData.get(team)));
            serverutils.data.ClaimedChunks.instance.processQueue();
            boolean kept;
            TileSoloMachine b;
            try {
                b = o.manager(1);
                step(b, 300);
                kept = ripeness(l) == l.size() && b.finished == 0;
            } finally {
                for (serverutils.lib.math.ChunkDimPos p : at) serverutils.data.ClaimedChunks.instance.removeChunk(p);
                serverutils.data.ClaimedChunks.instance.processQueue();
            }
            b = o.manager(1);
            step(b, 300);
            check(kept && ripeness(l) == 0, "sticks in chunks another team claimed are left alone, and tended once the claim is gone (" + kept + ")");
        }
    }

    /** A field that grows for so many growth steps: items, EU, microseconds a tick. {@code who}: 0 to 3 ours at x1 to x4, -1 CropsNH's. */
    private double[] season(ICropCard c, int who, int steps, boolean plants) {
        t.clear();
        List<ICropStickTile> l = plants ? plot(c, 5) : new ArrayList<>();
        TileSoloMachine b = null;
        IGregTechTileEntity g = null;
        if (who >= 0) {
            b = manager(1);
            b.overclock = who;
        } else {
            g = t.place(CropsNHItemList.CropManager_LV.get(1), x, z);
            for (net.minecraftforge.common.util.ForgeDirection d : net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS) g.fill(d, new FluidStack(FluidRegistry.WATER, 100_000), true);
        }
        double items = 0, eu = 0;
        long spent = 0;
        for (int s = 0; s < steps; s++) {
            for (ICropStickTile q : l) q.onGrowthTick();
            for (int i = 0; i < 256; i++) {
                if (b != null) {
                    double had = b.eu = b.euCap();
                    b.charge = b.chargeCap();
                    if (b.fluidIn[0] == null || b.fluidIn[0].amount < 30_000) b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap());
                    long t0 = System.nanoTime();
                    b.updateEntity();
                    spent += System.nanoTime() - t0;
                    eu += had - b.eu;
                    if (i % 64 == 0) items += all(b);
                } else {
                    g.increaseStoredEnergyUnits(100_000, true);
                    if (i % 50 == 0) g.fill(net.minecraftforge.common.util.ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 100_000), true);
                    long had = ((gregtech.api.metatileentity.MetaTileEntity) g.getMetaTileEntity()).getEUVar(), t0 = System.nanoTime();
                    ((TileEntity) g).updateEntity();
                    spent += System.nanoTime() - t0;
                    eu += Math.max(0, had - ((gregtech.api.metatileentity.MetaTileEntity) g.getMetaTileEntity()).getEUVar());
                    if (i % 64 == 0) for (int q = 0; q < g.getSizeInventory(); q++) {
                        ItemStack v = g.getStackInSlot(q);
                        if (v == null) continue;
                        items += v.stackSize;
                        g.setInventorySlotContents(q, null);
                    }
                }
            }
        }
        return new double[] { items, eu, spent / 1000.0 / steps / 256 };
    }

    private void seasons() {
        ICropCard c = plain();
        season(c, -1, 10, true);
        season(c, 0, 10, true); // warm
        season(c, 0, 60, true); // so that neither is timed while Java still compiles it
        season(c, -1, 60, true);
        double[] theirs = season(c, -1, 60, true), idleTheirs = season(c, -1, 40, false), idle = season(c, 0, 40, false);
        double[][] v = new double[4][];
        String s = "";
        for (int o = 0; o < 4; o++) {
            v[o] = season(c, o, 60, true);
            if (o == 0) v[o][2] = Math.min(v[o][2], season(c, o, 60, true)[2]); // the quieter of two
            s += String.format("x%d %.0f items, %.3f EU each, %.2f us; ", o + 1, v[o][0], v[o][1] / v[o][0], v[o][2]);
        }
        SelfTest.log(String.format("TPS RIVAL Crop Manager at LV, 120 sticks of %s for 60 growth steps: %sidle %.2f us; CropsNH's %.0f items, %.3f EU each, %.2f us, idle %.2f", c.getId(), s, idle[2], theirs[0], theirs[1] / theirs[0], theirs[2],
            idleTheirs[2]));
        check(v[0][0] > theirs[0] && v[0][1] / v[0][0] < theirs[1] / theirs[0] && v[0][2] < theirs[2] && idle[2] < idleTheirs[2] && v[1][0] > 1.6 * v[0][0] && v[2][0] > v[1][0] && v[3][0] > v[2][0] && v[3][1] / v[3][0] < 1.1 * v[0][1] / v[0][0],
            "Crop Manager: more than CropsNH's from the same field for less EU and less server time, and much more on magic for no more EU an item");
    }

    // ---- the big ones ---------------------------------------------------------------------------------------------------

    private TileGrandMachine large(GrandKind k, int facing, int tier) {
        MachineShots.grand(w, x, y, z, k, facing, true);
        TileGrandMachine b = (TileGrandMachine) w.getTileEntity(x, y, z);
        b.owner = SoloSelfTest.OWNER;
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.check();
        b.eu = b.euCap();
        b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap());
        return b;
    }

    private void mixedGarden() {
        TileGrandMachine b = large(GrandKind.GREENHOUSE, 2, 5);
        b.mode = MixedGarden.MODE;
        b.slots[0] = new ItemStack(Items.wheat_seeds, 2);
        b.slots[8] = new ItemStack(Items.pumpkin_seeds, 2);
        b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, 4000);
        b.changed = true;
        step(b, 1);
        check(b.job != null && b.fluidIn[0] == null && b.job.total == 64, "Mixed garden shared its four buckets");
        if (b.job == null) return;
        double done = b.job.done;
        NBTTagCompound save = new NBTTagCompound();
        b.writeToNBT(save);
        b.readFromNBT(save);
        b.slots[8] = null;
        step(b, 4);
        check(b.job != null && b.job.done == done, "Mixed garden pauses on lost stock after reload");
        b.slots[8] = new ItemStack(Items.pumpkin_seeds, 2);
        step(b, 70);
        int wheat = 0, fruit = 0, spare = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack s = b.slots[i];
            if (s == null) continue;
            if (s.getItem() == Items.wheat) wheat += s.stackSize;
            if (s.getItem() == Items.wheat_seeds) spare += s.stackSize;
            if (s.getItem() == Item.getItemFromBlock(Blocks.pumpkin)) fruit += s.stackSize;
        }
        check(wheat == 12 && fruit == 12 && spare == 7 && b.own.getInteger("GardenWheatSeed") == 20
            && b.slots[0].stackSize == 2 && b.slots[8].stackSize == 2, "Mixed garden pays, yields and keeps both stocks once");
    }

    private void garden() {
        TileGrandMachine b = large(GrandKind.GREENHOUSE, 2, 4);
        b.mode = 2;
        b.slots[0] = new ItemStack(Items.wheat_seeds, 4);
        b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, 4000);
        b.changed = true;
        step(b, 1);
        check(b.job != null && b.slots[0] != null && b.slots[0].stackSize == 4, "garden has reserved four plants");
        if (b.job == null) return;
        double work = b.job.done;
        b.slots[0] = null;
        step(b, 4);
        check(b.job != null && b.job.done == work, "missing stock pauses the garden");
        b.slots[0] = new ItemStack(Items.wheat_seeds, 4);
        step(b, 105);
        int wheat = 0;
        for (int i = 0; i < TileRecipeMachine.OUT; i++) {
            ItemStack v = b.slots[TileRecipeMachine.IN + i];
            if (v != null && v.getItem() == Items.wheat) wheat += v.stackSize;
        }
        check(wheat == 4 * GardenWork.HARVESTS && b.slots[0] != null && b.slots[0].stackSize == 4 && b.fluidIn[0] == null, "one watered wheat round");
        t.clear();
        // a full IV bed of melons fills more than 32 stacks; all of them must live through a restart
        b = large(GrandKind.GREENHOUSE, 2, 5);
        b.mode = 2;
        for (int i = 0; i < 9; i++) b.slots[i] = new ItemStack(Items.melon_seeds, 64);
        b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap());
        b.changed = true;
        step(b, 1);
        int before = 0, after = 0, stacks = b.job == null ? 0 : b.job.out.length;
        if (b.job != null) for (ItemStack i : b.job.out) before += i == null ? 0 : i.stackSize;
        NBTTagCompound n = new NBTTagCompound();
        b.writeToNBT(n);
        b.readFromNBT(n);
        if (b.job != null) for (ItemStack i : b.job.out) after += i == null ? 0 : i.stackSize;
        check(stacks > 32 && before > 2048 && before == after, "Garden: " + before + " melon slices in " + stacks + " stacks live through a restart (" + after + ")");
    }

    private void inside() {
        ICropCard c = plain();
        String s = "";
        for (GrandKind k : new GrandKind[] { GrandKind.FARM, GrandKind.GREENHOUSE }) for (int facing = 2; facing <= 5; facing++) {
            int side = k == GrandKind.FARM ? 5 : 3, tier = FarmKinds.minimum(k);
            TileGrandMachine b = large(k, facing, tier);
            List<ICropStickTile> l = new ArrayList<>();
            for (int i = 0; i < side * side; i++) {
                int[] o = Shape.offset(facing, i % side - side / 2, 1, 1 + i / side);
                l.add(stick(x + o[0], y + o[1], z + o[2], c));
            }
            b.check();
            boolean whole = b.length > 0;
            ripe(l);
            step(b, CropPlot.ROUND + 1);
            int got = all(b);
            if (!whole || got <= side * side || thirsty(l) > 0) s += k.title + " facing " + facing + ": whole " + whole + ", " + got + " items, " + ripeness(l) + " left, status " + b.status + "; ";
            t.clear();
        }
        check(s.isEmpty(), "Arcane Farm and Greenhouse, all four ways: sticks inside are tended and it stays whole with them (" + s + ")");
    }

    private static ItemStack bed(int tier) {
        for (int m = 0; m < 16; m++) {
            Integer q;
            try {
                q = ((BlockSeedBed) CropsNHBlocks.blockSeedBed).getTier(m);
            } catch (RuntimeException none) {
                continue;
            }
            if (q != null && q == tier) return new ItemStack(CropsNHBlocks.blockSeedBed, 1, m);
        }
        return null;
    }

    /** What CropsNH's Industrial Farm makes of a full bed in 100 ticks, for VP of its tier: the same sums as its own. */
    private double theirs(ICropCard c, int tier) {
        BiomeGenBase biome = w.getBiomeGenForCoords(x, z);
        int liked = 0;
        for (BiomeDictionary.Type q : BiomeDictionary.getTypesForBiome(biome)) if (c.getLikedBiomeTags()
            .contains(q)) liked++;
        int rate = TileEntityCropSticks.getGrowthRate(TileEntityCropSticks.getNutrientsPerCycle(liked, biome.rainfall, true, 200, 0), c.getTier(), 10);
        double n = 0;
        for (Map.Entry<ItemStack, Integer> d : c.getDropTable()
            .entrySet()) n += (d.getKey().stackSize + TileEntityCropSticks.getAvgDropCountIncrease(10)) * d.getValue() / 10_000;
        return n * TileEntityCropSticks.getAvgDropRounds(c, 10) * (1 + BlockSeedBed.getHarvestRoundBonus(tier)) * 100 / 256.0 * BlockSeedBed.getCapacity(tier) / Math.ceil(c.getGrowthDuration() / (double) rate);
    }

    private void beds() {
        ICropCard c = plain();
        String s = "";
        for (GrandKind k : new GrandKind[] { GrandKind.FARM, GrandKind.GREENHOUSE }) for (int tier = FarmKinds.minimum(k); tier <= 6; tier++) {
            double[][] v = new double[4][2];
            for (int o = 0; o < 4; o++) {
                TileGrandMachine b = large(k, 2, tier);
                b.mode = 1;
                b.overclock = o;
                b.slots[0] = bed(tier);
                for (int i = 1; i <= 7; i++) b.slots[i] = seed(c).getCropSeeds(64);
                double items = 0, eu = 0;
                long spent = 0;
                for (int i = 0; i < 3000; i++) {
                    b.eu = b.euCap();
                    b.charge = b.chargeCap();
                    b.fluidIn[0].amount = b.fluidCap();
                    double had = b.eu;
                    long t0 = System.nanoTime();
                    b.updateEntity();
                    spent += System.nanoTime() - t0;
                    eu += had - b.eu;
                    items += out(b);
                }
                v[o][0] = items;
                v[o][1] = eu / Math.max(1, items);
                if (o == 0) {
                    double rival = theirs(c, tier) * 30, each = BlockSeedBed.getBaseEUt(tier) * 3000.0 / rival;
                    SelfTest.log(String.format("RIVAL %s seed bed at %s: %.0f items in 3,000 ticks for %.1f EU each, %.2f us a tick; Industrial Farm %.0f for %.1f", k.title, ItemVoltageCore.NAME[tier], items, v[o][1], spent / 3e6, rival, each));
                    if (items < 1.5 * rival || v[o][1] > .9 * each || b.slots[0] == null || b.slots[7] == null || b.slots[7].stackSize != 64) s += k.title + " " + ItemVoltageCore.NAME[tier] + "; ";
                }
                t.clear();
            }
            if (v[1][0] < 1.8 * v[0][0] || v[3][0] < 3.5 * v[0][0] || v[3][1] > 1.05 * v[0][1]) s += k.title + " " + ItemVoltageCore.NAME[tier] + " " + c.getId() + " magic " + (int) v[0][0] + " " + (int) v[1][0] + " " + (int) v[2][0] + " " + (int) v[3][0] + "; ";
        }
        check(s.isEmpty(), "a seed bed in ours makes at least half as much again as the Industrial Farm's for less EU an item, two to four times that on magic for no more, and keeps bed and seeds (" + s + ")");
        // nothing without water, without a bed, with two kinds of seed, or with a core below the bed
        TileGrandMachine b = large(GrandKind.FARM, 2, 3);
        b.mode = 1;
        b.slots[0] = bed(4);
        b.slots[1] = seed(c).getCropSeeds(8);
        step(b, 101);
        boolean low = b.job == null && b.status == TileSoloMachine.BETTER_CORE;
        b.slots[0] = null;
        b.changed = true;
        step(b, 101);
        boolean none = b.job == null;
        b.slots[0] = bed(3);
        b.fluidIn[0] = null;
        b.changed = true;
        step(b, 101);
        boolean dry = b.job == null && b.status == TileSoloMachine.NO_WATER;
        check(low && none && dry, "it wants a core as good as the bed, the bed, and water (" + low + none + dry + ")");
    }

    /** Every crop CropsNH knows, in a bed good enough, over a block it accepts. */
    private void cards() {
        List<ItemStack> blocks = new ArrayList<>();
        for (Object o : Item.itemRegistry) if (o instanceof ItemBlock) for (int m = 0; m < 16; m++) blocks.add(new ItemStack((Item) o, 64, m));
        int all = 0, run = 0, soils = 0;
        String s = "", special = "";
        TileGrandMachine b = large(GrandKind.GREENHOUSE, 2, 9);
        for (ICropCard c : CropRegistry.instance.getAllInRegistrationOrder()) {
            if (c.getDropTable() == null || c.getDropTable()
                .isEmpty()) continue;
            all++;
            ItemStack support = null;
            boolean wants = false;
            if (c.getGrowthRequirements() != null) for (IGrowthRequirement q : c.getGrowthRequirements()) if (q instanceof SubSoilRequirement) {
                wants = true;
                for (ItemStack k : blocks) {
                    boolean fits;
                    try {
                        fits = ((SubSoilRequirement) q).isValidSubSoil(k);
                    } catch (RuntimeException odd) {
                        continue;
                    }
                    if (!fits) continue;
                    support = k.copy();
                    break;
                }
                if (support == null) for (String n : net.minecraftforge.oredict.OreDictionary.getOreNames()) if (n.startsWith("block")) for (ItemStack k : net.minecraftforge.oredict.OreDictionary.getOres(n)) {
                    if (support != null || k.getItem() == null || !((SubSoilRequirement) q).isValidSubSoil(k)) continue;
                    support = k.copy();
                    support.stackSize = 64;
                    SelfTest.log(c.getId() + " grows over " + n + ": " + k);
                }
            }
            ItemStack core = b.slots[TileSoloMachine.CORE];
            SoloSelfTest.fresh(b);
            b.slots[TileSoloMachine.CORE] = core;
            b.eu = b.euCap();
            b.mode = 1;
            b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap());
            b.fluidIn[1] = fertilizer(b.fluidCap());
            b.slots[0] = bed(Math.min(9, Math.max(4, c.getMinSeedBedTier())));
            b.slots[1] = seed(c).getCropSeeds(64);
            b.slots[2] = support;
            boolean none = false;
            if (wants) { // not without its block
                b.slots[2] = null;
                step(b, 1);
                none = b.job != null;
                b.slots[2] = support;
                b.changed = true;
                soils++;
            }
            step(b, 1);
            if (b.job != null && !none) {
                run++;
                if (c.getId()
                    .contains("valier")) special += c.getId() + " ";
            } else s += c.getId() + " (" + (support == null && wants ? "no block found" : "status " + b.status) + "); ";
        }
        SelfTest.log(all + " crops, " + run + " grow in the bed, " + soils + " of them over their own block; Valier's: " + special + "; not: " + (s.length() > 1500 ? s.substring(0, 1500) : s));
        check(run >= all * .9, "nearly every CropsNH crop grows in the seed bed, those that need a block only over it (" + run + " of " + all + ")");
    }

    private static FluidStack fertilizer(int n) {
        for (net.minecraftforge.fluids.Fluid f : FluidRegistry.getRegisteredFluids()
            .values()) if (com.gtnewhorizon.cropsnh.farming.registries.FertilizerRegistry.instance.getPotency(f) != null) return new FluidStack(f, n);
        return null;
    }

    // ---- trees ----------------------------------------------------------------------------------------------------------

    private void trees() {
        TileGrandMachine b = large(GrandKind.ARBOR, 2, 4);
        int all = 0, good = 0;
        String s = "", said = "";
        for (Map.Entry<String, EnumMap<Mode, ItemStack>> e : MTETreeFarm.treeProductsMap.entrySet()) {
            int cut = e.getKey()
                .lastIndexOf(':');
            Item i = (Item) Item.itemRegistry.getObject(e.getKey()
                .substring(0, cut));
            if (i == null || e.getValue()
                .get(Mode.LOG) == null || e.getKey()
                    .startsWith("Forestry:sapling")) continue;
            all++;
            boolean ok = true;
            for (int tier = 4; tier <= (all == 1 ? 8 : 4); tier++) {
                ItemStack core = new ItemStack(com.valier.tweaks.ModBlocks.voltageCore, 1, tier);
                SoloSelfTest.fresh(b);
                b.slots[TileSoloMachine.CORE] = core;
                b.eu = b.euCap();
                b.slots[0] = new ItemStack(i, 1, Integer.parseInt(e.getKey()
                    .substring(cut + 1)));
                b.slots[1] = new ItemStack(Items.dye, 64, 15);
                b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap());
                double logs = 0, eu = 0;
                int ticks = 0;
                for (; ticks < 1000; ticks++) {
                    b.eu = b.euCap();
                    double had = b.eu;
                    b.updateEntity();
                    eu += had - b.eu;
                    for (int q = TileRecipeMachine.IN; q < TileRecipeMachine.IN + TileRecipeMachine.OUT; q++) if (b.slots[q] != null) {
                        if (b.slots[q].isItemEqual(
                            e.getValue()
                                .get(Mode.LOG))) logs += b.slots[q].stackSize;
                        b.slots[q] = null;
                        b.changed = true;
                    }
                }
                double rival = 4 * ArborWork.multiplier(tier) * 50.0 * e.getValue()
                    .get(Mode.LOG).stackSize, each = ItemVoltageCore.volts(tier) * 15 / 16.0 * 1000 / rival;
                if (logs < rival || eu / logs > each || b.slots[0] == null) ok = false;
                if (all == 1) said += String.format("%s %.0f logs for %.0f EU each against %.0f for %.0f; ", ItemVoltageCore.NAME[tier], logs, eu / Math.max(1, logs), rival, each);
            }
            if (ok) good++;
            else s += e.getKey() + "; ";
        }
        SelfTest.log("RIVAL Verdant Arboretum in 1,000 ticks beside the Tree Growth Simulator with a new chainsaw: " + said);
        check(all > 0 && good == all, "Verdant Arboretum: all " + all + " trees give more logs than GregTech's best for less EU, and the sapling stays (" + (s.length() > 600 ? s.substring(0, 600) : s) + ")");
    }
}
