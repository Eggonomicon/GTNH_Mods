package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.machine.GrandKind;
import com.valier.tweaks.machine.TileGrandMachine;

/**
 * 2.26.0: the light of the great magical halls: beams, circles of runes, lightning, whirls, falling stars. All of it is drawn
 * from the time alone, on the player's computer; the server only says "at work" and, for a star, when it fell.
 * Light is added to what lies behind it, from one sheet (tools/hall_fx.py), full bright, and faces up for shader packs.
 */
public final class HallFx {

    private static final ResourceLocation SHEET = new ResourceLocation("valiertweaks", "textures/entity/hall_fx.png");
    private static final int GLOW = 0, STAR = 1, BEAM = 2, STREAK = 3, RUNES = 4, RING = 5, SHOCK = 6, FLAME = 7, RUNE = 8;
    /** Ticks from the call to the star's landing, and of the shockwave after it. */
    public static final int FALL = 60, WAVE = 30;
    private static final double SKY = 96;

    private HallFx() {}

    /** Whether that hall has light of its own, and how high it reaches. */
    public static int height(GrandKind k) {
        switch (k) {
            case LEYHEART:
            case MAELSTROM:
                return 14;
            case STARWELL:
            case PILLAR:
            case STARFALL:
                return 112;
            default:
                return 0;
        }
    }

