package com.valier.tweaks.machine;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.AssemblyLineUtils;
import gregtech.api.util.GTRecipe.RecipeAssemblyLine;
import gregtech.common.WirelessDataStore;
import gregtech.common.misc.spaceprojects.SpaceProjectManager;

/**
 * Ordered assembly buses, one per real input slot. A written stick occupies the last slot.
 * Without one, all nine slots are buses and the owner's GT data network supplies the grant.
 * Visual recipes, filters and recipe hashes alone never authorize assembly.
 */
final class AssemblyWork extends SoloWork {

    static final int MIN_TIER = 5;
    /** Where the data stick goes, and how many parts it takes: eight before the stick, eight in what are output slots elsewhere. */
    private static final int LAST = TileRecipeMachine.IN - 1;
    static final int PARTS = 16;

    static int slotOf(int part) {
        return part < LAST ? part : part + 2;
    }

    /** The part a slot holds, or -1. */
    static int partIn(int slot) {
        return slot < 0 || slot >= PARTS + 2 || slot == LAST || slot == LAST + 1 ? -1 : slot < LAST ? slot : slot - 2;
    }

    /** The parts of the stick's recipes that an item is, among those that go with what is in it already. */
    static int wants(TileGrandMachine m, ItemStack s) {
        ItemStack stick = m.slots[LAST];
        if (stick == null || !slot(m, LAST, stick)) return 0;
        int all = 0;
        for (RecipeAssemblyLine r : AssemblyLineUtils.findALRecipeFromDataStick(stick)) {
            if (!supported(r)) continue;
            int bits = 0;
            boolean goes = true;
            for (int i = 0; i < PARTS && goes; i++) {
                ItemStack has = m.slots[slotOf(i)];
                if (has != null) goes = i < r.mInputs.length && RecipeAssemblyLine.getMatchedIngredientAmount(has, r.mInputs[i], r.mOreDictAlt[i]) > 0;
                if (i < r.mInputs.length && RecipeAssemblyLine.getMatchedIngredientAmount(s, r.mInputs[i], r.mOreDictAlt[i]) > 0) bits |= 1 << i;
            }
            if (goes) all |= bits;
        }
        return all;
    }
    private static final String PASS = "AssemblyPass";

    /** Snapshots the registration list after loading. The slot index is a routing hint only. */
    private static final class Index {
        final int count = RecipeAssemblyLine.sAssemblylineRecipes.size();
        final Map<Item, Integer> masks = new IdentityHashMap<>();
        final Set<Fluid> fluids = Collections.newSetFromMap(new IdentityHashMap<Fluid, Boolean>());
        final Map<RecipeAssemblyLine, Integer> ids = new IdentityHashMap<>();

        Index() {
            for (int k = 0; k < count; k++) {
                RecipeAssemblyLine r = RecipeAssemblyLine.sAssemblylineRecipes.get(k);
                if (!supported(r)) continue;
                ids.put(r, k);
                for (int i = 0; i < r.mInputs.length; i++) {
                    ItemStack[] alternatives = r.mOreDictAlt[i];
                    if (alternatives == null || alternatives.length == 0) index(r.mInputs[i], i);
                    else for (ItemStack s : alternatives) index(s, i);
                }
                for (FluidStack f : r.mFluidInputs) if (f != null && f.getFluid() != null) fluids.add(f.getFluid());
            }
        }

        private void index(ItemStack s, int i) {
            if (s != null && s.getItem() != null) masks.put(s.getItem(), masks.getOrDefault(s.getItem(), 0) | 1 << i);
        }
    }

    private static volatile Index known;

    private static Index index() {
        Index i = known;
        if (i == null || i.count != RecipeAssemblyLine.sAssemblylineRecipes.size()) known = i = new Index();
        return i;
    }

