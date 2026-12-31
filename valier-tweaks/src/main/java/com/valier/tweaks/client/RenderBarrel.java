package com.valier.tweaks.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.tweaks.storage.TileBarrel;

/**
 * A barrel's label: the item it holds and how many, on its front. Cheap by design: only barrels within 16 blocks whose
 * front the player is in front of are drawn, and the count's text is made once per change, not per frame. Linked
 * barrels' counts are violet, void-overflow barrels' pink.
 */
public class RenderBarrel extends TileEntitySpecialRenderer {

    private static final double RANGE_SQ = 16 * 16;
    /** 2.4.4: the marks of a locked barrel (an iron door, as its menu's Lock button) and a voiding one (a lava bucket). */
    private static final net.minecraft.item.ItemStack LOCK_MARK = new net.minecraft.item.ItemStack(net.minecraft.init.Items.iron_door),
        VOID_MARK = new net.minecraft.item.ItemStack(net.minecraft.init.Items.lava_bucket);
    private static final RenderItem items = new RenderItem();

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (!(te instanceof TileBarrel)) return;
        TileBarrel t = (TileBarrel) te;
        if (t.shownItem == null || t.shownItem.getItem() == null) return;
        double cx = x + 0.5, cy = y + 0.5, cz = z + 0.5;
        if (cx * cx + cy * cy + cz * cz > RANGE_SQ) return;
        ForgeDirection d = ForgeDirection.getOrientation(t.facing);
        if (-cx * d.offsetX - cz * d.offsetZ <= 0.5) return; // the player isn't in front of its label
        if (t.label == null || t.labelFor != t.shownCount) {
            t.label = t.tier == com.valier.tweaks.storage.BarrelTier.CREATIVE ? "Endless" : text(t.shownCount);
            t.labelFor = t.shownCount;
        }
        // 2.4.4: Sci-fi's front has no label panel: a bigger item, the count (with a shadow) on its dark strip.
        boolean big = com.valier.tweaks.storage.BarrelSkin.bigFront(t.skin);
        double countY = big ? -0.235 : -0.27, markY = big ? -0.285 : -0.32;
        float itemSize = big ? 0.56F : 0.5F;
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRenderer;
        int light = te.getWorldObj()
            .getLightBrightnessForSkyBlocks(te.xCoord + d.offsetX, te.yCoord, te.zCoord + d.offsetZ, 0);
        GL11.glPushMatrix();
        GL11.glTranslated(cx, cy, cz);
        GL11.glRotatef(angle(t.facing), 0, 1, 0);
        GL11.glTranslated(0, 0, 0.5 + 0.003);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536f);
        // The item, flat, half a block wide (Sci-fi: a little more), a little above the middle.
        flat(mc, font, t.shownItem, 0, 0.1, itemSize);
        // 2.5.1: an item holding Thaumcraft aspects: its aspect's icon on the item's upper left, its name over it.
        if (t.nameFor != t.shownItem) {
            t.nameFor = t.shownItem;
            t.essenceName = com.valier.tweaks.storage.Essence.aspects(t.shownItem) == null ? null
                : com.valier.tweaks.storage.Essence.name(t.shownItem);
            t.essenceIcon = t.essenceName == null ? null : com.valier.tweaks.storage.Essence.icon(t.shownItem);
        }
        if (t.essenceIcon != null) {
            float h = itemSize / 2;
            aspect(mc, t.essenceIcon, -h + itemSize * 0.12, 0.1 + h - itemSize * 0.12, itemSize * 0.42);
        }
        if (t.essenceName != null) name(font, t.essenceName, big ? 0.455 : 0.425, big);
        // 2.4.4: small marks in the bottom corners, beside the count: locked (left), voiding (right). Only these barrels.
        if (t.shownLocked) flat(mc, font, LOCK_MARK, -0.30, markY, 0.13F);
        if (t.shownVoid) flat(mc, font, VOID_MARK, 0.30, markY, 0.13F);
        // The count under it.
        GL11.glTranslated(0, countY, 0.001);
        float ts = 0.0125F;
        GL11.glScalef(ts, -ts, ts);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        int colour = !t.shownChannel.isEmpty() ? 0xE6A0FF : t.shownVoid ? 0xFFB0B0 : 0xFFFFFF;
        if (big) font.drawStringWithShadow(t.label, -font.getStringWidth(t.label) / 2, 0, colour);
        else font.drawString(t.label, -font.getStringWidth(t.label) / 2, 0, colour);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    /** An item drawn flat on the face, centred at (x, y) and size wide (in blocks). */
    static void flat(Minecraft mc, FontRenderer font, net.minecraft.item.ItemStack stack, double x, double y, float size) {
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, 0);
        float s = size / 16F;
        GL11.glScalef(s, -s, 0.0005F);
        GL11.glTranslatef(-8, -8, 0);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        RenderHelper.enableGUIStandardItemLighting();
        items.renderItemAndEffectIntoGUI(font, mc.getTextureManager(), stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    /** A line of text centred at the top of the label (its top at y), shrunk to fit the face. */
    private static void name(FontRenderer font, String text, double y, boolean shadow) {
        int w = Math.max(1, font.getStringWidth(text));
        float ts = Math.min(0.0075F, 0.82F / w);
        GL11.glPushMatrix();
        GL11.glTranslated(0, y, 0.002);
        GL11.glScalef(ts, -ts, ts);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        if (shadow) font.drawStringWithShadow(text, -w / 2, 0, 0xFFFFFF);
        else font.drawString(text, -w / 2, 0, 0xFFFFFF);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    /** A Thaumcraft aspect's icon ({image, colour, blend}), size wide, centred at (x, y), in front of the item. */
    private static void aspect(Minecraft mc, Object[] icon, double x, double y, double size) {
        int c = (Integer) icon[1], blend = (Integer) icon[2];
        mc.getTextureManager()
            .bindTexture((net.minecraft.util.ResourceLocation) icon[0]);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, 0.002);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, blend == 1 ? GL11.GL_ONE : GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(false);
        GL11.glColor4f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F, 1F);
        double h = size / 2;
        net.minecraft.client.renderer.Tessellator q = net.minecraft.client.renderer.Tessellator.instance;
        q.startDrawingQuads();
        q.addVertexWithUV(-h, -h, 0, 0, 1);
        q.addVertexWithUV(h, -h, 0, 1, 1);
        q.addVertexWithUV(h, h, 0, 1, 0);
        q.addVertexWithUV(-h, h, 0, 0, 0);
        q.draw();
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    /** The turn (degrees about Y) that points +Z out of the label's face. */
    static float angle(int facing) {
        switch (facing) {
            case 2:
                return 180F;
            case 4:
                return 270F;
            case 5:
                return 90F;
            default:
                return 0F;
        }
    }

    static String text(long n) {
        if (n >= 10_000_000_000_000_000L) return (n / 1_000_000_000_000_000L) + "P";
        if (n >= 10_000_000_000_000L) return (n / 1_000_000_000_000L) + "T";
        if (n >= 10_000_000_000L) return (n / 1_000_000_000L) + "G";
        if (n >= 10_000_000L) return (n / 1_000_000L) + "M";
        if (n >= 100_000L) return (n / 1000L) + "k";
        return String.format("%,d", n);
    }
}
