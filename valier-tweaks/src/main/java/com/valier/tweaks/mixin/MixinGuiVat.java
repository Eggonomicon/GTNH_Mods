package com.valier.tweaks.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.kentington.thaumichorizons.client.gui.GuiVat;
import com.valier.tweaks.TweaksConfig;

/**
 * 2.7.0: the Vat's menu draws each self-infusion's icon from a strip in its own texture, at (id - 1) x 16; the space
 * infusions' icons come from Valier's texture instead. Names are the game's own (no refmap): drawGuiContainerBackgroundLayer
 * and drawTexturedModalRect. Optional (require 0): if it misses, the menu shows Thaumic Horizons' strip, never a crash.
 */
@Mixin(value = GuiVat.class, remap = false)
public abstract class MixinGuiVat {

    private static final ResourceLocation VALIER_ICONS = new ResourceLocation("valiertweaks", "textures/gui/space_infusions.png");
    private static final ResourceLocation VAT = new ResourceLocation("thaumichorizons", "textures/gui/guivat.png");

    @Redirect(method = "func_146976_a", require = 0, at = @At(value = "INVOKE",
        target = "Lcom/kentington/thaumichorizons/client/gui/GuiVat;func_73729_b(IIIIII)V"))
    private void valiertweaks$spaceIcons(GuiVat gui, int x, int y, int u, int v, int w, int h) {
        int id = u / 16 + 1 - TweaksConfig.spaceInfusionIdBase;
        if (v != 225 || u % 16 != 0 || id < 1 || id > 9) {
            ((Gui) (Object) gui).drawTexturedModalRect(x, y, u, v, w, h);
            return;
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(VALIER_ICONS);
        Gui.func_146110_a(x, y, (id - 1) * 16, 0, 16, 16, 144, 16);
        Minecraft.getMinecraft().getTextureManager().bindTexture(VAT);
    }
}
