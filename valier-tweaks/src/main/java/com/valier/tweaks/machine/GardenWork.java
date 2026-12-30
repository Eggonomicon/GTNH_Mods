package com.valier.tweaks.machine;

import java.util.Collections;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/** One reusable vanilla planting, mode 2. No fake worlds, player actions, random ticks or mod drop callbacks. */
final class GardenWork {
    private GardenWork() {}

    // Stable codes are part of a running job. The low nibble of a flower encodes its colour.
    private static final int WHEAT = 1, PUMPKIN = 2, MELON = 3, CARROT = 4, POTATO = 5, WART = 6;
    private static final int CANE = 7, CACTUS = 8, YELLOW = 9, RED = 16, TALL = 32;
    static final int WATER = 1000, EV = 4, BEST = ItemVoltageCore.MAX, PER_SEED = 2880;
    /** Harvests of a plant each round. GregTech's greenhouse gives one, and five with all the fertilizer it takes; this one needs none. */
    static final int HARVESTS = 6;
    /** The most stacks of one job: nine in the slots, the rest held back until they empty. */
    static final int STACKS = 40;
    private static final String PLANT = "GardenPlant", COUNT = "GardenCount", CORE = "BedTier";

    static int type(ItemStack s) {
        if (s == null || s.stackSize <= 0 || s.stackSize > 64 || s.hasTagCompound()) return 0;
        Item item = s.getItem();
        if (item == null) return 0;
        int id;
        if (item == Items.wheat_seeds) id = WHEAT;
        else if (item == Items.pumpkin_seeds) id = PUMPKIN;
        else if (item == Items.melon_seeds) id = MELON;
        else if (item == Items.carrot) id = CARROT;
        else if (item == Items.potato) id = POTATO;
        else if (item == Items.nether_wart) id = WART;
        else if (item == Items.reeds) id = CANE;
        else if (item == Item.getItemFromBlock(Blocks.cactus)) id = CACTUS;
        else if (item == Item.getItemFromBlock(Blocks.yellow_flower)) id = YELLOW;
        else if (item == Item.getItemFromBlock(Blocks.red_flower)) id = RED;
        else if (item == Item.getItemFromBlock(Blocks.double_plant)) id = TALL;
        else return 0;
        int meta = s.getItemDamage();
        if (s.stackSize > s.getMaxStackSize()) return 0;
        if (id == RED) return meta >= 0 && meta <= 8 ? RED + meta : 0;
        if (id == TALL) return meta == 0 || meta == 1 || meta == 4 || meta == 5 ? TALL + meta : 0;
        return meta == 0 ? id : 0;
    }

    static boolean accepts(ItemStack seed) {
        return type(seed) != 0;
    }

    static boolean ordinaryWater(FluidStack f) {
        return f != null && f.tag == null && f.amount > 0 && f.getFluid() == FluidRegistry.WATER;
    }

    private static TileRecipeMachine.Job waitFor(TileGrandMachine m, int why) {
        m.why = why;
        return null;
    }

    /** Recheck reusable stock every paid tick, including the first one after a reload or core swap. */
    static boolean ready(TileGrandMachine m) {
        NBTTagCompound n = m.job == null ? null : m.job.extra;
        if (MixedGarden.isTicket(n)) return MixedGarden.ready(m, n);
        if (n == null || !n.hasKey(PLANT)) return true;
        int tier = n.getInteger(CORE);
        if (tier < EV || tier > BEST || m.tier() < tier) {
            m.why = TileSoloMachine.BETTER_CORE;
            return false;
        }
        int id = n.getInteger(PLANT), need = n.getInteger(COUNT);
        if (m.mode == 2 && id > 0 && need > 0 && need <= (64 << (tier - EV))) {
            for (int i = 0; i < TileRecipeMachine.IN; i++) {
                ItemStack s = m.slots[i];
                if (type(s) == id && (need -= s.stackSize) <= 0) {
                    m.why = 0;
                    return true;
                }
            }
        }
        m.why = TileSoloMachine.LACKS;
        return false;
    }

    // A stock of 64 fills EV. A tier doubles the plant limit, until the nine real stacks run out.
    static TileRecipeMachine.Job start(TileGrandMachine m) {
        if (m.mode != 2 || m.kind() != GrandKind.GREENHOUSE) return waitFor(m, TileSoloMachine.LACKS);
        int tier = m.tier();
        if (tier < EV || tier > BEST) return waitFor(m, TileSoloMachine.BETTER_CORE);
        ItemStack seed = null;
        int count = 0, id = 0;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            int here = type(s);
            if (here == 0 || (id != 0 && id != here)) return waitFor(m, TileSoloMachine.LACKS);
            seed = s;
            id = here;
            count += s.stackSize;
        }
        if (seed == null) return waitFor(m, 0);
        count = Math.min(count, 64 << (tier - EV));
        long water = 0;
        for (FluidStack tank : m.fluidIn) if (ordinaryWater(tank)) water += tank.amount;
        if (water < WATER) return waitFor(m, TileSoloMachine.NO_WATER);

        Yield y = new Yield(seed, id);
        ItemStack main = y.main, side = y.side;
        int rate = y.rate, by = y.by;
        String remain = y.remain, extra = y.extra;
        int a = fraction(m.own, remain), b = fraction(m.own, extra);
        int period = Math.max(20, 96 / (tier - 3));
        int batch = (TileSoloMachine.BATCH + period - 1) / period;
        int high = (int) Math.min(water / WATER, (long) count * batch);

