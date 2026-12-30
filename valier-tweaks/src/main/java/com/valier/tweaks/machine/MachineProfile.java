package com.valier.tweaks.machine;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import cpw.mods.fml.common.Loader;

/** Chosen once after FML discovery. A missing recipe, optional add-on or fuel never enables a cheaper route. */
public final class MachineProfile {

    private static final boolean GT = Loader.isModLoaded("gregtech");
    private static final String LOCAL = "valiertweaks.steam";
    private static final String JOB = "ValierStandaloneSmelt";

    private MachineProfile() {}

    private static boolean loaded;

    /** Every mod's machines are there: what was missing before may be asked for again. */
    static boolean loaded() {
        return loaded;
    }

    /** At load complete: BartWorks makes its machines after the recipes of ours were made. */
    public static void loadComplete() {
        loaded = true;
        if (!GT) return;
        SoloCrafting.machines(true);
        GrandCrafting.machines(true);
        try {
            ChipWork.page();
        } catch (Throwable e) {
            com.valier.tweaks.ValierTweaks.LOG.error("The Chipworks' recipes can't be read", e);
        }
    }

    public static boolean patterns() {
        return GT && Loader.isModLoaded("appliedenergistics2");
    }

    public static boolean gregTech() {
        return GT;
    }

    /** Called during post-init so other providers get first choice. No world block or bucket is registered. */
    public static void finishLoading() {
        if (!GT && FluidRegistry.getFluid("steam") == null && FluidRegistry.getFluid(LOCAL) == null) {
            FluidRegistry.registerFluid(new Fluid(LOCAL).setGaseous(true).setTemperature(373));
        }
    }

    public static Fluid steam() {
        Fluid steam = FluidRegistry.getFluid("steam");
        return GT || steam != null ? steam : FluidRegistry.getFluid(LOCAL);
    }

    /** Our own, or null while another mod's steam is used. */
    public static Fluid ownSteam() {
        Fluid own = GT ? null : FluidRegistry.getFluid(LOCAL);
        return own == steam() ? own : null;
    }

    static boolean supported(SteamKind kind) {
        return GT || kind == SteamKind.FURNACE || kind == SteamKind.WATER_PUMP;
    }

    static boolean enabled(TileRecipeMachine m) {
        return GT || m instanceof TileSteamMachine && ((TileSteamMachine) m).kind() == SteamKind.FURNACE;
    }

    /** The dev client's pictures show machines at made-up work without GregTech. */
    /** The picture mode of 2.24.0: a machine with a job in it is shown at work, whatever its own work would say. */
    static final boolean POSED = "late".equals(System.getProperty("valiertweaks.devclient"));
    private static final boolean PICTURES = !System.getProperty("valiertweaks.devclient", "alone")
        .equals("alone");

    static boolean canRun(TileRecipeMachine m) {
        if (PICTURES) return true;
        if (!enabled(m)) return false;
        // A job from a different profile has reserved inputs. Leave it intact for the original profile.
        if (m.job == null) return true;
        boolean local = m.job.extra != null && m.job.extra.getBoolean(JOB);
        return local != GT;
    }

    static boolean accepts(TileRecipeMachine m, ItemStack s) {
        return GT ? SteamRecipes.takes(m, s) : enabled(m) && result(s) != null;
    }

    static ItemStack result(ItemStack s) {
        if (GT || s == null || s.stackSize <= 0 || s.getItem() == null || s.getItem().hasContainerItem(s)) return null;
        ItemStack output = FurnaceRecipes.smelting().getSmeltingResult(s);
        return output == null || output.getItem() == null || output.stackSize <= 0 ? null : output;
    }

    /** Reuse the existing steam cost, NBT job, output buffers, overclock and pause logic. */
    static TileRecipeMachine.Job smelt(TileRecipeMachine m) {
        if (GT || !enabled(m) || m.job != null) return null;
        m.why = 0;
        for (int i = 0; i < TileRecipeMachine.IN; i++) {
            ItemStack input = m.slots[i];
            ItemStack output = result(input);
            if (output == null || !m.passes(input)) continue;
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = new ItemStack[] { output.copy() };
            j.chance = new int[] { 10000 };
            j.fluid = new FluidStack[0];
            j.fluidChance = new int[0];
            j.parallel = 1;
            if (!m.fits(j.out, j.fluid, 1)) {
                m.why = TileRecipeMachine.FULL;
                continue;
            }
            j.extra = new NBTTagCompound();
            j.extra.setBoolean(JOB, true);
            m.plan(j, 4, 1, 200);
            if (--input.stackSize == 0) m.slots[i] = null;
            m.why = 0;
            m.markDirty();
            return j;
        }
        return null;
    }
}
