package com.valier.tweaks.client;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameData;

/**
 * {@code gradlew runClient -PvalierDevClient=wiki} (2.26.0): draws our own things as they look in a slot, for the web wiki
 * (tools/wiki). VALIER_WIKI_ITEMS names a list (id:damage, one a line); the pictures go to run/client/wiki-icons.
 */
public final class DevWiki {

    static final boolean ENABLED = "wiki".equalsIgnoreCase(System.getProperty("valiertweaks.devclient"));
    private static final int SIZE = 96;
    private int wait;

    static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new DevWiki());
    }

    @SubscribeEvent
    public void onTick(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            if (mc.currentScreen instanceof GuiMainMenu && ++wait == 20) {
                mc.launchIntegratedServer("valier-devwiki", "valier-devwiki", new WorldSettings(1, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT));
                wait = 0;
            }
            return;
        }
        if (mc.thePlayer == null || ++wait != 60) return;
        int n = 0;
        try {
            File to = new File(mc.mcDataDir, "wiki-icons");
            to.mkdirs();
            List<String> want = new ArrayList<>(Files.readAllLines(new File(System.getenv("VALIER_WIKI_ITEMS")).toPath(), StandardCharsets.UTF_8));
            Framebuffer f = new Framebuffer(SIZE, SIZE, true);
            for (String l : want) {
                int at = l.lastIndexOf(':');
                Item i = at < 1 ? null
                    : GameData.getItemRegistry()
                        .getObject(l.substring(0, at));
                if (i == null) continue;
                ItemStack s = new ItemStack(i, 1, Integer.parseInt(l.substring(at + 1)));
                try {
                    draw(mc, f, s, new File(to, l.replace(':', '-') + ".png"));
                    n++;
                } catch (RuntimeException e) {
                    ValierTweaks.LOG.error("[DevWiki] " + l, e);
                }
            }
        } catch (IOException e) {
            ValierTweaks.LOG.error("[DevWiki]", e);
        }
        ValierTweaks.LOG.info("[DevWiki] {} icons", n);
        mc.shutdown();
    }

    private static void draw(Minecraft mc, Framebuffer f, ItemStack s, File to) throws IOException {
        f.setFramebufferColor(0, 0, 0, 0);
        f.framebufferClear();
        f.bindFramebuffer(true);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glOrtho(0, 16, 16, 0, 1000, 3000);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glPushMatrix();
        GL11.glLoadIdentity();
        GL11.glTranslatef(0, 0, -2000);
        RenderHelper.enableGUIStandardItemLighting();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(1, 1, 1, 1);
        RenderItem r = new RenderItem();
        try {
            r.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), s, 0, 0);
        } finally {
            RenderHelper.disableStandardItemLighting();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
        }
        ByteBuffer b = BufferUtils.createByteBuffer(SIZE * SIZE * 4);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, b);
        BufferedImage p = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            int k = (y * SIZE + x) * 4;
            p.setRGB(x, SIZE - 1 - y, (b.get(k + 3) & 255) << 24 | (b.get(k) & 255) << 16 | (b.get(k + 1) & 255) << 8 | b.get(k + 2) & 255);
        }
        ImageIO.write(p, "png", to);
        mc.getFramebuffer()
            .bindFramebuffer(true);
    }
}