        // Two possible drop types. A place for each is enough to start; what the slots can't take waits in the held buffer.
        int empty = 0, first = 0, second = 0;
        int cap = Math.min(64, main.getMaxStackSize());
        int alt = side == null ? 64 : Math.min(64, side.getMaxStackSize());
        if (cap < 1 || alt < 1) return waitFor(m, TileRecipeMachine.FULL);
        for (int i = TileRecipeMachine.IN; i < TileRecipeMachine.IN + TileRecipeMachine.OUT; i++) {
            ItemStack s = m.slots[i];
            if (s == null) empty++;
            else if (s.stackSize > 0 && TileMachine.same(main, s)) first += Math.max(0, cap - s.stackSize);
            else if (side != null && s.stackSize > 0 && TileMachine.same(side, s)) second += Math.max(0, alt - s.stackSize);
        }
        int room = 0;
        while (room < high) {
            int mid = (room + high + 1) / 2;
            int fruit = (a + mid * rate * HARVESTS) / 100, surplus = (b + mid * by * HARVESTS) / 100;
            if ((fruit <= 0 || first > 0 || empty > 0) && (surplus <= 0 || second > 0 || empty > (first > 0 ? 0 : 1))
                && stacks(fruit, cap) + stacks(surplus, alt) <= STACKS) room = mid;
            else high = mid - 1;
        }
        if (room == 0) return waitFor(m, TileRecipeMachine.FULL);

        // Prefer throughput to a longer batch when exits are tight. Never shrink a sparse planting
        // just to squeeze in an extra round, since that would raise the EU paid per harvest.
        int rounds = 1, planted = Math.min(room, count);
        for (int r = 2; r <= batch; r++) {
            int plants = Math.min(count, room / r);
            int priorTicks = Math.max(TileSoloMachine.BATCH, period * rounds);
            int nextTicks = Math.max(TileSoloMachine.BATCH, period * r);
            if ((plants >= 64 || plants == planted) && plants * r * priorTicks > planted * rounds * nextTicks) {
                rounds = r;
                planted = plants;
            }
        }
        int harvest = rounds * planted;
        int fruit = a + rate * harvest * HARVESTS, surplus = b + by * harvest * HARVESTS;
        int split = stacks(fruit / 100, cap);
        ItemStack[] out = new ItemStack[split + stacks(surplus / 100, alt)];
        stack(out, 0, main, fruit / 100, cap);
        if (side != null) stack(out, split, side, surplus / 100, alt);
        if (!m.fits(out, null, 1)) return waitFor(m, TileRecipeMachine.FULL);

        // Keep VT's normal work/payment loop. Replace the generic electrical OC quote with an exact
        // per-round budget: periods 64, 72, 80 or 96 divide 2880, including a partially filled bed.
        int duration = Math.max(TileSoloMachine.BATCH, period * rounds);
        int power = PER_SEED * Math.max(64, planted) * rounds / duration;
        TileRecipeMachine.Job j = SoloWork.job(m, Collections.<ItemStack>emptyList(), 1, power, duration);
        j.total = duration;
        j.power = power;
        j.out = out;
        j.chance = GrandWork.sure(out.length);
        j.made = harvest * HARVESTS;
        j.extra = new NBTTagCompound();
        j.extra.setInteger(PLANT, id);
        j.extra.setInteger(COUNT, planted);
        j.extra.setInteger(CORE, tier);

        // Commit only after all checks. The job, planting key and fractional credits persist together.
        int needed = WATER * harvest;
        for (int i = 0; i < m.fluidIn.length && needed > 0; i++) {
            FluidStack tank = m.fluidIn[i];
            if (!ordinaryWater(tank)) continue;
            int debit = Math.min(needed, tank.amount);
            needed -= debit;
            tank.amount -= debit;
            if (tank.amount == 0) m.fluidIn[i] = null;
        }
        if (remain != null) m.own.setInteger(remain, fruit % 100);
        if (extra != null) m.own.setInteger(extra, surplus % 100);
        m.why = 0;
        m.saveSoon();
        return j;
    }

    /** One yield table and one set of fractional balances across both Garden modes. */
    static final class Yield {
        final ItemStack main, side;
        final int rate, by;
        final String remain, extra;

        Yield(ItemStack seed, int id) {
            // Net mature yields after retaining planting stock, in hundredths. Stem fruits need no replant.
            ItemStack main = seed.copy(), side = null;
            main.stackSize = 1;
            int rate = 100, by = 0;
            String remain = null, extra = null;
            switch (id) {
                case WHEAT:
                    main = new ItemStack(Items.wheat);
                    side = new ItemStack(Items.wheat_seeds);
                    by = 60;
                    extra = "GardenWheatSeed";
                    break;
                case PUMPKIN:
                    main = new ItemStack(Blocks.pumpkin);
                    break;
                case MELON:
                    main = new ItemStack(Items.melon);
                    rate = 500;
                    break;
                case CARROT:
                    rate = 160;
                    remain = "GardenCarrot";
                    break;
                case POTATO:
                    rate = 160;
                    remain = "GardenPotato";
                    side = new ItemStack(Items.poisonous_potato);
                    by = 2;
                    extra = "GardenPoison";
                    break;
                case WART:
                    rate = 200;
                    break;
                default:
                    break; // clone a single flower, reed or cactus with its exact metadata
            }
            this.main = main;
            this.side = side;
            this.rate = rate;
            this.by = by;
            this.remain = remain;
            this.extra = extra;
        }
    }

    static int fraction(NBTTagCompound n, String key) {
        int amount = key == null ? 0 : n.getInteger(key);
        return amount < 0 || amount > 99 ? 0 : amount;
    }

    static int stacks(int n, int max) {
        return n <= 0 ? 0 : (n + max - 1) / max;
    }

    static void stack(ItemStack[] out, int from, ItemStack item, int count, int max) {
        for (int i = from; count > 0; i++, count -= max) {
            out[i] = item.copy();
            out[i].stackSize = Math.min(count, max);
        }
    }
}
