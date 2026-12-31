package com.valier.tweaks.adn;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

/**
 * What a kind is: an item with its damage and NBT, a fluid with its tag, or an aspect. One that is kept never changes, so
 * a file can be written from it on another thread.
 */
public final class AdnKey {

    public static final int ITEM = 0, FLUID = 1, ESSENTIA = 2, KINDS = 3;

    /** The {@link Item}, the {@link Fluid} or the aspect's tag (interned). */
    final Object what;
    /** The item, or null. */
    final Item item;
    final int damage;
    final NBTTagCompound tag;
    public final int kind;
    private final int hash;

    AdnKey(Object what, int damage, NBTTagCompound tag) {
        this.what = what;
        this.damage = damage;
        this.tag = tag;
        item = what instanceof Item ? (Item) what : null;
        kind = item != null ? ITEM : what instanceof Fluid ? FLUID : ESSENTIA;
        int h = (System.identityHashCode(what) * 31 + damage) * 31 + (tag == null ? 0 : tag.hashCode());
        hash = h ^ h >>> 15;
    }

    static AdnKey of(ItemStack s) {
        return new AdnKey(s.getItem(), s.getItemDamage(), s.getTagCompound());
    }

    static AdnKey of(FluidStack f) {
        return new AdnKey(f.getFluid(), 0, f.tag);
    }

    static AdnKey aspect(String tag) {
        return new AdnKey(tag.intern(), 0, null);
    }

    /** Of an ItemStack, a FluidStack or an aspect's tag. */
    static AdnKey any(Object o) {
        return o instanceof ItemStack ? of((ItemStack) o) : o instanceof FluidStack ? of((FluidStack) o) : aspect((String) o);
    }

    /** A copy safe to keep: its own NBT, not the caller's. */
    AdnKey kept() {
        return tag == null ? this : new AdnKey(what, damage, (NBTTagCompound) tag.copy());
    }

    /** The same item and damage with any NBT. */
    AdnKey anyNbt() {
        return tag == null ? this : new AdnKey(what, damage, null);
    }

    ItemStack stack(int n) {
        ItemStack s = new ItemStack(item, n, damage);
        if (tag != null) s.setTagCompound((NBTTagCompound) tag.copy());
        return s;
    }

    FluidStack fluid(int n) {
        FluidStack f = new FluidStack((Fluid) what, n);
        if (tag != null) f.tag = (NBTTagCompound) tag.copy();
        return f;
    }

    String aspect() {
        return (String) what;
    }

    /** One of it: an ItemStack, a FluidStack of a bucket, or the aspect's tag. */
    Object one() {
        return kind == ITEM ? stack(1) : kind == FLUID ? fluid(1000) : what;
    }

    /** For a world's save. */
    NBTTagCompound write(long n) {
        NBTTagCompound t = new NBTTagCompound();
        if (kind == ITEM) stack(1).writeToNBT(t);
        else if (kind == FLUID) {
            t.setString("Fluid", ((Fluid) what).getName());
            if (tag != null) t.setTag("tag", tag.copy());
        } else t.setString("Aspect", aspect());
        t.setLong("N", n);
        return t;
    }

    /** Null when its mod is gone. */
    static AdnKey read(NBTTagCompound t) {
        if (t.hasKey("Aspect")) return aspect(t.getString("Aspect"));
        if (t.hasKey("Fluid")) {
            Fluid f = net.minecraftforge.fluids.FluidRegistry.getFluid(t.getString("Fluid"));
            return f == null ? null : new AdnKey(f, 0, t.hasKey("tag") ? t.getCompoundTag("tag") : null);
        }
        ItemStack s = ItemStack.loadItemStackFromNBT(t);
        return s == null || s.getItem() == null ? null : of(s);
    }

    /** As players see it. */
    String title() {
        return kind == ITEM ? stack(1).getDisplayName() : kind == FLUID ? fluid(1000).getLocalizedName() : AdnEssentia.name(aspect());
    }

    @Override
    public int hashCode() {
        return hash;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdnKey)) return false;
        AdnKey k = (AdnKey) o;
        return hash == k.hash && what == k.what && damage == k.damage && (tag == null ? k.tag == null : tag.equals(k.tag));
    }
}
