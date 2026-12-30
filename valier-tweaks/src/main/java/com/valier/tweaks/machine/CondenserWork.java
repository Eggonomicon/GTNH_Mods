package com.valier.tweaks.machine;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;
import com.valier.tweaks.storage.BarrelChannels;
import com.valier.tweaks.storage.BarrelStore;

import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;

/**
 * Linked, exact, one-input Condense route. The controller stores no item entitlement.
 * Both linked stores and the only record of work owed are in the same WorldSavedData.
 * Every operation is on the server thread. Nothing subscribes to barrel changes.
 */
final class CondenserWork {

    private static final String KEY = "Reserve49";
    private static final int LIMIT = 16_384;
    private static final FluidStack[] DRY = new FluidStack[0];

    private CondenserWork() {}

    private static final class Pulse {
        long batch = Long.MIN_VALUE, paid = Long.MIN_VALUE;
        boolean lit;
        GTRecipe known; // looked up once a second while at work
        long until;
    }

    private static Pulse pulse(TileGrandMachine m) {
        if (!(m.live instanceof Pulse)) m.live = new Pulse();
        return (Pulse) m.live;
    }

    static boolean linked(TileGrandMachine m) {
        return m.own.hasKey(KEY) || (m.mode == 0 && m.circuit == 0
            && !m.tags[TileRecipeMachine.TAG_IN].isEmpty() && !m.tags[TileRecipeMachine.TAG_OUT].isEmpty());
    }

    private static String address(TileGrandMachine m) {
        return m.owner + ":" + m.getWorldObj().provider.dimensionId + ":" + m.xCoord + ":" + m.yCoord + ":" + m.zCoord;
    }

    private static boolean active(TileGrandMachine m) {
        if (m.mode != 0 || m.circuit != 0 || m.holding || MachineProfile.POSED || !MachineProfile.canRun(m)
            || !RoutingWork.here(m) || !m.allowed()) return false;
        for (int i = 0; i < TileRecipeMachine.IN; ++i) if (m.slots[i] != null) return false;
        for (FluidStack f : m.fluidIn) if (f != null && f.amount > 0) return false;
        return true;
    }

    private static boolean single(String tag) {
        return !tag.isEmpty() && tag.indexOf(',') == -1 && tag.equals(BarrelChannels.clean(tag));
    }

    private static BarrelStore store(BarrelChannels d, String scope, String tag) {
        if (scope == null || !single(tag)) return null;
        BarrelChannels.Channel c = d.find(scope, tag);
        if (c == null || c.barrels() == 0 || c.store.creative() || !scope.equals(c.scope) || !tag.equals(c.name)) return null;
        return c.store;
    }

    private static boolean stock(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.getItemDamage() != 32767;
    }

    /** Never ask a voiding barrel what it would accept, nor use an ore-equivalent identity. */
    private static int room(BarrelStore b, ItemStack s, int max) {
        if (b == null || !stock(s) || !b.takesExact(s)) return 0;
        long cap = b.item() == null ? b.capacity() / 64 * s.getMaxStackSize() : b.capacity();
        return (int) Math.min(max, Math.max(0, cap - b.count()));
    }

