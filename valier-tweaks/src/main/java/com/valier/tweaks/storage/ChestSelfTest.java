package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * {@code valiertweaks selftest arcanechest} (2.28.0): the Arcane Compressed Chest: its limits, its menu's clicks, slots as
 * other mods use them, hoppers and Valier pipes, taken off and placed again (once: a copied item is empty), saved, over a
 * restart (run it twice in one world), its recipe, and what it costs beside Avaritiaddons' Compressed Chest.
 */
public final class ChestSelfTest {

    static final UUID OWNER = BarrelSelfTest.OWNER;
    final WorldServer world = DimensionManager.getWorld(0);
    final int bx = (SelfTest.CX + 16) << 4, bz = (SelfTest.CZ + 32) << 4;
    int y, ticks;
    final String[] said = new String[1];
    FakePlayer player;
    final List<int[]> placed = new ArrayList<>();

    public void start() {
        for (int cx = -1; cx <= 2; cx++) for (int cz = -1; cz <= 1; cz++) world.theChunkProviderServer.loadChunk((bx >> 4) + cx, (bz >> 4) + cz);
        y = 120;
        player = new FakePlayer(world, new GameProfile(OWNER, "ChestTester")) {

            @Override
            public void addChatMessage(IChatComponent message) {
                said[0] = message.getUnformattedText();
            }
        };
        player.setPosition(bx + 8.5, y, bz + 8.5);
        run("restart", this::last);
        run("limits", this::limits);
        run("clicks", this::clicks);
        run("slots", this::slots);
        run("item", this::item);
        if (cpw.mods.fml.common.Loader.isModLoaded("TConstruct")) {
            run("crafting station", () -> new StationSelfTest(this).run()); // 2.32.2
            run("crafting station at barrels", () -> new BarrelStationSelfTest(this).run()); // 2.32.3
        }
        run("recipe", this::recipe);
        run("perf", this::perf);
        run("moving", this::moving);
        FMLCommonHandler.instance()
            .bus()
            .register(this);
    }

    private interface Part {

        void run() throws Exception;
    }

    private void run(String what, Part p) {
        try {
            p.run();
        } catch (Throwable t) {
            ValierTweaks.LOG.error("[ValierTweaks SelfTest] arcanechest threw", t);
            SelfTest.check(false, "arcanechest's " + what + " ran without an exception (" + t + ")");
        }
    }

    TileArcaneChest chest(int x, int z) {
        world.setBlock(x, y, z, ModBlocks.arcaneChest, 0, 3);
        placed.add(new int[] { x, y, z });
        return (TileArcaneChest) world.getTileEntity(x, y, z);
    }

    /** The i-th of many kinds: an item with a tag of its own. */
    static ItemStack kind(int i, int n) {
        ItemStack s = new ItemStack(i % 2 == 0 ? Items.iron_ingot : Items.paper, n);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Kind", i);
        s.setTagCompound(t);
        return s;
    }

    static String all(TileArcaneChest c) {
        java.util.TreeMap<String, Integer> m = new java.util.TreeMap<>();
        for (TileArcaneChest.Cell k : c.cells) if (k != null) m.put(k.one.getUnlocalizedName() + k.one.getItemDamage() + k.one.getTagCompound(), k.count);
        return m.toString();
    }

