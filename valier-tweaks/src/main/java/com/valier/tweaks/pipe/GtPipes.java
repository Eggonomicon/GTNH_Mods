package com.valier.tweaks.pipe;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Loader;

/**
 * 2.4.3: Valier pipes next to GregTech pipes. GTNH uses GT6-style pipes ({@code gt6Pipe}): a GregTech pipe connects
 * only on the sides a player connects (placing it against a block, or a wrench), never to a block placed next to it
 * later.
 * <ul>
 * <li><b>Item pipes:</b> a Valier pipe is a CoFH item duct ({@link TilePipe#insertItem}), so a GregTech item pipe may
 * connect to it, and placing a Valier item pipe connects the GregTech item pipes beside it, as a wrench would. A Push
 * face then sends items into the GregTech pipe (which only takes them through a connected side), and the GregTech pipe
 * delivers into the Valier pipe through a Provide or Push/Pull face.</li>
 * <li><b>Fluid pipes</b> need nothing: a GregTech fluid pipe lets fluid in and out through a side with no tank on it
 * (and a Valier pipe isn't one), so Valier fluid pipe faces fill and drain it, connected or not. It draws no
 * connection.</li>
 * </ul>
 * GregTech classes are only touched through {@link Gt}, with GregTech loaded.
 */
public final class GtPipes {

    static final boolean GT = Loader.isModLoaded("gregtech");

    private GtPipes() {}

    /** Whether te is a GregTech item pipe. */
    public static boolean isItemPipe(TileEntity te) {
        return GT && te != null && !te.isInvalid() && Gt.itemPipe(te) != null;
    }

    /** Whether te is a GregTech pipe (or cable) connected on its side {@code side}. */
    public static boolean connectedAt(TileEntity te, ForgeDirection side) {
        return GT && te != null && Gt.connectedAt(te, side);
    }

    /**
     * Connects the GregTech item pipes beside a Valier item pipe a player placed, on their side facing it. Only pipes
     * the player may change (claims). Returns how many it connected.
     */
    static int connect(TilePipe p, EntityPlayer player) {
        World w = p.getWorldObj();
        if (!GT || w == null || w.isRemote || p.kind() != PipeKind.ITEM) return 0;
        int n = 0;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = p.xCoord + d.offsetX, y = p.yCoord + d.offsetY, z = p.zCoord + d.offsetZ;
            if (y < 0 || y >= w.getHeight() || !w.blockExists(x, y, z)) continue; // never load a chunk
            TileEntity te = w.getTileEntity(x, y, z);
            if (!isItemPipe(te)) continue;
            if (player != null && !com.valier.tweaks.LootSpawners.mayChange(player, w, x, y, z)) continue;
            if (Gt.connect(te, d.getOpposite())) n++;
        }
        return n;
    }

    static final class Gt {

        static gregtech.api.metatileentity.implementations.MTEItemPipe itemPipe(TileEntity te) {
            if (!(te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity)) return null;
            Object m = ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te).getMetaTileEntity();
            return m instanceof gregtech.api.metatileentity.implementations.MTEItemPipe
                ? (gregtech.api.metatileentity.implementations.MTEItemPipe) m
                : null;
        }

        static boolean connectedAt(TileEntity te, ForgeDirection side) {
            if (!(te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity)) return false;
            Object m = ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te).getMetaTileEntity();
            return m instanceof gregtech.api.metatileentity.MetaPipeEntity
                && ((gregtech.api.metatileentity.MetaPipeEntity) m).isConnectedAtSide(side);
        }

        /** Connects a GregTech item pipe on its side toward us, if it isn't already. True when it connected. */
        static boolean connect(TileEntity te, ForgeDirection side) {
            gregtech.api.metatileentity.implementations.MTEItemPipe pipe = itemPipe(te);
            if (pipe == null || pipe.isConnectedAtSide(side)) return false;
            return pipe.connect(side) > 0 && pipe.isConnectedAtSide(side);
        }
    }
}
