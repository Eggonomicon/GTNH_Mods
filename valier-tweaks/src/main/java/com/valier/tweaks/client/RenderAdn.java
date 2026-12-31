package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.adn.BlockAdn;
import com.valier.tweaks.adn.TileAdn;
import com.valier.tweaks.adn.TileSentinel;
import com.valier.tweaks.adn.TileVault;
import com.valier.tweaks.client.art.ArtModel;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * 2.25.0: the Arcane Dimensional Network's blocks. Their bodies, and the folios in a Vault, are part of the chunk; what
 * moves and glows is drawn while their network has its Loom.
 */
public class RenderAdn extends TileEntitySpecialRenderer implements ISimpleBlockRenderingHandler {

    private static ArtModel model(int kind) {
        return ArtModel.of(BlockAdn.IDS[Math.max(0, Math.min(BlockAdn.KINDS - 1, kind))]);
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        TileAdn t = (TileAdn) te;
        ArtModel m = model(t.kind());
        if (m != null) m.live(t.getWorldObj(), t.xCoord, t.yCoord, t.zCoord, x, y, z, partial, ArtModel.facing(t.facing), false, t.on, 0);
        if (t instanceof TileSentinel) front((TileSentinel) t, x + .5, y + .5, z + .5);
    }

    private static final java.util.Map<String, Object[]> ICONS = new java.util.HashMap<>();

    /** What a Sentinel watches, on its pane: as a barrel's label, only near and from before it. */
    private static void front(TileSentinel t, double x, double y, double z) {
        if (t.shows == null || x * x + y * y + z * z > 256) return;
        net.minecraftforge.common.util.ForgeDirection d = net.minecraftforge.common.util.ForgeDirection.getOrientation(t.facing);
        if (-x * d.offsetX - z * d.offsetZ <= .4) return;
        if (t.text == null) {
            boolean mb = t.shows instanceof net.minecraftforge.fluids.FluidStack;
            t.text = mb && t.amount >= 1000 ? RenderBarrel.text(t.amount / 1000) + " B" : RenderBarrel.text(t.amount) + (mb ? " mB" : "");
            t.rateText = t.rate == 0 ? "" : (t.rate > 0 ? "+" : "-") + RenderBarrel.text(Math.abs(t.rate)) + "/min";
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        net.minecraft.client.gui.FontRenderer font = mc.fontRenderer;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(RenderBarrel.angle(t.facing), 0, 1, 0);
        GL11.glTranslated(0, 0, .5 - 2.05 / 16);
        net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, 240, 240); // a lit pane
        if (t.shows instanceof net.minecraft.item.ItemStack) RenderBarrel.flat(mc, font, (net.minecraft.item.ItemStack) t.shows, 0, .085, .36F);
        else {
            GL11.glPushMatrix();
            GL11.glTranslated(0, .085, 0);
            GL11.glScaled(.36 / 16, -.36 / 16, 1);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_CULL_FACE);
            if (t.shows instanceof net.minecraftforge.fluids.FluidStack) TankArt.fluid((net.minecraftforge.fluids.FluidStack) t.shows, -8, -8, 8, 8, 16, false, 0);
            else TankArt.aspect(ICONS.computeIfAbsent((String) t.shows, com.valier.tweaks.storage.Essence::aspectIcon), -8, -8, 8, 8, false, 0);
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glColor4f(1, 1, 1, 1);
            GL11.glPopMatrix();
        }
        line(font, t.text, -.115, .0125F, 0xFFFFFF);
        if (!t.rateText.isEmpty()) line(font, t.rateText, -.225, .009F, t.rate > 0 ? 0x90FFB0 : 0xFFB0A0);
        GL11.glPopMatrix();
    }

    private static void line(net.minecraft.client.gui.FontRenderer font, String text, double y, float size, int colour) {
        int w = Math.max(1, font.getStringWidth(text));
        float s = Math.min(size, .58F / w);
        GL11.glPushMatrix();
        GL11.glTranslated(0, y, .002);
        GL11.glScalef(s, -s, s);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        font.drawString(text, -w / 2, 0, colour);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glPopMatrix();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int id, RenderBlocks rb) {
        if (rb.hasOverrideBlockTexture()) { // cracks while it is broken
            rb.setRenderBounds(0, 0, 0, 1, 1, 1);
            return rb.renderStandardBlock(block, x, y, z);
        }
        ArtModel m = model(w.getBlockMetadata(x, y, z));
        if (m == null) return false;
        TileEntity te = w.getTileEntity(x, y, z);
        ArtModel.Pose p = ArtModel.facing(te instanceof TileAdn ? ((TileAdn) te).facing : 2);
        int light = block.getMixedBrightnessForBlock(w, x, y, z);
        m.inChunk(p, x, y, z, light);
        if (te instanceof TileVault) for (int i = 0; i < TileVault.SIZE; i++) if (((TileVault) te).looks[i] > 0) {
            ArtModel f = ArtModel.of("folio_socket_" + i);
            if (f != null) f.inChunk(p, x, y, z, light);
        }
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int id, RenderBlocks rb) {
        ArtModel m = model(meta);
        if (m == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(-.5F, -.5F, -.5F);
        m.item(BlockAdn.IDS[Math.max(0, Math.min(BlockAdn.KINDS - 1, meta))]);
        GL11.glPopMatrix();
    }

    @Override
    public boolean shouldRender3DInInventory(int id) {
        return true;
    }

    @Override
    public int getRenderId() {
        return BlockAdn.renderId;
    }
}
