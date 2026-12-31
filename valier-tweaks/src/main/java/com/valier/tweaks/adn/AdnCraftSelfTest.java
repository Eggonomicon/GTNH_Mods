package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Future;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.AdnBench;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * {@code valiertweaks selftest adncraft} (2.25.0): an Arcane Envoy with real machines at work in the world: a furnace,
 * GregTech's single machines and its blast furnace, ours of one block and of many, one in the Nether by Astral Thread; two
 * recipes in one machine; circuits, moulds, fluids; tools in a crafting table; chains, a job stopped, a job saved and read;
 * and the same things made by an ME network, timed.
 */
public final class AdnCraftSelfTest {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000000ad04");
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 66) << 4, bz = (SelfTest.CZ + 30) << 4;
    int y, ticks, stage, since;
    FakePlayer player;
    TileLoom loom;
    TileVault vault;
    AdnNet net;
    final List<Stage> stages = new ArrayList<>();
    /** GregTech's machines and ours, kept full of EU. */
    final List<TileEntity> powered = new ArrayList<>();

    static final class Stage {

        final String name;
        final int most;
        final Step go;
        final Ready ready;
        final Step check;

        Stage(String name, int most, Step go, Ready ready, Step check) {
            this.name = name;
            this.most = most;
            this.go = go;
            this.ready = ready;
            this.check = check;
        }
    }

    interface Step {

        void run() throws Exception;
    }

    interface Ready {

        boolean yet();
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    /** {@code adncraftperf}: only what is timed beside AE2. */
    public void start(boolean timed) {
        keep();
        y = world.getHeightValue(bx + 8, bz + 8) + 6;
        player = new FakePlayer(world, new GameProfile(OWNER, "EnvoyTester"));
        player.setPosition(bx + 8.5, y, bz + 8.5);
        try {
            vault = (TileVault) adn(world, bx, y, bz, BlockAdn.VAULT);
            loom = (TileLoom) adn(world, bx + 1, y, bz, BlockAdn.LOOM);
            vault.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.folio, 1, 4));
            net = loom.net();
            if (timed) {
                Ae.stages(this);
                Ae.grows(this);
            }
            else {
            learning();
            table();
            planning();
            furnace();
            greg();
            mould(false);
            mould(true);
            many();
            ours();
            far();
            stopped();
            saved();
            stock();
            }
        } catch (Throwable t) {
            fail(t);
            return;
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    void fail(Throwable t) {
        ValierTweaks.LOG.error("adncraft self-test", t);
        check(false, "it ran: " + t);
        finish();
    }

    private void keep() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 3, (bz >> 4) + 3);
    }

    private void stage(String name, int most, Step go, Ready ready, Step check) {
        stages.add(new Stage(name, most, go, ready, check));
    }

    /** Last of the tick's handlers: what our networks took this tick is known then. */
    @SubscribeEvent(priority = cpw.mods.fml.common.eventhandler.EventPriority.LOWEST)
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        keep();
        if (nether != null) SelfTest.keepLoaded(nether, bx >> 4, bz >> 4, (bx >> 4) + 1, (bz >> 4) + 1);
        for (TileEntity t : powered) {
            if (t instanceof IGregTechTileEntity) ((IGregTechTileEntity) t).increaseStoredEnergyUnits(100_000, true);
            else AdnBench.feed(t);
        }
        if (++ticks < 20) return;
        try {
            if (stage >= stages.size()) {
                FMLCommonHandler.instance()
                    .bus()
                    .unregister(this);
                finish();
                return;
            }
            Stage s = stages.get(stage);
            if (since == 0) s.go.run();
            since++;
            boolean yet = s.ready.yet();
            if (!yet && since < s.most) return;
            if (!yet) check(false, s.name + ": not done after " + since + " ticks: " + jobs() + (oursMany == null ? "" : AdnBench.state(oursMany)));
            else {
                SelfTest.log("adncraft: " + s.name + " took " + since + " ticks");
                s.check.run();
            }
            for (Job j : net.jobs.toArray(new Job[0])) j.cancel();
            stage++;
            since = 0;
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adncraft self-test: " + stages.get(stage).name, t);
            check(false, stages.get(stage).name + ": " + t);
            stage++;
            since = 0;
        }
    }

    private String jobs() {
        StringBuilder b = new StringBuilder();
        for (Job j : net.jobs) b.append(j.done)
            .append(" of ")
            .append(j.count)
            .append(' ')
            .append(j.what.title())
            .append(" (")
            .append(j.why())
            .append("; owed ")
            .append(j.due.values())
            .append(") ");
        return b.toString();
    }

    // ---- setting up ------------------------------------------------------------------------------------------------------------

    static TileAdn adn(World w, int x, int y, int z, int kind) {
        w.setBlock(x, y, z, ModBlocks.adn, kind, 3);
        TileAdn t = (TileAdn) w.getTileEntity(x, y, z);
        t.setOwner(OWNER);
        return t;
    }

    TileEnvoy envoy(int x, int yy, int z) {
        TileEnvoy e = (TileEnvoy) adn(world, x, yy, z, BlockAdn.ENVOY);
        e.net(); // on the network at once
        AdnNets.join(e);
        return e;
    }

    static BaseMetaTileEntity gt(World w, int x, int y, int z, ItemStack what) {
        int id = what.getItemDamage();
        w.setBlock(x, y, z, GregTechAPI.sBlockMachines, GregTechAPI.METATILEENTITIES[id].getTileEntityBaseType(), 3);
        BaseMetaTileEntity t = (BaseMetaTileEntity) w.getTileEntity(x, y, z);
        t.setInitialValuesAsNBT(new NBTTagCompound(), (short) id);
        t.setOwnerUuid(OWNER);
        t.setFrontFacing(ForgeDirection.NORTH);
        return t;
    }

    static ItemStack ore(String name, int n) {
        for (ItemStack s : OreDictionary.getOres(name)) if (s.getItemDamage() != 32767) {
            ItemStack c = gregtech.api.util.GTOreDictUnificator.get(true, s.copy());
            c.stackSize = n;
            return c;
        }
        throw new IllegalStateException("no " + name);
    }

    static NBTTagCompound message(boolean table, Object[][] in, long[] need, Object[] out, long[] make) {
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean("Table", table);
        NBTTagList a = new NBTTagList(), b = new NBTTagList();
        for (int i = 0; i < in.length; i++) a.appendTag(AdnMessage.Write.in(need == null ? 1 : need[i], in[i] == null ? new Object[0] : in[i]));
        for (int i = 0; out != null && i < out.length; i++) b.appendTag(AdnMessage.Write.out(make[i], out[i]));
        t.setTag("In", a);
        t.setTag("Out", b);
        return t;
    }

    EnvoyMenu menu(TileEnvoy e) {
        return new EnvoyMenu(e, player, world, e.xCoord, e.yCoord, e.zCoord);
    }

    /** What NEI sends of a GregTech recipe. */
    static NBTTagCompound message(GTRecipe r) {
        List<Object[]> in = new ArrayList<>();
        List<Object> out = new ArrayList<>();
        List<Long> need = new ArrayList<>(), make = new ArrayList<>();
        for (ItemStack s : r.mInputs) if (s != null) {
            in.add(new Object[] { s });
            need.add((long) s.stackSize);
        }
        if (r.mFluidInputs != null) for (FluidStack f : r.mFluidInputs) if (f != null) {
            in.add(new Object[] { f });
            need.add((long) f.amount);
        }
        for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null && r.getOutputChance(i) >= 10000) {
            out.add(r.mOutputs[i]);
            make.add((long) r.mOutputs[i].stackSize);
        }
        if (r.mFluidOutputs != null) for (FluidStack f : r.mFluidOutputs) if (f != null) {
            out.add(f);
            make.add((long) f.amount);
        }
        return message(false, in.toArray(new Object[0][]), need.stream()
            .mapToLong(n -> n)
            .toArray(), out.toArray(),
            make.stream()
                .mapToLong(n -> n)
                .toArray());
    }

    static GTRecipe find(RecipeMap<?> map, ItemStack[] in, FluidStack[] fl, long volts) {
        GTRecipe r = map.findRecipeQuery()
            .items(in)
            .fluids(fl)
            .voltage(volts)
            .find();
        if (r == null) throw new IllegalStateException("no recipe in " + map.unlocalizedName + " of " + Arrays.toString(in) + Arrays.toString(fl));
        return r;
    }

    Rite learn(TileEnvoy e, GTRecipe r) {
        Rite k = menu(e).rite(message(r));
        String no = e.add(k);
        if (no != null) throw new IllegalStateException(no);
        return k;
    }

    Job make(AdnKey k, long n) {
        Plan p = new Plan(net, k, n);
        Job j = Job.start(net, p, null);
        if (j == null) {
            StringBuilder b = new StringBuilder("can't make " + k.title() + ", missing");
            for (AdnKey m : p.missing.keySet()) b.append(' ')
                .append(p.missing.get(m))
                .append(' ')
                .append(m.title());
            throw new IllegalStateException(b.toString());
        }
        return j;
    }

    long has(AdnKey k) {
        return net.amount(k);
    }

    // ---- without a machine -------------------------------------------------------------------------------------------------------

    TileEnvoy hall;
    ItemStack iron, plate;

    private void learning() throws Exception {
        iron = new ItemStack(Items.iron_ingot);
        plate = ore("plateIron", 1);
        hall = envoy(bx + 2, y, bz);
        EnvoyMenu m = menu(hall);
        net.insert(iron, 100, false);
        ItemStack gold = new ItemStack(Items.gold_ingot), circuit = GTUtility.getIntegratedCircuit(1);
        Rite r = m.rite(message(false, new Object[][] { { gold, iron }, { circuit }, { ItemList.Shape_Mold_Plate.get(1) } }, new long[] { 2, 0, 0 }, new Object[] { plate, plate }, new long[] { 1, 2 }));
        check(r != null && r.in.length == 1 && r.in[0].equals(AdnKey.of(iron)) && r.need[0] == 2 && r.circuit == 1 && r.tools.length == 1 && r.out.length == 1 && r.make[0] == 3,
            "a recipe from NEI: of two metals the one in stock, the circuit as a setting, the mould as a tool, two outputs of one kind together");
        Rite back = Rite.read(r.write());
        check(r.equals(back) && back.hashCode() == r.hashCode() && back.tools.length == 1 && back.circuit == 1, "a recipe is the same after being saved");
        check(m.rite(message(false, new Object[][] { { iron } }, new long[] { 1 }, new Object[0], new long[0])) == null
            && m.rite(message(false, new Object[0][], new long[0], new Object[] { plate }, new long[] { 1 })) == null, "one that makes nothing or takes nothing isn't kept");
        String one = hall.add(r), two = hall.add(back);
        check(one == null && two != null && hall.rites.size() == 1 && net.makers.containsKey(AdnKey.of(plate)) && net.listed() == net.kinds() + 1, "learned once, a second time refused; what it makes is on the network's list with none in stock");
        appeng.api.definitions.IItems items = appeng.api.AEApi.instance()
            .definitions()
            .items();
        ItemStack p = items.encodedPattern()
            .maybeStack(1)
            .get();
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList in = new NBTTagList(), out = new NBTTagList();
        ItemStack five = iron.copy();
        five.stackSize = 5;
        in.appendTag(five.writeToNBT(new NBTTagCompound()));
        in.appendTag(GTUtility.getIntegratedCircuit(7)
            .writeToNBT(new NBTTagCompound()));
        ItemStack four = plate.copy();
        four.stackSize = 4;
        out.appendTag(four.writeToNBT(new NBTTagCompound()));
        t.setTag("in", in);
        t.setTag("out", out);
        t.setBoolean("crafting", false);
        p.setTagCompound(t);
        Rite ae = AePattern.is(p) ? AePattern.read(p, world) : null;
        check(ae != null && ae.in.length == 1 && ae.need[0] == 5 && ae.circuit == 7 && ae.make[0] == 4 && ae.makes()
            .equals(AdnKey.of(plate)), "an ME network's processing pattern is read: 5 ingots, circuit 7, 4 plates");
        in = new NBTTagList();
        for (int i = 0; i < 9; i++) in.appendTag(i == 0 ? new ItemStack(Blocks.log).writeToNBT(new NBTTagCompound()) : new NBTTagCompound());
        t.setTag("in", in);
        out = new NBTTagList();
        ItemStack made = Rite.result(new ItemStack[] { new ItemStack(Blocks.log), null, null, null, null, null, null, null, null }, world);
        if (made != null) {
            out.appendTag(made.writeToNBT(new NBTTagCompound()));
            t.setTag("out", out);
            t.setBoolean("crafting", true);
            p = p.copy();
            p.setTagCompound((NBTTagCompound) t.copy());
            ae = AePattern.read(p, world);
            check(ae != null && ae.grid != null && ae.makes()
                .equals(AdnKey.of(made)), "and its crafting pattern, as a crafting table's");
        }
        ItemStack broken = BlockAdn.item(hall);
        hall.remove(0);
        check(hall.rites.isEmpty() && !net.makers.containsKey(AdnKey.of(plate)) && net.listed() == net.kinds(), "forgotten, it is off the list again");
        hall.recipes(broken.getTagCompound()
            .getTagList("Rites", 10));
        check(hall.rites.size() == 1 && hall.rites.get(0)
            .equals(r), "a broken Envoy's item keeps its recipes for the next place");
        hall.remove(0);
        AdnTankSelfTest.emptyAll(net);
    }

    private ItemStack file;
    private AdnKey log, plank, stick;

    private void table() {
        stage("a chain in crafting tables", 100, () -> {
            ItemStack l = new ItemStack(Blocks.log), pl = Rite.result(new ItemStack[] { l, null, null, null, null, null, null, null, null }, world);
            Rite a = Rite.table(new ItemStack[] { l, null, null, null, null, null, null, null, null }, world);
            ItemStack p = pl.copy();
            p.stackSize = 1;
            Rite b = Rite.table(new ItemStack[] { p, null, null, p, null, null, null, null, null }, world);
            hall.add(a);
            hall.add(b);
            log = AdnKey.of(l);
            plank = AdnKey.of(p);
            stick = b.makes();
            net.insert(l, 10_000, false);
            make(stick, 6_000);
        }, () -> net.jobs.isEmpty(), () -> {
            long each = hall.rites.get(0).make[0], two = hall.rites.get(1).make[0];
            long crafts = (6000 + two - 1) / two, logs = (crafts * 2 + each - 1) / each;
            check(has(stick) == crafts * two && has(log) == 10_000 - logs && has(plank) == logs * each - crafts * 2, String.format("6,000 sticks from logs: %,d logs taken, %,d sticks and %d planks over, not one more or less", 10_000 - has(log), has(stick), has(plank)));
        });
        stage("a tool that wears", 100, () -> {
            net.take(iron, Long.MAX_VALUE, false);
            file = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(gregtech.common.items.IDMetaTool01.FILE.ID, 1, gregtech.api.enums.Materials.Steel, gregtech.api.enums.Materials.Steel, null);
            Rite r = null;
            for (int i = 0; i < 81 && r == null; i++) {
                if (i / 9 == i % 9) continue;
                ItemStack[] g = new ItemStack[9];
                g[i / 9] = file.copy();
                g[i % 9] = iron.copy();
                r = Rite.table(g, world);
            }
            if (r == null) throw new IllegalStateException("no recipe with a file");
            hall.add(r);
            net.insert(iron, 40, false);
            Plan none = new Plan(net, r.makes(), 20);
            check(!none.possible() && none.missing.size() == 1, "without a file in the network the plan says it is missing");
            net.insert(file, 1, false);
            make(r.makes(), 20 * r.make[0]);
        }, () -> net.jobs.isEmpty(), () -> {
            Rite r = hall.rites.get(2);
            long files = 0;
            boolean worn = false;
            for (AdnNet.Entry e : net.lists[AdnKey.ITEM]) if (e.key.item == file.getItem() && e.total > 0) {
                files += e.total;
                worn |= !e.key.equals(AdnKey.of(file));
            }
            check(has(r.makes()) == 20 * r.make[0] && has(AdnKey.of(iron)) == 40 - 20 * r.need[0] && files == 1 && worn, "20 " + r.makes()
                .title() + " with one file: it is back in the network, worn");
            hall.remove(2);
            hall.remove(1);
            hall.remove(0);
        });
    }

    private void planning() {
        stage("plans", 5, () -> {
            AdnTankSelfTest.emptyAll(net);
            TileEnvoy e = hall;
            ItemStack[] k = new ItemStack[60];
            for (int i = 0; i < 60; i++) {
                k[i] = new ItemStack(Items.dye, 1, 1000 + i);
            }
            // 58 deep, each of two of the one before
            for (int i = 1; i < 59; i++) e.add(menu(e).rite(message(false, new Object[][] { { k[i - 1] } }, new long[] { i < 20 ? 2 : 1 }, new Object[] { k[i] }, new long[] { 1 })));
            net.insert(k[0], 1L << 24, false);
            long t0 = System.nanoTime();
            Plan p = new Plan(net, AdnKey.of(k[58]), 16);
            long nanos = System.nanoTime() - t0;
            check(p.possible() && p.used.size() == 1 && p.used.get(AdnKey.of(k[0])) == 16L << 19 && p.crafts.size() == 58, String.format("a chain of 58 recipes: %,d of the first are taken for 16 of the last (worked out in %,d µs)", p.used.isEmpty() ? 0 : p.used.values()
                .iterator()
                .next(), nanos / 1000));
            // Round in circles
            e.add(menu(e).rite(message(false, new Object[][] { { k[58] } }, new long[] { 1 }, new Object[] { k[0] }, new long[] { 1 })));
            net.take(k[0], Long.MAX_VALUE, false);
            Plan q = new Plan(net, AdnKey.of(k[58]), 1);
            check(!q.possible() && !q.tooLong && !q.missing.isEmpty(), "recipes that go round in a circle end with something missing");
            while (!e.rites.isEmpty()) e.remove(0);
            AdnTankSelfTest.emptyAll(net);
        }, () -> true, () -> {});
    }

    // ---- in machines -----------------------------------------------------------------------------------------------------------------

    private void furnace() {
        stage("a furnace", 1200, () -> {
            world.setBlock(bx + 4, y, bz, Blocks.furnace, 2, 3);
            ((IInventory) world.getTileEntity(bx + 4, y, bz)).setInventorySlotContents(1, new ItemStack(Items.coal, 4));
            TileEnvoy e = envoy(bx + 4, y + 1, bz);
            for (Block b : new Block[] { Blocks.cobblestone, Blocks.sand, Blocks.clay, Blocks.netherrack, Blocks.iron_ore })
                if (baked == null && (baked = FurnaceRecipes.smelting()
                    .getSmeltingResult(new ItemStack(b))) != null) raw = new ItemStack(b);
            if (baked == null) throw new IllegalStateException("nothing to bake");
            e.add(menu(e).rite(message(false, new Object[][] { { raw } }, new long[] { 1 }, new Object[] { baked }, new long[] { baked.stackSize })));
            net.insert(raw, 5, false);
            make(AdnKey.of(baked), 4 * baked.stackSize);
        }, () -> net.jobs.isEmpty(), () -> check(has(AdnKey.of(baked)) == 4 * baked.stackSize && has(AdnKey.of(raw)) == 1 && has(AdnKey.of(new ItemStack(Items.coal))) == 0,
            "a furnace under an Envoy: 4 " + raw.getDisplayName() + " handed in at the top, 4 " + baked.getDisplayName() + " fetched, its coal left alone"));
    }

    private ItemStack raw, baked;

    BaseMetaTileEntity bender;
    TileEnvoy byBender;
    Rite plates, foils;

    private void greg() {
        stage("GregTech's bending machine, two recipes at once", 4000, () -> {
            bender = gt(world, bx + 6, y, bz + 1, ItemList.Machine_EV_Bender.get(1));
            powered.add(bender);
            byBender = envoy(bx + 6, y, bz + 2);
            GTRecipe a = find(RecipeMaps.benderRecipes, new ItemStack[] { new ItemStack(Items.iron_ingot, 64), GTUtility.getIntegratedCircuit(1) }, new FluidStack[0], 32),
                b = find(RecipeMaps.benderRecipes, new ItemStack[] { new ItemStack(Items.iron_ingot, 64), GTUtility.getIntegratedCircuit(10) }, new FluidStack[0], 32);
            plates = learn(byBender, a);
            foils = learn(byBender, b);
            net.insert(iron, 1000, false);
            make(plates.makes(), 10 * plates.make[0]);
            make(foils.makes(), 6 * foils.make[0]);
            SelfTest.log("adncraft: circuits " + plates.circuit + " and " + foils.circuit + ", " + plates.makes()
                .title() + " and " + foils.makes()
                    .title());
        }, () -> net.jobs.isEmpty(), () -> {
            check(plates.circuit == 1 && foils.circuit == 10 && has(plates.makes()) == 10 * plates.make[0] && has(foils.makes()) == 6 * foils.make[0]
                && has(AdnKey.of(iron)) == 1000 - 10 * plates.need[0] - 6 * foils.need[0], "two jobs in one EV Bending Machine: plates at circuit 1, foils at circuit 10, each to the last one, none mixed up");
        });
        stage("one after another without a wait", 3000, () -> make(plates.makes(), 64 * plates.make[0]), () -> net.jobs.isEmpty(),
            () -> check(has(plates.makes()) == 74 * plates.make[0], "64 more plates"));
    }

    BaseMetaTileEntity solid, melter;
    AdnKey molten;

    /** @param two one that gives a thing beside its fluid, such as the nuggets from a restrictive pipe. */
    private void mould(boolean two) {
        int z = two ? bz + 24 : bz + 1;
        AdnKey[] fluid = new AdnKey[1];
        stage(two ? "a thing and a fluid out" : "fluid out, then fluid in with a mould", 6000, () -> {
            melter = gt(world, bx + 8, y, z, ItemList.Machine_HV_FluidExtractor.get(1));
            solid = gt(world, bx + 10, y, z, ItemList.Machine_HV_FluidSolidifier.get(1));
            powered.add(melter);
            powered.add(solid);
            GTRecipe out = null, in = null;
            for (GTRecipe r : RecipeMaps.fluidExtractionRecipes.getAllRecipes()) {
                if (r.mEUt > 32 || r.mFluidOutputs == null || r.mFluidOutputs.length != 1 || r.mInputs.length != 1 || r.mInputs[0] == null || r.mInputs[0].stackSize != 1 || r.mInputs[0].hasTagCompound()
                    || (r.mOutputs != null && r.mOutputs.length > 0 && r.mOutputs[0] != null) != two || r.mFluidOutputs[0].amount < 144 || r.mFluidOutputs[0].amount > 1000) continue;
                FluidStack f = r.mFluidOutputs[0].copy();
                f.amount = 8000;
                GTRecipe s = RecipeMaps.fluidSolidifierRecipes.findRecipeQuery()
                    .items(ItemList.Shape_Mold_Ingot.get(0))
                    .fluids(f)
                    .voltage(32)
                    .find();
                if (s == null || s.mFluidInputs[0].amount != r.mFluidOutputs[0].amount) continue;
                out = r;
                in = s;
                break;
            }
            if (out == null) throw new IllegalStateException("no metal to melt at LV");
            TileEnvoy a = envoy(bx + 8, y, z + 1), b = envoy(bx + 10, y, z + 1);
            Rite melt = learn(a, out), cast = learn(b, in);
            check(cast.tools.length == 1, "the mould is known as a thing that stays in the machine: " + (cast.tools.length > 0 ? cast.tools[0].title() : "none"));
            ((IInventory) solid).setInventorySlotContents(((gregtech.api.metatileentity.implementations.MTEBasicMachine) solid.getMetaTileEntity()).getInputSlot(), ItemList.Shape_Mold_Ingot.get(1));
            fluid[0] = AdnKey.of(out.mFluidOutputs[0]);
            if (!two) {
                melted = melt;
                molten = fluid[0];
            }
            net.insert(out.mInputs[0], 12, false);
            made = cast;
            SelfTest.log("adncraft: " + out.mInputs[0].getDisplayName() + " to " + melt.makes().title() + (two ? " and " + fluid[0].title() : "") + " to " + cast.makes()
                .title());
            before = has(cast.makes());
            if (melt.in[0].equals(cast.makes())) before = 0;
            job = make(fluid[0], 3 * out.mFluidOutputs[0].amount);
        }, () -> net.jobs.isEmpty(), () -> {
            check(has(fluid[0]) == job.count, "a fluid is made and fetched from the machine's tank: " + has(fluid[0]) + " mB");
        });
        stage(two ? "cast from the second thing it gave" : "cast in a mould", 6000, () -> {
            before = has(made.makes());
            job = Job.start(net, plan(made, 3), null);
        }, () -> net.jobs.isEmpty(), () -> check(has(made.makes()) == before + 3 * made.make[0] && has(fluid[0]) == 0 && has(AdnKey.of(ItemList.Shape_Mold_Ingot.get(1))) == 0,
            "3 cast from it in a mould that stayed where it was"));
    }

    private Rite made;
    private long before;
    private Job job;

    private Plan plan(Rite r, long times) {
        Plan p = new Plan(net, r.makes(), times * r.make[0]);
        if (!p.possible()) throw new IllegalStateException("missing " + p.missing.keySet()
            .iterator()
            .next()
            .title());
        return p;
    }

    MTEMultiBlockBase ebf;

    private void many() {
        stage("GregTech's Electric Blast Furnace", 8000, () -> {
            int x = bx + 16, z = bz + 4;
            BaseMetaTileEntity t = gt(world, x, y, z, ItemList.Machine_Multi_BlastFurnace.get(1));
            ebf = (MTEMultiBlockBase) t.getMetaTileEntity();
            ((com.gtnewhorizon.structurelib.alignment.constructable.IConstructable) ebf).construct(new ItemStack(Blocks.stone), false);
            gt(world, x, y + 3, z + 1, ItemList.Hatch_Muffler_LV.get(1)).setFrontFacing(ForgeDirection.UP);
            gt(world, x - 1, y, z, ItemList.Hatch_Input_Bus_MV.get(1));
            gt(world, x + 1, y, z, ItemList.Hatch_Input_MV.get(1));
            gt(world, x - 1, y, z + 1, ItemList.Hatch_Output_Bus_MV.get(1)).setFrontFacing(ForgeDirection.WEST);
            gt(world, x - 1, y, z + 2, ItemList.Hatch_Output_MV.get(1)).setFrontFacing(ForgeDirection.WEST);
            gt(world, x + 1, y, z + 1, ItemList.Hatch_Maintenance.get(1)).setFrontFacing(ForgeDirection.EAST);
            powered.add(gt(world, x, y, z + 2, ItemList.Hatch_Energy_MV.get(1)));
            powered.add(gt(world, x + 1, y, z + 2, ItemList.Hatch_Energy_MV.get(1)));
            ((BaseMetaTileEntity) world.getTileEntity(x, y, z + 2)).setFrontFacing(ForgeDirection.SOUTH);
            ((BaseMetaTileEntity) world.getTileEntity(x + 1, y, z + 2)).setFrontFacing(ForgeDirection.SOUTH);
        }, () -> {
            ebf.mWrench = ebf.mScrewdriver = ebf.mSoftMallet = ebf.mHardHammer = ebf.mSolderingTool = ebf.mCrowbar = true;
            if (since % 20 == 1) ebf.checkStructure(true, ebf.getBaseMetaTileEntity());
            return ebf.mMachine && since > 40;
        }, () -> check(ebf.mInputBusses.size() == 1 && ebf.mInputHatches.size() == 1 && ebf.mOutputBusses.size() == 1, "GregTech's Electric Blast Furnace stands, with its buses and hatches"));
        stage("a recipe with a gas and a circuit in it", 8000, () -> {
            TileEnvoy e = envoy(bx + 16, y, bz + 3);
            GTRecipe r = null;
            for (GTRecipe q : RecipeMaps.blastFurnaceRecipes.getAllRecipes()) {
                int things = 0, set = 0;
                for (ItemStack i : q.mInputs) if (i != null) {
                    if (GTUtility.isAnyIntegratedCircuit(i)) set++;
                    else if (i.stackSize > 0 && i.stackSize <= 4 && !i.hasTagCompound()) things++;
                }
                if (things < 1 || set != 1 || q.mSpecialValue > 1800 || q.mEUt > 120 || q.mFluidInputs == null || q.mFluidInputs.length != 1 || q.mFluidInputs[0].amount > 8000 || q.mOutputs.length < 1
                    || q.mOutputs[0] == null || q.getOutputChance(0) < 10000 || r != null && q.mDuration >= r.mDuration) continue;
                r = q;
            }
            if (r == null) throw new IllegalStateException("no recipe with a circuit and a fluid");
            FluidStack oxygen = r.mFluidInputs[0].copy();
            for (ItemStack i : r.mInputs) if (i != null && i.stackSize > 0 && !GTUtility.isAnyIntegratedCircuit(i)) net.insert(i, 64, false);
            made = learn(e, r);
            net.insert(oxygen, 100_000, false);
            before = has(made.makes());
            ebf.getBaseMetaTileEntity()
                .enableWorking();
            Job.start(net, plan(made, 2), null);
            SelfTest.log("adncraft: " + made.makes()
                .title() + " at circuit " + made.circuit + ", " + r.mDuration + " ticks at " + r.mEUt + " EU a tick");
        }, () -> {
            ebf.mWrench = ebf.mScrewdriver = ebf.mSoftMallet = ebf.mHardHammer = ebf.mSolderingTool = ebf.mCrowbar = true;
            return net.jobs.isEmpty();
        }, () -> check(has(made.makes()) == before + 2 * made.make[0], "solids, gas and the circuit go into its bus and hatch through the controller, " + 2 * made.make[0] + " " + made.makes()
            .title() + " come back from its output bus"));
    }

    TileEntity oursOne, oursMany;

    private void ours() {
        stage("our Bending Machine", 2000, () -> {
            byBender.remove(1);
            byBender.remove(0); // so that only ours knows them
            oursOne = AdnBench.solo(world, bx + 12, y, bz + 1, "BENDER", 3);
            powered.add(oursOne);
            TileEnvoy e = envoy(bx + 12, y, bz + 2);
            e.add(plates);
            e.add(foils);
            net.insert(iron, 1000, false);
            before = has(plates.makes());
            other = has(foils.makes());
            Job.start(net, plan(plates, 100), null);
            Job.start(net, plan(foils, 100), null);
        }, () -> net.jobs.isEmpty(), () -> check(has(plates.makes()) == before + 100 * plates.make[0] && has(foils.makes()) == other + 100 * foils.make[0],
            "ours: 100 crafts of plates and 100 of foils, its circuit set for each (" + AdnBench.state(oursOne) + ")"));
        stage("our Runic Metalworks", 3000, () -> {
            ((TileEnvoy) world.getTileEntity(bx + 12, y, bz + 2)).remove(1);
            ((TileEnvoy) world.getTileEntity(bx + 12, y, bz + 2)).remove(0);
            int[] s = AdnBench.size("METALWORKS");
            int x = bx + 6, z = bz + 16;
            oursMany = AdnBench.grand(world, x, y, z, "METALWORKS", 5);
            powered.add(oursMany);
            TileEnvoy e = envoy(x, y, z - 1);
            e.add(plates);
            net.insert(iron, 100_000, false);
            before = has(plates.makes());
            Job.start(net, plan(plates, 5000), null);
            SelfTest.log("adncraft: Runic Metalworks of " + Arrays.toString(s) + ", ports " + e.reach());
        }, () -> net.jobs.isEmpty(), () -> check(has(plates.makes()) == before + 5000 * plates.make[0], "ours of many blocks, an Envoy at its front: 5,000 crafts of plates (" + AdnBench.state(oursMany) + ")"));
    }

    private long other;
    WorldServer nether;
    TileEntity there;

    private void far() {
        stage("a machine in the Nether, by Astral Thread", 4000, () -> {
            ((TileEnvoy) world.getTileEntity(bx + 6, y, bz + 15)).remove(0);
            nether = DimensionManager.getWorld(-1);
            if (nether == null) {
                DimensionManager.initDimension(-1);
                nether = DimensionManager.getWorld(-1);
            }
            SelfTest.keepLoaded(nether, bx >> 4, bz >> 4, (bx >> 4) + 1, (bz >> 4) + 1);
            there = gt(nether, bx + 8, 125, bz + 8, ItemList.Machine_EV_Bender.get(1));
            powered.add(there);
            ItemStack thread = new ItemStack(ModBlocks.thread);
            FakePlayer p = new FakePlayer(nether, new GameProfile(OWNER, "EnvoyTester"));
            thread.getItem()
                .onItemUseFirst(thread, player, world, hall.xCoord, hall.yCoord, hall.zCoord, 1, 0, 0, 0);
            thread.getItem()
                .onItemUseFirst(thread, p, nether, bx + 8, 125, bz + 8, 3, 0, 0, 0);
            check(hall.far.size() == 1 && hall.reach() == 1, "an Astral Thread ties a machine in the Nether to an Envoy in the Overworld");
            NBTTagCompound t = new NBTTagCompound();
            hall.writeToNBT(t);
            TileEnvoy copy = new TileEnvoy();
            copy.readFromNBT(t);
            check(copy.far.size() == 1 && copy.far.get(0).at.equals(hall.far.get(0).at), "the tie is saved");
            hall.add(plates);
            net.insert(iron, 100, false);
            before = has(plates.makes());
            Job.start(net, plan(plates, 16), null);
        }, () -> net.jobs.isEmpty(), () -> {
            check(has(plates.makes()) == before + 16 * plates.make[0], "16 crafts of plates made there, back in the Overworld's network");
            ItemStack thread = new ItemStack(ModBlocks.thread);
            FakePlayer p = new FakePlayer(nether, new GameProfile(OWNER, "EnvoyTester"));
            thread.getItem()
                .onItemUseFirst(thread, player, world, hall.xCoord, hall.yCoord, hall.zCoord, 1, 0, 0, 0);
            thread.getItem()
                .onItemUseFirst(thread, p, nether, bx + 8, 125, bz + 8, 3, 0, 0, 0);
            check(hall.far.isEmpty(), "used again it lets go");
        });
    }

    private void stopped() {
        stage("a job stopped", 2500, () -> {
            hall.remove(0);
            byBender.add(plates);
            before = has(AdnKey.of(iron));
            other = has(plates.makes());
            job = Job.start(net, plan(plates, 500), null);
        }, () -> {
            if (since == 60) {
                check(has(AdnKey.of(iron)) == before - 500 * plates.need[0], "a job holds all it needs from the start: nobody else can take it");
                job.cancel();
                check(net.jobs.isEmpty() && net.due.isEmpty(), "stopped, it is off the list");
            }
            return since > 100 && !bender.isActive() && Port.at(world, bender.xCoord, y, bender.zCoord, ForgeDirection.SOUTH)
                .clear(new java.util.HashSet<>()) && ++calm > 40;
        }, () -> {
            long left = has(AdnKey.of(iron)), came = has(plates.makes()) - other;
            check((before - left) * plates.make[0] == came * plates.need[0], String.format("what it held is back, and what the machine had already been given came as %,d plates: nothing lost", came));
        });
    }

    private int calm;

    private void saved() {
        stage("a job saved and read", 3000, () -> {
            before = has(plates.makes());
            job = Job.start(net, plan(plates, 90), null);
        }, () -> {
            if (since == 100) {
                NBTTagCompound t = job.write();
                net.jobs.remove(job);
                net.due.clear();
                Job j = Job.read(t);
                check(j.id == job.id && j.done == job.done && j.count == job.count && j.hand.equals(job.hand) && j.due.equals(job.due) && j.tasks.size() == job.tasks.size(), "a job read again is the same: " + job.done + " done, owed " + job.due.values());
                j.join(net);
                job = j;
            }
            return since > 100 && net.jobs.isEmpty();
        }, () -> check(has(plates.makes()) == before + 90 * plates.make[0], "and it goes on to the end"));
    }

    private Rite melted;

    /** With GregTech's machines at work: an item by the hundred and a fluid. */
    private void stock() {
        stage("plates and a molten metal kept in stock", 4000, () -> {
            net.insert(iron, 1000, false);
            net.insert(melted.in[0], 20, false);
            before = has(plates.makes()) + 100 * plates.make[0];
            other = has(molten) + 5 * melted.make[0];
            calm = 0;
            net.keep(plates.makes(), before);
            net.keep(molten, other);
        }, () -> {
            if (!net.jobs.isEmpty() || has(plates.makes()) < before || has(molten) < other) return false;
            if (calm++ == 0) {
                net.take(plates.makes(), 30 * plates.make[0], false);
                net.take(molten, melted.make[0], false);
                return false;
            }
            return calm > 60;
        }, () -> {
            check(has(plates.makes()) == before && has(molten) == other, String.format("GregTech's machines keep %,d %s and %,d mB of %s in stock, and make again what was taken", has(plates.makes()), plates.makes()
                .title(), has(molten), molten.title()));
            net.keep(plates.makes(), 0);
            net.keep(molten, 0);
        });
    }

    // ---- the same in an ME network ---------------------------------------------------------------------------------------------------

    /** Nanoseconds of each round of the same job: our networks' own tick, and the ME grid's own update. */
    private final List<Long> ours = new java.util.ArrayList<>(), theirs = new java.util.ArrayList<>();
    private long spent, spans;

    private static double middle(List<Long> l) {
        List<Long> s = new java.util.ArrayList<>(l);
        java.util.Collections.sort(s);
        return s.get(s.size() / 2);
    }

    /** ME: a drive, interfaces with patterns at chests that stand for machines, a crafting CPU. */
    private static final class Ae {

        static final int CRAFTS = 1024, ROUNDS = 7;
        static java.lang.reflect.Method update;
        static Future<appeng.api.networking.crafting.ICraftingJob> plan;
        static appeng.api.networking.crafting.ICraftingLink link;
        static appeng.api.networking.IGrid grid;
        static final appeng.api.networking.security.BaseActionSource SRC = new appeng.api.networking.security.BaseActionSource();
        static ItemStack from, to;

        static void stages(AdnCraftSelfTest t) {
            from = new ItemStack(Items.iron_ingot);
            to = new ItemStack(Items.gold_nugget);
            int x = t.bx + 20, z = t.bz;
            t.stage("our crafts, timed", 1200, () -> {
                AdnTankSelfTest.emptyAll(t.net);
                TileEnvoy e = t.envoy(x, t.y, z);
                for (int i = 0; i < 2; i++) t.world.setBlock(x - 1 + i * 2, t.y, z, Blocks.chest, 0, 3);
                e.add(t.menu(e)
                    .rite(message(false, new Object[][] { { from } }, new long[] { 1 }, new Object[] { to }, new long[] { 1 })));
            }, () -> {
                if (since(t) < 40) return false;
                if (since(t) > 40) {
                    t.spent += AdnNets.lastTickNanos;
                    t.spans++;
                    AdnNets.lastTickNanos = 0;
                    work(t, x);
                    if (!t.net.jobs.isEmpty()) return false;
                    t.ours.add(t.spent);
                    if (t.ours.size() == ROUNDS) return true;
                }
                t.net.insert(from, CRAFTS, false);
                Plan p = new Plan(t.net, AdnKey.of(to), CRAFTS);
                long t0 = System.nanoTime();
                Job.start(t.net, p, null);
                t.spent = System.nanoTime() - t0;
                AdnNets.lastTickNanos = 0;
                return false;
            }, () -> {
                check(t.has(AdnKey.of(to)) == (long) CRAFTS * ROUNDS, ROUNDS + " times " + CRAFTS + " crafts through two chests: all came back");
                SelfTest.log("adncraft: ours, nanoseconds a round: " + t.ours + ", " + t.spans + " ticks in all");
                t.world.setBlockToAir(x, t.y, z);
            });
            t.stage("the ME network is up", 200, () -> build(t, x, z + 3), () -> since(t) > 100, () -> {
                grid = ((appeng.api.networking.IGridHost) t.world.getTileEntity(x, t.y, z + 4)).getGridNode(ForgeDirection.UP)
                    .getGrid();
                appeng.api.networking.crafting.ICraftingGrid c = grid.getCache(appeng.api.networking.crafting.ICraftingGrid.class);
                check(c.getCpus()
                    .size() == 1, "an ME network with a drive, an interface between the two chests and a crafting CPU");
            });
            t.stage("AE2's crafts, timed", 2400, () -> {
                t.spans = 0;
                link = null;
                plan = null;
                update = Class.forName("appeng.me.Grid")
                    .getMethod("update");
                update.setAccessible(true);
            }, () -> {
                appeng.api.networking.crafting.ICraftingGrid c = grid.getCache(appeng.api.networking.crafting.ICraftingGrid.class);
                if (plan == null) {
                    ((appeng.api.networking.storage.IStorageGrid) grid.getCache(appeng.api.networking.storage.IStorageGrid.class)).getItemInventory()
                        .injectItems(stack(from, CRAFTS), appeng.api.config.Actionable.MODULATE, SRC);
                    plan = c.beginCraftingJob(t.world, grid, SRC, stack(to, CRAFTS), null);
                    return false;
                }
                if (!plan.isDone()) return false;
                try {
                    if (link == null) {
                        appeng.api.networking.crafting.ICraftingJob j = plan.get();
                        long t0 = System.nanoTime();
                        link = c.submitJob(j, null, null, false, SRC);
                        t.spent = System.nanoTime() - t0;
                        if (link == null) return false;
                    }
                    // The grid's own ticks, one after another: nothing else of the server is in the time
                    long want = (long) CRAFTS * (t.theirs.size() + 1), t1 = System.nanoTime();
                    while (System.nanoTime() - t1 < 25_000_000) {
                        long t0 = System.nanoTime();
                        update.invoke(grid);
                        t.spent += System.nanoTime() - t0;
                        t.spans++;
                        aeWork(t, x, z + 3);
                        if (held(to) < want) continue;
                        t.theirs.add(t.spent);
                        plan = null;
                        link = null;
                        return t.theirs.size() == ROUNDS;
                    }
                    return false;
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }, () -> {
                double ae = middle(t.theirs) / CRAFTS, us = middle(t.ours) / CRAFTS;
                SelfTest.log("adncraft: AE2's, nanoseconds a round: " + t.theirs + ", " + t.spans + " grid ticks in all");
                check(us * 2 < ae, String.format("%,d crafts handed to two machines and brought back, the middle of %d rounds: ours %,.0f ns a craft, AE2's %,.0f ns (%.1fx)", CRAFTS, ROUNDS, us, ae, ae / us));
            });
        }

        // ---- how each grows with the number of devices ---------------------------------------------------------------------

        /** 28 networks of 7 interfaces (as many as one without a controller takes) beside one network of 196 Envoys. */
        static final int ROWS = 14, EACH = 7, MANY = ROWS * 2 * EACH;
        static final List<appeng.api.networking.IGrid> grids = new java.util.ArrayList<>();
        static double envoysNone;

        static void grows(AdnCraftSelfTest t) {
            t.stage("196 interfaces and 196 Envoys stand", 300, () -> {
                envoysNone = idle(t);
                for (int k = 0; k < ROWS * 2; k++) small(t, t.bx, t.y + k / ROWS * 4, t.bz + 6 + k % ROWS * 2, EACH);
                small(t, t.bx, t.y, t.bz + 36, 0);
                for (int i = 0; i < MANY; i++) {
                    int x = t.bx + 11 + i % ROWS, z = t.bz + 6 + i / ROWS * 2;
                    TileEnvoy e = t.envoy(x, t.y + 4, z);
                    t.world.setBlock(x, t.y + 5, z, Blocks.dropper, 0, 2);
                    e.add(t.menu(e)
                        .rite(message(false, new Object[][] { { from } }, new long[] { 1 }, new Object[] { to }, new long[] { 1 })));
                }
            }, () -> since(t) > 200, () -> {
                update = Class.forName("appeng.me.Grid")
                    .getMethod("update");
                update.setAccessible(true);
                int up = 0;
                for (int k = 0; k < ROWS * 2; k++) {
                    int yy = t.y + k / ROWS * 4, z = t.bz + 6 + k % ROWS * 2;
                    grids.add(node(t, t.bx, yy, z).getGrid());
                    for (int i = 0; i < EACH; i++) if (node(t, t.bx + 2 + i, yy, z).isActive()) up++;
                }
                appeng.api.networking.IGrid none = node(t, t.bx, t.y, t.bz + 36).getGrid();
                double ae = 0, bare = grid(none), ours = idle(t);
                for (appeng.api.networking.IGrid g : grids) ae += grid(g);
                double each = (ae - bare * grids.size()) / MANY;
                SelfTest.log(String.format("adncraft: idle, %d interfaces running: %,.0f ns a tick (%,.0f ns for each interface; a network without any %,.0f ns)", up, ae, each, bare));
                SelfTest.log(String.format("adncraft: idle, %d Envoys: %,.0f ns a tick; without any: %,.0f ns", MANY, ours, envoysNone));
                check(up == MANY, "all " + MANY + " interfaces are running");
                check(ours < envoysNone + 200 && ours * 10 < ae, String.format("%d Envoys cost %,.0f ns a tick while idle (%,.0f without any), %d interfaces %,.0f ns", MANY, ours, envoysNone, MANY, ae));
            });
            t.stage("a job over 196 Envoys", 1200, () -> {
                AdnTankSelfTest.emptyAll(t.net);
                t.ours.clear();
                t.spans = 0;
            }, () -> {
                if (since(t) > 1) {
                    t.spent += AdnNets.lastTickNanos;
                    t.spans++;
                    AdnNets.lastTickNanos = 0;
                    for (int i = 0; i < MANY; i++) turn((IInventory) t.world.getTileEntity(t.bx + 11 + i % ROWS, t.y + 5, t.bz + 6 + i / ROWS * 2));
                    if (!t.net.jobs.isEmpty()) return false;
                    t.ours.add(t.spent);
                    if (t.ours.size() == ROUNDS) return true;
                }
                t.net.insert(from, MANY * 64, false);
                Plan p = new Plan(t.net, AdnKey.of(to), MANY * 64);
                long t0 = System.nanoTime();
                Job.start(t.net, p, null);
                t.spent = System.nanoTime() - t0;
                AdnNets.lastTickNanos = 0;
                return false;
            }, () -> {
                double us = middle(t.ours) / (MANY * 64);
                SelfTest.log("adncraft: over " + MANY + " Envoys, nanoseconds a round: " + t.ours + ", " + t.spans + " ticks in all");
                check(t.has(AdnKey.of(to)) == (long) MANY * 64 * ROUNDS && us < 5000, String.format("%,d crafts over %d machines: %,.0f ns a craft, and all came back", MANY * 64, MANY, us));
            });
        }

        static appeng.api.networking.IGridNode node(AdnCraftSelfTest t, int x, int y, int z) {
            return ((appeng.api.networking.IGridHost) t.world.getTileEntity(x, y, z)).getGridNode(ForgeDirection.UP);
        }

        /** A network of its own: power, a drive with iron, and interfaces with a pattern and a machine; nothing kept in stock, their lightest use. */
        static void small(AdnCraftSelfTest t, int x, int y, int z, int interfaces) throws Exception {
            appeng.api.definitions.IDefinitions d = appeng.api.AEApi.instance()
                .definitions();
            World w = t.world;
            w.setBlock(x, y, z, d.blocks()
                .energyCellCreative()
                .maybeBlock()
                .get(), 0, 3);
            w.setBlock(x + 1, y, z, d.blocks()
                .drive()
                .maybeBlock()
                .get(), 0, 3);
            ((IInventory) w.getTileEntity(x + 1, y, z)).setInventorySlotContents(0, d.items()
                .cell16384k()
                .maybeStack(1)
                .get());
            for (int i = 0; i < interfaces; i++) {
                w.setBlock(x + 2 + i, y, z, d.blocks()
                    .iface()
                    .maybeBlock()
                    .get(), 0, 3);
                w.setBlock(x + 2 + i, y + 1, z, Blocks.dropper, 0, 2);
                IInventory patterns = ((appeng.helpers.IInterfaceHost) w.getTileEntity(x + 2 + i, y, z)).getInterfaceDuality()
                    .getPatterns();
                patterns.setInventorySlotContents(0, pattern());
            }
        }

        /** A quiet tick of that grid: the middle of 7 rounds of 200. */
        static double grid(appeng.api.networking.IGrid g) throws Exception {
            return AdnPerfTest.time(200, () -> {
                for (int i = 0; i < 200; i++) update.invoke(g);
            });
        }

        /** A quiet tick of all our networks. */
        static double idle(AdnCraftSelfTest t) throws Exception {
            AdnNets nets = new AdnNets();
            TickEvent.ServerTickEvent e = new TickEvent.ServerTickEvent(TickEvent.Phase.END);
            for (int i = 0; i < 100; i++) nets.onServerTick(e); // what was still to do
            return AdnPerfTest.time(2000, () -> {
                for (int i = 0; i < 2000; i++) nets.onServerTick(e);
            });
        }

        static int since(AdnCraftSelfTest t) {
            return t.since;
        }

        /** The chests stand for quick machines: what is in them turns into the product each tick. */
        static void work(AdnCraftSelfTest t, int x) {
            for (int i = 0; i < 2; i++) turn((IInventory) t.world.getTileEntity(x - 1 + i * 2, t.y, t.bz));
        }

        static void turn(IInventory c) {
            for (int i = 0; i < c.getSizeInventory(); i++) {
                ItemStack s = c.getStackInSlot(i);
                if (s != null && s.getItem() == from.getItem()) c.setInventorySlotContents(i, new ItemStack(to.getItem(), s.stackSize));
            }
        }

        static appeng.api.storage.data.IAEItemStack stack(ItemStack s, long n) {
            appeng.api.storage.data.IAEItemStack a = appeng.api.AEApi.instance()
                .storage()
                .createItemStack(s);
            a.setStackSize(n);
            return a;
        }

        static long held(ItemStack s) {
            appeng.api.storage.data.IAEItemStack a = ((appeng.api.networking.storage.IStorageGrid) grid.getCache(appeng.api.networking.storage.IStorageGrid.class)).getItemInventory()
                .getStorageList()
                .findPrecise(stack(s, 1));
            return a == null ? 0 : a.getStackSize();
        }

        static void build(AdnCraftSelfTest t, int x, int z) throws Exception {
            appeng.api.definitions.IDefinitions d = appeng.api.AEApi.instance()
                .definitions();
            World w = t.world;
            int y = t.y;
            // The interface with a chest on both sides; behind it a drive, power and the CPU
            for (int i = 0; i < 2; i++) w.setBlock(x - 1 + i * 2, y, z, Blocks.chest, 0, 3);
            w.setBlock(x, y, z, d.blocks()
                .iface()
                .maybeBlock()
                .get(), 0, 3);
            w.setBlock(x, y, z + 1, d.blocks()
                .drive()
                .maybeBlock()
                .get(), 0, 3);
            ((IInventory) w.getTileEntity(x, y, z + 1)).setInventorySlotContents(0, d.items()
                .cell16384k()
                .maybeStack(1)
                .get());
            w.setBlock(x, y, z + 2, d.blocks()
                .energyCellCreative()
                .maybeBlock()
                .get(), 0, 3);
            ItemStack cpu = d.blocks()
                .craftingStorage64k()
                .maybeStack(1)
                .get();
            w.setBlock(x, y, z + 3, Block.getBlockFromItem(cpu.getItem()), cpu.getItemDamage(), 3);
            // Eight co-processing units: nine crafts a tick
            ItemStack more = d.blocks()
                .craftingAccelerator()
                .maybeStack(1)
                .get();
            for (int i = 0; i < 8; i++) w.setBlock(x, y, z + 4 + i, Block.getBlockFromItem(more.getItem()), more.getItemDamage(), 3);
            IInventory patterns = ((appeng.helpers.IInterfaceHost) w.getTileEntity(x, y, z)).getInterfaceDuality()
                .getPatterns();
            patterns.setInventorySlotContents(0, pattern());
        }

        private static ItemStack pattern() {
            ItemStack p = appeng.api.AEApi.instance()
                .definitions()
                .items()
                .encodedPattern()
                .maybeStack(1)
                .get();
            NBTTagCompound n = new NBTTagCompound();
            NBTTagList in = new NBTTagList(), out = new NBTTagList();
            in.appendTag(from.writeToNBT(new NBTTagCompound()));
            out.appendTag(to.writeToNBT(new NBTTagCompound()));
            n.setTag("in", in);
            n.setTag("out", out);
            n.setBoolean("crafting", false);
            p.setTagCompound(n);
            return p;
        }

        /** Machines put their products into the interface. */
        static void aeWork(AdnCraftSelfTest t, int x, int z) {
            for (int i = 0; i < 2; i++) {
                IInventory c = (IInventory) t.world.getTileEntity(x - 1 + i * 2, t.y, z);
                turn(c);
                appeng.api.storage.IMEMonitor<appeng.api.storage.data.IAEItemStack> m = ((appeng.api.networking.storage.IStorageGrid) grid.getCache(appeng.api.networking.storage.IStorageGrid.class)).getItemInventory();
                for (int k = 0; k < c.getSizeInventory(); k++) {
                    ItemStack s = c.getStackInSlot(k);
                    if (s == null || s.getItem() != to.getItem()) continue;
                    m.injectItems(stack(s, s.stackSize), appeng.api.config.Actionable.MODULATE, SRC);
                    c.setInventorySlotContents(k, null);
                }
            }
        }
    }

    private void finish() {
        try {
            if (net != null) {
                for (Job j : net.jobs.toArray(new Job[0])) j.cancel();
                AdnTankSelfTest.emptyAll(net);
            }
            for (int x = bx - 2; x < bx + 28; x++) for (int z = bz - 2; z < bz + 40; z++) for (int yy = y - 1; yy < y + 8; yy++) {
                TileEntity te = world.getTileEntity(x, yy, z);
                if (te instanceof IInventory) for (int i = 0; i < ((IInventory) te).getSizeInventory(); i++) ((IInventory) te).setInventorySlotContents(i, null);
                if (te instanceof TileVault) for (int i = 0; i < TileVault.SIZE; i++) ((TileVault) te).inventory.setInventorySlotContents(i, null);
                if (!world.isAirBlock(x, yy, z)) world.setBlock(x, yy, z, Blocks.air, 0, 2);
            }
            if (nether != null) nether.setBlockToAir(bx + 8, 125, bz + 8);
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adncraft clean-up", t);
        }
        SelfTest.summary();
    }
}
