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
 * oven and spinning wheel, Blood Magic's chemistry set, and what {@link AlchemyLists} adds, by their own recipe lists. It
 * takes three quarters of the essentia, life essence and mana, no altar and no hat; crucible recipes still ask for its owner's research, and alchemy for a
 * blood orb its owner has used. The pot warms while it keeps making one thing, and a full moon doubles that.
 */
final class MoonshadeWork extends DrawerWork {

    static final int MIN_TIER = 2, HOLD = 4096, WARM = 15, COLD = 2400;
    static final double SHARE = .75;
    private static final String HEAT = "Heat", LAST = "Last", WHEN = "When", PLAIN = "Plain";

    static final class Brew extends Row {

        double eu;
        /** The essentia it takes, after our share. */
        final Map<String, Integer> essentia = new LinkedHashMap<>();
        String research, from;
        /** The one dimension it works in, or 0. */
        int world;
        /** Life essence for one, after our share, and the blood orb its owner must have used. */
        int life, orb;
        /** Mana for one, after our share. */
        int mana;
        /** Neither warmth nor magic makes more of it: that would be something for nothing. */
        boolean plain;
        /** How many of what it gives back at the end are only empty buckets and the like. */
        int empties;

        @Override
        double eu() {
            return eu;
        }

        /** The same with another kind of this item. */
        Brew with(String item, ItemStack was, int meta) {
            Brew c = brew(from, tier, eu, out);
            c.essentia.putAll(essentia);
            c.research = research;
            c.fluid.addAll(fluid);
            c.in.putAll(in);
            c.world = world;
            c.life = life;
            c.orb = orb;
            c.mana = mana;
            c.plain = plain;
            c.empties = empties;
            c.lent.addAll(lent);
            c.in.put(item + "@" + meta, new ItemStack(was.getItem(), was.stackSize, meta));
            return c;
        }
    }

    private List<Brew> rows = new ArrayList<>();
    private Map<String, List<Brew>> byOut = new HashMap<>();
    private final Set<String> wild = new HashSet<>();
    private Map<String, Map<net.minecraft.nbt.NBTTagCompound, List<Brew>>> byTag = new HashMap<>();
    private Set<net.minecraftforge.fluids.Fluid> fluids = new HashSet<>();
    private int size = -1;

    static boolean available() {
        return MachineProfile.gregTech() && Loader.isModLoaded("Thaumcraft") && Loader.isModLoaded("witchery") && donor() != null;
    }

    /** Blood Magic's side of it, in a class of its own so that the rest works without that mod. */
    static final class Blood {

        static boolean here() {
            return Loader.isModLoaded("AWWayofTime");
        }

        static net.minecraftforge.fluids.Fluid fluid() {
            return WayofTime.alchemicalWizardry.AlchemicalWizardry.lifeEssenceFluid;
        }

        static List<Brew> read() {
            List<Brew> l = new ArrayList<>();
            for (Object o : WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipeRegistry.recipes) {
                WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipe r = (WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipe) o;
                List<ItemStack> in = new ArrayList<>(), out = new ArrayList<>();
                out.add(r.getResult());
                boolean whole = ok(out.get(0));
                for (ItemStack s : r.getRecipe()) if (s != null) {
                    if (s.getItem() == null) {
                        whole = false;
                        continue;
                    }
                    ItemStack one = s.copy();
                    one.stackSize = 1; // the chemistry set takes one from each slot
                    in.add(one);
                    ItemStack left = one.getItem().hasContainerItem(one) ? one.getItem().getContainerItem(one) : null;
                    if (ok(left)) out.add(left);
                }
                if (!whole) continue;
                Brew b = brew("alchemy", MIN_TIER, 4000, out.toArray(new ItemStack[0]));
                b.empties = b.out.length - 1;
                b.life = (int) Math.ceil(100 * r.getAmountNeeded() * SHARE); // the set takes it for each of its 100 ticks
                b.orb = r.getOrbLevel();
                if (need(b, in.toArray(new ItemStack[0]))) l.add(b);
            }
            return l;
        }

        static int size() {
            return WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipeRegistry.recipes.size();
        }

        static int orb(TileSoloMachine m) {
            String who = SoloThaum.Infuser.owner(m);
            return who == null ? 0 : WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.getCurrentMaxOrb(who);
        }

        static long tank(TileSoloMachine m) {
            long n = 0;
            for (FluidStack f : m.fluidIn) if (f != null && f.getFluid() == fluid()) n += f.amount;
            return n;
        }

        private static long network(TileSoloMachine m) {
            String who = SoloThaum.Infuser.owner(m);
            return who == null ? 0 : Math.max(0, WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.getCurrentEssence(who));
        }

        static long has(TileSoloMachine m) {
            return tank(m) + network(m);
        }

        /** From its tank first, then from its owner's network. */
        static void pay(TileSoloMachine m, long lp) {
            for (FluidStack f : m.fluidIn) if (f != null && f.getFluid() == fluid() && lp > 0) {
                int n = (int) Math.min(lp, f.amount);
                f.amount -= n;
                lp -= n;
            }
            if (lp > 0) WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler.syphonFromNetwork(SoloThaum.Infuser.owner(m), (int) lp);
        }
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

