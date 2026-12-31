package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.client.art.ArtModel;
import com.valier.tweaks.machine.TileGrandMachine;

/** 2.30.0: the books that fly in the Arcane Librarium on their own covers, more of them the more it has read, and its candles. */
final class BookFx {

    private static final int[] LEATHER = { 0xE86A7A, 0x7C9CF0, 0x7CD8A0, 0xC890FF, 0xF0B870, 0x9CA8D8, 0xFFE090, 0xF08CC8 };
    static final int CANDLES = 12;
    private static final float OUTSIDE = 4.75F;

    private BookFx() {}

    /** How many are in the air. */
    static int count(int known, int detail) {
        return Math.min(detail == 0 ? 12 : 40, 5 + known / 2);
    }

    /** Where the i-th is, and which way it flies: x, y, z, dx, dz. Three rings under the dome, one round the hall. */
    static double[] at(int i, double time) {
        int ring = i % 4;
        double r = ring == 0 ? 2.05 : ring == 1 ? 2.75 : ring == 2 ? 2.4 : OUTSIDE, way = ring % 2 == 0 ? 1 : -1;
        double a = i * 2.39996 + way * time * (ring == 3 ? .006 : .011), y = (ring == 0 ? 4.55 : ring == 1 ? 3.6 : ring == 2 ? 5.15 : 5.5) + .28 * Math.sin(time * .05 + i * 1.9);
        return new double[] { r * Math.cos(a), y, r * Math.sin(a), -way * Math.sin(a), way * Math.cos(a) };
    }

    static double[] candle(int i, double time) {
        double a = (i + .5) * Math.PI / 6, r = i % 2 == 0 ? 3.05 : 2.55;
        return new double[] { r * Math.cos(a), (i % 2 == 0 ? 3.3 : 4.1) + .06 * Math.sin(time * .06 + i * 2.2), r * Math.sin(a) };
    }

    /** The hall's middle is the origin. */
    static void draw(TileGrandMachine b, ForgeDirection f, double time, int detail) {
        IIcon cover = ArtModel.skin("book_leather"), page = ArtModel.skin("book_page"), gold = ArtModel.skin("gold");
        if (cover == null || page == null || gold == null) return;
        Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDepthMask(true);
        int sky = b.getWorldObj().getLightBrightnessForSkyBlocks(b.xCoord - 4 * f.offsetX, b.yCoord + 4, b.zCoord - 4 * f.offsetZ, 13);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, sky & 0xFFFF, sky >> 16);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0, 1, 0);
        t.setBrightness(sky);
        for (int i = 0, n = count(b.shownMany, detail); i < n; i++) {
            double[] p = at(i, time);
            book(t, cover, page, p, .24 + .07 * (i * 7 % 5) / 4, .38 + .5 * Math.sin(time * .22 + i * 1.3), LEATHER[i * 5 % 8]);
        }
        if (detail > 0) for (int i = 0; i < CANDLES; i++) {
            double[] p = candle(i, time);
            t.setColorOpaque_I(0xFFF2DC);
            box(t, page, p[0], p[1], p[2], .055, .26);
            t.setColorOpaque_I(0xFFFFFF);
            box(t, gold, p[0], p[1] - .05, p[2], .1, .05);
        }
        t.draw();
    }

    /** Open, its back down its flight, its covers up by an angle: s is half its height. */
    private static void book(Tessellator t, IIcon cover, IIcon page, double[] p, double s, double wing, int c) {
        double fx = p[3], fz = p[4], rx = -fz, rz = fx, cw = Math.cos(wing), sw = Math.sin(wing);
        for (int side = -1; side <= 1; side += 2) for (int leaf = 0; leaf < 2; leaf++) {
            double wide = s * (leaf == 0 ? 1.45 : 1.3), l = s * (leaf == 0 ? 1 : .9), up = leaf == 0 ? 0 : .045, mid = leaf == 0 ? 0 : .02;
            double ox = side * rx * wide * cw, oy = wide * sw, oz = side * rz * wide * cw;
            IIcon i = leaf == 0 ? cover : page;
            t.setColorOpaque_I(leaf == 0 ? c : side < 0 ? 0xF4ECDC : 0xFFFFFF);
            t.addVertexWithUV(p[0] - fx * l, p[1] + up + mid, p[2] - fz * l, i.getMinU(), i.getMaxV());
            t.addVertexWithUV(p[0] + fx * l, p[1] + up + mid, p[2] + fz * l, i.getMinU(), i.getMinV());
            t.addVertexWithUV(p[0] + fx * l + ox, p[1] + up + oy, p[2] + fz * l + oz, i.getMaxU(), i.getMinV());
            t.addVertexWithUV(p[0] - fx * l + ox, p[1] + up + oy, p[2] - fz * l + oz, i.getMaxU(), i.getMaxV());
        }
    }

    private static void box(Tessellator t, IIcon i, double x, double y, double z, double r, double high) {
        double u0 = i.getInterpolatedU(6), u1 = i.getInterpolatedU(10), v0 = i.getInterpolatedV(1), v1 = i.getInterpolatedV(3);
        double[][] c = { { -r, -r }, { r, -r }, { r, r }, { -r, r }, { -r, -r } };
        for (int k = 0; k < 4; k++) {
            t.addVertexWithUV(x + c[k][0], y, z + c[k][1], u0, v1);
            t.addVertexWithUV(x + c[k][0], y + high, z + c[k][1], u0, v0);
            t.addVertexWithUV(x + c[k + 1][0], y + high, z + c[k + 1][1], u1, v0);
            t.addVertexWithUV(x + c[k + 1][0], y, z + c[k + 1][1], u1, v1);
        }
        for (int k = 0; k < 2; k++) for (int q = 0; q < 4; q++) t.addVertexWithUV(x + c[q][0], y + k * high, z + c[q][1], q == 0 || q == 3 ? u0 : u1, q < 2 ? v0 : v1);
    }
}
