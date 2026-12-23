package com.valier.tweaks.pipe;

import java.util.List;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

/**
 * 2.16.0: what a conduit shows, kept up by its networks (server). Which strands are drawn (a lane's strand only while
 * its network touches some block), and the liquid and gas its fluids lane last carried, which tint the fluid and gas
 * strands. Cheap: worked out when a network is found; a move only compares one number, and a change of fluid reaches
 * the network's conduits at once the first time, then at most once every {@link #QUIET} ticks (liquid and gas apart).
 */
final class FluidLook {

    static final int QUIET = 100;

    private FluidLook() {}

    static Fluid fluid(int id) {
        return id < 0 ? null : FluidRegistry.getFluid(id);
    }

    static int id(String name) {
        Fluid f = name == null || name.isEmpty() ? null : FluidRegistry.getFluid(name);
        return f == null ? -1 : f.getID();
    }

    /** A network was found: its conduits learn whether this lane is used, and share one liquid and gas. */
    static void built(PipeNetwork net, List<TilePipe> members) {
        boolean touches = false;
        TileConduit first = null;
        for (TilePipe p : members) {
            if (first == null && p.conduit() != null) first = p.conduit();
            if (!touches) for (int s = 0; s < 6; s++) if (p.blockOn(s)) {
                touches = true;
                break;
            }
        }
        if (first == null) return;
        net.conduits = true;
        boolean fluids = net.kind == PipeKind.FLUID;
        if (fluids) {
            net.liquid = first.liquid;
            net.gas = first.gas;
        }
        int bit = 1 << net.kind.ordinal();
        for (TilePipe p : members) {
            TileConduit c = p.conduit();
            if (c == null) continue;
            int was = c.used < 0 ? 0 : c.used, now = touches ? was | bit : was & ~bit;
            boolean change = now != c.used;
            c.used = now;
            if (fluids && (c.liquid != net.liquid || c.gas != net.gas)) {
                c.liquid = net.liquid;
                c.gas = net.gas;
                c.markDirty();
                change = true;
            }
            if (change) update(c);
        }
    }

    /** A fluid went through a network: on a change of liquid or gas, its conduits show the new one. */
    static void moved(PipeNetwork net, FluidStack s, long tick) {
        if (!net.conduits || s == null || s.getFluid() == null) return;
        Fluid f = s.getFluid();
        int id = f.getID();
        boolean gas = f.isGaseous(s);
        int was = gas ? net.gas : net.liquid;
        if (was == id || was >= 0 && tick - (gas ? net.gasAt : net.liquidAt) < QUIET || net.all.isEmpty()) return;
        if (gas) {
            net.gas = id;
            net.gasAt = tick;
        } else {
            net.liquid = id;
            net.liquidAt = tick;
        }
        World w = net.all.get(0).pipe.getWorldObj();
        if (w == null) return;
        for (long k : net.pipes) {
            int x = PipeNetworks.kx(k), y = PipeNetworks.ky(k), z = PipeNetworks.kz(k);
            if (!w.blockExists(x, y, z)) continue;
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TileConduit)) continue;
            TileConduit c = (TileConduit) te;
            if (gas) c.gas = id;
            else c.liquid = id;
            c.markDirty();
            update(c);
        }
    }

    static void update(TileConduit c) {
        if (c.getWorldObj() != null && !c.getWorldObj().isRemote) c.getWorldObj()
            .markBlockForUpdate(c.xCoord, c.yCoord, c.zCoord);
    }
}
