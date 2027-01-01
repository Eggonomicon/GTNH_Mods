package com.valier.tweaks.storage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.SelfTest;

import cpw.mods.fml.common.Loader;
import tconstruct.tools.TinkerTools;
import tconstruct.tools.logic.CraftingStationLogic;

/** Part of {@code selftest arcanechest} (2.32.3): a Tinkers' crafting station beside a Valier Barrel, and beside a Barrel Controller. */
final class BarrelStationSelfTest extends StationSelfTest {

    private static final ItemStack IRON = new ItemStack(Items.iron_ingot), GOLD = new ItemStack(Items.gold_ingot), DIRT = new ItemStack(Blocks.dirt);

    TileBarrelController ctrl;
    final List<TileBarrel> barrels = new ArrayList<>();

    BarrelStationSelfTest(ChestSelfTest t) {
        super(t);
    }

    TileBarrel barrel(int dx, int dz, int tier) {
        t.world.setBlock(x + dx, y, z + dz, ModBlocks.barrel, tier, 3);
        t.placed.add(new int[] { x + dx, y, z + dz });
        TileBarrel b = (TileBarrel) t.world.getTileEntity(x + dx, y, z + dz);
        b.tier = tier;
        b.store();
        return b;
    }

    void gone(int dx, int dz) {
        t.world.removeTileEntity(x + dx, y, z + dz);
        t.world.setBlockToAir(x + dx, y, z + dz);
    }

    int shown(ItemStack s) {
        int i = at(s);
        return i == NONE ? 0 : menu.getSlot(i)
            .getStack().stackSize;
    }

    int mine(ItemStack s) {
        int n = 0;
        for (ItemStack o : player.inventory.mainInventory) n += o != null && o.isItemEqual(s) ? o.stackSize : 0;
        return n;
    }

    /** All of the player's own things shift-clicked into it. */
    void give() {
        for (int i = OWN; i < SIDE; i++) if (menu.getSlot(i)
            .getHasStack()) click(i, 0, 1);
    }

