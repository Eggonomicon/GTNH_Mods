package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.UsernameCache;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.crafting.ShapedArcaneRecipe;
import thaumcraft.api.crafting.ShapelessArcaneRecipe;
import thaumcraft.common.tiles.TileMagicWorkbench;

/**
 * Thaumcraft's recipes for an Envoy: those of the arcane worktable, which it works itself with essentia of the network in place
 * of a wand's vis, and infusions, which it hands to an Infuser. Only what the Envoy's owner has researched. Only loaded with
 * Thaumcraft.
 */
final class Arcana {

    /** That many vis for one essentia. */
    static final int VIS = 2;
    /** Its self-test's player, who never logged in. */
    static String tester;

    private Arcana() {}

    private static String name(UUID id) {
        if (tester != null) return tester;
        String n = id == null ? null : UsernameCache.getLastKnownUsername(id);
        if (n != null || id == null) return n;
        GameProfile p = MinecraftServer.getServer()
            .func_152358_ax()
            .func_152652_a(id);
        return p == null ? null : p.getName();
    }

    /** What the arcane worktable makes of that for this player: {the stack, its aspects}, or null; {@code r} remembers the recipe. */
    static Object[] result(ItemStack[] slots, World w, UUID owner, Rite r) {
        String who = name(owner);
        if (who == null || !(w instanceof WorldServer)) return null;
        EntityPlayer p = FakePlayerFactory.get((WorldServer) w, new GameProfile(owner == null ? new UUID(0, 0) : owner, who));
        TileMagicWorkbench table = new TileMagicWorkbench();
        table.setWorldObj(w);
        for (int i = 0; i < 9; i++) table.setInventorySlotContentsSoftly(i, slots[i] == null ? null : slots[i].copy());
        IArcaneRecipe a = r == null ? null : (IArcaneRecipe) r.recipe;
        if (a == null || !a.matches(table, w, p)) {
            a = null;
            for (Object o : ThaumcraftApi.getCraftingRecipes()) if (o instanceof IArcaneRecipe && ((IArcaneRecipe) o).matches(table, w, p)) {
                a = (IArcaneRecipe) o;
                break;
            }
            if (r != null) r.recipe = a;
        }
        if (a == null) return null;
        ItemStack s = a.getCraftingResult(table);
        return s == null || s.getItem() == null ? null : new Object[] { s.copy(), need(a.getAspects()) };
    }

    private static Map<AdnKey, Long> need(AspectList l) {
        Map<AdnKey, Long> m = new LinkedHashMap<>();
        if (l != null) for (Aspect a : l.getAspects()) if (a != null && l.getAmount(a) > 0) m.put(AdnKey.aspect(a.getTag()), (long) (l.getAmount(a) + VIS - 1) / VIS);
        return m;
    }

    /** The things an input of a Thaumcraft recipe may be. */
    private static List<AdnKey> any(Object o) {
        List<AdnKey> l = new ArrayList<>();
        if (o instanceof ItemStack && ((ItemStack) o).getItem() != null) l.add(key((ItemStack) o));
        else if (o instanceof List) for (Object s : (List<?>) o) if (s instanceof ItemStack && ((ItemStack) s).getItem() != null) l.add(key((ItemStack) s));
        return l;
    }

    private static AdnKey key(ItemStack s) {
        return AdnKey.of(s)
            .kept();
    }

