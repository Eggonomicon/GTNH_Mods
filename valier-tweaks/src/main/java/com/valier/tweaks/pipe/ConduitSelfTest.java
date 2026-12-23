package com.valier.tweaks.pipe;

import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.TileFluidBarrel;
import com.valier.tweaks.storage.TileTankBarrel;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest conduits} (2.16.0): Valier Conduits and the Universal Pipe.
 * <ul>
 * <li>At once: three lanes in one block; saving and loading; the wrench shuts a side for every lane; sneak-clicking
 * an arm sets every lane there; one tag per face; menu ids; WAILA; the configurator pastes onto the right lane.</li>
 * <li>Rig A, one line of conduits carrying items, water, a gas (GregTech's oxygen) and essentia at once.</li>
 * <li>Rig M, conduits joined to plain Valier item and fluid pipes (one network per kind).</li>
 * <li>Rig B, one conduit face on a GregTech small coal boiler: coal in (items), water in, steam (a gas) out.</li>
 * <li>Rig G, GregTech pipes: a tin item pipe delivering into a conduit; a conduit pushing oxygen through a steel fluid
 * pipe.</li>
 * <li>Rig U, two Universal Pipes with no pipe between them, linked by one tag: items, water, essentia; and a Universal
 * Pipe trading with a Wireless fluid pipe.</li>
 * <li>Thaumcraft: a labelled jar draws through a TC tube on a conduit; the infusion matrix's way of drawing essentia
 * ({@code EssentiaHandler.drainEssentia}) takes it from an alembic 15 blocks away through a line of conduits.</li>
 * </ul>
 */
public final class ConduitSelfTest { // public: Forge calls its tick handler from another class loader

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000c0d16");
    static final int TICKS = 240;
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 48) << 4, bz = (SelfTest.CZ + 44) << 4;
    int y, ticks;
    final String[] said = new String[1];
    FakePlayer player;
    final boolean gt = Loader.isModLoaded("gregtech"), tc = Loader.isModLoaded("Thaumcraft");
    Object tcRig;
    // rig A
    int[] aChestS, aChestD, aWaterS, aWaterD, aOxyS, aOxyD;
    // rig M
    int[] mChestD, mWaterD;
    TileConduit mConduit;
    TilePipe mPipe;
    // rig B
    int[] bBoiler, bCoal, bWater, bSteam;
    // rig G
    int[] gChest, gItemPipe, gOxyS, gFluidPipe, gOxyD;
    boolean gJoined;
    // rig U
    int[] uChestD, uWaterD, uLavaS, uLavaD;

    public void start() {
        for (int cx = -1; cx <= 3; cx++) for (int cz = -1; cz <= 2; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 2;
        player = new FakePlayer(world, new GameProfile(OWNER, "ConduitTester")) {

            @Override
            public void addChatMessage(IChatComponent message) {
                said[0] = message.getUnformattedText();
            }
        };
        player.setPosition(bx + 8.5, y, bz + 8.5);
        clear();
        try {
            immediate();
            rigA();
            rigM();
            if (gt) {
                rigB();
                rigG();
            } else SelfTest.log("conduits: GregTech isn't loaded; no boiler or GregTech pipe checks");
            rigU();
            if (tc) {
                Tc t = new Tc();
                tcRig = t;
                t.build();
            } else SelfTest.log("conduits: Thaumcraft isn't loaded; no essentia checks");
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] conduits threw", e);
            SelfTest.check(false, "the conduit rigs were built without an exception (" + e + ")");
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        SelfTest.log("conduits: rigs built; waiting " + TICKS + " ticks");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 3, (bz >> 4) + 2);
        if (++ticks < TICKS) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            checkA();
            checkM();
            if (gt) {
                checkB();
                checkG();
            }
            checkU();
            if (tcRig != null) ((Tc) tcRig).check();
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] conduits threw", e);
            SelfTest.check(false, "the conduit checks ran without an exception (" + e + ")");
        } finally {
            clear();
            SelfTest.summary();
        }
    }

    // ---- at once ----------------------------------------------------------------------------------------------------

    void immediate() {
        int[] c0 = at(20, 2);
        TileConduit c = conduit(c0, PipeTier.ELITE);
        IInventory chest = chest(at(19, 2)); // west: items
        fluidBarrel(at(21, 2), water(100)); // east: fluids
        c.updateConnections();
        TilePipe items = c.lane(PipeKind.ITEM), fluids = c.lane(PipeKind.FLUID), ess = c.lane(PipeKind.ESSENTIA);
        int w = ForgeDirection.WEST.ordinal(), e = ForgeDirection.EAST.ordinal();
        SelfTest.check(items.kind() == PipeKind.ITEM && fluids.kind() == PipeKind.FLUID && ess.kind() == PipeKind.ESSENTIA
            && items.tier() == PipeTier.ELITE && items.host() == c, "a conduit has three lanes (items, fluids, essentia) of its tier");
        SelfTest.check(items.blockOn(w) && !items.blockOn(e) && fluids.blockOn(e) && !fluids.blockOn(w) && !ess.blockOn(w) && !ess.blockOn(e),
            "each lane touches only its own kind of block: the items lane the chest, the fluids lane the barrel");
        SelfTest.check(chest != null && c.laneOn(w) == items && c.laneOn(e) == fluids, "a click on an arm means the lane touching a block there");

        // saving and loading
        items.face(w).mode = FaceMode.EXTRACT;
        items.face(w).tag = "Saved";
        fluids.face(e).mode = FaceMode.REQUEST;
        fluids.face(e).priority = 7;
        c.toggleSide(ForgeDirection.UP.ordinal());
        NBTTagCompound t = new NBTTagCompound();
        c.writeToNBT(t);
        TileConduit r = new TileConduit();
        r.readFromNBT(t);
        TilePipe ri = r.lane(PipeKind.ITEM), rf = r.lane(PipeKind.FLUID);
        SelfTest.check(ri.faces[w] != null && ri.faces[w].mode == FaceMode.EXTRACT && "Saved".equals(ri.faces[w].tag)
            && rf.faces[e] != null && rf.faces[e].mode == FaceMode.REQUEST && rf.faces[e].priority == 7 && r.shut(ForgeDirection.UP.ordinal())
            && OWNER.equals(r.owner()) && OWNER.equals(ri.owner()), "a conduit saves and loads each lane's faces, its shut sides and its owner");
        c.toggleSide(ForgeDirection.UP.ordinal());

        // the wrench shuts a side for every lane, and the pipe there follows
        TileConduit c2 = conduit(at(20, 3), PipeTier.BASIC); // south of c: joined on every lane
        c.updateConnections();
        int s = ForgeDirection.SOUTH.ordinal(), n = ForgeDirection.NORTH.ordinal();
        boolean joined = items.pipeOn(s) && fluids.pipeOn(s) && ess.pipeOn(s) && c2.lane(PipeKind.FLUID)
            .pipeOn(n);
        c.toggleSide(s);
        boolean shut = !items.pipeOn(s) && !fluids.pipeOn(s) && !ess.pipeOn(s) && !c2.lane(PipeKind.ITEM)
            .pipeOn(n);
        c.toggleSide(s);
        SelfTest.check(joined && shut && items.pipeOn(s) && fluids.pipeOn(s), "two conduits join on all three lanes; a wrench shuts "
            + "that side for every lane, and opens it again (joined " + joined + ", shut " + shut + ")");

        // sneak-click with an empty hand on an arm: the next mode (rig B checks two lanes on one face)
        TileTankBarrel north = fluidBarrel(at(20, 1), water(10));
        c.updateConnections();
        player.setSneaking(true);
        hold(null);
        FaceMode before = fluids.face(n) == null ? null : fluids.face(n).mode;
        boolean done = PipeClicks.activated(c.laneOn(n), n, player);
        player.setSneaking(false);
        SelfTest.check(north != null && done && before != null && fluids.face(n).mode == before.next(1) && said[0] != null
            && said[0].contains("fluids"), "sneak-clicking a conduit arm cycles that face's mode (" + said[0] + ")");

        // menu ids: each lane's face opens its own menu
        Object m = new PipeGui().getServerGuiElement(PipeGui.CONDUIT + 8 * PipeKind.FLUID.ordinal() + e, player, world, c.xCoord,
            c.yCoord, c.zCoord);
        Object none = new PipeGui().getServerGuiElement(PipeGui.CONDUIT + 8 * PipeKind.ESSENTIA.ordinal() + e, player, world, c.xCoord,
            c.yCoord, c.zCoord);
        SelfTest.check(m instanceof ContainerPipeFace && ((ContainerPipeFace) m).pipe == fluids && none == null
            && ((ContainerPipeFace) m).canInteractWith(player) == (player.getDistanceSq(c.xCoord, c.yCoord, c.zCoord) <= 64),
            "a conduit lane's face menu opens on its own lane (none for a lane touching nothing there)");

        // WAILA: one entry per lane with a face
        NBTTagCompound info = PipeInfo.snapshot(world, c.xCoord, c.yCoord, c.zCoord);
        SelfTest.check(info != null && info.getTagList("Lanes", 10)
            .tagCount() >= 2, "WAILA shows a conduit lane by lane (" + (info == null ? "none" : info.getTagList("Lanes", 10)
                .tagCount() + " lanes") + ")");

        // the configurator: item settings copied from a pipe paste onto the items lane, wherever the click lands
        ItemStack conf = new ItemStack(ModBlocks.pipeConfigurator);
        TilePipe lone = pipe(at(23, 5), ModBlocks.itemPipe, PipeTier.BASIC);
        chest(at(24, 5));
        lone.updateConnections();
        lone.face(e).mode = FaceMode.INSERT;
        lone.face(e).priority = 3;
        ItemPipeConfigurator.use(conf, player, lone, e, true);
        TilePipe target = ItemPipeConfigurator.conduitLane(c, e, conf, false); // the east arm is the fluids lane's
        if (target.face(w) != null) ItemPipeConfigurator.use(conf, player, target, w, false);
        SelfTest.check(target == items && items.face(w).mode == FaceMode.INSERT && items.face(w).priority == 3,
            "the configurator pastes item settings onto a conduit's items lane");
        clearAt(at(19, 2), at(20, 2), at(21, 2), at(20, 3), at(20, 1), at(23, 5), at(24, 5));
    }

    // ---- rig A: four kinds in one line ------------------------------------------------------------------------------

    void rigA() {
        aChestS = at(2, 2);
        aChestD = at(8, 2);
        aWaterS = at(3, 1);
        aOxyS = at(3, 3);
        aWaterD = at(7, 1);
        aOxyD = at(7, 3);
        TileConduit src = conduit(at(3, 2), PipeTier.ELITE);
        for (int x = 4; x <= 6; x++) conduit(at(x, 2), PipeTier.BASIC);
        TileConduit dst = conduit(at(7, 2), PipeTier.ELITE);
        chest(aChestS).setInventorySlotContents(0, new ItemStack(Items.iron_ingot, 32));
        chest(aChestD);
        fluidBarrel(aWaterS, water(8000));
        fluidBarrel(aOxyS, gas(4000));
        fluidBarrel(aWaterD, water(1)); // a barrel holding water takes only water
        fluidBarrel(aOxyD, gas(1));
        refresh(src, dst);
        mode(src, PipeKind.ITEM, ForgeDirection.WEST, FaceMode.EXTRACT);
        mode(src, PipeKind.FLUID, ForgeDirection.NORTH, FaceMode.EXTRACT);
        mode(src, PipeKind.FLUID, ForgeDirection.SOUTH, FaceMode.EXTRACT);
        mode(dst, PipeKind.ITEM, ForgeDirection.EAST, FaceMode.INSERT);
        mode(dst, PipeKind.FLUID, ForgeDirection.NORTH, FaceMode.INSERT);
        mode(dst, PipeKind.FLUID, ForgeDirection.SOUTH, FaceMode.INSERT);
    }

    void checkA() {
        int iron = count(inv(aChestD), Items.iron_ingot);
        long w = amount(aWaterD) - 1, o = amount(aOxyD) - 1;
        SelfTest.check(iron == 32 && count(inv(aChestS), Items.iron_ingot) == 0, "one line of conduits carries items (" + iron + " of 32 iron)");
        SelfTest.check(w == 8000 && amount(aWaterS) == 0, "the same conduits carry water at the same time (" + w + " of 8,000 mB)");
        SelfTest.check(o == 4000 && amount(aOxyS) == 0, "and a gas, " + gasName() + ", each fluid to the barrel holding it (" + o
            + " of 4,000 mB)");
        PipeNetwork in = PipeNetworks.networkAt(world, aChestS[0] + 1, y, aChestS[2], PipeKind.ITEM),
            fn = PipeNetworks.networkAt(world, aChestS[0] + 1, y, aChestS[2], PipeKind.FLUID);
        TileConduit mid = (TileConduit) world.getTileEntity(bx + 5, y, bz + 2);
        int want = 3 | (tc ? 4 : 0);
        SelfTest.check(mid != null && mid.used == want && mid.liquid == FluidRegistry.WATER.getID() && mid.gas == gasFluid().getID(),
            "the look: every conduit of the line shows the strands in use (" + (mid == null ? "none" : mid.used + " of " + want)
                + ") and the liquid and gas it carried (" + (mid == null ? "" : FluidLook.fluid(mid.liquid) + ", " + FluidLook.fluid(mid.gas))
                + ")");
        TileConduit lone = (TileConduit) world.getTileEntity(bx + 3, y, bz + 6);
        SelfTest.check(lone != null && lone.used == 3, "a conduit touching a chest and a barrel shows only the items and fluid strands ("
            + (lone == null ? "none" : lone.used) + ")");
        SelfTest.check(in != null && fn != null && in != fn && in.pipeCount() == 5 && fn.pipeCount() == 5,
            "five conduits make one network per kind (items " + (in == null ? 0 : in.pipeCount()) + ", fluids "
                + (fn == null ? 0 : fn.pipeCount()) + ")");
    }

    // ---- rig M: conduits joined to Valier pipes ---------------------------------------------------------------------

    void rigM() {
        int[] s = at(2, 6), w = at(3, 5);
        mChestD = at(5, 6);
        mWaterD = at(3, 8);
        mConduit = conduit(at(3, 6), PipeTier.ADVANCED);
        mPipe = pipe(at(4, 6), ModBlocks.itemPipe, PipeTier.BASIC);
        TilePipe fp = pipe(at(3, 7), ModBlocks.fluidPipe, PipeTier.BASIC);
        chest(s).setInventorySlotContents(0, new ItemStack(Blocks.cobblestone, 16));
        chest(mChestD);
        fluidBarrel(w, water(3000));
        fluidBarrel(mWaterD, water(1));
        refresh(mConduit);
        mPipe.updateConnections();
        fp.updateConnections();
        mode(mConduit, PipeKind.ITEM, ForgeDirection.WEST, FaceMode.EXTRACT);
        mode(mConduit, PipeKind.FLUID, ForgeDirection.NORTH, FaceMode.EXTRACT);
        set(mPipe, ForgeDirection.EAST, FaceMode.INSERT);
        set(fp, ForgeDirection.SOUTH, FaceMode.INSERT);
    }

    void checkM() {
        int cob = count(inv(mChestD), Item.getItemFromBlock(Blocks.cobblestone));
        PipeNetwork a = PipeNetworks.networkAt(world, mConduit.xCoord, y, mConduit.zCoord, PipeKind.ITEM),
            b = PipeNetworks.networkAt(world, mPipe.xCoord, y, mPipe.zCoord);
        SelfTest.check(cob == 16 && a != null && a == b, "a conduit's items lane joins a Valier item pipe: one network, the items "
            + "arrive (" + cob + " of 16)");
        long w = amount(mWaterD) - 1;
        SelfTest.check(w == 3000 && !mConduit.lane(PipeKind.FLUID)
            .pipeOn(ForgeDirection.EAST.ordinal()), "its fluids lane joins a Valier fluid pipe (and not the item pipe) (" + w + " of 3,000 mB)");
    }

    // ---- rig B: a GregTech boiler on one conduit face ---------------------------------------------------------------

    void rigB() {
        bBoiler = at(12, 12);
        world.setBlock(bBoiler[0], y - 1, bBoiler[2], Blocks.stone);
        ItemStack s = gregtech.api.enums.ItemList.Machine_Bronze_Boiler.get(1);
        boolean ok = s != null && ((net.minecraft.item.ItemBlock) s.getItem()).placeBlockAt(s, player, world, bBoiler[0], y, bBoiler[2], 1,
            0.5F, 1F, 0.5F, 0);
        TileEntity te = world.getTileEntity(bBoiler[0], y, bBoiler[2]);
        Gt.Boiler b = ok ? Gt.boiler(te) : null;
        SelfTest.check(b != null, "a GregTech small coal boiler was placed");
        if (b == null) return;
        ForgeDirection front = b.front();
        ForgeDirection at = ForgeDirection.WEST;
        for (ForgeDirection d : new ForgeDirection[] { ForgeDirection.WEST, ForgeDirection.EAST, ForgeDirection.NORTH, ForgeDirection.SOUTH })
            if (d != front) {
                at = d;
                break;
            }
        int[] cp = { bBoiler[0] + at.offsetX, y, bBoiler[2] + at.offsetZ };
        TileConduit c = conduit(cp, PipeTier.ELITE);
        bCoal = new int[] { cp[0] + at.offsetX, y, cp[2] + at.offsetZ }; // the side away from the boiler
        bWater = new int[] { cp[0], y - 1, cp[2] };
        bSteam = new int[] { cp[0], y + 1, cp[2] };
        chest(bCoal).setInventorySlotContents(0, new ItemStack(Items.coal, 16));
        fluidBarrel(bWater, water(8000));
        fluidBarrel(bSteam, new FluidStack(FluidRegistry.getFluid("steam"), 1));
        b.steam(4000);
        refresh(c);
        ForgeDirection toBoiler = at.getOpposite();
        int tb = toBoiler.ordinal();
        TilePipe li = c.lane(PipeKind.ITEM), lf = c.lane(PipeKind.FLUID);
        if (li.face(tb) != null && lf.face(tb) != null) {
            player.setSneaking(true);
            hold(null);
            PipeClicks.activated(c.laneOn(tb), tb, player);
            player.setSneaking(false);
            boolean same = li.face(tb).mode == FaceMode.PROVIDE.next(1) && lf.face(tb).mode == li.face(tb).mode;
            new ContainerPipeFace(player.inventory, li, tb, li.face(tb)).apply(player, PipeActionMessage.TAG, 0, 0, null, "Boil");
            boolean tagged = "Boil".equals(lf.face(tb).tag);
            new ContainerPipeFace(player.inventory, lf, tb, lf.face(tb)).apply(player, PipeActionMessage.TAG, 0, 0, null, "");
            SelfTest.check(same && tagged && li.face(tb).tag.isEmpty(), "on a face where two lanes touch the block (a boiler takes items "
                + "and fluids), sneak-clicking sets both lanes' mode, and a tag typed on one goes on both (" + said[0] + ")");
        } else SelfTest.check(false, "the conduit's items and fluids lanes both touch the boiler");
        mode(c, PipeKind.ITEM, at, FaceMode.EXTRACT); // the coal chest
        mode(c, PipeKind.FLUID, ForgeDirection.DOWN, FaceMode.EXTRACT); // the water barrel
        mode(c, PipeKind.FLUID, ForgeDirection.UP, FaceMode.INSERT); // the steam barrel
        mode(c, PipeKind.ITEM, toBoiler, FaceMode.INSERT); // the boiler: coal in...
        mode(c, PipeKind.FLUID, toBoiler, FaceMode.PUSH_PULL); // ...water in, steam out, on the same face
    }

    void checkB() {
        if (bCoal == null) return;
        Gt.Boiler b = Gt.boiler(world.getTileEntity(bBoiler[0], y, bBoiler[2]));
        int coalLeft = count(inv(bCoal), Items.coal);
        SelfTest.check(b != null && coalLeft < 16 && b.fuelled(), "one conduit face feeds a GregTech boiler coal (items lane) ("
            + (16 - coalLeft) + " coal moved)");
        long water = b == null ? 0 : b.water(), left = amount(bWater);
        SelfTest.check(water > 0 && left < 8000, "...and water (fluids lane) on the same face (" + water + " mB in the boiler, " + left
            + " left in the barrel)");
        long steam = amount(bSteam) - 1;
        SelfTest.check(steam > 0 && b != null && steam + b.steam() >= 4000 - 1, "...and takes its steam, a GregTech gas, out through "
            + "that face into a barrel (" + steam + " mB; " + (b == null ? -1 : b.steam()) + " left in the boiler; temperature "
            + (b == null ? -1 : b.temperature()) + ")");
    }

    // ---- rig G: GregTech pipes --------------------------------------------------------------------------------------

    void rigG() {
        gChest = at(1, 16);
        gItemPipe = at(3, 16);
        chest(gChest);
        TileEntity gp = Gt.pipe(this, gItemPipe, true);
        boolean looseBefore = gp != null && !GtPipes.connectedAt(gp, ForgeDirection.WEST);
        int[] cp = at(2, 16);
        world.setBlock(cp[0], y, cp[2], ModBlocks.conduit, PipeTier.BASIC, 3);
        ModBlocks.conduit.onBlockPlacedBy(world, cp[0], y, cp[2], player, new ItemStack(ModBlocks.conduit, 1, PipeTier.BASIC));
        TileConduit c = (TileConduit) world.getTileEntity(cp[0], y, cp[2]);
        gJoined = looseBefore && GtPipes.connectedAt(gp, ForgeDirection.WEST);
        mode(c, PipeKind.ITEM, ForgeDirection.WEST, FaceMode.INSERT); // its face on the GT pipe stays on Provide
        if (gp instanceof IInventory) ((IInventory) gp).setInventorySlotContents(0, new ItemStack(Items.gold_ingot, 8));

        gOxyS = at(1, 19);
        gFluidPipe = at(3, 19);
        gOxyD = at(4, 19);
        fluidBarrel(gOxyS, gas(2000));
        fluidBarrel(gOxyD, gas(1));
        TileEntity fp = Gt.pipe(this, gFluidPipe, false);
        Gt.connect(fp, ForgeDirection.EAST);
        TileConduit c2 = conduit(at(2, 19), PipeTier.ELITE);
        refresh(c2);
        mode(c2, PipeKind.FLUID, ForgeDirection.WEST, FaceMode.EXTRACT);
        mode(c2, PipeKind.FLUID, ForgeDirection.EAST, FaceMode.INSERT);
    }

    void checkG() {
        int gold = count(inv(gChest), Items.gold_ingot);
        SelfTest.check(gJoined && gold == 8, "placing a conduit connects the GregTech item pipe beside it, which delivers into the "
            + "conduit's items lane, on to its Push face (" + gold + " of 8 gold; joined " + gJoined + ")");
        long out = 2000 - amount(gOxyS), there = amount(gOxyD) - 1, inPipe = tankAmount(gFluidPipe);
        SelfTest.check(out > 0 && there > 0 && there + inPipe == out, "a conduit pushes " + gasName() + " (a gas) into a GregTech "
            + "steel fluid pipe, which carries it to the barrel beyond (" + there + " + " + inPipe + " in the pipe, of " + out + " mB)");
    }

    // ---- rig U: Universal Pipes -------------------------------------------------------------------------------------

    void rigU() {
        int[] a = at(3, 24), b = at(26, 30), wp = at(26, 26);
        TileConduit u1 = conduit(a, PipeTier.WIRELESS), u2 = conduit(b, PipeTier.WIRELESS);
        chest(at(2, 24)).setInventorySlotContents(0, new ItemStack(Items.iron_ingot, 16));
        uChestD = at(27, 30);
        chest(uChestD);
        fluidBarrel(at(3, 23), water(2000));
        uWaterD = at(26, 29);
        fluidBarrel(uWaterD, water(1));
        uLavaS = at(3, 25);
        fluidBarrel(uLavaS, new FluidStack(FluidRegistry.LAVA, 1000));
        uLavaD = at(27, 26);
        fluidBarrel(uLavaD, new FluidStack(FluidRegistry.LAVA, 1));
        TilePipe w = pipe(wp, ModBlocks.fluidPipe, PipeTier.WIRELESS);
        refresh(u1, u2);
        w.updateConnections();
        tagged(u1, PipeKind.ITEM, ForgeDirection.WEST, FaceMode.EXTRACT, "U1");
        tagged(u1, PipeKind.FLUID, ForgeDirection.NORTH, FaceMode.EXTRACT, "U1");
        tagged(u1, PipeKind.FLUID, ForgeDirection.SOUTH, FaceMode.EXTRACT, "U2");
        tagged(u2, PipeKind.ITEM, ForgeDirection.EAST, FaceMode.INSERT, "U1");
        tagged(u2, PipeKind.FLUID, ForgeDirection.NORTH, FaceMode.INSERT, "U1");
        FaceConfig f = w.face(ForgeDirection.EAST.ordinal());
        if (f != null) {
            f.mode = FaceMode.INSERT;
            f.tag = "U2";
            w.faceChanged();
        }
    }

    void checkU() {
        int iron = count(inv(uChestD), Items.iron_ingot);
        long water = amount(uWaterD) - 1, lava = amount(uLavaD) - 1;
        SelfTest.check(iron == 16, "two Universal Pipes 24 blocks apart, no pipe between, tag U1: items cross (" + iron + " of 16)");
        SelfTest.check(water == 2000, "...and water, on the same tag (" + water + " of 2,000 mB)");
        SelfTest.check(lava == 1000, "a Universal Pipe links with a Wireless fluid pipe of its tag (U2) (" + lava + " of 1,000 mB of lava)");
    }

    // ---- Thaumcraft (only loaded with it) ---------------------------------------------------------------------------

    final class Tc {

        final thaumcraft.api.aspects.Aspect IGNIS = thaumcraft.api.aspects.Aspect.FIRE, AQUA = thaumcraft.api.aspects.Aspect.WATER;
        int[] jarS, jarD, uJarS, uJarD, tubeJar, alembicAt, centre;
        thaumcraft.common.tiles.TileAlembic alembic;

        void build() {
            // rig A's essentia: jars on top of its two end conduits
            jarS = up(at(3, 2));
            jarD = up(at(7, 2));
            jar(jarS, IGNIS, 32, null);
            jar(jarD, null, 0, null);
            TileConduit src = (TileConduit) world.getTileEntity(bx + 3, y, bz + 2), dst = (TileConduit) world.getTileEntity(bx + 7, y, bz + 2);
            refresh(src, dst);
            mode(src, PipeKind.ESSENTIA, ForgeDirection.UP, FaceMode.EXTRACT);
            mode(dst, PipeKind.ESSENTIA, ForgeDirection.UP, FaceMode.INSERT);
            // rig U's essentia
            uJarS = up(at(3, 24));
            uJarD = up(at(26, 30));
            jar(uJarS, AQUA, 16, null);
            jar(uJarD, null, 0, null);
            TileConduit u1 = (TileConduit) world.getTileEntity(bx + 3, y, bz + 24), u2 = (TileConduit) world.getTileEntity(bx + 26, y, bz + 30);
            refresh(u1, u2);
            tagged(u1, PipeKind.ESSENTIA, ForgeDirection.UP, FaceMode.EXTRACT, "U1");
            tagged(u2, PipeKind.ESSENTIA, ForgeDirection.UP, FaceMode.INSERT, "U1");
            // a labelled jar under a TC tube; the tube beside a conduit, whose other side is a jar of 20 aqua (Provide)
            tubeJar = at(12, 2);
            jar(tubeJar, null, 0, AQUA);
            put(up(tubeJar), thaumcraft.common.config.ConfigBlocks.blockTube, 0);
            TileConduit tc = conduit(up(at(13, 2)), PipeTier.BASIC);
            jar(up(at(14, 2)), AQUA, 20, null);
            refresh(tc);
            // infusion: an alembic of 10 ignis, a line of 14 conduits, and 15 blocks away the place that draws
            alembicAt = at(17, 16);
            put(alembicAt, thaumcraft.common.config.ConfigBlocks.blockMetalDevice, 1);
            TileEntity ate = world.getTileEntity(alembicAt[0], y, alembicAt[2]);
            if (ate instanceof thaumcraft.common.tiles.TileAlembic) {
                alembic = (thaumcraft.common.tiles.TileAlembic) ate;
                alembic.facing = 2;
                alembic.aspect = IGNIS;
                alembic.amount = 10;
            }
            for (int x = 18; x <= 31; x++) conduit(at(x, 16), PipeTier.BASIC);
            refresh((TileConduit) world.getTileEntity(bx + 18, y, bz + 16));
            centre = at(32, 16);
            chest(centre);
        }

        void check() {
            int a = amountIn(jarD);
            SelfTest.check(a == 32 && amountIn(jarS) == 0, "the same line of conduits carries essentia jar to jar (" + a + " of 32 ignis)");
            int u = amountIn(uJarD);
            SelfTest.check(u == 16, "the Universal Pipes carry essentia on tag U1 too (" + u + " of 16 aqua)");
            int k = amountIn(tubeJar);
            SelfTest.check(k > 0, "a labelled jar draws aqua through a TC tube on a conduit (" + k + " in the jar)");
            TileEntity c = world.getTileEntity(centre[0], y, centre[2]);
            int before = alembic == null ? -1 : alembic.amount;
            boolean found = c != null && thaumcraft.common.lib.events.EssentiaHandler.findEssentia(c, IGNIS, ForgeDirection.UNKNOWN, 12);
            boolean drew = c != null && thaumcraft.common.lib.events.EssentiaHandler.drainEssentia(c, IGNIS, ForgeDirection.UNKNOWN, 12);
            int after = alembic == null ? -1 : alembic.amount;
            SelfTest.check(found && drew && after == before - 1, "the infusion matrix's draw (EssentiaHandler) finds ignis in a conduit "
                + "line and takes it from an alembic 15 blocks away (" + before + " -> " + after + ")");
        }

        void jar(int[] p, thaumcraft.api.aspects.Aspect a, int n, thaumcraft.api.aspects.Aspect label) {
            put(p, thaumcraft.common.config.ConfigBlocks.blockJar, 0);
            TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
            if (!(te instanceof thaumcraft.common.tiles.TileJarFillable)) return;
            thaumcraft.common.tiles.TileJarFillable j = (thaumcraft.common.tiles.TileJarFillable) te;
            j.aspect = a;
            j.amount = n;
            j.aspectFilter = label;
        }

        int amountIn(int[] p) {
            TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
            return te instanceof thaumcraft.common.tiles.TileJarFillable ? ((thaumcraft.common.tiles.TileJarFillable) te).amount : -1;
        }
    }

    /** GregTech (only touched with it loaded). */
    static final class Gt {

        static final class Boiler {

            final gregtech.api.interfaces.tileentity.IGregTechTileEntity te;
            final gregtech.common.tileentities.boilers.MTEBoiler b;

            Boiler(gregtech.api.interfaces.tileentity.IGregTechTileEntity te, gregtech.common.tileentities.boilers.MTEBoiler b) {
                this.te = te;
                this.b = b;
            }

            ForgeDirection front() {
                return te.getFrontFacing();
            }

            void steam(int mb) {
                b.mSteam = new FluidStack(FluidRegistry.getFluid("steam"), mb);
            }

            long steam() {
                return b.mSteam == null ? 0 : b.mSteam.amount;
            }

            long water() {
                return b.mFluid == null ? 0 : b.mFluid.amount;
            }

            int temperature() {
                return b.mTemperature;
            }

            /** Coal in its fuel slot, or burning. */
            boolean fuelled() {
                ItemStack s = te.getStackInSlot(2);
                return s != null && s.getItem() == Items.coal || b.mProcessingEnergy > 0;
            }
        }

        static Boiler boiler(TileEntity te) {
            if (!(te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity)) return null;
            gregtech.api.interfaces.tileentity.IGregTechTileEntity g = (gregtech.api.interfaces.tileentity.IGregTechTileEntity) te;
            return g.getMetaTileEntity() instanceof gregtech.common.tileentities.boilers.MTEBoiler
                ? new Boiler(g, (gregtech.common.tileentities.boilers.MTEBoiler) g.getMetaTileEntity())
                : null;
        }

        /** A GregTech tin item pipe or steel fluid pipe placed as a player places one, on stone. */
        static TileEntity pipe(ConduitSelfTest t, int[] p, boolean items) {
            t.world.setBlock(p[0], p[1] - 1, p[2], Blocks.stone);
            ItemStack s = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.pipeMedium,
                items ? gregtech.api.enums.Materials.Tin : gregtech.api.enums.Materials.Steel, 1);
            if (s != null) s.tryPlaceItemIntoWorld(t.player, t.world, p[0], p[1] - 1, p[2], 1, 0.5F, 1F, 0.5F);
            TileEntity te = t.world.getTileEntity(p[0], p[1], p[2]);
            SelfTest.check(te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity, "a GregTech " + (items ? "tin item" : "steel fluid")
                + " pipe was placed");
            return te;
        }

        static void connect(TileEntity te, ForgeDirection side) {
            if (te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity
                && ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te)
                    .getMetaTileEntity() instanceof gregtech.api.metatileentity.MetaPipeEntity)
                ((gregtech.api.metatileentity.MetaPipeEntity) ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te).getMetaTileEntity())
                    .connect(side);
        }
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    int[] at(int dx, int dz) {
        return new int[] { bx + dx, y, bz + dz };
    }

    static int[] up(int[] p) {
        return new int[] { p[0], p[1] + 1, p[2] };
    }

    void put(int[] p, Block b, int meta) {
        world.setBlock(p[0], p[1], p[2], b, meta, 3);
    }

    TileConduit conduit(int[] p, int tier) {
        put(p, ModBlocks.conduit, tier);
        TileConduit c = (TileConduit) world.getTileEntity(p[0], p[1], p[2]);
        c.setOwner(OWNER, "ConduitTester");
        return c;
    }

    TilePipe pipe(int[] p, Block b, int tier) {
        put(p, b, tier);
        TilePipe t = (TilePipe) world.getTileEntity(p[0], p[1], p[2]);
        BlockPipe.setOwner(t, OWNER, "ConduitTester");
        return t;
    }

    IInventory chest(int[] p) {
        put(p, Blocks.chest, 0);
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        return te instanceof IInventory ? (IInventory) te : null;
    }

    TileTankBarrel fluidBarrel(int[] p, FluidStack f) {
        put(p, ModBlocks.fluidBarrel, 0);
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        if (!(te instanceof TileFluidBarrel)) return null;
        TileFluidBarrel b = (TileFluidBarrel) te;
        if (f != null) b.fill(ForgeDirection.UNKNOWN, f, true);
        return b;
    }

    void refresh(TileConduit... cs) {
        for (TileConduit c : cs) {
            c.updateConnections();
            for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS)
                TilePipe.refresh(world.getTileEntity(c.xCoord + d.offsetX, c.yCoord + d.offsetY, c.zCoord + d.offsetZ));
        }
    }

    void mode(TileConduit c, PipeKind k, ForgeDirection side, FaceMode m) {
        tagged(c, k, side, m, null);
    }

    void tagged(TileConduit c, PipeKind k, ForgeDirection side, FaceMode m, String tag) {
        TilePipe l = c == null ? null : c.lane(k);
        FaceConfig f = l == null ? null : l.face(side.ordinal());
        if (f == null) {
            SelfTest.check(false, "the conduit at " + (c == null ? "?" : c.xCoord + " " + c.yCoord + " " + c.zCoord) + " has a " + k.word
                + " face on its " + side + " side");
            return;
        }
        f.mode = m;
        if (tag != null) f.tag = tag;
        l.faceChanged();
    }

    void set(TilePipe p, ForgeDirection side, FaceMode m) {
        FaceConfig f = p.face(side.ordinal());
        if (f == null) {
            SelfTest.check(false, "the pipe at " + p.xCoord + " " + p.zCoord + " touches a block on its " + side + " side");
            return;
        }
        f.mode = m;
        p.faceChanged();
    }

    void hold(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
    }

    static FluidStack water(int n) {
        return new FluidStack(FluidRegistry.WATER, n);
    }

    /** A gas: GregTech's oxygen (any gaseous fluid without it). */
    static Fluid gasFluid() {
        Fluid f = FluidRegistry.getFluid("oxygen");
        if (f != null) return f;
        for (Fluid g : FluidRegistry.getRegisteredFluids()
            .values()) if (g.isGaseous()) return g;
        return FluidRegistry.getFluid("steam") != null ? FluidRegistry.getFluid("steam") : FluidRegistry.LAVA;
    }

    static String gasName() {
        Fluid f = gasFluid();
        return f.getName() + (f.isGaseous() ? "" : " (no gas registered)");
    }

    static FluidStack gas(int n) {
        return new FluidStack(gasFluid(), n);
    }

    long amount(int[] p) {
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        return te instanceof TileTankBarrel ? ((TileTankBarrel) te).amount() : -1;
    }

    long tankAmount(int[] p) {
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        long n = 0;
        if (te instanceof IFluidHandler) {
            FluidTankInfo[] info = ((IFluidHandler) te).getTankInfo(ForgeDirection.UNKNOWN);
            if (info != null) for (FluidTankInfo i : info) if (i != null && i.fluid != null) n += i.fluid.amount;
        }
        return n;
    }

    IInventory inv(int[] p) {
        TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
        return te instanceof IInventory ? (IInventory) te : null;
    }

    static int count(IInventory inv, Item item) {
        int n = 0;
        if (inv == null) return 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    void clearAt(int[]... ps) {
        for (int[] p : ps) {
            emptyAt(p[0], p[1], p[2]);
            if (!world.isAirBlock(p[0], p[1], p[2])) world.setBlockToAir(p[0], p[1], p[2]);
        }
    }

    void emptyAt(int x, int yy, int z) {
        TileEntity te = world.getTileEntity(x, yy, z);
        if (te instanceof TileTankBarrel) ((TileTankBarrel) te).pickedUp = true; // no drops
        if (te instanceof IInventory) for (int s = 0; s < ((IInventory) te).getSizeInventory(); s++)
            ((IInventory) te).setInventorySlotContents(s, null);
    }

    void clear() {
        for (int x = bx - 1; x < bx + 34; x++) for (int z = bz - 1; z < bz + 33; z++) for (int yy = y - 1; yy < y + 3; yy++) {
            emptyAt(x, yy, z);
            if (!world.isAirBlock(x, yy, z)) world.setBlock(x, yy, z, Blocks.air, 0, 2);
        }
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 3, y - 3, bz - 3, bx + 36, y + 6, bz + 36)))
            ((net.minecraft.entity.Entity) o).setDead();
    }
}
