package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.adn.AdnMessage;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;

/** 2.25.0: opens a Far Glass from anywhere in the bag. No key until the player picks one: the pack's are all taken. */
public final class FarGlassKey {

    private final KeyBinding key = new KeyBinding("key.valiertweaks.farglass", Keyboard.KEY_NONE, "key.categories.valiertweaks");
    /** 2.26.0: its magnet on or off. */
    private final KeyBinding magnet = new KeyBinding("key.valiertweaks.farmagnet", Keyboard.KEY_NONE, "key.categories.valiertweaks");

    FarGlassKey() {
        ClientRegistry.registerKeyBinding(key);
        ClientRegistry.registerKeyBinding(magnet);
    }

    @SubscribeEvent
    public void pressed(InputEvent.KeyInputEvent e) {
        if (key.isPressed() && Minecraft.getMinecraft().currentScreen == null) ValierTweaks.NET.sendToServer(new AdnMessage.Open(AdnMessage.Open.GLASS));
        if (magnet.isPressed() && Minecraft.getMinecraft().currentScreen == null) ValierTweaks.NET.sendToServer(new AdnMessage.Open(AdnMessage.Open.MAGNET));
    }
}
