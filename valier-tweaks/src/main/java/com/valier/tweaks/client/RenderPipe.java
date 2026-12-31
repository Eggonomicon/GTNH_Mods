package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.pipe.BlockConduit;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.PipeKind;
import com.valier.tweaks.pipe.TileConduit;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * Draws pipes into the chunk's mesh (no per-frame cost): light in a casing of runes ({@link ArcaneMesh}, 2.28.0), a cube
 * with a gem where pipes meet, and where one touches a block a plate with a ring in the colour of that face's mode. It
 * reads only the one number the server sends per pipe ({@link TilePipe#renderState}).
 */
public class RenderPipe implements ISimpleBlockRenderingHandler {

    static final float LO = BlockPipe.CORE_MIN, HI = BlockPipe.CORE_MAX, PLO = BlockPipe.PLATE_MIN, PHI = BlockPipe.PLATE_MAX,
        P = BlockPipe.PLATE;

    final int id;

    public RenderPipe(int id) {
        this.id = id;
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId, RenderBlocks rb) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileConduit && !rb.hasOverrideBlockTexture()) return ConduitRender.world((TileConduit) te, world, x, y, z, (BlockConduit) block, rb);
        BlockPipe pipe = (BlockPipe) block;
        if (rb.hasOverrideBlockTexture()) { // cracks while it is broken
            for (net.minecraft.util.AxisAlignedBB b : BlockPipe.boxes(te instanceof TilePipe ? ((TilePipe) te).renderState & 0xFFF : te instanceof TileConduit ? ((TileConduit) te).conn() : 0)) if (b != null) {
                rb.setRenderBounds(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
                rb.renderStandardBlock(block, x, y, z);
            }
            rb.setRenderBounds(0, 0, 0, 1, 1, 1);
            return true;
        }
        int s = te instanceof TilePipe ? ((TilePipe) te).renderState : 0, tier = world.getBlockMetadata(x, y, z);
        int blocks = s >> 6 & 63, arms = (s | blocks) & 63;
        ArcaneMesh m = ArcaneMesh.in(world, block, x, y, z);
        if (blocks == 0 && (arms == 3 || arms == 12 || arms == 48)) { // straight on
            int axis = arms == 3 ? 1 : arms == 12 ? 2 : 0;
            m.run(pipe.kind, axis, 0, 1);
            m.collar(axis, tier);
            return true;
        }
        m.hub(pipe.kind, tier, arms);
        for (int side = 0; side < 6; side++) {
            if ((arms >> side & 1) == 0) continue;
            boolean toBlock = (blocks >> side & 1) != 0, high = (side & 1) == 1;
            double end = toBlock ? 1 - P : 1;
            m.run(pipe.kind, ArcaneMesh.AXIS[side], high ? HI : 1 - end, high ? end : LO);
            if (!toBlock) continue;
            FaceMode f = FaceMode.of(s >> (12 + 3 * side) & 7);
            double[][] plate = ArcaneMesh.arm(side, PLO, PHI, 1 - P, 1), ring = ArcaneMesh.arm(side, 4 / 16D, 12 / 16D, 1 - 1.75 * P, 1 - P);
            m.plate(side, plate[0], plate[1], ring[0], ring[1], f == FaceMode.OFF ? 0 : f.colour);
        }
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks rb) {
        if (block instanceof BlockConduit) {
            ConduitRender.item((BlockConduit) block, meta, rb);
            return;
        }
        PipeKind k = ((BlockPipe) block).kind; // a length of it, with its collar
        GL11.glPushMatrix();
        GL11.glScalef(1, 1.35F, 1.35F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        ArcaneMesh m = new ArcaneMesh(0, 0, 0, -1);
        m.run(k, 0, 0, 1);
        m.collar(0, meta);
        t.draw();
        GL11.glPopMatrix();
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return id;
    }
}
