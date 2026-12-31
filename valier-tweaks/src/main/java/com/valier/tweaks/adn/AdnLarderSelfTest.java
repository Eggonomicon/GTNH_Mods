package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest adnlarder} (2.26.0): the Astral Larder with real hoppers, short and full, broken and read back,
 * and the Far Glass's magnet and refill; then what both cost beside AE2's interface and magnet card.
 */
public final class AdnLarderSelfTest {

    private static final UUID OWNER = AdnCraftSelfTest.OWNER;
    private final WorldServer world = DimensionManager.getWorld(0);
    private final int bx = (SelfTest.CX + 82) << 4, bz = (SelfTest.CZ + 30) << 4;
    private int y, ticks, stage, since;
    private FakePlayer player;
    private TileLoom loom;
    private TileVault vault;
    private TileLarder larder;
    private AdnNet net;
    private final List<AdnCraftSelfTest.Stage> stages = new ArrayList<>();

    private static void check(boolean ok, String what) {
        SelfTest.check(ok, what);
    }

    private void stage(String name, int most, AdnCraftSelfTest.Step go, AdnCraftSelfTest.Ready ready, AdnCraftSelfTest.Step check) {
        stages.add(new AdnCraftSelfTest.Stage(name, most, go, ready, check));
    }

    private static final ItemStack STONE = new ItemStack(Blocks.stone), IRON = new ItemStack(Items.iron_ingot), PEARL = new ItemStack(Items.ender_pearl);

    private static ItemStack of(ItemStack s, int n) {
        ItemStack c = s.copy();
        c.stackSize = n;
        return c;
    }

    private static FluidStack water(int n) {
        return new FluidStack(FluidRegistry.WATER, n);
    }

    private static boolean is(ItemStack s, ItemStack what, int n) {
        return s != null && s.isItemEqual(what) && s.stackSize == n;
    }

    public void start() {
        keep();
        y = world.getHeightValue(bx + 8, bz + 8) + 8;
        player = new FakePlayer(world, new GameProfile(OWNER, "LarderTester"));
        player.setPosition(bx + 8.5, y + 1, bz + 24.5);
        try {
            vault = (TileVault) AdnCraftSelfTest.adn(world, bx, y, bz, BlockAdn.VAULT);
            loom = (TileLoom) AdnCraftSelfTest.adn(world, bx + 1, y, bz, BlockAdn.LOOM);
            vault.inventory.setInventorySlotContents(0, AdnSelfTest.folio(4));
            net = loom.net();
            larder = larder(bx + 4, y, bz + 4);
            shelves();
            broken();
            magnet();
            refill();
            cost();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnlarder self-test", t);
            check(false, "it ran: " + t);
            finish();
            return;
        }
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    private TileLarder larder(int x, int yy, int z) {
        TileLarder t = (TileLarder) AdnCraftSelfTest.adn(world, x, yy, z, BlockAdn.LARDER);
        AdnNets.join(t);
        return t;
    }

    private void keep() {
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 3, (bz >> 4) + 4);
    }

