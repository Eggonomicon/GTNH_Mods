package com.valier.tweaks.adn;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

/** Buckets, cells, tanks and phials filled from a network or emptied into it. */
final class Pouring {

    private Pouring() {}

    /** What one (a stack of 1, which may be changed) becomes, or null when nothing happens. A bucket used up is a stack of 0. */
    static ItemStack use(AdnNet net, ItemStack one, AdnKey want) {
        if (AdnEssentia.phial(one)) return AdnEssentia.use(net, one, want != null && want.kind == AdnKey.ESSENTIA ? want.aspect() : null);
        FluidStack offer = want == null || want.kind != AdnKey.FLUID ? null : want.fluid((int) Math.min(Integer.MAX_VALUE, net.amount(want)));
        if (offer != null && offer.amount <= 0) offer = null;
        if (one.getItem() instanceof IFluidContainerItem) {
            IFluidContainerItem c = (IFluidContainerItem) one.getItem();
            FluidStack in = c.getFluid(one);
            if (in != null && in.amount > 0) {
                int n = (int) net.insert(in, in.amount, true);
                FluidStack out = n <= 0 ? null : c.drain(one, n, true);
                if (out == null || out.amount <= 0) return null;
                net.insert(out, out.amount, false);
                return one;
            }
            int took = offer == null ? 0 : c.fill(one, offer, true);
            if (took <= 0) return null;
            net.take(offer, took, false);
            return one;
        }
        FluidStack in = FluidContainerRegistry.getFluidForFilledItem(one);
        if (in != null && in.amount > 0) {
            if (net.insert(in, in.amount, true) < in.amount) return null;
            ItemStack empty = FluidContainerRegistry.drainFluidContainer(one);
            net.insert(in, in.amount, false);
            if (empty != null) return empty;
            one.stackSize = 0;
            return one;
        }
        ItemStack full = offer == null || !FluidContainerRegistry.isEmptyContainer(one) ? null : FluidContainerRegistry.fillFluidContainer(offer, one);
        FluidStack got = full == null ? null : FluidContainerRegistry.getFluidForFilledItem(full);
        if (got == null || got.amount > offer.amount) return null;
        net.take(offer, got.amount, false);
        return full;
    }
}
