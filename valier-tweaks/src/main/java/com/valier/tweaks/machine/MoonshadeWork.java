package com.valier.tweaks.machine;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.ChannelAccess;

import cpw.mods.fml.common.Loader;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.IAspectContainer;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.common.lib.research.ResearchManager;

/**
 * 2.27.0, the Moonshade Distillery: Thaumcraft's crucible and Thaumatorium, and Witchery's kettle, cauldron, distillery,
 * oven and spinning wheel, by their own recipe lists. It takes three quarters of the essentia, no altar and no hat; crucible
 * recipes still ask for its owner's research. The pot warms while it keeps making one thing, and a full moon doubles that.
 */
final class MoonshadeWork extends DrawerWork {

    static final int MIN_TIER = 2, HOLD = 4096, WARM = 15, COLD = 2400;
    static final double SHARE = .75;
    private static final String HEAT = "Heat", LAST = "Last", WHEN = "When";

    static final class Brew extends Row {

        double eu;
        /** The essentia it takes, after our share. */
        final Map<String, Integer> essentia = new LinkedHashMap<>();
        String research, from;
        /** The one dimension it works in, or 0. */
        int world;

        @Override
        double eu() {
            return eu;
        }
    }

    private List<Brew> rows = new ArrayList<>();
    private Map<String, List<Brew>> byOut = new HashMap<>();
    private final Set<String> wild = new HashSet<>();
    private int size = -1;

    static boolean available() {
        return MachineProfile.gregTech() && Loader.isModLoaded("Thaumcraft") && Loader.isModLoaded("witchery") && donor() != null;
    }

    private static ItemStack find(String mod, String name, int meta) {
        Item i = (Item) Item.itemRegistry.getObject(mod + ":" + name);
        return i == null ? null : new ItemStack(i, 1, meta);
    }

    /** Witchery's distillery; the kettle and the Thaumatorium's crucible go into it too. */
    static ItemStack donor() {
        return find("witchery", "distilleryidle", 0);
    }

    static ItemStack kettle() {
        return find("witchery", "kettle", 0);
    }

    static ItemStack crucible() {
        return find("Thaumcraft", "blockMetalDevice", 0);
    }

    // ---- the lists --------------------------------------------------------------------------------------------------------------

    static Object read(Object on, String name) throws ReflectiveOperationException {
        for (Class<?> c = on instanceof Class ? (Class<?>) on : on.getClass(); c != null; c = c.getSuperclass()) try {
            Field f = c.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(on instanceof Class ? null : on);
        } catch (NoSuchFieldException up) {}
        throw new NoSuchFieldException(name);
    }

    static Object call(Object on, String name) throws ReflectiveOperationException {
        for (Class<?> c = on instanceof Class ? (Class<?>) on : on.getClass(); c != null; c = c.getSuperclass()) try {
            Method m = c.getDeclaredMethod(name);
            m.setAccessible(true);
            return m.invoke(on instanceof Class ? null : on);
        } catch (NoSuchMethodException up) {}
        throw new NoSuchMethodException(name);
    }

    /** Empty when that part of the mod isn't as we know it: the others still work. */
    private static Collection<?> list(String type, String... steps) {
        try {
            Object o = Class.forName(type);
            for (String s : steps) o = s.endsWith("()") ? call(o, s.substring(0, s.length() - 2)) : read(o, s);
            return (Collection<?>) o;
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            ValierTweaks.LOG.warn("The Moonshade Distillery finds no {}", type, e);
            return Collections.emptyList();
        }
    }

    private interface Reader {

        void read(Object recipe) throws ReflectiveOperationException;
    }

    private static void each(Collection<?> l, Reader r) {
        try {
            for (Object o : l) r.read(o);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException | NullPointerException e) {
            ValierTweaks.LOG.error("The Moonshade Distillery can't read all of Witchery's recipes", e);
        }
    }

    /** Recipes of a research that is no longer there: nobody can make them. */
    static boolean lost(CrucibleRecipe r) {
        return r.key != null && !r.key.isEmpty() && !r.key.startsWith("@") && ResearchCategories.getResearch(r.key) == null;
    }

    private static ItemStack jar(int n) throws ReflectiveOperationException {
        Object kind = read(read(read(Class.forName("com.emoniph.witchery.Witchery"), "Items"), "GENERIC"), "itemEmptyClayJar");
        try { // its class names client classes, so its methods can't be listed on a server
            return (ItemStack) java.lang.invoke.MethodHandles.publicLookup()
                .findVirtual(kind.getClass(), "createStack", java.lang.invoke.MethodType.methodType(ItemStack.class, int.class))
                .invoke(kind, n);
        } catch (ReflectiveOperationException | RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new ReflectiveOperationException(e);
        }
    }

    private static boolean ok(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0;
    }

