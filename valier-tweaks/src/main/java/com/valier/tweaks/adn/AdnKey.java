package com.valier.tweaks.adn;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Which item: the item, its damage and its NBT. One that is kept never changes, so a file can be written from it on another thread. */
final class AdnKey {

    final Item item;
    final int damage;
    final NBTTagCompound tag;
    private final int hash;

    AdnKey(Item item, int damage, NBTTagCompound tag) {
        this.item = item;
        this.damage = damage;
        this.tag = tag;
        int h = (System.identityHashCode(item) * 31 + damage) * 31 + (tag == null ? 0 : tag.hashCode());
        hash = h ^ h >>> 15;
    }

    static AdnKey of(ItemStack s) {
        return new AdnKey(s.getItem(), s.getItemDamage(), s.getTagCompound());
    }

    /** A copy safe to keep: its own NBT, not the caller's. */
    AdnKey kept() {
        return tag == null ? this : new AdnKey(item, damage, (NBTTagCompound) tag.copy());
    }

    /** The same item and damage with any NBT. */
    AdnKey anyNbt() {
        return tag == null ? this : new AdnKey(item, damage, null);
    }

    ItemStack stack(int n) {
        ItemStack s = new ItemStack(item, n, damage);
        if (tag != null) s.setTagCompound((NBTTagCompound) tag.copy());
        return s;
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
        return hash == k.hash && item == k.item && damage == k.damage && (tag == null ? k.tag == null : tag.equals(k.tag));
    }
}
