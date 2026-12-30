package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.RecipeMapWorkable;
import gregtech.api.recipe.RecipeMap;
import gregtech.common.blocks.ItemMachines;

/** A stock regulator to the rear or a local, map-aware sieve. No calls into foreign inventories. */
final class RoutingWork extends SoloWork {
    static final int GHOST = 51, COUNT = 52, TARGET = 53;
    private static final int N = TileRecipeMachine.IN;
    private final SoloKind kind;

    RoutingWork(SoloKind k) {
        kind = k;
    }

    static boolean handles(MachineKind k) {
        return k == SoloKind.ITEM_ROUTER || k == SoloKind.RECIPE_FILTER;
    }

    static ItemStack donor(SoloKind k) {
        if (!MachineProfile.gregTech() || !handles(k)) return null;
        try {
            ItemList machine = k == SoloKind.ITEM_ROUTER ? ItemList.Automation_Regulator_ULV : ItemList.Automation_RecipeFilter_ULV;
            ItemStack s = machine.hasBeenSet() ? machine.get(1L) : null;
            return positive(s) ? s : null;
        } catch (LinkageError | RuntimeException missing) {
            return null;
        }
    }

    /** Stored on the specific tile, never on the singleton worker. Ghost stacks never join real inventory. */
    static final class Plan {
        final ItemStack[] keys = new ItemStack[N];
        final int[] to = new int[N];
        int cursor, cooldown, glow, lastLevel;
        Object map;

        Plan() {
            for (int i = 0; i < N; i++) to[i] = i;
        }

        void write(NBTTagCompound t) {
            t.setIntArray("RouteTargets", to.clone());
            t.setTag("RouteKeys", TileMachine.stacks(keys));
            t.setInteger("RouteNext", cursor);
        }

        static Plan read(NBTTagCompound t) {
            if (!t.hasKey("RouteKeys")) return null;
            Plan p = new Plan();
            int[] dest = t.getIntArray("RouteTargets");
            if (dest.length != N) return null;
            TileMachine.stacks(t.getTagList("RouteKeys", 10), p.keys);
            for (int i = 0; i < N; i++) {
                if (dest[i] < 0 || dest[i] >= N || p.keys[i] != null && !legal(p.keys[i])) return null;
                p.to[i] = dest[i];
            }
            p.cursor = Math.floorMod(t.getInteger("RouteNext"), N);
            return p;
        }
    }

    private static boolean positive(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0;
    }

    private static int max(ItemStack s) {
        return Math.min(64, s.getMaxStackSize());
    }

    private static boolean legal(ItemStack s) {
        return positive(s) && s.stackSize <= max(s);
    }

    private static boolean matches(ItemStack a, ItemStack b) {
        return positive(a) && positive(b) && TileMachine.same(a, b);
    }

    static boolean here(TileSoloMachine m) {
        World w = m.getWorldObj();
        return w != null && !w.isRemote && !m.isInvalid() && m.owner != null && m.machine() == m
            && w.blockExists(m.xCoord, m.yCoord, m.zCoord) && w.getTileEntity(m.xCoord, m.yCoord, m.zCoord) == m
            && TeamScope.mayMine(m.owner, w, m.xCoord, m.zCoord);
    }

    /** Existing handler checks window id and claims. Repeat identity and reach before applying any change. */
    static boolean mayEdit(TileSoloMachine m, EntityPlayer p) {
        return m != null && p != null && !p.isDead && p.worldObj == m.getWorldObj() && com.valier.tweaks.LootSpawners.mayChange(p, m.getWorldObj(), m.xCoord, m.yCoord, m.zCoord)
            && p.getDistanceSq(m.xCoord + 0.5, m.yCoord + 0.5, m.zCoord + 0.5) <= 64.0 && here(m);
    }

    // Called on the server thread. The wire carries only indices and signed single steps.
    static boolean edit(TileSoloMachine m, EntityPlayer p, int action, int cell, int step) {
        if (!mayEdit(m, p) || !MachineProfile.gregTech() || !handles(m.kind())) return false;
        boolean sieve = m.kind() == SoloKind.RECIPE_FILTER;
        if (cell < 0 || cell >= (sieve ? 1 : N)) return false;
        Plan plan = m.routing;
        if (action == GHOST) {
            if (step != 0 && step != 1) return false;
            ItemStack held = step == 1 ? null : p.inventory.getItemStack();
            if (step == 0 && (!legal(held) || held.hasTagCompound() && held.getTagCompound().toString().length() > 1024))
                return false;
            Object map = held == null || !sieve ? null : MapGate.resolve(held);
            if (sieve && held != null && map == null) return false;
            if (plan == null) m.routing = plan = new Plan();
            plan.keys[cell] = held == null ? null : held.copy();
            if (sieve && held != null) plan.keys[cell].stackSize = 1;
            plan.map = map;
        } else {
            if (sieve || plan == null || !positive(plan.keys[cell]) || step != 1 && step != -1) return false;
            if (action == COUNT) {
                ItemStack key = plan.keys[cell];
                int n = key.stackSize + step;
                if (n < 1 || n > max(key)) return false;
                key.stackSize = n;
            } else if (action == TARGET) {
                plan.to[cell] = Math.floorMod(plan.to[cell] + step, N);
            } else return false;
        }
        m.changed = true;
        m.saveSoon();
        return true;
    }

