package com.valier.tweaks.machine;

import java.util.Collections;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

/** An opt-in fourth mode of the existing Greenhouse. No new crop IDs or world interactions. */
final class MixedGarden {
    private MixedGarden() {}
    static final int MODE = 3;
    private static final String PLANTS = "MixedGarden63", CORE = "BedTier";
    private static final int IV = 5;
    private static final int PER_TYPE = 64;

    private static int limit(int tier) {
        return tier < IV || tier > GardenWork.BEST ? 0
            : Math.min(TileRecipeMachine.IN, 1 << (tier - GardenWork.EV));
    }

    /** Only stock a single stack of each type by tag. The menu and port validators check item identity. */
    static int wants(TileGrandMachine m, ItemStack s) {
        if (m.mode != MODE || m.kind() != GrandKind.GREENHOUSE || !MachineProfile.gregTech()
            || !FarmWork.available() || !MachineProfile.canRun(m) || !GardenWork.accepts(s)
            || !m.passes(s) || s.getMaxStackSize() > PER_TYPE) return 0;
        int free = -1, here = -1, count = 0;
        for (int i = 0; i < TileRecipeMachine.IN; ++i) {
            ItemStack old = m.slots[i];
            if (old == null) {
                if (free < 0) free = i;
            } else if (TileMachine.same(old, s)) {
                if (here >= 0 || old.stackSize >= old.getMaxStackSize()) return 0;
                here = i;
            } else ++count;
        }
        if (count >= limit(m.tier())) return 0;
        int at = here < 0 ? free : here;
        return at < 0 ? 0 : 1 << at;
    }

    /** Stable IDs and required stock counts, never copies of the actual items. No allocation while running. */
    static boolean ready(TileGrandMachine m, NBTTagCompound n) {
        if (!n.hasKey(PLANTS)) return true;
        m.why = TileSoloMachine.LACKS;
        if (m.kind() != GrandKind.GREENHOUSE || m.mode != MODE || !MachineProfile.gregTech()
            || !FarmWork.available()) return false;
        int tier = n.getInteger(CORE);
        if (limit(tier) == 0 || m.tier() < tier) {
            m.why = TileSoloMachine.BETTER_CORE;
            return false;
        }
        int[] data = n.getIntArray(PLANTS);
        if (data.length < 4 || data.length % 2 != 0 || data.length > 2 * limit(tier)) return false;
        int seen = 0;
        for (int i = 0; i < data.length; i += 2) {
            int id = data[i], needed = data[i + 1], have = 0;
            if (id <= 0 || needed < 1 || needed > PER_TYPE) return false;
            for (int k = 0; k < i; k += 2) if (data[k] == id) return false;
            for (int j = 0; j < TileRecipeMachine.IN; j++) {
                ItemStack s = m.slots[j];
                if (s != null && GardenWork.type(s) == id) {
                    for (int k = 0; k < j; k++) if (s == m.slots[k]) return false;
                    have += s.stackSize;
                    seen |= 1 << j;
                }
            }
            if (have < needed || have > PER_TYPE) return false;
        }
        for (int i = 0; i < TileRecipeMachine.IN; i++)
            if (m.slots[i] != null && (seen & (1 << i)) == 0) return false;
        m.why = 0;
        return true;
    }

    static boolean isTicket(NBTTagCompound n) {
        return n != null && n.hasKey(PLANTS);
    }

    private static final class Row {
        final int id, a, b, cap, alt;
        final GardenWork.Yield y;
        int seeds, plants, fruit, surplus;

        Row(ItemStack seed, int id, NBTTagCompound bank) {
            this.id = id;
            y = new GardenWork.Yield(seed, id);
            a = GardenWork.fraction(bank, y.remain);
            b = GardenWork.fraction(bank, y.extra);
            cap = Math.min(64, y.main.getMaxStackSize());
            alt = y.side == null ? 64 : Math.min(64, y.side.getMaxStackSize());
        }

        int trial(int slots, int rounds) {
            plants = Math.min(slots, seeds);
            int harvests = plants * GardenWork.HARVESTS * rounds;
            fruit = a + y.rate * harvests;
            surplus = b + y.by * harvests;
            return GardenWork.stacks(fruit / 100, cap) + GardenWork.stacks(surplus / 100, alt);
        }

        int append(ItemStack[] out, int from) {
            GardenWork.stack(out, from, y.main, fruit / 100, cap);
            from += GardenWork.stacks(fruit / 100, cap);
            if (y.side != null) GardenWork.stack(out, from, y.side, surplus / 100, alt);
            return from + GardenWork.stacks(surplus / 100, alt);
        }

        void retain(NBTTagCompound bank) {
            if (y.remain != null) bank.setInteger(y.remain, fruit % 100);
            if (y.extra != null) bank.setInteger(y.extra, surplus % 100);
        }
    }

    private static final class Plan {
        final Row[] rows = new Row[TileRecipeMachine.IN];
        int types, stacks, plants, products;

