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

import com.valier.tweaks.TweaksConfig;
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

    // ---- 2.16.0: conduits: a machine-hull casing, a strip in the colour of what it carries, glowing runes ------------

    /** Casing 8 px (its window 7-9 px), the strip behind the window, the core, a mode ring 1 px out, runes just outside. */
    static final float K0 = 4 / 16F, K = 8 / 16F, W0 = 4.3F / 16, W = 7.4F / 16, C0 = 3.5F / 16, C1 = 12.5F / 16, RING = 1 / 16F,
        EPS = 0.004F;
    static final int ITEMS = 0xE6A43C, LIQUID = 0x3A70E0, ESSENTIA = 0xA258EC, GAS = 0xCDE8EE, MIXED = 0xCFF6FF, EMPTY = 0x2A323A;

    /**
     * The strip: what one conduit shows through its window, worked out only when its chunk is drawn (that is, when what
     * it carries changes): one kind in use shows its colour (a fluid or gas its own texture and colour, items amber,
     * essentia violet); more than one, one shared cyan-white; nothing in use, dark.
     */
    static Object[] strip(TileConduit c, BlockConduit bc) {
        int used = c.used;
        if (used <= 0) return new Object[] { bc.strand, EMPTY };
        boolean fluids = (used & 2) != 0;
        boolean liquid = fluids && c.liquid >= 0, gas = fluids && c.gas >= 0;
        int kinds = ((used & 1) != 0 ? 1 : 0) + ((used & 4) != 0 ? 1 : 0) + (fluids ? Math.max(1, (liquid ? 1 : 0) + (gas ? 1 : 0)) : 0);
        if (kinds > 1) return new Object[] { bc.strand, MIXED };
        if ((used & 1) != 0) return new Object[] { bc.strand, ITEMS };
        if ((used & 4) != 0) return new Object[] { bc.strand, ESSENTIA };
        Fluid f = FluidRegistry.getFluid(liquid ? c.liquid : c.gas);
        if (f != null && f.getIcon() != null) return new Object[] { f.getIcon(), f.getColor() };
        return new Object[] { bc.strand, gas ? GAS : LIQUID };
    }

    /**
     * 2.16.0: a conduit, drawn into the chunk's mesh (nothing per frame): a machine-hull casing on each arm with a window
     * down its middle showing the strip, runes on its sides drawn at full brightness (their pulse is the texture's own
     * animation, one for every conduit), a hull core where arms meet in the tier's colours (a collar on a straight
     * run), and where it meets a block a hull plate, ringed in the colour of its faces' mode.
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
        IIcon runes = TweaksConfig.conduitRunePulse ? bc.runes : bc.runesStill;
        Object[] strip = strip(c, bc);
        int arms = (conn | conn >> 6) & 63, blocks = conn >> 6 & 63;
        boolean straight = blocks == 0 && (arms == 3 || arms == 12 || arms == 48);
        for (int side = 0; side < 6; side++) {
            if ((arms >> side & 1) == 0) continue;
            boolean toBlock = (blocks >> side & 1) != 0;
            float from = straight ? 0.5F : C1, to = toBlock ? 1 - P - RING : 1;
            turn(rb, side);
            rb.setOverrideBlockTexture((IIcon) strip[0]);
            box(rb, side, W0, W0, W, from, to);
            tinted(rb, block, x, y, z, (Integer) strip[1]);
            rb.setOverrideBlockTexture(bc.casing);
            box(rb, side, K0, K0, K, from, to);
            rb.renderStandardBlock(block, x, y, z);
            box(rb, side, K0 - EPS, K0 - EPS, K + 2 * EPS, from, to);
            rb.clearOverrideBlockTexture(); // a face drawn by hand takes the override over its own icon
            glow(rb, block, x, y, z, side, runes);
            turn(rb, -1);
            if (!toBlock) continue;
            rb.setOverrideBlockTexture(bc.strand);
            box(rb, side, K0 - RING / 2, K0 - RING / 2, K + RING, 1 - P - RING, 1 - P);
            tinted(rb, block, x, y, z, ringColour(s, side));
            rb.setOverrideBlockTexture(bc.plate);
            box(rb, side, PLO, PLO, PHI - PLO, 1 - P, 1);
            rb.renderStandardBlock(block, x, y, z);
        }
        rb.setOverrideBlockTexture(core);
        if (straight) {
            float a = 7 / 16F, b = 9 / 16F, lo = K0 - RING / 2, hi = K0 + K + RING / 2;
            if (arms == 3) rb.setRenderBounds(lo, a, lo, hi, b, hi);
            else if (arms == 12) rb.setRenderBounds(lo, lo, a, hi, hi, b);
            else rb.setRenderBounds(a, lo, lo, b, hi, hi);
        } else rb.setRenderBounds(C0, C0, C0, C1, C1, C1);
        rb.renderStandardBlock(block, x, y, z);
        rb.clearOverrideBlockTexture();
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
        return true;
    }

    /** The mode ring where a conduit meets a block: its faces' mode colour, white when its lanes there differ. */
    static int ringColour(int[] s, int side) {
        FaceMode mode = null;
        for (int st : s) {
            if ((st >> (6 + side) & 1) == 0) continue;
            FaceMode m = FaceMode.of(st >> (12 + 3 * side) & 7);
            if (mode == null) mode = m;
            else if (mode != m) return 0xF0F0F0;
        }
        return mode == null || mode == FaceMode.OFF ? 0x505050 : mode.colour;
    }

    /** Turns textures to run along a side's axis, as a log's do (-1: back to normal). */
    static void turn(RenderBlocks rb, int side) {
        rb.uvRotateEast = rb.uvRotateWest = rb.uvRotateTop = rb.uvRotateBottom = rb.uvRotateSouth = rb.uvRotateNorth = 0;
        if (side < 0) return;
        if (side >> 1 == 2) rb.uvRotateEast = rb.uvRotateWest = rb.uvRotateTop = rb.uvRotateBottom = 1; // along X
        else if (side >> 1 == 1) rb.uvRotateSouth = rb.uvRotateNorth = 1; // along Z
    }

    /** The four long faces of the current bounds at full brightness, untinted (runes: they glow in the dark). */
    static void glow(RenderBlocks rb, Block block, int x, int y, int z, int side, IIcon icon) {
        Tessellator t = Tessellator.instance;
        boolean ao = rb.enableAO;
        rb.enableAO = false;
        t.setBrightness(0xF000F0);
        t.setColorOpaque_F(1, 1, 1);
        int axis = side >> 1;
        if (axis != 0) {
            rb.renderFaceYNeg(block, x, y, z, icon);
            rb.renderFaceYPos(block, x, y, z, icon);
        }
        if (axis != 1) {
            rb.renderFaceZNeg(block, x, y, z, icon);
            rb.renderFaceZPos(block, x, y, z, icon);
        }
        if (axis != 2) {
            rb.renderFaceXNeg(block, x, y, z, icon);
            rb.renderFaceXPos(block, x, y, z, icon);
        }
        rb.enableAO = ao;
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

    /** A conduit in the hand or a slot: a straight casing through its core collar, the strip cyan-white, runes lit. */
    static void conduitItem(BlockConduit block, int meta, RenderBlocks rb) {
        GL11.glPushMatrix();
        GL11.glScalef(1F, 1.5F, 1.5F);
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        turn(rb, 5);
        box(rb, 5, W0, W0, W, 0, 1);
        itemBox(block, rb, block.strand, MIXED);
        box(rb, 5, K0, K0, K, 0, 1);
        itemBox(block, rb, block.casing, 0xFFFFFF);
        box(rb, 5, K0 - EPS, K0 - EPS, K + 2 * EPS, 0, 1);
        itemBox(block, rb, block.runesStill, 0xFFFFFF);
        turn(rb, -1);
        float lo = K0 - RING / 2, hi = K0 + K + RING / 2;
        rb.setRenderBounds(6 / 16F, lo, lo, 10 / 16F, hi, hi);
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
