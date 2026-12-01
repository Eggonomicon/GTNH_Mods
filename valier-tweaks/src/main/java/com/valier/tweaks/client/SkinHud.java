package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.BarrelSkin;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * 2.4.4: sneak + mouse wheel with a barrel or Barrel Controller in the hand changes its look ({@link BarrelSkin}) before
 * it is placed; for two seconds after, "Look: ..." shows beside the hotbar. Nothing happens for anything else in the
 * hand, and nothing is drawn when the wheel hasn't turned.
 */
public final class SkinHud {

    private static final long SHOW_MS = 2000;
    /** When the wheel last turned (0: nothing shown); the dev client sets it too. */
    static long shownAt;

    @SubscribeEvent
    public void onMouse(MouseEvent event) {
        if (event.dwheel == 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.currentScreen != null || !mc.thePlayer.isSneaking()) return;
        if (!BarrelSkin.skinned(mc.thePlayer.getHeldItem())) return;
        event.setCanceled(true); // not the hotbar's slot
        ValierTweaks.NET.sendToServer(new BarrelSkin.Scroll(event.dwheel > 0 ? -1 : 1));
        shownAt = System.currentTimeMillis();
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.HOTBAR || shownAt == 0) return;
        if (System.currentTimeMillis() - shownAt > SHOW_MS) {
            shownAt = 0;
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        ItemStack held = mc.thePlayer == null ? null : mc.thePlayer.getHeldItem();
        if (!BarrelSkin.skinned(held)) return;
        ScaledResolution res = event.resolution;
        GL11.glDisable(GL11.GL_LIGHTING);
        mc.fontRenderer.drawStringWithShadow("Look: " + BarrelSkin.NAMES[BarrelSkin.of(held)], res.getScaledWidth() / 2 + 96,
            res.getScaledHeight() - 16, 0xFFFFFF);
        GL11.glColor4f(1, 1, 1, 1);
    }
}
