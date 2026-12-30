package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.common.tileentities.machines.multi.beamcrafting.LHCModule;
import gregtech.loaders.postload.recipes.beamcrafter.BeamCrafterMetadata;
import gtnhlanth.api.recipe.LanthanidesRecipeMaps;
import gtnhlanth.common.beamline.Particle;
import gtnhlanth.common.tileentity.recipe.beamline.SourceChamberMetadata;

/**
 * 2.25.0, the Celestial Collider: GregTech's Beam Crafter with the Large Hadron Collider that feeds it, in one. GregTech's
 * throws dice for each particle it hits and lets go what nobody asked for; this one makes the kinds a recipe names. What a
 * particle takes is worked out from GregTech's own at its cheapest, so its numbers follow the pack's. A stack of each of the
 * four detector casings opens the particles that GregTech's detector of it sees.
 */
final class CollideWork extends GrandWork {

    static final int MIN_TIER = 8, LANES = 1024, STACK = 64, LONG = 400;
    /** Of the EU that GregTech's takes for the same particles. */
    static final double SHARE = .4;
    private static final LHCModule[] FORCE = { LHCModule.EM, LHCModule.Weak, LHCModule.Strong, LHCModule.Grav };
    static final String[] CASING = { "CMS", "ATLAS", "ALICE", "LHCb" };
    private static final String MISS = "Miss";
    private static double[] sources;
    private static List<GTRecipe> all;

    static ItemStack donor() {
        return MachineProfile.gregTech() && ItemList.BeamCrafter.hasBeenSet() ? ItemList.BeamCrafter.get(1) : null;
    }

    static boolean available() {
        return donor() != null && ItemList.LargeHadronCollider.hasBeenSet();
    }

    static ItemStack casing(int force) {
        return (force == 0 ? ItemList.CMSCasing : force == 1 ? ItemList.ATLASCasing : force == 2 ? ItemList.ALICECasing : ItemList.LHCbCasing).get(1);
    }

    static boolean slot(ItemStack s) {
        for (int f = 0; f < 4; f++) if (s != null && TileMachine.same(casing(f), s)) return true;
        return false;
    }

    /** A bit for each detector that has its stack. */
    static int detectors(TileSoloMachine m) {
        int on = 0;
        for (int f = 0; f < 4; f++) {
            ItemStack c = casing(f);
            int n = 0;
            for (int i = ComponentSlots.FIRST; i < Math.min(m.slots.length, ComponentSlots.SIZE); i++) if (m.slots[i] != null && TileMachine.same(c, m.slots[i])) n += m.slots[i].stackSize;
            if (n >= STACK) on |= 1 << f;
        }
        return on;
    }

    /** EU for one particle in GregTech's best source of it; 0: only a collider makes it. */
    static double source(int id) {
        if (sources == null) {
            double[] s = new double[Particle.VALUES.length];
            for (GTRecipe r : LanthanidesRecipeMaps.sourceChamberRecipes.getAllRecipes()) {
                SourceChamberMetadata d = r.getMetadata(LanthanidesRecipeMaps.SOURCE_CHAMBER_METADATA);
                if (d == null || d.rate <= 0 || d.particleID < 0 || d.particleID >= s.length) continue;
                double e = (double) r.mEUt * r.mDuration / d.rate;
                if (s[d.particleID] == 0 || e < s[d.particleID]) s[d.particleID] = e;
            }
            if (!MachineProfile.loaded()) return s[id];
            sources = s;
        }
        return sources[id];
    }

    /** How many of a kind GregTech's gives for each particle it speeds up, all four detectors at work with both of their hatches. */
    static double perTurn(int id) {
        Particle p = Particle.getParticleFromId(id);
        double n = 0;
        for (LHCModule f : FORCE) {
            if (!f.acceptedParticles.contains(p)) continue;
            double of = 0;
            for (Object o : f.acceptedParticles) of += ((Particle) o).getLHCWeight();
            n += 2 * p.getLHCWeight() / of;
        }
        return n;
    }

    /** The detectors that see it: with none of these there is no such particle. */
    static int seen(int id) {
        int on = 0;
        for (int f = 0; f < 4; f++) if (FORCE[f].acceptedParticles.contains(Particle.getParticleFromId(id))) on |= 1 << f;
        return on;
    }

    /** What GregTech's takes for the particles of a recipe at the least: one turn round the ring, and every kind it hits is used. */
    static double donorEu(BeamCrafterMetadata d) {
        double eu = 0, turns = 0;
        for (int k = 0; k < 2; k++) {
            int id = k == 0 ? d.particleID_A : d.particleID_B, n = k == 0 ? d.amount_A : d.amount_B;
            if (d.particleID_A == d.particleID_B) {
                if (k == 1) break;
                n += d.amount_B;
            }
            if (source(id) > 0) eu += n * source(id);
            else turns = Math.max(turns, n / perTurn(id));
        }
        return eu + turns * 20 * GTValues.V[8];
    }

    static BeamCrafterMetadata of(GTRecipe r) {
        return r.getMetadata(RecipeMaps.BEAMCRAFTER_METADATA);
    }

