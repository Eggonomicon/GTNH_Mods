package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * 2.21.0: crafting without a player. The Worktable crafts what it is told to by whichever of the item's recipes it has the
 * parts for; the Rolling Machine does the same with Railcraft's rolling recipes, any of them when told nothing. Tools stay
 * in it and wear out as they do by hand; buckets and such come out.
 */
final class SoloCrafts extends SoloWork {

    static final int EUT = 16, TICKS = 40, ROLL_TICKS = 100;

    /** A recipe laid out on a 3x3 grid; each place is null, an item, or a list of items any of which will do. */
    static final class Plan {

        final IRecipe r;
        final Object[] at = new Object[9];

        Plan(IRecipe r) {
            this.r = r;
        }
    }

    private static final class Grid extends InventoryCrafting {

        Grid() {
            super(new Container() {

                @Override
                public boolean canInteractWith(EntityPlayer p) {
                    return true;
                }

                @Override
                public void onCraftMatrixChanged(net.minecraft.inventory.IInventory i) {}
            }, 3, 3);
        }
    }

    private final boolean rolls;
    /** What makes an item, by the item; looked up when it is first asked for. */
    private final Map<Object, List<Plan>> known = new HashMap<>();
    private List<Plan> any;
    private int size;

    SoloCrafts(boolean rolls) {
        this.rolls = rolls;
    }

    private static final class Rc {

        static List<IRecipe> list() {
            return mods.railcraft.api.crafting.RailcraftCraftingManager.rollingMachine.getRecipeList();
        }
    }

    @SuppressWarnings("unchecked")
    private List<IRecipe> list() {
        List<IRecipe> l = rolls ? Rc.list()
            : CraftingManager.getInstance()
                .getRecipeList();
        if (l.size() != size) { // recipes came or went
            size = l.size();
            known.clear();
            any = null;
        }
        return l;
    }

    static Plan plan(IRecipe r) {
        Plan p = new Plan(r);
        Object[] in;
        int w = 0;
        if (r instanceof ShapedRecipes) {
            in = ((ShapedRecipes) r).recipeItems;
            w = ((ShapedRecipes) r).recipeWidth;
        } else if (r instanceof ShapedOreRecipe) {
            in = ((ShapedOreRecipe) r).getInput();
            w = ReflectionHelper.<Integer, ShapedOreRecipe>getPrivateValue(ShapedOreRecipe.class, (ShapedOreRecipe) r, "width");
        } else if (r instanceof ShapelessRecipes) in = ((ShapelessRecipes) r).recipeItems.toArray();
        else if (r instanceof ShapelessOreRecipe) in = ((ShapelessOreRecipe) r).getInput()
            .toArray();
        else return null;
        if (in == null || in.length == 0 || in.length > 9 || w > 3) return null;
        if (w == 0) w = 3;
        boolean some = false;
        for (int i = 0; i < in.length; i++) {
            if (i / w > 2) return null;
            if (in[i] instanceof List && ((List<?>) in[i]).isEmpty()) return null;
            if (in[i] != null && !(in[i] instanceof List) && !(in[i] instanceof ItemStack && ((ItemStack) in[i]).getItem() != null)) return null;
            p.at[i / w * 3 + i % w] = in[i];
            some |= in[i] != null;
        }
        return some ? p : null;
    }

    private List<Plan> plans(ItemStack want) {
        List<IRecipe> all = list();
        Object k = want.hasTagCompound() ? java.util.Arrays.asList(key(want), want.getTagCompound()) : (Object) key(want);
        List<Plan> l = known.get(k);
        if (l != null) return l;
        l = new ArrayList<>();
        String of = material(want);
        List<Plan> same = new ArrayList<>();
        for (IRecipe r : all) {
            ItemStack out = r.getRecipeOutput();
            if (out == null || out.getItem() != want.getItem() || out.getItemDamage() != want.getItemDamage()) continue;
            if (of != null && !of.equals(material(out))) continue; // a steel wrench isn't an iron one
            Plan p = plan(r);
            if (p == null) continue;
            l.add(p);
            if (ItemStack.areItemStackTagsEqual(out, want)) same.add(p);
        }
        if (!same.isEmpty()) l = same;
        if (known.size() > 2_000) known.clear();
        known.put(want.hasTagCompound() ? java.util.Arrays.asList(key(want), want.getTagCompound()
            .copy()) : k, l);
        return l;
    }

    /** What a GregTech tool is made of; null for anything else. */
    private static String material(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound()
            .hasKey("GT.ToolStats") ? s.getTagCompound()
                .getCompoundTag("GT.ToolStats")
                .getString("PrimaryMaterial") : null;
    }

