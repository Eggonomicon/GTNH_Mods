package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.recipe.metadata.PCBFactoryTierKey;
import gregtech.api.recipe.metadata.PCBFactoryUpgrade;
import gregtech.api.recipe.metadata.PCBFactoryUpgradeKey;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeConstants;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.tileentities.machines.multi.pcb.MTEPCBBioChamber;

/** Passive, dedicated PCB upgrade. A chamber never issues a recipe, consumes
 * charge or generates boards. All progress and payments belong to the PCB. */
final class BioChamberWork extends GrandWork {
    private static final String LINK = "BioChamber";
    private static MTEPCBBioChamber machine() {
        if (!MachineProfile.gregTech()) return null;
        try {
            int id = MetaTileEntityIDs.PCB_BIO_CHAMBER_CONTROLLER.ID;
            if (id != 730 || id >= GregTechAPI.METATILEENTITIES.length) return null;
            IMetaTileEntity g = GregTechAPI.METATILEENTITIES[id];
            return g != null && g.getClass() == MTEPCBBioChamber.class ? (MTEPCBBioChamber) g : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static ItemStack donor() {
        MTEPCBBioChamber g = machine();
        if (g == null) return null;
        try {
            ItemStack s = g.getStackForm(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == MetaTileEntityIDs.PCB_BIO_CHAMBER_CONTROLLER.ID
                && ItemMachines.getMetaTileEntity(s) == g ? s : null;
        } catch (RuntimeException | LinkageError missing) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null;
    }


    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return false;
    }

    @Override
    boolean takes(Fluid f) {
        return false;
    }

    @Override
    boolean ticks() {
        return true;
    }

    @Override
    String note(TileSoloMachine m) {
        return "8 right of PCB | same facing";
    }

    static boolean required(GTRecipe r) {
        return r != null && r.getMetadata(PCBFactoryUpgradeKey.INSTANCE) == PCBFactoryUpgrade.BIO;
    }

    /** Positive across-axis is east when the controllers face north.
     * One fixed transform means two factories cannot share the same chamber. */
    private static TileGrandMachine partner(TileGrandMachine pcb) {
        if (pcb.kind() != GrandKind.PCB || pcb.length != 7 || pcb.owner == null || pcb.facing < 2 || pcb.facing > 5
            || pcb.isInvalid() || pcb.yCoord < 0 || pcb.yCoord > 249 || !pcb.allowed() || machine() == null) return null;
        World w = pcb.getWorldObj();
        if (w == null || w.isRemote) return null;
        ForgeDirection f = ForgeDirection.getOrientation(pcb.facing);
        int x = pcb.xCoord - 8 * f.offsetZ, y = pcb.yCoord, z = pcb.zCoord + 8 * f.offsetX;
        int cx = pcb.xCoord - 3 * f.offsetX, cz = pcb.zCoord - 3 * f.offsetZ;
        if (!w.checkChunksExist(cx - 3, y, cz - 3, cx + 3, y + 4, cz + 3) || !w.blockExists(x, y, z)) return null;
        int dx = f.offsetX == 0 ? 2 : 4, dz = f.offsetZ == 0 ? 2 : 4;
        cx = x - 4 * f.offsetX;
        cz = z - 4 * f.offsetZ;
        if (!w.checkChunksExist(cx - dx, y, cz - dz, cx + dx, y + 6, cz + dz)) return null;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileGrandMachine) || te.isInvalid() || te.xCoord != x || te.yCoord != y
            || te.zCoord != z || te.getWorldObj() != w) return null;
        TileGrandMachine t = (TileGrandMachine) te;
        return t.kind() == GrandKind.BIO_CHAMBER && t.length == 9 && t.facing == pcb.facing && t.job == null
            && pcb.owner.equals(t.owner) && t.allowed() && MachineProfile.canRun(t) ? t : null;
    }

    /** Keep the original hardware, recipe, clean-air, circuit and imprint checks above this call. */
    static boolean plan(TileGrandMachine pcb, GTRecipe r, TileRecipeMachine.Job j, boolean fine) {
        if (!required(r) || r.getMetadataOrDefault(PCBFactoryTierKey.INSTANCE, 0) != 1
            || r.getMetadata(GTRecipeConstants.PCB_NANITE_MATERIAL) != null || r.mSpecialItems != null
            || r.mFakeRecipe || r.mHidden || !r.mEnabled || r.mEUt < 1 || r.mEUt > pcb.volts()
            || r.mDuration < 1 || j.parallel != 1 || pcb.circuit != 1 || pcb.mode != (fine ? 1 : 0)
            || partner(pcb) == null) return false;
        // Two active structures, one native board line. No free electrical OC.
        // CoolingWork remains an independently paid VT service on the front axis.
        j.power = Math.ceil(r.mEUt * Math.sqrt(2.0)) * pcb.power();
        j.total = Math.max(1.0, r.mDuration * (fine ? 4.0 : 1.0) * pcb.time());
        if (!(j.power > 0 && j.power <= pcb.volts() * pcb.amps()) || !Double.isFinite(j.total)) return false;
        NBTTagCompound n = j.extra;
        n.setBoolean(LINK, true);
        n.setInteger("BioFacing", pcb.facing);
        n.setInteger("BioCore", pcb.tier());
        n.setLong("BioMSB", pcb.owner.getMostSignificantBits());
        n.setLong("BioLSB", pcb.owner.getLeastSignificantBits());
        return true;
    }

    static boolean ready(TileGrandMachine pcb, TileRecipeMachine.Job j) {
        if (j == null || j.extra == null || !j.extra.hasKey(LINK)) return true;
        NBTTagCompound n = j.extra;
        return n.getBoolean(LINK) && n.getInteger("BioCore") > 0 && pcb.tier() >= n.getInteger("BioCore")
            && pcb.owner != null && pcb.owner.getMostSignificantBits() == n.getLong("BioMSB")
            && pcb.owner.getLeastSignificantBits() == n.getLong("BioLSB")
            && pcb.facing == n.getInteger("BioFacing") && j.power > 0 && j.power <= pcb.volts() * pcb.amps()
            && partner(pcb) != null;
    }

    private static final class Pulse {
        long when;
        int level;
    }

    /** Called by the host after a successful payment, including the last tick of short jobs. */
    static void paid(TileGrandMachine pcb) {
        if (pcb.job == null || pcb.job.extra == null || !pcb.job.extra.getBoolean(LINK)
            || pcb.status != TileRecipeMachine.RUNNING || !(pcb.used > 0)) return;
        TileGrandMachine t = partner(pcb);
        if (t == null) return;
        Pulse p = t.live instanceof Pulse ? (Pulse) t.live : new Pulse();
        p.when = pcb.getWorldObj().getTotalWorldTime();
        p.level = Math.max(0, Math.min(3, pcb.level));
        t.live = p;
        t.status = TileRecipeMachine.RUNNING;
        t.level = p.level;
    }

    @Override
    void tick(TileSoloMachine base) {
        if (!(base instanceof TileGrandMachine)) return;
        TileGrandMachine t = (TileGrandMachine) base;
        if (t.kind() != GrandKind.BIO_CHAMBER) return;
        t.status = TileRecipeMachine.IDLE;
        t.used = t.level = 0;
        t.onMagic = false;
        if (!(t.live instanceof Pulse) || t.getWorldObj() == null || t.length != 9 || !t.allowed()) return;
        Pulse p = (Pulse) t.live;
        long age = t.getWorldObj().getTotalWorldTime() - p.when;
        if (age == 0 || age == 1) {
            t.status = TileRecipeMachine.RUNNING;
            t.level = p.level;
        } else t.live = null;
    }
}