    private static boolean supported(RecipeAssemblyLine r) {
        // No cleanroom or scanner-special flag exists in this 1.7.10 native line type.
        // Refuse subclasses that may carry extra requirements.
        return r != null && r.getClass() == RecipeAssemblyLine.class
            && r.mInputs != null && r.mInputs.length > 0 && r.mInputs.length <= PARTS
            && r.mOreDictAlt != null && r.mOreDictAlt.length == r.mInputs.length
            && r.mFluidInputs != null && r.mFluidInputs.length <= TileGrandMachine.TANKS_IN
            && r.mEUt > 0 && r.mDuration > 0 && valid(r.mOutput);
    }

    private static boolean valid(ItemStack s) {
        return s != null && s.getItem() != null && s.stackSize > 0 && s.stackSize <= 64;
    }

    static boolean slot(TileGrandMachine m, int i, ItemStack s) {
        if (s == null) return false;
        if (i == LAST) {
            if (!AssemblyLineUtils.isItemDataStick(s)) return false;
            // Scanner and research station write a timestamp. NEI display
            // sticks carry an output but are deliberately created without it.
            return s.stackSize == 1 && AssemblyLineUtils.doesDataStickHaveOutput(s)
                && s.getTagCompound().getLong("lastUpdate") > 0;
        }
        int part = partIn(i);
        return part >= 0 && (index().masks.getOrDefault(s.getItem(), 0) & 1 << part) != 0;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return s != null && (index().masks.containsKey(s.getItem()) || slot(null, LAST, s));
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && index().fluids.contains(f);
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.assemblylineVisualRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        return "Parts in NEI's order, data stick last";
    }

    private static int amount(ItemStack in, ItemStack primary, ItemStack[] alternatives) {
        if (!valid(in) || !valid(primary)) return -1;
        // GT chooses the exact alternate's count but ignores NBT. Also require that
        // the registered ingredient that supplied that count matches the NBT.
        if (alternatives != null) for (ItemStack alt : alternatives) if (!valid(alt)) return -1;
        int n = RecipeAssemblyLine.getMatchedIngredientAmount(in, primary, alternatives);
        if (n <= 0 || in.stackSize < n) return -1;
        if (alternatives == null || alternatives.length == 0) {
            return ItemStack.areItemStackTagsEqual(in, primary) ? n : -1;
        }
        for (ItemStack alt : alternatives) {
            if (alt.stackSize == n && ItemStack.areItemStackTagsEqual(in, alt)
                && RecipeAssemblyLine.getMatchedIngredientAmount(in, alt, null) == n) return n;
        }
        return -1;
    }

    private static NBTTagCompound item(ItemStack s, int count) {
        ItemStack copy = s.copy();
        copy.stackSize = count;
        return copy.writeToNBT(new NBTTagCompound());
    }

    static final class Plan {
        final int[] take = new int[PARTS];
        final int[] drain = new int[TileGrandMachine.TANKS_IN];
        final NBTTagCompound key = new NBTTagCompound();
        int batch;
        RecipeAssemblyLine recipe;

