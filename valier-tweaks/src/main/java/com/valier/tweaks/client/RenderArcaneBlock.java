package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.tileentity.TileEntityMobSpawnerRenderer;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.ModBlocks;
import com.valier.tweaks.storage.TileArcaneChest;
import com.valier.tweaks.client.art.ArtModel;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * 2.28.0: the Loot Spawner, a gilded cage over a circle of runes with its mob turning in it as before, and the XP Crafter,
 * an altar with an orb of experience over it. Their bodies are in the chunk's mesh; what moves is drawn near by.
 */
public class RenderArcaneBlock implements ISimpleBlockRenderingHandler {

    private static ArtModel model(Block b) {
        return ArtModel.of(b == ModBlocks.lootSpawner ? "loot_spawner" : b == ModBlocks.arcaneChest ? "arcane_chest" : b == ModBlocks.satchelDock ? "satchel_dock" : "xp_crafter");
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int id, RenderBlocks rb) {
        ArtModel m = model(block);
        if (rb.hasOverrideBlockTexture() || m == null) { // cracks while it is broken
            rb.setRenderBounds(0, 0, 0, 1, 1, 1);
            return rb.renderStandardBlock(block, x, y, z);
        }
        if (block == ModBlocks.arcaneChest) {
            TileEntity te = w.getTileEntity(x, y, z);
            m.inChunk(ArtModel.facing(te instanceof TileArcaneChest ? ((TileArcaneChest) te).facing() : 2), x, y, z, block.getMixedBrightnessForBlock(w, x, y, z));
            return true;
        }
        m.inChunk(ArtModel.facing(2), x, y, z, RenderGrid.around(w, block, x, y, z));
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int id, RenderBlocks rb) {
        ArtModel m = model(block);
        if (m == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(-.5F, -.5F, -.5F);
        m.item(m.id);
        if (block == ModBlocks.arcaneChest && ArtModel.of("arcane_chest_lid") != null) ArtModel.of("arcane_chest_lid")
            .item("arcane_chest_lid");
        GL11.glPopMatrix();
    }

    @Override
    public boolean shouldRender3DInInventory(int id) {
        return true;
    }

    @Override
    public int getRenderId() {
        return ModBlocks.arcaneRender;
    }

    /** The mob, as Minecraft draws it in a spawner, and the motes round it. */
    public static class Spawner extends TileEntityMobSpawnerRenderer {

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
            super.renderTileEntityAt(te, x, y, z, partial);
            ArtModel m = ArtModel.of("loot_spawner");
            if (m != null) m.live(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord, x, y, z, partial, ArtModel.facing(2), false, true, 0);
            HallFx.soul(te, x, y, z, partial, 0xB064FF, 2.2 / 16, .3, .95);
        }
    }

    /** 2.30.0: what is docked floats and turns over its bed of light. */
    public static class Dock extends TileEntitySpecialRenderer {

        private final net.minecraft.entity.item.EntityItem item = new net.minecraft.entity.item.EntityItem(null);

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
            ArtModel m = ArtModel.of("satchel_dock");
            if (m != null) m.live(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord, x, y, z, partial, ArtModel.facing(2), false, true, 0);
            net.minecraft.item.ItemStack s = te instanceof com.valier.tweaks.storage.TileSatchelDock ? ((com.valier.tweaks.storage.TileSatchelDock) te).shown : null;
            if (s != null && te.getWorldObj() != null) {
                double time = te.getWorldObj().getTotalWorldTime() % 72_000 + partial;
                item.setEntityItemStack(s);
                item.hoverStart = 0;
                GL11.glPushMatrix();
                GL11.glTranslated(x + .5, y + .74 + .03 * Math.sin(time * .07), z + .5);
                GL11.glRotated(time * 1.4 % 360, 0, 1, 0);
                GL11.glScaled(1.15, 1.15, 1.15);
                float lx = net.minecraft.client.renderer.OpenGlHelper.lastBrightnessX, ly = net.minecraft.client.renderer.OpenGlHelper.lastBrightnessY;
                net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, Math.max(lx, 208), ly); // the bed lights it
                boolean fancy = net.minecraft.client.renderer.entity.RenderItem.renderInFrame;
                net.minecraft.client.renderer.entity.RenderItem.renderInFrame = true; // it stands still in its own place
                net.minecraft.client.renderer.entity.RenderManager.instance.renderEntityWithPosYaw(item, 0, 0, 0, 0, 0);
                net.minecraft.client.renderer.entity.RenderItem.renderInFrame = fancy;
                net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, lx, ly);
                GL11.glPopMatrix();
            }
            HallFx.soul(te, x, y, z, partial, s == null ? 0x6A22F0 : 0x18A8FF, 8.2 / 16, .3, s == null ? .75 : 1.25);
        }
    }

    public static class Crafter extends TileEntitySpecialRenderer {

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
            ArtModel m = ArtModel.of("xp_crafter");
            if (m != null) m.live(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord, x, y, z, partial, ArtModel.facing(2), false, true, 0);
            HallFx.soul(te, x, y, z, partial, 0x8CFF5A, 10.7 / 16, .27, .5);
        }
    }

    /** The lid over its light, opening on its hinge while someone looks in; then the light rises out of it. */
    public static class Chest extends TileEntitySpecialRenderer {

        /** How long it takes to open, in ticks, and how far. */
        private static final double TIME = 9, FAR = 108;

        /** From 0 shut to 1 open. */
        static double lid(TileArcaneChest t, float partial) {
            if (t.getWorldObj() == null) return 0;
            double p = Math.max(0, Math.min(1, (t.getWorldObj()
                .getTotalWorldTime() - t.turned + partial) / TIME));
            p = p * p * (3 - 2 * p);
            return t.open ? p : 1 - p;
        }

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
            ArtModel body = ArtModel.of("arcane_chest"), lid = ArtModel.of("arcane_chest_lid");
            if (body == null || lid == null || !(te instanceof TileArcaneChest)) return;
            TileArcaneChest t = (TileArcaneChest) te;
            double up = lid(t, partial);
            int f = t.facing();
            if (up > 0) body.live(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord, x, y, z, partial, ArtModel.facing(f), false, true, 0);
            GL11.glPushMatrix();
            GL11.glTranslated(x + .5, y, z + .5);
            GL11.glRotated(f == 3 ? 180 : f == 4 ? 90 : f == 5 ? 270 : 0, 0, 1, 0);
            GL11.glTranslated(0, 10 / 16D, 6.6 / 16D);
            GL11.glRotated(up * FAR, 1, 0, 0);
            GL11.glTranslated(0, -10 / 16D, -6.6 / 16D);
            lid.live(te.getWorldObj(), te.xCoord, te.yCoord, te.zCoord, -.5, 0, -.5, partial, ArtModel.facing(2), true, false, 0);
            GL11.glPopMatrix();
            HallFx.soul(te, x, y, z, partial, 0x34E6D2, up > .4 ? 9.4 / 16 : 14.3 / 16, .13 + .27 * up, 1.15 + .9 * up);
        }
    }
}
