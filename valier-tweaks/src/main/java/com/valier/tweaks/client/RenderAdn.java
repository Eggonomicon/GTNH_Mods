package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.adn.BlockAdn;
import com.valier.tweaks.adn.TileAdn;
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
