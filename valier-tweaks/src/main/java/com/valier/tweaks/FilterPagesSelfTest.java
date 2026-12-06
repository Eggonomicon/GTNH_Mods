package com.valier.tweaks;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.ContainerPipeFace;
import com.valier.tweaks.pipe.FaceConfig;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.FilterList;
import com.valier.tweaks.pipe.ItemPipeConfigurator;
import com.valier.tweaks.pipe.Pages;
import com.valier.tweaks.pipe.PipeActionMessage;
import com.valier.tweaks.pipe.PipeTier;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code valiertweaks selftest filterpages} (2.5.0): filter lists in pages, in an empty corner of the test world.
 * <ul>
 * <li>Pages: three of 18 (54 entries), the page turned by an arrow or the mouse wheel, the "Page 2/3" label; a list
 * grows a page at a time.</li>
 * <li>The menus (a pipe face's, a loot spawner's): turning pages (clamped), the ghost slots showing that page, clicks,
 * NEI drops, amounts and shift-clicks landing on the right entry, the page and only its entries sent to the screen
 * (and every list's count for the tabs).</li>
 * <li>Saving and loading past 18 entries: faces, pipes, loot spawners and a wrench's item.</li>
 * <li>Old saves: a 2.4.5 list of 18 loads as page 1 and is written back the same; a 2.5.0 list read the 2.4.5 way keeps
 * page 1; entries with a broken or doubled slot are never lost.</li>
 * <li>Matching an entry on page 3 (items, NBT, wildcard damage, ignore damage, ore dictionary, mods, fluids), and the
 * index giving the same answer as walking the list for every setting.</li>
 * <li>The Pipe Configurator copying and pasting a 3-page face, amounts included.</li>
 * <li>End to end: a Pull face whose Allow, Deny and Void entries are on page 3 (and an amount kept); a Request face
 * whose requests are on page 3; a loot spawner whose Void entry is on page 3.</li>
 * </ul>
 */
public final class FilterPagesSelfTest { // public: Forge calls its tick handler from another class loader

    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 34) << 4, bz = (SelfTest.CZ + 2) << 4;
    int y, ticks;
    FakePlayer player;
    IInventory pullSrc, pullDst, reqDst, reqSrc;
    final List<int[]> placed = new ArrayList<>();

    void start() {
        for (int cx = -1; cx < 3; cx++) for (int cz = -1; cz < 3; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = world.getHeightValue(bx + 8, bz + 8) + 1;
        clear();
        player = new FakePlayer(world, new GameProfile(PipeSelfTest.OWNER, "PipeTester")) {

            @Override
            public void addChatMessage(net.minecraft.util.IChatComponent message) {}
        };
        player.setPosition(bx + 4.5, y, bz + 4.5);
        pages();
        pipeMenu();
        lootMenu();
        saving();
        oldSaves();
        matching();
        configurator();
        spawner();
        rigs();
        FMLCommonHandler.instance()
            .bus()
            .register(this);
        SelfTest.log("filterpages: waiting 100 ticks for the pipes to work");
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks < 100) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        try {
            checkRigs();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] filterpages threw", t);
            SelfTest.check(false, "filterpages' pipe checks ran without an exception (" + t + ")");
        } finally {
            clear();
            SelfTest.summary();
        }
    }

    // ---- what fills the lists ------------------------------------------------------------------------------------------

    static final Block[] FILL = { Blocks.wool, Blocks.stained_hardened_clay, Blocks.stained_glass, Blocks.carpet, Blocks.stained_glass_pane };

    /** 80 different items none of the checks move: wool, clay, glass, carpet and panes of every colour. */
    public static ItemStack filler(int i) {
        return new ItemStack(FILL[(i / 16) % FILL.length], 1, i % 16);
    }

    public static FilterList fill(FilterList l, int n) {
        for (int i = 0; i < n; i++) l.set(i, filler(i));
        return l;
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a == null ? b == null : b != null && ItemStack.areItemStacksEqual(a, b);
    }

    /** Every entry and amount, and the settings, the same. */
    static boolean sameList(FilterList a, FilterList b) {
        if (a.kind != b.kind || a.damage != b.damage || a.matchNbt != b.matchNbt || a.oreDict != b.oreDict) return false;
        if (a.entries() != b.entries()) return false;
        for (int i = 0; i < FilterList.MAX; i++) if (!same(a.get(i), b.get(i)) || a.count(i) != b.count(i)) return false;
        return true;
    }

    // ---- pages ---------------------------------------------------------------------------------------------------------

    void pages() {
        SelfTest.check(FilterList.MAX == 54 && FilterList.PAGE == 18 && Pages.COUNT == 3 && Pages.first(2) == 36,
            "a list holds 54 entries, in 3 pages of 18 (page 3 starts at entry 37)");
        SelfTest.check(Pages.turn(0, 3, 1) == 1 && Pages.turn(2, 3, 1) == 2 && Pages.turn(0, 3, -1) == 0 && Pages.turn(1, 3, 5) == 2,
            "the arrows turn one page and stop at the first and last");
        SelfTest.check(Pages.wheel(0, 3, -1) == 1 && Pages.wheel(1, 3, 1) == 0 && Pages.wheel(2, 3, -1) == 2 && Pages.wheel(0, 3, 1) == 0
            && Pages.wheel(1, 1, -1) == 0, "the mouse wheel: down shows the next page, up the one before, never past either end");
        SelfTest.check("Page 1/3".equals(Pages.label(0, 3)) && "Page 2/3".equals(Pages.label(1, 3)) && "Page 3/3".equals(Pages.label(2, 3)),
            "the label reads Page 1/3, Page 2/3, Page 3/3");
        FilterList l = new FilterList();
        boolean empty = l.slots() == 0 && l.pages() == 3;
        l.set(20, new ItemStack(Items.iron_ingot));
        boolean two = l.slots() == 36;
        l.set(40, new ItemStack(Items.iron_ingot));
        boolean grew = l.slots() == 54 && l.lastUsed() == 40 && l.entries() == 2 && l.pages() == 3;
        l.set(54, new ItemStack(Items.diamond));
        SelfTest.check(empty && two && grew && l.entries() == 2 && l.get(54) == null && l.slots() == 54,
            "a list grows a page at a time (empty: no room used; entry 21: 2 pages; entry 41: 3) and holds 54 at most (entry 55 refused)");
    }

    // ---- the menus -----------------------------------------------------------------------------------------------------

    TilePipe pipe(int x, int z, int tier) {
        world.setBlock(x, y, z, ModBlocks.itemPipe, tier, 3);
        placed.add(new int[] { x, y, z });
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TilePipe)) return null;
        BlockPipe.setOwner((TilePipe) te, PipeSelfTest.OWNER, "PipeTester");
        ((TilePipe) te).updateConnections();
        return (TilePipe) te;
    }

    IInventory chest(int x, int z) {
        world.setBlock(x, y, z, Blocks.chest);
        placed.add(new int[] { x, y, z });
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof IInventory ? (IInventory) te : null;
    }

    FaceConfig face(TilePipe p, ForgeDirection side, FaceMode mode) {
        p.updateConnections();
        FaceConfig f = p.face(side.ordinal());
        if (f == null) return null;
        f.mode = mode;
        p.faceChanged();
        return f;
    }

    void pipeMenu() {
        chest(bx + 2, bz + 2);
        TilePipe p = pipe(bx + 3, bz + 2, PipeTier.ELITE);
        FaceConfig f = p == null ? null : face(p, ForgeDirection.WEST, FaceMode.EXTRACT);
        SelfTest.check(f != null, "a pipe face for the menu checks");
        if (f == null) return;
        int w = ForgeDirection.WEST.ordinal();
        fill(f.allow, 46);
        f.allow.setCount(40, 12);
        fill(f.deny, 30);
        ContainerPipeFace c = new ContainerPipeFace(player.inventory, p, w, f);
        c.detectAndSendChanges();
        SelfTest.check(c.pages == 3 && c.page == 0 && same(c.getSlot(0)
            .getStack(), f.allow.get(0)), "the pipe menu: 46 entries in 3 pages, page 1 in the slots (" + c.pages + " pages)");
        c.apply(player, PipeActionMessage.PAGE, 2, 0, null, null);
        boolean onThree = c.page == 2 && same(c.getSlot(0)
            .getStack(), f.allow.get(36))
            && same(
                c.getSlot(9)
                    .getStack(),
                f.allow.get(45))
            && c.getSlot(10)
                .getStack() == null;
        c.apply(player, PipeActionMessage.PAGE, 7, 0, null, null);
        int high = c.page;
        c.apply(player, PipeActionMessage.PAGE, -3, 0, null, null);
        SelfTest.check(onThree && high == 2 && c.page == 0,
            "turning to page 3 puts entries 37 to 54 in the slots; pages past the last or before the first stay at the end ("
                + high + ", " + c.page + ")");
        // What the screen is sent: that page only, and every list's count.
        c.apply(player, PipeActionMessage.PAGE, 2, 0, null, null);
        NBTTagCompound sent = c.state();
        ContainerPipeFace screen = new ContainerPipeFace(player.inventory, p, w, new FaceConfig());
        screen.receive(sent);
        SelfTest.check(screen.page == 2 && screen.pages == 3 && screen.fl()
            .entries() == 46
            && screen.cfg.deny.entries() == 30 && same(screen.fl()
                .get(36), f.allow.get(36))
            && screen.fl()
                .count(40) == 12
            && screen.fl()
                .get(0) == null
            && sent.getTagList("Filter", 10)
                .tagCount() == 10
            && !sent.getCompoundTag("Deny")
                .hasKey("Filter"),
            "the screen gets page 3 only (10 entries, the amount on entry 41), the counts of both lists for the tabs, and no other entries");
        // Clicks land on the page shown.
        player.inventory.setItemStack(new ItemStack(Items.bone, 3));
        c.apply(player, PipeActionMessage.GHOST, 47, 0, null, null);
        boolean set = f.allow.get(47) != null && f.allow.get(47)
            .getItem() == Items.bone && f.allow.get(47).stackSize == 1 && f.allow.count(47) == 3;
        c.apply(player, PipeActionMessage.GHOST, 47, 1, null, null);
        boolean cleared = f.allow.get(47) == null && f.allow.count(47) == 0;
        c.apply(player, PipeActionMessage.GHOST, 54, 0, null, null);
        SelfTest.check(set && cleared && f.allow.get(54) == null,
            "a click on page 3's slot 12 sets entry 48 (3 bones: amount 3), a right-click clears it, and an entry past the pages is refused");
        player.inventory.setItemStack(new ItemStack(Items.arrow));
        c.slotClick(12, 0, 0, player);
        player.inventory.setItemStack(null);
        c.apply(player, PipeActionMessage.SET_SLOT, 50, 0, new ItemStack(Items.flint), null);
        c.apply(player, PipeActionMessage.SET_SLOT, 60, 0, new ItemStack(Items.flint), null);
        c.apply(player, PipeActionMessage.COUNT, 40, 7, null, null);
        SelfTest.check(f.allow.get(48) != null && f.allow.get(48)
            .getItem() == Items.arrow && f.allow.get(50) != null && f.allow.get(60) == null && f.allow.count(40) == 19,
            "on page 3 a plain slot click sets entry 49, an item from NEI sets entry 51 (61 refused), and the wheel's amount reaches entry 41 (19)");
        // Shift-click: the first free entry from the page shown on, and the menu turns to it.
        c.apply(player, PipeActionMessage.PAGE, 0, 0, null, null);
        player.inventory.setInventorySlotContents(9, new ItemStack(Items.feather, 5));
        c.transferStackInSlot(player, FaceConfig.FILTER); // the first inventory slot after the ghosts
        boolean shifted = f.allow.get(46) != null && f.allow.get(46)
            .getItem() == Items.feather && c.page == 2;
        player.inventory.setInventorySlotContents(9, null);
        c.apply(player, PipeActionMessage.LIST, FaceConfig.DENY, 0, null, null);
        SelfTest.check(shifted && c.page == 0 && c.list == FaceConfig.DENY,
            "a shift-click fills entry 47 (the first free one) and turns to page 3; another list starts on page 1");
        world.setBlockToAir(bx + 3, y, bz + 2);
    }

    void lootMenu() {
        int[] p = { bx + 14, y, bz + 6 };
        LootSpawnerTile t = new LootFilterSelfTest(world, player).holding(p, new ItemStack(Items.stick));
        placed.add(p);
        placed.add(new int[] { p[0], p[1] - 1, p[2] });
        Object opened = LootMenu.server(player, world, p[0], p[1], p[2]);
        SelfTest.check(opened instanceof LootMenu, "the loot spawner menu opens (" + opened + ")");
        if (!(opened instanceof LootMenu)) return;
        LootMenu m = (LootMenu) opened;
        fill(t.voids, 40);
        fill(t.allow, 20);
        m.apply(player, PipeActionMessage.LIST, FaceConfig.VOID, 0, null, null);
        m.apply(player, PipeActionMessage.PAGE, 2, 0, null, null);
        boolean onThree = m.page == 2 && m.pages == 3 && same(m.getSlot(0)
            .getStack(), t.voids.get(36))
            && m.getSlot(4)
                .getStack() == null;
        player.inventory.setItemStack(new ItemStack(Items.bone));
        m.apply(player, PipeActionMessage.GHOST, 41, 0, null, null);
        player.inventory.setItemStack(new ItemStack(Items.arrow));
        m.slotClick(6, 0, 0, player);
        player.inventory.setItemStack(null);
        boolean clicks = t.voids.get(41) != null && t.voids.get(41)
            .getItem() == Items.bone && t.voids.get(42) != null && t.voids.get(42)
                .getItem() == Items.arrow;
        LootMenu screen = new LootMenu(player.inventory, null, new net.minecraft.inventory.InventoryBasic("x", false, LootSpawnerTile.SLOTS),
            world, p[0], p[1], p[2]);
        NBTTagCompound sent = m.state();
        screen.receive(sent);
        SelfTest.check(onThree && clicks && screen.page == 2 && screen.pages == 3 && screen.listAt(FaceConfig.VOID)
            .entries() == 42
            && screen.listAt(FaceConfig.ALLOW)
                .entries() == 20
            && screen.listAt(FaceConfig.VOID)
                .get(0) == null
            && same(
                screen.listAt(FaceConfig.VOID)
                    .get(41),
                t.voids.get(41))
            && !sent.getCompoundTag("Allow")
                .hasKey("Filter"),
            "the loot menu: Void on page 3 (entries 37 to 40), a click and a plain slot click set entries 42 and 43, and the screen gets "
                + "that page only with both counts");
        m.apply(player, PipeActionMessage.LIST, FaceConfig.ALLOW, 0, null, null);
        SelfTest.check(m.page == 0 && m.pages == 3, "the Allow list opens on page 1 (of 3)");
    }

    // ---- saving --------------------------------------------------------------------------------------------------------

    void saving() {
        FaceConfig a = new FaceConfig();
        a.mode = FaceMode.PUSH_PULL;
        a.split = true;
        fill(a.allow, 54);
        for (int i = 0; i < 54; i += 5) a.allow.setCount(i, 100 + i);
        fill(a.deny, 30);
        fill(a.voids, 54);
        a.voids.setCount(53, 9);
        a.voids.matchNbt = true;
        fill(a.inAllow, 20);
        fill(a.inVoid, 37);
        FaceConfig b = FaceConfig.read(a.write());
        boolean all = true;
        for (int i = 0; i < a.lists.length; i++) all &= sameList(a.lists[i], b.lists[i]);
        SelfTest.check(all && b.voids.entries() == 54 && b.voids.count(53) == 9 && b.allow.count(50) == 150,
            "a face saves and loads all six lists past 18 entries (54, 30, 54, 20, 0, 37), amounts on every page included");
        // A pipe, as the world saves it.
        TilePipe p = pipe(bx + 3, bz + 12, PipeTier.ELITE);
        chest(bx + 2, bz + 12);
        FaceConfig f = p == null ? null : face(p, ForgeDirection.WEST, FaceMode.EXTRACT);
        if (f != null) {
            f.allow.copyFrom(a.allow);
            f.voids.copyFrom(a.voids);
            NBTTagCompound tag = new NBTTagCompound();
            p.writeToNBT(tag);
            TilePipe q = new TilePipe();
            q.readFromNBT(tag);
            FaceConfig g = q.face(ForgeDirection.WEST.ordinal());
            SelfTest.check(g != null && sameList(g.allow, a.allow) && sameList(g.voids, a.voids),
                "a pipe saved and loaded keeps its two 54-entry lists");
        } else SelfTest.check(false, "a pipe for the save check");
        // A loot spawner, saved and through a wrench.
        int[] sp = { bx + 14, y, bz + 12 };
        LootSpawnerTile t = new LootFilterSelfTest(world, player).holding(sp, new ItemStack(Items.stick));
        placed.add(sp);
        placed.add(new int[] { sp[0], sp[1] - 1, sp[2] });
        fill(t.voids, 54);
        fill(t.allow, 40);
        t.voids.matchNbt = true;
        NBTTagCompound tag = new NBTTagCompound();
        t.writeToNBT(tag);
        LootSpawnerTile copy = new LootSpawnerTile();
        copy.readFromNBT(tag);
        ItemStack item = LootSpawners.toItem(t);
        NBTTagCompound saved = (NBTTagCompound) LootSpawners.savedSpawner(item)
            .copy();
        saved.setInteger("x", sp[0]);
        saved.setInteger("y", sp[1]);
        saved.setInteger("z", sp[2]);
        LootSpawnerTile placedAgain = new LootSpawnerTile();
        placedAgain.readFromNBT(saved);
        SelfTest.check(sameList(copy.voids, t.voids) && sameList(copy.allow, t.allow) && sameList(placedAgain.voids, t.voids)
            && sameList(placedAgain.allow, t.allow), "a loot spawner keeps its 54- and 40-entry lists saved and loaded, and through a wrench");
    }

    /** A 2.4.5 list of 18, as 2.4.5 wrote it. */
    static NBTTagCompound old18(int keepEvery) {
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < 18; i++) {
            NBTTagCompound s = filler(i).writeToNBT(new NBTTagCompound());
            s.setByte("Slot", (byte) i);
            if (i % keepEvery == 0) s.setInteger("Keep", 10 + i);
            list.appendTag(s);
        }
        t.setTag("Filter", list);
        t.setBoolean("OreDict", true);
        return t;
    }

    /** How 2.4.5 read a list: entries in slots 0 to 17, the rest skipped. */
    static ItemStack[] readAs245(NBTTagCompound t, int[] keep) {
        ItemStack[] out = new ItemStack[18];
        NBTTagList list = t.getTagList("Filter", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound s = list.getCompoundTagAt(i);
            int slot = s.getByte("Slot");
            if (slot < 0 || slot >= 18) continue;
            out[slot] = s.hasKey("id") ? ItemStack.loadItemStackFromNBT(s) : null;
            if (out[slot] != null) out[slot].stackSize = 1;
            keep[slot] = Math.max(0, s.getInteger("Keep"));
        }
        return out;
    }

    void oldSaves() {
        NBTTagCompound old = old18(4);
        FilterList l = new FilterList();
        l.read(old);
        boolean page1 = l.entries() == 18 && l.lastUsed() == 17 && l.oreDict && l.count(4) == 14 && l.count(5) == 0
            && same(l.get(17), filler(17)) && l.get(18) == null;
        NBTTagCompound back = new NBTTagCompound();
        l.write(back);
        SelfTest.check(page1 && back.equals(old) && l.pages() == 3,
            "a 2.4.5 list of 18 loads as page 1 (amounts kept), with pages 2 and 3 free, and is written back exactly as 2.4.5 wrote it");
        // A 2.4.5 face (top-level Allow, Deny and Void compounds), as the world holds it.
        NBTTagCompound face = old18(6);
        face.setByte("Mode", (byte) FaceMode.EXTRACT.ordinal());
        face.setTag("Deny", old18(100));
        face.setTag("Void", old18(3));
        FaceConfig f = FaceConfig.read(face);
        SelfTest.check(f.allow.entries() == 18 && f.deny.entries() == 18 && f.voids.entries() == 18 && f.voids.count(3) == 13
            && f.allow.count(6) == 16 && f.mode == FaceMode.EXTRACT, "a 2.4.5 face loads with its three lists of 18 on page 1");
        // Both ways: a 2.5.0 list of 40, read the way 2.4.5 reads it, gives its page 1.
        FilterList big = fill(new FilterList(), 40);
        big.setCount(3, 77);
        NBTTagCompound now = new NBTTagCompound();
        big.write(now);
        int[] keep = new int[18];
        ItemStack[] seen = readAs245(now, keep);
        boolean firstPage = keep[3] == 77;
        for (int i = 0; i < 18; i++) firstPage &= same(seen[i], filler(i));
        SelfTest.check(firstPage, "a 2.5.0 list of 40, read as 2.4.5 reads it, gives its page 1 unchanged (it skips the rest)");
        // Never lost: a slot out of range and a slot twice.
        NBTTagCompound odd = new NBTTagCompound();
        NBTTagList list = new NBTTagList();
        int[] slots = { 3, 3, 100, 0 };
        for (int i = 0; i < slots.length; i++) {
            NBTTagCompound s = filler(20 + i).writeToNBT(new NBTTagCompound());
            s.setByte("Slot", (byte) slots[i]);
            list.appendTag(s);
        }
        odd.setTag("Filter", list);
        FilterList o = new FilterList();
        o.read(odd);
        SelfTest.check(o.entries() == 4 && same(o.get(3), filler(20)) && same(o.get(0), filler(23)) && same(o.get(1), filler(21))
            && same(o.get(2), filler(22)), "an entry with a doubled or out-of-range slot goes into the first free one: none is lost");
    }

    // ---- matching on page 3 --------------------------------------------------------------------------------------------

    void matching() {
        FilterList l = fill(new FilterList(), 54);
        l.set(44, new ItemStack(Items.iron_ingot));
        l.setCount(44, 25);
        ItemStack iron = new ItemStack(Items.iron_ingot, 7);
        SelfTest.check(l.indexOf(iron) == 44 && l.indexOfLinear(iron) == 44 && l.matches(iron, null) && l.stockOf(iron) == 25
            && !l.matches(new ItemStack(Items.gold_ingot), null), "an item on page 3 (entry 45) is found, with its amount");
        l.remove(44);
        SelfTest.check(l.indexOf(iron) < 0 && !l.matches(iron, null), "cleared, it no longer matches (the index follows every change)");
        // NBT: enchanted books on page 3.
        FilterList books = fill(new FilterList(), 36);
        Enchantment[] kinds = { Enchantment.sharpness, Enchantment.smite, Enchantment.baneOfArthropods, Enchantment.efficiency };
        for (int i = 0; i < 18; i++) books.set(36 + i, LootFilterSelfTest.book(kinds[i % 4], 1 + i / 4));
        books.matchNbt = true;
        ItemStack smite3 = LootFilterSelfTest.book(Enchantment.smite, 3), fortune = LootFilterSelfTest.book(Enchantment.fortune, 1);
        int nbtAt = books.indexOf(smite3);
        boolean nbt = nbtAt == 45 && books.indexOfLinear(smite3) == 45 && books.indexOf(fortune) < 0;
        books.matchNbt = false;
        SelfTest.check(nbt && books.indexOf(fortune) == 36, "NBT on page 3: Smite III finds its own book (entry 46, " + nbtAt
            + "), Fortune I none; NBT off, any book is the first book");
        // Wildcard damage, ignore damage, ore dictionary.
        FilterList wild = fill(new FilterList(), 40);
        wild.set(45, new ItemStack(Items.dye, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
        wild.set(46, new ItemStack(Blocks.log, 1, 2));
        ItemStack lapis = new ItemStack(Items.dye, 1, 4), oak = new ItemStack(Blocks.log, 1, 0), acacia = new ItemStack(Blocks.log2, 1, 0);
        boolean wildcard = wild.indexOf(lapis) == 45 && wild.indexOf(oak) < 0;
        wild.damage = FaceConfig.Damage.ANY;
        boolean anyDamage = wild.indexOf(oak) == 46 && wild.indexOfLinear(oak) == 46;
        wild.damage = FaceConfig.Damage.EXACT;
        wild.oreDict = true;
        boolean ore = wild.indexOf(acacia) == 46 && wild.indexOfLinear(acacia) == 46;
        SelfTest.check(wildcard && anyDamage && ore, "page 3: a wildcard-damage dye entry takes lapis (" + wildcard + "); ignoring damage, "
            + "a birch log entry takes oak (" + anyDamage + "); with the ore dictionary, acacia (" + ore + ")");
        // Mods: pages 1 and 2 hold Valier items, page 3 a vanilla one.
        FilterList mods = new FilterList();
        for (int i = 0; i < 36; i++) mods.set(i, new ItemStack(ModBlocks.itemPipe, 1, i % PipeTier.COUNT));
        mods.set(40, new ItemStack(Items.stick));
        mods.kind = FaceConfig.Kind.MODS;
        SelfTest.check(mods.indexOf(new ItemStack(Items.apple)) == 40 && mods.indexOf(new ItemStack(ModBlocks.fluidPipe)) == 0,
            "a mod list: a vanilla entry on page 3 takes an apple; a Valier pipe matches the first entry");
        // Fluids on page 3.
        FilterList fl = fill(new FilterList(), 40);
        fl.set(40, new ItemStack(Items.water_bucket));
        fl.set(41, new ItemStack(Items.lava_bucket));
        fl.setCount(41, 5000);
        FluidStack water = new FluidStack(FluidRegistry.WATER, 1000), lava = new FluidStack(FluidRegistry.LAVA, 1000);
        SelfTest.check(fl.matches(water, null) && fl.stockOf(lava) == 5000 && fl.requestOf(FluidRegistry.WATER) == 1000
            && fl.fluidList()
                .size() == 2
            && fl.namesFluid(FluidRegistry.LAVA) && fl.fluidAt(40) != null, "fluids on page 3: water and lava (5,000 mB kept) are named");
        // The index answers as walking the list does, for every setting.
        SelfTest.check(sweep(), "the index gives the same entry as walking the list, for every kind, damage, NBT and ore setting ("
            + sweepChecks + " look-ups, " + sweepMisses + " different)");
    }

    int sweepChecks, sweepMisses;

    /** A full list of everything at once (duplicates, books, logs, a wildcard, tools), probed with 150 stacks. */
    boolean sweep() {
        FilterList l = new FilterList();
        for (int i = 0; i < 36; i++) l.set(i, filler(i * 3 % 80));
        l.set(36, new ItemStack(Items.iron_ingot));
        l.set(37, new ItemStack(Items.iron_ingot)); // twice: the first wins
        l.set(38, new ItemStack(Blocks.log, 1, 1));
        l.set(39, new ItemStack(Items.dye, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
        l.set(40, LootFilterSelfTest.book(Enchantment.sharpness, 2));
        l.set(41, new ItemStack(Items.enchanted_book));
        l.set(42, LootSelfTest.worn(Items.iron_sword));
        l.set(43, new ItemStack(Items.iron_sword));
        l.set(44, new ItemStack(ModBlocks.itemPipe, 1, 2));
        l.set(45, new ItemStack(Blocks.planks, 1, 3));
        for (int i = 46; i < 54; i++) l.set(i, filler(i + 14));
        List<ItemStack> probes = new ArrayList<>();
        for (int i = 0; i < 80; i++) probes.add(filler(i));
        for (int m = 0; m < 16; m++) probes.add(new ItemStack(Items.dye, 1, m));
        for (int m = 0; m < 4; m++) probes.add(new ItemStack(Blocks.log, 1, m));
        for (int m = 0; m < 2; m++) probes.add(new ItemStack(Blocks.log2, 1, m));
        for (int m = 0; m < 6; m++) probes.add(new ItemStack(Blocks.planks, 1, m));
        probes.add(new ItemStack(Items.iron_ingot, 9));
        probes.add(LootFilterSelfTest.book(Enchantment.sharpness, 2));
        probes.add(LootFilterSelfTest.book(Enchantment.sharpness, 3));
        probes.add(new ItemStack(Items.enchanted_book));
        probes.add(new ItemStack(Items.iron_sword));
        probes.add(LootSelfTest.worn(Items.iron_sword));
        probes.add(new ItemStack(ModBlocks.itemPipe, 1, 2));
        probes.add(new ItemStack(ModBlocks.itemPipe, 1, 4));
        probes.add(new ItemStack(ModBlocks.fluidPipe, 1, 2));
        probes.add(new ItemStack(Items.apple));
        while (probes.size() < 150) probes.add(new ItemStack(Items.gold_nugget, 1, probes.size()));
        sweepChecks = sweepMisses = 0;
        for (FaceConfig.Kind kind : new FaceConfig.Kind[] { FaceConfig.Kind.ITEMS, FaceConfig.Kind.MODS }) {
            for (FaceConfig.Damage damage : new FaceConfig.Damage[] { FaceConfig.Damage.EXACT, FaceConfig.Damage.ANY, FaceConfig.Damage.DAMAGED }) {
                for (int bits = 0; bits < 4; bits++) {
                    l.kind = kind;
                    l.damage = damage;
                    l.matchNbt = (bits & 1) != 0;
                    l.oreDict = (bits & 2) != 0;
                    for (ItemStack s : probes) {
                        sweepChecks++;
                        if (l.indexOf(s) != l.indexOfLinear(s)) {
                            if (sweepMisses++ < 5) SelfTest.log("filterpages: index and walk differ for " + s + " (" + kind + ", " + damage
                                + ", nbt " + l.matchNbt + ", ore " + l.oreDict + "): " + l.indexOf(s) + " vs " + l.indexOfLinear(s));
                        }
                    }
                }
            }
        }
        return sweepMisses == 0 && sweepChecks == 2 * 3 * 4 * 150;
    }

    // ---- the Pipe Configurator -----------------------------------------------------------------------------------------

    void configurator() {
        chest(bx + 2, bz + 6);
        chest(bx + 2, bz + 9);
        TilePipe k1 = pipe(bx + 3, bz + 6, PipeTier.ELITE), k2 = pipe(bx + 3, bz + 9, PipeTier.ULTIMATE);
        FaceConfig a = k1 == null ? null : face(k1, ForgeDirection.WEST, FaceMode.EXTRACT);
        FaceConfig b = k2 == null ? null : face(k2, ForgeDirection.WEST, FaceMode.INSERT);
        if (a == null || b == null) {
            SelfTest.check(false, "two pipe faces for the configurator check");
            return;
        }
        fill(a.allow, 54);
        for (int i = 36; i < 54; i++) a.allow.setCount(i, i * 10);
        fill(a.voids, 40);
        a.voids.setCount(39, 5);
        fill(a.deny, 21);
        a.deny.oreDict = true;
        k1.faceChanged();
        ItemStack tool = new ItemStack(ModBlocks.pipeConfigurator);
        int w = ForgeDirection.WEST.ordinal();
        ItemPipeConfigurator.use(tool, player, k1, w, true);
        NBTTagCompound held = tool.stackTagCompound == null ? null : tool.stackTagCompound.getCompoundTag("ValierPipeSettings");
        FaceConfig inTool = held == null ? null : FaceConfig.read(held.getCompoundTag("Settings"));
        ItemPipeConfigurator.use(tool, player, k2, w, false);
        FaceConfig pasted = k2.face(w);
        SelfTest.check(inTool != null && inTool.allow.entries() == 54 && sameList(pasted.allow, a.allow) && sameList(pasted.voids, a.voids)
            && sameList(pasted.deny, a.deny) && pasted.allow.count(53) == 530 && pasted.mode == FaceMode.EXTRACT,
            "the Pipe Configurator copies a 3-page face (54 Allow entries with amounts on page 3, 40 Void, 21 Deny) and pastes all of it");
        face(k1, ForgeDirection.WEST, FaceMode.OFF);
        face(k2, ForgeDirection.WEST, FaceMode.OFF);
    }

    // ---- a loot spawner, page 3 ----------------------------------------------------------------------------------------

    void spawner() {
        int[] p = { bx + 14, y, bz + 2 };
        LootSpawnerTile t = new LootFilterSelfTest(world, player).holding(p, new ItemStack(Items.bone));
        placed.add(p);
        placed.add(new int[] { p[0], p[1] - 1, p[2] });
        IInventory under = (IInventory) world.getTileEntity(p[0], p[1] - 1, p[2]);
        // First without bones on the list (three pages of other things): bones come out.
        fill(t.voids, 44);
        LootFilterSelfTest.cycle(t);
        int before = LootSelfTest.count(under, Items.bone) + LootSelfTest.countHeld(t, Items.bone);
        long voidedBefore = t.voidedLastHour();
        LootSelfTest.clearInv(under);
        for (int i = 0; i < LootSpawnerTile.SLOTS; i++) t.items[i] = null;
        // Then bones on page 3: none come out, as many are destroyed.
        t.voids.set(44, new ItemStack(Items.bone));
        LootFilterSelfTest.cycle(t);
        int bones = LootSelfTest.count(under, Items.bone) + LootSelfTest.countHeld(t, Items.bone);
        long voided = t.voidedLastHour() - voidedBefore;
        // (a batch's mobs don't all drop the same: compare with nothing coming out, not with the first batch's count)
        SelfTest.check(t.rolls == 2 && before > 0 && bones == 0 && voided > 0,
            "a loot spawner whose Void list names bones on page 3 destroys its zombies' bones (" + before + " came out without it; with it "
                + bones + " came out, " + voided + " destroyed)");
        t.voids.clear();
        fill(t.allow, 40);
        t.allow.set(40, new ItemStack(Items.rotten_flesh));
        SelfTest.check(t.lets(new ItemStack(Items.rotten_flesh)) && !t.lets(new ItemStack(Items.bone)) && !t.lets(new ItemStack(Items.arrow)),
            "its Allow list naming rotten flesh on page 3 lets flesh out, and nothing else");
    }

    // ---- pipes end to end ----------------------------------------------------------------------------------------------

    void rigs() {
        // Pull: iron, cobblestone, dirt and redstone named on page 3 of Allow; dirt on page 3 of Deny; cobblestone on page
        // 3 of Void; 5 redstone kept (its amount, on page 3); gold named nowhere.
        pullSrc = chest(bx + 8, bz + 2);
        TilePipe p1 = pipe(bx + 9, bz + 2, PipeTier.ELITE), p2 = pipe(bx + 10, bz + 2, PipeTier.ELITE);
        pullDst = chest(bx + 11, bz + 2);
        pullSrc.setInventorySlotContents(0, new ItemStack(Items.iron_ingot, 16));
        pullSrc.setInventorySlotContents(1, new ItemStack(Blocks.cobblestone, 16));
        pullSrc.setInventorySlotContents(2, new ItemStack(Blocks.dirt, 16));
        pullSrc.setInventorySlotContents(3, new ItemStack(Items.gold_ingot, 16));
        pullSrc.setInventorySlotContents(4, new ItemStack(Items.redstone, 20));
        p1.updateConnections();
        p2.updateConnections();
        FaceConfig pull = face(p1, ForgeDirection.WEST, FaceMode.EXTRACT);
        if (pull != null) {
            fill(pull.allow, 40);
            pull.allow.set(40, new ItemStack(Items.iron_ingot));
            pull.allow.set(41, new ItemStack(Blocks.cobblestone));
            pull.allow.set(42, new ItemStack(Blocks.dirt));
            pull.allow.set(53, new ItemStack(Items.redstone));
            pull.allow.setCount(53, 5);
            fill(pull.deny, 37);
            pull.deny.set(37, new ItemStack(Blocks.dirt));
            fill(pull.voids, 50);
            pull.voids.set(50, new ItemStack(Blocks.cobblestone));
            p1.faceChanged();
        }
        face(p2, ForgeDirection.EAST, FaceMode.INSERT);
        // Request: gold and iron asked for on page 3 (10 and 7), from a Provide face.
        reqDst = chest(bx + 8, bz + 6);
        TilePipe q1 = pipe(bx + 9, bz + 6, PipeTier.ELITE), q2 = pipe(bx + 10, bz + 6, PipeTier.ELITE);
        reqSrc = chest(bx + 11, bz + 6);
        reqSrc.setInventorySlotContents(0, new ItemStack(Items.gold_ingot, 30));
        reqSrc.setInventorySlotContents(1, new ItemStack(Items.iron_ingot, 30));
        q1.updateConnections();
        q2.updateConnections();
        FaceConfig req = face(q1, ForgeDirection.WEST, FaceMode.REQUEST);
        if (req != null) {
            fill(req.allow, 45);
            req.allow.set(45, new ItemStack(Items.gold_ingot));
            req.allow.setCount(45, 10);
            req.allow.set(52, new ItemStack(Items.iron_ingot));
            req.allow.setCount(52, 7);
            q1.faceChanged();
        }
        face(q2, ForgeDirection.EAST, FaceMode.PROVIDE);
    }

    void checkRigs() {
        int iron = LootSelfTest.count(pullDst, Items.iron_ingot), red = LootSelfTest.count(pullDst, Items.redstone);
        int redLeft = LootSelfTest.count(pullSrc, Items.redstone), dirt = LootSelfTest.count(pullSrc, Item(Blocks.dirt));
        int cobble = LootSelfTest.count(pullSrc, Item(Blocks.cobblestone)) + LootSelfTest.count(pullDst, Item(Blocks.cobblestone));
        int gold = LootSelfTest.count(pullSrc, Items.gold_ingot), goldMoved = LootSelfTest.count(pullDst, Items.gold_ingot);
        SelfTest.check(iron == 16 && red == 15 && redLeft == 5 && dirt == 16 && cobble == 0 && gold == 16 && goldMoved == 0
            && LootSelfTest.count(pullDst, Item(Blocks.dirt)) == 0, "a Pull face with its entries on page 3: 16 iron moved, 15 redstone "
                + "(5 kept), dirt denied, cobblestone destroyed, gold left (" + iron + ", " + red + "/" + redLeft + ", " + dirt + ", " + cobble
                + ", " + gold + "/" + goldMoved + ")");
        int g = LootSelfTest.count(reqDst, Items.gold_ingot), i = LootSelfTest.count(reqDst, Items.iron_ingot);
        SelfTest.check(g == 10 && i == 7, "a Request face with its requests on page 3 (47 entries) keeps 10 gold and 7 iron stocked (" + g
            + ", " + i + ")");
    }

    static net.minecraft.item.Item Item(Block b) {
        return net.minecraft.item.Item.getItemFromBlock(b);
    }

    void clear() {
        for (int x = bx; x < bx + 20; x++) for (int z = bz; z < bz + 16; z++) for (int yy = y - 1; yy <= y + 1; yy++) {
            TileEntity te = world.getTileEntity(x, yy, z);
            if (te instanceof LootSpawnerTile) for (int i = 0; i < LootSpawnerTile.SLOTS; i++) ((LootSpawnerTile) te).items[i] = null;
            else if (te instanceof IInventory) LootSelfTest.clearInv((IInventory) te);
            if (yy >= y && !world.isAirBlock(x, yy, z)) world.setBlock(x, yy, z, Blocks.air, 0, 2);
        }
        for (int[] p : placed) if (p[1] < y && !world.isAirBlock(p[0], p[1], p[2])) world.setBlock(p[0], p[1], p[2], Blocks.air, 0, 2);
        placed.clear();
    }
}
