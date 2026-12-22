package com.valier.tweaks.pipe;

import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/**
 * Adds what a pipe is doing ({@link PipeInfo}) to the block data WAILA sends a player looking at it, as a {@value #TAG}
 * compound; {@code client.PipeHud} draws it. Registered through WAILA's IMC only when WAILA is loaded: nothing else
 * touches this class.
 */
public final class PipeWaila implements IWailaDataProvider {

    public static final String TAG = "ValierPipe";

    /** Called by WAILA (IMC {@code register}), on the server and on clients; only the server's is ever asked. */
    public static void callbackRegister(IWailaRegistrar registrar) {
        registrar.registerNBTProvider(new PipeWaila(), TilePipe.class);
        registrar.registerNBTProvider(new PipeWaila(), TileConduit.class); // 2.16.0
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x, int y,
        int z) {
        if (tag == null || world == null || world.isRemote || !TilePipe.isPipe(te)) return tag;
        NBTTagCompound info = PipeInfo.wanted(world.provider.dimensionId, x, y, z);
        if (info != null) tag.setTag(TAG, info);
        return tag;
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tip, IWailaDataAccessor accessor, IWailaConfigHandler config) {
        return tip;
    }
}
