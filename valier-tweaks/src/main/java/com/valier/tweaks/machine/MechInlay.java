package com.valier.tweaks.machine;

import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import gregtech.api.items.ItemAugment;
import gregtech.api.items.ItemAugmentCore;
import gregtech.api.items.ItemAugmentFrame;
import gregtech.api.items.armor.ArmorState;
import gregtech.api.items.armor.AugmentBuilder.AugmentCategory;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Augments;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Cores;
import gregtech.api.items.armor.MechArmorAugmentRegistries.Frames;
import gregtech.api.items.armor.behaviors.BehaviorName;
import gregtech.api.items.armor.MechArmorAugmentRegistries.ArmorType;
import it.unimi.dsi.fastutil.objects.ObjectIntPair;

/** GT-only reversible socket transaction. Read native state, edit only the selected fields on a copy, reload and verify. */
final class MechInlay {
    private MechInlay() {}

    private static int limit(Frames frame, AugmentCategory row) {
        if (frame == null) return 0;
        switch (row) {
            case Protection: return frame.getProtectionSlots();
            case Movement: return frame.getMovementSlots();
            case Utility: return frame.getUtilitySlots();
            case Prismatic: return frame.getPrismaticSlots();
            default: return 0;
        }
    }

    private static boolean needs(ArmorState state, Augments part) {
        for (BehaviorName need : part.getRequiredBehaviors()) if (!state.hasBehavior(need)) return false;
        boolean any = part.getRequiredBehaviorsOr().isEmpty();
        for (BehaviorName option : part.getRequiredBehaviorsOr()) if (state.hasBehavior(option)) any = true;
        return any;
    }

    private static ArmorType type(ItemStack item) {
        for (ArmorType type : ArmorType.values()) {
            if (type.getItem().getItem() == item.getItem()) return type;
        }
        return null;
    }

    private static boolean canFit(ArmorState state, Augments part, ArmorType armor, boolean inserting) {
        if (state.core == null || part.getMinimumCore() == null || state.core.getTier() < part.getMinimumCore().getTier()
            || !part.getAllowedArmorTypes().contains(armor) || !needs(state, part)) return false;
        int count = inserting ? 1 : 0;
        for (Augments a : state.augments.values()) {
            if (a == part) count++;
            if (a != part && (part.getIncompatibleAugments().contains(a.getListItem())
                || a.getIncompatibleAugments().contains(part.getListItem()))) return false;
        }
        for (BehaviorName other : part.getIncompatibleBehaviors()) if (state.hasBehavior(other)) return false;
        return count <= part.getMaxStack();
    }

    private static boolean charge(double value, Cores core) {
        return Double.isFinite(value) && value >= 0 && value <= (core == null ? 0 : core.getChargeMax());
    }

    private static boolean code(NBTTagCompound t, String key, String id) {
        return id == null ? !t.hasKey(key) || "None".equals(t.getString(key)) : id.equals(t.getString(key));
    }

    private static boolean valid(ItemStack stack, ArmorState state) {
        if (state == null) return false;
        ArmorType armor = type(stack);
        if (armor == null) return false;
        NBTTagCompound t = stack.getTagCompound();
        if (!code(t, "frame", state.frame == null ? null : state.frame.getId())
            || !code(t, "core", state.core == null ? null : state.core.getId())
            || state.frame == null && state.core != null || !charge(state.charge, state.core)
            || t.hasKey("charge") && !t.hasKey("charge", 6) || state.charge != t.getDouble("charge")
            || t.hasKey("active") && (!t.hasKey("active", 9) || ((NBTTagList)t.getTag("active")).tagCount() != 0)
            || t.hasKey("augments") && !t.hasKey("augments", 10)) return false;
        // Native loading skips unknown names. Never let a new insert overwrite skipped data.
        NBTTagCompound groups = t.getCompoundTag("augments");
        int sockets = 0, rows = 0;
        for (AugmentCategory row : AugmentCategory.VALUES) {
            String name = Integer.toString(row.ordinal());
            if (!groups.hasKey(name)) continue;
            if (!groups.hasKey(name, 10)) return false;
            rows++;
            sockets += groups.getCompoundTag(name).func_150296_c().size();
        }
        if (groups.func_150296_c().size() != rows || sockets != state.augments.size() || sockets > 20) return false;
        for (Map.Entry<ObjectIntPair<AugmentCategory>, Augments> entry : state.augments.entrySet()) {
            AugmentCategory row = entry.getKey().left();
            int col = entry.getKey().rightInt();
            Augments a = entry.getValue();
            if (col < 0 || col >= Math.min(5, limit(state.frame, row))
                || row != AugmentCategory.Prismatic && row != a.getCategory()
                || !a.getId().equals(groups.getCompoundTag(Integer.toString(row.ordinal())).getString(Integer.toString(col)))
                || !canFit(state, a, armor, false)) return false;
        }
        return true;
    }

    private static ItemStack canonical(ItemStack item) {
        if (item == null || item.getItem() == null || item.stackSize != 1 || item.getItemDamage() != 0
            || item.hasTagCompound() && !item.getTagCompound().hasNoTags()) return null;
        return item.copy();
    }

