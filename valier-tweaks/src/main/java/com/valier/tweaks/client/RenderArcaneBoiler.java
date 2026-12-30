package com.valier.tweaks.client;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.machine.BoilerShape;
import com.valier.tweaks.machine.TileArcaneBoiler;
import com.valier.tweaks.machine.TileMachine;

/**
 * 2.18.0: the finished Arcane Boiler, drawn whole by its controller: a brick firebox house with a chimney, a
 * brass-hooped barrel with fire windows on a plinth of grates and runes, and three glass tanks (water, steam, magic).
 * Its solid part is a display list for each length and material, made once; every boiler of that length shares them. Only
 * the fires, levels and glow are drawn each frame, and only within 64 blocks. While it runs on magic its fire turns
 * violet and circles of runes turn round the barrel. An unfinished one shows outlines of its missing blocks to a player
 * holding its blocks, or who just looked in its menu.
 */
public class RenderArcaneBoiler extends TileEntitySpecialRenderer {

    private static final int N = 12;
    private static final double CY = 1.85, R = 1.12; // the barrel's middle and size
    private static final int SOLID = 4; // brick, brass, staves, panel
    private static final int[] LISTS = new int[BoilerShape.MAX + 1];
    private static final double NEAR = 64 * 64;
    /** The menu's Build page: whose, which length, until when. */
    static int planX, planY, planZ, planLength = 5;
    static long planUntil;

