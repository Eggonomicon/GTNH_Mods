package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;

/**
 * {@code valiertweaks selftest barrelskins} (2.4.4): barrel and Barrel Controller skins ({@link BarrelSkin}).
 * <ul>
 * <li>Saving: a barrel's and a controller's skin come back from their saved tags and go to players' computers in the
 * block's packet; Classic writes nothing (saves from before 2.4.4 read the same); an unknown skin reads as
 * Classic.</li>
 * <li>The menus: Look steps forward and back round the list, the screen gets it, and nothing changes where a claim
 * protects the block.</li>
 * <li>Sneak + mouse wheel with a barrel in the hand: the whole stack steps on and back round the list (Classic takes
 * the tag off again), what a barrel item holds stays, and nothing else in the hand changes.</li>
 * <li>A real GregTech wrench, sneaking, through the click event: a skinned barrel linked to a channel comes off with
 * its skin and channel and, placed again, has both; one holding 300 diamonds keeps them and its skin; empty barrels
 * of one skin stack, of another skin don't, and a Classic one has no tag at all (it stacks with crafted ones).</li>
 * <li>A channel link and an upgrade leave the skin alone; broken by a player with an axe, a barrel drops in its
 * skin.</li>
 * <li>The controller: picked up with a wrench, broken by a player with a pickaxe, its drops and middle-click all give
 * it in its skin; placed again it has it.</li>
 * </ul>
 */
public final class BarrelSkinSelfTest {