    /** GT classes are used only after the profile gate. Unknown maps fail closed even in inverted mode. */
    private static final class MapGate {
        private static RecipeMap<?> resolve(ItemStack s) {
            if (!positive(s)) return null;
            try {
                IMetaTileEntity meta = ItemMachines.getMetaTileEntity(s);
                if (!(meta instanceof RecipeMapWorkable)) return null;
                RecipeMap<?> map = ((RecipeMapWorkable) meta).getRecipeMap();
                return map != null && RecipeMap.ALL_RECIPE_MAPS.get(map.unlocalizedName) == map ? map : null;
            } catch (LinkageError | RuntimeException unsupported) {
                return null;
            }
        }

        static boolean accepts(Plan p, int mode, ItemStack s) {
            if (mode < 0 || mode > 3 || !positive(p.keys[0]) || mode < 2 && s.hasTagCompound()) return false;
            try {
                if (p.map == null) p.map = resolve(p.keys[0]);
                if (!(p.map instanceof RecipeMap<?>)) return false;
                RecipeMap<?> map = (RecipeMap<?>) p.map;
                return RecipeMap.ALL_RECIPE_MAPS.get(map.unlocalizedName) == map
                    && (map.containsInput(s.copy()) != ((mode & 1) != 0));
            } catch (LinkageError | RuntimeException unsupported) {
                return false;
            }
        }
    }

    private static boolean accepts(TileSoloMachine m, int i, ItemStack s) {
        return m.kind() == SoloKind.ITEM_ROUTER ? matches(m.routing.keys[i], s)
            : m.kind() == SoloKind.RECIPE_FILTER && MapGate.accepts(m.routing, m.mode, s);
    }

    static boolean slot(TileSoloMachine m, int i, ItemStack s) {
        if (!MachineProfile.gregTech() || m.routing == null || i < 0 || i >= N || !positive(s)
            || !here(m) || !MachineProfile.canRun(m) || !accepts(m, i, s)) return false;
        ItemStack old = m.slots[i];
        return old == null || matches(old, s) && old.stackSize < max(old);
    }

    static int wants(TileSoloMachine m, ItemStack s) {
        if (!MachineProfile.gregTech() || m.routing == null || !positive(s) || !here(m) || !MachineProfile.canRun(m))
            return 0;
        boolean sieve = m.kind() == SoloKind.RECIPE_FILTER;
        if (sieve && !accepts(m, 0, s)) return 0;
        int free = -1;
        for (int i = 0; i < N; i++) {
            if (!sieve && !accepts(m, i, s)) continue;
            ItemStack old = m.slots[i];
            if (matches(old, s) && old.stackSize < max(old)) return 1 << i;
            if (old == null && free < 0) free = i;
        }
        return free < 0 ? 0 : 1 << free;
    }

