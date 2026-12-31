package com.valier.tweaks.adn;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import appeng.api.implementations.ICraftingPatternItem;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.storage.data.IAEFluidStack;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.storage.data.IAEStack;

/** AE2's encoded patterns, read as an Envoy's recipes. Only touched with AE2 loaded. */
final class AePattern {

    private AePattern() {}

    static boolean is(ItemStack s) {
        return s != null && s.getItem() instanceof ICraftingPatternItem;
    }

    /** Null when it is empty, broken or needs something no Envoy hands out. */
    static Rite read(ItemStack s, World w) {
        ICraftingPatternDetails d = ((ICraftingPatternItem) s.getItem()).getPatternForItem(s, w);
        if (d == null) return null;
        if (d.isCraftable()) {
            ItemStack[] grid = new ItemStack[9];
            IAEItemStack[] in = d.getInputs();
            for (int i = 0; i < 9 && i < in.length; i++) if (in[i] != null) grid[i] = in[i].getItemStack();
            return Rite.table(grid, w);
        }
        Map<AdnKey, Long> in = new LinkedHashMap<>(), out = new LinkedHashMap<>();
        List<AdnKey> keep = new ArrayList<>();
        int[] circuit = { 0 };
        for (IAEStack<?> a : d.getCondensedAEInputs()) if (!put(a, in, circuit)) return null;
        for (IAEStack<?> a : d.getCondensedAEOutputs()) if (!put(a, out, null)) return null;
        return Rite.machine(in, out, circuit[0], keep);
    }

    private static boolean put(IAEStack<?> a, Map<AdnKey, Long> to, int[] circuit) {
        if (a == null) return true;
        if (a instanceof IAEItemStack) {
            ItemStack s = ((IAEItemStack) a).getItemStack();
            int c = circuit == null ? 0 : EnvoyMenu.circuit(s);
            if (c > 0) circuit[0] = c;
            else to.merge(AdnKey.of(s)
                .kept(), a.getStackSize(), Long::sum);
        } else if (a instanceof IAEFluidStack) to.merge(AdnKey.of(((IAEFluidStack) a).getFluidStack())
            .kept(), a.getStackSize(), Long::sum);
        else return false;
        return true;
    }
}
