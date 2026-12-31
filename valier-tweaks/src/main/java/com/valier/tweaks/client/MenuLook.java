package com.valier.tweaks.client;

import java.io.File;

import net.minecraft.client.renderer.Tessellator;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.Loader;

/**
 * 2.29.0: the two looks of our menus: <b>light</b>, the game's grey panels, and <b>arcane</b>, the violet stone, gold rims
 * and teal light of our blocks. Each player's own choice, kept in {@code config/valier-ui.cfg} under {@code uiTheme}: the
 * setting Valier Magic's menus read as well ({@code light} or {@code dark}, which is arcane here), so one click changes both
 * mods. The file is looked at (its date only) when a menu of ours opens; nothing here runs outside a menu, or on a server.
 */
public final class MenuLook {

    static final int HULL = 0xFF2A2338, HULL_UP = 0xFF3A3050, JOIN = 0xFF322942, LINE = 0xFF15101E, GOLD = 0xFFD08E29, BRIGHT = 0xFFF1BC4D,
        DARK = 0xFF8E5518, PIT = 0xFF1A1426, CELL = 0xFF3A314C, EDGE = 0xFF4A3F60, LIT = 0xFF5C4F78, LIGHT = 0xFF34E6D2;

    private static final String FILE = "valier-ui.cfg", CATEGORY = "ui", KEY = "uiTheme";
    private static boolean arcane;
    private static File file;
    private static long seen = -1;

    private MenuLook() {}

    public static boolean arcane() {
        return arcane;
    }

    /** A menu opens: reads the setting when its file is new or has changed. */
    static void refresh() {
        if (file == null) file = new File(
            Loader.instance()
                .getConfigDir(),
            FILE);
        if (file.lastModified() != seen) use(null);
    }

    /** The other look, for every menu, from now on. */
    static void turn() {
        use(!arcane);
    }

    /** Reads the setting, or writes it. A file that can't be read or written leaves the look to this session. */
    private static void use(Boolean want) {
        if (want != null) arcane = want;
        try {
            Configuration c = new Configuration(file);
            Property p = c.get(
                CATEGORY,
                KEY,
                "light",
                "The look of every Valier menu: light (standard Minecraft) or dark (slate and brass). One setting for all "
                    + "Valier mods.",
                new String[] { "light", "dark" });
            p.setLanguageKey("valier.config.uiTheme");
            if (want == null) arcane = "dark".equalsIgnoreCase(
                p.getString()
                    .trim());
            else p.set(arcane ? "dark" : "light");
            if (c.hasChanged()) c.save();
        } catch (RuntimeException e) {
            ValierTweaks.LOG.warn("The menu look in config/" + FILE + " can't be kept: " + e);
        }
        seen = file.lastModified();
    }

    // ---- colours -------------------------------------------------------------------------------------------------------

    /** Text written for the grey panel, for the violet one: greys turn pale, dark colours keep their hue and light up. */
    static int ink(int rgb) {
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255, top = Math.max(r, Math.max(g, b));
        if (top == 0 || (3 * r + 6 * g + b) / 10 > 0x90) return rgb;
        if (top - Math.min(r, Math.min(g, b)) < 24) {
            int v = Math.max(0xA8, Math.min(0xF8, 0xF8 - (g - 0x40) * 5 / 4));
            return v - 14 << 16 | v - 26 << 8 | v;
        }
        return 102 + r * 153 / top << 16 | 102 + g * 153 / top << 8 | 102 + b * 153 / top;
    }

    /** A grey the game's panels are made of, as the violet one has it; any other colour as it is. */
    static int fill(int argb) {
        switch (argb) {
            case 0xFF000000:
            case 0xFF202020:
            case 0xFF373737:
                return LINE;
            case 0xFFFFFFFF:
                return EDGE;
            case 0xFF8B8B8B: // an arrow not filled yet
                return 0xFF6A5C8C;
            case 0xFFC6C6C6:
                return JOIN;
            case 0xFFA4A4A4:
                return 0xFF211A2E;
            case 0xFF6A6A6A:
                return 0xFF8E7FB0;
            default:
                return argb;
        }
    }

