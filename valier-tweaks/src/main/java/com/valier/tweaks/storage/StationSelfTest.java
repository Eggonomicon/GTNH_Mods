package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.Loader;
import tconstruct.tools.TinkerTools;
import tconstruct.tools.inventory.CraftingStationContainer;
import tconstruct.tools.logic.CraftingStationLogic;

/** Part of {@code selftest arcanechest} (2.32.2): a Tinkers' crafting station beside an Arcane Compressed Chest, clicked as a player would. */
final class StationSelfTest {

    private static final int OWN = 10, SIDE = 46, NONE = -999;

    final ChestSelfTest t;
    final int x, y, z;
    final EntityPlayer player;
    /** What the player threw. */
    final List<ItemStack> thrown = new ArrayList<>();
    TileArcaneChest chest;
    CraftingStationLogic station;
    CraftingStationContainer menu;

    StationSelfTest(ChestSelfTest t) {
        this.t = t;
        x = t.bx + 8;
        y = t.y;
        z = t.bz + 8;
        player = new EntityPlayer(t.world, new GameProfile(ChestSelfTest.OWNER, "StationTester")) {

            @Override
            public void addChatMessage(IChatComponent m) {}

            @Override
            public boolean canCommandSenderUseCommand(int level, String command) {
                return false;
            }

            @Override
            public ChunkCoordinates getPlayerCoordinates() {
                return new ChunkCoordinates(x, y, z);
            }

            @Override
            public EntityItem func_146097_a(ItemStack s, boolean scatter, boolean named) {
                if (s != null && s.stackSize > 0) thrown.add(s.copy());
                return null;
            }
        };
        player.setPosition(x + .5, y, z + 1.5);
    }

    void open() {
        menu = (CraftingStationContainer) station.getGuiContainer(player.inventory, t.world, x, y, z);
        player.openContainer = menu;
    }

    ItemStack click(int slot, int button, int mode) {
        return menu.slotClick(slot, button, mode, player);
    }

    /** The menu's slot for that item in the chest, or the first empty one. */
    int at(ItemStack s) {
        for (int i = SIDE; i < menu.inventorySlots.size(); i++) {
            ItemStack o = ((Slot) menu.inventorySlots.get(i)).getStack();
            if (s == null ? o == null : o != null && o.isItemEqual(s) && ItemStack.areItemStackTagsEqual(o, s)) return i;
        }
        return NONE;
    }

    int held() {
        return player.inventory.getItemStack() == null ? 0 : player.inventory.getItemStack().stackSize;
    }

    int own(Item item) {
        int n = 0;
        for (ItemStack s : player.inventory.mainInventory) n += s != null && s.getItem() == item ? s.stackSize : 0;
        return n;
    }

    long in(Item item) {
        long n = 0;
        for (TileArcaneChest.Cell c : chest.cells) n += c != null && c.one.getItem() == item ? c.count : 0;
        return n;
    }

    void clean() {
        player.inventory.setItemStack(null);
        java.util.Arrays.fill(player.inventory.mainInventory, null);
        for (int i = 0; i < 10; i++) ((IInventory) station).setInventorySlotContents(i, null);
        thrown.clear();
    }

