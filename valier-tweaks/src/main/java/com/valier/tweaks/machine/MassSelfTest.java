package com.valier.tweaks.machine;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fluids.FluidStack;

import com.valier.tweaks.SelfTest;

import gregtech.api.enums.Element;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.common.items.behaviors.BehaviourDataOrb;
import gregtech.common.tileentities.machines.basic.MTEMassfabricator;

/** Part of {@code selftest soloworks}, 2.24.0: UU-Amplifier, UU-Matter and copies, beside GregTech's own machines. */
final class MassSelfTest {

    private static final Materials[] SAMPLES = { Materials.Iron, Materials.Copper, Materials.Gold, Materials.Oxygen, Materials.Helium, Materials.Mercury };

    private MassSelfTest() {}

    private static TileSoloMachine solo(SoloWorkSelfTest t, SoloKind k, int tier) {
        TileSoloMachine b = t.machine(k, t.bx + 16, t.bz + 16);
        SoloSelfTest.fresh(b);
        SoloSelfTest.tier(b, tier);
        b.eu = b.euCap();
        return b;
    }

    /** Runs it so many ticks with its output taken at once; what came out and the EU it took. */
    private static double[] run(TileSoloMachine b, int ticks, Runnable feed) {
        double eu = 0, got = 0;
        for (int i = 0; i < ticks; i++) {
            if (feed != null) feed.run();
            b.eu = b.euCap();
            b.updateEntity();
            eu += b.euCap() - b.eu;
            for (int f = 0; f < b.fluidOut.length; f++) if (b.fluidOut[f] != null) {
                got += b.fluidOut[f].amount;
                b.fluidOut[f] = null;
                b.changed = true;
            }
            for (int s = TileRecipeMachine.IN; s < TileRecipeMachine.IN + TileRecipeMachine.OUT; s++) if (b.slots[s] != null) {
                got += b.slots[s].stackSize;
                b.slots[s] = null;
                b.changed = true;
            }
        }
        return new double[] { got, eu };
    }

    private static ItemStack orb(Materials m) {
        ItemStack orb = ItemList.Tool_DataOrb.get(1);
        BehaviourDataOrb.setDataTitle(orb, "Elemental-Scan");
        BehaviourDataOrb.setDataName(orb, m.mElement.name());
        return orb;
    }