        boolean add(ItemStack s, NBTTagCompound bank) {
            int id = GardenWork.type(s);
            if (id == 0) return false;
            int i = 0;
            while (i < types && rows[i].id != id) i++;
            if (i == types) {
                Row r = new Row(s, id, bank);
                if (r.cap < 1 || r.alt < 1) return false;
                products += r.y.side == null ? 1 : 2;
                rows[types++] = r;
            }
            rows[i].seeds += s.stackSize;
            return rows[i].seeds <= PER_TYPE;
        }

        // One fair ceiling for every species. A small planting yields its unused share.
        boolean quota(int each, int rounds, int water) {
            stacks = plants = 0;
            for (int i = 0; i < types; i++) {
                stacks += rows[i].trial(each, rounds);
                plants += rows[i].plants;
            }
            return plants * rounds <= water && stacks <= GardenWork.STACKS;
        }
    }

    private static TileRecipeMachine.Job stop(TileGrandMachine m, int why) {
        m.why = why;
        return null;
    }

    static TileRecipeMachine.Job start(TileGrandMachine m) {
        if (m.mode != MODE || m.kind() != GrandKind.GREENHOUSE || m.job != null
            || m.holding || m.isInvalid() || m.unloaded || !m.allowed()
            || !MachineProfile.gregTech() || !MachineProfile.canRun(m) || !FarmWork.available()) return null;
        int tier = m.tier();
        if (limit(tier) == 0) return stop(m, TileSoloMachine.BETTER_CORE);
        Plan p = new Plan();
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack s = m.slots[i];
            if (s == null) continue;
            for (int j = 0; j < m.slots.length; ++j) if (i != j && m.slots[j] == s)
                return stop(m, TileSoloMachine.LACKS);
            if (!p.add(s, m.own)) return stop(m, TileSoloMachine.LACKS);
        }
        if (p.types < 2) return stop(m, p.types == 0 ? 0 : TileSoloMachine.LACKS);
        if (p.types > limit(tier)) return stop(m, TileSoloMachine.BETTER_CORE);
        if (p.products > TileRecipeMachine.OUT) return stop(m, TileRecipeMachine.FULL);
        int water = 0;
        for (int i = 0; i < m.fluidIn.length; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null) continue;
            if (!GardenWork.ordinaryWater(f) || f.amount > m.fluidCap()) return stop(m, TileSoloMachine.NO_WATER);
            for (int j = 0; j < i; j++) if (m.fluidIn[j] == f) return stop(m, TileSoloMachine.NO_WATER);
            for (FluidStack out : m.fluidOut) if (out == f) return stop(m, TileSoloMachine.NO_WATER);
            water += f.amount;
        }
        water /= GardenWork.WATER;
        if (water < p.types) return stop(m, TileSoloMachine.NO_WATER);

        int period = Math.max(20, 96 / (tier - 3));
        int batch = (TileSoloMachine.BATCH + period - 1) / period;
        int share = 0, rounds = 0, duration = 0, planted = 0;
        for (int r = 1; r <= batch; r++) {
            int lo = 0, hi = PER_TYPE;
            while (lo < hi) {
                int mid = (lo + hi + 1) / 2;
                if (p.quota(mid, r, water)) lo = mid;
                else hi = mid - 1;
            }
            if (lo == 0) continue;
            p.quota(lo, r, water);
            int ticks = Math.max(TileSoloMachine.BATCH, period * r);
            if (rounds == 0 || ((p.plants >= 64 || p.plants == planted)
                && p.plants * r * duration > planted * rounds * ticks)) {
                duration = ticks;
                share = lo;
                rounds = r;
                planted = p.plants;
            }
        }
        if (rounds == 0 || !p.quota(share, rounds, water)) return stop(m, TileRecipeMachine.FULL);
        ItemStack[] out = new ItemStack[p.stacks];
        int[] tag = new int[p.types * 2];
        int cursor = 0;
        for (int i = 0; i < p.types; i++) {
            Row row = p.rows[i];
            tag[2 * i] = row.id;
            tag[2 * i + 1] = row.plants;
            cursor = row.append(out, cursor);
        }
        if (cursor != out.length || !m.fits(out, null, 1)) return stop(m, TileRecipeMachine.FULL);
        int power = GardenWork.PER_SEED * Math.max(64, planted) * rounds / duration;
        TileRecipeMachine.Job j = SoloWork.job(m, Collections.<ItemStack>emptyList(), 1, power, duration);
        j.total = duration;
        j.power = power;
        j.out = out;
        j.chance = GrandWork.sure(out.length);
        j.made = planted * rounds * GardenWork.HARVESTS;
        j.extra = new NBTTagCompound();
        j.extra.setIntArray(PLANTS, tag);
        j.extra.setInteger(CORE, tier);
        if (!ready(m, j.extra)) return null;
        int debit = planted * rounds * GardenWork.WATER;
        for (int i = 0; i < m.fluidIn.length && debit > 0; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null) continue;
            int used = Math.min(debit, f.amount);
            f.amount -= used;
            debit -= used;
            if (f.amount == 0) m.fluidIn[i] = null;
        }
        for (int i = 0; i < p.types; i++) p.rows[i].retain(m.own);
        m.saveSoon();
        return j;
    }
}
