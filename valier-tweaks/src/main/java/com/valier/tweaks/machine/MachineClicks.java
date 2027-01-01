package com.valier.tweaks.machine;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.valier.tweaks.LootSpawners;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** 2.30.0: right-click with a wrench turns a machine: the side clicked is its front then; its front, or its top: a quarter round. */
public final class MachineClicks {

    @SubscribeEvent(priority = EventPriority.LOW)
    public void onClick(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || event.world.isRemote) return;
        EntityPlayer p = event.entityPlayer;
        if (p.isSneaking() || p.getHeldItem() == null) return;
        TileEntity te = event.world.getTileEntity(event.x, event.y, event.z);
        if (!(te instanceof TileMachine) || !LootSpawners.isWrench(p.getHeldItem(), p, event.x, event.y, event.z)) return;
        TileMachine m = (TileMachine) te;
        if (m instanceof TileSoloMachine && ((TileSoloMachine) m).lockerGuarded()) return;
        if (m.length() > 0 && !m.single()) return; // a finished multiblock: its menu
        event.setCanceled(true);
        if (!LootSpawners.mayChange(p, event.world, event.x, event.y, event.z)) return;
        if (!m.turn(event.face >= 2 && event.face != m.facing() ? event.face : -1)) return;
        event.world.playSoundEffect(event.x + .5, event.y + .5, event.z + .5, "random.click", .5F, .8F);
        LootSpawners.wrenchUsed(p.getHeldItem(), p, event.x, event.y, event.z);
    }
}
