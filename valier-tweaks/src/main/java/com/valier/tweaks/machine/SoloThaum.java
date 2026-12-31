package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.UsernameCache;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.tweaks.storage.ChannelAccess;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.lib.research.ResearchManager;

/** 2.21.0: the machines that work Thaumcraft's essentia. */
final class SoloThaum {

    private SoloThaum() {}

    /** Jars and essentia barrels touching a machine. */
    static List<IAspectContainer> jars(TileSoloMachine m) {
        List<IAspectContainer> l = new ArrayList<>();
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = m.xCoord + d.offsetX, y = m.yCoord + d.offsetY, z = m.zCoord + d.offsetZ;
            TileEntity te = m.getWorldObj()
                .blockExists(x, y, z) ? m.getWorldObj()
                    .getTileEntity(x, y, z) : null;
            if (te instanceof IAspectContainer && !(te instanceof TileMachineIO)) l.add((IAspectContainer) te);
        }
        return l;
    }

    /** Breaks items down into all the essentia in them, for essentia barrels by tag, jars touching it, and tubes. */
    static final class Transposer extends SoloWork {

        static final int CAP = 4_096, EUT = 16, EACH = 2;
        private static final Map<Long, AspectList> known = new HashMap<>();

        static AspectList of(ItemStack s) {
            ItemStack one = s.copy();
            one.stackSize = 1;
            AspectList l = ThaumcraftCraftingManager.getObjectTags(one);
            return ThaumcraftCraftingManager.getBonusTags(one, l);
        }

        static AspectList aspects(ItemStack s) {
            if (s.hasTagCompound()) return of(s);
            AspectList l = known.get(key(s));
            if (l == null) {
                l = of(s);
                if (l == null) l = new AspectList();
                if (known.size() > 5_000) known.clear();
                known.put(key(s), l);
            }
            return l;
        }

        static int sum(AspectList l) {
            int n = 0;
            if (l != null) for (Aspect a : l.getAspects()) if (a != null) n += l.getAmount(a);
            return n;
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            return s != null && s.getItem() != null && sum(aspects(s)) > 0;
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            for (int i = 0; i < TileSoloMachine.IN; i++) {
                if (m.slots[i] == null) continue;
                AspectList l = aspects(m.slots[i]);
                int each = sum(l);
                if (each <= 0) continue;
                int p = Math.min(m.atOnce(EUT, 1, m.parallel()), Math.min(m.slots[i].stackSize, (CAP - m.essentiaHeld()) / each));
                if (p <= 0) {
                    m.why = TileRecipeMachine.FULL;
                    return null;
                }
                NBTTagCompound t = new NBTTagCompound();
                for (Aspect a : l.getAspects()) if (a != null) t.setInteger(a.getTag(), l.getAmount(a) * p);
                m.slots[i].stackSize -= p;
                tidy(m);
                m.why = 0;
                TileRecipeMachine.Job j = job(m, new ArrayList<>(), p, EUT, 10 + EACH * each);
                j.extra = t;
                return j;
            }
            return null;
        }

        @Override
        void done(TileSoloMachine m, TileRecipeMachine.Job j) {
            if (j.extra == null) return;
            for (Object o : j.extra.func_150296_c()) m.essentia.merge((String) o, j.extra.getInteger((String) o), Integer::sum);
        }

        /** What it holds goes to its tags, then to what touches it. */
        static void push(TileSoloMachine m) {
            List<IAspectContainer> jars = null;
            String sc = null;
            boolean went = false;
            for (Map.Entry<String, Integer> e : new ArrayList<>(m.essentia.entrySet())) {
                int left = e.getValue();
                if (!m.tags[TileRecipeMachine.TAG_FLUID_OUT].isEmpty()) {
                    if (sc == null) sc = m.scope();
                    for (int pass = 0; pass < 2; pass++) for (String n : TileMachine.names(m.tags[TileRecipeMachine.TAG_FLUID_OUT]))
                        if (left > 0) left -= ChannelAccess.putEssentia(sc, n, e.getKey(), left, pass == 1); // the barrel holding it before an empty one
                }
                if (left > 0) {
                    if (jars == null) jars = jars(m);
                    Aspect a = Aspect.getAspect(e.getKey());
                    for (IAspectContainer c : jars) if (a != null && left > 0 && c.doesContainerAccept(a)) left = c.addToContainer(a, left);
                }
                if (left == e.getValue()) continue;
                went = true;
                if (left <= 0) m.essentia.remove(e.getKey());
                else m.essentia.put(e.getKey(), left);
            }
            if (went) m.markDirty();
        }
    }

    /** Infusion with no altar: the parts in its slots, essentia by tag or from jars touching it, by its owner's research. */
    static final class Infuser extends SoloWork {

        private final Map<Long, List<InfusionRecipe>> known = new HashMap<>();
        private int size;

        private List<InfusionRecipe> of(ItemStack s) {
            List<?> all = ThaumcraftApi.getCraftingRecipes();
            if (all.size() != size) {
                size = all.size();
                known.clear();
                for (Object o : all) {
                    if (!(o instanceof InfusionRecipe)) continue;
                    InfusionRecipe r = (InfusionRecipe) o;
                    Object out = r.getRecipeOutput();
                    if (!(out instanceof ItemStack) || ((ItemStack) out).getItem() == null || r.getRecipeInput() == null || r.getComponents() == null || r.getAspects() == null) continue;
                    known.computeIfAbsent(key((ItemStack) out), k -> new ArrayList<>())
                        .add(r);
                }
            }
            return known.getOrDefault(key(s), java.util.Collections.emptyList());
        }

        private static boolean is(ItemStack has, ItemStack want) {
            return want != null && InfusionRecipe.areItemStacksEqual(has, want, true);
        }

        @Override
        boolean makes(ItemStack s) {
            return !of(s).isEmpty();
        }

        @Override
        boolean takes(ItemStack[] make, int mode, ItemStack s) {
            if (s == null || s.getItem() == null) return false;
            for (ItemStack w : make) if (w != null) for (InfusionRecipe r : of(w)) {
                if (is(s, r.getRecipeInput())) return true;
                for (ItemStack c : r.getComponents()) if (is(s, c)) return true;
            }
            return false;
        }

        /** The core a recipe asks for: unstable ones need a higher one, and are then as safe as the rest. */
        static int tier(InfusionRecipe r) {
            return Math.max(1, Math.min(5, 1 + r.getInstability() / 3));
        }

        static int essentia(InfusionRecipe r) {
            int n = 0;
            for (Aspect a : r.getAspects()
                .getAspects()) if (a != null) n += r.getAspects()
                    .getAmount(a);
            return n;
        }

        /** Its self-test's player, who never logged in. */
        static String tester;

        private static String owner(TileSoloMachine m) {
            if (tester != null) return tester;
            if (m.owner == null) return null;
            String n = UsernameCache.getLastKnownUsername(m.owner);
            if (n != null) return n;
            GameProfile p = MinecraftServer.getServer()
                .func_152358_ax()
                .func_152652_a(m.owner);
            return p == null ? null : p.getName();
        }

        @Override
        TileRecipeMachine.Job start(TileSoloMachine m) {
            if (!told(m.filter)) {
                m.why = TileSoloMachine.PICK;
                return null;
            }
            for (ItemStack w : m.filter) if (w != null) for (InfusionRecipe r : of(w)) {
                TileRecipeMachine.Job j = infuse(m, r);
                if (j == null) continue;
                m.why = 0;
                return j;
            }
            return null;
        }

        /** Barrels its parts may come from, by its tags: what each holds and how many are still there to take. */
        private static final class Store {

            String[] names;
            ItemStack[] what;
            long[] has, took;

            Store(TileSoloMachine m, String sc) {
                names = TileMachine.names(m.tags[TileRecipeMachine.TAG_IN]);
                what = new ItemStack[names.length];
                has = new long[names.length];
                took = new long[names.length];
                for (int i = 0; i < names.length; i++) {
                    what[i] = ChannelAccess.peekItem(sc, names[i]);
                    has[i] = what[i] == null ? 0 : ChannelAccess.count(sc, names[i]);
                }
            }
        }

        /** Takes one set of parts out of a copy of its slots, then its barrels; null when some are missing. */
        private static ItemStack[] parts(ItemStack[] in, InfusionRecipe r, Store st) {
            long[] was = st.took.clone();
            ItemStack[] left = parts0(in, r, st);
            if (left == null) st.took = was;
            return left;
        }

        private static ItemStack[] parts0(ItemStack[] in, InfusionRecipe r, Store st) {
            ItemStack[] left = new ItemStack[in.length];
            for (int i = 0; i < in.length; i++) left[i] = in[i] == null ? null : in[i].copy();
            for (int c = -1; c < r.getComponents().length; c++) {
                ItemStack want = c < 0 ? r.getRecipeInput() : r.getComponents()[c];
                boolean got = false;
                for (int i = 0; i < left.length && !got; i++) if (left[i] != null && is(left[i], want)) {
                    if (--left[i].stackSize <= 0) left[i] = null;
                    got = true;
                }
                for (int i = 0; i < st.names.length && !got; i++) if (st.what[i] != null && st.took[i] < st.has[i] && is(st.what[i], want)) {
                    st.took[i]++;
                    got = true;
                }
                if (!got) return null;
            }
            return left;
        }

        private static TileRecipeMachine.Job infuse(TileSoloMachine m, InfusionRecipe r) {
            ItemStack[] in = java.util.Arrays.copyOf(m.slots, TileSoloMachine.IN);
            String sc = m.scope();
            Store st = new Store(m, sc);
            if (parts(in, r, st) == null) return null;
            java.util.Arrays.fill(st.took, 0);
            if (tier(r) > m.tier()) {
                m.why = TileSoloMachine.BETTER_CORE;
                return null;
            }
            String who = owner(m);
            if (r.getResearch() != null && !r.getResearch()
                .isEmpty() && (who == null || !ResearchManager.isResearchComplete(who, r.getResearch()))) {
                m.why = TileSoloMachine.NO_RESEARCH;
                return null;
            }
            int eut = ItemVoltageCore.volts(tier(r)) * 15 / 16 > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) (ItemVoltageCore.volts(tier(r)) * 15 / 16);
            int may = m.atOnce(eut, 1, m.parallel()), did = 0;
            ItemStack out = ((ItemStack) r.getRecipeOutput()).copy();
            while (may > 0 && !m.fits(new ItemStack[] { out }, null, may)) may--;
            if (may == 0) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            List<IAspectContainer> jars = jars(m);
            String[] names = TileMachine.names(m.tags[TileRecipeMachine.TAG_FLUID_IN]);
            for (Aspect a : r.getAspects()
                .getAspects()) if (a != null) {
                    long has = m.essentia.getOrDefault(a.getTag(), 0);
                    int each = r.getAspects()
                        .getAmount(a);
                    for (String n : names) if (a.getTag()
                        .equals(ChannelAccess.peekEssentia(sc, n))) has += ChannelAccess.essentia(sc, n);
                    for (IAspectContainer c : jars) has += c.containerContains(a);
                    if (each > 0) may = (int) Math.min(may, has / each);
                }
            if (may <= 0) {
                m.why = TileSoloMachine.NO_ESSENTIA;
                return null;
            }
            for (; did < may; did++) {
                ItemStack[] next = parts(in, r, st);
                if (next == null) break;
                in = next;
            }
            for (Aspect a : r.getAspects()
                .getAspects()) if (a != null) {
                    int need = r.getAspects()
                        .getAmount(a) * did;
                    need -= m.takeEssentia(a.getTag(), need);
                    for (String n : names) if (need > 0 && a.getTag()
                        .equals(ChannelAccess.peekEssentia(sc, n))) need -= ChannelAccess.takeEssentia(sc, n, need);
                    for (IAspectContainer c : jars) {
                        int k = Math.min(need, c.containerContains(a));
                        if (k > 0 && c.takeFromContainer(a, k)) need -= k;
                    }
                }
            for (int i = 0; i < st.names.length; i++) for (long n = st.took[i]; n > 0;) {
                ItemStack got = ChannelAccess.takeItem(sc, st.names[i], (int) Math.min(64, n));
                if (got == null || got.stackSize <= 0) break;
                n -= got.stackSize;
            }
            System.arraycopy(in, 0, m.slots, 0, in.length);
            out.stackSize *= did;
            return job(m, java.util.Collections.singletonList(out), did, eut, 100 + 4 * essentia(r));
        }

        @Override
        String[] pages() {
            return new String[] { "thaumcraft.infusion" };
        }
    }
}
