package com.valier.tweaks.adn;

import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.tweaks.storage.ManyStorage;

import cpw.mods.fml.common.Optional;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;

/**
 * The Astral Loom: a network works while it has one, and this is where everything else reaches it. Valier pipes see each
 * kind of item, fluid and essentia with its whole amount, hoppers and other mods' pipes put things in, and ME Storage Buses
 * on it show an ME network all of it. A Valier Barrel, Fluid or Essentia Controller against it brings its barrels in.
 */
@Optional.InterfaceList({ @Optional.Interface(iface = "appeng.api.implementations.tiles.ITileStorageMonitorable", modid = "appliedenergistics2"),
    @Optional.Interface(iface = "thaumcraft.api.aspects.IAspectContainer", modid = "Thaumcraft"),
    @Optional.Interface(iface = "thaumicenergistics.api.storage.IAspectStorage", modid = "thaumicenergistics") })
public class TileLoom extends TileDoor implements ManyStorage, appeng.api.implementations.tiles.ITileStorageMonitorable,
    IAspectContainer, thaumicenergistics.api.storage.IAspectStorage {

    /** AE2's view of it, made when a storage bus first asks, and what tells that view to look at its network again. */
    Object ae;
    Runnable follow;

    @Override
    public int kind() {
        return BlockAdn.LOOM;
    }

    /** Its network, when this is the Loom that holds it together. */
    @Override
    AdnNet net() {
        AdnNet n = network();
        return n != null && n.on() && n.loom.x == xCoord && n.loom.y == yCoord && n.loom.z == zCoord && n.loom.dim == worldObj.provider.dimensionId ? n : null;
    }

    // ---- Valier pipes ------------------------------------------------------------------------------------------------------

    @Override
    public List<ItemStack> manyPeek() {
        AdnNet n = net();
        return n == null ? Collections.emptyList() : n.manyPeek();
    }

    @Override
    public List<ItemStack> manyPeekSome(int max, Predicate<ItemStack> test) {
        AdnNet n = net();
        return n == null ? Collections.emptyList() : n.manyPeekSome(max, test);
    }

    @Override
    public List<ItemStack> manyPeek(ItemStack like, boolean anyNbt) {
        AdnNet n = net();
        return n == null ? Collections.emptyList() : n.manyPeek(like, anyNbt);
    }

    @Override
    public ItemStack manyExtract(ItemStack s, int k) {
        AdnNet n = net();
        return n == null ? null : n.manyExtract(s, k);
    }

    @Override
    public int manyRoom(ItemStack s, int max) {
        AdnNet n = net();
        return n == null ? 0 : n.manyRoom(s, max);
    }

    @Override
    public int manyInsert(ItemStack s, int max) {
        AdnNet n = net();
        return n == null ? 0 : n.manyInsert(s, max);
    }

    // ---- AE2 ---------------------------------------------------------------------------------------------------------------

    @Override
    @Optional.Method(modid = "appliedenergistics2")
    public appeng.api.storage.IStorageMonitorable getMonitorable(ForgeDirection side,
        appeng.api.networking.security.BaseActionSource src) {
        return AdnAe.of(this);
    }

    // ---- fluids ------------------------------------------------------------------------------------------------------------

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack want, boolean really) {
        AdnNet n = want == null || want.amount <= 0 ? null : net();
        int k = n == null ? 0 : (int) n.take(want, want.amount, !really);
        if (k <= 0) return null;
        FluidStack out = want.copy();
        out.amount = k;
        return out;
    }

    /** Whoever doesn't say which fluid gets none: with hundreds in the network it would be the wrong one. */
    @Override
    public FluidStack drain(ForgeDirection from, int most, boolean really) {
        AdnNet n = net();
        return n == null || n.fluids.size() != 1 ? null : drain(from, n.fluids.get(0).key.fluid(most), really);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid f) {
        AdnNet n = net();
        return n != null && (f == null ? !n.fluids.isEmpty() : n.amount(new AdnKey(f, 0, null)) > 0);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        AdnNet n = net();
        return n == null ? new FluidTankInfo[0] : n.tanks();
    }

    // ---- essentia: Valier Essentia Tubes, conduits, and Thaumic Energistics' storage bus -------------------------------------

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public AspectList getAspects() {
        AspectList l = new AspectList();
        AdnNet n = net();
        if (n != null) for (AdnNet.Entry e : n.aspects) if (e.total > 0) l.add(Aspect.getAspect(e.key.aspect()), (int) Math.min(Integer.MAX_VALUE, e.total));
        return l;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public void setAspects(AspectList l) {}

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerAccept(Aspect a) {
        AdnNet n = a == null ? null : net();
        return n != null && n.insert(AdnKey.aspect(a.getTag()), 1, true) > 0;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int addToContainer(Aspect a, int k) {
        AdnNet n = a == null || k <= 0 ? null : net();
        return n == null ? k : k - (int) n.insert(AdnKey.aspect(a.getTag()), k, false);
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean takeFromContainer(Aspect a, int k) {
        AdnNet n = a == null || k <= 0 ? null : net();
        if (n == null || n.amount(AdnKey.aspect(a.getTag())) < k) return false;
        return n.take(AdnKey.aspect(a.getTag()), k, false) == k;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean takeFromContainer(AspectList l) {
        if (!doesContainerContain(l)) return false;
        for (Aspect a : l.getAspects()) if (a != null) takeFromContainer(a, l.getAmount(a));
        return true;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerContainAmount(Aspect a, int k) {
        return containerContains(a) >= k;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public boolean doesContainerContain(AspectList l) {
        if (l == null) return false;
        for (Aspect a : l.getAspects()) if (a != null && containerContains(a) < l.getAmount(a)) return false;
        return true;
    }

    @Override
    @Optional.Method(modid = "Thaumcraft")
    public int containerContains(Aspect a) {
        AdnNet n = a == null ? null : net();
        return n == null ? 0 : (int) Math.min(Integer.MAX_VALUE, n.amount(AdnKey.aspect(a.getTag())));
    }

    @Override
    @Optional.Method(modid = "thaumicenergistics")
    public int getContainerCapacity() {
        AdnNet n = net();
        return n == null ? 0 : (int) Math.min(Integer.MAX_VALUE, n.amounts(AdnKey.ESSENTIA)[1]);
    }

    @Override
    @Optional.Method(modid = "thaumicenergistics")
    public boolean doesShareCapacity() {
        return true;
    }
}
