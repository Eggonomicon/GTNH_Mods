package com.valier.tweaks.machine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionHelper;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.ev.ExchangeRecipes;
import com.valier.tweaks.machine.MoonshadeWork.Brew;

import cpw.mods.fml.common.Loader;
import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.brew.IBrewContainer;
import vazkii.botania.api.mana.IManaPool;
import vazkii.botania.api.recipe.RecipeBrew;
import vazkii.botania.api.recipe.RecipeManaInfusion;
import vazkii.botania.api.recipe.RecipePetals;

/**
 * 2.27.0: the rest of the pack's alchemy for the Moonshade Distillery, each mod in a class of its own so that the others work
 * without it: Botania's brewery, petal apothecary and alchemy catalyst, ordinary potions, Hardcore Ender Expansion's, and
 * Valier Magic's Exchange Tablet.
 */
final class AlchemyLists {

    private AlchemyLists() {}

    // ---- Botania -------------------------------------------------------------------------------------------------------------

    static final class Flora {

        static boolean here() {
            return Loader.isModLoaded("Botania");
        }

        static int size() {
            return BotaniaAPI.brewRecipes.size() + BotaniaAPI.petalRecipes.size() + BotaniaAPI.manaInfusionRecipes.size();
        }

        /** The ways to fill a recipe's parts: all petals or all mushrooms, and any of the flowers it lets you choose from. */
        static List<List<ItemStack>> ways(List<?> inputs) {
            Map<String, List<ItemStack>> ores = new LinkedHashMap<>();
            Map<String, Integer> many = new LinkedHashMap<>();
            for (Object o : inputs) if (o instanceof String && !ores.containsKey(o)) {
                List<ItemStack> l = new ArrayList<>();
                Set<String> seen = new HashSet<>();
                for (ItemStack s : OreDictionary.getOres((String) o)) if (MoonshadeWork.ok(s) && !s.hasTagCompound() && seen.add(DrawerWork.name(s))) l.add(s);
                if (l.isEmpty()) return Collections.emptyList();
                l.sort((a, b) -> Boolean.compare(DrawerWork.name(b).contains("petal"), DrawerWork.name(a).contains("petal")));
                ores.put((String) o, l);
                many.merge(axis((String) o), l.size(), Math::min);
            }
            int all = 1;
            for (int n : many.values()) all = Math.min(inputs.size() == 1 ? 1024 : 96, all * n);
            List<List<ItemStack>> ways = new ArrayList<>();
            for (int w = 0; w < all; w++) {
                Map<String, Integer> at = new HashMap<>();
                int left = w;
                for (Map.Entry<String, Integer> e : many.entrySet()) {
                    at.put(e.getKey(), left % e.getValue());
                    left /= e.getValue();
                }
                List<ItemStack> l = new ArrayList<>();
                for (Object o : inputs) {
                    ItemStack s = (o instanceof String ? ores.get(o).get(at.get(axis((String) o))) : (ItemStack) o).copy();
                    s.stackSize = 1;
                    l.add(s);
                }
                ways.add(l);
            }
            return ways;
        }

        private static String axis(String ore) {
            return ore.startsWith("flowerIngredient") ? "flowerIngredient" : ore;
        }

        static List<Brew> read() {
            List<Brew> l = new ArrayList<>();
            List<ItemStack> flasks = new ArrayList<>();
            for (Object i : Item.itemRegistry) if (i instanceof IBrewContainer) {
                Set<String> kinds = new HashSet<>();
                for (int meta = 0; meta < (((Item) i).getHasSubtypes() ? 16 : 1); meta++) {
                    ItemStack s = new ItemStack((Item) i, 1, meta);
                    if (meta == 0 || kinds.add(s.getUnlocalizedName()) && !s.getUnlocalizedName().equals(flasks.get(flasks.size() - 1).getUnlocalizedName()) && meta < 2) flasks.add(s);
                }
            }
            for (Object o : BotaniaAPI.brewRecipes) {
                RecipeBrew r = (RecipeBrew) o;
                for (ItemStack flask : flasks) {
                    ItemStack out = r.getOutput(flask.copy());
                    if (!MoonshadeWork.ok(out) || out.getItem() == Items.glass_bottle) continue;
                    int mana = ((IBrewContainer) flask.getItem()).getManaCost(r.getBrew(), flask);
                    for (List<ItemStack> in : ways(r.getInputs())) {
                        Brew b = MoonshadeWork.brew("brewery", MoonshadeWork.MIN_TIER, 4000, out);
                        b.mana = (int) Math.ceil(mana * MoonshadeWork.SHARE);
                        if (MoonshadeWork.need(b, flask) && MoonshadeWork.need(b, in.toArray(new ItemStack[0]))) l.add(b);
                    }
                }
            }
            petals(l);
            exchanges(l);
            return l;
        }

