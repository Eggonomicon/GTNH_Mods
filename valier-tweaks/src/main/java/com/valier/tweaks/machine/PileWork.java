package com.valier.tweaks.machine;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLog;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.tweaks.pipe.TeamScope;

import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.common.blocks.ItemMachines;
import gregtech.common.pollution.Pollution;
import gregtech.common.tileentities.machines.multi.MTECharcoalPit;

/** A sealed retort. Only input stacks are carbonized. No ignition or block replacement. */
final class PileWork extends SoloWork {
    private static final int CAP = TileRecipeMachine.IN * 64;
    private static final int DEPTH = 5;
    private static final String COUNT = "PileLogs";
    // Host workers are shared and execute on the server thread. Guard against callback re-entry.
    private boolean committing;

    static ItemStack donor() {
        if (!MachineProfile.gregTech()) return null;
        try {
            int id = MetaTileEntityIDs.CHARCOAL_PILE_IGNITER_CONTROLLER.ID;
            if (id != 1155 || !ItemList.Charcoal_Pile.hasBeenSet() || id >= GregTechAPI.METATILEENTITIES.length)
                return null;
            ItemStack s = ItemList.Charcoal_Pile.get(1L);
            return s != null && s.stackSize == 1 && s.getItemDamage() == id
                && GregTechAPI.METATILEENTITIES[id] instanceof MTECharcoalPit
                && ItemMachines.getMetaTileEntity(s) == GregTechAPI.METATILEENTITIES[id] ? s : null;
        } catch (RuntimeException | LinkageError unavailable) {
            return null;
        }
    }

    private static boolean brittle(ItemStack s) {
        return s != null && s.getItem() instanceof ItemBlock && s.stackSize == 1 && s.getItemDamage() == 4
            && !s.hasTagCompound() && s.getMaxStackSize() > 0 && GregTechAPI.sBlockReinforced != null
            && Block.getBlockFromItem(s.getItem()) == GregTechAPI.sBlockReinforced;
    }

    private static ItemStack product() {
        if (!ItemList.Block_BrittleCharcoal.hasBeenSet()) return null;
        ItemStack out = ItemList.Block_BrittleCharcoal.get(1L);
        return brittle(out) ? out : null;
    }

