package com.valier.tweaks.pipe;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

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
 * <li><b>Fluid pipes:</b> Valier fluid pipe faces fill and drain a GregTech fluid pipe, connected or not. Since 2.18.0 a
 * Valier fluid pipe is a tank to other mods, and GregTech pipes refuse a tank they aren't connected to: {@link #loose}
 * keeps those working. One a player connects (a wrench) also delivers into the Valier pipe by itself.</li>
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

    /** 2.18.0: h, or for a GregTech fluid pipe not connected on that side, a way in and out that asks no connection. */
    static IFluidHandler loose(IFluidHandler h, ForgeDirection side) {
        return GT ? Gt.loose(h, side) : h;
    }

    /** The block behind a tank ({@link #loose} or the block itself). */
    static Object block(IFluidHandler h) {
        return h instanceof Loose ? ((Loose) h).pipe : h;
    }

    /** Whether te is a GregTech machine or pipe with a cover on that side that moves or gates fluid. */
    static boolean fluidCover(TileEntity te, ForgeDirection side) {
        return GT && Gt.fluidCover(te, side);
    }

    /** An unconnected GregTech fluid pipe's side: its own side rules and cover, then the pipe as from nowhere. */
    static final class Loose implements IFluidHandler {

        final IFluidHandler pipe;
        final ForgeDirection side;

        Loose(IFluidHandler pipe, ForgeDirection side) {
            this.pipe = pipe;
            this.side = side;
        }

        @Override
        public int fill(ForgeDirection from, FluidStack s, boolean doFill) {
            return s != null && Gt.lets(pipe, side, s.getFluid(), true) ? pipe.fill(ForgeDirection.UNKNOWN, s, doFill) : 0;
        }

        @Override
        public FluidStack drain(ForgeDirection from, FluidStack s, boolean doDrain) {
            return s != null && Gt.lets(pipe, side, s.getFluid(), false) ? pipe.drain(ForgeDirection.UNKNOWN, s, doDrain) : null;
        }

        @Override
        public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
            FluidStack s = pipe.drain(ForgeDirection.UNKNOWN, max, false);
            return s != null && Gt.lets(pipe, side, s.getFluid(), false) ? pipe.drain(ForgeDirection.UNKNOWN, max, doDrain) : null;
        }

        @Override
        public boolean canFill(ForgeDirection from, Fluid f) {
            return Gt.lets(pipe, side, f, true);
        }

        @Override
        public boolean canDrain(ForgeDirection from, Fluid f) {
            return Gt.lets(pipe, side, f, false);
        }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection from) {
            return pipe.getTankInfo(side);
        }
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

        static IFluidHandler loose(IFluidHandler h, ForgeDirection side) {
            if (!(h instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity)) return h;
            Object m = ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) h).getMetaTileEntity();
            return m instanceof gregtech.api.metatileentity.implementations.MTEFluidPipe
                && !((gregtech.api.metatileentity.MetaPipeEntity) m).isConnectedAtSide(side) ? new Loose(h, side) : h;
        }

        static boolean lets(IFluidHandler h, ForgeDirection side, Fluid f, boolean in) {
            gregtech.api.interfaces.tileentity.IGregTechTileEntity te = (gregtech.api.interfaces.tileentity.IGregTechTileEntity) h;
            gregtech.api.interfaces.metatileentity.IMetaTileEntity m = te.getMetaTileEntity();
            if (!(m instanceof gregtech.api.metatileentity.MetaPipeEntity)) return false;
            gregtech.common.covers.Cover c = te.getCoverAtSide(side);
            gregtech.api.metatileentity.MetaPipeEntity p = (gregtech.api.metatileentity.MetaPipeEntity) m;
            return in ? p.isLiquidInput(side) && c.letsFluidIn(f) : p.isLiquidOutput(side) && c.letsFluidOut(f);
        }

        static boolean fluidCover(TileEntity te, ForgeDirection side) {
            if (!(te instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity)) return false;
            Object c = ((gregtech.api.interfaces.tileentity.IGregTechTileEntity) te).getCoverAtSide(side);
            return c instanceof gregtech.common.covers.CoverFluidRegulator || c instanceof gregtech.common.covers.CoverPump
                || c instanceof gregtech.common.covers.CoverFluidfilter || c instanceof gregtech.common.covers.CoverFluidLimiter;
        }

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