    private List<Plan> any() {
        List<IRecipe> all = list();
        if (any != null) return any;
        any = new ArrayList<>();
        for (IRecipe r : all) {
            Plan p = r.getRecipeOutput() == null ? null : plan(r);
            if (p != null) any.add(p);
        }
        return any;
    }

    private List<Plan> wanted(ItemStack[] make) {
        if (!told(make)) return rolls ? any() : new ArrayList<>();
        List<Plan> l = new ArrayList<>();
        for (ItemStack s : make) if (s != null) l.addAll(plans(s));
        return l;
    }

    static boolean is(Object want, ItemStack s) {
        if (want instanceof ItemStack) {
            ItemStack q = (ItemStack) want;
            return q.getItem() == s.getItem() && (q.getItemDamage() == OreDictionary.WILDCARD_VALUE || q.getItemDamage() == s.getItemDamage());
        }
        if (want instanceof List) for (Object o : (List<?>) want) if (o instanceof ItemStack && is(o, s)) return true;
        return false;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        for (Plan p : wanted(make)) for (Object o : p.at) if (o != null && is(o, s)) return true;
        return false;
    }

    @Override
    boolean makes(ItemStack s) {
        return s != null && s.getItem() != null && !plans(s).isEmpty();
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (!rolls && !told(m.filter)) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        for (Plan p : wanted(m.filter)) {
            TileRecipeMachine.Job j = craft(m, p);
            if (j != null) {
                m.why = 0;
                return j;
            }
        }
        return null;
    }

    /** The slot each place on the grid is filled from, or null when something is missing. */
    private static int[] places(Plan p, ItemStack[] in) {
        int[] from = new int[9], used = new int[in.length];
        for (int g = 0; g < 9; g++) {
            from[g] = -1;
            if (p.at[g] == null) continue;
            for (int i = 0; i < in.length && from[g] < 0; i++)
                if (in[i] != null && in[i].stackSize > used[i] && is(p.at[g], in[i])) from[g] = i;
            if (from[g] < 0) return null;
            used[from[g]]++;
        }
        return from;
    }

    private TileRecipeMachine.Job craft(TileSoloMachine m, Plan p) {
        ItemStack[] in = new ItemStack[TileSoloMachine.IN];
        for (int i = 0; i < in.length; i++) in[i] = m.slots[i] == null ? null : m.slots[i].copy();
        int may = m.atOnce(EUT, 1, m.parallel()), did = 0;
        List<ItemStack> out = new ArrayList<>();
        for (; did < may; did++) {
            int[] from = places(p, in);
            if (from == null) break;
            Grid g = new Grid();
            for (int i = 0; i < 9; i++) if (from[i] >= 0) {
                ItemStack one = in[from[i]].copy();
                one.stackSize = 1;
                g.setInventorySlotContents(i, one);
            }
            if (!p.r.matches(g, m.getWorldObj())) break;
            ItemStack made = p.r.getCraftingResult(g);
            if (made == null || made.getItem() == null || made.stackSize <= 0) break;
            ItemStack[] next = new ItemStack[in.length];
            for (int i = 0; i < in.length; i++) next[i] = in[i] == null ? null : in[i].copy();
            List<ItemStack> more = new ArrayList<>();
            for (ItemStack s : out) more.add(s.copy());
            merge(more, made);
            for (int i = 0; i < 9; i++) if (from[i] >= 0) use(next, from[i], more);
            if (!m.fits(more.toArray(new ItemStack[0]), null, 1)) {
                m.why = TileRecipeMachine.FULL;
                break;
            }
            in = next;
            out = more;
        }
        if (did == 0) return null;
        System.arraycopy(in, 0, m.slots, 0, in.length);
        return job(m, out, did, EUT, rolls ? ROLL_TICKS : TICKS);
    }

    /** Uses one of a slot as a crafting grid does: a tool stays, worn; an empty bucket comes out. */
    private static void use(ItemStack[] in, int i, List<ItemStack> out) {
        ItemStack one = in[i].copy();
        one.stackSize = 1;
        if (--in[i].stackSize <= 0) in[i] = null;
        ItemStack left = one.getItem()
            .hasContainerItem(one) ? one.getItem()
                .getContainerItem(one) : null;
        if (left == null || left.getItem() == null || left.stackSize <= 0 || left.isItemStackDamageable() && left.getItemDamage() > left.getMaxDamage()) return;
        if (left.getItem() == one.getItem()) {
            if (in[i] == null) {
                in[i] = left.copy();
                return;
            }
            if (TileMachine.same(in[i], left) && in[i].stackSize < in[i].getMaxStackSize()) {
                in[i].stackSize++;
                return;
            }
        }
        merge(out, left);
    }

    @Override
    String[] pages() {
        return rolls ? new String[] { "railcraft.rollingmachine" } : new String[] { "crafting" };
    }
}
