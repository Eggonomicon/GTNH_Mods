package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;
import gtPlusPlus.core.item.chemistry.general.ItemGenericChemBase;
import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.processing.MTEIsaMill;

/** Part of {@code selftest soloworks}, 2.24.0: the ore machines on real ore, claims and protection, and what machines cost the server. */
final class OreSelfTest {

    private final SoloWorkSelfTest t;
    private final World w;
    private final int x, y, z;

    private OreSelfTest(SoloWorkSelfTest t) {
        this.t = t;
        w = t.world;
        x = t.bx + 12;
        y = t.y;
        z = t.bz + 12;
    }

    private interface Part {

        void go() throws Exception;
    }

    static void run(SoloWorkSelfTest t) {
        OreSelfTest p = new OreSelfTest(t);
        for (Part q : new Part[] { p::prospect, p::guarded, p::line, p::finishing, p::rivals, p::ticks }) {
            try {
                q.go();
            } catch (Throwable e) {
                com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] ore", e);
                check(false, "the ore machines ran without an exception (" + e + ")");
            }
            t.clear();
        }
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    /** Empty again, but for its core. */
    private static void fresh(TileSoloMachine b) {
        ItemStack core = b.slots[TileSoloMachine.CORE];
        SoloSelfTest.fresh(b);
        b.slots[TileSoloMachine.CORE] = core;
        b.eu = b.euCap();
    }

    private static ItemStack natural(String name) {
        for (ItemStack s : OreDictionary.getOres(name)) {
            Block b = Block.getBlockFromItem(s.getItem());
            if (b == null || b == Blocks.air) continue;
            OreInfo<?> i = OreManager.getOreInfo(b, s.getItemDamage());
            boolean is = i != null && i.isNatural;
            if (i != null) i.close();
            if (is) return new ItemStack(s.getItem(), 1, s.getItemDamage());
        }
        return null;
    }

    private void ore(int dx, int dy, int dz, ItemStack s) {
        w.setBlock(x + dx, y + dy, z + dz, Block.getBlockFromItem(s.getItem()), s.getItemDamage(), 2);
    }

    private boolean gone(int dx, int dy, int dz) {
        return !GrandDrills.Ore.ore(w.getBlock(x + dx, y + dy, z + dz), w.getBlockMetadata(x + dx, y + dy, z + dz));
    }

    private static void step(TileSoloMachine b, int n) {
        for (int i = 0; i < n; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
    }

    private static int out(TileSoloMachine b) {
        int n = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (b.slots[i] != null) n += b.slots[i].stackSize;
        return n;
    }

    private static void empty(TileSoloMachine b) {
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) b.slots[i] = null;
    }

    private TileSoloMachine prospector(int tier) {
        TileSoloMachine b = t.machine(SoloKind.PROSPECTOR, x, z);
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.eu = b.euCap();
        return b;
    }

    // ---- the prospector -------------------------------------------------------------------------------------------------