    @Override
    boolean takes(ItemStack[] filter, int mode, ItemStack s) {
        // The standard six-filter array is intentionally not a router configuration.
        // Server placement and tags are handled by slot() and wants().
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    private static TileSoloMachine rear(TileSoloMachine m) {
        if (m.facing < 2 || m.facing > 5) return null;
        int x = m.xCoord + (m.facing == 4 ? 1 : m.facing == 5 ? -1 : 0);
        int z = m.zCoord + (m.facing == 2 ? 1 : m.facing == 3 ? -1 : 0);
        // Both inventories are saved in the same chunk, so there is no cross-chunk transfer window.
        if ((m.xCoord >> 4) != (x >> 4) || (m.zCoord >> 4) != (z >> 4)
            || !m.getWorldObj().blockExists(x, m.yCoord, z)) return null;
        TileEntity te = m.getWorldObj().getTileEntity(x, m.yCoord, z);
        if (te == null || te == m || te.getClass() != TileSoloMachine.class) return null;
        TileSoloMachine dst = (TileSoloMachine) te;
        if (dst.getWorldObj() != m.getWorldObj() || dst.xCoord != x || dst.zCoord != z || dst.yCoord != m.yCoord
            || !(m.owner.equals(dst.owner) || m.scope().equals(dst.scope())) || !here(dst) || !MachineProfile.canRun(dst) || !dst.allowed()
            || handles(dst.kind()) || dst.slots == m.slots) return null;
        return dst;
    }

    /** Commit a pair of ordinary array writes, after all validation and item copying. */
    private static void move(TileSoloMachine m, int from, TileSoloMachine dst, int to, int n) {
        ItemStack src = m.slots[from], old = dst.slots[to];
        ItemStack out = src.copy();
        out.stackSize = n + (old == null ? 0 : old.stackSize);
        ItemStack left = null;
        if (src.stackSize != n) {
            left = src.copy();
            left.stackSize -= n;
        }
        m.slots[from] = left;
        dst.slots[to] = out;
        dst.changed = true;
    }

    private static boolean stock(TileSoloMachine m, TileSoloMachine dst, int i, ItemStack s) {
        Plan p = m.routing;
        if (!matches(s, p.keys[i])) return false;
        int slot = p.to[i];
        if (slot < 0 || slot >= N) return false;
        ItemStack old = dst.slots[slot];
        if (old != null && (old == s || !matches(old, s))) return false;
        int limit = Math.min(Math.min(max(s), dst.getInventoryStackLimit()), p.keys[i].stackSize);
        int need = limit - (old == null ? 0 : old.stackSize);
        if (need <= 0 || s.stackSize < need) return false;
        ItemStack probe = s.copy();
        probe.stackSize = need;
        if (!dst.canInsertItem(slot, probe, m.facing)) return false;
        move(m, i, dst, slot, need);
        return true;
    }

    private static boolean sift(TileSoloMachine m, int i, ItemStack s) {
        if (!MapGate.accepts(m.routing, m.mode, s)) return false;
        int empty = -1;
        for (int slot = N; slot < N * 2; slot++) {
            ItemStack old = m.slots[slot];
            if (old == null) {
                if (empty < 0) empty = slot;
                continue;
            }
            if (old == s || !matches(old, s)) continue;
            int n = Math.min(s.stackSize, max(s) - old.stackSize);
            if (n <= 0) continue;
            move(m, i, m, slot, n);
            return true;
        }
        if (empty < 0) return false;
        move(m, i, m, empty, s.stackSize);
        return true;
    }

    @Override
    void tick(TileSoloMachine m) {
        m.used = 0;
        m.onMagic = false;
        m.status = TileRecipeMachine.IDLE;
        m.level = 0;
        Plan p = m.routing;
        if (p == null || m.kind() != kind || !MachineProfile.gregTech()) return;
        if (p.glow > 0) {
            p.glow--;
            m.status = TileRecipeMachine.RUNNING;
            m.level = p.lastLevel;
        }
        if (!m.changed && p.cooldown > 0) {
            p.cooldown--;
            return;
        }
        m.changed = false;
        p.cooldown = 99;
        if (!MachineProfile.canRun(m) || m.job != null || !here(m) || !m.allowed()) return;
        int occupied = 0;
        for (int i = 0; i < N; i++) if (positive(m.slots[i])) occupied++;
        if (occupied == 0) return;
        p.cooldown = 19;
        boolean router = kind == SoloKind.ITEM_ROUTER;
        TileSoloMachine dst = router ? rear(m) : m;
        if (dst == null) return;
        int level = Math.min(3, Math.max(0, m.overclock));
        while (level > 0 && !(m.charge >= m.drain(level))) level--;
        int first = p.cursor, moved = 0;
        for (int j = 0; j < N && moved <= level; j++) {
            int i = (first + j) % N;
            ItemStack s = m.slots[i];
            if (!legal(s) || !(router ? stock(m, dst, i, s) : sift(m, i, s))) continue;
            moved++;
            p.cursor = (i + 1) % N;
        }
        if (moved == 0) return;
        int paid = moved - 1;
        if (paid > 0) m.charge -= m.drain(paid);
        m.status = TileRecipeMachine.RUNNING;
        m.level = paid;
        p.glow = 4;
        p.lastLevel = paid;
        p.cooldown = 0;
        m.changed = false;
        m.saveSoon();
        if (dst != m) dst.saveSoon();
    }

    @Override
    String note(TileSoloMachine m) {
        if (kind == SoloKind.RECIPE_FILTER) return m.routing == null || m.routing.keys[0] == null
            ? "Set a GT machine sample" : "Map inputs to output slots";
        return "Stock the machine behind";
    }
}