    private static boolean need(Brew b, ItemStack... in) {
        for (ItemStack s : in) if (s != null) {
            if (!ok(s) || s.hasTagCompound()) return false;
            ItemStack has = b.in.get(name(s));
            if (has == null) b.in.put(name(s), has = new ItemStack(s.getItem(), 0, s.getItemDamage()));
            has.stackSize += s.stackSize;
        }
        return !b.in.isEmpty();
    }

    private static Brew brew(String from, int tier, double eu, ItemStack... out) {
        Brew b = new Brew();
        List<ItemStack> l = new ArrayList<>();
        for (ItemStack s : out) if (ok(s)) SoloWork.merge(l, s);
        b.out = l.toArray(new ItemStack[0]);
        b.from = from;
        b.tier = tier;
        b.eu = eu;
        return b;
    }

    private void add(List<Brew> l, Brew b) {
        if (b.out.length > 0 && !b.in.isEmpty()) l.add(b);
    }

    private void build() {
        List<?> crafts = ThaumcraftApi.getCraftingRecipes();
        if (crafts.size() == size) return;
        List<Brew> l = new ArrayList<>();
        Set<String> exact = new HashSet<>();
        wild.clear();
        for (Object o : crafts) if (o instanceof CrucibleRecipe) {
            CrucibleRecipe r = (CrucibleRecipe) o;
            if (!ok(r.getRecipeOutput()) || r.aspects == null || r.catalyst == null || lost(r)) continue;
            List<?> with = r.catalyst instanceof List ? (List<?>) r.catalyst : Collections.singletonList(r.catalyst);
            Set<String> seen = new HashSet<>();
            for (Object c : with) {
                if (!(c instanceof ItemStack) || ((ItemStack) c).getItem() == null || !seen.add(name((ItemStack) c)) || seen.size() > 64) continue;
                ItemStack one = ((ItemStack) c).copy();
                one.stackSize = 1;
                int sum = 0;
                for (Aspect a : r.aspects.getAspects()) if (a != null) sum += r.aspects.getAmount(a);
                Brew b = brew("crucible", MIN_TIER, 500 + 100 * sum, r.getRecipeOutput());
                for (Aspect a : r.aspects.getAspects()) if (a != null) b.essentia.put(a.getTag(), (int) Math.ceil(r.aspects.getAmount(a) * SHARE));
                b.research = r.key;
                if (need(b, one)) add(l, b);
            }
        }
        each(list("com.emoniph.witchery.crafting.KettleRecipes", "instance()", "recipes"), r -> {
            ItemStack out = ((ItemStack) read(r, "output")).copy();
            out.stackSize += (Integer) read(r, "hatBonus");
            float power = (Float) read(r, "power");
            Brew b = brew("kettle", power >= 1000 ? 3 : MIN_TIER, 4000 + 4 * power, out);
            b.fluid.add(new FluidStack(FluidRegistry.WATER, 1000));
            b.world = (Integer) read(r, "dimension");
            if (need(b, (ItemStack[]) read(r, "inputs"))) add(l, b);
        });
        each(list("com.emoniph.witchery.crafting.DistilleryRecipes", "instance()", "recipes"), r -> {
            Brew b = brew("distillery", MIN_TIER, 8000, (ItemStack[]) read(r, "outputs"));
            int jars = (Integer) read(r, "jars");
            if (need(b, (ItemStack[]) read(r, "inputs")) && (jars <= 0 || need(b, jar(jars)))) add(l, b);
        });
        each(list("com.emoniph.witchery.crafting.SpinningRecipes", "instance()", "recipes"), r -> {
            Brew b = brew("wheel", MIN_TIER, 8000, (ItemStack) read(r, "result"));
            if (need(b, (ItemStack) read(r, "fibre")) && need(b, (ItemStack[]) read(r, "modifiers"))) add(l, b);
        });
        each(list("com.emoniph.witchery.brewing.WitcheryBrewRegistry", "INSTANCE", "getRecipes()"), a -> {
            int power = (Integer) read(read(a, "powerCost"), "power");
            for (Object r : (Collection<?>) call(a, "getExpandedRecipes")) {
                Brew b = brew("cauldron", power >= 1000 ? 3 : MIN_TIER, 4000 + 4 * power, (ItemStack) read(r, "result"));
                b.fluid.add(new FluidStack(FluidRegistry.WATER, 1000));
                if (need(b, (ItemStack[]) read(r, "ingredients"))) add(l, b);
            }
        });
        if (Loader.isModLoaded("WitcheryExtras")) each(list("alkalus.main.core.crafting.OvenRecipes", "getRecipeMap()"), r -> {
            if (!(Boolean) call(r, "isValid")) return;
            ItemStack fume = ((ItemStack) read(r, "outputJar")).copy(), rest = (ItemStack) read(r, "output"), in = (ItemStack) read(r, "inputs");
            fume.stackSize = Math.max(1, (Integer) read(r, "outputAmountJar"));
            if (rest != null) (rest = rest.copy()).stackSize = Math.max(1, (Integer) read(r, "outputAmount1"));
            String ore = (String) read(r, "validOreDictInput");
            for (ItemStack one : in != null ? Collections.singletonList(in) : ore == null ? Collections.<ItemStack>emptyList() : OreDictionary.getOres(ore)) {
                Brew b = brew("oven", MIN_TIER, 2000, fume, rest);
                if (need(b, one) && need(b, jar(Math.max(1, (Integer) read(r, "jars"))))) add(l, b);
            }
        });
        for (Brew b : l) for (String k : b.in.keySet()) if (!k.endsWith("@" + OreDictionary.WILDCARD_VALUE)) exact.add(k.substring(0, k.lastIndexOf('@')));
        List<Brew> more = new ArrayList<>();
        for (Brew b : l) for (String k : new ArrayList<>(b.in.keySet())) if (k.endsWith("@" + OreDictionary.WILDCARD_VALUE)) {
            String item = k.substring(0, k.lastIndexOf('@'));
            ItemStack was = b.in.get(k);
            if (!exact.contains(item)) { // any of them counts as the first
                b.in.remove(k);
                b.in.put(item + "@0", new ItemStack(was.getItem(), was.stackSize, 0));
                wild.add(item);
            } else if (b.in.size() == 1) { // some of them have recipes of their own: one for each
                b.in.remove(k);
                b.in.put(item + "@0", new ItemStack(was.getItem(), was.stackSize, 0));
                for (int i = 1; i < 16; i++) {
                    Brew c = brew(b.from, b.tier, b.eu, b.out);
                    c.essentia.putAll(b.essentia);
                    c.research = b.research;
                    c.fluid.addAll(b.fluid);
                    c.in.put(item + "@" + i, new ItemStack(was.getItem(), was.stackSize, i));
                    more.add(c);
                }
            }
        }
        l.addAll(more);
        Map<String, List<Brew>> by = new HashMap<>();
        for (Brew b : l) for (ItemStack s : b.out) by.computeIfAbsent(name(s), k -> new ArrayList<>()).add(b);
        for (Map.Entry<String, List<Brew>> e : by.entrySet()) e.getValue().sort((a, b) -> Integer.compare(gives(b, e.getKey()), gives(a, e.getKey()))); // the one that makes most first
        rows = l;
        byOut = by;
        if (MachineProfile.loaded()) size = crafts.size();
    }

