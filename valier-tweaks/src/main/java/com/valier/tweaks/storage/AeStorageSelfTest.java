package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.PipeKind;
import com.valier.tweaks.pipe.TileConduit;
import com.valier.tweaks.pipe.TilePipe;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.BaseActionSource;
import appeng.api.networking.storage.IStorageGrid;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.storage.IMEMonitor;
import appeng.api.storage.StorageName;
import appeng.api.storage.data.IAEStack;
import appeng.api.storage.data.IAEStackType;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.covers.CoverRegistry;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.common.covers.CoverFluidRegulator;
import gregtech.common.covers.modes.TransferMode;

/**
 * {@code valiertweaks selftest aestorage} (2.18.0): every barrel and controller as external storage of real ME networks,
 * and fluid pipes with blocks that move fluid themselves.
 * <ul>
 * <li>Item, fluid and essentia (Thaumic Energistics), each on a barrel and on a controller: a storage bus shows the
 * network the exact amount, takes in and gives out, notices what changes by hand; then an import bus empties the other
 * kind of block into it, or an export bus fills one from it. Nothing is lost or made.</li>
 * <li>A second network's storage bus on an ME Interface (items) and an ME Dual Interface (fluid) of a network whose
 * storage is a controller; an interface kept stocked from one.</li>
 * <li>An ME Fluid Export Bus into a Valier fluid pipe.</li>
 * <li>More than 2,147,483,647 mB in a barrel and behind a controller; a Satchel and a Flask in docks; an Ember Well and an
 * Arcane Boiler.</li>
 * <li>GregTech on a Super Tank: a fluid regulator and a pump pushing into a pipe and a conduit, a regulator pulling out
 * of a pipe, and a connected GregTech pipe delivering into one.</li>
 * </ul>
 */
public final class AeStorageSelfTest { // public: Forge calls its tick handler from another class loader