    static List<GTRecipe> all() {
        if (all != null) return all;
        List<GTRecipe> l = new ArrayList<>();
        for (GTRecipe r : RecipeMaps.beamcrafterRecipes.getAllRecipes()) if (r.mEnabled && !r.mFakeRecipe && of(r) != null) l.add(r);
        if (MachineProfile.loaded()) all = l;
        return l;
    }

    /** Particles a tick: twice what two of GregTech's best sources give at UV. */
    static double rate(int tier) {
        return 12 * Math.pow(4, tier - MIN_TIER);
    }

    /** The detector a recipe wants and this one hasn't, or -1. */
    static int lacks(BeamCrafterMetadata d, int on) {
        for (int k = 0; k < 2; k++) {
            int id = k == 0 ? d.particleID_A : d.particleID_B;
            if (source(id) > 0 || (seen(id) & on) != 0) continue;
            for (int f = 0; f < 4; f++) if ((seen(id) & 1 << f) != 0) return f;
        }
        return -1;
    }

    @Override
    boolean takes(ItemStack[] make, int mode, ItemStack s) {
        return RecipeMaps.beamcrafterRecipes.containsInput(s);
    }

    @Override
    boolean takes(Fluid f) {
        return RecipeMaps.beamcrafterRecipes.containsInput(f);
    }

    @Override
    String[] pages() {
        return new String[] { RecipeMaps.beamcrafterRecipes.unlocalizedName };
    }

    @Override
    String note(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) return "Core: UV or higher";
        int miss = ((TileGrandMachine) m).own.getByte(MISS);
        if (m.job == null && m.why == TileSoloMachine.LACKS && miss > 0 && miss < 5) return "Needs 64 " + CASING[miss - 1] + " casings in the middle tray";
        int on = detectors(m);
        if (on == 0) return "No detector: electrons, protons, neutrons";
        String s = "";
        for (int f = 0; f < 4; f++) if ((on & 1 << f) != 0) s += (s.isEmpty() ? "" : ", ") + CASING[f];
        return "Detectors: " + s;
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine m) {
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        ItemStack[] in = SteamRecipes.items(m);
        FluidStack[] fl = SteamRecipes.fluids(m);
        if (in.length == 0 && fl.length == 0) return null;
        NBTTagCompound own = ((TileGrandMachine) m).own;
        int why = 0, on = detectors(m);
        for (GTRecipe r : all()) {
            if (!(r.maxParallelCalculatedByInputs(1, fl, in) >= 1)) continue;
            if (r.mEUt > m.reach()) {
                why = TileSoloMachine.BETTER_CORE;
                continue;
            }
            BeamCrafterMetadata d = of(r);
            int miss = lacks(d, on);
            if (miss >= 0) {
                own.setByte(MISS, (byte) (miss + 1));
                why = TileSoloMachine.LACKS;
                continue;
            }
            if ((m.why = SoloRecipes.refuses(m, r)) != 0) return null;
            double each = SHARE * donorEu(d) * m.power();
            double one = Math.max(each / (m.amps() * (double) m.volts()), (d.amount_A + d.amount_B) / rate(m.tier()) * m.time());
            int most = (int) Math.max(1, Math.min(LANES, LONG / one)), p = (int) Math.min(most, r.maxParallelCalculatedByInputs(most, fl, in));
            while (p > 0 && !m.fits(r.mOutputs, r.mFluidOutputs, p)) p = p * 3 / 4;
            if (p < 1) {
                m.why = TileRecipeMachine.FULL;
                return null;
            }
            TileRecipeMachine.Job j = new TileRecipeMachine.Job();
            j.out = new ItemStack[r.mOutputs.length];
            j.chance = new int[j.out.length];
            for (int i = 0; i < j.out.length; i++) {
                j.out[i] = r.mOutputs[i] == null ? null : r.mOutputs[i].copy();
                j.chance[i] = r.getOutputChance(i);
            }
            j.fluid = new FluidStack[r.mFluidOutputs.length];
            for (int i = 0; i < j.fluid.length; i++) j.fluid[i] = r.mFluidOutputs[i] == null ? null : r.mFluidOutputs[i].copy();
            j.fluidChance = sure(j.fluid.length);
            j.parallel = p;
            j.total = Math.max(2, Math.ceil(one * p)); // whole ticks: a part of one costs as much
            j.power = each * p / j.total;
            j.eut = (int) Math.max(1, Math.min(Integer.MAX_VALUE, Math.ceil(j.power / p)));
            r.consumeInput(p, fl, in);
            tidy(m);
            m.last = r;
            m.why = 0;
            return j;
        }
        m.why = why;
        return null;
    }

    /** On magic what comes by chance comes more often, the first product too. */
    @Override
    void done(TileSoloMachine m, TileRecipeMachine.Job j) {
        if (j.done > 0 && j.chance.length > 0) j.chance[0] = (int) Math.min(10_000, j.chance[0] * j.bonus / j.done);
    }
}
