package com.valier.tweaks.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import WayofTime.alchemicalWizardry.AlchemicalWizardry;
import WayofTime.alchemicalWizardry.ModBlocks;
import WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipe;
import WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipeRegistry;
import WayofTime.alchemicalWizardry.api.bindingRegistry.BindingRecipe;
import WayofTime.alchemicalWizardry.api.bindingRegistry.BindingRegistry;
import WayofTime.alchemicalWizardry.api.soulNetwork.SoulNetworkHandler;

import com.valier.tweaks.machine.MoonshadeWork.Brew;

import cpw.mods.fml.common.Loader;

/**
 * 2.30.0, the Crimson Chalice: Blood Magic's altar at all of its tiers and the Ritual of Binding, by their own lists, for
 * half the life essence. That comes from its tank first, then from its owner's network; or it pours what is in the tank into
 * that network. A Duskbell Arena beside it fills it as it would an altar.
 */
final class ChaliceWork extends DrawerWork {

    static final int MIN_TIER = 2, POUR = 1, BINDS = 3, REACH = 8;
    static final double LIFE = .5, FROM_ARENA = 1.5;
    static final String[] MODES = { "Make", "Fill network" };
    private static final int RED = 0xFF2038;

    private Map<String, List<Brew>> byOut = Collections.emptyMap();
    private List<Brew> rows = Collections.emptyList();
    private int size = -1;

    static boolean available() {
        return MachineProfile.gregTech() && Loader.isModLoaded("AWWayofTime") && donor() != null;
    }

    static ItemStack donor() {
        return ModBlocks.blockAltar == null ? null : new ItemStack(ModBlocks.blockAltar);
    }

    /** The core that does what an altar of this tier does. */
    static int core(int altar) {
        return Math.max(MIN_TIER, altar);
    }

    static int binding() {
        int[] c = AlchemicalWizardry.ritualCostBinding;
        int n = 0;
        for (int i = 0; c != null && i < Math.min(2, c.length); i++) n += c[i];
        return n;
    }

    private void build() {
        int now = AltarRecipeRegistry.altarRecipes.size() + BindingRegistry.bindingRecipes.size();
        if (now == size) return;
        List<Brew> l = new ArrayList<>();
        for (Object o : AltarRecipeRegistry.altarRecipes) {
            AltarRecipe r = (AltarRecipe) o;
            if (r.result == null) continue; // an orb that is filled: see POUR
            row(l, "altar", core(r.minTier), r.liquidRequired, r.requiredItem, r.result);
        }
        for (Object o : BindingRegistry.bindingRecipes) row(l, "binding", BINDS, binding(), ((BindingRecipe) o).requiredItem, ((BindingRecipe) o).outputItem);
        Map<String, List<Brew>> by = new HashMap<>();
        for (Brew b : l) by.computeIfAbsent(name(b.out[0]), k -> new ArrayList<>()).add(b);
        rows = l;
        byOut = by;
        if (MachineProfile.loaded()) size = now;
    }

    private static void row(List<Brew> l, String from, int tier, int life, ItemStack in, ItemStack out) {
        if (!MoonshadeWork.ok(in) || !MoonshadeWork.ok(out)) return;
        Brew b = MoonshadeWork.brew(from, tier, 1000 + life / 2.0, out);
        b.life = (int) Math.ceil(life * LIFE);
        ItemStack one = in.copy();
        one.stackSize = 1;
        if (MoonshadeWork.need(b, one)) l.add(b);
    }

    @Override
    List<Brew> of(ItemStack out) {
        if (out == null || out.getItem() == null) return Collections.emptyList();
        build();
        List<Brew> all = byOut.getOrDefault(name(out), Collections.emptyList());
        for (Brew b : all) if (b.out[0].hasTagCompound()) { // some of one kind only their tag tells apart
            List<Brew> l = new ArrayList<>();
            for (Brew q : all) if (ItemStack.areItemStackTagsEqual(q.out[0], out)) l.add(q);
            return l;
        }
        return all;
    }

    @Override
    List<Brew> all() {
        build();
        return rows;
    }

