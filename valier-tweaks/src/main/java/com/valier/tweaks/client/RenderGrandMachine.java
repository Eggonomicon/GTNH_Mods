package com.valier.tweaks.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.tweaks.client.art.ArtModel;
import com.valier.tweaks.machine.BlockGrandMachine;
import com.valier.tweaks.machine.BlockGrandPart;
import com.valier.tweaks.machine.BlockMachinePart;
import com.valier.tweaks.machine.GrandKind;
import com.valier.tweaks.machine.TileGrandMachine;
import com.valier.tweaks.machine.TileMachine;
import com.valier.tweaks.machine.TileMachineHatch;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * 2.22.0: the large machines. A finished one is drawn whole by its controller, from display lists its kind shares, and its
 * blocks draw nothing; until then each block is itself, in the chunk's mesh.
 */
public class RenderGrandMachine extends TileEntitySpecialRenderer implements ISimpleBlockRenderingHandler {

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        TileGrandMachine b = (TileGrandMachine) te;
        if (b.length() <= 0) {
            if (x * x + y * y + z * z < 32 * 32) RenderArcaneBoiler.ghosts(b, x, y, z);
            return;
        }
        ArtModel m = ArtModel.of(b.kind().id);
        if (b.kind() == GrandKind.MANUAL) {
            int last = b.length();
            int paid = b.shownFire ? b.shownLevel & 7 : 0;
            for (int dy = 0; dy <= last; dy++) {
                ArtModel piece = dy == 0 ? m : ArtModel.of(dy == last ? "runic_step_cap" : "runic_step_winding");
                if (piece != null) piece.live(b.getWorldObj(), b.xCoord, b.yCoord + dy, b.zCoord, x, y + dy, z, partial,
                    ArtModel.facing(b.facing()), true, b.shownFire, paid, b.xCoord, b.yCoord, b.zCoord);
            }
            HallFx.draw(b, x, y, z, partial);
            return;
        }
        if (m != null) m.live(b.getWorldObj(), b.xCoord, b.yCoord, b.zCoord, x, y, z, partial, ArtModel.facing(b.facing()), true,
            b.shownFire || b.kind() == com.valier.tweaks.machine.GrandKind.OBSERVATORY && !b.shownRows.isEmpty(), b.shownFire ? b.shownLevel & 7 : 0); // its rings turn as long as it has stars
        HallFx.draw(b, x, y, z, partial);
        GrandKind k = b.kind();
        int sections = k.shape.sections(b.length());
        if (sections == 0) return;
        if (k == GrandKind.LAPOTRONIC) {
            ArtModel tray = ArtModel.of("aether_cell_crown");
            if (tray == null) return;
            for (int i = 0; i < sections; i++) {
                int dy = 4 + i;
                tray.live(b.getWorldObj(), b.xCoord, b.yCoord + dy, b.zCoord, x, y + dy, z, partial,
                    ArtModel.facing(b.facing()), true, b.shownFire, b.shownFire ? b.shownLevel & 7 : 0,
                    b.xCoord, b.yCoord, b.zCoord);
            }
            return;
        }
        boolean tower = k == GrandKind.FRACTIONATOR;
        ArtModel extra = ArtModel.of(tower ? "skywell_tray" : "skywell_bank");
        if (extra == null) return;
        net.minecraftforge.common.util.ForgeDirection f = net.minecraftforge.common.util.ForgeDirection.getOrientation(b.facing());
        for (int i = 0; i < sections; i++) {
            int d = tower ? 2 : k.shape.min() + i;
            int dx = -d * f.offsetX, dz = -d * f.offsetZ, dy = tower ? k.shape.baseHeight() + i : 0;
            extra.live(b.getWorldObj(), b.xCoord + dx, b.yCoord + dy, b.zCoord + dz, x + dx, y + dy - (tower ? 4.08 / 16 : 0), z + dz, partial,
                ArtModel.facing(b.facing()), true, b.shownFire, b.shownFire ? b.shownLevel & 7 : 0, b.xCoord, b.yCoord, b.zCoord);
        }
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int id, RenderBlocks rb) {
        if (rb.hasOverrideBlockTexture()) { // cracks while it is broken
            rb.setRenderBounds(0, 0, 0, 1, 1, 1);
            return rb.renderStandardBlock(block, x, y, z);
        }
        TileEntity te = w.getTileEntity(x, y, z);
        int light = block.getMixedBrightnessForBlock(w, x, y, z);
        if (block instanceof BlockGrandMachine) {
            TileMachine b = te instanceof TileMachine ? (TileMachine) te : null;
            if (b != null && b.length() > 0) return false;
            ArtModel m = ArtModel.of("multiblock_controller");
            if (m == null) return false;
            m.inChunk(BlockGrandMachine.kind(w, x, y, z).id, ArtModel.facing(b == null ? 2 : b.facing()), x, y, z, light);
            return true;
        }
        int meta = w.getBlockMetadata(x, y, z);
        ArtModel m = (meta & BlockMachinePart.FORMED) != 0 ? null : ArtModel.of(((BlockGrandPart) block).art(meta));
        if (m == null) return false;
        ArtModel.Pose p = ArtModel.facing(te instanceof TileMachineHatch ? ((TileMachineHatch) te).facing() : 2);
        m.inChunk(p, x, y, z, light);
        m.resting(p, x, y, z, light);
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int id, RenderBlocks rb) {
        ArtModel m;
        String glyph;
        if (block instanceof BlockGrandMachine) {
            GrandKind k = GrandKind.at(((BlockGrandMachine) block).page, meta);
            m = k == null ? null : ArtModel.of("multiblock_controller");
            glyph = k == null ? "" : k.id;
        } else m = ArtModel.of(glyph = ((BlockGrandPart) block).art(meta));
        if (m == null) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(-.5F, -.5F, -.5F);
        m.item(glyph);
        GL11.glPopMatrix();
    }

    @Override
    public boolean shouldRender3DInInventory(int id) {
        return true;
    }

    @Override
    public int getRenderId() {
        return BlockGrandPart.renderId;
    }
}
