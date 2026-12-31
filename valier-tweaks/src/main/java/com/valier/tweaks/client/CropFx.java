package com.valier.tweaks.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.farming.registries.CropRegistry;
import com.valier.tweaks.machine.TileGrandMachine;

import cpw.mods.fml.common.Loader;

/** 2.27.0: what grows in the Everbloom Conservatory's beds, in the crops' own pictures: they come up, ripen and are cut, row after row. */
public final class CropFx {

    private static final Map<String, IIcon[]> KNOWN = new HashMap<>();
    private static final IIcon[] NONE = {};
    /** Ticks from one harvest of a plant to the next, at no overclock. */
    private static final double ROUND = 240;

    private CropFx() {}

    /** The picture client has no CropsNH: env VALIER_CROPS is a folder of folders of pictures, and their names are the crops. */
    public static final class Pictured {

        private static final String DIR = System.getenv("VALIER_CROPS");

        static String[] names() {
            String[] l = DIR == null ? null : new java.io.File(DIR).list();
            if (l == null) return new String[0];
            java.util.Arrays.sort(l);
            return l;
        }

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void stitch(net.minecraftforge.client.event.TextureStitchEvent.Pre e) {
            if (e.map.getTextureType() != 0) return;
            for (String n : names()) {
                IIcon[] l = new IIcon[4];
                for (int i = 0; i < 4; i++) {
                    java.io.File f = new java.io.File(new java.io.File(DIR, n), (i + 1) + ".png");
                    String id = "valiertweaks:crop/" + n + "/" + i;
                    e.map.setTextureEntry(id, new net.minecraft.client.renderer.texture.TextureAtlasSprite(id) {

                        @Override
                        public boolean hasCustomLoader(net.minecraft.client.resources.IResourceManager m, net.minecraft.util.ResourceLocation at) {
                            return true;
                        }

                        @Override
                        public boolean load(net.minecraft.client.resources.IResourceManager m, net.minecraft.util.ResourceLocation at) {
                            try {
                                java.awt.image.BufferedImage im = javax.imageio.ImageIO.read(f);
                                java.awt.image.BufferedImage[] mips = new java.awt.image.BufferedImage[1 + Minecraft.getMinecraft().gameSettings.mipmapLevels];
                                mips[0] = im;
                                loadSprite(mips, null, false);
                                return false;
                            } catch (Exception x) {
                                return true;
                            }
                        }
                    });
                    l[i] = e.map.getTextureExtry(id);
                }
                KNOWN.put(n, l);
            }
        }
    }

    private static IIcon[] of(String id) {
        IIcon[] l = KNOWN.get(id);
        if (l != null) return l;
        l = NONE;
        if (Loader.isModLoaded("cropsnh")) try {
            ICropCard c = CropRegistry.instance.get(id);
            IIcon[] got = c == null ? null : c.getSprites();
            if (got != null && got.length > 0) l = got;
        } catch (RuntimeException | LinkageError none) {}
        for (IIcon i : l) if (i == null) return l = NONE; // not there yet
        KNOWN.put(id, l);
        return l;
    }

    /** The hall's middle is the origin; f its front. */
    static void draw(TileGrandMachine b, ForgeDirection f, double time) {
        if (b.shownRows == null || b.shownRows.isEmpty()) return;
        String[] rows = b.shownRows.split(";");
        int boost = b.shownFire ? b.shownLevel & 7 : 0;
        Minecraft.getMinecraft().renderEngine.bindTexture(TextureMap.locationBlocksTexture);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, .1F);
        GL11.glDepthMask(true);
        int sky = b.getWorldObj().getLightBrightnessForSkyBlocks(b.xCoord - 4 * f.offsetX, b.yCoord + 2, b.zCoord - 4 * f.offsetZ, b.shownFire ? 12 : 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, sky & 0xFFFF, sky >> 16);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setNormal(0, 1, 0);
        t.setBrightness(sky);
        t.setColorOpaque_F(1, 1, 1);
        for (int bed = 0; bed < rows.length && bed < HallFx.BEDS.length; bed++) {
            IIcon[] l = of(rows[bed]);
            if (l.length == 0) continue;
            for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) {
                double right = HallFx.BEDS[bed][0] + (i - 1.5) * .62, back = HallFx.BEDS[bed][1] + (j - 1) * .6;
                double grown = b.shownFire ? (time * (1 + boost) / ROUND + (bed * 5 + i * 3 + j * 7) / 23.0) % 1 : .6;
                int stage = Math.min(l.length - 1, (int) (Math.min(.999, grown * 1.25) * l.length));
                double tall = .55 + .22 * Math.min(1, grown * 1.25), sway = b.shownFire ? .035 * Math.sin(time * .05 + bed + i * 1.3 + j) : 0;
                plant(t, l[stage], HallFx.at(f, right, back, true), 1.24, HallFx.at(f, right, back, false), tall, sway);
            }
        }
        t.draw();
    }

    private static void plant(Tessellator t, IIcon c, double x, double y, double z, double s, double sway) {
        double h = s / 2 * .9, u0 = c.getMinU(), u1 = c.getMaxU(), v0 = c.getMinV(), v1 = c.getMaxV();
        for (int i = 0; i < 2; i++) {
            double dz = i == 0 ? h : -h;
            t.addVertexWithUV(x - h, y, z - dz, u0, v1);
            t.addVertexWithUV(x + h, y, z + dz, u1, v1);
            t.addVertexWithUV(x + h + sway, y + s, z + dz + sway, u1, v0);
            t.addVertexWithUV(x - h + sway, y + s, z - dz + sway, u0, v0);
        }
    }
}