        boolean match(TileGrandMachine m, RecipeAssemblyLine r, int fixed, ItemStack stick, boolean procession) {
            if (r.mInputs.length > PARTS) return false;
            int once = m.atOnce(r.mEUt, 1, m.parallel()), n = Integer.MAX_VALUE;
            for (int i = 0; i < PARTS; i++) {
                ItemStack s = m.slots[slotOf(i)];
                if (i >= r.mInputs.length) {
                    if (s != null) return false;
                    continue;
                }
                if (s == null || s == stick) return false;
                for (int j = 0; j < i; j++) if (m.slots[slotOf(j)] == s) return false;
                int need = amount(s, r.mInputs[i], r.mOreDictAlt[i]);
                if (need <= 0) return false;
                take[i] = need;
                n = Math.min(n, s.stackSize / need);
            }

            // VT merges equal fluids in the same tank. Sum repeated requirements
            // against ONE budget and retain tags. Pipe insertion order is immaterial.
            for (FluidStack f : r.mFluidInputs) {
                if (f == null || f.getClass() != FluidStack.class || f.getFluid() == null || f.amount <= 0) return false;
                int i = 0;
                while (i < m.fluidIn.length && (m.fluidIn[i] == null || !m.fluidIn[i].isFluidEqual(f))) i++;
                if (i >= m.fluidIn.length || (long) drain[i] + f.amount > m.fluidIn[i].amount) return false;
                drain[i] += f.amount;
                n = Math.min(n, m.fluidIn[i].amount / drain[i]);
            }
            for (int i = 0; i < drain.length; i++) if (m.fluidIn[i] != null && drain[i] == 0) return false;
            if (m.volts() < r.mEUt) {
                m.why = TileSoloMachine.BETTER_CORE;
                return false;
            }
            if (procession) {
                ItemStack out = m.slots[LAST + 1];
                int room = Math.min(64, r.mOutput.getMaxStackSize());
                if (out != null) room = TileMachine.same(out, r.mOutput) ? room - out.stackSize : 0;
                n = Math.min(n, room / r.mOutput.stackSize);
                if (n <= 0 || fixed > n) { m.why = TileRecipeMachine.FULL; return false; }
            }
            if (fixed > 0) {
                if (n < fixed) return false;
                n = fixed;
            } else if (!procession && n > once) { // a short job takes more parts instead
                double time = job(m, Collections.<ItemStack>emptyList(), once, r.mEUt, r.mDuration).total;
                n = Math.min(n, time < TileSoloMachine.BATCH ? (int) Math.ceil(TileSoloMachine.BATCH / time) * once : once);
            }
            ItemStack[] output = { r.mOutput };
            while (n > 0 && !m.fits(output, null, n)) {
                if (fixed > 0) n = 0;
                else n--;
            }
            if (n <= 0) {
                m.why = TileRecipeMachine.FULL;
                return false;
            }
            recipe = r;
            batch = n;
            return true;
        }

        void bind(TileGrandMachine m, UUID team, int sequence, ItemStack stick) {
            key.setInteger(PASS, sequence);
            key.setString("Owner", m.owner.toString());
            key.setString("Team", team.toString());
            key.setInteger("Tier", m.tier());
            key.setInteger("Hash", recipe.getPersistentHash());
            key.setInteger("Batch", batch);
            key.setInteger("Power", recipe.mEUt);
            key.setInteger("Time", recipe.mDuration);
            key.setTag("Result", item(recipe.mOutput, recipe.mOutput.stackSize));
            if (stick != null) key.setTag("Stick", item(stick, 1));
            for (int i = 0; i < take.length; i++) if (take[i] != 0) key.setTag("Bus" + i, item(m.slots[slotOf(i)], take[i]));
            for (int i = 0; i < drain.length; i++) if (drain[i] != 0) {
                FluidStack f = m.fluidIn[i].copy();
                f.amount = drain[i];
                key.setTag("Tank" + i, f.writeToNBT(new NBTTagCompound()));
            }
        }
    }

    private static Plan plan(TileGrandMachine m, int fixed, int sequence) {
        return plan(m, fixed, sequence, false);
    }

    static Plan plan(TileGrandMachine m, int fixed, int sequence, boolean procession) {
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        if (m.slots[0] == null) return null;
        m.why = TileSoloMachine.NO_RESEARCH;
        if (m.owner == null || m.fluidIn.length != TileGrandMachine.TANKS_IN) return null;
        UUID team = SpaceProjectManager.getLeader(m.owner);
        if (team == null) return null;
        ItemStack stick = m.slots[LAST];
        Collection<RecipeAssemblyLine> granted;
        if (stick != null && AssemblyLineUtils.isItemDataStick(stick)) {
            if (!slot(m, LAST, stick)) return null;
            granted = AssemblyLineUtils.findALRecipeFromDataStick(stick);
        } else if (procession ? !ProcessionWork.wireless(stick) : stick != null) return null;
        else {
            MinecraftServer server = MinecraftServer.getServer();
            if (server == null) return null;
            granted = WirelessDataStore.getWirelessDataSticks(m.owner).downloadData(server.getTickCounter());
        }
        if (granted == null || granted.isEmpty()) return null;
        m.why = TileSoloMachine.LACKS;
        Index idx = index();
        Plan chosen = null;
        for (RecipeAssemblyLine r : granted) {
            Integer id = idx.ids.get(r);
            if (id == null || RecipeAssemblyLine.sAssemblylineRecipes.get(id) != r || !supported(r)) continue;
            if (chosen != null && chosen.recipe == r) continue;
            if (m.slots[0].getItem() == null || amount(m.slots[0], r.mInputs[0], r.mOreDictAlt[0]) <= 0) continue;
            Plan p = new Plan();
            if (!p.match(m, r, fixed, stick, procession)) continue;
            if (chosen != null) {
                m.why = TileSoloMachine.PICK;
                return null;
            }
            chosen = p;
        }
        if (chosen != null) {
            chosen.bind(m, team, sequence, stick);
            m.why = 0;
        }
        return chosen;
    }