    void limits() {
        TileArcaneChest c = chest(bx, bz);
        int in = c.put(new ItemStack(Items.iron_ingot), 20_000, false);
        SelfTest.check(in == 16_384 && c.items() == 16_384 && c.kinds() == 1 && c.put(new ItemStack(Items.iron_ingot), 1, true) == 0, "it holds 16,384 of a kind and no more (" + in + ")");
        for (int i = 0; i < 300; i++) c.put(kind(i, 1), 5, false);
        SelfTest.check(c.kinds() == 243 && c.items() == 16_384 + 242 * 5 && c.put(kind(400, 1), 1, false) == 0 && c.put(kind(3, 1), 1, false) == 1, "and 243 kinds and no more ("
            + c.kinds() + " kinds, " + c.items() + " items); a kind it holds still goes in");
        ItemStack sword = new ItemStack(Items.iron_sword, 1, 7);
        SelfTest.check(c.level() == 15 && c.take(c.find(kind(3, 1)), 6) == 6 && c.kinds() == 242 && c.put(sword, 3, false) == 3 && c.put(new ItemStack(Items.iron_sword, 1, 8), 1, true) == 0,
            "a kind that ran out makes room for another; damage and tags are kinds of their own");
        NBTTagCompound t = new NBTTagCompound();
        c.writeToNBT(t);
        TileArcaneChest back = new TileArcaneChest();
        back.readFromNBT(t);
        SelfTest.check(all(back).equals(all(c)) && back.items() == c.items() && back.kinds() == 243, "saved and loaded, it holds the same (" + back.kinds() + " kinds, " + back.items() + " items)");
        NBTTagCompound bad = t.getCompoundTag("Chest")
            .getTagList("Kinds", 10)
            .getCompoundTagAt(0);
        bad.setShort("id", (short) 31_999);
        back.readFromNBT(t);
        NBTTagCompound again = new NBTTagCompound();
        back.writeToNBT(again);
        boolean kept = false;
        for (int i = 0; i < 243; i++) kept |= again.getCompoundTag("Chest")
            .getTagList("Kinds", 10)
            .getCompoundTagAt(i)
            .getShort("id") == 31_999;
        SelfTest.check(kept && back.kinds() == 243 && back.put(kind(500, 1), 1, true) == 0, "an item whose mod is gone stays in it, for when the mod is back");
    }

    int held() {
        return player.inventory.getItemStack() == null ? 0 : player.inventory.getItemStack().stackSize;
    }

    void clicks() {
        TileArcaneChest c = chest(bx + 2, bz);
        c.put(new ItemStack(Items.iron_ingot), 1000, false);
        c.put(new ItemStack(Items.iron_sword), 3, false);
        player.setPosition(bx + 2.5, y + 1, bz + 1.5);
        ChestMenu m = (ChestMenu) ChestMenu.server(player, world, bx + 2, y, bz);
        int iron = c.cells[c.find(new ItemStack(Items.iron_ingot))].id, sword = c.cells[c.find(new ItemStack(Items.iron_sword))].id;
        m.apply(player, ChestMenu.TAKE, iron, 0, null, null);
        int a = held();
        m.apply(player, ChestMenu.TAKE, iron, 0, null, null); // the hand is full: nothing
        m.apply(player, ChestMenu.PUT, 0, 1, null, null);
        int b = held();
        m.apply(player, ChestMenu.TAKE, iron, 3, null, null);
        int d = held();
        m.apply(player, ChestMenu.PUT, 0, 0, null, null);
        SelfTest.check(a == 64 && b == 63 && d == 64 && held() == 0 && c.items() == 1003, "clicks take a stack, put one back, take one more and put all back (" + a + ", " + b + ", " + d + ")");
        m.apply(player, ChestMenu.TAKE, iron, 1, null, null);
        int half = held();
        m.apply(player, ChestMenu.PUT, 0, 0, null, null);
        m.apply(player, ChestMenu.TAKE, sword, 0, null, null);
        int one = held();
        m.apply(player, ChestMenu.PUT, 0, 0, null, null);
        m.apply(player, ChestMenu.TAKE, iron, 2, null, null);
        int own = 0;
        for (ItemStack s : player.inventory.mainInventory) own += s == null ? 0 : s.stackSize;
        SelfTest.check(half == 32 && one == 1 && own == 64 && c.items() == 939, "half a stack, one sword at a time, a shift-click into the inventory (" + half + ", " + one + ", " + own + ")");
        java.util.Arrays.fill(player.inventory.mainInventory, null);
        player.inventory.mainInventory[0] = new ItemStack(Items.iron_ingot, 10);
        player.inventory.mainInventory[12] = new ItemStack(Items.iron_ingot, 20);
        player.inventory.mainInventory[13] = new ItemStack(Items.apple, 5);
        m.apply(player, ChestMenu.MATCH, 0, 0, null, null);
        SelfTest.check(c.items() == 959 && player.inventory.mainInventory[0] != null && player.inventory.mainInventory[12] == null && player.inventory.mainInventory[13] != null,
            "Fill puts in what it already holds, not the hotbar and not other things");
        m.transferStackInSlot(player, 4);
        SelfTest.check(c.items() == 964 && player.inventory.mainInventory[13] == null, "a shift-click in the inventory puts a stack in");
        m.apply(player, ChestMenu.TAKE, 9999, 0, null, null);
        m.apply(player, ChestMenu.TAKE, iron, 77, null, null);
        player.inventory.setItemStack(null);
        long left = c.items();
        c.take(c.find(new ItemStack(Items.iron_sword)), 3);
        c.put(new ItemStack(Items.diamond), 9, false);
        m.apply(player, ChestMenu.TAKE, sword, 0, null, null);
        SelfTest.check(held() == 0 && c.items() == left + 6, "a click on what has just gone takes nothing else");
        m.onContainerClosed(player);
        java.util.Arrays.fill(player.inventory.mainInventory, null);
    }