    private static int gives(Brew b, String out) {
        int n = 0;
        for (ItemStack s : b.out) if (name(s).equals(out)) n += s.stackSize;
        return n;
    }

    @Override
    List<Brew> of(ItemStack out) {
        if (out == null || out.getItem() == null) return Collections.emptyList();
        build();
        List<Brew> l = byOut.getOrDefault(name(out), Collections.emptyList());
        boolean tagged = false;
        for (Brew b : l) for (ItemStack s : b.out) tagged |= s.hasTagCompound();
        if (!tagged) return l;
        List<Brew> same = new ArrayList<>(); // things of one kind that only their tag tells apart
        for (Brew b : l) for (ItemStack s : b.out) if (name(s).equals(name(out)) && ItemStack.areItemStackTagsEqual(s, out)) {
            same.add(b);
            break;
        }
        return same;
    }

    @Override
    List<Brew> all() {
        build();
        return rows;
    }

    @Override
    String part(String name) {
        int at = name.lastIndexOf('@');
        return at > 0 && wild.contains(name.substring(0, at)) ? name.substring(0, at) + "@0" : name;
    }

    // ---- essentia ----------------------------------------------------------------------------------------------------------------

    /** How much more of this it stores, for what it was told to make. */
    int thirst(TileSoloMachine m, String aspect) {
        for (ItemStack w : m.filter) if (w != null) for (Brew b : of(w)) if (aspect == null || b.essentia.containsKey(aspect)) {
            if (aspect != null) return Math.max(0, HOLD - m.essentia.getOrDefault(aspect, 0));
            for (String a : b.essentia.keySet()) if (m.essentia.getOrDefault(a, 0) < HOLD) return 1;
        }
        return 0;
    }

    private static long has(TileSoloMachine m, String a) {
        long n = m.essentia.getOrDefault(a, 0);
        String sc = m.scope();
        for (String b : TileMachine.names(m.tags[TileRecipeMachine.TAG_FLUID_IN])) if (a.equals(ChannelAccess.peekEssentia(sc, b))) n += ChannelAccess.essentia(sc, b);
        for (IAspectContainer c : SoloThaum.jars(m)) n += c.containerContains(Aspect.getAspect(a));
        return n;
    }

