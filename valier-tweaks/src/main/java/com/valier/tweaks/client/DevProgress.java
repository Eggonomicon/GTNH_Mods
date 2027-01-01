package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierGui;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.BlockGrandMachine;
import com.valier.tweaks.machine.BlockSoloMachine;
import com.valier.tweaks.machine.GrandKind;
import com.valier.tweaks.machine.MachineShots;
import com.valier.tweaks.machine.SoloKind;
import com.valier.tweaks.machine.SteamKind;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** 2.23.0: {@code -PvalierDevClient=progress}: pictures of the water pump, the Skywell and both machines' sections. */
public final class DevProgress {

    /** {@code heat}: the compact ore and fluid machines, the two kilns and the three high heat machines instead. */
    static final boolean HEAT = "heat".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    /** {@code late} (2.24.0): the nineteen compact and twenty-three large machines from the turbines on: idle, x1, x2, x3 and x4. */
    static final boolean LATE = "late".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    /** 2.25.0, env VALIER_PICTURES=0 (or the number to start at: about 90 fit): every large machine once, finished and on magic, for its page in the guide. */
    private static final boolean PICTURES = System.getenv("VALIER_PICTURES") != null;
    /** 2.25.0, env VALIER_PICTURES=tiers: the barrels, pipes, conduits and Grid blocks of every tier instead. */
    private static final boolean TIERS = "tiers".equals(System.getenv("VALIER_PICTURES"));
    /** 2.25.0, env VALIER_PICTURES=adn: the Arcane Dimensional Network. */
    private static final boolean ADN = "adn".equals(System.getenv("VALIER_PICTURES"));
    /** 2.26.0, env VALIER_PICTURES=halls: the five halls of light: idle, working, on magic, and their light at chosen moments. */
    private static final boolean HALLS = "halls".equals(System.getenv("VALIER_PICTURES"));
    /** 2.27.0, env VALIER_PICTURES=small: the four newest single blocks, idle and at x1 to x4, and their menus. */
    private static final boolean SMALLS = "small".equals(System.getenv("VALIER_PICTURES"));
    /** 2.27.0, env VALIER_FROM: the first hall of them, by its number; five at most. */
    private static final int FROM = System.getenv("VALIER_FROM") == null ? GrandKind.LEYHEART.ordinal() : Integer.parseInt(System.getenv("VALIER_FROM"));
    /** 2.30.0, env VALIER_KINDS: these halls instead, by their ids. */
    private static final String[] PICKED = System.getenv("VALIER_KINDS") == null ? null : System.getenv("VALIER_KINDS").split(",");
    private static final String[] NOTES = System.getenv("VALIER_NOTES") == null ? null : System.getenv("VALIER_NOTES").split(";");
    private static final int COUNT = PICKED != null ? PICKED.length : HALLS ? Math.min(5, GrandKind.values().length - FROM) : 5;

    private static GrandKind hall(int k) {
        if (PICKED == null) return GrandKind.values()[FROM + k];
        for (GrandKind g : GrandKind.values()) if (g.id.equals(PICKED[k])) return g;
        throw new IllegalArgumentException(PICKED[k]);
    }

    private static final int HALL = 44, WORKS = 60;
    /** Of the view being taken: the overclock level, and how long ago the star was called (-1: none). */
    private static volatile int hallLevel, hallSince = -1;
    private static boolean adnLaid;
    private static final SoloKind[] FEW = SMALLS ? java.util.Arrays.copyOfRange(SoloKind.values(), SoloKind.values().length - 4, SoloKind.values().length) : PICTURES ? new SoloKind[0] : java.util.Arrays.copyOfRange(SoloKind.values(), SoloKind.STEAM_TURBINE.ordinal(), SoloKind.values().length);
    private static final GrandKind[] MANY = TIERS || ADN || HALLS || SMALLS ? new GrandKind[0] : PICTURES ? java.util.Arrays.copyOfRange(GrandKind.values(), Integer.parseInt(System.getenv("VALIER_PICTURES")), GrandKind.values().length) : java.util.Arrays.copyOfRange(GrandKind.values(), GrandKind.TEMPEST.ordinal(), GrandKind.values().length);
    private static final int WIDE = 20, BACK = 24;

    private static final SoloKind[] SMALL_MENU = { SoloKind.GEOTHERMAL, SoloKind.AUTO_CHISEL, SoloKind.DRAWER_FRAMER, SoloKind.NAQUADAH_REACTOR };

    /** Where a machine stands for its picture: six in the place of each row of {@link #late}. */
    private static int px(int k) {
        return ox(k / 6) + k % 6 * WIDE;
    }

    private static int pz(int k) {
        return oz(k / 6);
    }

    private static void tiers(WorldServer w) {
        net.minecraft.block.Block[] rows = { ModBlocks.itemPipe, ModBlocks.fluidPipe, ModBlocks.conduit };
        for (int i = 0; i < com.valier.tweaks.storage.BarrelTier.ALL.length; i++) for (int k = 0; k < 2; k++) {
            int t = com.valier.tweaks.storage.BarrelTier.ALL[i];
            w.setBlock(i, y0 + k, 0, k == 0 ? ModBlocks.barrel : ModBlocks.fluidBarrel, t, 3);
            net.minecraft.tileentity.TileEntity te = w.getTileEntity(i, y0 + k, 0);
            net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
            te.writeToNBT(tag);
            tag.setByte("Facing", (byte) 2);
            te.readFromNBT(tag);
            if (te instanceof com.valier.tweaks.storage.TileBarrel) ((com.valier.tweaks.storage.TileBarrel) te).store()
                .insert(new ItemStack(net.minecraft.init.Items.iron_ingot), com.valier.tweaks.storage.BarrelTier.stacks(t) * 40, false);
            else ((net.minecraftforge.fluids.IFluidHandler) te).fill(net.minecraftforge.common.util.ForgeDirection.UP,
                new net.minecraftforge.fluids.FluidStack(FluidRegistry.WATER, (int) Math.min(2_000_000_000L, com.valier.tweaks.storage.BarrelTier.stacks(t) * 600)), true);
            w.markBlockForUpdate(i, y0 + k, 0);
        }
        for (int t = 0; t < com.valier.tweaks.grid.GridTier.COUNT; t++) {
            w.setBlock(18 + t, y0, 0, ModBlocks.gridCell, t, 3);
            w.setBlock(18 + t, y0 + 1, 0, ModBlocks.gridPlug, t, 3);
            w.setBlock(18 + t, y0 + 2, 0, ModBlocks.gridPoint, t, 3);
        }
        for (int k = 0; k < 3; k++) for (int i = 0; i < com.valier.tweaks.pipe.PipeTier.ORDER.length; i++) {
            int t = com.valier.tweaks.pipe.PipeTier.ORDER[i];
            if (k == 2 && t == com.valier.tweaks.pipe.PipeTier.CREATIVE) continue;
            for (int n = 0; n < 2; n++) w.setBlock(36 + i * 2, y0 + 3 - k * 3 / 2 - (k == 2 ? 0 : 0), n, rows[k], t, 3);
        }
    }

