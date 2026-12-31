package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.client.art.ArtModel;
import com.valier.tweaks.grid.BlockGrid;
import com.valier.tweaks.grid.TileGrid;
import com.valier.tweaks.grid.TileGridCell;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * The Grid's blocks, arcane since 2.28.0 ({@code tools/arcane_blocks.py}): each has light in its tier's colour and light in
 * its network's ({@link TileGrid#shownColour}, dark when it is on none), and a Cell a band of it for every quarter it
 * holds. All of that is in the chunk's mesh; only a Controller's orb and rings are drawn each frame, near by. Plugs and
 * points are half a block wide with an arm and a plate out to each energy block beside them (a neighbour changing redraws
 * them).
 */
public class RenderGrid extends TileEntitySpecialRenderer implements ISimpleBlockRenderingHandler {

    /** LV to UXV. */
    static final int[] TIERS = { 0xC8C8D8, 0x54F0F0, 0xFFB020, 0xD060F0, 0x6C74FF, 0xFF78FF, 0xFF6464, 0x20DCD0, 0xFF3448, 0x64FF64, 0x28D878, 0xFFFF60, 0xFFFFFF };
    static final int NO_NET = 0x3A3150, SHOWN = 0xB064FF;

    final int id;

    public RenderGrid(int id) {
        this.id = id;
    }

    private static ArtModel model(BlockGrid b) {
        return ArtModel.of(b.model());
    }

    static int tier(BlockGrid b, int meta) {
        return b.kind == TileGrid.CONTROLLER ? SHOWN : TIERS[Math.max(0, Math.min(TIERS.length - 1, meta))];
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int modelId, RenderBlocks rb) {
        BlockGrid g = (BlockGrid) block;
        if (rb.hasOverrideBlockTexture()) { // cracks while it is broken
            float lo = g.node() ? BlockGrid.CORE : 0;
            rb.setRenderBounds(lo, lo, lo, 1 - lo, 1 - lo, 1 - lo);
            rb.renderStandardBlock(block, x, y, z);
            rb.setRenderBounds(0, 0, 0, 1, 1, 1);
            return true;
        }
        ArtModel m = model(g);
        if (m == null) return false;
        TileEntity te = w.getTileEntity(x, y, z);
        int net = te instanceof TileGrid && ((TileGrid) te).shownColour >= 0 ? ((TileGrid) te).shownColour : NO_NET;
        int tier = tier(g, w.getBlockMetadata(x, y, z)), light = g.node() ? block.getMixedBrightnessForBlock(w, x, y, z) : around(w, block, x, y, z);
        m.inChunk(tier, net, ArtModel.facing(2), x, y, z, light);
        if (te instanceof TileGridCell) for (int i = 0; i < ((TileGridCell) te).shownLevel; i++) {
            ArtModel q = ArtModel.of("grid_cell_lit_" + i);
            if (q != null) q.inChunk(tier, net, ArtModel.facing(2), x, y, z, light);
        }
        int arms = g.arms(w, x, y, z);
        if (arms == 0) return true;
        ArcaneMesh a = new ArcaneMesh(x, y, z, light);
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) if ((arms & 1 << d.ordinal()) != 0) arm(a, d.ordinal(), tier);
        return true;
    }

    /** Light in a slim casing, and a gold plate on the block it feeds. */
    private static void arm(ArcaneMesh a, int side, int tier) {
        double px = 1 / 16D;
        double[][] in = ArcaneMesh.arm(side, 7 * px, 9 * px, 11.5 * px, 15 * px), out = ArcaneMesh.arm(side, 6.5 * px, 9.5 * px, 11.5 * px, 15 * px),
            plate = ArcaneMesh.arm(side, BlockGrid.PLATE, 1 - BlockGrid.PLATE, 15 * px, 1);
        a.along(ArcaneMesh.AXIS[side], in[0], in[1], ArcaneMesh.glow(), tier, true);
        a.along(ArcaneMesh.AXIS[side], out[0], out[1], ArcaneMesh.lane(), 0xFFFFFF, false);
        for (int dir = 0; dir < 6; dir++) if (dir != side) {
            if (ArcaneMesh.AXIS[dir] == ArcaneMesh.AXIS[side]) a.patch(dir, plate[0], plate[1], ArcaneMesh.joint(0), 7, 14, 0, 7, 0xFFFFFF, false);
            else a.patch(dir, plate[0], plate[1], ArcaneMesh.joint(0), 8, 13, 1, 2, 0xFFFFFF, false);
        }
    }

    /** The light round a full block, which has none itself. */
    static int around(IBlockAccess w, Block b, int x, int y, int z) {
        int sky = 0, lamp = 0;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int l = b.getMixedBrightnessForBlock(w, x + d.offsetX, y + d.offsetY, z + d.offsetZ);
            sky = Math.max(sky, l >> 16);
            lamp = Math.max(lamp, l & 0xFFFF);
        }
        return sky << 16 | lamp;
    }

    /** A Controller's orb and rings. */
    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        TileGrid t = (TileGrid) te;
        ArtModel m = ArtModel.of("grid_controller");
        if (m != null) m.live(SHOWN, t.shownColour >= 0 ? t.shownColour : NO_NET, t.getWorldObj(), t.xCoord, t.yCoord, t.zCoord, x, y, z, partial, t.shownColour >= 0);
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks rb) {
        BlockGrid g = (BlockGrid) block;
        ArtModel m = model(g);
        if (m == null) return;
        int tier = tier(g, meta);
        GL11.glPushMatrix();
        if (g.node()) GL11.glScalef(1.5F, 1.5F, 1.5F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        m.item(tier, SHOWN);
        if (g.kind == TileGrid.CELL) for (int i = 0; i < 4; i++) {
            ArtModel q = ArtModel.of("grid_cell_lit_" + i);
            if (q != null) q.item(tier, SHOWN);
        }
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