    private void prospect() {
        java.util.Set<Long> seen = new java.util.HashSet<>();
        int side = 2 * Prospector.range(3) + 1;
        boolean rings = true;
        for (int i = 0; i < side * side; i++) {
            int[] c = Prospector.column(i);
            rings &= Math.abs(c[0]) <= side / 2 && Math.abs(c[1]) <= side / 2 && seen.add((long) c[0] << 32 ^ c[1] & 0xffffffffL);
        }
        check(rings && seen.size() == side * side, "its rings go over every column in reach once (" + seen.size() + " of " + side * side + ")");

        ItemStack iron = natural("oreIron");
        if (iron == null) {
            check(false, "a natural iron ore");
            return;
        }
        TileSoloMachine b = prospector(1);
        int[][] at = { { 0, -1, 0 }, { 1, -1, 0 }, { -1, -2, 1 }, { 0, -1, -2 } };
        for (int[] c : at) ore(c[0], c[1], c[2], iron);
        ore(0, 1, 2, iron); // above it: not its business
        int n = 0, got = 0;
        boolean early = false, all = false;
        for (; n < 30_000 && !all; n++) {
            step(b, 1);
            if (n == 45) early = gone(0, -1, 0);
            got += out(b);
            empty(b);
            all = true;
            for (int[] c : at) all &= gone(c[0], c[1], c[2]);
        }
        check(early && all && got >= at.length && !gone(0, 1, 2), "Prospector: ore under it within 45 ticks, then the ore round it (" + b.finished + " ores, " + got + " items in " + n + " ticks); ore above it stays");

        // saved in the middle of a job and in the middle of its search
        b = prospector(1);
        ore(0, -1, 0, iron);
        step(b, 20);
        NBTTagCompound tag = new NBTTagCompound();
        b.writeToNBT(tag);
        boolean mid = b.job != null && !gone(0, -1, 0);
        TileSoloMachine c = prospector(1);
        c.readFromNBT(tag);
        ore(0, -1, 0, iron);
        step(c, 40);
        check(mid && gone(0, -1, 0) && c.finished == 1 && out(c) > 0, "saved halfway through an ore, it finishes that ore after loading (" + c.finished + ")");

        // another block came in its place, and no room
        b = prospector(1);
        ore(0, -1, 0, iron);
        step(b, 20);
        w.setBlock(x, y - 1, z, Blocks.chest, 0, 2);
        step(b, 40);
        boolean swapped = w.getBlock(x, y - 1, z) == Blocks.chest && out(b) == 0;
        w.setBlockToAir(x, y - 1, z);
        b = prospector(1);
        ore(0, -1, 0, iron);
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) b.slots[i] = new ItemStack(Blocks.dirt, 64);
        step(b, 100);
        boolean full = b.status == TileRecipeMachine.FULL && !gone(0, -1, 0) && b.finished == 0;
        empty(b);
        b.changed = true;
        step(b, 60);
        check(swapped && full && gone(0, -1, 0), "a chest put where the ore was stays and gives nothing; with full slots it waits, and goes on once there is room (" + swapped + full + ")");