    /** A network at work (z 0) and one without a Loom (z 8), and the same blocks turned (x 14 on). */
    static void network(WorldServer w, EntityPlayerMP p) {
        int[] kind = { 1, 1, 0, 2, 1 };
        for (int row = 0; row < 2; row++) for (int i = 0; i < 5; i++) if (row == 0 || i != 2) adn(w, p, i * 2, row * 8, kind[i], 2, row);
        for (int f = 3; f < 6; f++) for (int i = 0; i < 3; i++) if (i != 0) adn(w, p, 14 + f * 4 + i, 0, i, f, 0);
        com.valier.tweaks.adn.TileVault full = (com.valier.tweaks.adn.TileVault) w.getTileEntity(0, y0, 0);
        for (int i = 0; i < 8; i++) full.inventory.setInventorySlotContents(i, new ItemStack(ModBlocks.folio, 1, i + 1));
        com.valier.tweaks.adn.TileVault some = (com.valier.tweaks.adn.TileVault) w.getTileEntity(2, y0, 0);
        for (int i = 0; i < 3; i++) some.inventory.setInventorySlotContents(i * 2, new ItemStack(ModBlocks.folio, 1, i));
        for (int f = 3; f < 6; f++) ((com.valier.tweaks.adn.TileVault) w.getTileEntity(15 + f * 4, y0, 0)).inventory.setInventorySlotContents(f, new ItemStack(ModBlocks.folio, 1, f));
        com.valier.tweaks.adn.TileLoom loom = (com.valier.tweaks.adn.TileLoom) w.getTileEntity(4, y0, 0);
        int n = 0;
        for (Object o : net.minecraft.item.Item.itemRegistry) {
            net.minecraft.item.Item item = (net.minecraft.item.Item) o;
            if (item == null || item == ModBlocks.folio || item.getHasSubtypes() && n % 3 != 0) continue;
            int many = (int) Math.min(2_000_000_000, 3 + Math.pow(1.13, n++ % 180));
            loom.manyInsert(new ItemStack(item, many), many);
            if (n > 600) break;
        }
        for (int i = 0; i < 9; i++) p.inventory.setInventorySlotContents(i, new ItemStack(ModBlocks.folio, 1, i));
        for (int i = 0; i < 5; i++) p.inventory.setInventorySlotContents(9 + i, new ItemStack(ModBlocks.adn, 1, i));
        p.inventory.setInventorySlotContents(14, new ItemStack(ModBlocks.thread));
        ((com.valier.tweaks.adn.TileGlass) w.getTileEntity(6, y0, 0)).matrix[4] = new ItemStack(Blocks.log, 7);
        // Envoys: one free, one among machines, one without a Loom
        adn(w, p, 10, 0, 3, 2, 0);
        adn(w, p, 14, 0, 3, 2, 0);
        adn(w, p, 10, 8, 3, 2, 1);
        // Bridges: one with an ME network (if AE2 is there), one without a Loom
        adn(w, p, 20, 0, 4, 2, 0);
        adn(w, p, 18, 8, 4, 2, 1);
        if (cpw.mods.fml.common.Loader.isModLoaded("appliedenergistics2")) Me.lay(w);
        // Sentinels of an item, a fluid and an essentia, one that watches nothing, one turned; Gates; both without a Loom
        for (int i = 0; i < 4; i++) adn(w, p, 40 + i, 0, 5, 2, 0);
        for (int i = 0; i < 2; i++) adn(w, p, 45 + i * 2, 0, 6, 2, 0);
        adn(w, p, 41, 8, 5, 2, 1);
        adn(w, p, 43, 8, 6, 2, 1);
        com.valier.tweaks.adn.AdnMenu.show(w.getTileEntity(40, y0, 0), new ItemStack(net.minecraft.init.Items.diamond), 5000, 0);
        com.valier.tweaks.adn.AdnMenu.show(w.getTileEntity(41, y0, 0), new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, 1), 1000, 1);
        if (ModBlocks.essentiaBarrel != null) com.valier.tweaks.adn.AdnMenu.show(w.getTileEntity(42, y0, 0), "ignis", 64, 0);
        com.valier.tweaks.adn.AdnMenu.show(w.getTileEntity(45, y0, 0), new ItemStack(Blocks.cobblestone), 0, 3);
        // Larders: one with shelves set, above a hopper and a chest; one without a Loom (2.26.0)
        adn(w, p, 51, 0, 7, 2, 0);
        adn(w, p, 53, 0, 7, 2, 0);
        adn(w, p, 51, 8, 7, 2, 1);
        Object[] shelf = { new ItemStack(Blocks.log), new ItemStack(net.minecraft.init.Items.diamond), new ItemStack(net.minecraft.init.Items.redstone), new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.LAVA, 1),
            new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 1), new ItemStack(Blocks.dragon_egg) };
        for (int i = 0; i < shelf.length; i++) com.valier.tweaks.adn.AdnMenu.show(w.getTileEntity(51, y0, 0), shelf[i], i == 1 ? 16 : i == 4 ? 64000 : 0, i < 5 ? i : 7);
        p.inventory.setInventorySlotContents(15, new ItemStack(ModBlocks.farGlass));
        com.valier.tweaks.adn.FarMenu.show(p.inventory.getStackInSlot(15), new ItemStack(Blocks.cobblestone), new ItemStack(Blocks.dirt), new ItemStack(net.minecraft.init.Items.rotten_flesh));
        p.inventory.setInventorySlotContents(18, new ItemStack(ModBlocks.adn, 1, 7));
        p.inventory.setInventorySlotContents(16, new ItemStack(ModBlocks.adn, 1, 5));
        p.inventory.setInventorySlotContents(17, new ItemStack(ModBlocks.adn, 1, 6));
        MachineShots.solo(w, 13, y0, 0, SoloKind.REACTOR, 2);
        MachineShots.solo(w, 15, y0, 0, SoloKind.ASSEMBLER, 2);
        MachineShots.solo(w, 14, y0 + 1, 0, SoloKind.BENDER, 2);
        for (int at : new int[] { 10, 14 }) {
            net.minecraft.tileentity.TileEntity m = w.getTileEntity(at, y0, 0);
            Object log = new ItemStack(Blocks.log), plank = new ItemStack(Blocks.planks), stick = new ItemStack(net.minecraft.init.Items.stick);
            teach(m, p, true, log);
            teach(m, p, true, plank, null, null, plank);
            teach(m, p, true, stick, null, stick, stick, stick, stick, stick, null, stick);
            for (net.minecraft.item.Item i : new net.minecraft.item.Item[] { net.minecraft.init.Items.iron_ingot, net.minecraft.init.Items.gold_ingot, net.minecraft.init.Items.diamond, net.minecraft.init.Items.redstone,
                net.minecraft.init.Items.emerald, net.minecraft.init.Items.coal, net.minecraft.init.Items.wheat }) {
                Object o = new ItemStack(i);
                teach(m, p, true, o, o, o, o, o, o, o, o, o);
            }
            for (int d = 0; d < 16; d++) teach(m, p, false, new ItemStack(Blocks.stained_hardened_clay, 1, d), new ItemStack(Blocks.wool, 1, d),
                new ItemStack(Blocks.hardened_clay));
        }
        loom.manyInsert(new ItemStack(Blocks.log, 5000), 5000);
        int part = 7;
        for (net.minecraftforge.fluids.Fluid f : net.minecraftforge.fluids.FluidRegistry.getRegisteredFluids()
            .values()) loom.fill(net.minecraftforge.common.util.ForgeDirection.UP, new net.minecraftforge.fluids.FluidStack(f, (part = part * 31 % 9973) * 100_000), true);
        if (ModBlocks.essentiaBarrel != null) for (Object a : thaumcraft.api.aspects.Aspect.aspects.values()) loom.addToContainer((thaumcraft.api.aspects.Aspect) a, (part = part * 31 % 9973) * 900);
        loom.manyInsert(new ItemStack(Blocks.hardened_clay, 5000), 5000);
        for (int d = 0; d < 16; d++) loom.manyInsert(new ItemStack(Blocks.wool, 5000, d), 5000);
        com.valier.tweaks.adn.GlassMenu.keep(loom, new ItemStack(Blocks.ladder), 640);
        com.valier.tweaks.adn.GlassMenu.keep(loom, new ItemStack(Blocks.planks), 2000);
        com.valier.tweaks.adn.GlassMenu.keep(loom, new ItemStack(Blocks.stained_hardened_clay, 1, 15), 3000);
        com.valier.tweaks.adn.GlassMenu.keep(loom, new ItemStack(Blocks.coal_block), 1000);
    }

    /** A small ME network behind the bridge. */
    private static final class Me {

        static void lay(WorldServer w) {
            appeng.api.definitions.IBlocks b = appeng.api.AEApi.instance()
                .definitions()
                .blocks();
            ItemStack[] row = { b.drive()
                .maybeStack(1)
                .get(),
                b.energyCellCreative()
                    .maybeStack(1)
                    .get(),
                b.iface()
                    .maybeStack(1)
                    .get() };
            for (int i = 0; i < 3; i++) w.setBlock(19 + i, y0, 1, net.minecraft.block.Block.getBlockFromItem(row[i].getItem()), row[i].getItemDamage(), 3);
            net.minecraft.inventory.IInventory drive = (net.minecraft.inventory.IInventory) w.getTileEntity(19, y0, 1);
            int n = 0;
            for (Object o : net.minecraft.item.Item.itemRegistry) if (o != null && n++ % 5 == 0 && n < 1200) {
                ItemStack cell = drive.getStackInSlot(n / 300);
                if (cell == null) drive.setInventorySlotContents(n / 300, cell = appeng.api.AEApi.instance()
                    .definitions()
                    .items()
                    .cell64k()
                    .maybeStack(1)
                    .get());
                appeng.api.storage.IMEInventoryHandler<appeng.api.storage.data.IAEItemStack> h = appeng.api.AEApi.instance()
                    .registries()
                    .cell()
                    .getCellInventory(cell, null, appeng.api.storage.StorageChannel.ITEMS);
                h.injectItems(appeng.api.AEApi.instance()
                    .storage()
                    .createItemStack(new ItemStack((net.minecraft.item.Item) o, 1000 + n)), appeng.api.config.Actionable.MODULATE, new appeng.api.networking.security.BaseActionSource());
            }
        }
    }

    /** A table's recipe from its slots, or a machine's: the first is made of the others. */
    private static void teach(net.minecraft.tileentity.TileEntity m, EntityPlayerMP p, boolean table, Object... of) {
        net.minecraft.nbt.NBTTagCompound t = new net.minecraft.nbt.NBTTagCompound();
        net.minecraft.nbt.NBTTagList in = new net.minecraft.nbt.NBTTagList(), out = new net.minecraft.nbt.NBTTagList();
        for (int i = table ? 0 : 1; i < of.length; i++) in.appendTag(com.valier.tweaks.adn.AdnMessage.Write.in(of[i] instanceof net.minecraftforge.fluids.FluidStack ? 144 : 1, of[i] == null ? new Object[0] : new Object[] { of[i] }));
        if (!table) out.appendTag(com.valier.tweaks.adn.AdnMessage.Write.out(4, of[0]));
        t.setBoolean("Table", table);
        t.setTag("In", in);
        t.setTag("Out", out);
        com.valier.tweaks.adn.EnvoyMenu.teach(m, p, t);
    }

    private static void adn(WorldServer w, EntityPlayerMP p, int x, int z, int kind, int facing, int row) {
        w.setBlock(x, y0, z, ModBlocks.adn, kind, 3);
        com.valier.tweaks.adn.TileAdn t = (com.valier.tweaks.adn.TileAdn) w.getTileEntity(x, y0, z);
        t.facing = facing;
        t.setOwner(p.getUniqueID());
        if (row == 1) t.rename("Dark");
        t.shown();
        w.markBlockForUpdate(x, y0, z);
    }

    private static void late() {
        if (ADN) {
            view("adn-1-all", 4, 2.6, -6, 0, 14, 5000, 0);
            view("adn-2-loom", 4.6, 2.1, -2.1, 0, 22, 5000, 0);
            view("adn-3-vaults", 1, 2.1, -2.6, 0, 20, 5000, 0);
            view("adn-4-glass", 6.6, 2.1, -2.1, 0, 22, 5000, 0);
            view("adn-5-night", 4, 2.6, -6, 0, 14, 13400, 0);
            view("adn-6-dark", 4, 2.6, 2, 0, 14, 5000, 0);
            view("adn-7-turned", 30, 3.6, -5, 0, 24, 5000, 0);
            view("adn-8-back", 4, 2.6, 6, 180, 18, 5000, 0);
            view("adn-menu-glass", 6, 3, -4, 0, 10, 5000, 1);
            view("adn-menu-tab-fluids", 6, 3, -4, 0, 10, 5000, 22);
            view("adn-menu-tab-essentia", 6, 3, -4, 0, 10, 5000, 23);
            view("adn-menu-tab-crafting", 6, 3, -4, 0, 10, 5000, 24);
            view("adn-menu-tab-all", 6, 3, -4, 0, 10, 5000, 20);
            view("adn-menu-tab-stock", 6, 3, -4, 0, 10, 5000, 25);
            view("adn-menu-vault", 0, 3, -4, 0, 10, 5000, 2);
            view("adn-menu-loom", 4, 3, -4, 0, 10, 5000, 3);
            view("adn-menu-dark", 6, 3, 4, 0, 10, 5000, 4);
            view("adn-9-envoy", 10.6, 2.1, -2.1, 0, 22, 5000, 0);
            view("adn-9-machines", 12.6, 2.6, -3, -15, 22, 5000, 0);
            view("adn-9-night", 12.6, 2.6, -3, -15, 22, 13400, 0);
            view("adn-9-bridge", 20.6, 2.1, -2.1, 0, 22, 5000, 0);
            view("adn-9-bridge-side", 18.6, 2.7, -1.9, -40, 26, 5000, 0);
            view("adn-9-bridge-night", 20.6, 2.1, -2.1, 0, 22, 13400, 0);
            view("adn-9-bridge-dark", 18.6, 2.1, 5.9, 0, 22, 5000, 0);
            view("adn-menu-bridge", 20, 3, -4, 0, 10, 5000, 10);
            view("adn-9-sentinel", 41.8, 2.1, -2.3, 0, 20, 5000, 0);
            view("adn-9-sentinel-near", 40.5, 1.7, -1.1, 0, 14, 5000, 0);
            view("adn-9-gate", 46.5, 2.1, -2.3, 0, 20, 5000, 0);
            view("adn-9-sentinel-night", 43.5, 2.3, -3.6, 0, 16, 13400, 0);
            view("adn-9-sentinel-dark", 42.5, 2.1, 5.9, 0, 22, 5000, 0);
            view("adn-menu-sentinel", 40, 3, -4, 0, 10, 5000, 11);
            view("adn-menu-gate", 45, 3, -4, 0, 10, 5000, 12);
            view("adn-menu-hand", 45, 3, -4, 0, 10, 5000, 13);
            view("adn-9-larder", 52, 2.1, -2.1, 0, 22, 5000, 0);
            view("adn-9-larder-near", 51, 1.8, -1.2, 0, 18, 5000, 0);
            view("adn-9-larder-night", 52, 2.1, -2.1, 0, 22, 13400, 0);
            view("adn-9-larder-dark", 51, 2.1, 5.9, 0, 22, 5000, 0);
            view("adn-menu-larder", 51, 3, -4, 0, 10, 5000, 14);
            view("adn-menu-far", 51, 3, -4, 0, 10, 5000, 15);
            view("adn-menu-envoy", 10, 3, -4, 0, 10, 5000, 5);
            view("adn-menu-envoy-machines", 14, 3, -4, 0, 10, 5000, 9);
            view("adn-menu-ask", 6, 3, -4, 0, 10, 5000, 6);
            view("adn-menu-plan", 6, 3, -4, 0, 10, 5000, 7);
            view("adn-menu-jobs", 6, 3, -4, 0, 10, 5000, 8);
            return;
        }
        if (TIERS) {
            view("tiers-barrels", 6.5, 2.4, -8.5, 0, 6, 5000, 0);
            view("tiers-barrels-new", 10, 2.2, -4.6, 0, 6, 5000, 0);
            view("tiers-grid", 24, 3, -8, 0, 8, 5000, 0);
            view("tiers-pipes-left", 42, 3.6, -7, 0, 10, 5000, 0);
            view("tiers-pipes-right", 57, 3.6, -7, 0, 10, 5000, 0);
            view("tiers-pipes-night", 57, 3.6, -7, 0, 10, 13400, 0);
            return;
        }
        if (HALLS) {
            for (int k = 0; k < COUNT; k++) {
                GrandKind g = hall(k);
                double x = k * HALL, back = g.shape.min() > 8 ? 8.6 : 7;
                hall(g.id() + "-0-idle", x - back, 6.2, -back, -42, 20, 5000, 0, -1);
                hall(g.id() + "-1-day", x - back, 6.2, WORKS - back, -42, 14, 5000, 0, -1);
                hall(g.id() + "-2-night", x - back, 6.2, WORKS - back, -42, 14, 17000, 3, -1);
                hall(g.id() + "-3-above", x - back, 13, WORKS - back + 1, -42, 42, 13400, 3, -1);
                if (FROM > GrandKind.LEYHEART.ordinal()) { // our own two of 2.27.0: from near by, and by another moon
                    hall(g.id() + "-5-near", x - .5, 4.2, WORKS - 4.4, 0, 16, 5000, 3, -1);
                    hall(g.id() + "-6-near-night", x - 4.4, 5.2, WORKS - 3.4, -45, 22, 17000 + 24000, 3, -1);
                }
                hall(g.id() + "-4-far", x - 20, 9, WORKS - 20, -42, -8, 17000, 3, g == GrandKind.PILLAR ? 8 : g == GrandKind.STARFALL ? 38 : -1);
            }
            for (int k = 0; k < COUNT; k++) view("menu-" + hall(k).id(), k * HALL, 4, WORKS - 6, 0, 10, 5000, 1 + k);
            for (int k = 0; k < COUNT; k++) if (hall(k) == GrandKind.OBSERVATORY) { // 2.32.0
                view("menu-sky", k * HALL, 4, WORKS - 6, 0, 10, 5000, 301 + k);
                hall("auric_observatory-7-fed", k * HALL - 3.4, 4.6, WORKS - 1.4, -38, 4, 17000, 0, -1);
                hall("auric_observatory-8-born", k * HALL - 7, 7, WORKS - 7, -42, 12, 17000, 3, 9);
            }
            if (PICKED != null) view("menu-circuits", 0, 4, WORKS - 6, 0, 10, 5000, 401); // 2.32.1
            if (FROM != GrandKind.LEYHEART.ordinal()) return;
            double x = 4 * HALL;
            for (int since : new int[] { 14, 30, 50, 57, 64, 72, 82 }) hall("starfall_altar-5-" + since, x - 26, 10, WORKS - 26, -42, -14, since == 30 ? 5000 : 17000, 3, since);
            hall("starfall_altar-6-near", x - 12, 6, WORKS - 12, -42, 6, 17000, 3, 66);
            hall("ascendant_pillar-5-inside", 3 * HALL - 5, 4, WORKS - 5, -45, -10, 13400, 3, 12);
            return;
        }
        if (SMALLS) {
            for (int k = 0; k < FEW.length; k++) {
                view(FEW[k].id() + "-day", fx(k) + 6, 3.4, fz(k) - 5.4, 0, 14, 5000, 0);
                view(FEW[k].id() + "-near", fx(k) + 6, 2, fz(k) - 1.5, 0, 14, 5000, 0);
                view(FEW[k].id() + "-near-night", fx(k) + 12, 2, fz(k) - 1.5, 0, 14, 13400, 0);
                view("menu-" + FEW[k].id(), fx(k) + 6, 3, fz(k) - 5, 0, 10, 5000, 1 + k);
                if (k == FEW.length - 1) for (int n = 1; n < 3; n++) view("menu-" + FEW[k].id() + (n == 1 ? "-sides" : "-tags"), fx(k) + 6, 3, fz(k) - 5, 0, 10, 5000, 1 + k + 100 * n); // 2.30.0
            }
            return;
        }
        if (PICTURES) {
            for (int k = 0; k < MANY.length; k++) {
                int[] s = MachineShots.size(MANY[k]);
                double back = 1.6 + .66 * Math.max(Math.max(s[0], s[1]), s[2]);
                view("page-" + MANY[k].id(), px(k) - back, back * 1.25 + .5, pz(k) - back, -42, 30, 5000, 0);
            }
            for (int k = 0; k < Math.min(9, MANY.length); k++) view("menu-" + MANY[k].id(), px(k), 4, pz(k) - 6, 0, 10, 5000, 1 + k);
            return;
        }
        for (int k = 0; k < FEW.length; k++) for (int n = 0; n < 2; n++)
            view(FEW[k].name().toLowerCase() + (n == 0 ? "-day" : "-night"), fx(k) + 6, 3.4, fz(k) - 5.4, 0, 14, n == 0 ? 5000 : 13400, 0);
        String[] state = { "-0-idle", "-1-working", "-2-x2", "-3-x3", "-4-x4" };
        for (int k = 0; k < MANY.length; k++) {
            int[] s = MachineShots.size(MANY[k]);
            double back = 1.4 + .75 * Math.max(Math.max(s[0], s[1]), s[2]);
            for (int n = 0; n < 5; n++) if (n != 2 && n != 3 || k % 8 == 0)
                view(MANY[k].id() + state[n], ox(k) + n * WIDE - back, back * .95, oz(k) - back, -42, 18, n < 4 ? 5000 : 13400, 0);
            view(MANY[k].id() + "-5-back", ox(k) + WIDE + back, back * .95, oz(k) + s[1] - 1 + back, 138, 18, 5000, 0);
            double half = s[1] / 2.0; // it lies behind its front, whichever way that looks
            view(MANY[k].id() + "-6-turned", ox(k) + 5 * WIDE + (k % 3 == 1 ? half : k % 3 == 2 ? -half : 0) - back, back * .95 + 1, oz(k) - (k % 3 == 0 ? half : 0) - back - half, -42, 20, 5000, 0);
        }
        int[] menu = { GrandKind.ASSEMBLY.ordinal(), GrandKind.GREENHOUSE.ordinal(), GrandKind.FUSION.ordinal(), GrandKind.COMPONENT.ordinal() };
        for (int i = 0; i < menu.length; i++) view("menu-" + GrandKind.values()[menu[i]].id(), ox(menu[i] - MANY[0].ordinal()) + WIDE, 4, oz(menu[i] - MANY[0].ordinal()) - 6, 0, 10, 5000, 1 + i);
        view("menu-crop", (SoloKind.CROP_MANAGER.ordinal() - FEW[0].ordinal()) * 14 + 6, 3, -5, 0, 10, 5000, 5);
        for (int i = 0; i < SMALL_MENU.length; i++) {
            int k = SMALL_MENU[i].ordinal() - FEW[0].ordinal();
            view("menu-" + SMALL_MENU[i].name().toLowerCase(), fx(k) + 6, 3, fz(k) - 5, 0, 10, 5000, 6 + i);
        }
    }

    private static void keepLate(WorldServer w, EntityPlayerMP p) {
        if (ADN) {
            if (!adnLaid) network(w, p);
            adnLaid = true;
            int a = ask, x = a == 2 ? 0 : a == 3 ? 4 : a == 5 ? 10 : a == 9 ? 14 : a == 10 ? 20 : a == 11 ? 40 : a == 12 ? 45 : a == 14 ? 51 : 6;
            if (a != done && a == 13) p.openGui(ValierTweaks.instance, ValierGui.HAND, w, 15, 0, 0);
            else if (a != done && a == 15) p.openGui(ValierTweaks.instance, ValierGui.FAR, w, 15, 0, 0);
            else if (a != done && a >= 1 && a <= 14) p.openGui(ValierTweaks.instance, ValierGui.ADN, w, x, y0, a == 4 ? 8 : 0);
            done = a;
            return;
        }
        if (HALLS) {
            for (int k = 0; k < COUNT; k++) MachineShots.hall(w, k * HALL, y0, WORKS, hallLevel, hallSince);
            int a = ask;
            GuiMachine.devPage = a / 100;
            if (NOTES != null && a >= 1) GuiMachine.devNote = NOTES[(a % 100 - 1) % NOTES.length];
            if (a != done && a >= 1 && a % 100 <= 5) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, (a % 100 - 1) * HALL, y0, WORKS);
            done = a;
            return;
        }
        if (SMALLS) {
            for (int k = 0; k < FEW.length; k++) for (int n = 1; n < 5; n++) MachineShots.keepSolo(w, fx(k) + n * 3, y0 + 1, fz(k), 4, n - 1);
            int a = ask;
            GuiMachine.devPage = a / 100;
            if (a != done && a >= 1 && a % 100 <= FEW.length) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, fx(a % 100 - 1) + 6, y0 + 1, fz(a % 100 - 1));
            done = a;
            return;
        }
        if (PICTURES) {
            for (int k = 0; k < MANY.length; k++) MachineShots.keepSolo(w, px(k), y0, pz(k), 8, 3);
            int a = ask;
            if (a != done && a >= 1 && a <= MANY.length) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, px(a - 1), y0, pz(a - 1));
            done = a;
            return;
        }
        for (int k = 0; k < FEW.length; k++) for (int n = 1; n < 5; n++) MachineShots.keepSolo(w, fx(k) + n * 3, y0 + 1, fz(k), 4, n - 1);
        for (int k = 0; k < MANY.length; k++) {
            for (int n = 1; n < 5; n++) MachineShots.keepSolo(w, ox(k) + n * WIDE, y0, oz(k), 8, n - 1);
            MachineShots.keepSolo(w, ox(k) + 5 * WIDE, y0, oz(k), 8, 0);
        }
        int a = ask;
        if (a == done) return;
        GrandKind[] menu = { GrandKind.ASSEMBLY, GrandKind.GREENHOUSE, GrandKind.FUSION, GrandKind.COMPONENT };
        if (a >= 1 && a <= 4) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, ox(menu[a - 1].ordinal() - MANY[0].ordinal()) + WIDE, y0, oz(menu[a - 1].ordinal() - MANY[0].ordinal()));
        if (a >= 6 && a < 6 + SMALL_MENU.length) {
            int k = SMALL_MENU[a - 6].ordinal() - FEW[0].ordinal();
            p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, fx(k) + 6, y0 + 1, fz(k));
        }
        if (a == 5) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, (SoloKind.CROP_MANAGER.ordinal() - FEW[0].ordinal()) * 14 + 6, y0 + 1, 0);
        done = a;
    }

    /** One row of machines a tick, so that no tick is long. */
    private static int laid;

    /** The client only gets the chunks around its spawn, so the rows lie in blocks of eight around it. */
    private static int ox(int k) {
        return k >= 32 ? -140 : k / 8 % 2 * 130;
    }

    private static int oz(int k) {
        return k >= 40 ? -56 - (k - 40) * BACK : k / 16 == 1 ? -56 - k % 8 * BACK : BACK + k % 8 * BACK;
    }

    private static int fx(int k) {
        return k % 20 * 14;
    }

    private static int fz(int k) {
        return k < 20 ? 0 : -20;
    }


    private static boolean buildLate(WorldServer w) {
        if (laid == 0) {
            y0 = w.getHeightValue(0, 0);
            if (TIERS) tiers(w);
            if (HALLS) for (int k = 0; k < COUNT; k++) for (int n = 0; n < 2; n++) MachineShots.grand(w, k * HALL, y0, n * WORKS, hall(k), 2, true);
            w.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
            w.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
            for (int k = 0; k < FEW.length; k++) for (int n = 0; n < 5; n++) {
                w.setBlock(fx(k) + n * 3, y0, fz(k), Blocks.stonebrick);
                MachineShots.solo(w, fx(k) + n * 3, y0 + 1, fz(k), FEW[k], 2);
            }
        } else if (PICTURES) {
            MachineShots.grand(w, px(laid - 1), y0, pz(laid - 1), MANY[laid - 1], 2, true);
            MachineShots.byHand(w, px(laid - 1), y0, pz(laid - 1), MANY[laid - 1], 2);
        } else {
            int k = laid - 1;
            for (int n = 0; n < 5; n++) MachineShots.grand(w, ox(k) + n * WIDE, y0, oz(k), MANY[k], 2, true);
            MachineShots.grand(w, ox(k) + 5 * WIDE, y0, oz(k), MANY[k], 3 + k % 3, true);
            for (int n = 0; n < 6; n++) MachineShots.byHand(w, ox(k) + n * WIDE, y0, oz(k), MANY[k], n < 5 ? 2 : 3 + k % 3);
            if (MANY[k] == GrandKind.WINDMILL && cpw.mods.fml.common.Loader.isModLoaded("IC2")) for (int n = 0; n < 6; n++) { // the rotor goes in by hand
                w.setBlock(ox(k) + n * WIDE, y0 + 7, oz(k), bartworks.common.loaders.ItemRegistry.ROTORBLOCK, 0, 3);
                ic2.core.block.kineticgenerator.tileentity.TileEntityWindKineticGenerator r = (ic2.core.block.kineticgenerator.tileentity.TileEntityWindKineticGenerator) w.getTileEntity(ox(k) + n * WIDE, y0 + 7, oz(k));
                r.setFacing((short) (n < 5 ? 2 : 3 + k % 3));
                r.rotorSlot.put(new net.minecraft.item.ItemStack(bartworks.common.loaders.ItemRegistry.COMBINED_ROTOR));
            }
        }
        if (++laid <= MANY.length) return false;
        ValierTweaks.LOG.info("[DevProgress] built at {}", y0);
        return true;
    }

    static final boolean ENABLED = HEAT || LATE || "progress".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final SoloKind[] SMALL = { SoloKind.SIPHON, SoloKind.ROCK_BREAKER, SoloKind.SIFTER, SoloKind.ORE_WASHER };
    private static final GrandKind[] LARGE = { GrandKind.COKERY, GrandKind.BLOOM, GrandKind.INFERNAL, GrandKind.RETORT, GrandKind.ALLOY_CRUCIBLE };
    private static final int ROW = 22, NEXT = 16, FACES = 80;
    private static final int PUMP = 0, WELL = 20, EU = 34, MAGIC = 54, TURN = 74;
    private static final GrandKind[] KINDS = { GrandKind.BASIN, GrandKind.FRACTIONATOR };
    static volatile boolean built;
    static volatile int y0, ask, done;
    static volatile long clock = 5000;
    private static final List<Object[]> VIEWS = new ArrayList<>();

    /** Name, x, height, z, yaw, pitch, time of day, what to ask of the server (from 10: a page of items). */
    private static void hall(String name, double x, double h, double z, double yaw, double pitch, long time, int level, int since) {
        VIEWS.add(new Object[] { name, x, h, z, yaw, pitch, time, 0, level, since });
    }

    private static void view(String name, double x, double h, double z, double yaw, double pitch, long time, int ask) {
        VIEWS.add(new Object[] { name, x, h, z, yaw, pitch, time, ask });
    }

    private static void heat() {
        for (int k = 0; k < SMALL.length; k++) for (int n = 0; n < 2; n++)
            view(SMALL[k].name()
                .toLowerCase() + (n == 0 ? "-day" : "-night"), k * 12 + 2.6, 3.9, -4.4, 0, 24, n == 0 ? 5000 : 13400, 0);
        for (int k = 0; k < LARGE.length; k++) {
            String name = LARGE[k].id();
            double back = k < 2 ? 3.6 : 5.2, up = k < 2 ? 4 : 5.8;
            for (int n = 0; n < 3; n++) view(name + (n == 0 ? "-1-idle" : n == 1 ? "-2-working" : "-3-magic"), k * NEXT - back, up, ROW + n * NEXT - back, -42, 20, n == 2 ? 13400 : 5000, 0);
            view(name + "-4-back", k * NEXT + back, up, ROW + NEXT + back + (k < 2 ? 3 : 5), 138, 20, 5000, 0);
            view(name + "-5-top", k * NEXT - back, up + 4, ROW + NEXT - back + 1, -42, 48, 5000, 0);
            for (int f = 0; f < 4; f++) view(name + "-turned-" + f, f * NEXT - back - 1, up + 1, FACES + k * NEXT - back - 1, -44, 22, 5000, 0);
        }
        view("linings", 73, 3.4, 1, 0, 14, 5000, 0);
        view("menu-siphon", 2.6, 3.6, -4.4, 0, 20, 5000, 1);
        view("menu-rock", 14.6, 3.6, -4.4, 0, 20, 5000, 2);
        view("menu-cokery", 0, 4, ROW + NEXT - 5, 0, 10, 5000, 3);
        view("menu-infernal", 2 * NEXT, 4, ROW + NEXT - 6, 0, 10, 5000, 4);
        view("menu-retort", 3 * NEXT, 4, ROW + 2 * NEXT - 6, 0, 10, 5000, 5);
        for (int i = 0; i < 12; i++) view("item-" + i, 3, 3, -4, 0, -60, 5000, 10 + i);
        view("items", 3, 3, -4, 0, -60, 5000, 22);
    }

    static {
        if (LATE) {
            late();
            String from = System.getenv("VALIER_PROGRESS_FROM"); // only the pictures from this one on
            if (from != null && from.indexOf(',') > 0) { // just these
                String[] only = from.split(",");
                VIEWS.removeIf(v -> java.util.Arrays.stream(only).noneMatch(((String) v[0])::startsWith));
            } else while (from != null && !from.isEmpty() && VIEWS.size() > 1 && !((String) VIEWS.get(0)[0]).startsWith(from)) VIEWS.remove(0);
        }
        else if (HEAT) heat();
        else water();
    }

    private static void water() {
        view("pump-1-idle", -3.6, 3.7, -3.4, -42, 16, 5000, 0);
        view("pump-2-working", 3.4, 3.7, -3.4, -42, 16, 5000, 0);
        view("pump-3-five-long", 10.4, 3.7, -3.4, -42, 16, 5000, 0);
        view("pump-4-magic", 17.4, 3.7, -3.4, -42, 16, 13400, 0);
        view("pump-5-seven-long-back", 33.4, 4.6, 11.5, 135, 18, 5000, 0);
        view("pump-6-from-above", 14.5, 9.5, -5, 0, 50, 5000, 0);
        view("well-1-all", 5.5, 3.2, WELL - 4.2, 0, 14, 5000, 0);
        view("well-2-near", 3.9, 2.9, WELL - 1.6, -20, 22, 5000, 0);
        view("well-3-magic", 9.7, 2.9, WELL - 1.6, -10, 22, 13400, 0);
        view("well-4-side", 12.6, 2.9, WELL - 1.2, 50, 20, 13400, 0);
        for (int k = 0; k < 2; k++) for (int n = 0; n < 3; n++) for (int m = 0; m < 2; m++) {
            double x = k * 48 + n * 15, z = m == 0 ? EU : MAGIC;
            view((k == 0 ? "basin-" : "tower-") + n + (m == 0 ? "-eu" : "-magic"), x - 7.5, k == 0 ? 6 : 7.5, z - 6, -44, k == 0 ? 20 : 12, m == 0 ? 5000 : 13400, 0);
        }
        for (int k = 0; k < 2; k++) for (int f = 0; f < 4; f++)
            view((k == 0 ? "basin-" : "tower-") + "turned-" + f, k * 72 + f * 18 - 8.5, k == 0 ? 7 : 9.5, TURN - 8.5, -45, k == 0 ? 22 : 18, 5000, 0);
        view("basin-2-back", 30 + 7.5, 6, EU + 12.5, 135, 20, 5000, 0);
        view("tower-2-top", 48 + 30 - 7, 15, EU - 6, -45, 36, 5000, 0);
        view("menu-pump", 14, 3.2, -4, 0, 10, 5000, 1);
        view("menu-pump-dry", 0, 3.2, -4, 0, 10, 5000, 2);
        view("menu-well", 3, 3, WELL - 3, 0, 10, 5000, 3);
        view("menu-basin", 30, 4, EU - 5, 0, 10, 5000, 4);
        view("menu-tower", 78, 4, EU - 5, 0, 10, 5000, 5);
        for (int i = 0; i < 4; i++) view("item-" + i, 3, 3, WELL - 3, 0, -60, 5000, 10 + i);
        view("items", 3, 3, WELL - 3, 0, -60, 5000, 14);
    }

    private static ItemStack[] items() {
        if (HEAT) {
            ItemStack[] a = new ItemStack[12];
            for (int i = 0; i < 4; i++) a[i] = BlockSoloMachine.item(SMALL[i], 1);
            for (int i = 0; i < 5; i++) a[4 + i] = BlockGrandMachine.item(LARGE[i], 1);
            for (int i = 0; i < 3; i++) a[9 + i] = new ItemStack(ModBlocks.grandPart, 1, 5 + i);
            return a;
        }
        return new ItemStack[] { new ItemStack(ModBlocks.steamMachine, 1, SteamKind.WATER_PUMP.ordinal()), BlockSoloMachine.item(SoloKind.SKYWELL, 1), BlockGrandMachine.item(GrandKind.BASIN, 1),
            BlockGrandMachine.item(GrandKind.FRACTIONATOR, 1) };
    }

    static void register() {
        if (FluidRegistry.getFluid("steam") == null) FluidRegistry.registerFluid(new Fluid("steam"));
        FMLCommonHandler.instance()
            .bus()
            .register(new DevProgress());
        if (HALLS) net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new CropFx.Pictured()); // 2.27.0
    }

    // ---- the scene ----------------------------------------------------------------------------------------------------------

    private int wait;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        WorldServer w = DimensionManager.getWorld(0);
        if (w == null || w.playerEntities.isEmpty()) return;
        EntityPlayerMP p = (EntityPlayerMP) w.playerEntities.get(0);
        if (!built) {
            if (++wait < 40) return;
            if (LATE && !buildLate(w)) return;
            if (!LATE) build(w);
            built = true;
            return;
        }
        w.setWorldTime(clock);
        if (LATE) {
            keepLate(w, p);
            return;
        }
        if (HEAT) {
            for (int k = 0; k < SMALL.length; k++) for (int n = 1; n < 3; n++) MachineShots.keepSolo(w, k * 12 + n * 3, y0 + 1, 0, 3, n == 2 ? 3 : 0);
            for (int k = 0; k < LARGE.length; k++) {
                for (int n = 1; n < 3; n++) MachineShots.keepSolo(w, k * NEXT, y0, ROW + n * NEXT, 4, n == 2 ? 3 : 0);
                for (int f = 0; f < 4; f++) MachineShots.keepSolo(w, f * NEXT, y0, FACES + k * NEXT, 4, 0);
            }
            int a = ask;
            if (a == done) return;
            if (a == 1 || a == 2) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, a * 12 - 9, y0 + 1, 0);
            if (a == 3) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 0, y0, ROW + NEXT);
            if (a == 4) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 2 * NEXT, y0, ROW + NEXT);
            if (a == 5) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 3 * NEXT, y0, ROW + 2 * NEXT);
            done = a;
            return;
        }
        for (int i = 0; i < 5; i++) MachineShots.keepPump(w, i * 7, y0, PUMP, i > 2 ? 15_000 : 0);
        for (int i = 0; i < 4; i++) if (i > 0) MachineShots.keepSolo(w, i * 3, y0 + 1, WELL, i == 3 ? 5 : 3, i == 3 ? 3 : i == 2 ? 1 : 0);
        for (int k = 0; k < 2; k++) {
            for (int n = 0; n < 3; n++) for (int m = 0; m < 2; m++) MachineShots.keepSolo(w, k * 48 + n * 15, y0, m == 0 ? EU : MAGIC, 3, m * 3);
            for (int f = 0; f < 4; f++) MachineShots.keepSolo(w, k * 72 + f * 18, y0, TURN, 3, 0);
        }
        int a = ask;
        if (a == done) return;
        if (a == 1) p.openGui(ValierTweaks.instance, ValierGui.STEAM_MACHINE, w, 14, y0 + 1, PUMP);
        if (a == 2) p.openGui(ValierTweaks.instance, ValierGui.STEAM_MACHINE, w, 0, y0 + 1, PUMP);
        if (a == 3) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 3, y0 + 1, WELL);
        if (a == 4) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 30, y0, EU);
        if (a == 5) p.openGui(ValierTweaks.instance, ValierGui.SOLO_MACHINE, w, 78, y0, EU);
        done = a;
    }

    private static void build(WorldServer w) {
        w.getGameRules()
            .setOrCreateGameRule("doDaylightCycle", "false");
        w.getGameRules()
            .setOrCreateGameRule("doMobSpawning", "false");
        y0 = w.getHeightValue(0, 0);
        for (int x = -16; x < 145; x++) for (int z = -14; z < (HEAT ? 164 : 94); z++) if ((x * 7 + z * 13 & 3) != 0) w.setBlock(x, y0 - 1, z, Blocks.stonebrick, (x * 3 + z * 5 & 7) == 0 ? 2 : 0, 2);
        if (HEAT) {
            for (int k = 0; k < SMALL.length; k++) for (int n = 0; n < 3; n++) {
                int x = k * 12 + n * 3;
                if (k == 0) for (int d = -1; d <= 1; d++) for (int c = -1; c <= 1; c++) w.setBlock(x + d, y0 - 1, c, Blocks.water, 0, 2);
                else w.setBlock(x, y0, 0, Blocks.stonebrick);
                if (k == 1) {
                    w.setBlock(x, y0 - 1, 1, Blocks.stonebrick, 0, 2);
                    for (int c = 0; c < 2; c++) w.setBlock(x + (c == 0 ? 0 : 1), y0, 1, Blocks.stonebrick, 0, 2);
                }
                MachineShots.solo(w, x, y0 + 1, 0, SMALL[k], 2);
            }
            for (int k = 0; k < LARGE.length; k++) {
                for (int n = 0; n < 3; n++) MachineShots.grand(w, k * NEXT, y0, ROW + n * NEXT, LARGE[k], 2, true);
                for (int f = 0; f < 4; f++) MachineShots.grand(w, f * NEXT, y0, FACES + k * NEXT, LARGE[k], 2 + f, true);
            }
            for (int m = 0; m < 3; m++) for (int a = 0; a < 3; a++) for (int h = 0; h < 3; h++) w.setBlock(68 + m * 4 + a, y0 + h, 6, ModBlocks.grandPart, 5 + m, 3);
            ValierTweaks.LOG.info("[DevProgress] built at {}", y0);
            return;
        }
        int[] length = { 3, 3, 5, 5, 7 };
        for (int i = 0; i < 5; i++) {
            MachineShots.steam(w, i * 7, y0, PUMP, SteamKind.WATER_PUMP, length[i], true, i > 2 ? 3 : 0);
            for (int a = 0; a < 2; a++) for (int d = 1; d <= 2; d++) w.setBlock(i * 7 + (i > 2 ? a : -a), y0 - 1, PUMP + length[i] - d, i == 0 ? Blocks.stonebrick : Blocks.water, 0, 2);
        }
        for (int i = 0; i < 4; i++) {
            w.setBlock(i * 3, y0, WELL, Blocks.stonebrick);
            MachineShots.solo(w, i * 3, y0 + 1, WELL, SoloKind.SKYWELL, 2);
        }
        for (int k = 0; k < 2; k++) {
            for (int n = 0; n < 3; n++) for (int m = 0; m < 2; m++) MachineShots.grand(w, k * 48 + n * 15, y0, m == 0 ? EU : MAGIC, KINDS[k], 2, n);
            for (int f = 0; f < 4; f++) MachineShots.grand(w, k * 72 + f * 18, y0, TURN, KINDS[k], 2 + f, 2);
        }
        ValierTweaks.LOG.info("[DevProgress] built at {}", y0);
    }

    // ---- the pictures -------------------------------------------------------------------------------------------------------

    private boolean launched, closing;
    private int ticks, t = -1, shot;

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || closing) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (!launched) {
            if (!DevClient.titleScreen(mc)) return;
            launched = true;
            mc.gameSettings.pauseOnLostFocus = false;
            mc.gameSettings.showInventoryAchievementHint = false;
            mc.getSaveLoader()
                .deleteWorldDirectory("valier-devprogress");
            WorldSettings s = new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT);
            s.enableCommands();
            mc.launchIntegratedServer("valier-devprogress", "valier-devprogress", s);
            return;
        }
        if (++ticks > 20 * 60 * (LATE ? 7 : 4) || shot >= VIEWS.size()) {
            ValierTweaks.LOG.info("[DevProgress] DONE {} of {}", shot, VIEWS.size());
            closing = true;
            mc.shutdown();
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null || !built) return;
        t++;
        mc.thePlayer.capabilities.isFlying = true;
        Object[] v = VIEWS.get(shot);
        int in = t - 80 - shot * 34, want = (Integer) v[7];
        clock = (Long) v[6];
        if (v.length > 9) {
            hallLevel = (Integer) v[8];
            hallSince = (Integer) v[9];
        }
        DevClient.camera(mc, (Double) v[1] + .5, y0 + (Double) v[2], (Double) v[3] + .5, ((Double) v[4]).floatValue(), ((Double) v[5]).floatValue());
        mc.gameSettings.hideGUI = want == 0;
        if (want == 0 && mc.currentScreen != null) mc.displayGuiScreen(null);
        if (in < 0) return;
        boolean tab = ADN && want >= 20;
        if (in == (want < 5 ? 2 : 8) && want > 0 && (want < 10 || ADN || want > 100)) ask = tab ? 1 : want;
        if (tab && in == 24 && mc.currentScreen instanceof GuiGlass) ((GuiGlass) mc.currentScreen).pictureTab(want - 20);
        if (in == 2 && want >= 10 && want < 100 && !ADN) mc.displayGuiScreen(new Items(want - 10));
        if (want > 0 && in > 4) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20);
        if (want >= 6 && want < 9 && mc.currentScreen instanceof GuiGlass) {
            if (in == 20) ((GuiGlass) mc.currentScreen).picture(1, want == 8 ? net.minecraft.item.Item.getItemFromBlock(Blocks.stained_hardened_clay) : net.minecraft.item.Item.getItemFromBlock(Blocks.ladder));
            if (in == 24 && want > 6 || in == 30 && want == 8) ((GuiGlass) mc.currentScreen).picture(2, null);
        }
        if (in < (want >= 5 ? 46 : 30)) return;
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, "progress-" + v[0] + ".png", mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        ValierTweaks.LOG.info("[DevProgress] screenshot " + v[0]);
        if (want > 0 && mc.currentScreen != null) mc.thePlayer.closeScreen();
        if (tab || want == 1) ask = 0; // so that the same menu opens again
        shot++;
        t = Math.min(t, 80 + shot * 34 - 4); // a menu may have taken longer
    }

    /** An item large with its tooltip, or all of them small and large. */
    private static final class Items extends GuiScreen {

        private final int which;

        Items(int which) {
            this.which = which;
        }

        private void item(ItemStack s, int x, int y, float size) {
            org.lwjgl.opengl.GL11.glPushMatrix();
            org.lwjgl.opengl.GL11.glTranslatef(x, y, 0);
            org.lwjgl.opengl.GL11.glScalef(size, size, 1);
            RenderHelper.enableGUIStandardItemLighting();
            RenderItem.getInstance()
                .renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), s, 0, 0);
            RenderHelper.disableStandardItemLighting();
            org.lwjgl.opengl.GL11.glPopMatrix();
        }

        @Override
        @SuppressWarnings("unchecked")
        public void drawScreen(int mx, int my, float partial) {
            drawRect(0, 0, width, height, 0xFF8B8B8B);
            ItemStack[] all = items();
            if (which >= all.length) {
                for (int i = 0; i < all.length; i++) {
                    int x = i % 6, y = i / 6;
                    item(all[i], 16 + x * 70, 16 + y * 100, 4);
                    item(all[i], 40 + x * 70, 86 + y * 100, 1);
                }
                return;
            }
            item(all[which], 16, 10, 5);
            drawHoveringText(all[which].getTooltip(mc.thePlayer, false), 0, 120, fontRendererObj);
        }
    }
}