    /** Probe the registered map, then require exactly the real recipe input. No ghost catalyst or alternative. */
    private static GTRecipe match(TileGrandMachine m, ItemStack unit) {
        if (!stock(unit) || unit.stackSize != 1 || unit.getMaxStackSize() != 64 || !m.passes(unit)) return null;
        ItemStack probe = unit.copy();
        probe.stackSize = LIMIT;
        GTRecipe r = SteamRecipes.find(RecipeMaps.neutroniumCompressorRecipes, new ItemStack[] {probe}, DRY, m.volts(), null);
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mSpecialItems != null || r.mSpecialValue != 0
            || r.mNeedsEmptyOutput || r.mInputs.length != 1 || r.mOutputs.length != 1
            || r.mFluidInputs.length != 0 || r.mFluidOutputs.length != 0
            || r.getMetadataOrDefault(GTRecipeConstants.COMPRESSION_TIER, 0) != 0
            || !stock(r.mInputs[0]) || !TileMachine.same(unit, r.mInputs[0]) || r.mInputs[0].stackSize > LIMIT
            || !stock(r.mOutputs[0]) || r.mOutputs[0].stackSize != 1 || r.getOutputChance(0) != 10_000
            || r.getInputChance(0) != 10_000 || r.mDuration <= 0 || r.mEUt <= 0 || r.mEUt > m.volts()
            || SoloRecipes.refuses(m, r) != 0) return null;
        return r;
    }

    private static ItemStack unit(NBTTagCompound n, String k) {
        return ItemStack.loadItemStackFromNBT(n.getCompoundTag(k));
    }

    private static NBTTagCompound order(String scope, String in, String out, ItemStack unit, GTRecipe r, int times) {
        NBTTagCompound n = new NBTTagCompound();
        n.setString(KEY, UUID.randomUUID().toString());
        n.setString("Scope", scope);
        n.setString("Feed", in);
        n.setString("Collect", out);
        n.setTag("Item", unit.writeToNBT(new NBTTagCompound()));
        n.setTag("Product", r.mOutputs[0].writeToNBT(new NBTTagCompound()));
        n.setInteger("Need", r.mInputs[0].stackSize * times);
        n.setInteger("Times", times);
        n.setInteger("Duration", r.mDuration);
        n.setInteger("Rate", r.mEUt);
        return n;
    }

    private static boolean sameOrder(NBTTagCompound n, GTRecipe r, String scope, String in, String out) {
        ItemStack product = unit(n, "Product");
        return !n.getString(KEY).isEmpty() && scope.equals(n.getString("Scope")) && in.equals(n.getString("Feed"))
            && out.equals(n.getString("Collect")) && n.getInteger("Times") > 0 && n.getInteger("Need") == r.mInputs[0].stackSize * n.getInteger("Times")
            && n.getInteger("Duration") == r.mDuration && n.getInteger("Rate") == r.mEUt
            && stock(product) && product.stackSize == 1 && TileMachine.same(product, r.mOutputs[0])
            && n.getInteger("Stored") >= 0 && n.getInteger("Stored") <= n.getInteger("Need") && !n.getBoolean("Refund");
    }

    /** How many of it one order makes: what is in stock, has power and has room, at least one. */
    private static int times(TileGrandMachine m, GTRecipe r, BarrelStore a, BarrelStore b) {
        long stock = a.available(true) / r.mInputs[0].stackSize;
        int amps = RecipeMaps.neutroniumCompressorRecipes.getAmperage(), p = m.atOnce(r.mEUt, amps, (int) Math.max(1, Math.min(m.parallel(), stock)));
        TileRecipeMachine.Job j = new TileRecipeMachine.Job();
        j.parallel = p;
        m.plan(j, r.mEUt, amps, r.mDuration);
        if (j.total < TileSoloMachine.BATCH) p = (int) Math.max(p, Math.min(stock, Math.min(4096, (long) Math.ceil(TileSoloMachine.BATCH / j.total) * p)));
        p = room(b, r.mOutputs[0], p);
        while (p > 1 && !m.fits(r.mOutputs, r.mFluidOutputs, p)) p /= 2;
        return Math.max(1, p);
    }

    /** All it still needs, every ten ticks. The caller never also pulls that barrel. */
    static void service(TileGrandMachine m) {
        if (m.clock % 10 != 0 || m.job != null || !active(m)) return;
        long now = m.getWorldObj().getTotalWorldTime();
        if (m.live instanceof Pulse && now == ((Pulse) m.live).batch) return;
        String in = m.tags[TileRecipeMachine.TAG_IN], out = m.tags[TileRecipeMachine.TAG_OUT];
        if (!single(in) || !single(out) || in.equalsIgnoreCase(out)) return;
        String scope = TeamScope.debitScope(m.owner);
        if (scope == null) return;
        BarrelChannels d = BarrelChannels.get();
        if (d == null) return;
        BarrelStore a = store(d, scope, in), b = store(d, scope, out);
        if (a == null || b == null || a == b) return;
        String loc = address(m);
        NBTTagCompound n = d.condenserOrder(loc);
        // A region can roll back independently of the channel save. Never debit on an obsolete ticket.
        if (m.own.hasKey(KEY) && (n == null || !n.getString(KEY).equals(m.own.getString(KEY)))) {
            forget(m);
            return;
        }
        ItemStack s = n == null ? a.item() : unit(n, "Item");
        if (n == null && (s == null || a.available(true) <= 0)) return;
        GTRecipe r = match(m, s);
        if (r == null || !a.takesExact(s) || room(b, r.mOutputs[0], 1) != 1
            || !m.fits(r.mOutputs, r.mFluidOutputs, 1)) return;
        if (n == null) n = order(scope, in, out, s, r, times(m, r, a, b));
        if (!sameOrder(n, r, scope, in, out)) return;
        int have = n.getInteger("Stored"), target = n.getInteger("Need");
        if (n.hasKey("Service") && now - n.getLong("Service") >= 0 && now - n.getLong("Service") < 10) return;
        if (have < target) {
            if (!a.matches(s)) return;
            ItemStack got = a.extract(target - have, true, false);
            if (got == null) return;
            pulse(m).batch = now;
            have += got.stackSize;
            n.setInteger("Stored", have);
            n.setLong("Service", now);
            d.setCondenserOrder(loc, n);
        }
        m.own.setString(KEY, n.getString(KEY));
        m.saveSoon();
        if (have != target) return;

        // The sized stack is a private matching probe only. No inventory or NBT stores this count as a byte.
        ItemStack input = s.copy();
        input.stackSize = target;
        TileRecipeMachine.Job j = SteamRecipes.run(m, r, RecipeMaps.neutroniumCompressorRecipes.getAmperage(),
            new ItemStack[] { input }, DRY);
        if (j == null || j.parallel != n.getInteger("Times") || input.stackSize != 0 || j.total < 1 || j.power <= 0) return;
        if (!n.hasKey("Total")) {
            n.setDouble("Total", j.total);
            n.setDouble("Power", j.power);
            d.setCondenserOrder(loc, n);
        }
        if (j.total != n.getDouble("Total") || j.power != n.getDouble("Power")) return;
        j.out = new ItemStack[0];
        j.chance = new int[0];
        j.extra = new NBTTagCompound();
        j.extra.setString(KEY, n.getString(KEY));
        j.done = n.getDouble("Progress");
        m.carry = 0;
        m.job = j;
        pulse(m).known = null;
        m.saveSoon();
    }

    /** An active ticket never enters the generic finish path. Only the ledger can release a product. */
    static boolean tick(TileGrandMachine m) {
        if (m.job == null || m.job.extra == null || !m.job.extra.hasKey(KEY)) {
            if (m.live instanceof Pulse && ((Pulse) m.live).lit) {
                Pulse p = (Pulse) m.live;
                if (m.getWorldObj().getTotalWorldTime() == p.paid) return true;
                p.lit = false;
                m.used = m.level = 0;
                m.onMagic = false;
                m.status = TileRecipeMachine.IDLE;
                m.sync();
            }
            return false;
        }
        Pulse p = pulse(m);
        if (p.paid == m.getWorldObj().getTotalWorldTime()) return true;
        int status = m.status, level = m.level;
        boolean magic = m.onMagic;
        pay(m);
        p.lit = m.status == TileRecipeMachine.RUNNING;
        if (p.lit) p.paid = m.getWorldObj().getTotalWorldTime();
        if (status != m.status || level != m.level || magic != m.onMagic) m.sync();
        return true;
    }

    private static void pay(TileGrandMachine m) {
        TileRecipeMachine.Job j = m.job;
        m.used = m.level = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.STOPPED;
        if (j == null || j.extra == null || !j.extra.hasKey(KEY) || !active(m)) return;
        String scope = TeamScope.debitScope(m.owner);
        if (scope == null) return;
        BarrelChannels d = BarrelChannels.get();
        if (d == null) return;
        String loc = address(m);
        NBTTagCompound n = d.condenserOrder(loc);
        if (n == null || !n.getString(KEY).equals(j.extra.getString(KEY))
            || !n.getString(KEY).equals(m.own.getString(KEY)) || n.getBoolean("Refund")) {
            forget(m);
            return;
        }
        String in = m.tags[TileRecipeMachine.TAG_IN], out = m.tags[TileRecipeMachine.TAG_OUT];
        if (!scope.equals(n.getString("Scope")) || in.equalsIgnoreCase(out)) return;
        BarrelStore a = store(d, scope, in), b = store(d, scope, out);
        ItemStack s = unit(n, "Item");
        if (a == null || b == null || a == b || !stock(s) || !a.takesExact(s)) return;
        Pulse look = pulse(m);
        long clock = m.getWorldObj().getTotalWorldTime();
        if (look.known == null || clock >= look.until || clock < look.until - 20) {
            look.known = match(m, s);
            look.until = clock + 20;
        }
        GTRecipe r = look.known;
        if (r == null || !sameOrder(n, r, scope, in, out) || n.getInteger("Stored") != n.getInteger("Need")) return;
        int times = n.getInteger("Times");
        if (room(b, r.mOutputs[0], times) != times) {
            m.status = TileRecipeMachine.FULL;
            return;
        }
        long now = m.getWorldObj().getTotalWorldTime();
        if (n.hasKey("PaidAt") && now == n.getLong("PaidAt")) return;
        j.total = n.getDouble("Total"); // settled when it began, with the core it has
        j.power = n.getDouble("Power");
        if (!(j.total >= 1) || !(j.power > 0) || j.power > m.amps() * (double) m.volts()) return;
        j.done = n.getDouble("Progress");
        if (!(j.done >= 0 && j.done <= j.total)) return;
        if (j.done < j.total) {
            int level = m.stoked() ? m.overclock : 0;
            if (level < 0 || level >= TileRecipeMachine.MULT.length) return;
            if (!m.pay(level, level > 0)) {
                m.status = TileRecipeMachine.NO_POWER;
                return;
            }
            m.status = TileRecipeMachine.RUNNING;
            m.level = level;
            j.done = Math.min(j.total, j.done + TileRecipeMachine.MULT[level]);
            n.setDouble("Progress", j.done);
            n.setLong("PaidAt", now);
            d.setCondenserOrder(loc, n);
            m.saveSoon();
        }
        if (j.done < j.total) return;
        if (room(b, r.mOutputs[0], times) != times || b.insert(r.mOutputs[0], times, false) != times) return;
        d.setCondenserOrder(loc, null);
        m.finished++;
        forget(m);
    }

    private static void forget(TileGrandMachine m) {
        if (m.job != null && m.job.extra != null && m.job.extra.hasKey(KEY)) m.job = null;
        m.own.removeTag(KEY);
        m.changed = true;
        m.saveSoon();
    }

    /** A failed or partial return stays in the original protected ledger until explicitly retried. */
    private static int refund(TileGrandMachine m, BarrelChannels d, NBTTagCompound n) {
        ItemStack s = unit(n, "Item");
        if (!stock(s) || s.stackSize != 1 || s.getMaxStackSize() != 64) return -1;
        int have = n.getInteger("Stored");
        if (have <= 0 || have > n.getInteger("Need")) return -1;
        BarrelStore a = store(d, n.getString("Scope"), n.getString("Feed"));
        int fit = room(a, s, have);
        if (fit > 0) have -= (int) a.insert(s, fit, false);
        n.setInteger("Stored", have);
        n.setBoolean("Refund", true);
        d.setCondenserOrder(address(m), have == 0 ? null : n);
        forget(m);
        return have;
    }

    /** Unforming and unloading do not cancel. Break only the exact current placement's order. */
    static void broken(TileGrandMachine m) {
        if (m.owner == null || m.getWorldObj() == null || m.getWorldObj().isRemote || !m.own.hasKey(KEY)) return;
        BarrelChannels d = BarrelChannels.get();
        if (d == null) return;
        NBTTagCompound n = d.condenserOrder(address(m));
        if (n == null || !m.own.getString(KEY).equals(n.getString(KEY))) return;
        refund(m, d, n);
    }

    /** Empty hand inspects before opening the menu. Sneak + empty hand cancels and disarms the feed. */
    static boolean click(TileGrandMachine m, EntityPlayer p) {
        if (p == null || p.getHeldItem() != null) return false;
        if (m.owner == null || !m.owner.equals(p.getUniqueID()) || !RoutingWork.mayEdit(m, p)) return false;
        String scope = TeamScope.debitScope(m.owner);
        BarrelChannels d = BarrelChannels.get();
        if (scope == null || d == null) return true;
        NBTTagCompound n = d.condenserOrder(address(m));
        if (n == null) {
            if (m.own.hasKey(KEY)) forget(m);
            if (m.mode == 0 && !p.isSneaking()) p.addChatMessage(new ChatComponentText(
                "Bulk Condense: name one barrel in Items from and another in Items to, leave the inputs empty and the circuit at 0."));
            return false;
        }
        if (!scope.equals(n.getString("Scope"))) {
            p.addChatMessage(new ChatComponentText("Original team access required for this reserve."));
            return true;
        }
        if (!p.isSneaking()) {
            p.addChatMessage(new ChatComponentText("Condenser " + n.getInteger("Stored") + "/" + n.getInteger("Need")
                + " from " + n.getString("Feed") + " to " + n.getString("Collect")
                + (n.getBoolean("Refund") ? ". Refund held. Free source space and retry." : ".")
                + " Sneak-click empty-handed to refund and clear feed."));
            return false;
        }
        m.setTag(TileRecipeMachine.TAG_IN, "");
        int left = refund(m, d, n);
        p.addChatMessage(new ChatComponentText(left == 0 ? "Stock returned. Feed cleared."
            : left < 0 ? "Invalid reserve. Stock held for review."
            : left + " held. Free space in " + n.getString("Feed") + " and sneak-click again."));
        return true;
    }
}
