package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.pipe.TeamScope;

import bartworks.common.items.ItemStonageRotors;
import bartworks.common.loaders.ItemRegistry;
import bartworks.common.tileentities.classic.TileEntityRotorBlock;
import bartworks.common.tileentities.multis.MTEWindmill;
import cpw.mods.fml.common.Loader;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.MetaTileEntityIDs;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.blocks.ItemMachines;
import ic2.api.item.IKineticRotor;

/** A kinetic LV grinder. The real wind hub supplies both the weather sample and the replaceable rotor. */
final class WindWork extends SoloWork {
    private static final int HUB = 7, DEPTH = 5, MAX = 16, LV = 32, FACTOR = 4; // GregTech's Windmill: 8
    private static final String LOAD = "WindLanes";
    private static final FluidStack[] DRY = new FluidStack[0];

    static ItemStack donor() {
        if (!MachineProfile.gregTech() || !Loader.isModLoaded("IC2")) return null;
        try {
            int id = MetaTileEntityIDs.Windmill.ID;
            if (id != 12698 || id >= GregTechAPI.METATILEENTITIES.length || ItemRegistry.ROTORBLOCK == null)
                return null;
            IMetaTileEntity raw = GregTechAPI.METATILEENTITIES[id];
            if (raw == null || raw.getClass() != MTEWindmill.class) return null;
            ItemStack stack = ((MTEWindmill)raw).getStackForm(1L);
            return stack != null && stack.stackSize == 1 && stack.getItemDamage() == id
                && ItemMachines.getMetaTileEntity(stack) == raw ? stack : null;
        } catch (LinkageError | RuntimeException unavailable) {
            return null;
        }
    }

    static boolean available() {
        return donor() != null;
    }

    static int lanes(int wind) {
        return wind < 1 || wind >= 50 ? 0 : wind < 10 ? 2 : wind < 20 ? 4 : wind < 30 ? 8 : MAX;
    }

    private static boolean shellLoaded(TileGrandMachine m, World w) {
        // The common finder can retain its previous length while a distant shell chunk is absent.
        int dx = m.facing == 4 ? 4 : m.facing == 5 ? -4 : 0;
        int dz = m.facing == 2 ? 4 : m.facing == 3 ? -4 : 0;
        int x = m.xCoord + (dx == 0 ? -2 : Math.min(0, dx));
        int z = m.zCoord + (dz == 0 ? -2 : Math.min(0, dz));
        if (w.checkChunksExist(x, m.yCoord, z, x + 4, m.yCoord + 8, z + 4)) return true;
        m.checkIn = 1;
        return false;
    }

    private static boolean here(TileGrandMachine m) {
        World w = m.getWorldObj();
        return MachineProfile.gregTech() && Loader.isModLoaded("IC2") && w != null && !w.isRemote
            && !m.unloaded && !m.isInvalid() && m.length == DEPTH && m.owner != null && m.mode == 0
            && m.facing >= 2 && m.facing <= 5 && m.yCoord > 0 && m.yCoord <= 247
            && shellLoaded(m, w) && w.blockExists(m.xCoord, m.yCoord, m.zCoord) && w.getTileEntity(m.xCoord, m.yCoord, m.zCoord) == m
            && m.kind() == GrandKind.WINDMILL && m.tier() == 1 && m.allowed()
            && MachineProfile.canRun(m) && TeamScope.mayMine(m.owner, w, m.xCoord, m.zCoord);
    }