    private static boolean matches(ItemStack src, ItemStack template, boolean core) {
        ItemStack reference = canonical(template);
        if (reference == null || !reference.isItemEqual(src) || src.stackSize != 1) return false;
        NBTTagCompound t = src.getTagCompound();
        return t == null || t.hasNoTags() || core && t.func_150296_c().size() == 1 && t.hasKey("charge", 6);
    }

    private static ObjectIntPair<AugmentCategory> first(ArmorState state, Augments part) {
        for (AugmentCategory row : new AugmentCategory[] {part.getCategory(), AugmentCategory.Prismatic}) {
            for (int col = 0; col < Math.min(5, limit(state.frame, row)); ++col) {
                ObjectIntPair<AugmentCategory> slot = ObjectIntPair.of(row, col);
                if (!state.augments.containsKey(slot)) return slot;
            }
        }
        return null;
    }

    private static void set(NBTTagCompound t, ObjectIntPair<AugmentCategory> slot, Augments part) {
        String row = Integer.toString(slot.left().ordinal()), col = Integer.toString(slot.rightInt());
        if (!t.hasKey("augments")) t.setTag("augments", new NBTTagCompound());
        NBTTagCompound groups = t.getCompoundTag("augments");
        if (!groups.hasKey(row)) groups.setTag(row, new NBTTagCompound());
        if (part == null) groups.getCompoundTag(row).removeTag(col);
        else groups.getCompoundTag(row).setString(col, part.getId());
    }

    static ItemStack[] plan(ItemStack target, ItemStack part, int setting) {
        if (setting < 0 || setting > 22 || (setting == 0) != (part != null)
            || target == null || target.stackSize != 1 || type(target) == null
            || AugmentCategory.VALUES.length != 4) return null;
        ItemStack result = target.copy();
        if (!result.hasTagCompound()) result.setTagCompound(new NBTTagCompound());
        NBTTagCompound tag = result.getTagCompound();
        ArmorState state = ArmorState.load(result.copy());
        if (!valid(result, state)) return null;
        ItemStack extracted = null;
        if (setting == 0) {
            Object item = part.getItem();
            if (item instanceof ItemAugmentFrame) {
                Frames frame = ((ItemAugmentFrame) item).frame;
                if (state.frame != null || !matches(part, frame.getItem(1), false)) return null;
                state.frame = frame;
                tag.setString("frame", frame.getId());
            } else if (item instanceof ItemAugmentCore) {
                Cores core = ((ItemAugmentCore) item).core;
                if (state.frame == null || state.core != null || !matches(part, core.getItem(1), true)) return null;
                double energy = part.hasTagCompound() ? part.getTagCompound().getDouble("charge") : 0;
                if (!charge(energy, core)) return null;
                state.core = core;
                state.charge = energy;
                tag.setString("core", core.getId());
                tag.setDouble("charge", energy);
            } else if (item instanceof ItemAugment) {
                Augments a = ((ItemAugment) item).augment;
                if (!matches(part, a.getItem(1), false)
                    || !canFit(state, a, type(target), true)) return null;
                ObjectIntPair<AugmentCategory> socket = first(state, a);
                if (socket == null) return null;
                state.augments.put(socket, a);
                set(tag, socket, a);
            } else return null;
        } else if (setting == 1) {
            if (state.frame == null || state.core != null || !state.augments.isEmpty()) return null;
            extracted = canonical(state.frame.getItem(1));
            if (extracted == null || !(extracted.getItem() instanceof ItemAugmentFrame)
                || ((ItemAugmentFrame) extracted.getItem()).frame != state.frame) return null;
            state.frame = null;
            tag.setString("frame", "None");
        } else if (setting == 2) {
            if (state.core == null || !state.augments.isEmpty()) return null;
            extracted = canonical(state.core.getItem(1));
            if (extracted == null || !((Object) extracted.getItem() instanceof ItemAugmentCore)
                || ((ItemAugmentCore) (Object) extracted.getItem()).core != state.core) return null;
            NBTTagCompound energy = new NBTTagCompound();
            energy.setDouble("charge", state.charge);
            extracted.setTagCompound(energy);
            state.core = null;
            state.charge = 0;
            tag.setString("core", "None");
            tag.setDouble("charge", 0);
        } else {
            ObjectIntPair<AugmentCategory> socket = ObjectIntPair.of(AugmentCategory.VALUES[(setting - 3) / 5], (setting - 3) % 5);
            Augments a = state.augments.remove(socket);
            if (a == null) return null;
            extracted = canonical(a.getItem(1));
            if (extracted == null || !(extracted.getItem() instanceof ItemAugment)
                || ((ItemAugment) extracted.getItem()).augment != a) return null;
            set(tag, socket, null);
        }
        ArmorState checked = ArmorState.load(result.copy());
        if (!valid(result, checked) || checked.frame != state.frame || checked.core != state.core
            || checked.charge != state.charge || !checked.augments.equals(state.augments)) return null;
        return new ItemStack[] {result, extracted};
    }
}
