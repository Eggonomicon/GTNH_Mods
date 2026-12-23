package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.valier.tweaks.pipe.BlockConduit;
import com.valier.tweaks.pipe.BlockPipe;
import com.valier.tweaks.pipe.FaceMode;
import com.valier.tweaks.pipe.TileConduit;
import com.valier.tweaks.pipe.TilePipe;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * Draws pipes into the chunk's mesh (no per-frame cost): a core, an arm to each joined side, and where an arm touches a
 * block a plate in the colour of that face's mode. It reads only the one number the server sends per pipe
 * ({@link TilePipe#renderState}).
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
        if (te instanceof TileConduit) return conduit((TileConduit) te, x, y, z, block, rb);
        int s = te instanceof TilePipe ? ((TilePipe) te).renderState : 0;
        BlockPipe pipe = (BlockPipe) block;
        IIcon icon = block.getIcon(0, world.getBlockMetadata(x, y, z));
        rb.setOverrideBlockTexture(icon);
        rb.setRenderBounds(LO, LO, LO, HI, HI, HI);
        rb.renderStandardBlock(block, x, y, z);
        for (int side = 0; side < 6; side++) {
            boolean toPipe = (s >> side & 1) != 0, toBlock = (s >> (6 + side) & 1) != 0;
            if (!toPipe && !toBlock) continue;
            float end = toBlock ? 1 - P : 1;
            arm(rb, side, LO, HI, HI, end);
            rb.renderStandardBlock(block, x, y, z);
            if (toBlock) {
                FaceMode m = FaceMode.of(s >> (12 + 3 * side) & 7);
                int c = m == FaceMode.OFF ? 0x606060 : m.colour;
                rb.setOverrideBlockTexture(pipe.plate);
                arm(rb, side, PLO, PHI, 1 - P, 1);
                rb.renderStandardBlockWithColorMultiplier(block, x, y, z, (c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F,
                    (c & 255) / 255F);
                rb.setOverrideBlockTexture(icon);
            }
        }
        rb.clearOverrideBlockTexture();
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
        return true;
    }

    // ---- 2.16.0: conduits, a slim bundle --------------------------------------------------------------------------

    /**
     * Strands: 0 items, 1 liquid, 2 essentia, 3 gas; each 2 px, in a 2 x 2 bundle across its arm (first and second
     * cross axis), always in the same place so they line up from block to block. Liquid and gas are the fluids lane.
     */
    static final float S0 = 5 / 16F, S1 = 9 / 16F, SW = 2 / 16F, RING = 1 / 16F, C0 = 4 / 16F, C1 = 12 / 16F;
    static final float[] SA = { S0, S1, S0, S1 }, SB = { S1, S1, S0, S0 };
    static final int[] LANE = { 0, 1, 2, 1 };
    static final int ITEMS = 0xE6A43C, LIQUID = 0x3A70E0, ESSENTIA = 0xA258EC, GAS = 0xCDE8EE;

    /** Which strands show: a lane's only while its network touches a block; the gas strand once a gas has flowed. */
    static boolean[] visible(int used, int liquid, int gas) {
        boolean[] v = new boolean[4];
        if (used <= 0) { // not known yet, or nothing touches a block anywhere: the plain bundle
            v[0] = v[1] = v[2] = true;
            v[3] = gas >= 0;
            return v;
        }
        boolean fluids = (used & 2) != 0;
        v[0] = (used & 1) != 0;
        v[2] = (used & 4) != 0;
        v[3] = fluids && gas >= 0;
        v[1] = fluids && (liquid >= 0 || gas < 0);
        return v;
    }

    /**
     * 2.16.0: a conduit as a slim bundle: one strand per kind in use (items amber, essentia violet, the liquid and the
     * gas as the fluid last carried), a small core where arms meet (a collar on a straight run) in the tier's colour,
     * and where it meets a block a square plate, each strand ringed there in the colour of its face's mode.
     */
    boolean conduit(TileConduit c, int x, int y, int z, Block block, RenderBlocks rb) {
        int[] s = new int[TileConduit.LANES.length];
        int conn = 0;
        for (int i = 0; i < s.length; i++) {
            s[i] = c.renderState(TileConduit.LANES[i]);
            conn |= s[i] & 0xFFF;
        }
        BlockConduit bc = (BlockConduit) block;
        IIcon core = block.getIcon(0, c.getWorldObj() == null ? 0 : c.getBlockMetadata());
        boolean[] vis = visible(c.used, c.liquid, c.gas);
        int arms = (conn | conn >> 6) & 63, blocks = conn >> 6 & 63;
        boolean straight = blocks == 0 && (arms == 3 || arms == 12 || arms == 48);
        for (int i = 0; i < 4; i++) {
            if (!vis[i]) continue;
            int st = s[LANE[i]];
            IIcon icon = bc.strand;
            int col = i == 0 ? ITEMS : i == 2 ? ESSENTIA : i == 1 ? LIQUID : GAS;
            if (i == 1 || i == 3) {
                Fluid f = FluidRegistry.getFluid(i == 1 ? c.liquid : c.gas);
                if (f != null && f.getIcon() != null) {
                    icon = f.getIcon();
                    col = f.getColor();
                }
            }
            for (int side = 0; side < 6; side++) {
                boolean toPipe = (st >> side & 1) != 0, toBlock = (st >> (6 + side) & 1) != 0;
                if (!toPipe && !toBlock) continue;
                rb.setOverrideBlockTexture(icon);
                box(rb, side, SA[i], SB[i], SW, straight ? 0.5F : C1, toBlock ? 1 - P : 1);
                tinted(rb, block, x, y, z, col);
                if (!toBlock) continue;
                FaceMode m = FaceMode.of(st >> (12 + 3 * side) & 7);
                rb.setOverrideBlockTexture(bc.strand);
                box(rb, side, SA[i] - RING / 2, SB[i] - RING / 2, SW + RING, 1 - P - RING, 1 - P);
                tinted(rb, block, x, y, z, m == FaceMode.OFF ? 0x505050 : m.colour);
            }
        }
        rb.setOverrideBlockTexture(bc.plate);
        for (int side = 0; side < 6; side++) {
            if ((blocks >> side & 1) == 0) continue;
            box(rb, side, PLO, PLO, PHI - PLO, 1 - P, 1);
            rb.renderStandardBlock(block, x, y, z);
        }
        rb.setOverrideBlockTexture(core);
        if (straight) {
            float a = 7 / 16F, b = 9 / 16F;
            if (arms == 3) rb.setRenderBounds(C0, a, C0, C1, b, C1);
            else if (arms == 12) rb.setRenderBounds(C0, C0, a, C1, C1, b);
            else rb.setRenderBounds(a, C0, C0, b, C1, C1);
        } else rb.setRenderBounds(C0, C0, C0, C1, C1, C1);
        rb.renderStandardBlock(block, x, y, z);
        rb.clearOverrideBlockTexture();
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
        return true;
    }

    static void tinted(RenderBlocks rb, Block block, int x, int y, int z, int col) {
        rb.renderStandardBlockWithColorMultiplier(block, x, y, z, (col >> 16 & 255) / 255F, (col >> 8 & 255) / 255F, (col & 255) / 255F);
    }

    /**
     * Render bounds of a box along a side's axis, {@code from} to {@code to} out from the centre, its cross section
     * {@code w} square from (a, b) on the two cross axes (X and Z for up and down, X and Y for north and south, Z and Y
     * for west and east).
     */
    static void box(RenderBlocks rb, int side, float a, float b, float w, float from, float to) {
        float p = (side & 1) == 1 ? from : 1 - to, q = (side & 1) == 1 ? to : 1 - from;
        switch (side >> 1) {
            case 0:
                rb.setRenderBounds(a, p, b, a + w, q, b + w);
                break;
            case 1:
                rb.setRenderBounds(a, b, p, a + w, b + w, q);
                break;
            default:
                rb.setRenderBounds(p, b, a, q, b + w, a + w);
        }
    }

    /** Render bounds of a box sticking out of the core towards a side: from {@code from} to {@code to} along it. */
    static void arm(RenderBlocks rb, int side, float lo, float hi, float from, float to) {
        float a = 1 - to, b = 1 - from; // the same span on the low side
        switch (side) {
            case 0:
                rb.setRenderBounds(lo, a, lo, hi, b, hi);
                break;
            case 1:
                rb.setRenderBounds(lo, from, lo, hi, to, hi);
                break;
            case 2:
                rb.setRenderBounds(lo, lo, a, hi, hi, b);
                break;
            case 3:
                rb.setRenderBounds(lo, lo, from, hi, hi, to);
                break;
            case 4:
                rb.setRenderBounds(a, lo, lo, b, hi, hi);
                break;
            default:
                rb.setRenderBounds(from, lo, lo, to, hi, hi);
        }
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks rb) {
        if (block instanceof BlockConduit) {
            conduitItem((BlockConduit) block, meta, rb);
            return;
        }
        IIcon icon = block.getIcon(0, meta);
        Tessellator t = Tessellator.instance;
        rb.setRenderBounds(0, LO, LO, 1, HI, HI);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        t.startDrawingQuads();
        t.setNormal(0, -1, 0);
        rb.renderFaceYNeg(block, 0, 0, 0, icon);
        t.setNormal(0, 1, 0);
        rb.renderFaceYPos(block, 0, 0, 0, icon);
        t.setNormal(0, 0, -1);
        rb.renderFaceZNeg(block, 0, 0, 0, icon);
        t.setNormal(0, 0, 1);
        rb.renderFaceZPos(block, 0, 0, 0, icon);
        t.setNormal(-1, 0, 0);
        rb.renderFaceXNeg(block, 0, 0, 0, icon);
        t.setNormal(1, 0, 0);
        rb.renderFaceXPos(block, 0, 0, 0, icon);
        t.draw();
        GL11.glTranslatef(0.5F, 0.5F, 0.5F);
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
    }

    /** A conduit in the hand or a slot: a straight bundle of the three plain strands through its core, drawn larger. */
    static void conduitItem(BlockConduit block, int meta, RenderBlocks rb) {
        GL11.glPushMatrix();
        GL11.glScalef(1F, 1.7F, 1.7F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        int[] cols = { ITEMS, LIQUID, ESSENTIA };
        for (int i = 0; i < 3; i++) {
            box(rb, 5, SA[i], SB[i], SW, 0, 1);
            itemBox(block, rb, block.strand, cols[i]);
        }
        rb.setRenderBounds(6 / 16F, C0, C0, 10 / 16F, C1, C1);
        itemBox(block, rb, block.getIcon(0, meta), 0xFFFFFF);
        GL11.glPopMatrix();
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
    }

    static void itemBox(Block block, RenderBlocks rb, IIcon icon, int col) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorOpaque_I(col);
        t.setNormal(0, -1, 0);
        rb.renderFaceYNeg(block, 0, 0, 0, icon);
        t.setNormal(0, 1, 0);
        rb.renderFaceYPos(block, 0, 0, 0, icon);
        t.setNormal(0, 0, -1);
        rb.renderFaceZNeg(block, 0, 0, 0, icon);
        t.setNormal(0, 0, 1);
        rb.renderFaceZPos(block, 0, 0, 0, icon);
        t.setNormal(-1, 0, 0);
        rb.renderFaceXNeg(block, 0, 0, 0, icon);
        t.setNormal(1, 0, 0);
        rb.renderFaceXPos(block, 0, 0, 0, icon);
        t.draw();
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