    @SubscribeEvent(priority = cpw.mods.fml.common.eventhandler.EventPriority.LOWEST)
    public void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        keep();
        if (++ticks < 20) return;
        if (stage >= stages.size()) {
            FMLCommonHandler.instance()
                .bus()
                .unregister(this);
            finish();
            return;
        }
        AdnCraftSelfTest.Stage s = stages.get(stage);
        try {
            if (since == 0) s.go.run();
            since++;
            boolean yet = s.ready.yet();
            if (!yet && since < s.most) return;
            SelfTest.log("adnlarder: " + s.name + (yet ? " took " : " not ready after ") + since + " ticks");
            s.check.run();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnlarder self-test: " + s.name, t);
            check(false, s.name + ": " + t);
        }
        stage++;
        since = 0;
    }

    // ---- shelves ------------------------------------------------------------------------------------------------------------

    private boolean quiet() {
        return AdnNets.waiting(larder) == Long.MAX_VALUE;
    }

    private int chest(int x, int yy, int z) {
        IInventory c = (IInventory) world.getTileEntity(x, yy, z);
        int n = 0;
        for (int i = 0; i < c.getSizeInventory(); i++) if (c.getStackInSlot(i) != null && c.getStackInSlot(i)
            .isItemEqual(STONE)) n += c.getStackInSlot(i).stackSize;
        return n;
    }

    private void shelves() {
        stage("shelves fill", 40, () -> {
            net.insert(STONE, 1000, false);
            net.insert(IRON, 5, false);
            net.insert(water(1), 40_000, false);
            larder.pick(0, AdnKey.of(STONE));
            larder.pick(3, AdnKey.of(IRON));
            larder.keep(3, 10);
            larder.pick(5, AdnKey.of(water(1)));
            larder.pick(8, AdnKey.of(PEARL));
            larder.keep(8, 400);
        }, () -> since > 6 && quiet(), () -> {
            check(is(larder.getStackInSlot(1), STONE, 64) && net.amount(STONE) == 936 && larder.tank[5].amount == 16_000 && net.amount(water(1)) == 24_000,
                "a shelf holds 64 stone and one 16 buckets of water, which left the network");
            check(is(larder.getStackInSlot(4), IRON, 5) && net.amount(IRON) == 0 && larder.keep[8] == PEARL.getMaxStackSize() && quiet(), "short of iron it holds the 5 there are, and asks nobody; a shelf is for a stack at most, of pearls " + larder.keep[8]);
        });
        stage("the network gets iron", 40, () -> net.insert(IRON, 100, false), () -> is(larder.held[3], IRON, 10), () -> check(is(larder.held[3], IRON, 10) && net.amount(IRON) == 95, "the moment iron comes in, the shelf is filled to its 10"));
        stage("a hopper below", 500, () -> {
            larder.pick(3, null);
            larder.pick(5, null);
            larder.pick(8, null);
            world.setBlock(bx + 4, y - 1, bz + 4, Blocks.hopper, 0, 3);
            world.setBlock(bx + 4, y - 2, bz + 4, Blocks.chest, 0, 3);
        }, () -> chest(bx + 4, y - 2, bz + 4) >= 40, () -> {
            check(net.amount(IRON) == 105 && net.amount(water(1)) == 40_000 && larder.held[3] == null && larder.tank[5] == null, "cleared, a shelf gives back what it held");
            int in = chest(bx + 4, y - 2, bz + 4) + chest(bx + 4, y - 1, bz + 4);
            check(in >= 40 && in + larder.held[0].stackSize + net.amount(STONE) == 1000 && larder.held[0].stackSize >= 63, "a hopper takes stone from it into a chest, the shelf stays full, and not one is lost or made: " + in);
        });
        stage("a hopper that is full", 60, () -> {
            IInventory c = (IInventory) world.getTileEntity(bx + 4, y - 2, bz + 4), h = (IInventory) world.getTileEntity(bx + 4, y - 1, bz + 4);
            for (int i = 0; i < c.getSizeInventory(); i++) c.setInventorySlotContents(i, new ItemStack(Blocks.dirt, 64));
            for (int i = 0; i < h.getSizeInventory(); i++) h.setInventorySlotContents(i, new ItemStack(Items.stick, 63)); // room, but not for stone: it takes, and puts back
            net.take(STONE, 5000, false);
            larder.held[0] = null;
            net.insert(STONE, 500, false);
        }, () -> since > 50, () -> check(larder.held[0].stackSize + net.amount(STONE) == 500, "a hopper without room takes a stone and puts it back all the time: none is lost or made"));
        stage("quick takers", 60, () -> {
            world.setBlock(bx + 4, y - 1, bz + 4, Blocks.air, 0, 3);
            world.setBlock(bx + 4, y - 2, bz + 4, Blocks.air, 0, 3);
            got = 0;
        }, () -> {
            ItemStack s = since % 3 == 0 ? larder.getStackInSlot(1) : null;
            if (s != null && since % 2 == 0) { // some mods take from the stack itself
                got += s.stackSize;
                s.stackSize = 0;
                larder.getStackInSlot(1);
            } else if (s != null) got += larder.decrStackSize(1, 64).stackSize;
            return got >= 500 && quiet();
        }, () -> check(got == 500 && net.amount(STONE) == 0 && larder.held[0] == null && quiet(), "a pipe that takes all it sees gets the 500, a stack each time: " + got));
        stage("in and out as a tank", 40, () -> {
            larder.pick(0, null);
            larder.pick(2, AdnKey.of(water(1)));
            larder.keep(2, 1_000_000);
        }, () -> larder.tank[2] != null && larder.tank[2].amount == 40_000, () -> {
            check(larder.keep[2] == 64_000 && net.amount(water(1)) == 0, "a shelf keeps up to 64 buckets of a fluid");
            FluidStack a = larder.drain(ForgeDirection.UP, 1500, false), b = larder.drain(ForgeDirection.UP, 1500, true), c = larder.drain(ForgeDirection.UP, water(500), true),
                none = larder.drain(ForgeDirection.UP, new FluidStack(FluidRegistry.LAVA, 500), true);
            check(a.amount == 1500 && b.amount == 1500 && c.amount == 500 && none == null && larder.tank[2].amount == 38_000, "it is drained by name and without one, and only looking takes nothing");
            FluidTankInfo[] t = larder.getTankInfo(ForgeDirection.UP);
            check(t.length == 2 && t[0].fluid.amount == 38_000 && t[0].capacity == 64_000 && t[1].fluid == null, "pipes see one tank for the shelf and an empty one");
            check(larder.fill(ForgeDirection.UP, water(3000), true) == 3000 && larder.isItemValidForSlot(0, IRON) && !larder.isItemValidForSlot(1, IRON) && !larder.canExtractItem(0, IRON, 0), "what is put into it goes the other way");
            larder.setInventorySlotContents(0, of(IRON, 7));
            check(net.amount(IRON) == 112 && larder.getStackInSlot(0) == null, "items too: 7 iron are in the network");
        });
        stage("asked for from its menu", 40, () -> {
            AdnMenu m = (AdnMenu) AdnMenu.server(player(), world, larder.xCoord, larder.yCoord, larder.zCoord);
            menu = m;
            player.setPosition(larder.xCoord + 1.5, larder.yCoord, larder.zCoord + .5);
            player.inventory.setItemStack(new ItemStack(Items.water_bucket));
            m.apply(player, AdnMenu.SHELF, 6, 1, null, null);
            m.apply(player, AdnMenu.SHELF, 7, 0, null, null);
            m.apply(player, AdnMenu.KEEP, 7, 0, null, "2k");
            player.inventory.setItemStack(of(IRON, 3));
            m.apply(player, AdnMenu.SHELF, 1, 0, null, null);
            m.apply(player, AdnMenu.KEEP, 1, 0, null, "12");
            m.apply(player, AdnMenu.SHELF, 2, 2, null, null);
            player.inventory.setItemStack(null);
            m.apply(player, AdnMenu.SHELF, 1, 0, null, null); // an empty hand changes nothing
        }, () -> larder.tank[2] == null && larder.held[1] != null && larder.tank[7] != null, () -> {
            check(larder.want[6] != null && larder.want[6].kind == AdnKey.ITEM && larder.want[7].kind == AdnKey.FLUID && larder.keep[7] == 2000 && is(larder.held[1], IRON, 12) && larder.want[2] == null,
                "its menu sets a bucket or the water in it, how many, and clears a shelf");
            NBTTagCompound s = larder.state();
            check(s.getTagList("Shelves", 10)
                .tagCount() == 9 && s.getTagList("Shelves", 10)
                    .getCompoundTagAt(1)
                    .getLong("Net") == 100, "and shows what the network has");
            player.setPosition(bx + 8.5, y + 1, bz + 24.5);
        });
    }

    private AdnMenu menu;
    private long got;

    private FakePlayer player() {
        return player;
    }

    // ---- broken, renamed, read back -----------------------------------------------------------------------------------------------

    private List<EntityItem> lying(double x, double yy, double z, double r) {
        List<EntityItem> out = new ArrayList<>();
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(x - r, yy - r, z - r, x + r, yy + r, z + r))) if (!((Entity) o).isDead) out.add((EntityItem) o);
        return out;
    }

    private ItemStack block;

    private void broken() {
        stage("broken", 10, () -> {
            NBTTagCompound t = new NBTTagCompound();
            larder.writeToNBT(t);
            for (EntityItem e : lying(bx + 8, y, bz + 8, 30)) e.setDead(); // what the chest and the hopper held
            TileLarder r = new TileLarder();
            r.readFromNBT(t);
            check(is(r.held[1], IRON, 12) && r.keep[1] == 12 && r.tank[7].amount == 2000 && r.want[6].equals(larder.want[6]), "written and read, its shelves are as they were");
            world.setBlockToAir(larder.xCoord, larder.yCoord, larder.zCoord);
        }, () -> since > 4, () -> {
            List<EntityItem> l = lying(larder.xCoord + .5, larder.yCoord, larder.zCoord + .5, 4);
            block = l.size() == 1 ? l.get(0)
                .getEntityItem() : null;
            for (EntityItem e : l) e.setDead();
            check(net.amount(IRON) == 112 && net.amount(water(1)) == 41_000, "broken, what lay on its shelves is in the network again");
            check(block != null && block.getItemDamage() == BlockAdn.LARDER && block.getTagCompound()
                .getTagList("Shelves", 10)
                .tagCount() == 3, "and its item remembers what they are for");
        });
        stage("set down again", 40, () -> {
            larder = larder(bx + 4, y, bz + 4);
            larder.shelves(block.getTagCompound()
                .getTagList("Shelves", 10));
            larder.moved();
        }, () -> larder.held[1] != null && larder.tank[7] != null, () -> check(is(larder.held[1], IRON, 12) && larder.tank[7].amount == 2000 && net.amount(IRON) == 100, "set down again, they are filled again"));
        stage("without a Loom", 60, () -> {
            world.setBlockToAir(loom.xCoord, loom.yCoord, loom.zCoord);
            larder.decrStackSize(2, 5);
        }, () -> since > 10, () -> {
            check(!net.on() && is(larder.held[1], IRON, 7) && !larder.on && quiet(), "without a Loom it gives what it has, and waits");
            world.setBlockToAir(larder.xCoord, larder.yCoord, larder.zCoord);
            List<EntityItem> l = lying(larder.xCoord + .5, larder.yCoord, larder.zCoord + .5, 4);
            int iron = 0;
            long mb = 0;
            for (EntityItem e : l) {
                if (e.getEntityItem()
                    .isItemEqual(IRON)) iron += e.getEntityItem().stackSize;
                else for (int i = 0; i < 3; i++) mb += e.getEntityItem()
                    .getTagCompound()
                    .getTagList("Shelves", 10)
                    .getCompoundTagAt(i)
                    .getCompoundTag("Tank")
                    .getInteger("Amount");
                e.setDead();
            }
            check(iron == 7 && mb == 2000, "broken then, the 7 iron drop and its item keeps the 2 buckets");
            loom = (TileLoom) AdnCraftSelfTest.adn(world, bx + 1, y, bz, BlockAdn.LOOM);
            AdnTankSelfTest.emptyAll(net);
        });
    }

    // ---- the magnet --------------------------------------------------------------------------------------------------------------

    private EntityItem lay(ItemStack s, double dx, double dy, double dz) {
        EntityItem e = new EntityItem(world, player.posX + dx, player.posY + dy, player.posZ + dz, s);
        e.motionX = e.motionY = e.motionZ = 0;
        e.delayBeforeCanPickup = 0;
        world.spawnEntityInWorld(e);
        return e;
    }

    private ItemStack glass;

    private void magnet() {
        stage("the magnet", 10, () -> {
            for (EntityItem e : lying(player.posX, player.posY, player.posZ, 20)) e.setDead();
            java.util.Arrays.fill(player.inventory.mainInventory, null);
            glass = new ItemStack(ModBlocks.farGlass);
            player.inventory.mainInventory[9] = glass;
            EntityItem near = lay(of(STONE, 40), 1, 0, 1), far = lay(of(IRON, 30), 15, 0, -15), away = lay(of(IRON, 3), 18, 0, 0), young = lay(of(IRON, 4), 2, 0, 0), held = lay(of(IRON, 5), 0, 0, 3);
            young.delayBeforeCanPickup = 40;
            held.getEntityData()
                .setBoolean("PreventRemoteMovement", true);
            player.ticksExisted = 5;
            FarHand.carried(glass, world, player);
            check(!near.isDead && net.amount(STONE) == 0, "a new Far Glass has its magnet off");
            FarHand.toggle(player);
            check(FarHand.magnet(glass) == FarHand.NET_BAG, "its key switches it on");
            player.setSneaking(true);
            FarHand.carried(glass, world, player);
            boolean rests = !near.isDead;
            player.setSneaking(false);
            player.ticksExisted = 6;
            FarHand.carried(glass, world, player);
            rests &= !near.isDead;
            player.ticksExisted = 10;
            FarHand.carried(glass, world, player);
            check(rests && near.isDead && far.isDead && net.amount(STONE) == 40 && net.amount(IRON) == 30, "it takes what lies within 16 blocks into the network, and rests while its holder sneaks");
            check(!away.isDead && !young.isDead && !held.isDead, "not what lies farther, was thrown just now, or another mod holds there");
            for (EntityItem e : new EntityItem[] { away, young, held }) e.setDead();
            FarHand.filter(glass, 2, IRON);
            near = lay(of(STONE, 10), 1, 0, 1);
            far = lay(of(IRON, 10), 1, 0, 2);
            FarHand.pull(glass, world, player);
            boolean only = far.isDead && !near.isDead;
            FarHand.tag(glass)
                .setBoolean(FarHand.EXCEPT, true);
            far = lay(of(IRON, 10), 1, 0, 2);
            FarHand.pull(glass, world, player);
            check(only && near.isDead && !far.isDead && net.amount(STONE) == 50 && net.amount(IRON) == 40, "its filter: only these, or all but these");
            far.setDead();
            FarHand.filter(glass, 2, null);
            FarHand.magnet(glass, FarHand.BAG);
            near = lay(of(STONE, 10), 1, 0, 1);
            FarHand.pull(glass, world, player);
            check(near.isDead && is(player.inventory.mainInventory[0], STONE, 10) && net.amount(STONE) == 50, "or into the bag");
            player.inventory.mainInventory[0] = null;
            // No room in the network
            for (int i = 0; i < TileVault.SIZE; i++) if (vault.slots[i] != null) spare = vault.slots[i];
            vault.inventory.setInventorySlotContents(0, null);
            FarHand.magnet(glass, FarHand.NET);
            near = lay(of(STONE, 10), 1, 0, 1);
            FarHand.pull(glass, world, player);
            boolean left = !near.isDead && near.getEntityItem().stackSize == 10 && player.inventory.mainInventory[0] == null;
            FarHand.magnet(glass, FarHand.NET_BAG);
            FarHand.pull(glass, world, player);
            check(left && near.isDead && is(player.inventory.mainInventory[0], STONE, 10), "with no room in the network it stays there, or goes into the bag, as set");
            for (int i = 0; i < 36; i++) if (i != 9) player.inventory.mainInventory[i] = new ItemStack(Blocks.dirt, 64);
            player.inventory.mainInventory[0] = of(STONE, 60);
            near = lay(of(STONE, 10), 1, 0, 1);
            FarHand.pull(glass, world, player);
            check(!near.isDead && near.getEntityItem().stackSize == 6 && player.inventory.mainInventory[0].stackSize == 64, "a bag with room for 4 of 10 gets 4, and 6 stay");
            near.setDead();
            java.util.Arrays.fill(player.inventory.mainInventory, null);
            player.inventory.mainInventory[9] = glass;
            vault.inventory.setInventorySlotContents(0, spare);
            EntityXPOrb orb = new EntityXPOrb(world, player.posX + 5, player.posY, player.posZ, 17);
            orb.field_70532_c = 0;
            world.spawnEntityInWorld(orb);
            int xp = player.experienceTotal;
            FarHand.pull(glass, world, player);
            check(orb.isDead && player.experienceTotal == xp + 17 && net.amount(STONE) == 50, "experience comes too, once");
            FarHand.toggle(player);
            check(FarHand.magnet(glass) == FarHand.OFF, "and its key switches it off");
            FarMenu m = FarMenu.open(player, 9);
            player.inventory.setItemStack(of(PEARL, 1));
            m.apply(player, FarMenu.FILTER, 4, 0, null, null);
            player.inventory.setItemStack(null);
            m.apply(player, FarMenu.SET, FarHand.NET, 3, null, null);
            ItemStack back = ItemStack.loadItemStackFromNBT(glass.writeToNBT(new NBTTagCompound()));
            check(FarHand.magnet(back) == FarHand.NET && FarHand.filter(back)[4].isItemEqual(PEARL) && FarHand.tag(back)
                .getBoolean(FarHand.REFILL) && FarHand.tag(back)
                    .getBoolean(FarHand.EXCEPT) && ItemFarGlass.net(back)
                        .equals("Main"), "its menu sets it all, and the item keeps it");
            check(m.slotClick(0, 0, 0, player) == null && player.inventory.mainInventory[9] == glass && FarMenu.open(player, 3) == null, "it can't be moved while that menu is open");
            FarHand.magnet(glass, FarHand.OFF);
        }, () -> true, () -> {});
    }

    private ItemStack spare;

    // ---- the hand ------------------------------------------------------------------------------------------------------------------

    private void refill() {
        stage("setting blocks", 20, () -> {
            net.insert(STONE, 50, false); // 100 now
            player.inventory.currentItem = 0;
            player.inventory.mainInventory[0] = of(STONE, 3);
            world.setBlock(bx + 8, y - 1, bz + 20, Blocks.dirt);
            FarHand.tag(glass)
                .setBoolean(FarHand.REFILL, false);
            place(0);
        }, () -> since > 2, () -> {
            check(world.getBlock(bx + 8, y, bz + 20) == Blocks.stone && is(player.inventory.mainInventory[0], STONE, 2) && net.amount(STONE) == 100, "set down a stone: off, the hand has one less");
            FarHand.tag(glass)
                .setBoolean(FarHand.REFILL, true);
        });
        stage("setting more", 20, () -> place(1), () -> since > 2,
            () -> check(is(player.inventory.mainInventory[0], STONE, 64) && net.amount(STONE) == 37, "on, the stack in the hand is full again: 63 left the network"));
        stage("the last one", 20, () -> {
            player.inventory.mainInventory[0] = of(STONE, 1);
            place(2);
            if (player.inventory.mainInventory[0] != null && player.inventory.mainInventory[0].stackSize <= 0) player.inventory.mainInventory[0] = null; // as the game does
        }, () -> since > 2, () -> check(is(player.inventory.mainInventory[0], STONE, 37) && net.amount(STONE) == 0, "the last one used up, the hand gets the 37 there are"));
        stage("another thing in the hand", 20, () -> {
            net.insert(STONE, 100, false);
            place(3);
            player.inventory.mainInventory[0] = of(IRON, 1);
        }, () -> since > 2, () -> {
            check(is(player.inventory.mainInventory[0], IRON, 1) && net.amount(STONE) == 100, "changed for something else in that moment, it is left alone");
            player.inventory.mainInventory[0] = null;
            for (int i = -1; i < 5; i++) world.setBlockToAir(bx + 8, y + i, bz + 20);
        });
    }

    private void place(int up) {
        ItemStack s = player.inventory.mainInventory[0];
        s.tryPlaceItemIntoWorld(player, world, bx + 8, y - 1 + up, bz + 20, 1, .5F, 1, .5F);
    }

    // ---- what it costs ----------------------------------------------------------------------------------------------------------------

    private static final int ROWS = 8, EACH = 7, MANY = ROWS * EACH;
    private final List<TileLarder> many = new ArrayList<>();

    private void cost() {
        stage(MANY + " Larders and as many interfaces", 260, () -> {
            AdnTankSelfTest.emptyAll(net);
            net.insert(STONE, 100_000_000, false);
            for (int i = 0; i < MANY; i++) {
                TileLarder t = larder(bx + 14 + i % EACH, y, bz + 4 + i / EACH * 2);
                for (int k = 0; k < 9; k++) t.pick(k, AdnKey.of(STONE));
                many.add(t);
            }
            if (Loader.isModLoaded("appliedenergistics2")) Ae.build(world, bx + 2, y + 4, bz + 4);
        }, () -> since > 200, () -> {
            AdnNets nets = new AdnNets();
            TickEvent.ServerTickEvent end = new TickEvent.ServerTickEvent(TickEvent.Phase.END);
            boolean full = true;
            for (TileLarder t : many) for (ItemStack s : t.held) full &= is(s, STONE, 64);
            check(full, MANY * 9 + " shelves are full");
            for (int i = 0; i < 100; i++) nets.onServerTick(end);
            double idle = AdnPerfTest.time(2000, () -> {
                for (int i = 0; i < 2000; i++) nets.onServerTick(end);
            });
            long[] moved = new long[2];
            double busy = AdnPerfTest.time(200, () -> {
                for (int i = 0; i < 200; i++) {
                    for (TileLarder t : many) if (t.decrStackSize(1 + i % 9, 64) != null) moved[0]++;
                    nets.onServerTick(end);
                }
            });
            double each = busy / MANY;
            SelfTest.log(String.format("adnlarder: %d Larders idle %,.0f ns a tick; a stack taken from each every tick %.1f µs (%,.0f ns a stack, %,d stacks)", MANY, idle, busy / 1000, each, moved[0]));
            check(moved[0] == 9L * 200 * MANY, "a stack from every Larder in every tick, and none finds its shelf empty: " + moved[0]);
            check(idle < 1000, String.format("%d Larders with full shelves cost %,.0f ns a tick", MANY, idle));
            if (Loader.isModLoaded("appliedenergistics2")) Ae.compare(world, bx + 2, y + 4, bz + 4, idle, busy, moved);
            // The magnet, with 100 creatures' worth of other things round it and nothing it wants
            FarHand.magnet(glass, FarHand.NET);
            FarHand.tag(glass)
                .setBoolean(FarHand.EXCEPT, false);
            for (int i = 0; i < 9; i++) FarHand.filter(glass, i, null);
            for (EntityItem e : lying(player.posX, player.posY, player.posZ, 20)) e.setDead();
            // In turn, so that whatever else the computer does meets both alike
            int rounds = 41;
            double[] ours = new double[rounds], cards = new double[rounds];
            for (int r = -10; r < rounds; r++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < 1000; i++) FarHand.pull(glass, world, player);
                long t1 = System.nanoTime();
                for (int i = 0; i < 1000; i++) { // what their card looks at each time: items, then experience
                    around(world, EntityItem.class);
                    around(world, EntityXPOrb.class);
                }
                long t2 = System.nanoTime();
                if (r < 0) continue; // warming up
                ours[r] = (t1 - t0) / 1000D;
                cards[r] = (t2 - t1) / 1000D;
            }
            java.util.Arrays.sort(ours);
            java.util.Arrays.sort(cards);
            double off, on = ours[rounds / 2], theirs = cards[rounds / 2];
            FarHand.magnet(glass, FarHand.OFF);
            player.ticksExisted = 5;
            off = AdnPerfTest.time(20_000, () -> {
                for (int i = 0; i < 20_000; i++) FarHand.carried(glass, world, player);
            });
            SelfTest.log(String.format("adnlarder: the magnet with nothing there: a look %,.0f ns, that is %,.0f ns a tick; switched off %.0f ns; AE2's cards' search %,.0f ns a look", on, on / FarHand.EVERY, off, theirs));
            check(off < 200 && on < theirs * 1.2 && on / FarHand.EVERY < 3000, String.format("the magnet costs %,.0f ns a tick, a look %,.0f ns beside %,.0f ns for AE2's cards' search; off %.0f ns", on / FarHand.EVERY, on, theirs, off));
        });
    }

    private List<?> around(World w, Class<?> c) {
        int x = (int) player.posX, yy = (int) player.posY, z = (int) player.posZ;
        return w.getEntitiesWithinAABB(c, AxisAlignedBB.getBoundingBox(x - 16, yy - 16, z - 16, x + 16, yy + 16, z + 16));
    }

    /** AE2 itself (loaded only when it is there): eight networks with seven interfaces each, that keep nine stacks of stone. */
    private static final class Ae {

        static void build(World w, int x, int y, int z) throws Exception {
            for (int r = 0; r < ROWS; r++) {
                AdnCraftSelfTest.Ae.small(w, x, y, z + 2 * r, EACH);
                for (int i = 0; i < EACH; i++) {
                    IInventory c = ((appeng.helpers.IInterfaceHost) w.getTileEntity(x + 2 + i, y, z + 2 * r)).getInterfaceDuality()
                        .getConfig();
                    for (int k = 0; k < 9; k++) c.setInventorySlotContents(k, of(STONE, 64));
                }
            }
        }

        static void compare(World w, int x, int y, int z, double idle, double busy, long[] moved) throws Exception {
            java.lang.reflect.Method update = Class.forName("appeng.me.Grid")
                .getMethod("update");
            update.setAccessible(true);
            List<appeng.api.networking.IGrid> grids = new ArrayList<>();
            List<IInventory> stores = new ArrayList<>();
            for (int r = 0; r < ROWS; r++) {
                appeng.api.networking.IGrid g = ((appeng.api.networking.IGridHost) w.getTileEntity(x, y, z + 2 * r)).getGridNode(ForgeDirection.UP)
                    .getGrid();
                grids.add(g);
                appeng.api.storage.data.IAEItemStack a = appeng.api.AEApi.instance()
                    .storage()
                    .createItemStack(STONE);
                a.setStackSize(50_000_000);
                ((appeng.api.networking.storage.IStorageGrid) g.getCache(appeng.api.networking.storage.IStorageGrid.class)).getItemInventory()
                    .injectItems(a, appeng.api.config.Actionable.MODULATE, new appeng.api.networking.security.BaseActionSource());
                for (int i = 0; i < EACH; i++) stores.add((IInventory) w.getTileEntity(x + 2 + i, y, z + 2 * r));
            }
            for (int i = 0; i < 400; i++) for (appeng.api.networking.IGrid g : grids) update.invoke(g);
            int first = first(stores.get(0));
            check(first >= 0, "AE2's interfaces have filled themselves too");
            if (first < 0) return;
            double quiet = AdnPerfTest.time(200, () -> {
                for (int i = 0; i < 200; i++) for (appeng.api.networking.IGrid g : grids) update.invoke(g);
            });
            double work = AdnPerfTest.time(200, () -> {
                for (int i = 0; i < 200; i++) {
                    for (IInventory s : stores) if (s.decrStackSize(first + i % 9, 64) != null) moved[1]++;
                    for (appeng.api.networking.IGrid g : grids) update.invoke(g);
                }
            });
            SelfTest.log(String.format("adnlarder: %d ME interfaces idle %,.0f ns a tick; the same taking %.1f µs, %,d stacks got", MANY, quiet, work / 1000, moved[1]));
            check(idle * 10 < quiet && busy / moved[0] * 2 < work / Math.max(1, moved[1]), String.format("beside %d ME interfaces: idle %,.0f ns a tick for their %,.0f; at work %.1f µs for %,d stacks, theirs %.1f µs for %,d", MANY, idle, quiet,
                busy / 1000, moved[0], work / 1000, moved[1]));
        }

        private static int first(IInventory s) {
            for (int i = 0; i < s.getSizeInventory(); i++) if (is(s.getStackInSlot(i), STONE, 64)) return i;
            return -1;
        }
    }

    private void finish() {
        try {
            if (net != null) AdnTankSelfTest.emptyAll(net);
            for (int x = bx - 2; x < bx + 24; x++) for (int z = bz - 2; z < bz + 30; z++) for (int yy = y - 3; yy < y + 8; yy++) {
                TileEntity te = world.getTileEntity(x, yy, z);
                if (te instanceof TileLarder) for (int i = 0; i < TileLarder.SHELVES; i++) ((TileLarder) te).held[i] = null;
                else if (te instanceof IInventory) for (int i = 0; i < ((IInventory) te).getSizeInventory(); i++) ((IInventory) te).setInventorySlotContents(i, null);
                if (te instanceof TileVault) for (int i = 0; i < TileVault.SIZE; i++) ((TileVault) te).inventory.setInventorySlotContents(i, null);
                if (!world.isAirBlock(x, yy, z)) world.setBlock(x, yy, z, Blocks.air, 0, 2);
            }
            for (EntityItem e : lying(bx + 10, y, bz + 12, 40)) e.setDead();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("adnlarder clean-up", t);
        }
        SelfTest.summary();
    }
}