    static boolean ok(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0;
    }

    static boolean need(Brew b, ItemStack... in) {
        for (ItemStack s : in) if (s != null) {
            if (!ok(s)) return false;
            String k = learn(s);
            ItemStack has = b.in.get(k);
            if (has == null) {
                b.in.put(k, has = new ItemStack(s.getItem(), 0, s.getItemDamage()));
                has.setTagCompound(s.getTagCompound());
            }
            has.stackSize += s.stackSize;
        }
        return !b.in.isEmpty();
    }

    static Brew brew(String from, int tier, double eu, ItemStack... out) {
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

    private void theirs(List<Brew> l, String what, java.util.function.Supplier<List<Brew>> read) {
        try {
            for (Brew b : read.get()) add(l, b);
        } catch (LinkageError | RuntimeException e) {
            ValierTweaks.LOG.error("The Moonshade Distillery can't read " + what, e);
        }
    }

    private void build() {
        List<?> crafts = ThaumcraftApi.getCraftingRecipes();
        int now = crafts.size() + (Blood.here() ? Blood.size() : 0) + (AlchemyLists.Flora.here() ? AlchemyLists.Flora.size() : 0) + (AlchemyLists.Tablet.here() ? AlchemyLists.Tablet.size() : 0);
        if (now == size) return;
        List<Brew> l = new ArrayList<>();
        wild.clear();
        for (Object o : crafts) if (o instanceof CrucibleRecipe) {
            CrucibleRecipe r = (CrucibleRecipe) o;
            if (!ok(r.getRecipeOutput()) || r.aspects == null || r.catalyst == null || lost(r)) continue;
            List<?> with = r.catalyst instanceof List ? (List<?>) r.catalyst : Collections.singletonList(r.catalyst);
            Set<String> seen = new HashSet<>();
            for (Object c : with) {
                if (!(c instanceof ItemStack) || ((ItemStack) c).getItem() == null || !seen.add(learn((ItemStack) c)) || seen.size() > 64) continue;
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
        if (Blood.here()) theirs(l, "Blood Magic's alchemy", () -> Blood.read());
        if (AlchemyLists.Flora.here()) theirs(l, "Botania's brews and petals", () -> AlchemyLists.Flora.read());
        theirs(l, "the potions", () -> AlchemyLists.Potions.read());
        if (AlchemyLists.Tablet.here()) theirs(l, "Valier Magic's exchanges", () -> AlchemyLists.Tablet.read());
        wild.addAll(any(l));
        Set<net.minecraftforge.fluids.Fluid> pours = new HashSet<>();
        for (Brew b : l) for (FluidStack f : b.fluid) pours.add(f.getFluid());
        if (Blood.here()) pours.add(Blood.fluid());
        Map<String, Map<net.minecraft.nbt.NBTTagCompound, List<Brew>>> tags = new HashMap<>();
        for (Brew b : l) for (int i = 0; i < b.out.length - b.empties; i++) if (b.out[i].hasTagCompound()) tags.computeIfAbsent(name(b.out[i]), k -> new HashMap<>());
        for (Brew b : l) for (int i = 0; i < b.out.length - b.empties; i++) {
            Map<net.minecraft.nbt.NBTTagCompound, List<Brew>> kinds = tags.get(name(b.out[i])); // things of one kind that only their tag tells apart
            if (kinds != null) kinds.computeIfAbsent(b.out[i].getTagCompound(), k -> new ArrayList<>()).add(b);
        }
        Map<String, List<Brew>> by = new HashMap<>();
        for (Brew b : l) for (int i = 0; i < b.out.length - b.empties; i++) by.computeIfAbsent(name(b.out[i]), k -> new ArrayList<>()).add(b);
        for (Map.Entry<String, List<Brew>> e : by.entrySet()) e.getValue().sort((a, b) -> Integer.compare(gives(b, e.getKey()), gives(a, e.getKey()))); // the one that makes most first
        rows = l;
        byOut = by;
        byTag = tags;
        fluids = pours;
        if (MachineProfile.loaded()) size = now;
    }

    /** Parts of any kind: where some kinds have recipes of their own, one recipe for each; the others count as their first. */
    static Set<String> any(List<Brew> l) {
        Set<String> exact = new HashSet<>(), wild = new HashSet<>();
        for (Brew b : l) for (String k : b.in.keySet()) if (!k.endsWith("@" + OreDictionary.WILDCARD_VALUE)) exact.add(k.substring(0, k.indexOf('@')));
        for (int at = 0; at < l.size(); at++) { // what it adds is looked at too
            Brew b = l.get(at);
            for (String k : new ArrayList<>(b.in.keySet())) if (k.endsWith("@" + OreDictionary.WILDCARD_VALUE)) {
                String item = k.substring(0, k.lastIndexOf('@'));
                ItemStack was = b.in.remove(k);
                if (exact.contains(item)) for (int i = 1; i < 16; i++) l.add(b.with(item, was, i)); // some of them have recipes of their own: one for each
                else wild.add(item); // any of them counts as the first
                b.in.put(item + "@0", new ItemStack(was.getItem(), was.stackSize, 0));
            }
        }
        return wild;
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
        Map<net.minecraft.nbt.NBTTagCompound, List<Brew>> kinds = byTag.get(name(out));
        return kinds == null ? byOut.getOrDefault(name(out), Collections.emptyList()) : kinds.getOrDefault(out.getTagCompound(), Collections.emptyList());
    }

    @Override
    List<Brew> all() {
        build();
        return rows;
    }

    @Override
    String part(String name) {
        int at = name.indexOf('@');
        return at > 0 && name.indexOf('#') < 0 && wild.contains(name.substring(0, at)) ? name.substring(0, at) + "@0" : name;
    }

    @Override
    boolean takes(net.minecraftforge.fluids.Fluid f) {
        build();
        return f != null && fluids.contains(f);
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

    static long has(TileSoloMachine m, String a) {
        long n = m.essentia.getOrDefault(a, 0);
        String sc = m.scope();
        for (String b : TileMachine.names(m.tags[TileRecipeMachine.TAG_FLUID_IN])) if (a.equals(ChannelAccess.peekEssentia(sc, b))) n += ChannelAccess.essentia(sc, b);
        for (IAspectContainer c : SoloThaum.jars(m)) n += c.containerContains(Aspect.getAspect(a));
        return n;
    }

    static void take(TileSoloMachine m, String a, int n) {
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
        if (b.orb > 0 && Blood.orb(m) < b.orb) return "Its owner has never used a level " + b.orb + " blood orb";
        if (b.life > 0 && Blood.has(m) < b.life) return "Lacks " + (b.life - Blood.has(m)) + " life essence";
        if (b.mana > 0) {
            long mana = AlchemyLists.Flora.mana(m);
            if (mana < b.mana) return "Lacks mana: " + b.mana + " wanted, " + mana + " in the pool";
        }
        for (Map.Entry<String, Integer> e : b.essentia.entrySet()) {
            long left = e.getValue() - has(m, e.getKey());
            if (left > 0) return "Lacks " + left + " " + Aspect.getAspect(e.getKey()).getName() + " essentia";
        }
        return null;
    }

    @Override
    int most(TileGrandMachine m, Row r, int have) {
        for (Map.Entry<String, Integer> e : ((Brew) r).essentia.entrySet()) if (e.getValue() > 0) have = (int) Math.min(have, has(m, e.getKey()) / e.getValue());
        int life = ((Brew) r).life, mana = ((Brew) r).mana;
        if (mana > 0) have = (int) Math.min(have, AlchemyLists.Flora.mana(m) / mana);
        return life > 0 ? (int) Math.min(have, Blood.has(m) / life) : have;
    }

    @Override
    void begun(TileGrandMachine m, Row r, TileRecipeMachine.Job j) {
        if (((Brew) r).life > 0) Blood.pay(m, (long) ((Brew) r).life * j.parallel);
        if (((Brew) r).mana > 0) AlchemyLists.Flora.pay(m, (long) ((Brew) r).mana * j.parallel);
        m.own.setBoolean(PLAIN, ((Brew) r).plain);
        for (Map.Entry<String, Integer> e : ((Brew) r).essentia.entrySet()) take(m, e.getKey(), e.getValue() * j.parallel);
        String now = name(r.out[0]);
        long time = m.getWorldObj().getTotalWorldTime();
        boolean kept = now.equals(m.own.getString(LAST)) && time - m.own.getLong(WHEN) < COLD;
        m.own.setInteger(HEAT, kept ? Math.min(WARM, m.own.getInteger(HEAT) + 1) : 0);
        m.own.setString(LAST, now);
        m.own.setLong(WHEN, time);
        int colour = ((Brew) r).life > 0 ? 0xFF3040 : ((Brew) r).mana > 0 ? 0x4CD8FF : 0;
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
        if (m.own.getBoolean(PLAIN)) j.chance[j.chance.length - 1] = 0;
        else j.chance[j.chance.length - 1] += (int) Math.round(100 * warmth(m) / b); // given with b again
        m.own.setLong(WHEN, m.getWorldObj().getTotalWorldTime());
    }

    @Override
    String busy(TileGrandMachine m) {
        int w = warmth(m);
        if (m.own.getBoolean(PLAIN)) return "A plain exchange: warmth adds nothing";
        return w == 0 ? "The pot is warming" : "Warm pot: " + w + "% more" + (w > m.own.getInteger(HEAT) ? ", by the full moon" : "");
    }

    @Override
    String thing() {
        return "brew";
    }

    @Override
    String[] pages() {
        return new String[] { "thaumcraft.alchemy", "witchery_brewing", "witchery_brewing_plus", "witchery_distilling", "witchery_spinning", "witchery_cooking", "alchemicalwizardry.alchemy", "botania.brewery", "botania.petalApothecary", "brewing", "valiermagic.exchange_tablet" };
    }
}
