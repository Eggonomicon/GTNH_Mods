package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.ValierTweaks;
import com.valier.tweaks.storage.BarrelSkin;
import com.valier.tweaks.storage.BlockBarrelController;
import com.valier.tweaks.storage.BlockTankBarrel;
import com.valier.tweaks.storage.BlockTankController;
import com.valier.tweaks.storage.TileBarrel;
import com.valier.tweaks.storage.TileBarrelController;
import com.valier.tweaks.storage.TileTankBarrel;
import com.valier.tweaks.storage.TileTankController;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * 2.28.0: barrels and their controllers: the plain block they always were, and over it, in the Arcane look only, seals of
 * light in the colour of what they hold (items cyan-teal, fluid blue, essentia purple: the pipes' colours). In the chunk's
 * mesh; the light goes round by its texture's own animation.
 */
public class RenderBarrelBlock implements ISimpleBlockRenderingHandler {

    private static IIcon side, top, front, controller;

    public static void register(IIconRegister r) {
        String n = ValierTweaks.MODID + ":barrel_arcane_light_";
        side = r.registerIcon(n + "side");
        top = r.registerIcon(n + "top");
        front = r.registerIcon(n + "front");
        controller = r.registerIcon(n + "controller");
    }

    private static int colour(Block b) {
        int kind = b instanceof BlockTankBarrel ? ((BlockTankBarrel) b).kind : b instanceof BlockTankController ? ((BlockTankController) b).kind : -1;
        return kind < 0 ? ConduitRender.ITEMS : kind == BlockTankBarrel.FLUID ? ConduitRender.LIQUID : ConduitRender.ESSENTIA;
    }

    private static IIcon face(Block b) {
        return b instanceof BlockBarrelController || b instanceof BlockTankController ? controller : front;
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int id, RenderBlocks rb) {
        boolean drawn = rb.renderStandardBlock(block, x, y, z);
        if (rb.hasOverrideBlockTexture() || side == null) return drawn;
        TileEntity te = w.getTileEntity(x, y, z);
        int skin = 0, facing = 3;
        if (te instanceof TileBarrel) {
            skin = ((TileBarrel) te).skin;
            facing = ((TileBarrel) te).facing;
        } else if (te instanceof TileTankBarrel) {
            skin = ((TileTankBarrel) te).skin;
            facing = ((TileTankBarrel) te).facing;
        } else if (te instanceof TileBarrelController) {
            skin = ((TileBarrelController) te).skin;
            facing = ((TileBarrelController) te).facing;
        } else if (te instanceof TileTankController) {
            skin = ((TileTankController) te).skin;
            facing = ((TileTankController) te).facing;
        }
        if (skin != BarrelSkin.ARCANE) return drawn;
        new ArcaneMesh(x, y, z, 0).seals(block, w, x, y, z, facing, side, top, face(block), colour(block));
        return true;
    }

    /** An item in the Arcane look: the seals, round the middle, after the block itself ({@link RenderSkinnedItem}). */
    static void item(Block block) {
        if (side == null) return;
        org.lwjgl.opengl.GL11.glPushMatrix();
        org.lwjgl.opengl.GL11.glRotatef(90, 0, 1, 0);
        org.lwjgl.opengl.GL11.glTranslatef(-.5F, -.5F, -.5F);
        net.minecraft.client.renderer.Tessellator t = net.minecraft.client.renderer.Tessellator.instance;
        t.startDrawingQuads();
        new ArcaneMesh(0, 0, 0, -1).seals(block, null, 0, 0, 0, 3, side, top, face(block), colour(block));
        t.draw();
        org.lwjgl.opengl.GL11.glPopMatrix();
    }

    /** As Minecraft draws any block's item. */
    @Override
    public void renderInventoryBlock(Block block, int meta, int id, RenderBlocks rb) {
        rb.setRenderBoundsFromBlock(block);
        org.lwjgl.opengl.GL11.glPushMatrix();
        org.lwjgl.opengl.GL11.glRotatef(90, 0, 1, 0);
        org.lwjgl.opengl.GL11.glTranslatef(-.5F, -.5F, -.5F);
        net.minecraft.client.renderer.Tessellator t = net.minecraft.client.renderer.Tessellator.instance;
        for (int s = 0; s < 6; s++) {
            t.startDrawingQuads();
            t.setNormal(s == 4 ? -1 : s == 5 ? 1 : 0, s == 0 ? -1 : s == 1 ? 1 : 0, s == 2 ? -1 : s == 3 ? 1 : 0);
            IIcon i = block.getIcon(s, meta);
            if (s == 0) rb.renderFaceYNeg(block, 0, 0, 0, i);
            else if (s == 1) rb.renderFaceYPos(block, 0, 0, 0, i);
            else if (s == 2) rb.renderFaceZNeg(block, 0, 0, 0, i);
            else if (s == 3) rb.renderFaceZPos(block, 0, 0, 0, i);
            else if (s == 4) rb.renderFaceXNeg(block, 0, 0, 0, i);
            else rb.renderFaceXPos(block, 0, 0, 0, i);
            t.draw();
        }
        org.lwjgl.opengl.GL11.glPopMatrix();
    }

    @Override
    public boolean shouldRender3DInInventory(int id) {
        return true;
    }

    @Override
    public int getRenderId() {
        return ModBlocks.barrelRender;
    }
}