    /** So many of them: no more at once than it can do, the rest one after another. */
    private static TileRecipeMachine.Job cost(TileGrandMachine m, RecipeAssemblyLine r, int n) {
        int once = Math.min(n, m.atOnce(r.mEUt, 1, m.parallel()));
        TileRecipeMachine.Job j = job(m, Collections.<ItemStack>emptyList(), once, r.mEUt, r.mDuration);
        j.total *= (double) n / once;
        TileSoloMachine.wholeBatch(j);
        j.made = n;
        return j;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine machine) {
        TileGrandMachine m = (TileGrandMachine) machine;
        int serial = m.own.getInteger(PASS) + 1;
        Plan p = plan(m, 0, serial);
        if (p == null) return null;
        // No pending product or prepaid ingredients. Re-plan on completion after a
        // save, team change, tool swap or output blockage, before touching any bus.
        TileRecipeMachine.Job j = cost(m, p.recipe, p.batch);
        j.extra = p.key;
        m.own.setInteger(PASS, serial);
        m.saveSoon();
        return j;
    }

    @Override
    void done(TileSoloMachine machine, TileRecipeMachine.Job j) {
        TileGrandMachine m = (TileGrandMachine) machine;
        int serial = m.own.getInteger(PASS);
        j.out = new ItemStack[0];
        j.fluid = new FluidStack[0];
        Plan p = j.extra == null || j.made < 1 || j.parallel != 1 || !(j.done >= j.total && j.total > 0)
            || j.extra.getInteger(PASS) != serial ? null : plan(m, j.made, serial);
        if (j.extra != null && j.extra.getInteger(PASS) == serial) {
            // Invalidate even a failed finish. A restored old callback must
            // not turn a cancelled plan into a product after the jam clears.
            m.own.setInteger(PASS, serial + 1);
            m.saveSoon();
        }
        if (p == null || !p.key.equals(j.extra) || j.eut != p.recipe.mEUt) {
            m.finished -= j.count();
            m.carry = 0;
            j.extra = null;
            return;
        }
        TileRecipeMachine.Job cost = cost(m, p.recipe, p.batch);
        if (cost.power != j.power || cost.total != j.total) {
            m.finished -= j.count();
            m.carry = 0;
            j.extra = null;
            return;
        }
        ItemStack output = p.recipe.mOutput.copy();
        output.stackSize *= p.batch;
        for (int i = 0; i < p.take.length; i++) if (p.take[i] > 0) m.slots[slotOf(i)].stackSize -= p.take[i] * p.batch;
        for (int i = 0; i < p.drain.length; i++) if (p.drain[i] > 0) m.fluidIn[i].amount -= p.drain[i] * p.batch;
        tidy(m);
        for (int i = 0; i < p.take.length; i++) if (m.slots[slotOf(i)] != null && m.slots[slotOf(i)].stackSize <= 0) m.slots[slotOf(i)] = null;
        j.extra = null;
        j.out = new ItemStack[] { output };
        j.chance = new int[] { 10_000 };
        m.saveSoon();
    }
}
