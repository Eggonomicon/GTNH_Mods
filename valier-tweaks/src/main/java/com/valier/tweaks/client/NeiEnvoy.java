package com.valier.tweaks.client;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.adn.AdnMessage;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;
import codechicken.nei.api.IOverlayHandler;
import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.ICraftingHandler;
import codechicken.nei.recipe.IRecipeHandler;
import codechicken.nei.recipe.TemplateRecipeHandler;
import cpw.mods.fml.common.Loader;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/** 2.25.0: with an Arcane Envoy open, NEI's "+" on any recipe writes it into the Envoy. */
final class NeiEnvoy implements IOverlayHandler {

    private static final Set<String> KNOWN = new HashSet<>();

    /** Every kind of recipe NEI has; asked for when the screen opens, as mods add theirs late. */
    static void register() {
        NeiEnvoy h = new NeiEnvoy();
        for (List<ICraftingHandler> l : java.util.Arrays.asList(GuiCraftingRecipe.craftinghandlers, GuiCraftingRecipe.serialCraftingHandlers)) for (ICraftingHandler c : l) {
            String id = null;
            try {
                id = c.getOverlayIdentifier();
            } catch (RuntimeException e) {
                ValierTweaks.LOG.warn("A recipe handler of NEI has no name: {}", c.getClass());
            }
            if (id != null && KNOWN.add(id)) API.registerGuiOverlayHandler(GuiEnvoy.class, h, id);
        }
    }

    @Override
    public void overlayRecipe(GuiContainer gui, IRecipeHandler recipe, int index, boolean shift) {
        if (!(gui instanceof GuiEnvoy)) return;
        NBTTagCompound t = new NBTTagCompound();
        NBTTagList in = new NBTTagList(), out = new NBTTagList();
        String id = recipe.getOverlayIdentifier();
        if ("crafting".equals(id) || "crafting2x2".equals(id)) {
            t.setBoolean("Table", true);
            Object[][] slots = new Object[9][];
            for (PositionedStack p : recipe.getIngredientStacks(index)) {
                int col = (p.relx - 25) / 18, row = (p.rely - 6) / 18;
                if (p.items != null && col >= 0 && col < 3 && row >= 0 && row < 3) slots[row * 3 + col] = p.items;
            }
            for (Object[] s : slots) in.appendTag(AdnMessage.Write.in(1, s == null ? new Object[0] : s));
        } else if (id != null && (id.startsWith("thaumcraft.arcane") || id.startsWith("thaumcraft.infusion"))) { // the server finds its aspects again
            t.setBoolean(id.startsWith("thaumcraft.arcane") ? "Arcane" : "Infusion", true);
            for (PositionedStack p : recipe.getIngredientStacks(index)) if (p.item != null && aspect(p.item) == null) in(p, in);
            out(recipe.getResultStack(index), out);
        } else if (!Loader.isModLoaded("gregtech") || !Gt.read(recipe, index, in, out)) {
            for (PositionedStack p : recipe.getIngredientStacks(index)) in(p, in);
            out(recipe.getResultStack(index), out);
            List<PositionedStack> more = recipe.getResultStacks(index);
            if (more != null && out.tagCount() == 0) for (PositionedStack p : more) out(p, out);
        }
        t.setTag("In", in);
        t.setTag("Out", out);
        ValierTweaks.NET.sendToServer(new AdnMessage.Write(((GuiEnvoy) gui).c.windowId, t));
    }

    private static FluidStack fluid(ItemStack s) {
        return Loader.isModLoaded("gregtech") ? Gt.fluid(s) : null;
    }

    /** The aspect an NEI page's symbol stands for (Aspect Recipe Index draws them as items), or null. */
    private static String aspect(ItemStack s) {
        if (s.getItem() == null || !s.getItem()
            .getClass()
            .getName()
            .endsWith(".ItemAspect")) return null;
        try {
            Object a = s.getItem()
                .getClass()
                .getMethod("getAspect", ItemStack.class)
                .invoke(null, s);
            return a == null ? "" : (String) a.getClass()
                .getMethod("getTag")
                .invoke(a);
        } catch (ReflectiveOperationException e) {
            return "";
        }
    }

    private static void in(PositionedStack p, NBTTagList in) {
        if (p == null || p.items == null || p.items.length == 0) return;
        String a = aspect(p.items[0]);
        if (a != null) {
            if (!a.isEmpty()) in.appendTag(AdnMessage.Write.in(p.items[0].stackSize, a));
            return;
        }
        FluidStack f = fluid(p.items[0]);
        in.appendTag(f != null ? AdnMessage.Write.in(f.amount, f) : AdnMessage.Write.in(p.items[0].stackSize, (Object[]) p.items));
    }

    private static void out(PositionedStack p, NBTTagList out) {
        if (p == null || p.item == null || p.getChance() < PositionedStack.CHANCE_FULL) return;
        FluidStack f = fluid(p.item);
        out.appendTag(f != null ? AdnMessage.Write.out(f.amount, f) : AdnMessage.Write.out(p.item.stackSize, p.item));
    }

    /** GregTech's recipes hold more than their page shows. */
    private static final class Gt {

        static FluidStack fluid(ItemStack s) {
            return GTUtility.getFluidFromDisplayStack(s);
        }

        static boolean read(IRecipeHandler h, int index, NBTTagList in, NBTTagList out) {
            if (!(h instanceof gregtech.nei.GTNEIDefaultHandler)) return false;
            Object c = ((TemplateRecipeHandler) h).arecipes.get(index);
            if (!(c instanceof gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe)) return false;
            GTRecipe r = ((gregtech.nei.GTNEIDefaultHandler.CachedDefaultRecipe) c).mRecipe;
            ItemStack[][] alt = r instanceof GTRecipe.GTRecipe_WithAlt ? ((GTRecipe.GTRecipe_WithAlt) r).mOreDictAlt : null;
            for (int i = 0; i < r.mInputs.length; i++) {
                ItemStack s = r.mInputs[i];
                if (s == null) continue;
                boolean stays = r.mInputChances != null && i < r.mInputChances.length && r.mInputChances[i] == 0;
                Object[] any = alt != null && i < alt.length && alt[i] != null && alt[i].length > 0 ? alt[i] : new Object[] { s };
                in.appendTag(AdnMessage.Write.in(stays ? 0 : s.stackSize, any));
            }
            if (r.mFluidInputs != null) for (FluidStack f : r.mFluidInputs) if (f != null) in.appendTag(AdnMessage.Write.in(f.amount, f));
            // Only what is sure to come: chance products come too, but nobody waits for them
            for (int i = 0; i < r.mOutputs.length; i++) if (r.mOutputs[i] != null && r.getOutputChance(i) >= 10000) out.appendTag(AdnMessage.Write.out(r.mOutputs[i].stackSize, r.mOutputs[i]));
            if (r.mFluidOutputs != null) for (int i = 0; i < r.mFluidOutputs.length; i++)
                if (r.mFluidOutputs[i] != null && r.getFluidOutputChance(i) >= 10000) out.appendTag(AdnMessage.Write.out(r.mFluidOutputs[i].amount, r.mFluidOutputs[i]));
            return true;
        }
    }
}