    static final UUID OWNER = BarrelSelfTest.OWNER;

    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 16) << 4, bz = (SelfTest.CZ + 26) << 4; // no other step builds here
    int y;
    final String[] said = new String[1];
    FakePlayer player;
    final List<int[]> placed = new ArrayList<>();

    public void start() {
        for (int cx = -1; cx <= 1; cx++)
            for (int cz = -1; cz <= 1; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 2;
        player = new FakePlayer(world, new GameProfile(OWNER, "SkinTester")) {

            @Override
            public void addChatMessage(IChatComponent message) {
                said[0] = message.getUnformattedText();
            }
        };
        player.setPosition(bx + 8.5, y, bz + 8.5);
        try {
            saving();
            menus();
            wheel();
            wrench();
            keeps();
            controller();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] barrelskins threw", t);
            SelfTest.check(false, "barrelskins ran without an exception (" + t + ")");
        } finally {
            clear();
            SelfTest.summary();
        }
    }

    // ---- saving
    // -------------------------------------------------------------------------------------------------------

    void saving() {
        TileBarrel t = barrel(bx + 2, y, bz + 2, BarrelTier.BASIC);
        t.skin = BarrelSkin.GILDED;
        NBTTagCompound n = new NBTTagCompound();
        t.writeToNBT(n);
        TileBarrel back = new TileBarrel();
        back.readFromNBT(n);
        SelfTest.check(back.skin == BarrelSkin.GILDED, "a barrel saves and loads its skin (Gilded: " + back.skin + ")");
        NBTTagCompound sent = packetNbt(t.getDescriptionPacket());
        SelfTest.check(
            sent != null && sent.getByte(BarrelSkin.TAG) == BarrelSkin.GILDED,
            "players' computers get its skin in the block's packet (" + sent + ")");
        t.skin = BarrelSkin.CLASSIC;
        NBTTagCompound classic = new NBTTagCompound();
        t.writeToNBT(classic);
        back.skin = BarrelSkin.HULL;
        back.readFromNBT(classic);
        SelfTest.check(
            !classic.hasKey(BarrelSkin.TAG) && back.skin == BarrelSkin.CLASSIC,
            "a Classic barrel writes no skin, so saves from before 2.4.4 read the same");
        n.setByte(BarrelSkin.TAG, (byte) 99);
        back.readFromNBT(n);
        SelfTest.check(back.skin == BarrelSkin.CLASSIC, "an unknown skin (from a newer build) reads as Classic");

        TileBarrelController c = controller(bx + 4, y, bz + 2);
        c.skin = BarrelSkin.HULL;
        NBTTagCompound cn = new NBTTagCompound();
        c.writeToNBT(cn);
        TileBarrelController cback = new TileBarrelController();
        cback.readFromNBT(cn);
        NBTTagCompound csent = packetNbt(c.getDescriptionPacket());
        SelfTest.check(
            cback.skin == BarrelSkin.HULL && csent != null && csent.getByte(BarrelSkin.TAG) == BarrelSkin.HULL,
            "a controller saves, loads and sends its skin (Machine hull)");
    }

    // ---- the menus
    // ----------------------------------------------------------------------------------------------------

    void menus() {
        TileBarrel t = barrel(bx + 2, y, bz + 4, BarrelTier.BASIC);
        Object o = BarrelMenu.server(player, world, t.xCoord, t.yCoord, t.zCoord);
        SelfTest.check(o instanceof BarrelMenu, "the barrel's menu opens for its owner");
        if (!(o instanceof BarrelMenu)) return;
        BarrelMenu m = (BarrelMenu) o;
        m.apply(player, BarrelMenu.SKIN, 1, 0, null, null);
        int one = t.skin;
        m.apply(player, BarrelMenu.SKIN, 1, 0, null, null);
        int two = t.skin;
        m.apply(player, BarrelMenu.SKIN, -1, 0, null, null);
        m.apply(player, BarrelMenu.SKIN, -1, 0, null, null);
        m.apply(player, BarrelMenu.SKIN, -1, 0, null, null);
        SelfTest.check(
            one == BarrelSkin.DARK && two == BarrelSkin.HULL && t.skin == BarrelSkin.ARCANE,
            "Look steps to Dark oak, then Machine hull; back three, round to Arcane (" + one
                + ", "
                + two
                + ", "
                + t.skin
                + ")");
        BarrelMenu screen = BarrelMenu.client(player, world, t.xCoord, t.yCoord, t.zCoord);
        screen.receive(m.state(player));
        SelfTest.check(screen.skin == BarrelSkin.ARCANE, "the barrel's screen gets its skin");
        SelfTest.DenyBreaks guard = new SelfTest.DenyBreaks();
        MinecraftForge.EVENT_BUS.register(guard);
        Object refused;
        try {
            refused = BarrelMenu.server(player, world, t.xCoord, t.yCoord, t.zCoord);
            m.apply(player, BarrelMenu.SKIN, 1, 0, null, null);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(guard);
        }
        SelfTest.check(
            refused == null && t.skin == BarrelSkin.ARCANE,
            "where a claim protects a barrel, its menu doesn't open and Look does nothing");

        TileBarrelController c = controller(bx + 4, y, bz + 4);
        Object co = BarrelControllerMenu.server(player, world, c.xCoord, c.yCoord, c.zCoord);
        SelfTest.check(co instanceof BarrelControllerMenu, "the controller's menu opens for its owner");
        if (!(co instanceof BarrelControllerMenu)) return;
        BarrelControllerMenu cm = (BarrelControllerMenu) co;
        cm.apply(player, BarrelControllerMenu.SKIN, -1, 0, null, null);
        int first = c.skin;
        cm.apply(player, BarrelControllerMenu.SKIN, 1, 0, null, null);
        cm.apply(player, BarrelControllerMenu.SKIN, 1, 0, null, null);
        boolean fillAlone = !c.fillEmpty;
        BarrelControllerMenu cscreen = BarrelControllerMenu.client(player, world, c.xCoord, c.yCoord, c.zCoord);
        cscreen.receive(cm.state());
        SelfTest.check(
            first == BarrelSkin.ARCANE && c.skin == BarrelSkin.DARK && cscreen.skin == BarrelSkin.DARK && fillAlone,
            "the controller's Look goes back round to Arcane, then on to Dark oak; its screen gets it; Fill empty stays off");
        guard = new SelfTest.DenyBreaks();
        MinecraftForge.EVENT_BUS.register(guard);
        try {
            refused = BarrelControllerMenu.server(player, world, c.xCoord, c.yCoord, c.zCoord);
            cm.apply(player, BarrelControllerMenu.SKIN, 1, 0, null, null);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(guard);
        }
        SelfTest.check(
            refused == null && c.skin == BarrelSkin.DARK,
            "where a claim protects a controller, its menu doesn't open and Look does nothing");
    }

    // ---- sneak + mouse wheel in the hand
    // ------------------------------------------------------------------------------

    void wheel() {
        ItemStack stack = BarrelSkin.set(new ItemStack(ModBlocks.barrel, 5, BarrelTier.LV), BarrelSkin.SCIFI);
        hold(stack);
        boolean a = BarrelSkin.scrollHeld(player, 1);
        int next = BarrelSkin.of(player.getHeldItem());
        BarrelSkin.scrollHeld(player, 1);
        boolean bare = player.getHeldItem()
            .getTagCompound() == null;
        BarrelSkin.scrollHeld(player, -1);
        ItemStack after = player.getHeldItem();
        SelfTest.check(
            a && next == BarrelSkin.ARCANE && bare && BarrelSkin.of(after) == BarrelSkin.ARCANE && after.stackSize == 5,
            "sneak + wheel on 5 Sci-fi LV barrels in the hand: Arcane, round to Classic (no tag left), back to Arcane, all 5");
        ItemStack holding = new ItemStack(ModBlocks.barrel, 1, BarrelTier.BASIC);
        NBTTagCompound root = new NBTTagCompound(), tag = new NBTTagCompound();
        tag.setString("Channel", "selftest-held");
        root.setTag(BarrelClicks.ITEM_TAG, tag);
        holding.setTagCompound(root);
        hold(holding);
        BarrelSkin.scrollHeld(player, -1);
        NBTTagCompound kept = ItemBlockBarrel.tag(player.getHeldItem());
        hold(BarrelSkin.set(new ItemStack(ModBlocks.barrelController), BarrelSkin.CLASSIC));
        BarrelSkin.scrollHeld(player, 1);
        int ctrl = BarrelSkin.of(player.getHeldItem());
        hold(new ItemStack(Items.iron_ingot, 3));
        boolean other = BarrelSkin.scrollHeld(player, 1);
        SelfTest.check(
            BarrelSkin.of(holding) == BarrelSkin.ARCANE && kept != null
                && "selftest-held".equals(kept.getString("Channel"))
                && ctrl == BarrelSkin.DARK
                && !other
                && !player.getHeldItem()
                    .hasTagCompound(),
            "a barrel item that remembers a channel keeps it when its look changes; a controller in the hand changes too; iron ingots don't");
        hold(null);
    }

    // ---- a wrench
    // -----------------------------------------------------------------------------------------------------

    void wrench() {
        ItemStack wrench = gtWrench();
        if (wrench == null) {
            SelfTest.check(false, "made a GregTech steel wrench");
            return;
        }
        BarrelChannels d = BarrelChannels.get();
        String scope = "p:" + OWNER;
        // Linked: its skin is its own, and the link doesn't touch it.
        TileBarrel a = barrel(bx + 2, y, bz + 8, BarrelTier.BASIC), b = barrel(bx + 4, y, bz + 8, BarrelTier.BASIC);
        a.setSkin(BarrelSkin.DARK);
        a.store()
            .insert(new ItemStack(Items.iron_ingot), 500, false);
        String why = d == null ? "the channels aren't loaded" : d.join(a, scope, "selftest-skin");
        String why2 = d == null ? "the channels aren't loaded" : d.join(b, scope, "selftest-skin");
        SelfTest.check(
            why == null && why2 == null
                && a.skin == BarrelSkin.DARK
                && b.skin == BarrelSkin.CLASSIC
                && a.store() == b.store(),
            "linked to one channel, each barrel keeps its own skin (" + why + ", " + why2 + ")");
        player.setSneaking(true);
        hold(wrench);
        PlayerInteractEvent ev = click(a.xCoord, a.yCoord, a.zCoord);
        ItemStack item = take(Item.getItemFromBlock(ModBlocks.barrel));
        NBTTagCompound tag = item == null ? null : ItemBlockBarrel.tag(item);
        SelfTest.check(
            ev.isCanceled() && world.isAirBlock(a.xCoord, a.yCoord, a.zCoord)
                && item != null
                && BarrelSkin.of(item) == BarrelSkin.DARK
                && tag != null
                && "selftest-skin".equals(tag.getString("Channel")),
            "sneak-right-click with a GregTech wrench: the linked barrel comes off in Dark oak, remembering its channel ("
                + (item == null ? null : item.getTagCompound())
                + ")");
        if (item != null) {
            TileBarrel again = placeItem(item, a.xCoord, a.yCoord, a.zCoord);
            SelfTest.check(
                again != null && again.skin == BarrelSkin.DARK
                    && "selftest-skin".equals(again.channel())
                    && again.store() == b.store()
                    && b.store()
                        .count() == 500,
                "placed again, it is Dark oak and back on its channel with the 500 ingots");
        }
        // Holding items, not linked.
        TileBarrel c = barrel(bx + 6, y, bz + 8, BarrelTier.BASIC);
        c.setSkin(BarrelSkin.GILDED);
        c.store()
            .insert(new ItemStack(Items.diamond), 300, false);
        hold(wrench);
        click(c.xCoord, c.yCoord, c.zCoord);
        item = take(Item.getItemFromBlock(ModBlocks.barrel));
        SelfTest.check(
            item != null && BarrelSkin.of(item) == BarrelSkin.GILDED && item.getMaxStackSize() == 1,
            "a Gilded barrel holding 300 diamonds comes off Gilded, one to a stack");
        if (item != null) {
            TileBarrel again = placeItem(item, c.xCoord, c.yCoord, c.zCoord);
            SelfTest.check(
                again != null && again.skin == BarrelSkin.GILDED
                    && again.store()
                        .count() == 300,
                "placed again, it is Gilded with its 300 diamonds");
        }
        // Empty ones: one skin stacks, two skins don't, Classic has no tag.
        ItemStack[] empty = new ItemStack[3];
        int[] skins = { BarrelSkin.SCIFI, BarrelSkin.SCIFI, BarrelSkin.CLASSIC };
        for (int i = 0; i < 3; i++) {
            TileBarrel e = barrel(bx + 2 + 2 * i, y, bz + 10, BarrelTier.BASIC);
            e.setSkin(skins[i]);
            hold(wrench);
            click(e.xCoord, e.yCoord, e.zCoord);
            empty[i] = take(Item.getItemFromBlock(ModBlocks.barrel));
        }
        boolean got = empty[0] != null && empty[1] != null && empty[2] != null;
        SelfTest.check(
            got && ItemStack.areItemStackTagsEqual(empty[0], empty[1])
                && empty[0].getMaxStackSize() == 64
                && !ItemStack.areItemStackTagsEqual(empty[0], empty[2])
                && empty[2].getTagCompound() == null,
            "empty Sci-fi barrels stack (64) but not with a Classic one, which has no tag (stacks with crafted ones)");
        player.setSneaking(false);
        hold(null);
    }

    // ---- what leaves it alone
    // -----------------------------------------------------------------------------------------

    void keeps() {
        TileBarrel t = barrel(bx + 2, y, bz + 12, BarrelTier.BASIC);
        t.setSkin(BarrelSkin.HULL);
        t.store()
            .insert(new ItemStack(Items.iron_ingot), 100, false);
        hold(new ItemStack(ModBlocks.barrelUpgrade, 1, BarrelTier.LV));
        BarrelClicks.rightClick(player, t);
        TileEntity te = world.getTileEntity(t.xCoord, t.yCoord, t.zCoord);
        SelfTest.check(
            te == t && t.tier == BarrelTier.LV
                && t.skin == BarrelSkin.HULL
                && t.store()
                    .count() == 100,
            "an LV upgrade in place keeps its skin (Machine hull) and its 100 ingots");
        // Broken by a player with an axe (not a wrench): it drops as its item, in its skin.
        TileBarrel u = barrel(bx + 4, y, bz + 12, BarrelTier.BASIC);
        u.setSkin(BarrelSkin.DARK);
        int[] at = { u.xCoord, u.yCoord, u.zCoord };
        killItems(at);
        hold(new ItemStack(Items.iron_axe));
        boolean broke = player.theItemInWorldManager.tryHarvestBlock(at[0], at[1], at[2]);
        ItemStack drop = dropped(at, ModBlocks.barrel);
        SelfTest.check(
            broke && world.isAirBlock(at[0], at[1], at[2]) && drop != null && BarrelSkin.of(drop) == BarrelSkin.DARK,
            "broken by a player with an axe, a Dark oak barrel drops in Dark oak");
        killItems(at);
        hold(null);
    }

    // ---- the controller
    // -----------------------------------------------------------------------------------------------

    void controller() {
        TileBarrelController c = controller(bx + 2, y, bz + 14);
        c.setSkin(BarrelSkin.GILDED);
        ItemStack pick = ModBlocks.barrelController.getPickBlock(null, world, c.xCoord, c.yCoord, c.zCoord);
        List<ItemStack> drops = ModBlocks.barrelController.getDrops(world, c.xCoord, c.yCoord, c.zCoord, 0, 0);
        SelfTest.check(
            pick != null && BarrelSkin.of(pick) == BarrelSkin.GILDED
                && drops.size() == 1
                && BarrelSkin.of(drops.get(0)) == BarrelSkin.GILDED
                && drops.get(0)
                    .getItem() == Item.getItemFromBlock(ModBlocks.barrelController),
            "a Gilded controller's middle-click and drops are a Gilded controller");
        ItemStack wrench = gtWrench();
        if (wrench != null) {
            player.setSneaking(true);
            hold(wrench);
            PlayerInteractEvent ev = click(c.xCoord, c.yCoord, c.zCoord);
            ItemStack item = take(Item.getItemFromBlock(ModBlocks.barrelController));
            SelfTest.check(
                ev.isCanceled() && world.isAirBlock(c.xCoord, c.yCoord, c.zCoord)
                    && item != null
                    && BarrelSkin.of(item) == BarrelSkin.GILDED,
                "sneak-right-click with a GregTech wrench picks the controller up, Gilded (2.4.4)");
            player.setSneaking(false);
            if (item != null) {
                ((net.minecraft.item.ItemBlock) item.getItem())
                    .placeBlockAt(item, player, world, c.xCoord, c.yCoord, c.zCoord, 1, 0.5F, 1F, 0.5F, 0);
                TileEntity te = world.getTileEntity(c.xCoord, c.yCoord, c.zCoord);
                SelfTest.check(
                    te instanceof TileBarrelController && ((TileBarrelController) te).skin == BarrelSkin.GILDED,
                    "placed again, the controller is Gilded");
            }
        }
        // Broken by a player with a pickaxe: it drops in its skin (the block waits for its drops).
        TileBarrelController h = controller(bx + 6, y, bz + 14);
        h.setSkin(BarrelSkin.HULL);
        int[] at = { h.xCoord, h.yCoord, h.zCoord };
        killItems(at);
        hold(new ItemStack(Items.iron_pickaxe));
        boolean broke = player.theItemInWorldManager.tryHarvestBlock(at[0], at[1], at[2]);
        ItemStack drop = dropped(at, ModBlocks.barrelController);
        SelfTest.check(
            broke && world.isAirBlock(at[0], at[1], at[2]) && drop != null && BarrelSkin.of(drop) == BarrelSkin.HULL,
            "broken by a player with a pickaxe, a Machine hull controller drops in Machine hull, and is gone");
        killItems(at);
        hold(null);
    }

    // ---- helpers
    // ------------------------------------------------------------------------------------------------------

    TileBarrel barrel(int x, int yy, int z, int tier) {
        world.setBlock(x, yy, z, ModBlocks.barrel, tier, 3);
        TileBarrel t = (TileBarrel) world.getTileEntity(x, yy, z);
        t.tier = tier;
        t.owner = OWNER;
        t.store();
        placed.add(new int[] { x, yy, z });
        return t;
    }

    TileBarrelController controller(int x, int yy, int z) {
        world.setBlock(x, yy, z, ModBlocks.barrelController, 0, 3);
        placed.add(new int[] { x, yy, z });
        return (TileBarrelController) world.getTileEntity(x, yy, z);
    }

    TileBarrel placeItem(ItemStack item, int x, int yy, int z) {
        ((ItemBlockBarrel) item.getItem())
            .placeBlockAt(item, player, world, x, yy, z, 1, 0.5F, 1F, 0.5F, item.getItemDamage());
        TileEntity te = world.getTileEntity(x, yy, z);
        return te instanceof TileBarrel ? (TileBarrel) te : null;
    }

    PlayerInteractEvent click(int x, int yy, int z) {
        return ForgeEventFactory
            .onPlayerInteract(player, PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, x, yy, z, 1, world);
    }

    void hold(ItemStack s) {
        player.inventory.currentItem = 0;
        player.inventory.setInventorySlotContents(0, s);
    }

    /** Takes the first stack of this item out of the player's inventory. */
    ItemStack take(Item item) {
        for (int i = 0; i < player.inventory.mainInventory.length; i++) {
            ItemStack s = player.inventory.mainInventory[i];
            if (s != null && s.getItem() == item) {
                player.inventory.mainInventory[i] = null;
                return s;
            }
        }
        return null;
    }

    /** The first dropped item of this block near a spot. */
    ItemStack dropped(int[] p, net.minecraft.block.Block block) {
        Item item = Item.getItemFromBlock(block);
        for (Object o : items(p)) {
            ItemStack s = ((EntityItem) o).getEntityItem();
            if (s != null && s.getItem() == item) return s;
        }
        return null;
    }

    List<?> items(int[] p) {
        return world.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(p[0] - 2, p[1] - 2, p[2] - 2, p[0] + 3, p[1] + 3, p[2] + 3));
    }

    void killItems(int[] p) {
        for (Object o : items(p)) ((EntityItem) o).setDead();
    }

    /** A GregTech steel wrench (GregTech's tools ask the held item, so it is held when used). */
    static ItemStack gtWrench() {
        try {
            Object tools = Class.forName("gregtech.common.items.MetaGeneratedTool01")
                .getField("INSTANCE")
                .get(null);
            return (ItemStack) tools.getClass()
                .getMethod(
                    "getToolWithStats",
                    int.class,
                    int.class,
                    gregtech.api.enums.Materials.class,
                    gregtech.api.enums.Materials.class,
                    long[].class)
                .invoke(
                    tools,
                    gregtech.common.items.IDMetaTool01.WRENCH.ID,
                    1,
                    gregtech.api.enums.Materials.Steel,
                    gregtech.api.enums.Materials.Steel,
                    null);
        } catch (Throwable e) {
            ValierTweaks.LOG.warn("[ValierTweaks SelfTest] couldn't make a GregTech wrench", e);
            return null;
        }
    }

    /** The tag in a block's packet (its getter is client-only). */
    static NBTTagCompound packetNbt(Object packet) {
        if (!(packet instanceof S35PacketUpdateTileEntity)) return null;
        try {
            for (java.lang.reflect.Field f : S35PacketUpdateTileEntity.class.getDeclaredFields()) {
                if (f.getType() == NBTTagCompound.class) {
                    f.setAccessible(true);
                    return (NBTTagCompound) f.get(packet);
                }
            }
        } catch (Exception e) {
            ValierTweaks.LOG.warn("[ValierTweaks SelfTest] couldn't read the packet", e);
        }
        return null;
    }

    /** Removes the test blocks without drops, the channel, stray items. */
    void clear() {
        BarrelChannels d = BarrelChannels.get();
        for (int[] p : placed) {
            TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
            if (te instanceof TileBarrel) {
                TileBarrel t = (TileBarrel) te;
                if (d != null && !t.channel()
                    .isEmpty()) d.leave(t);
                t.pickedUp = true;
            }
            world.setBlockToAir(p[0], p[1], p[2]);
            killItems(p);
        }
        if (d != null) {
            d.channels.values()
                .removeIf(c -> c.name.startsWith("selftest-"));
            d.markDirty();
        }
        for (int i = 0; i < player.inventory.getSizeInventory(); i++)
            player.inventory.setInventorySlotContents(i, null);
    }
}
