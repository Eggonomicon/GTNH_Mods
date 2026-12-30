package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.BlockTankBarrel;
import com.valier.tweaks.storage.ChannelRig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code valiertweaks selftest steammachines} (2.19.0): the steam machines, in an empty corner of the test world: their
 * structure, GregTech recipes run whole on each, time and steam, byproducts with and without magic, ways in and out,
 * tags, a full output, saving in the middle of a job, their cost a tick, and GregTech's own steam macerator beside ours.
 */
public final class SteamSelfTest {

    static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-steam".getBytes());
    static final String CH = "selftest-steam-";
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 60) << 4, bz = (SelfTest.CZ + 40) << 4;
    int y, ticks;
    FakePlayer player;
    String scope;

    static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    public void start() {
        keep();
        y = world.getHeightValue(bx + 8, bz + 8) + 12;
        clear();
        ChannelRig.clear(CH);
        player = new FakePlayer(world, new GameProfile(OWNER, "SteamTester"));
        player.setPosition(bx - 5, y, bz - 5);
        scope = String.valueOf(TeamScope.of(OWNER));
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    private void keep() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 4, (bz >> 4) + 4);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        keep();
        if (++ticks < 20) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            structure();
            if (cpw.mods.fml.common.Loader.isModLoaded("structurelib")) Projector.check(this); // 2.20.0
            pump();
            recipes();
            rates();
            byproducts();
            io();
            tags();
            full();
            saving();
            speed();
            Gt.compare(this);
        } catch (Throwable t) {
            com.valier.tweaks.ValierTweaks.LOG.error("[ValierTweaks SelfTest] steammachines threw", t);
            check(false, "the steam machine checks ran without an exception (" + t + ")");
        }
        clear();
        ChannelRig.clear(CH);
        SelfTest.summary();
    }

    void clear() {
        for (int x = bx - 4; x < bx + 60; x++) for (int z = bz - 4; z < bz + 60; z++) for (int h = y - 2; h < y + 7; h++)
            if (!world.isAirBlock(x, h, z)) world.setBlock(x, h, z, Blocks.air, 0, 2);
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 8, 0, bz - 8, bx + 64, 256, bz + 64))) ((net.minecraft.entity.Entity) o).setDead();
    }

    // ---- building -------------------------------------------------------------------------------------------------------

    TileSteamMachine controller(SteamKind k, int x, int z, int facing) {
        world.setBlock(x, y + 1, z, ModBlocks.steamMachine, k.ordinal(), 3);
        TileSteamMachine b = (TileSteamMachine) world.getTileEntity(x, y + 1, z);
        b.facing = facing;
        b.owner = OWNER;
        return b;
    }

    TileSteamMachine machine(SteamKind k, int x, int z, int facing, int l) {
        TileSteamMachine b = controller(k, x, z, facing);
        for (int h = 0; h <= 4; h++) for (int d = 0; d < l; d++) for (int a = -1; a <= 1; a++) {
            int p = LongShape.SHAPE.part(a, h, d, l);
            if (p < 0) continue;
            int[] o = Shape.offset(facing, a, h, d);
            world.setBlock(x + o[0], y + 1 + o[1], z + o[2], ModBlocks.machinePart, p, 3);
        }
        run(b, 12);
        return b;
    }

    static void run(TileSteamMachine b, int n) {
        for (int i = 0; i < n; i++) b.updateEntity();
    }

    static void fresh(TileSteamMachine b) {
        Arrays.fill(b.slots, null);
        Arrays.fill(b.filter, null);
        Arrays.fill(b.tags, "");
        Arrays.fill(b.fluidIn, null);
        Arrays.fill(b.fluidOut, null);
        b.charge = b.saving = b.steamPart = b.carry = 0;
        b.overclock = b.redstone = b.circuit = b.mode = 0;
        b.steam = TileSteamMachine.STEAM_CAP;
        b.job = null;
        b.last = null;
        b.finished = 0;
        b.changed = true;
        b.why = 0;
    }

    TileEntity part(TileSteamMachine b, int a, int h, int d) {
        int[] o = Shape.offset(b.facing, a, h, d);
        return world.getTileEntity(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2]);
    }

    void structure() {
        int[] n = LongShape.SHAPE.count(5);
        check(Arrays.equals(n, new int[] { 34, 7, 0, 2, 3 }), "a 5 long steam machine: 34 casings, 7 shells, 2 tanks, 3 cores (" + Arrays.toString(n) + ")");
        int[] n3 = LongShape.SHAPE.count(3), n7 = LongShape.SHAPE.count(7);
        check(Arrays.equals(n3, new int[] { 22, 3, 0, 1, 1 }) && Arrays.equals(n7, new int[] { 46, 11, 0, 3, 5 }), "the quests' shopping lists are right: 3 long " + Arrays.toString(n3) + ", 7 long "
            + Arrays.toString(n7));
        String bad = "";
        for (int l = Shape.MIN; l <= Shape.MAX; l++) for (int f = 2; f <= 5; f++) {
            SteamKind k = SteamKind.of((l + f) % SteamKind.ALL.length);
            TileSteamMachine b = machine(k, bx + 10, bz + 10, f, l);
            boolean ok = b.length == l && b.kind() == k && b.parallel() == 4 * (l - 1);
            for (int h = 0; h <= 3; h++) for (int d = 0; d < l; d++) for (int a = -1; a <= 1; a++) if (LongShape.SHAPE.part(a, h, d, l) >= 0) {
                TileEntity te = part(b, a, h, d);
                ok &= te instanceof TileMachinePart && ((TileMachinePart) te).machine() == b;
            }
            if (!ok) bad += k + " " + l + " long facing " + f + "; ";
            clear();
        }
        check(bad.isEmpty(), "every length from 3 to 7 and facing: finished, every block leads to the controller (" + bad + ")");
        TileSteamMachine b = controller(SteamKind.WASHER, bx + 10, bz + 10, 2);
        for (int k = 0; k < 5; k++) player.inventory.setInventorySlotContents(k, new ItemStack(ModBlocks.machinePart, 64, k));
        int left = b.build(player, 5);
        run(b, 3);
        int[] used = new int[5];
        for (int k = 0; k < 5; k++) {
            used[k] = 64 - (player.inventory.getStackInSlot(k) == null ? 0 : player.inventory.getStackInSlot(k).stackSize);
            player.inventory.setInventorySlotContents(k, null);
        }
        check(left == 0 && b.length == 5 && Arrays.equals(used, n), "Build it: placed from the player's inventory, exactly the blocks it needs (" + Arrays.toString(used) + ")");
        clear();
    }

    // ---- recipes --------------------------------------------------------------------------------------------------------

    /** Recipes to try: up to n, spread over the map, that this test can load by hand. */
    static List<GTRecipe> some(RecipeMap<?> map, int n) {
        List<GTRecipe> l = new ArrayList<>();
        for (GTRecipe r : map.getAllRecipes()) {
            boolean ok = r.mEnabled && !r.mFakeRecipe && r.mEUt > 0 && r.mEUt <= SteamRecipes.VOLTAGE && r.mInputs.length <= 6 && r.mFluidInputs.length <= 2
                && r.mSpecialItems == null && r.mOutputs.length + r.mFluidOutputs.length > 0 && r.mInputs.length + r.mFluidInputs.length > 0;
            for (ItemStack s : r.mInputs) ok &= s != null && s.stackSize > 0 && s.stackSize <= 8 && s.getMaxStackSize() == 64 && s.getItemDamage() != 32767;
            for (ItemStack s : r.mOutputs) ok &= s != null && s.stackSize > 0 && s.stackSize <= 32;
            for (FluidStack f : r.mFluidInputs) ok &= f != null && f.amount > 0 && f.amount <= 8000;
            for (FluidStack f : r.mFluidOutputs) ok &= f != null && f.amount > 0 && f.amount <= 8000;
            if (ok) l.add(r);
        }
        List<GTRecipe> out = new ArrayList<>();
        for (int i = 0; i < n && !l.isEmpty(); i++) out.add(l.get((int) ((long) i * l.size() / n)));
        return out;
    }

    /** What is needed for p of a recipe. */
    static void load(TileSteamMachine b, GTRecipe r, int p) {
        for (int i = 0; i < r.mInputs.length; i++) {
            b.slots[i] = r.mInputs[i].copy();
            b.slots[i].stackSize *= p;
        }
        for (int i = 0; i < r.mFluidInputs.length; i++) {
            b.fluidIn[i] = r.mFluidInputs[i].copy();
            b.fluidIn[i].amount *= p;
        }
        b.changed = true;
    }

    static int out(TileSteamMachine b, ItemStack s) {
        int n = 0;
        for (int i = TileSteamMachine.IN; i < TileSteamMachine.IN + TileSteamMachine.OUT; i++) if (b.slots[i] != null && TileMachine.same(b.slots[i], s)) n += b.slots[i].stackSize;
        return n;
    }

    private void pump() {
        check(SteamKind.WATER_PUMP.ordinal() == 8 && SteamRecipes.map(SteamKind.WATER_PUMP, 0) == null,
            "the water pump has new metadata and cannot run mixer recipes");
        for (int face = 2; face <= 5; face++) {
            TileSteamMachine b = machine(SteamKind.WATER_PUMP, bx + 10, bz + 10, face, 3);
            b.steam = 10000;
            run(b, 10);
            check(b.status == SteamWaterPump.DRY && b.steam == 10000, "no spring costs no steam, facing " + face);
            for (int d = 1; d <= 2; d++) for (int a = 0; a <= 1; a++) {
                int[] p = Shape.offset(face, a, -1, d);
                world.setBlock(b.xCoord + p[0], b.yCoord + p[1], b.zCoord + p[2], Blocks.water, 0, 2);
            }
            run(b, 10);
            check(b.steam == 9920 && b.fluidOut[0] != null && b.fluidOut[0].amount == 500
                && b.fluidOut[0].getFluid() == net.minecraftforge.fluids.FluidRegistry.WATER,
                "one pulse, 80 steam for 500 water, facing " + face);
            b.overclock = 3;
            b.charge = 40;
            b.saving = 0;
            run(b, 10);
            check(b.charge == 0 && b.steam == 9600 && b.fluidOut[0].amount == 2500 && b.pumpMagic, "paid x4 pumping");
            b.fluidOut[0].amount = b.fluidCap() - 1;
            run(b, 10);
            check(b.steam == 9600 && b.status == TileRecipeMachine.FULL, "no partial sale into a blocked tank");
            clear();
        }
    }

    void recipes() {
        for (SteamKind k : SteamKind.ALL) for (int mode = 0; mode < Math.max(1, k.modes.length); mode++) {
            RecipeMap<?> map = SteamRecipes.map(k, mode);
            String name = k.title + (k.modes.length > 0 ? " (" + k.modes[mode] + ")" : "");
            if (map == null) continue;
            TileSteamMachine b = machine(k, bx + 10, bz + 10, 2, 5);
            if (k == SteamKind.FURNACE) { // these recipes are made when asked for: smoking cooks food, blasting smelts ore
                fresh(b);
                b.mode = mode;
                ItemStack iron = new ItemStack(Blocks.iron_ore, 16), beef = new ItemStack(Items.beef, 5);
                boolean takesIron = b.valid(0, iron), takesBeef = b.valid(0, beef);
                b.slots[0] = iron;
                b.slots[1] = beef;
                run(b, 800);
                int ingots = out(b, new ItemStack(Items.iron_ingot)), steaks = out(b, new ItemStack(Items.cooked_beef));
                check(takesIron == (mode != 1) && takesBeef == (mode != 2) && ingots == (mode != 1 ? 16 : 0) && steaks == (mode != 2 ? 5 : 0),
                    name + ": of 16 iron ore and 5 beef it makes " + ingots + " ingots and " + steaks + " steaks, and pipes may bring it only what it smelts (" + takesIron + ", " + takesBeef + ")");
                clear();
                continue;
            }
            List<GTRecipe> l = some(map, 40);
            int right = 0, other = 0;
            String bad = "";
            for (GTRecipe r : l) {
                fresh(b);
                b.mode = mode;
                load(b, r, 8);
                run(b, 1);
                if (b.last != r) { // another recipe with the same inputs came first
                    other++;
                    if (b.last == null) bad += "nothing for " + (r.mOutputs.length > 0 ? r.mOutputs[0].getDisplayName() : r.mFluidOutputs[0].getLocalizedName()) + "; ";
                    continue;
                }
                int parallel = b.job == null ? (int) b.finished : b.job.parallel;
                for (int i = 0; i < 60_000 && b.job != null; i++) {
                    b.steam = TileSteamMachine.STEAM_CAP;
                    b.updateEntity();
                }
                boolean ok = b.job == null && parallel == 8 && b.finished == 8;
                for (int i = 0; i < TileSteamMachine.IN; i++) ok &= b.slots[i] == null;
                ok &= b.fluidIn[0] == null && b.fluidIn[1] == null;
                for (int i = 0; i < r.mOutputs.length; i++) {
                    int most = 0, least = 0;
                    for (int q = 0; q < r.mOutputs.length; q++) if (TileMachine.same(r.mOutputs[q], r.mOutputs[i])) {
                        most += 8 * r.mOutputs[q].stackSize;
                        if (r.getOutputChance(q) >= 10_000) least += 8 * r.mOutputs[q].stackSize;
                    }
                    int got = out(b, r.mOutputs[i]);
                    ok &= got >= least && got <= most;
                }
                for (int i = 0; i < r.mFluidOutputs.length; i++) if (r.getFluidOutputChance(i) >= 10_000)
                    ok &= b.fluidOut[i] != null && b.fluidOut[i].amount == 8 * r.mFluidOutputs[i].amount;
                if (ok) right++;
                else bad += (r.mOutputs.length > 0 ? r.mOutputs[0].getDisplayName() : "a fluid") + " (" + parallel + " at once, " + b.finished + " done); ";
            }
            check(right > 0 && bad.isEmpty() && right + other == l.size(), name + ": " + right + " GregTech recipes, 8 at once, use and give exactly what they list, with every output ("
                + other + " share their inputs with another) (" + bad + ")");
            clear();
        }
    }

    /** A macerator recipe with a byproduct of small chance. */
    static GTRecipe chancy() {
        GTRecipe best = null;
        for (GTRecipe r : some(RecipeMaps.maceratorRecipes, 100_000)) {
            if (r.mInputs.length != 1 || r.mOutputs.length < 2 || r.mInputs[0].stackSize != 1 || TileMachine.same(r.mOutputs[0], r.mOutputs[1])) continue;
            if (r.getOutputChance(1) <= 3000 && r.getOutputChance(1) >= 500 && r.mOutputs[1].stackSize == 1 && RecipeMaps.maceratorRecipes.findRecipeQuery()
                .items(r.mInputs)
                .find() == r) {
                best = r;
                if (r.mOutputs.length > 2) break;
            }
        }
        return best;
    }

    /** Runs a recipe for so many ticks with everything topped up: {recipes, steam a recipe, first outputs, second outputs, charge}. */
    double[] measure(TileSteamMachine b, GTRecipe r, int n, boolean magic) {
        double steam = 0, charge = 0;
        long first = 0, second = 0, start = b.finished;
        for (int i = 0; i < n; i++) {
            b.slots[0] = r.mInputs[0].copy();
            b.slots[0].stackSize = 64;
            for (int s = TileSteamMachine.IN; s < TileSteamMachine.IN + TileSteamMachine.OUT; s++) if (b.slots[s] != null) {
                if (TileMachine.same(b.slots[s], r.mOutputs[0])) first += b.slots[s].stackSize;
                else if (TileMachine.same(b.slots[s], r.mOutputs[1])) second += b.slots[s].stackSize;
                b.slots[s] = null;
            }
            b.steam = TileSteamMachine.STEAM_CAP;
            b.charge = magic ? 10_000 : 0;
            b.changed = true;
            b.updateEntity();
            steam += b.used;
            if (magic) charge += 10_000 - b.charge;
        }
        double did = Math.max(1, b.finished - start);
        return new double[] { did, steam / did, first / did, second / did, charge / n };
    }

    GTRecipe ore;

    void rates() {
        ore = chancy();
        check(ore != null, "a macerator recipe with a rare byproduct to test with: " + (ore == null ? "none" : ore.mInputs[0].getDisplayName() + " to " + ore.mOutputs[0].getDisplayName() + ", "
            + ore.getOutputChance(1) / 100.0 + "% " + ore.mOutputs[1].getDisplayName() + ", " + ore.mEUt + " EU/t, " + ore.mDuration + " ticks"));
        TileSteamMachine b = machine(SteamKind.MACERATOR, bx + 10, bz + 10, 2, 5);
        for (int lvl = 0; lvl < 4; lvl++) for (int magic = 0; magic < 2; magic++) {
            if (lvl == 0 && magic == 1) continue;
            fresh(b);
            b.overclock = lvl;
            double[] m = measure(b, ore, 40_000, magic == 1);
            int runs = magic == 1 ? lvl : Math.min(1, lvl);
            double want = 40_000.0 * 16 * TileSteamMachine.MULT[runs] / (ore.mDuration * TileSteamMachine.TIME),
                steam = ore.mEUt * ore.mDuration * TileSteamMachine.STEAM_PER_EU * (runs == 1 && magic == 0 ? TileSteamMachine.STOKED_STEAM / 2 : 1);
            double chance = Math.min(1, ore.getOutputChance(1) / 10_000.0 * (magic == 1 ? TileSteamMachine.BONUS[lvl] : 1));
            check(Math.abs(m[0] / want - 1) < .03 && Math.abs(m[1] / steam - 1) < .03, String.format("overclock x%d%s: %.0f recipes in 33 minutes (%.0f expected), %.0f mB of steam each (%.0f)",
                TileSteamMachine.MULT[lvl], magic == 1 ? " on magic" : "", m[0], want, m[1], steam));
            double part = 16 * chance % 1, luck = 4.5 * Math.sqrt(part * (1 - part) * m[0] / 16) / m[0]; // a batch's fraction is luck
            check(Math.abs(m[2] - ore.mOutputs[0].stackSize) < .02 && Math.abs(m[3] - chance) < luck + .001 && (magic == 0 || Math.abs(m[4] - TileSteamMachine.DRAIN[lvl]) < .01),
                String.format("  its byproduct: %.1f%% of recipes (%.1f%% expected), its main output unchanged (%.2f each)%s", 100 * m[3], 100 * chance, m[2],
                    magic == 1 ? String.format(", %.1f charge a tick", m[4]) : ""));
        }
        clear();
    }

    void byproducts() {
        TileSteamMachine b = controller(SteamKind.MACERATOR, bx + 10, bz + 10, 2);
        int most = 0, sure = 0;
        long sum = 0;
        for (int i = 0; i < 4000; i++) {
            most = Math.max(most, b.times(16, 8000, 3));
            sure += b.times(1, 10_000, 3);
            sum += b.times(1, 2500, 1);
        }
        check(most == 16 && sure == 4000 && Math.abs(sum / 4000.0 - .25) < .03, "magic never makes more of an output than the recipe lists (80% x3 gives " + most + " of 16; 25% of one gives " + sum + " of 4,000)");
        clear();
    }

    // ---- in and out ---------------------------------------------------------------------------------------------------

    void io() {
        TileSteamMachine b = machine(SteamKind.MACERATOR, bx + 10, bz + 10, 2, 5);
        fresh(b);
        TileMachinePart p = (TileMachinePart) part(b, 1, 0, 3);
        ItemStack in = ore.mInputs[0].copy();
        in.stackSize = 64;
        check(p.isItemValidForSlot(0, in) && p.canInsertItem(0, in, 1) && !p.isItemValidForSlot(0, new ItemStack(Items.egg)) && !p.isItemValidForSlot(TileSteamMachine.IN, in)
            && p.isItemValidForSlot(TileSteamMachine.IN + TileSteamMachine.OUT, new ItemStack(Items.blaze_powder)), "through any of its blocks: takes ore and magic, not eggs, and nothing into its output");
        p.setInventorySlotContents(0, in);
        b.filter[0] = new ItemStack(Blocks.stone);
        check(!p.isItemValidForSlot(1, in), "a filter without the ore keeps it out");
        b.filter[0] = null;
        run(b, 1);
        check(b.job != null && b.job.parallel == 16 && b.slots[0].stackSize == 48, "it starts 16 at once (" + (b.job == null ? 0 : b.job.parallel) + ")");
        b.job.done = b.job.total;
        run(b, 1);
        int slot = TileSteamMachine.IN;
        check(b.slots[slot] != null && p.canExtractItem(slot, b.slots[slot], 0) && !p.canExtractItem(0, in, 0) && p.decrStackSize(slot, 3).stackSize == 3, "pipes take what it made, not what goes in");
        FluidStack st = new FluidStack(TileArcaneBoiler.steam(), 10_000);
        b.steam = 0;
        IFluidHandler f = p;
        check(f.fill(ForgeDirection.UP, st, true) == 10_000 && b.steam == 10_000 && f.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 1000), true) == 0
            && f.drain(ForgeDirection.UP, 1000, true) == null, "steam goes in by pipe and not out again; a macerator takes no water");
        b.steam = 0;
        b.steamPart = 0;
        b.job.done = 0;
        run(b, 5);
        check(b.status == TileSteamMachine.NO_STEAM && b.job != null && b.job.done == 0, "without steam it waits, and loses nothing");
        clear();
        b = machine(SteamKind.MIXER, bx + 10, bz + 10, 2, 5);
        fresh(b);
        GTRecipe r = null;
        for (GTRecipe q : some(RecipeMaps.mixerNonCellRecipes, 400)) if (q.mInputs.length >= 2) r = q;
        ItemStack one = r.mInputs[0].copy();
        one.stackSize = 64;
        b.slots[0] = one.copy();
        b.slots[1] = one.copy();
        check(!b.valid(2, one) && b.valid(2, r.mInputs[1]) && b.valid(1, one), "a mixer keeps room: one item fills two slots at most");
        clear();
        b = machine(SteamKind.WASHER, bx + 10, bz + 10, 2, 5);
        fresh(b);
        check(((IFluidHandler) part(b, 0, 3, 1)).fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 5000), true) == 5000 && b.fluidIn[0].amount == 5000, "a washer takes water");
        b.setMode(1);
        check(b.mode == 1 && SteamRecipes.map(b.kind(), 1) == RecipeMaps.simpleWasherRecipes, "and switches to simple washing");
        clear();
    }

    void tags() {
        TileSteamMachine b = machine(SteamKind.MACERATOR, bx + 10, bz + 10, 2, 5);
        fresh(b);
        b.steam = 0;
        int x = bx + 30, z = bz + 4;
        String err = "" + ChannelRig.items(world, x, y, z, OWNER, CH + "ore", ore.mInputs[0], 2000) + ChannelRig.items(world, x + 1, y, z, OWNER, CH + "egg", new ItemStack(Items.egg), 500)
            + ChannelRig.items(world, x + 2, y, z, OWNER, CH + "main", ore.mOutputs[0], 1) + ChannelRig.items(world, x + 3, y, z, OWNER, CH + "by", ore.mOutputs[1], 1)
            + ChannelRig.fluid(world, x + 4, y, z, OWNER, CH + "steam", new FluidStack(TileArcaneBoiler.steam(), 2_000_000))
            + ChannelRig.items(world, x + 5, y, z, OWNER, CH + "blaze", new ItemStack(Items.blaze_powder), 200);
        b.setTag(TileSteamMachine.TAG_IN, CH + "stick, " + CH + "ore");
        b.setTag(TileSteamMachine.TAG_OUT, CH + "main, " + CH + "by");
        b.setTag(TileSteamMachine.TAG_STEAM, CH + "steam");
        b.setTag(TileSteamMachine.TAG_MAGIC, CH + "blaze");
        b.overclock = 3;
        run(b, 1000);
        long ores = ChannelRig.items(scope, CH + "ore"), eggs = ChannelRig.items(scope, CH + "egg"), main = ChannelRig.items(scope, CH + "main") - 1, by = ChannelRig.items(scope, CH + "by") - 1;
        check("nullnullnullnullnullnull".equals(err) && ores < 2000 && eggs == 500 && main > 0 && Math.abs(main - b.finished * ore.mOutputs[0].stackSize) <= 32 && by > 0,
            "tags: ore, steam and magic come from their barrels, and each output goes to its own (" + ores + " ore left, " + main + " and " + by + " made, " + b.finished + " recipes)");
        check(ChannelRig.items(scope, CH + "blaze") < 200 && ChannelRig.tank(BlockTankBarrel.FLUID, scope, CH + "steam") < 2_000_000 && b.level == 3, "and it runs at x4 on them (level " + b.level + ", " + ChannelRig.items(scope, CH + "blaze") + " of 200 blaze powder left)");
        clear();
        ChannelRig.clear(CH);
        // Fluids: a washer on a water tag
        b = machine(SteamKind.WASHER, bx + 10, bz + 10, 2, 5);
        fresh(b);
        ChannelRig.fluid(world, x, y, z, OWNER, CH + "water", new FluidStack(FluidRegistry.WATER, 100_000));
        b.setTag(TileSteamMachine.TAG_FLUID_IN, CH + "water");
        run(b, 100);
        check(b.fluidIn[0] != null && b.fluidIn[0].getFluid() == FluidRegistry.WATER && b.fluidIn[1] == null && b.fluidIn[0].amount + ChannelRig.tank(BlockTankBarrel.FLUID, scope, CH + "water") == 100_000,
            "a washer's water comes by tag, into one tank (" + (b.fluidIn[0] == null ? 0 : b.fluidIn[0].amount) + " mB)");
        clear();
        ChannelRig.clear(CH);
    }

    void full() {
        TileSteamMachine b = machine(SteamKind.MACERATOR, bx + 10, bz + 10, 2, 5);
        fresh(b);
        for (int i = TileSteamMachine.IN; i < TileSteamMachine.IN + TileSteamMachine.OUT; i++) b.slots[i] = new ItemStack(Blocks.stone, 64);
        b.slots[0] = ore.mInputs[0].copy();
        b.slots[0].stackSize = 20;
        run(b, 3);
        boolean stood = b.job == null && b.status == TileSteamMachine.FULL && b.slots[0].stackSize == 20;
        for (int i = 0; i < Math.max(3, ore.mOutputs.length); i++) b.take(TileSteamMachine.IN + i, 64);
        run(b, 2);
        check(stood && b.job != null, "with no room for what it makes it waits and uses nothing, then goes on");
        clear();
    }

    void saving() {
        TileSteamMachine b = machine(SteamKind.WASHER, bx + 10, bz + 10, 2, 5);
        fresh(b);
        GTRecipe r = some(RecipeMaps.oreWasherRecipes, 1).get(0);
        load(b, r, 8);
        run(b, 5);
        b.setTag(TileSteamMachine.TAG_OUT, "somewhere");
        b.circuit = 7;
        NBTTagCompound t = new NBTTagCompound();
        b.writeToNBT(t);
        TileSteamMachine c = new TileSteamMachine();
        c.readFromNBT(t);
        NBTTagCompound u = new NBTTagCompound();
        c.writeToNBT(u);
        check(b.job != null && c.job != null && t.equals(u) && c.job.parallel == 8 && c.job.out.length == b.job.out.length && c.circuit == 7,
            "saved in the middle of a job and loaded: the same, what it is making too");
        clear();
    }

    void speed() {
        List<TileSteamMachine> l = new ArrayList<>();
        for (int i = 0; i < 20; i++) l.add(machine(i < 10 ? SteamKind.MACERATOR : SteamKind.SQUASHER, bx + 4 + (i % 10) * 5, bz + 20 + (i / 10) * 12, 2, 5));
        ChannelRig.items(world, bx + 34, y, bz + 2, OWNER, CH + "many", ore.mInputs[0], 30_000);
        ChannelRig.items(world, bx + 35, y, bz + 2, OWNER, CH + "out", ore.mOutputs[0], 1);
        ChannelRig.fluid(world, bx + 36, y, bz + 2, OWNER, CH + "st", new FluidStack(TileArcaneBoiler.steam(), 2_000_000));
        for (TileSteamMachine b : l) {
            fresh(b);
            b.setTag(TileSteamMachine.TAG_IN, CH + "many");
            b.setTag(TileSteamMachine.TAG_OUT, CH + "out");
            b.setTag(TileSteamMachine.TAG_STEAM, CH + "st");
        }
        int n = 4000;
        for (int i = 0; i < 2000; i++) for (TileSteamMachine b : l) b.updateEntity();
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) for (TileSteamMachine b : l) b.updateEntity();
        double us = (System.nanoTime() - t0) / 1000.0 / n / l.size();
        long did = 0;
        for (TileSteamMachine b : l) did += b.finished;
        check(us < 10 && did > 0, String.format("20 steam machines on tags cost %.2f microseconds a tick each (%.3f ms a tick for all 20; %d recipes)", us, us * l.size() / 1000, did));
        clear();
        ChannelRig.clear(CH);
    }

    // ---- the hologram projector -------------------------------------------------------------------------------------------

    /** What the projector, the guide and NEI build is what the machines want. */
    private static final class Projector {

        static com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable of(TileMachine m) {
            return com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer.<TileMachine>get(m.getClass())
                .toConstructable(m, com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing.DEFAULT);
        }

        static TileMachine place(SteamSelfTest t, boolean boiler, int f) {
            if (!boiler) return t.controller(SteamKind.of(f), t.bx + 10, t.bz + 10, f);
            t.world.setBlock(t.bx + 10, t.y + 1, t.bz + 10, ModBlocks.arcaneBoiler, 0, 3);
            TileMachine b = (TileMachine) t.world.getTileEntity(t.bx + 10, t.y + 1, t.bz + 10);
            b.facing = f;
            return b;
        }

        static void check(SteamSelfTest t) {
            String bad = "";
            for (int boiler = 0; boiler < 2; boiler++) for (int f = 2; f <= 5; f++) for (int n = 1; n <= 5; n++) {
                TileMachine b = place(t, boiler == 1, f);
                of(b).construct(new ItemStack(Items.stick, n), false);
                for (int i = 0; i < 12; i++) b.updateEntity();
                if (b.length != n + 2) bad += (boiler == 1 ? "boiler" : "steam machine") + " facing " + f + ", " + n + " projectors: " + b.length + "; ";
                t.clear();
            }
            SteamSelfTest.check(bad.isEmpty(), "the hologram projector builds boilers and steam machines whole, 3 to 7 long, facing any way (" + bad + ")");
            for (int boiler = 0; boiler < 2; boiler++) {
                TileMachine b = place(t, boiler == 1, 2);
                for (int k = 0; k < 5; k++) t.player.inventory.setInventorySlotContents(k, new ItemStack(ModBlocks.machinePart, 64, k));
                int put = 0, last = 0;
                for (int i = 0; i < 60 && last >= 0; i++) {
                    last = of(b).survivalConstruct(new ItemStack(Items.stick, 3), 25, com.gtnewhorizon.structurelib.structure.IItemSource.fromPlayer(t.player), t.player);
                    put += Math.max(0, last);
                }
                for (int i = 0; i < 12; i++) b.updateEntity();
                int[] want = b.shape()
                    .count(5);
                String used = "";
                boolean ok = b.length == 5 && last == -1;
                for (int k = 0; k < 5; k++) {
                    ItemStack s = t.player.inventory.getStackInSlot(k);
                    int u = 64 - (s == null ? 0 : s.stackSize);
                    ok &= u == want[k];
                    used += u + " ";
                    t.player.inventory.setInventorySlotContents(k, null);
                }
                SteamSelfTest.check(ok, "and in survival from the player's own blocks, exactly what it needs (" + (boiler == 1 ? "boiler" : "steam machine") + ": " + used + "placed " + put + ", ended " + last + ", " + b.length + " long)");
                t.clear();
            }
        }
    }

    // ---- GregTech's, beside ours -----------------------------------------------------------------------------------------

    private static final class Gt {

        static IGregTechTileEntity place(SteamSelfTest t, ItemStack s, int x, int y, int z) {
            t.world.setBlockToAir(x, y, z);
            ((net.minecraft.item.ItemBlock) s.getItem()).placeBlockAt(s, t.player, t.world, x, y, z, 1, .5F, 1, .5F, 0);
            TileEntity te = t.world.getTileEntity(x, y, z);
            return te instanceof IGregTechTileEntity ? (IGregTechTileEntity) te : null;
        }

        static void compare(SteamSelfTest t) {
            double[] best = null;
            for (int tier = 1; tier <= 2; tier++) {
                double[] g = measure(t, tier);
                if (g != null) best = g;
                t.clear();
            }
            TileSteamMachine b = t.machine(SteamKind.MACERATOR, t.bx + 10, t.bz + 10, 2, 5);
            fresh(b);
            double[] m = t.measure(b, t.ore, 12_000, false);
            double rate = m[0] / 12_000 * 20;
            SelfTest.log(String.format("ours, 5 long: %.3f recipes a second, %.0f mB of steam each, byproduct in %.1f%%", rate, m[1], 100 * m[3]));
            check(best != null && rate > best[0] * 1.2 && m[1] < best[1] && m[3] > 0, best == null ? "GregTech's steam macerator ran" : String.format(
                "beside GregTech's steel steam macerator: %.2fx the speed, %.0f%% of its steam a recipe, and byproducts (its: %.1f%%)", rate / best[0], 100 * m[1] / best[1], 100 * best[2]));
            t.clear();
        }

        static Object finished(Object m) {
            try {
                return m.getClass()
                    .getField("mMachine")
                    .get(m);
            } catch (ReflectiveOperationException e) {
                return e;
            }
        }

        /** {recipes a second, steam a recipe, share with the byproduct}, or null when it didn't run. */
        static double[] measure(SteamSelfTest t, int tier) {
            int x = t.bx + 30, y = t.y + 1, z = t.bz + 30;
            IGregTechTileEntity c = place(t, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Controller_SteamMaceratorMulti.get(1), x, y, z);
            if (c == null) {
                check(false, "GregTech's steam macerator placed");
                return null;
            }
            c.setFrontFacing(ForgeDirection.NORTH);
            Object m = c.getMetaTileEntity(); // by name: its structure library isn't there when compiling
            try {
                m.getClass()
                    .getMethod("construct", ItemStack.class, boolean.class)
                    .invoke(m, new ItemStack(Items.stick, tier), false);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
            IGregTechTileEntity steam = place(t, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Hatch_Input_Steam.get(1), x - 1, y - 1, z),
                in = place(t, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Hatch_Input_Bus_Steam.get(1), x, y - 1, z),
                out = place(t, gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList.Hatch_Output_Bus_Steam.get(1), x + 1, y - 1, z);
            for (IGregTechTileEntity h : new IGregTechTileEntity[] { steam, in, out }) if (h != null) h.setFrontFacing(ForgeDirection.NORTH);
            c.enableWorking();
            FluidStack st = new FluidStack(TileArcaneBoiler.steam(), 1_000_000);
            long used = 0, first = 0, second = 0;
            int n = 12_000, warm = 1500;
            for (int i = 0; i < n + warm; i++) {
                if (i == warm) used = first = second = 0;
                ItemStack s = t.ore.mInputs[0].copy();
                s.stackSize = 64;
                in.setInventorySlotContents(0, s);
                used += ((IFluidHandler) steam).fill(ForgeDirection.NORTH, st.copy(), true);
                for (IGregTechTileEntity h : new IGregTechTileEntity[] { steam, in, out, c }) ((TileEntity) h).updateEntity();
                for (int k = 0; k < out.getSizeInventory(); k++) {
                    ItemStack o = out.getStackInSlot(k);
                    if (o == null) continue;
                    if (TileMachine.same(o, t.ore.mOutputs[0])) first += o.stackSize;
                    else if (TileMachine.same(o, t.ore.mOutputs[1])) second += o.stackSize;
                    out.setInventorySlotContents(k, null);
                }
            }
            double did = (double) first / t.ore.mOutputs[0].stackSize;
            SelfTest.log(String.format("GregTech's steam macerator, tier %d: finished %s, %.3f recipes a second, %.0f mB of steam each, byproduct in %.1f%%", tier, finished(m), did / n * 20, used / Math.max(1, did),
                100 * second / Math.max(1, did)));
            return did <= 0 ? null : new double[] { did / n * 20, used / did, second / did };
        }
    }
}