    // ---- the panel ----------------------------------------------------------------------------------------------------

    private static void rect(int x0, int y0, int x1, int y1, int argb) {
        net.minecraft.client.gui.Gui.drawRect(x0, y0, x1, y1, argb);
    }

    /** How strongly the gems shine now, 0 to 1: a slow breath. */
    static float breath() {
        return .5F + .5F * (float) Math.sin(System.currentTimeMillis() % 4000 / 4000.0 * 2 * Math.PI);
    }

    static int glow(float f) {
        int r = (int) (0x1C + (0x7C - 0x1C) * f), g = (int) (0x92 + (0xFF - 0x92) * f), b = (int) (0x8E + (0xF0 - 0x8E) * f);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** The violet panel in its gold rim: gems that breathe at the corners, and a spark of light that goes round. */
    static void panel(int x, int y, int w, int h) {
        rect(x + 1, y, x + w - 1, y + h, LINE);
        rect(x, y + 1, x + w, y + h - 1, LINE);
        rect(x + 1, y + 1, x + w - 1, y + h - 1, GOLD);
        rect(x + 1, y + 1, x + w - 2, y + 2, BRIGHT);
        rect(x + 1, y + 1, x + 2, y + h - 2, BRIGHT);
        rect(x + 2, y + h - 2, x + w - 1, y + h - 1, DARK);
        rect(x + w - 2, y + 2, x + w - 1, y + h - 1, DARK);
        spark(x + 1, y + 1, w - 2, h - 2);
        rect(x + 3, y + 3, x + w - 3, y + h - 3, LINE);
        fade(x + 4, y + 4, x + w - 4, y + h - 4, HULL_UP, HULL);
        int light = glow(breath());
        for (int i = 0; i < 4; i++) {
            int cx = i % 2 == 0 ? x : x + w - 6, cy = i < 2 ? y : y + h - 6;
            rect(cx, cy, cx + 6, cy + 6, LINE);
            rect(cx + 1, cy + 1, cx + 5, cy + 5, BRIGHT);
            rect(cx + 2, cy + 2, cx + 4, cy + 4, light);
        }
        if (w < 120) return;
        int m = x + w / 2; // the crest on the upper rim
        rect(m - 12, y - 1, m + 12, y + 4, LINE);
        rect(m - 7, y - 3, m + 7, y + 4, LINE);
        rect(m - 11, y, m + 11, y + 3, GOLD);
        rect(m - 6, y - 2, m + 6, y + 3, BRIGHT);
        rect(m - 3, y - 1, m + 3, y + 2, LINE);
        rect(m - 2, y - 1, m + 2, y + 2, light);
    }

    /** A short light on its way round the rim (w x h, two wide), once in nine seconds. */
    private static void spark(int x, int y, int w, int h) {
        int round = 2 * (w + h), at = (int) (System.currentTimeMillis() % 9000 * round / 9000);
        for (int i = 0; i < 12; i++) {
            int d = (at + i) % round, px, py;
            if (d < w) {
                px = x + d;
                py = y;
            } else if (d < w + h) {
                px = x + w - 2;
                py = y + d - w;
            } else if (d < 2 * w + h) {
                px = x + w - 1 - (d - w - h);
                py = y + h - 2;
            } else {
                px = x;
                py = y + h - 1 - (d - 2 * w - h);
            }
            boolean flat = d < w || d >= w + h && d < 2 * w + h;
            rect(px, py, px + (flat ? 1 : 2), py + (flat ? 2 : 1), (i + 1) * 20 << 24 | 0xB8FFF4);
        }
    }

    /** From one colour above to another below (the game's own is not for static callers). */
    private static void fade(int x0, int y0, int x1, int y1, int above, int below) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glShadeModel(GL11.GL_SMOOTH);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorOpaque_I(above & 0xFFFFFF);
        t.addVertex(x1, y0, 0);
        t.addVertex(x0, y0, 0);
        t.setColorOpaque_I(below & 0xFFFFFF);
        t.addVertex(x0, y1, 0);
        t.addVertex(x1, y1, 0);
        t.draw();
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
    }
}
