package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.ChannelRig;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 2.22.0, a server without GregTech: {@code valiertweaks selftest standalone} checks its recipes, boiler, steam furnace
 * and quests, and leaves a furnace in the middle of a job; {@code selftest standaloneload}, after a restart, checks that
 * one goes on. {@code selftest standalonerig} builds a boiler and a furnace at the spawn for a player to use.
 */
public final class StandaloneSelfTest {

    static final UUID OWNER = UUID.nameUUIDFromBytes("vtweaks-standalone".getBytes());
    static final String CH = "selftest-alone-";
    static final int FURNACE = SteamKind.FURNACE.ordinal();
    private final WorldServer world = DimensionManager.getWorld(0);
    private final int bx = SelfTest.CX << 4, bz = SelfTest.CZ << 4, y = 90;
    private final boolean load;
    private int ticks;

    private StandaloneSelfTest(boolean load) {
        this.load = load;
    }

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    public static void start(String step) {
        if (MachineProfile.gregTech()) {
            check(false, step + " needs a server without GregTech");
            SelfTest.summary();
            return;
        }
        if ("standalonerig".equals(step)) {
            try {
                rig();
            } catch (Throwable t) {
                ValierTweaks.LOG.error("[ValierTweaks SelfTest] standalonerig threw", t);
                check(false, "the rig was built (" + t + ")");
            }
            SelfTest.summary();
            return;
        }
        StandaloneSelfTest s = new StandaloneSelfTest("standaloneload".equals(step));
        s.keep();
        FMLCommonHandler.instance()
            .bus()
            .register(s);
    }