    void run() {
        chest = t.chest(x + 1, z);
        t.world.setBlock(x, y, z, TinkerTools.craftingStationWood, 0, 3);
        t.placed.add(new int[] { x, y, z });
        station = (CraftingStationLogic) t.world.getTileEntity(x, y, z);
        ItemStack iron = new ItemStack(Items.iron_ingot), gold = new ItemStack(Items.gold_ingot), sword = new ItemStack(Items.iron_sword), gem = new ItemStack(Items.diamond);
        chest.put(iron, 1000, false);
        chest.put(gold, 5, false);
        chest.put(sword, 3, false);
        open();
        int fe = at(iron);
        SelfTest.check(station.chest != null && station.chest.get() == chest && fe >= SIDE && menu.getSlot(fe).getStack().stackSize == 1000 && at(gold) >= SIDE && menu.inventorySlots.size() == SIDE + 54
            && menu.canInteractWith(player), "a Tinkers' crafting station beside it shows the chest, all 1000 of a kind in one slot (" + (menu.inventorySlots.size() - SIDE) + " slots)");
        click(fe, 0, 0);
        int a = held();
        long b = chest.items();
        click(at(null), 0, 0); // iron has its place already
        int c = held();
        click(fe, 0, 0);
        click(fe, 1, 0);
        int d = held();
        click(fe, 0, 0);
        SelfTest.check(a == 64 && b == 944 && c == 64 && d == 32 && held() == 0 && chest.items() == 1008, "a click takes a stack, a right-click half, and only its own slot takes it back (" + a + ", " + b
            + ", " + c + ", " + d + ")");
        click(fe, 0, 1);
        int e = own(Items.iron_ingot);
        for (int i = OWN; i < SIDE; i++) if (menu.getSlot(i).getHasStack()) click(i, 0, 1);
        SelfTest.check(e == 64 && own(Items.iron_ingot) == 0 && chest.items() == 1008, "a shift-click takes one stack, and puts it back (" + e + ")");
        click(at(sword), 0, 1);
        int f = own(Items.iron_sword);
        for (int i = OWN; i < SIDE; i++) if (menu.getSlot(i).getHasStack()) click(i, 0, 1);
        SelfTest.check(f == 1 && in(Items.iron_sword) == 3, "tools too, one at a time and back onto the others (" + f + ")");
        player.inventory.setItemStack(new ItemStack(Items.diamond, 7));
        int free = at(null);
        click(free, 0, 0);
        SelfTest.check(held() == 0 && at(gem) == free && in(Items.diamond) == 7 && chest.kinds() == 4, "a new kind stays in the slot it was put in");
        player.inventory.setItemStack(new ItemStack(Items.apple, 10));
        boolean drag = menu.canDragIntoSlot(menu.getSlot(at(null)));
        player.inventory.setItemStack(null);
        // nine ingots dragged over the grid, and blocks of iron made by shift-click: the chest has that kind, so they go there
        chest.put(new ItemStack(Blocks.iron_block), 2000, false);
        // the pack has no such recipe by hand, so one just for this
        IRecipe recipe = new ShapedOreRecipe(Blocks.iron_block, "III", "III", "III", 'I', Items.iron_ingot);
        List<IRecipe> recipes = CraftingManager.getInstance()
            .getRecipeList();
        recipes.add(recipe);
        click(fe, 0, 0);
        click(NONE, 0, 5);
        for (int i = 1; i < 10; i++) click(i, 1, 5); // the whole stack, 7 each
        click(NONE, 2, 5);
        click(fe, 0, 0);
        ItemStack out = menu.getSlot(0)
            .getStack();
        long before = in(Items.iron_ingot);
        click(0, 0, 1);
        long made = in(Item.getItemFromBlock(Blocks.iron_block)) - 2000;
        SelfTest.check(!drag && out != null && out.getItem() == Item.getItemFromBlock(Blocks.iron_block) && made == 7 && before == 1000 - 63, "crafting from it works: " + made + " blocks of iron from "
            + (1000 - before) + " ingots went into the chest");
        recipes.remove(recipe);
        clean();
        menu.onContainerClosed(player);
        if (Loader.isModLoaded("bogosorter")) Sorter.run(this);
        random();
        open();
        chest.pickedUp = true;
        t.world.setBlockToAir(x + 1, y, z);
        long there = chest.items();
        player.inventory.setItemStack(new ItemStack(Items.apple, 10));
        click(SIDE + 20, 0, 0);
        SelfTest.check(!menu.canInteractWith(player) && held() == 10 && chest.items() == there, "when the chest goes, the station closes and nothing goes into it any more");
        clean();
    }

    /** The pack's sorter: its button in the station, and its keys. */
    static final class Sorter {

