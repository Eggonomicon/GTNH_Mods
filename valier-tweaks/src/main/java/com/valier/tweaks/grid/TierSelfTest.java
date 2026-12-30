package com.valier.tweaks.grid;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.PipeKind;
import com.valier.tweaks.pipe.PipeNetworks;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TileConduit;
import com.valier.tweaks.pipe.TilePipe;
import com.valier.tweaks.storage.BarrelTier;
import com.valier.tweaks.storage.TileBarrel;
import com.valier.tweaks.storage.TileTankBarrel;
import com.valier.tweaks.ModBlocks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest tiers} (2.25.0): the tiers past LuV. Every new block has its recipes, with every
 * ingredient real; pipes and conduits of each tier, wired and wireless, move what they say from one barrel to another;
 * plugs, points and cells carry each voltage's amps; barrels go from LuV to UXV by upgrades and keep what they hold; an
 * old config keeps its own numbers and only gains the new ones.
 */
public final class TierSelfTest { // public: Forge calls its tick handler from another class loader

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000071e5");
    static final String SCOPE = "p:" + OWNER;
    static final int WARM = 40, RUN = 100;
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 52) << 4, bz = (SelfTest.CZ + 40) << 4;
    int y, ticks;
    FakePlayer player;
    final List<Rig> rigs = new ArrayList<>();
    final List<Power> powers = new ArrayList<>();

    /** One barrel feeding another through two pipes of a tier. */
    static final class Rig {

        String name;
        boolean fluid;
        int tier;
        TileEntity to;
        long before;

        long now() {
            return fluid ? ((TileTankBarrel) to).amount() : ((TileBarrel) to).store()
                .count();
        }
    }

    /** A plug, a point beside a machine that takes everything, and a cell. */
    static final class Power {

        int tier;
        TileGridPlug plug;
        TileGridPoint point;
        Sink sink = new Sink();
        long refused, gave;
    }

    /** A test machine: takes any amps at any voltage, and remembers the highest. */
    static final class Sink extends TileEntity implements gregtech.api.interfaces.tileentity.IEnergyConnected {

        long got, volts, amps;

        @Override
        public long injectEnergyUnits(ForgeDirection side, long v, long a) {
            got += v * a;
            volts = Math.max(volts, v);
            amps = Math.max(amps, a);
            return a;
        }

        @Override
        public boolean inputEnergyFrom(ForgeDirection side) {
            return true;
        }

        @Override
        public boolean outputsEnergyTo(ForgeDirection side) {
            return false;
        }

        @Override
        public byte getColorization() {
            return -1;
        }

        @Override
        public byte setColorization(byte c) {
            return -1;
        }
    }

    public void start() {
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 4; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 2;
        player = new FakePlayer(world, new GameProfile(OWNER, "TierTester"));
        player.setPosition(bx + 8.5, y, bz + 8.5);
        try {
            recipes();
            config();
            upgrades();
            build();
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] tiers threw", e);
            SelfTest.check(false, "the tier rigs were built without an exception (" + e + ")");
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        SelfTest.log("tiers: built; running " + (WARM + RUN) + " ticks");
    }

    // ---- recipes -----------------------------------------------------------------------------------------------------

    /** Hand and assembler recipes for an item, those with a missing ingredient not counted. */
    private static int[] made(Item item, int damage) {
        int[] n = new int[2];
        for (Object r : CraftingManager.getInstance()
            .getRecipeList()) {
            Object[] in = r instanceof ShapedOreRecipe ? ((ShapedOreRecipe) r).getInput() : r instanceof ShapelessOreRecipe ? ((ShapelessOreRecipe) r).getInput()
                .toArray() : null;
            if (in == null) continue;
            ItemStack out = ((net.minecraft.item.crafting.IRecipe) r).getRecipeOutput();
            if (out == null || out.getItem() != item || out.getItemDamage() != damage) continue;
            boolean real = true;
            for (Object o : in) if (o instanceof List && ((List<?>) o).isEmpty()) real = false;
            if (real) n[0]++;
        }
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (r.mOutputs == null || r.mOutputs.length == 0 || r.mOutputs[0] == null || r.mOutputs[0].getItem() != item || r.mOutputs[0].getItemDamage() != damage) continue;
            boolean real = r.mInputs.length > 1;
            for (ItemStack s : r.mInputs) if (s == null || s.getItem() == null) real = false;
            if (real) n[1]++;
        }
        return n;
    }

    void recipes() {
        List<String> bad = new ArrayList<>();
        int all = 0;
        boolean tc = cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft");
        for (int t = PipeTier.ASTRAL; t < PipeTier.COUNT; t++) for (Block b : new Block[] { ModBlocks.itemPipe, ModBlocks.fluidPipe, ModBlocks.essentiaPipe, ModBlocks.conduit }) {
            if (b == ModBlocks.essentiaPipe && !tc) continue;
            int[] n = made(Item.getItemFromBlock(b), t);
            all++;
            if (n[0] < 1 || n[1] < 1 && b != ModBlocks.conduit) bad.add(name(b, t) + " " + n[0] + "/" + n[1]);
        }
        for (int t = 0; t < GridTier.COUNT; t++) for (Block b : new Block[] { ModBlocks.gridPlug, ModBlocks.gridPoint, ModBlocks.gridCell }) {
            int[] n = made(Item.getItemFromBlock(b), t);
            all++;
            if (n[0] < 1 || n[1] < 1) bad.add(name(b, t) + " " + n[0] + "/" + n[1]);
        }
        for (int t : BarrelTier.ALL) {
            if (t == 0) continue;
            int[] n = made(ModBlocks.barrelUpgrade, t);
            all++;
            if (n[0] < 1 || n[1] < 1) bad.add("upgrade " + BarrelTier.NAMES[t] + " " + n[0] + "/" + n[1]);
        }
        SelfTest.check(bad.isEmpty(), "every new pipe, conduit, plug, point, cell and barrel upgrade is made by hand and in the assembler, every "
            + "ingredient real (" + all + " looked at" + (bad.isEmpty() ? "" : "; missing: " + bad) + ")");
        List<String> unnamed = new ArrayList<>();
        for (Block b : new Block[] { ModBlocks.itemPipe, ModBlocks.fluidPipe, ModBlocks.essentiaPipe, ModBlocks.conduit, ModBlocks.gridPlug, ModBlocks.gridPoint,
            ModBlocks.gridCell, ModBlocks.barrel, ModBlocks.fluidBarrel, ModBlocks.essentiaBarrel }) {
            int count = b == ModBlocks.gridPlug || b == ModBlocks.gridPoint || b == ModBlocks.gridCell ? GridTier.COUNT : 15;
            for (int t = 0; t < count; t++) {
                if (t == BarrelTier.CREATIVE && (b == ModBlocks.fluidBarrel || b == ModBlocks.essentiaBarrel) || t == PipeTier.CREATIVE && b == ModBlocks.conduit) continue;
                String s = name(b, t);
                if (s.contains("tile.") || s.contains(".name")) unnamed.add(s);
            }
        }
        SelfTest.check(unnamed.isEmpty(), "and each has a name (" + name(ModBlocks.itemPipe, PipeTier.WIRELESS_ETERNAL) + ", " + name(ModBlocks.conduit, PipeTier.WIRELESS_ASTRAL)
            + ", " + name(ModBlocks.gridCell, 12) + ", " + name(ModBlocks.fluidBarrel, BarrelTier.UXV) + (unnamed.isEmpty() ? "" : "; without: " + unnamed) + ")");
    }

    private static String name(Block b, int t) {
        return new ItemStack(b, 1, t).getDisplayName();
    }

    // ---- an old config -------------------------------------------------------------------------------------------------

    void config() throws Exception {
        java.lang.reflect.Method m = TweaksConfig.class.getDeclaredMethod("pipeTiers", Property.class, int[].class, int.class);
        m.setAccessible(true);
        Configuration c = new Configuration();
        int[] old = { 8, 32, 64, 64, 160, 320, 4096 }, own = { 8, 32, 64, 500, 160, 320, 4096 };
        Property a = c.get("t", "old", old), b = c.get("t", "own", own);
        int[] x = (int[]) m.invoke(null, a, PipeTier.ITEMS, PipeTier.OLD_WIRELESS), z = (int[]) m.invoke(null, b, PipeTier.ITEMS, PipeTier.OLD_WIRELESS);
        int[] again = (int[]) m.invoke(null, a, PipeTier.ITEMS, PipeTier.OLD_WIRELESS);
        SelfTest.check(java.util.Arrays.equals(x, PipeTier.ITEMS) && java.util.Arrays.equals(again, PipeTier.ITEMS) && a.getIntList().length == PipeTier.COUNT,
            "an old config gains the new tiers and Wireless' new speed (" + x[3] + ")");
        SelfTest.check(z.length == PipeTier.COUNT && z[3] == 500 && z[14] == PipeTier.ITEMS[14], "a Wireless speed the owner set stays (" + z[3] + ")");
        int[] back = PipeTier.ITEMS.clone();
        back[3] = 64;
        Property d = c.get("t", "back", back);
        SelfTest.check(((int[]) m.invoke(null, d, PipeTier.ITEMS, PipeTier.OLD_WIRELESS))[3] == 64, "and 64 set again afterwards stays too");
    }

    // ---- barrels ------------------------------------------------------------------------------------------------------

    void upgrades() {
        for (Block b : new Block[] { ModBlocks.barrel, ModBlocks.fluidBarrel }) {
            world.setBlock(bx + 1, y, bz + 1, b, BarrelTier.LUV, 3);
            TileEntity te = world.getTileEntity(bx + 1, y, bz + 1);
            boolean fluid = te instanceof TileTankBarrel;
            if (fluid) {
                set(te, "owner", OWNER);
                ((IFluidHandler) te).fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 2_000_000_000), true);
            } else {
                set(te, "owner", OWNER);
                ((TileBarrel) te).store()
                    .insert(new ItemStack(Items.iron_ingot), 1_000_000_000L, false);
            }
            long had = fluid ? ((TileTankBarrel) te).amount() : ((TileBarrel) te).store()
                .count();
            List<String> wrong = new ArrayList<>();
            long cap = 0;
            for (int t = BarrelTier.ZPM; t <= BarrelTier.UXV; t++) {
                player.inventory.currentItem = 0;
                if (t < BarrelTier.UXV) { // the one after next does nothing
                    player.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.barrelUpgrade, 1, t + 1));
                    b.onBlockActivated(world, bx + 1, y, bz + 1, player, 1, 0.5F, 0.5F, 0.5F);
                    if (world.getBlockMetadata(bx + 1, y, bz + 1) == t + 1) wrong.add("skipped to " + BarrelTier.NAMES[t + 1]);
                }
                player.inventory.setInventorySlotContents(0, new ItemStack(ModBlocks.barrelUpgrade, 1, t));
                b.onBlockActivated(world, bx + 1, y, bz + 1, player, 1, 0.5F, 0.5F, 0.5F);
                te = world.getTileEntity(bx + 1, y, bz + 1);
                long now = fluid ? ((TileTankBarrel) te).amount() : ((TileBarrel) te).store()
                    .count();
                cap = fluid ? ((TileTankBarrel) te).capacity() : ((TileBarrel) te).store()
                    .capacity();
                if (world.getBlockMetadata(bx + 1, y, bz + 1) != t || now != had || cap != BarrelTier.stacks(t) * (fluid ? 1000L : 64L))
                    wrong.add(BarrelTier.NAMES[t] + ": meta " + world.getBlockMetadata(bx + 1, y, bz + 1) + ", holds " + now + " of " + cap);
            }
            net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
            te.writeToNBT(tag);
            TileEntity re = TileEntity.createAndLoadEntity(tag);
            long kept = fluid ? ((TileTankBarrel) re).amount() : ((TileBarrel) re).store()
                .count();
            SelfTest.check(wrong.isEmpty() && kept == had, (fluid ? "a fluid" : "an item") + " barrel goes from LuV up to UXV one upgrade at a time with its " + had
                + " kept, also saved and loaded; UXV holds " + String.format("%,d", cap) + (wrong.isEmpty() ? "" : " " + wrong));
            player.inventory.setInventorySlotContents(0, null);
            if (te instanceof TileBarrel || te instanceof TileTankBarrel) set(te, "pickedUp", true);
            world.setBlockToAir(bx + 1, y, bz + 1);
        }
    }

    /** A field of a barrel's that only its own package sees. */
    private static void set(TileEntity te, String field, Object value) {
        for (Class<?> c = te.getClass(); c != null; c = c.getSuperclass()) try {
            java.lang.reflect.Field f = c.getDeclaredField(field);
            f.setAccessible(true);
            f.set(te, value);
            return;
        } catch (NoSuchFieldException e) {
            // its parent's
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        throw new IllegalStateException("no " + field);
    }

    // ---- pipes and grid ------------------------------------------------------------------------------------------------

    void build() {
        int row = 0;
        int[] tiers = { PipeTier.ULTIMATE, PipeTier.WIRELESS, 7, 8, 9, 10, 11, 12, 13, 14 };
        for (int t : tiers) {
            rig(row, 0, false, false, t);
            rig(row, 10, true, false, t);
            rig(row, 20, (t & 1) == 0, true, t);
            row++;
        }
        for (int t = 0; t < GridTier.COUNT; t++) {
            Power p = new Power();
            p.tier = t;
            int z = bz + 26 + t * 2;
            p.plug = (TileGridPlug) grid(bx + 2, z, ModBlocks.gridPlug, t);
            p.point = (TileGridPoint) grid(bx + 6, z, ModBlocks.gridPoint, t);
            powers.add(p);
        }
    }

    TileGrid grid(int x, int z, BlockGrid b, int t) {
        world.setBlock(x, y, z, b, t, 3);
        TileGrid g = (TileGrid) world.getTileEntity(x, y, z);
        g.setOwner(OWNER);
        GridNets.link(g, SCOPE, "selftest-tier" + t);
        return g;
    }

    void rig(int row, int dx, boolean fluid, boolean conduit, int tier) {
        int x = bx + dx, z = bz + 4 + row * 2;
        boolean far = PipeTier.wireless(tier);
        int end = x + (far ? 6 : 3);
        Rig r = new Rig();
        r.fluid = fluid;
        r.tier = tier;
        r.name = name(conduit ? ModBlocks.conduit : fluid ? ModBlocks.fluidPipe : ModBlocks.itemPipe, tier);
        TileEntity from = barrel(x, z, fluid);
        r.to = barrel(end, z, fluid);
        if (fluid) for (int i = 0; i < 10; i++) ((IFluidHandler) from).fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 2_000_000_000), true);
        else((TileBarrel) from).store()
            .insert(new ItemStack(Blocks.cobblestone), 100_000_000L, false);
        TilePipe a = pipe(x + 1, z, conduit, fluid, tier), b = pipe(end - 1, z, conduit, fluid, tier);
        String tag = far ? "tier" + tier + (conduit ? "c" : "") : "";
        face(a, ForgeDirection.WEST, FaceMode.EXTRACT, tag);
        face(b, ForgeDirection.EAST, FaceMode.INSERT, tag);
        rigs.add(r);
    }

    private void face(TilePipe p, ForgeDirection d, FaceMode mode, String tag) {
        FaceConfig f = p.face(d.ordinal());
        if (f == null) throw new IllegalStateException("no face to the " + d + " at " + p.xCoord + " " + p.zCoord);
        f.mode = mode;
        f.tag = tag;
        p.faceChanged();
    }

    TileEntity barrel(int x, int z, boolean fluid) {
        world.setBlock(x, y, z, fluid ? ModBlocks.fluidBarrel : ModBlocks.barrel, BarrelTier.UXV, 3);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileBarrel) set(te, "owner", OWNER);
        if (te instanceof TileTankBarrel) set(te, "owner", OWNER);
        return te;
    }

    TilePipe pipe(int x, int z, boolean conduit, boolean fluid, int tier) {
        world.setBlock(x, y, z, conduit ? ModBlocks.conduit : fluid ? ModBlocks.fluidPipe : ModBlocks.itemPipe, tier, 3);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileConduit) {
            ((TileConduit) te).setOwner(OWNER, "TierTester");
            ((TileConduit) te).updateConnections();
            return ((TileConduit) te).lane(fluid ? PipeKind.FLUID : PipeKind.ITEM);
        }
        BlockPipe.setOwner((TilePipe) te, OWNER, "TierTester");
        ((TilePipe) te).updateConnections();
        return (TilePipe) te;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        ticks++;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 4);
        try {
            if (ticks == WARM) {
                for (Rig r : rigs) r.before = r.now();
                PipeNetworks.resetStats();
                for (Power p : powers) {
                    p.point.refreshNear();
                    p.point.near[5] = p.sink;
                    p.point.nearKind[5] = GridEnergy.kind(p.sink, ForgeDirection.EAST);
                    p.refused = p.plug.injectEnergyUnits(ForgeDirection.UP, GridTier.volts(p.tier) + 1, 1);
                }
            }
            if (ticks >= WARM && ticks < WARM + RUN) for (Power p : powers) p.gave += p.plug.injectEnergyUnits(ForgeDirection.UP, GridTier.volts(p.tier), 100_000);
            if (ticks < WARM + RUN) return;
            check();
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] tiers threw", e);
            SelfTest.check(false, "the tier checks ran without an exception (" + e + ")");
        }
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        clear();
        SelfTest.summary();
    }

    void check() {
        List<String> slow = new ArrayList<>();
        for (Rig r : rigs) {
            long moved = r.now() - r.before, want = (long) PipeTier.max(r.fluid ? PipeKind.FLUID : PipeKind.ITEM, r.tier) * RUN / PipeTier.interval(r.tier);
            SelfTest.log(String.format("tiers: %s moved %,d%s in %d ticks (%,d expected)", r.name, moved, r.fluid ? " mB" : "", RUN, want));
            if (moved < want * 0.94 || moved > want * 1.06) slow.add(r.name + (r.fluid ? " (fluid) " : " (items) ") + moved + " of " + want);
        }
        SelfTest.check(rigs.size() == 30 && slow.isEmpty(), "pipes, conduits and their wireless kinds move their tier's full speed, items and fluids, barrel to barrel ("
            + rigs.size() + " lines" + (slow.isEmpty() ? "" : "; not: " + slow) + ")");
        List<String> stats = PipeNetworks.stats();
        double ms = Double.parseDouble(stats.get(2)
            .replaceAll("[^0-9.]", ""));
        SelfTest.check(ms / RUN < 0.5, String.format("all of them together cost the server %.1f µs a tick, %.2f a line", ms * 1000 / RUN, ms * 1000 / RUN / rigs.size()));
        List<String> weak = new ArrayList<>();
        for (Power p : powers) {
            long v = GridTier.volts(p.tier), a = GridTier.amps(p.tier), want = v * a * RUN;
            SelfTest.log(String.format("tiers: Grid %s took %,d A in %d ticks and gave %,d EU at %,d V, up to %d A at once", GridTier.NAMES[p.tier], p.gave, RUN, p.sink.got, p.sink.volts,
                p.sink.amps));
            if (p.refused != 0 || p.gave < a * (RUN - 4) || p.sink.volts != v || p.sink.amps != a || p.sink.got < want * 0.94 || p.sink.got > want)
                weak.add(GridTier.NAMES[p.tier] + ": " + p.gave + " A in, " + p.sink.got + " of " + want + " EU, " + p.sink.amps + " A, refused " + p.refused);
        }
        SelfTest.check(weak.isEmpty(), "a plug and a point of every voltage carry it at 16 A (LV to EV), 64 A (IV to UV) and 256 A (UHV to UXV), and the plug refuses more volts"
            + (weak.isEmpty() ? "" : ": " + weak));
    }

    void clear() {
        for (int x = bx; x < bx + 32; x++) for (int z = bz; z < bz + 64; z++) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileBarrel || te instanceof TileTankBarrel) set(te, "pickedUp", true);
            if (te instanceof TileGrid) ((TileGrid) te).pickedUp = true;
            if (te != null) world.setBlockToAir(x, y, z);
        }
        for (GridNet n : GridNets.NETS.values()
            .toArray(new GridNet[0])) if (n.name.startsWith("selftest-tier")) GridNets.NETS.remove(GridNets.key(n.scope, n.name));
    }
}