    @Override
    void run() {
        t.world.setBlock(x, y, z, TinkerTools.craftingStationWood, 0, 3);
        t.placed.add(new int[] { x, y, z });
        station = (CraftingStationLogic) t.world.getTileEntity(x, y, z);
        for (Object o : t.world.getEntitiesWithinAABB(EntityItem.class, net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 3, y - 4, z - 3, x + 12, y + 5, z + 12))) ((EntityItem) o).setDead();
        single();
        first();
        controller();
        random();
        perf();
        clean();
    }

    void single() {
        TileBarrel b = barrel(1, 0, BarrelTier.HV);
        BarrelStore st = b.store();
        st.insert(IRON, 5000, false);
        st.keep = 4990;
        open();
        SelfTest.check(station.chest != null && station.chest.get() == b && menu.inventorySlots.size() == SIDE + 1 && shown(IRON) == 5000 && menu.canInteractWith(player) && !b.isUseableByPlayer(player)
            && b.getAccessibleSlotsFromSide(1).length == 2, "a crafting station beside a Valier Barrel shows all 5000 it holds in one slot; to others it is the barrel it was");
        click(SIDE, 0, 0);
        int a = held();
        click(SIDE, 0, 0);
        click(SIDE, 0, 1);
        click(SIDE, 1, 0);
        SelfTest.check(a == 64 && held() == 32 && mine(IRON) == 64 && st.count() == 5000 - 96, "clicks take from it and put back, the keep amount too, as a click on the barrel does (" + st.count() + ")");
        click(SIDE, 0, 0);
        give();
        player.inventory.mainInventory[9] = DIRT.copy();
        click(OWN, 0, 1);
        SelfTest.check(st.count() == 5000 && mine(DIRT) == 1, "a shift-click puts iron in, and dirt stays with the player");
        clean();
        st.keep = 0;
        st.extract(4990, false, false);
        click(SIDE, 0, 1);
        boolean out = st.item() == null && at(null) == SIDE && mine(IRON) == 10;
        player.inventory.setItemStack(new ItemStack(Blocks.dirt, 20));
        click(SIDE, 0, 0);
        SelfTest.check(out && held() == 0 && st.count() == 20 && st.matches(DIRT) && shown(DIRT) == 20, "emptied, it takes another kind (" + st.count() + ")");
        clean();
        st.extract(20, false, false);
        st.insert(GOLD, 4, false);
        t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 21);
        SelfTest.check(shown(GOLD) == 4, "what a pipe brings meanwhile shows within a second");
        // full, with void overflow on
        st.voidOverflow = true;
        long cap = st.capacity();
        st.insert(GOLD, cap - 14, false);
        player.inventory.mainInventory[9] = new ItemStack(Items.gold_ingot, 64);
        click(OWN, 0, 1);
        int left = mine(GOLD);
        player.inventory.setItemStack(new ItemStack(Items.gold_ingot, 64));
        click(SIDE, 1, 0);
        SelfTest.check(st.count() == cap && left == 54 && held() == 64, "a full one takes what fits and the rest stays with the player, even with void overflow on (" + left + ", " + held() + ")");
        clean();
        st.voidOverflow = false;
        st.count = 3_000_000_000L;
        int s = shown(GOLD);
        click(SIDE, 0, 0);
        SelfTest.check(s == 1_000_000_000 && held() == 64 && st.count() == 2_999_999_936L, "3 billion show as 1 billion, and each click is exact (" + st.count() + ")");
        clean();
        gone(1, 0);
        SelfTest.check(!menu.canInteractWith(player), "when the barrel goes, the station closes");
        TileBarrel c = barrel(1, 0, BarrelTier.CREATIVE);
        c.store()
            .set(GOLD);
        open();
        click(SIDE, 0, 0);
        int g = held();
        click(SIDE, 0, 0);
        SelfTest.check(g == 64 && held() == 64 && c.store()
            .count() == BarrelStore.ENDLESS && shown(GOLD) == 1_000_000_000, "a Creative barrel gives a stack and stays as it is (" + g + ")");
        clean();
        gone(1, 0);
    }

    /** Which of its neighbours it uses. */
    void first() {
        TileBarrel b = barrel(-1, 0, BarrelTier.BASIC);
        b.store()
            .insert(IRON, 9, false);
        t.world.setBlock(x + 1, y, z, Blocks.chest, 0, 3);
        t.placed.add(new int[] { x + 1, y, z });
        open();
        boolean chest = station.chest.get() == t.world.getTileEntity(x + 1, y, z) && menu.inventorySlots.size() == SIDE + 27;
        gone(1, 0);
        open();
        boolean barrel = station.chest.get() == b;
        t.world.setBlock(x + 1, y, z, ModBlocks.barrelController, 0, 3);
        t.placed.add(new int[] { x + 1, y, z });
        ctrl = (TileBarrelController) t.world.getTileEntity(x + 1, y, z);
        open();
        boolean none = station.chest.get() == b; // the controller has nothing to show
        TileBarrel far = barrel(2, 0, BarrelTier.BASIC);
        far.store()
            .insert(GOLD, 3, false);
        open();
        SelfTest.check(chest && barrel && none && station.chest.get() == ctrl && shown(GOLD) == 3, "a chest beside the station comes first, as before, then a controller with barrels, then a barrel (" + chest + ", "
            + barrel + ", " + none + ")");
        gone(-1, 0);
        barrels.add(far);
    }

    void controller() {
        for (int i = 1; i < 40; i++) barrels.add(barrel(2 + i % 8, i / 8, BarrelTier.BASIC));
        barrels.get(1)
            .store()
            .insert(IRON, 4000, false);
        barrels.get(2)
            .store()
            .insert(IRON, 1000, false);
        BarrelStore log = barrels.get(3)
            .store();
        log.insert(new ItemStack(Blocks.log), 10, false);
        log.setLocked(true);
        log.extract(10, false, false);
        BarrelStore wood = barrels.get(4)
            .store();
        wood.insert(new ItemStack(Blocks.planks), 5, false);
        wood.ore = true;
        open();
        SelfTest.check(menu.inventorySlots.size() == SIDE + 3 && shown(IRON) == 5000 && shown(GOLD) == 3, "beside a controller it shows each kind once, with what all its barrels hold of it ("
            + (menu.inventorySlots.size() - SIDE) + " slots, iron " + shown(IRON) + ")");
        player.inventory.mainInventory[9] = new ItemStack(Blocks.log, 30);
        player.inventory.mainInventory[10] = new ItemStack(Blocks.planks, 7, 2);
        player.inventory.mainInventory[11] = new ItemStack(Blocks.dirt, 8);
        give();
        SelfTest.check(log.count() == 30 && wood.count() == 12 && mine(DIRT) == 8 && player.inventory.mainInventory[9] == null, "a shift-click finds the locked barrel and the one that takes other planks; dirt no barrel has stays ("
            + log.count() + ", " + wood.count() + ")");
        ctrl.fillEmpty = true;
        open();
        int slots = menu.inventorySlots.size();
        give();
        player.inventory.setItemStack(new ItemStack(Items.diamond, 5));
        int free = at(null);
        click(free, 0, 0);
        long dirt = 0, gems = 0;
        for (TileBarrel b : barrels) {
            dirt += b.store()
                .matches(DIRT) ? b.store()
                    .count() : 0;
            gems += b.store()
                .matches(new ItemStack(Items.diamond)) ? b.store()
                    .count() : 0;
        }
        SelfTest.check(slots == SIDE + 4 + 18 && dirt == 8 && gems == 5 && held() == 0 && at(new ItemStack(Items.diamond)) == free, "with fill empty barrels on, new kinds go into empty barrels (" + (slots - SIDE)
            + " slots, " + dirt + ", " + gems + ")");
        int fe = at(IRON);
        for (int i = 0; i < 70; i++) {
            click(fe, 0, 0);
            player.inventory.setItemStack(null);
        }
        SelfTest.check(shown(IRON) == 5000 - 70 * 64, "taking goes on from one barrel into the next (" + shown(IRON) + ")");
        if (Loader.isModLoaded("bogosorter")) {
            long n = total();
            Sorter.sort(this);
            SelfTest.check(total() == n && shown(IRON) == 520 && at(null) > SIDE + 5, "the pack's sort button only changes the order");
        }
        clean();
    }

    private long total() {
        long n = 0;
        for (TileBarrel b : barrels) n += b.store()
            .count();
        return n;
    }

    private static void add(Map<String, Long> m, ItemStack s, long n) {
        if (s != null && n > 0) m.merge(s.getUnlocalizedName() + ":" + s.getItemDamage() + s.getTagCompound(), n, Long::sum);
    }

    @Override
    Map<String, Long> everything() {
        Map<String, Long> m = new HashMap<>();
        for (TileBarrel b : barrels) add(m, b.store().item, b.store().count);
        for (ItemStack s : player.inventory.mainInventory) add(m, s, s == null ? 0 : s.stackSize);
        for (int i = 1; i < 10; i++) {
            ItemStack s = ((IInventory) station).getStackInSlot(i);
            add(m, s, s == null ? 0 : s.stackSize);
        }
        ItemStack h = player.inventory.getItemStack();
        add(m, h, h == null ? 0 : h.stackSize);
        for (ItemStack s : thrown) add(m, s, s.stackSize);
        return m;
    }

    private void random() {
        clean();
        Random r = new Random(2323);
        for (int i = 0; i < barrels.size(); i++) {
            BarrelStore st = barrels.get(i)
                .store();
            st.locked = st.voidOverflow = st.ore = false;
            st.keep = 0;
            st.item = null;
            st.count = 0;
            if (i < 24) st.insert(i == 23 ? new ItemStack(Items.iron_sword, 1, 3) : ChestSelfTest.kind(i % 20, 1), i == 23 ? 5 : i % 5 == 0 ? 4096 - r.nextInt(90) : 1 + r.nextInt(300), false);
            if (i % 4 == 1) st.setLocked(st.item != null);
            if (i % 3 == 0) st.voidOverflow = true;
        }
        for (int i = 0; i < 9; i++) player.inventory.mainInventory[i * 3] = i < 6 ? ChestSelfTest.kind(16 + i, 1 + r.nextInt(64)) : new ItemStack(Items.iron_sword, 1, i - 4);
        ctrl.fillEmpty = true;
        open();
        Map<String, Long> was = everything();
        boolean sorter = Loader.isModLoaded("bogosorter");
        String wrong = null;
        int clicks = 20_000, sorts = 0;
        for (int i = 0; i < clicks && wrong == null; i++) {
            int size = menu.inventorySlots.size(), slot = r.nextInt(5) == 0 ? 1 + r.nextInt(9) : r.nextInt(3) == 0 ? OWN + r.nextInt(36) : SIDE + r.nextInt(size - SIDE);
            int what = r.nextInt(100);
            String did = what + " at " + slot;
            if (what < 45) click(slot, r.nextInt(2), 0);
            else if (what < 62) click(slot, 0, 1);
            else if (what < 70) click(slot, r.nextInt(9), 2);
            else if (what < 73) click(slot, r.nextInt(2), 4);
            else if (what < 83) {
                int b = r.nextInt(2);
                click(NONE, b * 4, 5);
                for (int k = 0; k < 6; k++) {
                    int to = r.nextBoolean() ? SIDE + r.nextInt(size - SIDE) : 1 + r.nextInt(45);
                    Slot s = menu.getSlot(to);
                    ItemStack h = player.inventory.getItemStack();
                    if (h != null && Container.func_94527_a(s, h, true) && s.isItemValid(h) && menu.canDragIntoSlot(s)) click(to, b * 4 + 1, 5);
                }
                click(NONE, b * 4 + 2, 5);
            } else if (what < 90) click(slot, r.nextInt(2), 6);
            else if (what < 92) menu.dumpCraftingGrid();
            else if (what < 94) { // pipes and hoppers meanwhile, and another network's count of time
                ItemStack o = ctrl.decrStackSize(1 + r.nextInt(barrels.size()), 1 + r.nextInt(64));
                if (o != null) thrown.add(o);
                t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + r.nextInt(15));
            } else if (what < 97 && !thrown.isEmpty()) {
                ItemStack o = thrown.get(thrown.size() - 1);
                long in = 0;
                for (TileBarrel b : barrels) if (in == 0 && !b.store().voidOverflow) in = b.store()
                    .insert(o, o.stackSize, false);
                o.stackSize -= in;
                if (o.stackSize <= 0) thrown.remove(thrown.size() - 1);
            } else if (what == 97 && sorter) {
                sorts++;
                Sorter.sort(this);
            } else if (what == 98 && sorter) Sorter.keys(this, slot, r);
            else if (what == 99) {
                TileBarrel b = barrels.get(r.nextInt(barrels.size())); // locked and unlocked by another player
                b.store()
                    .setLocked(b.store().item != null && r.nextBoolean());
                if (r.nextBoolean()) open();
            }
            menu.detectAndSendChanges();
            if (!everything().equals(was)) wrong = did + ", click " + i + ": " + diff(was, everything());
            for (TileBarrel b : barrels) {
                BarrelStore st = b.store();
                if (st.count < 0 || st.count > st.capacity() || st.item == null && st.count > 0) wrong = did + ": a barrel with " + st.count;
            }
        }
        int dropped = t.world.getEntitiesWithinAABB(EntityItem.class, net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 2, y - 3, z - 2, x + 12, y + 4, z + 8))
            .size();
        SelfTest.check(wrong == null && dropped == 0, wrong != null ? "every item stays through random clicks at a controller: " + wrong
            : "at a controller every item stays through " + clicks + " random clicks, " + sorts + " sorts, pipes and locks between them (" + dropped + " on the ground)");
        clean();
    }

    private static String diff(Map<String, Long> a, Map<String, Long> b) {
        StringBuilder s = new StringBuilder();
        java.util.TreeSet<String> all = new java.util.TreeSet<>(a.keySet());
        all.addAll(b.keySet());
        for (String k : all) if (!a.getOrDefault(k, 0L)
            .equals(b.getOrDefault(k, 0L))) s.append(k)
                .append(' ')
                .append(a.get(k))
                .append(" became ")
                .append(b.get(k))
                .append("; ");
        return s.toString();
    }

    private double ticks(int n) {
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) {
            menu.canInteractWith(player);
            menu.detectAndSendChanges();
            t.world.getWorldInfo().incrementTotalWorldTime(t.world.getTotalWorldTime() + 1);
        }
        return (System.nanoTime() - t0) / 1e3 / n;
    }

    /** With 40 and with 1,000 kinds. */
    void perf() {
        for (TileBarrel b : barrels) {
            b.store().locked = false;
            b.store().item = null;
            b.store().count = 0;
        }
        for (int i = 0; i < 40; i++) barrels.get(i)
            .store()
            .insert(ChestSelfTest.kind(i, 1), 2000, false);
        open();
        ticks(2000);
        double few = ticks(2000);
        for (int dy = 1; dy <= 25; dy++) for (int i = 0; i < 40; i++) {
            t.world.setBlock(x + 2 + i % 8, y + dy, z + i / 8, ModBlocks.barrel, 0, 2);
            TileBarrel b = (TileBarrel) t.world.getTileEntity(x + 2 + i % 8, y + dy, z + i / 8);
            t.placed.add(new int[] { x + 2 + i % 8, y + dy, z + i / 8 });
            b.store()
                .insert(ChestSelfTest.kind(dy * 40 + i, 1), 2000, false);
        }
        open();
        int n = menu.inventorySlots.size() - SIDE;
        ticks(300);
        double many = ticks(500);
        long t0 = System.nanoTime();
        for (int i = 0; i < 200; i++) {
            click(SIDE + 900, 0, 0);
            menu.detectAndSendChanges();
            click(SIDE + 900, 0, 0);
            menu.detectAndSendChanges();
        }
        double click = (System.nanoTime() - t0) / 1e3 / 400;
        SelfTest.check(few < 50 && many < 1000 && n == 1040, String.format("an open station at 40 barrels costs %.1f us a tick, at 1,040 of as many kinds %.0f us, a click there %.0f us; a closed one nothing", few, many, click));
    }
}