        static void run(StationSelfTest s) {
            for (int i = 0; i < 60; i++) s.chest.put(ChestSelfTest.kind(i * 7 % 60, 1), 300 + i, false);
            s.chest.take(s.chest.find(ChestSelfTest.kind(7, 1)), 9999);
            s.open();
            ChestMenu other = (ChestMenu) ChestMenu.server(s.player, s.t.world, s.x + 1, s.y, s.z);
            String was = ChestSelfTest.all(s.chest);
            long n = s.chest.items();
            sort(s);
            boolean order = true;
            Item last = null;
            java.util.Set<Item> seen = new java.util.HashSet<>();
            for (TileArcaneChest.Cell c : s.chest.cells) {
                if (c == null || c.one.getItem() == last) continue;
                order &= seen.add(last = c.one.getItem());
            }
            SelfTest.check(ChestSelfTest.all(s.chest)
                .equals(was) && s.chest.items() == n && s.own(Items.iron_ingot) + s.own(Items.paper) == 0 && s.thrown.isEmpty() && order && s.chest.cells[0] != null && s.chest.cells[s.chest.kinds() - 1] != null,
                "the pack's sort button puts its " + s.chest.kinds() + " kinds in order and leaves every item in (" + s.chest.items() + " of " + n + ", " + s.thrown.size() + " thrown out)");
            other.onContainerClosed(s.player);
            int fe = s.at(new ItemStack(Items.iron_ingot));
            com.cleanroommc.bogosorter.ShortcutHandler.dropItems(s.player, s.menu, slot(s, fe), true);
            int thrown = s.thrown.isEmpty() ? 0 : s.thrown.get(0).stackSize;
            com.cleanroommc.bogosorter.ShortcutHandler.moveSingleItem(s.player, s.menu, slot(s, fe), false);
            SelfTest.check(s.thrown.size() == 1 && thrown == 64 && s.own(Items.iron_ingot) == 1 && s.chest.items() == n - 65, "its drop key drops one stack and its move key moves one (" + thrown + ", "
                + s.own(Items.iron_ingot) + ")");
            s.clean();
            n = s.chest.items();
            com.cleanroommc.bogosorter.ShortcutHandler.moveAllItems(s.player, s.menu, slot(s, fe), false);
            int own = 0;
            for (ItemStack o : s.player.inventory.mainInventory) own += o == null ? 0 : o.stackSize;
            SelfTest.check(own > 0 && s.chest.items() == n - own, "its move-all key fills the inventory and the chest has exactly that less (" + own + ")");
            s.clean();
        }

        static com.cleanroommc.bogosorter.mixins.early.minecraft.SlotAccessor slot(StationSelfTest s, int i) {
            return com.cleanroommc.bogosorter.BogoSortAPI.INSTANCE.getSlot(s.menu.getSlot(i));
        }

        static void keys(StationSelfTest s, int slot, Random r) {
            if (r.nextBoolean()) com.cleanroommc.bogosorter.ShortcutHandler.moveSingleItem(s.player, s.menu, slot(s, slot), r.nextBoolean());
            else if (r.nextInt(3) > 0) com.cleanroommc.bogosorter.ShortcutHandler.moveAllItems(s.player, s.menu, slot(s, slot), r.nextBoolean());
            else if (slot >= SIDE) com.cleanroommc.bogosorter.ShortcutHandler.dropItems(s.player, s.menu, slot(s, slot), r.nextBoolean());
        }

        static void sort(StationSelfTest s) {
            new com.cleanroommc.bogosorter.common.sort.SortHandler(s.player, s.menu, new ArrayList<>(), new ArrayList<>(), new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>()).sort(SIDE);
        }
    }

    private static void add(Map<String, Long> m, ItemStack s) {
        if (s != null && s.stackSize > 0) m.merge(s.getUnlocalizedName() + ":" + s.getItemDamage() + s.getTagCompound(), (long) s.stackSize, Long::sum);
    }

    Map<String, Long> everything() {
        Map<String, Long> m = new HashMap<>();
        for (TileArcaneChest.Cell c : chest.cells) if (c != null) add(m, c.stack(c.count));
        for (ItemStack s : player.inventory.mainInventory) add(m, s);
        for (int i = 1; i < 10; i++) add(m, ((IInventory) station).getStackInSlot(i));
        add(m, player.inventory.getItemStack());
        for (ItemStack s : thrown) add(m, s);
        return m;
    }