    void slots() {
        TileArcaneChest c = chest(bx + 4, bz);
        c.put(new ItemStack(Items.iron_ingot), 100, false);
        c.put(new ItemStack(Items.gold_ingot), 1, false);
        ItemStack v = c.getStackInSlot(0);
        ItemStack was = v.copy(), out = c.decrStackSize(0, 1);
        c.setInventorySlotContents(0, was); // a hopper that couldn't pass it on
        SelfTest.check(v.stackSize == 64 && out.stackSize == 1 && c.items() == 101, "a hopper's take that is put back changes nothing (" + c.items() + " of 101)");
        was = c.getStackInSlot(1)
            .copy();
        c.decrStackSize(1, 1);
        c.setInventorySlotContents(1, was);
        SelfTest.check(c.items() == 101 && c.kinds() == 2, "nor with the last of a kind (" + c.items() + ", " + c.kinds() + " kinds)");
        c.getStackInSlot(0).stackSize -= 24;
        c.markDirty();
        SelfTest.check(c.items() == 77, "a stack made smaller in place is taken (" + c.items() + " of 77)");
        c.put(new ItemStack(Items.iron_ingot), 500, false);
        c.setInventorySlotContents(0, null);
        SelfTest.check(c.items() == 577 - 64, "a slot emptied without a look loses what it showed (" + c.items() + ")");
        c.setInventorySlotContents(0, new ItemStack(Items.diamond, 10));
        SelfTest.check(c.items() == 577 - 128 + 10 && c.find(new ItemStack(Items.diamond)) >= 0, "another item written into a slot takes the place of what it showed (" + c.items() + ")");
        c.setInventorySlotContents(TileArcaneChest.IN, new ItemStack(Items.apple, 64));
        int[] s = c.getAccessibleSlotsFromSide(0);
        SelfTest.check(c.items() == 577 - 128 + 74 && s.length == 5 && s[4] == TileArcaneChest.IN && c.getStackInSlot(TileArcaneChest.IN) == null, "the last slot takes anything; a hopper looks at "
            + s.length + " slots for 4 kinds");
        c.put(kind(1, 1), 7, false);
        c.put(kind(3, 1), 9, false);
        SelfTest.check(c.manyPeek(new ItemStack(Items.paper), true)
            .size() == 2 && c.manyPeek(kind(3, 1), false)
                .get(0).stackSize == 9 && c.manyExtract(kind(3, 1), 100).stackSize == 9 && c.manyExtract(kind(3, 1), 1) == null && c.manyPeek()
                    .size() == 5 && c.manyPeekSome(2, null)
                        .size() == 2,
            "a pipe finds an item with any tag or just that one, and gets whole amounts");
    }

