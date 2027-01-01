package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.storage.ChannelAccess;

/**
 * 2.30.0: a job starts from its tagged barrels as well as from its slots and tanks, so it is as large as the machine can do
 * and one look at the barrels lasts for all of it. While the recipe is worked out what lies in the barrels counts as being
 * in the machine; then just what the job used is taken out of them. Nothing is ever kept behind the slots.
 */
final class Draw {

    private static final int MOST = 2_000_000_000;

    private static final class Line {

        int at, had;
        ItemStack item;
        FluidStack fluid;
        final List<String> names = new ArrayList<>(2);
        final List<Integer> lent = new ArrayList<>(2);
        long all;

        void add(String name, long held, int most) {
            int n = (int) Math.max(0, Math.min(held, most - all));
            names.add(name);
            lent.add(n);
            all += n;
        }
    }

    private final TileRecipeMachine m;
    private final String scope;
    private final List<Line> lines = new ArrayList<>(4);
    /** The barrels already counted: a name written twice is still one barrel. */
    private final List<Object> seen = new ArrayList<>(4);

    private boolean twice(String name, boolean fluid) {
        Object s = ChannelAccess.store(scope, name, fluid);
        for (Object o : seen) if (o == s) return true;
        seen.add(s);
        return false;
    }


    private Draw(TileRecipeMachine m, String scope) {
        this.m = m;
        this.scope = scope;
    }

    /** Null: no tags, or nothing in the barrels for what it holds. {@link #close} must follow. */
    static Draw open(TileRecipeMachine m, int mostFluid) {
        boolean items = !m.tags[TileRecipeMachine.TAG_IN].isEmpty(), fluids = !m.tags[TileRecipeMachine.TAG_FLUID_IN].isEmpty() && m.wet();
        if (!items && !fluids || m.getWorldObj() == null) return null;
        // a worker of its own may look for one tool, such as a milling ball
        boolean tools = m instanceof TileSoloMachine && SoloWork.of(((TileSoloMachine) m).kind()) != null;
        Draw d = new Draw(m, m.scope());
        if (items) for (String n : TileMachine.names(m.tags[TileRecipeMachine.TAG_IN])) {
            ItemStack p = ChannelAccess.peekItem(d.scope, n);
            if (p == null || tools && p.getMaxStackSize() == 1 || d.twice(n, false)) continue;
            for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null && m.slots[i].stackSize > 0 && TileMachine.same(m.slots[i], p)) {
                Line l = d.line(i, false, m.slots[i].stackSize);
                if (l.item == null) l.item = m.slots[i].copy();
                l.add(n, ChannelAccess.count(d.scope, n), MOST);
                break;
            }
        }
        if (fluids) for (String n : TileMachine.names(m.tags[TileRecipeMachine.TAG_FLUID_IN])) {
            FluidStack p = ChannelAccess.peekFluid(d.scope, n);
            if (p == null || d.twice(n, true)) continue;
            for (int i = 0; i < m.fluidIn.length; i++) if (m.fluidIn[i] != null && m.fluidIn[i].amount > 0 && m.fluidIn[i].isFluidEqual(p)) {
                Line l = d.line(i, true, m.fluidIn[i].amount);
                if (l.fluid == null) l.fluid = m.fluidIn[i].copy();
                l.add(n, ChannelAccess.fluidHeld(d.scope, n), mostFluid);
                break;
            }
        }
        if (d.lines.isEmpty()) return null;
        for (Line l : d.lines) {
            if (l.item != null) m.slots[l.at].stackSize = (int) l.all;
            else m.fluidIn[l.at].amount = (int) l.all;
        }
        return d;
    }

    static Draw open(TileRecipeMachine m) {
        return open(m, MOST);
    }

    private Line line(int at, boolean fluid, int had) {
        for (Line l : lines) if (l.at == at && l.fluid != null == fluid) return l;
        Line l = new Line();
        l.at = at;
        l.all = l.had = had;
        lines.add(l);
        if (fluid) l.fluid = m.fluidIn[at].copy();
        return l;
    }

    /** Its slots and tanks are its own again, less what the barrels didn't pay for. */
    void close() {
        for (Line l : lines) {
            boolean other = l.item != null && m.slots[l.at] != null && !TileMachine.same(m.slots[l.at], l.item); // all used, and something came back into its place
            int left = other ? 0 : l.item != null ? m.slots[l.at] == null ? 0 : m.slots[l.at].stackSize : m.fluidIn[l.at] == null ? 0 : m.fluidIn[l.at].amount;
            long used = l.all - left;
            for (int i = 0; i < l.names.size() && used > 0; i++) {
                int n = (int) Math.min(used, l.lent.get(i));
                if (n <= 0) continue;
                if (l.item != null) {
                    ItemStack got = ChannelAccess.takeItem(scope, l.names.get(i), n);
                    used -= got == null ? 0 : got.stackSize;
                } else {
                    FluidStack got = ChannelAccess.takeFluid(scope, l.names.get(i), x -> true, n);
                    used -= got == null ? 0 : got.amount;
                }
            }
            int rest = (int) Math.max(0, l.had - used);
            if (l.item != null) {
                if (rest > 0) l.item.stackSize = rest;
                if (!other || rest > 0) m.slots[l.at] = rest > 0 ? l.item : null;
            } else {
                if (rest > 0) l.fluid.amount = rest;
                m.fluidIn[l.at] = rest > 0 ? l.fluid : null;
            }
        }
    }
}