    static void draw(TileGrandMachine b, double x, double y, double z, float partial) {
        GrandKind k = b.kind();
        if (height(k) == 0 || !b.shownFire && (b.shownStar == 0 || b.getWorldObj()
            .getTotalWorldTime() - b.shownStar > FALL + WAVE)) return;
        double time = b.getWorldObj()
            .getTotalWorldTime() % 72_000 + partial;
        double far = Math.sqrt(x * x + y * y + z * z);
        int boost = b.shownLevel & 7, detail = far < 48 ? 2 : far < 96 ? 1 : 0;
        ForgeDirection f = ForgeDirection.getOrientation(b.facing());
        double back = k.shape.min() / 2;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x + .5 - f.offsetX * back, y, z + .5 - f.offsetZ * back);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
        GL11.glDepthMask(false);
        float bx = OpenGlHelper.lastBrightnessX, by = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        Minecraft.getMinecraft().renderEngine.bindTexture(SHEET);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR); // light has no pixels
        for (int pass = 0; pass < 2; pass++) {
            // The second time only its bright parts go into the depth buffer: a shader pack paints its clouds over what isn't there
            deep = pass == 1;
            if (deep) {
                GL11.glColorMask(false, false, false, false);
                GL11.glDepthMask(true);
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GL11.glAlphaFunc(GL11.GL_GREATER, .3F);
            }
            Tessellator t = Tessellator.instance; // for this call only: with Angelica it may be another one the next time
            t.startDrawingQuads();
            t.setNormal(0, 1, 0);
            t.setBrightness(0xF000F0);
            switch (k) {
                case LEYHEART:
                    leyheart(t, time, boost, detail, b.shownTint);
                    break;
                case STARWELL:
                    starwell(t, time, boost, detail);
                    break;
                case MAELSTROM:
                    maelstrom(t, time, boost, detail);
                    break;
                case PILLAR:
                    ascendant(t, time, detail, b.shownFire, b.shownStar == 0 ? -1 : since(b, time, partial));
                    break;
                default:
                    starfall(t, time, boost, detail, b.shownFire, b.shownStar == 0 ? -1 : since(b, time, partial), b.shownTint, b.shownMany);
            }
            t.draw();
        }
        deep = false;
        GL11.glColorMask(true, true, true, true);
        GL11.glDepthMask(false);
        GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, bx, by);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Ticks since what the server told of; the clocks of both may differ a little. */
    private static double since(TileGrandMachine b, double time, float partial) {
        return Math.max(0, b.getWorldObj()
            .getTotalWorldTime() - b.shownStar + partial);
    }

    /** The sound of it: a rush as the star is called and a clap as it lands. */
    static void heard(TileGrandMachine b) {
        if ("late".equals(System.getProperty("valiertweaks.devclient")) || b.kind() != GrandKind.STARFALL || b.getWorldObj().getTotalWorldTime() - b.shownStar > 20) return;
        net.minecraft.client.audio.SoundHandler h = Minecraft.getMinecraft().getSoundHandler();
        float x = b.xCoord + .5F, y = b.yCoord + 2, z = b.zCoord + .5F;
        h.playSound(new net.minecraft.client.audio.PositionedSoundRecord(new ResourceLocation("mob.wither.shoot"), 3, .5F, x, y, z));
        h.playDelayedSound(new net.minecraft.client.audio.PositionedSoundRecord(new ResourceLocation("random.explode"), 4, .6F, x, y, z), FALL);
    }

    private static boolean deep;

    // ---- the halls ----------------------------------------------------------------------------------------------------------

    /** A heart of crystal that beats: circles of runes about it, lightning to its pylons, motes drawn in, all in the essentia's colour. */
    private static void leyheart(Tessellator t, double time, int boost, int detail, int tint) {
        double beat = Math.pow(Math.max(0, Math.sin(time * .12)), 6), h = 4.1;
        int c = tint == 0 ? 0xC58CFF : tint;
        board(t, GLOW, 0, h, 0, 3.6 + 1.1 * beat, c, .55 + .35 * beat);
        board(t, STAR, 0, h, 0, 1.9 + .8 * beat, 0xFFFFFF, .8);
        flat(t, RUNES, 0, 1.15, 0, 3.0, time * 1.2, c, .9);
        flat(t, RUNES, 0, 6.6, 0, 1.9, -time * 2, c, .75);
        tilted(t, RING, h, 2.5, time * 2.2, 62, c, .9);
        tilted(t, RING, h, 2.7, -time * 1.7, 118, 0xFFFFFF, .55);
        if (detail == 0) return;
        int bolts = 4 + 2 * boost;
        for (int i = 0; i < bolts; i++) {
            long flash = (long) (time / 3) * 31 + i * 7919L;
            if (noise(flash) < .45 - .08 * boost) continue;
            double px = (i & 1) == 0 ? 2.6 : -2.6, pz = (i & 2) == 0 ? 2.6 : -2.6;
            bolt(t, 0, h, 0, px, 5.4, pz, flash, .07, c);
        }
        if (detail < 2) return;
        for (int i = 0; i < 40 + 20 * boost; i++) { // motes that spiral in
            double p = (time * (.012 + .008 * noise(i)) + noise(i * 3 + 1)) % 1, r = 5.2 * (1 - p), a = i * 2.4 + p * 7;
            board(t, STAR, r * Math.cos(a), h + (noise(i * 5 + 2) * 5 - 2.5) * (1 - p), r * Math.sin(a), .16 + .1 * p, c, Math.sin(p * Math.PI));
        }
    }

    /** Starlight drawn down in a pillar to the well, with a turning sky of stars and their figures over it. */
    private static void starwell(Tessellator t, double time, int boost, int detail) {
        int c = 0x8FC4FF;
        beam(t, 0, 5.2, 0, SKY, .75 + .1 * Math.sin(time * .1), c, .5, time * .02);
        beam(t, 0, 5.2, 0, SKY, .28, 0xFFFFFF, .85, time * .05);
        for (int i = 0; i < 4; i++) flat(t, i % 2 == 0 ? RUNES : RING, 0, 9 + i * 1.6, 0, 3.4 - .55 * i, time * (i % 2 == 0 ? 1 : -1.6), i % 2 == 0 ? c : 0xE6D6FF, .8 - .1 * i);
        board(t, GLOW, 0, 5.4, 0, 3 + .3 * Math.sin(time * .15), c, .7);
        flat(t, SHOCK, 0, 1.2, 0, 1 + 3.2 * (time * .02 % 1), 0, c, 1 - time * .02 % 1);
        if (detail == 0) return;
        double turn = time * .006;
        double[][] at = new double[24][];
        for (int i = 0; i < 24; i++) { // a dome of stars, joined to figures of four
            double a = i * 2.39996 + turn, up = .25 + .7 * noise(i * 11), r = 5.6 * Math.cos(up * 1.2);
            at[i] = new double[] { r * Math.cos(a), 6.5 + 5.4 * Math.sin(up * 1.2), r * Math.sin(a) };
            board(t, STAR, at[i][0], at[i][1], at[i][2], .42 + .14 * Math.sin(time * .2 + i * 1.7), i % 5 == 0 ? 0xFFE9B0 : 0xFFFFFF, .95);
            if (i % 4 != 0 && detail == 2) line(t, at[i - 1], at[i], .035, c, .6);
        }
        if (detail < 2) return;
        for (int i = 0; i < 30 + 15 * boost; i++) { // light that rains down round the pillar
            double p = (time * (.01 + .012 * noise(i)) + noise(i * 7)) % 1, a = i * 1.7;
            streak(t, 1.1 * Math.cos(a), 5.4 + 14 * (1 - p), 1.1 * Math.sin(a), .1, 1.4, c, Math.sin(p * Math.PI));
        }
    }

    /** Fire that turns into the ground: arms of flame, embers thrown up, an eye of white heat. */
    private static void maelstrom(Tessellator t, double time, int boost, int detail) {
        int[] heat = { 0xFFE2A0, 0xFFA53C, 0xFF6A20, 0xD0308C };
        board(t, GLOW, 0, 2.4, 0, 3.8 + .3 * Math.sin(time * .3), 0xFF7A28, .7);
        board(t, STAR, 0, 2.2, 0, 1.6 + .25 * Math.sin(time * .9), 0xFFF2D0, .9);
        flat(t, RUNES, 0, 1.15, 0, 3.1, -time * 2.4, 0xFF9A3C, .9);
        flat(t, SHOCK, 0, 1.25, 0, 3.4 * (1 - time * .03 % 1), 0, 0xFF6A20, time * .03 % 1);
        int arms = detail == 0 ? 3 : 5, steps = detail == 2 ? 26 : 12;
        for (int a = 0; a < arms; a++) for (int i = 0; i < steps; i++) { // a funnel, wide at the top
            double u = (i + time * .22 % 1) / steps, r = .35 + 2.7 * Math.pow(u, 1.5), w = a * 2 * Math.PI / arms + u * 5.5 - time * (.16 + .04 * boost);
            board(t, FLAME, r * Math.cos(w), 1.4 + 6.6 * u, r * Math.sin(w), .55 + .95 * u, heat[Math.min(3, (int) (u * 4))], .85 * Math.sin(Math.min(1, u * 1.15 + .1) * Math.PI));
        }
        if (detail < 2) return;
        for (int i = 0; i < 50 + 25 * boost; i++) {
            double p = (time * (.012 + .014 * noise(i)) + noise(i * 13)) % 1, r = 1 + 3.2 * p, w = i * 2.1 - time * .05;
            board(t, STAR, r * Math.cos(w), 3 + 9 * p, r * Math.sin(w), .22 * (1 - p) + .05, heat[i % 3], 1 - p);
        }
    }

    /** A pillar of light with runes climbing it. While someone rises it flares, and rings race up it. */
    private static void ascendant(Tessellator t, double time, int detail, boolean on, double since) {
        double flare = since < 0 || since > 60 ? 0 : 1 - since / 60;
        int c = 0x7CF0E0, gold = 0xFFD98A;
        if (on || flare > 0) {
            beam(t, 0, 1.2, 0, SKY, 1.15 + 1.6 * flare, c, .38 + .4 * flare, time * .03);
            beam(t, 0, 1.2, 0, SKY, .35 + .6 * flare, 0xFFFFFF, .55 + .4 * flare, time * .07);
        }
        flat(t, RUNES, 0, 1.2, 0, 2.6, time, c, .95);
        flat(t, RING, 0, 1.25, 0, 3.2 + .1 * Math.sin(time * .1), -time, gold, .8);
        int rings = detail == 0 ? 4 : 9;
        for (int i = 0; i < rings; i++) {
            double p = (time * .006 + i / (double) rings) % 1, h = 1.5 + 34 * p;
            flat(t, i % 2 == 0 ? RUNES : RING, 0, h, 0, 1.9 + .5 * Math.sin(p * 9), (i % 2 == 0 ? 2 : -3) * time, i % 2 == 0 ? c : gold, .8 * Math.sin(p * Math.PI));
        }
        for (int i = 0; flare > 0 && i < 5; i++) {
            double h = 1.5 + (since - i * 4) * 2.2;
            if (h > 1.5) flat(t, SHOCK, 0, h, 0, 2.4 + i * .3, 0, 0xFFFFFF, flare);
        }
        if (detail < 2) return;
        for (int i = 0; i < 48; i++) { // two strands of runes round the pillar
            double p = (time * .004 + i / 48.0) % 1, a = p * 14 + (i % 2) * Math.PI, h = 1.4 + 22 * p;
            board(t, RUNE + i % 8, 1.75 * Math.cos(a), h, 1.75 * Math.sin(a), .3, i % 2 == 0 ? c : gold, Math.sin(p * Math.PI));
        }
    }

    /** A star called down: circles open in the sky, it falls burning, and a wave of light runs out where it lands. */
    private static void starfall(Tessellator t, double time, int boost, int detail, boolean on, double since, int tint, int many) {
        int c = tint == 0 ? 0xFF9A3C : tint, violet = 0xB46CFF;
        flat(t, RUNES, 0, 1.2, 0, 4.2, time * .8, violet, .9);
        flat(t, RUNES, 0, 1.3, 0, 2.4, -time * 1.6, c, .8);
        board(t, GLOW, 0, 3, 0, 2.2 + .3 * Math.sin(time * .12), violet, .5);
        if (detail > 0 && on) for (int i = 0; i < 36; i++) { // the call: light that rises from the altar's stones
            double p = (time * (.01 + .01 * noise(i)) + noise(i * 17)) % 1, a = i * Math.PI / 6;
            streak(t, 3.9 * Math.cos(a) * (1 - .5 * p), 1.4 + 12 * p, 3.9 * Math.sin(a) * (1 - .5 * p), .12, 1.6, i % 3 == 0 ? c : violet, Math.sin(p * Math.PI));
        }
        if (since < 0 || since > FALL + WAVE) return;
        double fall = Math.min(1, since / FALL), open = Math.min(1, since / 14) * (since > FALL ? 1 - (since - FALL) / WAVE : 1);
        for (int i = 0; i < 5; i++) flat(t, i % 2 == 0 ? RUNES : RING, 0, 24 + 15 * i, 0, (5 + 3.2 * i) * open, (i % 2 == 0 ? 3 : -4) * time, i % 2 == 0 ? violet : c, .9 * open);
        for (int i = 0; i < Math.min(7, 32 - Integer.numberOfLeadingZeros(Math.max(0, many - 1))); i++) { // others with it
            double p = (since - 4 * i - 6) / (FALL - 12), a = i * 2.4 + 1, r = 4 + i, l = 1 - p * p;
            if (p < 0 || p > 1) continue;
            for (int j = 0; j < (detail == 0 ? 3 : 10); j++) {
                double q = Math.min(1, l + j * .02);
                board(t, j == 0 ? STAR : GLOW, r * Math.cos(a) + 18 * q * q, 1 + SKY * q, r * Math.sin(a) - 9 * q * q, j == 0 ? 2 : 1.4 - .1 * j, j == 0 ? 0xFFFFFF : c, 1 - j * .09);
            }
        }
        if (since <= FALL) {
            // It comes in on a slant and speeds up; the last of the way is straight down
            double left = 1 - fall * fall, h = 3 + SKY * left, sx = 26 * left * left, sz = -14 * left * left, r = 3.8 + 2 * left;
            board(t, GLOW, sx, h, sz, r * 2.6, c, .9);
            board(t, STAR, sx, h, sz, r * 1.7, 0xFFFFFF, 1);
            board(t, FLAME, sx, h, sz, r * 1.2, 0xFFF0C0, 1);
            for (int i = 1; i < (detail == 0 ? 14 : 34); i++) { // its tail: where it was
                double was = Math.max(0, fall - i * .013), l = 1 - was * was, s = 1 - i / 34.0;
                double jit = .5 * (noise(i * 37 + (long) time) - .5);
                board(t, i % 3 == 0 ? FLAME : GLOW, 26 * l * l + jit, 3 + SKY * l, -14 * l * l - jit, r * (.5 + 1.5 * s), i % 4 == 0 ? violet : c, .8 * s);
            }
            return;
        }
        double w = (since - FALL) / WAVE, fade = 1 - w;
        board(t, GLOW, 0, 3, 0, 16 * Math.sqrt(w) + 3, c, fade);
        board(t, STAR, 0, 3, 0, 11 * fade, 0xFFFFFF, fade);
        beam(t, 0, 1.2, 0, SKY, 2.4 * fade, c, .8 * fade, time * .1);
        for (int i = 0; i < 3; i++) wave(t, 1.5 + i * 1.3, (30 - 8 * i) * Math.sqrt(w), 1.5 + 3 * w, i == 1 ? violet : c, fade);
        wave(t, 1.6, 30 * Math.sqrt(w), .5, 0xFFFFFF, fade);
        if (detail > 0) for (int i = 0; i < 60; i++) { // sparks thrown out
            double a = i * 2.4, v = 8 + 20 * noise(i * 19), up = 8 + 14 * noise(i * 23);
            board(t, STAR, v * w * Math.cos(a), 2 + up * w - 14 * w * w, v * w * Math.sin(a), .8 * fade, i % 4 == 0 ? violet : c, fade);
        }
    }

    // ---- shapes of light ---------------------------------------------------------------------------------------------------------

    /** 0 to 1, always the same for the same number. */
    private static double noise(long n) {
        n = n * 0x5DEECE66DL + 0xBL;
        n ^= n >>> 17;
        n *= 0x9E3779B97F4A7C15L;
        return (n >>> 11) / (double) (1L << 53);
    }

    private static void colour(Tessellator t, int c, double a) {
        t.setColorRGBA(c >> 16 & 255, c >> 8 & 255, c & 255, (int) (255 * Math.max(0, Math.min(1, a))));
    }

    private static double u(int cell, double at) {
        return (cell % 4 + .01 + .98 * at) / 4;
    }

    private static double v(int cell, double at) {
        return (cell / 4 + .01 + .98 * at) / 4;
    }

    /** Lies on the ground at that height, turned by so many degrees. */
    private static void flat(Tessellator t, int cell, double x, double y, double z, double r, double turn, int c, double a) {
        if (r <= 0 || a <= .01) return;
        colour(t, c, a);
        double w = Math.toRadians(turn % 360), p = r * Math.cos(w), q = r * Math.sin(w);
        t.addVertexWithUV(x - p + q, y, z - q - p, u(cell, 0), v(cell, 0));
        t.addVertexWithUV(x - p - q, y, z - q + p, u(cell, 0), v(cell, 1));
        t.addVertexWithUV(x + p - q, y, z + q + p, u(cell, 1), v(cell, 1));
        t.addVertexWithUV(x + p + q, y, z + q - p, u(cell, 1), v(cell, 0));
    }

    /** A band of light on the ground, round and smooth at any size. */
    private static void wave(Tessellator t, double y, double r, double wide, int c, double a) {
        if (r <= 0 || a <= .01) return;
        colour(t, c, a);
        double in = Math.max(0, r - wide), out = r + wide;
        for (int i = 0; i < 64; i++) {
            double p = i * Math.PI / 32, q = (i + 1) * Math.PI / 32;
            t.addVertexWithUV(in * Math.cos(p), y, in * Math.sin(p), u(BEAM, 0), v(BEAM, .4));
            t.addVertexWithUV(out * Math.cos(p), y, out * Math.sin(p), u(BEAM, 1), v(BEAM, .4));
            t.addVertexWithUV(out * Math.cos(q), y, out * Math.sin(q), u(BEAM, 1), v(BEAM, .6));
            t.addVertexWithUV(in * Math.cos(q), y, in * Math.sin(q), u(BEAM, 0), v(BEAM, .6));
        }
    }

    /** A ring about the point at height y, leaning by so many degrees, its lean going round. */
    private static void tilted(Tessellator t, int cell, double y, double r, double round, double lean, int c, double a) {
        colour(t, c, a);
        double w = Math.toRadians(round % 360), l = Math.toRadians(lean), cw = Math.cos(w), sw = Math.sin(w), cl = Math.cos(l), sl = Math.sin(l);
        for (int i = 0; i < 4; i++) {
            double p = i == 0 || i == 1 ? -r : r, q = i == 0 || i == 3 ? -r : r;
            double px = p * cl, py = p * sl;
            t.addVertexWithUV(px * cw - q * sw, y + py, px * sw + q * cw, u(cell, i < 2 ? 0 : 1), v(cell, i == 0 || i == 3 ? 0 : 1));
        }
    }

    /** Always faces the player. */
    private static void board(Tessellator t, int cell, double x, double y, double z, double r, int c, double a) {
        if (r <= 0 || a <= .01 || deep && cell == GLOW) return;
        colour(t, c, a);
        double w = Math.toRadians(RenderManager.instance.playerViewY), l = Math.toRadians(RenderManager.instance.playerViewX);
        double rx = Math.cos(w), rz = Math.sin(w), ux = Math.sin(l) * Math.sin(w), uy = Math.cos(l), uz = -Math.sin(l) * Math.cos(w);
        t.addVertexWithUV(x - r * (rx + ux), y - r * uy, z - r * (rz + uz), u(cell, 0), v(cell, 1));
        t.addVertexWithUV(x + r * (rx - ux), y - r * uy, z + r * (rz - uz), u(cell, 1), v(cell, 1));
        t.addVertexWithUV(x + r * (rx + ux), y + r * uy, z + r * (rz + uz), u(cell, 1), v(cell, 0));
        t.addVertexWithUV(x - r * (rx - ux), y + r * uy, z - r * (rz - uz), u(cell, 0), v(cell, 0));
    }

    /** An upright pillar of light: three crossed sheets that turn slowly, fading out at the top. */
    private static void beam(Tessellator t, double x, double y, double z, double high, double r, int c, double a, double turn) {
        if (r <= 0 || a <= .01) return;
        for (int i = 0; i < 3; i++) {
            double w = turn + i * Math.PI / 3, p = r * Math.cos(w), q = r * Math.sin(w);
            for (int s = 0; s < 4; s++) {
                double y0 = y + high * s / 4, y1 = y + high * (s + 1) / 4;
                colour(t, c, a * (1 - s / 4.0));
                t.addVertexWithUV(x - p, y0, z - q, u(BEAM, 0), v(BEAM, 0));
                t.addVertexWithUV(x + p, y0, z + q, u(BEAM, 1), v(BEAM, 0));
                colour(t, c, a * (1 - (s + 1) / 4.0));
                t.addVertexWithUV(x + p, y1, z + q, u(BEAM, 1), v(BEAM, 1));
                t.addVertexWithUV(x - p, y1, z - q, u(BEAM, 0), v(BEAM, 1));
            }
        }
    }

    /** An upright dash, turned to the player. */
    private static void streak(Tessellator t, double x, double y, double z, double r, double high, int c, double a) {
        if (a <= .01) return;
        colour(t, c, a);
        double w = Math.toRadians(RenderManager.instance.playerViewY), p = r * Math.cos(w), q = r * Math.sin(w);
        t.addVertexWithUV(x - p, y, z - q, u(STREAK, 0), v(STREAK, 0));
        t.addVertexWithUV(x + p, y, z + q, u(STREAK, 1), v(STREAK, 0));
        t.addVertexWithUV(x + p, y + high, z + q, u(STREAK, 1), v(STREAK, 1));
        t.addVertexWithUV(x - p, y + high, z - q, u(STREAK, 0), v(STREAK, 1));
    }

    /** A thin line of light: two crossed sheets. */
    private static void line(Tessellator t, double[] a, double[] b, double r, int c, double alpha) {
        colour(t, c, alpha);
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < .001) return;
        // One way across it, and the other across both
        double sx = dz, sz = -dx, sl = Math.sqrt(sx * sx + sz * sz);
        if (sl < .001) {
            sx = 1;
            sz = 0;
            sl = 1;
        }
        sx *= r / sl;
        sz *= r / sl;
        double ux = (dy * sz) / l, uy = (dz * sx - dx * sz) / l, uz = -(dy * sx) / l;
        for (int i = 0; i < 2; i++) {
            double px = i == 0 ? sx : ux, py = i == 0 ? 0 : uy, pz = i == 0 ? sz : uz;
            t.addVertexWithUV(a[0] - px, a[1] - py, a[2] - pz, u(BEAM, 0), v(BEAM, 0));
            t.addVertexWithUV(a[0] + px, a[1] + py, a[2] + pz, u(BEAM, 1), v(BEAM, 0));
            t.addVertexWithUV(b[0] + px, b[1] + py, b[2] + pz, u(BEAM, 1), v(BEAM, 1));
            t.addVertexWithUV(b[0] - px, b[1] - py, b[2] - pz, u(BEAM, 0), v(BEAM, 1));
        }
    }

    /** Lightning between two places; another one for another seed. */
    private static void bolt(Tessellator t, double x0, double y0, double z0, double x1, double y1, double z1, long seed, double r, int c) {
        int n = 7;
        double[] was = { x0, y0, z0 };
        for (int i = 1; i <= n; i++) {
            double p = i / (double) n, j = i == n ? 0 : .55;
            double[] now = { x0 + (x1 - x0) * p + j * (noise(seed + i * 3) - .5), y0 + (y1 - y0) * p + j * (noise(seed + i * 3 + 1) - .5), z0 + (z1 - z0) * p + j * (noise(seed + i * 3 + 2) - .5) };
            line(t, was, now, r * 3, c, .5);
            line(t, was, now, r, 0xFFFFFF, 1);
            was = now;
        }
    }
}