    private static void take(TileSoloMachine m, String a, int n) {
        n -= m.takeEssentia(a, n);
        String sc = m.scope();
        for (String b : TileMachine.names(m.tags[TileRecipeMachine.TAG_FLUID_IN])) if (n > 0 && a.equals(ChannelAccess.peekEssentia(sc, b))) n -= ChannelAccess.takeEssentia(sc, b, n);
        Aspect q = Aspect.getAspect(a);
        if (n > 0) for (IAspectContainer c : SoloThaum.jars(m)) {
            int k = Math.min(n, c.containerContains(q));
            if (k > 0 && c.takeFromContainer(q, k)) n -= k;
        }
    }

    static boolean knows(TileSoloMachine m, String research) {
        if (research == null || research.isEmpty()) return true;
        String who = SoloThaum.Infuser.owner(m);
        return who != null && ResearchManager.isResearchComplete(who, research);
    }

    private static int spirits() {
        try {
            return (Integer) read(call(Class.forName("com.emoniph.witchery.util.Config"), "instance"), "dimensionDreamID");
        } catch (ReflectiveOperationException | LinkageError e) {
            return 0;
        }
    }

    private static String title(String research) {
        ResearchItem r = ResearchCategories.getResearch(research);
        return r == null ? research : r.getName();
    }

    @Override
    String lacks(TileGrandMachine m, Row r) {
        Brew b = (Brew) r;
        if (b.world != 0 && m.getWorldObj().provider.dimensionId != b.world) return "Brews only in " + (b.world == spirits() ? "the Spirit World" : "dimension " + b.world);
        if (!knows(m, b.research)) return "Its owner has not researched " + title(b.research);
        for (Map.Entry<String, Integer> e : b.essentia.entrySet()) {
            long left = e.getValue() - has(m, e.getKey());
            if (left > 0) return "Lacks " + left + " " + Aspect.getAspect(e.getKey()).getName() + " essentia";
        }
        return null;
    }

    @Override
    int most(TileGrandMachine m, Row r, int have) {
        for (Map.Entry<String, Integer> e : ((Brew) r).essentia.entrySet()) if (e.getValue() > 0) have = (int) Math.min(have, has(m, e.getKey()) / e.getValue());
        return have;
    }

    @Override
    void begun(TileGrandMachine m, Row r, TileRecipeMachine.Job j) {
        for (Map.Entry<String, Integer> e : ((Brew) r).essentia.entrySet()) take(m, e.getKey(), e.getValue() * j.parallel);
        String now = name(r.out[0]);
        long time = m.getWorldObj().getTotalWorldTime();
        boolean kept = now.equals(m.own.getString(LAST)) && time - m.own.getLong(WHEN) < COLD;
        m.own.setInteger(HEAT, kept ? Math.min(WARM, m.own.getInteger(HEAT) + 1) : 0);
        m.own.setString(LAST, now);
        m.own.setLong(WHEN, time);
        int colour = 0;
        for (Map.Entry<String, Integer> e : ((Brew) r).essentia.entrySet()) if (colour == 0) colour = Aspect.getAspect(e.getKey()).getColor();
        colour = LeyWork.bright(colour == 0 ? COLOURS[Math.floorMod(now.hashCode(), COLOURS.length)] : colour);
        int heat = m.own.getInteger(HEAT);
        if (m.tint != colour || m.many != heat) {
            m.tint = colour;
            m.many = heat;
            m.sync();
        }
    }

    private static final int[] COLOURS = { 0x7CF05A, 0xB46CFF, 0x5AC8FF, 0xFF6AA8, 0xFFB43C, 0x4CE0B0 };

    // ---- the pot and the moon ------------------------------------------------------------------------------------------------------

    /** Percent more it makes now. */
    static int warmth(TileGrandMachine m) {
        boolean full = m.getWorldObj().provider.getMoonPhase(m.getWorldObj().getWorldTime()) == 0;
        return m.own.getInteger(HEAT) * (full ? 2 : 1);
    }

    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        super.done(o, j);
        TileGrandMachine m = (TileGrandMachine) o;
        double b = j.done <= 0 ? 1 : Math.max(1, j.bonus / j.done);
        j.chance[j.chance.length - 1] += (int) Math.round(100 * warmth(m) / b); // given with b again
        m.own.setLong(WHEN, m.getWorldObj().getTotalWorldTime());
    }

    @Override
    String busy(TileGrandMachine m) {
        int w = warmth(m);
        return w == 0 ? "The pot is warming" : "Warm pot: " + w + "% more" + (w > m.own.getInteger(HEAT) ? ", by the full moon" : "");
    }

    @Override
    String thing() {
        return "brew";
    }

    @Override
    String[] pages() {
        return new String[] { "thaumcraft.alchemy", "witchery_brewing", "witchery_brewing_plus", "witchery_distilling", "witchery_spinning", "witchery_cooking" };
    }
}
