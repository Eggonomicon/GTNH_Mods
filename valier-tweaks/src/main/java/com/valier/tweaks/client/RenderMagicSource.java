package com.valier.tweaks.client;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.machine.TileMagicSource;

/** 2.18.0: the crystal and rune circle floating over an Ember Well or Aetheric Condenser (the chosen aspect's colour). */
public class RenderMagicSource extends TileEntitySpecialRenderer {

    static final int[] COLOUR = { 0xFFF080, 0xFF6A20, 0x40B8FF, 0x50D050, 0xE8E8FF, 0x7A6A8A };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (x * x + y * y + z * z > 48 * 48) return;
        TileMagicSource s = (TileMagicSource) te;
        float time = (s.getWorldObj()
            .getTotalWorldTime() % 24000) + partial + (s.xCoord * 7 + s.zCoord * 13 & 63);
        int c = s.kind() == TileMagicSource.WELL ? 0xFF8A20 : COLOUR[Math.max(0, Math.min(5, s.shownAspect))];
        float speed = s.shownBlocked ? .2F : s.shownFast ? 4 : 1;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glPushMatrix();
        GL11.glTranslated(x + .5, y + 1.18 + .05 * Math.sin(time * .07), z + .5);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GL11.glPushMatrix();
        GL11.glRotatef(time * speed * 1.5F, 0, 1, 0);
        MachineMesh.bind(MachineMesh.GLOW);
        MachineMesh.start();
        MachineMesh.colour(c);
        MachineMesh.tube(1, 0, 0, 0, 0, .16, .002, .13, 6, false, false);
        MachineMesh.tube(1, 0, 0, 0, .16, .30, .13, .12, 6, false, false);
        MachineMesh.tube(1, 0, 0, 0, .30, .52, .12, .002, 6, false, false);
        MachineMesh.end();
        GL11.glPopMatrix();
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE, 1, 0);
        GL11.glDepthMask(false);
        GL11.glTranslated(0, .05, 0);
        GL11.glRotatef(90, 1, 0, 0);
        GL11.glRotatef(-time * speed, 0, 0, 1);
        MachineMesh.bind(MachineMesh.CIRCLE);
        RenderArcaneBoiler.disc(Tessellator.instance, .48, s.shownBlocked ? .3F : .85F);
        GL11.glDepthMask(true);
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glColor4f(1, 1, 1, 1);
    }

    static void tick(TileMagicSource s) {
        Random r = s.getWorldObj().rand;
        if (s.shownBlocked || r.nextInt(s.shownFast ? 4 : 14) != 0) return;
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null || p.getDistanceSq(s.xCoord, s.yCoord, s.zCoord) > 32 * 32) return;
        s.getWorldObj()
            .spawnParticle(s.kind() == TileMagicSource.WELL ? "flame" : "witchMagic", s.xCoord + .2 + r.nextDouble() * .6, s.yCoord + 1.05,
                s.zCoord + .2 + r.nextDouble() * .6, 0, .03, 0);
    }
}