    static void go(SoloWorkSelfTest t) {
        FluidStack amp = Materials.UUAmplifier.getFluid(1), uu = Materials.UUMatter.getFluid(1);
        // power to UU-Matter
        String s = "", said = "";
        for (int tier = 1; tier <= 4; tier++) for (int with = 0; with < 2; with++) {
            TileSoloMachine b = solo(t, SoloKind.MASSFAB, tier);
            GTRecipe r = with == 1 ? MTEMassfabricator.uuaRecipe : MTEMassfabricator.nonUUARecipe;
            double cycle = (double) r.mEUt * r.mDuration, time = (double) r.mDuration / (1 << tier - 1);
            int ticks = (int) Math.max(4_000, 3 * time);
            double[] v = run(b, ticks, with == 0 ? null : () -> b.fluidIn[0] = new FluidStack(amp, b.fluidCap()));
            double rate = v[0] / ticks, theirs = 1 / time;
            said += String.format("%s%s %.0f mB an hour at %.0f EU, theirs %.0f at %.0f; ", ItemVoltageCore.NAME[tier], with == 1 ? " with amplifier" : "", rate * 72_000, v[1] / Math.max(1, v[0]), theirs * 72_000, cycle);
            // the job under way at the end is paid but not out yet
            if (rate < theirs || b.used == 0) s += ItemVoltageCore.NAME[tier] + (with == 1 ? " with amplifier" : "") + "; ";
        }
        SelfTest.log("RIVAL Arcane Mass Fabricator: " + said);
        SelfTest.check(s.isEmpty(), "the Mass Fabricator makes more UU-Matter a tick than GregTech's at each tier, with and without amplifier (" + s + ")");
        TileSoloMachine b = solo(t, SoloKind.MASSFAB, 3);
        b.circuit = 1;
        double[] v = run(b, 400, null);
        boolean waits = v[0] == 0 && v[1] == 0;
        b.fluidIn[0] = new FluidStack(amp, 7);
        b.changed = true;
        v = run(b, 4_000, null);
        SelfTest.check(waits && v[0] == 7 && b.fluidIn[0] == null, "circuit 1 makes it wait for amplifier, and 7 mB of it gives 7 mB (" + v[0] + ")");
        b.circuit = 0;
        b.fluidOut[0] = new FluidStack(uu, b.fluidCap());
        for (int i = 1; i < b.fluidOut.length; i++) b.fluidOut[i] = new FluidStack(amp, b.fluidCap());
        b.job = null;
        b.fluidIn[0] = new FluidStack(amp, 100);
        b.changed = true;
        for (int i = 0; i < 40; i++) b.updateEntity();
        SelfTest.check(b.job == null && b.fluidIn[0].amount == 100 && b.status == TileRecipeMachine.FULL, "with a full outlet it waits and keeps its amplifier (status " + b.status + ")");
        // saved in the middle
        b = solo(t, SoloKind.MASSFAB, 1);
        b.fluidIn[0] = new FluidStack(amp, 1);
        for (int i = 0; i < 100; i++) {
            b.eu = b.euCap();
            b.updateEntity();
        }
        NBTTagCompound tag = new NBTTagCompound();
        b.writeToNBT(tag);
        boolean mid = b.job != null && b.fluidIn[0] == null;
        TileSoloMachine c = solo(t, SoloKind.MASSFAB, 1);
        c.readFromNBT(tag);
        c.circuit = 1;
        v = run(c, 4_000, null);
        SelfTest.check(mid && v[0] == 1, "saved in the middle of a cycle it finishes that one, once (" + v[0] + ")");

        // scrap to amplifier
        s = "";
        said = "";
        for (GTRecipe r : RecipeMaps.amplifierRecipes.getAllRecipes()) {
            int tier = SoloSelfTest.tierFor(r);
            if (!r.mEnabled || r.mFakeRecipe || tier > 4) continue;
            TileSoloMachine a = solo(t, SoloKind.AMPLIFAB, tier);
            v = run(a, 4_000, () -> {
                for (int i = 0; i < r.mInputs.length; i++) {
                    a.slots[i] = r.mInputs[i].copy();
                    a.slots[i].stackSize = Math.max(r.mInputs[i].stackSize, 64);
                }
            });
            double theirs = 4_000.0 / r.mDuration * r.mFluidOutputs[0].amount * Math.pow(2, tier - tierOf(r.mEUt)), each = (double) r.mEUt * r.mDuration / r.mFluidOutputs[0].amount;
            said += String.format("%s at %s %.0f mB at %.0f EU, theirs %.0f at %.0f; ", r.mInputs[0].getDisplayName(), ItemVoltageCore.NAME[tier], v[0], v[1] / Math.max(1, v[0]), theirs, each);
            if (v[0] < theirs || v[0] == 0) s += r.mInputs[0].getDisplayName() + "; ";
        }
        SelfTest.log("RIVAL Arcane Amplifabricator: " + said);
        SelfTest.check(s.isEmpty() && !said.isEmpty(), "the Amplifabricator makes more than GregTech's from every scrap (" + s + ")");

        // copies
        MachineShots.grand(t.world, t.bx + 16, t.y, t.bz + 16, GrandKind.COPIER, 2, true);
        TileGrandMachine g = (TileGrandMachine) t.world.getTileEntity(t.bx + 16, t.y, t.bz + 16);
        SoloSelfTest.fresh(g);
        SoloSelfTest.tier(g, 4);
        g.check();
        s = "";
        said = "";
        for (Materials m : SAMPLES) {
            GTRecipe r = RecipeMaps.replicatorRecipes.findRecipeQuery()
                .items(Materials.Empty.getCells(64))
                .fluids(Materials.UUMatter.getFluid(1_000_000))
                .specialSlot(orb(m))
                .voltage(g.volts())
                .find();
            if (r == null) {
                s += m.mName + " has no recipe; ";
                continue;
            }
            SoloSelfTest.fresh(g);
            SoloSelfTest.tier(g, 4);
            g.slots[0] = orb(m);
            int cost = r.mFluidInputs[0].amount;
            double[] used = new double[1];
            v = run(g, 2_000, () -> {
                if (g.fluidIn[0] != null) used[0] -= g.fluidIn[0].amount;
                g.fluidIn[0] = new FluidStack(uu, g.fluidCap());
                used[0] += g.fluidCap();
                g.slots[1] = Materials.Empty.getCells(64);
            });
            double per = r.mFluidOutputs.length > 0 && r.mFluidOutputs[0] != null ? r.mFluidOutputs[0].amount : r.mOutputs[0].stackSize;
            int rivalTier = 4 - tierOf(r.mEUt);
            double theirs = 2_000 * per * Math.pow(2, rivalTier) / r.mDuration;
            said += String.format("%s (%d mB) %.0f against %.0f; ", m.mName, cost, v[0], theirs);
            if (v[0] < theirs * 2 || g.slots[0] == null || g.slots[0].stackSize != 1 || !m.mElement.name().equals(BehaviourDataOrb.getDataName(g.slots[0]))) s += m.mName + "; ";
        }
        SelfTest.log("RIVAL Arcane Copier at EV beside one Replicator: " + said);
        SelfTest.check(s.isEmpty(), "the Copier makes at least twice what GregTech's Replicator does, and the orb stays (" + s + ")");
        String bad = "";
        for (int n = 0; n < 4; n++) {
            SoloSelfTest.fresh(g);
            SoloSelfTest.tier(g, 4);
            g.slots[0] = n == 0 ? ItemList.Tool_DataOrb.get(1) : orb(Materials.Iron);
            if (n == 1) g.slots[1] = orb(Materials.Gold);
            FluidStack f = new FluidStack(uu, n == 2 ? 1 : 10_000);
            if (n == 3) {
                f.tag = new NBTTagCompound();
                f.tag.setBoolean("odd", true);
            }
            g.fluidIn[0] = f;
            v = run(g, 40, null);
            if (v[1] > 0 || g.fluidIn[0] == null || g.fluidIn[0].amount != f.amount) bad += n + " ";
        }
        SelfTest.check(bad.isEmpty(), "a blank orb, a second orb, too little UU-Matter and a tagged fluid start nothing (" + bad + ")");

        // carving
        SoloSelfTest.fresh(g);
        SoloSelfTest.tier(g, 4);
        g.mode = 1;
        GTRecipe carve = null;
        for (int n = 1; n <= 24 && carve == null; n++) {
            carve = RecipeMaps.industrialChiselRecipes.findRecipeQuery()
                .items(new ItemStack(Blocks.cobblestone, 64), SteamRecipes.circuit(n))
                .fluids()
                .voltage(g.volts())
                .find();
            if (carve != null && carve.mOutputs[0].isItemEqual(new ItemStack(Blocks.cobblestone))) carve = null; // the same block
            if (carve != null) g.circuit = n;
        }
        if (carve == null) {
            SelfTest.log("no carving recipe for cobblestone here");
            return;
        }
        ItemStack want = carve.mOutputs[0].copy();
        int ticks = 0;
        g.slots[0] = new ItemStack(Blocks.cobblestone, 64);
        double got = 0;
        for (; ticks < 400 && got < 64; ticks++) got += run(g, 1, null)[0];
        boolean byNumber = got == 64 && g.slots[0] == null;
        SoloSelfTest.fresh(g);
        SoloSelfTest.tier(g, 4);
        g.mode = 1;
        g.filter[0] = want.copy();
        g.slots[0] = new ItemStack(Blocks.cobblestone, 64);
        v = run(g, 400, null);
        boolean byFilter = v[0] == 64;
        g.slots[0] = new ItemStack(Blocks.obsidian, 8);
        g.changed = true;
        v = run(g, 40, null);
        SelfTest.check(byNumber && byFilter && v[0] == 0, "carving: 64 cobblestone make 64 " + want.getDisplayName() + " by circuit in " + ticks + " ticks, and by filter; obsidian stays (" + byNumber + byFilter + v[0] + ")");
    }

    private static int tierOf(long eut) {
        int t = 1;
        while (ItemVoltageCore.volts(t) < eut) t++;
        return t;
    }
}