    /** The recipe NEI showed, found again among the game's by what it makes and takes; or a String: why not. */
    static Object read(NBTTagCompound t, EnvoyMenu menu) {
        AdnKey out = AdnKey.read(t.getTagList("Out", 10)
            .getCompoundTagAt(0));
        List<List<AdnKey>> in = new ArrayList<>();
        NBTTagList l = t.getTagList("In", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            List<AdnKey> alts = EnvoyMenu.alts(l.getCompoundTagAt(i));
            if (!alts.isEmpty() && alts.get(0).kind == AdnKey.ITEM) in.add(alts);
        }
        if (out == null || out.kind != AdnKey.ITEM) return "That can't be made by a machine.";
        boolean infusion = t.getBoolean("Infusion");
        Object[] best = null;
        ItemStack made = null;
        AspectList aspects = null;
        int width = 3, like = -1;
        for (Object o : ThaumcraftApi.getCraftingRecipes()) {
            Object[] of = null;
            Object gives = null;
            AspectList as = null;
            int w = 3;
            if (infusion && o instanceof InfusionRecipe) {
                InfusionRecipe r = (InfusionRecipe) o;
                if (r.getRecipeInput() == null || r.getComponents() == null) continue;
                of = new Object[r.getComponents().length + 1];
                of[0] = r.getRecipeInput();
                System.arraycopy(r.getComponents(), 0, of, 1, of.length - 1);
                gives = r.getRecipeOutput();
                as = r.getAspects();
            } else if (!infusion && o instanceof ShapedArcaneRecipe) {
                of = ((ShapedArcaneRecipe) o).getInput();
                w = ((ShapedArcaneRecipe) o).width;
                gives = ((ShapedArcaneRecipe) o).getRecipeOutput();
            } else if (!infusion && o instanceof ShapelessArcaneRecipe) {
                of = ((ShapelessArcaneRecipe) o).getInput()
                    .toArray();
                gives = ((ShapelessArcaneRecipe) o).getRecipeOutput();
            }
            if (of == null || !(gives instanceof ItemStack) || ((ItemStack) gives).getItem() != out.item || ((ItemStack) gives).getItemDamage() != out.damage) continue;
            int same = 0; // of the ingredients NEI showed, how many this one takes
            for (List<AdnKey> i : in) for (Object q : of) if (fits(any(q), i.get(0))) {
                same++;
                break;
            }
            if (same <= like) continue;
            like = same;
            best = of;
            made = (ItemStack) gives;
            aspects = as;
            width = w;
        }
        if (best == null) return "Thaumcraft has no such recipe.";
        AdnKey[] pick = new AdnKey[best.length];
        String[] ores = new String[best.length];
        for (int i = 0; i < best.length; i++) if (best[i] != null) {
            List<AdnKey> may = any(best[i]);
            if (may.isEmpty()) return "One of its ingredients is gone from the game.";
            pick[i] = menu.pick(may);
            ores[i] = Rite.ore(pick[i], may);
        }
        if (infusion) {
            Map<AdnKey, Long> ins = new LinkedHashMap<>(), outs = new LinkedHashMap<>();
            Map<AdnKey, String> names = new LinkedHashMap<>();
            for (int i = 0; i < pick.length; i++) if (pick[i] != null) {
                ins.merge(pick[i], 1L, Long::sum);
                if (ores[i] != null) names.put(pick[i], ores[i]);
            }
            for (Aspect a : aspects.getAspects()) if (a != null && aspects.getAmount(a) > 0) ins.put(AdnKey.aspect(a.getTag()), (long) aspects.getAmount(a));
            outs.put(key(made), (long) made.stackSize);
            Rite r = Rite.machine(ins, outs, 0, new ArrayList<>());
            return r == null ? "That can't be made by a machine." : r.ores(names);
        }
        if (width > 3 || best.length > 9) return "That is too big for a worktable.";
        ItemStack[] slots = new ItemStack[9];
        Map<AdnKey, String> names = new LinkedHashMap<>();
        for (int i = 0; i < pick.length; i++) if (pick[i] != null) {
            slots[i / width * 3 + i % width] = pick[i].stack(1);
            if (ores[i] != null) names.put(pick[i], ores[i]);
        }
        Rite r = Rite.arcane(slots, menu.tile.getWorldObj(), menu.tile.owner);
        return r == null ? "The Envoy's owner has not researched this." : r.ores(names);
    }

    private static boolean fits(List<AdnKey> may, AdnKey k) {
        for (AdnKey m : may) if (m.item == k.item && (m.damage == k.damage || m.damage == Short.MAX_VALUE)) return true;
        return false;
    }
}
