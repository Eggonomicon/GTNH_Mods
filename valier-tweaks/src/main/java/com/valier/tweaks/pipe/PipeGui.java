package com.valier.tweaks.pipe;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.tweaks.ValierTweaks;

import cpw.mods.fml.common.network.IGuiHandler;

/**
 * Opens pipe face menus (GUI ids 10 to 15: 10 + the face's side; 16: a creative pipe's source). 2.16.0: a conduit lane's
 * face menus are 40 + 8 x the lane (its kind) + the side.
 */
public final class PipeGui implements IGuiHandler {

    public static final int BASE = 10, CONDUIT = 40;

    public static void open(EntityPlayer player, TilePipe p, int side) {
        int id = p.conduit() != null ? CONDUIT + 8 * p.kind()
            .ordinal() + side : BASE + side;
        player.openGui(ValierTweaks.instance, id, p.getWorldObj(), p.xCoord, p.yCoord, p.zCoord);
    }

    /** The pipe (or conduit lane) a menu id means at te, and its side in out[0]; null if none. */
    static TilePipe pipeFor(int id, TileEntity te, int[] out) {
        if (id >= CONDUIT && id < CONDUIT + 8 * TileConduit.LANES.length && te instanceof TileConduit) {
            int lane = (id - CONDUIT) / 8, side = (id - CONDUIT) % 8;
            if (side > 5) return null;
            out[0] = side;
            return ((TileConduit) te).lane(TileConduit.LANES[lane]);
        }
        int side = id - BASE;
        if (side < 0 || side > TilePipe.SOURCE || !(te instanceof TilePipe)) return null;
        out[0] = side;
        return (TilePipe) te;
    }

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        int[] side = new int[1];
        TilePipe p = pipeFor(id, world.getTileEntity(x, y, z), side);
        if (p == null) return null;
        FaceConfig f = p.face(side[0]);
        return f == null ? null : new ContainerPipeFace(player.inventory, p, side[0], f);
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        int[] side = new int[1];
        TilePipe p = pipeFor(id, world.getTileEntity(x, y, z), side);
        if (p == null) return null;
        return ValierTweaks.proxy.pipeGui(new ContainerPipeFace(player.inventory, p, side[0], new FaceConfig()));
    }
}