    private void keep() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 4, (bz >> 4) + 4);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        keep();
        if (++ticks < 20) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            if (load) {
                loaded();
                if (Loader.isModLoaded("betterquesting")) com.valier.tweaks.quests.StandaloneQuestTest.run(true);
            } else {
                clear(bx - 4, bx + 60);
                ChannelRig.clear(CH);
                steam();
                recipes();
                hidden();
                boiler();
                exact();
                stops();
                broken();
                saved();
                PumpSelfTest.run(world, bx + 128, y, bz); // 2.23.0
                if (Loader.isModLoaded("betterquesting")) com.valier.tweaks.quests.StandaloneQuestTest.run(false);
                else SelfTest.log("BetterQuesting isn't here: the machines work without it");
                leave();
            }
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] standalone threw", t);
            check(false, "the standalone checks ran without an exception (" + t + ")");
        }
        ChannelRig.clear(CH);
        SelfTest.summary();
    }

    private void clear(int x0, int x1) {
        for (int x = x0; x < x1; x++) for (int z = bz - 4; z < bz + 40; z++) for (int h = y - 2; h < y + 9; h++)
            if (!world.isAirBlock(x, h, z)) world.setBlock(x, h, z, Blocks.air, 0, 2);
    }

    // ---- what there is ---------------------------------------------------------------------------------------------------

    private void steam() {
        Fluid f = TileArcaneBoiler.steam(), own = FluidRegistry.getFluid("valiertweaks.steam"), theirs = FluidRegistry.getFluid("steam");
        SelfTest.log("steam is \"" + (f == null ? null : f.getName()) + "\"; other mods: " + Loader.instance()
            .getActiveModList()
            .size());
        check(f != null && (theirs != null ? f == theirs && own == null : f == own),
            theirs != null ? "another mod's steam is used, and no second one is registered" : "without another mod's steam there is our own, " + f.getName());
        check(f != null && f.isGaseous() && (theirs != null || f.getTemperature() == 373 && f.getBlock() == null), "it is a gas, and ours has no block");
    }

    private static ItemStack part(int k) {
        return new ItemStack(ModBlocks.machinePart, 1, k);
    }

    @SuppressWarnings("unchecked")
    private static List<IRecipe> making(ItemStack s) {
        List<IRecipe> l = new ArrayList<>();
        for (IRecipe r : (List<IRecipe>) CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack o = r.getRecipeOutput();
            if (o != null && o.getItem() == s.getItem() && o.getItemDamage() == s.getItemDamage()) l.add(r);
        }
        return l;
    }

    /** What a recipe asks for, one item for each place; null for a place nothing fits. */
    private static List<ItemStack> needs(IRecipe r) {
        Object[] in = r instanceof net.minecraftforge.oredict.ShapedOreRecipe ? ((net.minecraftforge.oredict.ShapedOreRecipe) r).getInput()
            : r instanceof net.minecraft.item.crafting.ShapedRecipes ? ((net.minecraft.item.crafting.ShapedRecipes) r).recipeItems : new Object[] { null };
        List<ItemStack> l = new ArrayList<>();
        for (Object o : in) {
            if (o == null && in.length > 1) continue;
            if (o instanceof List) o = ((List<?>) o).isEmpty() ? null : ((List<?>) o).get(0);
            l.add(o instanceof ItemStack ? (ItemStack) o : null);
        }
        return l;
    }

    private void recipes() {
        List<ItemStack> five = new ArrayList<>();
        for (int k = 0; k < 5; k++) five.add(part(k));
        five.add(new ItemStack(ModBlocks.arcaneBoiler));
        five.add(new ItemStack(ModBlocks.steamMachine, 1, FURNACE));
        int craft = 0;
        TreeSet<String> foreign = new TreeSet<>();
        String none = "";
        five.add(new ItemStack(ModBlocks.steamMachine, 1, SteamKind.WATER_PUMP.ordinal()));
        for (ItemStack s : five) {
            boolean can = false;
            for (IRecipe r : making(s)) {
                boolean all = true;
                for (ItemStack n : needs(r)) {
                    all &= n != null;
                    String id = n == null ? "nothing" : Item.itemRegistry.getNameForObject(n.getItem());
                    if (!id.startsWith("minecraft:") && !id.startsWith(ValierTweaks.MODID + ":")) foreign.add(id);
                }
                can |= all;
            }
            if (can) craft++;
            else none += s.getDisplayName() + "; ";
        }
        check(craft == 8, "the five machine blocks, the boiler, steam furnace and pump can be crafted (" + craft + " of 8; not: " + none + ")");
        check(foreign.isEmpty(), "from Minecraft's items and our own only (" + foreign + ")");
    }

    private void hidden() {
        int bad = 0, held = 0;
        String which = "";
        for (int k = 0; k < SteamKind.ALL.length; k++) if (k != FURNACE && k != SteamKind.WATER_PUMP.ordinal() && !making(new ItemStack(ModBlocks.steamMachine, 1, k)).isEmpty()) {
            bad++;
            which += SteamKind.of(k) + " ";
        }
        for (Object o : Block.blockRegistry) {
            if (!(o instanceof BlockSoloMachine || o instanceof BlockGrandMachine || o instanceof BlockGrandPart)) continue;
            held++;
            for (int m = 0; m < 16; m++) if (!making(new ItemStack((Block) o, 1, m)).isEmpty()) {
                bad++;
                which += Block.blockRegistry.getNameForObject(o) + "@" + m + " ";
            }
        }
        check(bad == 0 && held >= 6, "no recipe makes a machine that needs GregTech; their " + held + " blocks keep their names for saves (" + which + ")");
        int ran = 0;
        for (int k = 0; k < SteamKind.ALL.length; k++) {
            if (k == FURNACE || k == SteamKind.WATER_PUMP.ordinal()) continue;
            TileSteamMachine b = furnace(bx + 10, bz + 10, 2, 3, k);
            b.slots[0] = new ItemStack(Blocks.sand, 8);
            b.changed = true;
            b.steam = 5000;
            run(b, 200);
            if (b.job != null || b.slots[0] == null || b.slots[0].stackSize != 8 || b.steam != 5000 || b.modes() != 0) ran++;
            clear(bx, bx + 25);
        }
        check(ran == 0, "one of the other seven placed by hand does nothing and uses nothing (" + ran + " did)");
    }

    // ---- the machines ----------------------------------------------------------------------------------------------------

    private TileSteamMachine furnace(int x, int z, int facing, int l, int kind) {
        return furnace(world, x, y, z, facing, l, kind);
    }

    static TileSteamMachine furnace(WorldServer w, int x, int y, int z, int facing, int l, int kind) {
        w.setBlock(x, y + 1, z, ModBlocks.steamMachine, kind, 3);
        TileSteamMachine b = (TileSteamMachine) w.getTileEntity(x, y + 1, z);
        b.facing = facing;
        b.owner = OWNER;
        parts(w, b, l);
        run(b, 12);
        return b;
    }

    static void parts(WorldServer w, TileMachine b, int l) {
        Shape s = b.shape();
        for (int h = s.bottom(); h <= s.top(); h++) for (int d = 0; d < l; d++) for (int a = s.low(); a <= s.high(); a++) {
            int k = s.part(a, h, d, l);
            if (k < 0) continue;
            int[] o = Shape.offset(b.facing, a, h, d);
            w.setBlock(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2], ModBlocks.machinePart, k, 3);
        }
    }

    static TileArcaneBoiler boiler(WorldServer w, int x, int y, int z, int facing, int l) {
        w.setBlock(x, y + 1, z, ModBlocks.arcaneBoiler, 0, 3);
        TileArcaneBoiler b = (TileArcaneBoiler) w.getTileEntity(x, y + 1, z);
        b.facing = facing;
        b.owner = OWNER;
        parts(w, b, l);
        for (int i = 0; i < 12; i++) b.updateEntity();
        return b;
    }

    private static void run(TileSteamMachine b, int n) {
        for (int i = 0; i < n; i++) b.updateEntity();
    }

    private static int out(TileSteamMachine b, Item what) {
        int n = 0;
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++)
            if (b.slots[i] != null && b.slots[i].getItem() == what) n += b.slots[i].stackSize;
        return n;
    }

    private static int in(TileSteamMachine b) {
        int n = 0;
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (b.slots[i] != null) n += b.slots[i].stackSize;
        return n;
    }

    private static final Item GLASS = Item.getItemFromBlock(Blocks.glass);

    private void boiler() {
        String bad = "";
        for (int l = Shape.MIN; l <= Shape.MAX; l++) for (int f = 2; f <= 5; f++) {
            TileArcaneBoiler b = boiler(world, bx + 10, y, bz + 10, f, l);
            if (b.length != l) bad += "boiler " + l + "/" + f + " ";
            clear(bx, bx + 25);
            TileSteamMachine s = furnace(bx + 10, bz + 10, f, l, FURNACE);
            if (s.length != l) bad += "furnace " + l + "/" + f + " ";
            clear(bx, bx + 25);
        }
        check(bad.isEmpty(), "the boiler and the furnace form at every length and facing (" + bad + ")");

        TileArcaneBoiler b = boiler(world, bx + 10, y, bz + 10, 2, 5);
        int poured = b.pour(new FluidStack(FluidRegistry.WATER, 8000), true);
        b.slots[0] = new ItemStack(Items.coal, 32);
        for (int i = 0; i < 12_000 && b.steam < 200_000; i++) b.updateEntity();
        FluidTankInfo[] t = b.tanks();
        check(poured == 8000 && b.steam >= 200_000 && t[0].fluid != null && t[0].fluid.getFluid() == TileArcaneBoiler.steam() && t[0].fluid.amount == b.steam
            && t[1].fluid != null && t[1].fluid.amount == b.water && b.water < 8000,
            "it burns coal, boils water, and its gauges show what it holds (" + b.steam + " mB steam, " + b.water + " mB water, " + (b.slots[0] == null ? 0 : b.slots[0].stackSize) + " coal left)");
        long made = b.steam;
        double water = 8000 - b.water;
        check(Math.abs(made / water - TileArcaneBoiler.STEAM_PER_WATER) < 2, "at " + TileArcaneBoiler.STEAM_PER_WATER + " mB of steam for each mB of water (" + made / water + ")");

        // by a pipe's hands: out of any block of the boiler, into any block of the furnace
        TileSteamMachine s = furnace(bx + 30, bz + 10, 2, 5, FURNACE);
        int before = b.steam;
        net.minecraftforge.fluids.IFluidHandler from = last(b);
        FluidStack got = from.drain(ForgeDirection.UP, 6000, true);
        net.minecraftforge.fluids.IFluidHandler to = last(s);
        int went = got == null ? 0 : to.fill(ForgeDirection.EAST, got, true);
        check(got != null && got.amount == 6000 && b.steam == before - 6000 && went == 6000 && s.steam == 6000 && s.tanks()[0].fluid.amount == 6000,
            "steam moved from a block of one to a block of the other: " + (got == null ? 0 : got.amount) + " out, " + went + " in, on both gauges");
        check(to.fill(ForgeDirection.EAST, new FluidStack(FluidRegistry.WATER, 1000), true) == 0, "the furnace takes no water");

        // by a tag, through a fluid barrel
        ChannelRig.fluid(world, bx + 20, y, bz + 2, OWNER, CH + "steam", null);
        b.setTag(TileArcaneBoiler.TAG_STEAM, CH + "steam");
        b.redstone = 1; // no more is made
        long boiler = b.steam;
        for (int i = 0; i < 20; i++) b.updateEntity();
        String scope = String.valueOf(TeamScope.of(OWNER));
        long barrel = ChannelRig.tank(0, scope, CH + "steam");
        s.setTag(TileSteamMachine.TAG_STEAM, CH + "steam");
        s.steam = 0;
        run(s, 60);
        long left = ChannelRig.tank(0, scope, CH + "steam");
        check(barrel > 0 && b.steam == boiler - barrel && s.steam > 0 && left == barrel - s.steam,
            "and by a steam tag: " + barrel + " mB to a fluid barrel, " + s.steam + " of it on to the furnace");
        clear(bx, bx + 50);
    }

    /** Its topmost block, farthest from the controller: pipes may join any of them. */
    private net.minecraftforge.fluids.IFluidHandler last(TileMachine b) {
        net.minecraftforge.fluids.IFluidHandler[] f = { null };
        b.each((x, h, z) -> {
            net.minecraft.tileentity.TileEntity te = world.getTileEntity(x, h, z);
            if (te instanceof TileMachinePart) f[0] = (net.minecraftforge.fluids.IFluidHandler) te;
        });
        return f[0];
    }

    private void exact() {
        TileSteamMachine b = furnace(bx + 10, bz + 10, 2, 3, FURNACE);
        ItemStack sand = new ItemStack(Blocks.sand, 3);
        check(b.valid(0, sand) && b.valid(0, new ItemStack(Blocks.log)) && !b.valid(0, new ItemStack(Items.stick)), "it takes what a furnace smelts and nothing else");
        b.slots[0] = sand;
        b.steam = 1279;
        run(b, 400);
        check(in(b) == 2 && b.job != null && b.steam == 9 && b.status == TileRecipeMachine.NO_POWER && out(b, GLASS) == 0,
            "with 1,279 mB of steam one sand is in the works and no glass is out (" + in(b) + " sand left, " + b.steam + " mB left, " + out(b, GLASS) + " glass)");
        b.pour(new FluidStack(TileArcaneBoiler.steam(), 1), true);
        run(b, 1);
        check(in(b) == 1 && out(b, GLASS) == 1 && b.steam == 0 && b.finished == 1,
            "1 mB more gives exactly one glass; the next sand goes in (" + in(b) + " sand left, " + b.steam + " mB, " + out(b, GLASS) + " glass)");
        b.steam = 1280 * 2 + 5;
        run(b, 600);
        check(in(b) == 0 && out(b, GLASS) == 3 && b.steam == 5 && b.finished == 3, "3 sand in all, 3 glass, 1,280 mB each (" + b.steam + " of 5 mB over)");
        clear(bx, bx + 25);
    }

    private void stops() {
        TileSteamMachine b = furnace(bx + 10, bz + 10, 2, 3, FURNACE);
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) b.slots[i] = new ItemStack(Blocks.stone, 64);
        b.slots[0] = new ItemStack(Blocks.sand, 2);
        b.changed = true;
        b.steam = 5000;
        run(b, 300);
        boolean waits = b.job == null && in(b) == 2 && b.steam == 5000 && b.status == TileRecipeMachine.FULL;
        b.take(TileRecipeMachine.IN, 64);
        b.changed = true;
        run(b, 130);
        check(waits && out(b, GLASS) == 1 && in(b) <= 1, "with its output full it takes no sand and no steam, and goes on once there is room");
        clear(bx, bx + 25);

        b = furnace(bx + 10, bz + 10, 2, 3, FURNACE);
        b.slots[0] = new ItemStack(Blocks.sand, 1);
        b.changed = true;
        b.steam = 1280;
        run(b, 40);
        int steam = b.steam;
        double done = b.job.done;
        b.redstone = 1; // only with a signal: there is none
        run(b, 200);
        boolean held = b.status == TileRecipeMachine.STOPPED && b.steam == steam && b.job != null && b.job.done == done;
        world.setBlock(b.xCoord, b.yCoord, b.zCoord - 1, Blocks.redstone_block);
        run(b, 20);
        boolean on = b.job != null && b.job.done > done;
        run(b, 200);
        check(held && on && out(b, GLASS) == 1 && b.steam == 0,
            "redstone stops it in the middle of a job at no cost, a real signal lets it finish (" + steam + " mB held, " + b.steam + " left, " + out(b, GLASS) + " glass)");
        world.setBlockToAir(b.xCoord, b.yCoord, b.zCoord - 1);
        clear(bx, bx + 25);
    }

    private void broken() {
        TileSteamMachine b = furnace(bx + 10, bz + 10, 2, 4, FURNACE);
        b.slots[0] = new ItemStack(Blocks.sand, 2);
        b.changed = true;
        b.steam = 2560;
        run(b, 50);
        int steam = b.steam, sand = in(b);
        double done = b.job.done;
        int[] o = Shape.offset(2, 1, 1, 1);
        int px = b.xCoord + o[0], py = b.yCoord + o[1], pz = b.zCoord + o[2], meta = world.getBlockMetadata(px, py, pz) & 7;
        world.setBlockToAir(px, py, pz);
        run(b, 100);
        boolean stood = b.length == 0 && b.steam == steam && b.job != null && b.job.done == done && in(b) == sand;
        world.setBlock(px, py, pz, ModBlocks.machinePart, meta, 3);
        run(b, 500);
        check(stood && b.length == 4 && out(b, GLASS) == 2 && in(b) == 0 && b.steam == 0,
            "a block broken in the middle of a job: it stands still; mended, it goes on: 2 sand, 2 glass, 2,560 mB (" + out(b, GLASS) + ", " + b.steam + " left)");
        clear(bx, bx + 25);
    }

    private void saved() {
        TileSteamMachine b = furnace(bx + 10, bz + 10, 2, 3, FURNACE);
        b.slots[0] = new ItemStack(Blocks.sand, 1);
        b.changed = true;
        b.steam = 1280;
        run(b, 60);
        NBTTagCompound t = new NBTTagCompound(), u = new NBTTagCompound();
        b.writeToNBT(t);
        TileSteamMachine c = new TileSteamMachine();
        c.readFromNBT(t);
        c.writeToNBT(u);
        check(t.equals(u) && c.job != null && c.job.extra != null && c.job.extra.getBoolean("ValierStandaloneSmelt"), "saved and read back in the middle of a job: the same");
        // a job from a server with GregTech
        c = (TileSteamMachine) world.getTileEntity(b.xCoord, b.yCoord, b.zCoord);
        c.job.extra = null;
        int steam = c.steam;
        run(c, 300);
        check(c.job != null && c.steam == steam && out(c, GLASS) == 0, "a job begun with GregTech is kept as it is, not finished the cheap way");
        clear(bx, bx + 25);
    }

    // ---- over a restart ------------------------------------------------------------------------------------------------

    /** A furnace in the middle of a job, with redstone off so it stays there: for {@code standaloneload}. */
    private void leave() {
        PumpSelfTest.leave(world, bx + 128, y, bz);
        clear(bx, bx + 25);
        TileSteamMachine b = furnace(bx + 10, bz + 10, 3, 3, FURNACE);
        b.slots[0] = new ItemStack(Blocks.sand, 2);
        b.changed = true;
        b.steam = 1280 * 2;
        run(b, 60);
        b.redstone = 1;
        b.markDirty();
        SelfTest.log("LEFT " + state(b));
        check(b.job != null && in(b) == 1 && b.steam == 2560 - 600, "a furnace is left in the middle of a job for the restart");
    }

    private static String state(TileSteamMachine b) {
        return b.length + " long, " + in(b) + " sand, " + out(b, GLASS) + " glass, " + b.steam + " mB, job " + (b.job == null ? "none" : b.job.done + " of " + b.job.total);
    }

    private void loaded() {
        PumpSelfTest.found(world, bx + 128, y, bz);
        net.minecraft.tileentity.TileEntity te = world.getTileEntity(bx + 10, y + 1, bz + 10);
        check(te instanceof TileSteamMachine, "the furnace is there after the restart");
        if (!(te instanceof TileSteamMachine)) return;
        TileSteamMachine b = (TileSteamMachine) te;
        run(b, 12);
        SelfTest.log("FOUND " + state(b));
        check(b.length == 3 && b.job != null && b.job.done == 60 && in(b) == 1 && b.steam == 1960 && out(b, GLASS) == 0, "as it was left (" + state(b) + ")");
        b.redstone = 0;
        run(b, 600);
        check(b.job == null && in(b) == 0 && out(b, GLASS) == 2 && b.steam == 0, "and it finishes: 2 sand made 2 glass with 2,560 mB in all (" + state(b) + ")");
        clear(bx, bx + 25);
    }

    // ---- for a player --------------------------------------------------------------------------------------------------

    /** At the spawn, in a line: a boiler with coal and water, a fluid pipe from it, and a steam furnace. */
    static void rig() {
        WorldServer w = DimensionManager.getWorld(0);
        net.minecraft.util.ChunkCoordinates at = w.getSpawnPoint();
        int x = at.posX, y = 100, z = at.posZ;
        SelfTest.keepLoaded(w, (x >> 4) - 2, (z >> 4) - 2, (x >> 4) + 2, (z >> 4) + 2);
        for (int a = -12; a <= 12; a++) for (int c = -12; c <= 12; c++) for (int h = -1; h < 10; h++) w.setBlock(x + a, y + h, z + c, h < 0 ? Blocks.stonebrick : Blocks.air, 0, 2);
        TileArcaneBoiler b = boiler(w, x - 5, y, z + 2, 2, 5);
        b.pour(new FluidStack(FluidRegistry.WATER, 16_000), true);
        b.slots[0] = new ItemStack(Items.coal, 64);
        TileSteamMachine s = furnace(w, x + 5, y, z + 2, 2, 5, FURNACE);
        SelfTest.log("RIG boiler " + b.xCoord + " " + b.yCoord + " " + b.zCoord + " length " + b.length + " furnace " + s.xCoord + " " + s.yCoord + " " + s.zCoord + " length " + s.length);
        // both by one tag, for whoever is at the machines
        ChannelRig.fluid(w, x, y, z + 6, OWNER, "workshop-steam", null);
        b.setTag(TileArcaneBoiler.TAG_STEAM, "workshop-steam");
        s.setTag(TileSteamMachine.TAG_STEAM, "workshop-steam");
        ChannelRig.fluid(w, x + 2, y, z + 6, OWNER, "workshop-water", null); // 2.23.0: the pump's water goes to the boiler
        b.setTag(TileArcaneBoiler.TAG_WATER, "workshop-water");
        TileSteamMachine p = furnace(w, x, y, z + 3, 2, 3, SteamKind.WATER_PUMP.ordinal());
        for (int a = 0; a <= 1; a++) for (int c = 4; c <= 5; c++) w.setBlock(x + a, y - 1, z + c, Blocks.water, 0, 2);
        p.setTag(TileSteamMachine.TAG_STEAM, "workshop-steam");
        p.setTag(TileRecipeMachine.TAG_FLUID_OUT, "workshop-water");
        w.setSpawnLocation(x, y, z);
        for (int i = 0; i < 3000; i++) { // hot, and steam in the barrel
            b.water = 16_000;
            b.updateEntity();
        }
        b.setTag(TileArcaneBoiler.TAG_STEAM, ""); // what it makes now stays in it, for its gauge
        FMLCommonHandler.instance()
            .bus()
            .register(new Guest(x, y, z));
        check(b.length == 5 && s.length == 5, "a boiler and a steam furnace at the spawn");
        SelfTest.log("RIG at " + Arrays.toString(new int[] { x, y, z }));
    }

    /** Whoever joins stands at the machines and gets what the quests ask for, one thing every two seconds. */
    public static final class Guest {

        private final int x, y, z;

        Guest(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @SubscribeEvent
        public void joined(cpw.mods.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent e) {
            net.minecraft.entity.player.EntityPlayerMP p = (net.minecraft.entity.player.EntityPlayerMP) e.player;
            p.playerNetServerHandler.setPlayerLocation(x + 0.5, y, z + 0.5, 0, 12);
            java.util.Arrays.fill(p.inventory.mainInventory, null);
            p.inventory.addItemStackToInventory(new ItemStack(Blocks.sand, 3));
        }

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote || e.player.ticksExisted % 40 != 0) return;
            ItemStack[] l = { part(0), new ItemStack(ModBlocks.arcaneBoiler), new ItemStack(Items.water_bucket), part(4), new ItemStack(ModBlocks.steamMachine, 1, FURNACE) };
            int n = e.player.ticksExisted / 40 - 5;
            if (n < 0 || n >= l.length) return;
            e.player.inventory.addItemStackToInventory(l[n]);
            e.player.inventoryContainer.detectAndSendChanges();
            SelfTest.log("gave " + l[n].getDisplayName());
        }
    }
}