    @Override
    boolean takes(Fluid f) {
        return f != null && f == MoonshadeWork.Blood.fluid();
    }

    @Override
    String lacks(TileGrandMachine m, Row r) {
        long left = ((Brew) r).life - MoonshadeWork.Blood.has(m);
        return left > 0 ? String.format("Lacks %,d life essence", left) : null;
    }

    @Override
    int most(TileGrandMachine m, Row r, int have) {
        int life = ((Brew) r).life;
        return life > 0 ? (int) Math.min(have, MoonshadeWork.Blood.has(m) / life) : have;
    }

    @Override
    void begun(TileGrandMachine m, Row r, TileRecipeMachine.Job j) {
        MoonshadeWork.Blood.pay(m, (long) ((Brew) r).life * j.parallel);
        shine(m, ((Brew) r).from.equals("binding") ? 0xC03CFF : RED);
    }

    @Override
    TileRecipeMachine.Job start(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.mode != POUR) return super.start(o);
        if (m.tier() < MIN_TIER) {
            m.why = TileSoloMachine.BETTER_CORE;
            return null;
        }
        String who = SoloThaum.Infuser.owner(m);
        long n = who == null ? 0 : Math.min(Math.min(MoonshadeWork.Blood.tank(m), rate(m.tier())), cap(who) - (long) SoulNetworkHandler.getCurrentEssence(who));
        m.why = 0;
        if (n <= 0) return null;
        Enchanting.drain(m, MoonshadeWork.Blood.fluid(), n);
        SoulNetworkHandler.addCurrentEssenceToMaximum(who, (int) n, cap(who));
        shine(m, RED);
        return Enchanting.job(m, new ArrayList<>(), 20 * 32, 20);
    }

    /** What it pours in a second. */
    static long rate(int tier) {
        return 25_000L << Math.max(0, tier - MIN_TIER);
    }

    /** As much as the best orb its owner has used holds. */
    static int cap(String who) {
        int most = 0;
        // It knows six orbs, and calls 1 the most of any above them
        for (int t = SoulNetworkHandler.getCurrentMaxOrb(who); t > 0 && most <= 1; t--) most = SoulNetworkHandler.getMaximumForOrbTier(t);
        return most;
    }

    /** Its light: the blood stands as high in it as in its tank. */
    private static void shine(TileGrandMachine m, int colour) {
        long full = MoonshadeWork.Blood.tank(m);
        int level = full <= 0 ? 2 : (int) Math.min(15, 2 + Math.log10(full) * 1.75);
        if (m.tint == colour && m.many == level) return;
        m.tint = colour;
        m.many = level;
        m.sync();
    }

    @Override
    String busy(TileGrandMachine m) {
        return m.mode == POUR ? note(m) : null;
    }

    @Override
    String note(TileSoloMachine o) {
        TileGrandMachine m = (TileGrandMachine) o;
        if (m.mode != POUR) return super.note(o);
        String who = SoloThaum.Infuser.owner(m);
        if (who == null) return "It has no owner: place it again";
        int most = cap(who), has = SoulNetworkHandler.getCurrentEssence(who);
        return most <= 0 ? "Its owner has never used a blood orb" : String.format("Your network: %,d of %,d", has, most);
    }

    /** Something is done: it shows, at most every two seconds. */
    @Override
    void done(TileSoloMachine o, TileRecipeMachine.Job j) {
        if (j.out.length > 0) super.done(o, j); // nothing is made when it fills a network
        TileGrandMachine m = (TileGrandMachine) o;
        long now = m.getWorldObj().getTotalWorldTime();
        if (now - m.star < 40) return;
        m.star = now;
        m.sync();
    }

    /** What a Duskbell Arena spilled near it: life essence, half as much again as a plain altar gets. */
    static void spill(TileGrandMachine m, double life) {
        int n = (int) Math.min(m.fluidCap(), life * FROM_ARENA);
        if (n > 0) m.pour(new FluidStack(MoonshadeWork.Blood.fluid(), n), true);
    }

    @Override
    String thing() {
        return "item";
    }

    @Override
    String[] pages() {
        return new String[] { "altarrecipes", "alchemicalwizardry.bindingritual" };
    }
}
