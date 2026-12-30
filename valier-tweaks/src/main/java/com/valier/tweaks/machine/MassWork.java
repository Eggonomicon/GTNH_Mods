package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.Element;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.items.behaviors.BehaviourDataOrb;
import gregtech.common.tileentities.machines.basic.MTEMassfabricator;

/** Native amplification, GT's configured mass cycle, and a switchable industrial copying press. */
final class MassWork extends SoloWork {
    private static final ItemStack[] NONE = new ItemStack[0];
    private static final FluidStack[] DRY = new FluidStack[0];
    private final MachineKind kind;

    MassWork(MachineKind kind) {
        this.kind = kind;
    }

    static boolean orb(ItemStack s) {
        if (s == null || s.getItem() == null || !ItemList.Tool_DataOrb.isStackEqual(s, false, true)
            || !"Elemental-Scan".equals(BehaviourDataOrb.getDataTitle(s))) return false;
        String name = BehaviourDataOrb.getDataName(s);
        if (name == null || name.isEmpty()) return false;
        Element e = Element.get(name);
        return e != null && e != Element._NULL && e.name().equals(name)
            && e.mLinkedMaterials != null && !e.mLinkedMaterials.isEmpty();
    }

    static boolean cell(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && s.isItemEqual(Materials.Empty.getCells(1));
    }

    private static boolean plain(ItemStack s) {
        return s != null && s.getItem() != null && !s.hasTagCompound() && !GTUtility.isAnyIntegratedCircuit(s);
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        if (kind == SoloKind.AMPLIFAB) return RecipeMaps.amplifierRecipes.containsInput(s);
        if (kind != GrandKind.COPIER) return false;
        return mode == 0 ? orb(s) || cell(s) : mode == 1 && plain(s) && RecipeMaps.industrialChiselRecipes.containsInput(s);
    }

    @Override
    boolean makes(ItemStack s) {
        return kind == GrandKind.COPIER && plain(s) && RecipeMaps.industrialChiselRecipes.containsInput(s);
    }

    @Override
    boolean takes(Fluid f) {
        if (f == null) return false;
        if (kind == SoloKind.MASSFAB) return f == Materials.UUAmplifier.getFluid(1).getFluid();
        return kind == GrandKind.COPIER && f == Materials.UUMatter.getFluid(1).getFluid();
    }

    @Override
    String[] pages() {
        if (kind == SoloKind.AMPLIFAB) return new String[] { RecipeMaps.amplifierRecipes.unlocalizedName };
        if (kind == SoloKind.MASSFAB) return new String[] { RecipeMaps.massFabFakeRecipes.unlocalizedName };
        return new String[] { RecipeMaps.replicatorRecipes.unlocalizedName, RecipeMaps.industrialChiselRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        if (kind == SoloKind.AMPLIFAB) return "Scrap or scrapbox to UU-Amplifier";
        if (kind == SoloKind.MASSFAB) return MTEMassfabricator.sRequiresUUA || m.circuit > 0
            ? "Needs UU-Amplifier" : "Optional amplifier. Circuit 1 requires it";
        if (m.tier() < 4) return "EV core or higher";
        return m.mode == 0 ? "One scanned orb + UU-Matter" : "Plain target OR circuit 1-24";
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.tier() < (kind == GrandKind.COPIER ? 4 : 1)) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        if (kind == SoloKind.AMPLIFAB) return amplify(m);
        if (kind == SoloKind.MASSFAB) return fabricate(m);
        if (kind != GrandKind.COPIER) return null;
        return m.mode == 0 ? replicate(m) : m.mode == 1 ? carve(m) : null;
    }

    private static boolean runnable(TileSoloMachine m, GTRecipe r) {
        return r != null && r.mEnabled && !r.mFakeRecipe && r.mEUt > 0 && r.mEUt <= m.volts() && r.mDuration > 0;
    }

    private static TileRecipeMachine.Job amplify(TileSoloMachine m) {
        ItemStack[] items = SteamRecipes.items(m);
        if (items.length == 0) return null;
        RecipeMap<?> map = RecipeMaps.amplifierRecipes;
        GTRecipe r = SteamRecipes.find(map, items, DRY, m.volts(), null);
        if (!runnable(m, r) || r.mInputs.length == 0 || r.mFluidInputs.length != 0
            || r.mFluidOutputs.length != 1 || r.mFluidOutputs[0] == null || r.mFluidOutputs[0].amount <= 0
            || !r.mFluidOutputs[0].isFluidEqual(Materials.UUAmplifier.getFluid(1))) return null;
        boolean consumes = false;
        for (ItemStack input : r.mInputs) if (input != null && input.stackSize > 0) consumes = true;
        return consumes ? SteamRecipes.run(m, r, map.getAmperage(), items, DRY) : null;
    }

