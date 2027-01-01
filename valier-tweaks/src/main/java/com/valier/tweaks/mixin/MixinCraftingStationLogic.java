package com.valier.tweaks.mixin;

import java.lang.ref.WeakReference;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.valier.tweaks.storage.StationHand;
import com.valier.tweaks.storage.TileBarrel;
import com.valier.tweaks.storage.TileBarrelController;

import tconstruct.tools.logic.CraftingStationLogic;

/**
 * 2.32.2: a crafting station beside an Arcane Compressed Chest gets the slots the chest keeps for it. 2.32.3: with no chest
 * beside it, it uses a Valier Barrel Controller there, or else a barrel. To everyone else these still say that a player can't
 * use them as a chest.
 */
@Mixin(value = CraftingStationLogic.class, remap = false)
public abstract class MixinCraftingStationLogic {

    @Shadow
    public WeakReference chest;

    @Shadow
    public ForgeDirection chestDirection;

    @Shadow
    private WeakReference[] inventories;

    @Shadow
    private boolean isBlacklisted(Class clazz) {
        throw new AssertionError();
    }

    @Inject(method = "getInventorySlots", at = @At("HEAD"), cancellable = true)
    private void valiertweaks$slots(IInventory inv, CallbackInfoReturnable<int[]> cir) {
        if (inv instanceof StationHand.Host) cir.setReturnValue(((StationHand.Host) inv).station()
            .slots());
    }

    @Inject(method = "getGuiContainer",
        at = @At(value = "INVOKE", target = "Ltconstruct/tools/logic/CraftingStationLogic;getFirstInventory()Lnet/minecraft/inventory/IInventory;", ordinal = 0))
    private void valiertweaks$barrels(InventoryPlayer inv, World world, int x, int y, int z, CallbackInfoReturnable<Container> cir) {
        if (chest != null) return; // what it used before, it uses still
        TileEntity best = null;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity t = world.getTileEntity(x + d.offsetX, y + d.offsetY, z + d.offsetZ);
            if (!(t instanceof TileBarrelController) && (best != null || !(t instanceof TileBarrel))) continue;
            if (best instanceof TileBarrelController || isBlacklisted(t.getClass())) continue;
            StationHand h = ((StationHand.Host) t).station();
            if (!h.usable(inv.player) || h.slots().length == 0) continue;
            best = t;
            chestDirection = d;
        }
        if (best != null) inventories[0] = chest = new WeakReference(best);
    }

    @Inject(method = "isUseableByPlayer(Lnet/minecraft/entity/player/EntityPlayer;[Ljava/lang/ref/WeakReference;)Z", at = @At("HEAD"), cancellable = true)
    private static void valiertweaks$usable(EntityPlayer player, WeakReference[] inventories, CallbackInfoReturnable<Boolean> cir) {
        Object first = inventories.length == 0 || inventories[0] == null ? null : inventories[0].get();
        if (!(first instanceof TileBarrel) && !(first instanceof TileBarrelController)) return;
        for (WeakReference r : inventories) {
            Object inv = r == null ? null : r.get();
            if (inv == null || (inv == first ? ((StationHand.Host) inv).station()
                .usable(player) : ((IInventory) inv).isUseableByPlayer(player))) continue;
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(true);
    }
}
