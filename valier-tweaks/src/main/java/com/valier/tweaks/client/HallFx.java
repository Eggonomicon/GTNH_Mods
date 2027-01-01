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
    static final int GLOW = 0, STAR = 1, BEAM = 2, STREAK = 3, RUNES = 4, RING = 5, SHOCK = 6, FLAME = 7, RUNE = 8, PETAL = 16, LEAF = 17, BUBBLE = 18, MOON = 19, WISP = 20, VITAE = 21, DROP = 22, PAGE = 23, SPLASH = 24;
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
            case EVERBLOOM:
                return 9;
            case LIBRARIUM:
                return 9;
            case CHALICE:
                return 10;
            case MOONSHADE:
            case GROVE:
            case OBSERVATORY:
                return 12;
            case STARWELL:
            case PILLAR:
            case STARFALL:
                return 112;
            default:
                return 8; // 2.30.0: HallAura
        }
    }

    private static boolean own(GrandKind k) {
        return k.ordinal() >= GrandKind.LEYHEART.ordinal();
    }

    /** Those with a light that never quite goes out. */
    private static boolean rests(GrandKind k) {
        return k == GrandKind.LIBRARIUM || k == GrandKind.CHALICE || k == GrandKind.GROVE || k == GrandKind.OBSERVATORY;
    }

    static void draw(TileGrandMachine b, double x, double y, double z, float partial) {
        GrandKind k = b.kind();
        if (!own(k)) {
            HallAura.draw(b, x, y, z, b.getWorldObj()
                .getTotalWorldTime() % 72_000 + partial);
            return;
        }
        if (!rests(k) && !b.shownFire && (b.shownStar == 0 || b.getWorldObj()
            .getTotalWorldTime() - b.shownStar > FALL + WAVE)) return;
        double time = b.getWorldObj()
            .getTotalWorldTime() % 72_000 + partial;
        double far = Math.sqrt(x * x + y * y + z * z);
        if (rests(k) && !b.shownFire && far > 72) return;
        int boost = b.shownFire ? b.shownLevel & 7 : 0, detail = far < 48 ? 2 : far < 96 ? 1 : 0;
        ForgeDirection f = ForgeDirection.getOrientation(b.facing());
        double back = k.shape.min() / 2;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x + .5 - f.offsetX * back, y, z + .5 - f.offsetZ * back);
        if (k == GrandKind.LIBRARIUM) BookFx.draw(b, f, time, detail);
        if (k == GrandKind.EVERBLOOM && far < 72) CropFx.draw(b, f, time);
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
                case EVERBLOOM:
                    everbloom(t, time, boost, detail, f);
                    break;
                case LIBRARIUM:
                    librarium(t, time, boost, detail, b, f, b.shownStar == 0 ? -1 : since(b, time, partial));
                    break;
                case CHALICE:
                    chalice(t, time, boost, detail, b, b.shownStar == 0 ? -1 : since(b, time, partial));
                    break;
                case GROVE:
                    grove(t, time, boost, detail, b, f, b.shownStar == 0 ? -1 : since(b, time, partial));
                    break;
                case OBSERVATORY:
                    observatory(t, time, boost, detail, b, b.shownStar == 0 ? -1 : since(b, time, partial));
                    break;
                case MOONSHADE:
                    moonshade(t, time, boost, detail, b, f);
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

    /** 2.30.0: draws light twice over, as {@link #draw} does, from that place. */
    static void light(double x, double y, double z, java.util.function.Consumer<Tessellator> what) {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
        GL11.glDepthMask(false);
        float bx = OpenGlHelper.lastBrightnessX, by = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        Minecraft.getMinecraft().renderEngine.bindTexture(SHEET);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        for (int pass = 0; pass < 2; pass++) {
            deep = pass == 1;
            if (deep) {
                GL11.glColorMask(false, false, false, false);
                GL11.glDepthMask(true);
                GL11.glEnable(GL11.GL_ALPHA_TEST);
                GL11.glAlphaFunc(GL11.GL_GREATER, .3F);
            }
            Tessellator t = Tessellator.instance; // for this call only
            t.startDrawingQuads();
            t.setNormal(0, 1, 0);
            t.setBrightness(0xF000F0);
            what.accept(t);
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

    /**
     * 2.28.0: a small one, for one block: a circle of runes turning at that height, a glow over it and motes that rise
     * through it.
     */
    static void soul(net.minecraft.tileentity.TileEntity te, double x, double y, double z, float partial, int c, double low, double r, double high) {
        double d = (x + .5) * (x + .5) + (y + .5) * (y + .5) + (z + .5) * (z + .5);
        if (d > 32 * 32 || te.getWorldObj() == null) return;
        double time = te.getWorldObj()
            .getTotalWorldTime() % 72_000 + partial + (te.xCoord * 7 + te.zCoord * 13 & 63);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x + .5, y, z + .5);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
        GL11.glDepthMask(false);
        float bx = OpenGlHelper.lastBrightnessX, by = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        Minecraft.getMinecraft().renderEngine.bindTexture(SHEET);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0, 1, 0);
        t.setBrightness(0xF000F0);
        flat(t, RUNES, 0, low + .02, 0, r + .06, time * 1.3, c, .8);
        flat(t, GLOW, 0, low + .01, 0, r + .12, 0, c, .55 + .15 * Math.sin(time * .1));
        board(t, GLOW, 0, (low + high) / 2, 0, r + .14, c, .2 + .05 * Math.sin(time * .13));
        if (d < 16 * 16) for (int i = 0; i < 7; i++) {
            double p = (time * (.008 + .004 * noise(i * 5)) + noise(i * 3)) % 1, a = i * 2.4 + p * 3;
            board(t, STAR, r * Math.cos(a), low + (high - low) * p, r * Math.sin(a), .035, i % 3 == 0 ? 0xFFFFFF : c, Math.sin(p * Math.PI));
        }
        t.draw();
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

    /** Where a star is on its way round the sun of the orrery, in blocks from there. */
    private static double[] star(int i, double time) {
        double r = 1.05 + .33 * (i * 5 % 4) + .1 * noise(i * 17), a = time * (.011 + .006 * noise(i * 3 + 1)) * (i % 2 == 0 ? 1 : -1) + i * 2.4, lean = .25 + .9 * noise(i * 7 + 2), w = i * 1.9;
        double x = r * Math.cos(a), y = r * Math.sin(a) * Math.sin(lean), z = r * Math.sin(a) * Math.cos(lean);
        return new double[] { x * Math.cos(w) - z * Math.sin(w), y, x * Math.sin(w) + z * Math.cos(w) };
    }

    private static final int[] VIS = com.valier.tweaks.machine.Star.COLOUR, DEEP = { 0xFFD830, 0xFF4A08, 0x18A0FF, 0x38C818, 0xC8D4FF, 0x8038F0 };

    /**
     * 2.32.0: the stars of the orrery: each goes its own way round, in the colours of its aspects, its kind to be seen in it,
     * fine lines between them like a constellation. Fed, one drinks light from the vessels; joined, two whirl into one.
     */
    private static void observatory(Tessellator t, double time, int boost, int detail, TileGrandMachine b, double since) {
        boolean on = b.shownFire;
        String rows = b.shownRows;
        int n = rows.length() / 5, one = on ? (b.shownMany >> 4) - 1 : -1, two = on ? (b.shownMany & 15) - 1 : -1, c = b.shownTint == 0 ? 0xFFC040 : b.shownTint, gold = 0xFFC95A, blue = 0x2A6CFF;
        double y = 5, flare = since < 0 || since > 40 ? 0 : 1 - since / 40, breath = .5 + .5 * Math.sin(time * .05);
        // the sun in its middle
        board(t, GLOW, 0, y, 0, .5 + .05 * breath + 2.4 * flare, 0xFF8A10, .26 + .5 * flare);
        board(t, STAR, 0, y, 0, .2 + .03 * breath + 1.6 * flare, 0xFFC860, .6);
        // the chart on the floor, and the horizon
        flat(t, RUNES, 0, .9, 0, 2.95, time * (on ? .5 : .15), blue, on ? .8 : .45);
        flat(t, GLOW, 0, .89, 0, 3, 0, blue, .3 + .1 * breath);
        flat(t, RING, 0, y, 0, 2.95, 0, gold, .3);
        beam(t, 0, y, 0, 5.5, .28 + .06 * breath, n > 0 ? blue : gold, n > 0 ? .3 + .1 * Math.min(4, boost) : .12, time * .01);
        double[][] at = new double[n][];
        for (int i = 0; i < n; i++) at[i] = star(i, time);
        if (one >= 0 && two >= 0 && one < n && two < n) for (int s = 0; s < 2; s++) { // two whirl about the middle, near and nearer
            double turn = time * (.16 + .05 * boost) + s * Math.PI, r = .75 + .35 * Math.sin(time * .03);
            at[s == 0 ? one : two] = new double[] { r * Math.cos(turn), .25 * Math.sin(turn * .5), r * Math.sin(turn) };
        }
        if (n > 1) for (int i = 0; i < n; i++) { // the constellation
            double[] p = at[i], q = at[(i + 1) % n];
            if (n == 2 && i == 1) break;
            line(t, new double[] { p[0], y + p[1], p[2] }, new double[] { q[0], y + q[1], q[2] }, .018, 0xA8C4FF, .5 + .25 * Math.sin(time * .06 + i));
        }
        for (int i = 0; i < n; i++) {
            int type = rows.charAt(5 * i) - '0', mod = rows.charAt(5 * i + 1) - '1', p = Math.min(5, Math.max(0, rows.charAt(5 * i + 2) - '0')), q = Math.min(5, Math.max(0, rows.charAt(5 * i + 3) - '0'));
            double size = .26 + .034 * (rows.charAt(5 * i + 4) - '0'), glow = mod == 0 ? 1 : mod == 1 ? .65 : mod == 2 ? .42 : .85, x = at[i][0], h = y + at[i][1], z = at[i][2], beat = .5 + .5 * Math.sin(time * .09 + i * 1.7);
            boolean busy = i == one || i == two;
            if (type == 1) size *= .85 + .3 * Math.abs(Math.sin(time * .7 + i) * Math.sin(time * .31));
            if (busy) size *= 1.25;
            board(t, GLOW, x, h, z, size * (2.1 + .25 * beat), DEEP[p], .75 * glow);
            board(t, GLOW, x, h, z, size * (1.35 + .2 * beat), DEEP[q], .7 * glow);
            board(t, STAR, x, h, z, size * (1.1 + .12 * beat), DEEP[p], glow);
            board(t, STAR, x, h, z, size * .42, VIS[p], .75 * glow);
            if (detail == 0) continue;
            if (type == 5) tilted(t, RING, h, x, z, size * 1.5, time * 2 + 60 * i, 24, 0xFFFFFF, .8 * glow); // pure: a clean halo
            if (type == 2) tilted(t, RING, h, x, z, size * 1.35, -time * 3 + 60 * i, 60, 0x7A18F0, glow); // sinister
            if (type == 4) tilted(t, SPLASH, h, x, z, size * 1.6, -time * 9, 15, 0xFF4410, glow); // hungry: a whirl that draws in
            if (type == 3) for (int k = 0; k < 3; k++) { // tainted: motes of taint about it
                double a = time * .07 + k * 2.09 + i;
                board(t, WISP, x + size * 1.1 * Math.cos(a), h + size * .6 * Math.sin(a * 1.4), z + size * 1.1 * Math.sin(a), size * .5, 0xB020D0, .9 * glow);
            }
            if (type == 1 && detail == 2 && noise((long) (time / 5) * 31 + i) > .55) { // unstable: it crackles
                long seed = (long) (time / 3) * 7 + i;
                bolt(t, x, h, z, x + 1.1 * (noise(seed) - .5), h + 1.1 * (noise(seed + 9) - .5), z + 1.1 * (noise(seed + 17) - .5), seed, .012, VIS[p]);
            }
            if (detail == 2 && !busy) for (int k = 1; k < 9; k++) { // its tail
                double[] w = star(i, time - 2.2 * k);
                board(t, STAR, w[0], y + w[1], w[2], size * .55 * (1 - k / 9.0), DEEP[k % 2 == 0 ? p : q], .55 * glow * (1 - k / 9.0));
            }
        }
        if (one >= 0 && one < n && two < 0) { // it drinks from the six vessels
            double x = at[one][0], h = y + at[one][1], z = at[one][2];
            for (int k = 0; k < 6; k++) {
                double a = (k + .5) * Math.PI / 3, vx = 2.56 * Math.cos(a), vz = 2.56 * Math.sin(a);
                int drops = detail == 2 ? 6 + 2 * boost : 2;
                for (int i = 0; i < drops; i++) {
                    double u = (time * (.016 + .004 * boost) + i / (double) drops + k * .13) % 1, e = u * u * (3 - 2 * u), swirl = .5 * Math.sin(u * Math.PI);
                    board(t, STAR, vx + (x - vx) * e - swirl * Math.sin(a), 1.6 + (h - 1.6) * e, vz + (z - vz) * e + swirl * Math.cos(a), .1 + .05 * Math.sin(u * Math.PI), VIS[k], 1.2 * Math.sin(u * Math.PI));
                }
            }
            board(t, SHOCK, x, h, z, .9 * (1 - time * .03 % 1), c, time * .03 % 1);
        }
        if (one >= 0 && two >= 0 && one < n && two < n) { // what ties the two
            double[] p = at[one], q = at[two];
            for (int i = 0; i < (detail == 2 ? 3 : 1); i++) bolt(t, p[0], y + p[1], p[2], q[0], y + q[1], q[2], (long) (time / 2) * 5 + i * 77, .02, c);
            tilted(t, SPLASH, y, 0, 0, 1.5, time * 7, 10, c, .55);
            tilted(t, RUNES, y, 0, 0, 1.9, -time * 2, -18, c, .9);
            board(t, GLOW, 0, y, 0, 1.3 + .2 * breath, c, .4);
        }
        if (flare > 0) { // a star is born, or brighter than it was
            double w = 1 - flare;
            flat(t, SHOCK, 0, y, 0, .4 + 4.6 * Math.sqrt(w), 0, c, flare);
            tilted(t, SHOCK, y, 0, 0, .3 + 3.4 * Math.sqrt(w), 0, 62, 0xFFFFFF, flare);
            board(t, STAR, 0, y, 0, 2.6 * flare, 0xFFFFFF, flare);
            beam(t, 0, y, 0, 10, .6 * flare + .05, c, .9 * flare, time * .06);
            if (detail > 0) for (int i = 0; i < (detail == 2 ? 34 : 12); i++) {
                double a = i * 2.4, up = 2 * noise(i * 11) - 1, r = (1 + 2.4 * noise(i * 19)) * Math.sqrt(w), flatly = Math.sqrt(1 - up * up);
                board(t, STAR, r * flatly * Math.cos(a), y + r * up, r * flatly * Math.sin(a), .12 + .06 * noise(i), i % 3 == 0 ? 0xFFFFFF : VIS[i % 6], 1.2 * flare);
            }
        }
        if (detail == 0) return;
        for (int k = 0; k < 6; k++) { // the vessels
            double a = (k + .5) * Math.PI / 3, vx = 2.56 * Math.cos(a), vz = 2.56 * Math.sin(a), beat = .5 + .5 * Math.sin(time * .07 + k);
            board(t, GLOW, vx, 1.55, vz, .42 + .06 * beat, DEEP[k], .75);
            board(t, STAR, vx, 1.55, vz, .2 + .04 * beat, VIS[k], .8);
        }
        for (int k = 0; k < 8; k++) { // the lamps
            double a = Math.atan2(k < 2 ? -4 : k < 4 ? -2 : k < 6 ? 2 : 4, (k < 2 || k > 5 ? 2 : 4) * (k % 2 == 0 ? -1 : 1));
            board(t, GLOW, 3.97 * Math.cos(a), 2.9, 3.97 * Math.sin(a), .42, 0xFFB040, .6);
        }
        for (int k = 0; k < 8; k++) board(t, RUNE + k, 3.05 * Math.cos(k * Math.PI / 4 + time * .006), y + .32 + .05 * Math.sin(time * .05 + k), 3.05 * Math.sin(k * Math.PI / 4 + time * .006), .2, on ? c : blue, .9);
        if (detail < 2) return;
        for (int i = 0; i < 46; i++) { // small stars that hang under the dome, and twinkle
            double a = i * 2.4 + time * .0012, r = .7 + 3.1 * noise(i * 5), h = 6.6 + 2.2 * noise(i * 7) * (1 - r / 6), w = Math.pow(.5 + .5 * Math.sin(time * (.05 + .06 * noise(i * 3)) + i), 2);
            board(t, STAR, r * Math.cos(a), h, r * Math.sin(a), .06 + .07 * noise(i * 11), i % 5 == 0 ? gold : 0xC8DCFF, .25 + .75 * w);
        }
        if (n > 0) for (int i = 0; i < 20; i++) { // vis that rises through the eye of the dome
            double u = (time * (.006 + .004 * noise(i * 7)) + noise(i * 13)) % 1, a = i * 2.4 + u * 5, r = .9 * (1 - u) + .25;
            board(t, STAR, r * Math.cos(a), y + .6 + 5 * u, r * Math.sin(a), .08, VIS[i % 6], Math.sin(u * Math.PI));
        }
    }

    /**
     * 2.31.0: an island that floats on light. Its spring shines as it is full, two falls of light run from it into the
     * hall, a blossom opens beside it for each kind it has eaten of late, petals drift upward, and the gate of leaves
     * opens while the elves trade.
     */
    private static void grove(Tessellator t, double time, int boost, int detail, TileGrandMachine b, ForgeDirection f, double since) {
        boolean on = b.shownFire;
        int cyan = 0x28B8FF, pale = 0xBFF4FF, green = 0x38E860, rose = 0xFF74BC, c = b.shownTint == 0 ? cyan : b.shownTint, bloom = Math.min(8, b.shownMany >> 4);
        double full = Math.min(1, (b.shownMany & 15) / 14.0), breath = .5 + .5 * Math.sin(time * .05), flare = since < 0 || since > 40 ? 0 : 1 - since / 40;
        double sx = at(f, 0, -.375, true), sz = at(f, 0, -.375, false), y = 3.53;
        // the spring
        flat(t, GLOW, sx, y - .02, sz, 1.75, 0, cyan, .5 + .5 * full);
        flat(t, SPLASH, sx, y, sz, 1.08, time * .5, pale, .35 + .5 * full);
        flat(t, SPLASH, sx, y + .01, sz, .9, -time * .8, c, .3 + .5 * full);
        for (int i = 0; i < 2; i++) { // rings that spread on it
            double p = (time * .011 + i * .5) % 1;
            flat(t, SHOCK, sx, y + .02, sz, 1.12 * p, 0, 0xFFFFFF, .7 * (1 - p));
        }
        board(t, GLOW, sx, y + .55, sz, 1.5 + .25 * breath + 1.6 * flare, on ? c : cyan, .22 + .2 * full + .4 * flare);
        board(t, STAR, sx, 4.15, sz, .5 + .1 * breath, 0xFFFFFF, .5 + .4 * full);
        // the well that bears it
        flat(t, RUNES, 0, .95, 0, 1.95, time * (on ? .9 : .25), cyan, on ? .95 : .55);
        flat(t, GLOW, 0, .93, 0, 1.9, 0, cyan, .5 + .2 * breath);
        beam(t, 0, .92, 0, 1.1, .95, cyan, .2 + .1 * breath, time * .015);
        board(t, GLOW, 0, 1.5, 0, 1.3 + .15 * breath, cyan, .4);
        // the two falls
        double run = time * (on ? .035 : .018), strong = .35 + .65 * full;
        for (int s = -1; s < 2; s += 2) {
            double bx = at(f, 2.81 * s, -.375, true), bz = at(f, 2.81 * s, -.375, false);
            int steps = detail == 0 ? 5 : 11;
            for (int q = 0; q < (detail == 0 ? 1 : 3); q++) {
                double[] was = null;
                for (int i = 0; i <= steps; i++) {
                    double u = i / (double) steps, out = 2.7 + .13 * Math.sin(Math.min(1, u * 3) * Math.PI / 2), side = -.375 + (q - 1) * .14 * (detail == 0 ? 0 : 1) + .03 * Math.sin(u * 9 + time * .2 + q * 2);
                    double[] now = { at(f, out * s, side, true), 3.5 - 2.58 * u * (.35 + .65 * u), at(f, out * s, side, false) };
                    double wave = .55 + .45 * Math.sin(u * 16 - run * 22 + q * 1.9);
                    if (was != null) line(t, was, now, .1 + .05 * wave, q == 1 ? pale : cyan, strong * (.45 + .55 * wave));
                    was = now;
                }
            }
            flat(t, GLOW, bx, .96, bz, .75, 0, cyan, .5 + .4 * full);
            double p = (time * .03 + .5 * s) % 1;
            flat(t, SHOCK, bx, .97, bz, .15 + .4 * p, 0, 0xFFFFFF, .8 * (1 - p) * strong);
            board(t, WISP, bx, 1.1, bz, .5 + .06 * Math.sin(time * .2 + s), pale, .4 * strong);
            if (detail == 2) for (int i = 0; i < 7; i++) { // spray
                double w = (time * (.03 + .01 * noise(i)) + noise(i * 7 + s)) % 1, a = i * 2.4 + s;
                board(t, STAR, bx + .42 * w * Math.cos(a), .98 + 1.3 * w * (1 - w), bz + .42 * w * Math.sin(a), .07, pale, strong * (1 - w));
            }
        }
        // a blossom for each kind it has eaten
        for (int i = 0; i < 8; i++) {
            double a = (i + .5) * Math.PI / 4, px = sx + 1.63 * Math.cos(a), pz = sz + 1.63 * Math.sin(a);
            if (i >= bloom) continue;
            double beat = .5 + .5 * Math.sin(time * .08 + i * .9);
            int hue = i % 3 == 0 ? rose : i % 3 == 1 ? 0xFFD060 : 0xB07CFF;
            board(t, GLOW, px, 3.85, pz, .42 + .08 * beat, hue, .55);
            if (detail > 0) for (int q = 0; q < 5; q++) {
                double w = q * 1.2566 + time * .02 + i;
                tumble(t, PETAL, px + .13 * Math.cos(w), 3.82 + .02 * beat, pz + .13 * Math.sin(w), .14, w, hue, .95);
            }
            board(t, STAR, px, 3.88, pz, .15 + .04 * beat, 0xFFF6D8, 1);
        }
        // the gate
        boolean elves = on && c == green;
        double gate = elves ? 1 : .28;
        double gx = at(f, 0, 2, true), gz = at(f, 0, 2, false);
        int bars = detail == 0 ? 5 : 13;
        for (int i = 0; i < bars; i++) { // a curtain of light between its posts
            double q = -1 + 2 * (i + .5) / bars, top = 5.1 + 1.25 * Math.sqrt(1 - q * q), ripple = .5 + .5 * Math.sin(time * (elves ? .16 : .05) + i * 1.1);
            line(t, new double[] { at(f, 1.2 * q, 2, true), 3.45, at(f, 1.2 * q, 2, false) }, new double[] { at(f, 1.2 * q, 2, true), top, at(f, 1.2 * q, 2, false) }, 1.35 / bars, i % 3 == 0 ? 0xD8FFC8 : green, gate * (.3 + .45 * ripple));
        }
        board(t, GLOW, gx, 4.8, gz, 1.5 + .2 * breath, green, .5 * gate);
        if (elves) {
            board(t, STAR, gx, 4.8, gz, 1 + .25 * breath, 0xF0FFE0, .9);
            for (int i = 0; i < (detail == 2 ? 22 : 8); i++) { // what comes through it
                double p = (time * (.009 + .004 * noise(i * 5)) + noise(i * 3)) % 1, q = (noise(i * 11) - .5) * 1.8, back = 2 - 2.3 * p;
                board(t, i % 3 == 0 ? LEAF : STAR, at(f, q * (1 - .5 * p), back, true), 4 + 1.7 * noise(i * 13) - .4 * p, at(f, q * (1 - .5 * p), back, false), i % 3 == 0 ? .13 : .1, i % 2 == 0 ? green : 0xF4FFC0, Math.sin(p * Math.PI));
            }
        }
        if (flare > 0) { // something is done: the spring leaps, and blossom flies
            double w = 1 - flare;
            flat(t, SHOCK, sx, y + .04, sz, .6 + 3 * Math.sqrt(w), 0, c, flare);
            flat(t, SHOCK, sx, y + .05, sz, .3 + 2.2 * Math.sqrt(w), 0, 0xFFFFFF, flare);
            beam(t, sx, y, sz, 7, .45 * flare + .05, c, .8 * flare, time * .05);
            int drops = detail == 2 ? 30 : 10;
            for (int i = 0; i < drops; i++) {
                double a = i * 2.4, v = .4 + 1.5 * noise(i * 19), up = 1.6 + 1.6 * noise(i * 23);
                board(t, DROP, sx + v * w * Math.cos(a), y + 4 * up * w * (1 - w), sz + v * w * Math.sin(a), .1 + .05 * noise(i * 3), i % 4 == 0 ? 0xFFFFFF : c, 1);
            }
        }
        if (detail == 0) return;
        for (int x = -1; x < 2; x += 2) for (int z = -1; z < 2; z += 2) { // its four stones bear it up
            double px = 3.5 * x, pz = 3.5 * z;
            board(t, GLOW, px, 3.97, pz, .55 + .1 * Math.sin(time * .1 + x + 2 * z), cyan, .7);
            if (on) for (int q = 0; q < 2; q++) line(t, new double[] { px, 3.97, pz }, new double[] { 2.1 * x * .9, 2.6, 2.1 * z * .9 }, .05 + .05 * q, q == 0 ? 0xFFFFFF : cyan, (.3 + .4 * Math.max(0, Math.sin(time * .2 + x * 2 + z))) / (1 + q));
        }
        int petals = (detail == 2 ? 26 + 5 * bloom : 12) + (on ? 10 * boost : 0);
        for (int i = 0; i < petals; i++) { // petals that drift upward
            double p = (time * (.0028 + .0016 * noise(i) + (on ? .0008 * boost : 0)) + noise(i * 7 + 3)) % 1, a = i * 2.4 + p * (4 + 2 * noise(i * 5)), r = 1 + 2.5 * noise(i * 11) * (1 - .45 * p);
            tumble(t, i % 6 == 5 ? LEAF : PETAL, r * Math.cos(a), 3.5 + 6.2 * p, r * Math.sin(a), .1 + .05 * noise(i * 3), time * (.04 + .04 * noise(i * 13)) + i, i % 6 == 5 ? green : i % 3 == 0 ? 0xFFE6F2 : rose,
                Math.min(1, 5 * Math.sin(p * Math.PI)) * .9);
        }
        if (detail < 2) return;
        for (int i = 0; i < (on ? 34 : 18); i++) { // motes that rise from the well past the island
            double p = (time * (.005 + .004 * noise(i * 7)) + noise(i * 13)) % 1, a = i * 2.4 + p * 2, r = 1.2 + 2.2 * Math.sin(Math.min(1, p * 1.6) * Math.PI / 2);
            board(t, STAR, r * Math.cos(a), 1 + 4.2 * p, r * Math.sin(a), .07 + .05 * noise(i), i % 4 == 0 ? 0xFFF0B0 : cyan, Math.sin(p * Math.PI));
        }
        for (int i = 0; i < 14; i++) { // fireflies among the leaves
            double w = time * (.012 + .01 * noise(i * 17)) + i * 5.1, blink = Math.pow(.5 + .5 * Math.sin(time * .1 + i * 2.7), 3);
            board(t, STAR, 2.6 * Math.sin(w) * Math.cos(i), 3.9 + 1.6 * noise(i * 19), 2.6 * Math.cos(w * .8 + i), .13, 0xF4FF9A, blink);
        }
    }

    /** A place in a hall by how far right and how far back of its middle it is; x or z of it. */
    static double at(ForgeDirection f, double right, double back, boolean x) {
        return x ? -f.offsetZ * right - f.offsetX * back : f.offsetX * right - f.offsetZ * back;
    }

    static final double[][] BEDS = { { -2.19, -2.62 }, { 2.19, -2.62 }, { -2.19, 0 }, { 2.19, 0 }, { -2.19, 2.62 }, { 2.19, 2.62 } };

    /** Afternoon light through the glass, petals that drift from the tree, and life that goes out from it to every bed. */
    private static void everbloom(Tessellator t, double time, int boost, int detail, ForgeDirection f) {
        int rose = 0xFFA8D4, green = 0xA8F07A, gold = 0xFFE0A0;
        double breath = .5 + .5 * Math.sin(time * .07);
        board(t, GLOW, 0, 4.5, 0, 2.5 + .3 * breath, rose, .3 + .1 * breath);
        flat(t, RUNES, 0, 1.12, 0, 1.25, time * .8, rose, .8);
        flat(t, SHOCK, 0, .72, 0, 4.6 * (time * .008 % 1), 0, green, .7 * (1 - time * .008 % 1));
        for (int i = 0; i < BEDS.length; i++) {
            double x = at(f, BEDS[i][0], BEDS[i][1], true), z = at(f, BEDS[i][0], BEDS[i][1], false), p = .5 + .5 * Math.sin(time * .09 + i);
            flat(t, GLOW, x, 1.32, z, 1.7, 0, green, .22 + .12 * p);
            if (detail == 0) continue;
            for (int s = 0; s < 3; s++) { // shafts of light that lean in through the roof
                double q = BEDS[i][0] + (s - 1) * .7, a = .16 + .07 * Math.sin(time * .03 + i * 1.9 + s * 2.3);
                line(t, new double[] { at(f, q * 1.35 + .7, BEDS[i][1] + .8, true), 5.9, at(f, q * 1.35 + .7, BEDS[i][1] + .8, false) }, new double[] { at(f, q, BEDS[i][1], true), 1.3, at(f, q, BEDS[i][1], false) }, .34, gold, a);
            }
            if (detail < 2) continue;
            for (int s = 0; s < 5 + 3 * boost; s++) { // from the tree's heart in an arc to the bed
                double u = (time * (.011 + .004 * boost) + s / (5.0 + 3 * boost) + i * .17) % 1, h = 4.4 * (1 - u) + 1.5 * u + 1.1 * Math.sin(u * Math.PI);
                board(t, STAR, x * u, h, z * u, .13 + .07 * Math.sin(u * Math.PI), s % 2 == 0 ? green : rose, Math.sin(u * Math.PI));
            }
        }
        glass(t, time, f, detail);
        if (detail == 0) return;
        for (int i = 0; i < (detail == 2 ? 46 : 16) + 14 * boost; i++) { // petals and leaves, down on the air and round
            double p = (time * (.0032 + .002 * noise(i)) + noise(i * 7 + 3)) % 1, a = i * 2.4 + p * (3 + 2 * noise(i * 5)), r = .9 + 3 * noise(i * 11) * (.35 + .65 * p);
            boolean leaf = i % 5 == 4;
            tumble(t, leaf ? LEAF : PETAL, r * Math.cos(a), 5.6 - 4.4 * p + .16 * Math.sin(time * .06 + i), r * Math.sin(a), .11 + .05 * noise(i * 3), time * (.05 + .05 * noise(i * 13)) + i,
                leaf ? green : i % 3 == 0 ? 0xFFE6F2 : rose, Math.min(1, 6 * Math.sin(p * Math.PI)) * .95);
        }
        if (detail < 2) return;
        for (int i = 0; i < 22; i++) { // fireflies
            double w = time * (.012 + .01 * noise(i * 17)) + i * 5.1, blink = Math.pow(.5 + .5 * Math.sin(time * .11 + i * 2.7), 3);
            board(t, STAR, 3.4 * Math.sin(w) * Math.cos(i), 1.9 + 1.8 * noise(i * 19) + .4 * Math.sin(w * 2.3), 3.4 * Math.cos(w * .8 + i), .15, 0xF4FF9A, blink);
        }
    }

    /** Panes that only catch the light: a sheen that wanders over the roof and the walls. */
    private static void glass(Tessellator t, double time, ForgeDirection f, int detail) {
        int n = detail == 0 ? 6 : 12;
        double r = 3.95;
        for (int z = 0; z < 4; z++) for (int k = -1; k <= n; k++) {
            double a0 = Math.PI * Math.max(0, k) / n, a1 = Math.PI * Math.min(n, k + 1) / n, x0 = -r * Math.cos(a0), x1 = -r * Math.cos(a1), y0 = 3.62 + 2.84 * Math.sin(a0), y1 = 3.62 + 2.84 * Math.sin(a1);
            if (k < 0) {
                x0 = x1 = -r;
                y0 = 1.2;
                y1 = 3.62;
            } else if (k == n) {
                x0 = x1 = r;
                y0 = 3.62;
                y1 = 1.2;
            }
            double shine = Math.pow(.5 + .5 * Math.sin(time * .02 - k * .55 + z * .9), 6);
            colour(t, 0xBFE6FF, .035 + .11 * shine);
            double z0 = -3.95 + 1.98 * z, z1 = z0 + 1.94;
            t.addVertexWithUV(at(f, x0, z0, true), y0, at(f, x0, z0, false), u(BEAM, .3), v(BEAM, 0));
            t.addVertexWithUV(at(f, x1, z0, true), y1, at(f, x1, z0, false), u(BEAM, .3), v(BEAM, 1));
            t.addVertexWithUV(at(f, x1, z1, true), y1, at(f, x1, z1, false), u(BEAM, .7), v(BEAM, 1));
            t.addVertexWithUV(at(f, x0, z1, true), y0, at(f, x0, z1, false), u(BEAM, .7), v(BEAM, 0));
        }
    }

    /** The brew boils in its own colour, the alembics drip, and the world's own moon hangs in the ring. When it is full its light falls into the pot. */
    private static void moonshade(Tessellator t, double time, int boost, int detail, TileGrandMachine b, ForgeDirection f) {
        int c = b.shownTint == 0 ? 0x7CF05A : b.shownTint, silver = 0xDCE8FF, phase = b.getWorldObj().provider.getMoonPhase(b.getWorldObj().getWorldTime());
        double warm = Math.min(1, b.shownMany / 15.0), simmer = .5 + .5 * Math.sin(time * .13);
        flat(t, GLOW, 0, 2.79, 0, 1.75 + .1 * simmer, 0, c, .95);
        flat(t, SHOCK, 0, 2.8, 0, 1.05 * (time * .025 % 1), 0, 0xFFFFFF, .6 * (1 - time * .025 % 1));
        flat(t, RUNES, 0, .94, 0, 2.05, time * (.6 + warm), c, .5 + .45 * warm);
        board(t, GLOW, 0, 3.2, 0, 1.7 + .5 * warm + .12 * simmer, c, .35 + .25 * warm);
        for (int i = 0; i < 6; i++) board(t, FLAME, .42 * Math.cos(i * 1.05), 1.15 + .05 * Math.sin(time * .4 + i * 2), .42 * Math.sin(i * 1.05), .3 + .05 * Math.sin(time * .5 + i), i % 2 == 0 ? 0xB46CFF : 0x8FC4FF, .8);
        moon(t, time, phase, silver, f);
        if (phase == 0) { // full
            beam(t, 0, 2.7, 0, 1.3, .8, silver, .22, time * .02);
            flat(t, RING, 0, 2.95, 0, 1.5 + .05 * simmer, time, silver, .9);
        }
        if (detail == 0) return;
        for (int i = 0; i < 4; i++) { // drops from the four necks
            double s = i % 2 == 0 ? 1 : -1, d = i < 2 ? 1 : -1, p = (time * (.03 + .012 * boost) + i * .27) % 1;
            board(t, STAR, 1.06 * s, 3.06 - .3 * p * p, 1.06 * d, .13, c, 1);
            if (p > .8) flat(t, SHOCK, 1.06 * s * .8, 2.8, 1.06 * d * .8, 1.6 * (p - .8), 0, 0xFFFFFF, 5 * (1 - p));
            board(t, GLOW, 2.62 * s, 2.37, 2.62 * d, .75 + .06 * Math.sin(time * .2 + i * 1.3), i == 0 ? 0x7CF05A : i == 1 ? 0xB46CFF : i == 2 ? 0xFFB43C : 0x5AE0F0, .4);
            if (detail == 2) for (int q = 0; q < 4; q++) { // what boils in the glass
                double u = (time * (.012 + .004 * q) + q * .31 + i * .13) % 1;
                board(t, BUBBLE, 2.62 * s + .3 * Math.sin(q * 2.1 + time * .03), 2 + .95 * u, 2.62 * d + .3 * Math.cos(q * 2.9), .07 + .05 * u, 0xFFFFFF, .85 * Math.sin(u * Math.PI));
            }
        }
        int bubbles = detail == 2 ? 18 + (int) (14 * warm) + 8 * boost : 8;
        for (int i = 0; i < bubbles; i++) { // it boils: they swell, burst, or float away
            double p = (time * (.012 + .012 * noise(i)) + noise(i * 13)) % 1, a = i * 2.4, r = .95 * Math.sqrt(noise(i * 7));
            boolean away = i % 3 == 0;
            if (!away && p > .5) continue;
            double y = away ? 2.85 + 2.6 * p : 2.84, sway = away ? .25 * Math.sin(time * .07 + i) * p : 0;
            board(t, BUBBLE, r * Math.cos(a) + sway, y, r * Math.sin(a) + sway, away ? .1 + .05 * noise(i * 3) : .05 + .26 * p, away ? 0xFFFFFF : c, away ? .9 * (1 - p) : .95);
        }
        if (detail < 2) return;
        for (int i = 0; i < 7 + (int) (7 * warm); i++) { // steam that coils up through the ring
            double p = (time * (.0055 + .002 * noise(i * 5)) + noise(i * 3)) % 1, a = i * 2.1 + p * 3.4;
            board(t, WISP, (.35 + .5 * p) * Math.cos(a), 3.1 + 4.6 * p, (.35 + .5 * p) * Math.sin(a), .55 + .75 * p, i % 3 == 0 ? silver : c, .5 * Math.sin(p * Math.PI));
        }
        for (int i = 0; i < 14; i++) { // sparks of moonlight that the pot draws down
            double p = (time * (.008 + .004 * noise(i * 9)) + noise(i * 21)) % 1, a = i * 2.4 + p * 5, r = 1.2 * (1 - p);
            board(t, STAR, r * Math.cos(a), 5 - 2.1 * p, r * Math.sin(a), .12, silver, .9 * Math.sin(p * Math.PI));
        }
    }

    /** The moon as it stands in the sky tonight, facing the hall's front and its back. */
    private static void moon(Tessellator t, double time, int phase, int c, ForgeDirection f) {
        double h = 4.75, r = .98, lit = Math.cos(phase * Math.PI / 4); // 1 full, -1 new
        board(t, GLOW, 0, h, 0, 1.5 + .5 * Math.max(0, lit), c, .1 + .12 * (lit + 1) / 2);
        int rows = 24;
        for (int side = -1; side < 2; side += 2) for (int i = 0; i < rows; i++) {
            double y0 = -1 + 2.0 * i / rows, y1 = -1 + 2.0 * (i + 1) / rows, w0 = Math.sqrt(Math.max(0, 1 - y0 * y0)), w1 = Math.sqrt(Math.max(0, 1 - y1 * y1));
            // Its light comes from one side: it wanes from the right and waxes from the right
            double s = phase <= 4 ? -1 : 1;
            strip(t, f, side, h, r, y0, y1, -w0, w0, -w1, w1, 0x8FA4D8, .05);
            strip(t, f, side, h, r, y0, y1, s > 0 ? -lit * w0 : -w0, s > 0 ? w0 : lit * w0, s > 0 ? -lit * w1 : -w1, s > 0 ? w1 : lit * w1, 0xC8D4F4, .3);
        }
    }

    private static void strip(Tessellator t, ForgeDirection f, int side, double h, double r, double y0, double y1, double a0, double b0, double a1, double b1, int c, double a) {
        if (b0 <= a0 && b1 <= a1) return;
        colour(t, c, a);
        double back = side * .03;
        double[][] v = { { a0, y0 }, { b0, y0 }, { b1, y1 }, { a1, y1 } };
        for (double[] q : v) t.addVertexWithUV(at(f, q[0] * r, back, true), h + q[1] * r, at(f, q[0] * r, back, false), u(MOON, .5 + q[0] / 2), v(MOON, .5 - q[1] / 2));
    }

    /** 2.30.0: words that leave the great book and climb to the dome in the colour of the ink, leaves that whirl round it; and when something is bound, every book gives its light at once. */
    private static void librarium(Tessellator t, double time, int boost, int detail, TileGrandMachine b, ForgeDirection f, double since) {
        boolean on = b.shownFire;
        int ink = b.shownTint == 0 ? 0x3C6CFF : b.shownTint, gold = 0xFFAC38;
        double breath = .5 + .5 * Math.sin(time * .06), h = 3.2, flare = since < 0 || since > 34 ? 0 : 1 - since / 34;
        flat(t, RUNES, 0, .9, 0, 2.95, time * (on ? .7 : .15), ink, on ? .95 : .5);
        flat(t, RING, 0, .92, 0, 2.1, -time * .5, gold, on ? .8 : .35);
        board(t, GLOW, 0, h, 0, 1.9 + .25 * breath + 2.6 * flare, on || flare > 0 ? ink : gold, .26 + .08 * breath + .5 * flare);
        double[] face = { at(f, 0, -.5, true), at(f, 0, -.5, false) };
        board(t, GLOW, face[0], h, face[1], 1 + .1 * breath, 0xFFC878, on ? .3 : .2);
        for (int i = 0; i < BookFx.CANDLES; i++) { // its candles
            double[] p = BookFx.candle(i, time);
            board(t, FLAME, p[0], p[1] + .37, p[2], .13 + .02 * Math.sin(time * .5 + i * 2), 0xFFC860, 1);
            board(t, GLOW, p[0], p[1] + .35, p[2], .5 + .05 * Math.sin(time * .35 + i), 0xFF9C3C, .45);
        }
        if (flare > 0) { // something is bound
            double w = 1 - flare;
            wave(t, 1, 7.5 * Math.sqrt(w), .7, ink, flare);
            wave(t, 1.02, 7.5 * Math.sqrt(w), .16, 0xFFFFFF, flare);
            board(t, STAR, 0, h, 0, 3.4 * flare, 0xFFFFFF, flare);
            for (int i = 0; i < 16; i++) { // signs thrown out in a ring
                double a = i * Math.PI / 8 + w, r = .6 + 3 * Math.sqrt(w);
                board(t, RUNE + i % 8, r * Math.cos(a), h + .5 * Math.sin(i * 1.7) * w, r * Math.sin(a), .36, i % 2 == 0 ? ink : 0xFFFFFF, flare);
            }
            beam(t, 0, 6.6, 0, 26, .7 * flare + .1, ink, .9 * flare, time * .04);
        }
        int books = BookFx.count(b.shownMany, detail);
        for (int i = 0; i < books; i++) { // each has a little light, and a thread to the great one while it is asked
            double[] p = BookFx.at(i, time);
            board(t, GLOW, p[0], p[1] + .05, p[2], .42 + .3 * flare, i % 3 == 0 ? gold : ink, on ? .34 : .2);
            double ask = on ? Math.max(0, Math.sin(time * .045 + i * 2.7) * 3 - 2) : 0;
            if (detail > 0 && i % 4 != 3 && (ask > 0 || flare > 0)) line(t, new double[] { p[0], p[1], p[2] }, new double[] { 0, h, 0 }, .05, ink, Math.max(ask, flare) * .7);
        }
        tilted(t, RING, 5.5, 1.75, time * .8, 24, gold, on ? .8 : .4);
        tilted(t, RING, 5.5, 1.5, -time * 1.1, 66, ink, on ? .8 : .35);
        if (detail == 0) return;
        if (on) {
            beam(t, 0, 5.2, 0, 14, .5 + .1 * breath, ink, .4, time * .02);
            int words = detail == 2 ? 44 + 14 * boost : 16;
            for (int i = 0; i < words; i++) { // two ribbons of words that climb from its pages into the eye of the dome
                double p = (time * (.0045 + .0016 * boost) + i / (double) words) % 1, a = p * 9.5 + (i % 2) * Math.PI, r = .35 + 1.5 * Math.sin(p * Math.PI) * (1 - .35 * p);
                double lead = Math.max(0, 1 - p * 6);
                board(t, RUNE + (i * 5 + i / 8) % 8, r * Math.cos(a) + face[0] * lead, h - .3 + 3.9 * p, r * Math.sin(a) + face[1] * lead, .17 + .05 * Math.sin(i), i % 5 == 0 ? 0xFFFFFF : i % 2 == 0 ? ink : gold, Math.min(1, 8 * p) * Math.min(1, 5 * (1 - p)));
            }
        }
        if (detail < 2) return;
        int leaves = on ? 12 + 4 * boost : 4;
        for (int i = 0; i < leaves; i++) { // loose leaves in the draught
            double p = (time * (.0035 + .002 * noise(i * 5)) + noise(i * 11)) % 1, a = i * 2.4 + p * 8, r = 1.1 + 1.5 * noise(i * 3);
            tumble(t, PAGE, r * Math.cos(a), 1.5 + 4 * p, r * Math.sin(a), .17, time * .05 + i * 2, 0xFFEBC4, .85 * Math.sin(p * Math.PI));
        }
        for (int i = 0; i < (on ? 34 : 16); i++) { // dust in the lamplight
            double p = (time * (.003 + .003 * noise(i * 7)) + noise(i * 13)) % 1, a = i * 2.4 + p * 2, r = .6 + 2.6 * noise(i * 17);
            board(t, STAR, r * Math.cos(a), 1.1 + 4.6 * p, r * Math.sin(a), .06 + .04 * noise(i), i % 4 == 0 ? ink : gold, .9 * Math.sin(p * Math.PI));
        }
    }

    /** Where a horn of the chalice's hall is at that part of its height (tools/art_halls.py, horn): how far out, how high, how thick. */
    private static double[] horn(double u) {
        return new double[] { (59 - 33 * Math.pow(u, 2.2) + 3 * Math.sin(u * Math.PI)) / 16, 1 + 4.5 * u, (6.6 - 5 * u) / 16 };
    }

    /** 2.30.0: blood that winds up the horns, leaps from their tips into a beating heart and pours from it into the cup, as full as the tank is. */
    private static void chalice(Tessellator t, double time, int boost, int detail, TileGrandMachine b, double since) {
        boolean on = b.shownFire;
        int red = 0xFF2038, c = b.shownTint == 0 ? red : b.shownTint, ember = 0xFF7050;
        double full = Math.max(0, Math.min(1, (b.shownMany - 2) / 13.0)), y = 3.42 + .66 * full, r = 1.29;
        double phase = time * (on ? .055 + .012 * boost : .025) % 1, beat = Math.exp(-Math.pow((phase - .12) * 14, 2)) + .7 * Math.exp(-Math.pow((phase - .34) * 14, 2));
        double flare = since < 0 || since > 40 ? 0 : 1 - since / 40;
        if (b.shownMany > 0) { // its face, turning in on itself
            flat(t, VITAE, 0, y, 0, r, time * (on ? 2.2 : .5), red, 1);
            flat(t, VITAE, 0, y + .012, 0, r * .97, -time * (on ? 1.3 : .3), ember, .5);
            flat(t, GLOW, 0, y + .02, 0, r * 1.05, 0, c, .5 + .3 * beat);
            board(t, GLOW, 0, y + .25, 0, 1.7 + .25 * beat + 1.6 * flare, red, .3 + .1 * full + .5 * flare);
        }
        board(t, GLOW, 0, 5.44, 0, 1 + .75 * beat, c, .5 + .4 * beat); // the heart
        board(t, STAR, 0, 5.44, 0, .7 + .6 * beat, 0xFFC0B8, .7);
        flat(t, RUNES, 0, .78, 0, 2.2, time * (on ? .8 : .2), c, on ? .95 : .45);
        flat(t, RING, 0, 1.12, 0, 1.12 + .05 * beat, -time, red, .7);
        if (flare > 0) { // something is done: it rises out of the cup and falls back
            double w = 1 - flare;
            for (int i = 0; i < 3; i++) flat(t, SHOCK, 0, 4.45 + .02 * i, 0, (1.4 + 3.4 * Math.sqrt(w)) * (1 - .22 * i), 0, i == 1 ? 0xFFFFFF : c, flare);
            int drops = detail == 2 ? 30 : 12;
            for (int i = 0; i < drops; i++) {
                double a = i * 2.4, v = .5 + 1.5 * noise(i * 19), up = 2 + 1.6 * noise(i * 23), h = y + 4 * up * w * (1 - w);
                board(t, DROP, v * w * Math.cos(a), h, v * w * Math.sin(a), .11 + .07 * noise(i * 3), i % 5 == 0 ? 0xFFD0C0 : red, 1);
            }
        }
        // a drop from the heart, time and again, and its ring in the cup
        for (int i = 0; i < (on ? 0 : 1); i++) {
            double p = time * .012 % 1, fall = p / .35;
            if (fall < 1) board(t, DROP, 0, 5.1 - (5.1 - y) * fall * fall, 0, .12, red, 1);
            else if (b.shownMany > 0) flat(t, SPLASH, 0, y + .03, 0, .15 + .9 * (p - .35), time, 0xFFB0A0, 1.2 * (1 - p));
        }
        if (!on) return;
        if (detail == 0) {
            streak(t, 0, y, 0, .25, 5.3 - y, red, .9);
            return;
        }
        int steps = detail == 2 ? 22 : 10;
        for (int k = 0; k < 4; k++) {
            double a = (k + .5) * Math.PI / 2, ca = Math.cos(a), sa = Math.sin(a);
            for (int q = 0; q < (detail == 2 ? 2 : 1); q++) { // two ribbons wind about each horn
                double[] was = null;
                for (int i = 0; i <= steps; i++) {
                    double u = i / (double) steps, w = q * Math.PI + u * 11 - time * .09;
                    double[] n = horn(u);
                    double s = n[2] + .13, ox = s * Math.cos(w), oz = s * Math.sin(w);
                    double[] now = { n[0] * ca + ox, n[1], n[0] * sa + oz };
                    double run = .45 + .55 * Math.max(0, Math.sin(u * 14 - time * (.3 + .08 * boost) + k * 1.6 + q * 3)); // it runs upward in pulses
                    if (was != null) line(t, was, now, .055 + .06 * run, q == 0 ? red : c, run);
                    was = now;
                }
            }
            // from the tip in a bow to the heart
            double[] tip = horn(1), was = null;
            for (int i = 0; i <= 8; i++) {
                double u = i / 8.0, o = tip[0] * (1 - u);
                double[] now = { o * ca, 5.85 + 1.1 * Math.sin(u * Math.PI) * (1 - .3 * u) - .4 * u, o * sa };
                double run = .5 + .5 * Math.sin(u * 7 - time * .4 + k);
                if (was != null) line(t, was, now, .06 + .07 * run, red, .55 + .45 * run);
                was = now;
            }
            board(t, GLOW, tip[0] * ca, 5.8, tip[0] * sa, .45 + .2 * beat, red, .8);
        }
        // the stream into the cup: strands that twist about each other
        for (int q = 0; q < 3; q++) {
            double[] was = null;
            for (int i = 0; i <= 10; i++) {
                double u = i / 10.0, w = q * 2.094 + u * 5 + time * .22, s = .05 + .17 * u * u;
                double[] now = { s * Math.cos(w), 5.05 - (5.05 - y) * u, s * Math.sin(w) };
                if (was != null) line(t, was, now, .09 + .03 * Math.sin(u * 12 - time * .7), q == 0 ? 0xFF8070 : red, .9);
                was = now;
            }
        }
        for (int i = 0; i < 3; i++) { // rings where it falls
            double p = (time * .03 + i / 3.0) % 1;
            flat(t, i == 0 ? SPLASH : SHOCK, 0, y + .03 + .004 * i, 0, .2 + 1.05 * p, time * 2, 0xFFA090, 1 - p);
        }
        if (detail < 2) return;
        for (int i = 0; i < 22 + 10 * boost; i++) { // drops that lift from the cup and hang in the air round it
            double p = (time * (.006 + .005 * noise(i * 5)) + noise(i * 9)) % 1, a = i * 2.4 + p * 2.6, o = 1.1 + 1.3 * noise(i * 7) * Math.sqrt(p);
            board(t, DROP, o * Math.cos(a), y + .1 + 2.4 * p, o * Math.sin(a), .05 + .07 * noise(i * 11), i % 6 == 0 ? 0xFFC0A8 : c, Math.sin(p * Math.PI));
        }
        for (int i = 0; i < 9; i++) { // a red mist runs over the rim
            double p = (time * .006 + i / 9.0) % 1, a = i * .7 + time * .004, o = 1.65 + .9 * p;
            board(t, WISP, o * Math.cos(a), 4.35 - 2.6 * p * p, o * Math.sin(a), .4 + .5 * p, red, .34 * Math.sin(p * Math.PI));
        }
    }

    /** A petal or a leaf that turns over as it falls. */
    static void tumble(Tessellator t, int cell, double x, double y, double z, double r, double w, int c, double a) {
        if (a <= .01) return;
        colour(t, c, a);
        double cw = Math.cos(w), sw = Math.sin(w), cv = Math.cos(w * 1.7 + 1), sv = Math.sin(w * 1.7 + 1);
        double ax = cw * r, ay = .5 * sw * sv * r, az = sw * cv * r, bx = -sw * cv * r, by = cv * r * .8 + .2 * r, bz = cw * sv * r;
        t.addVertexWithUV(x - ax - bx, y - ay - by, z - az - bz, u(cell, 0), v(cell, 1));
        t.addVertexWithUV(x + ax - bx, y + ay - by, z + az - bz, u(cell, 1), v(cell, 1));
        t.addVertexWithUV(x + ax + bx, y + ay + by, z + az + bz, u(cell, 1), v(cell, 0));
        t.addVertexWithUV(x - ax + bx, y - ay + by, z - az + bz, u(cell, 0), v(cell, 0));
    }

    // ---- shapes of light ---------------------------------------------------------------------------------------------------------

    /** 0 to 1, always the same for the same number. */
    static double noise(long n) {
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
        return (cell / 4 + .01 + .98 * at) / 8;
    }

    // ---- 2.32.0: in a menu, by pixels ----------------------------------------------------------------------------------------------

    static void begin() {
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
        Minecraft.getMinecraft().renderEngine.bindTexture(SHEET);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
    }

    static void sprite(int cell, double x, double y, double r, double turn, int c, double a) {
        if (r <= 0 || a <= .01) return;
        double w = Math.toRadians(turn % 360), p = r * Math.cos(w), q = r * Math.sin(w);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        colour(t, c, a);
        t.addVertexWithUV(x - p + q, y - q - p, 0, u(cell, 0), v(cell, 0));
        t.addVertexWithUV(x - p - q, y - q + p, 0, u(cell, 0), v(cell, 1));
        t.addVertexWithUV(x + p - q, y + q + p, 0, u(cell, 1), v(cell, 1));
        t.addVertexWithUV(x + p + q, y + q - p, 0, u(cell, 1), v(cell, 0));
        t.draw();
    }

    static void end() {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** Lies on the ground at that height, turned by so many degrees. */
    static void flat(Tessellator t, int cell, double x, double y, double z, double r, double turn, int c, double a) {
        if (r <= 0 || a <= .01) return;
        colour(t, c, a);
        double w = Math.toRadians(turn % 360), p = r * Math.cos(w), q = r * Math.sin(w);
        t.addVertexWithUV(x - p + q, y, z - q - p, u(cell, 0), v(cell, 0));
        t.addVertexWithUV(x - p - q, y, z - q + p, u(cell, 0), v(cell, 1));
        t.addVertexWithUV(x + p - q, y, z + q + p, u(cell, 1), v(cell, 1));
        t.addVertexWithUV(x + p + q, y, z + q - p, u(cell, 1), v(cell, 0));
    }

    /** A band of light on the ground, round and smooth at any size. */
    static void wave(Tessellator t, double y, double r, double wide, int c, double a) {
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
    static void tilted(Tessellator t, int cell, double y, double r, double round, double lean, int c, double a) {
        tilted(t, cell, y, 0, 0, r, round, lean, c, a);
    }

    static void tilted(Tessellator t, int cell, double y, double x, double z, double r, double round, double lean, int c, double a) {
        if (r <= 0 || a <= .01) return;
        colour(t, c, a);
        double w = Math.toRadians(round % 360), l = Math.toRadians(lean), cw = Math.cos(w), sw = Math.sin(w), cl = Math.cos(l), sl = Math.sin(l);
        for (int i = 0; i < 4; i++) {
            double p = i == 0 || i == 1 ? -r : r, q = i == 0 || i == 3 ? -r : r;
            double px = p * cl, py = p * sl;
            t.addVertexWithUV(x + px * cw - q * sw, y + py, z + px * sw + q * cw, u(cell, i < 2 ? 0 : 1), v(cell, i == 0 || i == 3 ? 0 : 1));
        }
    }

    /** Always faces the player. */
    static void board(Tessellator t, int cell, double x, double y, double z, double r, int c, double a) {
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
    static void beam(Tessellator t, double x, double y, double z, double high, double r, int c, double a, double turn) {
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
    static void streak(Tessellator t, double x, double y, double z, double r, double high, int c, double a) {
        if (a <= .01) return;
        colour(t, c, a);
        double w = Math.toRadians(RenderManager.instance.playerViewY), p = r * Math.cos(w), q = r * Math.sin(w);
        t.addVertexWithUV(x - p, y, z - q, u(STREAK, 0), v(STREAK, 0));
        t.addVertexWithUV(x + p, y, z + q, u(STREAK, 1), v(STREAK, 0));
        t.addVertexWithUV(x + p, y + high, z + q, u(STREAK, 1), v(STREAK, 1));
        t.addVertexWithUV(x - p, y + high, z - q, u(STREAK, 0), v(STREAK, 1));
    }

    /** A thin line of light: two crossed sheets. */
    static void line(Tessellator t, double[] a, double[] b, double r, int c, double alpha) {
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
    static void bolt(Tessellator t, double x0, double y0, double z0, double x1, double y1, double z1, long seed, double r, int c) {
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
