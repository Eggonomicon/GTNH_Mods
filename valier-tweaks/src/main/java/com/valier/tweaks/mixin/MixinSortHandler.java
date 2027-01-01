package com.valier.tweaks.mixin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.cleanroommc.bogosorter.common.sort.ItemSortContainer;
import com.cleanroommc.bogosorter.common.sort.NbtSortRule;
import com.cleanroommc.bogosorter.common.sort.SlotGroup;
import com.cleanroommc.bogosorter.common.sort.SortHandler;
import com.valier.tweaks.storage.TileArcaneChest;

/**
 * 2.32.2: the sort button in a crafting station beside an Arcane Compressed Chest. It would write the slots anew in stacks of
 * 64 and throw the rest out; the chest puts its kinds in the player's order itself.
 */
@Mixin(value = SortHandler.class, remap = false)
public abstract class MixinSortHandler {

    @Shadow
    @Final
    public static AtomicReference<List<NbtSortRule>> currentNbtSortRules;

    @Shadow
    @Final
    private Comparator<ItemSortContainer> containerComparator;

    @Shadow
    @Final
    private List<NbtSortRule> nbtSortRules;

    @Shadow
    public abstract LinkedList<ItemSortContainer> gatherItems(SlotGroup group);

    @Inject(method = { "sortHorizontal", "sortBogo" }, at = @At("HEAD"), cancellable = true)
    private void valiertweaks$chest(SlotGroup group, CallbackInfo ci) {
        if (group.getSlots()
            .isEmpty()) return;
        Slot first = (Slot) (Object) group.getSlots()
            .get(0);
        if (!TileArcaneChest.isStation(first)) return;
        ci.cancel();
        LinkedList<ItemSortContainer> all = gatherItems(group);
        currentNbtSortRules.set(nbtSortRules);
        all.sort(containerComparator);
        currentNbtSortRules.set(Collections.emptyList());
        List<ItemStack> order = new ArrayList<>();
        for (ItemSortContainer c : all) order.add(c.getItemStack());
        ((TileArcaneChest) first.inventory).arrange(order);
    }
}