        // speed and EU beside GregTech's miners: one ore every 160, 80, 40 and 20 ticks at 8, 32, 128 and 512 EU a tick
        int[] speed = { 160, 80, 40, 20 }, use = { 8, 32, 128, 512 };
        String s = "";
        for (int tier = 1; tier <= 4; tier++) {
            b = prospector(tier);
            int ticks = 0;
            double eu = 0;
            for (int i = 0; i < 20; i++) {
                ore(0, -1, 0, iron);
                b.prospectAt = 0;
                b.prospectY = -1;
                b.changed = true;
                empty(b);
                while (!gone(0, -1, 0) && ticks < 20_000) {
                    b.eu = b.euCap();
                    b.updateEntity();
                    eu += b.euCap() - b.eu;
                    ticks++;
                }
            }
            double each = ticks / 20.0, power = eu / 20;
            SelfTest.log(String.format("RIVAL Prospector at %s: an ore every %.1f ticks for %.0f EU; GregTech's miner %d ticks, %d EU", ItemVoltageCore.NAME[tier], each, power, speed[tier - 1], speed[tier - 1] * use[tier - 1]));
            if (each > speed[tier - 1] / 3.0 || power > .5 * speed[tier - 1] * use[tier - 1]) s += ItemVoltageCore.NAME[tier] + "; ";
        }
        check(s.isEmpty(), "at least three times as fast as GregTech's miners on less than half the EU an ore (" + s + ")");
        w.setBlockToAir(x, y - 1, z);
    }

    private void guarded() {
        ItemStack iron = natural("oreIron");
        TileSoloMachine b = prospector(1);
        EarlySelfTest.Claim no = new EarlySelfTest.Claim();
        no.x = x;
        no.y = y - 1;
        no.z = z;
        ore(0, -1, 0, iron);
        ore(1, -1, 0, iron);
        MinecraftForge.EVENT_BUS.register(no);
        int n = 0;
        try {
            for (; n < 30_000 && !gone(1, -1, 0); n++) {
                step(b, 1);
                empty(b);
            }
        } finally {
            MinecraftForge.EVENT_BUS.unregister(no);
        }
        check(!gone(0, -1, 0) && no.asked == 1 && gone(1, -1, 0), "an ore whose breaking is refused stays, is asked for once, and it goes on to the next (" + no.asked + ")");
        w.setBlockToAir(x, y - 1, z);
        b = prospector(1);
        b.owner = null;
        ore(0, -1, 0, iron);
        step(b, 100);
        check(!gone(0, -1, 0) && b.finished == 0, "without an owner it takes nothing");
        w.setBlockToAir(x, y - 1, z);
        if (Loader.isModLoaded("serverutilities")) Su.claims(this, iron);
        else SelfTest.log("NOTE no ServerUtilities: claims not tested");
    }

    /** A real claim of another team's. */
    private static final class Su {

        static void claims(OreSelfTest o, ItemStack iron) {
            serverutils.lib.data.ForgeTeam team = serverutils.lib.data.Universe.get()
                .getTeam("vtweaksore");
            if (team == null || !team.isValid()) MinecraftServer.getServer()
                .getCommandManager()
                .executeCommand(MinecraftServer.getServer(), "team create_server_team vtweaksore");
            team = serverutils.lib.data.Universe.get()
                .getTeam("vtweaksore");
            if (team == null || !team.isValid() || !serverutils.data.ClaimedChunks.isActive()) {
                check(false, "a team and chunk claiming to test with");
                return;
            }
            TileSoloMachine b = o.prospector(1);
            serverutils.lib.math.ChunkDimPos pos = new serverutils.lib.math.ChunkDimPos(o.x >> 4, o.z >> 4, o.w.provider.dimensionId);
            serverutils.data.ClaimedChunks.instance.addChunk(new serverutils.data.ClaimedChunk(pos, serverutils.data.ServerUtilitiesTeamData.get(team)));
            serverutils.data.ClaimedChunks.instance.processQueue();
            boolean kept, freed;
            try {
                o.ore(0, -1, 0, iron);
                step(b, 200);
                kept = !o.gone(0, -1, 0); // it may take ore in the free chunks beside it
                SelfTest.log("claim at " + pos + ": team " + serverutils.data.ClaimedChunks.instance.getChunkTeam(pos) + ", owner " + serverutils.lib.data.Universe.get().getPlayer(b.owner) + ", may mine " + com.valier.tweaks.pipe.TeamScope.mayMine(b.owner, o.w, o.x, o.z) + ", finished " + b.finished + ", at " + b.prospectAt + "/" + b.prospectY);
            } finally {
                serverutils.data.ClaimedChunks.instance.removeChunk(pos);
                serverutils.data.ClaimedChunks.instance.processQueue();
            }
            b = o.prospector(1);
            step(b, 60);
            freed = o.gone(0, -1, 0);
            check(kept && freed, "ore in a chunk another team claimed is left alone, and taken once the claim is gone (" + kept + freed + ")");
        }
    }

    // ---- the ore line ---------------------------------------------------------------------------------------------------

    private TileGrandMachine large(GrandKind k, int tier) {
        MachineShots.grand(w, x, y, z, k, 2, true);
        TileGrandMachine b = (TileGrandMachine) w.getTileEntity(x, y, z);
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.check();
        b.eu = b.euCap();
        return b;
    }

    private static final String[] FEED = { "oreIron", "oreCopper", "oreGold", "oreTin", "oreDiamond", "oreLead", "oreNickel", "oreRuby" };

    private static FluidStack[] baths() {
        return new FluidStack[] { new FluidStack(FluidRegistry.WATER, 1), Materials.Mercury.getFluid(1), Materials.SodiumPersulfate.getFluid(1) };
    }

    /** Fills it with ore of the first kind this route takes; that ore, or null. */
    private static ItemStack feed(TileGrandMachine b, int mode) {
        for (String name : FEED) for (FluidStack bath : baths()) {
            ItemStack ore = natural(name);
            if (ore == null) continue;
            fresh(b);
            b.mode = mode;
            for (int i = 0; i < TileRecipeMachine.IN; i++) {
                b.slots[i] = ore.copy();
                b.slots[i].stackSize = 64;
            }
            b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap());
            if (bath.getFluid() != FluidRegistry.WATER) b.fluidIn[1] = new FluidStack(bath.getFluid(), b.fluidCap());
            b.eu = b.euCap();
            step(b, 2);
            if (b.job != null) return ore;
        }
        return null;
    }

    private static int left(TileSoloMachine b) {
        int n = 0;
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (b.slots[i] != null) n += b.slots[i].stackSize;
        return n;
    }

    private void line() {
        String bad = "", said = "";
        TileGrandMachine b = large(GrandKind.LAPIDARY, 4);
        for (int mode = 0; mode < GrandKind.LAPIDARY.modes().length; mode++) {
            ItemStack ore = feed(b, mode);
            String name = GrandKind.LAPIDARY.modes()[mode];
            if (ore == null) {
                bad += name + " takes none of the ores (status " + b.status + "); ";
                continue;
            }
            int p = b.job.count(), used = TileRecipeMachine.IN * 64 - left(b);
            double total = b.job.total;
            for (int i = 0; i < 20_000 && b.finished == 0; i++) step(b, 1);
            said += String.format("%s: %d %s in %.0f ticks to %d items; ", name, used, ore.getDisplayName(), total, out(b));
            if (b.finished < p || p < 32 || out(b) < used) bad += name + " made " + out(b) + " of " + used + " (" + p + " at once); ";
        }
        SelfTest.log("Lapidary Works at EV: " + said);
        check(bad.isEmpty(), "all seven routes run whole loads of ore (" + bad + ")");

        // two ores step by step, against one run
        bad = "";
        for (String name : new String[] { "oreIron", "oreCopper" }) {
            ItemStack ore = natural(name);
            double want = 1;
            ItemStack at = ore.copy();
            for (RecipeMap<?> map : new RecipeMap<?>[] { RecipeMaps.maceratorRecipes, RecipeMaps.maceratorRecipes, RecipeMaps.centrifugeRecipes }) {
                ItemStack in = at.copy();
                in.stackSize = 64;
                GTRecipe r = SteamRecipes.find(map, new ItemStack[] { in }, new FluidStack[0], 2048, null);
                want *= r.mOutputs[0].stackSize / (double) r.mInputs[0].stackSize;
                at = r.mOutputs[0].copy();
            }
            fresh(b);
            b.mode = 2;
            b.slots[0] = ore.copy();
            b.slots[0].stackSize = 64;
            b.changed = true;
            for (int i = 0; i < 20_000 && b.finished < 64; i++) step(b, 1);
            int got = 0;
            for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) if (b.slots[i] != null && b.slots[i].isItemEqual(at)) got += b.slots[i].stackSize;
            SelfTest.log(name + " dry: 64 give " + got + " " + at.getDisplayName() + ", by hand at least " + want * 64);
            if (got < want * 64 - 1e-6 || b.finished != 64 || left(b) != 0) bad += name + " " + got + " of " + want * 64 + "; ";
        }
        check(bad.isEmpty(), "64 iron ore and 64 copper ore give what the same steps by hand do (" + bad + ")");

        // no water, a low core, full slots: nothing is used
        fresh(b);
        b.slots[0] = natural("oreIron");
        b.slots[0].stackSize = 64;
        step(b, 40);
        boolean dry = b.job == null && left(b) == 64;
        b.mode = 2;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) b.slots[i] = new ItemStack(Blocks.dirt, 64);
        b.changed = true;
        step(b, 40);
        boolean full = b.job == null && left(b) == 64 && b.status == TileRecipeMachine.FULL;
        SoloSelfTest.tier(b, 3);
        empty(b);
        b.changed = true;
        step(b, 40);
        check(dry && full && b.job == null && left(b) == 64 && b.status == TileSoloMachine.BETTER_CORE, "without water, room or an EV core nothing starts and no ore is used (" + dry + full + b.status + ")");
    }

    // ---- milling and flotation --------------------------------------------------------------------------------------------

    private static GTRecipe first(RecipeMap<?> map, String not) {
        for (GTRecipe r : map.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe && r.mEUt <= 2048 && (not == null || !milled(r).equals(not))) return r;
        return null;
    }

    private static String milled(GTRecipe r) {
        for (ItemStack s : r.mInputs) if (s != null) for (int id : OreDictionary.getOreIDs(s)) if (OreDictionary.getOreName(id)
            .startsWith("milled")) return OreDictionary.getOreName(id);
        return "";
    }

    private static ItemStack ball(TileSoloMachine b) {
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (b.slots[i] != null && MTEIsaMill.isMillingBall(b.slots[i])) return b.slots[i];
        return null;
    }

    private void finishing() {
        TileGrandMachine b = large(GrandKind.MILL, 4);
        GTRecipe r = first(RecipeMaps.millingRecipes, null);
        if (r == null) {
            check(false, "a milling recipe at EV");
            return;
        }
        SoloSelfTest.load(b, r, b.parallel());
        int before = ItemGenericChemBase.getMillingBallDamage(ball(b)), max = ItemGenericChemBase.getMaxBallDurability(ball(b));
        step(b, 1);
        int n = b.job == null ? 0 : b.job.count(), after = ball(b) == null ? -1 : ItemGenericChemBase.getMillingBallDamage(ball(b));
        for (int i = 0; i < 40_000 && b.finished == 0; i++) step(b, 1);
        int want = r.mOutputs[0].stackSize * n;
        check(n == b.parallel() && after == before + 1 && out(b) >= want, "Moonfall Mill: " + n + " at once for one use of the ball, " + out(b) + " of " + want + " items");
        // the last use, no ball
        fresh(b);
        SoloSelfTest.load(b, r, 1);
        ItemGenericChemBase.getMillingBallDamage(ball(b)); // gives it its tag
        ItemGenericChemBase.setMillingBallDamage(ball(b), max - 1);
        step(b, 1);
        boolean last = b.job != null && ball(b) == null;
        fresh(b);
        SoloSelfTest.load(b, r, 1);
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (b.slots[i] != null && MTEIsaMill.isMillingBall(b.slots[i])) b.slots[i] = null;
        int held = left(b);
        step(b, 40);
        check(last && b.job == null && left(b) == held, "the ball's last use counts and ends it; without a ball nothing is used (" + last + ")");
        t.clear();

        b = large(GrandKind.FROTH, 4);
        GTRecipe a = first(RecipeMaps.flotationCellRecipes, null), other = a == null ? null : first(RecipeMaps.flotationCellRecipes, milled(a));
        if (a == null || other == null) { // most need more than EV
            for (GTRecipe q : RecipeMaps.flotationCellRecipes.getAllRecipes()) if (a == null || q.mEUt < a.mEUt) a = q;
            for (GTRecipe q : RecipeMaps.flotationCellRecipes.getAllRecipes()) if (a != null && !milled(q).equals(milled(a)) && (other == null || q.mEUt < other.mEUt)) other = q;
            if (other != null) b = large(GrandKind.FROTH, SoloSelfTest.tierFor(other));
        }
        if (a == null || other == null) {
            check(false, "two flotation recipes");
            return;
        }
        SoloSelfTest.load(b, a, 1);
        step(b, 1);
        boolean on = b.job != null;
        for (int i = 0; i < 40_000 && b.finished == 0; i++) step(b, 1);
        int wet = 0;
        for (FluidStack f : b.fluidOut) if (f != null) wet += f.amount;
        NBTTagCompound tag = new NBTTagCompound();
        b.writeToNBT(tag);
        b.readFromNBT(tag);
        b.check();
        Arrays.fill(b.slots, 0, TileRecipeMachine.IN, null);
        Arrays.fill(b.fluidIn, null);
        SoloSelfTest.load(b, other, 1);
        held = left(b);
        step(b, 40);
        check(on && wet >= a.mFluidOutputs[0].amount && b.job == null && left(b) == held, "Foamglass Cell: " + wet + " mB of froth; it keeps to its first ore, after loading too");
    }

    // ---- beside GregTech's ------------------------------------------------------------------------------------------------

    private void rivals() {
        // GregTech's ore factory does as many at once as its power allows, 30 EU a tick each, in 30, 15, 10, 20, 17, 32 and 1 s
        int[] seconds = { 30, 15, 10, 20, 17, 32, 1 };
        String s = "";
        TileGrandMachine b = large(GrandKind.LAPIDARY, 4);
        for (int tier = 4; tier <= 6; tier++) for (int mode = 0; mode < 6; mode++) {
            SoloSelfTest.tier(b, tier);
            ItemStack ore = feed(b, mode);
            if (ore == null) continue;
            FluidStack second = b.fluidIn[1] == null ? null : b.fluidIn[1].copy();
            double eu = 0;
            int ticks = 0;
            long from = -1;
            while (ticks < 12_000 && (from < 0 || b.finished - from < 4000)) {
                for (int i = 0; i < TileRecipeMachine.IN; i++) {
                    b.slots[i] = ore.copy();
                    b.slots[i].stackSize = 64;
                }
                b.fluidIn[0] = new FluidStack(FluidRegistry.WATER, b.fluidCap());
                if (second != null) b.fluidIn[1] = new FluidStack(second.getFluid(), b.fluidCap());
                empty(b);
                Arrays.fill(b.fluidOut, null);
                b.changed = true;
                long had = b.finished;
                b.eu = b.euCap();
                b.updateEntity();
                if (from < 0) {
                    if (b.finished > had) from = b.finished;
                    continue;
                }
                eu += b.euCap() - b.eu;
                ticks++;
            }
            double ours = (b.finished - from) * 1200.0 / ticks, each = eu / Math.max(1, b.finished - from);
            double theirs = (int) (b.volts() * b.amps() / 30.0) * 60.0 / seconds[mode], cost = 30.0 * 20 * seconds[mode];
            SelfTest.log(String.format("RIVAL Lapidary Works at %s, %s: %.0f ore a minute at %.0f EU; GregTech's ore factory %.0f at %.0f (%.1fx, %.0f%% of the EU)", ItemVoltageCore.NAME[tier], GrandKind.LAPIDARY.modes()[mode], ours,
                each, theirs, cost, ours / theirs, 100 * each / cost));
            if (tier < 6 && ours < theirs * 1.2 || each > cost * .95) s += ItemVoltageCore.NAME[tier] + " " + GrandKind.LAPIDARY.modes()[mode] + "; ";
        }
        check(s.isEmpty(), "the Lapidary Works does more ore a minute than GregTech's ore factory at EV and IV on the same amps, for less EU each (" + s + ")");
    }

    /** What single blocks cost the server beside GregTech's of the same kind: 32 of each, idle and working on the same recipe. */
    private void ticks() {
        SoloKind[] kinds = { SoloKind.BENDER, SoloKind.WIREMILL, SoloKind.LATHE };
        ItemList[] theirs = { ItemList.Machine_LV_Bender, ItemList.Machine_LV_Wiremill, ItemList.Machine_LV_Lathe };
        RecipeMap<?>[] maps = { RecipeMaps.benderRecipes, RecipeMaps.wiremillRecipes, RecipeMaps.latheRecipes };
        double[] sum = new double[4];
        String s = "";
        for (int k = 0; k < kinds.length; k++) {
            GTRecipe r = null;
            for (GTRecipe q : maps[k].getAllRecipes()) if (q.mEnabled && !q.mFakeRecipe && q.mEUt <= 30 && q.mDuration >= 200 && q.mInputs.length > 0 && q.mInputs[0] != null && q.mInputs[0].stackSize <= 2 && q.mOutputs.length == 1) {
                r = q;
                break;
            }
            if (r == null) continue;
            List<TileSoloMachine> ours = new ArrayList<>();
            List<IGregTechTileEntity> gts = new ArrayList<>();
            for (int i = 0; i < 32; i++) {
                ours.add(t.machine(kinds[k], t.bx + 1 + i % 8, t.bz + 1 + i / 8));
                IGregTechTileEntity g = t.place(theirs[k].get(1), t.bx + 21 + i % 8, t.bz + 1 + i / 8);
                gts.add(g);
            }
            double[][] v = new double[2][2];
            for (int busy = 0; busy < 2; busy++) {
                v[busy][0] = v[busy][1] = 1e9;
                for (int round = -8; round < 40; round++) { // by turns, so that whatever else the PC does hits both
                    int who = round & 1;
                    long spent = 0;
                    for (int i = 0; i < 200; i++) {
                        if (i % 20 == 0) fill(ours, gts, r, busy == 1, who);
                        long t0 = System.nanoTime();
                        if (who == 0) for (TileSoloMachine b : ours) b.updateEntity();
                        else for (IGregTechTileEntity g : gts) ((TileEntity) g).updateEntity();
                        spent += System.nanoTime() - t0;
                    }
                    if (round >= 0) v[busy][who] = Math.min(v[busy][who], spent / 1000.0 / 200 / 32);
                }
            }
            long did = 0;
            for (TileSoloMachine b : ours) did += b.finished;
            SelfTest.log(String.format("TPS LV %s: ours %.2f us a tick idle and %.2f working, GregTech's %.2f and %.2f; ours does 2.5 times as much, so %.0f%% of the server time an item (%d done)", kinds[k].title, v[0][0], v[1][0], v[0][1],
                v[1][1], 100 * v[1][0] / 2.5 / v[1][1], did));
            for (int i = 0; i < 4; i++) sum[i] += v[i / 2][i % 2];
            if (did == 0 || v[1][0] / 2.5 > v[1][1]) s += kinds[k].title + "; ";
            t.clear();
        }
        check(s.isEmpty() && sum[0] < sum[1] + .1 && sum[2] < sum[3] * 1.15, String.format("together they cost the server less than GregTech's own, idle (%.2f us against %.2f) and working (%.2f against %.2f), and each less an item (%s)", sum[0], sum[1], sum[2], sum[3], s));
    }

    private static void fill(List<TileSoloMachine> ours, List<IGregTechTileEntity> gts, GTRecipe r, boolean busy, int who) {
        if (who == 0) for (TileSoloMachine b : ours) {
            b.eu = b.euCap();
            empty(b);
            if (!busy) continue;
            SoloSelfTest.load(b, r, 1);
            for (int s = 0; s < r.mInputs.length; s++) if (b.slots[s] != null && r.mInputs[s].stackSize > 0) b.slots[s].stackSize = 64;
        }
        else for (IGregTechTileEntity g : gts) {
            MTEBasicMachine m = (MTEBasicMachine) g.getMetaTileEntity();
            g.increaseStoredEnergyUnits(512, true);
            g.setInventorySlotContents(m.getOutputSlot(), null);
            if (busy) for (int s = 0; s < r.mInputs.length; s++) {
                ItemStack in = GTUtility.copyAmount(SoloSelfTest.circuit(r.mInputs[s]) ? 1 : 64, r.mInputs[s]);
                g.setInventorySlotContents(m.getInputSlot() + s, in);
            }
        }
    }
}