    /** One hub at one same-column socket. No neighboring search, fake wind, tile cache or chunk request. */
    private static TileEntityRotorBlock hub(TileGrandMachine m) {
        if (!here(m)) return null;
        World w = m.getWorldObj();
        int x = m.xCoord, y = m.yCoord + HUB, z = m.zCoord;
        if (!w.blockExists(x, y, z) || w.getBlock(x, y, z) != ItemRegistry.ROTORBLOCK) return null;
        TileEntity tile = w.getTileEntity(x, y, z);
        if (tile == null || tile.getClass() != TileEntityRotorBlock.class || tile.isInvalid()
            || tile.getWorldObj() != w || tile.xCoord != x || tile.yCoord != y || tile.zCoord != z) return null;
        TileEntityRotorBlock r = (TileEntityRotorBlock)tile;
        if (r.getFacing() != m.facing || !r.getActive() || r.rotorSlot.isEmpty()) return null;
        ItemStack s = r.rotorSlot.get();
        if (s == null || s.stackSize != 1 || !(s.getItem() instanceof IKineticRotor)) return null;
        IKineticRotor rotor = (IKineticRotor)s.getItem();
        int speed = r.getWindStrength();
        if (!rotor.isAcceptedType(s, IKineticRotor.GearboxType.WIND)
            || speed < rotor.getMinWindStrength(s) || speed > rotor.getMaxWindStrength(s)
            || lanes(speed) == 0 || r.getGrindPower() <= 0) return null;
        if (rotor instanceof ItemStonageRotors) {
            ItemStonageRotors sail = (ItemStonageRotors)rotor;
            int damage = sail.getDamageOfStack(s);
            if (damage < 0 || damage >= sail.getMaxDamageEx()) return null;
        } else if (!s.isItemStackDamageable() || s.getItemDamage() < 0 || s.getItemDamage() >= s.getMaxDamage())
            return null;
        return r;
    }

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.stackSize > 0
            && s.stackSize <= Math.min(64, s.getMaxStackSize()) && !s.getItem().hasContainerItem(s);
    }

    /** Find the real recipe with a defensive input. Reject ambiguous costs and special processing gates. */
    private static GTRecipe recipe(ItemStack candidate) {
        if (!plain(candidate)) return null;
        GTRecipe r = SteamRecipes.find(RecipeMaps.maceratorRecipes, new ItemStack[] { candidate.copy() }, DRY, LV, null);
        if (r == null || !r.mEnabled || r.mFakeRecipe || r.mNeedsEmptyOutput || r.mSpecialItems != null
            || r.mSpecialValue != 0 || r.mEUt <= 0 || r.mEUt > LV || r.mDuration <= 0
            || r.mDuration > Integer.MAX_VALUE / FACTOR || r.mInputs == null || r.mInputs.length != 1
            || r.mInputs[0] == null || r.mInputs[0].stackSize <= 0 || r.mInputs[0].hasTagCompound() || r.getInputChance(0) != 10000
            || r.mFluidInputs == null || r.mFluidInputs.length != 0 || r.mFluidOutputs == null
            || r.mFluidOutputs.length != 0 || r.mOutputs == null || r.mOutputs.length == 0) return null;
        ItemStack out = r.mOutputs[0];
        int chance = r.getOutputChance(0);
        return out != null && out.getItem() != null && out.stackSize > 0
            && out.stackSize <= Math.min(64, out.getMaxStackSize()) && chance > 0 && chance <= 10000 ? r : null;
    }

    private static boolean feed(ItemStack s) {
        if (!MachineProfile.gregTech() || !plain(s)) return false;
        try {
            ItemStack trial = s.copy();
            trial.stackSize = Math.min(64, s.getMaxStackSize());
            return recipe(trial) != null;
        } catch (LinkageError | RuntimeException unavailable) {
            return false;
        }
    }

    @Override
    boolean takes(ItemStack[] filter, int mode, ItemStack s) {
        return mode == 0 && feed(s);
    }

    static int wants(TileGrandMachine m, ItemStack s) {
        if (m.kind() != GrandKind.WINDMILL || m.mode != 0 || m.circuit != 0 || !m.allowed() || !MachineProfile.canRun(m)
            || !plain(s) || !m.passes(s)) return 0;
        ItemStack prev = m.slots[0];
        if (prev != null && (!TileMachine.same(s, prev) || prev.stackSize >= prev.getMaxStackSize())) return 0;
        return feed(s) ? 1 : 0;
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.maceratorRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine)t;
        if (m.getWorldObj() == null || m.getWorldObj().isRemote) return "Wind grinder | slot 1 | primary only";
        try {
            TileEntityRotorBlock r = hub(m);
            if (r == null) return "Check rotor 7 blocks up, facing, wind and clearance";
            int n = lanes(r.getWindStrength());
            int need = m.job == null || m.job.extra == null ? 0 : m.job.extra.getInteger(LOAD);
            return "Wind " + r.getWindStrength() + " | " + n + " lanes" + (need > n ? " | waiting for " + need : " | primary only");
        } catch (LinkageError | RuntimeException missing) {
            return "Wind hub unavailable";
        }
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine t) {
        if (!(t instanceof TileGrandMachine)) return null;
        TileGrandMachine m = (TileGrandMachine)t;
        if (m.job != null || m.holding || !MachineProfile.gregTech()) return null;
        m.why = 0;
        ItemStack actual = m.slots[0];
        if (actual == null) return null;
        try {
            for (int i = 1; i < m.slots.length; ++i) if (m.slots[i] == actual) return null;
            if (m.circuit != 0 || !plain(actual) || !m.passes(actual)) {
                m.why = TileSoloMachine.LACKS;
                return null;
            }
            TileEntityRotorBlock r = hub(m);
            if (r == null) {
                m.why = TileSoloMachine.ROTOR;
                return null;
            }
            int maximum = lanes(r.getWindStrength());
            ItemStack snapshot = actual.copy();
            GTRecipe recipe = recipe(snapshot);
            if (recipe == null || SoloRecipes.refuses(m, recipe) != 0) {
                m.why = TileSoloMachine.LACKS;
                return null;
            }
            ItemStack primary = recipe.mOutputs[0].copy();
            int duration = FACTOR * recipe.mDuration;
            int laneCost = recipe.mInputs[0].stackSize;
            int capacity = snapshot.stackSize / laneCost;
            int parallel = Math.min(maximum, capacity);
            if (parallel == 0) return null;
            // Aggregate only full, short rounds. No incomplete parallel receives a free fraction of a tick.
            int rounds = Math.min(capacity / parallel, 1 + (TileSoloMachine.BATCH - 1) / duration);
            int qty = parallel * rounds;
            ItemStack[] out = { primary };
            if (!m.fits(out, null, qty)) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            ItemStack trial = snapshot.copy();
            if (!recipe.isRecipeInputEqual(true, false, qty, DRY, trial)
                || trial.stackSize != snapshot.stackSize - laneCost * qty
                || !trial.isItemEqual(snapshot) || trial.hasTagCompound()) return null;
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = out;
            j.chance = new int[] { recipe.getOutputChance(0) };
            j.parallel = qty;
            j.total = (double)duration * rounds;
            j.fluid = DRY;
            j.fluidChance = new int[0];
            j.extra = new NBTTagCompound();
            j.extra.setInteger(LOAD, parallel);
            if (m.slots[0] != actual || !ItemStack.areItemStacksEqual(actual, snapshot) || m.job != null
                || m.circuit != 0 || !m.passes(actual) || hub(m) != r || lanes(r.getWindStrength()) < parallel) return null;
            m.slots[0] = trial.stackSize == 0 ? null : trial;
            m.saveSoon();
            return j;
        } catch (RuntimeException | LinkageError unavailable) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
    }

    /** Called by the host in place of EU payment, once for every tick which advances a reserved batch. */
    static boolean pay(TileGrandMachine m, int level, boolean magic) {
        TileRecipeMachine.Job j = m.job;
        if (j == null || j.extra == null || level < 0 || level > 3 || magic != (level != 0)
            || level > 0 && m.overclock != level || !Double.isFinite(m.charge) || m.charge < 0
            || j.power != 0 || j.eut != 0 || !Double.isFinite(j.total) || j.total <= 0 || !(j.done >= 0 && j.done < j.total)) return false;
        int need = j.extra.getInteger(LOAD);
        if (need < 1 || need > MAX || j.parallel < need || j.parallel % need != 0 || j.parallel > 64) return false;
        try {
            double due = magic ? m.drain(level) : 0;
            if (!Double.isFinite(due) || magic && due <= 0 || m.charge < due) return false;
            TileEntityRotorBlock r = hub(m);
            if (r == null || lanes(r.getWindStrength()) < need) return false;
            ItemStack installed = r.rotorSlot.get();
            int wear = r.getGrindPower();
            if (installed == null || wear < 1) return false;
            if (installed.getItem() instanceof ItemStonageRotors) {
                ItemStonageRotors rotor = (ItemStonageRotors)installed.getItem();
                int left = rotor.getMaxDamageEx() - rotor.getDamageOfStack(installed);
                if (left <= 0) return false;
                if (wear >= left) r.rotorSlot.clear();
                else rotor.damageItemStack(installed, wear);
            } else if (r.rotorSlot.damage(wear, false) == null) return false;
            r.markDirty();
            m.charge -= due;
            m.used = 0;
            m.onMagic = magic;
            return true;
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }
}