        static void petals(List<Brew> l) {
            for (Object o : BotaniaAPI.petalRecipes) {
                RecipePetals r = (RecipePetals) o;
                if (MoonshadeWork.ok(r.getOutput())) for (List<ItemStack> in : ways(r.getInputs())) {
                    Brew b = MoonshadeWork.brew("petals", MoonshadeWork.MIN_TIER, 2000, r.getOutput());
                    b.fluid.add(new FluidStack(FluidRegistry.WATER, 1000));
                    if (MoonshadeWork.need(b, in.toArray(new ItemStack[0]))) l.add(b);
                }
            }
        }

        static void exchanges(List<Brew> l) {
            for (Object o : BotaniaAPI.manaInfusionRecipes) {
                RecipeManaInfusion r = (RecipeManaInfusion) o;
                if (r.isAlchemy() && MoonshadeWork.ok(r.getOutput())) for (List<ItemStack> in : ways(Collections.singletonList(r.getInput()))) {
                    Brew b = MoonshadeWork.brew("catalyst", MoonshadeWork.MIN_TIER, 1000, r.getOutput());
                    b.mana = (int) Math.ceil(r.getManaToConsume() * MoonshadeWork.SHARE);
                    b.plain = true; // they go round in rings: more of each would be something for nothing
                    if (MoonshadeWork.need(b, in.toArray(new ItemStack[0]))) l.add(b);
                }
            }
        }

        static List<IManaPool> pools(TileSoloMachine m) {
            List<IManaPool> l = new ArrayList<>();
            for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
                int x = m.xCoord + d.offsetX, y = m.yCoord + d.offsetY, z = m.zCoord + d.offsetZ;
                TileEntity te = m.getWorldObj().blockExists(x, y, z) ? m.getWorldObj().getTileEntity(x, y, z) : null;
                if (te instanceof IManaPool) l.add((IManaPool) te);
            }
            return l;
        }

        static long mana(TileSoloMachine m) {
            long n = 0;
            for (IManaPool p : pools(m)) n += Math.max(0, p.getCurrentMana());
            return n;
        }