    private static long amount(TileSoloMachine m, FluidStack match) {
        long available = 0;
        for (FluidStack f : m.fluidIn) if (f != null && f.amount > 0 && f.isFluidEqual(match)) available += f.amount;
        return available;
    }

    private static void debit(TileSoloMachine m, FluidStack match, long remaining) {
        for (int i = 0; i < m.fluidIn.length && remaining > 0; i++) {
            FluidStack f = m.fluidIn[i];
            if (f == null || f.amount <= 0 || !f.isFluidEqual(match)) continue;
            int used = (int) Math.min(remaining, f.amount);
            f.amount -= used;
            remaining -= used;
            if (f.amount == 0) m.fluidIn[i] = null;
        }
        m.saveSoon();
    }

    private static TileRecipeMachine.Job fabricate(TileSoloMachine m) {
        int need = MTEMassfabricator.sUUAperUUM;
        if (need < 1) return null;
        FluidStack amp = Materials.UUAmplifier.getFluid(need);
        boolean assisted = amount(m, amp) >= need;
        if (!assisted && (MTEMassfabricator.sRequiresUUA || m.circuit > 0)) {
            m.why = TileSoloMachine.LACKS;
            return null;
        }
        // GT only publishes these two display recipes. Its machine explicitly selects the cycle.
        // Read the configured duration and EU from that exact cycle. Never execute arbitrary fake recipes.
        GTRecipe cycle = assisted ? MTEMassfabricator.uuaRecipe : MTEMassfabricator.nonUUARecipe;
        FluidStack uu = Materials.UUMatter.getFluid(1);
        if (cycle == null || !cycle.mEnabled || cycle.mDuration <= 0 || cycle.mEUt <= 0
            || cycle.mFluidOutputs.length != 1 || !uu.isFluidEqual(cycle.mFluidOutputs[0])
            || cycle.mFluidOutputs[0].amount != 1 || cycle.mFluidInputs.length != (assisted ? 1 : 0)
            || assisted && (!amp.isFluidEqual(cycle.mFluidInputs[0]) || cycle.mFluidInputs[0].amount != need)) return null;
        // GregTech's own cycle for four fifths of its EU, on all the amps there are: its machine only doubles its EU a tier
        double energy = (double) cycle.mEUt * cycle.mDuration * m.power(), draw = m.amps() * (double) m.volts();
        int n = (int) Math.max(1, Math.min(1_000, Math.ceil(TileSoloMachine.BATCH * draw / energy)));
        if (assisted) n = (int) Math.min(n, amount(m, amp) / need);
        while (n > 0 && !m.fits(NONE, new FluidStack[] { uu }, n)) n = n * 3 / 4;
        if (n < 1) {
            m.why = TileRecipeMachine.FULL;
            return null;
        }
        TileRecipeMachine.Job j = GrandWork.parts(m, Collections.<ItemStack>emptyList(), new int[0],
            Collections.singletonList(uu), new int[] { 10_000 }, n, 0, (int) Math.min(m.volts(), cycle.mEUt), cycle.mDuration);
        j.total = Math.max(5, energy * n / draw);
        j.power = energy * n / j.total;
        if (assisted) debit(m, amp, (long) need * n);
        return j;
    }

    private static TileRecipeMachine.Job replicate(TileSoloMachine m) {
        return replicate(m, null, null);
    }