    /** Clicks of every sort anywhere but on the result, hoppers and pipes between them: every item is counted after each. */
    private void random() {
        for (int k = 0; k < TileArcaneChest.KINDS; k++) if (chest.cells[k] != null) chest.take(k, 99_999);
        clean();
        Random r = new Random(2322);
        for (int i = 0; i < 24; i++) chest.put(ChestSelfTest.kind(i, 1), i < 3 ? TileArcaneChest.EACH - 20 * i : 1 + r.nextInt(300), false);
        for (int i = 0; i < 4; i++) chest.put(new ItemStack(Items.iron_sword, 1, i), 1 + i, false);
        for (int i = 0; i < 9; i++) player.inventory.mainInventory[i * 3] = i < 6 ? ChestSelfTest.kind(20 + i, 1 + r.nextInt(64)) : new ItemStack(Items.iron_sword, 1, i - 4);
        open();
        Map<String, Long> was = everything();
        boolean sorter = Loader.isModLoaded("bogosorter");
        String wrong = null;
        int clicks = 30_000, sorts = 0;
        long used = 0;
        for (int i = 0; i < clicks && wrong == null; i++) {
            int size = menu.inventorySlots.size(), slot = r.nextInt(5) == 0 ? 1 + r.nextInt(9) : r.nextInt(3) == 0 ? OWN + r.nextInt(36) : SIDE + r.nextInt(Math.min(40, size - SIDE));
            int what = r.nextInt(100);
            String did = what + " at " + slot;
            long t0 = System.nanoTime();
            if (what < 45) click(slot, r.nextInt(2), 0);
            else if (what < 62) click(slot, 0, 1);
            else if (what < 70) click(slot, r.nextInt(9), 2);
            else if (what < 73) click(slot, r.nextInt(2), 4);
            else if (what < 83) {
                int b = r.nextInt(2);
                click(NONE, b * 4, 5);
                for (int k = 0; k < 6; k++) {
                    int to = r.nextBoolean() ? SIDE + r.nextInt(40) : 1 + r.nextInt(45);
                    Slot s = menu.getSlot(to);
                    ItemStack h = player.inventory.getItemStack(); // as the screen asks first
                    if (h != null && Container.func_94527_a(s, h, true) && s.isItemValid(h) && menu.canDragIntoSlot(s)) click(to, b * 4 + 1, 5);
                }
                click(NONE, b * 4 + 2, 5);
            } else if (what < 90) click(slot, r.nextInt(2), 6);
            else if (what < 93) menu.dumpCraftingGrid();
            else if (what < 95) { // as others use the chest meanwhile
                int k = r.nextInt(30);
                ItemStack o = chest.decrStackSize(k, 1 + r.nextInt(64));
                if (o != null) thrown.add(o);
            } else if (what < 97 && !thrown.isEmpty()) {
                ItemStack o = thrown.get(thrown.size() - 1);
                if (chest.canInsertItem(TileArcaneChest.IN, o, 1)) {
                    chest.setInventorySlotContents(TileArcaneChest.IN, o.copy());
                    thrown.remove(thrown.size() - 1);
                }
            } else if (what == 97 && sorter) {
                sorts++;
                Sorter.sort(this);
            } else if (what == 98 && sorter) Sorter.keys(this, slot, r);
            else if (what == 99) open();
            menu.detectAndSendChanges();
            used += System.nanoTime() - t0;
            if (!everything().equals(was)) wrong = did + ", click " + i + ": " + was + " became " + everything();
            java.util.Set<TileBarrelController.Key> once = new java.util.HashSet<>();
            long n = 0;
            for (TileArcaneChest.Cell c : chest.cells) if (c != null) {
                if (!once.add(c.key) || c.count <= 0 || c.count > TileArcaneChest.EACH) wrong = did + ": a kind twice, or a wrong count";
                n += c.count;
            }
            if (n != chest.items() || once.size() != chest.kinds()) wrong = did + ": its own count is off";
        }
        int dropped = 0;
        for (Object o : t.world.getEntitiesWithinAABB(EntityItem.class, net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 2, y - 3, z - 2, x + 4, y + 4, z + 3))) dropped++;
        SelfTest.check(wrong == null && dropped == 0, wrong != null ? "every item stays through random clicks: " + wrong
            : "every item stays through " + clicks + " random clicks of every sort, " + sorts + " sorts, hoppers and pipes between them (" + used / clicks / 1000 + " us each, with the menu's look at its slots)");
        long t0 = System.nanoTime();
        for (int i = 0; i < 2000; i++) {
            menu.canInteractWith(player);
            menu.detectAndSendChanges();
        }
        SelfTest.log(String.format("arcanechest: an open station costs %.1f us a tick", (System.nanoTime() - t0) / 2e6));
        clean();
    }
}
