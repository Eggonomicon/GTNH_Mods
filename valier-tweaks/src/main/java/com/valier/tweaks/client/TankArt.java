package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

/**
 * 2.14.0: drawing a fluid (its still texture, in its colour) or a Thaumcraft aspect (its icon, in its colour) as a
 * rectangle, for fluid and essentia barrels' menus ({@link GuiTankBarrel}) and faces ({@link RenderTankBarrel}).
 * Coordinates are the caller's: screen pixels in a menu, block units on a face (y up there, so {@code flipV}).
 */
final class TankArt {

    private TankArt() {}

    /** A fluid's still icon, or null. */
    static IIcon icon(FluidStack f) {
        if (f == null || f.getFluid() == null) return null;
        Fluid fl = f.getFluid();
        IIcon i = fl.getStillIcon();
        if (i == null) i = fl.getIcon(f);
        return i;
    }

    static int colour(FluidStack f) {
        return f == null || f.getFluid() == null ? 0xFFFFFF : f.getFluid()
            .getColor(f) & 0xFFFFFF;
    }

    /**
     * The fluid tiled over (x0, y0) to (x1, y1), in tiles of {@code tile} units, cut at the far edges (not stretched).
     * {@code flipV}: y grows upwards (a block face).
     */
    static void fluid(FluidStack f, double x0, double y0, double x1, double y1, double tile, boolean flipV, double z) {
        IIcon icon = icon(f);
        if (icon == null || x1 <= x0 || y1 <= y0) return;
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture(TextureMap.locationBlocksTexture);
        int c = colour(f);
        GL11.glColor4f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 1F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (double x = x0; x < x1 - 1e-6; x += tile) {
            double w = Math.min(tile, x1 - x);
            for (double y = y0; y < y1 - 1e-6; y += tile) {
                double h = Math.min(tile, y1 - y);
                double u0 = icon.getMinU(), u1 = icon.getInterpolatedU(16 * w / tile);
                double v0 = icon.getMinV(), v1 = icon.getInterpolatedV(16 * h / tile);
                if (flipV) { // y up: the texture's top at the top
                    t.addVertexWithUV(x, y, z, u0, v1);
                    t.addVertexWithUV(x + w, y, z, u1, v1);
                    t.addVertexWithUV(x + w, y + h, z, u1, v0);
                    t.addVertexWithUV(x, y + h, z, u0, v0);
                } else {
                    t.addVertexWithUV(x, y + h, z, u0, v1);
                    t.addVertexWithUV(x + w, y + h, z, u1, v1);
                    t.addVertexWithUV(x + w, y, z, u1, v0);
                    t.addVertexWithUV(x, y, z, u0, v0);
                }
            }
        }
        t.draw();
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** An aspect's icon ({image, colour, blend} from {@code Essence.aspectIcon}) over (x0, y0) to (x1, y1). */
    static void aspect(Object[] icon, double x0, double y0, double x1, double y1, boolean flipV, double z) {
        if (icon == null) return;
        int c = (Integer) icon[1], blend = (Integer) icon[2];
        Minecraft.getMinecraft()
            .getTextureManager()
            .bindTexture((ResourceLocation) icon[0]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, blend == 1 ? GL11.GL_ONE : GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 1F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        double vt = flipV ? 1 : 0, vb = flipV ? 0 : 1;
        if (flipV) {
            t.addVertexWithUV(x0, y0, z, 0, 1);
            t.addVertexWithUV(x1, y0, z, 1, 1);
            t.addVertexWithUV(x1, y1, z, 1, 0);
            t.addVertexWithUV(x0, y1, z, 0, 0);
        } else {
            t.addVertexWithUV(x0, y1, z, 0, vb);
            t.addVertexWithUV(x1, y1, z, 1, vb);
            t.addVertexWithUV(x1, y0, z, 1, vt);
            t.addVertexWithUV(x0, y0, z, 0, vt);
        }
        t.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** A flat colour (0xRRGGBB, alpha 0 to 1) over (x0, y0) to (x1, y1), untextured. */
    static void colour(int c, float alpha, double x0, double y0, double x1, double y1, double z) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, alpha);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.addVertex(x0, y0, z);
        t.addVertex(x1, y0, z);
        t.addVertex(x1, y1, z);
        t.addVertex(x0, y1, z);
        t.draw();
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }
}