    static final UUID OWNER = TankBarrelSelfTest.OWNER;
    static final int ITEM = 0, FLUID = 1, ESSENTIA = 2;
    static final String[] KIND = { "item", "fluid", "essentia" };
    static final int LOOK = 80, AGAIN = 140, END = 440;

    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 56) << 4, bz = (SelfTest.CZ + 52) << 4;
    int y, ticks;
    FakePlayer player;
    final List<int[]> placed = new ArrayList<>();
    final List<Rig> rigs = new ArrayList<>();

    /** One network: a storage bus on t; later an import or export bus between it and u. */
    final class Rig {

        int kind, x, z;
        boolean ctrl, export;
        TileEntity t, u; // the barrels that hold the contents
        long total;

        String name() {
            return KIND[kind] + (ctrl ? " controller" : " barrel");
        }
    }

    int[] passItem, passFluid, stock, fluidPipe;
    TileEntity passItemStore, passFluidStore, stockStore, pipeFrom, pipeTo;
    IGregTechTileEntity regOut, regIn, pump, gtPipe;
    TileEntity regOutTo, regInFrom, pumpTo, gtPipeTo;
    int regOutHad, pumpHad, gtPipeHad;

    public void start() {
        for (int cx = -1; cx <= 3; cx++) for (int cz = -1; cz <= 4; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 4;
        player = new FakePlayer(world, new GameProfile(OWNER, "TankTester"));
        player.setPosition(bx + 8.5, y, bz + 8.5);
        clear();
        try {
            boolean the = Loader.isModLoaded("thaumicenergistics");
            int row = 0;
            for (int kind = 0; kind < 3; kind++) for (int ctrl = 0; ctrl < 2; ctrl++, row++) for (int ex = 0; ex < 2; ex++) {
                if (kind == ESSENTIA && !the) continue;
                Rig r = new Rig();
                r.kind = kind;
                r.ctrl = ctrl == 1;
                r.export = ex == 1;
                r.x = bx + 2 + 10 * ex;
                r.z = bz + 1 + 4 * row;
                r.t = store(kind, r.ctrl, r.x, r.z, amount(kind));
                cable(r.x + 1, r.z, ForgeDirection.WEST, bus(kind, 0));
                cable(r.x + 2, r.z, null, null);
                power(r.x + 1, r.z);
                r.u = store(kind, !r.ctrl, r.x + 3, r.z, r.export ? 0 : amount(kind));
                rigs.add(r);
            }
            // Two networks: the second's storage bus on the first's interface
            Block face = appeng.api.AEApi.instance()
                .definitions()
                .blocks()
                .iface()
                .maybeBlock()
                .get();
            passItem = new int[] { bx + 22, bz + 1 };
            passItemStore = pass(ITEM, passItem, face);
            passFluid = new int[] { bx + 22, bz + 5 };
            passFluidStore = pass(FLUID, passFluid, GameRegistry.findBlock("ae2fc", "fluid_interface"));
            stock = new int[] { bx + 22, bz + 9 };
            stockStore = store(ITEM, true, stock[0], stock[1], amount(ITEM));
            cable(stock[0] + 1, stock[1], ForgeDirection.WEST, bus(ITEM, 0));
            power(stock[0] + 1, stock[1]);
            put(stock[0] + 2, y, stock[1], face, 0);
            ((net.minecraft.inventory.IInventory) ((appeng.helpers.IInterfaceHost) world.getTileEntity(stock[0] + 2, y, stock[1])).getInterfaceDuality()
                .getConfig()).setInventorySlotContents(0, new ItemStack(Items.iron_ingot, 32));
            // An export bus into a Valier fluid pipe
            fluidPipe = new int[] { bx + 22, bz + 13 };
            pipeFrom = store(FLUID, true, fluidPipe[0], fluidPipe[1], amount(FLUID));
            cable(fluidPipe[0] + 1, fluidPipe[1], ForgeDirection.WEST, bus(FLUID, 0));
            power(fluidPipe[0] + 1, fluidPipe[1]);
            cable(fluidPipe[0] + 2, fluidPipe[1], ForgeDirection.EAST, bus(FLUID, 2));
            config(fluidPipe[0] + 2, fluidPipe[1], ForgeDirection.EAST, FLUID);
            pipeTo = store(FLUID, false, fluidPipe[0] + 4, fluidPipe[1], 0);
            face(pipe(fluidPipe[0] + 3, fluidPipe[1], false), ForgeDirection.EAST, FaceMode.INSERT);
            gregtech();
            more();
            boiler();
            steamMachine();
            pipedMachine();
            soloMachines();
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] aestorage threw", e);
            SelfTest.check(false, "the ME networks were built without an exception (" + e + ")");
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        SelfTest.log("aestorage: " + rigs.size() + " ME networks and the GregTech rigs built; waiting " + END + " ticks");
    }

    TileEntity pass(int kind, int[] p, Block face) {
        TileEntity s = store(kind, true, p[0], p[1], amount(kind));
        cable(p[0] + 1, p[1], ForgeDirection.WEST, bus(kind, 0));
        power(p[0] + 1, p[1]);
        put(p[0] + 2, y, p[1], face, 0);
        cable(p[0] + 3, p[1], ForgeDirection.WEST, bus(kind, 0));
        power(p[0] + 3, p[1]);
        return s;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 3, (bz >> 4) + 4);
        ticks++;
        try {
            if (washWater != null && ticks < END) ((IFluidHandler) washWater).fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 1000), true);
            if (ticks == 20 && washOre != null) {
                face(washOre, ForgeDirection.WEST, FaceMode.INSERT);
                face(washOre, ForgeDirection.EAST, FaceMode.EXTRACT);
                face(washVent, ForgeDirection.EAST, FaceMode.INSERT);
                face(washVent, ForgeDirection.WEST, FaceMode.EXTRACT);
                face(washGoods, ForgeDirection.WEST, FaceMode.EXTRACT);
                gregtech.api.metatileentity.MetaPipeEntity gp = (gregtech.api.metatileentity.MetaPipeEntity) washWater.getMetaTileEntity();
                gp.connect(ForgeDirection.EAST);
                SelfTest.check(gp.isConnectedAtSide(ForgeDirection.EAST), "a GregTech fluid pipe connects to a finished steam machine");
            }
            if (saw != null && ticks < END) soloFeed();
            if (ticks == 10) fillGregtech();
            else if (ticks == LOOK) for (Rig r : rigs) look(r);
            else if (ticks == AGAIN) {
                for (Rig r : rigs) again(r);
                passes();
                bigger();
                boilerSteam();
            } else if (ticks == END) {
                for (Rig r : rigs) moved(r);
                last();
                machines();
            }
        } catch (Throwable e) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] aestorage threw", e);
            SelfTest.check(false, "aestorage's checks at tick " + ticks + " ran without an exception (" + e + ")");
        }
        if (ticks < END) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        clear();
        SelfTest.summary();
    }

    // ---- ME networks --------------------------------------------------------------------------------------------------

    @SuppressWarnings({ "unchecked", "rawtypes" })
    void look(Rig r) {
        IMEMonitor m = monitor(r.kind, r.x + 1, r.z);
        if (m == null) {
            SelfTest.check(false, r.name() + ": its ME network is up");
            return;
        }
        long have = count(r.kind, r.t), seen = seen(m, r.kind);
        int in = r.kind == ESSENTIA ? 20 : 500, out = r.kind == ESSENTIA ? 30 : 700;
        IAEStack left = m.injectItems(stack(r.kind, in), Actionable.MODULATE, new BaseActionSource());
        IAEStack got = m.extractItems(stack(r.kind, out), Actionable.MODULATE, new BaseActionSource());
        long now = count(r.kind, r.t);
        SelfTest.check(have == amount(r.kind) && seen == have, "a storage bus on the " + r.name() + " shows its ME network all " + have + " (" + seen + ")");
        SelfTest.check(left == null && got != null && got.getStackSize() == out && now == have + in - out, "the ME network puts " + in + " into the "
            + r.name() + " and takes " + out + " out (" + have + " to " + now + ", left over " + (left == null ? 0 : left.getStackSize()) + ", got "
            + (got == null ? 0 : got.getStackSize()) + ")");
        add(r.kind, r.t, r.kind == ESSENTIA ? 10 : 100); // by hand: the network has to notice
    }

    void again(Rig r) {
        IMEMonitor<?> m = monitor(r.kind, r.x + 1, r.z);
        long have = count(r.kind, r.t), seen = m == null ? -1 : seen(m, r.kind);
        SelfTest.check(seen == have, "what goes into the " + r.name() + " by hand shows in the ME network (" + seen + " of " + have + ")");
        r.total = have + count(r.kind, r.u);
        part(r.x + 2, r.z, ForgeDirection.EAST, bus(r.kind, r.export ? 2 : 1));
        if (r.export) config(r.x + 2, r.z, ForgeDirection.EAST, r.kind);
    }

    void moved(Rig r) {
        long t = count(r.kind, r.t), u = count(r.kind, r.u), was = r.export ? 0 : amount(r.kind);
        String other = KIND[r.kind] + (r.ctrl ? " barrel" : " controller");
        SelfTest.check((r.export ? u > 0 : u < was) && t + u == r.total, (r.export ? "an export bus fills a " + other + " from the " : "an import bus empties a "
            + other + " into the ") + r.name() + ", none lost (" + was + " to " + u + "; " + (t + u) + " of " + r.total + " in all)");
    }

    void passes() {
        for (int i = 0; i < 2; i++) {
            int kind = i == 0 ? ITEM : FLUID;
            int[] p = i == 0 ? passItem : passFluid;
            TileEntity store = i == 0 ? passItemStore : passFluidStore;
            IMEMonitor<?> m = monitor(kind, p[0] + 3, p[1]);
            long have = count(kind, store), seen = m == null ? -1 : seen(m, kind);
            IAEStack<?> got = m == null ? null : take(m, kind, 700);
            long now = count(kind, store);
            SelfTest.check(have > 0 && seen == have && got != null && got.getStackSize() == 700 && now == have - 700,
                "another ME network's storage bus on an ME " + (i == 0 ? "" : "Dual ") + "Interface sees and takes from the " + KIND[kind] + " controller behind it (" + seen
                    + " of " + have + "; took " + (got == null ? 0 : got.getStackSize()) + ", " + now + " left)");
        }
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    IAEStack<?> take(IMEMonitor m, int kind, long n) {
        return m.extractItems(stack(kind, n), Actionable.MODULATE, new BaseActionSource());
    }

    void last() {
        TileEntity te = world.getTileEntity(stock[0] + 2, y, stock[1]);
        ItemStack s = ((net.minecraft.inventory.IInventory) ((appeng.helpers.IInterfaceHost) te).getInterfaceDuality()
            .getStorage()).getStackInSlot(0);
        long left = count(ITEM, stockStore);
        SelfTest.check(s != null && s.getItem() == Items.iron_ingot && s.stackSize == 32 && left == amount(ITEM) - 32,
            "an ME Interface keeps itself stocked from an item controller (" + (s == null ? 0 : s.stackSize) + " of 32, " + left + " left in the barrel)");
        long a = count(FLUID, pipeFrom), b = count(FLUID, pipeTo);
        SelfTest.check(b > 0 && a + b == amount(FLUID), "an ME Fluid Export Bus feeds a Valier fluid pipe, on to the barrel on its Push face (" + a + " + " + b + " mB)");

        long tank = mb(regOut), to = count(FLUID, regOutTo);
        SelfTest.check(regOutHad > 0 && to > 0 && tank + to == regOutHad, "a GregTech fluid regulator pushes from a Super Tank into a Valier fluid pipe (" + regOutHad + " mB: "
            + tank + " left, " + to + " in the barrel beyond)");
        tank = mb(regIn);
        to = count(FLUID, regInFrom);
        SelfTest.check(tank > 0 && tank + to == amount(FLUID), "a GregTech fluid regulator set to import pulls out of a Valier fluid pipe, from the barrel on its Provide face ("
            + tank + " mB in the tank, " + to + " left)");
        tank = mb(pump);
        to = count(FLUID, pumpTo);
        SelfTest.check(pumpHad > 0 && to > 0 && tank + to == pumpHad, "a GregTech pump pushes into a Valier Conduit (" + pumpHad + " mB: " + tank + " left, " + to + " in the barrel beyond)");
        tank = mb(gtPipe);
        to = count(FLUID, gtPipeTo);
        SelfTest.check(gtPipeHad > 0 && to > 0 && tank + to == gtPipeHad, "a GregTech fluid pipe connected to a Valier fluid pipe delivers into it by itself (" + gtPipeHad + " mB: "
            + tank + " left, " + to + " in the barrel beyond)");
    }

    // ---- more than an int, the Satchel Dock, the machines ---------------------------------------------------------------

    static final long HUGE = 6_000_000_000L;
    TileFluidBarrel huge, hugeA, hugeB;
    TileSatchelDock dock, flask;
    TileArcaneChest chest; // 2.28.0
    com.valier.tweaks.machine.TileMagicSource well;
    int hx;

    void more() {
        hx = bx + 44;
        huge = big(hx, y, bz + 1);
        hugeA = big(hx, y - 1, bz + 5);
        hugeB = big(hx, y - 2, bz + 5);
        put(hx, y, bz + 5, ModBlocks.fluidController, 0);
        for (int i = 0; i < 2; i++) {
            cable(hx + 1, bz + 1 + 4 * i, ForgeDirection.WEST, bus(FLUID, 0));
            power(hx + 1, bz + 1 + 4 * i);
            put(hx, y, bz + 9 + 4 * i, ModBlocks.satchelDock, 0);
            TileSatchelDock d = (TileSatchelDock) world.getTileEntity(hx, y, bz + 9 + 4 * i);
            ItemStack s = new ItemStack(i == 0 ? ModBlocks.satchel : ModBlocks.flask, 1, SatchelTier.LV);
            if (i == 0) SatchelInventory.of(s)
                .insert(new ItemStack(Items.iron_ingot), 500, false, false);
            else SatchelInventory.of(s)
                .fill(new FluidStack(FluidRegistry.WATER, 5000), true);
            d.dock(s);
            if (i == 0) dock = d;
            else flask = d;
            cable(hx + 1, bz + 9 + 4 * i, ForgeDirection.WEST, bus(i == 0 ? ITEM : FLUID, 0));
            power(hx + 1, bz + 9 + 4 * i);
        }
        put(hx, y, bz + 21, ModBlocks.arcaneChest, 0);
        chest = (TileArcaneChest) world.getTileEntity(hx, y, bz + 21);
        chest.put(new ItemStack(Items.iron_ingot), 9000, false);
        chest.put(new ItemStack(Items.apple), 70, false);
        cable(hx + 1, bz + 21, ForgeDirection.WEST, bus(ITEM, 0));
        power(hx + 1, bz + 21);
        // An import bus takes what an Ember Well has made into the network's barrel
        put(hx, y, bz + 17, ModBlocks.magicSource, 0);
        well = (com.valier.tweaks.machine.TileMagicSource) world.getTileEntity(hx, y, bz + 17);
        cable(hx + 1, bz + 17, ForgeDirection.WEST, bus(ITEM, 1));
        power(hx + 1, bz + 17);
        cable(hx + 2, bz + 17, ForgeDirection.EAST, bus(ITEM, 0));
        put(hx + 3, y, bz + 17, ModBlocks.barrel, 0);
        TileBarrel b = (TileBarrel) world.getTileEntity(hx + 3, y, bz + 17);
        b.owner = OWNER;
        wellTo = b;
        for (int slot : well.getAccessibleSlotsFromSide(0)) if (well.canExtractItem(slot, new ItemStack(Items.blaze_powder), 0)) {
            well.setInventorySlotContents(slot, new ItemStack(Items.blaze_powder, 8));
            break;
        }
    }

    TileBarrel wellTo, coal;
    int[] steam;

    /** A formed Arcane Boiler with charcoal and steam: a fluid storage bus on it, and an export bus bringing charcoal. */
    void boiler() {
        int x = bx + 6, z = bz + 34;
        com.valier.tweaks.machine.MachineShots.boiler(world, x, y - 2, z, 2, 5, true, 0, 0);
        int[][] at = new int[2][];
        for (int zz = z - 8; zz <= z + 8 && at[1] == null; zz++) for (int xx = x + 8; xx >= x - 8; xx--) if (world.getBlock(xx, y, zz) == ModBlocks.machinePart) {
            if (at[0] != null && at[0][0] == xx + 1 && at[0][1] == zz - 1) at[1] = new int[] { xx + 1, zz };
            else at[0] = new int[] { xx + 1, zz };
            break;
        }
        for (int xx = x - 8; xx <= x + 8; xx++) for (int yy = y - 3; yy <= y + 4; yy++) for (int zz = z - 8; zz <= z + 8; zz++) {
            Block b = world.getBlock(xx, yy, zz);
            if (b == ModBlocks.machinePart || b == ModBlocks.arcaneBoiler) placed.add(new int[] { xx, yy, zz });
        }
        SelfTest.check(at[1] != null, "an Arcane Boiler stands beside an ME network");
        if (at[1] == null) return;
        steam = at[0];
        cable(steam[0], steam[1], ForgeDirection.WEST, bus(FLUID, 0));
        power(steam[0], steam[1]);
        cable(at[1][0], at[1][1], ForgeDirection.WEST, bus(ITEM, 2));
        Object p = ((IPartHost) world.getTileEntity(at[1][0], y, at[1][1])).getPart(ForgeDirection.WEST);
        ((appeng.tile.inventory.IIAEStackInventory) p).getAEInventoryByName(StorageName.CONFIG)
            .putAEStackInSlot(0, appeng.util.item.AEItemStack.create(new ItemStack(Items.coal, 1, 1)));
        cable(at[1][0] + 1, at[1][1], ForgeDirection.EAST, bus(ITEM, 0));
        put(at[1][0] + 2, y, at[1][1], ModBlocks.barrel, 0);
        coal = (TileBarrel) world.getTileEntity(at[1][0] + 2, y, at[1][1]);
        coal.owner = OWNER;
        coal.store()
            .insert(new ItemStack(Items.coal, 1, 1), 500, false);
    }

    TileBarrel macOre, macOut;
    TileFluidBarrel macSteam;
    com.valier.tweaks.machine.TileSteamMachine mac;

    /** An Arcane Macerator (2.19.0) that only ME buses serve: ore and steam brought by export buses, what it makes taken by an import bus. */
    void steamMachine() {
        int x = bx + 24, z = bz + 34;
        com.valier.tweaks.machine.MachineShots.steam(world, x, y - 1, z, com.valier.tweaks.machine.SteamKind.of(1), 5, true, 0);
        for (int xx = x - 1; xx <= x + 1; xx++) for (int yy = y - 1; yy <= y + 3; yy++) for (int zz = z; zz <= z + 4; zz++) placed.add(new int[] { xx, yy, zz });
        mac = (com.valier.tweaks.machine.TileSteamMachine) world.getTileEntity(x, y, z);
        int ex = x + 2;
        for (int i = 0; i < 3; i++) {
            int kind = i == 1 ? FLUID : ITEM, zz = z + 2 * i;
            cable(ex, zz, ForgeDirection.WEST, bus(kind, i == 2 ? 1 : 2));
            power(ex, zz);
            if (i < 2) {
                Object p = ((IPartHost) world.getTileEntity(ex, y, zz)).getPart(ForgeDirection.WEST);
                IAEStack<?> want = i == 0 ? appeng.util.item.AEItemStack.create(new ItemStack(Blocks.iron_ore))
                    : appeng.util.item.AEFluidStack.create(new FluidStack(FluidRegistry.getFluid("steam"), 1));
                ((appeng.tile.inventory.IIAEStackInventory) p).getAEInventoryByName(StorageName.CONFIG)
                    .putAEStackInSlot(0, want);
            }
            cable(ex + 1, zz, ForgeDirection.EAST, bus(kind, 0));
            put(ex + 2, y, zz, i == 1 ? ModBlocks.fluidBarrel : ModBlocks.barrel, i == 1 ? 3 : 0);
        }
        macOre = (TileBarrel) world.getTileEntity(ex + 2, y, z);
        macSteam = (TileFluidBarrel) world.getTileEntity(ex + 2, y, z + 2);
        macOut = (TileBarrel) world.getTileEntity(ex + 2, y, z + 4);
        macOre.owner = macSteam.owner = macOut.owner = OWNER;
        macOre.store()
            .insert(new ItemStack(Blocks.iron_ore), 400, false);
        macSteam.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.getFluid("steam"), 200_000), true);
    }

    com.valier.tweaks.machine.TileSteamMachine wash;
    IGregTechTileEntity washWater;
    TilePipe washOre, washVent, washGoods;
    TileBarrel washFrom, washTo;
    TileFluidBarrel washSteam;
    net.minecraft.inventory.IInventory washIn, washOut;

    /**
     * An Alchemical Washer served by everything else at once: a hopper on top and a Valier item pipe bring crushed ore, a
     * GregTech fluid pipe its water, a Valier Conduit its steam; an item pipe and a hopper below take what it makes.
     */
    void pipedMachine() {
        int x = bx + 24, z = bz + 46;
        com.valier.tweaks.machine.MachineShots.steam(world, x, y - 1, z, com.valier.tweaks.machine.SteamKind.of(2), 5, true, 0);
        for (int xx = x - 1; xx <= x + 1; xx++) for (int yy = y - 1; yy <= y + 3; yy++) for (int zz = z; zz <= z + 4; zz++) placed.add(new int[] { xx, yy, zz });
        wash = (com.valier.tweaks.machine.TileSteamMachine) world.getTileEntity(x, y, z);
        wash.setMode(1);
        ItemStack ore = gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.crushed, gregtech.api.enums.Materials.Iron, 1);
        put(x + 1, y + 2, z + 2, Blocks.hopper, 0);
        washIn = (net.minecraft.inventory.IInventory) world.getTileEntity(x + 1, y + 2, z + 2);
        ItemStack five = ore.copy();
        five.stackSize = 5;
        washIn.setInventorySlotContents(0, five);
        put(x, y - 2, z + 2, Blocks.hopper, 0);
        washOut = (net.minecraft.inventory.IInventory) world.getTileEntity(x, y - 2, z + 2);
        washFrom = barrel(x + 3, z + 3);
        washFrom.store()
            .insert(ore, 1000, false);
        washOre = itemPipe(x + 2, z + 3); // laid before the machine is finished: they must join it by themselves
        washTo = barrel(x + 3, z + 1);
        washGoods = itemPipe(x + 2, z + 1);
        face(washGoods, ForgeDirection.EAST, FaceMode.INSERT);
        put(x - 3, y, z + 4, ModBlocks.fluidBarrel, 3);
        washSteam = (TileFluidBarrel) world.getTileEntity(x - 3, y, z + 4);
        washSteam.owner = OWNER;
        washSteam.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.getFluid("steam"), 200_000), true);
        washVent = pipe(x - 2, z + 4, true);
        washWater = machine(x - 2, z + 1, gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.pipeMedium, gregtech.api.enums.Materials.Bronze, 1));
    }

    private TileBarrel barrel(int x, int z) {
        put(x, y, z, ModBlocks.barrel, 0);
        TileBarrel b = (TileBarrel) world.getTileEntity(x, y, z);
        b.owner = OWNER;
        return b;
    }

    private TilePipe itemPipe(int x, int z) {
        put(x, y, z, ModBlocks.itemPipe, 1);
        TilePipe p = (TilePipe) world.getTileEntity(x, y, z);
        BlockPipe.setOwner(p, OWNER, "TankTester");
        p.updateConnections();
        return p;
    }

    /** Two Arcane Cutting Machines (2.20.0, one block): one on ME buses alone, one on hoppers, pipes and a GregTech cable. */
    com.valier.tweaks.machine.TileSoloMachine sawAe, saw;
    TileBarrel sawLogs, sawPlanks, logs, planks;
    TileFluidBarrel sawWater;
    TilePipe logPipe, plankPipe;
    IGregTechTileEntity sawPipe, sawCable;
    net.minecraft.inventory.IInventory sawIn, sawOut;

    private com.valier.tweaks.machine.TileSoloMachine cutter(int x, int z) {
        com.valier.tweaks.machine.MachineShots.solo(world, x, y, z, com.valier.tweaks.machine.SoloKind.CUTTER, 2);
        placed.add(new int[] { x, y, z });
        com.valier.tweaks.machine.TileSoloMachine m = (com.valier.tweaks.machine.TileSoloMachine) world.getTileEntity(x, y, z);
        return m;
    }

    void soloMachines() {
        int x = bx + 40, z = bz + 38;
        sawAe = cutter(x, z);
        cable(x + 1, z, ForgeDirection.WEST, bus(ITEM, 2));
        cable(x + 2, z, ForgeDirection.EAST, bus(ITEM, 0));
        power(x + 1, z);
        want(x + 1, z, ForgeDirection.WEST, appeng.util.item.AEItemStack.create(new ItemStack(Blocks.log)));
        sawLogs = barrel(x + 3, z);
        sawLogs.store()
            .insert(new ItemStack(Blocks.log), 400, false);
        cable(x - 1, z, ForgeDirection.EAST, bus(ITEM, 1));
        cable(x - 2, z, ForgeDirection.WEST, bus(ITEM, 0));
        power(x - 1, z);
        sawPlanks = barrel(x - 3, z);
        cable(x, z + 1, ForgeDirection.NORTH, bus(FLUID, 2));
        cable(x, z + 2, ForgeDirection.SOUTH, bus(FLUID, 0));
        power(x, z + 1);
        want(x, z + 1, ForgeDirection.NORTH, appeng.util.item.AEFluidStack.create(new FluidStack(FluidRegistry.WATER, 1)));
        put(x, y, z + 3, ModBlocks.fluidBarrel, 3);
        sawWater = (TileFluidBarrel) world.getTileEntity(x, y, z + 3);
        sawWater.owner = OWNER;
        sawWater.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 100_000), true);

        z = bz + 48;
        logs = barrel(x + 2, z);
        logs.store()
            .insert(new ItemStack(Blocks.log), 400, false);
        planks = barrel(x, z + 2);
        saw = cutter(x, z);
        put(x, y + 1, z, Blocks.hopper, 0);
        put(x, y - 1, z, Blocks.hopper, 0);
        sawIn = (net.minecraft.inventory.IInventory) world.getTileEntity(x, y + 1, z);
        sawOut = (net.minecraft.inventory.IInventory) world.getTileEntity(x, y - 1, z);
        sawIn.setInventorySlotContents(0, new ItemStack(Blocks.log, 5));
        logPipe = itemPipe(x + 1, z);
        plankPipe = itemPipe(x, z + 1);
        sawPipe = machine(x - 1, z, gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.pipeMedium, gregtech.api.enums.Materials.Bronze, 1));
        sawCable = machine(x, z - 1, gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.cableGt01, gregtech.api.enums.Materials.Tin, 1));
    }

    private void want(int x, int z, ForgeDirection side, IAEStack<?> s) {
        Object p = ((IPartHost) world.getTileEntity(x, y, z)).getPart(side);
        ((appeng.tile.inventory.IIAEStackInventory) p).getAEInventoryByName(StorageName.CONFIG)
            .putAEStackInSlot(0, s);
    }

    private void soloFeed() {
        sawAe.injectEnergyUnits(ForgeDirection.UP, 32, 4);
        if (ticks == 20) {
            face(logPipe, ForgeDirection.WEST, FaceMode.INSERT);
            face(logPipe, ForgeDirection.EAST, FaceMode.EXTRACT);
            face(plankPipe, ForgeDirection.NORTH, FaceMode.EXTRACT);
            face(plankPipe, ForgeDirection.SOUTH, FaceMode.INSERT);
            gregtech.api.metatileentity.MetaPipeEntity w = (gregtech.api.metatileentity.MetaPipeEntity) sawPipe.getMetaTileEntity(),
                c = (gregtech.api.metatileentity.MetaPipeEntity) sawCable.getMetaTileEntity();
            w.connect(ForgeDirection.EAST);
            c.connect(ForgeDirection.SOUTH);
            c.mConnections |= ForgeDirection.NORTH.flag; // where a generator would be
            SelfTest.check(w.isConnectedAtSide(ForgeDirection.EAST) && c.isConnectedAtSide(ForgeDirection.SOUTH), "a GregTech fluid pipe and a GregTech cable connect to a single block machine");
        }
        if (ticks <= 20) return;
        ((IFluidHandler) sawPipe).fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 200), true);
        sawCable.injectEnergyUnits(ForgeDirection.NORTH, 32, 1);
    }

    private static long count(TileBarrel b) {
        return b.store()
            .count();
    }

    private void solos() {
        SelfTest.check(count(sawLogs) < 400 && sawWater.amount() < 100_000 && sawAe.finished > 0 && count(sawPlanks) > 0, "export buses feed an Arcane Cutting Machine logs and water, and an import bus takes its planks ("
            + count(sawLogs) + " of 400 logs and " + sawWater.amount() + " mB left, " + sawAe.finished + " recipes, " + count(sawPlanks) + " taken)");
        int in = 0, out = 0;
        for (int i = 0; i < 5; i++) {
            if (sawIn.getStackInSlot(i) != null) in += sawIn.getStackInSlot(i).stackSize;
            if (sawOut.getStackInSlot(i) != null) out += sawOut.getStackInSlot(i).stackSize;
        }
        SelfTest.check(in == 0 && count(logs) < 400 && saw.finished > 0, "one runs on a hopper and a Valier item pipe (logs), a GregTech pipe (water) and a GregTech tin cable (EU): " + saw.finished + " recipes, " + in
            + " of 5 left in the hopper, " + count(logs) + " of 400 in the barrel");
        SelfTest.check(count(planks) + out > 0 && out > 0, "an item pipe and a hopper below it take its planks (" + count(planks) + " in the barrel, " + out + " in the hopper)");
    }

    private void piped() {
        int in = 0, out = 0;
        for (int i = 0; i < 5; i++) {
            if (washIn.getStackInSlot(i) != null) in += washIn.getStackInSlot(i).stackSize;
            if (washOut.getStackInSlot(i) != null) out += washOut.getStackInSlot(i).stackSize;
        }
        long from = washFrom.store()
            .count(), to = washTo.store()
                .count();
        SelfTest.check(in == 0 && from < 1000 && washSteam.amount() < 200_000 && wash.finished > 0, "an Alchemical Washer runs on a hopper and a Valier item pipe (ore), a GregTech pipe (water) and a Conduit (steam): "
            + wash.finished + " recipes, " + in + " of 5 left in the hopper, " + from + " of 1000 in the barrel, " + washSteam.amount() + " mB of steam, " + (wash.fluidIn[0] == null ? 0 : wash.fluidIn[0].amount) + " mB of water in it");
        SelfTest.check(to > 0 && out > 0, "an item pipe and a hopper below it take what it makes (" + to + " in the barrel, " + out + " in the hopper)");
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    void boilerSteam() {
        if (steam == null) return;
        net.minecraftforge.fluids.Fluid f = FluidRegistry.getFluid("steam");
        IMEMonitor m = monitor(FLUID, steam[0], steam[1]);
        IAEStack want = appeng.util.item.AEFluidStack.create(new FluidStack(f, 1)), has = m == null ? null : (IAEStack) m.getStorageList()
            .findPrecise(want);
        want.setStackSize(1_000_000);
        IAEStack got = m == null ? null : m.extractItems(want, Actionable.MODULATE, new BaseActionSource());
        SelfTest.check(has != null && has.getStackSize() > 1_000_000 && got != null && got.getStackSize() == 1_000_000,
            "a fluid storage bus on an Arcane Boiler shows its steam and takes 1,000,000 mB (" + (has == null ? 0 : has.getStackSize()) + " mB seen)");
    }

    TileFluidBarrel big(int x, int yy, int z) {
        put(x, yy, z, ModBlocks.fluidBarrel, BarrelTier.LUV);
        TileFluidBarrel b = (TileFluidBarrel) world.getTileEntity(x, yy, z);
        b.owner = OWNER;
        b.insert(new FluidStack(FluidRegistry.WATER, 1), HUGE, false);
        return b;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    void bigger() {
        for (int i = 0; i < 2; i++) {
            IMEMonitor m = monitor(FLUID, hx + 1, bz + 1 + 4 * i);
            long all = i == 0 ? huge.amount() : hugeA.amount() + hugeB.amount(), want = i == 0 ? HUGE : 2 * HUGE, seen = m == null ? -1 : seen(m, FLUID), ask = all - 1_000_000_000L;
            IAEStack<?> got = m == null ? null : take(m, FLUID, ask);
            long left = i == 0 ? huge.amount() : hugeA.amount() + hugeB.amount();
            SelfTest.check(all == want && seen == want && got != null && got.getStackSize() == ask && left == 1_000_000_000L, "more than 2,147,483,647 mB: a storage bus on "
                + (i == 0 ? "an LuV fluid barrel" : "a fluid controller over two LuV barrels") + " shows all " + all + " mB (" + seen + ") and gives out " + ask + " at once, none lost ("
                + (got == null ? 0 : got.getStackSize()) + " out, " + left + " left)");
        }
        IMEMonitor m = monitor(ITEM, hx + 1, bz + 9);
        long seen = m == null ? -1 : seen(m, ITEM);
        IAEStack left = m == null ? null : m.injectItems(stack(ITEM, 200), Actionable.MODULATE, new BaseActionSource());
        IAEStack<?> got = m == null ? null : take(m, ITEM, 300);
        SelfTest.check(seen == 500 && left == null && got != null && got.getStackSize() == 300 && dock.inv().counts[0] == 400,
            "a storage bus on a Satchel Dock shows all 500 iron ingots (" + seen + "), puts 200 in and takes 300 out (" + dock.inv().counts[0] + " left)");
        m = monitor(ITEM, hx + 1, bz + 21);
        seen = m == null ? -1 : seen(m, ITEM);
        left = m == null ? null : m.injectItems(stack(ITEM, 8000), Actionable.MODULATE, new BaseActionSource());
        got = m == null ? null : take(m, ITEM, 5000);
        SelfTest.check(seen == 9000 && left != null && left.getStackSize() == 616 && got != null && got.getStackSize() == 5000 && chest.items() == 16_384 - 5000 + 70,
            "a storage bus on an Arcane Compressed Chest shows all 9,000 iron ingots (" + seen + "), fills it up to 16,384 and takes 5,000 out at once (" + chest.items() + " items left)");
        m = monitor(FLUID, hx + 1, bz + 13);
        seen = m == null ? -1 : seen(m, FLUID);
        left = m == null ? null : m.injectItems(stack(FLUID, 1000), Actionable.MODULATE, new BaseActionSource());
        got = m == null ? null : take(m, FLUID, 3000);
        int now = flask.inv().fluids[0] == null ? 0 : flask.inv().fluids[0].amount;
        SelfTest.check(seen == 5000 && left == null && got != null && got.getStackSize() == 3000 && now == 3000,
            "a fluid storage bus on a docked Flask shows its 5,000 mB (" + seen + "), puts 1,000 in and takes 3,000 out (" + now + " left)");
    }

    void machines() {
        piped();
        solos();
        SelfTest.check(wellTo.store()
            .count() == 8, "an import bus takes what an Ember Well made (" + wellTo.store()
                .count() + " of 8)");
        if (coal != null) SelfTest.check(coal.store()
            .count() < 500, "an export bus feeds an Arcane Boiler charcoal (" + coal.store()
                .count() + " of 500 left in the barrel)");
        SelfTest.check(macOre.store()
            .count() < 400 && macSteam.amount() < 200_000 && mac.finished > 0 && macOut.store()
                .count() > 0,
            "export buses feed an Arcane Macerator ore and steam, and an import bus takes what it makes (" + macOre.store()
                .count() + " of 400 ore and " + macSteam.amount() + " mB left, " + mac.finished + " recipes, " + macOut.store()
                    .count() + " taken)");
    }

    // ---- GregTech -----------------------------------------------------------------------------------------------------

    void gregtech() {
        int x = bx + 32;
        regOut = machine(x, bz + 1, ItemList.Super_Tank_LV.get(1));
        regulator(regOut, TransferMode.EXPORT);
        regOutTo = store(FLUID, false, x + 2, bz + 1, 0);
        face(pipe(x + 1, bz + 1, false), ForgeDirection.EAST, FaceMode.INSERT); // toward the regulator: Provide, the default

        regIn = machine(x, bz + 5, ItemList.Super_Tank_LV.get(1));
        regulator(regIn, TransferMode.IMPORT);
        regInFrom = store(FLUID, false, x + 2, bz + 5, amount(FLUID));
        pipe(x + 1, bz + 5, false); // both faces on Provide

        pump = machine(x, bz + 9, ItemList.Super_Tank_LV.get(1));
        cover(pump, ItemList.Electric_Pump_LV.get(1));
        pumpTo = store(FLUID, false, x + 2, bz + 9, 0);
        face(pipe(x + 1, bz + 9, true), ForgeDirection.EAST, FaceMode.INSERT);

        gtPipeTo = store(FLUID, false, x + 2, bz + 13, 0);
        face(pipe(x + 1, bz + 13, false), ForgeDirection.EAST, FaceMode.INSERT);
        gtPipe = machine(x, bz + 13, gregtech.api.util.GTOreDictUnificator.get(gregtech.api.enums.OrePrefixes.pipeMedium, gregtech.api.enums.Materials.Bronze, 1));
        gregtech.api.metatileentity.MetaPipeEntity m = (gregtech.api.metatileentity.MetaPipeEntity) gtPipe.getMetaTileEntity();
        m.connect(ForgeDirection.EAST);
        SelfTest.check(m.isConnectedAtSide(ForgeDirection.EAST), "a GregTech fluid pipe connects to a Valier fluid pipe");
    }

    void fillGregtech() {
        regOutHad = ((IFluidHandler) regOut).fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 64_000), true);
        pumpHad = ((IFluidHandler) pump).fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 64_000), true);
        gtPipeHad = ((IFluidHandler) gtPipe).fill(ForgeDirection.UNKNOWN, new FluidStack(FluidRegistry.WATER, 1000), true);
    }

    IGregTechTileEntity machine(int x, int z, ItemStack s) {
        put(x, y - 1, z, Blocks.stone, 0);
        world.setBlockToAir(x, y, z);
        s.tryPlaceItemIntoWorld(player, world, x, y - 1, z, 1, 0.5F, 1F, 0.5F);
        placed.add(new int[] { x, y, z });
        return (IGregTechTileEntity) world.getTileEntity(x, y, z);
    }

    void cover(IGregTechTileEntity te, ItemStack s) {
        CoverRegistry.getCoverPlacer(s)
            .placeCover(player, s, te, ForgeDirection.EAST);
    }

    void regulator(IGregTechTileEntity te, TransferMode m) {
        cover(te, ItemList.FluidRegulator_LV.get(1));
        Object c = te.getCoverAtSide(ForgeDirection.EAST);
        SelfTest.check(c instanceof CoverFluidRegulator, "a fluid regulator sits on the Super Tank");
        if (!(c instanceof CoverFluidRegulator)) return;
        ((CoverFluidRegulator) c).setSpeed(32);
        ((CoverFluidRegulator) c).setIOMode(m);
    }

    static long mb(IGregTechTileEntity te) {
        long n = 0;
        for (FluidTankInfo i : ((IFluidHandler) te).getTankInfo(ForgeDirection.UNKNOWN)) if (i != null && i.fluid != null) n += i.fluid.amount;
        return n;
    }

    // ---- helpers -------------------------------------------------------------------------------------------------------

    static int amount(int kind) {
        return kind == ITEM ? 3000 : kind == FLUID ? 30_000 : 200;
    }

    /** A barrel with n in it, or a controller with that barrel under it; returns the barrel. */
    TileEntity store(int kind, boolean ctrl, int x, int z, int n) {
        int yy = ctrl ? y - 1 : y;
        TileEntity te;
        if (kind == ITEM) {
            put(x, yy, z, ModBlocks.barrel, BarrelTier.HV);
            TileBarrel b = (TileBarrel) world.getTileEntity(x, yy, z);
            b.tier = BarrelTier.HV;
            b.owner = OWNER;
            // an empty one is locked to iron: controllers and buses fill it all the same
            b.store()
                .insert(new ItemStack(Items.iron_ingot), Math.max(1, n), false);
            if (n == 0) {
                b.store().locked = true;
                b.store()
                    .take(1);
            }
            te = b;
        } else {
            put(x, yy, z, kind == FLUID ? ModBlocks.fluidBarrel : ModBlocks.essentiaBarrel, 1);
            TileTankBarrel b = (TileTankBarrel) world.getTileEntity(x, yy, z);
            b.owner = OWNER;
            te = b;
            add(kind, te, Math.max(1, n));
            if (n == 0) {
                b.store().locked = true;
                if (kind == FLUID) ((TileFluidBarrel) b).extract(1, false);
                else Tc.take(b, 1);
            }
        }
        if (ctrl) put(x, y, z, kind == ITEM ? ModBlocks.barrelController : kind == FLUID ? ModBlocks.fluidController : ModBlocks.essentiaController, 0);
        return te;
    }

    static void add(int kind, TileEntity te, int n) {
        if (kind == ITEM) ((TileBarrel) te).store()
            .insert(new ItemStack(Items.iron_ingot), n, false);
        else if (kind == FLUID) ((TileFluidBarrel) te).insert(new FluidStack(FluidRegistry.WATER, 1), n, false);
        else Tc.add(te, n);
    }

    static long count(int kind, TileEntity te) {
        return kind == ITEM ? ((TileBarrel) te).store()
            .count() : ((TileTankBarrel) te).amount();
    }

    static IAEStack<?> stack(int kind, long n) {
        IAEStack<?> s = kind == ITEM ? appeng.util.item.AEItemStack.create(new ItemStack(Items.iron_ingot))
            : kind == FLUID ? appeng.util.item.AEFluidStack.create(new FluidStack(FluidRegistry.WATER, 1)) : Tc.stack();
        s.setStackSize(n);
        return s;
    }

    static IAEStackType<?> type(int kind) {
        return kind == ITEM ? appeng.util.item.AEItemStackType.ITEM_STACK_TYPE : kind == FLUID ? appeng.util.item.AEFluidStackType.FLUID_STACK_TYPE : stack(kind, 1).getStackType();
    }

    static long seen(IMEMonitor<?> m, int kind) {
        long n = 0;
        for (Object o : m.getStorageList()) if (((IAEStack<?>) o).isSameType((Object) stack(kind, 1))) n += ((IAEStack<?>) o).getStackSize();
        return n;
    }

    IMEMonitor<?> monitor(int kind, int x, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        IPart p = te instanceof IPartHost ? ((IPartHost) te).getPart(ForgeDirection.UNKNOWN) : null;
        IGridNode n = p == null ? null : p.getGridNode();
        IGrid g = n == null ? null : n.getGrid();
        return g == null ? null : ((IStorageGrid) g.getCache(IStorageGrid.class)).getMEMonitor(type(kind));
    }

    /** A storage (0), import (1) or export (2) bus of that kind. */
    static ItemStack bus(int kind, int what) {
        if (kind == FLUID) return new ItemStack(GameRegistry.findItem("ae2fc", what == 0 ? "part_fluid_storage_bus" : what == 1 ? "part_fluid_import" : "part_fluid_export"));
        if (kind == ESSENTIA) return Tc.bus(what);
        appeng.api.definitions.IParts d = appeng.api.AEApi.instance()
            .definitions()
            .parts();
        return (what == 0 ? d.storageBus() : what == 1 ? d.importBus() : d.exportBus()).maybeStack(1)
            .get();
    }

    void cable(int x, int z, ForgeDirection side, ItemStack bus) {
        put(x, y, z, appeng.api.AEApi.instance()
            .definitions()
            .blocks()
            .multiPart()
            .maybeBlock()
            .get(), 0);
        part(x, z, ForgeDirection.UNKNOWN, appeng.api.AEApi.instance()
            .definitions()
            .parts()
            .cableGlass()
            .stack(appeng.api.util.AEColor.Transparent, 1));
        if (bus != null) part(x, z, side, bus);
    }

    void part(int x, int z, ForgeDirection side, ItemStack s) {
        IPartHost host = (IPartHost) world.getTileEntity(x, y, z);
        host.addPart(s, side, player);
        host.markForUpdate();
    }

    void config(int x, int z, ForgeDirection side, int kind) {
        Object p = ((IPartHost) world.getTileEntity(x, y, z)).getPart(side);
        ((appeng.tile.inventory.IIAEStackInventory) p).getAEInventoryByName(StorageName.CONFIG)
            .putAEStackInSlot(0, stack(kind, 1));
    }

    void power(int x, int z) {
        put(x, y + 1, z, appeng.api.AEApi.instance()
            .definitions()
            .blocks()
            .energyCellCreative()
            .maybeBlock()
            .get(), 0);
    }

    /** A Valier fluid pipe, or a conduit; its fluid pipe (or lane). */
    TilePipe pipe(int x, int z, boolean conduit) {
        put(x, y, z, conduit ? ModBlocks.conduit : ModBlocks.fluidPipe, 1);
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileConduit) {
            ((TileConduit) te).setOwner(OWNER, "TankTester");
            ((TileConduit) te).updateConnections();
            return ((TileConduit) te).lane(PipeKind.FLUID);
        }
        BlockPipe.setOwner((TilePipe) te, OWNER, "TankTester");
        ((TilePipe) te).updateConnections();
        return (TilePipe) te;
    }

    void face(TilePipe p, ForgeDirection side, FaceMode m) {
        FaceConfig f = p.face(side.ordinal());
        if (f == null) {
            SelfTest.check(false, "the Valier pipe touches the tank or machine on its " + side + " side");
            return;
        }
        f.mode = m;
        p.faceChanged();
    }

    void put(int x, int yy, int z, Block b, int meta) {
        world.setBlock(x, yy, z, b, meta, 3);
        placed.add(new int[] { x, yy, z });
    }

    void clear() {
        for (int[] p : placed) if (!world.isAirBlock(p[0], p[1], p[2])) world.setBlockToAir(p[0], p[1], p[2]);
        placed.clear();
        for (Object o : world.getEntitiesWithinAABB(net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(bx - 2, y - 6, bz - 2, bx + 52, y + 6, bz + 54)))
            ((net.minecraft.entity.Entity) o).setDead();
    }

    /** Thaumcraft and Thaumic Energistics (only touched with them loaded). */
    static final class Tc {

        static final thaumcraft.api.aspects.Aspect A = thaumcraft.api.aspects.Aspect.AIR;

        static void add(TileEntity te, int n) {
            ((thaumcraft.api.aspects.IAspectContainer) te).addToContainer(A, n);
        }

        static void take(TileEntity te, int n) {
            ((thaumcraft.api.aspects.IAspectContainer) te).takeFromContainer(A, n);
        }

        static IAEStack<?> stack() {
            return new thaumicenergistics.common.storage.AEEssentiaStack(A, 1);
        }

        static ItemStack bus(int what) {
            return (what == 0 ? thaumicenergistics.common.parts.AEPartsEnum.EssentiaStorageBus
                : what == 1 ? thaumicenergistics.common.parts.AEPartsEnum.EssentiaImportBus : thaumicenergistics.common.parts.AEPartsEnum.EssentiaExportBus).getStack();
        }
    }
}
