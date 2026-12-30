package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.tweaks.pipe.TeamScope;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchNanite;
import gregtech.api.recipe.metadata.PCBFactoryTierKey;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.blocks.BlockFrameBox;

/**
 * 2.24.0: the annex behind a Runic PCB Factory, for boards of the second and third grade (circuit 2 and 3). It is seven blocks each way,
 * one block behind the factory, with GregTech's own Nanite Containment Bus at its back. Layout by Codex.
 */
final class PcbWing {

    private static final int AGAIN = 40;

    private PcbWing() {}

    /** What was found last, for one factory; looked at again every two seconds. */
    static final class Probe {

        int tick, facing, circuit, more, count;
        boolean seen;
    }

    static boolean permitted(TileGrandMachine m, GTRecipe r) {
        Object nanite = r.getMetadata(GTRecipeConstants.PCB_NANITE_MATERIAL);
        return r.getMetadataOrDefault(PCBFactoryTierKey.INSTANCE, 1) == Math.max(1, m.circuit)
            && nanite == (m.circuit == 2 ? Materials.Silver : m.circuit == 3 ? Materials.Gold : null);
    }

    static String note(TileGrandMachine m, Probe p) {
        if (m.circuit < 2) return "Circuit 1: basic, 2 and 3: better";
        int more = more(m, p, false);
        return more > 0 ? "Annex ready, " + more + " more at once" : m.circuit == 2 ? "Annex II, silver nanites" : "Annex III, gold nanites";
    }

    /** Jobs at once its nanites add, by GregTech's rule; 0: no annex, or no such nanites. */
    static int more(TileGrandMachine m, Probe p, boolean now) {
        if (m.circuit < 2 || m.circuit > 3 || m.facing < 2 || m.facing > 5) return 0;
        // A structural result may be cached. A paid tick must still see a usable bus.
        int n = nanites(m);
        if (n <= 0) {
            p.seen = false;
            return p.more = 0;
        }
        if (!now && p.seen && p.facing == m.facing && p.circuit == m.circuit && m.clock - p.tick >= 0 && m.clock - p.tick < AGAIN) {
            if (p.more != 0 && n != p.count) {
                p.more = lanes(n);
                p.count = n;
            }
            return p.more;
        }
        p.seen = true;
        p.tick = m.clock;
        p.facing = m.facing;
        p.circuit = m.circuit;
        p.count = n;
        return p.more = scan(m) >= m.circuit ? lanes(n) : 0;
    }

    private static int lanes(int n) {
        return (int) Math.min(256, Math.ceil(Math.pow(n, .75)));
    }

    private static int nanites(TileGrandMachine m) {
        World w = m.getWorldObj();
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        int x = m.xCoord - 14 * f.offsetX, z = m.zCoord - 14 * f.offsetZ;
        int sideX = f.offsetX == 0 ? 3 : 0, sideZ = f.offsetZ == 0 ? 3 : 0;
        if (w == null || m.owner == null || !w.checkChunksExist(Math.min(m.xCoord, x) - sideX, m.yCoord, Math.min(m.zCoord, z) - sideZ, Math.max(m.xCoord, x) + sideX, m.yCoord, Math.max(m.zCoord, z) + sideZ)
            || !TeamScope.mayMine(m.owner, w, x, z)) return 0;
        TileEntity te = w.getTileEntity(x, m.yCoord, z);
        IMetaTileEntity bus = te instanceof IGregTechTileEntity ? ((IGregTechTileEntity) te).getMetaTileEntity() : null;
        if (!(bus instanceof MTEHatchNanite) || te.isInvalid() || te.getWorldObj() != w || te.xCoord != x || te.yCoord != m.yCoord || te.zCoord != z)
            return 0;
        IGregTechTileEntity gt = (IGregTechTileEntity) te;
        if (!gt.isAllowedToWork() || gt.getMetaTileID() != 9415 || gt.getFrontFacing() != f.getOpposite()
            || bus.getBaseMetaTileEntity() != gt) return 0;
        MTEHatchNanite b = (MTEHatchNanite) bus;
        return b.getItemStack() != null && b.getStoredNaniteMaterial() == (m.circuit == 2 ? Materials.Silver : Materials.Gold) ? b.getItemCount() : 0;
    }

    /** Across -3 to 3, depth 8 to 14; '.' may hold anything. */
    static char cell(int tier, int a, int y, int d) {
        if (a == 0 && d == 14 && y == 0) return 'N';
        int edge = Math.abs(a);
        if (tier == 2) {
            if (edge == 3 && (y == 0 || (y == 3 ? (d & 1) == 0 : d == 8 || d == 11 || d == 14))) return 'H';
            return y == 3 && edge <= 1 && d == 11 ? '.' : 'G';
        }
        if (edge == 3 && (d == 8 || d == 11 || d == 14) || edge == 1 && d == 8 || y == 7 && (a & 1) == 0 && (d == 9 || d == 10 || d == 12 || d == 13)) return 'K';
        return edge <= 1 && d == 11 ? '.' : 'I';
    }

    static int height(int tier) {
        return tier == 2 ? 4 : 8;
    }

    private static boolean match(World w, int x, int y, int z, char c) {
        if (c == '.' || c == 'N') return true;
        Block b = w.getBlock(x, y, z);
        int meta = w.getBlockMetadata(x, y, z);
        if (c == 'H') return b instanceof BlockFrameBox && BlockFrameBox.getMaterial(meta) == Materials.Duranium;
        return b == GregTechAPI.sBlockCasings8 && meta == (c == 'G' ? 12 : c == 'I' ? 13 : 10);
    }

    /** 2, 3, or 0 for none. */
    private static int scan(TileGrandMachine m) {
        World w = m.getWorldObj();
        ForgeDirection f = ForgeDirection.getOrientation(m.facing);
        for (int tier = 3; tier > 1; tier--) {
            boolean whole = m.yCoord + height(tier) < 256;
            for (int y = 0; whole && y < height(tier); y++) for (int d = 8; whole && d < 15; d++) for (int a = -3; whole && a < 4; a++)
                whole = match(w, m.xCoord - f.offsetX * d - f.offsetZ * a, m.yCoord + y, m.zCoord - f.offsetZ * d + f.offsetX * a, cell(tier, a, y, d));
            if (whole) return tier;
        }
        return 0;
    }
}