    /** What lies on the ground there, taken up. */
    ItemStack dropped(int x, int z) {
        ItemStack s = null;
        for (Object o : world.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(x - 1, y - 2, z - 1, x + 2, y + 3, z + 2))) {
            s = ((EntityItem) o).getEntityItem();
            ((EntityItem) o).setDead();
        }
        return s;
    }

    void place(ItemStack s, int x, int z) {
        ((ItemBlockArcaneChest) s.getItem()).placeBlockAt(s, player, world, x, y, z, 1, 0, 0, 0, 0);
        placed.add(new int[] { x, y, z });
    }

    void item() {
        TileArcaneChest c = chest(bx + 6, bz);
        for (int i = 0; i < 100; i++) c.put(kind(i, 1), 100 + i, false);
        String was = all(c);
        long n = c.items();
        world.func_147480_a(bx + 6, y, bz, true);
        ItemStack s = dropped(bx + 6, bz);
        int bytes = 0;
        try {
            java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
            net.minecraft.nbt.CompressedStreamTools.write(s.getTagCompound(), new java.io.DataOutputStream(b));
            bytes = b.size();
        } catch (Exception e) {
            SelfTest.check(false, "the item's tag can be written");
        }
        SelfTest.check(s != null && s.getItem() == Item.getItemFromBlock(ModBlocks.arcaneChest) && s.getMaxStackSize() == 1 && s.getTagCompound()
            .getInteger("Kinds") == 100 && bytes < 1200, "broken, it drops as one item that says what is in it; its tag is " + bytes + " bytes with 100 kinds in it");
        ItemStack copy = s.copy();
        place(s, bx + 8, bz);
        TileArcaneChest d = (TileArcaneChest) world.getTileEntity(bx + 8, y, bz);
        SelfTest.check(all(before(d)).equals(was) && d.items() == n, "placed again it holds the same (" + d.items() + " of " + n + ")");
        place(copy, bx + 10, bz);
        SelfTest.check(((TileArcaneChest) world.getTileEntity(bx + 10, y, bz)).isEmpty(), "a copy of that item is an empty chest");
        ItemStack held = d.toItem();
        place(held, bx + 12, bz);
        world.func_147480_a(bx + 12, y, bz, true);
        ItemStack two = dropped(bx + 12, bz);
        place(two, bx + 12, bz);
        SelfTest.check(all(before((TileArcaneChest) world.getTileEntity(bx + 12, y, bz))).equals(was), "placed and broken at once it still has it all");
        place(new ItemStack(ModBlocks.arcaneChest), bx + 14, bz);
        world.func_147480_a(bx + 14, y, bz, true);
        ItemStack empty = dropped(bx + 14, bz);
        SelfTest.check(empty != null && !empty.hasTagCompound() && empty.getMaxStackSize() == 64, "an empty one has no tag and stacks");
        int size = ChestVault.get()
            .size();
        ItemStack kept = ((TileArcaneChest) world.getTileEntity(bx + 12, y, bz)).toItem();
        NBTTagCompound t = new NBTTagCompound();
        ChestVault.get()
            .writeToNBT(t);
        ChestVault v = new ChestVault("test");
        v.readFromNBT(t);
        SelfTest.check(v.size() == size + 1 && v.take(ItemBlockArcaneChest.id(kept))
            .getTagList("Kinds", 10)
            .tagCount() == 100, "what chests hold as items is saved with the world");
        ChestVault.get()
            .take(ItemBlockArcaneChest.id(kept));
    }

    /** With what it was placed with in it. */
    static TileArcaneChest before(TileArcaneChest c) {
        c.kinds();
        return c;
    }

    void recipe() {
        List<String> found = new ArrayList<>();
        ItemStack out = new ItemStack(ModBlocks.arcaneChest);
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) if (((IRecipe) o).getRecipeOutput() != null && ((IRecipe) o).getRecipeOutput()
                .isItemEqual(out)) found.add(o.getClass()
                    .getSimpleName());
        Block iron = GameRegistry.findBlock("IronChest", "BlockIronChest");
        String parts = iron == null ? "" : new ItemStack(iron, 1, 6).getDisplayName() + ", " + new ItemStack(iron, 1, 9).getDisplayName();
        SelfTest.check(found.size() == 1 && Item.getItemFromBlock(ModBlocks.arcaneChest) != null, "one recipe by hand, from " + parts + " (" + found + ")");
        if (cpw.mods.fml.common.Loader.isModLoaded("gregtech")) Gt.assembler(out);
    }

    static final class Gt {

        static void assembler(ItemStack out) {
            int n = 0;
            String s = "";
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes()) if (r.mOutputs.length > 0 && r.mOutputs[0] != null && r.mOutputs[0].isItemEqual(out)) {
                n++;
                StringBuilder b = new StringBuilder();
                for (ItemStack i : r.mInputs) b.append(i == null ? "null" : i.stackSize + " " + i.getDisplayName())
                    .append(", ");
                s = b + "" + r.mEUt + " EU/t, " + r.mDuration + " ticks";
            }
            SelfTest.check(n >= 1, "and one in the assembler: " + s);
        }
    }

    static int bytes(TileEntity te) throws Exception {
        NBTTagCompound t = BarrelSkinSelfTest.packetNbt(te.getDescriptionPacket());
        if (t == null) return 0;
        java.io.ByteArrayOutputStream b = new java.io.ByteArrayOutputStream();
        net.minecraft.nbt.CompressedStreamTools.write(t, new java.io.DataOutputStream(b));
        return b.size();
    }

    /** What 243 stacks cost here and in a Compressed Chest: a tick, a hopper's item, the packet to every player near by. */
    void perf() throws Exception {
        TileArcaneChest c = chest(bx + 16, bz);
        for (int i = 0; i < 243; i++) c.put(kind(i, 1), 64, false);
        ItemStack one = kind(77, 1);
        long[] ours = new long[2], theirs = new long[2];
        Block rival = GameRegistry.findBlock("avaritiaddons", "CompressedChest");
        IInventory r = null;
        if (rival != null) {
            world.setBlock(bx + 18, y, bz, rival, 0, 3);
            placed.add(new int[] { bx + 18, y, bz });
            r = (IInventory) world.getTileEntity(bx + 18, y, bz);
            for (int i = 0; i < 243; i++) r.setInventorySlotContents(i, kind(i, i == 77 ? 1 : 64));
        }
        for (int round = 0; round < 6; round++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < 2000; i++) { // one in and out again, as hoppers would
                if (c.canInsertItem(TileArcaneChest.IN, one, 1)) c.setInventorySlotContents(TileArcaneChest.IN, one);
                c.take(c.find(one), 1);
            }
            ours[1] = System.nanoTime() - t0;
            if (r == null) continue;
            t0 = System.nanoTime();
            for (int i = 0; i < 2000; i++) ((TileEntity) r).updateEntity();
            theirs[0] = System.nanoTime() - t0;
            t0 = System.nanoTime();
            for (int i = 0; i < 2000; i++) for (int k = 0; k < r.getSizeInventory(); k++) { // the first slot with room for it
                ItemStack in = r.getStackInSlot(k);
                if (in != null && in.stackSize < 64 && in.isItemEqual(one) && ItemStack.areItemStackTagsEqual(in, one)) {
                    in.stackSize++;
                    in.stackSize--;
                    break;
                }
            }
            theirs[1] = System.nanoTime() - t0;
        }
        boolean ticks = c.canUpdate();
        SelfTest.check(!ticks, String.format("with 243 kinds it has no tick at all; an item in and out takes %.2f us; players near by get %d bytes for it", ours[1] / 2e6, bytes(c)));
        if (r == null) SelfTest.log("arcanechest: no Compressed Chest here to compare with");
        else SelfTest.check(((TileEntity) r).canUpdate() && theirs[0] > 0 && bytes(c) < bytes((TileEntity) r), String.format(
            "a Compressed Chest with 243 stacks ticks (%.2f us each), a hopper's search takes %.2f us, and its packet is %,d bytes against %d", theirs[0] / 2e6, theirs[1] / 2e6,
            bytes((TileEntity) r), bytes(c)));
    }

    // ---- hoppers and pipes ---------------------------------------------------------------------------------------------------

    TileArcaneChest low, from;
    TileBarrel to;

    void moving() {
        low = chest(bx, bz + 4);
        world.setBlock(bx, y + 1, bz + 4, Blocks.hopper, 0, 3);
        placed.add(new int[] { bx, y + 1, bz + 4 });
        IInventory h = (IInventory) world.getTileEntity(bx, y + 1, bz + 4);
        h.setInventorySlotContents(0, new ItemStack(Items.apple, 5));
        h.setInventorySlotContents(1, new ItemStack(Items.iron_sword));
        world.setBlock(bx, y - 1, bz + 4, Blocks.hopper, 0, 3);
        placed.add(new int[] { bx, y - 1, bz + 4 });
        from = chest(bx + 4, bz + 4);
        from.put(new ItemStack(Items.iron_ingot), 2000, false);
        from.put(new ItemStack(Items.gold_ingot), 300, false);
        world.setBlock(bx + 5, y, bz + 4, ModBlocks.itemPipe, 5, 3);
        placed.add(new int[] { bx + 5, y, bz + 4 });
        ModBlocks.itemPipe.onBlockPlacedBy(world, bx + 5, y, bz + 4, player, new ItemStack(ModBlocks.itemPipe, 1, 5));
        world.setBlock(bx + 6, y, bz + 4, ModBlocks.arcaneChest, 0, 3);
        placed.add(new int[] { bx + 6, y, bz + 4 });
        TilePipe p = (TilePipe) world.getTileEntity(bx + 5, y, bz + 4);
        TilePipe.refresh(p);
        p.face(ForgeDirection.WEST.ordinal()).mode = FaceMode.EXTRACT;
        p.face(ForgeDirection.EAST.ordinal()).mode = FaceMode.INSERT;
        p.faceChanged();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SelfTest.keepLoaded(world, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 2, (bz >> 4) + 1);
        if (++ticks < 200) return;
        FMLCommonHandler.instance()
            .bus()
            .unregister(this);
        run("moving", () -> {
            IInventory under = (IInventory) world.getTileEntity(bx, y - 1, bz + 4), over = (IInventory) world.getTileEntity(bx, y + 1, bz + 4);
            int below = 0, above = 0;
            for (int i = 0; i < 5; i++) {
                below += under.getStackInSlot(i) == null ? 0 : under.getStackInSlot(i).stackSize;
                above += over.getStackInSlot(i) == null ? 0 : over.getStackInSlot(i).stackSize;
            }
            SelfTest.check(above == 0 && below == 6 && low.isEmpty(), "a hopper above fills it and one below empties it, none lost (" + above + " above, " + low.items() + " in it, " + below + " below)");
            TileArcaneChest far = (TileArcaneChest) world.getTileEntity(bx + 6, y, bz + 4);
            SelfTest.check(far.items() == 2300 && far.kinds() == 2 && from.isEmpty(), "a Valier pipe moves all of it to another chest (" + from.items() + " left, " + far.items() + " there)");
        });
        for (int[] p : placed) {
            TileEntity te = world.getTileEntity(p[0], p[1], p[2]);
            if (te instanceof TileArcaneChest) ((TileArcaneChest) te).pickedUp = true;
            else if (te instanceof IInventory) for (int i = 0; i < ((IInventory) te).getSizeInventory(); i++) ((IInventory) te).setInventorySlotContents(i, null);
            world.setBlockToAir(p[0], p[1], p[2]);
        }
        run("leaving", this::leave);
        SelfTest.summary();
    }

    // ---- over a restart --------------------------------------------------------------------------------------------------------

    /** Leaves one standing, and one as an item in a chest, for the next run in this world. */
    void leave() {
        for (int k = 0; k < 2; k++) {
            world.setBlock(bx + 20 + k * 2, y, bz, ModBlocks.arcaneChest, 0, 3);
            TileArcaneChest c = (TileArcaneChest) world.getTileEntity(bx + 20 + k * 2, y, bz);
            for (int i = 0; i < 200; i++) c.put(kind(i, 1), 1000 + i + k, false);
            if (k == 0) continue;
            ItemStack s = c.toItem();
            c.pickedUp = true;
            world.setBlock(bx + 22, y, bz, Blocks.chest, 0, 3);
            ((IInventory) world.getTileEntity(bx + 22, y, bz)).setInventorySlotContents(0, s);
        }
    }

    void last() {
        TileEntity a = world.getTileEntity(bx + 20, y, bz), b = world.getTileEntity(bx + 22, y, bz);
        if (!(a instanceof TileArcaneChest) || !(b instanceof IInventory)) {
            SelfTest.log("arcanechest: nothing from an earlier run in this world");
            return;
        }
        ItemStack s = ((IInventory) b).getStackInSlot(0);
        ((IInventory) b).setInventorySlotContents(0, null);
        place(s, bx + 24, bz);
        TileArcaneChest[] both = { (TileArcaneChest) a, (TileArcaneChest) world.getTileEntity(bx + 24, y, bz) };
        for (int k = 0; k < 2; k++) {
            boolean right = before(both[k]).kinds() == 200;
            for (int i = 0; i < 200; i++) {
                int at = both[k].find(kind(i, 1));
                right &= at >= 0 && both[k].cells[at].count == 1000 + i + k;
            }
            SelfTest.check(right, (k == 0 ? "after a restart it holds what it held" : "and so does one that was an item") + " (" + both[k].kinds() + " kinds, " + both[k].items() + " items)");
        }
    }
}