    static TileRecipeMachine.Job replicate(TileSoloMachine m, ItemStack key, int[] bank) {
        int slots = bank==null ? TileRecipeMachine.IN : bank.length;
        List<ItemStack> cells = new ArrayList<>();
        long cellCount = 0;
        for (int n = 0; n < slots; n++) {
            int i = bank==null ? n : bank[n];
            ItemStack s = m.slots[i];
            if (s == null) continue;
            if (s.stackSize <= 0) return null;
            if (cell(s)) {
                cells.add(s.copy());
                cellCount += s.stackSize;
                continue;
            }
            if (bank!=null) continue; // All sixteen physical slots already validated by OrreryWork.
            if (key != null || s.stackSize != 1 || !orb(s)) return null;
            key = s;
        }
        if (key == null) return null;
        FluidStack uu = Materials.UUMatter.getFluid(1);
        List<FluidStack> reserves = new ArrayList<>();
        for (FluidStack f : m.fluidIn) if (f != null && f.amount > 0 && uu.isFluidEqual(f)) reserves.add(f.copy());
        if (reserves.isEmpty()) return null;
        FluidStack[] work = reserves.toArray(new FluidStack[0]);
        RecipeMap<?> map = RecipeMaps.replicatorRecipes;
        ItemStack[] carriers = cells.toArray(new ItemStack[0]);
        GTRecipe r;
        try {
            r = map.findRecipeQuery().items(carriers).fluids(work).specialSlot(key.copy()).voltage(m.volts()).find();
        } catch (NullPointerException absentMaterial) {
            // The pack's ReplicatorBackend dereferences a missing material recipe before returning null.
            return null;
        }
        if (!runnable(m, r) || r.mInputs.length > 1 || r.mFluidInputs.length != 1
            || !uu.isFluidEqual(r.mFluidInputs[0]) || r.mFluidInputs[0].amount <= 0
            || r.mOutputs.length + r.mFluidOutputs.length == 0) return null;
        // An element without a dust or extractable liquid may require empty cells. Never conjure its container.
        int containers = 0;
        if (r.mInputs.length == 1) {
            if (!cell(r.mInputs[0]) || r.mInputs[0].stackSize <= 0) return null;
            containers = r.mInputs[0].stackSize;
            if (containers > cellCount) return null;
        }
        int cost = r.mFluidInputs[0].amount;
        long available = amount(m, uu);
        if (available < cost) return null;
        // Run on copies. Only after voltage, recipes, true parallel and output checks pass is the
        // exact cost of the accepted batch withdrawn. The special-slot orb never joins the inputs.
        TileRecipeMachine.Job j = SteamRecipes.run(m, r, map.getAmperage(), carriers, work);
        if (j == null || j.parallel <= 0) return null;
        long due = (long) cost * j.parallel;
        long cellDue = (long) containers * j.parallel;
        if (due > available || cellDue > cellCount) return null;
        for (int n = 0; n < slots && cellDue > 0; n++) {
            int i = bank==null ? n : bank[n];
            ItemStack s = m.slots[i];
            if (!cell(s)) continue;
            int used = (int) Math.min(cellDue, s.stackSize);
            s.stackSize -= used;
            cellDue -= used;
            if (s.stackSize == 0) m.slots[i] = null;
        }
        debit(m, uu, due);
        return j;
    }

    private static TileRecipeMachine.Job carve(TileSoloMachine m) {
        if (m.circuit < 0 || m.circuit > 24) return null;
        ItemStack target = null;
        for (ItemStack s : m.filter) if (s != null) {
            if (!plain(s)) return null;
            target = s.copy();
            target.stackSize = 1;
            break;
        }
        // Chisel's target recipe copies a template verbatim. Restrict it to untagged block variants.
        if ((target == null) != (m.circuit > 0)) {
            m.why = TileSoloMachine.PICK;
            return null;
        }
        for (int i = 0; i < TileRecipeMachine.IN; i++) if (m.slots[i] != null && !plain(m.slots[i])) return null;
        ItemStack[] items = SteamRecipes.items(m);
        if (items.length <= (m.circuit > 0 ? 1 : 0)) return null;
        RecipeMap<?> map = RecipeMaps.industrialChiselRecipes;
        GTRecipe r = map.findRecipeQuery().items(items).fluids(DRY).specialSlot(target).voltage(m.volts()).find();
        if (!runnable(m, r) || r.mInputs.length == 0 || r.mOutputs.length != 1 || r.mFluidInputs.length != 0
            || r.mFluidOutputs.length != 0 || !plain(r.mOutputs[0]) || r.mOutputs[0].stackSize != 1
            || target != null && !target.isItemEqual(r.mOutputs[0])) return null;
        boolean consumes = false;
        for (ItemStack s : r.mInputs) if (s != null && s.stackSize > 0) {
            if (consumes || s.stackSize != 1 || !plain(s) || s.isItemEqual(r.mOutputs[0])) return null;
            consumes = true;
        }
        return consumes ? SteamRecipes.run(m, r, map.getAmperage(), items, DRY) : null;
    }
}