        static void pay(TileSoloMachine m, long mana) {
            for (IManaPool p : pools(m)) {
                int n = (int) Math.min(mana, p.getCurrentMana());
                if (n <= 0) continue;
                p.recieveMana(-n);
                mana -= n;
            }
        }
    }

    // ---- ordinary potions -----------------------------------------------------------------------------------------------------

    static final class Potions {

        /** How a potion comes from a water bottle: what goes in, one after the other. */
        static Map<Integer, List<ItemStack>> paths() {
            List<ItemStack> with = new ArrayList<>();
            for (Object o : Item.itemRegistry) {
                Item i = (Item) o;
                Set<String> seen = new HashSet<>();
                for (int meta = 0; meta < (i.getHasSubtypes() ? 16 : 1); meta++) try {
                    ItemStack s = new ItemStack(i, 1, meta);
                    if (i.isPotionIngredient(s) && seen.add(i.getPotionEffect(s))) with.add(s);
                } catch (RuntimeException odd) {} // an item that wants a tag
            }
            Map<Integer, List<ItemStack>> how = new LinkedHashMap<>();
            how.put(0, Collections.emptyList());
            ArrayDeque<Integer> next = new ArrayDeque<>(Collections.singleton(0));
            while (!next.isEmpty()) {
                int was = next.poll();
                if (ItemPotion.isSplash(was)) continue;
                for (ItemStack s : with) {
                    int now = PotionHelper.applyIngredient(was, s.getItem().getPotionEffect(s));
                    if (how.containsKey(now) || !brews(was, now)) continue;
                    List<ItemStack> l = new ArrayList<>(how.get(was));
                    l.add(s);
                    how.put(now, l);
                    next.add(now);
                }
            }
            how.remove(0);
            return how;
        }

        /** The brewing stand's own rule: it must do something, and not trade strength for time. */
        private static boolean brews(int was, int now) {
            if (was == now) return false;
            if (ItemPotion.isSplash(now)) return true;
            List<?> a = Items.potionitem.getEffects(was), b = Items.potionitem.getEffects(now);
            if (was > 0 && a == b || a != null && (a.equals(b) || b == null)) return false;
            return (was & 224) == 0 || (was & 224) == (now & 224);
        }

        static List<Brew> read() {
            List<Brew> l = new ArrayList<>();
            Map<Integer, List<ItemStack>> how = paths();
            Item cloud = (Item) Item.itemRegistry.getObject("etfuturum:lingering_potion"), breath = (Item) Item.itemRegistry.getObject("etfuturum:dragon_breath");
            for (Map.Entry<Integer, List<ItemStack>> e : how.entrySet()) {
                add(l, new ItemStack(Items.potionitem, 3, e.getKey()), e.getValue());
                if (ItemPotion.isSplash(e.getKey()) && cloud != null && breath != null) add(l, new ItemStack(cloud, 3, e.getKey() & ~16384), e.getValue(), new ItemStack(breath));
            }
            if (Loader.isModLoaded("HardcoreEnderExpansion")) try {
                Item powder = (Item) MoonshadeWork.read(Class.forName("chylex.hee.init.ItemList"), "end_powder");
                Map<?, ?> own = (Map<?, ?>) MoonshadeWork.read(Class.forName("chylex.hee.mechanics.brewing.PotionTypes"), "customPotions");
                for (Map.Entry<?, ?> e : own.entrySet()) { // from an awkward potion, and 16 powder for three bottles
                    add(l, new ItemStack((Item) e.getValue(), 3), how.get(16), new ItemStack((Item) e.getKey()), new ItemStack(powder, 16));
                    add(l, new ItemStack((Item) e.getValue(), 3, 1), how.get(16), new ItemStack((Item) e.getKey()), new ItemStack(powder, 22), new ItemStack(Items.gunpowder));
                }
            } catch (ReflectiveOperationException | LinkageError | ClassCastException | NullPointerException e) {
                com.valier.tweaks.ValierTweaks.LOG.warn("The Moonshade Distillery finds no potions of the End", e);
            }
            return l;
        }

        private static void add(List<Brew> l, ItemStack out, List<ItemStack> path, ItemStack... more) {
            Brew b = MoonshadeWork.brew("potion", MoonshadeWork.MIN_TIER, 1000 + 500 * path.size(), out);
            b.fluid.add(new FluidStack(FluidRegistry.WATER, 1000));
            if (MoonshadeWork.need(b, new ItemStack(Items.glass_bottle, 3)) && MoonshadeWork.need(b, path.toArray(new ItemStack[0])) && MoonshadeWork.need(b, more)) l.add(b);
        }
    }

    // ---- Valier Magic ---------------------------------------------------------------------------------------------------------

    static final class Tablet {

        static boolean here() {
            return Loader.isModLoaded("valiermagic");
        }

        static int size() {
            return ExchangeRecipes.all().size();
        }

        static List<Brew> read() {
            List<Brew> l = new ArrayList<>();
            Collection<ExchangeRecipes.Recipe> all = ExchangeRecipes.all();
            for (ExchangeRecipes.Recipe r : all) if (MoonshadeWork.ok(r.output) && MoonshadeWork.ok(r.center)) {
                Brew b = MoonshadeWork.brew("exchange", 4, 16000, r.output); // the tablet is EV's
                b.plain = true; // a Wildfire Core gives back nearly all its ember
                ItemStack centre = r.center.copy();
                centre.stackSize = 1;
                List<ItemStack> in = new ArrayList<>();
                in.add(centre);
                int crystals = (int) (r.ember / EmbersConfig.crystalEmber), shards = (int) Math.ceil((r.ember - crystals * EmbersConfig.crystalEmber) / EmbersConfig.shardEmber);
                if (crystals > 0) in.add(new ItemStack(Content.crystalEmber, crystals));
                if (shards > 0) in.add(new ItemStack(Content.shardEmber, shards));
                for (int a = 0; a < r.aspects.length; a++) if (r.aspects[a] > 0) in.add(new ItemStack(EvContent.aspectAsh, (int) Math.ceil(r.aspects[a] * MoonshadeWork.SHARE), a));
                if (MoonshadeWork.need(b, in.toArray(new ItemStack[0]))) l.add(b);
            }
            return l;
        }
    }
}
