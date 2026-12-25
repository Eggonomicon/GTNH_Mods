package com.valier.tweaks.storage;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.TweaksConfig;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * 2.15.0, {@code valiertweaks selftest tankcontroller}: the Valier Fluid and Essentia Controllers.
 * <ul>
 * <li>Fluid: it reaches fluid barrels touching it and chained ones (not item barrels, not a barrel apart, not past its
 * limit); its tanks; filling spills from a full barrel into the next holding the same fluid; a new fluid only with "fill
 * empty barrels" on; draining spans barrels; a bucket and a GregTech large cell by hand; the menu; the network found
 * again only when a barrel comes or goes; an AE2 fluid storage bus seeing, filling and draining across two barrels; a
 * GregTech bronze pipe delivering into it.</li>
 * <li>Essentia (with Thaumcraft): its container calls across barrels, "fill empty barrels", an alembic beside it
 * drawn from, a labelled jar drawing out of it through a TC tube, Thaumic Energistics, and only controllers beside a TC
 * block draw each 5 ticks.</li>
 * </ul>
 * Builds, runs {@value #TICKS} ticks, checks, clears.
 */
public final class TankControllerSelfTest { // public: Forge calls its tick handler from another class loader

    static final UUID OWNER = TankBarrelSelfTest.OWNER;
    static final int TICKS = 240;
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 44) << 4, bz = (SelfTest.CZ + 40) << 4;
    int y, ticks, filledPipe = -1;
    final String[] said = new String[1];
    FakePlayer player;
    int[] gtCtrl, gtBarrel, gtPipe;
    Object tc;

    public void start() {
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 2; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 2;
        player = new FakePlayer(world, new GameProfile(OWNER, "TankTester")) {

            @Override
            public void addChatMessage(IChatComponent message) {
                said[0] = message.getUnformattedText();
            }
        };
        player.setPosition(bx + 8.5, y, bz + 8.5);
        clear();
        try {
            fluidNetwork();
            ae2();
            gtRig();
            if (Loader.isModLoaded("Thaumcraft") && ModBlocks.essentiaController != null) {
                Tc t = new Tc();
                tc = t;
                t.immediate();
                t.build();
            } else SelfTest.log("tankcontroller: Thaumcraft isn't loaded; no essentia checks");
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] tankcontroller threw", e);
            SelfTest.check(false, "tankcontroller's first checks ran without an exception (" + e + ")");
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        SelfTest.log("tankcontroller: rigs built; waiting " + TICKS + " ticks");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 2);
        if (++ticks == 10 && gtPipe != null) {
            TileEntity p = world.getTileEntity(gtPipe[0], gtPipe[1], gtPipe[2]);
            filledPipe = p instanceof IFluidHandler ? ((IFluidHandler) p).fill(ForgeDirection.UNKNOWN, water(1000), true) : 0;
        }
        if (ticks < TICKS) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            gtCheck();
            if (tc != null) ((Tc) tc).later();
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] tankcontroller threw", e);
            SelfTest.check(false, "tankcontroller's later checks ran without an exception (" + e + ")");
        } finally {
            clear();
            SelfTest.summary();
        }
    }

    // ---- fluid ----------------------------------------------------------------------------------------------------

    static FluidStack water(int n) {
        return new FluidStack(FluidRegistry.WATER, n);
    }

    static FluidStack lava(int n) {
        return new FluidStack(FluidRegistry.LAVA, n);
    }

    /** A fluid neither water nor lava: GregTech's oxygen when there is one. */
    static Fluid other() {
        Fluid f = FluidRegistry.getFluid("oxygen");
        if (f != null) return f;
        for (Fluid g : FluidRegistry.getRegisteredFluids()
            .values()) if (g != FluidRegistry.WATER && g != FluidRegistry.LAVA) return g;
        return null;
    }

    TileFluidBarrel fluidBarrel(int[] p, FluidStack f) {
        TileFluidBarrel b = (TileFluidBarrel) barrel(p, ModBlocks.fluidBarrel, 0);
        if (f != null) b.insert(f, f.amount, false);
        return b;
    }

    static long amountOf(FluidTankInfo[] info, Fluid f) {
        long n = 0;
        for (FluidTankInfo i : info) if (i.fluid != null && i.fluid.getFluid() == f) n += i.fluid.amount;
        return n;
    }

    static long capOf(FluidTankInfo[] info, Fluid f) {
        long n = 0;
        for (FluidTankInfo i : info) if (f == null ? i.fluid == null : i.fluid != null && i.fluid.getFluid() == f) n += i.capacity;
        return n;
    }

    long total(TileTankController c) {
        long n = 0;
        for (TileTankBarrel b : c.barrels) n += b.amount();
        return n;
    }

    void fluidNetwork() {
        TileFluidController c = (TileFluidController) controller(at(2, 2), ModBlocks.fluidController);
        TileFluidBarrel b1 = fluidBarrel(at(3, 2), water(60_000)); // touches it
        TileFluidBarrel b2 = fluidBarrel(at(4, 2), water(10_000)); // chained through b1
        TileFluidBarrel b4 = fluidBarrel(at(5, 2), null); // empty, chained
        TileFluidBarrel b3 = fluidBarrel(at(2, 3), lava(5000)); // touches it; locked: it keeps lava when the hand checks empty it
        b3.store().locked = true;
        put(at(1, 2), ModBlocks.barrel, 0); // an item barrel: not its kind
        fluidBarrel(at(2, 5), water(1000)); // apart: one block of air between
        FluidTankInfo[] info = c.getTankInfo(ForgeDirection.NORTH);
        SelfTest.check(c.barrels.size() == 4, "a fluid controller reaches the 4 fluid barrels touching it or chained to them, not an item "
            + "barrel or one apart (" + c.barrels.size() + ")");
        SelfTest.check(amountOf(info, FluidRegistry.WATER) == 70_000 && capOf(info, FluidRegistry.WATER) == 128_000
            && amountOf(info, FluidRegistry.LAVA) == 5000 && capOf(info, null) == 64_000,
            "its tanks: water 70,000 of 128,000 mB, lava 5,000, and an empty barrel's 64,000 mB of room (" + info.length + " tanks)");

        int in = c.fill(ForgeDirection.UP, water(10_000), true);
        SelfTest.check(in == 10_000 && b1.amount() == 64_000 && b2.amount() == 16_000,
            "10,000 mB of water fills the first water barrel and spills into the next (" + b1.amount() + ", " + b2.amount() + ")");
        Fluid o = other();
        if (o != null) {
            int no = c.fill(ForgeDirection.UP, new FluidStack(o, 2000), true);
            c.fillEmpty = true;
            int yes = c.fill(ForgeDirection.UP, new FluidStack(o, 2000), true);
            c.fillEmpty = false;
            int again = c.fill(ForgeDirection.UP, new FluidStack(o, 500), true);
            SelfTest.check(no == 0 && yes == 2000 && again == 500 && b4.fluid() != null && b4.fluid()
                .getFluid() == o && b4.amount() == 2500,
                "a fluid no barrel holds (" + o.getName() + ") goes in only with \"fill empty barrels\" on, into the empty barrel, which "
                    + "then keeps taking it (" + no + ", " + yes + ", " + again + ")");
        }
        FluidStack out = c.drain(ForgeDirection.DOWN, water(50_000), true);
        SelfTest.check(out != null && out.amount == 50_000 && b1.amount() + b2.amount() == 30_000, "draining 50,000 mB of water takes it from the water barrels ("
                + b1.amount() + ", " + b2.amount() + " left)");
        FluidStack more = c.drain(ForgeDirection.DOWN, water(25_000), true);
        SelfTest.check(more != null && more.amount == 25_000 && b1.amount() + b2.amount() == 5000 && (b1.amount() == 0 || b2.amount() == 0),
            "draining 25,000 more spans two barrels (" + b1.amount() + ", " + b2.amount() + " left)");
        FluidStack any = c.drain(ForgeDirection.DOWN, 100, false);
        SelfTest.check(any != null && any.amount == 100 && c.canDrain(ForgeDirection.DOWN, FluidRegistry.LAVA)
            && c.canFill(ForgeDirection.DOWN, FluidRegistry.WATER),
            "draining \"anything\" gives a fluid it holds; it says it can fill water and drain lava");
        int lavaNo = c.fill(ForgeDirection.UP, lava(100_000), false);
        SelfTest.check(lavaNo == 59_000, "it says how much lava fits: the lava barrel's room only (" + lavaNo + ")");

        // By hand
        long before = total(c);
        hold(new ItemStack(Items.water_bucket));
        click(at(2, 2));
        boolean emptied = player.getHeldItem() != null && player.getHeldItem()
            .getItem() == Items.bucket;
        SelfTest.check(emptied && total(c) == before + 1000, "right-click with a water bucket empties it into the barrels");
        click(at(2, 2));
        FluidStack inBucket = player.getHeldItem() == null ? null : FluidContainerRegistry.getFluidForFilledItem(player.getHeldItem());
        SelfTest.check(inBucket != null && total(c) == before, "and with the empty bucket fills it from them (" + (inBucket == null ? "nothing"
            : inBucket.getLocalizedName()) + ")");
        if (Loader.isModLoaded("gregtech")) {
            ItemStack cell = gregtech.api.enums.ItemList.Large_Fluid_Cell_Steel.get(1);
            if (cell != null && cell.getItem() instanceof IFluidContainerItem) {
                hold(cell);
                long had = total(c);
                click(at(2, 2));
                FluidStack f = ((IFluidContainerItem) player.getHeldItem()
                    .getItem()).getFluid(player.getHeldItem());
                int n = f == null ? 0 : f.amount;
                SelfTest.check(n > 0 && total(c) == had - n, "right-click with an empty GregTech large steel cell fills it (" + n + " mB)");
                click(at(2, 2));
                f = ((IFluidContainerItem) player.getHeldItem()
                    .getItem()).getFluid(player.getHeldItem());
                SelfTest.check((f == null || f.amount == 0) && total(c) == had, "and full, it empties back in");
            }
        }
        hold(null);

        // The menu
        NBTTagCompound st = new TankControllerMenu(c, world, c.xCoord, c.yCoord, c.zCoord).state();
        SelfTest.check(st.getInteger("Barrels") == 4 && st.getInteger("Kinds") == (o != null ? 3 : 2) && st.getTagList("Top", 10)
            .tagCount() == st.getInteger("Kinds") && st.getLong("Capacity") == 256_000 && st.getLong("Amount") == total(c),
            "its menu shows 4 barrels, what they hold and how full they are (" + st.getInteger("Kinds") + " kinds, " + st.getLong("Amount")
                + " of " + st.getLong("Capacity") + " mB)");
        TankControllerMenu m = new TankControllerMenu(c, world, c.xCoord, c.yCoord, c.zCoord);
        m.apply(player, BarrelControllerMenu.FILL, 0, 0, null, null);
        m.apply(player, BarrelControllerMenu.SKIN, 1, 0, null, null);
        SelfTest.check(c.fillEmpty && c.skin == BarrelSkin.step(0, 1), "its menu turns \"fill empty barrels\" on and gives it the next look");
        c.fillEmpty = false;

        // Cost: found once, again only when a barrel comes or goes
        int r0 = c.rebuilds;
        for (int i = 0; i < 200; i++) {
            c.getTankInfo(ForgeDirection.UP);
            c.fill(ForgeDirection.UP, water(1), false);
            c.drain(ForgeDirection.UP, water(1), false);
        }
        SelfTest.check(c.rebuilds == r0, "600 calls find the network no more times (" + (c.rebuilds - r0) + ")");
        b3.pickedUp = true;
        world.setBlockToAir(b3.xCoord, b3.yCoord, b3.zCoord);
        FluidTankInfo[] after = c.getTankInfo(ForgeDirection.UP);
        SelfTest.check(c.rebuilds == r0 + 1 && c.barrels.size() == 3 && amountOf(after, FluidRegistry.LAVA) == 0,
            "the lava barrel broken, it finds the network once more and the lava is gone (" + c.barrels.size() + " barrels)");
        fluidBarrel(at(2, 3), lava(700));
        SelfTest.check(c.holds(lava(1)) == 700 && c.barrels.size() == 4, "a new barrel placed against it joins at once");
        int max = TweaksConfig.barrelControllerMax;
        try {
            TweaksConfig.barrelControllerMax = 2;
            c.lookAgain();
            c.getTankInfo(ForgeDirection.UP);
            SelfTest.check(c.barrels.size() == 2 && c.capped, "at its limit (2 here) it reaches no more and says so");
        } finally {
            TweaksConfig.barrelControllerMax = max;
            c.lookAgain();
        }
    }

    void ae2() {
        if (!Loader.isModLoaded("appliedenergistics2")) return;
        TileFluidController c = (TileFluidController) controller(at(2, 8), ModBlocks.fluidController);
        TileFluidBarrel w1 = fluidBarrel(at(3, 8), water(3000)), w2 = fluidBarrel(at(4, 8), water(3000));
        String r = Ae.check(c);
        SelfTest.check(r == null && w1.amount() + w2.amount() == 2000 && (w1.amount() == 0 || w2.amount() == 0),
            "an AE2 fluid storage bus on it sees 6,000 mB of water in two barrels, puts 1,000 in and takes 5,000 out across both ("
                + (r != null ? r : w1.amount() + ", " + w2.amount() + " left") + ")");
    }

    /** AE2 (only touched with it loaded): what a fluid storage bus on the controller uses. */
    static final class Ae {

        static String check(TileFluidController c) {
            appeng.api.networking.security.BaseActionSource src = new appeng.api.networking.security.BaseActionSource();
            appeng.util.item.AEFluidStackType type = appeng.util.item.AEFluidStackType.FLUID_STACK_TYPE;
            if (!appeng.core.features.registries.entries.AEFluidTankHandler.INSTANCE.canHandle(c, ForgeDirection.UP, type, src))
                return "AE2 doesn't take it as a tank";
            appeng.me.storage.MEMonitorIFluidHandler m = new appeng.me.storage.MEMonitorIFluidHandler(c, ForgeDirection.UP);
            m.onTick();
            long seen = 0;
            for (appeng.api.storage.data.IAEFluidStack s : m.getStorageList()) seen += s.getStackSize();
            appeng.api.storage.data.IAEFluidStack left = m.injectItems(appeng.util.item.AEFluidStack.create(water(1000)),
                appeng.api.config.Actionable.MODULATE, src);
            appeng.api.storage.data.IAEFluidStack out = m.extractItems(appeng.util.item.AEFluidStack.create(water(5000)),
                appeng.api.config.Actionable.MODULATE, src);
            if (seen != 6000) return "it saw " + seen;
            if (left != null && left.getStackSize() > 0) return left.getStackSize() + " didn't go in";
            if (out == null || out.getStackSize() != 5000) return "took out " + (out == null ? 0 : out.getStackSize());
            return null;
        }
    }

    /** Bronze fluid pipe | controller | water barrel; 1,000 mB of water goes into the pipe at tick 10. */
    void gtRig() {
        if (!Loader.isModLoaded("gregtech")) return;
        gtCtrl = at(2, 12);
        controller(gtCtrl, ModBlocks.fluidController);
        gtBarrel = at(3, 12);
        fluidBarrel(gtBarrel, water(500));
        gtPipe = at(1, 12);
        world.setBlock(gtPipe[0], gtPipe[1] - 1, gtPipe[2], Blocks.stone);
        ItemStack s = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.pipeMedium,
            gregtech.api.enums.Materials.Bronze, 1);
        if (s != null) s.tryPlaceItemIntoWorld(player, world, gtPipe[0], gtPipe[1] - 1, gtPipe[2], 1, 0.5F, 1F, 0.5F);
        TileEntity te = world.getTileEntity(gtPipe[0], gtPipe[1], gtPipe[2]);
        if (te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity
            && ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te)
                .getMetaTileEntity() instanceof gregtech.api.metatileentity.MetaPipeEntity)
            ((gregtech.api.metatileentity.MetaPipeEntity) ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te).getMetaTileEntity())
                .connect(ForgeDirection.EAST);
        SelfTest.check(te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity, "a GregTech bronze fluid pipe was placed");
    }

    void gtCheck() {
        if (gtBarrel == null) return;
        TileEntity te = world.getTileEntity(gtBarrel[0], gtBarrel[1], gtBarrel[2]);
        long n = te instanceof TileFluidBarrel ? ((TileFluidBarrel) te).amount() - 500 : -1;
        TileEntity p = world.getTileEntity(gtPipe[0], gtPipe[1], gtPipe[2]);
        int inPipe = 0;
        if (p instanceof IFluidHandler) {
            FluidTankInfo[] info = ((IFluidHandler) p).getTankInfo(ForgeDirection.UNKNOWN);
            if (info != null) for (FluidTankInfo i : info) if (i != null && i.fluid != null) inPipe += i.fluid.amount;
        }
        SelfTest.check(filledPipe > 0 && n > 0 && n + inPipe == filledPipe, "a GregTech bronze fluid pipe delivers water through the "
            + "controller into its barrel (" + n + " of " + filledPipe + " mB, " + inPipe + " still in the pipe)");
    }

    // ---- essentia (only loaded with Thaumcraft) ---------------------------------------------------------------------

    final class Tc {

        final thaumcraft.api.aspects.Aspect IGNIS = thaumcraft.api.aspects.Aspect.FIRE, AQUA = thaumcraft.api.aspects.Aspect.WATER,
            PERDITIO = thaumcraft.api.aspects.Aspect.ENTROPY;
        int[] alBarrel, outJar, outBarrel;
        thaumcraft.common.tiles.TileAlembic alembic;
        int ctrlPullersBefore, pullersBefore;

        TileEssentiaBarrel ess(int[] p, thaumcraft.api.aspects.Aspect a, int n) {
            TileEssentiaBarrel b = (TileEssentiaBarrel) barrel(p, ModBlocks.essentiaBarrel, 0);
            if (a != null) b.insert(a, n, false);
            return b;
        }

        void immediate() {
            pullersBefore = BarrelSync.pullers();
            TileEssentiaController e = (TileEssentiaController) controller(at(10, 2), ModBlocks.essentiaController);
            TileEssentiaBarrel x1 = ess(at(11, 2), IGNIS, 100), x2 = ess(at(12, 2), IGNIS, 50);
            ess(at(10, 3), AQUA, 30);
            TileEssentiaBarrel x4 = ess(at(10, 1), null, 0);
            thaumcraft.api.aspects.AspectList all = e.getAspects();
            SelfTest.check(e.barrels.size() == 4 && all.getAmount(IGNIS) == 150 && all.getAmount(AQUA) == 30 && e.getEssentiaType(
                ForgeDirection.UP) == IGNIS && e.getSuctionAmount(ForgeDirection.UP) == 32,
                "an essentia controller reaches 4 barrels and holds their ignis (150) and aqua (30); it offers ignis, the most, and "
                    + "draws as a jar (32)");
            int left = e.addToContainer(IGNIS, 500);
            SelfTest.check(left == 0 && x1.amount() == 512 && x2.amount() == 138, "500 ignis fill the first ignis barrel and spill into the "
                + "next (" + x1.amount() + ", " + x2.amount() + ")");
            boolean took = e.takeFromContainer(IGNIS, 600), tooMuch = e.takeFromContainer(IGNIS, 10_000);
            SelfTest.check(took && !tooMuch && x1.amount() + x2.amount() == 50 && e.containerContains(IGNIS) == 50,
                "600 ignis come out across both barrels; 10,000 aren't there, so none (" + e.containerContains(IGNIS) + " left)");
            int no = e.addEssentia(PERDITIO, 10, ForgeDirection.UP);
            e.fillEmpty = true;
            int yes = e.addEssentia(PERDITIO, 10, ForgeDirection.UP);
            e.fillEmpty = false;
            SelfTest.check(no == 0 && yes == 10 && x4.aspect() == PERDITIO, "an aspect no barrel holds goes in only with \"fill empty "
                + "barrels\" on (" + no + ", " + yes + ")");
            if (Loader.isModLoaded("thaumicenergistics")) SelfTest.check(The.check(e, AQUA), "Thaumic Energistics puts 20 aqua in, takes 30 "
                + "out and sees 2,048 of room across the 4 barrels (" + e.containerContains(AQUA) + " aqua now)");
        }

        void build() {
            ctrlPullersBefore = BarrelSync.controllerPullers();
            // An alembic (facing north) with 10 ignis, a controller on its east side, its barrel beyond.
            int[] al = at(9, 6);
            put(al, thaumcraft.common.config.ConfigBlocks.blockMetalDevice, 1);
            TileEntity ate = world.getTileEntity(al[0], al[1], al[2]);
            if (ate instanceof thaumcraft.common.tiles.TileAlembic) {
                alembic = (thaumcraft.common.tiles.TileAlembic) ate;
                alembic.facing = 2;
                alembic.aspect = IGNIS;
                alembic.amount = 10;
            }
            controller(at(10, 6), ModBlocks.essentiaController);
            alBarrel = at(11, 6);
            ess(alBarrel, IGNIS, 5);
            // Out: an ignis-labelled jar under a TC tube; the controller beside the tube, its barrel of 40 ignis beyond.
            outJar = at(9, 10);
            put(outJar, thaumcraft.common.config.ConfigBlocks.blockJar, 0);
            TileEntity jt = world.getTileEntity(outJar[0], outJar[1], outJar[2]);
            if (jt instanceof thaumcraft.common.tiles.TileJarFillable) ((thaumcraft.common.tiles.TileJarFillable) jt).aspectFilter = IGNIS;
            put(TankBarrelSelfTest.up(outJar, 1), thaumcraft.common.config.ConfigBlocks.blockTube, 0);
            controller(TankBarrelSelfTest.up(at(10, 10), 1), ModBlocks.essentiaController);
            outBarrel = TankBarrelSelfTest.up(at(11, 10), 1);
            ess(outBarrel, IGNIS, 40);
        }

        void later() {
            int pc = BarrelSync.controllerPullers() - ctrlPullersBefore;
            SelfTest.check(pc == 2 && BarrelSync.pullers() == pullersBefore, "only the two controllers beside a TC block draw each 5 ticks; "
                + "barrels beside a controller don't (" + pc + " controllers, " + (BarrelSync.pullers() - pullersBefore) + " barrels)");
            long a = amount(alBarrel);
            SelfTest.check(alembic != null && a > 5 && a - 5 + alembic.amount == 10, "a controller beside an alembic draws its ignis into "
                + "its barrel (" + (a - 5) + " drawn, " + (alembic == null ? -1 : alembic.amount) + " left)");
            TileEntity jt = world.getTileEntity(outJar[0], outJar[1], outJar[2]);
            int k = jt instanceof thaumcraft.common.tiles.TileJarFillable ? ((thaumcraft.common.tiles.TileJarFillable) jt).amount : -1;
            long b = amount(outBarrel);
            SelfTest.check(k > 0 && b < 40, "a labelled jar draws ignis out of the barrels through a TC tube on the controller (" + k
                + " in the jar, " + b + " left)");
        }
    }

    /** Thaumic Energistics (only touched with it loaded): what its essentia storage bus does to the controller. */
    static final class The {

        static boolean check(TileEssentiaController e, thaumcraft.api.aspects.Aspect a) {
            thaumicenergistics.common.integration.tc.EssentiaTileContainerHelper h = thaumicenergistics.common.integration.tc.EssentiaTileContainerHelper.INSTANCE;
            int before = e.containerContains(a);
            boolean may = h.perms.canInjectToAspectContainerTile(e) && h.perms.canExtractFromAspectContainerTile(e);
            long in = h.injectEssentiaIntoContainer(e, 20, a, appeng.api.config.Actionable.MODULATE);
            long out = h.extractFromContainer(e, 30, a, appeng.api.config.Actionable.MODULATE);
            return may && in == 20 && out == 30 && h.getContainerCapacity(e) == 2048 && e.containerContains(a) == before - 10;
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    int[] at(int dx, int dz) {
        return new int[] { bx + dx, y, bz + dz };
    }

    void put(int[] p, Block b, int meta) {
        world.setBlock(p[0], p[1], p[2], b, meta, 3);
    }

    TileTankController controller(int[] p, Block b) {
        put(p, b, 0);
        return (TileTankController) world.getTileEntity(p[0], p[1], p[2]);
    }

    TileTankBarrel barrel(int[] p, Block b, int tier) {
        put(p, b, tier);
        TileTankBarrel t = (TileTankBarrel) world.getTileEntity(p[0], p[1], p[2]);
        t.owner = OWNER;
        return t;
    }

    long amount(int[] p) {
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        return te instanceof TileTankBarrel ? ((TileTankBarrel) te).amount() : -1;
    }

    void click(int[] p) {
        Block b = world.getBlock(p[0], p[1], p[2]);
        b.onBlockActivated(world, p[0], p[1], p[2], player, 1, 0.5F, 1F, 0.5F);
    }

    void hold(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
    }

    void clear() {
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) for (int yy = y - 1; yy < y + 3; yy++) {
            TileEntity te = world.getTileEntity(x, yy, z);
            if (te instanceof TileTankBarrel) ((TileTankBarrel) te).pickedUp = true; // no drops
            if (te instanceof TileBarrel) ((TileBarrel) te).pickedUp = true;
            if (!world.isAirBlock(x, yy, z)) world.setBlockToAir(x, yy, z);
        }
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 2, y - 3, bz - 2, bx + 18, y + 6, bz + 18)))
            ((net.minecraft.entity.Entity) o).setDead();
    }
}
