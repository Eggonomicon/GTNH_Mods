package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.Essence;
import com.valier.tweaks.storage.TileFluidBarrel;
import com.valier.tweaks.storage.TileTankBarrel;

/**
 * 2.14.0: a fluid or essentia barrel's face: its label panel is a window filled from the bottom with the fluid (or the
 * aspect's colour, its icon over it) as far as the barrel is full, the name over it and the amount on it. As cheap as
 * the item barrels' labels: only barrels within 16 blocks whose front the player is in front of are drawn, and the
 * text is made once per change, not per frame. Linked barrels' amounts are violet (as item barrels'), locked ones' pale
 * blue, voiding ones' pink.
 */
public class RenderTankBarrel extends TileEntitySpecialRenderer {

    private static final double RANGE_SQ = 16 * 16;
    /** The label panel's inside (pixels 4 to 11 of the face), from the face's middle. */
    private static final double W = 0.25;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (!(te instanceof TileTankBarrel)) return;
        TileTankBarrel t = (TileTankBarrel) te;
        double cx = x + 0.5, cy = y + 0.5, cz = z + 0.5;
        if (cx * cx + cy * cy + cz * cz > RANGE_SQ) return;
        ForgeDirection d = ForgeDirection.getOrientation(t.facing);
        if (-cx * d.offsetX - cz * d.offsetZ <= 0.5) return; // the player isn't in front of its label
        FluidStack fluid = t instanceof TileFluidBarrel ? ((TileFluidBarrel) t).fluid() : null;
        String aspect = t.aspectTag();
        if (fluid == null && aspect == null) return;
        boolean fl = fluid != null;
        if (t.label == null || t.labelFor != t.shownAmount) {
            t.label = RenderBarrel.text(t.shownAmount) + (fl ? " mB" : "");
            t.labelFor = t.shownAmount;
        }
        double full = t.shownCapacity <= 0 ? 0 : Math.min(1.0, (double) t.shownAmount / t.shownCapacity);
        boolean big = BarrelSkin.bigFront(t.skin);
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRenderer;
        int light = te.getWorldObj()
            .getLightBrightnessForSkyBlocks(te.xCoord + d.offsetX, te.yCoord, te.zCoord + d.offsetZ, 0);
        if (fl && fluid.getFluid() != null && fluid.getFluid()
            .getLuminosity(fluid) > 0) light = 15 << 20 | 15 << 4; // lava and the like glow
        GL11.glPushMatrix();
        GL11.glTranslated(cx, cy, cz);
        GL11.glRotatef(RenderBarrel.angle(t.facing), 0, 1, 0);
        GL11.glTranslated(0, 0, 0.5 + 0.003);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536f);
        GL11.glDisable(GL11.GL_LIGHTING);
        double top = -W + 2 * W * full;
        if (full > 0) {
            if (fl) TankArt.fluid(fluid, -W, -W, W, top, 2 * W, true, 0);
            else {
                Object[] icon = icon(t, aspect);
                TankArt.colour(icon == null ? 0x9060C0 : (Integer) icon[1], 0.8F, -W, -W, W, top, 0);
            }
        }
        if (!fl) TankArt.aspect(icon(t, aspect), -0.14, -0.08, 0.14, 0.20, true, 0.001);
        // The name over the window, the amount on it.
        String key = fl ? fluid.getFluid()
            .getName() : aspect;
        if (!key.equals(t.nameKey)) {
            t.nameKey = key;
            t.name = fl ? fluid.getLocalizedName() : Essence.aspectName(aspect);
        }
        text(font, t.name, big ? 0.455 : 0.425, 0.0075F, 0.82, 0xFFFFFF, big);
        int colour = !t.shownChannel.isEmpty() ? 0xE6A0FF : t.shownVoid ? 0xFFB0B0 : t.shownLocked ? 0xB0E0FF : 0xFFFFFF;
        if (t.skin == BarrelSkin.ARCANE) text(font, t.label, -0.327, 0.0085F, 0.40, colour, true); // on its plaque
        else text(font, t.label, -0.235, 0.0105F, 0.48, colour, true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    private static Object[] icon(TileTankBarrel t, String aspect) {
        if (!aspect.equals(t.iconFor)) {
            t.iconFor = aspect;
            t.icon = Essence.aspectIcon(aspect);
        }
        return t.icon;
    }

    /** A line of text centred with its top at y, at most {@code scale} per pixel and {@code width} wide. */
    private static void text(FontRenderer font, String s, double y, float scale, double width, int colour, boolean shadow) {
        if (s == null || s.isEmpty()) return;
        int w = Math.max(1, font.getStringWidth(s));
        float ts = (float) Math.min(scale, width / w);
        GL11.glPushMatrix();
        GL11.glTranslated(0, y, 0.002);
        GL11.glScalef(ts, -ts, ts);
        GL11.glDepthMask(false);
        if (shadow) font.drawStringWithShadow(s, -w / 2, 0, colour);
        else font.drawString(s, -w / 2, 0, colour);
        GL11.glDepthMask(true);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }
}
