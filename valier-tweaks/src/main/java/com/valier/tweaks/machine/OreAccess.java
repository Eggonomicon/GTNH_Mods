package com.valier.tweaks.machine;

import java.util.UUID;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.mojang.authlib.GameProfile;
import com.valier.tweaks.pipe.TeamScope;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;

/** A short-lived authorization context for one ore scan. No chunk tickets or fake player caches. */
final class OreAccess {
    final UUID owner;
    final WorldServer world;
    private final int x0,y0,z0,tier,dim;
    private FakePlayer drill;

    OreAccess(TileGrandMachine m, WorldServer world) {
        owner=m.owner;
        this.world=world;
        x0=m.xCoord; y0=m.yCoord; z0=m.zCoord; tier=m.tier();
        dim=world.provider.dimensionId;
    }

    private Chunk loaded(int cx,int cz) {
        Object e=world.theChunkProviderServer.loadedChunkHashMap.getValueByKey(ChunkCoordIntPair.chunkXZ2Int(cx,cz));
        if (!(e instanceof Chunk)) return null;
        Chunk c=(Chunk)e;
        return c.isChunkLoaded && c.worldObj==world && c.xPosition==cx && c.zPosition==cz ? c : null;
    }

    Chunk permitted(int cx,int cz) {
        Chunk c=loaded(cx,cz);
        return c!=null && TeamScope.mayMine(owner,world,cx<<4,cz<<4) ? c : null;
    }

    // Redstone checks and block notifications must not pull a neighboring column into memory.
    private boolean edges(int x,int z) {
        int u=x&15,v=z&15;
        return (u!=0 || loaded((x>>4)-1,z>>4)!=null)
            && (u!=15 || loaded((x>>4)+1,z>>4)!=null)
            && (v!=0 || loaded(x>>4,(z>>4)-1)!=null)
            && (v!=15 || loaded(x>>4,(z>>4)+1)!=null);
    }

    boolean ready(TileGrandMachine m) {
        if (owner==null || !owner.equals(m.owner) || (owner.getLeastSignificantBits()|owner.getMostSignificantBits())==0
            || m.getWorldObj()!=world || world.isRemote || dim!=world.provider.dimensionId || m.isInvalid()
            || x0!=m.xCoord || y0!=m.yCoord || z0!=m.zCoord || y0<2 || y0>255
            || m.length<=0 || m.checkIn!=0 || m.job!=null || tier<1 || tier>13 || tier!=m.tier()
            || m.redstone<0 || m.redstone>2 || !MachineProfile.gregTech() || !MachineProfile.canRun(m)) return false;
        Chunk c=permitted(x0>>4,z0>>4);
        return c!=null && c.chunkTileEntityMap.get(new ChunkPosition(x0&15,y0,z0&15))==m
            && (m.redstone==0 || edges(x0,z0)) && m.allowed();
    }

    boolean current(TileGrandMachine m, Chunk original,int x,int y,int z,Block b,int meta) {
        return original!=null && y>0 && y<y0 && ready(m) && permitted(x>>4,z>>4)==original
            && original.getBlock(x&15,y,z&15)==b && original.getBlockMetadata(x&15,y,z&15)==meta
            && !b.hasTileEntity(meta) && !original.chunkTileEntityMap.containsKey(new ChunkPosition(x&15,y,z&15))
            && edges(x,z);
    }

    private boolean mayBreak(int x,int y,int z) {
        if (drill==null) drill=new FakePlayer(world,new GameProfile(owner,"[Valier Drill]"));
        if (drill.worldObj!=world || !owner.equals(drill.getUniqueID())) return false;
        drill.setPosition(x0+.5,y0+.5,z0+.5);
        return !MinecraftServer.getServer().isBlockProtected(world,x,y,z,drill) && world.canMineBlock(drill,x,y,z);
    }

    ImmutableBlockMeta approve(TileGrandMachine m,Chunk original,int x,int y,int z,Block b,int meta) {
        try {
            if (!current(m,original,x,y,z,b,meta) || !mayBreak(x,y,z)
                || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(x,y,z,world,b,meta,drill))
                || !current(m,original,x,y,z,b,meta) || !mayBreak(x,y,z)) return null;
            try (OreInfo<?> info=OreManager.getOreInfo(b,meta)) {
                if (info==null || !info.isNatural || info.stoneType==null) return null;
                ImmutableBlockMeta fill=info.stoneType.getCobblestone();
                if (fill==null || fill.getBlock()==null || fill.getBlock()==Blocks.air
                    || fill.getBlock()==b || fill.getBlock().hasTileEntity(fill.getBlockMeta())) return null;
                return fill;
            }
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }
}
