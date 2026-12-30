package com.valier.tweaks.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fluids.Fluid;

import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.machine.MachineProfile;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** 2.22.0, without GregTech: a picture for our own steam, and NEI doesn't list what isn't there. */
public final class StandaloneLook {

    private static IIcon steam;

    private StandaloneLook() {}

    static void register() {
        if (!MachineProfile.gregTech()) MinecraftForge.EVENT_BUS.register(new StandaloneLook());
    }

    @SubscribeEvent
    public void before(TextureStitchEvent.Pre e) {
        if (e.map.getTextureType() == 0) steam = e.map.registerIcon(ValierTweaks.MODID + ":steam_still");
    }

    @SubscribeEvent
    public void after(TextureStitchEvent.Post e) {
        if (e.map.getTextureType() == 0) apply();
    }

    /** The fluid is made after the first stitching. */
    static void apply() {
        Fluid f = MachineProfile.ownSteam();
        if (f != null && steam != null) f.setIcons(steam);
    }

    /** NEI tries all 16 numbers of an item that lists none of its own (only loaded with NEI). */
    static final class Nei {

        static void hide() {
            if (MachineProfile.gregTech()) return;
            for (Object o : Item.itemRegistry) {
                Item i = (Item) o;
                String id = Item.itemRegistry.getNameForObject(i);
                if (id == null || !id.startsWith(ValierTweaks.MODID + ":")) continue;
                List<ItemStack> l = new ArrayList<>();
                i.getSubItems(i, i.getCreativeTab(), l);
                if (l.isEmpty()) codechicken.nei.api.API.hideItem(new ItemStack(i, 1, net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE));
            }
        }
    }
}
