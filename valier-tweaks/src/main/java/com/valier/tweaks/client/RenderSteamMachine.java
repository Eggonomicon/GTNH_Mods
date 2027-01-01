package com.valier.tweaks.client;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.machine.Shape;
import com.valier.tweaks.machine.SteamKind;
import com.valier.tweaks.machine.TileSteamMachine;

/**
 * 2.19.0: the finished steam machines, each drawn whole by its controller. As the Arcane Boiler's: the solid part is a
 * display list for each machine, length and material, made once and shared; so is the part that moves (a hammer, a
 * grinding wheel, a crucible), drawn once for each second block of length. Lights, windows and circles of runes only
 * within 64 blocks.
 */
public class RenderSteamMachine extends TileEntitySpecialRenderer {

    private static final int SOLID = 4, KINDS = SteamKind.ALL.length;
    private static final int[][] BODY = new int[KINDS][Shape.MAX + 1];
    private static final int[] MOVER = new int[KINDS];
    private static final double NEAR = 64 * 64;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        TileSteamMachine b = (TileSteamMachine) te;
        int l = b.length(), f = b.facing();
        double d2 = (x + .5) * (x + .5) + y * y + (z + .5) * (z + .5);
        if (l <= 0) {
            if (d2 < 32 * 32) RenderArcaneBoiler.ghosts(b, x, y, z);
            return;
        }
        if (l > Shape.MAX) return;
        World w = b.getWorldObj();
        SteamKind kind = b.kind();
        int k = kind.ordinal();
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
        RenderArcaneBoiler.light(w, b, l);
        if (BODY[k][l] == 0) BODY[k][l] = compile(kind, l);
        if (MOVER[k] == 0) MOVER[k] = compile(kind, 0);
        int level = b.shownLevel & 7;
        boolean on = b.shownFire, magic = on && (b.shownLevel & 8) != 0;
        float time = (w.getTotalWorldTime() % 24000) + partial, turn = on ? time * (1 + .5F * level) : 0;
        for (int m = 0; m < SOLID; m++) {
            MachineMesh.bind(m);
            GL11.glCallList(BODY[k][l] + m);
            if (m < 3) for (int d = 1; d < l; d += 2) movers(kind, m, d + .5, turn, on);
        }
        if (d2 < NEAR) lights(b, kind, l, time, turn, level, on, magic);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
    }

    // ---- what moves -----------------------------------------------------------------------------------------------------

    /** How far down the hammer (or press) is, 0 to 1: a slow lift, a fast blow. */
    private static double blow(double turn, double z) {
        double t = (turn / 24 + z * .31) % 1;
        return t < .7 ? 1 - t / .7 : t < .8 ? (t - .7) / .1 : 1;
    }

    /** How far the crucibles are tipped, in degrees. */
    private static double tip(double turn, double z, boolean on) {
        return on ? 34 + 14 * Math.sin(turn * .06 + z) : 8;
    }

    private static void movers(SteamKind k, int m, double z, double turn, boolean on) {
        int list = MOVER[k.ordinal()] + m;
        for (int s = -1; s <= 1; s += 2) {
            if (s > 0 && k != SteamKind.FUSER && k != SteamKind.WATER_PUMP) return;
            GL11.glPushMatrix();
            switch (k) {
                case WATER_PUMP:
                    GL11.glTranslated(s * .795, 3.42 + (on ? s * .19 * Math.sin(turn * .27 + z) : -.16), z);
                    break;
                case SQUASHER:
                    GL11.glTranslated(0, 3.02 - (on ? .34 * blow(turn, z) : 0), z);
                    break;
                case MACERATOR:
                    GL11.glTranslated(0, 2.62, z);
                    GL11.glRotated(turn * 5, 1, 0, 0);
                    break;
                case WASHER:
                    GL11.glTranslated(0, 3.02, z);
                    GL11.glRotated(turn * 6, 0, 1, 0);
                    break;
                case SEPARATOR:
                    GL11.glTranslated(0, 2.9, z);
                    GL11.glRotated(turn * 17, 0, 1, 0);
                    break;
                case HAMMER:
                    GL11.glTranslated(0, 2.28 - (on ? .62 * blow(turn, z) : 0), z);
                    break;
                case FUSER:
                    GL11.glTranslated(s * 1.0, 2.35, z);
                    GL11.glRotated(s * tip(turn, z, on), 0, 0, 1);
                    break;
                case MIXER:
                    GL11.glTranslated(0, 2.35 + (on ? .1 * Math.sin(turn * .07 + z) : 0), z);
                    GL11.glRotated(turn * 3, 0, 1, 0);
                    break;
                default:
                    GL11.glPopMatrix();
                    return;
            }
            GL11.glCallList(list);
            GL11.glPopMatrix();
        }
    }

    /** One hammer, wheel, crucible... round its own middle, in one material. */
    private static void mover(SteamKind k, int m) {
        boolean brick = m == MachineMesh.BRICK, brass = m == MachineMesh.BRASS, metal = m == MachineMesh.STAVES;
        switch (k) {
            case WATER_PUMP: // two opposing lift pistons per spring chamber
                if (metal) MachineMesh.tube(1, 0, 0, 0, -.62, .01, .08, .08, 8, false, false);
                if (brass) {
                    MachineMesh.tube(1, 0, 0, 0, 0, .115, .245, .215, 8, true, true);
                    MachineMesh.tube(1, 0, 0, 0, .115, .18, .12, .085, 8, false, true);
                }
                return;
            case SQUASHER: // a press: a rod with a crosshead
                if (metal) MachineMesh.tube(1, 0, 0, 0, -.5, .62, .13, .13, 8, false, true);
                if (brass) {
                    MachineMesh.tube(1, 0, 0, 0, .5, .72, .3, .26, 8, true, true);
                    MachineMesh.tube(1, 0, 0, 0, .28, .36, .19, .19, 8, true, true);
                }
                return;
            case MACERATOR: // a toothed wheel lying across
                if (metal) {
                    MachineMesh.tube(0, 0, 0, 0, -.72, .72, .42, .42, 10, false, true);
                    for (int i = 0; i < 10; i++) for (int c = -2; c <= 2; c++) tooth(c * .28, (i + (c & 1) * .5) * Math.PI / 5);
                }
                if (brass) for (int s = -1; s <= 1; s += 2) MachineMesh.tube(0, 0, 0, 0, s < 0 ? -.92 : .72, s < 0 ? -.72 : .92, .5, .5, 10, true, true);
                return;
            case WASHER: // paddles
                if (brass) {
                    MachineMesh.tube(1, 0, 0, 0, -.2, .72, .05, .05, 6, false, true);
                    MachineMesh.box(-.27, .0, -.03, .27, .42, .03);
                    MachineMesh.box(-.03, .0, -.27, .03, .42, .27);
                }
                return;
            case SEPARATOR: // a drum
                if (metal) MachineMesh.tube(1, 0, 0, 0, .0, .8, .4, .4, 8, false, true);
                if (brass) {
                    for (double h : new double[] { .02, .38, .74 }) MachineMesh.tube(1, 0, 0, 0, h, h + .09, .45, .45, 8, true, true);
                    MachineMesh.tube(1, 0, 0, 0, .8, 1.05, .09, .09, 6, true, true);
                    for (int s = -1; s <= 1; s += 2) MachineMesh.box(s * .43 - .05, .1, -.06, s * .43 + .05, .72, .06);
                }
                return;
            case HAMMER: // its head, and the rod it hangs on
                if (metal) MachineMesh.box(-.5, -.2, -.32, .5, .24, .32);
                if (brass) {
                    for (int s = -1; s <= 1; s += 2) MachineMesh.bar(s * .5 - .08, -.26, -.38, s * .5 + .08, .3, .38);
                    MachineMesh.box(-.12, .24, -.12, .12, 1.1, .12);
                    MachineMesh.bar(-.22, .24, -.2, .22, .34, .2);
                }
                return;
            case FUSER: // a crucible, tipped by its middle
                if (metal) {
                    MachineMesh.tube(1, 0, 0, 0, -.42, .3, .3, .46, 8, false, false);
                    MachineMesh.tube(1, 0, 0, 0, -.42, -.41, .3, .3, 8, false, true);
                }
                if (brass) {
                    MachineMesh.tube(1, 0, 0, 0, .24, .36, .5, .5, 8, true, false);
                    MachineMesh.tube(1, 0, 0, 0, -.2, -.1, .39, .41, 8, true, false);
                    MachineMesh.tube(2, 0, 0, 0, -.62, -.44, .1, .1, 8, true, true);
                    MachineMesh.tube(2, 0, 0, 0, .44, .62, .1, .1, 8, true, true);
                }
                return;
            case MIXER: // 2.30.0: a closed wheel on a stirring rod, which hangs from its beam; its blades reach into the brew
                if (brass) {
                    wheel(-.07, .09, .7, .88, 16);
                    MachineMesh.box(-.72, -.03, -.055, .72, .05, .055);
                    MachineMesh.box(-.055, -.03, -.72, .055, .05, .72);
                    MachineMesh.tube(1, 0, 0, 0, -.1, .13, .17, .17, 8, true, true);
                    MachineMesh.tube(1, 0, 0, 0, -1.2, .48, .065, .065, 6, true, true);
                }
                if (metal) {
                    MachineMesh.box(-.5, -1.2, -.04, .5, -.84, .04);
                    MachineMesh.box(-.04, -1.2, -.5, .04, -.84, .5);
                }
                return;
            default:
                if (brick) return;
        }
    }

    /** A flat ring, closed on every side. */
    private static void wheel(double y0, double y1, double in, double out, int n) {
        for (int i = 0; i < n; i++) {
            double a0 = 2 * Math.PI * i / n, a1 = 2 * Math.PI * (i + 1) / n, c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            double u0 = a0 * out, u1 = a1 * out, mc = Math.cos((a0 + a1) / 2), ms = Math.sin((a0 + a1) / 2);
            MachineMesh.shade(mc, 0, ms);
            MachineMesh.q(out * c0, y0, out * s0, u0, 1, out * c1, y0, out * s1, u1, 1, out * c1, y1, out * s1, u1, 0, out * c0, y1, out * s0, u0, 0);
            MachineMesh.shade(-mc, 0, -ms);
            MachineMesh.q(in * c0, y0, in * s0, u0, 1, in * c1, y0, in * s1, u1, 1, in * c1, y1, in * s1, u1, 0, in * c0, y1, in * s0, u0, 0);
            for (int e = -1; e <= 1; e += 2) {
                double y = e < 0 ? y0 : y1;
                MachineMesh.shade(0, e, 0);
                MachineMesh.q(in * c0, y, in * s0, u0, .2, in * c1, y, in * s1, u1, .2, out * c1, y, out * s1, u1, .6, out * c0, y, out * s0, u0, .6);
            }
        }
    }

    private static void tooth(double x, double a) {
        double c = Math.cos(a), s = Math.sin(a), r0 = .4, r1 = .58, w = .13;
        MachineMesh.shade(0, .4, .6);
        for (int e = -1; e <= 1; e += 2) MachineMesh.q(x + e * .1, r0 * c - w * s, r0 * s + w * c, 0, 1, x + e * .1, r0 * c + w * s, r0 * s - w * c, .3, 1, x, r1 * c, r1 * s,
            .15, .5, x, r1 * c, r1 * s, .15, .5);
        MachineMesh.shade(0, 1, 0);
        for (int e = -1; e <= 1; e += 2) MachineMesh.q(x - .1, r0 * c + e * w * s, r0 * s - e * w * c, 0, 1, x + .1, r0 * c + e * w * s, r0 * s - e * w * c, .3, 1, x, r1 * c, r1 * s,
            .15, .5, x, r1 * c, r1 * s, .15, .5);
    }

    // ---- the solid part -----------------------------------------------------------------------------------------------

    /** l 0: the part that moves. */
    private static int compile(SteamKind k, int l) {
        int base = GLAllocation.generateDisplayLists(SOLID);
        for (int m = 0; m < SOLID; m++) {
            GL11.glNewList(base + m, GL11.GL_COMPILE);
            MachineMesh.start();
            if (l == 0) mover(k, m);
            else if (m == MachineMesh.BRICK) brick(k, l);
            else if (m == MachineMesh.BRASS) brass(k, l);
            else if (m == MachineMesh.STAVES) metal(k, l);
            else panels(k, l);
            MachineMesh.end();
            GL11.glEndList();
        }
        return base;
    }

    private static void box(double x0, double y0, double z0, double x1, double y1, double z1) {
        MachineMesh.box(x0, y0, z0, x1, y1, z1);
    }

    private static void boxes(double x0, double y0, double z0, double x1, double y1, double z1) {
        box(x0, y0, z0, x1, y1, z1);
        box(-x1, y0, z0, -x0, y1, z1);
    }

    private static void bar(double x0, double y0, double z0, double x1, double y1, double z1) {
        MachineMesh.bar(x0, y0, z0, x1, y1, z1);
    }

    private static void bars(double x0, double y0, double z0, double x1, double y1, double z1) {
        bar(x0, y0, z0, x1, y1, z1);
        bar(-x1, y0, z0, -x0, y1, z1);
    }

    /** Low and open on top: hammer, fuser and mixer. The others are houses with windows. */
    private static boolean open(SteamKind k) {
        return k == SteamKind.HAMMER || k == SteamKind.FUSER || k == SteamKind.MIXER;
    }

    /** The height of its walls' top. */
    private static double top(SteamKind k) {
        return k == SteamKind.HAMMER ? .95 : k == SteamKind.FUSER ? 1.15 : k == SteamKind.MIXER ? 1.55 : 2.5;
    }

    private static void brick(SteamKind k, int l) {
        double top = top(k);
        box(-1.5, 0, 0, 1.5, .22, l); // the foot
        box(-1.4, .22, .1, 1.4, .5, l - .1);
        // The front house, with the rune panel
        double h = open(k) ? 2.1 : 2.62;
        boxes(.56, .22, .02, 1.46, h - .3, .8);
        box(-1.2, h - .3, .06, 1.2, h, .78);
        if (k == SteamKind.FURNACE) {
            box(-.56, 1.72, .04, .56, h - .3, .8);
            box(-.56, .22, .04, .56, .4, .8);
            box(-.56, .4, .74, .56, 1.72, .8);
        } else box(-.56, .22, .1, .56, h - .3, .8);
        boxes(1.06, 0, -.06 + .06, 1.5, .62, .5); // corner feet
        boxes(1.06, 0, l - .5, 1.5, .62, l);
        // The back wall
        box(-1.44, .22, l - .7, 1.44, open(k) ? 1.5 : 2.4, l - .04);
        if (!open(k)) {
            box(-1.3, .5, .7, 1.3, .95, l - .6);
            box(-1.36, 2.05, .7, 1.36, top, l - .1);
            box(-1.14, top, .3, 1.14, top + .24, l - .3);
            for (int d = 1; d < l; d++) boxes(1.0, .5, d - .15 + (d == 1 ? .1 : 0), 1.42, 2.05, d + .15 + (d == 1 ? .1 : 0));
            if (k == SteamKind.FURNACE) { // a stepped dome, and chimneys on it
                box(-.9, top + .24, .45, .9, top + .5, l - .45);
                box(-.6, top + .5, .65, .6, top + .72, l - .65);
                for (int d = 1; d < l; d += 2) MachineMesh.tube(1, 0, 0, d + .5, top + .7, 3.95, .27, .24, 8, false, false);
            }
            return;
        }
        // Open ones: low walls round a bed, or a basin
        if (k == SteamKind.MIXER) {
            boxes(1.0, .5, .7, 1.4, top, l - .6);
            box(-1.1, .4, .7, 1.1, .7, l - .6);
        } else box(-1.34, .5, .7, 1.34, top, l - .6);
        for (int d = 1; d < l; d++) boxes(1.02, .5, d - .16 + (d == 1 ? .1 : 0), 1.46, top + .12, d + .16 + (d == 1 ? .1 : 0));
        if (k == SteamKind.HAMMER) { // arches the hammers hang from
            for (int d = 1; d < l; d += 2) {
                boxes(1.0, top, d + .22, 1.44, 2.9, d + .78);
                boxes(.62, 2.9, d + .24, 1.34, 3.2, d + .76);
                box(-1.0, 3.12, d + .26, 1.0, 3.4, d + .74);
                box(-.5, top, d + .2, .5, top + .14, d + .8);
            }
        } else if (k == SteamKind.FUSER) for (int d = 1; d < l; d += 2) for (int e = 0; e < 2; e++)
            boxes(.86, top, d + (e == 0 ? -.2 : .98), 1.2, 2.2, d + (e == 0 ? .02 : 1.2));
    }

    private static void metal(SteamKind k, int l) {
        double top = top(k);
        if (!open(k)) {
            box(-1.16, .95, .7, 1.16, 2.05, l - .6); // behind the windows
            if (k == SteamKind.SQUASHER) for (int d = 1; d < l - 1; d++) boxes(1.16, 1.0, d + .2, 1.33, 2.0, d + .8);
        }
        if (k == SteamKind.HAMMER) for (int d = 1; d < l; d += 2) { // anvils
            double z = d + .5;
            box(-.36, top + .14, z - .2, .36, top + .34, z + .2);
            box(-.2, top + .34, z - .13, .2, top + .5, z + .13);
            box(-.52, top + .5, z - .24, .52, top + .72, z + .24);
        }
        if (k == SteamKind.FUSER) for (int d = 1; d < l; d += 2) { // bowls
            MachineMesh.tube(1, 0, 0, d + .5, top, top + .4, .34, .56, 8, false, false);
        }
    }

    private static void brass(SteamKind k, int l) {
        double top = top(k), h = open(k) ? 2.1 : 2.62;
        // The front's frame and corners
        if (k == SteamKind.FURNACE) frameFront(-.5, .42, .5, 1.62, .1, .02);
        else frameFront(-.46, .92, .46, 1.84, .09, .02);
        bar(-1.26, h - .34, 0, 1.26, h - .22, .84);
        bar(-1.26, h - .02, .02, 1.26, h + .08, .82);
        bars(1.02, .56, -.02, 1.5, .68, .54);
        bars(1.02, .56, l - .54, 1.5, .68, l + .02);
        bars(.66, .3, -.01, .78, h - .34, .06);
        bars(1.3, .68, -.01, 1.42, h - .34, .06);
        bar(-1.5, .2, -.02, 1.5, .28, .02);
        // The back
        bar(-1.48, open(k) ? 1.46 : 2.34, l - .74, 1.48, open(k) ? 1.58 : 2.46, l);
        frameBack(-.46, .8, .46, 1.38, .08, l);
        // Hoops between the slices
        for (int d = 1; d < l; d++) {
            double z = d + (d == 1 ? .1 : 0);
            bars(1.4, .3, z - .09, 1.47, open(k) ? top + .1 : 2.1, z + .09);
            if (open(k)) bars(1.0, top + .1, z - .2, 1.5, top + .2, z + .2);
            else {
                bar(-1.4, 2.08, z - .11, 1.4, 2.18, z + .11);
                bars(1.08, 2.08, z - .1, 1.42, top + .04, z + .1);
                bar(-1.2, top, z - .1, 1.2, top + .3, z + .1);
            }
        }
        bars(1.36, .46, .8, 1.44, .54, l - .7);
        if (!open(k)) {
            bars(1.3, .92, .8, 1.38, 1.0, l - .7);
            bars(1.3, 2.0, .8, 1.38, 2.08, l - .7);
        }
        for (int d = 1; d < l; d += 2) {
            double z = d + .5;
            switch (k) {
                case SQUASHER:
                    MachineMesh.tube(1, 0, 0, z, 2.7, 2.98, .42, .36, 8, true, true);
                    for (int s = -1; s <= 1; s += 2) MachineMesh.tube(1, s * .82, 0, z, 2.7, 2.86, .22, .2, 8, true, true);
                    break;
                case MACERATOR:
                    boxes(.88, 2.4, z - .16, 1.06, 2.84, z + .16);
                    bar(-.86, 2.68, z - .72, .86, 2.86, z - .6);
                    bar(-.86, 2.68, z + .6, .86, 2.86, z + .72);
                    break;
                case WATER_PUMP:
                    for (int s = -1; s <= 1; s += 2) {
                        double x = .795 * s;
                        MachineMesh.tube(1, x, 0, z, 2.71, 2.84, .315, .25, 8, true, true);
                        MachineMesh.tube(1, x, 0, z, 2.84, 3.08, .195, .195, 8, false, true);
                        MachineMesh.tube(1, x, 0, z, 3.01, 3.105, .24, .24, 8, true, true);
                        MachineMesh.tube(0, 0, 2.91, z, s < 0 ? -.71 : .29, s < 0 ? -.29 : .71, .085, .085, 8, false, false);
                        bar(s * .31 - .035, 2.85, z - .035, s * .31 + .035, 3.74, z + .035);
                    }
                    MachineMesh.tube(1, 0, 0, z, 2.72, 2.94, .47, .365, 10, true, true);
                    MachineMesh.tube(1, 0, 0, z, 3.72, 3.86, .375, .285, 10, true, true);
                    MachineMesh.tube(1, 0, 0, z, 3.86, 3.96, .17, .115, 8, false, true);
                    break;
                case WASHER:
                    MachineMesh.tube(1, 0, 0, z, 2.7, 2.9, .5, .46, 8, true, true);
                    MachineMesh.tube(1, 0, 0, z, 3.66, 3.8, .46, .4, 8, true, true);
                    MachineMesh.tube(1, 0, 0, z, 3.8, 3.98, .14, .1, 8, true, true);
                    bars(.5, 2.74, z - .08, 1.3, 2.88, z + .08);
                    break;
                case SEPARATOR:
                    MachineMesh.tube(1, 0, 0, z, 2.7, 2.88, .56, .5, 8, true, true);
                    break;
                case HAMMER:
                    bars(.98, 2.78, d + .18, 1.48, 2.92, d + .82);
                    bars(1.42, 1.1, z - .1, 1.48, 2.78, z + .1);
                    bar(-.3, 3.06, d + .2, .3, 3.46, d + .8);
                    break;
                case FUSER:
                    MachineMesh.tube(1, 0, 0, z, 1.5, 1.6, .6, .6, 8, true, false);
                    MachineMesh.tube(1, 0, 0, z, 1.13, 1.24, .42, .42, 8, true, true);
                    for (int e = 0; e < 2; e++) bars(.82, 2.2, d + (e == 0 ? -.24 : .94), 1.24, 2.34, d + (e == 0 ? .06 : 1.24));
                    // A brass ring over the bowl, on chains
                    MachineMesh.tube(1, 0, 0, z, 3.2, 3.34, .55, .55, 8, true, false);
                    MachineMesh.tube(1, 0, 0, z, 3.2, 3.34, .43, .43, 8, true, false);
                    for (int c = 0; c < 4; c++) {
                        double cx = (c & 1) == 0 ? -.35 : .35, cz = z + (c < 2 ? -.35 : .35);
                        box(cx - .02, 1.6, cz - .02, cx + .02, 3.2, cz + .02);
                    }
                    break;
                case FURNACE:
                    MachineMesh.tube(1, 0, 0, z, 3.2, 3.32, .36, .36, 8, true, true);
                    MachineMesh.tube(1, 0, 0, z, 3.86, 4.02, .31, .36, 8, true, false);
                    break;
                default:
                    break;
            }
        }
        if (k == SteamKind.MIXER) {
            bars(.96, top - .04, .8, 1.06, top + .08, l - .7);
            for (int d = 1; d <= l; d += Math.max(1, l - 1)) { // posts with crystals at the corners
                double z = d == 1 ? .4 : l - .35;
                if (d > 1) bars(1.06, 1.5, z - .1, 1.26, 2.1, z + .1); // at the back the wall is lower
                bars(1.0, 2.1, z - .16, 1.32, 2.24, z + .16);
            }
            for (int d = 1; d < l; d += 2) { // what the stirring rods hang from
                double z = d + .5;
                bars(1.1, top, z - .09, 1.28, 2.62, z + .09);
                bars(1.04, top, z - .15, 1.34, top + .14, z + .15);
                bar(-1.28, 2.62, z - .09, 1.28, 2.8, z + .09);
                MachineMesh.tube(1, 0, 0, z, 2.56, 2.9, .17, .17, 8, true, true);
            }
        }
    }

    private static void frameFront(double x0, double y0, double x1, double y1, double w, double z) {
        bar(x0 - w, y0 - w, z - .02, x1 + w, y0, z + .1);
        bar(x0 - w, y1, z - .02, x1 + w, y1 + w, z + .1);
        bar(x0 - w, y0, z - .02, x0, y1, z + .1);
        bar(x1, y0, z - .02, x1 + w, y1, z + .1);
    }

    private static void frameBack(double x0, double y0, double x1, double y1, double w, int l) {
        bar(x0 - w, y0 - w, l - .08, x1 + w, y0, l + .02);
        bar(x0 - w, y1, l - .08, x1 + w, y1 + w, l + .02);
        bar(x0 - w, y0, l - .08, x0, y1, l + .02);
        bar(x1, y0, l - .08, x1 + w, y1, l + .02);
    }

    private static void panels(SteamKind k, int l) {
        MachineMesh.colour(0x5A4A70);
        if (k == SteamKind.FURNACE) MachineMesh.front(-.34, 1.8, .34, 2.24, .02);
        else MachineMesh.front(-.46, .92, .46, 1.84, .08);
        MachineMesh.colour(0x201828);
        for (int s = -1; s <= 1; s += 2) {
            for (int d = 1; d < l - 1; d++) if (!open(k) && k != SteamKind.SQUASHER || k == SteamKind.MIXER)
                window(s, d, k == SteamKind.MIXER ? .68 : 1.0, k == SteamKind.MIXER ? 1.36 : 2.0, k == SteamKind.MIXER ? 1.404 : 1.18);
        }
        if (k == SteamKind.FURNACE) MachineMesh.front(-.5, .4, .5, 1.72, .73);
        MachineMesh.q(-.46, .8, l - .03, .4, .4, .46, .8, l - .03, .6, .4, .46, 1.38, l - .03, .6, .6, -.46, 1.38, l - .03, .4, .6);
    }

    private static void window(int s, int d, double y0, double y1, double x) {
        MachineMesh.q(s * x, y0, d + .2, .4, .4, s * x, y0, d + .8, .6, .4, s * x, y1, d + .8, .6, .6, s * x, y1, d + .2, .4, .6);
    }

    // ---- light ----------------------------------------------------------------------------------------------------------

    private static void side(int s, double x, double y0, double z0, double y1, double z1) {
        MachineMesh.shade(0, 1, 0);
        MachineMesh.q(s * x, y0, z0, .15, 0, s * x, y0, z1, .85, 0, s * x, y1, z1, .85, y1 - y0, s * x, y1, z0, .15, y1 - y0);
    }

    private static void flat(double x0, double z0, double x1, double z1, double y, double move) {
        MachineMesh.shade(0, 1, 0);
        MachineMesh.q(x0, y, z0, .2, z0 + move, x1, y, z0, .8, z0 + move, x1, y, z1, .8, z1 + move, x0, y, z1, .2, z1 + move);
    }

    private static void lights(TileSteamMachine b, SteamKind k, int l, float time, float turn, int level, boolean on, boolean magic) {
        Tessellator t = Tessellator.instance;
        double pulse = .5 + .5 * Math.sin(time * .09);
        float lit = on ? (float) (.75 + .25 * pulse) : .3F, spell = b.shownCharge > 0 ? (float) (.65 + .35 * pulse) : .5F;
        double top = top(k);
        RenderArcaneBoiler.bright();
        // Things of light: windows, crystals, molten metal, water
        MachineMesh.bind(MachineMesh.GLOW);
        MachineMesh.startLight();
        for (int s = -1; s <= 1; s += 2) {
            // Crystals on the front corners
            RenderArcaneBoiler.glow(0xB050FF, spell);
            RenderArcaneBoiler.crystal(s * 1.28, .68, .24, .11, .46);
            RenderArcaneBoiler.crystal(s * 1.28, .68, l - .24, .09, .34);
            if (k == SteamKind.MIXER) {
                RenderArcaneBoiler.crystal(s * 1.16, 2.24, .4, .12, .5);
                RenderArcaneBoiler.crystal(s * 1.16, 2.24, l - .35, .1, .4);
            }
            for (int d = 1; d < l - 1; d++) {
                double wave = .5 + .5 * Math.sin(time * .11 + d * 1.7);
                if (k == SteamKind.SQUASHER) {
                    RenderArcaneBoiler.glow(k.colour, lit * (float) (.7 + .3 * wave));
                    side(s, 1.34, 1.06, d + .44, 1.94, d + .56);
                } else if (k == SteamKind.MACERATOR) {
                    RenderArcaneBoiler.glow(k.colour, lit * (float) (.7 + .3 * wave));
                    for (int c = 0; c < 3; c++) RenderArcaneBoiler.crystal(s * 1.24, 1.0, d + .3 + .2 * c, .09, c == 1 ? .92 : .6);
                } else if (k == SteamKind.WATER_PUMP) {
                    double lift = on ? .12 * Math.sin(turn * .27 + d + .5) : -.13;
                    RenderArcaneBoiler.glow(0x126998, on ? .8F : .36F);
                    side(s, 1.205, 1.02, d + .22, 1.5 + lift, d + .78);
                    RenderArcaneBoiler.glow(magic ? 0xC885FF : 0x75EAFF, lit);
                    side(s, 1.211, 1.5 + lift, d + .22, 1.56 + lift, d + .78);
                    if (on) for (int i = 0; i < 3; i++) {
                        double y = 1.08 + (turn * .024 + .26 * i + .21 * d) % .72;
                        double a = d + .3 + i * .16;
                        side(s, 1.218, y, a, y + .075, a + .055);
                    }
                } else if (k == SteamKind.WASHER) {
                    RenderArcaneBoiler.glow(0x2A78E8, on ? 1 : .5F);
                    side(s, 1.2, 1.0, d + .2, 1.72 + .1 * wave, d + .8);
                    RenderArcaneBoiler.glow(0xB8E8FF, on ? 1 : .5F);
                    side(s, 1.21, 1.70 + .1 * wave, d + .2, 1.75 + .1 * wave, d + .8);
                    double up = (turn * .02 + d * .37) % 1;
                    side(s, 1.215, 1.04 + .6 * up, d + .34, 1.1 + .6 * up, d + .4);
                    side(s, 1.215, 1.04 + .6 * ((up + .45) % 1), d + .6, 1.12 + .6 * ((up + .45) % 1), d + .68);
                } else if (k == SteamKind.SEPARATOR) {
                    RenderArcaneBoiler.glow(0x4A1A90, on ? .8F : .4F);
                    side(s, 1.19, 1.0, d + .2, 2.0, d + .8);
                } else if (k == SteamKind.MIXER) {
                    RenderArcaneBoiler.glow(0x38A0F0, on ? 1 : .5F);
                    side(s, 1.41, .72, d + .24, 1.2 + .06 * wave, d + .76);
                } else if (k == SteamKind.HAMMER || k == SteamKind.FUSER) {
                    RenderArcaneBoiler.glow(k.colour, lit);
                    side(s, 1.345, .6, d + .3, top - .12, d + .7);
                }
            }
        }
        for (int d = 1; d < l; d += 2) {
            double z = d + .5;
            if (k == SteamKind.WATER_PUMP) {
                RenderArcaneBoiler.glow(0x146792, on ? .95F : .48F);
                MachineMesh.tube(1, 0, 0, z, 2.925, 3.74, .235, .235, 10, false, false);
                RenderArcaneBoiler.glow(magic ? 0xDB92FF : 0x88F7FF, lit);
                double lift = on ? (turn * .032 + .1 * d) % .665 : 0;
                MachineMesh.tube(1, 0, 0, z, 2.95 + lift, 3.035 + lift, .27, .27, 10, true, true);
                if (magic) for (int i = 0; i < 3; i++) {
                    double a = time * .16 + i * 2.094 + d;
                    RenderArcaneBoiler.crystal(.44 * Math.cos(a), 3.44 + .13 * Math.sin(2 * a), z + .44 * Math.sin(a), .045, .12);
                }
            }
            if (k == SteamKind.SQUASHER) {
                RenderArcaneBoiler.glow(0xB050FF, spell);
                for (int s = -1; s <= 1; s += 2) RenderArcaneBoiler.crystal(s * .82, 2.86, z, .14, .5);
            } else if (k == SteamKind.WASHER) {
                RenderArcaneBoiler.glow(0x3A90F0, on ? 1 : .55F);
                MachineMesh.tube(1, 0, 0, z, 2.9, 3.3 + .04 * Math.sin(time * .15), .38, .38, 8, false, true);
            } else if (k == SteamKind.HAMMER) {
                double hot = on ? .55 + .45 * Math.pow(blow(turn, z), 3) : 0;
                if (on) {
                    RenderArcaneBoiler.glow(magic ? 0xE090FF : 0xFFA040, (float) hot);
                    MachineMesh.box(-.26, top + .72, z - .14, .26, top + .84, z + .14); // the work
                }
                RenderArcaneBoiler.glow(0xC070FF, spell);
                double y = 2.28 - (on ? .62 * blow(turn, z) : 0);
                for (int e = -1; e <= 1; e += 2) MachineMesh.q(-.36, y - .1, z + e * .325, .1, 0, .36, y - .1, z + e * .325, .9, 0, .36, y + .14, z + e * .325, .9, .3, -.36, y + .14, z + e * .325,
                    .1, .3);
            } else if (k == SteamKind.FUSER) {
                RenderArcaneBoiler.glow(on ? 0xFFA028 : 0x803010, on ? (float) (.85 + .15 * pulse) : .6F);
                MachineMesh.tube(1, 0, 0, z, 1.42, 1.45, .46, .46, 8, false, true);
                for (int s = -1; s <= 1; s += 2) {
                    double a = Math.toRadians(tip(turn, z, on)), ox = Math.sin(a) * .2, oy = Math.cos(a) * .2;
                    double lx = s * (1.0 - ox - Math.cos(a) * .44), ly = 2.35 + oy - Math.sin(a) * .44; // the lip
                    double hx = s * (1.0 - ox + Math.cos(a) * .4), hy = 2.35 + oy + Math.sin(a) * .4;
                    MachineMesh.q(lx, ly, z - .32, .2, 0, lx, ly, z + .32, .8, 0, hx, hy, z + .32, .8, .8, hx, hy, z - .32, .2, .8);
                    if (!on) continue;
                    double ex = s * .22, run = turn * .06; // the stream
                    MachineMesh.q(lx, ly + .02, z - .09, .3, run, lx, ly + .02, z + .09, .7, run, ex, 1.44, z + .07, .7, run + 1, ex, 1.44, z - .07, .3, run + 1);
                    MachineMesh.q(lx, ly + .02, z, .3, run, lx - s * .12, ly - .02, z, .7, run, ex - s * .1, 1.44, z, .7, run + 1, ex, 1.44, z, .3, run + 1);
                }
            }
        }
        if (k == SteamKind.MIXER) {
            RenderArcaneBoiler.glow(0x9A30D8, on ? (float) (.8 + .2 * pulse) : .5F);
            flat(-1.02, .78, 1.02, l - .66, 1.36, on ? turn * .01 : 0);
        }
        t.draw();
        if (k == SteamKind.FURNACE && on) fires(l, time, level, magic);
        // Runes, swirls and glass
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.02F);
        GL11.glDepthMask(false);
        MachineMesh.bind(MachineMesh.RUNES + k.ordinal());
        MachineMesh.startLight();
        t.setColorRGBA_F(1, 1, 1, on ? (float) (.8 + .2 * pulse) : .5F);
        if (k == SteamKind.FURNACE) MachineMesh.q(.2, 1.82, .01, 0, 1, -.2, 1.82, .01, 1, 1, -.2, 2.22, .01, 1, 0, .2, 2.22, .01, 0, 0);
        else MachineMesh.q(.4, .98, .07, 0, 1, -.4, .98, .07, 1, 1, -.4, 1.78, .07, 1, 0, .4, 1.78, .07, 0, 0);
        MachineMesh.q(-.28, .81, l - .02, 0, 1, .28, .81, l - .02, 1, 1, .28, 1.37, l - .02, 1, 0, -.28, 1.37, l - .02, 0, 0);
        t.draw();
        if (k == SteamKind.SEPARATOR || k == SteamKind.MIXER) {
            MachineMesh.bind(MachineMesh.SWIRL);
            if (k == SteamKind.SEPARATOR) for (int s = -1; s <= 1; s += 2) for (int d = 1; d < l - 1; d++) spin(t, s * 1.2, 1.5, d + .5, 1, turn * 9 + d * 40, .34, on ? 1 : .45F);
            else for (int d = 1; d < l; d += 2) spin(t, 0, 1.38, d + .5, 0, -turn * 5, .95, on ? 1 : .45F);
        }
        MachineMesh.bind(MachineMesh.GLASS);
        MachineMesh.startLight();
        t.setColorRGBA_F(1, 1, 1, 1);
        if (k == SteamKind.WASHER) for (int d = 1; d < l; d += 2) for (int i = 0; i < 8; i++) {
            double a0 = Math.PI / 4 * (i - .5), a1 = a0 + Math.PI / 4, r = .46, z = d + .5;
            MachineMesh.q(r * Math.cos(a0), 2.9, z + r * Math.sin(a0), 0, 1, r * Math.cos(a1), 2.9, z + r * Math.sin(a1), 1, 1, r * Math.cos(a1), 3.66, z + r * Math.sin(a1), 1, 0,
                r * Math.cos(a0), 3.66, z + r * Math.sin(a0), 0, 0);
        }
        if (!open(k) && k != SteamKind.SQUASHER && k != SteamKind.FURNACE) for (int s = -1; s <= 1; s += 2) for (int d = 1; d < l - 1; d++)
            MachineMesh.q(s * 1.35, 1, d + .2, 0, 1, s * 1.35, 1, d + .8, 1, 1, s * 1.35, 2, d + .8, 1, 0, s * 1.35, 2, d + .2, 0, 0);
        t.draw();
        if (magic) { // circles of runes over it, more of them at each level
            OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
            MachineMesh.bind(MachineMesh.CIRCLE);
            double y = k == SteamKind.HAMMER ? 3.6 : k == SteamKind.FUSER ? 3.5 : k == SteamKind.MIXER ? 3.0 : 4.15;
            for (int d = 1; d < l; d += 2) for (int n = 0; n < Math.min(3, level); n++)
                spin(t, 0, y + .22 * n, d + .5, 0, time * (1.4F + n) * (n % 2 == 0 ? 1 : -1), .95 - .22 * n, (float) (.6 + .3 * pulse));
            for (int n = 0; n < Math.min(3, level); n++) { // and standing round its body, as on the boiler
                GL11.glPushMatrix();
                GL11.glTranslated(0, 1.5, .5 + (l - 1) * (n + 1.0) / (Math.min(3, level) + 1));
                GL11.glRotated(time * (1.1 + .5 * n) * (n % 2 == 0 ? 1 : -1), 0, 0, 1);
                RenderArcaneBoiler.disc(t, 2.4 + .05 * pulse, (float) (.6 + .3 * pulse));
                GL11.glPopMatrix();
            }
        }
        GL11.glDepthMask(true);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1F);
        GL11.glDisable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
    }

    /** A turning picture, lying flat (way 0) or facing a side (way 1). */
    private static void spin(Tessellator t, double x, double y, double z, int way, double angle, double size, float alpha) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotated(90, way == 0 ? 1 : 0, way == 0 ? 0 : 1, 0);
        GL11.glRotated(angle, 0, 0, 1);
        RenderArcaneBoiler.disc(t, size, alpha);
        GL11.glPopMatrix();
    }

    private static void fires(int l, float time, int level, boolean magic) {
        Tessellator t = Tessellator.instance;
        MachineMesh.bind(magic ? MachineMesh.FIRE_VIOLET : MachineMesh.FIRE);
        int fr = (int) (time / Math.max(1, 3 - level * .6));
        MachineMesh.startLight();
        t.setColorOpaque_F(1, 1, 1);
        double v0 = (fr & 7) / 8.0, v1 = v0 + 1 / 8.0, u0 = ((fr + 3) & 7) / 8.0, u1 = u0 + 1 / 8.0;
        MachineMesh.q(-.5, .4, .7, 0, v1, .5, .4, .7, 1, v1, .5, 1.7, .7, 1, v0, -.5, 1.7, .7, 0, v0);
        MachineMesh.q(-.5, .4, .4, 0, u1, .5, .4, .4, 1, u1, .5, .9, .4, 1, (u0 + u1) / 2, -.5, .9, .4, 0, (u0 + u1) / 2);
        for (int s = -1; s <= 1; s += 2) for (int d = 1; d < l - 1; d++) {
            double w0 = ((fr + d * 3) & 7) / 8.0, w1 = w0 + 1 / 8.0;
            MachineMesh.q(s * 1.2, 1, d + .2, 0, w1, s * 1.2, 1, d + .8, 1, w1, s * 1.2, 2, d + .8, 1, w0, s * 1.2, 2, d + .2, 0, w0);
        }
        t.draw();
    }

    // ---- smoke and sparks ----------------------------------------------------------------------------------------------

    static void tick(TileSteamMachine b) {
        int l = b.length();
        if (!b.shownFire || l <= 0) return;
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null || p.getDistanceSq(b.xCoord, b.yCoord, b.zCoord) > 48 * 48) return;
        Random r = b.getWorldObj().rand;
        SteamKind k = b.kind();
        double z = 1.5 + 2 * r.nextInt(l / 2);
        if ((b.shownLevel & 8) != 0 && r.nextInt(4) == 0)
            RenderArcaneBoiler.at(b, "witchMagic", (r.nextDouble() - .5) * 2, 3.2 + r.nextDouble(), z + r.nextDouble() - .5, 0, .03, 0);
        if (r.nextInt(5) != 0) return;
        switch (k) {
            case FURNACE:
                RenderArcaneBoiler.at(b, "largesmoke", 0, 4.05, z, 0, .05, 0);
                RenderArcaneBoiler.at(b, "flame", (r.nextDouble() - .5) * .7, .5, .1, 0, .01, 0);
                break;
            case FUSER:
                RenderArcaneBoiler.at(b, "flame", (r.nextDouble() - .5) * .5, 1.55, z, 0, .02, 0);
                break;
            case WATER_PUMP:
                RenderArcaneBoiler.at(b, "splash", (r.nextBoolean() ? .795 : -.795), 3.35, z, 0, .08, 0);
                break;
            case WASHER:
                RenderArcaneBoiler.at(b, "splash", (r.nextDouble() - .5) * 2.4, 2.9, z, 0, .02, 0);
                break;
            case HAMMER:
                RenderArcaneBoiler.at(b, "flame", (r.nextDouble() - .5) * .4, 1.8, z, (r.nextDouble() - .5) * .1, .02, (r.nextDouble() - .5) * .1);
                break;
            case MIXER:
                RenderArcaneBoiler.at(b, "witchMagic", (r.nextDouble() - .5) * 1.4, 1.5, z, 0, .04, 0);
                break;
            default:
                RenderArcaneBoiler.at(b, "cloud", (r.nextDouble() - .5) * 1.8, 2.8, z + r.nextDouble() - .5, 0, .04, 0);
        }
    }
}