    static void plan(int x, int y, int z, int length) {
        planX = x;
        planY = y;
        planZ = z;
        planLength = length;
        planUntil = System.currentTimeMillis() + 20_000;
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        TileArcaneBoiler b = (TileArcaneBoiler) te;
        int l = b.length(), f = b.facing();
        double d2 = (x + .5) * (x + .5) + y * y + (z + .5) * (z + .5);
        if (l <= 0) {
            if (d2 < 32 * 32) ghosts(b, x, y, z);
            return;
        }
        if (l > BoilerShape.MAX) return;
        World w = b.getWorldObj();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x + .5, y - 1, z + .5);
        GL11.glRotatef(f == 3 ? 180 : f == 4 ? 90 : f == 5 ? -90 : 0, 0, 1, 0);
        GL11.glTranslated(0, 0, -.5);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glColor4f(1, 1, 1, 1);
        light(w, b, l);
        if (LISTS[l] == 0) LISTS[l] = compile(l);
        for (int m = 0; m < SOLID; m++) {
            MachineMesh.bind(m);
            GL11.glCallList(LISTS[l] + m);
        }
        if (d2 < NEAR) moving(b, l, (w.getTotalWorldTime() % 24000) + partial);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** The light the whole boiler is drawn in: the brightest of a few spots round it. */
    static void light(World w, TileMachine b, int l) {
        int sky = 0, block = 0;
        int[][] at = { { -2, 1, l / 2 }, { 2, 1, l / 2 }, { 0, 2, -1 }, { 0, 4, l / 2 } };
        for (int[] p : at) {
            int[] o = BoilerShape.offset(b.facing(), p[0], p[1], p[2]);
            int v = w.getLightBrightnessForSkyBlocks(b.xCoord + o[0], b.yCoord + o[1], b.zCoord + o[2], b.shownFire ? 9 : 0);
            sky = Math.max(sky, v >> 16);
            block = Math.max(block, v & 0xFFFF);
        }
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, sky);
    }

    // ---- the solid part -----------------------------------------------------------------------------------------------

    private static int compile(int l) {
        int base = GLAllocation.generateDisplayLists(SOLID);
        for (int m = 0; m < SOLID; m++) {
            GL11.glNewList(base + m, GL11.GL_COMPILE);
            MachineMesh.start();
            if (m == MachineMesh.BRICK) brick(l);
            else if (m == MachineMesh.BRASS) brass(l);
            else if (m == MachineMesh.STAVES) staves(l);
            else panels(l);
            MachineMesh.end();
            GL11.glEndList();
        }
        return base;
    }

    private static void box(double x0, double y0, double z0, double x1, double y1, double z1) {
        MachineMesh.box(x0, y0, z0, x1, y1, z1);
    }

    private static void bar(double x0, double y0, double z0, double x1, double y1, double z1) {
        MachineMesh.bar(x0, y0, z0, x1, y1, z1);
    }

    /** The same on both sides. */
    private static void boxes(double x0, double y0, double z0, double x1, double y1, double z1) {
        box(x0, y0, z0, x1, y1, z1);
        box(-x1, y0, z0, -x0, y1, z1);
    }

    private static void bars(double x0, double y0, double z0, double x1, double y1, double z1) {
        bar(x0, y0, z0, x1, y1, z1);
        bar(-x1, y0, z0, -x0, y1, z1);
    }

    private static void brick(int l) {
        // The house: a stepped foot, walls round the fire, a stepped gable, and the breast the chimney stands on
        boxes(.62, 0, .12, 1.5, .22, 1.1);
        boxes(.62, .22, .2, 1.4, .45, 1.1);
        boxes(.42, .45, .32, 1.28, 2.05, 1.05);
        boxes(.42, 2.05, .36, 1.08, 2.4, 1.05);
        boxes(.42, 2.4, .40, .84, 2.7, 1.05);
        box(-.42, .45, .82, .42, 1.6, 1.05); // behind the fire
        box(-.42, 1.55, .32, .42, 2.95, 1.05);
        boxes(.42, .22, .14, .64, 1.2, .4); // the arch
        boxes(.36, 1.2, .12, .64, 1.36, .4);
        boxes(.24, 1.36, .11, .60, 1.5, .4);
        box(-.56, 1.5, .10, .56, 1.62, .4);
        box(-.52, 1.62, .14, .52, 2.5, .4);
        box(-.62, 0, .3, .62, .36, .9); // under the fire
        box(-.62, .08, .02, .62, .3, .3); // the ash tray
        boxes(.5, .3, .02, .62, .4, .3);
        box(-.62, 2.5, .2, .62, 2.86, 1.0); // the shoulder
        box(-.54, 2.86, .22, .54, 3.12, .98);
        MachineMesh.tube(1, 0, 0, .6, 3.1, 4.95, .38, .36, 8, false, false); // the chimney
        // Columns where the house meets the barrel
        boxes(1.06, .3, 1.0, 1.42, 1.9, 1.34);
        // The barrel's plinth: a foot, a body, and piers between the grates
        box(-1.38, 0, 1.0, 1.38, .18, l - .02);
        box(-1.2, .18, 1.0, 1.2, .92, l - .1);
        for (int k = 1; k < l; k++) {
            double z = k == 1 ? 1.34 : k;
            boxes(1.0, .1, z - (k == 1 ? 0 : .2), 1.4, 1.02, z + .2);
        }
        boxes(1.0, .1, l - .3, 1.4, 1.02, l);
        // Two stepped stones the corner crystals stand on
        boxes(1.12, .45, .14, 1.44, .62, .46);
    }

    private static void staves(int l) {
        MachineMesh.tube(2, 0, CY, 0, 1.0, l - .16, R, R, N, false, false);
        MachineMesh.tube(2, 0, CY, 0, l - .16, l - .04, R * .92, R * .86, N, false, true);
        MachineMesh.colour(0x9A8AB0);
        MachineMesh.tube(2, 0, 3.1, 0, .9, l - .5, .085, .085, 8, false, false); // the pipe along its back
        MachineMesh.colour(0xFFFFFF);
        for (int t = -1; t <= 1; t++) MachineMesh.tube(1, t, 0, l - .5, t == 0 ? 2.9 : 2.2, 3.0, .11, .11, 8, false, false);
        for (int t = -1; t <= 1; t++) MachineMesh.tube(1, t, 0, l - .5, 3.92, 4.04, .3, .13, 8, false, false); // the tanks' domes
    }

    private static void brass(int l) {
        // Hoops round the barrel
        for (int k = 1; k <= l; k++) {
            double z = k == 1 ? 1.14 : k == l ? l - .22 : k, h = k == 1 || k == l ? .11 : .09, a = R + .10;
            MachineMesh.tube(2, 0, CY, 0, z - h, z + h, a, a, N, true, false);
            MachineMesh.ring(0, CY, z - h, R - .02, a, N, -1);
            MachineMesh.ring(0, CY, z + h, R - .02, a, N, 1);
        }
        MachineMesh.tube(2, 0, CY, 0, l - .05, l - .01, .34, .28, N, true, true); // the back's boss
        // Frames of the fire windows and grates
        for (int k = 1; k < l; k++) {
            double m = k == 1 ? 1.62 : k + .5, w = k == 1 ? .30 : .34;
            frameSide(1.10, 1.19, CY - .28, CY + .28, m - w, m + w, .06);
            frameSide(1.18, 1.245, .30, .78, m - w + .04, m + w - .04, .05);
            for (int g = -1; g <= 1; g++) bars(1.19, .32, m + g * .12 - .02, 1.235, .76, m + g * .12 + .02);
        }
        // The rune panel over the fire, the fire's hearth, the tray's feet
        bar(-.44, 1.66, .08, .44, 1.74, .2);
        bar(-.44, 2.40, .08, .44, 2.48, .2);
        bars(.36, 1.74, .08, .44, 2.40, .2);
        bar(-.42, .36, .28, .42, .42, .4);
        bars(.44, 0, 0, .6, .09, .14);
        // Bands on the shoulder and the chimney, and its crown
        bar(-.68, 2.62, .14, .68, 2.76, 1.06);
        MachineMesh.tube(1, 0, 0, .6, 3.12, 3.26, .46, .46, 8, true, true);
        MachineMesh.tube(1, 0, 0, .6, 3.98, 4.14, .47, .47, 8, true, true);
        MachineMesh.tube(1, 0, 0, .6, 4.78, 5.0, .46, .52, 8, true, false);
        MachineMesh.tube(1, 0, 0, .6, 4.78, 4.79, .46, .46, 8, true, true);
        // Caps of the columns, and of the corner crystals
        bars(1.02, 1.9, .96, 1.46, 2.04, 1.38);
        bars(1.02, .92, .96, 1.46, 1.04, 1.38);
        bars(1.18, .62, .2, 1.38, .72, .4);
        // Piers
        for (int k = 2; k < l; k++) bars(.98, 1.02, k - .24, 1.44, 1.12, k + .24);
        bars(.98, 1.02, l - .34, 1.44, 1.12, l + .0);
        // The tanks, and the pipe over them
        for (int t = -1; t <= 1; t++) {
            double z = l - .5;
            MachineMesh.tube(1, t, 0, z, 2.98, 3.14, .38, .40, 8, true, true);
            MachineMesh.tube(1, t, 0, z, 3.78, 3.92, .40, .38, 8, true, true);
            MachineMesh.tube(1, t, 0, z, 4.02, 4.30, .09, .09, 8, true, false);
            MachineMesh.tube(1, t, 0, z, 4.08, 4.15, .15, .15, 8, true, true);
        }
        MachineMesh.tube(0, 0, 4.32, l - .5, -1.1, 1.1, .085, .085, 8, true, true);
        for (int t = -1; t <= 1; t++) MachineMesh.tube(0, 0, 4.32, l - .5, t - .13, t + .13, .13, .13, 8, true, true);
        // Clamps on the pipe along the back
        MachineMesh.tube(2, 0, 3.1, 0, 1.0, 1.14, .14, .14, 8, true, true);
        MachineMesh.tube(2, 0, 3.1, 0, l - 1.0, l - .86, .14, .14, 8, true, true);
    }

    /** A brass frame standing out of both sides, round (y0, z0)-(y1, z1). */
    private static void frameSide(double x0, double x1, double y0, double y1, double z0, double z1, double w) {
        bars(x0, y0 - w, z0 - w, x1, y0, z1 + w);
        bars(x0, y1, z0 - w, x1, y1 + w, z1 + w);
        bars(x0, y0, z0 - w, x1, y1, z0);
        bars(x0, y0, z1, x1, y1, z1 + w);
    }

    private static void panels(int l) {
        MachineMesh.front(-.38, 1.72, .38, 2.42, .12);
        for (int s = -1; s <= 1; s += 2) {
            for (int k = 2; k < l; k++) MachineMesh.side(s * 1.405, .28, k - .18, .92, k + .18);
            MachineMesh.side(s * 1.405, .28, l - .28, .92, l - .04);
        }
        // The fires' dark
        MachineMesh.colour(0x201828);
        for (int s = -1; s <= 1; s += 2) for (int k = 1; k < l; k++) {
            double m = k == 1 ? 1.62 : k + .5;
            MachineMesh.faces(s, 0, 0);
            MachineMesh.q(s * 1.125, CY - .28, m - .34, .4, .4, s * 1.125, CY - .28, m + .34, .6, .4, s * 1.125, CY + .28, m + .34, .6, .6,
                s * 1.125, CY + .28, m - .34, .4, .6);
            MachineMesh.q(s * 1.204, .30, m - .3, .4, .4, s * 1.204, .30, m + .3, .6, .4, s * 1.204, .78, m + .3, .6, .6, s * 1.204, .78, m - .3, .4, .6);
        }
        MachineMesh.faces(0, 0, -1);
        MachineMesh.q(-.42, .36, .80, .4, .4, .42, .36, .80, .6, .4, .42, 1.6, .80, .6, .6, -.42, 1.6, .80, .4, .6);
        MachineMesh.q(-.34, 4.9, .26, .4, .4, .34, 4.9, .26, .6, .4, .34, 4.9, .94, .6, .6, -.34, 4.9, .94, .4, .6);
    }

    // ---- what moves -----------------------------------------------------------------------------------------------------

    static void bright() {
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
    }

    private static void moving(TileArcaneBoiler b, int l, float time) {
        Tessellator t = Tessellator.instance;
        int level = b.shownLevel & 7;
        boolean low = !b.shownFire && b.shownBanked(), burns = b.shownFire || low; // 2.24.3: low while its tank is full
        boolean magic = (b.shownLevel & 8) != 0 && burns;
        if (low) time *= .35F;
        double pulse = .5 + .5 * Math.sin(time * .09);
        bright();
        if (burns) {
            MachineMesh.bind(magic ? MachineMesh.FIRE_VIOLET : MachineMesh.FIRE);
            MachineMesh.startLight();
            float f = low ? .7F : 1;
            t.setColorOpaque_F(f, f, f);
            int fr = (int) (time / Math.max(1, 3 - level * .6));
            fireFront(-.42, .42, .40, 1.52, .62, fr);
            fireFront(-.42, .42, .36, 1.2, .44, fr + 3);
            flame(-.5, .305, .04, .5, .305, .04, .5, .305, .28, -.5, .305, .28, fr / 2, .6);
            for (int s = -1; s <= 1; s += 2) for (int k = 1; k < l; k++) {
                double m = k == 1 ? 1.62 : k + .5, x = s * 1.135;
                flame(x, CY - .28, m - .34, x, CY - .28, m + .34, x, CY + .28, m + .34, x, CY + .28, m - .34, fr + k * 3, 1);
                x = s * 1.21;
                flame(x, .30, m - .3, x, .30, m + .3, x, .78, m + .3, x, .78, m - .3, fr / 2 + k * 5, .8);
            }
            t.draw();
        }
        // Levels in the glass: water, steam, magic
        MachineMesh.bind(MachineMesh.GLOW);
        double z = l - .5;
        MachineMesh.startLight();
        liquid(-1, z, b.shownWater, 0x3A78F0);
        liquid(0, z, b.shownSteam, 0xE4E4F2);
        liquid(1, z, b.shownCharge, 0xB050FF);
        // Glass pipes of light: on the back's pipe, the columns, and the corner crystals
        float lit = b.shownCharge > 0 ? (float) (.65 + .35 * pulse) : .28F;
        glow(0xB050FF, lit);
        MachineMesh.tube(2, 0, 3.1, 0, 1.14, l - 1.0, .10, .10, 8, false, false);
        glow(0xB050FF, lit);
        for (int s = -1; s <= 1; s += 2) {
            strip(s * 1.425, 1.12, 1.12, 1.82, 1.22);
            crystal(s * 1.28, .72, .30, .10, .42);
        }
        t.draw();
        // Runes
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.02F);
        GL11.glDepthMask(false);
        float on = burns ? (float) (.75 + .25 * pulse) : .45F;
        rune(MachineMesh.RUNE_FLAME, on, 0, l);
        rune(MachineMesh.RUNE_A, on, 1, l);
        rune(MachineMesh.RUNE_B, on, 2, l);
        // Glass
        MachineMesh.bind(MachineMesh.GLASS);
        MachineMesh.startLight();
        t.setColorRGBA_F(1, 1, 1, 1);
        for (int k = -1; k <= 1; k++) glass(k, z);
        t.draw();
        if (magic) circles(l, level, time, (float) pulse, low ? .6F : 1);
        GL11.glDepthMask(true);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glDisable(GL11.GL_BLEND);
    }

    private static void flame(double ax, double ay, double az, double bx, double by, double bz, double cx, double cy, double cz, double dx, double dy,
        double dz, int frame, double wide) {
        double v0 = Math.floorMod(frame, 8) / 8.0, v1 = v0 + 1 / 8.0;
        MachineMesh.q(ax, ay, az, 0, v1, bx, by, bz, wide, v1, cx, cy, cz, wide, v0, dx, dy, dz, 0, v0);
    }

    private static void fireFront(double x0, double x1, double y0, double y1, double z, int frame) {
        // The far one is a whole wall; the near one only its lower flames
        double v0 = Math.floorMod(frame, 8) / 8.0, v1 = v0 + 1 / 8.0;
        if (z > .5) MachineMesh.q(x0, y0, z, 0, v1, x1, y0, z, 1, v1, x1, y1, z, 1, v0, x0, y1, z, 0, v0);
        else for (int i = 0; i < 4; i++) { // logs of flame of different heights
            double a = x0 + (x1 - x0) * i / 4, c = a + (x1 - x0) / 4, h = y0 + (y1 - y0) * (.35 + .3 * Math.abs(Math.sin(frame * .9 + i * 2.1)));
            double lift = (h - y0) / (y1 - y0) / 8;
            MachineMesh.q(a, y0, z, i / 4.0, v1, c, y0, z, (i + 1) / 4.0, v1, c, h, z, (i + 1) / 4.0, v1 - lift, a, h, z, i / 4.0, v1 - lift);
        }
    }

    static void glow(int colour, float bright) {
        MachineMesh.r = (colour >> 16 & 255) / 255F * bright;
        MachineMesh.g = (colour >> 8 & 255) / 255F * bright;
        MachineMesh.b = (colour & 255) / 255F * bright;
    }

    private static void liquid(int t, double z, int percent, int colour) {
        if (percent <= 0) return;
        glow(colour, 1);
        MachineMesh.tube(1, t, 0, z, 3.13, 3.13 + .65 * Math.min(100, percent) / 100, .27, .27, 8, false, true);
    }

    private static void strip(double x, double y0, double z0, double y1, double z1) {
        MachineMesh.shade(0, 1, 0);
        MachineMesh.q(x, y0, z0, .1, 0, x, y0, z1, .9, 0, x, y1, z1, .9, .7, x, y1, z0, .1, .7);
    }

    static void crystal(double x, double y, double z, double a, double h) {
        MachineMesh.tube(1, x, 0, z, y, y + h * .25, a * .5, a, 6, false, false);
        MachineMesh.tube(1, x, 0, z, y + h * .25, y + h * .65, a, a * .9, 6, false, false);
        MachineMesh.tube(1, x, 0, z, y + h * .65, y + h, a * .9, .002, 6, false, false);
    }

    private static void glass(int t, double z) {
        double a = .33, k = a / Math.cos(Math.PI / 8), step = Math.PI / 4;
        for (int i = 0; i < 8; i++) {
            double t0 = step * (i - .5), t1 = step * (i + .5);
            double x0 = t + k * Math.cos(t0), z0 = z + k * Math.sin(t0), x1 = t + k * Math.cos(t1), z1 = z + k * Math.sin(t1);
            MachineMesh.q(x0, 3.14, z0, 0, 1, x1, 3.14, z1, 1, 1, x1, 3.78, z1, 1, 0, x0, 3.78, z0, 0, 0);
        }
    }

    private static void rune(int which, float alpha, int kind, int l) {
        Tessellator t = Tessellator.instance;
        MachineMesh.bind(which);
        MachineMesh.startLight();
        t.setColorRGBA_F(1, 1, 1, alpha);
        if (kind == 0) MachineMesh.q(.33, 1.75, .112, 0, 1, -.33, 1.75, .112, 1, 1, -.33, 2.39, .112, 1, 0, .33, 2.39, .112, 0, 0);
        else for (int s = -1; s <= 1; s += 2) for (int k = 2; k < l; k++) if (k % 2 == kind % 2) {
            double x = s * 1.412;
            MachineMesh.q(x, .44, k - .16, 0, 1, x, .44, k + .16, 1, 1, x, .76, k + .16, 1, 0, x, .76, k - .16, 0, 0);
        }
        t.draw();
    }

    /** Circles of runes turning round the barrel, one more at each level, and one lying over the chimney. */
    private static void circles(int l, int level, float time, float pulse, float strong) {
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
        MachineMesh.bind(MachineMesh.CIRCLE);
        Tessellator t = Tessellator.instance;
        int n = Math.max(1, Math.min(3, level));
        for (int i = 0; i < n; i++) {
            double z = 1.0 + (l - 1.6) * (i + 1) / (n + 1);
            GL11.glPushMatrix();
            GL11.glTranslated(0, CY, z);
            GL11.glRotatef(time * (1.1F + .5F * i) * (i % 2 == 0 ? 1 : -1), 0, 0, 1);
            disc(t, 2.05 + .05 * pulse, (.55F + .3F * pulse) * strong);
            GL11.glPopMatrix();
        }
        GL11.glPushMatrix();
        GL11.glTranslated(0, 5.25, .6);
        GL11.glRotatef(90, 1, 0, 0);
        GL11.glRotatef(time * 1.7F, 0, 0, 1);
        disc(t, .85, .7F * strong);
        GL11.glPopMatrix();
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
    }

    static void disc(Tessellator t, double a, float alpha) {
        MachineMesh.startLight();
        t.setColorRGBA_F(1, 1, 1, alpha);
        MachineMesh.q(-a, -a, 0, 0, 1, a, -a, 0, 1, 1, a, a, 0, 1, 0, -a, a, 0, 0, 0);
        t.draw();
    }

    // ---- an unfinished one ----------------------------------------------------------------------------------------------

    private static final int[] COLOURS = { 0x9A80C8, 0xE8A834, 0xC0C0D8, 0x60D8E8, 0xFFE060 };

    /** Which kind of its blocks an item is, or -1. */
    private static int kind(TileMachine b, ItemStack s) {
        for (int k = 0; k < b.shape().kinds(); k++) if (b.shape().fits(s, k)) return k;
        return -1;
    }

    static void ghosts(TileMachine b, double x, double y, double z) {
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null) return;
        ItemStack held = p.getHeldItem();
        boolean asked = planX == b.xCoord && planY == b.yCoord && planZ == b.zCoord && System.currentTimeMillis() < planUntil;
        boolean holding = held != null && kind(b, held) >= 0;
        if (!asked && !holding) return;
        int l = planX == b.xCoord && planY == b.yCoord && planZ == b.zCoord ? planLength : 5;
        l = Math.max(b.shape().min(), Math.min(b.shape().max(), l));
        Object[] plan = b.look instanceof Object[] ? (Object[]) b.look : null;
        long now = b.getWorldObj()
            .getTotalWorldTime();
        if (plan == null || (Integer) plan[1] != l || Math.abs(now - (Long) plan[2]) > 10) {
            int[][] all = new int[320][];
            int n = b.shape()
                .missing(b.getWorldObj(), b.xCoord, b.yCoord, b.zCoord, b.facing(), l, all);
            b.look = plan = new Object[] { java.util.Arrays.copyOf(all, Math.min(n, all.length)), l, now };
        }
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        bright();
        GL11.glLineWidth(2);
        Tessellator t = Tessellator.instance;
        for (int[] m : (int[][]) plan[0]) {
            int[] o = BoilerShape.offset(b.facing(), m[0], m[1], m[2]);
            boolean now1 = holding && b.shape().fits(held, m[3]);
            int c = COLOURS[Math.min(4, m[3])];
            double a = .08, x0 = o[0] + a, y0 = o[1] + a, z0 = o[2] + a, x1 = o[0] + 1 - a, y1 = o[1] + 1 - a, z1 = o[2] + 1 - a;
            t.startDrawing(GL11.GL_LINES);
            t.setColorRGBA_I(c, now1 ? 255 : 120);
            double[][] e = { { x0, y0, z0, x1, y0, z0 }, { x0, y0, z1, x1, y0, z1 }, { x0, y1, z0, x1, y1, z0 }, { x0, y1, z1, x1, y1, z1 },
                { x0, y0, z0, x0, y1, z0 }, { x1, y0, z0, x1, y1, z0 }, { x0, y0, z1, x0, y1, z1 }, { x1, y0, z1, x1, y1, z1 },
                { x0, y0, z0, x0, y0, z1 }, { x1, y0, z0, x1, y0, z1 }, { x0, y1, z0, x0, y1, z1 }, { x1, y1, z0, x1, y1, z1 } };
            for (double[] q : e) {
                t.addVertex(q[0], q[1], q[2]);
                t.addVertex(q[3], q[4], q[5]);
            }
            t.draw();
        }
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
    }

    // ---- smoke and sparks ----------------------------------------------------------------------------------------------

    static void tick(TileArcaneBoiler b) {
        if (!b.shownFire || b.length() <= 0) return;
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null || p.getDistanceSq(b.xCoord, b.yCoord, b.zCoord) > 48 * 48) return;
        World w = b.getWorldObj();
        Random r = w.rand;
        int level = b.shownLevel & 7;
        boolean magic = (b.shownLevel & 8) != 0;
        if (r.nextInt(level > 0 ? 2 : 4) == 0) at(b, "largesmoke", (r.nextDouble() - .5) * .4, 5.05, .6 + (r.nextDouble() - .5) * .4, 0, .06 + .02 * level, 0);
        if (magic && r.nextInt(3) == 0) at(b, "witchMagic", (r.nextDouble() - .5) * .5, 5.1, .6 + (r.nextDouble() - .5) * .5, 0, .12, 0);
        if (magic && r.nextInt(5 - level) == 0) {
            double a = r.nextDouble() * Math.PI * 2;
            at(b, "witchMagic", Math.cos(a) * 1.5, CY + Math.sin(a) * 1.5, 1 + r.nextDouble() * (b.length() - 1), 0, .02, 0);
        }
        if (r.nextInt(6) == 0) at(b, magic ? "witchMagic" : "flame", (r.nextDouble() - .5) * .7, .45, .2, 0, .015, 0);
        if (b.shownSteam > 90 && r.nextInt(8) == 0) at(b, "cloud", 0, 4.45, b.length() - .5, 0, .08, 0);
    }

    static void at(TileMachine b, String kind, double x, double y, double z, double mx, double my, double mz) {
        double cx = b.xCoord + .5, cz = b.zCoord + .5, dz = z - .5, wx, wz;
        switch (b.facing()) {
            case 3:
                wx = cx - x;
                wz = cz - dz;
                break;
            case 4:
                wx = cx + dz;
                wz = cz - x;
                break;
            case 5:
                wx = cx - dz;
                wz = cz + x;
                break;
            default:
                wx = cx + x;
                wz = cz + dz;
        }
        b.getWorldObj()
            .spawnParticle(kind, wx, b.yCoord - 1 + y, wz, mx, my, mz);
    }
}