    static boolean available() {
        try {
            return donor() != null && product() != null;
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    /** Restrict the native log test to plain wood blocks with no tile or returned container. */
    private static boolean log(ItemStack s) {
        if (s == null || !(s.getItem() instanceof ItemBlock) || s.hasTagCompound() || s.stackSize <= 0
            || s.getMaxStackSize() < 2 || s.stackSize > Math.min(64, s.getMaxStackSize())
            || s.getItem().hasContainerItem(s)) return false;
        int meta = s.getItemDamage();
        Block b = Block.getBlockFromItem(s.getItem());
        if (meta < 0 || meta > 15 || b == null || b == Blocks.air || b.getMaterial() != Material.wood
            || b.hasTileEntity(meta)) return false;
        if (b == Blocks.log) return meta <= 3;
        if (b == Blocks.log2) return meta <= 1;
        if (b instanceof BlockLog) return true;
        for (int id : OreDictionary.getOreIDs(s.copy()))
            if ("logWood".equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    @Override
    boolean takes(ItemStack[] filter, int mode, ItemStack s) {
        if (mode != 0 || !MachineProfile.gregTech()) return false;
        try {
            return log(s);
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    @Override
    String note(TileSoloMachine m) {
        return m.circuit == 0 ? "Plain stacked logs only | one brittle charcoal block per log"
            : "Remove the circuit before loading a pile";
    }

    /** No traversal of the wood supply or terrain. Check only the chunks touching this fixed shell. */
    private static boolean here(TileGrandMachine m) {
        World w = m.getWorldObj();
        if (!MachineProfile.gregTech() || w == null || w.isRemote || m.owner == null || m.unloaded || m.isInvalid()
            || m.length != DEPTH || m.checkIn > 0 || m.mode != 0 || m.facing < 2 || m.facing > 5
            || m.yCoord < 1 || m.yCoord > 251) return false;
        int x = m.xCoord - (m.facing == 4 ? 0 : m.facing == 5 ? 4 : 2);
        int z = m.zCoord - (m.facing == 2 ? 0 : m.facing == 3 ? 4 : 2);
        if (!w.checkChunksExist(x, m.yCoord, z, x + 4, m.yCoord + 4, z + 4)) {
            m.checkIn = 1;
            return false;
        }
        if (w.getTileEntity(m.xCoord, m.yCoord, m.zCoord) != m || m.kind() != GrandKind.PILE || m.tier() != 1
            || !m.allowed() || !MachineProfile.canRun(m)) return false;
        for (int cx = x >> 4; cx <= (x + 4) >> 4; cx++)
            for (int cz = z >> 4; cz <= (z + 4) >> 4; cz++)
                if (!TeamScope.mayMine(m.owner, w, cx << 4, cz << 4)) return false;
        return true;
    }

    static int nativeTicks(int logs) {
        return logs < 1 || logs > CAP ? 0 : (int)Math.sqrt(240000L * logs);
    }

    static int duration(int logs) {
        return (2 * nativeTicks(logs) + 4) / 5; // as every machine here: two and a half times as fast
    }

    private static boolean bound(TileGrandMachine m, NBTTagCompound n, int size) {
        return n != null && n.getInteger(COUNT) == size && n.hasKey("PileSmoke") && n.getInteger("PileSmoke") >= 0
            && n.getLong("PileMost") == m.owner.getMostSignificantBits()
            && n.getLong("PileLeast") == m.owner.getLeastSignificantBits()
            && n.getInteger("PileDimension") == m.getWorldObj().provider.dimensionId
            && n.getInteger("PileX") == m.xCoord && n.getInteger("PileY") == m.yCoord && n.getInteger("PileZ") == m.zCoord;
    }

    private static boolean matches(TileGrandMachine m, ItemStack[] originals, ItemStack[] copies) {
        for (int i = 0; i < originals.length; i++) {
            ItemStack s = m.slots[i];
            if (s != originals[i] || !ItemStack.areItemStacksEqual(s, copies[i])) return false;
            if (s == null) continue;
            if (!m.passes(s)) return false;
            for (int j = i + 1; j < m.slots.length; j++) if (s == m.slots[j]) return false;
        }
        return true;
    }

    private static TileRecipeMachine.Job reject(TileGrandMachine m, int why) {
        m.why = why;
        return null;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine) || committing) return null;
        TileGrandMachine m = (TileGrandMachine)t;
        if (m.job != null || m.holding || !MachineProfile.gregTech()) return null;
        m.why = 0;
        int first = 0;
        while (first < TileRecipeMachine.IN && m.slots[first] == null) ++first;
        if (first == TileRecipeMachine.IN) return null;
        committing = true;
        try {
            if (!here(m)) return reject(m, TileRecipeMachine.STOPPED);
            if (m.circuit != 0 || donor() == null) return reject(m, TileSoloMachine.LACKS);
            ItemStack result = product();
            if (result == null) return reject(m, TileSoloMachine.LACKS);
            ItemStack[] originals = new ItemStack[TileRecipeMachine.IN];
            ItemStack[] copies = new ItemStack[TileRecipeMachine.IN];
            int total = 0;
            for (int i = 0; i < originals.length; i++) {
                ItemStack s = originals[i] = m.slots[i];
                if (s == null) continue;
                copies[i] = s.copy();
                if (!log(copies[i]) || !m.passes(copies[i])) return reject(m, TileSoloMachine.LACKS);
                total += copies[i].stackSize;
            }
            if (total < 1 || total > CAP || total > Math.min(64, result.getMaxStackSize()) * TileRecipeMachine.OUT)
                return reject(m, TileRecipeMachine.FULL);
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = new ItemStack[] { result.copy() };
            j.chance = new int[] { 10000 };
            j.parallel = total;
            j.fluid = new FluidStack[0];
            j.fluidChance = new int[0];
            j.total = duration(total);
            if (!m.fits(j.out, null, total)) return reject(m, TileRecipeMachine.FULL);
            int perTick = GTMod.proxy.mPollution ? Math.max(0, GTMod.proxy.mPollutionCharcoalPitPerSecond / 20) : 0;
            long smoke = (long)nativeTicks(total) * perTick;
            if (smoke > Integer.MAX_VALUE) return reject(m, TileSoloMachine.LACKS);
            NBTTagCompound n = j.extra = new NBTTagCompound();
            n.setInteger(COUNT, total);
            n.setInteger("PileSmoke", (int)smoke);
            n.setLong("PileMost", m.owner.getMostSignificantBits());
            n.setLong("PileLeast", m.owner.getLeastSignificantBits());
            n.setInteger("PileDimension", m.getWorldObj().provider.dimensionId);
            n.setInteger("PileX", m.xCoord);
            n.setInteger("PileY", m.yCoord);
            n.setInteger("PileZ", m.zCoord);
            if (!here(m) || !bound(m, n, total) || m.job != null || m.circuit != 0 || m.holding
                || !matches(m, originals, copies)) return reject(m, TileRecipeMachine.STOPPED);
            if (smoke > 0) Pollution.addPollution(m, (int)smoke);
            // A native cleanroom callback may have run. Never overwrite a stack it changed.
            if (!here(m) || !bound(m, n, total) || m.job != null || m.circuit != 0 || m.holding
                || !matches(m, originals, copies) || !m.fits(j.out, null, total)) return reject(m, TileRecipeMachine.STOPPED);
            for (int i = 0; i < originals.length; i++) m.slots[i] = null;
            m.job = j;
            m.saveSoon();
            return j;
        } catch (RuntimeException | LinkageError unavailable) {
            return m.job == null ? reject(m, TileSoloMachine.LACKS) : m.job;
        } finally {
            committing = false;
        }
    }

    /** Only a previously reserved, owner-bound job advances. Emissions are never repeated on load. */
    static boolean pay(TileGrandMachine m, int level, boolean magic) {
        TileRecipeMachine.Job j = m.job;
        if (j == null || j.power != 0 || j.eut != 0 || j.parallel < 1 || j.parallel > CAP || j.out == null
            || j.out.length != 1 || j.chance == null || j.chance.length != 1 || j.chance[0] != 10000
            || j.fluid == null || j.fluid.length != 0 || j.total != duration(j.parallel)
            || !(j.done >= 0 && j.done < j.total) || level < 0 || level > 3 || magic != (level != 0)
            || level > 0 && m.overclock != level || !Double.isFinite(m.charge) || m.charge < 0) return false;
        try {
            if (!here(m) || !bound(m, j.extra, j.parallel) || !brittle(j.out[0])) return false;
            double due = magic ? m.drain(level) : 0;
            if (!Double.isFinite(due) || magic && due <= 0 || m.charge < due) return false;
            m.charge -= due;
            m.used = 0;
            m.onMagic = magic;
            return true;
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }
}
